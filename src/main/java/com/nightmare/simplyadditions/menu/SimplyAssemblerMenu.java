package com.nightmare.simplyadditions.menu;

import com.nightmare.simplyadditions.blockentity.SimplyAssemblerBlockEntity;
import com.nightmare.simplyadditions.registry.ModMenus;
import com.nightmare.simplyadditions.util.AssemblerTier;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

/**
 * Container menu for all 3 tiers of Simply Assembler (3x3 crafting grid + 1 output slot).
 */
public class SimplyAssemblerMenu extends AbstractContainerMenu {
    public static final int INPUT_GRID_X = 46;
    public static final int INPUT_GRID_Y = 39;
    public static final int OUTPUT_SLOT_X = 167;
    public static final int OUTPUT_SLOT_Y = 57;
    public static final int PLAYER_INV_X = 26;
    public static final int PLAYER_INV_Y = 114;
    public static final int HOTBAR_Y = 172;

    private final ContainerLevelAccess access;
    private final Block validBlock;
    private final AssemblerTier tier;
    private final ContainerData data;

    public SimplyAssemblerMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, extraData.readBlockPos()),
                new SimpleContainerData(SimplyAssemblerBlockEntity.DATA_COUNT));
    }

    public SimplyAssemblerMenu(
            int containerId,
            Inventory playerInventory,
            SimplyAssemblerBlockEntity blockEntity,
            ContainerData data
    ) {
        super(ModMenus.SIMPLY_ASSEMBLER.get(), containerId);
        checkContainerDataCount(data, SimplyAssemblerBlockEntity.DATA_COUNT);

        this.validBlock = blockEntity.getBlockState().getBlock();
        this.tier = blockEntity.getAssemblerTier();
        this.access = blockEntity.getLevel() != null
                ? ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos())
                : ContainerLevelAccess.NULL;
        this.data = data;

        ItemStackHandler inv = blockEntity.getItemHandler();
        // 3x3 input slots (indices 0..8)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int idx = row * 3 + col;
                addSlot(new SlotItemHandler(inv, idx, INPUT_GRID_X + col * 18, INPUT_GRID_Y + row * 18));
            }
        }
        // Output slot (index 9, extract-only)
        addSlot(new SlotItemHandler(inv, SimplyAssemblerBlockEntity.OUTPUT_SLOT, OUTPUT_SLOT_X, OUTPUT_SLOT_Y) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });

        // Player inventory (indices 10..45)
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

    private static SimplyAssemblerBlockEntity resolveBlockEntity(Inventory inv, BlockPos pos) {
        BlockEntity be = inv.player.level().getBlockEntity(pos);
        if (be instanceof SimplyAssemblerBlockEntity assembler) {
            return assembler;
        }
        throw new IllegalStateException("Expected SimplyAssemblerBlockEntity at " + pos);
    }

    public AssemblerTier getAssemblerTier() {
        return tier;
    }

    public int getEnergyStored() {
        return DataSyncHelper.getInt(data, SimplyAssemblerBlockEntity.DATA_ENERGY_LOW, SimplyAssemblerBlockEntity.DATA_ENERGY_HIGH);
    }

    public int getEnergyCapacity() {
        return DataSyncHelper.getInt(data, SimplyAssemblerBlockEntity.DATA_CAPACITY_LOW, SimplyAssemblerBlockEntity.DATA_CAPACITY_HIGH);
    }

    public int getProgress() {
        return data.get(SimplyAssemblerBlockEntity.DATA_PROGRESS);
    }

    public int getMaxProgress() {
        return Math.max(1, data.get(SimplyAssemblerBlockEntity.DATA_MAX_PROGRESS));
    }

    public int getStatus() {
        return data.get(SimplyAssemblerBlockEntity.DATA_STATUS);
    }

    public int getCostPerTick() {
        return DataSyncHelper.getInt(data, SimplyAssemblerBlockEntity.DATA_COST_PER_TICK_LOW, SimplyAssemblerBlockEntity.DATA_COST_PER_TICK_HIGH);
    }

    public int getRequiredTier() {
        return data.get(SimplyAssemblerBlockEntity.DATA_REQUIRED_TIER);
    }

    public int getTotalRecipeEnergy() {
        return DataSyncHelper.getInt(data, SimplyAssemblerBlockEntity.DATA_TOTAL_ENERGY_LOW, SimplyAssemblerBlockEntity.DATA_TOTAL_ENERGY_HIGH);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        int machineSlots = SimplyAssemblerBlockEntity.TOTAL_SLOTS;
        int playerEnd = machineSlots + 36;

        if (index < machineSlots) {
            if (!this.moveItemStackTo(stack, machineSlots, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.moveItemStackTo(stack, 0, SimplyAssemblerBlockEntity.INPUT_SLOTS, false)) {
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
        return stillValid(this.access, player, validBlock);
    }
}
