package com.nightmare.simplyadditions.menu;

import com.nightmare.simplyadditions.block.GrowthAcceleratorBlock;
import com.nightmare.simplyadditions.blockentity.GrowthAcceleratorBlockEntity;
import com.nightmare.simplyadditions.registry.ModMenus;
import com.nightmare.simplyadditions.util.MachineTier;
import com.nightmare.simplyadditions.util.RedstoneMode;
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

/**
 * Container menu for all 5 tiers of Mechanical Growth Accelerators.
 */
public class GrowthAcceleratorMenu extends AbstractContainerMenu {
    public static final int PLAYER_INV_X = 25;
    public static final int PLAYER_INV_Y = 122;
    public static final int HOTBAR_Y = 180;

    private final Level level;
    private final BlockPos blockPos;
    private final MachineTier tier;
    private final ContainerData data;

    /**
     * Client-side constructor invoked by {@link net.neoforged.neoforge.common.extensions.IMenuTypeExtension}.
     */
    public GrowthAcceleratorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, extraData.readBlockPos()),
                new SimpleContainerData(GrowthAcceleratorBlockEntity.DATA_COUNT));
    }

    /**
     * Server-side constructor.
     */
    public GrowthAcceleratorMenu(int containerId, Inventory playerInventory, GrowthAcceleratorBlockEntity blockEntity, ContainerData data) {
        super(ModMenus.GROWTH_ACCELERATOR.get(), containerId);
        checkContainerDataCount(data, GrowthAcceleratorBlockEntity.DATA_COUNT);

        this.level = playerInventory.player.level();
        this.blockPos = blockEntity.getBlockPos();
        this.tier = blockEntity.getTier();
        this.data = data;

        addPlayerInventory(playerInventory);
        addDataSlots(this.data);
    }

    private static GrowthAcceleratorBlockEntity resolveBlockEntity(Inventory playerInventory, BlockPos pos) {
        BlockEntity be = playerInventory.player.level().getBlockEntity(pos);
        if (be instanceof GrowthAcceleratorBlockEntity accelerator) {
            return accelerator;
        }
        throw new IllegalStateException("Expected GrowthAcceleratorBlockEntity at " + pos + ", found " + be);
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
            if (slotIndex < 27) {
                if (!this.moveItemStackTo(stack, 27, 36, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, 27, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return level.isLoaded(blockPos)
                && level.getBlockState(blockPos).getBlock() instanceof GrowthAcceleratorBlock
                && player.distanceToSqr(Vec3.atCenterOf(blockPos)) <= 64.0;
    }

    // --- Synced Getters ---

    public BlockPos getBlockPos() {
        return blockPos;
    }

    public MachineTier getTier() {
        return tier;
    }

    public int getEnergyStored() {
        return DataSyncHelper.getInt(data,
                GrowthAcceleratorBlockEntity.DATA_ENERGY_LOW,
                GrowthAcceleratorBlockEntity.DATA_ENERGY_HIGH);
    }

    public int getMaxEnergyStored() {
        int synced = DataSyncHelper.getInt(data,
                GrowthAcceleratorBlockEntity.DATA_CAPACITY_LOW,
                GrowthAcceleratorBlockEntity.DATA_CAPACITY_HIGH);
        return synced > 0 ? synced : tier.getAcceleratorCapacity();
    }

    public int getRadius() {
        int r = data.get(GrowthAcceleratorBlockEntity.DATA_RADIUS);
        return Math.max(1, Math.min(r == 0 ? tier.getAcceleratorMaxRadius() : r, tier.getAcceleratorMaxRadius()));
    }

    public int getMaxRadius() {
        return tier.getAcceleratorMaxRadius();
    }

    public int getCurrentEnergyCost() {
        return tier.getAcceleratorCostForRadius(getRadius());
    }

    public RedstoneMode getRedstoneMode() {
        return RedstoneMode.byOrdinal(data.get(GrowthAcceleratorBlockEntity.DATA_REDSTONE_MODE));
    }

    public boolean isShowArea() {
        return data.get(GrowthAcceleratorBlockEntity.DATA_SHOW_AREA) != 0;
    }

    public int getTickCounter() {
        return data.get(GrowthAcceleratorBlockEntity.DATA_TICK_COUNTER);
    }

    public int getInterval() {
        return tier.getAcceleratorInterval();
    }
}
