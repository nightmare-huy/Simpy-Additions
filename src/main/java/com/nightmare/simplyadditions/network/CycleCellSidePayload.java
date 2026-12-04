package com.nightmare.simplyadditions.network;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.blockentity.EnergyCellBlockEntity;
import com.nightmare.simplyadditions.menu.EnergyCellMenu;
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
 * Client-to-server payload cycling the {@code SideIoMode} (Input / Output / Disabled)
 * of a single {@link Direction} on an {@link EnergyCellBlockEntity}.
 */
public record CycleCellSidePayload(BlockPos pos, int directionIndex) implements CustomPacketPayload {
    public static final Type<CycleCellSidePayload> TYPE = new Type<>(SimplyAdditions.id("cycle_cell_side"));

    public static final StreamCodec<ByteBuf, CycleCellSidePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, CycleCellSidePayload::pos,
            ByteBufCodecs.VAR_INT, CycleCellSidePayload::directionIndex,
            CycleCellSidePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CycleCellSidePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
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
    }
}
