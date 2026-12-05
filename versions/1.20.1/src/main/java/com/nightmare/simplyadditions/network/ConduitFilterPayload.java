package com.nightmare.simplyadditions.network;

import com.nightmare.simplyadditions.blockentity.ConduitBlockEntity;
import com.nightmare.simplyadditions.menu.ConduitFilterMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ConduitFilterPayload(BlockPos pos, int sideIndex, int action) {
    public static final int ACTION_TOGGLE_MODE = 0;
    public static final int ACTION_CLEAR = 1;

    public static void encode(ConduitFilterPayload payload, FriendlyByteBuf buf) {
        buf.writeBlockPos(payload.pos());
        buf.writeVarInt(payload.sideIndex());
        buf.writeVarInt(payload.action());
    }

    public static ConduitFilterPayload decode(FriendlyByteBuf buf) {
        return new ConduitFilterPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(ConduitFilterPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context ctx = contextSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            if (!(player.containerMenu instanceof ConduitFilterMenu menu) || !menu.getBlockPos().equals(payload.pos())) {
                return;
            }
            Level level = player.level();
            if (!level.isLoaded(payload.pos()) || player.distanceToSqr(Vec3.atCenterOf(payload.pos())) > 64.0) {
                return;
            }
            if (level.getBlockEntity(payload.pos()) instanceof ConduitBlockEntity be) {
                Direction side = Direction.from3DDataValue(Math.floorMod(payload.sideIndex(), 6));
                if (payload.action() == ACTION_TOGGLE_MODE) {
                    be.toggleWhitelist(menu.getConduitType(), side);
                } else if (payload.action() == ACTION_CLEAR) {
                    be.clearFilter(menu.getConduitType(), side);
                    menu.syncFilterFromBlockEntity();
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}
