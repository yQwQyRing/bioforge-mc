package com.bioforge;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * 灰模阶段所有流程物品共用的类型：把性状词条与表达强度显示在 tooltip 上。
 * 数据组件存在时优先读组件，否则回退到物品定义时的默认词条。
 */
public class TraitItem extends Item {
    private final String defaultTraits;

    public TraitItem(String defaultTraits) {
        super(new Item.Properties());
        this.defaultTraits = defaultTraits;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String traits = stack.getOrDefault(ModDataComponents.TRAITS.get(), defaultTraits);
        int expression = stack.getOrDefault(ModDataComponents.EXPRESSION.get(), 1);
        tooltip.add(Component.translatable("tooltip.bioforge.traits", traits));
        tooltip.add(Component.translatable("tooltip.bioforge.expression", expression));
        int contamination = stack.getOrDefault(ModDataComponents.CONTAMINATION.get(), 0);
        if (contamination > 0) {
            tooltip.add(Component.translatable("tooltip.bioforge.contamination", contamination));
        }
        String geneSlots = stack.getOrDefault(ModDataComponents.GENE_SLOTS.get(), "");
        if (!geneSlots.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.bioforge.gene_slots",
                    geneSlots.replace(",", " + ")));
        }
        String source = stack.getOrDefault(ModDataComponents.GENE_SOURCE.get(), "");
        if (!source.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.bioforge.gene_source", source));
        }
    }
}
