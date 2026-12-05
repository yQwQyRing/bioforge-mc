package com.bioforge;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 客户端按键 → 服务端打开玩家生物面板的空载荷。 */
public record OpenBioPanelPayload() implements CustomPacketPayload {
    public static final Type<OpenBioPanelPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "open_bio_panel"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenBioPanelPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> { }, buf -> new OpenBioPanelPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** 服务端处理：主线程上为发送者打开自定义菜单。 */
    public static void handle(OpenBioPanelPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                PlayerBioData data = player.getData(ModAttachments.PLAYER_BIO.get());
                player.openMenu(new SimpleMenuProvider(
                        (containerId, inventory, p) -> new PlayerBioMenu(containerId, inventory, data),
                        Component.translatable("gui.bioforge.player_bio.title")));
            }
        });
    }
}
