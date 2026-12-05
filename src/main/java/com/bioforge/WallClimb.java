package com.bioforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * 攀壁足的墙体判定（双端共用）。
 *
 * <p>判定标准：玩家<b>面朝方向</b>的水平相邻方块存在碰撞形状，且玩家包围盒与该方块相接。
 * 只认水平方向，因此地板与天花板不会被误判成可攀爬的垂直墙面。
 */
public final class WallClimb {
    /**
     * 贴墙判定容差：略大于玩家与方块之间的碰撞间隙即可判定为「正贴着」。
     * 玩家紧贴墙面时包围盒边界与方块边界恰好重合，容差用于把这种重合算作接触。
     */
    private static final double TOUCH_EPSILON = 0.06D;

    private WallClimb() {
    }

    /**
     * 玩家是否正贴着面朝的垂直墙面。
     *
     * @param entity 玩家实体（客户端本地玩家或服务端玩家）
     * @param level  所在世界
     */
    public static boolean againstWall(Entity entity, LevelAccessor level) {
        Direction facing = entity.getDirection();
        if (facing.getAxis() != Direction.Axis.HORIZONTAL) return false;
        return isWallAt(entity, level, entity.blockPosition().relative(facing));
    }

    /**
     * 综合「贴墙」与「按住前进键」得出攀爬状态。
     *
     * @param entity       玩家实体
     * @param level        所在世界
     * @param forwardInput 玩家是否按住朝墙的前进键（W）
     * @param onGround     玩家是否还站在地面上
     */
    public static ClimbRules.Mode resolveMode(Entity entity, LevelAccessor level,
                                               boolean forwardInput, boolean onGround) {
        if (!againstWall(entity, level)) return ClimbRules.Mode.NONE;
        return forwardInput ? ClimbRules.Mode.CLIMB
                : (onGround ? ClimbRules.Mode.NONE : ClimbRules.Mode.HANG);
    }

    /** 指定位置是否是玩家当前贴得上的墙面方块。 */
    private static boolean isWallAt(Entity entity, LevelAccessor level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return false;
        // 玻璃、栅栏之类虽然有方块但没有碰撞形状，不能当作可攀爬的墙面。
        if (state.getCollisionShape(level, pos).isEmpty()) return false;
        AABB box = entity.getBoundingBox().inflate(TOUCH_EPSILON);
        AABB cube = new AABB(pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0D, pos.getY() + 1.0D, pos.getZ() + 1.0D);
        return box.intersects(cube);
    }
}
