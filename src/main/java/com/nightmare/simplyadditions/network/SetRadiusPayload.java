package com.nightmare.simplyadditions.network;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.blockentity.GrowthAcceleratorBlockEntity;
import com.nightmare.simplyadditions.menu.GrowthAcceleratorMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server payload that adjusts a Growth Accelerator's working radius by {@code delta}.
 */
public record SetRadiusPayload(BlockPos pos, int delta) implements CustomPacketPayload {
    public static final Type<SetRadiusPayload> TYPE = new Type<>(SimplyAdditions.id("set_radius"));

    public static final StreamCodec<ByteBuf, SetRadiusPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetRadiusPayload::pos,
            ByteBufCodecs.VAR_INT, SetRadiusPayload::delta,
            SetRadiusPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SetRadiusPayload payload, IPayloadContext context) {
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
                int clampedDelta = Math.max(-16, Math.min(16, payload.delta()));
                be.adjustRadius(clampedDelta);
            }
        });
    }
}
