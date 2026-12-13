import com.bioforge.FermentationClusterRules;
import com.bioforge.FermentationClusterRules.IntPos;

import java.util.Arrays;
import java.util.Set;

/**
 * 发酵罐组规则自检（纯 Java，无 Minecraft 依赖）。
 * CI 在编译模组前先跑，抓出连通性、容量、平摊守恒与启动条件的边界错误。
 */
public final class FermentationSelfCheck {
    private static void check(boolean ok, String message) {
        if (!ok) throw new IllegalStateException("FERMENTATION FAIL: " + message);
    }

    private static IntPos p(int x, int y, int z) {
        return new IntPos(x, y, z);
    }

    public static void main(String[] args) {
        // 六向相邻：只有曼哈顿距离 1 才算相邻。
        check(FermentationClusterRules.adjacent(p(0, 0, 0), p(1, 0, 0)), "相邻判定漏了 +X");
        check(FermentationClusterRules.adjacent(p(0, 0, 0), p(0, -1, 0)), "相邻判定漏了 -Y");
        check(!FermentationClusterRules.adjacent(p(0, 0, 0), p(1, 1, 0)), "斜向不应算相邻");
        check(!FermentationClusterRules.adjacent(p(0, 0, 0), p(0, 0, 0)), "同格不应算相邻");

        // 连通：一条 3 罐的链 + 一个孤立罐，只应连通 3 个。
        Set<IntPos> tanks = Set.of(p(1, 0, 0), p(2, 0, 0), p(3, 0, 0), p(10, 5, 10));
        Set<IntPos> cluster = FermentationClusterRules.cluster(p(0, 0, 0), tanks);
        check(cluster.size() == 3, "连通罐数错误: " + cluster.size());
        check(!cluster.contains(p(10, 5, 10)), "孤立罐被错误连通");
        check(FermentationClusterRules.cluster(p(0, 4, 0), tanks).isEmpty(), "控制器贴空气却算出罐组");

        // L 形连通：竖向 + 横向共 4 罐。
        Set<IntPos> lShape = Set.of(p(1, 0, 0), p(1, 1, 0), p(1, 2, 0), p(2, 2, 0), p(8, 0, 0));
        check(FermentationClusterRules.cluster(p(0, 0, 0), lShape).size() == 4, "L 形连通罐数错误");

        // 容量与投料平摊：总量必须守恒，余数分配不能丢失 mB。
        check(FermentationClusterRules.capacity(0) == 0, "空罐组容量应为 0");
        check(FermentationClusterRules.capacity(3) == 3000, "3 罐容量应为 3000");
        int[] shares = FermentationClusterRules.distribute(2500, 3);
        int sum = Arrays.stream(shares).sum();
        check(sum == 2500, "平摊总量不守恒: " + sum);
        check(shares[0] == 834 && shares[1] == 833 && shares[2] == 833,
                "余数分配错误: " + Arrays.toString(shares));
        check(FermentationClusterRules.distribute(100, 0).length == 0, "空罐组不应分配出液体");

        // 启动条件：缺搅拌片 / 无罐 / 培养液不足 / 无菌种 / 产物槽占用，任一不满足都不能启动。
        check(!FermentationClusterRules.canStart(false, 2, 2000, true, true), "缺搅拌片不应启动");
        check(!FermentationClusterRules.canStart(true, 0, 2000, true, true), "无罐不应启动");
        check(!FermentationClusterRules.canStart(true, 2, 999, true, true), "培养液不足不应启动");
        check(!FermentationClusterRules.canStart(true, 2, 1000, false, true), "无菌种不应启动");
        check(!FermentationClusterRules.canStart(true, 2, 1000, true, false), "产物槽占用不应启动");
        check(FermentationClusterRules.canStart(true, 2, 1000, true, true), "条件齐全应可启动");

        // 规模放大：发酵时间与产出都随罐数增长，消耗也匹配容量。
        check(FermentationClusterRules.batchTicks(1) < FermentationClusterRules.batchTicks(8),
                "规模放大应延长发酵时间");
        check(FermentationClusterRules.batchYield(8) == 8, "8 罐产出应为 8");
        check(FermentationClusterRules.brothNeeded(8) == 4000, "8 罐每批应消耗 4000 mB");
        check(FermentationClusterRules.brothNeeded(8) <= FermentationClusterRules.capacity(8),
                "单批消耗不能超过罐组容量");

        // 污染阈值与物品转换。
        check(!FermentationClusterRules.spoiled(50), "污染 50 不应报废");
        check(FermentationClusterRules.spoiled(51), "污染 51 应报废");
        check(FermentationClusterRules.mbFromItem("bioforge:culture_medium") == 1000, "培养基转换错误");
        check(FermentationClusterRules.mbFromItem("bioforge:nutrient") == 500, "营养液转换错误");
        check(FermentationClusterRules.mbFromItem("minecraft:dirt") == 0, "未知物品不应转换");

        // 配件与菌种映射。
        check(FermentationClusterRules.isAgitatorBlade("bioforge:agitator_blade"), "搅拌片 ID 识别失败");
        check(!FermentationClusterRules.isAgitatorBlade("bioforge:culture_medium"), "培养液不应被误认成搅拌片");
        check("bioforge:ethanol".equals(FermentationClusterRules.strainProduct("bioforge:wild_yeast")),
                "野生酵母应产乙醇");
        check("bioforge:metabolite".equals(FermentationClusterRules.strainProduct("bioforge:strain_stable")),
                "稳定菌株应产代谢产物");
        check(FermentationClusterRules.strainProduct("minecraft:dirt") == null, "垃圾物品不应是菌种");
        check(FermentationClusterRules.isStrain("bioforge:identified_sample"), "已鉴定样本应是菌种");

        System.out.println("FERMENTATION RULES OK: adjacency, cluster, capacity, distribute, gating, scale, strains");
    }
}
