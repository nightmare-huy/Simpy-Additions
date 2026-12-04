package com.nightmare.simplyadditions.item;

import com.nightmare.simplyadditions.block.EnergyCellBlock;
import com.nightmare.simplyadditions.registry.ModDataComponents;
import com.nightmare.simplyadditions.util.AlloyTier;
import com.nightmare.simplyadditions.util.EnergyFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Custom {@link BlockItem} for Energy Storage Cells that displays stored 64-bit FE
 * persisted via {@link ModDataComponents#STORED_ENERGY} in both tooltip and durability bar.
 */
public class EnergyCellBlockItem extends BlockItem {
    private final AlloyTier tier;

    public EnergyCellBlockItem(EnergyCellBlock block, Properties properties) {
        super(block, properties);
        this.tier = block.getTier();
    }

    public long getStoredEnergy(ItemStack stack) {
        Long stored = stack.get(ModDataComponents.STORED_ENERGY.get());
        if (stored == null) {
            return 0L;
        }
        return Math.max(0L, Math.min(tier.getCellCapacity(), stored));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getStoredEnergy(stack) > 0L;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        long capacity = tier.getCellCapacity();
        if (capacity <= 0L) {
            return 0;
        }
        double ratio = (double) getStoredEnergy(stack) / capacity;
        return Math.max(1, Math.min(13, (int) Math.round(ratio * 13.0)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return switch (tier) {
            case FERRO_FLUX -> 0xE67E22;
            case VOID_GOLD -> 0xEAB308;
            case SIMPLYRIUM -> 0x2DD4BF;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        long stored = getStoredEnergy(stack);
        long capacity = tier.getCellCapacity();
        int percent = capacity > 0L ? (int) Math.round((stored * 100.0) / capacity) : 0;

        tooltipComponents.add(Component.translatable("tooltip.simplyadditions.alloy_tier", tier.getLevel())
                .withStyle(tier.getChatColor()));
        tooltipComponents.add(Component.translatable(
                "tooltip.simplyadditions.cell.stored",
                EnergyFormat.exact(stored),
                EnergyFormat.exact(capacity),
                percent
        ).withStyle(ChatFormatting.AQUA));
        tooltipComponents.add(Component.translatable(
                "tooltip.simplyadditions.cell.transfer",
                EnergyFormat.exact(tier.getCellTransferRate())
        ).withStyle(ChatFormatting.YELLOW));
        tooltipComponents.add(Component.translatable("tooltip.simplyadditions.cell.retains")
                .withStyle(ChatFormatting.GRAY));
    }
}
