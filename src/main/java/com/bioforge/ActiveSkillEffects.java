package com.bioforge;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
/**
 * 主动技能释放：客户端按下某个槽位的技能键 → 服务端只释放该槽的主动技能。
 *
 * <p>技能效果按文档使用真实机制：末影瞬移真实同步客户端、恶魂火球发射实体、
 * 凋零之触发射凋零头、悬浮封存发射潜影贝导弹、自爆触发真实爆炸、龙息生成药云、
 * 聚焦激光蓄力后持续穿透伤害、蜂群召唤真实蜜蜂、狼群与恼鬼召唤实体。
 * 只有文档本身写明「给予某药水效果」的技能才使用原版药水。
 * 冷却按玩家 + 技能 ID 记录，重连后重新计时（灰模阶段可接受）。
 */
public final class ActiveSkillEffects {
    private static final Map<UUID, Map<String, Long>> COOLDOWNS = new HashMap<>();
    /** 正在持续发射的激光：玩家 UUID → 结束游戏刻。 */
    private static final Map<UUID, Long> LASER_UNTIL = new HashMap<>();
    private static final long ZERO = 0L;
    private static final int LASER_TICKS = 40;

    private ActiveSkillEffects() {
    }

    /** 释放指定槽位的主动技能；槽位为空、非主动技能或冷却中都不会触发。 */
    public static void activate(ServerPlayer player, int slot) {
        if (player.level().isClientSide() || !SkillSlotRules.validSlot(slot)) return;
        String trait = GeneEffects.data(player).traitAt(slot);
        if (trait.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.bioforge.skill.none"), true);
            return;
        }
        GeneEffectRules.Spec spec = GeneEffectRules.spec(trait);
        if (spec == null || spec.kind() != GeneEffectRules.Kind.SKILL) {
            player.displayClientMessage(Component.translatable("message.bioforge.skill.none"), true);
            return;
        }
        long now = player.level().getGameTime();
        Map<String, Long> playerCooldowns = COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        long readyAt = playerCooldowns.getOrDefault(trait, ZERO);
        if (now < readyAt) {
            player.displayClientMessage(Component.translatable(
                    "message.bioforge.skill.cooldown", spec.label(), (readyAt - now) / 20L + 1), true);
            return;
        }
        execute(player, spec);
        playerCooldowns.put(trait, now + spec.cooldown() * 20L);
        player.displayClientMessage(Component.translatable(
                "message.bioforge.skill.cast", spec.label()), true);
    }

    private static void execute(ServerPlayer player, GeneEffectRules.Spec spec) {
        switch (spec.id()) {
            // 文档明确写「给予某效果」的技能才用药水实现。
            case "SLOW_FALL" -> effect(player, "minecraft:slow_falling", 300, 0);
            case "SHELL" -> {
                effect(player, "minecraft:resistance", 300, 3);
                effect(player, "minecraft:slowness", 300, 4);
            }
            // 以下为文档要求真实机制的主动技能。
            case "CHARGE" -> {
                dash(player, 1.6D);
                areaDamage(player, 6.0F, 4.0D, true, false);
            }
            case "CHARGE_KNOCKBACK" -> {
                dash(player, 2.0D);
                areaDamage(player, 6.0F, 3.5D, true, true);
            }
            case "MIMICRY" -> mimicry(player);
            case "BLINK" -> blink(player);
            case "SUMMON_WOLF" -> summonWolves(player);
            case "SUMMON_BEES" -> summonBees(player);
            case "EXPLOSION" -> explode(player, 2.2F);
            case "EXPLOSION_BIG" -> explode(player, 4.0F);
            case "LASER" -> chargeLaser(player);
            case "SUMMON_VEX" -> summonVex(player);
            case "FIREBALL" -> fireball(player);
            case "LEVITATE" -> shulkerBullet(player);
            case "DRAGON_BREATH" -> dragonBreath(player);
            case "WITHER_HEAD" -> witherSkull(player);
            case "SONIC" -> sonic(player);
            default -> { }
        }
    }

    /** 读取已注册药水并施加给玩家（仅用于文档明确写「给予效果」的技能）。 */
    private static void effect(ServerPlayer player, String id, int duration, int amplifier) {
        var holder = effectHolder(player, id);
        holder.ifPresent(value ->
                player.addEffect(new MobEffectInstance(value, duration, amplifier, true, false)));
    }

    private static java.util.Optional<? extends net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>> effectHolder(
            ServerPlayer player, String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) return java.util.Optional.empty();
        return player.level().registryAccess().registryOrThrow(Registries.MOB_EFFECT).getHolder(key);
    }

    /** 声学拟态：随机播放一种生物叫声（文档标注此技能无实际战斗用途）。 */
    private static void mimicry(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        net.minecraft.sounds.SoundEvent[] sounds = {
                SoundEvents.PARROT_AMBIENT, SoundEvents.WOLF_AMBIENT, SoundEvents.COW_AMBIENT,
                SoundEvents.PIG_AMBIENT, SoundEvents.CHICKEN_AMBIENT, SoundEvents.SHEEP_AMBIENT
        };
        net.minecraft.sounds.SoundEvent sound = sounds[player.getRandom().nextInt(sounds.length)];
        level.playSound(null, player.blockPosition(), sound,
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** 朝视线方向冲刺。 */
    private static void dash(ServerPlayer player, double speed) {
        Vec3 dir = player.getLookAngle().normalize();
        player.setDeltaMovement(dir.x * speed, dir.y * speed + 0.2D, dir.z * speed);
    }

    /**
     * 末影瞬移：沿视线寻找安全落点，用 connection.teleport 同步客户端。
     * 旧版仅调用 setPos 只改服务端坐标，客户端会被拉回，导致「技能没有效果」。
     */
    private static void blink(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().normalize();
        for (int distance = 4; distance <= 16; distance++) {
            BlockPos pos = player.blockPosition().offset(
                    (int) Math.round(dir.x * distance), 0, (int) Math.round(dir.z * distance));
            if (safeLanding(level, pos)) {
                double x = pos.getX() + 0.5D;
                double y = pos.getY() + 0.1D;
                double z = pos.getZ() + 0.5D;
                player.setPos(x, y, z);
                player.connection.teleport(x, y, z, player.getYRot(), player.getXRot());
                level.sendParticles(ParticleTypes.PORTAL, x, y + 1, z, 24, 0.6D, 1.0D, 0.6D, 0.6D);
                return;
            }
        }
        player.displayClientMessage(Component.translatable("message.bioforge.skill.blink.blocked"), true);
    }

    /** 脚下方块为实体、身体与头顶为空气时可站立。 */
    private static boolean safeLanding(ServerLevel level, BlockPos pos) {
        return !level.getBlockState(pos.below()).is(Blocks.AIR)
                && level.getBlockState(pos).isAir()
                && level.getBlockState(pos.above()).isAir();
    }

    /** 召唤 3 只已驯服的狼，优先锁定附近敌对生物。 */
    private static void summonWolves(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().normalize();
        LivingEntity target = SummonedMobs.nearestHostile(level, player);
        for (int i = 0; i < 3; i++) {
            Wolf wolf = EntityType.WOLF.create(level);
            if (wolf == null) continue;
            wolf.setPos(player.getX() + dir.x * 2 + i - 1, player.getY(), player.getZ() + dir.z * 2);
            wolf.tame(player);
            if (target != null) wolf.setTarget(target);
            SummonedMobs.track(wolf);
            level.addFreshEntity(wolf);
        }
    }

    /** 蜂群共鸣：召唤真实蜜蜂，对附近敌对生物进入愤怒状态并锁定目标。 */
    private static void summonBees(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().normalize();
        LivingEntity target = SummonedMobs.nearestHostile(level, player);
        for (int i = 0; i < 3; i++) {
            Bee bee = EntityType.BEE.create(level);
            if (bee == null) continue;
            bee.setPos(player.getX() + dir.x * 2 + i - 1, player.getY() + 1, player.getZ() + dir.z * 2);
            angerAt(bee, target);
            SummonedMobs.track(bee);
            level.addFreshEntity(bee);
        }
        effect(player, "minecraft:regeneration", 100, 1);
    }

    /** 召唤 4 只友方恼鬼：存活 60 秒、发光、不攻击玩家，自动攻击附近敌对生物。 */
    private static void summonVex(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().normalize();
        LivingEntity target = SummonedMobs.nearestHostile(level, player);
        for (int i = 0; i < SummonTargetRules.VEX_COUNT; i++) {
            SummonedVex vex = BioForgeMod.SUMMONED_VEX.get().create(level);
            if (vex == null) continue;
            double offset = i - (SummonTargetRules.VEX_COUNT - 1) / 2.0D;
            vex.setPos(player.getX() + dir.x * 2 + offset, player.getY() + 1,
                    player.getZ() + dir.z * 2);
            vex.setSummoner(player.getUUID());
            vex.setLimitedLife(SummonTargetRules.VEX_LIFETICKS);
            if (target != null) vex.setTarget(target);
            SummonedMobs.track(vex);
            level.addFreshEntity(vex);
        }
    }

    /** 让蜜蜂真的进入攻击状态，而不是只设置一个会被 AI 覆盖的 target。 */
    private static void angerAt(Bee bee, LivingEntity target) {
        if (target == null) return;
        bee.setTarget(target);
        bee.setPersistentAngerTarget(target.getUUID());
        bee.setRemainingPersistentAngerTime(400);
    }

    /** 恶魂火球：发射真实火球实体，撞到目标会爆炸。 */
    private static void fireball(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().normalize();
        Entity ball = EntityType.FIREBALL.create(level);
        if (ball == null) return;
        Vec3 eye = player.getEyePosition();
        ball.setPos(eye.x + dir.x, eye.y + dir.y, eye.z + dir.z);
        ball.setDeltaMovement(dir.scale(0.9D));
        level.addFreshEntity(ball);
    }

    /** 凋零之触：发射真实凋零头。 */
    private static void witherSkull(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().normalize();
        Entity skull = EntityType.WITHER_SKULL.create(level);
        if (skull == null) return;
        Vec3 eye = player.getEyePosition();
        skull.setPos(eye.x + dir.x, eye.y + dir.y, eye.z + dir.z);
        skull.setDeltaMovement(dir.scale(1.1D));
        level.addFreshEntity(skull);
    }

    /** 悬浮封存：发射潜影贝导弹，命中目标使其漂浮。 */
    private static void shulkerBullet(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().normalize();
        Entity bullet = EntityType.SHULKER_BULLET.create(level);
        if (bullet == null) return;
        Vec3 eye = player.getEyePosition();
        bullet.setPos(eye.x + dir.x, eye.y + dir.y, eye.z + dir.z);
        bullet.setDeltaMovement(dir.scale(0.6D));
        level.addFreshEntity(bullet);
    }

    /** 孢子自爆 / 过载自爆：真实爆炸但不破坏方块。 */
    private static void explode(ServerPlayer player, float radius) {
        ServerLevel level = player.serverLevel();
        level.explode(player, player.getX(), player.getY() + 0.5D, player.getZ(),
                radius, Level.ExplosionInteraction.NONE);
    }

    /** 龙息领域：生成持续 15 秒的龙息药云，并给予玩家持续回复。 */
    private static void dragonBreath(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AreaEffectCloud cloud = EntityType.AREA_EFFECT_CLOUD.create(level);
        if (cloud != null) {
            cloud.setPos(player.getX(), player.getY(), player.getZ());
            cloud.setRadius(5.0F);
            cloud.setDuration(300);
            cloud.setParticle(ParticleTypes.DRAGON_BREATH);
            effectHolder(player, "minecraft:poison").ifPresent(holder ->
                    cloud.addEffect(new MobEffectInstance(holder, 60, 1, false, true)));
            level.addFreshEntity(cloud);
        }
        effect(player, "minecraft:regeneration", 300, 1);
    }

    /** 聚焦激光：进入 2 秒蓄力发射状态，期间每 tick 对视线方向造成穿透伤害。 */
    private static void chargeLaser(ServerPlayer player) {
        LASER_UNTIL.put(player.getUUID(), player.level().getGameTime() + LASER_TICKS);
    }

    /** 音波震荡：无视护甲的球形冲击 + 失明，并播放音波粒子。 */
    private static void sonic(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        areaDamage(player, 24.0F, 8.0D, true, false);
        for (LivingEntity target : targets(player, 8.0D)) {
            effectOn(target, player, "minecraft:blindness", 100, 0);
            effectOn(target, player, "minecraft:glowing", 100, 0);
        }
        level.sendParticles(ParticleTypes.SONIC_BOOM,
                player.getX(), player.getY() + 1, player.getZ(), 2, 0D, 0D, 0D, 0D);
    }

    /**
     * 激光持续伤害与光束粒子，由 {@link GeneEffects#onServerTick} 每 tick 驱动。
     *
     * @param now 服务端 tick 计数，与 {@link #chargeLaser} 记录时一致
     */
    public static void tickLaser(ServerPlayer player, long now) {
        Long end = LASER_UNTIL.get(player.getUUID());
        if (end == null) return;
        if (now >= end) {
            LASER_UNTIL.remove(player.getUUID());
            return;
        }
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 eye = player.getEyePosition();
        ServerLevel level = player.serverLevel();
        for (int i = 1; i <= 16; i += 2) {
            Vec3 at = eye.add(dir.scale(i));
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z,
                    2, 0.05D, 0.05D, 0.05D, 0.0D);
        }
        for (LivingEntity target : targets(player, 16.0D)) {
            target.hurt(target.damageSources().magic(), 2.0F);
        }
    }

    /** 给视线方向实体施加药水效果。 */
    private static void effectOn(LivingEntity target, ServerPlayer source,
                                 String id, int duration, int amplifier) {
        effectHolder(source, id).ifPresent(holder ->
                target.addEffect(new MobEffectInstance(holder, duration, amplifier, true, false)));
    }

    /** 范围伤害：可选击退与无视护甲。 */
    private static void areaDamage(ServerPlayer player, float damage, double radius,
                                   boolean excludeSelf, boolean knockback) {
        AABB box = new AABB(player.getX() - radius, player.getY() - radius, player.getZ() - radius,
                player.getX() + radius, player.getY() + radius, player.getZ() + radius);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (excludeSelf && target == player) continue;
            target.hurt(target.damageSources().playerAttack(player), damage);
            if (knockback) {
                Vec3 away = target.position().subtract(player.position()).normalize();
                target.setDeltaMovement(away.x * 1.5D, 0.8D, away.z * 1.5D);
            }
        }
    }

    /** 视线方向 1.5 格半径内的实体。 */
    private static List<LivingEntity> targets(ServerPlayer player, double range) {
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(dir.scale(range));
        AABB box = new AABB(
                Math.min(start.x, end.x) - 1.5D, Math.min(start.y, end.y) - 1.5D,
                Math.min(start.z, end.z) - 1.5D,
                Math.max(start.x, end.x) + 1.5D, Math.max(start.y, end.y) + 1.5D,
                Math.max(start.z, end.z) + 1.5D);
        List<LivingEntity> result = new java.util.ArrayList<>();
        for (LivingEntity living : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (living == player) continue;
            Vec3 to = living.position().subtract(start);
            if (to.dot(dir) > 0 && to.length() <= range + 1.5D) result.add(living);
        }
        return result;
    }
}
