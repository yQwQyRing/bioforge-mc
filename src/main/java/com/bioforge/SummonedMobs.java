package com.bioforge;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

/**
 * 技能召唤物的持续索敌：目标死亡后立即寻找附近敌对生物。
 *
 * <p>只跟踪由本 Mod 打上 {@link SummonTargetRules#SUMMON_TAG} 的实体，
 * 用弱引用避免阻止实体回收；狼由原版驯服机制保证不打主人，恼鬼由
 * {@link SummonedVex} 覆写阵营判定，蜜蜂通过愤怒目标锁定敌对生物。
 */
public final class SummonedMobs {
    private static final List<WeakReference<Mob>> ACTIVE = new ArrayList<>();

    private SummonedMobs() {
    }

    public static void track(Mob mob) {
        mob.addTag(SummonTargetRules.SUMMON_TAG);
        // 玩家自己的召唤物统一发光，便于在混战中辨识敌我。
        mob.setGlowingTag(true);
        ACTIVE.add(new WeakReference<>(mob));
    }

    /** 由服务端 tick 驱动，每 10 刻检查一次目标是否失效。 */
    public static void tick(MinecraftServer server, long tick) {
        if (tick % SummonTargetRules.RETARGET_INTERVAL_TICKS != 0L) return;
        for (Iterator<WeakReference<Mob>> iterator = ACTIVE.iterator(); iterator.hasNext();) {
            Mob mob = iterator.next().get();
            if (mob == null || !mob.isAlive()) iterator.remove();
        }
        for (ServerLevel level : server.getAllLevels()) {
            for (WeakReference<Mob> reference : ACTIVE) {
                Mob mob = reference.get();
                if (mob == null || !mob.isAlive() || mob.level() != level) continue;
                LivingEntity target = mob.getTarget();
                if (SummonTargetRules.needsTarget(target != null, target != null && target.isAlive())) {
                    retarget(level, mob);
                }
            }
        }
    }

    private static void retarget(ServerLevel level, Mob mob) {
        LivingEntity hostile = nearestHostile(level, mob);
        if (hostile == null) return;
        mob.setTarget(hostile);
        if (mob instanceof Bee bee) {
            bee.setPersistentAngerTarget(hostile.getUUID());
            bee.setRemainingPersistentAngerTime(400);
        }
    }

    /** 在通信范围内寻找最近的敌对生物；友方召唤物与原版玩家都不是目标。 */
    public static LivingEntity nearestHostile(ServerLevel level, LivingEntity from) {
        double range = SummonTargetRules.HOSTILE_RANGE;
        AABB box = new AABB(from.getX() - range, from.getY() - range, from.getZ() - range,
                from.getX() + range, from.getY() + range, from.getZ() + range);
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (candidate == from || !candidate.isAlive() || !(candidate instanceof Enemy)) continue;
            if (candidate.getTags().contains(SummonTargetRules.SUMMON_TAG)) continue;
            double distance = candidate.distanceToSqr(from);
            if (distance < bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }
}
