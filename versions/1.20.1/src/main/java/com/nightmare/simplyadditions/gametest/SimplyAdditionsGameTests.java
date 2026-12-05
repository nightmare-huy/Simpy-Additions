package com.nightmare.simplyadditions.gametest;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.block.BaseConduitBlock;
import com.nightmare.simplyadditions.block.CoalGeneratorBlock;
import com.nightmare.simplyadditions.block.EnrichmentChamberBlock;
import com.nightmare.simplyadditions.block.GrowthAcceleratorBlock;
import com.nightmare.simplyadditions.blockentity.CoalGeneratorBlockEntity;
import com.nightmare.simplyadditions.blockentity.ConduitBlockEntity;
import com.nightmare.simplyadditions.blockentity.EnergyCellBlockEntity;
import com.nightmare.simplyadditions.blockentity.EnrichmentChamberBlockEntity;
import com.nightmare.simplyadditions.blockentity.GrowthAcceleratorBlockEntity;
import com.nightmare.simplyadditions.blockentity.SimplyAssemblerBlockEntity;
import com.nightmare.simplyadditions.blockentity.SolarPanelBlockEntity;
import com.nightmare.simplyadditions.blockentity.SolarPanelBlockEntity.SolarStatus;
import com.nightmare.simplyadditions.compat.MekanismChemicalBridge;
import com.nightmare.simplyadditions.menu.DataSyncHelper;
import com.nightmare.simplyadditions.recipe.AssemblerRecipe;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.registry.ModDataComponents;
import com.nightmare.simplyadditions.registry.ModItems;
import com.nightmare.simplyadditions.registry.ModRecipes;
import com.nightmare.simplyadditions.util.AlloyTier;
import com.nightmare.simplyadditions.util.AssemblerTier;
import com.nightmare.simplyadditions.util.ConduitSideMode;
import com.nightmare.simplyadditions.util.ConduitType;
import com.nightmare.simplyadditions.util.MachineTier;
import com.nightmare.simplyadditions.util.RedstoneMode;
import com.nightmare.simplyadditions.util.SideIoMode;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * In-game NeoForge 1.21.1 GameTests executed inside a real headless Minecraft server
 * via {@code ./gradlew runGameTestServer}.
 */
@GameTestHolder(SimplyAdditions.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SimplyAdditionsGameTests {
    private static final String TEMPLATE = "empty_7x6x7";

    private static final List<String> EXPECTED_BLOCKS = List.of(
            "basic_growth_accelerator",
            "advanced_growth_accelerator",
            "elite_growth_accelerator",
            "ultimate_growth_accelerator",
            "supreme_growth_accelerator",
            "basic_coal_generator",
            "advanced_coal_generator",
            "elite_coal_generator",
            "ultimate_coal_generator",
            "supreme_coal_generator",
            "basic_solar_panel",
            "advanced_solar_panel",
            "elite_solar_panel",
            "ultimate_solar_panel",
            "supreme_solar_panel"
    );

    private SimplyAdditionsGameTests() {
    }

    @Nullable
    private static <T> T getBlockCap(ServerLevel level, BlockPos pos, Capability<T> cap, Direction face) {
        BlockEntity be = level.getBlockEntity(pos);
        return be != null ? be.getCapability(cap, face).orElse(null) : null;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void allBlocksItemsAndRecipesRegistered(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (String name : EXPECTED_BLOCKS) {
            ResourceLocation id = SimplyAdditions.id(name);
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(id), "Missing registered block: " + id);
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), "Missing registered block item: " + id);
            boolean isStarter = name.startsWith("basic_");
            ResourceLocation recipeKey = isStarter ? id : SimplyAdditions.id("assembler/" + name);
            helper.assertTrue(level.getRecipeManager().byKey(recipeKey).isPresent(),
                    "Missing loaded recipe: " + recipeKey);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void growthAcceleratorAcceleratesCrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setDayTime(6000L);

        // Solid floor at y=0 so sand/water stay in place
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        // Overhead glowstone guarantees light >= 8 for wheat even when Forge 1.20.1 GameTestServer runs below terrain/unlit sky
        helper.setBlock(new BlockPos(2, 4, 3), Blocks.GLOWSTONE);

        // Place Supreme Growth Accelerator in center at y=2 (interval = 5 ticks)
        BlockPos accRel = new BlockPos(3, 2, 3);
        helper.setBlock(accRel, ModBlocks.SUPREME_GROWTH_ACCELERATOR.get());

        // Hydrated water source contained at y=1
        helper.setBlock(new BlockPos(1, 1, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.WATER);

        // Wheat on hydrated farmland
        BlockPos wheatRel = new BlockPos(2, 2, 3);
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        helper.setBlock(wheatRel, Blocks.WHEAT.defaultBlockState());

        // Nether wart on soul sand
        BlockPos wartRel = new BlockPos(4, 2, 3);
        helper.setBlock(new BlockPos(4, 1, 3), Blocks.SOUL_SAND);
        helper.setBlock(wartRel, Blocks.NETHER_WART.defaultBlockState());

        // Sugar cane on sand adjacent to water at (2, 1, 2)
        BlockPos caneRel = new BlockPos(3, 2, 2);
        helper.setBlock(new BlockPos(3, 1, 2), Blocks.SAND);
        helper.setBlock(caneRel, Blocks.SUGAR_CANE.defaultBlockState());

        // Cactus on isolated sand
        BlockPos cactusRel = new BlockPos(5, 2, 5);
        helper.setBlock(new BlockPos(5, 1, 5), Blocks.SAND);
        helper.setBlock(cactusRel, Blocks.CACTUS.defaultBlockState());

        // Configure radius = 2 and charge FE via NeoForge capability
        BlockPos accAbs = helper.absolutePos(accRel);
        GrowthAcceleratorBlockEntity be = (GrowthAcceleratorBlockEntity) helper.getBlockEntity(accRel);
        be.setRadius(2);

        IEnergyStorage energyCap = getBlockCap(level, accAbs, ForgeCapabilities.ENERGY, Direction.DOWN);
        helper.assertTrue(energyCap != null && energyCap.canReceive(), "Accelerator must expose receivable IEnergyStorage");
        int charged = energyCap.receiveEnergy(1_000_000, false);
        helper.assertTrue(charged > 0, "Failed to charge Growth Accelerator");

        helper.runAfterDelay(45, () -> {
            BlockState accState = helper.getBlockState(accRel);
            helper.assertTrue(accState.getValue(GrowthAcceleratorBlock.ACTIVE), "Accelerator should be ACTIVE while powered");
            helper.assertTrue(energyCap.getEnergyStored() < charged, "Accelerator must consume FE while working");

            int wheatAge = helper.getBlockState(wheatRel).getValue(CropBlock.AGE);
            helper.assertTrue(wheatAge > 0, "Expected wheat to grow, age was " + wheatAge);

            int wartAge = helper.getBlockState(wartRel).getValue(NetherWartBlock.AGE);
            helper.assertTrue(wartAge > 0, "Expected nether wart to grow, age was " + wartAge);

            boolean caneGrew = helper.getBlockState(caneRel.above()).is(Blocks.SUGAR_CANE);
            helper.assertTrue(caneGrew, "Expected sugar cane to grow upward");

            boolean cactusGrew = helper.getBlockState(cactusRel.above()).is(Blocks.CACTUS);
            helper.assertTrue(cactusGrew, "Expected cactus to grow upward");

            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void growthAcceleratorDynamicCostAndRedstone(GameTestHelper helper) {
        // Verify dynamic energy cost formula BaseCost * (CurrentRadius / MaxRadius)
        helper.assertTrue(MachineTier.BASIC.getAcceleratorCostForRadius(1) == 40, "Basic R=1 cost mismatch");
        helper.assertTrue(MachineTier.ADVANCED.getAcceleratorCostForRadius(1) == 80, "Advanced R=1 cost mismatch");
        helper.assertTrue(MachineTier.ADVANCED.getAcceleratorCostForRadius(2) == 160, "Advanced R=2 cost mismatch");
        helper.assertTrue(MachineTier.ULTIMATE.getAcceleratorCostForRadius(5) == 2_560, "Ultimate R=5 cost mismatch");
        helper.assertTrue(MachineTier.SUPREME.getAcceleratorCostForRadius(7) == 10_240, "Supreme R=7 cost mismatch");

        BlockPos accRel = new BlockPos(3, 2, 3);
        helper.setBlock(accRel, ModBlocks.ELITE_GROWTH_ACCELERATOR.get());
        GrowthAcceleratorBlockEntity be = (GrowthAcceleratorBlockEntity) helper.getBlockEntity(accRel);
        be.getEnergyStorage().setEnergy(100_000);

        // Switch to HIGH_SIGNAL with no redstone present -> should NOT consume energy
        helper.assertTrue(be.getRedstoneMode() == RedstoneMode.ALWAYS_ACTIVE, "Default redstone mode should be ALWAYS_ACTIVE");
        be.cycleRedstoneMode();
        helper.assertTrue(be.getRedstoneMode() == RedstoneMode.HIGH_SIGNAL, "Expected HIGH_SIGNAL after first cycle");

        int energyBefore = be.getEnergyStorage().getEnergyStored();
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(be.getEnergyStorage().getEnergyStored() == energyBefore,
                    "Accelerator in HIGH_SIGNAL mode without signal must not consume energy");
            helper.assertTrue(!helper.getBlockState(accRel).getValue(GrowthAcceleratorBlock.ACTIVE),
                    "Accelerator should be inactive without redstone signal");

            // Apply redstone signal
            helper.setBlock(new BlockPos(2, 2, 3), Blocks.REDSTONE_BLOCK);
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(be.getEnergyStorage().getEnergyStored() < energyBefore,
                        "Accelerator in HIGH_SIGNAL mode should consume energy when powered by redstone");
                helper.assertTrue(helper.getBlockState(accRel).getValue(GrowthAcceleratorBlock.ACTIVE),
                        "Accelerator should be ACTIVE with redstone signal");
                helper.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public static void coalGeneratorBurnsFuelAndPushesEnergy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        BlockPos genRel = new BlockPos(3, 2, 3);
        BlockPos sinkRel = new BlockPos(4, 2, 3);
        helper.setBlock(genRel, ModBlocks.BASIC_COAL_GENERATOR.get());
        helper.setBlock(sinkRel, ModBlocks.BASIC_GROWTH_ACCELERATOR.get());

        // Pause accelerator so pushed FE stays in its buffer for clean assertion
        GrowthAcceleratorBlockEntity sinkBe = (GrowthAcceleratorBlockEntity) helper.getBlockEntity(sinkRel);
        sinkBe.cycleRedstoneMode(); // HIGH_SIGNAL (paused)

        BlockPos genAbs = helper.absolutePos(genRel);
        IItemHandler itemHandler = getBlockCap(level, genAbs, ForgeCapabilities.ITEM_HANDLER, Direction.UP);
        helper.assertTrue(itemHandler != null, "Coal Generator must expose IItemHandler capability");

        // Non-fuel item must be rejected
        ItemStack rejected = itemHandler.insertItem(0, new ItemStack(Items.COBBLESTONE, 4), false);
        helper.assertTrue(rejected.getCount() == 4, "Coal Generator should reject non-fuel items");

        // Insert 1 coal
        ItemStack remainder = itemHandler.insertItem(0, new ItemStack(Items.COAL, 1), false);
        helper.assertTrue(remainder.isEmpty(), "Coal Generator should accept coal");

        helper.runAfterDelay(20, () -> {
            helper.assertTrue(helper.getBlockState(genRel).getValue(CoalGeneratorBlock.LIT),
                    "Coal Generator should be LIT while burning coal");
            int received = sinkBe.getEnergyStorage().getEnergyStored();
            helper.assertTrue(received >= 200 * 10,
                    "Expected Basic Coal Generator (200 FE/t) to auto-push FE into adjacent block, received=" + received);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void coalGeneratorEfficiencyAndBucketReturn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos genRel = new BlockPos(3, 2, 3);
        helper.setBlock(genRel, ModBlocks.SUPREME_COAL_GENERATOR.get());

        BlockPos genAbs = helper.absolutePos(genRel);
        IItemHandler itemHandler = getBlockCap(level, genAbs, ForgeCapabilities.ITEM_HANDLER, Direction.UP);
        helper.assertTrue(itemHandler != null, "Missing IItemHandler on Supreme Coal Generator");

        itemHandler.insertItem(0, new ItemStack(Items.LAVA_BUCKET), false);

        helper.runAfterDelay(5, () -> {
            CoalGeneratorBlockEntity be = (CoalGeneratorBlockEntity) helper.getBlockEntity(genRel);
            // Empty bucket must remain in slot after igniting lava bucket
            ItemStack slotStack = itemHandler.getStackInSlot(0);
            helper.assertTrue(slotStack.is(Items.BUCKET), "Expected empty bucket after consuming lava bucket, got " + slotStack);

            // Supreme efficiency is 3.0x -> lava bucket (20,000 * 3 = 60,000 ticks > 32,767 short max!)
            int syncedMaxBurn = com.nightmare.simplyadditions.menu.DataSyncHelper.getInt(
                    be.getContainerData(),
                    CoalGeneratorBlockEntity.DATA_MAX_BURN_LOW,
                    CoalGeneratorBlockEntity.DATA_MAX_BURN_HIGH
            );
            helper.assertTrue(syncedMaxBurn == 60_000,
                    "Expected 3.0x efficiency lava burn time 60000 via 32-bit ContainerData sync, got " + syncedMaxBurn);
            int stored = be.getEnergyStorage().getEnergyStored();
            helper.assertTrue(stored >= 102_400 * 3,
                    "Expected Supreme Coal Generator to produce 102,400 FE/t (x10), stored=" + stored);
            helper.assertTrue(MachineTier.ULTIMATE.getCoalFePerTick() == 15_360,
                    "Expected Ultimate Coal Generator 15,360 FE/t (x6)");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public static void solarPanelGeneratesInDaylightAndPushesDown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setDayTime(6000L); // noon
        level.setWeatherParameters(6000, 0, false, false); // clear weather

        BlockPos sinkRel = new BlockPos(3, 1, 3);
        BlockPos solarRel = new BlockPos(3, 2, 3);
        helper.setBlock(sinkRel, ModBlocks.ELITE_GROWTH_ACCELERATOR.get());
        helper.setBlock(solarRel, ModBlocks.ELITE_SOLAR_PANEL.get());

        // Pause accelerator so we can measure transferred FE cleanly
        GrowthAcceleratorBlockEntity sinkBe = (GrowthAcceleratorBlockEntity) helper.getBlockEntity(sinkRel);
        sinkBe.cycleRedstoneMode(); // HIGH_SIGNAL (paused)

        BlockPos solarAbs = helper.absolutePos(solarRel);
        // Forge 1.20.1 GameTestServer runs structures underground at y=-60 in a normal Overworld (can be below ocean/aquifer!).
        // Open a vertical air shaft to the sky and seal adjacent fluids with glass so water/lava cannot flow back in.
        int maxTopY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, solarAbs.getX(), solarAbs.getZ());
        for (Direction horiz : Direction.Plane.HORIZONTAL) {
            BlockPos adj = solarAbs.relative(horiz);
            maxTopY = Math.max(maxTopY, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, adj.getX(), adj.getZ()));
        }
        int sealMaxY = Math.min(maxTopY + 2, level.getMaxBuildHeight());
        for (int y = solarAbs.getY() + 1; y < sealMaxY; y++) {
            for (Direction horiz : Direction.Plane.HORIZONTAL) {
                BlockPos wallPos = new BlockPos(solarAbs.getX() + horiz.getStepX(), y, solarAbs.getZ() + horiz.getStepZ());
                if (!level.getFluidState(wallPos).isEmpty()) {
                    level.setBlock(wallPos, Blocks.GLASS.defaultBlockState(), 2);
                }
            }
            BlockPos skyPos = new BlockPos(solarAbs.getX(), y, solarAbs.getZ());
            if (!level.getBlockState(skyPos).isAir() || !level.getFluidState(skyPos).isEmpty()) {
                level.setBlock(skyPos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        helper.assertTrue(getBlockCap(level, solarAbs, ForgeCapabilities.ENERGY, Direction.UP) == null,
                "Solar Panel UP face must NOT expose IEnergyStorage");
        helper.assertTrue(getBlockCap(level, solarAbs, ForgeCapabilities.ENERGY, Direction.DOWN) != null,
                "Solar Panel DOWN face must expose IEnergyStorage");
        helper.assertTrue(getBlockCap(level, solarAbs, ForgeCapabilities.ENERGY, Direction.NORTH) != null,
                "Solar Panel horizontal faces must expose IEnergyStorage");

        helper.runAfterDelay(25, () -> {
            SolarPanelBlockEntity solarBe = (SolarPanelBlockEntity) helper.getBlockEntity(solarRel);
            helper.assertTrue(solarBe.getStatus() == SolarStatus.ACTIVE,
                    "Expected SolarStatus.ACTIVE at noon with clear sky, got " + solarBe.getStatus()
                            + " (pos=" + solarAbs + ", canSeeSky=" + level.canSeeSky(solarAbs.above())
                            + ", skyLight=" + level.getBrightness(net.minecraft.world.level.LightLayer.SKY, solarAbs.above())
                            + ", worldSurface=" + level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, solarAbs.getX(), solarAbs.getZ()) + ")");
            helper.assertTrue(solarBe.getCurrentOutput() == 1_600,
                    "Expected Elite Solar Panel output 1,600 FE/t (x5), got " + solarBe.getCurrentOutput());
            helper.assertTrue(sinkBe.getEnergyStorage().getEnergyStored() >= 1_600 * 10,
                    "Expected Solar Panel to auto-push FE downward, sink has " + sinkBe.getEnergyStorage().getEnergyStored());
            helper.assertTrue(MachineTier.ULTIMATE.getSolarFePerTick() == 7_680
                            && MachineTier.SUPREME.getSolarFePerTick() == 51_200,
                    "Expected Ultimate (7,680 FE/t) and Supreme (51,200 FE/t) Solar Panel buffs");

            // Block sky directly above the panel -> must transition to BLOCKED and stop generating
            helper.setBlock(new BlockPos(3, 4, 3), Blocks.STONE);
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(solarBe.getStatus() == SolarStatus.BLOCKED,
                        "Expected SolarStatus.BLOCKED when stone covers sky, got " + solarBe.getStatus());
                helper.assertTrue(solarBe.getCurrentOutput() == 0,
                        "Expected 0 FE/t when blocked, got " + solarBe.getCurrentOutput());
                helper.succeed();
            });
        });
    }

    // =========================================================================
    // PART 2 GAMETESTS: METALLURGY, ENERGY CELLS & SUPERCHARGED CONDUITS
    // =========================================================================

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void allPart2RegistriesAndRecipesLoaded(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<String> part2Items = List.of(
                "ferro_flux_alloy", "void_gold_alloy", "simplyrium_alloy", "simply_wrench"
        );
        for (String name : part2Items) {
            ResourceLocation id = SimplyAdditions.id(name);
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), "Missing Part 2 item: " + id);
        }

        List<String> part2Blocks = List.of(
                "enrichment_chamber",
                "ferro_flux_energy_cell", "void_gold_energy_cell", "simplyrium_energy_cell",
                "ferro_flux_energy_conduit", "void_gold_energy_conduit", "simplyrium_energy_conduit",
                "ferro_flux_item_conduit", "void_gold_item_conduit", "simplyrium_item_conduit",
                "ferro_flux_fluid_conduit", "void_gold_fluid_conduit", "simplyrium_fluid_conduit",
                "ferro_flux_chemical_conduit", "void_gold_chemical_conduit", "simplyrium_chemical_conduit"
        );
        for (String name : part2Blocks) {
            ResourceLocation id = SimplyAdditions.id(name);
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(id), "Missing Part 2 block: " + id);
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), "Missing Part 2 block item: " + id);
            boolean isStarter = name.equals("enrichment_chamber") || name.equals("ferro_flux_energy_cell");
            ResourceLocation recipeKey = isStarter ? id : SimplyAdditions.id("assembler/" + name);
            helper.assertTrue(level.getRecipeManager().byKey(recipeKey).isPresent(),
                    "Missing recipe: " + recipeKey);
        }
        helper.assertTrue(level.getRecipeManager().byKey(SimplyAdditions.id("simply_wrench")).isPresent(),
                "Missing simply_wrench recipe");

        for (String alloy : List.of("ferro_flux_alloy", "void_gold_alloy", "simplyrium_alloy")) {
            ResourceLocation recipeId = SimplyAdditions.id("enrichment/" + alloy);
            helper.assertTrue(level.getRecipeManager().byKey(recipeId).isPresent(),
                    "Missing custom enrichment recipe: " + recipeId);
        }

        // Mekanism soft-dependency check must never throw when Mekanism is absent
        helper.assertTrue(!MekanismChemicalBridge.hasHandler(level, helper.absolutePos(new BlockPos(3, 2, 3)), Direction.UP),
                "Soft dependency Mekanism bridge should safely return false on air");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 220)
    public static void enrichmentChamberCraftsAllThreeAlloys(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ecRel = new BlockPos(3, 2, 3);
        helper.setBlock(ecRel, ModBlocks.ENRICHMENT_CHAMBER.get());

        EnrichmentChamberBlockEntity be = (EnrichmentChamberBlockEntity) helper.getBlockEntity(ecRel);
        be.getEnergyStorage().setEnergy(500_000);

        IItemHandler auto = getBlockCap(level, helper.absolutePos(ecRel), ForgeCapabilities.ITEM_HANDLER, Direction.UP);
        helper.assertTrue(auto != null, "Enrichment Chamber must expose IItemHandler");

        // Tier 1: 1x iron + 1x copper + 2x redstone (inserted in arbitrary order!)
        auto.insertItem(2, new ItemStack(Items.REDSTONE, 2), false);
        auto.insertItem(0, new ItemStack(Items.COPPER_INGOT, 1), false);
        auto.insertItem(1, new ItemStack(Items.IRON_INGOT, 1), false);

        helper.runAfterDelay(65, () -> {
            ItemStack out1 = auto.extractItem(EnrichmentChamberBlockEntity.OUTPUT_SLOT, 64, false);
            helper.assertTrue(out1.is(ModItems.FERRO_FLUX_ALLOY.get()) && out1.getCount() == 1,
                    "Expected 1x ferro_flux_alloy, got " + out1);
            helper.assertTrue(be.getEnergyStorage().getEnergyStored() == 500_000 - (60 * 200),
                    "Expected exact 12,000 FE consumed for 60t @ 200 FE/t, left=" + be.getEnergyStorage().getEnergyStored());

            // Tier 2 (4 distinct ingredients!): 1x ferro_flux + 1x gold + 1x ender_pearl + 2x glowstone_dust
            auto.insertItem(0, out1, false);
            auto.insertItem(1, new ItemStack(Items.GOLD_INGOT, 1), false);
            auto.insertItem(2, new ItemStack(Items.ENDER_PEARL, 1), false);
            auto.insertItem(3, new ItemStack(Items.GLOWSTONE_DUST, 2), false);

            helper.runAfterDelay(5, () -> {
                helper.assertTrue(helper.getBlockState(ecRel).getValue(EnrichmentChamberBlock.ACTIVE),
                        "Enrichment Chamber should be ACTIVE while smelting Void-Gold");
            });

            helper.runAfterDelay(65, () -> {
                ItemStack out2 = auto.extractItem(EnrichmentChamberBlockEntity.OUTPUT_SLOT, 64, false);
                helper.assertTrue(out2.is(ModItems.VOID_GOLD_ALLOY.get()) && out2.getCount() == 1,
                        "Expected 1x void_gold_alloy, got " + out2);

                // Tier 3 (4 distinct ingredients!): 1x void_gold + 1x netherite + 1x echo_shard + 2x nether_star
                auto.insertItem(0, out2, false);
                auto.insertItem(1, new ItemStack(Items.NETHERITE_INGOT, 1), false);
                auto.insertItem(2, new ItemStack(Items.ECHO_SHARD, 1), false);
                auto.insertItem(3, new ItemStack(Items.NETHER_STAR, 2), false);

                helper.runAfterDelay(65, () -> {
                    ItemStack out3 = auto.extractItem(EnrichmentChamberBlockEntity.OUTPUT_SLOT, 64, false);
                    helper.assertTrue(out3.is(ModItems.SIMPLYRIUM_ALLOY.get()) && out3.getCount() == 1,
                            "Expected 1x simplyrium_alloy, got " + out3);
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void energyCellLongCapacitySideIoAndDataComponents(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos srcRel = new BlockPos(3, 3, 3);
        BlockPos dstRel = new BlockPos(3, 2, 3);
        helper.setBlock(srcRel, ModBlocks.SIMPLYRIUM_ENERGY_CELL.get());
        helper.setBlock(dstRel, ModBlocks.SIMPLYRIUM_ENERGY_CELL.get());

        EnergyCellBlockEntity srcBe = (EnergyCellBlockEntity) helper.getBlockEntity(srcRel);
        EnergyCellBlockEntity dstBe = (EnergyCellBlockEntity) helper.getBlockEntity(dstRel);

        // Verify 2,000,000,000L FE (2G FE) storage & 64-bit ContainerData sync without overflow!
        long initial = 1_950_000_000L;
        srcBe.getEnergyStorage().setEnergyLong(initial);
        long syncedEnergy = DataSyncHelper.getLong(srcBe.getContainerData(), EnergyCellBlockEntity.DATA_ENERGY_BASE);
        long syncedCap = DataSyncHelper.getLong(srcBe.getContainerData(), EnergyCellBlockEntity.DATA_CAPACITY_BASE);
        helper.assertTrue(syncedEnergy == initial, "64-bit ContainerData energy mismatch: " + syncedEnergy);
        helper.assertTrue(syncedCap == 2_000_000_000L, "Expected 2G FE capacity, got " + syncedCap);

        // Verify sided capability views: UP=INPUT, DOWN=OUTPUT, NORTH=DISABLED
        srcBe.setSideMode(Direction.NORTH, SideIoMode.DISABLED);
        BlockPos srcAbs = helper.absolutePos(srcRel);
        helper.assertTrue(getBlockCap(level, srcAbs, ForgeCapabilities.ENERGY, Direction.NORTH) == null,
                "DISABLED side must return null capability");
        IEnergyStorage upCap = getBlockCap(level, srcAbs, ForgeCapabilities.ENERGY, Direction.UP);
        helper.assertTrue(upCap != null && upCap.canReceive() && !upCap.canExtract(),
                "INPUT side must only receive FE");
        IEnergyStorage downCap = getBlockCap(level, srcAbs, ForgeCapabilities.ENERGY, Direction.DOWN);
        helper.assertTrue(downCap != null && downCap.canExtract() && !downCap.canReceive(),
                "OUTPUT side must only extract FE");

        // Verify ItemStack NBT persistence on item copy (1.20.1 equivalent of DataComponents)
        ItemStack savedStack = srcBe.createItemStackWithComponents();
        long compEnergy = ModDataComponents.getStoredEnergy(savedStack);
        Integer compSides = ModDataComponents.getSideConfig(savedStack);
        helper.assertTrue(compEnergy == initial,
                "StoredEnergy NBT mismatch: " + compEnergy);
        helper.assertTrue(compSides != null && compSides == srcBe.packSideModes(),
                "SideConfig NBT mismatch");

        // Verify 20M FE/t auto-push downward into second Simplyrium cell
        helper.runAfterDelay(10, () -> {
            long moved = dstBe.getEnergyStorage().getEnergyStoredLong();
            helper.assertTrue(moved >= 100_000_000L,
                    "Expected >= 100M FE pushed in 10 ticks at 20M FE/t, got " + moved);
            helper.assertTrue(srcBe.getEnergyStorage().getEnergyStoredLong() + moved == initial,
                    "Total conserved FE mismatch");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void superchargedEnergyConduitTransfersMassiveFe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos srcRel = new BlockPos(1, 2, 3);
        BlockPos c1Rel = new BlockPos(2, 2, 3);
        BlockPos c2Rel = new BlockPos(3, 2, 3);
        BlockPos c3Rel = new BlockPos(4, 2, 3);
        BlockPos dstRel = new BlockPos(5, 2, 3);

        helper.setBlock(srcRel, ModBlocks.SIMPLYRIUM_ENERGY_CELL.get());
        helper.setBlock(dstRel, ModBlocks.SIMPLYRIUM_ENERGY_CELL.get());
        helper.setBlock(c1Rel, ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get());
        helper.setBlock(c2Rel, ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get());
        helper.setBlock(c3Rel, ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get());

        EnergyCellBlockEntity srcCell = (EnergyCellBlockEntity) helper.getBlockEntity(srcRel);
        EnergyCellBlockEntity dstCell = (EnergyCellBlockEntity) helper.getBlockEntity(dstRel);
        srcCell.setSideMode(Direction.EAST, SideIoMode.OUTPUT);
        dstCell.setSideMode(Direction.WEST, SideIoMode.INPUT);
        srcCell.getEnergyStorage().setEnergyLong(500_000_000L);

        BaseConduitBlock cb = ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get();
        cb.refreshConnections(level, helper.absolutePos(c1Rel));
        cb.refreshConnections(level, helper.absolutePos(c2Rel));
        cb.refreshConnections(level, helper.absolutePos(c3Rel));
        cb.toggleExtractMode(level, helper.absolutePos(c1Rel), helper.getBlockState(c1Rel), Direction.WEST, null);

        helper.assertTrue(helper.getBlockState(c1Rel).getValue(BaseConduitBlock.WEST) == ConduitSideMode.EXTRACT,
                "Conduit WEST arm should be EXTRACT");
        helper.assertTrue(helper.getBlockState(c2Rel).getValue(BaseConduitBlock.WEST) == ConduitSideMode.CONNECT,
                "Middle conduit should CONNECT to neighbor conduit");
        helper.assertTrue(helper.getBlockState(c3Rel).getValue(BaseConduitBlock.EAST) == ConduitSideMode.INSERT,
                "Destination conduit EAST arm should be INSERT");

        helper.runAfterDelay(10, () -> {
            long received = dstCell.getEnergyStorage().getEnergyStoredLong();
            helper.assertTrue(received >= 100_000_000L,
                    "Expected massive FE transfer across Simplyrium Energy Conduit chain, got " + received);
            helper.assertTrue(AlloyTier.SIMPLYRIUM.getEnergyConduitRate() == Integer.MAX_VALUE,
                    "Simplyrium Energy Conduit rate must be Integer.MAX_VALUE");
            helper.assertTrue(AlloyTier.SIMPLYRIUM.getFluidConduitRate() == Integer.MAX_VALUE,
                    "Simplyrium Fluid Conduit rate must be Integer.MAX_VALUE");
            helper.assertTrue(AlloyTier.SIMPLYRIUM.getChemicalConduitRate() == Integer.MAX_VALUE,
                    "Simplyrium Chemical Conduit rate must be Integer.MAX_VALUE");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void itemConduitSuperchargedBatchAndFilter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos srcRel = new BlockPos(1, 2, 3);
        BlockPos pipeRel = new BlockPos(2, 2, 3);
        BlockPos dstRel = new BlockPos(3, 2, 3);

        helper.setBlock(srcRel, Blocks.CHEST);
        helper.setBlock(dstRel, Blocks.CHEST);
        helper.setBlock(pipeRel, ModBlocks.SIMPLYRIUM_ITEM_CONDUIT.get());

        ChestBlockEntity srcChest = (ChestBlockEntity) helper.getBlockEntity(srcRel);
        ChestBlockEntity dstChest = (ChestBlockEntity) helper.getBlockEntity(dstRel);

        // Load 6 full stacks of iron ingots (384 items) + 2 stacks of cobblestone (128 items)
        for (int i = 0; i < 6; i++) {
            srcChest.setItem(i, new ItemStack(Items.IRON_INGOT, 64));
        }
        srcChest.setItem(6, new ItemStack(Items.COBBLESTONE, 64));
        srcChest.setItem(7, new ItemStack(Items.COBBLESTONE, 64));

        BaseConduitBlock cb = ModBlocks.SIMPLYRIUM_ITEM_CONDUIT.get();
        BlockPos pipeAbs = helper.absolutePos(pipeRel);
        cb.refreshConnections(level, pipeAbs);
        cb.toggleExtractMode(level, pipeAbs, helper.getBlockState(pipeRel), Direction.WEST, null);

        // Blacklist cobblestone in 9-slot ghost filter!
        ConduitBlockEntity pipeBe = (ConduitBlockEntity) helper.getBlockEntity(pipeRel);
        pipeBe.setWhitelist(Direction.WEST, false);
        pipeBe.setFilterSlot(Direction.WEST, 0, new ItemStack(Items.COBBLESTONE));

        // Verify fluid bucket filter matching works cleanly too
        pipeBe.setFilterSlot(Direction.EAST, 0, new ItemStack(Items.WATER_BUCKET));
        pipeBe.setWhitelist(Direction.EAST, true);
        helper.assertTrue(pipeBe.matchesFluidFilter(Direction.EAST, new FluidStack(Fluids.WATER, 1000)),
                "Whitelist water filter should accept water");
        helper.assertTrue(!pipeBe.matchesFluidFilter(Direction.EAST, new FluidStack(Fluids.LAVA, 1000)),
                "Whitelist water filter should reject lava");

        // After just 2 ticks, Tier 3 (1024 items/tick!) must have moved ALL 384 iron ingots and ZERO cobblestone!
        helper.runAfterDelay(2, () -> {
            int dstIron = 0;
            int dstCobble = 0;
            for (int i = 0; i < dstChest.getContainerSize(); i++) {
                ItemStack s = dstChest.getItem(i);
                if (s.is(Items.IRON_INGOT)) dstIron += s.getCount();
                if (s.is(Items.COBBLESTONE)) dstCobble += s.getCount();
            }
            helper.assertTrue(dstIron == 384,
                    "Expected ALL 384 iron ingots moved immediately at 1024 items/tick, got " + dstIron);
            helper.assertTrue(dstCobble == 0,
                    "Expected blacklisted cobblestone to stay in source chest, got " + dstCobble);
            helper.succeed();
        });
    }

    // =========================================================================
    // PART 3 GAMETESTS: SIMPLY ASSEMBLERS (3 TIERS) & STRICT PROGRESSION RECIPES
    // =========================================================================

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void assemblerProgressionAndNoVanillaShortcuts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var rm = level.getRecipeManager();

        // 1. Verify all 3 Assembler blocks exist
        for (String a : List.of("basic_assembler", "advanced_assembler", "ultimate_assembler")) {
            ResourceLocation id = SimplyAdditions.id(a);
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(id), "Missing assembler block: " + id);
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), "Missing assembler item: " + id);
        }

        // 2. Verify ONLY starter items have vanilla crafting recipes, and NONE use custom alloys!
        List<String> allowedVanilla = List.of(
                "basic_coal_generator",
                "basic_solar_panel",
                "basic_growth_accelerator",
                "ferro_flux_energy_cell",
                "enrichment_chamber",
                "basic_assembler",
                "simply_wrench"
        );
        for (String v : allowedVanilla) {
            var opt = rm.byKey(SimplyAdditions.id(v));
            helper.assertTrue(opt.isPresent(), "Missing vanilla starter recipe: " + v);
            for (Ingredient ing : opt.get().getIngredients()) {
                for (ItemStack st : ing.getItems()) {
                    helper.assertTrue(!st.is(ModItems.FERRO_FLUX_ALLOY.get())
                                    && !st.is(ModItems.VOID_GOLD_ALLOY.get())
                                    && !st.is(ModItems.SIMPLYRIUM_ALLOY.get()),
                            "Starter vanilla recipe " + v + " must NOT require custom alloys, found: " + st);
                }
            }
        }

        // Count total vanilla crafting recipes under simplyadditions namespace -> must be strictly 7!
        long simplyVanillaCount = rm.getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(h -> h.getId().getNamespace().equals(SimplyAdditions.MOD_ID))
                .count();
        helper.assertTrue(simplyVanillaCount == allowedVanilla.size(),
                "Expected strictly " + allowedVanilla.size() + " vanilla crafting recipes, found " + simplyVanillaCount);

        // 3. Verify all 28 Assembler recipes exist with exact required_tier (8 T1 + 9 T2 + 11 T3)
        List<String> tier1 = List.of(
                "ferro_flux_energy_conduit", "ferro_flux_item_conduit",
                "ferro_flux_fluid_conduit", "ferro_flux_chemical_conduit",
                "advanced_growth_accelerator", "advanced_coal_generator",
                "advanced_solar_panel", "advanced_assembler"
        );
        List<String> tier2 = List.of(
                "void_gold_energy_conduit", "void_gold_item_conduit",
                "void_gold_fluid_conduit", "void_gold_chemical_conduit",
                "void_gold_energy_cell",
                "elite_growth_accelerator", "elite_coal_generator",
                "elite_solar_panel", "ultimate_assembler"
        );
        List<String> tier3 = List.of(
                "simplyrium_energy_conduit", "simplyrium_item_conduit",
                "simplyrium_fluid_conduit", "simplyrium_chemical_conduit",
                "simplyrium_energy_cell",
                "ultimate_growth_accelerator", "supreme_growth_accelerator",
                "ultimate_coal_generator", "supreme_coal_generator",
                "ultimate_solar_panel", "supreme_solar_panel"
        );

        assertAssemblerTierGroup(helper, level, tier1, 1);
        assertAssemblerTierGroup(helper, level, tier2, 2);
        assertAssemblerTierGroup(helper, level, tier3, 3);

        int totalAsm = rm.getAllRecipesFor(ModRecipes.ASSEMBLER_TYPE.get()).size();
        helper.assertTrue(totalAsm == 28, "Expected 28 simplyadditions:assembler recipes, got " + totalAsm);
        helper.succeed();
    }

    private static void assertAssemblerTierGroup(GameTestHelper helper, ServerLevel level, List<String> names, int expectedTier) {
        var rm = level.getRecipeManager();
        for (String name : names) {
            helper.assertTrue(rm.byKey(SimplyAdditions.id(name)).isEmpty(),
                    "Old vanilla recipe must be removed for: " + name);
            var holder = rm.byKey(SimplyAdditions.id("assembler/" + name));
            helper.assertTrue(holder.isPresent(), "Missing assembler recipe: assembler/" + name);
            helper.assertTrue(holder.get() instanceof AssemblerRecipe ar && ar.getRequiredTier() == expectedTier,
                    "Recipe assembler/" + name + " must be AssemblerRecipe with required_tier=" + expectedTier);
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void assemblerTierGatingBlocksHigherTierRecipe(GameTestHelper helper) {
        BlockPos posRel = new BlockPos(3, 2, 3);
        helper.setBlock(posRel, ModBlocks.BASIC_ASSEMBLER.get());

        SimplyAssemblerBlockEntity be = (SimplyAssemblerBlockEntity) helper.getBlockEntity(posRel);
        be.getEnergyStorage().setEnergy(1_000_000);
        helper.assertTrue(be.getTier() == 1, "Expected Basic Assembler tier 1");

        // Place Tier 2 recipe (void_gold_energy_cell: AGA / RCR / AGA) in Tier 1 Assembler
        var inv = be.getItemHandler();
        inv.setStackInSlot(0, new ItemStack(ModItems.VOID_GOLD_ALLOY.get()));
        inv.setStackInSlot(1, new ItemStack(Items.GOLD_BLOCK));
        inv.setStackInSlot(2, new ItemStack(ModItems.VOID_GOLD_ALLOY.get()));
        inv.setStackInSlot(3, new ItemStack(Items.REDSTONE_BLOCK));
        inv.setStackInSlot(4, new ItemStack(ModBlocks.FERRO_FLUX_ENERGY_CELL.get()));
        inv.setStackInSlot(5, new ItemStack(Items.REDSTONE_BLOCK));
        inv.setStackInSlot(6, new ItemStack(ModItems.VOID_GOLD_ALLOY.get()));
        inv.setStackInSlot(7, new ItemStack(Items.GOLD_BLOCK));
        inv.setStackInSlot(8, new ItemStack(ModItems.VOID_GOLD_ALLOY.get()));

        helper.runAfterDelay(10, () -> {
            helper.assertTrue(be.getStatus() == SimplyAssemblerBlockEntity.STATUS_TIER_TOO_LOW,
                    "Expected STATUS_TIER_TOO_LOW, got " + be.getStatus());
            helper.assertTrue(be.getBlockedRequiredTier() == 2,
                    "Expected blockedRequiredTier == 2, got " + be.getBlockedRequiredTier());
            helper.assertTrue(be.getProgress() == 0, "Progress must stay 0 when tier is too low");
            helper.assertTrue(be.getEnergyStorage().getEnergyStored() == 1_000_000,
                    "No FE should be consumed when tier is too low");
            helper.assertTrue(inv.getStackInSlot(SimplyAssemblerBlockEntity.OUTPUT_SLOT).isEmpty(),
                    "Output must remain empty");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180)
    public static void assemblerCraftsWithSpeedMultiplierAndPausesOnLowFe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        // A. Tier 1 Basic Assembler (1.0x): craft ferro_flux_energy_conduit (24,000 FE, 100 ticks -> 240 FE/t)
        BlockPos t1Rel = new BlockPos(2, 2, 3);
        helper.setBlock(t1Rel, ModBlocks.BASIC_ASSEMBLER.get());
        SimplyAssemblerBlockEntity t1 = (SimplyAssemblerBlockEntity) helper.getBlockEntity(t1Rel);
        IItemHandler t1Auto = getBlockCap(level, helper.absolutePos(t1Rel), ForgeCapabilities.ITEM_HANDLER, Direction.UP);
        helper.assertTrue(t1Auto != null, "Simply Assembler must expose IItemHandler capability");
        helper.assertTrue(getBlockCap(level, helper.absolutePos(t1Rel), ForgeCapabilities.ENERGY, Direction.NORTH) != null,
                "Simply Assembler must expose IEnergyStorage capability");

        // Supply only 2,400 FE initially (enough for exactly 10 ticks!) to verify pause-without-reset
        t1.getEnergyStorage().setEnergy(2_400);
        t1.getItemHandler().setStackInSlot(0, new ItemStack(ModItems.FERRO_FLUX_ALLOY.get()));
        t1.getItemHandler().setStackInSlot(1, new ItemStack(ModItems.FERRO_FLUX_ALLOY.get()));
        t1.getItemHandler().setStackInSlot(2, new ItemStack(ModItems.FERRO_FLUX_ALLOY.get()));
        t1.getItemHandler().setStackInSlot(3, new ItemStack(Items.GLASS));
        t1.getItemHandler().setStackInSlot(4, new ItemStack(Items.REDSTONE_BLOCK));
        t1.getItemHandler().setStackInSlot(5, new ItemStack(Items.GLASS));
        t1.getItemHandler().setStackInSlot(6, new ItemStack(ModItems.FERRO_FLUX_ALLOY.get()));
        t1.getItemHandler().setStackInSlot(7, new ItemStack(ModItems.FERRO_FLUX_ALLOY.get()));
        t1.getItemHandler().setStackInSlot(8, new ItemStack(ModItems.FERRO_FLUX_ALLOY.get()));

        // B. Tier 3 Ultimate Assembler (6.0x): craft void_gold_energy_cell (300,000 FE, 250t / 6.0 = 42t!)
        BlockPos t3Rel = new BlockPos(4, 2, 3);
        helper.setBlock(t3Rel, ModBlocks.ULTIMATE_ASSEMBLER.get());
        SimplyAssemblerBlockEntity t3 = (SimplyAssemblerBlockEntity) helper.getBlockEntity(t3Rel);
        t3.getEnergyStorage().setEnergy(1_000_000);
        t3.getItemHandler().setStackInSlot(0, new ItemStack(ModItems.VOID_GOLD_ALLOY.get()));
        t3.getItemHandler().setStackInSlot(1, new ItemStack(Items.GOLD_BLOCK));
        t3.getItemHandler().setStackInSlot(2, new ItemStack(ModItems.VOID_GOLD_ALLOY.get()));
        t3.getItemHandler().setStackInSlot(3, new ItemStack(Items.REDSTONE_BLOCK));
        t3.getItemHandler().setStackInSlot(4, new ItemStack(ModBlocks.FERRO_FLUX_ENERGY_CELL.get()));
        t3.getItemHandler().setStackInSlot(5, new ItemStack(Items.REDSTONE_BLOCK));
        t3.getItemHandler().setStackInSlot(6, new ItemStack(ModItems.VOID_GOLD_ALLOY.get()));
        t3.getItemHandler().setStackInSlot(7, new ItemStack(Items.GOLD_BLOCK));
        t3.getItemHandler().setStackInSlot(8, new ItemStack(ModItems.VOID_GOLD_ALLOY.get()));

        // Check Tier 1 paused mid-craft at tick 18
        helper.runAfterDelay(18, () -> {
            helper.assertTrue(t1.getStatus() == SimplyAssemblerBlockEntity.STATUS_NO_POWER,
                    "Expected T1 Assembler paused with STATUS_NO_POWER, got " + t1.getStatus());
            helper.assertTrue(t1.getProgress() == 10,
                    "Expected T1 progress preserved at 10 ticks while paused, got " + t1.getProgress());
            // Refill enough FE for the remaining 90 ticks + 10,000 reserve
            t1.getEnergyStorage().setEnergy(21_600 + 10_000);
        });

        // Check Tier 3 finished inside 50 ticks at 6.0x speed (base 250t -> real 42t!)
        helper.runAfterDelay(50, () -> {
            ItemStack out3 = t3.getItemHandler().getStackInSlot(SimplyAssemblerBlockEntity.OUTPUT_SLOT);
            helper.assertTrue(out3.is(ModBlocks.VOID_GOLD_ENERGY_CELL.get().asItem()) && out3.getCount() == 1,
                    "Expected T3 (6.0x) to finish Void-Gold Energy Cell within 50t, got " + out3);
            helper.assertTrue(t3.getEnergyStorage().getEnergyStored() == 700_000,
                    "Expected exact 300,000 FE consumed by T3, remaining=" + t3.getEnergyStorage().getEnergyStored());
        });

        // Check Tier 1 resumed from tick 10 and finished cleanly with exact 24,000 FE total spent
        helper.runAfterDelay(120, () -> {
            ItemStack out1 = t1Auto.extractItem(SimplyAssemblerBlockEntity.OUTPUT_SLOT, 64, false);
            helper.assertTrue(out1.is(ModBlocks.FERRO_FLUX_ENERGY_CONDUIT.get().asItem()) && out1.getCount() == 8,
                    "Expected 8x ferro_flux_energy_conduit output, got " + out1);
            helper.assertTrue(t1.getEnergyStorage().getEnergyStored() == 10_000,
                    "Expected exact 24,000 FE total consumed across pause/resume, remaining=" + t1.getEnergyStorage().getEnergyStored());
            helper.assertTrue(AssemblerTier.BASIC.getSpeedMultiplier() == 1.0
                            && AssemblerTier.ADVANCED.getSpeedMultiplier() == 2.5
                            && AssemblerTier.ULTIMATE.getSpeedMultiplier() == 6.0,
                    "Assembler speed multipliers mismatch");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public static void growthAcceleratorAcceleratesBuddingGeodes(GameTestHelper helper) {
        // Verify tiered vertical working area & multi-face geode step scaling
        helper.assertTrue(MachineTier.BASIC.getAcceleratorMinY() == -1 && MachineTier.BASIC.getAcceleratorMaxY() == 2
                        && MachineTier.BASIC.getAcceleratorHeight() == 4 && MachineTier.BASIC.getAcceleratorGeodeSteps() == 1,
                "Basic accelerator height/geode steps mismatch");
        helper.assertTrue(MachineTier.ADVANCED.getAcceleratorHeight() == 6 && MachineTier.ADVANCED.getAcceleratorGeodeSteps() == 1,
                "Advanced accelerator height/geode steps mismatch");
        helper.assertTrue(MachineTier.ELITE.getAcceleratorHeight() == 8 && MachineTier.ELITE.getAcceleratorGeodeSteps() == 2,
                "Elite accelerator height/geode steps mismatch");
        helper.assertTrue(MachineTier.ULTIMATE.getAcceleratorMinY() == -4 && MachineTier.ULTIMATE.getAcceleratorMaxY() == 6
                        && MachineTier.ULTIMATE.getAcceleratorHeight() == 11 && MachineTier.ULTIMATE.getAcceleratorGeodeSteps() == 3,
                "Ultimate accelerator height/geode steps mismatch");
        helper.assertTrue(MachineTier.SUPREME.getAcceleratorMinY() == -6 && MachineTier.SUPREME.getAcceleratorMaxY() == 8
                        && MachineTier.SUPREME.getAcceleratorHeight() == 15 && MachineTier.SUPREME.getAcceleratorGeodeSteps() == 6,
                "Supreme accelerator height/geode steps mismatch");

        // Verify legacy v1.0.x save-migration remapping (simpyadditions:* -> simplyadditions:*)
        helper.assertTrue(
                BuiltInRegistries.BLOCK.get(SimplyAdditions.remapLegacy(SimplyAdditions.legacyId("supreme_growth_accelerator"))) == ModBlocks.SUPREME_GROWTH_ACCELERATOR.get(),
                "Legacy block remap simpyadditions:supreme_growth_accelerator failed to resolve"
        );
        helper.assertTrue(
                BuiltInRegistries.BLOCK.get(SimplyAdditions.remapLegacy(SimplyAdditions.legacyId("simpyrium_energy_cell"))) == ModBlocks.SIMPLYRIUM_ENERGY_CELL.get(),
                "Legacy block remap simpyadditions:simpyrium_energy_cell failed to resolve"
        );
        helper.assertTrue(
                BuiltInRegistries.ITEM.get(SimplyAdditions.remapLegacy(SimplyAdditions.legacyId("simpy_wrench"))) == ModItems.SIMPLY_WRENCH.get(),
                "Legacy item remap simpyadditions:simpy_wrench failed to resolve"
        );
        helper.assertTrue(
                BuiltInRegistries.ITEM.get(SimplyAdditions.remapLegacy(SimplyAdditions.legacyId("simpyrium_alloy"))) == ModItems.SIMPLYRIUM_ALLOY.get(),
                "Legacy item remap simpyadditions:simpyrium_alloy failed to resolve"
        );
        helper.assertTrue(
                BuiltInRegistries.BLOCK_ENTITY_TYPE.get(SimplyAdditions.remapLegacy(SimplyAdditions.legacyId("simpy_assembler"))) == ModBlockEntities.SIMPLY_ASSEMBLER.get(),
                "Legacy block entity remap simpyadditions:simpy_assembler failed to resolve"
        );

        // Verify budding-geode detection & soft-dep tag keys (GeOre + common + Forge tags)
        helper.assertTrue(
                GrowthAcceleratorBlockEntity.isBuddingGeode(Blocks.BUDDING_AMETHYST.defaultBlockState(), Blocks.BUDDING_AMETHYST),
                "Expected vanilla Budding Amethyst (superclass of GeOre BuddingGeoreBlock) to be recognized"
        );
        helper.assertTrue(
                !GrowthAcceleratorBlockEntity.isBuddingGeode(Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.AMETHYST_BLOCK),
                "Plain Amethyst Block must not be treated as a budding geode"
        );
        helper.assertTrue(
                GrowthAcceleratorBlockEntity.GEORE_BUDDING_BLOCKS.location().equals(new ResourceLocation("geore", "budding_geore")),
                "Expected geore:budding_geore tag key"
        );
        helper.assertTrue(
                GrowthAcceleratorBlockEntity.COMMON_BUDDING_BLOCKS.location().equals(new ResourceLocation("c", "budding_blocks")),
                "Expected c:budding_blocks tag key"
        );
        helper.assertTrue(
                GrowthAcceleratorBlockEntity.FORGE_BUDDING_BLOCKS.location().equals(new ResourceLocation("forge", "budding_blocks")),
                "Expected forge:budding_blocks tag key"
        );
        helper.assertTrue(
                GrowthAcceleratorBlockEntity.COMMON_CLUSTERS.location().equals(new ResourceLocation("c", "clusters")),
                "Expected c:clusters tag key"
        );
        helper.assertTrue(
                GrowthAcceleratorBlockEntity.FORGE_CLUSTERS.location().equals(new ResourceLocation("forge", "clusters")),
                "Expected forge:clusters tag key"
        );

        // Clear workspace to air
        for (int x = 0; x < 7; x++) {
            for (int y = 0; y < 6; y++) {
                for (int z = 0; z < 7; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }

        // Supreme Growth Accelerator (interval = 5t, Y: -6..+8, 6 geode steps/cycle) at (3, 1, 3), radius = 2
        BlockPos accRel = new BlockPos(3, 1, 3);
        helper.setBlock(accRel, ModBlocks.SUPREME_GROWTH_ACCELERATOR.get());
        GrowthAcceleratorBlockEntity be = (GrowthAcceleratorBlockEntity) helper.getBlockEntity(accRel);
        be.setRadius(2);
        be.getEnergyStorage().setEnergy(2_000_000);

        // Two ground-floor open Budding Amethyst blocks + ONE upper-floor block at deltaY = +3 (proves multi-floor height > old +2!)
        BlockPos budLeft = new BlockPos(1, 1, 3);
        BlockPos budRight = new BlockPos(5, 1, 3);
        BlockPos budUpper = new BlockPos(3, 4, 3);
        helper.setBlock(budLeft, Blocks.BUDDING_AMETHYST);
        helper.setBlock(budRight, Blocks.BUDDING_AMETHYST);
        helper.setBlock(budUpper, Blocks.BUDDING_AMETHYST);

        // One already-finished Budding Amethyst surrounded by full clusters on all 6 faces
        BlockPos budFull = new BlockPos(3, 1, 1);
        helper.setBlock(budFull, Blocks.BUDDING_AMETHYST);
        for (Direction dir : Direction.values()) {
            helper.setBlock(
                    budFull.relative(dir),
                    Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, dir)
            );
        }

        // After 45 ticks (~9 cycles on Supreme at up to 6 stages/cycle), multiple faces must grow including upper floor!
        helper.runAfterDelay(45, () -> {
            int groundGrown = 0;
            for (BlockPos budPos : List.of(budLeft, budRight)) {
                for (Direction dir : Direction.values()) {
                    BlockState neighbor = helper.getBlockState(budPos.relative(dir));
                    if (neighbor.getBlock() instanceof AmethystClusterBlock) {
                        groundGrown++;
                    }
                }
            }
            int upperGrown = 0;
            for (Direction dir : Direction.values()) {
                BlockState neighbor = helper.getBlockState(budUpper.relative(dir));
                if (neighbor.getBlock() instanceof AmethystClusterBlock) {
                    upperGrown++;
                }
            }
            helper.assertTrue(groundGrown >= 4,
                    "Expected Supreme Growth Accelerator multi-face boost to grow >=4 faces on ground geodes, got " + groundGrown);
            helper.assertTrue(upperGrown > 0,
                    "Expected Supreme Growth Accelerator (Y: -6..+8) to reach upper-floor geode at deltaY=+3, got " + upperGrown);

            for (Direction dir : Direction.values()) {
                BlockState fullNeighbor = helper.getBlockState(budFull.relative(dir));
                helper.assertTrue(
                        fullNeighbor.is(Blocks.AMETHYST_CLUSTER) && fullNeighbor.getValue(AmethystClusterBlock.FACING) == dir,
                        "Fully grown cluster face " + dir + " must remain intact"
                );
            }
            helper.succeed();
        });
    }

    /**
     * Test 16: Ender IO-style multi-conduit bundle transfers FE and filtered Items simultaneously
     * through the exact same block space, supports up to 4 types, and drops every bundled conduit.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void multiConduitBundleTransfer(GameTestHelper helper) {
        BlockPos srcCellPos = new BlockPos(1, 1, 2);
        BlockPos dstCellPos = new BlockPos(4, 1, 2);
        BlockPos srcChestPos = new BlockPos(2, 1, 1);
        BlockPos dstChestPos = new BlockPos(3, 1, 3);
        BlockPos bundleA = new BlockPos(2, 1, 2);
        BlockPos bundleB = new BlockPos(3, 1, 2);

        helper.setBlock(srcCellPos, ModBlocks.FERRO_FLUX_ENERGY_CELL.get());
        helper.setBlock(dstCellPos, ModBlocks.FERRO_FLUX_ENERGY_CELL.get());
        helper.setBlock(srcChestPos, Blocks.CHEST);
        helper.setBlock(dstChestPos, Blocks.CHEST);

        // Place Item conduit as primary block at bundleA, Energy conduit as primary at bundleB, then merge all 4 types!
        helper.setBlock(bundleA, ModBlocks.VOID_GOLD_ITEM_CONDUIT.get());
        helper.setBlock(bundleB, ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get());

        ServerLevel level = helper.getLevel();
        BlockPos absA = helper.absolutePos(bundleA);
        BlockPos absB = helper.absolutePos(bundleB);

        EnergyCellBlockEntity srcCell = (EnergyCellBlockEntity) helper.getBlockEntity(srcCellPos);
        EnergyCellBlockEntity dstCell = (EnergyCellBlockEntity) helper.getBlockEntity(dstCellPos);
        srcCell.setSideMode(Direction.EAST, SideIoMode.OUTPUT);
        dstCell.setSideMode(Direction.WEST, SideIoMode.INPUT);
        srcCell.getEnergyStorage().setEnergyLong(500_000L);
        dstCell.getEnergyStorage().setEnergyLong(0L);

        ChestBlockEntity srcChest = (ChestBlockEntity) helper.getBlockEntity(srcChestPos);
        ChestBlockEntity dstChest = (ChestBlockEntity) helper.getBlockEntity(dstChestPos);
        srcChest.setItem(0, new ItemStack(Items.DIAMOND, 12));
        srcChest.setItem(1, new ItemStack(Items.COBBLESTONE, 16));

        ConduitBlockEntity beA = (ConduitBlockEntity) helper.getBlockEntity(bundleA);
        ConduitBlockEntity beB = (ConduitBlockEntity) helper.getBlockEntity(bundleB);

        helper.assertTrue(beA.addChannel(ConduitType.ENERGY, AlloyTier.VOID_GOLD), "Add ENERGY to bundleA");
        helper.assertTrue(beA.addChannel(ConduitType.FLUID, AlloyTier.FERRO_FLUX), "Add FLUID to bundleA");
        helper.assertTrue(beA.addChannel(ConduitType.CHEMICAL, AlloyTier.SIMPLYRIUM), "Add CHEMICAL to bundleA");
        helper.assertTrue(!beA.addChannel(ConduitType.ENERGY, AlloyTier.FERRO_FLUX), "Duplicate channel must be rejected");
        helper.assertTrue(beA.getChannelCount() == 4, "Expected 4 channels in bundleA");
        helper.assertTrue(beA.createDropStacks().size() == 4, "Breaking 4-in-1 bundle must drop 4 conduit items");

        helper.assertTrue(beB.addChannel(ConduitType.ITEM, AlloyTier.VOID_GOLD), "Add ITEM to bundleB");

        beA.refreshAllChannels();
        beB.refreshAllChannels();

        helper.assertTrue(level.getBlockState(absA).getValue(BaseConduitBlock.BUNDLED), "bundleA must set BUNDLED=true");
        helper.assertTrue(level.getBlockState(absB).getValue(BaseConduitBlock.BUNDLED), "bundleB must set BUNDLED=true");

        // Configure independent EXTRACT sides & whitelist filter (diamonds only) on bundleA
        beA.setExtractSide(ConduitType.ENERGY, Direction.WEST, true);
        beA.setExtractSide(ConduitType.ITEM, Direction.NORTH, true);
        beA.setWhitelist(ConduitType.ITEM, Direction.NORTH, true);
        beA.setFilterSlot(ConduitType.ITEM, Direction.NORTH, 0, new ItemStack(Items.DIAMOND));
        beA.refreshAllChannels();

        helper.runAfterDelay(10, () -> {
            long dstEnergy = dstCell.getEnergyStorage().getEnergyStoredLong();
            helper.assertTrue(dstEnergy > 0L,
                    "Expected bundled ENERGY channel to transfer FE into dstCell, got " + dstEnergy);
            int movedDiamonds = 0;
            int movedCobble = 0;
            for (int s = 0; s < dstChest.getContainerSize(); s++) {
                ItemStack st = dstChest.getItem(s);
                if (st.is(Items.DIAMOND)) movedDiamonds += st.getCount();
                if (st.is(Items.COBBLESTONE)) movedCobble += st.getCount();
            }
            helper.assertTrue(movedDiamonds == 12,
                    "Expected bundled ITEM channel to transfer 12 whitelisted diamonds, got " + movedDiamonds);
            helper.assertTrue(movedCobble == 0,
                    "Expected bundled ITEM whitelist to block cobblestone, moved " + movedCobble);

            // Removing one channel drops count to 3 while remaining bundled
            AlloyTier popped = beA.removeChannel(ConduitType.CHEMICAL);
            helper.assertTrue(popped == AlloyTier.SIMPLYRIUM && beA.getChannelCount() == 3,
                    "Expected CHEMICAL channel pop to leave 3 channels");
            helper.succeed();
        });
    }
}
