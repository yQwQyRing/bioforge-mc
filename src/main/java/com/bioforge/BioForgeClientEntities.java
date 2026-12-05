package com.bioforge;

import net.minecraft.client.renderer.entity.VexRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** 客户端：召唤实体沿用原版恼鬼渲染器，只换实体类型与阵营逻辑。 */
@EventBusSubscriber(modid = BioForgeMod.MODID, value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.MOD)
public final class BioForgeClientEntities {
    private BioForgeClientEntities() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BioForgeMod.SUMMONED_VEX.get(), VexRenderer::new);
    }
}
