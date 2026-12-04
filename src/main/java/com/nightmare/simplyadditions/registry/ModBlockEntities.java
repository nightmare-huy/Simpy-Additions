package com.nightmare.simplyadditions.registry;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.blockentity.CoalGeneratorBlockEntity;
import com.nightmare.simplyadditions.blockentity.ConduitBlockEntity;
import com.nightmare.simplyadditions.blockentity.EnergyCellBlockEntity;
import com.nightmare.simplyadditions.blockentity.EnrichmentChamberBlockEntity;
import com.nightmare.simplyadditions.blockentity.GrowthAcceleratorBlockEntity;
import com.nightmare.simplyadditions.blockentity.SimplyAssemblerBlockEntity;
import com.nightmare.simplyadditions.blockentity.SolarPanelBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SimplyAdditions.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GrowthAcceleratorBlockEntity>> GROWTH_ACCELERATOR =
            BLOCK_ENTITIES.register("growth_accelerator", () -> BlockEntityType.Builder.of(
                    GrowthAcceleratorBlockEntity::new,
                    ModBlocks.BASIC_GROWTH_ACCELERATOR.get(),
                    ModBlocks.ADVANCED_GROWTH_ACCELERATOR.get(),
                    ModBlocks.ELITE_GROWTH_ACCELERATOR.get(),
                    ModBlocks.ULTIMATE_GROWTH_ACCELERATOR.get(),
                    ModBlocks.SUPREME_GROWTH_ACCELERATOR.get()
            ).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoalGeneratorBlockEntity>> COAL_GENERATOR =
            BLOCK_ENTITIES.register("coal_generator", () -> BlockEntityType.Builder.of(
                    CoalGeneratorBlockEntity::new,
                    ModBlocks.BASIC_COAL_GENERATOR.get(),
                    ModBlocks.ADVANCED_COAL_GENERATOR.get(),
                    ModBlocks.ELITE_COAL_GENERATOR.get(),
                    ModBlocks.ULTIMATE_COAL_GENERATOR.get(),
                    ModBlocks.SUPREME_COAL_GENERATOR.get()
            ).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolarPanelBlockEntity>> SOLAR_PANEL =
            BLOCK_ENTITIES.register("solar_panel", () -> BlockEntityType.Builder.of(
                    SolarPanelBlockEntity::new,
                    ModBlocks.BASIC_SOLAR_PANEL.get(),
                    ModBlocks.ADVANCED_SOLAR_PANEL.get(),
                    ModBlocks.ELITE_SOLAR_PANEL.get(),
                    ModBlocks.ULTIMATE_SOLAR_PANEL.get(),
                    ModBlocks.SUPREME_SOLAR_PANEL.get()
            ).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnrichmentChamberBlockEntity>> ENRICHMENT_CHAMBER =
            BLOCK_ENTITIES.register("enrichment_chamber", () -> BlockEntityType.Builder.of(
                    EnrichmentChamberBlockEntity::new,
                    ModBlocks.ENRICHMENT_CHAMBER.get()
            ).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyCellBlockEntity>> ENERGY_CELL =
            BLOCK_ENTITIES.register("energy_cell", () -> BlockEntityType.Builder.of(
                    EnergyCellBlockEntity::new,
                    ModBlocks.FERRO_FLUX_ENERGY_CELL.get(),
                    ModBlocks.VOID_GOLD_ENERGY_CELL.get(),
                    ModBlocks.SIMPLYRIUM_ENERGY_CELL.get()
            ).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConduitBlockEntity>> CONDUIT =
            BLOCK_ENTITIES.register("conduit", () -> BlockEntityType.Builder.of(
                    ConduitBlockEntity::new,
                    ModBlocks.FERRO_FLUX_ENERGY_CONDUIT.get(),
                    ModBlocks.VOID_GOLD_ENERGY_CONDUIT.get(),
                    ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get(),
                    ModBlocks.FERRO_FLUX_ITEM_CONDUIT.get(),
                    ModBlocks.VOID_GOLD_ITEM_CONDUIT.get(),
                    ModBlocks.SIMPLYRIUM_ITEM_CONDUIT.get(),
                    ModBlocks.FERRO_FLUX_FLUID_CONDUIT.get(),
                    ModBlocks.VOID_GOLD_FLUID_CONDUIT.get(),
                    ModBlocks.SIMPLYRIUM_FLUID_CONDUIT.get(),
                    ModBlocks.FERRO_FLUX_CHEMICAL_CONDUIT.get(),
                    ModBlocks.VOID_GOLD_CHEMICAL_CONDUIT.get(),
                    ModBlocks.SIMPLYRIUM_CHEMICAL_CONDUIT.get()
            ).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SimplyAssemblerBlockEntity>> SIMPLY_ASSEMBLER =
            BLOCK_ENTITIES.register("simply_assembler", () -> BlockEntityType.Builder.of(
                    SimplyAssemblerBlockEntity::new,
                    ModBlocks.BASIC_ASSEMBLER.get(),
                    ModBlocks.ADVANCED_ASSEMBLER.get(),
                    ModBlocks.ULTIMATE_ASSEMBLER.get()
            ).build(null));

    private ModBlockEntities() {
    }

    public static void register(IEventBus modEventBus) {
        // Seamless world-save migration from v1.0.0–v1.0.2 block entities
        BLOCK_ENTITIES.getEntries().forEach(holder -> {
            String newPath = holder.getId().getPath();
            String oldPath = newPath.equals("simply_assembler") ? "simpy_assembler" : newPath;
            BLOCK_ENTITIES.addAlias(SimplyAdditions.legacyId(oldPath), holder.getId());
        });
        BLOCK_ENTITIES.register(modEventBus);
    }
}
