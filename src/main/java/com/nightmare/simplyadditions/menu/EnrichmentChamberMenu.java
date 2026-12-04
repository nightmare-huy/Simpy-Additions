package com.nightmare.simplyadditions.menu;

import com.nightmare.simplyadditions.blockentity.EnrichmentChamberBlockEntity;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.registry.ModMenus;
import net.minecraft.core.BlockPos;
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
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

/**
 * Container menu for the Enrichment Chamber (4 input slots in a 2x2 grid + 1 output slot).
 */
public class EnrichmentChamberMenu extends AbstractContainerMenu {
    public static final int INPUT_GRID_X = 52;
    public static final int INPUT_GRID_Y = 39;
    public static final int OUTPUT_SLOT_X = 148;
    public static final int OUTPUT_SLOT_Y = 48;
    public static final int PLAYER_INV_X = 25;
    public static final int PLAYER_INV_Y = 104;
    public static final int HOTBAR_Y = 162;

    private final ContainerLevelAccess access;
    private final BlockPos blockPos;
    private final ContainerData data;

    public EnrichmentChamberMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, extraData.readBlockPos()),
                new SimpleContainerData(EnrichmentChamberBlockEntity.DATA_COUNT));
    }

    public EnrichmentChamberMenu(
            int containerId,
            Inventory playerInventory,
            EnrichmentChamberBlockEntity blockEntity,
            ContainerData data
    ) {
        super(ModMenus.ENRICHMENT_CHAMBER.get(), containerId);
        checkContainerDataCount(data, EnrichmentChamberBlockEntity.DATA_COUNT);

        this.blockPos = blockEntity.getBlockPos();
        this.access = blockEntity.getLevel() != null
                ? ContainerLevelAccess.create(blockEntity.getLevel(), this.blockPos)
                : ContainerLevelAccess.NULL;
        this.data = data;

        ItemStackHandler inv = blockEntity.getItemHandler();
        // 4 input slots (2x2 grid)
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                int idx = row * 2 + col;
                addSlot(new SlotItemHandler(inv, idx, INPUT_GRID_X + col * 18, INPUT_GRID_Y + row * 18));
            }
        }
        // Output slot (extract-only)
        addSlot(new SlotItemHandler(inv, EnrichmentChamberBlockEntity.OUTPUT_SLOT, OUTPUT_SLOT_X, OUTPUT_SLOT_Y) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });

        // Player inventory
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

    private static EnrichmentChamberBlockEntity resolveBlockEntity(Inventory inv, BlockPos pos) {
        BlockEntity be = inv.player.level().getBlockEntity(pos);
        if (be instanceof EnrichmentChamberBlockEntity chamber) {
            return chamber;
        }
        throw new IllegalStateException("Expected EnrichmentChamberBlockEntity at " + pos);
    }

    public int getEnergyStored() {
        return DataSyncHelper.getInt(data, EnrichmentChamberBlockEntity.DATA_ENERGY_LOW, EnrichmentChamberBlockEntity.DATA_ENERGY_HIGH);
    }

    public int getEnergyCapacity() {
        return DataSyncHelper.getInt(data, EnrichmentChamberBlockEntity.DATA_CAPACITY_LOW, EnrichmentChamberBlockEntity.DATA_CAPACITY_HIGH);
    }

    public int getProgress() {
        return data.get(EnrichmentChamberBlockEntity.DATA_PROGRESS);
    }

    public int getMaxProgress() {
        return Math.max(1, data.get(EnrichmentChamberBlockEntity.DATA_MAX_PROGRESS));
    }

    public boolean isActive() {
        return data.get(EnrichmentChamberBlockEntity.DATA_ACTIVE) != 0;
    }

    public int getCostPerTick() {
        return data.get(EnrichmentChamberBlockEntity.DATA_COST_PER_TICK);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        int machineSlots = EnrichmentChamberBlockEntity.TOTAL_SLOTS;
        int playerEnd = machineSlots + 36;

        if (index < machineSlots) {
            if (!this.moveItemStackTo(stack, machineSlots, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.moveItemStackTo(stack, 0, EnrichmentChamberBlockEntity.INPUT_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.ENRICHMENT_CHAMBER.get());
    }
}
