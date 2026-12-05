package com.bioforge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 攀壁足的客户端实现：贴住垂直墙面按住 W 向上攀爬，松开 W 悬挂不滑落。
 *
 * <p>为什么必须放在客户端：本地玩家的位置由客户端决定并以位置包同步给服务端，
 * 服务端改 {@code deltaMovement} 不会产生可见的上爬（实测无效）。
 * 所以这里直接驱动本地玩家的垂直运动，并关闭重力（{@code setNoGravity(true)} 会让
 * {@code Entity.getGravity()} 返回 0），从而实现真正的「像梯子一样往上爬」与「松手挂住」。
 *
 * <p>服务端仍会复核性状与贴墙状态，并据此清零下落距离，避免攀爬途中摔伤。
 */
@EventBusSubscriber(modid = BioForgeMod.MODID, value = Dist.CLIENT)
public final class WallClimbClient {
    /** 心跳间隔（刻）：状态不变时也定期上报，防止服务端状态滞留。 */
    private static final int HEARTBEAT_TICKS = 10;

    private WallClimbClient() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            WallClimbState.setLastReportedMode(-1);
            return;
        }

        ClimbRules.Mode mode = ClimbRules.Mode.NONE;
        if (WallClimbState.clientEnabled() && canClimb(player)) {
            boolean forward = player.input != null && player.input.hasForwardImpulse();
            mode = WallClimb.resolveMode(player, minecraft.level, forward, player.onGround());
        }
        apply(player, mode);
        report(player, mode);
    }

    /** 骑乘、旁观、死亡状态下不参与攀爬。 */
    private static boolean canClimb(LocalPlayer player) {
        return !player.isSpectator() && !player.isDeadOrDying() && !player.isPassenger();
    }

    /** 把攀爬状态落到本地玩家：攀爬与悬挂都要关重力并锁定垂直速度。 */
    private static void apply(LocalPlayer player, ClimbRules.Mode mode) {
        if (!ClimbRules.suppressesGravity(mode)) {
            if (player.isNoGravity()) player.setNoGravity(false);
            return;
        }
        player.setNoGravity(true);
        if (ClimbRules.clearsFallDistance(mode)) player.fallDistance = 0.0F;
        double speed = ClimbRules.verticalSpeed(mode);
        var motion = player.getDeltaMovement();
        if (motion.y != speed) player.setDeltaMovement(motion.x, speed, motion.z);
    }

    /** 状态变化时立即上报，状态不变时按心跳周期上报。 */
    private static void report(LocalPlayer player, ClimbRules.Mode mode) {
        int id = ClimbRules.modeId(mode);
        int last = WallClimbState.lastReportedMode();
        if (id == last && player.tickCount % HEARTBEAT_TICKS != 0) return;
        // 断线瞬间连接可能已断开，这时不必再上报。
        if (Minecraft.getInstance().getConnection() == null) return;
        WallClimbState.setLastReportedMode(id);
        PacketDistributor.sendToServer(new ClimbIntentPayload(id));
    }
}
