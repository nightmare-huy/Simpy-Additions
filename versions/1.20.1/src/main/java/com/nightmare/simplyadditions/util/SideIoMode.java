package com.nightmare.simplyadditions.util;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * Per-side I/O mode for Energy Storage Cells ({@code Input} [Blue], {@code Output} [Orange], {@code Disabled} [Gray]).
 */
public enum SideIoMode implements StringRepresentable {
    INPUT("input", 0, 0xFF2563EB, 0xFF60A5FA, ChatFormatting.BLUE),
    OUTPUT("output", 1, 0xFFEA580C, 0xFFFB923C, ChatFormatting.GOLD),
    DISABLED("disabled", 2, 0xFF6B7280, 0xFF9CA3AF, ChatFormatting.GRAY);

    public static final Codec<SideIoMode> CODEC = StringRepresentable.fromEnum(SideIoMode::values);
    private static final SideIoMode[] VALUES = values();

    private final String id;
    private final int index;
    private final int fillColor;
    private final int highlightColor;
    private final ChatFormatting chatColor;

    SideIoMode(String id, int index, int fillColor, int highlightColor, ChatFormatting chatColor) {
        this.id = id;
        this.index = index;
        this.fillColor = fillColor;
        this.highlightColor = highlightColor;
        this.chatColor = chatColor;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public int getIndex() {
        return index;
    }

    public int getFillColor() {
        return fillColor;
    }

    public int getHighlightColor() {
        return highlightColor;
    }

    public ChatFormatting getChatColor() {
        return chatColor;
    }

    public boolean allowsInput() {
        return this == INPUT;
    }

    public boolean allowsOutput() {
        return this == OUTPUT;
    }

    public SideIoMode next() {
        return VALUES[(this.ordinal() + 1) % VALUES.length];
    }

    public Component getDisplayName() {
        return Component.translatable("gui.simplyadditions.side_mode." + id).withStyle(chatColor);
    }

    public static SideIoMode byIndex(int index) {
        if (index < 0 || index >= VALUES.length) {
            return DISABLED;
        }
        return VALUES[index];
    }
}
