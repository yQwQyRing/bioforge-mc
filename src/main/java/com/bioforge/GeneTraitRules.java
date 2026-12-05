package com.bioforge;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 生物来源 → 可提取基因性状的纯规则表，不依赖 Minecraft API，便于 CI 自检。
 *
 * <p>基因片段共用一张贴图，具体性状由 {@code bioforge:gene_trait} 数据组件标记；
 * 这里同时提供 tooltip 用的中文标签与右键使用时对应的药水效果名。
 */
public final class GeneTraitRules {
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

    private static final Map<String, String> LABELS = Map.ofEntries(
            Map.entry(JUMP, "跳跃提升"),
            Map.entry(SPEED, "速度"),
            Map.entry(STRENGTH, "力量"),
            Map.entry(RESISTANCE, "抗性提升"),
            Map.entry(SLOW_FALLING, "缓降"),
            Map.entry(NIGHT_VISION, "夜视"),
            Map.entry(WATER_BREATHING, "水下呼吸"),
            Map.entry(FIRE_RESISTANCE, "防火"),
            Map.entry(LUCK, "幸运"),
            Map.entry(REGENERATION, "生命恢复"));

    private static final Map<String, String> EFFECTS = Map.ofEntries(
            Map.entry(JUMP, "minecraft:jump_boost"),
            Map.entry(SPEED, "minecraft:speed"),
            Map.entry(STRENGTH, "minecraft:strength"),
            Map.entry(RESISTANCE, "minecraft:resistance"),
            Map.entry(SLOW_FALLING, "minecraft:slow_falling"),
            Map.entry(NIGHT_VISION, "minecraft:night_vision"),
            Map.entry(WATER_BREATHING, "minecraft:water_breathing"),
            Map.entry(FIRE_RESISTANCE, "minecraft:fire_resistance"),
            Map.entry(LUCK, "minecraft:luck"),
            Map.entry(REGENERATION, "minecraft:regeneration"));

    private static final Map<String, List<String>> MOB_TRAITS = new LinkedHashMap<>();
    static {
        MOB_TRAITS.put("minecraft:frog", List.of(JUMP, WATER_BREATHING));
        MOB_TRAITS.put("minecraft:rabbit", List.of(JUMP, SPEED));
        MOB_TRAITS.put("minecraft:horse", List.of(SPEED, JUMP));
        MOB_TRAITS.put("minecraft:cow", List.of(RESISTANCE, REGENERATION));
        MOB_TRAITS.put("minecraft:pig", List.of(SPEED, LUCK));
        MOB_TRAITS.put("minecraft:sheep", List.of(RESISTANCE, SLOW_FALLING));
        MOB_TRAITS.put("minecraft:chicken", List.of(SLOW_FALLING, SPEED));
        MOB_TRAITS.put("minecraft:wolf", List.of(STRENGTH, SPEED));
        MOB_TRAITS.put("minecraft:cat", List.of(NIGHT_VISION, LUCK));
        MOB_TRAITS.put("minecraft:fox", List.of(SPEED, NIGHT_VISION));
        MOB_TRAITS.put("minecraft:spider", List.of(SPEED, NIGHT_VISION));
        MOB_TRAITS.put("minecraft:zombie", List.of(STRENGTH, RESISTANCE));
        MOB_TRAITS.put("minecraft:skeleton", List.of(STRENGTH, SPEED));
        MOB_TRAITS.put("minecraft:creeper", List.of(RESISTANCE, FIRE_RESISTANCE));
        MOB_TRAITS.put("minecraft:enderman", List.of(NIGHT_VISION, SPEED));
        MOB_TRAITS.put("minecraft:squid", List.of(WATER_BREATHING, NIGHT_VISION));
        MOB_TRAITS.put("minecraft:dolphin", List.of(WATER_BREATHING, SPEED));
        MOB_TRAITS.put("minecraft:bat", List.of(NIGHT_VISION, SLOW_FALLING));
        MOB_TRAITS.put("minecraft:blaze", List.of(FIRE_RESISTANCE, STRENGTH));
    }

    private GeneTraitRules() {
    }

    /** 基因提取器给玩家的选项；未知生物提供两项通用性状，保证任何击杀都有产物。 */
    public static List<String> options(String sourceId) {
        List<String> traits = MOB_TRAITS.get(sourceId == null ? "" : sourceId);
        return traits == null ? List.of(REGENERATION, LUCK) : traits;
    }

    public static String label(String traitId) {
        return LABELS.getOrDefault(traitId, traitId);
    }

    public static String effectName(String traitId) {
        return EFFECTS.getOrDefault(traitId, "minecraft:luck");
    }

    public static boolean validTrait(String traitId) {
        return LABELS.containsKey(traitId);
    }
}
