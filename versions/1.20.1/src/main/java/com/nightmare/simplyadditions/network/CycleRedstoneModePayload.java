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

public record CycleRedstoneModePayload(BlockPos pos) {
    public static void encode(CycleRedstoneModePayload payload, FriendlyByteBuf buf) {
        buf.writeBlockPos(payload.pos());
    }

    public static CycleRedstoneModePayload decode(FriendlyByteBuf buf) {
        return new CycleRedstoneModePayload(buf.readBlockPos());
    }

    public static void handle(CycleRedstoneModePayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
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
                be.cycleRedstoneMode();
            }
        });
        ctx.setPacketHandled(true);
    }
}
