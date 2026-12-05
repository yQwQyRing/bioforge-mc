package com.bioforge;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 生物来源 → 可提取基因性状的纯规则表，不依赖 Minecraft API，便于 CI 自检。
 *
 * <p>严格依据《基因移植三层结构》文档映射：每种生物只提供文档明确列出的技能。
 * 旧实现给每种生物硬塞的第二个通用增益（鸡→速度、狼→速度、成片的
 * strength/resistance/luck）已全部剔除——这些不是生物特性。
 *
 * <p>性状对应的永久效果由 {@link GeneEffectRules} 定义，这里只负责提取选项与标签。
 */
public final class GeneTraitRules {
    // 旧性状常量保留，供旧存档读取；不再作为任何生物的提取选项。
    public static final String JUMP = "jump_boost";
    public static final String SPEED = "speed";
    public static final String STRENGTH = "strength";
    public static final String RESISTANCE = "resistance";
    public static final String SLOW_FALLING = "slow_falling";
    public static final String NIGHT_VISION = "night_vision";
    public static final String WATER_BREATHING = "water_breathing";
    public static final String FIRE_RESISTANCE = "fire_resistance";
    public static final String LUCK = "luck";
    public static final String REGENERATION = "regeneration";

    private static final Map<String, List<String>> MOB_TRAITS = new LinkedHashMap<>();

    static {
        // ---- 被动生物系 · 农场四件套 ----
        MOB_TRAITS.put("minecraft:cow", List.of("cow_rumination"));
        MOB_TRAITS.put("minecraft:sheep", List.of("sheep_wool_regrowth"));
        MOB_TRAITS.put("minecraft:pig", List.of("pig_thick_hide"));
        MOB_TRAITS.put("minecraft:chicken", List.of("chicken_slow_fall"));

        // ---- 特殊农场生物 ----
        MOB_TRAITS.put("minecraft:goat", List.of("goat_charge"));
        MOB_TRAITS.put("minecraft:rabbit", List.of("rabbit_lethal"));
        MOB_TRAITS.put("minecraft:cat", List.of("cat_repellent"));
        MOB_TRAITS.put("minecraft:ocelot", List.of("cat_repellent"));
        MOB_TRAITS.put("minecraft:fox", List.of("fox_night"));
        MOB_TRAITS.put("minecraft:panda", List.of("panda_knockback"));
        MOB_TRAITS.put("minecraft:parrot", List.of("parrot_mimicry"));
        MOB_TRAITS.put("minecraft:turtle", List.of("turtle_shell"));
        MOB_TRAITS.put("minecraft:sniffer", List.of("sniffer_ancient"));
        MOB_TRAITS.put("minecraft:allay", List.of("allay_pickup"));

        // ---- 水生生物 ----
        MOB_TRAITS.put("minecraft:axolotl", List.of("axolotl_play_dead"));
        MOB_TRAITS.put("minecraft:dolphin", List.of("dolphin_streamline"));
        MOB_TRAITS.put("minecraft:pufferfish", List.of("pufferfish_spines"));
        MOB_TRAITS.put("minecraft:frog", List.of("frog_jump"));
        MOB_TRAITS.put("minecraft:glow_squid", List.of("glow_squid_bio"));

        // ---- 村民系 ----
        MOB_TRAITS.put("minecraft:villager", List.of("villager_herd"));

        // ---- 中立生物系 ----
        MOB_TRAITS.put("minecraft:enderman", List.of("enderman_endermorph"));
        MOB_TRAITS.put("minecraft:spider", List.of("spider_wall"));
        MOB_TRAITS.put("minecraft:cave_spider", List.of("cave_spider_venom"));
        MOB_TRAITS.put("minecraft:wolf", List.of("wolf_pack"));
        MOB_TRAITS.put("minecraft:bee", List.of("bee_resonance"));
        MOB_TRAITS.put("minecraft:llama", List.of("llama_spit"));
        MOB_TRAITS.put("minecraft:piglin", List.of("piglin_gold"));

        // ---- 敌对生物系 ----
        MOB_TRAITS.put("minecraft:zombie", List.of("zombie_photophobia"));
        MOB_TRAITS.put("minecraft:skeleton", List.of("skeleton_bone"));
        // 闪电苦力怕在原版没有独立实体 ID，作为苦力怕的第二条变种选项。
        MOB_TRAITS.put("minecraft:creeper", List.of("creeper_explosion", "charged_creeper_hyper"));
        MOB_TRAITS.put("minecraft:husk", List.of("husk_sand"));
        MOB_TRAITS.put("minecraft:drowned", List.of("drowned_aquatic"));
        MOB_TRAITS.put("minecraft:stray", List.of("stray_slow"));
        MOB_TRAITS.put("minecraft:wither_skeleton", List.of("wither_skeleton_lethal"));
        MOB_TRAITS.put("minecraft:witch", List.of("witch_resistance"));
        MOB_TRAITS.put("minecraft:magma_cube", List.of("magma_heat"));
        MOB_TRAITS.put("minecraft:phantom", List.of("phantom_insomnia"));
        MOB_TRAITS.put("minecraft:silverfish", List.of("silverfish_lurk"));
        MOB_TRAITS.put("minecraft:elder_guardian", List.of("elder_guardian_cripple"));
        MOB_TRAITS.put("minecraft:guardian", List.of("guardian_laser"));
        MOB_TRAITS.put("minecraft:evoker", List.of("evoker_vex"));
        MOB_TRAITS.put("minecraft:ravager", List.of("ravager_charge"));
        MOB_TRAITS.put("minecraft:ghast", List.of("ghast_fireball"));
        MOB_TRAITS.put("minecraft:blaze", List.of("blaze_heat"));
        MOB_TRAITS.put("minecraft:shulker", List.of("shulker_cold"));

        // ---- Boss 基因：单选项、占 2 槽 ----
        MOB_TRAITS.put("minecraft:ender_dragon", List.of("ender_dragon_breath"));
        MOB_TRAITS.put("minecraft:wither", List.of("wither_touch"));
        MOB_TRAITS.put("minecraft:warden", List.of("warden_sonic"));
    }

    private GeneTraitRules() {
    }

    /**
     * 基因提取器给玩家的选项。
     *
     * <p>文档未列出的生物提供「通用遗传片段」作为灰模兜底（再生与幸运），
     * 保证击杀任意生物都有可用产物；文档列出的生物严格只给该生物的技能。
     */
    public static List<String> options(String sourceId) {
        List<String> traits = MOB_TRAITS.get(sourceId == null ? "" : sourceId);
        return traits == null ? List.of(REGENERATION, LUCK) : traits;
    }

    /** 该生物是否在文档技能清单中有明确映射。 */
    public static boolean hasDocumentedTraits(String sourceId) {
        return sourceId != null && MOB_TRAITS.containsKey(sourceId);
    }

    /** 建议技能名，委托给效果规则表。 */
    public static String label(String traitId) {
        return GeneEffectRules.label(traitId);
    }

    /** 兼容旧调用：非药水技能返回 minecraft:luck 作为占位映射。 */
    public static String effectName(String traitId) {
        GeneEffectRules.Spec spec = GeneEffectRules.spec(traitId);
        return spec == null || spec.kind() != GeneEffectRules.Kind.POTION
                ? "minecraft:luck" : spec.id();
    }

    public static boolean validTrait(String traitId) {
        return GeneEffectRules.isKnown(traitId);
    }
}
