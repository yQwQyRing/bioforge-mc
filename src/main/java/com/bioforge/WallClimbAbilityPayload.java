package com.bioforge;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 服务端 → 客户端：同步玩家当前是否携带攀壁足。
 *
 * <p>攀壁足的运动在客户端权威执行（本地玩家位置由客户端决定），所以客户端必须先知道
 * 有没有这个性状，否则无法决定是否允许贴墙上爬。
 */
public record WallClimbAbilityPayload(boolean enabled) implements CustomPacketPayload {
    public static final Type<WallClimbAbilityPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "wall_climb_ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WallClimbAbilityPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> buf.writeBoolean(payload.enabled()),
                    buf -> new WallClimbAbilityPayload(buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** 客户端主线程：记录攀壁足权限。 */
    public static void handle(WallClimbAbilityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> WallClimbState.setClientEnabled(payload.enabled()));
    }
}
