package com.nightmare.simplyadditions.item;

import com.nightmare.simplyadditions.util.AlloyTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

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
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.simplyadditions.alloy_tier", tier.getLevel())
                .withStyle(tier.getChatColor()));
        tooltipComponents.add(Component.translatable("tooltip.simplyadditions.alloy." + tier.getId())
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltipComponents, tooltipFlag);
    }
}
