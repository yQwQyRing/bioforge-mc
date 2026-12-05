package com.bioforge;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** 生物击杀掉落：所有生物都会留下带来源标签的组织样本。 */
@EventBusSubscriber(modid = BioForgeMod.MODID)
public final class BioForgeEvents {
    private BioForgeEvents() {
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        var entity = event.getEntity();
        String source = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        ItemStack sample = new ItemStack(BioForgeMod.TISSUE_SAMPLE.get());
        sample.set(ModDataComponents.GENE_SOURCE.get(), source);
        event.getDrops().add(new ItemEntity(entity.level(),
                entity.getX(), entity.getY(), entity.getZ(), sample));
    }
}
