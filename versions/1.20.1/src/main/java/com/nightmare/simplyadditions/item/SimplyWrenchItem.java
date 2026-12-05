package com.nightmare.simplyadditions.item;

import com.nightmare.simplyadditions.block.BaseConduitBlock;
import com.nightmare.simplyadditions.block.EnergyCellBlock;
import com.nightmare.simplyadditions.blockentity.EnergyCellBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Utility wrench for Simply Additions:
 * <ul>
 *     <li>Right-click (or Shift + Right-click) a conduit arm to toggle {@code EXTRACT} / {@code INSERT} mode.</li>
 *     <li>Shift + Right-click an Energy Storage Cell to safely dismantle it with stored FE preserved in {@code DataComponents}.</li>
 * </ul>
 */
public class SimplyWrenchItem extends Item {
    public SimplyWrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();

        if (state.getBlock() instanceof BaseConduitBlock conduitBlock) {
            if (!level.isClientSide && player != null) {
                if (player.isShiftKeyDown() && state.getValue(BaseConduitBlock.BUNDLED)) {
                    conduitBlock.popChannelFromBundle(level, pos, context.getClickLocation(), context.getClickedFace(), player);
                } else {
                    Direction targetSide = conduitBlock.getTargetedSide(pos, context.getClickLocation(), context.getClickedFace());
                    var targetType = level.getBlockEntity(pos) instanceof com.nightmare.simplyadditions.blockentity.ConduitBlockEntity be
                            ? conduitBlock.getTargetedChannel(be, pos, context.getClickLocation(), targetSide, true)
                            : conduitBlock.getConduitType();
                    if (conduitBlock.toggleExtractMode(level, pos, state, targetSide, targetType, player)) {
                        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6f, 1.25f);
                    }
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (player != null && player.isShiftKeyDown() && state.getBlock() instanceof EnergyCellBlock cellBlock) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof EnergyCellBlockEntity cellBe) {
                ItemStack drop = cellBe.createItemStackWithComponents();
                level.removeBlock(pos, false);
                if (!player.getInventory().add(drop)) {
                    Block.popResource(level, pos, drop);
                }
                level.playSound(null, pos, SoundEvents.METAL_BREAK, SoundSource.BLOCKS, 0.8f, 1.1f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.simplyadditions.wrench.conduit")
                .withStyle(ChatFormatting.YELLOW));
        tooltipComponents.add(Component.translatable("tooltip.simplyadditions.wrench.cell")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltipComponents, tooltipFlag);
    }
}
