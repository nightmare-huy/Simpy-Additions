package com.nightmare.simplyadditions.network;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.blockentity.GrowthAcceleratorBlockEntity;
import com.nightmare.simplyadditions.menu.GrowthAcceleratorMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server payload that cycles a Growth Accelerator's {@code RedstoneMode}.
 */
public record CycleRedstoneModePayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<CycleRedstoneModePayload> TYPE = new Type<>(SimplyAdditions.id("cycle_redstone_mode"));

    public static final StreamCodec<ByteBuf, CycleRedstoneModePayload> STREAM_CODEC =
            BlockPos.STREAM_CODEC.map(CycleRedstoneModePayload::new, CycleRedstoneModePayload::pos);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CycleRedstoneModePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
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
    }
}
