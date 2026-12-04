package com.nightmare.simplyadditions.registry;

import com.mojang.serialization.Codec;
import com.nightmare.simplyadditions.SimplyAdditions;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers NeoForge 1.21.1 {@link DataComponentType} entries used to persist
 * 64-bit FE values and 6-side I/O configurations on Energy Cell items.
 */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SimplyAdditions.MOD_ID);

    /** Stored 64-bit Forge Energy ({@code long}) inside an Energy Cell item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> STORED_ENERGY =
            DATA_COMPONENTS.registerComponentType("stored_energy", builder -> builder
                    .persistent(Codec.LONG)
                    .networkSynchronized(ByteBufCodecs.VAR_LONG));

    /** Packed 12-bit mask of all 6 {@code SideIoMode} settings (2 bits per {@code Direction.get3DDataValue()}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SIDE_CONFIG =
            DATA_COMPONENTS.registerComponentType("side_config", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModDataComponents() {
    }

    public static void register(IEventBus modEventBus) {
        // Seamless world-save migration from v1.0.0–v1.0.2 Energy Cell DataComponents
        DATA_COMPONENTS.addAlias(SimplyAdditions.legacyId("stored_energy"), STORED_ENERGY.getId());
        DATA_COMPONENTS.addAlias(SimplyAdditions.legacyId("side_config"), SIDE_CONFIG.getId());
        DATA_COMPONENTS.register(modEventBus);
    }
}
