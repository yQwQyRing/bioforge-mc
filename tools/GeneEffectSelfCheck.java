import java.util.List;

import com.bioforge.ClimbRules;
import com.bioforge.ConstitutionRules;
import com.bioforge.GeneEffectRules;
import com.bioforge.GeneTraitRules;
import com.bioforge.SkillSlotRules;
import com.bioforge.SummonTargetRules;

/** 基因效果规则自检：文档性状必须可提取、可表达，且负荷约束生效。 */
public final class GeneEffectSelfCheck {
    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    public static void main(String[] args) {
        List<String> traits = GeneEffectRules.allTraits();
        require(traits.size() >= 60, "文档效果条目过少: " + traits.size());
        for (String trait : traits) {
            GeneEffectRules.Spec spec = GeneEffectRules.spec(trait);
            require(spec != null && !spec.label().isEmpty(), "性状缺少中文标签: " + trait);
            require(spec.kind() != null, "性状缺少效果类型: " + trait);
            require(!spec.description().isEmpty(), "技能缺少效果描述: " + trait);
            require(!GeneEffectRules.modeLabel(trait).isEmpty(), "技能缺少类型标注: " + trait);
            if (spec.kind() == GeneEffectRules.Kind.POTION) {
                require(spec.id().startsWith("minecraft:"), "药水效果 ID 非法: " + trait);
            }
            if (spec.kind() == GeneEffectRules.Kind.ATTRIBUTE) {
                require(spec.value() != 0D, "属性效果数值为零: " + trait);
            }
            if (spec.kind() == GeneEffectRules.Kind.SKILL) {
                require(spec.cooldown() > 0, "主动技能缺少冷却: " + trait);
                require(!spec.id().isEmpty(), "主动技能缺少技能码: " + trait);
            }
        }

        // 文档关键样例：牛反刍、羊体表再生、青蛙跳跃、末影龙 Boss 占 2 槽。
        require(GeneEffectRules.spec("cow_rumination").id().equals("HUNGER_SLOW"),
                "牛的反刍代谢未接入");
        require(GeneEffectRules.spec("sheep_wool_regrowth").id().equals("GRASS_REGEN"),
                "羊的草饲再生未接入");
        require(GeneEffectRules.spec("frog_jump").id().equals("minecraft:jump_boost"),
                "青蛙跳跃效果错误");
        require(GeneEffectRules.slotCost("warden_sonic") == 2, "Boss 基因应占 2 槽");

        // 审核通过的技能改名必须生效。
        require(GeneEffectRules.label("skeleton_bone").equals("骨粉催化"), "骷髅改名未生效");
        require(GeneEffectRules.label("wither_skeleton_lethal").equals("凋零侵染"), "凋灵骷髅改名未生效");
        require(GeneEffectRules.label("charged_creeper_hyper").equals("过载自爆"), "闪电苦力怕改名未生效");
        require(GeneEffectRules.label("evoker_vex").equals("恼鬼召唤"), "唤魔者改名未生效");
        require(GeneEffectRules.label("rabbit_lethal").equals("兔遁保命"), "兔子改名未生效");
        require(GeneEffectRules.label("shulker_cold").equals("悬浮封存"), "潜影贝改名未生效");

        // 主动技能必须真实接入（Kind.SKILL），不再用不相干药水近似。
        require(GeneEffectRules.spec("creeper_explosion").kind() == GeneEffectRules.Kind.SKILL,
                "自爆仍是药水近似");
        require(GeneEffectRules.spec("guardian_laser").kind() == GeneEffectRules.Kind.SKILL,
                "聚焦激光仍是药水近似");
        require(GeneEffectRules.spec("ghast_fireball").kind() == GeneEffectRules.Kind.SKILL,
                "火球仍是药水近似");
        require(GeneEffectRules.spec("enderman_endermorph").id().equals("BLINK"),
                "末影瞬移技能码错误");
        require(GeneEffectRules.activeSkills().size() >= 14, "主动技能数量不足: "
                + GeneEffectRules.activeSkills().size());

        // 攀壁足必须是真实贴墙攀爬（TRIGGER/WALL_CLIMB），不得退化成跳跃提升药水。
        GeneEffectRules.Spec wall = GeneEffectRules.spec("spider_wall");
        require(wall.kind() == GeneEffectRules.Kind.TRIGGER && wall.id().equals("WALL_CLIMB"),
                "攀壁足仍是药水近似");
        require(!wall.id().startsWith("minecraft:"), "攀壁足不应使用原版药水 ID");
        require(GeneEffectRules.description("spider_wall").contains("垂直墙面"),
                "攀壁足描述未说明真实攀爬");
        require(ClimbRules.verticalSpeed(ClimbRules.Mode.CLIMB) == ClimbRules.CLIMB_UP_SPEED
                        && ClimbRules.CLIMB_UP_SPEED > 0D,
                "按住前进未向上攀爬");
        require(ClimbRules.verticalSpeed(ClimbRules.Mode.HANG) == 0D
                        && ClimbRules.CLIMB_HANG_SPEED == 0D,
                "松手未挂墙（垂直速度应归零，不下滑落）");
        require(ClimbRules.resolve(false, true, true, false) == ClimbRules.Mode.NONE,
                "没有攀壁足却能攀爬");
        require(ClimbRules.resolve(true, false, true, false) == ClimbRules.Mode.NONE,
                "没贴墙却能攀爬");
        require(ClimbRules.resolve(true, true, false, false) == ClimbRules.Mode.HANG,
                "离墙松手应悬挂而不是离墙");
        require(ClimbRules.resolve(true, true, true, false) == ClimbRules.Mode.CLIMB,
                "按住前进应向上攀爬");
        require(ClimbRules.resolve(true, true, true, true) == ClimbRules.Mode.CLIMB,
                "站在地面按住前进也应能起攀");
        require(ClimbRules.resolve(true, true, false, true) == ClimbRules.Mode.NONE,
                "站在地面贴墙不应悬挂（否则地面被挖掉会悬空）");
        require(ClimbRules.suppressesGravity(ClimbRules.Mode.CLIMB)
                        && ClimbRules.suppressesGravity(ClimbRules.Mode.HANG)
                        && !ClimbRules.suppressesGravity(ClimbRules.Mode.NONE),
                "攀爬/悬挂必须关闭重力，否则会被原版重力拉下墙");
        require(ClimbRules.clearsFallDistance(ClimbRules.Mode.CLIMB)
                        && ClimbRules.clearsFallDistance(ClimbRules.Mode.HANG)
                        && !ClimbRules.clearsFallDistance(ClimbRules.Mode.NONE),
                "攀爬时下落距离清零规则错误");
        require(ClimbRules.modeId(ClimbRules.Mode.NONE) == 0
                        && ClimbRules.modeId(ClimbRules.Mode.HANG) == 1
                        && ClimbRules.modeId(ClimbRules.Mode.CLIMB) == 2,
                "攀爬状态编号错误");
        for (ClimbRules.Mode mode : ClimbRules.Mode.values()) {
            require(ClimbRules.modeById(ClimbRules.modeId(mode)) == mode,
                    "攀爬状态编号往返不一致: " + mode);
        }
        require(ClimbRules.modeById(99) == ClimbRules.Mode.NONE, "非法攀爬编号应按离墙处理");

        // 骨粉催化必须保留可催熟触发码，由事件用原版骨粉机制实现。
        GeneEffectRules.Spec bone = GeneEffectRules.spec("skeleton_bone");
        require(bone.kind() == GeneEffectRules.Kind.TRIGGER && bone.id().equals("BONE_GROW"),
                "骨粉催化触发码缺失");
        require(GeneEffectRules.description("skeleton_bone").contains("Shift"),
                "骨粉催化描述未说明 Shift 右键");

        // 关键：每个槽位一个独立按键（默认数字键 1~7，第 7 键对应隐藏槽）。
        require(SkillSlotRules.SLOT_COUNT == 7, "槽位按键数不是 7（6 普通 + 1 隐藏）");
        require(SkillSlotRules.defaultKey(0) == 49 && SkillSlotRules.defaultKey(5) == 54
                        && SkillSlotRules.defaultKey(6) == 55,
                "槽位默认键位不是数字键 1~7");
        for (int i = 0; i < SkillSlotRules.SLOT_COUNT; i++) {
            require(SkillSlotRules.validSlot(i), "合法槽位被判非法: " + i);
            require(SkillSlotRules.defaultKey(i) == 49 + i, "槽位键位不连续: " + i);
            require(SkillSlotRules.keyName(i).equals("key.bioforge.slot." + (i + 1)),
                    "槽位语言键错误: " + i);
        }
        require(!SkillSlotRules.validSlot(-1) && !SkillSlotRules.validSlot(7),
                "非法槽位未被拦截");

        // 召唤类技能：恼鬼不再攻击玩家，三类召唤物都要主动仇恨附近敌对生物。
        require(SummonTargetRules.isSummonSkill("SUMMON_WOLF")
                        && SummonTargetRules.isSummonSkill("SUMMON_BEES")
                        && SummonTargetRules.isSummonSkill("SUMMON_VEX")
                        && !SummonTargetRules.isSummonSkill("FIREBALL"),
                "召唤技能识别错误");
        require(SummonTargetRules.HOSTILE_RANGE == 16.0D
                        && SummonTargetRules.RETARGET_INTERVAL_TICKS == 10,
                "召唤物索敌参数错误");
        require(SummonTargetRules.ALLY_POLICY.equals("players_and_caster"),
                "恼鬼友方策略错误");
        require(SummonTargetRules.HOSTILE_POLICY.equals("minecraft:Enemy"),
                "敌对生物判定策略错误");
        require(!SummonTargetRules.needsTarget(true, true)
                        && SummonTargetRules.needsTarget(false, false)
                        && SummonTargetRules.needsTarget(true, false),
                "召唤物重索敌条件错误");
        for (String trait : new String[]{"wolf_pack", "bee_resonance", "evoker_vex"}) {
            require(GeneEffectRules.description(trait).contains("敌对生物"),
                    "召唤技能未说明仇恨敌对生物: " + trait);
        }
        require(GeneEffectRules.description("evoker_vex").contains("不会攻击玩家"),
                "恼鬼技能未说明不会攻击玩家");
        require(GeneEffectRules.description("evoker_vex").contains("4 只")
                        && GeneEffectRules.description("evoker_vex").contains("60 秒")
                        && GeneEffectRules.description("evoker_vex").contains("发光"),
                "恼鬼召唤未描述 4 只 / 60 秒 / 发光");
        require(SummonTargetRules.VEX_COUNT == 4 && SummonTargetRules.VEX_LIFETICKS == 1200
                        && SummonTargetRules.SUMMON_GLOWING,
                "恼鬼数量/时长/发光规则错误");

        // 提取器给出的每个选项都必须有对应效果，否则玩家会得到无效片段。
        String[] sources = {"minecraft:cow", "minecraft:frog", "minecraft:rabbit",
                "minecraft:cat", "minecraft:enderman", "minecraft:creeper",
                "minecraft:blaze", "minecraft:warden", "minecraft:unknown_mob"};
        for (String source : sources) {
            for (String trait : GeneTraitRules.options(source)) {
                require(GeneEffectRules.isKnown(trait), "提取选项无效果规则: " + source + " -> " + trait);
            }
        }
        require(GeneTraitRules.options("minecraft:frog").contains("frog_jump"),
                "提取器未列出青蛙跳跃");
        require(GeneTraitRules.options("minecraft:warden").size() == 1,
                "Boss 只应提供一个提取选项");

        // 问题3回归：每种生物只提供文档技能，不得再硬塞通用增益。
        require(GeneTraitRules.options("minecraft:chicken").equals(List.of("chicken_slow_fall")),
                "鸡仍提供非特性技能（速度等）: " + GeneTraitRules.options("minecraft:chicken"));
        require(!GeneTraitRules.options("minecraft:chicken").contains("speed"), "鸡不该提供速度");
        require(GeneTraitRules.options("minecraft:wolf").equals(List.of("wolf_pack")),
                "狼仍提供非特性技能");
        require(GeneTraitRules.options("minecraft:bee").equals(List.of("bee_resonance")),
                "蜜蜂仍提供非特性技能");
        String[] genericTraits = {"speed", "strength", "luck", "resistance", "night_vision",
                "water_breathing", "regeneration", "fire_resistance", "jump_boost", "slow_falling"};
        String[] documented = {"minecraft:cow", "minecraft:sheep", "minecraft:pig", "minecraft:goat",
                "minecraft:rabbit", "minecraft:cat", "minecraft:fox", "minecraft:panda",
                "minecraft:parrot", "minecraft:turtle", "minecraft:wolf", "minecraft:bee",
                "minecraft:zombie", "minecraft:skeleton", "minecraft:blaze", "minecraft:creeper"};
        for (String source : documented) {
            for (String trait : GeneTraitRules.options(source)) {
                for (String generic : genericTraits) {
                    require(!trait.equals(generic),
                            "通用性状被硬塞进文档生物: " + source + " -> " + trait);
                }
            }
        }

        // 基因负荷：普通片段 1 点，Boss 2 点；排异只由第 7 隐藏槽是否装片段决定。
        require(GeneEffectRules.load(List.of("frog_jump", "speed")) == 2, "普通基因负荷错误");
        require(GeneEffectRules.load(List.of("warden_sonic", "speed")) == 3, "Boss 基因负荷错误");
        require(ConstitutionRules.damageTakenMultiplier(false) == 1.0D,
                "隐藏槽未装基因不应触发排异（前 6 槽装机不再算负荷）");
        require(ConstitutionRules.damageTakenMultiplier(true) == 2.0D,
                "第 7 隐藏槽装基因应双倍受伤");
        require(ConstitutionRules.TOTAL_SLOTS == 7 && ConstitutionRules.HIDDEN_SLOT == 6
                        && ConstitutionRules.HIDDEN_UNLOCK_USES == 10,
                "隐藏槽规则常量错误");
        require(!ConstitutionRules.reachesHiddenUnlock(9)
                        && ConstitutionRules.reachesHiddenUnlock(10),
                "隐藏槽解锁计数门槛错误");
        require(ConstitutionRules.usesUntilHidden(3) == 7
                        && ConstitutionRules.usesUntilHidden(10) == 0,
                "隐藏槽剩余次数计算错误");
        require(ConstitutionRules.slotUsable(5, 6, false)
                        && !ConstitutionRules.slotUsable(6, 6, false)
                        && ConstitutionRules.slotUsable(6, 6, true),
                "隐藏槽可用性判定错误");
        require(!ConstitutionRules.slotUsable(7, 6, true),
                "越界槽位未被拦截");

        System.out.println("GENE EFFECTS OK: " + traits.size()
                + " traits, boss=2 slots, hidden-slot overload");
    }
}
