package com.nightmare.simplyadditions.menu;

import com.nightmare.simplyadditions.block.EnergyCellBlock;
import com.nightmare.simplyadditions.blockentity.EnergyCellBlockEntity;
import com.nightmare.simplyadditions.registry.ModMenus;
import com.nightmare.simplyadditions.util.AlloyTier;
import com.nightmare.simplyadditions.util.SideIoMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Container menu for Energy Storage Cells with 64-bit {@code long} FE synchronization
 * and 6-side I/O mode toggles.
 */
public class EnergyCellMenu extends AbstractContainerMenu {
    public static final int PLAYER_INV_X = 25;
    public static final int PLAYER_INV_Y = 118;
    public static final int HOTBAR_Y = 176;

    private final ContainerLevelAccess access;
    private final BlockPos blockPos;
    private final AlloyTier tier;
    private final ContainerData data;

    public EnergyCellMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, extraData.readBlockPos()),
                new SimpleContainerData(EnergyCellBlockEntity.DATA_COUNT));
    }

    public EnergyCellMenu(
            int containerId,
            Inventory playerInventory,
            EnergyCellBlockEntity blockEntity,
            ContainerData data
    ) {
        super(ModMenus.ENERGY_CELL.get(), containerId);
        checkContainerDataCount(data, EnergyCellBlockEntity.DATA_COUNT);

        this.blockPos = blockEntity.getBlockPos();
        this.tier = blockEntity.getTier();
        this.access = blockEntity.getLevel() != null
                ? ContainerLevelAccess.create(blockEntity.getLevel(), this.blockPos)
                : ContainerLevelAccess.NULL;
        this.data = data;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, PLAYER_INV_X + col * 18, PLAYER_INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, PLAYER_INV_X + col * 18, HOTBAR_Y));
        }

        addDataSlots(data);
    }

    private static EnergyCellBlockEntity resolveBlockEntity(Inventory inv, BlockPos pos) {
        BlockEntity be = inv.player.level().getBlockEntity(pos);
        if (be instanceof EnergyCellBlockEntity cell) {
            return cell;
        }
        throw new IllegalStateException("Expected EnergyCellBlockEntity at " + pos);
    }

    public BlockPos getBlockPos() {
        return blockPos;
    }

    public AlloyTier getTier() {
        return tier;
    }

    public long getEnergyStored() {
        return DataSyncHelper.getLong(data, EnergyCellBlockEntity.DATA_ENERGY_BASE);
    }

    public long getEnergyCapacity() {
        long synced = DataSyncHelper.getLong(data, EnergyCellBlockEntity.DATA_CAPACITY_BASE);
        return synced > 0L ? synced : tier.getCellCapacity();
    }

    public SideIoMode getSideMode(Direction dir) {
        int mask = data.get(EnergyCellBlockEntity.DATA_SIDE_MASK);
        int idx = (mask >>> (dir.get3DDataValue() * 2)) & 0x3;
        return SideIoMode.byIndex(idx);
    }

    public Direction getFacing() {
        return Direction.from3DDataValue(Math.floorMod(data.get(EnergyCellBlockEntity.DATA_FACING), 6));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.access.evaluate((level, pos) ->
                level.getBlockState(pos).getBlock() instanceof EnergyCellBlock
                        && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0, true);
    }
}
