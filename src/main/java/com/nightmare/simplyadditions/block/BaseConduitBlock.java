package com.nightmare.simplyadditions.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nightmare.simplyadditions.blockentity.ConduitBlockEntity;
import com.nightmare.simplyadditions.compat.MekanismChemicalBridge;
import com.nightmare.simplyadditions.item.SimplyWrenchItem;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.util.AlloyTier;
import com.nightmare.simplyadditions.util.ConduitSideMode;
import com.nightmare.simplyadditions.util.ConduitType;
import com.nightmare.simplyadditions.util.EnergyFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Ultra-slim Ender IO-style Supercharged Conduit block supporting up to 4 conduit types
 * (Energy, Item, Fluid, Mekanism Chemical) bundled inside the exact same single block space.
 * <ul>
 *     <li>Right-click an existing conduit with a different conduit type to merge them into one block.</li>
 *     <li>Right-click with a higher tier of the same type to upgrade that channel in-place.</li>
 *     <li>Right-click with {@link SimplyWrenchItem} (or {@code Shift + Right-Click} empty hand) to toggle
 *         {@code INSERT}/{@code EXTRACT} on the aimed channel.</li>
 *     <li>{@code Shift + Right-Click} with {@link SimplyWrenchItem} on a multi-conduit bundle pops out
 *         the single aimed conduit without breaking the rest of the bundle.</li>
 *     <li>Plain Right-click on an {@code EXTRACT} face opens the 9-slot Blacklist/Whitelist Filter GUI.</li>
 * </ul>
 */
public class BaseConduitBlock extends BaseEntityBlock {
    public static final MapCodec<BaseConduitBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    propertiesCodec(),
                    ConduitType.CODEC.fieldOf("conduit_type").forGetter(BaseConduitBlock::getConduitType),
                    AlloyTier.CODEC.fieldOf("tier").forGetter(BaseConduitBlock::getTier)
            ).apply(instance, BaseConduitBlock::new)
    );

    public static final EnumProperty<ConduitSideMode> NORTH = EnumProperty.create("north", ConduitSideMode.class);
    public static final EnumProperty<ConduitSideMode> SOUTH = EnumProperty.create("south", ConduitSideMode.class);
    public static final EnumProperty<ConduitSideMode> EAST = EnumProperty.create("east", ConduitSideMode.class);
    public static final EnumProperty<ConduitSideMode> WEST = EnumProperty.create("west", ConduitSideMode.class);
    public static final EnumProperty<ConduitSideMode> UP = EnumProperty.create("up", ConduitSideMode.class);
    public static final EnumProperty<ConduitSideMode> DOWN = EnumProperty.create("down", ConduitSideMode.class);
    /** True when 2..4 conduit types coexist in this block; switches rendering to {@code ConduitBundleRenderer}. */
    public static final BooleanProperty BUNDLED = BooleanProperty.create("bundled");

    public static final float BUNDLE_OFFSET_PX = 1.65f;
    public static final float BUNDLE_ARM_HALF_PX = 1.1f;

    public static final Map<Direction, EnumProperty<ConduitSideMode>> SIDE_PROPERTIES = new EnumMap<>(Direction.class);
    private static final VoxelShape CORE_SHAPE = Block.box(6.0, 6.0, 6.0, 10.0, 10.0, 10.0);
    private static final VoxelShape BUNDLE_CORE_FALLBACK = Block.box(4.8, 4.8, 4.8, 11.2, 11.2, 11.2);
    private static final Map<Direction, VoxelShape> ARM_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> COLLAR_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> BUNDLE_COLLAR_SHAPES = new EnumMap<>(Direction.class);
    private static final VoxelShape[] SHAPE_CACHE = new VoxelShape[64 * 64]; // low 6 bits = arm, high 6 bits = collar

    static {
        SIDE_PROPERTIES.put(Direction.NORTH, NORTH);
        SIDE_PROPERTIES.put(Direction.SOUTH, SOUTH);
        SIDE_PROPERTIES.put(Direction.EAST, EAST);
        SIDE_PROPERTIES.put(Direction.WEST, WEST);
        SIDE_PROPERTIES.put(Direction.UP, UP);
        SIDE_PROPERTIES.put(Direction.DOWN, DOWN);

        ARM_SHAPES.put(Direction.NORTH, Block.box(6.5, 6.5, 0.0, 9.5, 9.5, 6.5));
        ARM_SHAPES.put(Direction.SOUTH, Block.box(6.5, 6.5, 9.5, 9.5, 9.5, 16.0));
        ARM_SHAPES.put(Direction.WEST, Block.box(0.0, 6.5, 6.5, 6.5, 9.5, 9.5));
        ARM_SHAPES.put(Direction.EAST, Block.box(9.5, 6.5, 6.5, 16.0, 9.5, 9.5));
        ARM_SHAPES.put(Direction.DOWN, Block.box(6.5, 0.0, 6.5, 9.5, 6.5, 9.5));
        ARM_SHAPES.put(Direction.UP, Block.box(6.5, 9.5, 6.5, 9.5, 16.0, 9.5));

        COLLAR_SHAPES.put(Direction.NORTH, Block.box(5.5, 5.5, 0.0, 10.5, 10.5, 1.8));
        COLLAR_SHAPES.put(Direction.SOUTH, Block.box(5.5, 5.5, 14.2, 10.5, 10.5, 16.0));
        COLLAR_SHAPES.put(Direction.WEST, Block.box(0.0, 5.5, 5.5, 1.8, 10.5, 10.5));
        COLLAR_SHAPES.put(Direction.EAST, Block.box(14.2, 5.5, 5.5, 16.0, 10.5, 10.5));
        COLLAR_SHAPES.put(Direction.DOWN, Block.box(5.5, 0.0, 5.5, 10.5, 1.8, 10.5));
        COLLAR_SHAPES.put(Direction.UP, Block.box(5.5, 14.2, 5.5, 10.5, 16.0, 10.5));

        BUNDLE_COLLAR_SHAPES.put(Direction.NORTH, Block.box(4.4, 4.4, 0.0, 11.6, 11.6, 1.4));
        BUNDLE_COLLAR_SHAPES.put(Direction.SOUTH, Block.box(4.4, 4.4, 14.6, 11.6, 11.6, 16.0));
        BUNDLE_COLLAR_SHAPES.put(Direction.WEST, Block.box(0.0, 4.4, 4.4, 1.4, 11.6, 11.6));
        BUNDLE_COLLAR_SHAPES.put(Direction.EAST, Block.box(14.6, 4.4, 4.4, 16.0, 11.6, 11.6));
        BUNDLE_COLLAR_SHAPES.put(Direction.DOWN, Block.box(4.4, 0.0, 4.4, 11.6, 1.4, 11.6));
        BUNDLE_COLLAR_SHAPES.put(Direction.UP, Block.box(4.4, 14.6, 4.4, 11.6, 16.0, 11.6));
    }

    private final ConduitType conduitType;
    private final AlloyTier tier;

    public BaseConduitBlock(Properties properties, ConduitType conduitType, AlloyTier tier) {
        super(properties);
        this.conduitType = conduitType;
        this.tier = tier;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, ConduitSideMode.NONE)
                .setValue(SOUTH, ConduitSideMode.NONE)
                .setValue(EAST, ConduitSideMode.NONE)
                .setValue(WEST, ConduitSideMode.NONE)
                .setValue(UP, ConduitSideMode.NONE)
                .setValue(DOWN, ConduitSideMode.NONE)
                .setValue(BUNDLED, false));
    }

    public ConduitType getConduitType() {
        return conduitType;
    }

    public AlloyTier getTier() {
        return tier;
    }

    public static EnumProperty<ConduitSideMode> propertyFor(Direction side) {
        return SIDE_PROPERTIES.get(side);
    }

    /**
     * Fixed perpendicular 2D pixel offsets {@code (a, b)} from block center {@code 8.0} for each conduit type
     * inside a multi-conduit bundle, keeping parallel lines laser-straight across 2/3/4-way bundles.
     * <ul>
     *     <li>X-axis arm: {@code dy = a, dz = b}</li>
     *     <li>Y-axis arm: {@code dx = a, dz = b}</li>
     *     <li>Z-axis arm: {@code dx = a, dy = b}</li>
     * </ul>
     */
    public static float getBundleOffsetA(ConduitType type) {
        return switch (type) {
            case ENERGY, FLUID -> -BUNDLE_OFFSET_PX;
            case ITEM, CHEMICAL -> BUNDLE_OFFSET_PX;
        };
    }

    public static float getBundleOffsetB(ConduitType type) {
        return switch (type) {
            case ENERGY, ITEM -> BUNDLE_OFFSET_PX;
            case FLUID, CHEMICAL -> -BUNDLE_OFFSET_PX;
        };
    }

    /**
     * Dedicated non-overlapping 3D node center offset {@code [dx, dy, dz]} in pixel units around {@code (8,8,8)}
     * used for central bundle junctions.
     */
    public static float[] getBundleNodeCenterPx(ConduitType type) {
        return switch (type) {
            case ENERGY -> new float[]{8.0f - BUNDLE_OFFSET_PX, 8.0f + BUNDLE_OFFSET_PX, 8.0f + BUNDLE_OFFSET_PX};
            case ITEM -> new float[]{8.0f + BUNDLE_OFFSET_PX, 8.0f + BUNDLE_OFFSET_PX, 8.0f - BUNDLE_OFFSET_PX};
            case FLUID -> new float[]{8.0f - BUNDLE_OFFSET_PX, 8.0f - BUNDLE_OFFSET_PX, 8.0f - BUNDLE_OFFSET_PX};
            case CHEMICAL -> new float[]{8.0f + BUNDLE_OFFSET_PX, 8.0f - BUNDLE_OFFSET_PX, 8.0f + BUNDLE_OFFSET_PX};
        };
    }

    /**
     * Returns the perpendicular center coordinates {@code [x, y, z]} of a bundled arm along {@code axis}
     * (the coordinate along {@code axis} itself is set to {@code 8.0f}).
     */
    public static float[] getBundleArmCenterPx(ConduitType type, Direction.Axis axis) {
        float a = getBundleOffsetA(type);
        float b = getBundleOffsetB(type);
        return switch (axis) {
            case X -> new float[]{8.0f, 8.0f + a, 8.0f + b};
            case Y -> new float[]{8.0f + a, 8.0f, 8.0f + b};
            case Z -> new float[]{8.0f + a, 8.0f + b, 8.0f};
        };
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, UP, DOWN, BUNDLED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(BUNDLED) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(BUNDLED)) {
            if (level.getBlockEntity(pos) instanceof ConduitBlockEntity be && be.isBundled()) {
                VoxelShape cached = be.getCachedBundleShape();
                if (cached != null) {
                    return cached;
                }
                VoxelShape built = buildBundleShape(be);
                be.setCachedBundleShape(built);
                return built;
            }
            return BUNDLE_CORE_FALLBACK;
        }

        int armMask = 0;
        int collarMask = 0;
        for (Direction dir : Direction.values()) {
            ConduitSideMode mode = state.getValue(propertyFor(dir));
            int bit = 1 << dir.get3DDataValue();
            if (mode.isConnected()) {
                armMask |= bit;
                if (mode.isEndpoint()) {
                    collarMask |= bit;
                }
            }
        }
        int key = (collarMask << 6) | armMask;
        VoxelShape cached = SHAPE_CACHE[key];
        if (cached != null) {
            return cached;
        }
        VoxelShape shape = CORE_SHAPE;
        for (Direction dir : Direction.values()) {
            int bit = 1 << dir.get3DDataValue();
            if ((armMask & bit) != 0) {
                shape = Shapes.or(shape, ARM_SHAPES.get(dir));
            }
            if ((collarMask & bit) != 0) {
                shape = Shapes.or(shape, COLLAR_SHAPES.get(dir));
            }
        }
        SHAPE_CACHE[key] = shape;
        return shape;
    }

    private static VoxelShape buildBundleShape(ConduitBlockEntity be) {
        VoxelShape shape = Shapes.empty();
        float r = BUNDLE_ARM_HALF_PX + 0.25f;
        int[] endpointCounts = new int[6];

        for (Map.Entry<ConduitType, ConduitBlockEntity.ChannelData> entry : be.getChannels().entrySet()) {
            ConduitType type = entry.getKey();
            ConduitBlockEntity.ChannelData data = entry.getValue();
            float[] nc = getBundleNodeCenterPx(type);
            shape = Shapes.or(shape, Block.box(nc[0] - r, nc[1] - r, nc[2] - r, nc[0] + r, nc[1] + r, nc[2] + r));

            for (Direction dir : Direction.values()) {
                ConduitSideMode mode = data.sideModes[dir.get3DDataValue()];
                if (!mode.isConnected()) {
                    continue;
                }
                float[] ac = getBundleArmCenterPx(type, dir.getAxis());
                VoxelShape arm = switch (dir) {
                    case NORTH -> Block.box(ac[0] - r, ac[1] - r, 0.0, ac[0] + r, ac[1] + r, 8.0);
                    case SOUTH -> Block.box(ac[0] - r, ac[1] - r, 8.0, ac[0] + r, ac[1] + r, 16.0);
                    case WEST -> Block.box(0.0, ac[1] - r, ac[2] - r, 8.0, ac[1] + r, ac[2] + r);
                    case EAST -> Block.box(8.0, ac[1] - r, ac[2] - r, 16.0, ac[1] + r, ac[2] + r);
                    case DOWN -> Block.box(ac[0] - r, 0.0, ac[2] - r, ac[0] + r, 8.0, ac[2] + r);
                    case UP -> Block.box(ac[0] - r, 8.0, ac[2] - r, ac[0] + r, 16.0, ac[2] + r);
                };
                shape = Shapes.or(shape, arm);
                if (mode.isEndpoint()) {
                    endpointCounts[dir.get3DDataValue()]++;
                }
            }
        }
        for (Direction dir : Direction.values()) {
            if (endpointCounts[dir.get3DDataValue()] > 0) {
                shape = Shapes.or(shape, BUNDLE_COLLAR_SHAPES.get(dir));
            }
        }
        return shape.isEmpty() ? BUNDLE_CORE_FALLBACK : shape;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof ConduitBlockEntity conduitBe && conduitBe.getChannelCount() > 0) {
            return conduitBe.createDropStacks();
        }
        return super.getDrops(state, params);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = this.defaultBlockState();
        for (Direction dir : Direction.values()) {
            state = state.setValue(propertyFor(dir), computeSideMode(level, pos, dir, ConduitSideMode.NONE));
        }
        return state;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !oldState.is(state.getBlock())) {
            refreshConnections(level, pos);
            refreshAdjacentConduits(level, pos);
        }
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            Direction direction,
            BlockState neighborState,
            LevelAccessor level,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        if (level instanceof Level realLevel) {
            if (state.getValue(BUNDLED)) {
                return state;
            }
            ConduitSideMode current = state.getValue(propertyFor(direction));
            return state.setValue(propertyFor(direction), computeSideMode(realLevel, pos, direction, current));
        }
        return state;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide) {
            refreshConnections(level, pos);
        }
    }

    /**
     * Recomputes all 6 connection arms for every conduit channel inside {@code pos},
     * preserving existing {@link ConduitSideMode#EXTRACT} flags on valid endpoints.
     */
    public void refreshConnections(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ConduitBlockEntity be) {
            be.refreshAllChannels();
        }
    }

    public static void refreshAdjacentConduits(Level level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos np = pos.relative(dir);
            if (level.isLoaded(np) && level.getBlockEntity(np) instanceof ConduitBlockEntity nbe) {
                nbe.refreshAllChannels();
            }
        }
    }

    public ConduitSideMode computeSideMode(Level level, BlockPos pos, Direction side, ConduitSideMode existing) {
        return computeSideModeForType(level, pos, side, this.conduitType, existing);
    }

    public static ConduitSideMode computeSideModeForType(
            Level level,
            BlockPos pos,
            Direction side,
            ConduitType type,
            ConduitSideMode existing
    ) {
        BlockPos neighborPos = pos.relative(side);
        if (!level.isLoaded(neighborPos)) {
            return ConduitSideMode.NONE;
        }
        BlockState neighborState = level.getBlockState(neighborPos);
        if (neighborState.getBlock() instanceof BaseConduitBlock otherBlock) {
            if (level.getBlockEntity(neighborPos) instanceof ConduitBlockEntity otherBe) {
                return otherBe.hasChannel(type) ? ConduitSideMode.CONNECT : ConduitSideMode.NONE;
            }
            return otherBlock.conduitType == type ? ConduitSideMode.CONNECT : ConduitSideMode.NONE;
        }
        if (hasAdjacentHandler(level, neighborPos, side.getOpposite(), type)) {
            return existing == ConduitSideMode.EXTRACT ? ConduitSideMode.EXTRACT : ConduitSideMode.INSERT;
        }
        return ConduitSideMode.NONE;
    }

    public boolean hasAdjacentHandler(Level level, BlockPos neighborPos, Direction accessFace) {
        return hasAdjacentHandler(level, neighborPos, accessFace, this.conduitType);
    }

    public static boolean hasAdjacentHandler(Level level, BlockPos neighborPos, Direction accessFace, ConduitType type) {
        if (!level.isLoaded(neighborPos)) {
            return false;
        }
        if (level.getBlockState(neighborPos).getBlock() instanceof BaseConduitBlock) {
            return false;
        }
        return switch (type) {
            case ENERGY -> level.getCapability(Capabilities.EnergyStorage.BLOCK, neighborPos, accessFace) != null;
            case ITEM -> level.getCapability(Capabilities.ItemHandler.BLOCK, neighborPos, accessFace) != null;
            case FLUID -> level.getCapability(Capabilities.FluidHandler.BLOCK, neighborPos, accessFace) != null;
            case CHEMICAL -> MekanismChemicalBridge.hasHandler(level, neighborPos, accessFace);
        };
    }

    /**
     * Determines which conduit arm side the player clicked based on local hit coordinates inside the block.
     */
    public Direction getTargetedSide(BlockPos pos, Vec3 hitLocation, Direction clickedFace) {
        double lx = hitLocation.x - pos.getX();
        double ly = hitLocation.y - pos.getY();
        double lz = hitLocation.z - pos.getZ();

        if (lx < 5.2 / 16.0) return Direction.WEST;
        if (lx > 10.8 / 16.0) return Direction.EAST;
        if (ly < 5.2 / 16.0) return Direction.DOWN;
        if (ly > 10.8 / 16.0) return Direction.UP;
        if (lz < 5.2 / 16.0) return Direction.NORTH;
        if (lz > 10.8 / 16.0) return Direction.SOUTH;
        return clickedFace;
    }

    /**
     * Selects the conduit channel inside {@code be} whose lane is closest to {@code hitLocation}.
     */
    @Nullable
    public ConduitType getTargetedChannel(
            ConduitBlockEntity be,
            BlockPos pos,
            Vec3 hitLocation,
            Direction side,
            boolean requireEndpointOnSide
    ) {
        if (!be.isBundled()) {
            ConduitType t = be.getConduitType();
            if (requireEndpointOnSide && !be.getSideMode(t, side).isEndpoint()) {
                return null;
            }
            return t;
        }
        float hx = (float) ((hitLocation.x - pos.getX()) * 16.0);
        float hy = (float) ((hitLocation.y - pos.getY()) * 16.0);
        float hz = (float) ((hitLocation.z - pos.getZ()) * 16.0);

        ConduitType best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (ConduitType type : be.getChannels().keySet()) {
            if (requireEndpointOnSide && !be.getSideMode(type, side).isEndpoint()) {
                continue;
            }
            float[] ac = getBundleArmCenterPx(type, side.getAxis());
            double dSq = switch (side.getAxis()) {
                case X -> sq(hy - ac[1]) + sq(hz - ac[2]);
                case Y -> sq(hx - ac[0]) + sq(hz - ac[2]);
                case Z -> sq(hx - ac[0]) + sq(hy - ac[1]);
            };
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                best = type;
            }
        }
        return best;
    }

    private static double sq(double v) {
        return v * v;
    }

    /**
     * Toggles the primary conduit side between {@code EXTRACT} and {@code INSERT} (single-conduit convenience overload).
     */
    public boolean toggleExtractMode(Level level, BlockPos pos, BlockState state, Direction side, @Nullable Player player) {
        return toggleExtractMode(level, pos, state, side, null, player);
    }

    /**
     * Toggles the targeted conduit channel's side between {@code EXTRACT} and {@code INSERT}.
     */
    public boolean toggleExtractMode(
            Level level,
            BlockPos pos,
            BlockState state,
            Direction side,
            @Nullable ConduitType preferredType,
            @Nullable Player player
    ) {
        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity be)) {
            return false;
        }

        ConduitType chosenType = preferredType != null && be.hasChannel(preferredType)
                ? preferredType
                : be.getConduitType();
        Direction chosenSide = side;

        if (!hasAdjacentHandler(level, pos.relative(chosenSide), chosenSide.getOpposite(), chosenType)) {
            // Try another channel on the same clicked face first
            ConduitType sameFaceAlt = null;
            for (ConduitType t : be.getChannels().keySet()) {
                if (hasAdjacentHandler(level, pos.relative(chosenSide), chosenSide.getOpposite(), t)) {
                    sameFaceAlt = t;
                    break;
                }
            }
            if (sameFaceAlt != null) {
                chosenType = sameFaceAlt;
            } else {
                // Fall back to a unique adjacent endpoint across all channels/sides
                ConduitType fbType = null;
                Direction fbSide = null;
                int endpoints = 0;
                for (ConduitType t : be.getChannels().keySet()) {
                    for (Direction d : Direction.values()) {
                        if (be.getSideMode(t, d).isEndpoint()) {
                            fbType = t;
                            fbSide = d;
                            endpoints++;
                        }
                    }
                }
                if (endpoints == 1 && fbType != null && fbSide != null) {
                    chosenType = fbType;
                    chosenSide = fbSide;
                } else {
                    if (player != null) {
                        player.displayClientMessage(Component.translatable("message.simplyadditions.conduit.no_endpoint")
                                .withStyle(ChatFormatting.GRAY), true);
                    }
                    return false;
                }
            }
        }

        boolean newExtract = !be.isExtractSide(chosenType, chosenSide);
        be.setExtractSide(chosenType, chosenSide, newExtract);
        be.refreshAllChannels();

        if (player != null) {
            Component dirName = Component.translatable("gui.simplyadditions.dir." + chosenSide.getName());
            if (be.isBundled()) {
                Component typeName = Component.translatable("conduit_type.simplyadditions." + chosenType.getId());
                Component key = newExtract
                        ? Component.translatable("message.simplyadditions.conduit.bundle_mode_extract", typeName, dirName).withStyle(ChatFormatting.GOLD)
                        : Component.translatable("message.simplyadditions.conduit.bundle_mode_insert", typeName, dirName).withStyle(ChatFormatting.AQUA);
                player.displayClientMessage(key, true);
            } else {
                Component key = newExtract
                        ? Component.translatable("message.simplyadditions.conduit.mode_extract", dirName).withStyle(ChatFormatting.GOLD)
                        : Component.translatable("message.simplyadditions.conduit.mode_insert", dirName).withStyle(ChatFormatting.AQUA);
                player.displayClientMessage(key, true);
            }
        }
        return true;
    }

    /**
     * Pops a single conduit channel out of a multi-conduit bundle without breaking the remaining pipes.
     */
    public boolean popChannelFromBundle(Level level, BlockPos pos, Vec3 hitLocation, Direction clickedFace, Player player) {
        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity be) || !be.isBundled()) {
            return false;
        }
        Direction targetSide = getTargetedSide(pos, hitLocation, clickedFace);
        ConduitType toRemove = getTargetedChannel(be, pos, hitLocation, targetSide, false);
        if (toRemove == null) {
            return false;
        }
        AlloyTier removedTier = be.removeChannel(toRemove);
        if (removedTier == null) {
            return false;
        }

        BaseConduitBlock removedBlock = ModBlocks.getConduitBlock(toRemove, removedTier);
        ItemStack popped = new ItemStack(removedBlock);
        if (!player.hasInfiniteMaterials()) {
            if (!player.getInventory().add(popped)) {
                Block.popResource(level, pos, popped);
            }
        }

        // If the primary channel was popped (or we're back to 1 channel), swap the host block cleanly while preserving data
        if (toRemove == be.getConduitType() || !be.isBundled()) {
            Map<ConduitType, ConduitBlockEntity.ChannelData> remaining = new EnumMap<>(ConduitType.class);
            remaining.putAll(be.getChannels());
            Map.Entry<ConduitType, ConduitBlockEntity.ChannelData> newPrimary = remaining.entrySet().iterator().next();
            BaseConduitBlock hostBlock = ModBlocks.getConduitBlock(newPrimary.getKey(), newPrimary.getValue().tier);
            BlockState newState = hostBlock.defaultBlockState().setValue(BUNDLED, remaining.size() > 1);
            level.setBlock(pos, newState, Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof ConduitBlockEntity newBe) {
                for (Map.Entry<ConduitType, ConduitBlockEntity.ChannelData> e : remaining.entrySet()) {
                    newBe.copyChannelFrom(e.getKey(), e.getValue());
                }
                newBe.refreshAllChannels();
            }
        } else {
            be.refreshAllChannels();
        }
        refreshAdjacentConduits(level, pos);

        player.displayClientMessage(Component.translatable(
                "message.simplyadditions.conduit.bundle_removed",
                removedBlock.getName()
        ).withStyle(ChatFormatting.YELLOW), true);
        level.playSound(null, pos, SoundEvents.METAL_BREAK, SoundSource.BLOCKS, 0.65f, 1.2f);
        return true;
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {
        // 1. Ender IO-style multi-conduit bundling: plain Right-Click with another conduit item inserts it into the same block!
        if (!player.isShiftKeyDown()
                && stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof BaseConduitBlock incoming) {
            if (level.getBlockEntity(pos) instanceof ConduitBlockEntity be) {
                ConduitType inType = incoming.getConduitType();
                AlloyTier inTier = incoming.getTier();
                if (!be.hasChannel(inType)) {
                    if (!level.isClientSide) {
                        be.addChannel(inType, inTier);
                        be.refreshAllChannels();
                        refreshAdjacentConduits(level, pos);
                        if (!player.hasInfiniteMaterials()) {
                            stack.shrink(1);
                        }
                        level.playSound(null, pos, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.75f, 1.15f);
                        player.displayClientMessage(Component.translatable(
                                "message.simplyadditions.conduit.bundle_added",
                                incoming.getName(),
                                be.getChannelCount()
                        ).withStyle(ChatFormatting.GREEN), true);
                    }
                    return ItemInteractionResult.sidedSuccess(level.isClientSide);
                }
                if (inTier.getLevel() > be.getTier(inType).getLevel()) {
                    if (!level.isClientSide) {
                        AlloyTier oldTier = be.upgradeChannelTier(inType, inTier);
                        if (oldTier != null) {
                            if (!be.isBundled() && inType == be.getConduitType()) {
                                // Swap host block for standalone single-conduit visual update while preserving filters
                                ConduitBlockEntity.ChannelData snapshot = be.getChannel(inType);
                                BlockState upgradedState = incoming.defaultBlockState();
                                level.setBlock(pos, upgradedState, Block.UPDATE_ALL);
                                if (snapshot != null && level.getBlockEntity(pos) instanceof ConduitBlockEntity newBe) {
                                    newBe.copyChannelFrom(inType, snapshot);
                                    newBe.refreshAllChannels();
                                }
                            } else {
                                be.refreshAllChannels();
                            }
                            if (!player.hasInfiniteMaterials()) {
                                stack.shrink(1);
                                ItemStack oldItem = new ItemStack(ModBlocks.getConduitBlock(inType, oldTier));
                                if (!player.getInventory().add(oldItem)) {
                                    Block.popResource(level, pos, oldItem);
                                }
                            }
                            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.4f, 1.45f);
                            player.displayClientMessage(Component.translatable(
                                    "message.simplyadditions.conduit.bundle_upgraded",
                                    incoming.getName()
                            ).withStyle(ChatFormatting.AQUA), true);
                        }
                    }
                    return ItemInteractionResult.sidedSuccess(level.isClientSide);
                }
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // 2. Simply Wrench: Shift+RMB pops one conduit out of a bundle; plain RMB toggles EXTRACT/INSERT
        if (stack.getItem() instanceof SimplyWrenchItem) {
            if (!level.isClientSide) {
                if (player.isShiftKeyDown() && state.getValue(BUNDLED)) {
                    popChannelFromBundle(level, pos, hitResult.getLocation(), hitResult.getDirection(), player);
                } else {
                    Direction targetSide = getTargetedSide(pos, hitResult.getLocation(), hitResult.getDirection());
                    ConduitType targetType = level.getBlockEntity(pos) instanceof ConduitBlockEntity be
                            ? getTargetedChannel(be, pos, hitResult.getLocation(), targetSide, true)
                            : this.conduitType;
                    if (toggleExtractMode(level, pos, state, targetSide, targetType, player)) {
                        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6f, 1.25f);
                    }
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        // 3. Shift + Right-Click with empty hand toggles EXTRACT/INSERT
        if (player.isShiftKeyDown() && stack.isEmpty()) {
            if (!level.isClientSide) {
                Direction targetSide = getTargetedSide(pos, hitResult.getLocation(), hitResult.getDirection());
                ConduitType targetType = level.getBlockEntity(pos) instanceof ConduitBlockEntity be
                        ? getTargetedChannel(be, pos, hitResult.getLocation(), targetSide, true)
                        : this.conduitType;
                if (toggleExtractMode(level, pos, state, targetSide, targetType, player)) {
                    level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.55f, 1.2f);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                Direction targetSide = getTargetedSide(pos, hitResult.getLocation(), hitResult.getDirection());
                ConduitType targetType = level.getBlockEntity(pos) instanceof ConduitBlockEntity be
                        ? getTargetedChannel(be, pos, hitResult.getLocation(), targetSide, true)
                        : this.conduitType;
                if (toggleExtractMode(level, pos, state, targetSide, targetType, player)) {
                    level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.55f, 1.2f);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity be)) {
            return InteractionResult.PASS;
        }

        // Plain Right-Click: open 9-slot Filter GUI for the aimed EXTRACT channel (or any EXTRACT channel on block)
        Direction targetSide = getTargetedSide(pos, hitResult.getLocation(), hitResult.getDirection());
        ConduitType aimed = getTargetedChannel(be, pos, hitResult.getLocation(), targetSide, true);
        ConduitType openType = null;
        Direction openSide = null;

        if (aimed != null && be.getSideMode(aimed, targetSide) == ConduitSideMode.EXTRACT) {
            openType = aimed;
            openSide = targetSide;
        } else {
            for (ConduitType t : be.getChannels().keySet()) {
                if (be.getSideMode(t, targetSide) == ConduitSideMode.EXTRACT) {
                    openType = t;
                    openSide = targetSide;
                    break;
                }
            }
            if (openType == null) {
                outer:
                for (ConduitType t : be.getChannels().keySet()) {
                    for (Direction d : Direction.values()) {
                        if (be.getSideMode(t, d) == ConduitSideMode.EXTRACT) {
                            openType = t;
                            openSide = d;
                            break outer;
                        }
                    }
                }
            }
        }

        if (openType != null && openSide != null) {
            if (!level.isClientSide) {
                be.openFilterMenu(player, openType, openSide);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConduitBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.CONDUIT.get(), ConduitBlockEntity::serverTick);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.simplyadditions.alloy_tier", tier.getLevel())
                .withStyle(tier.getChatColor()));
        switch (conduitType) {
            case ENERGY -> tooltipComponents.add(Component.translatable("tooltip.simplyadditions.conduit.rate",
                    EnergyFormat.rateOrInfinite(tier.getEnergyConduitRate(), "FE/t")).withStyle(ChatFormatting.YELLOW));
            case ITEM -> tooltipComponents.add(Component.translatable("tooltip.simplyadditions.conduit.item_rate",
                    tier.getItemConduitBatch(), tier.getItemConduitInterval()).withStyle(ChatFormatting.GREEN));
            case FLUID -> tooltipComponents.add(Component.translatable("tooltip.simplyadditions.conduit.rate",
                    EnergyFormat.rateOrInfinite(tier.getFluidConduitRate(), "mB/t")).withStyle(ChatFormatting.AQUA));
            case CHEMICAL -> {
                tooltipComponents.add(Component.translatable("tooltip.simplyadditions.conduit.rate",
                        EnergyFormat.rateOrInfinite(tier.getChemicalConduitRate(), "mB/t")).withStyle(ChatFormatting.LIGHT_PURPLE));
                tooltipComponents.add(Component.translatable("tooltip.simplyadditions.conduit.mekanism")
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        tooltipComponents.add(Component.translatable("tooltip.simplyadditions.conduit.bundle_hint")
                .withStyle(ChatFormatting.DARK_AQUA));
        tooltipComponents.add(Component.translatable("tooltip.simplyadditions.conduit.hint")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
