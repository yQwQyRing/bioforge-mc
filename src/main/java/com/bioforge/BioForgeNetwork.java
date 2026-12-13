package com.bioforge;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** 注册模组网络载荷（mod 事件总线，双端加载）。 */
@EventBusSubscriber(modid = BioForgeMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class BioForgeNetwork {
    private BioForgeNetwork() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(OpenBioPanelPayload.TYPE,
                OpenBioPanelPayload.STREAM_CODEC,
                OpenBioPanelPayload::handle);
        registrar.playToServer(ActivateSkillPayload.TYPE,
                ActivateSkillPayload.STREAM_CODEC,
                ActivateSkillPayload::handle);
        // 攀壁足：服务端下发「是否拥有攀壁足」，客户端回传「当前攀爬状态」。
        registrar.playToClient(WallClimbAbilityPayload.TYPE,
                WallClimbAbilityPayload.STREAM_CODEC,
                WallClimbAbilityPayload::handle);
        registrar.playToServer(ClimbIntentPayload.TYPE,
                ClimbIntentPayload.STREAM_CODEC,
                ClimbIntentPayload::handle);
        // 阶段3 发酵控制器 GUI 的启动/停止按钮。
        registrar.playToServer(BioreactorControlPayload.TYPE,
                BioreactorControlPayload.STREAM_CODEC,
                BioreactorControlPayload::handle);
    }
}
