package com.bioforge;

/**
 * 攀壁足的垂直运动规则（纯 Java，不依赖 Minecraft）。
 *
 * <p>服务端 tick 检测玩家贴墙后调用本类计算垂直速度；CI 自检直接验证数值边界，
 * 避免把「攀壁足」退化成跳跃提升药水。文档要求「可攀爬任意垂直墙面（速度较慢）」。
 */
public final class ClimbRules {
    /** 按住跳跃键时沿墙向上攀爬速度（格/刻），慢于普通跳跃。 */
    public static final double CLIMB_UP_SPEED = 0.14D;
    /** 松手时贴墙缓降速度，避免瞬间下坠；不为 0 以保留攀爬手感。 */
    public static final double CLIMB_HANG_SPEED = -0.02D;

    private ClimbRules() {
    }

    /**
     * 贴墙时使用的垂直速度。
     *
     * @param jumping  玩家是否有朝墙前进的攀爬意图（服务端读取前进输入 zza > 0）
     * @param currentY 玩家当前垂直速度
     * @return 有攀爬意图则向上爬；否则下坠时改为缓降；站地面时保持原速度
     */
    public static double verticalSpeed(boolean jumping, double currentY) {
        if (jumping) return CLIMB_UP_SPEED;
        if (currentY < 0D) return CLIMB_HANG_SPEED;
        return currentY;
    }

    /** 贴墙攀爬或缓降时必须清零下落距离，避免玩家松手后摔伤。 */
    public static boolean resetFallDistance(boolean jumping, double currentY) {
        return jumping || currentY < 0D;
    }
}
