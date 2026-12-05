package com.nightmare.simplyadditions.blockentity;

import com.nightmare.simplyadditions.block.SimplyAssemblerBlock;
import com.nightmare.simplyadditions.energy.ModEnergyStorage;
import com.nightmare.simplyadditions.menu.DataSyncHelper;
import com.nightmare.simplyadditions.menu.SimplyAssemblerMenu;
import com.nightmare.simplyadditions.recipe.AssemblerRecipe;
import com.nightmare.simplyadditions.recipe.AssemblerRecipeInput;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.registry.ModRecipes;
import com.nightmare.simplyadditions.util.AssemblerTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * BlockEntity for the 3-tier Simply Assembler.
 * <ul>
 *     <li>3x3 shaped input grid (slots {@code 0..8}) -> 1 output slot ({@code 9}).</li>
 *     <li>Tier-gated progression: only executes recipes where {@code this.getTier() >= recipe.getRequiredTier()}.</li>
 *     <li>Deducts {@code energyCost / realProcessTime} FE each tick (smoothed so exact {@code energyCost} is paid).</li>
 *     <li>Pauses progress without resetting whenever buffered FE is temporarily insufficient.</li>
 * </ul>
 */
public class SimplyAssemblerBlockEntity extends BlockEntity implements MenuProvider {
    public static final int INPUT_SLOTS = 9;
    public static final int OUTPUT_SLOT = 9;
    public static final int TOTAL_SLOTS = 10;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_WORKING = 1;
    public static final int STATUS_NO_POWER = 2;
    public static final int STATUS_TIER_TOO_LOW = 3;
    public static final int STATUS_OUTPUT_FULL = 4;

    public static final int DATA_ENERGY_LOW = 0;
    public static final int DATA_ENERGY_HIGH = 1;
    public static final int DATA_CAPACITY_LOW = 2;
    public static final int DATA_CAPACITY_HIGH = 3;
    public static final int DATA_PROGRESS = 4;
    public static final int DATA_MAX_PROGRESS = 5;
    public static final int DATA_STATUS = 6;
    public static final int DATA_COST_PER_TICK_LOW = 7;
    public static final int DATA_COST_PER_TICK_HIGH = 8;
    public static final int DATA_REQUIRED_TIER = 9;
    public static final int DATA_TOTAL_ENERGY_LOW = 10;
    public static final int DATA_TOTAL_ENERGY_HIGH = 11;
    public static final int DATA_COUNT = 12;

    private final AssemblerTier tier;
    private final ModEnergyStorage energyStorage;
    private final ItemStackHandler itemHandler;
    private final IItemHandler automationHandler;
    private LazyOptional<IEnergyStorage> lazyEnergy;
    private LazyOptional<IItemHandler> lazyItems;

    private int progress = 0;
    private int maxProgress = 1;
    private int energySpent = 0;
    private int activeCostPerTick = 0;
    private int activeTotalEnergy = 0;
    private int status = STATUS_IDLE;
    private int blockedRequiredTier = 0;
    @Nullable
    private ResourceLocation lastRecipeId = null;

    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ENERGY_LOW -> DataSyncHelper.lowBits(energyStorage.getEnergyStored());
                case DATA_ENERGY_HIGH -> DataSyncHelper.highBits(energyStorage.getEnergyStored());
                case DATA_CAPACITY_LOW -> DataSyncHelper.lowBits(energyStorage.getMaxEnergyStored());
                case DATA_CAPACITY_HIGH -> DataSyncHelper.highBits(energyStorage.getMaxEnergyStored());
                case DATA_PROGRESS -> progress;
                case DATA_MAX_PROGRESS -> maxProgress;
                case DATA_STATUS -> status;
                case DATA_COST_PER_TICK_LOW -> DataSyncHelper.lowBits(activeCostPerTick);
                case DATA_COST_PER_TICK_HIGH -> DataSyncHelper.highBits(activeCostPerTick);
                case DATA_REQUIRED_TIER -> blockedRequiredTier;
                case DATA_TOTAL_ENERGY_LOW -> DataSyncHelper.lowBits(activeTotalEnergy);
                case DATA_TOTAL_ENERGY_HIGH -> DataSyncHelper.highBits(activeTotalEnergy);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_ENERGY_LOW -> energyStorage.setEnergy(
                        DataSyncHelper.join(value, DataSyncHelper.highBits(energyStorage.getEnergyStored())));
                case DATA_ENERGY_HIGH -> energyStorage.setEnergy(
                        DataSyncHelper.join(DataSyncHelper.lowBits(energyStorage.getEnergyStored()), value));
                case DATA_PROGRESS -> progress = value;
                case DATA_MAX_PROGRESS -> maxProgress = Math.max(1, value);
                case DATA_STATUS -> status = value;
                case DATA_COST_PER_TICK_LOW -> activeCostPerTick =
                        DataSyncHelper.join(value, DataSyncHelper.highBits(activeCostPerTick));
                case DATA_COST_PER_TICK_HIGH -> activeCostPerTick =
                        DataSyncHelper.join(DataSyncHelper.lowBits(activeCostPerTick), value);
                case DATA_REQUIRED_TIER -> blockedRequiredTier = value;
                case DATA_TOTAL_ENERGY_LOW -> activeTotalEnergy =
                        DataSyncHelper.join(value, DataSyncHelper.highBits(activeTotalEnergy));
                case DATA_TOTAL_ENERGY_HIGH -> activeTotalEnergy =
                        DataSyncHelper.join(DataSyncHelper.lowBits(activeTotalEnergy), value);
                default -> {}
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public SimplyAssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SIMPLY_ASSEMBLER.get(), pos, state);
        this.tier = (state.getBlock() instanceof SimplyAssemblerBlock ab) ? ab.getTier() : AssemblerTier.BASIC;
        this.energyStorage = new ModEnergyStorage(tier.getEnergyCapacity(), tier.getMaxReceive(), 0, this::setChanged);
        this.itemHandler = new ItemStackHandler(TOTAL_SLOTS) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot >= 0 && slot < INPUT_SLOTS;
            }
        };
        // External automation (conduits/hoppers/AE2/RS): insert into 0..8, extract from 9 only
        this.automationHandler = new IItemHandler() {
            @Override
            public int getSlots() {
                return TOTAL_SLOTS;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return itemHandler.getStackInSlot(slot);
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (slot < 0 || slot >= INPUT_SLOTS) {
                    return stack;
                }
                return itemHandler.insertItem(slot, stack, simulate);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot != OUTPUT_SLOT) {
                    return ItemStack.EMPTY;
                }
                return itemHandler.extractItem(slot, amount, simulate);
            }

            @Override
            public int getSlotLimit(int slot) {
                return itemHandler.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot >= 0 && slot < INPUT_SLOTS;
            }
        };
        this.lazyEnergy = LazyOptional.of(() -> this.energyStorage);
        this.lazyItems = LazyOptional.of(() -> this.automationHandler);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SimplyAssemblerBlockEntity be) {
        Optional<AssemblerRecipe> match = be.findMatchingRecipe(level);
        boolean working = false;

        if (match.isPresent()) {
            AssemblerRecipe recipe = match.get();
            ResourceLocation recipeId = recipe.getId();

            if (!recipeId.equals(be.lastRecipeId)) {
                be.lastRecipeId = recipeId;
                be.progress = 0;
                be.energySpent = 0;
                be.setChanged();
            }

            // Strict tier gating: assemblerBlockEntity.getTier() >= recipe.getRequiredTier()
            if (be.getTier() < recipe.getRequiredTier()) {
                be.status = STATUS_TIER_TOO_LOW;
                be.blockedRequiredTier = recipe.getRequiredTier();
                be.activeTotalEnergy = recipe.getEnergyCost();
                be.activeCostPerTick = 0;
                if (be.progress > 0) {
                    be.progress = 0;
                    be.energySpent = 0;
                    be.setChanged();
                }
            } else {
                be.blockedRequiredTier = recipe.getRequiredTier();
                int realTime = recipe.computeRealProcessTime(be.tier);
                be.maxProgress = realTime;
                be.activeTotalEnergy = recipe.getEnergyCost();
                be.activeCostPerTick = Math.max(1, (int) Math.ceil((double) recipe.getEnergyCost() / realTime));

                if (!be.canAcceptOutput(recipe.getResult())) {
                    be.status = STATUS_OUTPUT_FULL;
                } else {
                    // Exact per-tick deduction smoothing energyCost / realProcessTime with zero rounding drift
                    int targetTotalSpent = (int) Math.ceil(((double) (be.progress + 1) * recipe.getEnergyCost()) / realTime);
                    int tickCost = Math.max(1, targetTotalSpent - be.energySpent);

                    if (be.energyStorage.consumeEnergy(tickCost)) {
                        working = true;
                        be.status = STATUS_WORKING;
                        be.energySpent += tickCost;
                        be.progress++;

                        if (be.progress >= realTime) {
                            recipe.consumeInputs(be.itemHandler);
                            be.insertOutput(recipe.getResult().copy());
                            be.progress = 0;
                            be.energySpent = 0;
                        }
                        be.setChanged();
                    } else {
                        // Insufficient FE -> PAUSE progress without resetting!
                        be.status = STATUS_NO_POWER;
                    }
                }
            }
        } else {
            be.status = STATUS_IDLE;
            be.blockedRequiredTier = 0;
            be.activeCostPerTick = 0;
            be.activeTotalEnergy = 0;
            if (be.progress > 0 || be.energySpent > 0 || be.lastRecipeId != null) {
                be.progress = 0;
                be.maxProgress = 1;
                be.energySpent = 0;
                be.lastRecipeId = null;
                be.setChanged();
            }
        }

        if (state.getValue(SimplyAssemblerBlock.ACTIVE) != working) {
            level.setBlock(pos, state.setValue(SimplyAssemblerBlock.ACTIVE, working), Block.UPDATE_CLIENTS);
        }
    }

    private Optional<AssemblerRecipe> findMatchingRecipe(Level level) {
        List<ItemStack> grid = new ArrayList<>(INPUT_SLOTS);
        boolean any = false;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack s = itemHandler.getStackInSlot(i);
            if (!s.isEmpty()) {
                any = true;
            }
            grid.add(s);
        }
        if (!any) {
            return Optional.empty();
        }
        return level.getRecipeManager().getRecipeFor(
                ModRecipes.ASSEMBLER_TYPE.get(),
                new AssemblerRecipeInput(grid),
                level
        );
    }

    private boolean canAcceptOutput(ItemStack result) {
        if (result.isEmpty()) {
            return false;
        }
        ItemStack existing = itemHandler.getStackInSlot(OUTPUT_SLOT);
        if (existing.isEmpty()) {
            return result.getCount() <= itemHandler.getSlotLimit(OUTPUT_SLOT);
        }
        if (!ItemStack.isSameItemSameTags(existing, result)) {
            return false;
        }
        return existing.getCount() + result.getCount()
                <= Math.min(existing.getMaxStackSize(), itemHandler.getSlotLimit(OUTPUT_SLOT));
    }

    private void insertOutput(ItemStack result) {
        ItemStack existing = itemHandler.getStackInSlot(OUTPUT_SLOT);
        if (existing.isEmpty()) {
            itemHandler.setStackInSlot(OUTPUT_SLOT, result);
        } else {
            existing.grow(result.getCount());
            itemHandler.setStackInSlot(OUTPUT_SLOT, existing);
        }
    }

    /**
     * Numeric tier of this assembler ({@code 1}, {@code 2}, or {@code 3}).
     */
    public int getTier() {
        return tier.getLevel();
    }

    public AssemblerTier getAssemblerTier() {
        return tier;
    }

    public ModEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public ItemStackHandler getItemHandler() {
        return itemHandler;
    }

    public IItemHandler getAutomationHandler() {
        return automationHandler;
    }

    public ContainerData getContainerData() {
        return containerData;
    }

    public int getProgress() {
        return progress;
    }

    public int getMaxProgress() {
        return maxProgress;
    }

    public int getStatus() {
        return status;
    }

    public int getBlockedRequiredTier() {
        return blockedRequiredTier;
    }

    public void dropInventory() {
        if (level == null || level.isClientSide) {
            return;
        }
        SimpleContainer drops = new SimpleContainer(TOTAL_SLOTS);
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            drops.setItem(i, itemHandler.getStackInSlot(i));
        }
        Containers.dropContents(level, worldPosition, drops);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY) {
            return lazyEnergy.cast();
        }
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return lazyItems.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyEnergy.invalidate();
        lazyItems.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        this.lazyEnergy = LazyOptional.of(() -> this.energyStorage);
        this.lazyItems = LazyOptional.of(() -> this.automationHandler);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        energyStorage.saveToTag(tag, "Energy");
        tag.put("Inventory", itemHandler.serializeNBT());
        tag.putInt("Progress", progress);
        tag.putInt("MaxProgress", maxProgress);
        tag.putInt("EnergySpent", energySpent);
        if (lastRecipeId != null) {
            tag.putString("LastRecipe", lastRecipeId.toString());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energyStorage.loadFromTag(tag, "Energy");
        if (tag.contains("Inventory")) {
            itemHandler.deserializeNBT(tag.getCompound("Inventory"));
        }
        progress = Math.max(0, tag.getInt("Progress"));
        maxProgress = Math.max(1, tag.contains("MaxProgress") ? tag.getInt("MaxProgress") : 1);
        energySpent = Math.max(0, tag.getInt("EnergySpent"));
        lastRecipeId = tag.contains("LastRecipe") ? ResourceLocation.tryParse(tag.getString("LastRecipe")) : null;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new SimplyAssemblerMenu(containerId, playerInventory, this, containerData);
    }
}
