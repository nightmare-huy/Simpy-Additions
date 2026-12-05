package com.nightmare.simplyadditions.registry;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.block.BaseConduitBlock;
import com.nightmare.simplyadditions.block.CoalGeneratorBlock;
import com.nightmare.simplyadditions.block.EnergyCellBlock;
import com.nightmare.simplyadditions.block.EnrichmentChamberBlock;
import com.nightmare.simplyadditions.block.GrowthAcceleratorBlock;
import com.nightmare.simplyadditions.block.SimplyAssemblerBlock;
import com.nightmare.simplyadditions.block.SolarPanelBlock;
import com.nightmare.simplyadditions.item.EnergyCellBlockItem;
import com.nightmare.simplyadditions.util.AlloyTier;
import com.nightmare.simplyadditions.util.AssemblerTier;
import com.nightmare.simplyadditions.util.ConduitType;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SimplyAdditions.MOD_ID);

    // =========================================================================
    // PART 1: TIERED MACHINES (15 Blocks)
    // =========================================================================

    // --- Mechanical Growth Accelerators (5 Tiers) ---
    public static final DeferredBlock<GrowthAcceleratorBlock> BASIC_GROWTH_ACCELERATOR =
            registerAccelerator("basic_growth_accelerator", MachineTier.BASIC);
    public static final DeferredBlock<GrowthAcceleratorBlock> ADVANCED_GROWTH_ACCELERATOR =
            registerAccelerator("advanced_growth_accelerator", MachineTier.ADVANCED);
    public static final DeferredBlock<GrowthAcceleratorBlock> ELITE_GROWTH_ACCELERATOR =
            registerAccelerator("elite_growth_accelerator", MachineTier.ELITE);
    public static final DeferredBlock<GrowthAcceleratorBlock> ULTIMATE_GROWTH_ACCELERATOR =
            registerAccelerator("ultimate_growth_accelerator", MachineTier.ULTIMATE);
    public static final DeferredBlock<GrowthAcceleratorBlock> SUPREME_GROWTH_ACCELERATOR =
            registerAccelerator("supreme_growth_accelerator", MachineTier.SUPREME);

    // --- Coal Generators (5 Tiers) ---
    public static final DeferredBlock<CoalGeneratorBlock> BASIC_COAL_GENERATOR =
            registerCoalGenerator("basic_coal_generator", MachineTier.BASIC);
    public static final DeferredBlock<CoalGeneratorBlock> ADVANCED_COAL_GENERATOR =
            registerCoalGenerator("advanced_coal_generator", MachineTier.ADVANCED);
    public static final DeferredBlock<CoalGeneratorBlock> ELITE_COAL_GENERATOR =
            registerCoalGenerator("elite_coal_generator", MachineTier.ELITE);
    public static final DeferredBlock<CoalGeneratorBlock> ULTIMATE_COAL_GENERATOR =
            registerCoalGenerator("ultimate_coal_generator", MachineTier.ULTIMATE);
    public static final DeferredBlock<CoalGeneratorBlock> SUPREME_COAL_GENERATOR =
            registerCoalGenerator("supreme_coal_generator", MachineTier.SUPREME);

    // --- Solar Panels (5 Tiers) ---
    public static final DeferredBlock<SolarPanelBlock> BASIC_SOLAR_PANEL =
            registerSolarPanel("basic_solar_panel", MachineTier.BASIC);
    public static final DeferredBlock<SolarPanelBlock> ADVANCED_SOLAR_PANEL =
            registerSolarPanel("advanced_solar_panel", MachineTier.ADVANCED);
    public static final DeferredBlock<SolarPanelBlock> ELITE_SOLAR_PANEL =
            registerSolarPanel("elite_solar_panel", MachineTier.ELITE);
    public static final DeferredBlock<SolarPanelBlock> ULTIMATE_SOLAR_PANEL =
            registerSolarPanel("ultimate_solar_panel", MachineTier.ULTIMATE);
    public static final DeferredBlock<SolarPanelBlock> SUPREME_SOLAR_PANEL =
            registerSolarPanel("supreme_solar_panel", MachineTier.SUPREME);

    // =========================================================================
    // PART 2: METALLURGY, ENERGY CELLS & SUPERCHARGED CONDUITS (16 Blocks)
    // =========================================================================

    // --- Enrichment Chamber ---
    public static final DeferredBlock<EnrichmentChamberBlock> ENRICHMENT_CHAMBER =
            registerWithItem("enrichment_chamber", () -> new EnrichmentChamberBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(4.0f, 8.0f)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()
                            .lightLevel(state -> state.getValue(EnrichmentChamberBlock.ACTIVE) ? 10 : 0)
            ));

    // --- Energy Storage Cells (3 Tiers, retain FE via DataComponents) ---
    public static final DeferredBlock<EnergyCellBlock> FERRO_FLUX_ENERGY_CELL =
            registerEnergyCell("ferro_flux_energy_cell", AlloyTier.FERRO_FLUX);
    public static final DeferredBlock<EnergyCellBlock> VOID_GOLD_ENERGY_CELL =
            registerEnergyCell("void_gold_energy_cell", AlloyTier.VOID_GOLD);
    public static final DeferredBlock<EnergyCellBlock> SIMPLYRIUM_ENERGY_CELL =
            registerEnergyCell("simplyrium_energy_cell", AlloyTier.SIMPLYRIUM);

    // --- Supercharged Energy Conduits (3 Tiers) ---
    public static final DeferredBlock<BaseConduitBlock> FERRO_FLUX_ENERGY_CONDUIT =
            registerConduit("ferro_flux_energy_conduit", ConduitType.ENERGY, AlloyTier.FERRO_FLUX);
    public static final DeferredBlock<BaseConduitBlock> VOID_GOLD_ENERGY_CONDUIT =
            registerConduit("void_gold_energy_conduit", ConduitType.ENERGY, AlloyTier.VOID_GOLD);
    public static final DeferredBlock<BaseConduitBlock> SIMPLYRIUM_ENERGY_CONDUIT =
            registerConduit("simplyrium_energy_conduit", ConduitType.ENERGY, AlloyTier.SIMPLYRIUM);

    // --- Supercharged Item Conduits (3 Tiers) ---
    public static final DeferredBlock<BaseConduitBlock> FERRO_FLUX_ITEM_CONDUIT =
            registerConduit("ferro_flux_item_conduit", ConduitType.ITEM, AlloyTier.FERRO_FLUX);
    public static final DeferredBlock<BaseConduitBlock> VOID_GOLD_ITEM_CONDUIT =
            registerConduit("void_gold_item_conduit", ConduitType.ITEM, AlloyTier.VOID_GOLD);
    public static final DeferredBlock<BaseConduitBlock> SIMPLYRIUM_ITEM_CONDUIT =
            registerConduit("simplyrium_item_conduit", ConduitType.ITEM, AlloyTier.SIMPLYRIUM);

    // --- Supercharged Fluid Conduits (3 Tiers) ---
    public static final DeferredBlock<BaseConduitBlock> FERRO_FLUX_FLUID_CONDUIT =
            registerConduit("ferro_flux_fluid_conduit", ConduitType.FLUID, AlloyTier.FERRO_FLUX);
    public static final DeferredBlock<BaseConduitBlock> VOID_GOLD_FLUID_CONDUIT =
            registerConduit("void_gold_fluid_conduit", ConduitType.FLUID, AlloyTier.VOID_GOLD);
    public static final DeferredBlock<BaseConduitBlock> SIMPLYRIUM_FLUID_CONDUIT =
            registerConduit("simplyrium_fluid_conduit", ConduitType.FLUID, AlloyTier.SIMPLYRIUM);

    // --- Supercharged Chemical / Gas Conduits (Mekanism Soft Dependency, 3 Tiers) ---
    public static final DeferredBlock<BaseConduitBlock> FERRO_FLUX_CHEMICAL_CONDUIT =
            registerConduit("ferro_flux_chemical_conduit", ConduitType.CHEMICAL, AlloyTier.FERRO_FLUX);
    public static final DeferredBlock<BaseConduitBlock> VOID_GOLD_CHEMICAL_CONDUIT =
            registerConduit("void_gold_chemical_conduit", ConduitType.CHEMICAL, AlloyTier.VOID_GOLD);
    public static final DeferredBlock<BaseConduitBlock> SIMPLYRIUM_CHEMICAL_CONDUIT =
            registerConduit("simplyrium_chemical_conduit", ConduitType.CHEMICAL, AlloyTier.SIMPLYRIUM);

    // =========================================================================
    // PART 3: SIMPLY ASSEMBLERS (3 Progression Tiers)
    // =========================================================================

    public static final DeferredBlock<SimplyAssemblerBlock> BASIC_ASSEMBLER =
            registerAssembler("basic_assembler", AssemblerTier.BASIC);
    public static final DeferredBlock<SimplyAssemblerBlock> ADVANCED_ASSEMBLER =
            registerAssembler("advanced_assembler", AssemblerTier.ADVANCED);
    public static final DeferredBlock<SimplyAssemblerBlock> ULTIMATE_ASSEMBLER =
            registerAssembler("ultimate_assembler", AssemblerTier.ULTIMATE);

    private ModBlocks() {
    }

    private static DeferredBlock<GrowthAcceleratorBlock> registerAccelerator(String name, MachineTier tier) {
        return registerWithItem(name, () -> new GrowthAcceleratorBlock(
                machineProperties(tier)
                        .noOcclusion()
                        .isSuffocating((state, level, pos) -> false)
                        .isViewBlocking((state, level, pos) -> false)
                        .lightLevel(state -> state.getValue(GrowthAcceleratorBlock.ACTIVE) ? 7 : 0),
                tier
        ));
    }

    private static DeferredBlock<CoalGeneratorBlock> registerCoalGenerator(String name, MachineTier tier) {
        return registerWithItem(name, () -> new CoalGeneratorBlock(
                machineProperties(tier)
                        .lightLevel(state -> state.getValue(CoalGeneratorBlock.LIT) ? 13 : 0),
                tier
        ));
    }

    private static DeferredBlock<SolarPanelBlock> registerSolarPanel(String name, MachineTier tier) {
        return registerWithItem(name, () -> new SolarPanelBlock(
                machineProperties(tier).noOcclusion(),
                tier
        ));
    }

    private static DeferredBlock<EnergyCellBlock> registerEnergyCell(String name, AlloyTier tier) {
        DeferredBlock<EnergyCellBlock> block = BLOCKS.register(name, () -> new EnergyCellBlock(
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL)
                        .strength(4.0f + tier.getLevel() * 1.5f, 10.0f + tier.getLevel() * 4.0f)
                        .sound(SoundType.METAL)
                        .requiresCorrectToolForDrops(),
                tier
        ));
        ModItems.ITEMS.register(name, () -> new EnergyCellBlockItem(
                block.get(),
                tier == AlloyTier.SIMPLYRIUM
                        ? new Item.Properties().stacksTo(1).fireResistant()
                        : new Item.Properties().stacksTo(1)
        ));
        return block;
    }

    private static DeferredBlock<SimplyAssemblerBlock> registerAssembler(String name, AssemblerTier tier) {
        DeferredBlock<SimplyAssemblerBlock> block = BLOCKS.register(name, () -> new SimplyAssemblerBlock(
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL)
                        .strength(4.0f + tier.getLevel() * 1.5f, 10.0f + tier.getLevel() * 4.0f)
                        .sound(SoundType.METAL)
                        .requiresCorrectToolForDrops()
                        .lightLevel(state -> state.getValue(SimplyAssemblerBlock.ACTIVE) ? 10 : 0),
                tier
        ));
        if (tier == AssemblerTier.ULTIMATE) {
            ModItems.ITEMS.registerSimpleBlockItem(block, new Item.Properties().fireResistant());
        } else {
            ModItems.ITEMS.registerSimpleBlockItem(block);
        }
        return block;
    }

    private static DeferredBlock<BaseConduitBlock> registerConduit(String name, ConduitType type, AlloyTier tier) {
        return registerWithItem(name, () -> new BaseConduitBlock(
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.METAL)
                        .strength(1.5f + tier.getLevel() * 0.5f, 6.0f)
                        .sound(SoundType.METAL)
                        .noOcclusion()
                        .requiresCorrectToolForDrops(),
                type,
                tier
        ));
    }

    private static BlockBehaviour.Properties machineProperties(MachineTier tier) {
        float hardness = 3.0f + (tier.getLevel() - 1) * 1.0f;
        float resistance = 6.0f + (tier.getLevel() - 1) * 2.0f;
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(hardness, resistance)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
    }

    private static <T extends Block> DeferredBlock<T> registerWithItem(String name, Supplier<T> blockSupplier) {
        DeferredBlock<T> block = BLOCKS.register(name, blockSupplier);
        ModItems.ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    /**
     * Resolves the registered {@link BaseConduitBlock} for a given {@link ConduitType} and {@link AlloyTier}.
     */
    public static BaseConduitBlock getConduitBlock(ConduitType type, AlloyTier tier) {
        return switch (type) {
            case ENERGY -> switch (tier) {
                case FERRO_FLUX -> FERRO_FLUX_ENERGY_CONDUIT.get();
                case VOID_GOLD -> VOID_GOLD_ENERGY_CONDUIT.get();
                case SIMPLYRIUM -> SIMPLYRIUM_ENERGY_CONDUIT.get();
            };
            case ITEM -> switch (tier) {
                case FERRO_FLUX -> FERRO_FLUX_ITEM_CONDUIT.get();
                case VOID_GOLD -> VOID_GOLD_ITEM_CONDUIT.get();
                case SIMPLYRIUM -> SIMPLYRIUM_ITEM_CONDUIT.get();
            };
            case FLUID -> switch (tier) {
                case FERRO_FLUX -> FERRO_FLUX_FLUID_CONDUIT.get();
                case VOID_GOLD -> VOID_GOLD_FLUID_CONDUIT.get();
                case SIMPLYRIUM -> SIMPLYRIUM_FLUID_CONDUIT.get();
            };
            case CHEMICAL -> switch (tier) {
                case FERRO_FLUX -> FERRO_FLUX_CHEMICAL_CONDUIT.get();
                case VOID_GOLD -> VOID_GOLD_CHEMICAL_CONDUIT.get();
                case SIMPLYRIUM -> SIMPLYRIUM_CHEMICAL_CONDUIT.get();
            };
        };
    }

    public static void register(IEventBus modEventBus) {
        // Seamless world-save migration from v1.0.0–v1.0.2 (simpyadditions:* -> simplyadditions:*)
        BLOCKS.getEntries().forEach(holder -> {
            String newPath = holder.getId().getPath();
            String oldPath = newPath.replace("simplyrium", "simpyrium");
            BLOCKS.addAlias(SimplyAdditions.legacyId(oldPath), holder.getId());
            ModItems.ITEMS.addAlias(SimplyAdditions.legacyId(oldPath), holder.getId());
        });
        BLOCKS.register(modEventBus);
    }
}
