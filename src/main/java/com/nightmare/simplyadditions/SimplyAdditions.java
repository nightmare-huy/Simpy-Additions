package com.nightmare.simplyadditions;

import com.mojang.logging.LogUtils;
import com.nightmare.simplyadditions.network.ModNetworking;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.registry.ModCreativeTabs;
import com.nightmare.simplyadditions.registry.ModDataComponents;
import com.nightmare.simplyadditions.registry.ModItems;
import com.nightmare.simplyadditions.registry.ModMenus;
import com.nightmare.simplyadditions.registry.ModRecipes;
import com.nightmare.simplyadditions.util.ConduitType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.slf4j.Logger;

/**
 * Main entrypoint for Simply Additions by Nightmare (Minecraft 1.21.1 / NeoForge).
 */
@Mod(SimplyAdditions.MOD_ID)
public class SimplyAdditions {
    public static final String MOD_ID = "simplyadditions";
    /** Previous mod ID used in v1.0.0–v1.0.2, retained solely for NeoForge registry save-migration aliases. */
    public static final String LEGACY_MOD_ID = "simpyadditions";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SimplyAdditions(IEventBus modEventBus, ModContainer modContainer) {
        ModDataComponents.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModRecipes.register(modEventBus);
        ModMenus.register(modEventBus);
        ModCreativeTabs.register(modEventBus);

        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(ModNetworking::register);

        LOGGER.info("Simply Additions initialized.");
    }

    /**
     * Registers NeoForge Energy and Item capabilities for all machines, Energy Cells, and Conduits.
     */
    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Growth Accelerator: accepts FE from any side
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.GROWTH_ACCELERATOR.get(),
                (be, side) -> be.getEnergyStorage()
        );

        // Coal Generator: outputs FE to all 6 sides and accepts fuel via ItemHandler
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.COAL_GENERATOR.get(),
                (be, side) -> be.getEnergyStorage()
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.COAL_GENERATOR.get(),
                (be, side) -> be.getItemHandler()
        );

        // Solar Panel: outputs FE downward and to all 4 horizontal sides (top is the solar cell)
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.SOLAR_PANEL.get(),
                (be, side) -> side == Direction.UP ? null : be.getEnergyStorage()
        );

        // Enrichment Chamber: accepts FE from any side; automation ItemHandler inserts into 0..3 and extracts from 4
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.ENRICHMENT_CHAMBER.get(),
                (be, side) -> be.getEnergyStorage()
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.ENRICHMENT_CHAMBER.get(),
                (be, side) -> be.getAutomationHandler()
        );

        // Energy Storage Cells: 64-bit long-backed sided IEnergyStorage honoring INPUT / OUTPUT / DISABLED
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.ENERGY_CELL.get(),
                (be, side) -> be.getEnergyCapability(side)
        );

        // Energy Conduits: direct-routing receiver proxy so auto-pushing generators feed straight into networks
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.CONDUIT.get(),
                (be, side) -> be.getConduitType() == ConduitType.ENERGY ? be.getEnergyReceiverProxy(side) : null
        );

        // Simply Assemblers (3 Tiers): accepts FE from any side; automation inserts into 0..8 and extracts from 9
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.SIMPLY_ASSEMBLER.get(),
                (be, side) -> be.getEnergyStorage()
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.SIMPLY_ASSEMBLER.get(),
                (be, side) -> be.getAutomationHandler()
        );
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static ResourceLocation legacyId(String path) {
        return ResourceLocation.fromNamespaceAndPath(LEGACY_MOD_ID, path);
    }
}
