package com.simpy.simpyadditions.gametest;

import com.simpy.simpyadditions.SimpyAdditions;
import com.simpy.simpyadditions.block.CoalGeneratorBlock;
import com.simpy.simpyadditions.block.GrowthAcceleratorBlock;
import com.simpy.simpyadditions.blockentity.CoalGeneratorBlockEntity;
import com.simpy.simpyadditions.blockentity.GrowthAcceleratorBlockEntity;
import com.simpy.simpyadditions.blockentity.SolarPanelBlockEntity;
import com.simpy.simpyadditions.blockentity.SolarPanelBlockEntity.SolarStatus;
import com.simpy.simpyadditions.registry.ModBlocks;
import com.simpy.simpyadditions.util.MachineTier;
import com.simpy.simpyadditions.util.RedstoneMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/**
 * In-game NeoForge 1.21.1 GameTests executed inside a real headless Minecraft server
 * via {@code ./gradlew runGameTestServer}.
 */
@GameTestHolder(SimpyAdditions.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SimpyAdditionsGameTests {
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

    private SimpyAdditionsGameTests() {
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void allBlocksItemsAndRecipesRegistered(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (String name : EXPECTED_BLOCKS) {
            ResourceLocation id = SimpyAdditions.id(name);
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(id), "Missing registered block: " + id);
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), "Missing registered block item: " + id);
            helper.assertTrue(level.getRecipeManager().byKey(id).isPresent(), "Missing loaded recipe: " + id);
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

        IEnergyStorage energyCap = level.getCapability(Capabilities.EnergyStorage.BLOCK, accAbs, Direction.DOWN);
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
        IItemHandler itemHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, genAbs, Direction.UP);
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
            helper.assertTrue(received >= 400,
                    "Expected Coal Generator to auto-push FE into adjacent block, received=" + received);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void coalGeneratorEfficiencyAndBucketReturn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos genRel = new BlockPos(3, 2, 3);
        helper.setBlock(genRel, ModBlocks.SUPREME_COAL_GENERATOR.get());

        BlockPos genAbs = helper.absolutePos(genRel);
        IItemHandler itemHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, genAbs, Direction.UP);
        helper.assertTrue(itemHandler != null, "Missing IItemHandler on Supreme Coal Generator");

        itemHandler.insertItem(0, new ItemStack(Items.LAVA_BUCKET), false);

        helper.runAfterDelay(5, () -> {
            CoalGeneratorBlockEntity be = (CoalGeneratorBlockEntity) helper.getBlockEntity(genRel);
            // Empty bucket must remain in slot after igniting lava bucket
            ItemStack slotStack = itemHandler.getStackInSlot(0);
            helper.assertTrue(slotStack.is(Items.BUCKET), "Expected empty bucket after consuming lava bucket, got " + slotStack);

            // Supreme efficiency is 3.0x -> lava bucket (20,000 * 3 = 60,000 ticks > 32,767 short max!)
            int syncedMaxBurn = com.simpy.simpyadditions.menu.DataSyncHelper.getInt(
                    be.getContainerData(),
                    CoalGeneratorBlockEntity.DATA_MAX_BURN_LOW,
                    CoalGeneratorBlockEntity.DATA_MAX_BURN_HIGH
            );
            helper.assertTrue(syncedMaxBurn == 60_000,
                    "Expected 3.0x efficiency lava burn time 60000 via 32-bit ContainerData sync, got " + syncedMaxBurn);
            int stored = be.getEnergyStorage().getEnergyStored();
            helper.assertTrue(stored >= 10_240 * 3, "Expected Supreme Coal Generator to produce 10,240 FE/t, stored=" + stored);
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
        helper.assertTrue(level.getCapability(Capabilities.EnergyStorage.BLOCK, solarAbs, Direction.UP) == null,
                "Solar Panel UP face must NOT expose IEnergyStorage");
        helper.assertTrue(level.getCapability(Capabilities.EnergyStorage.BLOCK, solarAbs, Direction.DOWN) != null,
                "Solar Panel DOWN face must expose IEnergyStorage");
        helper.assertTrue(level.getCapability(Capabilities.EnergyStorage.BLOCK, solarAbs, Direction.NORTH) != null,
                "Solar Panel horizontal faces must expose IEnergyStorage");

        helper.runAfterDelay(15, () -> {
            SolarPanelBlockEntity solarBe = (SolarPanelBlockEntity) helper.getBlockEntity(solarRel);
            helper.assertTrue(solarBe.getStatus() == SolarStatus.ACTIVE,
                    "Expected SolarStatus.ACTIVE at noon with clear sky, got " + solarBe.getStatus());
            helper.assertTrue(solarBe.getCurrentOutput() == 320,
                    "Expected Elite Solar Panel output 320 FE/t, got " + solarBe.getCurrentOutput());
            helper.assertTrue(sinkBe.getEnergyStorage().getEnergyStored() >= 320 * 10,
                    "Expected Solar Panel to auto-push FE downward, sink has " + sinkBe.getEnergyStorage().getEnergyStored());

            // Block sky directly above the panel -> must transition to BLOCKED and stop generating
            helper.setBlock(new BlockPos(3, 4, 3), Blocks.STONE);
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(solarBe.getStatus() == SolarStatus.BLOCKED,
                        "Expected SolarStatus.BLOCKED when stone covers sky, got " + solarBe.getStatus());
                helper.assertTrue(solarBe.getCurrentOutput() == 0,
                        "Expected 0 FE/t when blocked, got " + solarBe.getCurrentOutput());
                helper.succeed();
            });
        });
    }
}
