package com.bioforge;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 生物来源 → 可提取基因性状的纯规则表，不依赖 Minecraft API，便于 CI 自检。
 *
 * <p>基因片段共用一张贴图，具体性状由 {@code gene_trait} 数据组件标记；
 * 性状对应的永久效果由 {@link GeneEffectRules} 定义，这里只负责提取选项与标签。
 */
public final class GeneTraitRules {
    // 旧性状常量保留，供旧存档读取。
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
        // 被动生物系：农场四件套与特殊农场生物。
        MOB_TRAITS.put("minecraft:cow", List.of("cow_rumination", "pig_thick_hide"));
        MOB_TRAITS.put("minecraft:sheep", List.of("sheep_wool_regrowth", "resistance"));
        MOB_TRAITS.put("minecraft:pig", List.of("pig_thick_hide", "luck"));
        MOB_TRAITS.put("minecraft:chicken", List.of("chicken_slow_fall", "speed"));
        MOB_TRAITS.put("minecraft:goat", List.of("goat_charge", "resistance"));
        MOB_TRAITS.put("minecraft:rabbit", List.of("rabbit_lethal", "speed"));
        MOB_TRAITS.put("minecraft:cat", List.of("cat_repellent", "night_vision"));
        MOB_TRAITS.put("minecraft:ocelot", List.of("cat_repellent", "night_vision"));
        MOB_TRAITS.put("minecraft:fox", List.of("fox_night", "night_vision"));
        MOB_TRAITS.put("minecraft:panda", List.of("panda_knockback", "regeneration"));
        MOB_TRAITS.put("minecraft:parrot", List.of("parrot_mimicry", "jump_boost"));
        MOB_TRAITS.put("minecraft:turtle", List.of("turtle_shell", "water_breathing"));
        MOB_TRAITS.put("minecraft:sniffer", List.of("sniffer_ancient", "luck"));
        MOB_TRAITS.put("minecraft:allay", List.of("allay_pickup", "bioluminescent"));

        // 水生生物。
        MOB_TRAITS.put("minecraft:axolotl", List.of("axolotl_play_dead", "regeneration"));
        MOB_TRAITS.put("minecraft:dolphin", List.of("dolphin_streamline", "water_breathing"));
        MOB_TRAITS.put("minecraft:pufferfish", List.of("pufferfish_spines", "water_breathing"));
        MOB_TRAITS.put("minecraft:frog", List.of("frog_jump", "water_breathing"));
        MOB_TRAITS.put("minecraft:glow_squid", List.of("glow_squid_bio", "water_breathing"));
        MOB_TRAITS.put("minecraft:squid", List.of("water_breathing", "night_vision"));

        // 村民系。
        MOB_TRAITS.put("minecraft:villager", List.of("villager_herd", "regeneration"));

        // 中立生物系。
        MOB_TRAITS.put("minecraft:enderman", List.of("enderman_endermorph", "night_vision"));
        MOB_TRAITS.put("minecraft:spider", List.of("spider_wall", "night_vision"));
        MOB_TRAITS.put("minecraft:cave_spider", List.of("cave_spider_venom", "spider_wall"));
        MOB_TRAITS.put("minecraft:wolf", List.of("wolf_pack", "speed"));
        MOB_TRAITS.put("minecraft:bee", List.of("bee_resonance", "speed"));
        MOB_TRAITS.put("minecraft:llama", List.of("llama_spit", "resistance"));
        MOB_TRAITS.put("minecraft:piglin", List.of("piglin_gold", "strength"));
        MOB_TRAITS.put("minecraft:horse", List.of("speed", "jump_boost"));
        MOB_TRAITS.put("minecraft:bat", List.of("night_vision", "slow_falling"));

        // 敌对生物系。
        MOB_TRAITS.put("minecraft:zombie", List.of("zombie_photophobia", "strength"));
        MOB_TRAITS.put("minecraft:skeleton", List.of("skeleton_bone", "strength"));
        MOB_TRAITS.put("minecraft:creeper", List.of("creeper_explosion", "resistance"));
        MOB_TRAITS.put("minecraft:husk", List.of("husk_sand", "resistance"));
        MOB_TRAITS.put("minecraft:drowned", List.of("drowned_aquatic", "strength"));
        MOB_TRAITS.put("minecraft:stray", List.of("stray_slow", "strength"));
        MOB_TRAITS.put("minecraft:wither_skeleton", List.of("wither_skeleton_lethal", "strength"));
        MOB_TRAITS.put("minecraft:witch", List.of("witch_resistance", "regeneration"));
        MOB_TRAITS.put("minecraft:magma_cube", List.of("magma_heat", "strength"));
        MOB_TRAITS.put("minecraft:phantom", List.of("phantom_insomnia", "slow_falling"));
        MOB_TRAITS.put("minecraft:silverfish", List.of("silverfish_lurk", "resistance"));
        MOB_TRAITS.put("minecraft:elder_guardian", List.of("elder_guardian_cripple", "resistance"));
        MOB_TRAITS.put("minecraft:guardian", List.of("guardian_laser", "resistance"));
        MOB_TRAITS.put("minecraft:evoker", List.of("evoker_vex", "strength"));
        MOB_TRAITS.put("minecraft:ravager", List.of("ravager_charge", "strength"));
        MOB_TRAITS.put("minecraft:ghast", List.of("ghast_fireball", "slow_falling"));
        MOB_TRAITS.put("minecraft:blaze", List.of("blaze_heat", "strength"));
        MOB_TRAITS.put("minecraft:shulker", List.of("shulker_cold", "resistance"));

        // Boss 基因：单选项、占 2 槽，序列解析前置条件属于后续阶段。
        MOB_TRAITS.put("minecraft:ender_dragon", List.of("ender_dragon_breath"));
        MOB_TRAITS.put("minecraft:wither", List.of("wither_touch"));
        MOB_TRAITS.put("minecraft:warden", List.of("warden_sonic"));
    }

    private GeneTraitRules() {
    }

    /** 基因提取器给玩家的选项；未知生物提供两项通用性状，保证任何击杀都有产物。 */
    public static List<String> options(String sourceId) {
        List<String> traits = MOB_TRAITS.get(sourceId == null ? "" : sourceId);
        return traits == null ? List.of(REGENERATION, LUCK) : traits;
    }

    public static String label(String traitId) {
        return GeneEffectRules.label(traitId);
    }

    /** 兼容旧调用：现在返回效果规则表中的主效果 ID。 */
    public static String effectName(String traitId) {
        GeneEffectRules.Spec spec = GeneEffectRules.spec(traitId);
        return spec == null || spec.kind() != GeneEffectRules.Kind.POTION
                ? "minecraft:luck" : spec.id();
    }

    public static boolean validTrait(String traitId) {
        return GeneEffectRules.isKnown(traitId);
    }
}
