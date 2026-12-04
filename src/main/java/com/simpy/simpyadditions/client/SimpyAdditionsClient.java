package com.simpy.simpyadditions.client;

import com.simpy.simpyadditions.SimpyAdditions;
import com.simpy.simpyadditions.client.screen.CoalGeneratorScreen;
import com.simpy.simpyadditions.client.screen.ConduitFilterScreen;
import com.simpy.simpyadditions.client.screen.EnergyCellScreen;
import com.simpy.simpyadditions.client.screen.EnrichmentChamberScreen;
import com.simpy.simpyadditions.client.screen.GrowthAcceleratorScreen;
import com.simpy.simpyadditions.client.screen.SimpyAssemblerScreen;
import com.simpy.simpyadditions.client.screen.SolarPanelScreen;
import com.simpy.simpyadditions.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * Client-only mod event bus subscriber for registering container screens.
 */
@EventBusSubscriber(modid = SimpyAdditions.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SimpyAdditionsClient {
    private SimpyAdditionsClient() {
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.GROWTH_ACCELERATOR.get(), GrowthAcceleratorScreen::new);
        event.register(ModMenus.COAL_GENERATOR.get(), CoalGeneratorScreen::new);
        event.register(ModMenus.SOLAR_PANEL.get(), SolarPanelScreen::new);
        event.register(ModMenus.ENRICHMENT_CHAMBER.get(), EnrichmentChamberScreen::new);
        event.register(ModMenus.ENERGY_CELL.get(), EnergyCellScreen::new);
        event.register(ModMenus.CONDUIT_FILTER.get(), ConduitFilterScreen::new);
        event.register(ModMenus.SIMPY_ASSEMBLER.get(), SimpyAssemblerScreen::new);
    }
}
