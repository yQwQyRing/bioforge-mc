package com.bioforge;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 客户端按技能键 → 服务端释放主动基因技能的空载荷。 */
public record ActivateSkillPayload() implements CustomPacketPayload {
    public static final Type<ActivateSkillPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "activate_skill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActivateSkillPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> { }, buf -> new ActivateSkillPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** 服务端主线程：释放玩家已装基因中的主动技能。 */
    public static void handle(ActivateSkillPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ActiveSkillEffects.activate(player);
            }
        });
    }
}
