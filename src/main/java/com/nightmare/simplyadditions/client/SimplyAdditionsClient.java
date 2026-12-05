package com.nightmare.simplyadditions.client;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.client.screen.CoalGeneratorScreen;
import com.nightmare.simplyadditions.client.screen.ConduitFilterScreen;
import com.nightmare.simplyadditions.client.screen.EnergyCellScreen;
import com.nightmare.simplyadditions.client.screen.EnrichmentChamberScreen;
import com.nightmare.simplyadditions.client.screen.GrowthAcceleratorScreen;
import com.nightmare.simplyadditions.client.screen.SimplyAssemblerScreen;
import com.nightmare.simplyadditions.client.screen.SolarPanelScreen;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * Client-only mod event bus subscriber for registering container screens.
 */
@EventBusSubscriber(modid = SimplyAdditions.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SimplyAdditionsClient {
    private SimplyAdditionsClient() {
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.GROWTH_ACCELERATOR.get(), GrowthAcceleratorScreen::new);
        event.register(ModMenus.COAL_GENERATOR.get(), CoalGeneratorScreen::new);
        event.register(ModMenus.SOLAR_PANEL.get(), SolarPanelScreen::new);
        event.register(ModMenus.ENRICHMENT_CHAMBER.get(), EnrichmentChamberScreen::new);
        event.register(ModMenus.ENERGY_CELL.get(), EnergyCellScreen::new);
        event.register(ModMenus.CONDUIT_FILTER.get(), ConduitFilterScreen::new);
        event.register(ModMenus.SIMPLY_ASSEMBLER.get(), SimplyAssemblerScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CONDUIT.get(), ConduitBundleRenderer::new);
    }
}
