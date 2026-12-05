package com.bioforge;

/**
 * 攀壁足的攀爬状态与垂直运动规则（纯 Java，不依赖 Minecraft）。
 *
 * <p>攀壁足由客户端权威执行：本地玩家的位置由客户端决定并以位置包同步给服务端，
 * 服务端改 {@code deltaMovement} 不会产生可见上爬，所以运动必须落在客户端。
 * 本类只负责「当前处于哪种攀爬状态」与「该状态对应的垂直速度」，双端共用同一套判定，
 * CI 自检直接覆盖这些边界，避免机制退化成跳跃提升药水，也避免退化成松手就滑落。
 */
public final class ClimbRules {
    /** 向上攀爬速度（格/刻），慢于普通跳跃，像梯子一样缓慢上升。 */
    public static final double CLIMB_UP_SPEED = 0.14D;
    /** 悬挂速度：归零。松开前进键后贴墙停住，不下滑落。 */
    public static final double CLIMB_HANG_SPEED = 0.0D;

    /** 攀爬状态。 */
    public enum Mode {
        /** 不在墙上（或没有攀壁足）：完全交还原版重力与移动。 */
        NONE,
        /** 贴墙但没有按住前进键：悬挂，垂直速度归零。 */
        HANG,
        /** 贴墙且按住朝墙的前进键：像梯子一样向上攀爬。 */
        CLIMB
    }

    private ClimbRules() {
    }

    /**
     * 判定当前攀爬状态。
     *
     * @param hasWallClimb 玩家是否携带攀壁足性状
     * @param againstWall   玩家是否正贴着面朝的垂直墙面
     * @param forwardInput  玩家是否按住朝墙的前进键（W）
     * @param onGround      玩家是否还站在地面上
     * @return 攀爬状态
     */
    public static Mode resolve(boolean hasWallClimb, boolean againstWall,
                                boolean forwardInput, boolean onGround) {
        if (!hasWallClimb || !againstWall) return Mode.NONE;
        // 按住前进键时即使站在地面也要能起攀：从地面直接往上爬是主要用法。
        if (forwardInput) return Mode.CLIMB;
        // 松手后只有离地才悬挂；站在地面贴墙时按原版处理，
        // 否则关重力会让玩家在地面被挖掉后悬空。
        if (onGround) return Mode.NONE;
        return Mode.HANG;
    }

    /**
     * 该状态下的垂直速度。
     *
     * <p>{@link Mode#NONE} 表示不干预垂直速度（交还原版重力），返回值本身没有意义。
     */
    public static double verticalSpeed(Mode mode) {
        return switch (mode) {
            case CLIMB -> CLIMB_UP_SPEED;
            case HANG -> CLIMB_HANG_SPEED;
            case NONE -> 0.0D;
        };
    }

    /** 是否需要关闭重力：攀爬与悬挂都必须关，否则会被原版重力直接拉下墙。 */
    public static boolean suppressesGravity(Mode mode) {
        return mode != Mode.NONE;
    }

    /** 是否需要清零下落距离：避免松手后摔伤，也避免攀爬途中累积坠落高度。 */
    public static boolean clearsFallDistance(Mode mode) {
        return mode != Mode.NONE;
    }

    /** 模式在网络载荷中的编号。 */
    public static int modeId(Mode mode) {
        return switch (mode) {
            case NONE -> 0;
            case HANG -> 1;
            case CLIMB -> 2;
        };
    }

    /** 网络编号还原为模式；非法编号按 {@link Mode#NONE} 处理。 */
    public static Mode modeById(int id) {
        return switch (id) {
            case 1 -> Mode.HANG;
            case 2 -> Mode.CLIMB;
            default -> Mode.NONE;
        };
    }
}
