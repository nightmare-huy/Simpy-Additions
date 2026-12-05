package com.nightmare.simplyadditions.network;

import com.nightmare.simplyadditions.blockentity.GrowthAcceleratorBlockEntity;
import com.nightmare.simplyadditions.menu.GrowthAcceleratorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SetRadiusPayload(BlockPos pos, int delta) {
    public static void encode(SetRadiusPayload payload, FriendlyByteBuf buf) {
        buf.writeBlockPos(payload.pos());
        buf.writeVarInt(payload.delta());
    }

    public static SetRadiusPayload decode(FriendlyByteBuf buf) {
        return new SetRadiusPayload(buf.readBlockPos(), buf.readVarInt());
    }

    public static void handle(SetRadiusPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context ctx = contextSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            if (!(player.containerMenu instanceof GrowthAcceleratorMenu menu) || !menu.getBlockPos().equals(payload.pos())) {
                return;
            }
            Level level = player.level();
            if (!level.isLoaded(payload.pos()) || player.distanceToSqr(Vec3.atCenterOf(payload.pos())) > 64.0) {
                return;
            }
            if (level.getBlockEntity(payload.pos()) instanceof GrowthAcceleratorBlockEntity be) {
                int clampedDelta = Math.max(-16, Math.min(16, payload.delta()));
                be.adjustRadius(clampedDelta);
            }
        });
        ctx.setPacketHandled(true);
    }
}
