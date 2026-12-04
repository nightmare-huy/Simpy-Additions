package com.nightmare.simplyadditions.util;

import net.minecraft.util.StringRepresentable;

/**
 * Blockstate connection mode for each of the 6 arms of a conduit block.
 */
public enum ConduitSideMode implements StringRepresentable {
    /** No neighboring conduit or compatible handler. */
    NONE("none"),
    /** Connected directly to an adjacent conduit of the same {@link ConduitType}. */
    CONNECT("connect"),
    /** Connected to a neighboring handler (receives resources pushed by the network). */
    INSERT("insert"),
    /** Connected to a neighboring handler (actively extracts resources into the network, with 9-slot filter). */
    EXTRACT("extract");

    private final String id;

    ConduitSideMode(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public boolean isConnected() {
        return this != NONE;
    }

    public boolean isEndpoint() {
        return this == INSERT || this == EXTRACT;
    }
}
