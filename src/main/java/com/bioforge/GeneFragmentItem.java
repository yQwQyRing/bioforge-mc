package com.bioforge;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * 基因片段：所有片段共用一张贴图，性状由 {@code gene_trait} 组件决定。
 * 右键使用会短暂获得该性状对应的药水效果，例如青蛙的跳跃提升。
 */
public class GeneFragmentItem extends Item {
    public GeneFragmentItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String trait = stack.getOrDefault(ModDataComponents.GENE_TRAIT.get(), "");
        if (level.isClientSide() || trait.isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }

        ResourceLocation effectId = ResourceLocation.tryParse(GeneTraitRules.effectName(trait));
        if (effectId == null) return InteractionResultHolder.pass(stack);
        var registry = level.registryAccess().registryOrThrow(Registries.MOB_EFFECT);
        var holder = registry.getHolder(effectId);
        if (holder.isEmpty()) return InteractionResultHolder.pass(stack);

        player.addEffect(new MobEffectInstance(holder.get(), 1200, 0));
        stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        String trait = stack.getOrDefault(ModDataComponents.GENE_TRAIT.get(), "");
        String source = stack.getOrDefault(ModDataComponents.GENE_SOURCE.get(), "");
        if (!trait.isEmpty()) {
            tooltip.add(Component.literal("基因片段 · " + GeneTraitRules.label(trait))
                    .withStyle(ChatFormatting.BLUE));
            tooltip.add(Component.translatable("tooltip.bioforge.gene_fragment.use",
                    GeneTraitRules.label(trait)).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.bioforge.gene_fragment.legacy")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (!source.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.bioforge.gene_source", source)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
