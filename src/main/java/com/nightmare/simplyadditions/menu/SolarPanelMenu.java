package com.nightmare.simplyadditions.menu;

import com.nightmare.simplyadditions.block.SolarPanelBlock;
import com.nightmare.simplyadditions.blockentity.SolarPanelBlockEntity;
import com.nightmare.simplyadditions.blockentity.SolarPanelBlockEntity.SolarStatus;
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

/**
 * Container menu for all 5 tiers of Solar Panels.
 */
public class SolarPanelMenu extends AbstractContainerMenu {
    public static final int PLAYER_INV_X = 25;
    public static final int PLAYER_INV_Y = 104;
    public static final int HOTBAR_Y = 162;

    private final Level level;
    private final BlockPos blockPos;
    private final MachineTier tier;
    private final ContainerData data;

    public SolarPanelMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, extraData.readBlockPos()),
                new SimpleContainerData(SolarPanelBlockEntity.DATA_COUNT));
    }

    public SolarPanelMenu(int containerId, Inventory playerInventory, SolarPanelBlockEntity blockEntity, ContainerData data) {
        super(ModMenus.SOLAR_PANEL.get(), containerId);
        checkContainerDataCount(data, SolarPanelBlockEntity.DATA_COUNT);

        this.level = playerInventory.player.level();
        this.blockPos = blockEntity.getBlockPos();
        this.tier = blockEntity.getTier();
        this.data = data;

        addPlayerInventory(playerInventory);
        addDataSlots(this.data);
    }

    private static SolarPanelBlockEntity resolveBlockEntity(Inventory playerInventory, BlockPos pos) {
        BlockEntity be = playerInventory.player.level().getBlockEntity(pos);
        if (be instanceof SolarPanelBlockEntity solar) {
            return solar;
        }
        throw new IllegalStateException("Expected SolarPanelBlockEntity at " + pos + ", found " + be);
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
                && level.getBlockState(blockPos).getBlock() instanceof SolarPanelBlock
                && player.distanceToSqr(Vec3.atCenterOf(blockPos)) <= 64.0;
    }

    // --- Synced Getters ---

    public MachineTier getTier() {
        return tier;
    }

    public int getEnergyStored() {
        return DataSyncHelper.getInt(data,
                SolarPanelBlockEntity.DATA_ENERGY_LOW,
                SolarPanelBlockEntity.DATA_ENERGY_HIGH);
    }

    public int getMaxEnergyStored() {
        int synced = DataSyncHelper.getInt(data,
                SolarPanelBlockEntity.DATA_CAPACITY_LOW,
                SolarPanelBlockEntity.DATA_CAPACITY_HIGH);
        return synced > 0 ? synced : tier.getSolarCapacity();
    }

    public int getCurrentOutput() {
        return DataSyncHelper.getInt(data,
                SolarPanelBlockEntity.DATA_OUTPUT_LOW,
                SolarPanelBlockEntity.DATA_OUTPUT_HIGH);
    }

    public SolarStatus getStatus() {
        return SolarStatus.byOrdinal(data.get(SolarPanelBlockEntity.DATA_STATUS));
    }

    public boolean isGenerating() {
        return getStatus() == SolarStatus.ACTIVE;
    }
}
