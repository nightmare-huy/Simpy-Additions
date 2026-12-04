package com.nightmare.simplyadditions.util;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * Resource transport category handled by a Supercharged Conduit.
 */
public enum ConduitType implements StringRepresentable {
    ENERGY("energy"),
    ITEM("item"),
    FLUID("fluid"),
    CHEMICAL("chemical");

    public static final Codec<ConduitType> CODEC = StringRepresentable.fromEnum(ConduitType::values);

    private final String id;

    ConduitType(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String getId() {
        return id;
    }
}
