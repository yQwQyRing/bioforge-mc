package com.bioforge;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * 基因片段：所有片段共用一张贴图，性状由 {@code gene_trait} 数据组件决定。
 *
 * <p>片段本身不再右键使用；只有插入玩家面板的基因槽后才由 {@link GeneEffects}
 * 与 {@link ActiveSkillEffects} 永久表达。tooltip 直接显示技能名称与技能效果。
 */
public class GeneFragmentItem extends Item {
    public GeneFragmentItem() {
        super(new Item.Properties());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        String trait = stack.getOrDefault(ModDataComponents.GENE_TRAIT.get(), "");
        String source = stack.getOrDefault(ModDataComponents.GENE_SOURCE.get(), "");
        if (!trait.isEmpty()) {
            GeneEffectRules.Spec spec = GeneEffectRules.spec(trait);
            tooltip.add(Component.translatable("tooltip.bioforge.gene_fragment.name",
                    GeneEffectRules.label(trait)).withStyle(ChatFormatting.BLUE));
            tooltip.add(Component.translatable("tooltip.bioforge.gene_fragment.effect",
                    GeneEffectRules.description(trait)).withStyle(ChatFormatting.GRAY));
            if (spec != null) {
                tooltip.add(Component.translatable("tooltip.bioforge.gene_fragment.mode",
                        GeneEffectRules.modeLabel(trait)).withStyle(ChatFormatting.DARK_AQUA));
                if (spec.cooldown() > 0) {
                    tooltip.add(Component.translatable("tooltip.bioforge.gene_fragment.cooldown",
                            spec.cooldown()).withStyle(ChatFormatting.DARK_AQUA));
                }
                if (spec.slots() > 1) {
                    tooltip.add(Component.translatable("tooltip.bioforge.gene_fragment.boss_slot",
                            spec.slots()).withStyle(ChatFormatting.RED));
                }
            }
            tooltip.add(Component.translatable("tooltip.bioforge.gene_fragment.slot_only")
                    .withStyle(ChatFormatting.DARK_GRAY));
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
