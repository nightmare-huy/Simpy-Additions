package com.nightmare.simplyadditions.network;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.blockentity.ConduitBlockEntity;
import com.nightmare.simplyadditions.menu.ConduitFilterMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server payload controlling a conduit's 9-slot {@code EXTRACT} filter
 * ({@code action = 0}: toggle Whitelist/Blacklist, {@code action = 1}: clear all 9 slots).
 */
public record ConduitFilterPayload(BlockPos pos, int sideIndex, int action) implements CustomPacketPayload {
    public static final int ACTION_TOGGLE_MODE = 0;
    public static final int ACTION_CLEAR = 1;

    public static final Type<ConduitFilterPayload> TYPE = new Type<>(SimplyAdditions.id("conduit_filter_action"));

    public static final StreamCodec<ByteBuf, ConduitFilterPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ConduitFilterPayload::pos,
            ByteBufCodecs.VAR_INT, ConduitFilterPayload::sideIndex,
            ByteBufCodecs.VAR_INT, ConduitFilterPayload::action,
            ConduitFilterPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ConduitFilterPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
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
    }
}
