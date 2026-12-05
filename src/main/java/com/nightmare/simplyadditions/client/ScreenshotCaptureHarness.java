package com.nightmare.simplyadditions.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.block.BaseConduitBlock;
import com.nightmare.simplyadditions.block.CoalGeneratorBlock;
import com.nightmare.simplyadditions.block.EnergyCellBlock;
import com.nightmare.simplyadditions.block.EnrichmentChamberBlock;
import com.nightmare.simplyadditions.block.GrowthAcceleratorBlock;
import com.nightmare.simplyadditions.block.SimplyAssemblerBlock;
import com.nightmare.simplyadditions.blockentity.CoalGeneratorBlockEntity;
import com.nightmare.simplyadditions.blockentity.ConduitBlockEntity;
import com.nightmare.simplyadditions.blockentity.EnergyCellBlockEntity;
import com.nightmare.simplyadditions.blockentity.EnrichmentChamberBlockEntity;
import com.nightmare.simplyadditions.blockentity.GrowthAcceleratorBlockEntity;
import com.nightmare.simplyadditions.blockentity.SimplyAssemblerBlockEntity;
import com.nightmare.simplyadditions.blockentity.SolarPanelBlockEntity;
import com.nightmare.simplyadditions.client.screen.CoalGeneratorScreen;
import com.nightmare.simplyadditions.client.screen.ConduitFilterScreen;
import com.nightmare.simplyadditions.client.screen.EnergyCellScreen;
import com.nightmare.simplyadditions.client.screen.EnrichmentChamberScreen;
import com.nightmare.simplyadditions.client.screen.GrowthAcceleratorScreen;
import com.nightmare.simplyadditions.client.screen.SimplyAssemblerScreen;
import com.nightmare.simplyadditions.client.screen.SolarPanelScreen;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.registry.ModItems;
import com.nightmare.simplyadditions.util.AlloyTier;
import com.nightmare.simplyadditions.util.ConduitType;
import com.nightmare.simplyadditions.util.SideIoMode;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Opt-in automated screenshot harness activated ONLY when the JVM property
 * {@code -Dsimplyadditions.captureScreenshots=true} is passed (used by CI to capture
 * real in-game screenshots of all textures, 3D working area preview, and GUIs).
 */
@EventBusSubscriber(modid = SimplyAdditions.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class ScreenshotCaptureHarness {
    private static final boolean ENABLED = Boolean.getBoolean("simplyadditions.captureScreenshots");
    private static final long WATCHDOG_MS = 240_000L;

    private enum Stage {
        WAIT_TITLE,
        WAIT_WORLD,
        BUILD_SHOWCASE,
        WAIT_SHOWCASE_SHOT,
        POSITION_CLOSEUP_SHOT,
        WAIT_CLOSEUP_SHOT,
        POSITION_AREA_SHOT,
        WAIT_AREA_SHOT,
        OPEN_ACC_GUI,
        WAIT_ACC_GUI,
        OPEN_COAL_GUI,
        WAIT_COAL_GUI,
        OPEN_SOLAR_GUI,
        WAIT_SOLAR_GUI,
        POSITION_PART2_SHOT,
        WAIT_PART2_SHOT,
        OPEN_ENRICHMENT_GUI,
        WAIT_ENRICHMENT_GUI,
        OPEN_CELL_GUI,
        WAIT_CELL_GUI,
        OPEN_FILTER_GUI,
        WAIT_FILTER_GUI,
        POSITION_PART3_SHOT,
        WAIT_PART3_SHOT,
        OPEN_ASSEMBLER_GUI,
        WAIT_ASSEMBLER_GUI,
        DONE
    }

    private static Stage stage = Stage.WAIT_TITLE;
    private static int framesInStage = 0;
    private static long startTimeMs = 0L;

    // Showcase anchor positions (populated on server build)
    private static final int BASE_Y = -60; // Vanilla superflat top grass layer is y = -61, air starts at -60
    private static final BlockPos FARM_ACC_POS = new BlockPos(10, BASE_Y + 1, 0);
    private static final BlockPos COAL_GUI_POS = new BlockPos(0, BASE_Y + 1, 0);
    private static final BlockPos SOLAR_GUI_POS = new BlockPos(2, BASE_Y + 1, 3);
    private static final BlockPos PART2_EC_POS = new BlockPos(-3, BASE_Y + 1, -11);
    private static final BlockPos PART2_CELL_POS = new BlockPos(3, BASE_Y + 1, -11);
    private static final BlockPos PART2_PIPE_POS = new BlockPos(-2, BASE_Y + 1, -9);
    private static final BlockPos PART3_ASM_ULT_POS = new BlockPos(12, BASE_Y + 1, -11);

    private static double camX, camY, camZ;
    private static float camYaw, camPitch;
    private static boolean lockCamera = false;

    private ScreenshotCaptureHarness() {
    }

    @SubscribeEvent
    public static void onRenderFramePost(RenderFrameEvent.Post event) {
        if (!ENABLED || stage == Stage.DONE) {
            return;
        }

        if (startTimeMs == 0L) {
            startTimeMs = System.currentTimeMillis();
        }

        Minecraft mc = Minecraft.getInstance();
        if (System.currentTimeMillis() - startTimeMs > WATCHDOG_MS) {
            SimplyAdditions.LOGGER.error("[ScreenshotHarness] Watchdog timeout in stage {}", stage);
            stage = Stage.DONE;
            mc.stop();
            return;
        }

        if (lockCamera && mc.player != null) {
            applyClientCamera(mc);
        }

        framesInStage++;

        switch (stage) {
            case WAIT_TITLE -> {
                if (mc.getOverlay() != null) {
                    return;
                }
                if (mc.screen instanceof AccessibilityOnboardingScreen) {
                    mc.options.onboardAccessibility = false;
                    mc.options.save();
                    mc.setScreen(new TitleScreen());
                    return;
                }
                if (mc.screen instanceof TitleScreen && framesInStage >= 3) {
                    SimplyAdditions.LOGGER.info("[ScreenshotHarness] Creating fresh superflat showcase world...");
                    GameRules rules = new GameRules();
                    rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
                    rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
                    rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);

                    LevelSettings settings = new LevelSettings(
                            "Simply Showcase",
                            GameType.CREATIVE,
                            false,
                            Difficulty.PEACEFUL,
                            true,
                            rules,
                            WorldDataConfiguration.DEFAULT
                    );
                    WorldOptions options = new WorldOptions(42L, false, false);
                    mc.createWorldOpenFlows().createFreshLevel(
                            "simply_showcase_" + System.currentTimeMillis(),
                            settings,
                            options,
                            registryAccess -> registryAccess.registryOrThrow(Registries.WORLD_PRESET)
                                    .getHolderOrThrow(WorldPresets.FLAT)
                                    .value()
                                    .createWorldDimensions(),
                            mc.screen
                    );
                    advance(Stage.WAIT_WORLD);
                }
            }
            case WAIT_WORLD -> {
                if (mc.level != null && mc.player != null && mc.getSingleplayerServer() != null && mc.screen == null && framesInStage >= 10) {
                    advance(Stage.BUILD_SHOWCASE);
                }
            }
            case BUILD_SHOWCASE -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> buildShowcaseWorld(server));
                mc.options.hideGui = true;
                // Closer isometric angle overlooking all 15 HD photo-textured blocks
                setCameraTarget(mc, server, -4.4, BASE_Y + 4.4, 7.0, 0.2, BASE_Y + 1.0, 0.2);
                advance(Stage.WAIT_SHOWCASE_SHOT);
            }
            case WAIT_SHOWCASE_SHOT -> {
                if (framesInStage >= 35) {
                    saveScreenshot(mc, "01_all_machines_showcase.png");
                    advance(Stage.POSITION_CLOSEUP_SHOT);
                }
            }
            case POSITION_CLOSEUP_SHOT -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                mc.options.hideGui = true;
                // Hero macro close-up of the 3-machine plinth at x = -11..-9, z = 0 (Solar + Coal + Growth Accelerator)
                setCameraTarget(mc, server, -11.4, BASE_Y + 3.05, 3.0, -9.5, BASE_Y + 1.35, 0.5);
                advance(Stage.WAIT_CLOSEUP_SHOT);
            }
            case WAIT_CLOSEUP_SHOT -> {
                if (framesInStage >= 25) {
                    saveScreenshot(mc, "06_closeup_hd_blocks.png");
                    advance(Stage.POSITION_AREA_SHOT);
                }
            }
            case POSITION_AREA_SHOT -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                mc.options.hideGui = true;
                // View overlooking the 5x5 farm with Supreme Growth Accelerator & glowing 3D working area box
                setCameraTarget(mc, server, 15.6, BASE_Y + 5.4, 6.2, 10.5, BASE_Y + 1.5, 0.5);
                advance(Stage.WAIT_AREA_SHOT);
            }
            case WAIT_AREA_SHOT -> {
                if (framesInStage >= 25) {
                    saveScreenshot(mc, "02_growth_area_3d_box.png");
                    advance(Stage.OPEN_ACC_GUI);
                }
            }
            case OPEN_ACC_GUI -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                mc.options.hideGui = false;
                setCameraTarget(mc, server, 13.0, BASE_Y + 3.4, 3.2, 10.5, BASE_Y + 1.5, 0.5);
                server.execute(() -> {
                    ServerPlayer sp = getSinglePlayer(server);
                    ServerLevel level = server.getLevel(Level.OVERWORLD);
                    if (sp != null && level != null && level.getBlockEntity(FARM_ACC_POS) instanceof GrowthAcceleratorBlockEntity be) {
                        be.getEnergyStorage().setEnergy(18_250_000);
                        sp.openMenu(be, FARM_ACC_POS);
                    }
                });
                advance(Stage.WAIT_ACC_GUI);
            }
            case WAIT_ACC_GUI -> {
                if (mc.screen instanceof GrowthAcceleratorScreen && framesInStage >= 10) {
                    saveScreenshot(mc, "03_gui_growth_accelerator.png");
                    advance(Stage.OPEN_COAL_GUI);
                }
            }
            case OPEN_COAL_GUI -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                setCameraTarget(mc, server, 0.5, BASE_Y + 3.0, 4.5, 0.5, BASE_Y + 1.5, 0.5);
                server.execute(() -> {
                    ServerPlayer sp = getSinglePlayer(server);
                    ServerLevel level = server.getLevel(Level.OVERWORLD);
                    if (sp != null && level != null && level.getBlockEntity(COAL_GUI_POS) instanceof CoalGeneratorBlockEntity be) {
                        be.getEnergyStorage().setEnergy(410_000);
                        be.getItemHandler().setStackInSlot(0, new ItemStack(Items.COAL, 48));
                        sp.openMenu(be, COAL_GUI_POS);
                    }
                });
                advance(Stage.WAIT_COAL_GUI);
            }
            case WAIT_COAL_GUI -> {
                if (mc.screen instanceof CoalGeneratorScreen && framesInStage >= 10) {
                    saveScreenshot(mc, "04_gui_coal_generator.png");
                    advance(Stage.OPEN_SOLAR_GUI);
                }
            }
            case OPEN_SOLAR_GUI -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> {
                    ServerPlayer sp = getSinglePlayer(server);
                    ServerLevel level = server.getLevel(Level.OVERWORLD);
                    if (sp != null && level != null && level.getBlockEntity(SOLAR_GUI_POS) instanceof SolarPanelBlockEntity be) {
                        be.getEnergyStorage().setEnergy(1_320_000);
                        sp.openMenu(be, SOLAR_GUI_POS);
                    }
                });
                advance(Stage.WAIT_SOLAR_GUI);
            }
            case WAIT_SOLAR_GUI -> {
                if (mc.screen instanceof SolarPanelScreen && framesInStage >= 10) {
                    saveScreenshot(mc, "05_gui_solar_panel.png");
                    mc.setScreen(null);
                    advance(Stage.POSITION_PART2_SHOT);
                }
            }
            case POSITION_PART2_SHOT -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                mc.options.hideGui = false;
                setCameraTarget(mc, server, 0.2, BASE_Y + 4.3, -4.4, 0.0, BASE_Y + 1.35, -10.5);
                server.execute(() -> {
                    ServerPlayer sp = getSinglePlayer(server);
                    if (sp != null) {
                        sp.getInventory().setItem(0, new ItemStack(ModItems.SIMPLY_WRENCH.get()));
                        sp.getInventory().setItem(1, new ItemStack(ModItems.FERRO_FLUX_ALLOY.get(), 16));
                        sp.getInventory().setItem(2, new ItemStack(ModItems.VOID_GOLD_ALLOY.get(), 8));
                        sp.getInventory().setItem(3, new ItemStack(ModItems.SIMPLYRIUM_ALLOY.get(), 4));
                        sp.getInventory().selected = 0;
                    }
                });
                advance(Stage.WAIT_PART2_SHOT);
            }
            case WAIT_PART2_SHOT -> {
                if (framesInStage >= 18) {
                    mc.options.hideGui = false;
                    saveScreenshot(mc, "07_part2_showcase.png");
                    advance(Stage.OPEN_ENRICHMENT_GUI);
                }
            }
            case OPEN_ENRICHMENT_GUI -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> {
                    ServerPlayer sp = getSinglePlayer(server);
                    ServerLevel level = server.getLevel(Level.OVERWORLD);
                    if (sp != null && level != null && level.getBlockEntity(PART2_EC_POS) instanceof EnrichmentChamberBlockEntity be) {
                        be.getEnergyStorage().setEnergy(410_000);
                        be.getItemHandler().setStackInSlot(0, new ItemStack(ModItems.FERRO_FLUX_ALLOY.get(), 8));
                        be.getItemHandler().setStackInSlot(1, new ItemStack(Items.GOLD_INGOT, 8));
                        be.getItemHandler().setStackInSlot(2, new ItemStack(Items.ENDER_PEARL, 8));
                        be.getItemHandler().setStackInSlot(3, new ItemStack(Items.GLOWSTONE_DUST, 16));
                        be.getItemHandler().setStackInSlot(4, new ItemStack(ModItems.VOID_GOLD_ALLOY.get(), 3));
                        sp.openMenu(be, PART2_EC_POS);
                    }
                });
                advance(Stage.WAIT_ENRICHMENT_GUI);
            }
            case WAIT_ENRICHMENT_GUI -> {
                if (mc.screen instanceof EnrichmentChamberScreen && framesInStage >= 14) {
                    saveScreenshot(mc, "08_gui_enrichment_chamber.png");
                    mc.setScreen(null);
                    advance(Stage.OPEN_CELL_GUI);
                }
            }
            case OPEN_CELL_GUI -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> {
                    ServerPlayer sp = getSinglePlayer(server);
                    ServerLevel level = server.getLevel(Level.OVERWORLD);
                    if (sp != null && level != null && level.getBlockEntity(PART2_CELL_POS) instanceof EnergyCellBlockEntity be) {
                        be.getEnergyStorage().setEnergyLong(1_480_000_000L);
                        be.setSideMode(Direction.UP, SideIoMode.INPUT);
                        be.setSideMode(Direction.DOWN, SideIoMode.OUTPUT);
                        be.setSideMode(Direction.EAST, SideIoMode.OUTPUT);
                        be.setSideMode(Direction.NORTH, SideIoMode.DISABLED);
                        sp.openMenu(be, PART2_CELL_POS);
                    }
                });
                advance(Stage.WAIT_CELL_GUI);
            }
            case WAIT_CELL_GUI -> {
                if (mc.screen instanceof EnergyCellScreen && framesInStage >= 10) {
                    saveScreenshot(mc, "09_gui_energy_cell.png");
                    mc.setScreen(null);
                    advance(Stage.OPEN_FILTER_GUI);
                }
            }
            case OPEN_FILTER_GUI -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> {
                    ServerPlayer sp = getSinglePlayer(server);
                    ServerLevel level = server.getLevel(Level.OVERWORLD);
                    if (sp != null && level != null && level.getBlockEntity(PART2_PIPE_POS) instanceof ConduitBlockEntity be) {
                        be.setWhitelist(Direction.WEST, true);
                        be.setFilterSlot(Direction.WEST, 0, new ItemStack(ModItems.FERRO_FLUX_ALLOY.get()));
                        be.setFilterSlot(Direction.WEST, 1, new ItemStack(ModItems.VOID_GOLD_ALLOY.get()));
                        be.setFilterSlot(Direction.WEST, 2, new ItemStack(ModItems.SIMPLYRIUM_ALLOY.get()));
                        be.setFilterSlot(Direction.WEST, 3, new ItemStack(Items.NETHER_STAR));
                        sp.openMenu(new SimpleMenuProvider(
                                (id, inv, p) -> new com.nightmare.simplyadditions.menu.ConduitFilterMenu(id, inv, be, Direction.WEST),
                                be.getBlockState().getBlock().getName()
                        ), buf -> {
                            buf.writeBlockPos(PART2_PIPE_POS);
                            buf.writeByte(Direction.WEST.get3DDataValue());
                        });
                    }
                });
                advance(Stage.WAIT_FILTER_GUI);
            }
            case WAIT_FILTER_GUI -> {
                if (mc.screen instanceof ConduitFilterScreen && framesInStage >= 10) {
                    saveScreenshot(mc, "10_gui_conduit_filter.png");
                    mc.setScreen(null);
                    advance(Stage.POSITION_PART3_SHOT);
                }
            }
            case POSITION_PART3_SHOT -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                mc.options.hideGui = true;
                setCameraTarget(mc, server, 10.5, BASE_Y + 3.4, -6.2, 10.0, BASE_Y + 1.45, -11.0);
                // Keep all 3 assemblers actively crafting with halogen worklights lit!
                server.execute(() -> {
                    ServerLevel level = server.getLevel(Level.OVERWORLD);
                    if (level == null) {
                        return;
                    }
                    seedActiveAssemblerT1(level, new BlockPos(8, BASE_Y + 1, -11));
                    seedActiveAssemblerT2(level, new BlockPos(10, BASE_Y + 1, -11));
                    seedActiveAssemblerT3(level, PART3_ASM_ULT_POS);
                });
                advance(Stage.WAIT_PART3_SHOT);
            }
            case WAIT_PART3_SHOT -> {
                if (framesInStage >= 16) {
                    saveScreenshot(mc, "11_part3_assemblers.png");
                    mc.options.hideGui = false;
                    advance(Stage.OPEN_ASSEMBLER_GUI);
                }
            }
            case OPEN_ASSEMBLER_GUI -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    return;
                }
                server.execute(() -> {
                    ServerPlayer sp = getSinglePlayer(server);
                    ServerLevel level = server.getLevel(Level.OVERWORLD);
                    if (sp != null && level != null && level.getBlockEntity(PART3_ASM_ULT_POS) instanceof SimplyAssemblerBlockEntity be) {
                        seedActiveAssemblerT3(level, PART3_ASM_ULT_POS);
                        sp.openMenu(be, PART3_ASM_ULT_POS);
                    }
                });
                advance(Stage.WAIT_ASSEMBLER_GUI);
            }
            case WAIT_ASSEMBLER_GUI -> {
                if (mc.screen instanceof SimplyAssemblerScreen && framesInStage >= 18) {
                    saveScreenshot(mc, "12_gui_assembler.png");
                    SimplyAdditions.LOGGER.info("[ScreenshotHarness] All 12 screenshots captured cleanly! Stopping client.");
                    stage = Stage.DONE;
                    mc.stop();
                }
            }
            case DONE -> {
            }
        }
    }

    private static void advance(Stage next) {
        SimplyAdditions.LOGGER.info("[ScreenshotHarness] Stage {} -> {}", stage, next);
        stage = next;
        framesInStage = 0;
    }

    private static ServerPlayer getSinglePlayer(IntegratedServer server) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        return players.isEmpty() ? null : players.get(0);
    }

    private static void setCameraTarget(Minecraft mc, IntegratedServer server,
                                        double eyeX, double eyeY, double eyeZ,
                                        double targetX, double targetY, double targetZ) {
        double dx = targetX - eyeX;
        double dy = targetY - eyeY;
        double dz = targetZ - eyeZ;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        camYaw = (float) (Math.atan2(-dx, dz) * (180.0 / Math.PI));
        camPitch = (float) (-Math.atan2(dy, horiz) * (180.0 / Math.PI));
        double eyeHeight = mc.player != null ? mc.player.getEyeHeight() : 1.62;
        camX = eyeX;
        camY = eyeY - eyeHeight;
        camZ = eyeZ;
        lockCamera = true;

        applyClientCamera(mc);

        server.execute(() -> {
            ServerPlayer sp = getSinglePlayer(server);
            ServerLevel level = server.getLevel(Level.OVERWORLD);
            if (sp != null && level != null) {
                sp.setGameMode(GameType.CREATIVE);
                sp.getAbilities().mayfly = true;
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                sp.teleportTo(level, camX, camY, camZ, camYaw, camPitch);
                sp.setYHeadRot(camYaw);
            }
        });
    }

    private static void applyClientCamera(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        mc.player.getAbilities().mayfly = true;
        mc.player.getAbilities().flying = true;
        mc.player.setDeltaMovement(0, 0, 0);
        mc.player.absMoveTo(camX, camY, camZ, camYaw, camPitch);
        mc.player.setYRot(camYaw);
        mc.player.setXRot(camPitch);
        mc.player.yRotO = camYaw;
        mc.player.xRotO = camPitch;
        mc.player.yHeadRot = camYaw;
        mc.player.yHeadRotO = camYaw;
    }

    private static void buildShowcaseWorld(IntegratedServer server) {
        ServerLevel level = server.getLevel(Level.OVERWORLD);
        if (level == null) {
            return;
        }
        level.setDayTime(5500L);
        level.setWeatherParameters(100_000, 0, false, false);

        // 1. Clean polished deepslate / smooth stone showcase platform for all 15 blocks
        for (int x = -6; x <= 6; x++) {
            for (int z = -5; z <= 5; z++) {
                boolean border = (x == -6 || x == 6 || z == -5 || z == 5);
                Block floor = border ? Blocks.POLISHED_DEEPSLATE : ((x + z) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS);
                level.setBlockAndUpdate(new BlockPos(x, BASE_Y, z), floor.defaultBlockState());
                for (int y = BASE_Y + 1; y <= BASE_Y + 4; y++) {
                    level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                }
            }
        }

        int[] cols = {-4, -2, 0, 2, 4};

        // Row 1 (z = -3): 5 Tiers of Growth Accelerators (all ACTIVE & energized!)
        Block[] accelerators = {
                ModBlocks.BASIC_GROWTH_ACCELERATOR.get(),
                ModBlocks.ADVANCED_GROWTH_ACCELERATOR.get(),
                ModBlocks.ELITE_GROWTH_ACCELERATOR.get(),
                ModBlocks.ULTIMATE_GROWTH_ACCELERATOR.get(),
                ModBlocks.SUPREME_GROWTH_ACCELERATOR.get()
        };
        for (int i = 0; i < 5; i++) {
            BlockPos p = new BlockPos(cols[i], BASE_Y + 1, -3);
            level.setBlockAndUpdate(p, accelerators[i].defaultBlockState().setValue(GrowthAcceleratorBlock.ACTIVE, true));
            if (level.getBlockEntity(p) instanceof GrowthAcceleratorBlockEntity be) {
                be.getEnergyStorage().setEnergy(be.getEnergyStorage().getMaxEnergyStored());
            }
        }

        // Row 2 (z = 0): 5 Tiers of Coal Generators (facing SOUTH toward camera, all LIT & burning!)
        Block[] coalGens = {
                ModBlocks.BASIC_COAL_GENERATOR.get(),
                ModBlocks.ADVANCED_COAL_GENERATOR.get(),
                ModBlocks.ELITE_COAL_GENERATOR.get(),
                ModBlocks.ULTIMATE_COAL_GENERATOR.get(),
                ModBlocks.SUPREME_COAL_GENERATOR.get()
        };
        for (int i = 0; i < 5; i++) {
            BlockPos p = new BlockPos(cols[i], BASE_Y + 1, 0);
            level.setBlockAndUpdate(p, coalGens[i].defaultBlockState()
                    .setValue(CoalGeneratorBlock.FACING, Direction.SOUTH)
                    .setValue(CoalGeneratorBlock.LIT, true));
            if (level.getBlockEntity(p) instanceof CoalGeneratorBlockEntity be) {
                be.getItemHandler().setStackInSlot(0, new ItemStack(Items.COAL_BLOCK, 32));
            }
        }

        // Row 3 (z = 3): 5 Tiers of Solar Panels (sleek 6px photovoltaic slabs)
        Block[] solarPanels = {
                ModBlocks.BASIC_SOLAR_PANEL.get(),
                ModBlocks.ADVANCED_SOLAR_PANEL.get(),
                ModBlocks.ELITE_SOLAR_PANEL.get(),
                ModBlocks.ULTIMATE_SOLAR_PANEL.get(),
                ModBlocks.SUPREME_SOLAR_PANEL.get()
        };
        for (int i = 0; i < 5; i++) {
            BlockPos p = new BlockPos(cols[i], BASE_Y + 1, 3);
            level.setBlockAndUpdate(p, solarPanels[i].defaultBlockState());
            if (level.getBlockEntity(p) instanceof SolarPanelBlockEntity be) {
                be.getEnergyStorage().setEnergy(be.getEnergyStorage().getMaxEnergyStored() / 2);
            }
        }

        // 1b. Dedicated side-by-side macro close-up plinth (x = -12..-8, z = -1..2)
        for (int px = -12; px <= -8; px++) {
            for (int pz = -1; pz <= 2; pz++) {
                level.setBlockAndUpdate(new BlockPos(px, BASE_Y, pz), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                for (int y = BASE_Y + 1; y <= BASE_Y + 3; y++) {
                    level.setBlockAndUpdate(new BlockPos(px, y, pz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        BlockPos closeSolar = new BlockPos(-11, BASE_Y + 1, 0);
        level.setBlockAndUpdate(closeSolar, ModBlocks.ELITE_SOLAR_PANEL.get().defaultBlockState());
        BlockPos closeSolar2 = new BlockPos(-11, BASE_Y + 1, 1);
        level.setBlockAndUpdate(closeSolar2, ModBlocks.SUPREME_SOLAR_PANEL.get().defaultBlockState());

        BlockPos closeCoal = new BlockPos(-10, BASE_Y + 1, 0);
        level.setBlockAndUpdate(closeCoal, ModBlocks.ELITE_COAL_GENERATOR.get().defaultBlockState()
                .setValue(CoalGeneratorBlock.FACING, Direction.SOUTH)
                .setValue(CoalGeneratorBlock.LIT, true));
        if (level.getBlockEntity(closeCoal) instanceof CoalGeneratorBlockEntity be) {
            be.getItemHandler().setStackInSlot(0, new ItemStack(Items.COAL_BLOCK, 32));
        }

        BlockPos closeAcc = new BlockPos(-9, BASE_Y + 1, 0);
        level.setBlockAndUpdate(closeAcc, ModBlocks.SUPREME_GROWTH_ACCELERATOR.get().defaultBlockState()
                .setValue(GrowthAcceleratorBlock.ACTIVE, true));
        if (level.getBlockEntity(closeAcc) instanceof GrowthAcceleratorBlockEntity be) {
            be.getEnergyStorage().setEnergy(be.getEnergyStorage().getMaxEnergyStored());
        }

        // 2. Mini 5x5 Showcase Farm centered at FARM_ACC_POS = (10, BASE_Y + 1, 0) with 3D working area box ON
        int fx = FARM_ACC_POS.getX();
        int fz = FARM_ACC_POS.getZ();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean rim = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                BlockPos floorPos = new BlockPos(fx + dx, BASE_Y, fz + dz);
                if (rim) {
                    level.setBlockAndUpdate(floorPos, Blocks.OAK_LOG.defaultBlockState());
                } else if (dx == 0 && dz == 0) {
                    level.setBlockAndUpdate(floorPos, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                } else if ((dx == -1 && dz == -1) || (dx == 1 && dz == 1)) {
                    level.setBlockAndUpdate(floorPos, Blocks.WATER.defaultBlockState());
                } else if (dx == 2 && dz == -2) {
                    level.setBlockAndUpdate(floorPos, Blocks.SAND.defaultBlockState());
                    level.setBlockAndUpdate(floorPos.above(), Blocks.CACTUS.defaultBlockState());
                    level.setBlockAndUpdate(floorPos.above(2), Blocks.CACTUS.defaultBlockState());
                } else if (dx == -2 && dz == -1) {
                    level.setBlockAndUpdate(floorPos, Blocks.SAND.defaultBlockState());
                    level.setBlockAndUpdate(floorPos.above(), Blocks.SUGAR_CANE.defaultBlockState());
                    level.setBlockAndUpdate(floorPos.above(2), Blocks.SUGAR_CANE.defaultBlockState());
                } else if (dz == 2) {
                    level.setBlockAndUpdate(floorPos, Blocks.SOUL_SAND.defaultBlockState());
                    level.setBlockAndUpdate(floorPos.above(), Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE, 3));
                } else {
                    level.setBlockAndUpdate(floorPos, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                    int age = ((Math.abs(dx) + Math.abs(dz)) % 2 == 0) ? 7 : 5;
                    Block crop = (dx < 0) ? Blocks.WHEAT : Blocks.CARROTS;
                    level.setBlockAndUpdate(floorPos.above(), crop.defaultBlockState().setValue(CropBlock.AGE, age));
                }
            }
        }

        level.setBlockAndUpdate(FARM_ACC_POS, ModBlocks.SUPREME_GROWTH_ACCELERATOR.get()
                .defaultBlockState().setValue(GrowthAcceleratorBlock.ACTIVE, true));
        if (level.getBlockEntity(FARM_ACC_POS) instanceof GrowthAcceleratorBlockEntity be) {
            be.setRadius(2); // 5x5 area matching the farm frame
            be.getEnergyStorage().setEnergy(18_250_000);
            if (!be.isShowArea()) {
                be.toggleShowArea(); // Enables 3D translucent bounding box & syncs to client!
            }
        }

        // 3. Part 2 Showcase Platform (z = -13..-7, x = -5..5): Metallurgy, Energy Cells & Supercharged Conduits
        for (int x = -5; x <= 5; x++) {
            for (int z = -13; z <= -7; z++) {
                boolean border = (x == -5 || x == 5 || z == -13 || z == -7);
                Block floor = border ? Blocks.POLISHED_DEEPSLATE : ((x + z) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS);
                level.setBlockAndUpdate(new BlockPos(x, BASE_Y, z), floor.defaultBlockState());
                for (int y = BASE_Y + 1; y <= BASE_Y + 4; y++) {
                    level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                }
            }
        }

        // Back row (z = -11): Active Enrichment Chamber + 3 Energy Storage Cells facing SOUTH
        level.setBlockAndUpdate(PART2_EC_POS, ModBlocks.ENRICHMENT_CHAMBER.get().defaultBlockState()
                .setValue(EnrichmentChamberBlock.FACING, Direction.SOUTH)
                .setValue(EnrichmentChamberBlock.ACTIVE, true));
        level.setBlockAndUpdate(new BlockPos(-1, BASE_Y + 1, -11), ModBlocks.FERRO_FLUX_ENERGY_CELL.get().defaultBlockState()
                .setValue(EnergyCellBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(new BlockPos(1, BASE_Y + 1, -11), ModBlocks.VOID_GOLD_ENERGY_CELL.get().defaultBlockState()
                .setValue(EnergyCellBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(PART2_CELL_POS, ModBlocks.SIMPLYRIUM_ENERGY_CELL.get().defaultBlockState()
                .setValue(EnergyCellBlock.FACING, Direction.SOUTH));

        // Connect cells with Simplyrium Energy Conduits on top (y = BASE_Y + 2)
        for (int x = -3; x <= 3; x++) {
            BlockPos cp = new BlockPos(x, BASE_Y + 2, -11);
            level.setBlockAndUpdate(cp, ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get().defaultBlockState());
        }
        for (int x = -3; x <= 3; x++) {
            ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get().refreshConnections(level, new BlockPos(x, BASE_Y + 2, -11));
        }
        ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get().toggleExtractMode(
                level, new BlockPos(3, BASE_Y + 2, -11),
                level.getBlockState(new BlockPos(3, BASE_Y + 2, -11)), Direction.DOWN, null);

        // Front row (z = -9): Item Conduit connecting two Chests (EXTRACT orange + INSERT blue collars!)
        level.setBlockAndUpdate(new BlockPos(-3, BASE_Y + 1, -9), Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(0, BASE_Y + 1, -9), Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(PART2_PIPE_POS, ModBlocks.VOID_GOLD_ITEM_CONDUIT.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(-1, BASE_Y + 1, -9), ModBlocks.VOID_GOLD_ITEM_CONDUIT.get().defaultBlockState());
        ModBlocks.VOID_GOLD_ITEM_CONDUIT.get().refreshConnections(level, PART2_PIPE_POS);
        ModBlocks.VOID_GOLD_ITEM_CONDUIT.get().refreshConnections(level, new BlockPos(-1, BASE_Y + 1, -9));
        ModBlocks.VOID_GOLD_ITEM_CONDUIT.get().toggleExtractMode(
                level, PART2_PIPE_POS, level.getBlockState(PART2_PIPE_POS), Direction.WEST, null);

        // Right front display (x = 2..3, z = -9..-8): Ender IO-style multi-conduit bundles in ONE block!
        // z = -9: 2-in-1 Fluid + Energy bundle; z = -8: 4-in-1 Energy + Item + Fluid + Chemical bundle
        for (int bx : new int[]{2, 3}) {
            BlockPos pairPos = new BlockPos(bx, BASE_Y + 1, -9);
            level.setBlockAndUpdate(pairPos, ModBlocks.FERRO_FLUX_FLUID_CONDUIT.get().defaultBlockState());
            if (level.getBlockEntity(pairPos) instanceof ConduitBlockEntity pbe) {
                pbe.addChannel(ConduitType.ENERGY, AlloyTier.FERRO_FLUX);
            }
            BlockPos quadPos = new BlockPos(bx, BASE_Y + 1, -8);
            level.setBlockAndUpdate(quadPos, ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get().defaultBlockState());
            if (level.getBlockEntity(quadPos) instanceof ConduitBlockEntity qbe) {
                qbe.addChannel(ConduitType.ITEM, AlloyTier.VOID_GOLD);
                qbe.addChannel(ConduitType.FLUID, AlloyTier.FERRO_FLUX);
                qbe.addChannel(ConduitType.CHEMICAL, AlloyTier.SIMPLYRIUM);
            }
        }
        for (int bx : new int[]{2, 3}) {
            ModBlocks.FERRO_FLUX_FLUID_CONDUIT.get().refreshConnections(level, new BlockPos(bx, BASE_Y + 1, -9));
            ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get().refreshConnections(level, new BlockPos(bx, BASE_Y + 1, -8));
        }

        // 4. Part 3 Showcase Platform (x = 6..14, z = -13..-8): 3-Tier Simply Assemblers + overhead conduit bus
        for (int x = 6; x <= 14; x++) {
            for (int z = -13; z <= -8; z++) {
                boolean border = (x == 6 || x == 14 || z == -13 || z == -8);
                Block floor = border ? Blocks.POLISHED_DEEPSLATE : ((x + z) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS);
                level.setBlockAndUpdate(new BlockPos(x, BASE_Y, z), floor.defaultBlockState());
                for (int y = BASE_Y + 1; y <= BASE_Y + 4; y++) {
                    level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(new BlockPos(8, BASE_Y + 1, -11), ModBlocks.BASIC_ASSEMBLER.get().defaultBlockState()
                .setValue(SimplyAssemblerBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(new BlockPos(10, BASE_Y + 1, -11), ModBlocks.ADVANCED_ASSEMBLER.get().defaultBlockState()
                .setValue(SimplyAssemblerBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(PART3_ASM_ULT_POS, ModBlocks.ULTIMATE_ASSEMBLER.get().defaultBlockState()
                .setValue(SimplyAssemblerBlock.FACING, Direction.SOUTH));
        // Rear power bus: Simplyrium Energy Cell + conduits feeding the backs of the 3 Assemblers so 3x3 tops stay visible!
        BlockPos p3Cell = new BlockPos(10, BASE_Y + 1, -12);
        level.setBlockAndUpdate(p3Cell, ModBlocks.SIMPLYRIUM_ENERGY_CELL.get().defaultBlockState()
                .setValue(EnergyCellBlock.FACING, Direction.NORTH));
        for (int x : new int[]{8, 9, 11, 12}) {
            level.setBlockAndUpdate(new BlockPos(x, BASE_Y + 1, -12),
                    ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get().defaultBlockState());
        }
        for (int x : new int[]{8, 9, 11, 12}) {
            ModBlocks.SIMPLYRIUM_ENERGY_CONDUIT.get().refreshConnections(level, new BlockPos(x, BASE_Y + 1, -12));
        }
    }

    private static void seedActiveAssemblerT1(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SimplyAssemblerBlockEntity be) {
            be.getEnergyStorage().setEnergy(850_000);
            var inv = be.getItemHandler();
            for (int i : new int[]{0, 1, 2, 6, 7, 8}) inv.setStackInSlot(i, new ItemStack(ModItems.FERRO_FLUX_ALLOY.get(), 16));
            inv.setStackInSlot(3, new ItemStack(Items.GLASS, 16));
            inv.setStackInSlot(4, new ItemStack(Items.REDSTONE_BLOCK, 16));
            inv.setStackInSlot(5, new ItemStack(Items.GLASS, 16));
        }
    }

    private static void seedActiveAssemblerT2(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SimplyAssemblerBlockEntity be) {
            be.getEnergyStorage().setEnergy(7_500_000);
            var inv = be.getItemHandler();
            for (int i : new int[]{0, 2, 6, 8}) inv.setStackInSlot(i, new ItemStack(ModItems.VOID_GOLD_ALLOY.get(), 16));
            inv.setStackInSlot(1, new ItemStack(Items.GOLD_BLOCK, 16));
            inv.setStackInSlot(7, new ItemStack(Items.GOLD_BLOCK, 16));
            inv.setStackInSlot(3, new ItemStack(Items.REDSTONE_BLOCK, 16));
            inv.setStackInSlot(5, new ItemStack(Items.REDSTONE_BLOCK, 16));
            inv.setStackInSlot(4, new ItemStack(ModBlocks.FERRO_FLUX_ENERGY_CELL.get(), 1));
        }
    }

    private static void seedActiveAssemblerT3(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SimplyAssemblerBlockEntity be) {
            be.getEnergyStorage().setEnergy(82_000_000);
            var inv = be.getItemHandler();
            // Supreme Growth Accelerator recipe (ASA / SMS / ANA)
            for (int i : new int[]{0, 2, 6, 8}) inv.setStackInSlot(i, new ItemStack(ModItems.SIMPLYRIUM_ALLOY.get(), 8));
            for (int i : new int[]{1, 3, 5}) inv.setStackInSlot(i, new ItemStack(Items.NETHER_STAR, 8));
            inv.setStackInSlot(4, new ItemStack(ModBlocks.ULTIMATE_GROWTH_ACCELERATOR.get(), 4));
            inv.setStackInSlot(7, new ItemStack(Items.NETHERITE_BLOCK, 8));
        }
    }

    private static void saveScreenshot(Minecraft mc, String filename) {
        String customDir = System.getProperty("simplyadditions.screenshotDir", "screenshots");
        Path outDir = Path.of(customDir);
        try {
            Files.createDirectories(outDir);
            Path outFile = outDir.resolve(filename);
            try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                image.writeToFile(outFile);
            }
            SimplyAdditions.LOGGER.info("[ScreenshotHarness] Saved screenshot: {} ({} bytes)",
                    outFile.toAbsolutePath(), Files.size(outFile));
        } catch (Exception e) {
            SimplyAdditions.LOGGER.error("[ScreenshotHarness] Failed to save {}", filename, e);
        }
    }
}
