package com.bioforge;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** 玩家生物面板按键绑定（默认 B，可在 选项→按键绑定 中修改）。 */
public final class BioForgeKeys {
    private BioForgeKeys() {
    }

    public static final KeyMapping OPEN_BIO_PANEL = new KeyMapping(
            "key.bioforge.open_bio_panel", InputConstants.KEY_B, "key.categories.bioforge");

    /** mod 总线：注册按键，使其出现在原版按键设置界面。 */
    @EventBusSubscriber(modid = BioForgeMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = net.neoforged.api.distmarker.Dist.CLIENT)
    public static final class ModRegistry {
        private ModRegistry() {
        }

        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(OPEN_BIO_PANEL);
        }
    }

    /** 游戏总线：客户端每帧检测按下，发送打开面板请求。 */
    @EventBusSubscriber(modid = BioForgeMod.MODID, value = net.neoforged.api.distmarker.Dist.CLIENT)
    public static final class Handler {
        private Handler() {
        }

        @SubscribeEvent
        public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
            if (OPEN_BIO_PANEL.consumeClick()) {
                PacketDistributor.sendToServer(new OpenBioPanelPayload());
            }
        }
    }
}
