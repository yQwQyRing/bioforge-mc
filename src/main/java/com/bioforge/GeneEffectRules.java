package com.bioforge;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 基因片段效果规则表（纯 Java，不依赖 Minecraft）。
 *
 * <p>依据用户提供的《基因移植三层结构》文档整理：插入玩家基因槽的片段会持续表达，
 * 效果分为原版药水（POTION）、原版属性（ATTRIBUTE）与需要事件接入的触发式（TRIGGER）。
 * 灰模阶段对没有原版等价实现的主动技能采用最接近的原版增益做永久近似，
 * 并在标签中保留原技能名称，方便后续替换为精确实现。
 */
public final class GeneEffectRules {
    private GeneEffectRules() {
    }

    public enum Kind { POTION, ATTRIBUTE, TRIGGER, NONE }

    /** 效果规格：标签、类型、原版效果/属性 ID 或触发码、数值、等级、占用槽数。 */
    public record Spec(String label, Kind kind, String id, double value, int amplifier, int slots) {
    }

    private static final Map<String, Spec> SPECS = new LinkedHashMap<>();

    private static void potion(String trait, String label, String effect, int amplifier) {
        SPECS.put(trait, new Spec(label, Kind.POTION, effect, 0D, amplifier, 1));
    }

    private static void attribute(String trait, String label, String attribute, double amount) {
        SPECS.put(trait, new Spec(label, Kind.ATTRIBUTE, attribute, amount, 0, 1));
    }

    private static void trigger(String trait, String label, String code, double value) {
        SPECS.put(trait, new Spec(label, Kind.TRIGGER, code, value, 0, 1));
    }

    private static void boss(String trait, String label, String effect, int amplifier) {
        SPECS.put(trait, new Spec(label, Kind.POTION, effect, 0D, amplifier, 2));
    }

    static {
        // 旧灰模性状：继续兼容旧存档，效果保持原样。
        potion("yield_up", "增产", "minecraft:luck", 1);
        potion("bioluminescent", "生物发光", "minecraft:glowing", 0);
        potion("stress_tolerant", "抗逆", "minecraft:resistance", 0);
        potion("jump_boost", "跳跃提升", "minecraft:jump_boost", 1);
        potion("slow_falling", "缓降", "minecraft:slow_falling", 0);

        // 被动生物系：农场四件套。
        trigger("cow_rumination", "反刍代谢", "HUNGER_SLOW", 0.7D);
        trigger("sheep_wool_regrowth", "体表再生", "GRASS_REGEN", 1D);
        potion("pig_thick_hide", "厚皮", "minecraft:absorption", 3);
        potion("chicken_slow_fall", "缓降", "minecraft:slow_falling", 0);

        // 被动生物系：特殊农场生物。
        attribute("goat_charge", "冲撞", "attack_damage", 6D);
        trigger("rabbit_lethal", "兔化弱毒", "LETHAL_SURVIVAL", 3D);
        attribute("cat_repellent", "驱避信息素", "knockback_resistance", 0.2D);
        trigger("fox_night", "夜行", "NIGHT_SPEED", 0.2D);
        attribute("panda_knockback", "霸体", "knockback_resistance", 0.6D);
        potion("parrot_mimicry", "声学拟态", "minecraft:glowing", 0);
        potion("turtle_shell", "龟壳", "minecraft:resistance", 3);
        potion("sniffer_ancient", "古源嗅探", "minecraft:night_vision", 0);
        trigger("allay_pickup", "自动拾取", "AUTO_PICKUP", 6D);

        // 水生生物。
        trigger("axolotl_play_dead", "假死免疫", "LETHAL_SURVIVAL", 3D);
        trigger("dolphin_streamline", "流线体表", "WATER_SPEED", 0.6D);
        trigger("pufferfish_spines", "棘刺防御", "THORNS", 0.8D);
        potion("frog_jump", "跳跃", "minecraft:jump_boost", 1);
        potion("glow_squid_bio", "生物荧光", "minecraft:glowing", 0);

        // 村民系。
        potion("villager_herd", "群体免疫", "minecraft:resistance", 1);

        // 中立生物系。
        potion("enderman_endermorph", "末影移植", "minecraft:speed", 1);
        potion("spider_wall", "壁虎足", "minecraft:jump_boost", 1);
        potion("cave_spider_venom", "毒腺", "minecraft:strength", 1);
        potion("wolf_pack", "群体指令", "minecraft:strength", 1);
        potion("bee_resonance", "蜂群共鸣", "minecraft:regeneration", 1);
        trigger("llama_spit", "唾沫反击", "THORNS", 0.3D);
        potion("piglin_gold", "寻金者", "minecraft:luck", 2);

        // 敌对生物系：主世界三巨头与变种。
        trigger("zombie_photophobia", "畏光", "SUNBURN", 1D);
        potion("skeleton_bone", "浑身都是骨粉", "minecraft:luck", 1);
        attribute("creeper_explosion", "自爆", "attack_damage", 4D);
        potion("husk_sand", "沙行", "minecraft:speed", 1);
        potion("drowned_aquatic", "水生", "minecraft:water_breathing", 0);
        potion("stray_slow", "迟缓之箭", "minecraft:slowness", 1);
        potion("wither_skeleton_lethal", "高致死株", "minecraft:wither", 0);
        potion("charged_creeper_hyper", "超变异株", "minecraft:strength", 2);

        // 特殊机制敌对生物与袭击者。
        potion("witch_resistance", "耐药性", "minecraft:resistance", 2);
        potion("magma_heat", "耐热", "minecraft:fire_resistance", 0);
        potion("phantom_insomnia", "失眠强化", "minecraft:strength", 2);
        trigger("silverfish_lurk", "潜伏召唤", "LURK_INVISIBLE", 3D);
        potion("elder_guardian_cripple", "致残打击", "minecraft:strength", 1);
        potion("guardian_laser", "聚焦激光", "minecraft:strength", 2);
        potion("evoker_vex", "次级感染体", "minecraft:strength", 2);
        attribute("ravager_charge", "物理破坏", "knockback_resistance", 0.8D);

        // 下界与末地。
        potion("ghast_fireball", "火球", "minecraft:fire_resistance", 0);
        potion("blaze_heat", "高温适应株", "minecraft:fire_resistance", 0);
        potion("shulker_cold", "冷链封存", "minecraft:slow_falling", 0);

        // Boss 基因：每个占 2 槽，需要解析序列后才能移植（序列解析属于后续阶段）。
        boss("ender_dragon_breath", "龙息领域", "minecraft:fire_resistance", 0);
        boss("wither_touch", "凋零之触", "minecraft:wither", 1);
        boss("warden_sonic", "音波攻击", "minecraft:strength", 3);

        // 旧提取器的通用性状。
        potion("strength", "力量", "minecraft:strength", 0);
        potion("resistance", "抗性提升", "minecraft:resistance", 0);
        potion("night_vision", "夜视", "minecraft:night_vision", 0);
        potion("water_breathing", "水下呼吸", "minecraft:water_breathing", 0);
        potion("fire_resistance", "防火", "minecraft:fire_resistance", 0);
        potion("luck", "幸运", "minecraft:luck", 1);
        potion("regeneration", "生命恢复", "minecraft:regeneration", 0);
        potion("speed", "速度", "minecraft:speed", 0);
    }

    public static Spec spec(String trait) {
        return trait == null ? null : SPECS.get(trait);
    }

    public static boolean isKnown(String trait) {
        return SPECS.containsKey(trait);
    }

    public static String label(String trait) {
        Spec spec = spec(trait);
        return spec == null ? trait : spec.label();
    }

    /** 单个片段占用的槽数；Boss 基因占 2 槽。 */
    public static int slotCost(String trait) {
        Spec spec = spec(trait);
        return spec == null ? 1 : spec.slots();
    }

    /** 基因负荷 = 所有已插入片段的槽数之和。 */
    public static int load(List<String> traits) {
        int total = 0;
        if (traits != null) {
            for (String trait : traits) total += slotCost(trait);
        }
        return total;
    }

    /** 需要持续刷新的原版药水效果 ID，用于切换基因时清理旧效果。 */
    public static List<String> managedEffects() {
        List<String> ids = new ArrayList<>();
        for (Spec spec : SPECS.values()) {
            if (spec.kind() == Kind.POTION && !ids.contains(spec.id())) ids.add(spec.id());
        }
        return ids;
    }

    public static List<String> allTraits() {
        return List.copyOf(SPECS.keySet());
    }
}
