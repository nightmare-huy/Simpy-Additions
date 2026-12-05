package com.nightmare.simplyadditions.blockentity;

import com.nightmare.simplyadditions.block.EnergyCellBlock;
import com.nightmare.simplyadditions.energy.LongEnergyStorage;
import com.nightmare.simplyadditions.menu.DataSyncHelper;
import com.nightmare.simplyadditions.menu.EnergyCellMenu;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.registry.ModDataComponents;
import com.nightmare.simplyadditions.util.AlloyTier;
import com.nightmare.simplyadditions.util.SideIoMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;

/**
 * BlockEntity for Energy Storage Cells (64-bit {@code long} energy buffer up to 2,000,000,000 FE).
 * <p>
 * Features per-side {@link SideIoMode} configuration ({@code INPUT} / {@code OUTPUT} / {@code DISABLED}),
 * high-speed round-robin auto-push out of {@code OUTPUT} faces, and automatic persistence into
 * NeoForge 1.21.1 {@code DataComponents} when broken or picked up.
 */
public class EnergyCellBlockEntity extends BlockEntity implements MenuProvider {
    public static final int DATA_ENERGY_BASE = 0;   // 4 shorts (0..3)
    public static final int DATA_CAPACITY_BASE = 4; // 4 shorts (4..7)
    public static final int DATA_SIDE_MASK = 8;     // 12-bit packed mask (2 bits per Direction)
    public static final int DATA_FACING = 9;        // Direction.get3DDataValue()
    public static final int DATA_COUNT = 10;

    private static final Direction[] ALL_DIRECTIONS = Direction.values();

    private final AlloyTier tier;
    private final LongEnergyStorage energyStorage;
    private final EnumMap<Direction, SideIoMode> sideModes = new EnumMap<>(Direction.class);
    private LazyOptional<IEnergyStorage> lazyNullEnergy = LazyOptional.empty();
    @SuppressWarnings("unchecked")
    private final LazyOptional<IEnergyStorage>[] lazySideEnergy = new LazyOptional[6];
    private int pushCursor = 0;

    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= DATA_ENERGY_BASE && index < DATA_ENERGY_BASE + 4) {
                return DataSyncHelper.longWord(energyStorage.getEnergyStoredLong(), index - DATA_ENERGY_BASE);
            }
            if (index >= DATA_CAPACITY_BASE && index < DATA_CAPACITY_BASE + 4) {
                return DataSyncHelper.longWord(energyStorage.getMaxEnergyStoredLong(), index - DATA_CAPACITY_BASE);
            }
            if (index == DATA_SIDE_MASK) {
                return packSideModes();
            }
            if (index == DATA_FACING) {
                return getBlockState().getValue(EnergyCellBlock.FACING).get3DDataValue();
            }
            return 0;
        }

        @Override
        public void set(int index, int value) {
            if (index >= DATA_ENERGY_BASE && index < DATA_ENERGY_BASE + 4) {
                long updated = DataSyncHelper.setLongWord(energyStorage.getEnergyStoredLong(), index - DATA_ENERGY_BASE, value);
                energyStorage.setEnergyLong(updated);
            } else if (index == DATA_SIDE_MASK) {
                unpackSideModes(value);
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public EnergyCellBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_CELL.get(), pos, state);
        this.tier = state.getBlock() instanceof EnergyCellBlock cell ? cell.getTier() : AlloyTier.FERRO_FLUX;
        this.energyStorage = new LongEnergyStorage(
                tier.getCellCapacity(),
                tier.getCellTransferRate(),
                tier.getCellTransferRate(),
                this::setChanged
        );
        // Sensible default: top & horizontal sides INPUT, bottom OUTPUT
        for (Direction dir : ALL_DIRECTIONS) {
            sideModes.put(dir, dir == Direction.DOWN ? SideIoMode.OUTPUT : SideIoMode.INPUT);
        }
        rebuildCaps();
    }

    private void rebuildCaps() {
        this.lazyNullEnergy = LazyOptional.of(() -> this.energyStorage);
        for (Direction dir : ALL_DIRECTIONS) {
            int idx = dir.get3DDataValue();
            IEnergyStorage view = energyStorage.viewForMode(getSideMode(dir));
            this.lazySideEnergy[idx] = view != null ? LazyOptional.of(() -> view) : LazyOptional.empty();
        }
    }

    private void rebuildSideCap(Direction side) {
        int idx = side.get3DDataValue();
        if (this.lazySideEnergy[idx] != null) {
            this.lazySideEnergy[idx].invalidate();
        }
        IEnergyStorage view = energyStorage.viewForMode(getSideMode(side));
        this.lazySideEnergy[idx] = view != null ? LazyOptional.of(() -> view) : LazyOptional.empty();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EnergyCellBlockEntity be) {
        long stored = be.energyStorage.getEnergyStoredLong();
        if (stored <= 0L) {
            return;
        }
        long budget = Math.min(stored, be.tier.getCellTransferRate());
        int start = be.pushCursor % ALL_DIRECTIONS.length;
        be.pushCursor = (be.pushCursor + 1) % ALL_DIRECTIONS.length;

        for (int i = 0; i < ALL_DIRECTIONS.length && budget > 0L; i++) {
            Direction side = ALL_DIRECTIONS[(start + i) % ALL_DIRECTIONS.length];
            if (!be.getSideMode(side).allowsOutput()) {
                continue;
            }
            BlockPos neighborPos = pos.relative(side);
            if (!level.isLoaded(neighborPos)) {
                continue;
            }
            BlockEntity neighborBe = level.getBlockEntity(neighborPos);
            if (neighborBe == null) {
                continue;
            }
            IEnergyStorage target = neighborBe.getCapability(ForgeCapabilities.ENERGY, side.getOpposite()).orElse(null);
            if (target == null || !target.canReceive()) {
                continue;
            }

            long moved;
            if (target instanceof LongEnergyStorage.SidedView view) {
                long sim = view.getDelegate().receiveEnergyLong(budget, true);
                if (sim > 0L) {
                    long pulled = be.energyStorage.extractEnergyLong(sim, false);
                    moved = view.getDelegate().receiveEnergyLong(pulled, false);
                } else {
                    moved = 0L;
                }
            } else {
                int toSend = (int) Math.min(Integer.MAX_VALUE, budget);
                int sim = target.receiveEnergy(toSend, true);
                if (sim > 0) {
                    int pulled = (int) be.energyStorage.extractEnergyLong(sim, false);
                    moved = target.receiveEnergy(pulled, false);
                } else {
                    moved = 0L;
                }
            }
            budget -= moved;
        }
    }

    public AlloyTier getTier() {
        return tier;
    }

    public LongEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    @Nullable
    public IEnergyStorage getEnergyCapability(@Nullable Direction side) {
        if (side == null) {
            return energyStorage;
        }
        return energyStorage.viewForMode(getSideMode(side));
    }

    public SideIoMode getSideMode(Direction side) {
        return sideModes.getOrDefault(side, SideIoMode.DISABLED);
    }

    public void setSideMode(Direction side, SideIoMode mode) {
        SideIoMode prev = sideModes.put(side, mode);
        if (prev != mode) {
            rebuildSideCap(side);
            setChanged();
            if (level != null && !level.isClientSide) {
                level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            }
        }
    }

    public void cycleSideMode(Direction side) {
        setSideMode(side, getSideMode(side).next());
    }

    public int packSideModes() {
        int mask = 0;
        for (Direction dir : ALL_DIRECTIONS) {
            int shift = dir.get3DDataValue() * 2;
            mask |= (getSideMode(dir).getIndex() & 0x3) << shift;
        }
        return mask;
    }

    public void unpackSideModes(int mask) {
        for (Direction dir : ALL_DIRECTIONS) {
            int shift = dir.get3DDataValue() * 2;
            int idx = (mask >>> shift) & 0x3;
            sideModes.put(dir, SideIoMode.byIndex(idx));
            rebuildSideCap(dir);
        }
    }

    /**
     * Builds an {@link ItemStack} copy of this Energy Cell containing its current 64-bit FE
     * and 6-side I/O configuration as ItemStack NBT.
     */
    public ItemStack createItemStackWithComponents() {
        ItemStack stack = new ItemStack(getBlockState().getBlock().asItem());
        ModDataComponents.setStoredEnergy(stack, energyStorage.getEnergyStoredLong());
        ModDataComponents.setSideConfig(stack, packSideModes());
        return stack;
    }

    /**
     * Restores stored 64-bit FE and 6-side I/O configuration from a placed {@link ItemStack}'s NBT.
     */
    public void loadFromItemStack(ItemStack stack) {
        long stored = ModDataComponents.getStoredEnergy(stack);
        if (stored > 0L) {
            energyStorage.setEnergyLong(stored);
        }
        Integer mask = ModDataComponents.getSideConfig(stack);
        if (mask != null) {
            unpackSideModes(mask);
        }
        setChanged();
        if (level != null && !level.isClientSide) {
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY) {
            if (side == null) {
                return lazyNullEnergy.cast();
            }
            LazyOptional<IEnergyStorage> opt = lazySideEnergy[side.get3DDataValue()];
            return opt != null ? opt.cast() : LazyOptional.empty();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyNullEnergy.invalidate();
        for (int i = 0; i < 6; i++) {
            if (lazySideEnergy[i] != null) {
                lazySideEnergy[i].invalidate();
            }
        }
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        rebuildCaps();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        energyStorage.saveToTag(tag, "Energy");
        tag.putInt("SideConfig", packSideModes());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energyStorage.loadFromTag(tag, "Energy");
        if (tag.contains("SideConfig")) {
            unpackSideModes(tag.getInt("SideConfig"));
        }
    }

    public ContainerData getContainerData() {
        return containerData;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new EnergyCellMenu(containerId, playerInventory, this, containerData);
    }
}
