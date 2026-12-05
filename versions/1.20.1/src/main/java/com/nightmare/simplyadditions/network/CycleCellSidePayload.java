package com.nightmare.simplyadditions.network;

import com.nightmare.simplyadditions.blockentity.EnergyCellBlockEntity;
import com.nightmare.simplyadditions.menu.EnergyCellMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CycleCellSidePayload(BlockPos pos, int directionIndex) {
    public static void encode(CycleCellSidePayload payload, FriendlyByteBuf buf) {
        buf.writeBlockPos(payload.pos());
        buf.writeVarInt(payload.directionIndex());
    }

    public static CycleCellSidePayload decode(FriendlyByteBuf buf) {
        return new CycleCellSidePayload(buf.readBlockPos(), buf.readVarInt());
    }

    public static void handle(CycleCellSidePayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context ctx = contextSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            if (!(player.containerMenu instanceof EnergyCellMenu menu) || !menu.getBlockPos().equals(payload.pos())) {
                return;
            }
            Level level = player.level();
            if (!level.isLoaded(payload.pos()) || player.distanceToSqr(Vec3.atCenterOf(payload.pos())) > 64.0) {
                return;
            }
            if (level.getBlockEntity(payload.pos()) instanceof EnergyCellBlockEntity be) {
                Direction dir = Direction.from3DDataValue(Math.floorMod(payload.directionIndex(), 6));
                be.cycleSideMode(dir);
            }
        });
        ctx.setPacketHandled(true);
    }
}
