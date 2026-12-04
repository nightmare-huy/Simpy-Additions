package com.nightmare.simplyadditions.registry;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.item.AlloyIngotItem;
import com.nightmare.simplyadditions.item.SimplyWrenchItem;
import com.nightmare.simplyadditions.util.AlloyTier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers all standalone items (3 custom metallurgy alloys + Simply Wrench) and holds
 * the item {@link DeferredRegister} used by {@link ModBlocks} for block items.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SimplyAdditions.MOD_ID);

    // --- Custom Metallurgy Alloys (3 Tiers) ---
    public static final DeferredItem<AlloyIngotItem> FERRO_FLUX_ALLOY = ITEMS.register("ferro_flux_alloy",
            () -> new AlloyIngotItem(new Item.Properties().rarity(Rarity.UNCOMMON), AlloyTier.FERRO_FLUX));

    public static final DeferredItem<AlloyIngotItem> VOID_GOLD_ALLOY = ITEMS.register("void_gold_alloy",
            () -> new AlloyIngotItem(new Item.Properties().rarity(Rarity.RARE), AlloyTier.VOID_GOLD));

    public static final DeferredItem<AlloyIngotItem> SIMPLYRIUM_ALLOY = ITEMS.register("simplyrium_alloy",
            () -> new AlloyIngotItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant(), AlloyTier.SIMPLYRIUM));

    // --- Tools ---
    public static final DeferredItem<SimplyWrenchItem> SIMPLY_WRENCH = ITEMS.register("simply_wrench",
            () -> new SimplyWrenchItem(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }

    public static void register(IEventBus modEventBus) {
        // Seamless world-save migration from v1.0.0–v1.0.2 standalone items
        ITEMS.addAlias(SimplyAdditions.legacyId("ferro_flux_alloy"), FERRO_FLUX_ALLOY.getId());
        ITEMS.addAlias(SimplyAdditions.legacyId("void_gold_alloy"), VOID_GOLD_ALLOY.getId());
        ITEMS.addAlias(SimplyAdditions.legacyId("simpyrium_alloy"), SIMPLYRIUM_ALLOY.getId());
        ITEMS.addAlias(SimplyAdditions.legacyId("simpy_wrench"), SIMPLY_WRENCH.getId());
        ITEMS.register(modEventBus);
    }
}
