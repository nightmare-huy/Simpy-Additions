package com.simpy.simpyadditions.registry;

import com.simpy.simpyadditions.SimpyAdditions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SimpyAdditions.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SIMPY_TAB =
            CREATIVE_TABS.register("simpy_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.simpyadditions"))
                    .icon(() -> new ItemStack(ModBlocks.SUPREME_GROWTH_ACCELERATOR.get()))
                    .displayItems((parameters, output) -> {
                        // Metallurgy & Tools
                        output.accept(ModItems.SIMPY_WRENCH.get());
                        output.accept(ModItems.FERRO_FLUX_ALLOY.get());
                        output.accept(ModItems.VOID_GOLD_ALLOY.get());
                        output.accept(ModItems.SIMPYRIUM_ALLOY.get());
                        output.accept(ModBlocks.ENRICHMENT_CHAMBER.get());

                        // Simpy Assemblers (3 Progression Tiers)
                        output.accept(ModBlocks.BASIC_ASSEMBLER.get());
                        output.accept(ModBlocks.ADVANCED_ASSEMBLER.get());
                        output.accept(ModBlocks.ULTIMATE_ASSEMBLER.get());

                        // Energy Storage Cells (3 Tiers)
                        output.accept(ModBlocks.FERRO_FLUX_ENERGY_CELL.get());
                        output.accept(ModBlocks.VOID_GOLD_ENERGY_CELL.get());
                        output.accept(ModBlocks.SIMPYRIUM_ENERGY_CELL.get());

                        // Supercharged Conduits (12 Blocks)
                        output.accept(ModBlocks.FERRO_FLUX_ENERGY_CONDUIT.get());
                        output.accept(ModBlocks.VOID_GOLD_ENERGY_CONDUIT.get());
                        output.accept(ModBlocks.SIMPYRIUM_ENERGY_CONDUIT.get());
                        output.accept(ModBlocks.FERRO_FLUX_ITEM_CONDUIT.get());
                        output.accept(ModBlocks.VOID_GOLD_ITEM_CONDUIT.get());
                        output.accept(ModBlocks.SIMPYRIUM_ITEM_CONDUIT.get());
                        output.accept(ModBlocks.FERRO_FLUX_FLUID_CONDUIT.get());
                        output.accept(ModBlocks.VOID_GOLD_FLUID_CONDUIT.get());
                        output.accept(ModBlocks.SIMPYRIUM_FLUID_CONDUIT.get());
                        output.accept(ModBlocks.FERRO_FLUX_CHEMICAL_CONDUIT.get());
                        output.accept(ModBlocks.VOID_GOLD_CHEMICAL_CONDUIT.get());
                        output.accept(ModBlocks.SIMPYRIUM_CHEMICAL_CONDUIT.get());

                        // Growth Accelerators (5 Tiers)
                        output.accept(ModBlocks.BASIC_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.ADVANCED_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.ELITE_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.ULTIMATE_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.SUPREME_GROWTH_ACCELERATOR.get());

                        // Coal Generators (5 Tiers)
                        output.accept(ModBlocks.BASIC_COAL_GENERATOR.get());
                        output.accept(ModBlocks.ADVANCED_COAL_GENERATOR.get());
                        output.accept(ModBlocks.ELITE_COAL_GENERATOR.get());
                        output.accept(ModBlocks.ULTIMATE_COAL_GENERATOR.get());
                        output.accept(ModBlocks.SUPREME_COAL_GENERATOR.get());

                        // Solar Panels (5 Tiers)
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
