package com.nightmare.simplyadditions.registry;

import com.nightmare.simplyadditions.SimplyAdditions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SimplyAdditions.MOD_ID);

    public static final RegistryObject<CreativeModeTab> SIMPLY_TAB =
            CREATIVE_TABS.register("simply_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.simplyadditions"))
                    .icon(() -> new ItemStack(ModBlocks.SUPREME_GROWTH_ACCELERATOR.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.SIMPLY_WRENCH.get());
                        output.accept(ModItems.FERRO_FLUX_ALLOY.get());
                        output.accept(ModItems.VOID_GOLD_ALLOY.get());
                        output.accept(ModItems.SIMPLYRIUM_ALLOY.get());
                        output.accept(ModBlocks.ENRICHMENT_CHAMBER.get());

                        output.accept(ModBlocks.BASIC_ASSEMBLER.get());
                        output.accept(ModBlocks.ADVANCED_ASSEMBLER.get());
                        output.accept(ModBlocks.ULTIMATE_ASSEMBLER.get());

                        output.accept(ModBlocks.FERRO_FLUX_ENERGY_CELL.get());
                        output.accept(ModBlocks.VOID_GOLD_ENERGY_CELL.get());
                        output.accept(ModBlocks.SIMPLYRIUM_ENERGY_CELL.get());

                        output.accept(ModBlocks.FERRO_FLUX_ENERGY_CONDUIT.get());
                        output.accept(ModBlocks.VOID_GOLD_ENERGY_CONDUIT.get());
                        output.accept(ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get());
                        output.accept(ModBlocks.FERRO_FLUX_ITEM_CONDUIT.get());
                        output.accept(ModBlocks.VOID_GOLD_ITEM_CONDUIT.get());
                        output.accept(ModBlocks.SIMPLYRIUM_ITEM_CONDUIT.get());
                        output.accept(ModBlocks.FERRO_FLUX_FLUID_CONDUIT.get());
                        output.accept(ModBlocks.VOID_GOLD_FLUID_CONDUIT.get());
                        output.accept(ModBlocks.SIMPLYRIUM_FLUID_CONDUIT.get());
                        output.accept(ModBlocks.FERRO_FLUX_CHEMICAL_CONDUIT.get());
                        output.accept(ModBlocks.VOID_GOLD_CHEMICAL_CONDUIT.get());
                        output.accept(ModBlocks.SIMPLYRIUM_CHEMICAL_CONDUIT.get());

                        output.accept(ModBlocks.BASIC_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.ADVANCED_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.ELITE_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.ULTIMATE_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.SUPREME_GROWTH_ACCELERATOR.get());

                        output.accept(ModBlocks.BASIC_COAL_GENERATOR.get());
                        output.accept(ModBlocks.ADVANCED_COAL_GENERATOR.get());
                        output.accept(ModBlocks.ELITE_COAL_GENERATOR.get());
                        output.accept(ModBlocks.ULTIMATE_COAL_GENERATOR.get());
                        output.accept(ModBlocks.SUPREME_COAL_GENERATOR.get());

                        output.accept(ModBlocks.BASIC_SOLAR_PANEL.get());
                        output.accept(ModBlocks.ADVANCED_SOLAR_PANEL.get());
                        output.accept(ModBlocks.ELITE_SOLAR_PANEL.get());
                        output.accept(ModBlocks.ULTIMATE_SOLAR_PANEL.get());
                        output.accept(ModBlocks.SUPREME_SOLAR_PANEL.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modEventBus) {
        CREATIVE_TABS.register(modEventBus);
    }
}
