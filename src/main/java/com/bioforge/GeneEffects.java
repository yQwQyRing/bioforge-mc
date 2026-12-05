package com.bioforge;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 已插入基因槽的基因永久表达：持续药水、属性与触发式能力。
 *
 * <p>效果只由服务端维护；槽位变化时由菜单调用 {@link #refresh(ServerPlayer)} 立即重算。
 * 主动技能按用户要求改为「插入即永久生效」的灰模近似，文档中的原技能名保留在标签里。
 */
@EventBusSubscriber(modid = BioForgeMod.MODID)
public final class GeneEffects {
    private static final int REFRESH_TICKS = 60;
    private static final int EFFECT_DURATION = 200;
    private static final long LETHAL_COOLDOWN = 20L * 60L * 10L;

    private static final Map<UUID, Set<String>> APPLIED_EFFECTS = new HashMap<>();
    private static final Map<UUID, Set<String>> APPLIED_ATTRIBUTES = new HashMap<>();
    private static final Map<UUID, Long> LETHAL_USED = new HashMap<>();

    private GeneEffects() {
    }

    public static PlayerBioData data(ServerPlayer player) {
        return player.getData(ModAttachments.PLAYER_BIO.get());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        int tick = event.getServer().getTickCount();
        boolean refresh = tick % REFRESH_TICKS == 0;
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (refresh) apply(player);
            if (tick % 5 == 0) tickTriggers(player);
        }
    }

    /** 槽位变化或重连后立即清理旧效果并重新表达当前基因。 */
    public static void refresh(ServerPlayer player) {
        clear(player);
        apply(player);
    }

    private static void clear(ServerPlayer player) {
        UUID id = player.getUUID();
        Set<String> effects = APPLIED_EFFECTS.remove(id);
        if (effects != null) {
            for (String effectId : effects) {
                ResourceLocation key = ResourceLocation.tryParse(effectId);
                if (key == null) continue;
                var holder = player.level().registryAccess()
                        .registryOrThrow(Registries.MOB_EFFECT).getHolder(key);
                holder.ifPresent(player::removeEffect);
            }
        }
        Set<String> traits = APPLIED_ATTRIBUTES.remove(id);
        if (traits != null) {
            for (String trait : traits) {
                GeneEffectRules.Spec spec = GeneEffectRules.spec(trait);
                if (spec == null || spec.kind() != GeneEffectRules.Kind.ATTRIBUTE) continue;
                AttributeInstance instance = attribute(player, spec.id());
                if (instance != null) instance.removeModifier(modifierId(trait));
            }
        }
    }

    private static void apply(ServerPlayer player) {
        List<String> traits = data(player).activeTraits();
        Set<String> effects = new HashSet<>();
        Set<String> attributes = new HashSet<>();
        for (String trait : traits) {
            GeneEffectRules.Spec spec = GeneEffectRules.spec(trait);
            if (spec == null) continue;
            if (spec.kind() == GeneEffectRules.Kind.POTION) {
                ResourceLocation key = ResourceLocation.tryParse(spec.id());
                if (key == null) continue;
                var holder = player.level().registryAccess()
                        .registryOrThrow(Registries.MOB_EFFECT).getHolder(key);
                if (holder.isPresent()) {
                    player.addEffect(new MobEffectInstance(holder.get(), EFFECT_DURATION,
                            spec.amplifier(), true, false));
                    effects.add(spec.id());
                }
            } else if (spec.kind() == GeneEffectRules.Kind.ATTRIBUTE) {
                AttributeInstance instance = attribute(player, spec.id());
                if (instance != null) {
                    instance.addOrUpdateTransientModifier(new AttributeModifier(
                            modifierId(trait), spec.value(), AttributeModifier.Operation.ADD_VALUE));
                    attributes.add(trait);
                }
            }
        }
        APPLIED_EFFECTS.put(player.getUUID(), effects);
        APPLIED_ATTRIBUTES.put(player.getUUID(), attributes);
    }

    private static ResourceLocation modifierId(String trait) {
        return ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "gene_" + trait);
    }

    private static AttributeInstance attribute(ServerPlayer player, String id) {
        return switch (id) {
            case "max_health" -> player.getAttribute(Attributes.MAX_HEALTH);
            case "attack_damage" -> player.getAttribute(Attributes.ATTACK_DAMAGE);
            case "movement_speed" -> player.getAttribute(Attributes.MOVEMENT_SPEED);
            case "knockback_resistance" -> player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
            default -> null;
        };
    }

    private static void tickTriggers(ServerPlayer player) {
        List<String> traits = data(player).activeTraits();
        for (String trait : traits) {
            GeneEffectRules.Spec spec = GeneEffectRules.spec(trait);
            if (spec == null || spec.kind() != GeneEffectRules.Kind.TRIGGER) continue;
            switch (spec.id()) {
                case "HUNGER_SLOW" -> player.getFoodData().setExhaustion(
                        player.getFoodData().getExhaustionLevel() * (float) spec.value());
                case "GRASS_REGEN" -> {
                    if (player.level().getBlockState(player.blockPosition().below())
                            .is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) {
                        addTriggerEffect(player, "minecraft:regeneration", 1);
                    }
                }
                case "NIGHT_SPEED" -> {
                    if (!player.level().isDay()) {
                        addTriggerEffect(player, "minecraft:speed", (int) spec.value());
                    }
                }
                case "WATER_SPEED" -> {
                    if (player.isInWater()) {
                        addTriggerEffect(player, "minecraft:speed", (int) spec.value());
                    }
                }
                case "SUNBURN" -> {
                    if (player.level().isDay()
                            && player.level().canSeeSky(player.blockPosition())
                            && player.tickCount % 20 == 0) {
                        player.hurt(player.damageSources().onFire(), (float) spec.value());
                    }
                }
                case "AUTO_PICKUP" -> {
                    int radius = (int) spec.value();
                    AABB box = new AABB(player.getX() - radius, player.getY() - radius,
                            player.getZ() - radius, player.getX() + radius,
                            player.getY() + radius, player.getZ() + radius);
                    for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, box)) {
                        ItemStack stack = item.getItem();
                        if (!stack.isEmpty() && player.getInventory().add(stack)) item.discard();
                    }
                }
                case "LURK_INVISIBLE" -> {
                    if (player.getDeltaMovement().lengthSqr() < 0.001D) {
                        addTriggerEffect(player, "minecraft:invisibility", 0);
                    }
                }
                default -> { }
            }
        }
    }

    private static void addTriggerEffect(ServerPlayer player, String effectId, int amplifier) {
        ResourceLocation key = ResourceLocation.tryParse(effectId);
        if (key == null) return;
        var holder = player.level().registryAccess()
                .registryOrThrow(Registries.MOB_EFFECT).getHolder(key);
        holder.ifPresent(value -> {
            player.addEffect(new MobEffectInstance(value, 60, amplifier, true, false));
            APPLIED_EFFECTS.computeIfAbsent(player.getUUID(), k -> new HashSet<>()).add(effectId);
        });
    }

    /** 致命伤害保护：兔化弱毒与美西螈假死，冷却 10 分钟。 */
    @SubscribeEvent
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        long now = player.level().getGameTime();
        for (String trait : data(player).activeTraits()) {
            GeneEffectRules.Spec spec = GeneEffectRules.spec(trait);
            if (spec == null || spec.kind() != GeneEffectRules.Kind.TRIGGER
                    || !"LETHAL_SURVIVAL".equals(spec.id())) continue;
            long last = LETHAL_USED.getOrDefault(player.getUUID(), Long.MIN_VALUE);
            if (now - last < LETHAL_COOLDOWN) continue;
            if (event.getNewDamage() >= player.getHealth()) {
                event.setNewDamage(Math.max(0.0F, player.getHealth() - (float) spec.value() - 0.01F));
                LETHAL_USED.put(player.getUUID(), now);
            }
        }
    }

    /** 棘刺防御与唾沫反击：近战攻击者受到反伤。 */
    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        Entity attacker = event.getEntity();
        if (!(attacker instanceof LivingEntity living) || attacker == player) return;
        for (String trait : data(player).activeTraits()) {
            GeneEffectRules.Spec spec = GeneEffectRules.spec(trait);
            if (spec == null || spec.kind() != GeneEffectRules.Kind.TRIGGER
                    || !"THORNS".equals(spec.id())) continue;
            DamageSource source = attacker.damageSources().thorns(player);
            living.hurt(source, (float) (event.getNewDamage() * spec.value()));
        }
    }
}
