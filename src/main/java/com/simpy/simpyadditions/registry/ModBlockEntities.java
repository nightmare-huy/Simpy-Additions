package com.simpy.simpyadditions.registry;

import com.simpy.simpyadditions.SimpyAdditions;
import com.simpy.simpyadditions.blockentity.CoalGeneratorBlockEntity;
import com.simpy.simpyadditions.blockentity.ConduitBlockEntity;
import com.simpy.simpyadditions.blockentity.EnergyCellBlockEntity;
import com.simpy.simpyadditions.blockentity.EnrichmentChamberBlockEntity;
import com.simpy.simpyadditions.blockentity.GrowthAcceleratorBlockEntity;
import com.simpy.simpyadditions.blockentity.SimpyAssemblerBlockEntity;
import com.simpy.simpyadditions.blockentity.SolarPanelBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SimpyAdditions.MOD_ID);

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
                    ModBlocks.SIMPYRIUM_ENERGY_CELL.get()
            ).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConduitBlockEntity>> CONDUIT =
            BLOCK_ENTITIES.register("conduit", () -> BlockEntityType.Builder.of(
                    ConduitBlockEntity::new,
                    ModBlocks.FERRO_FLUX_ENERGY_CONDUIT.get(),
                    ModBlocks.VOID_GOLD_ENERGY_CONDUIT.get(),
                    ModBlocks.SIMPYRIUM_ENERGY_CONDUIT.get(),
                    ModBlocks.FERRO_FLUX_ITEM_CONDUIT.get(),
                    ModBlocks.VOID_GOLD_ITEM_CONDUIT.get(),
                    ModBlocks.SIMPYRIUM_ITEM_CONDUIT.get(),
                    ModBlocks.FERRO_FLUX_FLUID_CONDUIT.get(),
                    ModBlocks.VOID_GOLD_FLUID_CONDUIT.get(),
                    ModBlocks.SIMPYRIUM_FLUID_CONDUIT.get(),
                    ModBlocks.FERRO_FLUX_CHEMICAL_CONDUIT.get(),
                    ModBlocks.VOID_GOLD_CHEMICAL_CONDUIT.get(),
                    ModBlocks.SIMPYRIUM_CHEMICAL_CONDUIT.get()
            ).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SimpyAssemblerBlockEntity>> SIMPY_ASSEMBLER =
            BLOCK_ENTITIES.register("simpy_assembler", () -> BlockEntityType.Builder.of(
                    SimpyAssemblerBlockEntity::new,
                    ModBlocks.BASIC_ASSEMBLER.get(),
                    ModBlocks.ADVANCED_ASSEMBLER.get(),
                    ModBlocks.ULTIMATE_ASSEMBLER.get()
            ).build(null));

    private ModBlockEntities() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }
}
