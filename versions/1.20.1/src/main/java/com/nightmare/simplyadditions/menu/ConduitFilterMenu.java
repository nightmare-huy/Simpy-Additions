package com.nightmare.simplyadditions.menu;

import com.nightmare.simplyadditions.block.BaseConduitBlock;
import com.nightmare.simplyadditions.blockentity.ConduitBlockEntity;
import com.nightmare.simplyadditions.registry.ModMenus;
import com.nightmare.simplyadditions.util.AlloyTier;
import com.nightmare.simplyadditions.util.ConduitType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 9-slot ghost-item Blacklist/Whitelist filter menu for a conduit channel's {@code EXTRACT} face
 * (works on both standalone conduits and multi-conduit bundles).
 */
public class ConduitFilterMenu extends AbstractContainerMenu {
    public static final int FILTER_X = 25;
    public static final int FILTER_Y = 42;
    public static final int PLAYER_INV_X = 25;
    public static final int PLAYER_INV_Y = 98;
    public static final int HOTBAR_Y = 156;

    private final ContainerLevelAccess access;
    private final BlockPos blockPos;
    private final Direction side;
    private final ConduitType conduitType;
    private final AlloyTier tier;
    private final ConduitBlockEntity blockEntity;
    private final SimpleContainer ghostContainer = new SimpleContainer(ConduitBlockEntity.FILTER_SLOTS);
    private final ContainerData data;

    public ConduitFilterMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, readPacket(playerInventory, extraData));
    }

    private record PacketArgs(ConduitBlockEntity be, Direction side, ConduitType type) {
    }

    private static PacketArgs readPacket(Inventory inv, FriendlyByteBuf buf) {
        ConduitBlockEntity be = resolveBlockEntity(inv, buf.readBlockPos());
        Direction side = Direction.from3DDataValue(Math.floorMod(buf.readVarInt(), 6));
        ConduitType[] types = ConduitType.values();
        ConduitType type = buf.isReadable()
                ? types[Math.floorMod(buf.readVarInt(), types.length)]
                : be.getConduitType();
        return new PacketArgs(be, side, type);
    }

    private ConduitFilterMenu(int containerId, Inventory playerInventory, PacketArgs args) {
        this(containerId, playerInventory, args.be(), args.type(), args.side());
    }

    public ConduitFilterMenu(int containerId, Inventory playerInventory, ConduitBlockEntity blockEntity, Direction side) {
        this(containerId, playerInventory, blockEntity, blockEntity.getConduitType(), side);
    }

    public ConduitFilterMenu(
            int containerId,
            Inventory playerInventory,
            ConduitBlockEntity blockEntity,
            ConduitType conduitType,
            Direction side
    ) {
        super(ModMenus.CONDUIT_FILTER.get(), containerId);
        this.blockEntity = blockEntity;
        this.blockPos = blockEntity.getBlockPos();
        this.side = side;
        this.conduitType = conduitType;
        this.tier = blockEntity.getTier(conduitType);
        this.access = blockEntity.getLevel() != null
                ? ContainerLevelAccess.create(blockEntity.getLevel(), this.blockPos)
                : ContainerLevelAccess.NULL;

        syncFilterFromBlockEntity();

        this.data = new ContainerData() {
            private int clientWhitelist = blockEntity.isWhitelist(conduitType, side) ? 1 : 0;

            @Override
            public int get(int index) {
                if (index == 0) {
                    return blockEntity.getLevel() != null && !blockEntity.getLevel().isClientSide
                            ? (blockEntity.isWhitelist(conduitType, side) ? 1 : 0)
                            : clientWhitelist;
                }
                return 0;
            }

            @Override
            public void set(int index, int value) {
                if (index == 0) {
                    clientWhitelist = value != 0 ? 1 : 0;
                    blockEntity.setWhitelist(conduitType, side, value != 0);
                }
            }

            @Override
            public int getCount() {
                return 1;
            }
        };

        // 9 Ghost Filter Slots (0..8)
        for (int col = 0; col < ConduitBlockEntity.FILTER_SLOTS; col++) {
            addSlot(new Slot(ghostContainer, col, FILTER_X + col * 18, FILTER_Y) {
                @Override
                public boolean mayPickup(Player player) {
                    return false;
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }

        // Player Inventory
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, PLAYER_INV_X + col * 18, PLAYER_INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, PLAYER_INV_X + col * 18, HOTBAR_Y));
        }

        addDataSlots(this.data);
    }

    private static ConduitBlockEntity resolveBlockEntity(Inventory inv, BlockPos pos) {
        BlockEntity be = inv.player.level().getBlockEntity(pos);
        if (be instanceof ConduitBlockEntity conduit) {
            return conduit;
        }
        throw new IllegalStateException("Expected ConduitBlockEntity at " + pos);
    }

    public void syncFilterFromBlockEntity() {
        for (int i = 0; i < ConduitBlockEntity.FILTER_SLOTS; i++) {
            ghostContainer.setItem(i, blockEntity.getFilterSlot(conduitType, side, i).copy());
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < ConduitBlockEntity.FILTER_SLOTS) {
            ItemStack carried = getCarried();
            if (carried.isEmpty() || button == 1) {
                ghostContainer.setItem(slotId, ItemStack.EMPTY);
                blockEntity.setFilterSlot(conduitType, side, slotId, ItemStack.EMPTY);
            } else {
                ItemStack ghost = carried.copyWithCount(1);
                ghostContainer.setItem(slotId, ghost);
                blockEntity.setFilterSlot(conduitType, side, slotId, ghost);
            }
            broadcastChanges();
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index >= ConduitBlockEntity.FILTER_SLOTS) {
            Slot slot = this.slots.get(index);
            if (slot.hasItem()) {
                ItemStack source = slot.getItem();
                for (int i = 0; i < ConduitBlockEntity.FILTER_SLOTS; i++) {
                    if (ItemStack.isSameItem(ghostContainer.getItem(i), source)) {
                        return ItemStack.EMPTY;
                    }
                }
                for (int i = 0; i < ConduitBlockEntity.FILTER_SLOTS; i++) {
                    if (ghostContainer.getItem(i).isEmpty()) {
                        ItemStack ghost = source.copyWithCount(1);
                        ghostContainer.setItem(i, ghost);
                        blockEntity.setFilterSlot(conduitType, side, i, ghost);
                        broadcastChanges();
                        break;
                    }
                }
            }
        }
        return ItemStack.EMPTY;
    }

    public BlockPos getBlockPos() {
        return blockPos;
    }

    public Direction getSide() {
        return side;
    }

    public ConduitType getConduitType() {
        return conduitType;
    }

    public AlloyTier getTier() {
        return tier;
    }

    public boolean isWhitelist() {
        return data.get(0) != 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.access.evaluate((level, pos) ->
                level.getBlockState(pos).getBlock() instanceof BaseConduitBlock
                        && blockEntity.hasChannel(conduitType)
                        && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0, true);
    }
}
