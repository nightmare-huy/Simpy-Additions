package com.nightmare.simplyadditions.blockentity;

import com.nightmare.simplyadditions.block.SolarPanelBlock;
import com.nightmare.simplyadditions.energy.EnergyPushHelper;
import com.nightmare.simplyadditions.energy.ModEnergyStorage;
import com.nightmare.simplyadditions.menu.DataSyncHelper;
import com.nightmare.simplyadditions.menu.SolarPanelMenu;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * BlockEntity for all 5 tiers of Solar Panels.
 * <p>
 * Generates FE during clear daytime with an unobstructed view of the sky
 * ({@code level.isDay() && !level.isRaining() && level.canSeeSky(pos.above())}),
 * and auto-pushes energy downward and to all 4 horizontal sides.
 */
public class SolarPanelBlockEntity extends BlockEntity implements MenuProvider {
    public static final int DATA_COUNT = 7;
    public static final int DATA_ENERGY_LOW = 0;
    public static final int DATA_ENERGY_HIGH = 1;
    public static final int DATA_CAPACITY_LOW = 2;
    public static final int DATA_CAPACITY_HIGH = 3;
    public static final int DATA_OUTPUT_LOW = 4;
    public static final int DATA_OUTPUT_HIGH = 5;
    public static final int DATA_STATUS = 6;

    private static final String TAG_ENERGY = "Energy";

    public enum SolarStatus {
        ACTIVE("active"),
        BLOCKED("blocked"),
        NIGHT("night"),
        RAINING("raining"),
        NO_SKYLIGHT("no_skylight");

        private static final SolarStatus[] VALUES = values();
        private final String key;

        SolarStatus(String key) {
            this.key = key;
        }

        public String getKey() {
            return key;
        }

        public static SolarStatus byOrdinal(int ordinal) {
            if (ordinal < 0 || ordinal >= VALUES.length) {
                return BLOCKED;
            }
            return VALUES[ordinal];
        }
    }

    private final MachineTier tier;
    private final ModEnergyStorage energyStorage;
    private LazyOptional<IEnergyStorage> lazyEnergy;

    private SolarStatus status = SolarStatus.BLOCKED;
    private int currentOutput = 0;

    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ENERGY_LOW -> DataSyncHelper.lowBits(energyStorage.getEnergyStored());
                case DATA_ENERGY_HIGH -> DataSyncHelper.highBits(energyStorage.getEnergyStored());
                case DATA_CAPACITY_LOW -> DataSyncHelper.lowBits(energyStorage.getMaxEnergyStored());
                case DATA_CAPACITY_HIGH -> DataSyncHelper.highBits(energyStorage.getMaxEnergyStored());
                case DATA_OUTPUT_LOW -> DataSyncHelper.lowBits(currentOutput);
                case DATA_OUTPUT_HIGH -> DataSyncHelper.highBits(currentOutput);
                case DATA_STATUS -> status.ordinal();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Synced server -> client through SimpleContainerData inside SolarPanelMenu
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLAR_PANEL.get(), pos, state);
        this.tier = resolveTier(state);
        this.energyStorage = new ModEnergyStorage(
                this.tier.getSolarCapacity(),
                0,
                this.tier.getSolarMaxExtract(),
                this::setChanged
        );
        this.lazyEnergy = LazyOptional.of(() -> this.energyStorage);
    }

    private static MachineTier resolveTier(BlockState state) {
        if (state.getBlock() instanceof SolarPanelBlock block) {
            return block.getTier();
        }
        return MachineTier.BASIC;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SolarPanelBlockEntity be) {
        SolarStatus evaluated = evaluateStatus(level, pos);
        be.status = evaluated;

        if (evaluated == SolarStatus.ACTIVE) {
            int output = be.tier.getSolarFePerTick();
            be.currentOutput = output;
            be.energyStorage.addEnergy(output);
        } else {
            be.currentOutput = 0;
        }

        // Auto-push energy downward and to all 4 horizontal sides
        EnergyPushHelper.pushEnergy(level, pos, be.energyStorage, EnergyPushHelper.SOLAR_OUTPUT_SIDES);
    }

    private static SolarStatus evaluateStatus(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight()) {
            return SolarStatus.NO_SKYLIGHT;
        }
        if (!hasClearSky(level, pos)) {
            return SolarStatus.BLOCKED;
        }
        if (!level.isDay()) {
            return SolarStatus.NIGHT;
        }
        if (level.isRaining()) {
            return SolarStatus.RAINING;
        }
        return SolarStatus.ACTIVE;
    }

    private static boolean hasClearSky(Level level, BlockPos pos) {
        BlockPos above = pos.above();
        if (level.canSeeSky(above)) {
            return true;
        }
        // Fallback for freshly generated chunks / headless 1.20.1 GameTestServer where async sky light
        // has not flushed yet even though WORLD_SURFACE confirms no non-air blocks exist above.
        int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE, above.getX(), above.getZ());
        return topY <= above.getY();
    }

    // --- Accessors ---

    public MachineTier getTier() {
        return tier;
    }

    public ModEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public ContainerData getContainerData() {
        return containerData;
    }

    public SolarStatus getStatus() {
        return status;
    }

    public int getCurrentOutput() {
        return currentOutput;
    }

    // --- Forge Capabilities ---

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY && side != Direction.UP) {
            return lazyEnergy.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyEnergy.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        this.lazyEnergy = LazyOptional.of(() -> this.energyStorage);
    }

    // --- NBT Persistence ---

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        energyStorage.saveToTag(tag, TAG_ENERGY);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energyStorage.loadFromTag(tag, TAG_ENERGY);
    }

    // --- MenuProvider ---

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new SolarPanelMenu(containerId, playerInventory, this, this.containerData);
    }
}
