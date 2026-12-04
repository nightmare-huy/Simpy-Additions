package com.nightmare.simplyadditions.menu;

import com.nightmare.simplyadditions.block.CoalGeneratorBlock;
import com.nightmare.simplyadditions.blockentity.CoalGeneratorBlockEntity;
import com.nightmare.simplyadditions.registry.ModMenus;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Container menu for all 5 tiers of Coal Generators.
 */
public class CoalGeneratorMenu extends AbstractContainerMenu {
    public static final int FUEL_SLOT_X = 99;
    public static final int FUEL_SLOT_Y = 50;
    public static final int PLAYER_INV_X = 25;
    public static final int PLAYER_INV_Y = 104;
    public static final int HOTBAR_Y = 162;

    private static final int FUEL_SLOT_INDEX = 0;
    private static final int INV_SLOT_START = 1;
    private static final int INV_SLOT_END = 28;
    private static final int HOTBAR_SLOT_END = 37;

    private final Level level;
    private final BlockPos blockPos;
    private final MachineTier tier;
    private final ContainerData data;

    public CoalGeneratorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, extraData.readBlockPos()),
                new SimpleContainerData(CoalGeneratorBlockEntity.DATA_COUNT));
    }

    public CoalGeneratorMenu(int containerId, Inventory playerInventory, CoalGeneratorBlockEntity blockEntity, ContainerData data) {
        super(ModMenus.COAL_GENERATOR.get(), containerId);
        checkContainerDataCount(data, CoalGeneratorBlockEntity.DATA_COUNT);

        this.level = playerInventory.player.level();
        this.blockPos = blockEntity.getBlockPos();
        this.tier = blockEntity.getTier();
        this.data = data;

        // Fuel slot (accepts only items with positive smelting burn time)
        this.addSlot(new SlotItemHandler(blockEntity.getItemHandler(), CoalGeneratorBlockEntity.FUEL_SLOT, FUEL_SLOT_X, FUEL_SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return CoalGeneratorBlockEntity.isFuel(stack);
            }
        });

        addPlayerInventory(playerInventory);
        addDataSlots(this.data);
    }

    private static CoalGeneratorBlockEntity resolveBlockEntity(Inventory playerInventory, BlockPos pos) {
        BlockEntity be = playerInventory.player.level().getBlockEntity(pos);
        if (be instanceof CoalGeneratorBlockEntity generator) {
            return generator;
        }
        throw new IllegalStateException("Expected CoalGeneratorBlockEntity at " + pos + ", found " + be);
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9,
                        PLAYER_INV_X + col * 18, PLAYER_INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, PLAYER_INV_X + col * 18, HOTBAR_Y));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();

            if (slotIndex == FUEL_SLOT_INDEX) {
                if (!this.moveItemStackTo(stack, INV_SLOT_START, HOTBAR_SLOT_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (CoalGeneratorBlockEntity.isFuel(stack)) {
                    if (!this.moveItemStackTo(stack, FUEL_SLOT_INDEX, INV_SLOT_START, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (slotIndex < INV_SLOT_END) {
                    if (!this.moveItemStackTo(stack, INV_SLOT_END, HOTBAR_SLOT_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.moveItemStackTo(stack, INV_SLOT_START, INV_SLOT_END, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (stack.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return level.isLoaded(blockPos)
                && level.getBlockState(blockPos).getBlock() instanceof CoalGeneratorBlock
                && player.distanceToSqr(Vec3.atCenterOf(blockPos)) <= 64.0;
    }

    // --- Synced Getters ---

    public MachineTier getTier() {
        return tier;
    }

    public int getEnergyStored() {
        return DataSyncHelper.getInt(data,
                CoalGeneratorBlockEntity.DATA_ENERGY_LOW,
                CoalGeneratorBlockEntity.DATA_ENERGY_HIGH);
    }

    public int getMaxEnergyStored() {
        int synced = DataSyncHelper.getInt(data,
                CoalGeneratorBlockEntity.DATA_CAPACITY_LOW,
                CoalGeneratorBlockEntity.DATA_CAPACITY_HIGH);
        return synced > 0 ? synced : tier.getCoalCapacity();
    }

    public int getBurnTime() {
        return DataSyncHelper.getInt(data,
                CoalGeneratorBlockEntity.DATA_BURN_LOW,
                CoalGeneratorBlockEntity.DATA_BURN_HIGH);
    }

    public int getMaxBurnTime() {
        return DataSyncHelper.getInt(data,
                CoalGeneratorBlockEntity.DATA_MAX_BURN_LOW,
                CoalGeneratorBlockEntity.DATA_MAX_BURN_HIGH);
    }

    public boolean isBurning() {
        return getBurnTime() > 0;
    }

    public float getBurnProgress() {
        int max = getMaxBurnTime();
        if (max <= 0) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, (float) getBurnTime() / max));
    }
}
