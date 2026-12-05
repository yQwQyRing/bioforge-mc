package com.bioforge;

import java.util.UUID;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 技能召唤的恼鬼：玩家（含施法者）永久视为友方，并把附近敌对生物当作目标。
 *
 * <p>原版恼鬼的目标目标只会锁定 Player，直接用 {@code EntityType.VEX} 生成时
 * 会在没有目标时回过头攻击施法者。这里保留原版外观与运动能力，只覆写阵营判定
 * 并追加一条针对 Enemy 的索敌目标。
 */
public final class SummonedVex extends Vex {
    private UUID summoner;

    public SummonedVex(EntityType<? extends Vex> type, Level level) {
        super(type, level);
    }

    public void setSummoner(UUID summoner) {
        this.summoner = summoner;
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        if (entity instanceof Player) {
            return true;
        }
        if (summoner != null && entity != null && summoner.equals(entity.getUUID())) {
            return true;
        }
        return super.isAlliedTo(entity);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, Mob.class, 8, true, false,
                target -> target instanceof Enemy && !isAlliedTo(target)));
    }
}
