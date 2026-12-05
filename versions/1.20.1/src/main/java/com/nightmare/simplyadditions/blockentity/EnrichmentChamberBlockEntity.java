package com.nightmare.simplyadditions.blockentity;

import com.nightmare.simplyadditions.block.EnrichmentChamberBlock;
import com.nightmare.simplyadditions.energy.ModEnergyStorage;
import com.nightmare.simplyadditions.menu.DataSyncHelper;
import com.nightmare.simplyadditions.menu.EnrichmentChamberMenu;
import com.nightmare.simplyadditions.recipe.EnrichmentRecipe;
import com.nightmare.simplyadditions.recipe.EnrichmentRecipeInput;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.registry.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
 * BlockEntity for the Enrichment Chamber.
 * <ul>
 *     <li>Buffer: {@code 500,000 FE} | Consumption: {@code 200 FE/t} | Default cycle: {@code 60 ticks} (3 s)</li>
 *     <li>Inventory: 4 order-independent input slots ({@code 0..3}) so both 3-ingredient (Ferro-Flux) and
 *     4-ingredient (Void-Gold, Simplyrium) alloy recipes work smoothly + 1 output slot ({@code 4}).</li>
 * </ul>
 */
public class EnrichmentChamberBlockEntity extends BlockEntity implements MenuProvider {
    public static final int ENERGY_CAPACITY = 500_000;
    public static final int MAX_RECEIVE = 10_000;
    public static final int ENERGY_PER_TICK = 200;
    public static final int DEFAULT_PROCESS_TIME = 60;

    public static final int INPUT_SLOTS = 4;
    public static final int OUTPUT_SLOT = 4;
    public static final int TOTAL_SLOTS = 5;

    public static final int DATA_ENERGY_LOW = 0;
    public static final int DATA_ENERGY_HIGH = 1;
    public static final int DATA_CAPACITY_LOW = 2;
    public static final int DATA_CAPACITY_HIGH = 3;
    public static final int DATA_PROGRESS = 4;
    public static final int DATA_MAX_PROGRESS = 5;
    public static final int DATA_ACTIVE = 6;
    public static final int DATA_COST_PER_TICK = 7;
    public static final int DATA_COUNT = 8;

    private final ModEnergyStorage energyStorage;
    private final ItemStackHandler itemHandler;
    private final IItemHandler automationHandler;
    private LazyOptional<IEnergyStorage> lazyEnergy;
    private LazyOptional<IItemHandler> lazyItems;

    private int progress = 0;
    private int maxProgress = DEFAULT_PROCESS_TIME;
    private int activeCost = ENERGY_PER_TICK;
    private boolean active = false;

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
                case DATA_ACTIVE -> active ? 1 : 0;
                case DATA_COST_PER_TICK -> activeCost;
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
                case DATA_ACTIVE -> active = value != 0;
                case DATA_COST_PER_TICK -> activeCost = value;
                default -> {}
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public EnrichmentChamberBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENRICHMENT_CHAMBER.get(), pos, state);
        this.energyStorage = new ModEnergyStorage(ENERGY_CAPACITY, MAX_RECEIVE, 0, this::setChanged);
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
        // External automation (conduits/hoppers): insert into 0..3 only, extract from 4 only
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

    public static void serverTick(Level level, BlockPos pos, BlockState state, EnrichmentChamberBlockEntity be) {
        Optional<EnrichmentRecipe> match = be.findMatchingRecipe(level);
        boolean working = false;

        if (match.isPresent()) {
            EnrichmentRecipe recipe = match.get();
            ItemStack result = recipe.result();
            if (be.canAcceptOutput(result)) {
                be.maxProgress = Math.max(1, recipe.processTime());
                be.activeCost = Math.max(1, recipe.energyPerTick());

                if (be.energyStorage.consumeEnergy(be.activeCost)) {
                    working = true;
                    be.progress++;
                    if (be.progress >= be.maxProgress) {
                        if (recipe.consumeInputs(be.itemHandler, INPUT_SLOTS)) {
                            be.insertOutput(result.copy());
                        }
                        be.progress = 0;
                    }
                    be.setChanged();
                }
            } else if (be.progress > 0) {
                be.progress = 0;
                be.setChanged();
            }
        } else if (be.progress > 0) {
            be.progress = 0;
            be.maxProgress = DEFAULT_PROCESS_TIME;
            be.activeCost = ENERGY_PER_TICK;
            be.setChanged();
        }

        be.active = working;
        if (state.getValue(EnrichmentChamberBlock.ACTIVE) != working) {
            level.setBlock(pos, state.setValue(EnrichmentChamberBlock.ACTIVE, working), Block.UPDATE_CLIENTS);
        }
    }

    private Optional<EnrichmentRecipe> findMatchingRecipe(Level level) {
        List<ItemStack> stacks = new ArrayList<>(INPUT_SLOTS);
        boolean any = false;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack s = itemHandler.getStackInSlot(i);
            if (!s.isEmpty()) {
                any = true;
            }
            stacks.add(s);
        }
        if (!any) {
            return Optional.empty();
        }
        return level.getRecipeManager().getRecipeFor(
                ModRecipes.ENRICHMENT_TYPE.get(),
                new EnrichmentRecipeInput(stacks),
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
        return existing.getCount() + result.getCount() <= Math.min(existing.getMaxStackSize(), itemHandler.getSlotLimit(OUTPUT_SLOT));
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

    public boolean isActive() {
        return active;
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
        tag.putInt("ActiveCost", activeCost);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energyStorage.loadFromTag(tag, "Energy");
        if (tag.contains("Inventory")) {
            itemHandler.deserializeNBT(tag.getCompound("Inventory"));
        }
        progress = Math.max(0, tag.getInt("Progress"));
        maxProgress = Math.max(1, tag.contains("MaxProgress") ? tag.getInt("MaxProgress") : DEFAULT_PROCESS_TIME);
        activeCost = Math.max(1, tag.contains("ActiveCost") ? tag.getInt("ActiveCost") : ENERGY_PER_TICK);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new EnrichmentChamberMenu(containerId, playerInventory, this, containerData);
    }
}
