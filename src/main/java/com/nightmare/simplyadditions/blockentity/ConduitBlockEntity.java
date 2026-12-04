package com.nightmare.simplyadditions.blockentity;

import com.nightmare.simplyadditions.block.BaseConduitBlock;
import com.nightmare.simplyadditions.compat.MekanismChemicalBridge;
import com.nightmare.simplyadditions.energy.LongEnergyStorage;
import com.nightmare.simplyadditions.menu.ConduitFilterMenu;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.util.AlloyTier;
import com.nightmare.simplyadditions.util.ConduitSideMode;
import com.nightmare.simplyadditions.util.ConduitType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * High-speed Supercharged Conduit BlockEntity handling Energy, Item, Fluid, and Mekanism Chemical transfer.
 * <ul>
 *     <li>Uses BFS traversal across contiguous conduits of the same {@link ConduitType} (up to {@value #MAX_NETWORK_NODES}).</li>
 *     <li>Each {@code EXTRACT} side stores its own 9-slot ghost filter and Blacklist/Whitelist mode.</li>
 *     <li>All Energy and Chemical throughput math uses 64-bit {@code long} to prevent {@code int} overflow on Tier 3.</li>
 * </ul>
 */
public class ConduitBlockEntity extends BlockEntity {
    public static final int FILTER_SLOTS = 9;
    private static final int MAX_NETWORK_NODES = 512;
    private static final Direction[] DIRECTIONS = Direction.values();

    private final ConduitType conduitType;
    private final AlloyTier tier;

    private final boolean[] extractSides = new boolean[6];
    private final boolean[] whitelistSides = new boolean[6]; // false = Blacklist (default), true = Whitelist
    private final NonNullList<ItemStack>[] filters;

    private int tickCounter = 0;
    private int rrCursor = 0;
    private boolean isRouting = false;

    public record Endpoint(BlockPos targetPos, Direction accessFace) {
    }

    @SuppressWarnings("unchecked")
    public ConduitBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONDUIT.get(), pos, state);
        if (state.getBlock() instanceof BaseConduitBlock block) {
            this.conduitType = block.getConduitType();
            this.tier = block.getTier();
        } else {
            this.conduitType = ConduitType.ENERGY;
            this.tier = AlloyTier.FERRO_FLUX;
        }
        this.filters = new NonNullList[6];
        for (int i = 0; i < 6; i++) {
            this.filters[i] = NonNullList.withSize(FILTER_SLOTS, ItemStack.EMPTY);
        }
    }

    public ConduitType getConduitType() {
        return conduitType;
    }

    public AlloyTier getTier() {
        return tier;
    }

    public boolean isExtractSide(Direction dir) {
        return extractSides[dir.get3DDataValue()];
    }

    public void setExtractSide(Direction dir, boolean extract) {
        int idx = dir.get3DDataValue();
        if (extractSides[idx] != extract) {
            extractSides[idx] = extract;
            setChanged();
        }
    }

    public boolean isWhitelist(Direction dir) {
        return whitelistSides[dir.get3DDataValue()];
    }

    public void setWhitelist(Direction dir, boolean whitelist) {
        int idx = dir.get3DDataValue();
        if (whitelistSides[idx] != whitelist) {
            whitelistSides[idx] = whitelist;
            setChanged();
        }
    }

    public void toggleWhitelist(Direction dir) {
        setWhitelist(dir, !isWhitelist(dir));
    }

    public ItemStack getFilterSlot(Direction dir, int slot) {
        if (slot < 0 || slot >= FILTER_SLOTS) {
            return ItemStack.EMPTY;
        }
        return filters[dir.get3DDataValue()].get(slot);
    }

    public void setFilterSlot(Direction dir, int slot, ItemStack stack) {
        if (slot < 0 || slot >= FILTER_SLOTS) {
            return;
        }
        ItemStack ghost = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        filters[dir.get3DDataValue()].set(slot, ghost);
        setChanged();
    }

    public void clearFilter(Direction dir) {
        NonNullList<ItemStack> list = filters[dir.get3DDataValue()];
        for (int i = 0; i < FILTER_SLOTS; i++) {
            list.set(i, ItemStack.EMPTY);
        }
        setChanged();
    }

    public NonNullList<ItemStack> getFilterList(Direction dir) {
        return filters[dir.get3DDataValue()];
    }

    /**
     * Checks whether {@code candidate} passes the Blacklist/Whitelist filter for {@code side}.
     */
    public boolean matchesItemFilter(Direction side, ItemStack candidate) {
        if (candidate.isEmpty()) {
            return false;
        }
        NonNullList<ItemStack> list = filters[side.get3DDataValue()];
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
        boolean whitelist = isWhitelist(side);
        if (!hasEntries) {
            // Empty blacklist allows everything; empty whitelist blocks everything
            return !whitelist;
        }
        return whitelist ? matched : !matched;
    }

    /**
     * Checks whether {@code candidate} fluid passes the 9-slot filter (drop filled buckets/tanks into filter slots).
     */
    public boolean matchesFluidFilter(Direction side, FluidStack candidate) {
        if (candidate.isEmpty()) {
            return false;
        }
        NonNullList<ItemStack> list = filters[side.get3DDataValue()];
        boolean hasEntries = false;
        boolean matched = false;
        for (ItemStack f : list) {
            if (f.isEmpty()) {
                continue;
            }
            IFluidHandlerItem fluidItem = f.getCapability(Capabilities.FluidHandler.ITEM);
            if (fluidItem == null) {
                continue;
            }
            for (int t = 0; t < fluidItem.getTanks(); t++) {
                FluidStack fs = fluidItem.getFluidInTank(t);
                if (!fs.isEmpty()) {
                    hasEntries = true;
                    if (FluidStack.isSameFluid(fs, candidate)) {
                        matched = true;
                        break;
                    }
                }
            }
            if (matched) {
                break;
            }
        }
        boolean whitelist = isWhitelist(side);
        if (!hasEntries) {
            return !whitelist;
        }
        return whitelist ? matched : !matched;
    }

    public void openFilterMenu(Player player, Direction side) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        Component title = getBlockState().getBlock().getName();
        serverPlayer.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return title;
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player p) {
                return new ConduitFilterMenu(containerId, playerInventory, ConduitBlockEntity.this, side);
            }
        }, buf -> {
            buf.writeBlockPos(worldPosition);
            buf.writeVarInt(side.get3DDataValue());
        });
    }

    /**
     * Exposes a direct-routing {@link IEnergyStorage} receiver proxy on {@link ConduitType#ENERGY} conduits
     * so auto-pushing generators (Solar Panels, Coal Generators, Energy Cells) push straight into the network.
     */
    @Nullable
    public IEnergyStorage getEnergyReceiverProxy(@Nullable Direction incomingSide) {
        if (conduitType != ConduitType.ENERGY || incomingSide == null) {
            return null;
        }
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                if (toReceive <= 0 || level == null || level.isClientSide || isRouting) {
                    return 0;
                }
                long capped = Math.min(toReceive, tier.getEnergyConduitRate());
                BlockPos sourcePos = worldPosition.relative(incomingSide);
                isRouting = true;
                try {
                    List<Endpoint> destinations = findInsertEndpoints(level, worldPosition, conduitType, sourcePos);
                    if (destinations.isEmpty()) {
                        return 0;
                    }
                    long remaining = capped;
                    int count = destinations.size();
                    int start = Math.floorMod(rrCursor, count);
                    for (int i = 0; i < count && remaining > 0L; i++) {
                        Endpoint ep = destinations.get((start + i) % count);
                        IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, ep.targetPos(), ep.accessFace());
                        if (target == null || !target.canReceive()) {
                            continue;
                        }
                        int offer = (int) Math.min(Integer.MAX_VALUE, remaining);
                        int accepted = target.receiveEnergy(offer, simulate);
                        remaining -= accepted;
                    }
                    if (!simulate && remaining < capped) {
                        rrCursor = (rrCursor + 1) % count;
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
                return (int) Math.min(Integer.MAX_VALUE, tier.getEnergyConduitRate());
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return true;
            }
        };
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ConduitBlockEntity be) {
        be.tickCounter++;

        boolean anyExtract = false;
        for (int i = 0; i < 6; i++) {
            if (be.extractSides[i]) {
                anyExtract = true;
                break;
            }
        }
        if (!anyExtract) {
            return;
        }

        switch (be.conduitType) {
            case ENERGY -> be.tickEnergy(level, pos, state);
            case ITEM -> {
                int interval = be.tier.getItemConduitInterval();
                if (interval <= 1 || (be.tickCounter % interval) == 0) {
                    be.tickItems(level, pos, state);
                }
            }
            case FLUID -> be.tickFluids(level, pos, state);
            case CHEMICAL -> be.tickChemicals(level, pos, state);
        }
    }

    private void tickEnergy(Level level, BlockPos pos, BlockState state) {
        if (isRouting) {
            return;
        }
        isRouting = true;
        try {
            for (Direction side : DIRECTIONS) {
                if (!extractSides[side.get3DDataValue()]) {
                    continue;
                }
                if (state.getValue(BaseConduitBlock.propertyFor(side)) != ConduitSideMode.EXTRACT) {
                    continue;
                }
                BlockPos srcPos = pos.relative(side);
                if (!level.isLoaded(srcPos)) {
                    continue;
                }
                IEnergyStorage source = level.getCapability(Capabilities.EnergyStorage.BLOCK, srcPos, side.getOpposite());
                if (source == null || !source.canExtract()) {
                    continue;
                }
                List<Endpoint> destinations = findInsertEndpoints(level, pos, ConduitType.ENERGY, srcPos);
                if (destinations.isEmpty()) {
                    continue;
                }

                long budget = tier.getEnergyConduitRate();
                int count = destinations.size();
                int start = Math.floorMod(rrCursor, count);
                boolean movedAny = false;

                for (int i = 0; i < count && budget > 0L; i++) {
                    Endpoint ep = destinations.get((start + i) % count);
                    IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, ep.targetPos(), ep.accessFace());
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
                    rrCursor = (rrCursor + 1) % count;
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
        // Fast overflow-safe 64-bit path when moving directly between LongEnergyStorage cells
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

    private void tickItems(Level level, BlockPos pos, BlockState state) {
        for (Direction side : DIRECTIONS) {
            if (!extractSides[side.get3DDataValue()]) {
                continue;
            }
            if (state.getValue(BaseConduitBlock.propertyFor(side)) != ConduitSideMode.EXTRACT) {
                continue;
            }
            BlockPos srcPos = pos.relative(side);
            if (!level.isLoaded(srcPos)) {
                continue;
            }
            IItemHandler source = level.getCapability(Capabilities.ItemHandler.BLOCK, srcPos, side.getOpposite());
            if (source == null) {
                continue;
            }
            List<Endpoint> destinations = findInsertEndpoints(level, pos, ConduitType.ITEM, srcPos);
            if (destinations.isEmpty()) {
                continue;
            }

            int budget = tier.getItemConduitBatch(); // 64 (T1/T2) or 1024 (T3: 16 stacks/tick!)
            int dstCount = destinations.size();
            int startDst = Math.floorMod(rrCursor, dstCount);
            boolean movedAny = false;

            int srcSlots = source.getSlots();
            for (int slot = 0; slot < srcSlots && budget > 0; slot++) {
                ItemStack inSlot = source.getStackInSlot(slot);
                if (inSlot.isEmpty() || !matchesItemFilter(side, inSlot)) {
                    continue;
                }
                int want = Math.min(budget, inSlot.getCount());
                ItemStack simulated = source.extractItem(slot, want, true);
                if (simulated.isEmpty()) {
                    continue;
                }

                for (int d = 0; d < dstCount && budget > 0; d++) {
                    Endpoint ep = destinations.get((startDst + d) % dstCount);
                    IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, ep.targetPos(), ep.accessFace());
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
                        // Refresh simulated stack if more remains in the same slot (e.g. deep storage drawers > 64)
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
                rrCursor = (rrCursor + 1) % dstCount;
            }
        }
    }

    private void tickFluids(Level level, BlockPos pos, BlockState state) {
        for (Direction side : DIRECTIONS) {
            if (!extractSides[side.get3DDataValue()]) {
                continue;
            }
            if (state.getValue(BaseConduitBlock.propertyFor(side)) != ConduitSideMode.EXTRACT) {
                continue;
            }
            BlockPos srcPos = pos.relative(side);
            if (!level.isLoaded(srcPos)) {
                continue;
            }
            IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, srcPos, side.getOpposite());
            if (source == null) {
                continue;
            }
            List<Endpoint> destinations = findInsertEndpoints(level, pos, ConduitType.FLUID, srcPos);
            if (destinations.isEmpty()) {
                continue;
            }

            long budget = tier.getFluidConduitRate(); // 16,000 | 256,000 | Integer.MAX_VALUE
            int dstCount = destinations.size();
            int startDst = Math.floorMod(rrCursor, dstCount);
            boolean movedAny = false;

            int tanks = source.getTanks();
            for (int t = 0; t < tanks && budget > 0L; t++) {
                FluidStack inTank = source.getFluidInTank(t);
                if (inTank.isEmpty() || !matchesFluidFilter(side, inTank)) {
                    continue;
                }
                int want = (int) Math.min(Integer.MAX_VALUE, Math.min(budget, inTank.getAmount()));
                if (want <= 0) {
                    continue;
                }
                FluidStack probe = inTank.copyWithAmount(want);
                FluidStack simDrained = source.drain(probe, IFluidHandler.FluidAction.SIMULATE);
                if (simDrained.isEmpty()) {
                    continue;
                }

                for (int d = 0; d < dstCount && budget > 0L; d++) {
                    Endpoint ep = destinations.get((startDst + d) % dstCount);
                    IFluidHandler target = level.getCapability(Capabilities.FluidHandler.BLOCK, ep.targetPos(), ep.accessFace());
                    if (target == null) {
                        continue;
                    }
                    int offerAmt = (int) Math.min(simDrained.getAmount(), budget);
                    FluidStack offer = simDrained.copyWithAmount(offerAmt);
                    int simFill = target.fill(offer, IFluidHandler.FluidAction.SIMULATE);
                    if (simFill <= 0) {
                        continue;
                    }
                    FluidStack drained = source.drain(simDrained.copyWithAmount(simFill), IFluidHandler.FluidAction.EXECUTE);
                    if (!drained.isEmpty()) {
                        int filled = target.fill(drained, IFluidHandler.FluidAction.EXECUTE);
                        budget -= filled;
                        movedAny = movedAny || filled > 0;
                        if (filled < drained.getAmount()) {
                            source.fill(drained.copyWithAmount(drained.getAmount() - filled), IFluidHandler.FluidAction.EXECUTE);
                        }
                        if (budget > 0L) {
                            FluidStack refreshed = source.getFluidInTank(t);
                            if (refreshed.isEmpty()) {
                                break;
                            }
                            simDrained = source.drain(
                                    refreshed.copyWithAmount((int) Math.min(budget, refreshed.getAmount())),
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
                rrCursor = (rrCursor + 1) % dstCount;
            }
        }
    }

    private void tickChemicals(Level level, BlockPos pos, BlockState state) {
        if (!MekanismChemicalBridge.isAvailable()) {
            return;
        }
        for (Direction side : DIRECTIONS) {
            if (!extractSides[side.get3DDataValue()]) {
                continue;
            }
            if (state.getValue(BaseConduitBlock.propertyFor(side)) != ConduitSideMode.EXTRACT) {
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

            long budget = tier.getChemicalConduitRate(); // 16,000 | 256,000 | Integer.MAX_VALUE
            int dstCount = destinations.size();
            int startDst = Math.floorMod(rrCursor, dstCount);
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
                rrCursor = (rrCursor + 1) % dstCount;
            }
        }
    }

    /**
     * Breadth-first scan through contiguous conduits of matching {@link ConduitType}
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
            if (!(state.getBlock() instanceof BaseConduitBlock cb) || cb.getConduitType() != type) {
                continue;
            }
            for (Direction dir : DIRECTIONS) {
                ConduitSideMode mode = state.getValue(BaseConduitBlock.propertyFor(dir));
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

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        int extractMask = 0;
        int whitelistMask = 0;
        for (int i = 0; i < 6; i++) {
            if (extractSides[i]) extractMask |= (1 << i);
            if (whitelistSides[i]) whitelistMask |= (1 << i);
        }
        tag.putInt("ExtractMask", extractMask);
        tag.putInt("WhitelistMask", whitelistMask);

        ListTag sideFilters = new ListTag();
        for (int side = 0; side < 6; side++) {
            CompoundTag sideTag = new CompoundTag();
            sideTag.putByte("Side", (byte) side);
            ListTag slots = new ListTag();
            for (int s = 0; s < FILTER_SLOTS; s++) {
                ItemStack st = filters[side].get(s);
                if (!st.isEmpty()) {
                    CompoundTag stTag = new CompoundTag();
                    stTag.putByte("Slot", (byte) s);
                    stTag.put("Item", st.save(registries));
                    slots.add(stTag);
                }
            }
            if (!slots.isEmpty()) {
                sideTag.put("Slots", slots);
                sideFilters.add(sideTag);
            }
        }
        tag.put("Filters", sideFilters);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int extractMask = tag.getInt("ExtractMask");
        int whitelistMask = tag.getInt("WhitelistMask");
        for (int i = 0; i < 6; i++) {
            extractSides[i] = (extractMask & (1 << i)) != 0;
            whitelistSides[i] = (whitelistMask & (1 << i)) != 0;
            for (int s = 0; s < FILTER_SLOTS; s++) {
                filters[i].set(s, ItemStack.EMPTY);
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
                    ItemStack parsed = ItemStack.parseOptional(registries, stTag.getCompound("Item"));
                    filters[side].set(slot, parsed.isEmpty() ? ItemStack.EMPTY : parsed.copyWithCount(1));
                }
            }
        }
    }
}
