package com.bioforge;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * GUI 的「开启发酵 / 停止」按钮 → 服务端切换控制器运行状态。
 * 携带控制器坐标，服务端复核玩家距离、方块类型与启动条件，防止伪造启动。
 */
public record BioreactorControlPayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<BioreactorControlPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "bioreactor_control"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BioreactorControlPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> buf.writeBlockPos(payload.pos()),
                    buf -> new BioreactorControlPayload(buf.readBlockPos()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BioreactorControlPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            BlockPos pos = payload.pos();
            if (player.level().getBlockEntity(pos) instanceof BioreactorControllerBlockEntity controller
                    && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0D) {
                controller.toggleRunning(player);
            }
        });
    }
}
