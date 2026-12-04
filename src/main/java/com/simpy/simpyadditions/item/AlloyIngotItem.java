package com.simpy.simpyadditions.item;

import com.simpy.simpyadditions.util.AlloyTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Custom metallurgy alloy ingot produced inside the Enrichment Chamber.
 */
public class AlloyIngotItem extends Item {
    private final AlloyTier tier;

    public AlloyIngotItem(Properties properties, AlloyTier tier) {
        super(properties);
        this.tier = tier;
    }

    public AlloyTier getTier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.simpyadditions.alloy_tier", tier.getLevel())
                .withStyle(tier.getChatColor()));
        tooltipComponents.add(Component.translatable("tooltip.simpyadditions.alloy." + tier.getId())
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
