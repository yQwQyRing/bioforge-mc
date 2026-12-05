package com.bioforge;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端 → 服务端：上报当前攀爬状态。
 *
 * <p>客户端负责真正的贴墙上爬（本地玩家位置由客户端权威决定），但服务端需要知道玩家
 * 是否正挂在墙上，才能清零下落距离（否则松手或爬到一半落地会摔伤）。
 * 服务端不信任客户端上报：会重新核对玩家是否真的携带攀壁足、是否真的贴着墙。
 */
public record ClimbIntentPayload(int mode) implements CustomPacketPayload {
    public static final Type<ClimbIntentPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "climb_intent"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClimbIntentPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> buf.writeVarInt(payload.mode()),
                    buf -> new ClimbIntentPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** 服务端主线程：校验并应用客户端上报的攀爬状态。 */
    public static void handle(ClimbIntentPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            GeneEffects.applyClimbIntent(player, ClimbRules.modeById(payload.mode()));
        });
    }
}
