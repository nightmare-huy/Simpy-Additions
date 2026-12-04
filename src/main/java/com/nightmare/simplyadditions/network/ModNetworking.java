package com.nightmare.simplyadditions.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers all NeoForge 1.21.1 {@code CustomPacketPayload} channels for Simply Additions.
 */
public final class ModNetworking {
    private static final String PROTOCOL_VERSION = "2";

    private ModNetworking() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        registrar.playToServer(
                SetRadiusPayload.TYPE,
                SetRadiusPayload.STREAM_CODEC,
                SetRadiusPayload::handle
        );
        registrar.playToServer(
                CycleRedstoneModePayload.TYPE,
                CycleRedstoneModePayload.STREAM_CODEC,
                CycleRedstoneModePayload::handle
        );
        registrar.playToServer(
                ToggleAreaRenderPayload.TYPE,
                ToggleAreaRenderPayload.STREAM_CODEC,
                ToggleAreaRenderPayload::handle
        );
        registrar.playToServer(
                CycleCellSidePayload.TYPE,
                CycleCellSidePayload.STREAM_CODEC,
                CycleCellSidePayload::handle
        );
        registrar.playToServer(
                ConduitFilterPayload.TYPE,
                ConduitFilterPayload.STREAM_CODEC,
                ConduitFilterPayload::handle
        );
    }
}
