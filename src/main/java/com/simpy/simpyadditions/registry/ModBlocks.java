package com.simpy.simpyadditions.registry;

import com.simpy.simpyadditions.SimpyAdditions;
import com.simpy.simpyadditions.block.CoalGeneratorBlock;
import com.simpy.simpyadditions.block.GrowthAcceleratorBlock;
import com.simpy.simpyadditions.block.SolarPanelBlock;
import com.simpy.simpyadditions.util.MachineTier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SimpyAdditions.MOD_ID);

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

    private ModBlocks() {
    }

    private static DeferredBlock<GrowthAcceleratorBlock> registerAccelerator(String name, MachineTier tier) {
        return registerWithItem(name, () -> new GrowthAcceleratorBlock(
                machineProperties(tier)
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

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
