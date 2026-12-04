package com.simpy.simpyadditions.registry;

import com.simpy.simpyadditions.SimpyAdditions;
import com.simpy.simpyadditions.item.AlloyIngotItem;
import com.simpy.simpyadditions.item.SimpyWrenchItem;
import com.simpy.simpyadditions.util.AlloyTier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers all standalone items (3 custom metallurgy alloys + Simpy Wrench) and holds
 * the item {@link DeferredRegister} used by {@link ModBlocks} for block items.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SimpyAdditions.MOD_ID);

    // --- Custom Metallurgy Alloys (3 Tiers) ---
    public static final DeferredItem<AlloyIngotItem> FERRO_FLUX_ALLOY = ITEMS.register("ferro_flux_alloy",
            () -> new AlloyIngotItem(new Item.Properties().rarity(Rarity.UNCOMMON), AlloyTier.FERRO_FLUX));

    public static final DeferredItem<AlloyIngotItem> VOID_GOLD_ALLOY = ITEMS.register("void_gold_alloy",
            () -> new AlloyIngotItem(new Item.Properties().rarity(Rarity.RARE), AlloyTier.VOID_GOLD));

    public static final DeferredItem<AlloyIngotItem> SIMPYRIUM_ALLOY = ITEMS.register("simpyrium_alloy",
            () -> new AlloyIngotItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant(), AlloyTier.SIMPYRIUM));

    // --- Tools ---
    public static final DeferredItem<SimpyWrenchItem> SIMPY_WRENCH = ITEMS.register("simpy_wrench",
            () -> new SimpyWrenchItem(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
