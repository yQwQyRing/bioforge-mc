package com.bioforge;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 已插入基因槽的被动与触发式技能永久表达。
 *
 * <p>药水与属性由 {@link #apply(ServerPlayer)} 每 3 秒刷新；
 * 触发式条件由 {@link #tickTriggers(ServerPlayer)} 每 5 tick 检查；
 * 攻击附加、致命保命、右键催熟、挖矿掉落由对应事件处理。
 * 主动技能（Kind.SKILL）由 {@link ActiveSkillEffects} 负责。
 */
@EventBusSubscriber(modid = BioForgeMod.MODID)
public final class GeneEffects {
    private static final int REFRESH_TICKS = 60;
    private static final int EFFECT_DURATION = 200;
    private static final long LETHAL_COOLDOWN = 20L * 60L * 10L;
    private static final long PLAY_DEAD_COOLDOWN = 20L * 60L;

    private static final Map<UUID, Set<String>> APPLIED_EFFECTS = new HashMap<>();
    private static final Map<UUID, Set<String>> APPLIED_ATTRIBUTES = new HashMap<>();
    private static final Map<UUID, Long> LETHAL_USED = new HashMap<>();
    private static final Map<UUID, Long> PLAY_DEAD_USED = new HashMap<>();
    private static final Map<UUID, Long> STILL_TICKS = new HashMap<>();
    private static final Map<UUID, Long> SLEEP_DAYS = new HashMap<>();
    private static final Map<UUID, Long> LAST_DAY = new HashMap<>();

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
            ActiveSkillEffects.tickLaser(player, tick);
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
                String id = addEffect(player, spec.id(), EFFECT_DURATION, spec.amplifier());
                if (!id.isEmpty()) effects.add(id);
            } else if (spec.kind() == GeneEffectRules.Kind.TRIGGER) {
                switch (spec.id()) {
                    case "ANCIENT_SNIFF" -> effects.add(addEffect(player,
                            "minecraft:night_vision", 120, 0));
                    case "WALL_CLIMB" -> effects.add(addEffect(player,
                            "minecraft:jump_boost", 120, 0));
                    default -> { }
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

    /** 施加药水效果，返回效果 ID 便于记录清理；空串表示效果 ID 非法。 */
    private static String addEffect(ServerPlayer player, String id, int duration, int amplifier) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) return "";
        var holder = player.level().registryAccess()
                .registryOrThrow(Registries.MOB_EFFECT).getHolder(key);
        if (holder.isEmpty()) return "";
        player.addEffect(new MobEffectInstance(holder.get(), duration, amplifier, true, false));
        return id;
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

    /** 当前是否携带某个触发码（被动或触发式）。 */
    private static GeneEffectRules.Spec specOf(ServerPlayer player, String code) {
        for (String trait : data(player).activeTraits()) {
            GeneEffectRules.Spec spec = GeneEffectRules.spec(trait);
            if (spec != null && spec.kind() == GeneEffectRules.Kind.TRIGGER && spec.id().equals(code)) {
                return spec;
            }
        }
        return null;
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
                            .is(Blocks.GRASS_BLOCK) && player.getDeltaMovement().lengthSqr() < 0.001D) {
                        addEffect(player, "minecraft:regeneration", 5, 1);
                    }
                }
                case "ABSORPTION_SHIELD" -> addEffect(player, "minecraft:absorption", 120, 3);
                case "NIGHT_SPEED" -> {
                    if (!player.level().isDay()) addEffect(player, "minecraft:speed", 20, 0);
                }
                case "WATER_SPEED" -> {
                    if (player.isInWater()) addEffect(player, "minecraft:speed", 20, 0);
                }
                case "SAND_SPEED" -> {
                    BlockState below = player.level().getBlockState(player.blockPosition().below());
                    if (below.is(Blocks.SAND) || below.is(Blocks.RED_SAND)) {
                        addEffect(player, "minecraft:speed", 20, 0);
                    }
                }
                case "SUNBURN" -> {
                    if (player.level().isDay() && player.level().canSeeSky(player.blockPosition())
                            && player.tickCount % 20 == 0
                            && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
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
                    UUID id = player.getUUID();
                    if (player.getDeltaMovement().lengthSqr() < 0.001D) {
                        long still = STILL_TICKS.merge(id, 1L, Long::sum);
                        if (still >= 15L) addEffect(player, "minecraft:invisibility", 20, 0);
                    } else {
                        STILL_TICKS.put(id, 0L);
                    }
                }
                case "REPELLENT" -> repel(player, (int) spec.value());
                case "INSOMNIA" -> insomnia(player);
                default -> { }
            }
        }
    }

    /** 驱避信息素：苦力怕、幻翼、蠹虫被推离玩家。 */
    private static void repel(ServerPlayer player, int radius) {
        AABB box = new AABB(player.getX() - radius, player.getY() - radius, player.getZ() - radius,
                player.getX() + radius, player.getY() + radius, player.getZ() + radius);
        for (LivingEntity mob : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
            if (!id.equals("minecraft:creeper") && !id.equals("minecraft:phantom")
                    && !id.equals("minecraft:silverfish")) continue;
            Vec3 away = mob.position().subtract(player.position()).normalize();
            mob.setDeltaMovement(away.x * 0.6D, mob.getDeltaMovement().y, away.z * 0.6D);
        }
    }

    /** 失眠强化：每个未睡眠游戏日 +1 层力量与速度，睡眠后清零。 */
    private static void insomnia(ServerPlayer player) {
        UUID id = player.getUUID();
        long day = player.level().getDayTime() / 24000L;
        Long lastDay = LAST_DAY.get(id);
        if (lastDay == null || lastDay != day) {
            LAST_DAY.put(id, day);
            SLEEP_DAYS.merge(id, 1L, Long::sum);
        }
        if (player.isSleeping()) {
            SLEEP_DAYS.put(id, 0L);
            return;
        }
        int layers = (int) Math.min(5L, SLEEP_DAYS.getOrDefault(id, 0L));
        if (layers <= 0) return;
        addEffect(player, "minecraft:strength", 120, layers - 1);
        addEffect(player, "minecraft:speed", 120, layers - 1);
    }

    /** 致命伤害保护：兔遁保命 / 假死免疫，带独立冷却；水中攻击加成。 */
    @SubscribeEvent
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        long now = player.level().getGameTime();
        GeneEffectRules.Spec lethal = specOf(player, "LETHAL_SURVIVAL");
        if (lethal != null) {
            long last = LETHAL_USED.getOrDefault(player.getUUID(), Long.MIN_VALUE);
            if (now - last >= LETHAL_COOLDOWN && event.getNewDamage() >= player.getHealth()) {
                event.setNewDamage(Math.max(0.0F,
                        player.getHealth() - (float) lethal.value() - 0.01F));
                LETHAL_USED.put(player.getUUID(), now);
            }
        }
        GeneEffectRules.Spec playDead = specOf(player, "PLAY_DEAD");
        if (playDead != null) {
            long last = PLAY_DEAD_USED.getOrDefault(player.getUUID(), Long.MIN_VALUE);
            if (now - last >= PLAY_DEAD_COOLDOWN
                    && player.getHealth() <= player.getMaxHealth() * (float) playDead.value()) {
                event.setNewDamage(0.0F);
                PLAY_DEAD_USED.put(player.getUUID(), now);
                addEffect(player, "minecraft:invisibility", 60, 0);
            }
        }
        GeneEffectRules.Spec water = specOf(player, "WATER_ATTACK");
        if (water != null && player.isInWater() && event.getSource().getEntity() == player) {
            event.setNewDamage(event.getNewDamage() + (float) water.value());
        }
    }

    /**
     * 玩家作为攻击者：给目标附加中毒/凋零/迟缓/挖掘疲劳/燃烧，并触发唾沫反击。
     * 玩家作为受害者：棘刺反噬让攻击者受到反伤。
     */
    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            LivingEntity target = event.getEntity();
            if (target != attacker) {
                attachOnHit(attacker, target, "POISON_ATTACK", "minecraft:poison", 60, 0);
                attachOnHit(attacker, target, "WITHER_ATTACK", "minecraft:wither", 80, 0);
                attachOnHit(attacker, target, "SLOW_ARROW", "minecraft:slowness", 60, 0);
                attachOnHit(attacker, target, "DIG_SLOW_ATTACK", "minecraft:mining_fatigue", 100, 2);
                GeneEffectRules.Spec fire = specOf(attacker, "FIRE_ATTACK");
                if (fire != null) target.setRemainingFireTicks((int) fire.value() * 20);
                GeneEffectRules.Spec spit = specOf(attacker, "SPIT");
                if (spit != null && attacker.getRandom().nextFloat() < spit.value()) {
                    target.hurt(target.damageSources().playerAttack(attacker), 3.0F);
                }
            }
        }
        if (event.getEntity() instanceof ServerPlayer victim) {
            GeneEffectRules.Spec thorns = specOf(victim, "THORNS");
            if (thorns == null) return;
            Entity source = event.getSource().getEntity();
            if (source instanceof LivingEntity living && source != victim) {
                living.hurt(living.damageSources().thorns(victim),
                        (float) (event.getNewDamage() * thorns.value()));
            }
        }
    }

    private static void attachOnHit(ServerPlayer player, LivingEntity target,
                                    String code, String effectId, int duration, int amplifier) {
        GeneEffectRules.Spec spec = specOf(player, code);
        if (spec == null) return;
        ResourceLocation key = ResourceLocation.tryParse(effectId);
        if (key == null) return;
        var holder = player.level().registryAccess()
                .registryOrThrow(Registries.MOB_EFFECT).getHolder(key);
        holder.ifPresent(value ->
                target.addEffect(new MobEffectInstance(value, duration, amplifier, true, false)));
    }

    /** 骨粉催化：空手 Shift 右键作物，推进一个生长阶段。 */
    @SubscribeEvent
    public static void onRightClickCrop(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!player.isShiftKeyDown() || !player.getItemInHand(event.getHand()).isEmpty()) return;
        if (specOf(player, "BONE_GROW") == null) return;
        BlockPos pos = event.getPos();
        BlockState state = event.getLevel().getBlockState(pos);
        if (state.getBlock() instanceof CropBlock crop) {
            int age = state.getValue(CropBlock.AGE);
            if (age < crop.getMaxAge()) {
                event.getLevel().setBlock(pos, state.setValue(CropBlock.AGE, age + 1), 2);
            }
        }
    }

    /** 寻金者：挖掘金矿石时额外掉落一个粗金。 */
    @SubscribeEvent
    public static void onBreakOre(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (specOf(player, "GOLD_FORTUNE") == null) return;
        BlockState state = event.getState();
        if (state.is(Blocks.GOLD_ORE) || state.is(Blocks.DEEPSLATE_GOLD_ORE)) {
            Block.popResource(player.level(), event.getPos(), new ItemStack(Items.RAW_GOLD));
        }
    }
}
