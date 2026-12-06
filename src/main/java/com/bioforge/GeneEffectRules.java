package com.bioforge;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 基因片段效果规则表（纯 Java，不依赖 Minecraft）。
 *
 * <p>依据《基因移植三层结构》文档整理，共 48 项技能。每条技能同时记录：
 * 建议技能名（label）、技能效果描述（description）、文档分类（mode）、
 * 实现机制（kind）、机制标识（id）与主动技能冷却（cooldown）。
 *
 * <p>模式：PASSIVE（被动，永久生效）、ACTIVE（主动，按技能键触发并冷却）、
 * TRIGGERED（触发式，满足条件自动触发）。实现机制：POTION（原版药水）、
 * ATTRIBUTE（原版属性）、TRIGGER（事件驱动被动/触发）、SKILL（主动技能码）、
 * NONE（保留标签但无游戏效果，如声学拟态）。
 *
 * <p>此表供 GeneEffects / ActiveSkillEffects 与 CI 自检共用；改表后必须同步自检期望。
 */
public final class GeneEffectRules {
    private GeneEffectRules() {
    }

    /** 文档对技能的三种分类。 */
    public enum Mode { PASSIVE, ACTIVE, TRIGGERED }

    /** 游戏内实现机制。 */
    public enum Kind { POTION, ATTRIBUTE, TRIGGER, SKILL, NONE }

    /**
     * 效果规格。
     *
     * @param label       建议技能名（中文，已通过审核）
     * @param description 技能效果描述（中文，写入基因片段 tooltip）
     * @param mode        文档分类
     * @param kind        实现机制
     * @param id          药水 ID / 属性 ID / 触发码 / 技能码
     * @param value       触发式或技能数值
     * @param amplifier   药水等级（从 0 起）
     * @param cooldown    主动技能冷却秒数，0 表示无
     * @param slots       占用基因槽数，Boss 为 2
     */
    public record Spec(String label, String description, Mode mode, Kind kind, String id,
                       double value, int amplifier, int cooldown, int slots) {
        /** 供游戏端判断是否为主动技能。 */
        public boolean isActive() {
            return kind == Kind.SKILL;
        }
    }

    private static final Map<String, Spec> SPECS = new LinkedHashMap<>();

    private static void potion(String trait, String label, String desc, String effect, int amplifier) {
        SPECS.put(trait, new Spec(label, desc, Mode.PASSIVE, Kind.POTION,
                effect, 0D, amplifier, 0, 1));
    }

    private static void attribute(String trait, String label, String desc, String attr, double amount) {
        SPECS.put(trait, new Spec(label, desc, Mode.PASSIVE, Kind.ATTRIBUTE,
                attr, amount, 0, 0, 1));
    }

    /** 被动但由事件/条件持续驱动（反刍、夜行、水中加速等）。 */
    private static void passive(String trait, String label, String desc, String code, double value) {
        SPECS.put(trait, new Spec(label, desc, Mode.PASSIVE, Kind.TRIGGER,
                code, value, 0, 0, 1));
    }

    /** 触发式：满足条件自动触发一次（致命保命、棘刺反伤等）。 */
    private static void triggered(String trait, String label, String desc, String code, double value) {
        SPECS.put(trait, new Spec(label, desc, Mode.TRIGGERED, Kind.TRIGGER,
                code, value, 0, 0, 1));
    }

    /** 主动技能：按技能键释放，带冷却。 */
    private static void skill(String trait, String label, String desc, String code, int cooldown) {
        SPECS.put(trait, new Spec(label, desc, Mode.ACTIVE, Kind.SKILL,
                code, 0D, 0, cooldown, 1));
    }

    /** Boss 主动技能：占 2 槽。 */
    private static void bossSkill(String trait, String label, String desc, String code, int cooldown) {
        SPECS.put(trait, new Spec(label, desc, Mode.ACTIVE, Kind.SKILL,
                code, 0D, 0, cooldown, 2));
    }

    static {
        // ---- 被动生物系 · 农场四件套 ----
        passive("cow_rumination", "反刍代谢", "饥饿值消耗降低 30%", "HUNGER_SLOW", 0.7D);
        triggered("sheep_wool_regrowth", "草饲再生", "站在草方块上静止 5 秒后，生命值快速恢复", "GRASS_REGEN", 1D);
        triggered("pig_thick_hide", "角质厚皮", "获得 4 颗金心伤害吸收；脱战 10 秒后消耗饱食度自动恢复", "ABSORPTION_SHIELD", 4D);
        skill("chicken_slow_fall", "羽翼缓降", "按技能键获得缓降效果，可安全落地", "SLOW_FALL", 8);

        // ---- 特殊农场生物 ----
        skill("goat_charge", "羊角冲撞", "向前猛冲，造成 6 点范围伤害并击退（冷却 8 秒）", "CHARGE", 8);
        triggered("rabbit_lethal", "兔遁保命", "受到致命伤害时以 3 点血量存活一次（每 10 分钟一次）", "LETHAL_SURVIVAL", 3D);
        passive("cat_repellent", "驱避信息素", "苦力怕、幻翼、蠹虫在 8 格内不会主动靠近你", "REPELLENT", 8D);
        passive("fox_night", "夜行本能", "夜间移动速度 +20%", "NIGHT_SPEED", 0.2D);
        attribute("panda_knockback", "霸体", "给予击退抗性", "knockback_resistance", 0.6D);
        skill("parrot_mimicry", "声学拟态", "按技能键播放附近生物的叫声（无实际战斗用途）", "MIMICRY", 5);
        skill("turtle_shell", "甲壳防御", "按技能键获得抗性 IV 与缓慢 V", "SHELL", 30);
        passive("sniffer_ancient", "古源嗅探", "获得夜视，便于发现地下古代结构与病原体样本", "ANCIENT_SNIFF", 1D);
        triggered("allay_pickup", "灵巧拾取", "半径 6 格内掉落物自动吸附", "AUTO_PICKUP", 6D);

        // ---- 水生生物 ----
        triggered("axolotl_play_dead", "假死免疫", "血量低于 30% 时假死 3 秒，期间敌对生物失去锁定且免疫伤害", "PLAY_DEAD", 0.3D);
        passive("dolphin_streamline", "流线适应", "水中移动速度 +60%", "WATER_SPEED", 0.6D);
        triggered("pufferfish_spines", "棘刺反噬", "被近战攻击时反弹 80% 伤害", "THORNS", 0.8D);
        potion("frog_jump", "蛙跳强化", "给予跳跃提升 II", "minecraft:jump_boost", 1);
        potion("glow_squid_bio", "生物荧光", "永久发光效果", "minecraft:glowing", 0);

        // ---- 村民系 ----
        passive("villager_herd", "群体免疫", "附近每有 1 个未感染村民，感染进度减速 5%（待感染系统接入）", "HERD_IMMUNITY", 0.05D);

        // ---- 中立生物系 ----
        skill("enderman_endermorph", "末影瞬移", "按技能键短距瞬移 16 格；被投掷物攻击时 15% 概率自动躲避", "BLINK", 20);
        passive("spider_wall", "攀壁足", "贴住任意垂直墙面，朝墙按住前进键（W）像爬梯子一样缓慢向上攀爬，松开则悬挂不下滑", "WALL_CLIMB", 1D);
        triggered("cave_spider_venom", "毒腺注射", "近战攻击附加 3 秒中毒效果", "POISON_ATTACK", 3D);
        skill("wolf_pack", "狼群号令", "召唤 3 只已驯服的狼与你战斗，自动攻击附近敌对生物 60 秒（冷却 3 分钟）", "SUMMON_WOLF", 180);
        skill("bee_resonance", "蜂群共鸣", "获得生命恢复；召唤 3 只蜜蜂自动攻击附近敌对生物（冷却 30 秒）", "SUMMON_BEES", 30);
        triggered("llama_spit", "唾沫反击", "被近战攻击时 30% 概率吐唾沫造成范围伤害", "SPIT", 0.3D);
        triggered("piglin_gold", "寻金者", "挖掘金矿时额外掉落粗金", "GOLD_FORTUNE", 1D);

        // ---- 敌对生物系 ----
        passive("zombie_photophobia", "日光灼伤", "阳光下每秒受到 1 点伤害（佩戴头盔可抵消）", "SUNBURN", 1D);
        triggered("skeleton_bone", "骨粉催化", "空手 Shift 右键作物、树苗等可生长方块，立即推进一个生长阶段（带骨粉粒子）", "BONE_GROW", 1D);
        skill("creeper_explosion", "孢子自爆", "按技能键在周围触发爆炸（不破坏方块，冷却 10 秒）", "EXPLOSION", 10);

        // ---- 变种体系 ----
        passive("husk_sand", "沙行适应", "站在沙子上时移动速度 +20%", "SAND_SPEED", 0.2D);
        passive("drowned_aquatic", "深水适应", "水下自由呼吸，水中攻击 +3", "WATER_ATTACK", 3D);
        triggered("stray_slow", "迟缓箭矢", "箭矢命中时附加迟缓效果", "SLOW_ARROW", 3D);
        triggered("wither_skeleton_lethal", "凋零侵染", "近战攻击附加凋零效果", "WITHER_ATTACK", 4D);
        skill("charged_creeper_hyper", "过载自爆", "按技能键触发更大范围的自爆（冷却 20 秒）", "EXPLOSION_BIG", 20);

        // ---- 特殊机制敌对生物 ----
        passive("witch_resistance", "耐药体质", "负面药水效果持续时间 -50%", "DRUG_RESIST", 0.5D);
        potion("magma_heat", "熔岩耐受", "免疫火焰与岩浆伤害", "minecraft:fire_resistance", 0);
        passive("phantom_insomnia", "失眠亢奋", "每个未睡眠游戏日攻击 +1、速度 +5%（最多 5 层），睡眠后清空", "INSOMNIA", 1D);
        triggered("silverfish_lurk", "潜伏隐身", "静止不动 3 秒后获得 10 秒隐身", "LURK_INVISIBLE", 3D);
        triggered("elder_guardian_cripple", "致残打击", "攻击使目标获得 5 秒挖掘疲劳 III", "DIG_SLOW_ATTACK", 5D);
        skill("guardian_laser", "聚焦激光", "按技能键发射穿透护甲的聚焦激光（冷却 15 秒）", "LASER", 15);

        // ---- 袭击者 ----
        skill("evoker_vex", "恼鬼召唤", "召唤 4 只发光友方恼鬼作战，不会攻击玩家，自动攻击附近敌对生物并存活 60 秒（冷却 5 分钟）", "SUMMON_VEX", 300);
        skill("ravager_charge", "冲锋破坏", "按技能键冲锋并击飞前方目标（冷却 12 秒）", "CHARGE_KNOCKBACK", 12);

        // ---- 下界 / 末地 ----
        skill("ghast_fireball", "恶魂火球", "按技能键发射一枚缓慢飞行的火球（冷却 12 秒）", "FIREBALL", 12);
        passive("blaze_heat", "高温适应", "免疫火焰，近战攻击附加燃烧", "FIRE_ATTACK", 4D);
        skill("shulker_cold", "悬浮封存", "按技能键使视线内目标漂浮 5 秒（冷却 20 秒）", "LEVITATE", 20);

        // ---- Boss 基因（占 2 槽） ----
        bossSkill("ender_dragon_breath", "龙息领域", "脚下释放持续 15 秒的龙息云，并由末影水晶持续回血（冷却 3 分钟）", "DRAGON_BREATH", 180);
        bossSkill("wither_touch", "凋零之触", "攻击附加凋零，可发射凋零头；半血进入突变态（冷却 30 秒）", "WITHER_HEAD", 30);
        bossSkill("warden_sonic", "音波震荡", "发射无视护甲的音波并使命中的生物失明（冷却 40 秒）", "SONIC", 40);

        // ---- 旧灰模性状：兼容旧存档，效果保持原样 ----
        potion("yield_up", "增产", "旧式性状：幸运提升", "minecraft:luck", 1);
        potion("bioluminescent", "生物发光", "旧式性状：永久发光", "minecraft:glowing", 0);
        potion("stress_tolerant", "抗逆", "旧式性状：抗性提升", "minecraft:resistance", 0);
        potion("jump_boost", "跳跃提升", "旧式性状：跳跃提升", "minecraft:jump_boost", 1);
        potion("slow_falling", "缓降", "旧式性状：缓降", "minecraft:slow_falling", 0);
        potion("strength", "力量", "通用性状：力量", "minecraft:strength", 0);
        potion("resistance", "抗性提升", "通用性状：抗性提升", "minecraft:resistance", 0);
        potion("night_vision", "夜视", "通用性状：夜视", "minecraft:night_vision", 0);
        potion("water_breathing", "水下呼吸", "通用性状：水下呼吸", "minecraft:water_breathing", 0);
        potion("fire_resistance", "防火", "通用性状：防火", "minecraft:fire_resistance", 0);
        potion("luck", "幸运", "通用性状：幸运", "minecraft:luck", 1);
        potion("regeneration", "生命恢复", "通用性状：生命恢复", "minecraft:regeneration", 0);
        potion("speed", "速度", "通用性状：速度", "minecraft:speed", 0);
    }

    public static Spec spec(String trait) {
        return trait == null ? null : SPECS.get(trait);
    }

    public static boolean isKnown(String trait) {
        return SPECS.containsKey(trait);
    }

    /** 建议技能名（已通过用户审核）。 */
    public static String label(String trait) {
        Spec spec = spec(trait);
        return spec == null ? trait : spec.label();
    }

    /** 技能效果描述，写入基因片段 tooltip。 */
    public static String description(String trait) {
        Spec spec = spec(trait);
        return spec == null ? "" : spec.description();
    }

    /** 文档分类的中文展示名。 */
    public static String modeLabel(String trait) {
        Spec spec = spec(trait);
        if (spec == null) return "";
        return switch (spec.mode()) {
            case PASSIVE -> "被动 · 永久生效";
            case ACTIVE -> "主动 · 按技能键释放";
            case TRIGGERED -> "触发式 · 条件自动";
        };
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

    /** 所有主动技能（kind=SKILL），供按键触发遍历。 */
    public static List<String> activeSkills() {
        List<String> ids = new ArrayList<>();
        for (Map.Entry<String, Spec> entry : SPECS.entrySet()) {
            if (entry.getValue().kind() == Kind.SKILL) ids.add(entry.getKey());
        }
        return ids;
    }

    public static List<String> allTraits() {
        return List.copyOf(SPECS.keySet());
    }
}
