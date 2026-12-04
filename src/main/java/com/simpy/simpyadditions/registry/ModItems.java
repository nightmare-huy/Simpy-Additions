package com.simpy.simpyadditions.registry;

import com.simpy.simpyadditions.SimpyAdditions;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Holds the item {@link DeferredRegister}. All machine {@code BlockItem}s are automatically
 * registered via {@link ModBlocks}.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SimpyAdditions.MOD_ID);

    private ModItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
