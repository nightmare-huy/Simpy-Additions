package com.nightmare.simplyadditions.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nightmare.simplyadditions.blockentity.ConduitBlockEntity;
import com.nightmare.simplyadditions.compat.MekanismChemicalBridge;
import com.nightmare.simplyadditions.item.SimplyWrenchItem;
import com.nightmare.simplyadditions.registry.ModBlockEntities;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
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
 * Supercharged Conduit pipe block (slim 6x6x6 core + dynamic arms per side).
 * <ul>
 *     <li>{@code Shift + Right-Click} (or Right-Click with {@link SimplyWrenchItem}): toggles side between
 *         {@link ConduitSideMode#INSERT} and {@link ConduitSideMode#EXTRACT}.</li>
 *     <li>{@code Right-Click} on an {@code EXTRACT} side: opens the 9-slot Blacklist/Whitelist Filter GUI.</li>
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

    public static final Map<Direction, EnumProperty<ConduitSideMode>> SIDE_PROPERTIES = new EnumMap<>(Direction.class);
    private static final VoxelShape CORE_SHAPE = Block.box(5.0, 5.0, 5.0, 11.0, 11.0, 11.0);
    private static final Map<Direction, VoxelShape> ARM_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> COLLAR_SHAPES = new EnumMap<>(Direction.class);
    private static final VoxelShape[] SHAPE_CACHE = new VoxelShape[64 * 64]; // low 6 bits = arm, high 6 bits = collar

    static {
        SIDE_PROPERTIES.put(Direction.NORTH, NORTH);
        SIDE_PROPERTIES.put(Direction.SOUTH, SOUTH);
        SIDE_PROPERTIES.put(Direction.EAST, EAST);
        SIDE_PROPERTIES.put(Direction.WEST, WEST);
        SIDE_PROPERTIES.put(Direction.UP, UP);
        SIDE_PROPERTIES.put(Direction.DOWN, DOWN);

        ARM_SHAPES.put(Direction.NORTH, Block.box(5.5, 5.5, 0.0, 10.5, 10.5, 5.5));
        ARM_SHAPES.put(Direction.SOUTH, Block.box(5.5, 5.5, 10.5, 10.5, 10.5, 16.0));
        ARM_SHAPES.put(Direction.WEST, Block.box(0.0, 5.5, 5.5, 5.5, 10.5, 10.5));
        ARM_SHAPES.put(Direction.EAST, Block.box(10.5, 5.5, 5.5, 16.0, 10.5, 10.5));
        ARM_SHAPES.put(Direction.DOWN, Block.box(5.5, 0.0, 5.5, 10.5, 5.5, 10.5));
        ARM_SHAPES.put(Direction.UP, Block.box(5.5, 10.5, 5.5, 10.5, 16.0, 10.5));

        COLLAR_SHAPES.put(Direction.NORTH, Block.box(4.0, 4.0, 0.0, 12.0, 12.0, 2.5));
        COLLAR_SHAPES.put(Direction.SOUTH, Block.box(4.0, 4.0, 13.5, 12.0, 12.0, 16.0));
        COLLAR_SHAPES.put(Direction.WEST, Block.box(0.0, 4.0, 4.0, 2.5, 12.0, 12.0));
        COLLAR_SHAPES.put(Direction.EAST, Block.box(13.5, 4.0, 4.0, 16.0, 12.0, 12.0));
        COLLAR_SHAPES.put(Direction.DOWN, Block.box(4.0, 0.0, 4.0, 12.0, 2.5, 12.0));
        COLLAR_SHAPES.put(Direction.UP, Block.box(4.0, 13.5, 4.0, 12.0, 16.0, 12.0));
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
                .setValue(DOWN, ConduitSideMode.NONE));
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

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, UP, DOWN);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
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
     * Recomputes all 6 connection arms against adjacent conduits and capability handlers,
     * preserving existing {@link ConduitSideMode#EXTRACT} flags on valid endpoints.
     */
    public void refreshConnections(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BaseConduitBlock)) {
            return;
        }
        ConduitBlockEntity be = level.getBlockEntity(pos) instanceof ConduitBlockEntity c ? c : null;
        BlockState updated = state;
        for (Direction dir : Direction.values()) {
            ConduitSideMode prev = (be != null && be.isExtractSide(dir))
                    ? ConduitSideMode.EXTRACT
                    : state.getValue(propertyFor(dir));
            ConduitSideMode next = computeSideMode(level, pos, dir, prev);
            if (be != null && next != ConduitSideMode.EXTRACT && be.isExtractSide(dir)) {
                // Keep extract flag only while attached to an endpoint handler
                if (!hasAdjacentHandler(level, pos.relative(dir), dir.getOpposite())) {
                    be.setExtractSide(dir, false);
                }
            }
            updated = updated.setValue(propertyFor(dir), next);
        }
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_ALL);
            level.invalidateCapabilities(pos);
        }
    }

    public ConduitSideMode computeSideMode(Level level, BlockPos pos, Direction side, ConduitSideMode existing) {
        BlockPos neighborPos = pos.relative(side);
        if (!level.isLoaded(neighborPos)) {
            return ConduitSideMode.NONE;
        }
        BlockState neighborState = level.getBlockState(neighborPos);
        if (neighborState.getBlock() instanceof BaseConduitBlock other && other.conduitType == this.conduitType) {
            return ConduitSideMode.CONNECT;
        }
        if (hasAdjacentHandler(level, neighborPos, side.getOpposite())) {
            return existing == ConduitSideMode.EXTRACT ? ConduitSideMode.EXTRACT : ConduitSideMode.INSERT;
        }
        return ConduitSideMode.NONE;
    }

    public boolean hasAdjacentHandler(Level level, BlockPos neighborPos, Direction accessFace) {
        if (!level.isLoaded(neighborPos)) {
            return false;
        }
        // Never treat another conduit as a capability endpoint
        if (level.getBlockState(neighborPos).getBlock() instanceof BaseConduitBlock) {
            return false;
        }
        return switch (conduitType) {
            case ENERGY -> level.getCapability(Capabilities.EnergyStorage.BLOCK, neighborPos, accessFace) != null;
            case ITEM -> level.getCapability(Capabilities.ItemHandler.BLOCK, neighborPos, accessFace) != null;
            case FLUID -> level.getCapability(Capabilities.FluidHandler.BLOCK, neighborPos, accessFace) != null;
            case CHEMICAL -> MekanismChemicalBridge.hasHandler(level, neighborPos, accessFace);
        };
    }

    /**
     * Determines which conduit arm the player clicked based on local hit coordinates inside the block.
     */
    public Direction getTargetedSide(BlockPos pos, Vec3 hitLocation, Direction clickedFace) {
        double lx = hitLocation.x - pos.getX();
        double ly = hitLocation.y - pos.getY();
        double lz = hitLocation.z - pos.getZ();

        if (lx < 5.0 / 16.0) return Direction.WEST;
        if (lx > 11.0 / 16.0) return Direction.EAST;
        if (ly < 5.0 / 16.0) return Direction.DOWN;
        if (ly > 11.0 / 16.0) return Direction.UP;
        if (lz < 5.0 / 16.0) return Direction.NORTH;
        if (lz > 11.0 / 16.0) return Direction.SOUTH;
        return clickedFace;
    }

    /**
     * Toggles a conduit side between {@code EXTRACT} and {@code INSERT}.
     *
     * @return {@code true} if the side was toggled
     */
    public boolean toggleExtractMode(Level level, BlockPos pos, BlockState state, Direction side, @Nullable Player player) {
        BlockPos neighborPos = pos.relative(side);
        if (!hasAdjacentHandler(level, neighborPos, side.getOpposite())) {
            // If clicked core side has no handler, fall back to a unique adjacent endpoint side for convenience
            Direction fallback = null;
            int endpoints = 0;
            for (Direction d : Direction.values()) {
                if (state.getValue(propertyFor(d)).isEndpoint()) {
                    fallback = d;
                    endpoints++;
                }
            }
            if (endpoints == 1 && fallback != null) {
                side = fallback;
            } else {
                if (player != null) {
                    player.displayClientMessage(Component.translatable("message.simplyadditions.conduit.no_endpoint")
                            .withStyle(ChatFormatting.GRAY), true);
                }
                return false;
            }
        }

        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity be)) {
            return false;
        }

        boolean newExtract = !be.isExtractSide(side);
        be.setExtractSide(side, newExtract);
        ConduitSideMode newMode = newExtract ? ConduitSideMode.EXTRACT : ConduitSideMode.INSERT;
        level.setBlock(pos, state.setValue(propertyFor(side), newMode), Block.UPDATE_ALL);
        level.invalidateCapabilities(pos);

        if (player != null) {
            Component dirName = Component.translatable("gui.simplyadditions.dir." + side.getName());
            Component key = newExtract
                    ? Component.translatable("message.simplyadditions.conduit.mode_extract", dirName).withStyle(ChatFormatting.GOLD)
                    : Component.translatable("message.simplyadditions.conduit.mode_insert", dirName).withStyle(ChatFormatting.AQUA);
            player.displayClientMessage(key, true);
        }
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
        // Handle Simply Wrench directly so clicking an EXTRACT arm toggles mode instead of opening filter GUI
        if (stack.getItem() instanceof SimplyWrenchItem) {
            if (!level.isClientSide) {
                Direction targetSide = getTargetedSide(pos, hitResult.getLocation(), hitResult.getDirection());
                if (toggleExtractMode(level, pos, state, targetSide, player)) {
                    level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6f, 1.25f);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        // Shift + Right-Click with empty hand toggles EXTRACT/INSERT
        if (player.isShiftKeyDown() && stack.isEmpty()) {
            if (!level.isClientSide) {
                Direction targetSide = getTargetedSide(pos, hitResult.getLocation(), hitResult.getDirection());
                if (toggleExtractMode(level, pos, state, targetSide, player)) {
                    level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.55f, 1.2f);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        // Placing another conduit against a conduit core/arm should still work normally
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                Direction targetSide = getTargetedSide(pos, hitResult.getLocation(), hitResult.getDirection());
                if (toggleExtractMode(level, pos, state, targetSide, player)) {
                    level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.55f, 1.2f);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // Plain Right-Click: open 9-slot Filter GUI if clicking an EXTRACT arm (or if any side is EXTRACT)
        Direction targetSide = getTargetedSide(pos, hitResult.getLocation(), hitResult.getDirection());
        Direction openSide = state.getValue(propertyFor(targetSide)) == ConduitSideMode.EXTRACT ? targetSide : null;
        if (openSide == null) {
            for (Direction d : Direction.values()) {
                if (state.getValue(propertyFor(d)) == ConduitSideMode.EXTRACT) {
                    openSide = d;
                    break;
                }
            }
        }
        if (openSide != null) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof ConduitBlockEntity be) {
                be.openFilterMenu(player, openSide);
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
        tooltipComponents.add(Component.translatable("tooltip.simplyadditions.conduit.hint")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
