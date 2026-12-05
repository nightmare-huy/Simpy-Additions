package com.nightmare.simplyadditions.blockentity;

import com.nightmare.simplyadditions.block.GrowthAcceleratorBlock;
import com.nightmare.simplyadditions.energy.ModEnergyStorage;
import com.nightmare.simplyadditions.menu.DataSyncHelper;
import com.nightmare.simplyadditions.menu.GrowthAcceleratorMenu;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.util.AreaPreviewTracker;
import com.nightmare.simplyadditions.util.MachineTier;
import com.nightmare.simplyadditions.util.RedstoneMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BuddingAmethystBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.MossBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.NyliumBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.RootedDirtBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SeagrassBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.TallSeagrassBlock;
import net.minecraft.world.level.block.TorchflowerCropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * BlockEntity for all 5 tiers of Mechanical Growth Accelerators.
 * <p>
 * Every {@code interval} ticks, scans and accelerates <b>every</b> supported plant and budding
 * geode (GeOre, vanilla amethyst, {@code #c:budding_blocks}) in a {@code (2R + 1) x (2R + 1)}
 * horizontal region and tier-scaled vertical range ({@code -1..+2} on Basic up to {@code -6..+8},
 * a full {@code 15x15x15} cube, on Supreme). Higher tiers also advance multiple crystal faces per
 * cycle on budding geodes. Energy consumption scales dynamically with the selected radius:
 * {@code BaseCost * (CurrentRadius / MaxRadius)}.
 */
public class GrowthAcceleratorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int DATA_COUNT = 8;
    public static final int DATA_ENERGY_LOW = 0;
    public static final int DATA_ENERGY_HIGH = 1;
    public static final int DATA_CAPACITY_LOW = 2;
    public static final int DATA_CAPACITY_HIGH = 3;
    public static final int DATA_RADIUS = 4;
    public static final int DATA_REDSTONE_MODE = 5;
    public static final int DATA_SHOW_AREA = 6;
    public static final int DATA_TICK_COUNTER = 7;

    private static final int MAX_PARTICLES_PER_CYCLE = 14;
    private static final Direction[] DIRECTIONS = Direction.values();

    /**
     * Soft-compatibility block tags for budding geodes/crystals (GeOre {@code geore:budding_geore},
     * NeoForge common {@code c:budding_blocks} covering GeOre, vanilla amethyst, AE2 Certus Quartz,
     * etc., and {@code c:clusters} to skip already fully grown crystal clusters).
     */
    public static final TagKey<Block> GEORE_BUDDING_BLOCKS =
            BlockTags.create(new ResourceLocation("geore", "budding_geore"));
    public static final TagKey<Block> COMMON_BUDDING_BLOCKS =
            BlockTags.create(new ResourceLocation("c", "budding_blocks"));
    public static final TagKey<Block> FORGE_BUDDING_BLOCKS =
            BlockTags.create(new ResourceLocation("forge", "budding_blocks"));
    public static final TagKey<Block> COMMON_CLUSTERS =
            BlockTags.create(new ResourceLocation("c", "clusters"));
    public static final TagKey<Block> FORGE_CLUSTERS =
            BlockTags.create(new ResourceLocation("forge", "clusters"));

    private static final String TAG_ENERGY = "Energy";
    private static final String TAG_RADIUS = "Radius";
    private static final String TAG_REDSTONE = "RedstoneMode";
    private static final String TAG_SHOW_AREA = "ShowArea";
    private static final String TAG_TICK = "TickCounter";

    private final MachineTier tier;
    private final ModEnergyStorage energyStorage;
    private LazyOptional<IEnergyStorage> lazyEnergy;

    private int radius;
    private RedstoneMode redstoneMode = RedstoneMode.ALWAYS_ACTIVE;
    private boolean showArea = false;
    private int tickCounter = 0;

    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ENERGY_LOW -> DataSyncHelper.lowBits(energyStorage.getEnergyStored());
                case DATA_ENERGY_HIGH -> DataSyncHelper.highBits(energyStorage.getEnergyStored());
                case DATA_CAPACITY_LOW -> DataSyncHelper.lowBits(energyStorage.getMaxEnergyStored());
                case DATA_CAPACITY_HIGH -> DataSyncHelper.highBits(energyStorage.getMaxEnergyStored());
                case DATA_RADIUS -> radius;
                case DATA_REDSTONE_MODE -> redstoneMode.ordinal();
                case DATA_SHOW_AREA -> showArea ? 1 : 0;
                case DATA_TICK_COUNTER -> tickCounter;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_RADIUS -> radius = clampRadius(value);
                case DATA_REDSTONE_MODE -> redstoneMode = RedstoneMode.byOrdinal(value);
                case DATA_SHOW_AREA -> showArea = value != 0;
                case DATA_TICK_COUNTER -> tickCounter = value;
                default -> {}
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public GrowthAcceleratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GROWTH_ACCELERATOR.get(), pos, state);
        this.tier = resolveTier(state);
        this.radius = this.tier.getAcceleratorMaxRadius();
        this.energyStorage = new ModEnergyStorage(
                this.tier.getAcceleratorCapacity(),
                this.tier.getAcceleratorMaxReceive(),
                0,
                this::setChanged
        );
        this.lazyEnergy = LazyOptional.of(() -> this.energyStorage);
    }

    private static MachineTier resolveTier(BlockState state) {
        if (state.getBlock() instanceof GrowthAcceleratorBlock block) {
            return block.getTier();
        }
        return MachineTier.BASIC;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GrowthAcceleratorBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        boolean hasSignal = serverLevel.hasNeighborSignal(pos);
        boolean redstoneAllowed = be.redstoneMode.canOperate(hasSignal);
        int costPerTick = be.getCurrentEnergyCost();

        boolean isWorking = false;
        if (redstoneAllowed && be.energyStorage.consumeEnergy(costPerTick)) {
            isWorking = true;
            be.tickCounter++;
            int interval = be.tier.getAcceleratorInterval();
            if (be.tickCounter >= interval) {
                be.tickCounter = 0;
                be.accelerateArea(serverLevel);
            }
        }

        if (state.getValue(GrowthAcceleratorBlock.ACTIVE) != isWorking) {
            serverLevel.setBlock(pos, state.setValue(GrowthAcceleratorBlock.ACTIVE, isWorking), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Checks and accelerates <b>all</b> supported plants and budding geodes within the configured
     * horizontal radius and this tier's vertical range ({@code [minY, maxY]}).
     */
    private void accelerateArea(ServerLevel level) {
        BlockPos origin = this.worldPosition;
        int minY = this.tier.getAcceleratorMinY();
        int maxY = this.tier.getAcceleratorMaxY();
        BlockPos min = origin.offset(-this.radius, minY, -this.radius);
        BlockPos max = origin.offset(this.radius, maxY, this.radius);

        RandomSource random = level.random;
        int particlesSpawned = 0;
        int geodeSteps = this.tier.getAcceleratorGeodeSteps();
        int geodeAttempts = this.tier.getAcceleratorGeodeAttemptsPerStep();

        for (BlockPos mutablePos : BlockPos.betweenClosed(min, max)) {
            if (mutablePos.equals(origin)) {
                continue;
            }

            BlockState targetState = level.getBlockState(mutablePos);
            if (targetState.isAir()) {
                continue;
            }

            Block targetBlock = targetState.getBlock();

            // Budding geodes (GeOre BuddingGeoreBlock, vanilla BuddingAmethystBlock, #c:budding_blocks)
            if (isBuddingGeode(targetState, targetBlock)) {
                BlockPos targetPos = mutablePos.immutable();
                List<BlockPos> grownFaces = tryGrowBuddingBlock(
                        level, targetPos, targetState, targetBlock, random, geodeSteps, geodeAttempts
                );
                for (BlockPos grownPos : grownFaces) {
                    if (particlesSpawned < MAX_PARTICLES_PER_CYCLE && random.nextFloat() < 0.50f) {
                        level.sendParticles(
                                ParticleTypes.HAPPY_VILLAGER,
                                grownPos.getX() + 0.5,
                                grownPos.getY() + 0.5,
                                grownPos.getZ() + 0.5,
                                2,
                                0.25, 0.25, 0.25,
                                0.01
                        );
                        particlesSpawned++;
                    }
                }
                continue;
            }

            if (!isPotentialPlant(targetBlock)) {
                continue;
            }

            BlockPos targetPos = mutablePos.immutable();
            if (tryGrowPlant(level, targetPos, targetState, targetBlock, random)) {
                if (particlesSpawned < MAX_PARTICLES_PER_CYCLE && random.nextFloat() < 0.35f) {
                    level.sendParticles(
                            ParticleTypes.HAPPY_VILLAGER,
                            targetPos.getX() + 0.5,
                            targetPos.getY() + 0.55,
                            targetPos.getZ() + 0.5,
                            1,
                            0.25, 0.2, 0.25,
                            0.01
                    );
                    particlesSpawned++;
                }
            }
        }
    }

    /**
     * Returns {@code true} for vanilla budding amethyst, all GeOre {@code BuddingGeoreBlock}
     * variants (which extend {@link BuddingAmethystBlock} and belong to {@code #geore:budding_geore}
     * and {@code #c:budding_blocks}), and other modded budding crystal blocks tagged with
     * {@code #c:budding_blocks}.
     */
    public static boolean isBuddingGeode(BlockState state, Block block) {
        return block instanceof BuddingAmethystBlock
                || state.is(GEORE_BUDDING_BLOCKS)
                || state.is(COMMON_BUDDING_BLOCKS)
                || state.is(FORGE_BUDDING_BLOCKS);
    }

    private static boolean hasGrowableAmethystFace(ServerLevel level, BlockPos pos) {
        for (Direction dir : DIRECTIONS) {
            BlockState neighbor = level.getBlockState(pos.relative(dir));
            if (BuddingAmethystBlock.canClusterGrowAtState(neighbor)) {
                return true;
            }
            if (neighbor.getBlock() instanceof AmethystClusterBlock
                    && !neighbor.is(Blocks.AMETHYST_CLUSTER)
                    && !neighbor.is(COMMON_CLUSTERS)
                    && !neighbor.is(FORGE_CLUSTERS)
                    && neighbor.hasProperty(AmethystClusterBlock.FACING)
                    && neighbor.getValue(AmethystClusterBlock.FACING) == dir) {
                return true;
            }
        }
        return false;
    }

    /**
     * Advances up to {@code maxSteps} crystal growth stages on a budding geode in a single cycle
     * using standard {@code randomTick} calls (up to {@code attemptsPerStep} rolls per stage).
     * <p>
     * Respects mod balancing configs (such as GeOre's {@code geore-common.toml} per-ore growth
     * rates) without mixins or hard dependencies. Stops immediately if all 6 faces are full
     * clusters or if the budding block itself changes state (e.g. degrading AE2 certus quartz).
     *
     * @return list of {@link BlockPos} faces where crystal growth occurred (for particle spawning)
     */
    private static List<BlockPos> tryGrowBuddingBlock(
            ServerLevel level, BlockPos pos, BlockState state, Block block,
            RandomSource random, int maxSteps, int attemptsPerStep
    ) {
        boolean isAmethystLike = block instanceof BuddingAmethystBlock;
        if (isAmethystLike && !hasGrowableAmethystFace(level, pos)) {
            return List.of();
        }

        BlockState[] beforeNeighbors = new BlockState[DIRECTIONS.length];
        for (int i = 0; i < DIRECTIONS.length; i++) {
            beforeNeighbors[i] = level.getBlockState(pos.relative(DIRECTIONS[i]));
        }

        List<BlockPos> grownPositions = null;
        for (int step = 0; step < maxSteps; step++) {
            if (step > 0 && isAmethystLike && !hasGrowableAmethystFace(level, pos)) {
                break;
            }

            boolean grewThisStep = false;
            for (int attempt = 0; attempt < attemptsPerStep; attempt++) {
                BlockState currentState = level.getBlockState(pos);
                if (currentState != state) {
                    if (grownPositions == null) {
                        grownPositions = new ArrayList<>(1);
                    }
                    grownPositions.add(pos);
                    return grownPositions;
                }

                currentState.randomTick(level, pos, random);

                for (int i = 0; i < DIRECTIONS.length; i++) {
                    BlockPos neighborPos = pos.relative(DIRECTIONS[i]);
                    BlockState after = level.getBlockState(neighborPos);
                    if (after != beforeNeighbors[i]) {
                        beforeNeighbors[i] = after;
                        if (grownPositions == null) {
                            grownPositions = new ArrayList<>(maxSteps);
                        }
                        grownPositions.add(neighborPos);
                        grewThisStep = true;
                    }
                }

                // If the budding block itself degraded/transformed, abort further steps this cycle
                if (level.getBlockState(pos) != state) {
                    if (!grewThisStep) {
                        if (grownPositions == null) {
                            grownPositions = new ArrayList<>(1);
                        }
                        grownPositions.add(pos);
                    }
                    return grownPositions;
                }

                if (grewThisStep) {
                    break;
                }
            }
        }

        return grownPositions != null ? grownPositions : List.of();
    }

    private static boolean isPotentialPlant(Block block) {
        return block instanceof CropBlock
                || block instanceof SaplingBlock
                || block instanceof SugarCaneBlock
                || block instanceof CactusBlock
                || block instanceof NetherWartBlock
                || block instanceof StemBlock
                || block instanceof PitcherCropBlock
                || block instanceof TorchflowerCropBlock
                || block instanceof SweetBerryBushBlock
                || block instanceof BonemealableBlock;
    }

    private static boolean tryGrowPlant(ServerLevel level, BlockPos pos, BlockState state, Block block, RandomSource random) {
        // 1. Standard crops, TorchflowerCropBlock, and modded crops (including Mystical Agriculture)
        if (block instanceof CropBlock crop) {
            if (crop.isMaxAge(state)) {
                return false;
            }
            if (crop.isValidBonemealTarget(level, pos, state, false)) {
                crop.performBonemeal(level, random, pos, state);
                return level.getBlockState(pos) != state;
            }
            // Fallback for modded crops (e.g. Mystical Agriculture) that disable bonemeal
            state.randomTick(level, pos, random);
            if (level.getBlockState(pos) != state) {
                return true;
            }
            if (ForgeHooks.onCropsGrowPre(level, pos, state, true)) {
                int nextAge = Math.min(crop.getMaxAge(), crop.getAge(state) + 1);
                BlockState grown = crop.getStateForAge(nextAge);
                if (grown != state) {
                    level.setBlock(pos, grown, Block.UPDATE_CLIENTS);
                    ForgeHooks.onCropsGrowPost(level, pos, state);
                    return true;
                }
            }
            return false;
        }

        // 2. Saplings
        if (block instanceof SaplingBlock sapling) {
            sapling.advanceTree(level, pos, state, random);
            return level.getBlockState(pos) != state;
        }

        // 3. Sugar Cane & Cactus (non-bonemealable vertical stalks up to height 3)
        if (block instanceof SugarCaneBlock) {
            return growVerticalStalk(level, pos, state, block, SugarCaneBlock.AGE);
        }
        if (block instanceof CactusBlock) {
            return growVerticalStalk(level, pos, state, block, CactusBlock.AGE);
        }

        // 4. Nether Wart (non-bonemealable)
        if (block instanceof NetherWartBlock) {
            int age = state.getValue(NetherWartBlock.AGE);
            if (age < NetherWartBlock.MAX_AGE && ForgeHooks.onCropsGrowPre(level, pos, state, true)) {
                level.setBlock(pos, state.setValue(NetherWartBlock.AGE, age + 1), Block.UPDATE_CLIENTS);
                ForgeHooks.onCropsGrowPost(level, pos, state);
                return true;
            }
            return false;
        }

        // 5. Pumpkin / Melon Stems (grow stem, then trigger fruiting once mature)
        if (block instanceof StemBlock stem) {
            int age = state.getValue(StemBlock.AGE);
            if (age < StemBlock.MAX_AGE && stem.isValidBonemealTarget(level, pos, state, false)) {
                stem.performBonemeal(level, random, pos, state);
                return level.getBlockState(pos) != state;
            }
            if (age >= StemBlock.MAX_AGE) {
                state.randomTick(level, pos, random);
                return level.getBlockState(pos) != state;
            }
            return false;
        }

        // 6. Pitcher Crop (explicitly checked before DoublePlantBlock exclusion)
        if (block instanceof PitcherCropBlock pitcher) {
            if (pitcher.isValidBonemealTarget(level, pos, state, false)) {
                pitcher.performBonemeal(level, random, pos, state);
                return level.getBlockState(pos) != state;
            }
            return false;
        }

        // 7. Sweet Berry Bush
        if (block instanceof SweetBerryBushBlock bush) {
            if (bush.isValidBonemealTarget(level, pos, state, false)) {
                bush.performBonemeal(level, random, pos, state);
                return level.getBlockState(pos) != state;
            }
            return false;
        }

        // 8. Any other vanilla or modded BonemealableBlock (excluding decorative terrain spreaders)
        if (block instanceof BonemealableBlock bonemealable) {
            if (isExcludedTerrainSpreader(block)) {
                return false;
            }
            if (bonemealable.isValidBonemealTarget(level, pos, state, false)) {
                bonemealable.performBonemeal(level, random, pos, state);
                return true;
            }
        }

        return false;
    }

    private static boolean isExcludedTerrainSpreader(Block block) {
        return block instanceof GrassBlock
                || block instanceof NyliumBlock
                || block instanceof MossBlock
                || block instanceof RootedDirtBlock
                || block instanceof TallGrassBlock
                || block instanceof DoublePlantBlock
                || block instanceof SeagrassBlock
                || block instanceof TallSeagrassBlock
                || block instanceof FlowerBlock;
    }

    private static boolean growVerticalStalk(ServerLevel level, BlockPos pos, BlockState state, Block block, IntegerProperty ageProperty) {
        BlockPos above = pos.above();
        if (!level.isEmptyBlock(above)) {
            return false;
        }

        int stalkHeight = 1;
        while (stalkHeight < 3 && level.getBlockState(pos.below(stalkHeight)).is(block)) {
            stalkHeight++;
        }
        if (stalkHeight >= 3) {
            return false;
        }

        if (!ForgeHooks.onCropsGrowPre(level, pos, state, true)) {
            return false;
        }

        int currentAge = state.getValue(ageProperty);
        int nextAge = currentAge + 4;
        if (nextAge >= 15) {
            level.setBlockAndUpdate(above, block.defaultBlockState());
            level.setBlock(pos, state.setValue(ageProperty, 0), Block.UPDATE_INVISIBLE);
        } else {
            level.setBlock(pos, state.setValue(ageProperty, nextAge), Block.UPDATE_INVISIBLE);
        }
        ForgeHooks.onCropsGrowPost(level, pos, state);
        return true;
    }

    // --- Accessors & Mutators ---

    public MachineTier getTier() {
        return tier;
    }

    public ModEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public ContainerData getContainerData() {
        return containerData;
    }

    public int getRadius() {
        return radius;
    }

    public int getMaxRadius() {
        return tier.getAcceleratorMaxRadius();
    }

    public int getCurrentEnergyCost() {
        return tier.getAcceleratorCostForRadius(radius);
    }

    public RedstoneMode getRedstoneMode() {
        return redstoneMode;
    }

    public boolean isShowArea() {
        return showArea;
    }

    public void setRadius(int newRadius) {
        int clamped = clampRadius(newRadius);
        if (this.radius != clamped) {
            this.radius = clamped;
            setChangedAndSync();
        }
    }

    public void adjustRadius(int delta) {
        setRadius(this.radius + delta);
    }

    public void cycleRedstoneMode() {
        this.redstoneMode = this.redstoneMode.next();
        setChangedAndSync();
    }

    public void toggleShowArea() {
        this.showArea = !this.showArea;
        setChangedAndSync();
    }

    private int clampRadius(int value) {
        return Math.max(1, Math.min(value, tier.getAcceleratorMaxRadius()));
    }

    private void setChangedAndSync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    // --- Lifecycle & Client Area Tracking ---

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && level.isClientSide) {
            AreaPreviewTracker.setTracked(level, worldPosition, showArea);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && level.isClientSide) {
            AreaPreviewTracker.setTracked(level, worldPosition, false);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (level != null && level.isClientSide) {
            AreaPreviewTracker.setTracked(level, worldPosition, false);
        }
    }

    // --- Forge Capabilities ---

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY) {
            return lazyEnergy.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyEnergy.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        this.lazyEnergy = LazyOptional.of(() -> this.energyStorage);
    }

    // --- NBT Persistence & Client Sync ---

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        energyStorage.saveToTag(tag, TAG_ENERGY);
        tag.putInt(TAG_TICK, tickCounter);
        saveSyncTags(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energyStorage.loadFromTag(tag, TAG_ENERGY);
        if (tag.contains(TAG_TICK)) {
            this.tickCounter = Math.max(0, tag.getInt(TAG_TICK));
        }
        if (tag.contains(TAG_RADIUS)) {
            this.radius = clampRadius(tag.getInt(TAG_RADIUS));
        }
        if (tag.contains(TAG_REDSTONE)) {
            this.redstoneMode = RedstoneMode.byOrdinal(tag.getInt(TAG_REDSTONE));
        }
        if (tag.contains(TAG_SHOW_AREA)) {
            this.showArea = tag.getBoolean(TAG_SHOW_AREA);
        }
        if (this.level != null && this.level.isClientSide) {
            AreaPreviewTracker.setTracked(this.level, this.worldPosition, this.showArea);
        }
    }

    private void saveSyncTags(CompoundTag tag) {
        tag.putInt(TAG_RADIUS, radius);
        tag.putInt(TAG_REDSTONE, redstoneMode.ordinal());
        tag.putBoolean(TAG_SHOW_AREA, showArea);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveSyncTags(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // --- MenuProvider ---

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new GrowthAcceleratorMenu(containerId, playerInventory, this, this.containerData);
    }
}
