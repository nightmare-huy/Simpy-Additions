package com.nightmare.simplyadditions.blockentity;

import com.nightmare.simplyadditions.block.CoalGeneratorBlock;
import com.nightmare.simplyadditions.energy.EnergyPushHelper;
import com.nightmare.simplyadditions.energy.ModEnergyStorage;
import com.nightmare.simplyadditions.menu.CoalGeneratorMenu;
import com.nightmare.simplyadditions.menu.DataSyncHelper;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * BlockEntity for all 5 tiers of Coal Generators.
 * <p>
 * Burns any solid fuel ({@link ItemStack#getBurnTime(RecipeType)} with {@link RecipeType#SMELTING}),
 * scales burn duration by the tier's efficiency multiplier, and auto-pushes FE to all 6 neighbors.
 */
public class CoalGeneratorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int FUEL_SLOT = 0;
    public static final int DATA_COUNT = 8;
    public static final int DATA_ENERGY_LOW = 0;
    public static final int DATA_ENERGY_HIGH = 1;
    public static final int DATA_CAPACITY_LOW = 2;
    public static final int DATA_CAPACITY_HIGH = 3;
    public static final int DATA_BURN_LOW = 4;
    public static final int DATA_BURN_HIGH = 5;
    public static final int DATA_MAX_BURN_LOW = 6;
    public static final int DATA_MAX_BURN_HIGH = 7;

    private static final String TAG_ENERGY = "Energy";
    private static final String TAG_INVENTORY = "Inventory";
    private static final String TAG_BURN_TIME = "BurnTime";
    private static final String TAG_MAX_BURN_TIME = "MaxBurnTime";

    private final MachineTier tier;
    private final ModEnergyStorage energyStorage;
    private final ItemStackHandler inventory;
    private LazyOptional<IEnergyStorage> lazyEnergy = LazyOptional.empty();
    private LazyOptional<IItemHandler> lazyInventory = LazyOptional.empty();

    private int burnTime = 0;
    private int maxBurnTime = 0;

    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ENERGY_LOW -> DataSyncHelper.lowBits(energyStorage.getEnergyStored());
                case DATA_ENERGY_HIGH -> DataSyncHelper.highBits(energyStorage.getEnergyStored());
                case DATA_CAPACITY_LOW -> DataSyncHelper.lowBits(energyStorage.getMaxEnergyStored());
                case DATA_CAPACITY_HIGH -> DataSyncHelper.highBits(energyStorage.getMaxEnergyStored());
                case DATA_BURN_LOW -> DataSyncHelper.lowBits(burnTime);
                case DATA_BURN_HIGH -> DataSyncHelper.highBits(burnTime);
                case DATA_MAX_BURN_LOW -> DataSyncHelper.lowBits(maxBurnTime);
                case DATA_MAX_BURN_HIGH -> DataSyncHelper.highBits(maxBurnTime);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Synced server -> client through SimpleContainerData inside CoalGeneratorMenu
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public CoalGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COAL_GENERATOR.get(), pos, state);
        this.tier = resolveTier(state);
        this.energyStorage = new ModEnergyStorage(
                this.tier.getCoalCapacity(),
                0,
                this.tier.getCoalMaxExtract(),
                this::setChanged
        );
        this.inventory = new ItemStackHandler(1) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return isFuel(stack);
            }

            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
        this.lazyEnergy = LazyOptional.of(() -> this.energyStorage);
        this.lazyInventory = LazyOptional.of(() -> this.inventory);
    }

    private static MachineTier resolveTier(BlockState state) {
        if (state.getBlock() instanceof CoalGeneratorBlock block) {
            return block.getTier();
        }
        return MachineTier.BASIC;
    }

    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CoalGeneratorBlockEntity be) {
        boolean dirty = false;

        // Ignite a new piece of fuel only when not currently burning and the energy buffer has space
        if (be.burnTime <= 0 && !be.energyStorage.isFull()) {
            ItemStack fuelStack = be.inventory.getStackInSlot(FUEL_SLOT);
            int rawBurn = ForgeHooks.getBurnTime(fuelStack, RecipeType.SMELTING);
            if (rawBurn > 0) {
                int effectiveBurn = Math.max(1, Math.round(rawBurn * be.tier.getCoalEfficiency()));
                be.burnTime = effectiveBurn;
                be.maxBurnTime = effectiveBurn;

                if (fuelStack.getCount() == 1 && fuelStack.hasCraftingRemainingItem()) {
                    be.inventory.setStackInSlot(FUEL_SLOT, fuelStack.getCraftingRemainingItem());
                } else {
                    fuelStack.shrink(1);
                    be.inventory.setStackInSlot(FUEL_SLOT, fuelStack);
                }
                dirty = true;
            }
        }

        boolean isLit = be.burnTime > 0;
        if (isLit) {
            be.burnTime--;
            be.energyStorage.addEnergy(be.tier.getCoalFePerTick());
            if (be.burnTime == 0) {
                be.maxBurnTime = 0;
            }
            dirty = true;
        }

        // Auto-push energy to all 6 adjacent sides
        EnergyPushHelper.pushEnergy(level, pos, be.energyStorage, EnergyPushHelper.ALL_SIDES);

        if (state.getValue(CoalGeneratorBlock.LIT) != isLit) {
            level.setBlock(pos, state.setValue(CoalGeneratorBlock.LIT, isLit), Block.UPDATE_CLIENTS);
        }

        if (dirty) {
            be.setChanged();
        }
    }

    public void dropInventory() {
        if (level == null || level.isClientSide) {
            return;
        }
        ItemStack stack = inventory.getStackInSlot(FUEL_SLOT);
        if (!stack.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
            inventory.setStackInSlot(FUEL_SLOT, ItemStack.EMPTY);
        }
    }

    // --- Accessors ---

    public MachineTier getTier() {
        return tier;
    }

    public ModEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public ItemStackHandler getItemHandler() {
        return inventory;
    }

    public ContainerData getContainerData() {
        return containerData;
    }

    // --- Forge Capabilities ---

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY) {
            return lazyEnergy.cast();
        }
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return lazyInventory.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyEnergy.invalidate();
        lazyInventory.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        this.lazyEnergy = LazyOptional.of(() -> this.energyStorage);
        this.lazyInventory = LazyOptional.of(() -> this.inventory);
    }

    // --- NBT Persistence ---

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        energyStorage.saveToTag(tag, TAG_ENERGY);
        tag.put(TAG_INVENTORY, inventory.serializeNBT());
        tag.putInt(TAG_BURN_TIME, burnTime);
        tag.putInt(TAG_MAX_BURN_TIME, maxBurnTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energyStorage.loadFromTag(tag, TAG_ENERGY);
        if (tag.contains(TAG_INVENTORY)) {
            inventory.deserializeNBT(tag.getCompound(TAG_INVENTORY));
        }
        this.burnTime = Math.max(0, tag.getInt(TAG_BURN_TIME));
        this.maxBurnTime = Math.max(0, tag.getInt(TAG_MAX_BURN_TIME));
    }

    // --- MenuProvider ---

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new CoalGeneratorMenu(containerId, playerInventory, this, this.containerData);
    }
}
