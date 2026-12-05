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
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-only mod event bus subscriber for registering container screens and block entity renderers.
 */
@Mod.EventBusSubscriber(modid = SimplyAdditions.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SimplyAdditionsClient {
    private SimplyAdditionsClient() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.GROWTH_ACCELERATOR.get(), GrowthAcceleratorScreen::new);
            MenuScreens.register(ModMenus.COAL_GENERATOR.get(), CoalGeneratorScreen::new);
            MenuScreens.register(ModMenus.SOLAR_PANEL.get(), SolarPanelScreen::new);
            MenuScreens.register(ModMenus.ENRICHMENT_CHAMBER.get(), EnrichmentChamberScreen::new);
            MenuScreens.register(ModMenus.ENERGY_CELL.get(), EnergyCellScreen::new);
            MenuScreens.register(ModMenus.CONDUIT_FILTER.get(), ConduitFilterScreen::new);
            MenuScreens.register(ModMenus.SIMPLY_ASSEMBLER.get(), SimplyAssemblerScreen::new);
        });
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CONDUIT.get(), ConduitBundleRenderer::new);
    }
}
