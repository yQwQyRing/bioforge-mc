import java.util.List;

import com.bioforge.ConstitutionRules;
import com.bioforge.GeneEffectRules;
import com.bioforge.GeneTraitRules;

/** 基因效果规则自检：文档性状必须可提取、可表达，且负荷约束生效。 */
public final class GeneEffectSelfCheck {
    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    public static void main(String[] args) {
        List<String> traits = GeneEffectRules.allTraits();
        require(traits.size() >= 50, "文档效果条目过少: " + traits.size());
        for (String trait : traits) {
            GeneEffectRules.Spec spec = GeneEffectRules.spec(trait);
            require(spec != null && !spec.label().isEmpty(), "性状缺少中文标签: " + trait);
            require(spec.kind() != null, "性状缺少效果类型: " + trait);
            if (spec.kind() == GeneEffectRules.Kind.POTION) {
                require(spec.id().startsWith("minecraft:"), "药水效果 ID 非法: " + trait);
            }
            if (spec.kind() == GeneEffectRules.Kind.ATTRIBUTE) {
                require(spec.value() != 0D, "属性效果数值为零: " + trait);
            }
        }

        // 文档关键样例：牛反刍、羊体表再生、青蛙跳跃、末影龙 Boss 占 2 槽。
        require(GeneEffectRules.spec("cow_rumination").id().equals("HUNGER_SLOW"),
                "牛的反刍代谢未接入");
        require(GeneEffectRules.spec("sheep_wool_regrowth").id().equals("GRASS_REGEN"),
                "羊的体表再生未接入");
        require(GeneEffectRules.spec("frog_jump").id().equals("minecraft:jump_boost"),
                "青蛙跳跃效果错误");
        require(GeneEffectRules.slotCost("warden_sonic") == 2, "Boss 基因应占 2 槽");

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

        // 基因负荷：普通片段 1 点，Boss 2 点，超过 4 触发双倍受伤。
        require(GeneEffectRules.load(List.of("frog_jump", "speed")) == 2, "普通基因负荷错误");
        require(GeneEffectRules.load(List.of("warden_sonic", "speed")) == 3, "Boss 基因负荷错误");
        require(ConstitutionRules.damageTakenMultiplier(4) == 1.0D, "负荷 4 不应超载");
        require(ConstitutionRules.damageTakenMultiplier(5) == 2.0D, "负荷 5 应双倍受伤");

        System.out.println("GENE EFFECTS OK: " + traits.size()
                + " traits, boss=2 slots, overload>4");
    }
}
