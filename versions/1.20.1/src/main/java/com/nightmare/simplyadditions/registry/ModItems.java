package com.nightmare.simplyadditions.registry;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.item.AlloyIngotItem;
import com.nightmare.simplyadditions.item.SimplyWrenchItem;
import com.nightmare.simplyadditions.util.AlloyTier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SimplyAdditions.MOD_ID);

    public static final RegistryObject<AlloyIngotItem> FERRO_FLUX_ALLOY = ITEMS.register("ferro_flux_alloy",
            () -> new AlloyIngotItem(new Item.Properties().rarity(Rarity.UNCOMMON), AlloyTier.FERRO_FLUX));

    public static final RegistryObject<AlloyIngotItem> VOID_GOLD_ALLOY = ITEMS.register("void_gold_alloy",
            () -> new AlloyIngotItem(new Item.Properties().rarity(Rarity.RARE), AlloyTier.VOID_GOLD));

    public static final RegistryObject<AlloyIngotItem> SIMPLYRIUM_ALLOY = ITEMS.register("simplyrium_alloy",
            () -> new AlloyIngotItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant(), AlloyTier.SIMPLYRIUM));

    public static final RegistryObject<SimplyWrenchItem> SIMPLY_WRENCH = ITEMS.register("simply_wrench",
            () -> new SimplyWrenchItem(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
