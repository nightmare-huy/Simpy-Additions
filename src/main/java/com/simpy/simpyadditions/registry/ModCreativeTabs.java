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
                        // Growth Accelerators
                        output.accept(ModBlocks.BASIC_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.ADVANCED_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.ELITE_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.ULTIMATE_GROWTH_ACCELERATOR.get());
                        output.accept(ModBlocks.SUPREME_GROWTH_ACCELERATOR.get());

                        // Coal Generators
                        output.accept(ModBlocks.BASIC_COAL_GENERATOR.get());
                        output.accept(ModBlocks.ADVANCED_COAL_GENERATOR.get());
                        output.accept(ModBlocks.ELITE_COAL_GENERATOR.get());
                        output.accept(ModBlocks.ULTIMATE_COAL_GENERATOR.get());
                        output.accept(ModBlocks.SUPREME_COAL_GENERATOR.get());

                        // Solar Panels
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
