package com.bioforge;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 按键绑定：B 打开玩家生物面板；数字键 1~6 分别释放对应基因槽的主动技能。
 *
 * <p>全部按键都在 选项→按键绑定→BioForge 中可改绑。每个槽位一个独立按键，
 * 玩家可以同时装备多个主动技能并按需单独触发。
 */
public final class BioForgeKeys {
    private BioForgeKeys() {
    }

    public static final KeyMapping OPEN_BIO_PANEL = new KeyMapping(
            "key.bioforge.open_bio_panel", InputConstants.KEY_B, "key.categories.bioforge");

    /** 6 个槽位技能键，默认数字键 1~6，一一对应基因槽 1~6。 */
    public static final KeyMapping[] SLOT_KEYS = new KeyMapping[SkillSlotRules.SLOT_COUNT];

    static {
        for (int i = 0; i < SkillSlotRules.SLOT_COUNT; i++) {
            SLOT_KEYS[i] = new KeyMapping(
                    SkillSlotRules.keyName(i), SkillSlotRules.defaultKey(i), "key.categories.bioforge");
        }
    }

    /** mod 总线：注册按键，使其出现在原版按键设置界面。 */
    @EventBusSubscriber(modid = BioForgeMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = net.neoforged.api.distmarker.Dist.CLIENT)
    public static final class ModRegistry {
        private ModRegistry() {
        }

        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(OPEN_BIO_PANEL);
            for (KeyMapping key : SLOT_KEYS) event.register(key);
        }
    }

    /** 游戏总线：客户端每帧检测按下，发送对应请求到服务端。 */
    @EventBusSubscriber(modid = BioForgeMod.MODID, value = net.neoforged.api.distmarker.Dist.CLIENT)
    public static final class Handler {
        private Handler() {
        }

        @SubscribeEvent
        public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
            if (OPEN_BIO_PANEL.consumeClick()) {
                PacketDistributor.sendToServer(new OpenBioPanelPayload());
            }
            for (int i = 0; i < SLOT_KEYS.length; i++) {
                if (SLOT_KEYS[i].consumeClick()) {
                    PacketDistributor.sendToServer(new ActivateSkillPayload(i));
                }
            }
        }
    }
}
