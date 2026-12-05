package com.bioforge;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端按某个槽位的技能键 → 服务端只释放该槽位里的主动技能。
 *
 * <p>payload 携带槽位索引（0~5），解决旧版单一 G 键只能释放「第一个就绪技能」、
 * 排在后面的技能永远轮不到的问题。服务端会再次校验槽位合法性与技能类型。
 */
public record ActivateSkillPayload(int slot) implements CustomPacketPayload {
    public static final Type<ActivateSkillPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "activate_skill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActivateSkillPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> buf.writeVarInt(payload.slot()),
                    buf -> new ActivateSkillPayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** 服务端主线程：释放指定槽位的主动技能。 */
    public static void handle(ActivateSkillPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!SkillSlotRules.validSlot(payload.slot())) return;
            if (context.player() instanceof ServerPlayer player) {
                ActiveSkillEffects.activate(player, payload.slot());
            }
        });
    }
}
