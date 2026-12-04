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
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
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
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, neighborPos, side.getOpposite());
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
            setChanged();
            if (level != null && !level.isClientSide) {
                level.invalidateCapabilities(worldPosition);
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
        }
    }

    /**
     * Builds an {@link ItemStack} copy of this Energy Cell containing its current 64-bit FE
     * and 6-side I/O configuration as NeoForge 1.21.1 {@code DataComponents}.
     */
    public ItemStack createItemStackWithComponents() {
        ItemStack stack = new ItemStack(getBlockState().getBlock().asItem());
        if (energyStorage.getEnergyStoredLong() > 0L) {
            stack.set(ModDataComponents.STORED_ENERGY.get(), energyStorage.getEnergyStoredLong());
        }
        stack.set(ModDataComponents.SIDE_CONFIG.get(), packSideModes());
        return stack;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (energyStorage.getEnergyStoredLong() > 0L) {
            components.set(ModDataComponents.STORED_ENERGY.get(), energyStorage.getEnergyStoredLong());
        }
        components.set(ModDataComponents.SIDE_CONFIG.get(), packSideModes());
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        Long stored = componentInput.get(ModDataComponents.STORED_ENERGY.get());
        if (stored != null) {
            energyStorage.setEnergyLong(stored);
        }
        Integer mask = componentInput.get(ModDataComponents.SIDE_CONFIG.get());
        if (mask != null) {
            unpackSideModes(mask);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        energyStorage.saveToTag(tag, "Energy");
        tag.putInt("SideConfig", packSideModes());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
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
