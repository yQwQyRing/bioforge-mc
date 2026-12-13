package com.bioforge;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

/**
 * 阶段3 生物发酵器的罐组连通与发酵规则（纯 Java，不依赖 Minecraft API）。
 *
 * <p>发酵罐像机械动力的流体储罐那样工作：彼此六向相邻的罐体自动组成一个罐组，
 * 共享总容量与培养液。控制器必须紧贴罐组，右击打开 GUI，放入搅拌片后才能启动发酵。
 *
 * <p>把连通判定、容量、投料平摊、发酵时长/产出写成纯函数是为了让 CI 在没有 Minecraft
 * 依赖的情况下就能验证边界：断罐不连通、容量不溢出、平摊总量守恒、启动条件齐全。
 */
public final class FermentationClusterRules {
    /** 单罐容量（毫桶 mB）：灰模阶段用整数模拟流体，不引入Fluid API。 */
    public static final int MB_PER_TANK = 1000;
    /** 单控制器最多管理的罐数，防止连通遍历无限扩张。 */
    public static final int MAX_TANKS = 64;
    /** 一份培养基转换的培养液（mB）。 */
    public static final int MB_PER_CULTURE_MEDIUM = 1000;
    /** 一份营养液转换的培养液（mB）。 */
    public static final int MB_PER_NUTRIENT = 500;
    /** 每罐每批发酵消耗的培养液（mB）。 */
    public static final int BROTH_PER_TANK_PER_BATCH = 500;
    /** 发酵基础时长（tick）。 */
    public static final int BASE_TICKS = 100;
    /** 每增加一个罐体追加的发酵时长（tick）：规模越大越慢。 */
    public static final int TICKS_PER_TANK = 20;
    /** 每罐每批的产出数量：规模越大产越多，对应提纲的「多级放大」。 */
    public static final int YIELD_PER_TANK = 1;
    /** 菌种污染值超过该阈值即整批报废。 */
    public static final int CONTAMINATION_LIMIT = 50;

    /** 六向邻居偏移量：x/y/z。 */
    private static final int[][] NEIGHBORS = {
            {1, 0, 0}, {-1, 0, 0},
            {0, 1, 0}, {0, -1, 0},
            {0, 0, 1}, {0, 0, -1}
    };

    private FermentationClusterRules() {
    }

    /** 纯坐标，避免规则类依赖 Minecraft 的 BlockPos。 */
    public record IntPos(int x, int y, int z) {
        public IntPos offset(int dx, int dy, int dz) {
            return new IntPos(x + dx, y + dy, z + dz);
        }
    }

    /** 是否六向相邻（曼哈顿距离恰为 1）。 */
    public static boolean adjacent(IntPos a, IntPos b) {
        int distance = Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y()) + Math.abs(a.z() - b.z());
        return distance == 1;
    }

    /**
     * 从控制器的六向邻居做洪水填充，求连通罐组的坐标集合。
     *
     * @param controller 控制器坐标（本身不是罐体）
     * @param tanks      世界上全部发酵罐的坐标
     * @return 与控制器连通的罐体坐标，最多 {@link #MAX_TANKS} 个
     */
    public static Set<IntPos> cluster(IntPos controller, Set<IntPos> tanks) {
        Set<IntPos> result = new HashSet<>();
        Queue<IntPos> queue = new ArrayDeque<>();
        for (int[] offset : NEIGHBORS) {
            IntPos neighbor = controller.offset(offset[0], offset[1], offset[2]);
            if (tanks.contains(neighbor) && result.add(neighbor)) {
                queue.add(neighbor);
            }
        }
        while (!queue.isEmpty() && result.size() < MAX_TANKS) {
            IntPos current = queue.poll();
            for (int[] offset : NEIGHBORS) {
                IntPos neighbor = current.offset(offset[0], offset[1], offset[2]);
                if (tanks.contains(neighbor) && !result.contains(neighbor)) {
                    result.add(neighbor);
                    queue.add(neighbor);
                }
            }
        }
        return result;
    }

    /** 罐组总容量。 */
    public static int capacity(int tankCount) {
        return Math.max(0, tankCount) * MB_PER_TANK;
    }

    /** 启动一批发酵所需的最低培养液。 */
    public static int brothNeeded(int tankCount) {
        return Math.max(1, tankCount) * BROTH_PER_TANK_PER_BATCH;
    }

    /** 一批发酵的时长（tick）。 */
    public static int batchTicks(int tankCount) {
        return BASE_TICKS + Math.max(1, tankCount) * TICKS_PER_TANK;
    }

    /** 一批发酵的产出数量：随罐数线性放大。 */
    public static int batchYield(int tankCount) {
        return Math.max(1, tankCount) * YIELD_PER_TANK;
    }

    /** 启动条件：搅拌片已装、罐组有效、培养液足够、有菌种、产物槽为空。 */
    public static boolean canStart(boolean hasBlade, int tankCount, int brothMb,
                                   boolean hasStrain, boolean outputEmpty) {
        return hasBlade
                && tankCount >= 1 && tankCount <= MAX_TANKS
                && brothMb >= brothNeeded(tankCount)
                && hasStrain
                && outputEmpty;
    }

    /**
     * 把总量平摊到各罐，余数从第一个罐开始每罐多 1 mB，保证总量守恒。
     *
     * @return 长度为罐数的数组；罐数为 0 或总量非正时返回全 0
     */
    public static int[] distribute(int totalMb, int tankCount) {
        int count = Math.max(0, Math.min(tankCount, MAX_TANKS));
        int[] result = new int[count];
        if (count == 0 || totalMb <= 0) return result;
        int base = totalMb / count;
        int remainder = totalMb % count;
        for (int i = 0; i < count; i++) {
            result[i] = base + (i < remainder ? 1 : 0);
        }
        return result;
    }

    /** 菌种污染值超标则整批报废。 */
    public static boolean spoiled(int contamination) {
        return contamination > CONTAMINATION_LIMIT;
    }

    /** 从单个培养液物项转换出的 mB；不认识的物品返回 0。 */
    public static int mbFromItem(String itemId) {
        if ("bioforge:culture_medium".equals(itemId)) return MB_PER_CULTURE_MEDIUM;
        if ("bioforge:nutrient".equals(itemId)) return MB_PER_NUTRIENT;
        return 0;
    }

    /** 搅拌片物品 ID：装入控制器后才允许投料发酵。 */
    public static final String AGITATOR_BLADE = "bioforge:agitator_blade";

    public static boolean isAgitatorBlade(String itemId) {
        return AGITATOR_BLADE.equals(itemId);
    }

    /** 菌种 → 发酵产物。未列入的物品不是合法菌种。 */
    public static String strainProduct(String itemId) {
        return switch (itemId) {
            case "bioforge:wild_yeast" -> "bioforge:ethanol";
            case "bioforge:sample_microbe", "bioforge:identified_sample" -> "bioforge:lactic_acid";
            case "bioforge:strain_engineered", "bioforge:strain_stable", "bioforge:culture" ->
                    "bioforge:metabolite";
            default -> null;
        };
    }

    public static boolean isStrain(String itemId) {
        return strainProduct(itemId) != null;
    }
}
