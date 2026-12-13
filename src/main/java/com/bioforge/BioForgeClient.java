package com.bioforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** 仅客户端加载：把菜单绑定到屏幕。 */
@EventBusSubscriber(modid = BioForgeMod.MODID, value = Dist.CLIENT)
public final class BioForgeClient {
    private BioForgeClient() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(BioForgeMod.PROCESSOR_MENU.get(), ProcessorScreen::new);
        event.register(BioForgeMod.GENE_EDITOR_MENU.get(), GeneEditorScreen::new);
        event.register(BioForgeMod.GENE_EXTRACTOR_MENU.get(), GeneExtractorScreen::new);
        event.register(BioForgeMod.PLAYER_BIO_MENU.get(), PlayerBioScreen::new);
        event.register(BioForgeMod.BIOREACTOR_MENU.get(), BioreactorScreen::new);
    }
}
