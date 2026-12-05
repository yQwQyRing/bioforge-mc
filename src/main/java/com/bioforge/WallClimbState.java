package com.bioforge;

/**
 * 攀壁足双端状态缓存。
 *
 * <p>攀壁足的运动在客户端执行，因此客户端必须知道「自己有没有攀壁足」；
 * 服务端则必须知道「客户端当前是不是正贴在墙上」，否则无法清零下落距离。
 * 两端通过 {@link WallClimbAbilityPayload} 与 {@link ClimbIntentPayload} 同步，
 * 这里只做两端的共享存放，避免公共类直接引用客户端专属类。
 */
public final class WallClimbState {
    /** 客户端：当前是否拥有攀壁足（由服务端同步）。 */
    private static boolean clientEnabled;
    /** 客户端：上次上报给服务端的攀爬状态编号，-1 表示尚未上报。 */
    private static int lastReportedMode = -1;

    private WallClimbState() {
    }

    public static boolean clientEnabled() {
        return clientEnabled;
    }

    public static void setClientEnabled(boolean enabled) {
        clientEnabled = enabled;
    }

    public static int lastReportedMode() {
        return lastReportedMode;
    }

    public static void setLastReportedMode(int mode) {
        lastReportedMode = mode;
    }
}
