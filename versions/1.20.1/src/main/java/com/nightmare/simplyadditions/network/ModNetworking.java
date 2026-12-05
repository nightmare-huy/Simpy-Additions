package com.nightmare.simplyadditions.network;

import com.nightmare.simplyadditions.SimplyAdditions;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

/**
 * Forge 1.20.1 {@link SimpleChannel} networking for Simply Additions.
 */
public final class ModNetworking {
    private static final String PROTOCOL_VERSION = "2";
    private static SimpleChannel channel;

    private ModNetworking() {
    }

    public static void register() {
        channel = NetworkRegistry.newSimpleChannel(
                SimplyAdditions.id("main"),
                () -> PROTOCOL_VERSION,
                PROTOCOL_VERSION::equals,
                PROTOCOL_VERSION::equals
        );

        int id = 0;
        channel.registerMessage(id++, SetRadiusPayload.class,
                SetRadiusPayload::encode, SetRadiusPayload::decode, SetRadiusPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        channel.registerMessage(id++, CycleRedstoneModePayload.class,
                CycleRedstoneModePayload::encode, CycleRedstoneModePayload::decode, CycleRedstoneModePayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        channel.registerMessage(id++, ToggleAreaRenderPayload.class,
                ToggleAreaRenderPayload::encode, ToggleAreaRenderPayload::decode, ToggleAreaRenderPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        channel.registerMessage(id++, CycleCellSidePayload.class,
                CycleCellSidePayload::encode, CycleCellSidePayload::decode, CycleCellSidePayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        channel.registerMessage(id++, ConduitFilterPayload.class,
                ConduitFilterPayload::encode, ConduitFilterPayload::decode, ConduitFilterPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendToServer(Object message) {
        if (channel != null) {
            channel.sendToServer(message);
        }
    }
}
