package com.bioforge;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 主动技能释放：客户端按技能键（默认 G）→ 服务端校验冷却 → 执行文档效果。
 *
 * <p>只处理 {@link GeneEffectRules.Kind#SKILL} 的技能；被动与触发式由 {@link GeneEffects} 负责。
 * 冷却按玩家 + 技能 ID 记录在内存中，重连后重新计时（灰模阶段可接受）。
 */
public final class ActiveSkillEffects {
    private static final Map<UUID, Map<String, Long>> COOLDOWNS = new HashMap<>();
    private static final long ZERO = 0L;

    private ActiveSkillEffects() {
    }

    /** 按技能键：释放第一个冷却就绪的主动技能。 */
    public static void activate(ServerPlayer player) {
        if (player.level().isClientSide()) return;
        List<String> traits = GeneEffects.data(player).activeTraits();
        long now = player.level().getGameTime();
        for (String trait : traits) {
            GeneEffectRules.Spec spec = GeneEffectRules.spec(trait);
            if (spec == null || spec.kind() != GeneEffectRules.Kind.SKILL) continue;
            long readyAt = COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new HashMap<>())
                    .getOrDefault(trait, ZERO);
            if (now < readyAt) {
                player.displayClientMessage(Component.translatable(
                        "message.bioforge.skill.cooldown", spec.label(), (readyAt - now) / 20L + 1), true);
                return;
            }
            execute(player, spec);
            COOLDOWNS.get(player.getUUID()).put(trait, now + spec.cooldown() * 20L);
            player.displayClientMessage(Component.translatable(
                    "message.bioforge.skill.cast", spec.label()), true);
            return;
        }
        player.displayClientMessage(Component.translatable("message.bioforge.skill.none"), true);
    }

    private static void execute(ServerPlayer player, GeneEffectRules.Spec spec) {
        switch (spec.id()) {
            case "SLOW_FALL" -> effect(player, "minecraft:slow_falling", 300, 0);
            case "CHARGE" -> {
                dash(player, 1.6D);
                areaDamage(player, 6.0F, 4.0D, true, false);
            }
            case "MIMICRY" -> player.level().playSound(null, player.blockPosition(),
                    SoundEvents.PARROT_AMBIENT, SoundSource.PLAYERS, 1.0F, 1.0F);
            case "SHELL" -> {
                effect(player, "minecraft:resistance", 300, 3);
                effect(player, "minecraft:slowness", 300, 4);
            }
            case "BLINK" -> blink(player);
            case "SUMMON_WOLF" -> summonWolves(player);
            case "SUMMON_BEES" -> {
                effect(player, "minecraft:regeneration", 200, 1);
                effect(player, "minecraft:resistance", 200, 0);
            }
            case "EXPLOSION" -> areaDamage(player, 8.0F, 4.0D, true, false);
            case "EXPLOSION_BIG" -> areaDamage(player, 12.0F, 7.0D, true, false);
            case "LASER" -> beamDamage(player, 12.0F, 16.0D, true);
            case "SUMMON_VEX" -> summonVex(player);
            case "CHARGE_KNOCKBACK" -> {
                dash(player, 2.0D);
                areaDamage(player, 6.0F, 3.5D, true, true);
            }
            case "FIREBALL" -> {
                beamDamage(player, 6.0F, 16.0D, false);
                effect(player, "minecraft:fire_resistance", 100, 0);
            }
            case "LEVITATE" -> beamEffect(player, "minecraft:levitation", 100, 0);
            case "DRAGON_BREATH" -> {
                areaDamage(player, 12.0F, 6.0D, false, false);
                effect(player, "minecraft:regeneration", 300, 1);
            }
            case "WITHER_HEAD" -> {
                beamDamage(player, 8.0F, 16.0D, false);
                beamEffect(player, "minecraft:wither", 160, 1);
            }
            case "SONIC" -> {
                areaDamage(player, 22.0F, 8.0D, true, false);
                beamEffect(player, "minecraft:blindness", 100, 0);
            }
            default -> { }
        }
    }

    /** 读取已注册的药水效果并施加给玩家。 */
    private static void effect(ServerPlayer player, String id, int duration, int amplifier) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) return;
        var holder = player.level().registryAccess()
                .registryOrThrow(Registries.MOB_EFFECT).getHolder(key);
        holder.ifPresent(value ->
                player.addEffect(new MobEffectInstance(value, duration, amplifier, true, false)));
    }

    /** 给视线方向实体施加药水效果。 */
    private static void beamEffect(ServerPlayer player, String id, int duration, int amplifier) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) return;
        var holder = player.level().registryAccess()
                .registryOrThrow(Registries.MOB_EFFECT).getHolder(key);
        if (holder.isEmpty()) return;
        MobEffectInstance instance = new MobEffectInstance(holder.get(), duration, amplifier, true, false);
        for (LivingEntity target : targets(player, 16.0D)) target.addEffect(instance);
    }

    /** 朝视线方向冲刺。 */
    private static void dash(ServerPlayer player, double speed) {
        Vec3 dir = player.getLookAngle().normalize();
        player.setDeltaMovement(dir.x * speed, dir.y * speed + 0.2D, dir.z * speed);
    }

    /** 短距瞬移：取视线前方 16 格内的安全落点。 */
    private static void blink(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().normalize();
        for (int distance = 16; distance >= 4; distance -= 2) {
            BlockPos pos = player.blockPosition().offset(
                    (int) (dir.x * distance), 0, (int) (dir.z * distance));
            if (level.getBlockState(pos).isAir()
                    && level.getBlockState(pos.above()).isAir()
                    && !level.getBlockState(pos.below()).is(Blocks.AIR)) {
                player.setPos(pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D);
                return;
            }
        }
    }

    /** 召唤 3 只狼，60 秒后消失（灰模：生成即永久，寿命由世界淘汰机制处理）。 */
    private static void summonWolves(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().normalize();
        for (int i = 0; i < 3; i++) {
            Wolf wolf = EntityType.WOLF.create(level);
            if (wolf == null) continue;
            wolf.setPos(player.getX() + dir.x * 2 + i, player.getY(), player.getZ() + dir.z * 2);
            level.addFreshEntity(wolf);
        }
    }

    /** 召唤 2 只恼鬼。 */
    private static void summonVex(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().normalize();
        for (int i = 0; i < 2; i++) {
            Vex vex = EntityType.VEX.create(level);
            if (vex == null) continue;
            vex.setPos(player.getX() + dir.x * 2 + i, player.getY() + 1, player.getZ() + dir.z * 2);
            level.addFreshEntity(vex);
        }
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

    /** 视线方向直线伤害；magic 伤害源无视护甲，用于激光/音波。 */
    private static void beamDamage(ServerPlayer player, float damage, double range, boolean ignoreArmor) {
        for (LivingEntity target : targets(player, range)) {
            if (ignoreArmor) {
                target.hurt(target.damageSources().magic(), damage);
            } else {
                target.hurt(target.damageSources().playerAttack(player), damage);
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
