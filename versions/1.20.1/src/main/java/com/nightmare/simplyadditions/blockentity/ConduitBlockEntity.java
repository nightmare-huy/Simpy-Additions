package com.nightmare.simplyadditions.blockentity;

import com.nightmare.simplyadditions.block.BaseConduitBlock;
import com.nightmare.simplyadditions.compat.MekanismChemicalBridge;
import com.nightmare.simplyadditions.energy.LongEnergyStorage;
import com.nightmare.simplyadditions.menu.ConduitFilterMenu;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.util.AlloyTier;
import com.nightmare.simplyadditions.util.ConduitSideMode;
import com.nightmare.simplyadditions.util.ConduitType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * High-speed Supercharged Conduit BlockEntity supporting Ender IO-style multi-conduit bundles:
 * up to all 4 {@link ConduitType} channels (Energy, Item, Fluid, Mekanism Chemical) may coexist
 * inside a single block space, each with its own {@link AlloyTier}, 6-side connection modes,
 * {@code EXTRACT}/{@code INSERT} flags, and 9-slot Blacklist/Whitelist ghost filters.
 * <ul>
 *     <li>Single-conduit blocks remain 100% compatible with baked multipart JSON models and legacy saves.</li>
 *     <li>BFS traversal seamlessly crosses standalone conduits and 2/3/4-way bundles alike.</li>
 *     <li>Energy &amp; Chemical throughput math uses 64-bit {@code long} to avoid overflow on Tier 3.</li>
 * </ul>
 */
public class ConduitBlockEntity extends BlockEntity {
    public static final int FILTER_SLOTS = 9;
    private static final int MAX_NETWORK_NODES = 512;
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final ConduitType[] CONDUIT_TYPES = ConduitType.values();
    private static final AlloyTier[] ALLOY_TIERS = AlloyTier.values();
    private static final ConduitSideMode[] SIDE_MODES = ConduitSideMode.values();

    private final ConduitType primaryType;
    private final AlloyTier primaryDefaultTier;
    private final EnumMap<ConduitType, ChannelData> channels = new EnumMap<>(ConduitType.class);

    private int tickCounter = 0;
    private boolean isRouting = false;
    @Nullable
    private VoxelShape cachedBundleShape = null;
    @SuppressWarnings("unchecked")
    private final LazyOptional<IEnergyStorage>[] energyProxies = new LazyOptional[6];

    public record Endpoint(BlockPos targetPos, Direction accessFace) {
    }

    /**
     * Independent per-type conduit state housed inside this block.
     */
    public static final class ChannelData {
        public AlloyTier tier;
        public final ConduitSideMode[] sideModes = new ConduitSideMode[6];
        public final boolean[] extractSides = new boolean[6];
        public final boolean[] whitelistSides = new boolean[6];
        public final NonNullList<ItemStack>[] filters;
        public int rrCursor = 0;

        @SuppressWarnings("unchecked")
        public ChannelData(AlloyTier tier) {
            this.tier = tier;
            Arrays.fill(this.sideModes, ConduitSideMode.NONE);
            this.filters = new NonNullList[6];
            for (int i = 0; i < 6; i++) {
                this.filters[i] = NonNullList.withSize(FILTER_SLOTS, ItemStack.EMPTY);
            }
        }
    }

    public ConduitBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONDUIT.get(), pos, state);
        if (state.getBlock() instanceof BaseConduitBlock block) {
            this.primaryType = block.getConduitType();
            this.primaryDefaultTier = block.getTier();
        } else {
            this.primaryType = ConduitType.ENERGY;
            this.primaryDefaultTier = AlloyTier.FERRO_FLUX;
        }
        ChannelData primary = new ChannelData(this.primaryDefaultTier);
        if (state.getBlock() instanceof BaseConduitBlock) {
            for (Direction dir : DIRECTIONS) {
                ConduitSideMode m = state.getValue(BaseConduitBlock.propertyFor(dir));
                primary.sideModes[dir.get3DDataValue()] = m;
                if (m == ConduitSideMode.EXTRACT) {
                    primary.extractSides[dir.get3DDataValue()] = true;
                }
            }
        }
        this.channels.put(this.primaryType, primary);
    }

    // =========================================================================
    // Multi-channel API
    // =========================================================================

    public ConduitType getConduitType() {
        return primaryType;
    }

    public AlloyTier getTier() {
        return getTier(primaryType);
    }

    public AlloyTier getTier(ConduitType type) {
        ChannelData data = channels.get(type);
        return data != null ? data.tier : primaryDefaultTier;
    }

    public Map<ConduitType, ChannelData> getChannels() {
        return Collections.unmodifiableMap(channels);
    }

    public int getChannelCount() {
        return channels.size();
    }

    public boolean isBundled() {
        return channels.size() > 1;
    }

    public boolean hasChannel(ConduitType type) {
        return channels.containsKey(type);
    }

    @Nullable
    public ChannelData getChannel(ConduitType type) {
        return channels.get(type);
    }

    private ChannelData requirePrimaryChannel() {
        return channels.computeIfAbsent(primaryType, t -> new ChannelData(primaryDefaultTier));
    }

    /**
     * Inserts a new conduit type into this block space (Ender IO bundle).
     *
     * @return {@code true} if inserted; {@code false} if this type is already present
     */
    public boolean addChannel(ConduitType type, AlloyTier tier) {
        if (channels.containsKey(type)) {
            return false;
        }
        channels.put(type, new ChannelData(tier));
        invalidateBundleShape();
        setChanged();
        return true;
    }

    /**
     * Upgrades an existing channel in-place if {@code newTier} is strictly higher than the current tier.
     *
     * @return the previous {@link AlloyTier} if upgraded, or {@code null} otherwise
     */
    @Nullable
    public AlloyTier upgradeChannelTier(ConduitType type, AlloyTier newTier) {
        ChannelData data = channels.get(type);
        if (data == null || newTier.getLevel() <= data.tier.getLevel()) {
            return null;
        }
        AlloyTier old = data.tier;
        data.tier = newTier;
        setChanged();
        syncToClients();
        return old;
    }

    /**
     * Removes a channel from this bundle. Callers removing the last remaining channel should remove the block.
     */
    @Nullable
    public AlloyTier removeChannel(ConduitType type) {
        ChannelData removed = channels.remove(type);
        if (removed == null) {
            return null;
        }
        invalidateBundleShape();
        setChanged();
        return removed.tier;
    }

    /**
     * Copies a full channel (including extract flags, whitelist flags, and 9-slot ghost filters)
     * into this BlockEntity (used when replacing the host block after popping the primary conduit).
     */
    public void copyChannelFrom(ConduitType type, ChannelData source) {
        ChannelData copy = new ChannelData(source.tier);
        System.arraycopy(source.sideModes, 0, copy.sideModes, 0, 6);
        System.arraycopy(source.extractSides, 0, copy.extractSides, 0, 6);
        System.arraycopy(source.whitelistSides, 0, copy.whitelistSides, 0, 6);
        for (int s = 0; s < 6; s++) {
            for (int i = 0; i < FILTER_SLOTS; i++) {
                copy.filters[s].set(i, source.filters[s].get(i).copy());
            }
        }
        copy.rrCursor = source.rrCursor;
        channels.put(type, copy);
        invalidateBundleShape();
        setChanged();
    }

    public ConduitSideMode getSideMode(ConduitType type, Direction dir) {
        ChannelData data = channels.get(type);
        if (data == null) {
            return ConduitSideMode.NONE;
        }
        // For single primary conduit, read authoritative live chunk BlockState (never stale cached getBlockState())
        if (type == primaryType && channels.size() == 1) {
            BlockState liveState = level != null ? level.getBlockState(worldPosition) : getBlockState();
            if (liveState.getBlock() instanceof BaseConduitBlock) {
                ConduitSideMode stateMode = liveState.getValue(BaseConduitBlock.propertyFor(dir));
                if (stateMode != data.sideModes[dir.get3DDataValue()]) {
                    data.sideModes[dir.get3DDataValue()] = stateMode;
                }
            }
        }
        return data.sideModes[dir.get3DDataValue()];
    }

    public void setSideMode(ConduitType type, Direction dir, ConduitSideMode mode) {
        ChannelData data = channels.get(type);
        if (data == null) {
            return;
        }
        int idx = dir.get3DDataValue();
        if (data.sideModes[idx] != mode) {
            data.sideModes[idx] = mode;
            invalidateBundleShape();
            setChanged();
        }
    }

    @Nullable
    public VoxelShape getCachedBundleShape() {
        return cachedBundleShape;
    }

    public void setCachedBundleShape(VoxelShape shape) {
        this.cachedBundleShape = shape;
    }

    public void invalidateBundleShape() {
        this.cachedBundleShape = null;
    }

    public List<ItemStack> createDropStacks() {
        List<ItemStack> drops = new ArrayList<>(channels.size());
        for (Map.Entry<ConduitType, ChannelData> entry : channels.entrySet()) {
            drops.add(new ItemStack(ModBlocks.getConduitBlock(entry.getKey(), entry.getValue().tier)));
        }
        return drops;
    }

    public void syncToClients() {
        if (level != null && !level.isClientSide) {
            BlockState state = level.getBlockState(worldPosition);
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    /**
     * Recomputes connection arms for every channel in this block, syncs {@link BaseConduitBlock#BUNDLED}
     * and the primary channel's 6 side properties onto the BlockState, and notifies clients.
     */
    public void refreshAllChannels() {
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = level.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof BaseConduitBlock)) {
            return;
        }

        boolean anyChannelChanged = false;
        for (Map.Entry<ConduitType, ChannelData> entry : channels.entrySet()) {
            ConduitType type = entry.getKey();
            ChannelData data = entry.getValue();
            for (Direction dir : DIRECTIONS) {
                int idx = dir.get3DDataValue();
                ConduitSideMode prev = data.extractSides[idx]
                        ? ConduitSideMode.EXTRACT
                        : data.sideModes[idx];
                ConduitSideMode next = BaseConduitBlock.computeSideModeForType(level, worldPosition, dir, type, prev);
                if (next != ConduitSideMode.EXTRACT && data.extractSides[idx]) {
                    if (!BaseConduitBlock.hasAdjacentHandler(level, worldPosition.relative(dir), dir.getOpposite(), type)) {
                        data.extractSides[idx] = false;
                        anyChannelChanged = true;
                    }
                }
                if (data.sideModes[idx] != next) {
                    data.sideModes[idx] = next;
                    anyChannelChanged = true;
                }
            }
        }

        BlockState updated = state.setValue(BaseConduitBlock.BUNDLED, isBundled());
        ChannelData primary = channels.get(primaryType);
        for (Direction dir : DIRECTIONS) {
            ConduitSideMode m = primary != null ? primary.sideModes[dir.get3DDataValue()] : ConduitSideMode.NONE;
            updated = updated.setValue(BaseConduitBlock.propertyFor(dir), m);
        }

        if (updated != state) {
            invalidateBundleShape();
            rebuildEnergyProxies();
            setChanged();
            level.setBlock(worldPosition, updated, Block.UPDATE_ALL);
            level.sendBlockUpdated(worldPosition, state, updated, Block.UPDATE_ALL);
        } else if (anyChannelChanged) {
            invalidateBundleShape();
            rebuildEnergyProxies();
            setChanged();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    private void rebuildEnergyProxies() {
        for (int i = 0; i < 6; i++) {
            if (energyProxies[i] != null) {
                energyProxies[i].invalidate();
                energyProxies[i] = null;
            }
        }
        if (channels.containsKey(ConduitType.ENERGY)) {
            for (Direction dir : DIRECTIONS) {
                IEnergyStorage proxy = getEnergyReceiverProxy(dir);
                energyProxies[dir.get3DDataValue()] = proxy != null ? LazyOptional.of(() -> proxy) : LazyOptional.empty();
            }
        }
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY && side != null && channels.containsKey(ConduitType.ENERGY)) {
            int idx = side.get3DDataValue();
            if (energyProxies[idx] == null) {
                IEnergyStorage proxy = getEnergyReceiverProxy(side);
                energyProxies[idx] = proxy != null ? LazyOptional.of(() -> proxy) : LazyOptional.empty();
            }
            return energyProxies[idx].cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        for (int i = 0; i < 6; i++) {
            if (energyProxies[i] != null) {
                energyProxies[i].invalidate();
                energyProxies[i] = null;
            }
        }
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        rebuildEnergyProxies();
    }

    @Nullable
    private static <T> T getBlockCap(Level level, BlockPos pos, Capability<T> cap, Direction face) {
        if (!level.isLoaded(pos)) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(pos);
        return be != null ? be.getCapability(cap, face).orElse(null) : null;
    }

    // =========================================================================
    // Single-channel backward-compatible helpers + channel-aware overloads
    // =========================================================================

    public boolean isExtractSide(Direction dir) {
        return isExtractSide(primaryType, dir);
    }

    public boolean isExtractSide(ConduitType type, Direction dir) {
        ChannelData data = channels.get(type);
        return data != null && data.extractSides[dir.get3DDataValue()];
    }

    public void setExtractSide(Direction dir, boolean extract) {
        setExtractSide(primaryType, dir, extract);
    }

    public void setExtractSide(ConduitType type, Direction dir, boolean extract) {
        ChannelData data = channels.get(type);
        if (data == null) {
            return;
        }
        int idx = dir.get3DDataValue();
        if (data.extractSides[idx] != extract) {
            data.extractSides[idx] = extract;
            setChanged();
        }
    }

    public boolean isWhitelist(Direction dir) {
        return isWhitelist(primaryType, dir);
    }

    public boolean isWhitelist(ConduitType type, Direction dir) {
        ChannelData data = channels.get(type);
        return data != null && data.whitelistSides[dir.get3DDataValue()];
    }

    public void setWhitelist(Direction dir, boolean whitelist) {
        setWhitelist(primaryType, dir, whitelist);
    }

    public void setWhitelist(ConduitType type, Direction dir, boolean whitelist) {
        ChannelData data = channels.get(type);
        if (data == null) {
            return;
        }
        int idx = dir.get3DDataValue();
        if (data.whitelistSides[idx] != whitelist) {
            data.whitelistSides[idx] = whitelist;
            setChanged();
        }
    }

    public void toggleWhitelist(Direction dir) {
        toggleWhitelist(primaryType, dir);
    }

    public void toggleWhitelist(ConduitType type, Direction dir) {
        setWhitelist(type, dir, !isWhitelist(type, dir));
    }

    public ItemStack getFilterSlot(Direction dir, int slot) {
        return getFilterSlot(primaryType, dir, slot);
    }

    public ItemStack getFilterSlot(ConduitType type, Direction dir, int slot) {
        ChannelData data = channels.get(type);
        if (data == null || slot < 0 || slot >= FILTER_SLOTS) {
            return ItemStack.EMPTY;
        }
        return data.filters[dir.get3DDataValue()].get(slot);
    }

    public void setFilterSlot(Direction dir, int slot, ItemStack stack) {
        setFilterSlot(primaryType, dir, slot, stack);
    }

    public void setFilterSlot(ConduitType type, Direction dir, int slot, ItemStack stack) {
        ChannelData data = channels.get(type);
        if (data == null || slot < 0 || slot >= FILTER_SLOTS) {
            return;
        }
        ItemStack ghost = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        data.filters[dir.get3DDataValue()].set(slot, ghost);
        setChanged();
    }

    public void clearFilter(Direction dir) {
        clearFilter(primaryType, dir);
    }

    public void clearFilter(ConduitType type, Direction dir) {
        ChannelData data = channels.get(type);
        if (data == null) {
            return;
        }
        NonNullList<ItemStack> list = data.filters[dir.get3DDataValue()];
        for (int i = 0; i < FILTER_SLOTS; i++) {
            list.set(i, ItemStack.EMPTY);
        }
        setChanged();
    }

    public NonNullList<ItemStack> getFilterList(Direction dir) {
        return requirePrimaryChannel().filters[dir.get3DDataValue()];
    }

    public boolean matchesItemFilter(Direction side, ItemStack candidate) {
        return matchesItemFilter(primaryType, side, candidate);
    }

    public boolean matchesItemFilter(ConduitType type, Direction side, ItemStack candidate) {
        ChannelData data = channels.get(type);
        if (data == null || candidate.isEmpty()) {
            return false;
        }
        NonNullList<ItemStack> list = data.filters[side.get3DDataValue()];
        boolean hasEntries = false;
        boolean matched = false;
        for (ItemStack f : list) {
            if (!f.isEmpty()) {
                hasEntries = true;
                if (ItemStack.isSameItem(f, candidate)) {
                    matched = true;
                    break;
                }
            }
        }
        boolean whitelist = data.whitelistSides[side.get3DDataValue()];
        if (!hasEntries) {
            return !whitelist;
        }
        return whitelist ? matched : !matched;
    }

    public boolean matchesFluidFilter(Direction side, FluidStack candidate) {
        return matchesFluidFilter(primaryType, side, candidate);
    }

    public boolean matchesFluidFilter(ConduitType type, Direction side, FluidStack candidate) {
        ChannelData data = channels.get(type);
        if (data == null || candidate.isEmpty()) {
            return false;
        }
        NonNullList<ItemStack> list = data.filters[side.get3DDataValue()];
        boolean hasEntries = false;
        boolean matched = false;
        for (ItemStack f : list) {
            if (f.isEmpty()) {
                continue;
            }
            IFluidHandlerItem fluidItem = f.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
            if (fluidItem == null) {
                continue;
            }
            for (int t = 0; t < fluidItem.getTanks(); t++) {
                FluidStack fs = fluidItem.getFluidInTank(t);
                if (!fs.isEmpty()) {
                    hasEntries = true;
                    if (fs.getFluid() == candidate.getFluid()) {
                        matched = true;
                        break;
                    }
                }
            }
            if (matched) {
                break;
            }
        }
        boolean whitelist = data.whitelistSides[side.get3DDataValue()];
        if (!hasEntries) {
            return !whitelist;
        }
        return whitelist ? matched : !matched;
    }

    public void openFilterMenu(Player player, Direction side) {
        openFilterMenu(player, primaryType, side);
    }

    public void openFilterMenu(Player player, ConduitType type, Direction side) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ChannelData data = channels.get(type);
        if (data == null) {
            return;
        }
        Component title = ModBlocks.getConduitBlock(type, data.tier).getName();
        NetworkHooks.openScreen(serverPlayer, new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return title;
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player p) {
                return new ConduitFilterMenu(containerId, playerInventory, ConduitBlockEntity.this, type, side);
            }
        }, buf -> {
            buf.writeBlockPos(worldPosition);
            buf.writeVarInt(side.get3DDataValue());
            buf.writeVarInt(type.ordinal());
        });
    }

    // =========================================================================
    // Energy direct-routing receiver proxy (works for standalone & bundled!)
    // =========================================================================

    @Nullable
    public IEnergyStorage getEnergyReceiverProxy(@Nullable Direction incomingSide) {
        ChannelData energyData = channels.get(ConduitType.ENERGY);
        if (energyData == null || incomingSide == null) {
            return null;
        }
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                ChannelData live = channels.get(ConduitType.ENERGY);
                if (live == null || toReceive <= 0 || level == null || level.isClientSide || isRouting) {
                    return 0;
                }
                long capped = Math.min(toReceive, live.tier.getEnergyConduitRate());
                BlockPos sourcePos = worldPosition.relative(incomingSide);
                isRouting = true;
                try {
                    List<Endpoint> destinations = findInsertEndpoints(level, worldPosition, ConduitType.ENERGY, sourcePos);
                    if (destinations.isEmpty()) {
                        return 0;
                    }
                    long remaining = capped;
                    int count = destinations.size();
                    int start = Math.floorMod(live.rrCursor, count);
                    for (int i = 0; i < count && remaining > 0L; i++) {
                        Endpoint ep = destinations.get((start + i) % count);
                        IEnergyStorage target = getBlockCap(level, ep.targetPos(), ForgeCapabilities.ENERGY, ep.accessFace());
                        if (target == null || !target.canReceive()) {
                            continue;
                        }
                        int offer = (int) Math.min(Integer.MAX_VALUE, remaining);
                        int accepted = target.receiveEnergy(offer, simulate);
                        remaining -= accepted;
                    }
                    if (!simulate && remaining < capped) {
                        live.rrCursor = (live.rrCursor + 1) % count;
                    }
                    return (int) (capped - remaining);
                } finally {
                    isRouting = false;
                }
            }

            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                return 0;
            }

            @Override
            public int getEnergyStored() {
                return 0;
            }

            @Override
            public int getMaxEnergyStored() {
                ChannelData live = channels.get(ConduitType.ENERGY);
                return live != null ? (int) Math.min(Integer.MAX_VALUE, live.tier.getEnergyConduitRate()) : 0;
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return channels.containsKey(ConduitType.ENERGY);
            }
        };
    }

    // =========================================================================
    // Server ticking (ticks every active channel independently)
    // =========================================================================

    public static void serverTick(Level level, BlockPos pos, BlockState state, ConduitBlockEntity be) {
        be.tickCounter++;

        for (Map.Entry<ConduitType, ChannelData> entry : be.channels.entrySet()) {
            ConduitType type = entry.getKey();
            ChannelData data = entry.getValue();

            boolean anyExtract = false;
            for (int i = 0; i < 6; i++) {
                if (data.extractSides[i]) {
                    anyExtract = true;
                    break;
                }
            }
            if (!anyExtract) {
                continue;
            }

            switch (type) {
                case ENERGY -> be.tickEnergy(level, pos, data);
                case ITEM -> {
                    int interval = data.tier.getItemConduitInterval();
                    if (interval <= 1 || (be.tickCounter % interval) == 0) {
                        be.tickItems(level, pos, data);
                    }
                }
                case FLUID -> be.tickFluids(level, pos, data);
                case CHEMICAL -> be.tickChemicals(level, pos, data);
            }
        }
    }

    private void tickEnergy(Level level, BlockPos pos, ChannelData data) {
        if (isRouting) {
            return;
        }
        isRouting = true;
        try {
            for (Direction side : DIRECTIONS) {
                if (!data.extractSides[side.get3DDataValue()]) {
                    continue;
                }
                if (getSideMode(ConduitType.ENERGY, side) != ConduitSideMode.EXTRACT) {
                    continue;
                }
                BlockPos srcPos = pos.relative(side);
                if (!level.isLoaded(srcPos)) {
                    continue;
                }
                IEnergyStorage source = getBlockCap(level, srcPos, ForgeCapabilities.ENERGY, side.getOpposite());
                if (source == null || !source.canExtract()) {
                    continue;
                }
                List<Endpoint> destinations = findInsertEndpoints(level, pos, ConduitType.ENERGY, srcPos);
                if (destinations.isEmpty()) {
                    continue;
                }

                long budget = data.tier.getEnergyConduitRate();
                int count = destinations.size();
                int start = Math.floorMod(data.rrCursor, count);
                boolean movedAny = false;

                for (int i = 0; i < count && budget > 0L; i++) {
                    Endpoint ep = destinations.get((start + i) % count);
                    IEnergyStorage target = getBlockCap(level, ep.targetPos(), ForgeCapabilities.ENERGY, ep.accessFace());
                    if (target == null || !target.canReceive()) {
                        continue;
                    }
                    long moved = moveEnergy(source, target, budget);
                    if (moved > 0L) {
                        budget -= moved;
                        movedAny = true;
                    }
                }
                if (movedAny) {
                    data.rrCursor = (data.rrCursor + 1) % count;
                }
            }
        } finally {
            isRouting = false;
        }
    }

    private static long moveEnergy(IEnergyStorage source, IEnergyStorage target, long maxAmount) {
        if (maxAmount <= 0L) {
            return 0L;
        }
        if (source instanceof LongEnergyStorage.SidedView sv && target instanceof LongEnergyStorage.SidedView tv) {
            long available = sv.getDelegate().extractEnergyLong(maxAmount, true);
            if (available <= 0L) {
                return 0L;
            }
            long accepted = tv.getDelegate().receiveEnergyLong(available, true);
            if (accepted <= 0L) {
                return 0L;
            }
            long pulled = sv.getDelegate().extractEnergyLong(accepted, false);
            return tv.getDelegate().receiveEnergyLong(pulled, false);
        }
        int step = (int) Math.min(Integer.MAX_VALUE, maxAmount);
        int simExtract = source.extractEnergy(step, true);
        if (simExtract <= 0) {
            return 0L;
        }
        int simInsert = target.receiveEnergy(simExtract, true);
        if (simInsert <= 0) {
            return 0L;
        }
        int pulled = source.extractEnergy(simInsert, false);
        return target.receiveEnergy(pulled, false);
    }

    private void tickItems(Level level, BlockPos pos, ChannelData data) {
        for (Direction side : DIRECTIONS) {
            if (!data.extractSides[side.get3DDataValue()]) {
                continue;
            }
            if (getSideMode(ConduitType.ITEM, side) != ConduitSideMode.EXTRACT) {
                continue;
            }
            BlockPos srcPos = pos.relative(side);
            if (!level.isLoaded(srcPos)) {
                continue;
            }
            IItemHandler source = getBlockCap(level, srcPos, ForgeCapabilities.ITEM_HANDLER, side.getOpposite());
            if (source == null) {
                continue;
            }
            List<Endpoint> destinations = findInsertEndpoints(level, pos, ConduitType.ITEM, srcPos);
            if (destinations.isEmpty()) {
                continue;
            }

            int budget = data.tier.getItemConduitBatch();
            int dstCount = destinations.size();
            int startDst = Math.floorMod(data.rrCursor, dstCount);
            boolean movedAny = false;

            int srcSlots = source.getSlots();
            for (int slot = 0; slot < srcSlots && budget > 0; slot++) {
                ItemStack inSlot = source.getStackInSlot(slot);
                if (inSlot.isEmpty() || !matchesItemFilter(ConduitType.ITEM, side, inSlot)) {
                    continue;
                }
                int want = Math.min(budget, inSlot.getCount());
                ItemStack simulated = source.extractItem(slot, want, true);
                if (simulated.isEmpty()) {
                    continue;
                }

                for (int d = 0; d < dstCount && budget > 0; d++) {
                    Endpoint ep = destinations.get((startDst + d) % dstCount);
                    IItemHandler target = getBlockCap(level, ep.targetPos(), ForgeCapabilities.ITEM_HANDLER, ep.accessFace());
                    if (target == null) {
                        continue;
                    }
                    ItemStack toTry = simulated.copyWithCount(Math.min(simulated.getCount(), budget));
                    ItemStack remainder = ItemHandlerHelper.insertItemStacked(target, toTry, true);
                    int accepted = toTry.getCount() - remainder.getCount();
                    if (accepted <= 0) {
                        continue;
                    }
                    ItemStack pulled = source.extractItem(slot, accepted, false);
                    if (!pulled.isEmpty()) {
                        ItemStack leftover = ItemHandlerHelper.insertItemStacked(target, pulled, false);
                        int actuallyMoved = pulled.getCount() - leftover.getCount();
                        budget -= Math.max(0, actuallyMoved);
                        movedAny = movedAny || actuallyMoved > 0;
                        if (!leftover.isEmpty()) {
                            source.insertItem(slot, leftover, false);
                        }
                        if (budget > 0) {
                            ItemStack nextInSlot = source.getStackInSlot(slot);
                            if (nextInSlot.isEmpty()) {
                                break;
                            }
                            simulated = source.extractItem(slot, Math.min(budget, nextInSlot.getCount()), true);
                            if (simulated.isEmpty()) {
                                break;
                            }
                        }
                    }
                }
            }
            if (movedAny) {
                data.rrCursor = (data.rrCursor + 1) % dstCount;
            }
        }
    }

    private void tickFluids(Level level, BlockPos pos, ChannelData data) {
        for (Direction side : DIRECTIONS) {
            if (!data.extractSides[side.get3DDataValue()]) {
                continue;
            }
            if (getSideMode(ConduitType.FLUID, side) != ConduitSideMode.EXTRACT) {
                continue;
            }
            BlockPos srcPos = pos.relative(side);
            if (!level.isLoaded(srcPos)) {
                continue;
            }
            IFluidHandler source = getBlockCap(level, srcPos, ForgeCapabilities.FLUID_HANDLER, side.getOpposite());
            if (source == null) {
                continue;
            }
            List<Endpoint> destinations = findInsertEndpoints(level, pos, ConduitType.FLUID, srcPos);
            if (destinations.isEmpty()) {
                continue;
            }

            long budget = data.tier.getFluidConduitRate();
            int dstCount = destinations.size();
            int startDst = Math.floorMod(data.rrCursor, dstCount);
            boolean movedAny = false;

            int tanks = source.getTanks();
            for (int t = 0; t < tanks && budget > 0L; t++) {
                FluidStack inTank = source.getFluidInTank(t);
                if (inTank.isEmpty() || !matchesFluidFilter(ConduitType.FLUID, side, inTank)) {
                    continue;
                }
                int want = (int) Math.min(Integer.MAX_VALUE, Math.min(budget, inTank.getAmount()));
                if (want <= 0) {
                    continue;
                }
                FluidStack probe = new FluidStack(inTank, want);
                FluidStack simDrained = source.drain(probe, IFluidHandler.FluidAction.SIMULATE);
                if (simDrained.isEmpty()) {
                    continue;
                }

                for (int d = 0; d < dstCount && budget > 0L; d++) {
                    Endpoint ep = destinations.get((startDst + d) % dstCount);
                    IFluidHandler target = getBlockCap(level, ep.targetPos(), ForgeCapabilities.FLUID_HANDLER, ep.accessFace());
                    if (target == null) {
                        continue;
                    }
                    int offerAmt = (int) Math.min(simDrained.getAmount(), budget);
                    FluidStack offer = new FluidStack(simDrained, offerAmt);
                    int simFill = target.fill(offer, IFluidHandler.FluidAction.SIMULATE);
                    if (simFill <= 0) {
                        continue;
                    }
                    FluidStack drained = source.drain(new FluidStack(simDrained, simFill), IFluidHandler.FluidAction.EXECUTE);
                    if (!drained.isEmpty()) {
                        int filled = target.fill(drained, IFluidHandler.FluidAction.EXECUTE);
                        budget -= filled;
                        movedAny = movedAny || filled > 0;
                        if (filled < drained.getAmount()) {
                            source.fill(new FluidStack(drained, drained.getAmount() - filled), IFluidHandler.FluidAction.EXECUTE);
                        }
                        if (budget > 0L) {
                            FluidStack refreshed = source.getFluidInTank(t);
                            if (refreshed.isEmpty()) {
                                break;
                            }
                            simDrained = source.drain(
                                    new FluidStack(refreshed, (int) Math.min(budget, refreshed.getAmount())),
                                    IFluidHandler.FluidAction.SIMULATE
                            );
                            if (simDrained.isEmpty()) {
                                break;
                            }
                        }
                    }
                }
            }
            if (movedAny) {
                data.rrCursor = (data.rrCursor + 1) % dstCount;
            }
        }
    }

    private void tickChemicals(Level level, BlockPos pos, ChannelData data) {
        if (!MekanismChemicalBridge.isAvailable()) {
            return;
        }
        for (Direction side : DIRECTIONS) {
            if (!data.extractSides[side.get3DDataValue()]) {
                continue;
            }
            if (getSideMode(ConduitType.CHEMICAL, side) != ConduitSideMode.EXTRACT) {
                continue;
            }
            BlockPos srcPos = pos.relative(side);
            if (!level.isLoaded(srcPos)) {
                continue;
            }
            List<Endpoint> destinations = findInsertEndpoints(level, pos, ConduitType.CHEMICAL, srcPos);
            if (destinations.isEmpty()) {
                continue;
            }

            long budget = data.tier.getChemicalConduitRate();
            int dstCount = destinations.size();
            int startDst = Math.floorMod(data.rrCursor, dstCount);
            boolean movedAny = false;

            for (int d = 0; d < dstCount && budget > 0L; d++) {
                Endpoint ep = destinations.get((startDst + d) % dstCount);
                long moved = MekanismChemicalBridge.transfer(
                        level, srcPos, side.getOpposite(), ep.targetPos(), ep.accessFace(), budget, null);
                if (moved > 0L) {
                    budget -= moved;
                    movedAny = true;
                }
            }
            if (movedAny) {
                data.rrCursor = (data.rrCursor + 1) % dstCount;
            }
        }
    }

    /**
     * Breadth-first scan through contiguous standalone &amp; bundled conduits containing {@code type},
     * returning all {@link ConduitSideMode#INSERT} endpoints (excluding {@code excludedTarget}).
     */
    public static List<Endpoint> findInsertEndpoints(
            Level level,
            BlockPos startPos,
            ConduitType type,
            @Nullable BlockPos excludedTarget
    ) {
        List<Endpoint> endpoints = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();

        visited.add(startPos);
        queue.add(startPos);

        while (!queue.isEmpty() && visited.size() <= MAX_NETWORK_NODES) {
            BlockPos current = queue.poll();
            if (!level.isLoaded(current)) {
                continue;
            }
            BlockState state = level.getBlockState(current);
            if (!(state.getBlock() instanceof BaseConduitBlock cb)) {
                continue;
            }
            BlockEntity rawBe = level.getBlockEntity(current);
            ConduitBlockEntity cbe = rawBe instanceof ConduitBlockEntity c ? c : null;
            boolean bundled = cbe != null && cbe.isBundled();
            if (bundled) {
                if (!cbe.hasChannel(type)) {
                    continue;
                }
            } else if (cb.getConduitType() != type) {
                continue;
            }
            for (Direction dir : DIRECTIONS) {
                ConduitSideMode mode = bundled
                        ? cbe.getSideMode(type, dir)
                        : state.getValue(BaseConduitBlock.propertyFor(dir));
                BlockPos next = current.relative(dir);
                if (mode == ConduitSideMode.CONNECT) {
                    if (visited.size() < MAX_NETWORK_NODES && visited.add(next)) {
                        queue.add(next);
                    }
                } else if (mode == ConduitSideMode.INSERT) {
                    if ((excludedTarget == null || !next.equals(excludedTarget)) && level.isLoaded(next)) {
                        endpoints.add(new Endpoint(next, dir.getOpposite()));
                    }
                }
            }
        }
        return endpoints;
    }

    // =========================================================================
    // NBT persistence (with seamless legacy single-conduit save loading) + Sync
    // =========================================================================

    private void writeChannelsTag(CompoundTag tag, boolean includeFilters) {
        ListTag list = new ListTag();
        for (Map.Entry<ConduitType, ChannelData> entry : channels.entrySet()) {
            ConduitType type = entry.getKey();
            ChannelData data = entry.getValue();
            CompoundTag chTag = new CompoundTag();
            chTag.putByte("Type", (byte) type.ordinal());
            chTag.putByte("Tier", (byte) data.tier.ordinal());

            int packedModes = 0;
            int extractMask = 0;
            int whitelistMask = 0;
            for (int i = 0; i < 6; i++) {
                packedModes |= ((data.sideModes[i].ordinal() & 0x3) << (i * 2));
                if (data.extractSides[i]) extractMask |= (1 << i);
                if (data.whitelistSides[i]) whitelistMask |= (1 << i);
            }
            chTag.putInt("Modes", packedModes);
            chTag.putInt("ExtractMask", extractMask);
            chTag.putInt("WhitelistMask", whitelistMask);

            if (includeFilters) {
                ListTag sideFilters = new ListTag();
                for (int side = 0; side < 6; side++) {
                    CompoundTag sideTag = new CompoundTag();
                    sideTag.putByte("Side", (byte) side);
                    ListTag slots = new ListTag();
                    for (int s = 0; s < FILTER_SLOTS; s++) {
                        ItemStack st = data.filters[side].get(s);
                        if (!st.isEmpty()) {
                            CompoundTag stTag = new CompoundTag();
                            stTag.putByte("Slot", (byte) s);
                            stTag.put("Item", st.save(new CompoundTag()));
                            slots.add(stTag);
                        }
                    }
                    if (!slots.isEmpty()) {
                        sideTag.put("Slots", slots);
                        sideFilters.add(sideTag);
                    }
                }
                if (!sideFilters.isEmpty()) {
                    chTag.put("Filters", sideFilters);
                }
            }
            list.add(chTag);
        }
        tag.put("Channels", list);
    }

    private void readChannelsTag(CompoundTag tag, boolean readFilters) {
        if (tag.contains("Channels", Tag.TAG_LIST)) {
            ListTag list = tag.getList("Channels", Tag.TAG_COMPOUND);
            EnumMap<ConduitType, ChannelData> rebuilt = new EnumMap<>(ConduitType.class);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag chTag = list.getCompound(i);
                int typeOrd = chTag.getByte("Type");
                int tierOrd = chTag.getByte("Tier");
                if (typeOrd < 0 || typeOrd >= CONDUIT_TYPES.length) {
                    continue;
                }
                ConduitType type = CONDUIT_TYPES[typeOrd];
                AlloyTier tier = (tierOrd >= 0 && tierOrd < ALLOY_TIERS.length) ? ALLOY_TIERS[tierOrd] : primaryDefaultTier;
                ChannelData existing = channels.get(type);
                ChannelData data = (!readFilters && existing != null) ? existing : new ChannelData(tier);
                data.tier = tier;

                int packedModes = chTag.getInt("Modes");
                int extractMask = chTag.getInt("ExtractMask");
                int whitelistMask = chTag.getInt("WhitelistMask");
                for (int s = 0; s < 6; s++) {
                    int modeOrd = (packedModes >> (s * 2)) & 0x3;
                    data.sideModes[s] = modeOrd < SIDE_MODES.length ? SIDE_MODES[modeOrd] : ConduitSideMode.NONE;
                    data.extractSides[s] = (extractMask & (1 << s)) != 0;
                    data.whitelistSides[s] = (whitelistMask & (1 << s)) != 0;
                }

                if (readFilters) {
                    readFiltersInto(chTag, data);
                }
                rebuilt.put(type, data);
            }
            channels.clear();
            channels.putAll(rebuilt);
            if (channels.isEmpty()) {
                channels.put(primaryType, new ChannelData(primaryDefaultTier));
            }
        } else {
            // Legacy v1.0.0–v1.1.0 single-conduit save migration
            ChannelData primary = new ChannelData(primaryDefaultTier);
            int extractMask = tag.getInt("ExtractMask");
            int whitelistMask = tag.getInt("WhitelistMask");
            BlockState liveState = level != null ? level.getBlockState(worldPosition) : getBlockState();
            for (int i = 0; i < 6; i++) {
                primary.extractSides[i] = (extractMask & (1 << i)) != 0;
                primary.whitelistSides[i] = (whitelistMask & (1 << i)) != 0;
                if (liveState.getBlock() instanceof BaseConduitBlock) {
                    primary.sideModes[i] = liveState.getValue(BaseConduitBlock.propertyFor(Direction.from3DDataValue(i)));
                }
            }
            readFiltersInto(tag, primary);
            channels.clear();
            channels.put(primaryType, primary);
        }
        invalidateBundleShape();
        rebuildEnergyProxies();
    }

    private static void readFiltersInto(CompoundTag tag, ChannelData data) {
        for (int s = 0; s < 6; s++) {
            for (int i = 0; i < FILTER_SLOTS; i++) {
                data.filters[s].set(i, ItemStack.EMPTY);
            }
        }
        ListTag sideFilters = tag.getList("Filters", Tag.TAG_COMPOUND);
        for (int i = 0; i < sideFilters.size(); i++) {
            CompoundTag sideTag = sideFilters.getCompound(i);
            int side = sideTag.getByte("Side");
            if (side < 0 || side >= 6) {
                continue;
            }
            ListTag slots = sideTag.getList("Slots", Tag.TAG_COMPOUND);
            for (int j = 0; j < slots.size(); j++) {
                CompoundTag stTag = slots.getCompound(j);
                int slot = stTag.getByte("Slot");
                if (slot >= 0 && slot < FILTER_SLOTS && stTag.contains("Item")) {
                    ItemStack parsed = ItemStack.of(stTag.getCompound("Item"));
                    data.filters[side].set(slot, parsed.isEmpty() ? ItemStack.EMPTY : parsed.copyWithCount(1));
                }
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeChannelsTag(tag, true);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readChannelsTag(tag, true);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        writeChannelsTag(tag, false);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        readChannelsTag(tag, false);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        CompoundTag tag = pkt.getTag();
        if (tag != null) {
            readChannelsTag(tag, false);
        }
    }
}
