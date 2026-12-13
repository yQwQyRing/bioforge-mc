import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 配方闭环自检（纯 Java，无外部依赖）：
 * 1. 灰模替代配方必须保持删除；
 * 2. 19 个正式配方与对应配方书解锁文件必须齐全；
 * 3. 全部必须是有序配方（crafting_shaped），pattern / key 结构合法；
 * 4. 材料语义约束：显微镜不得用玻璃瓶、离心机不得用末地石，全局禁用末地石；
 * 5. 结果必须指向 bioforge 物品，数量合法；
 * 6. 任意两个配方的「图案 + 材料网格」不得完全同构（否则合成表互相冲突）。
 */
public final class RecipeSelfCheck {
    /** 灰模替代配方（这些名字永远不应该重新出现）。 */
    private static final List<String> REMOVED = List.of(
            "plasmid_empty", "gene_yield", "gene_glow", "gene_hardy",
            "plasmid_yield", "plasmid_glow", "plasmid_hardy",
            "strain_engineered_yield", "strain_engineered_glow", "strain_engineered_hardy",
            "strain_stable", "tissue_sample", "culture", "sample_crop", "metabolite");

    /** 正式配方名单 -> 结果 ID。顺序与 tools/gen_recipes.py 一致。 */
    private static final Map<String, String> EXPECTED = new java.util.LinkedHashMap<>();
    static {
        EXPECTED.put("culture_medium", "bioforge:culture_medium");
        EXPECTED.put("buffer_solution", "bioforge:buffer_solution");
        EXPECTED.put("restriction_enzyme", "bioforge:restriction_enzyme");
        EXPECTED.put("ferment_mix", "bioforge:ferment_mix");
        EXPECTED.put("gene_slot_unlocker", "bioforge:gene_slot_unlocker");
        EXPECTED.put("sampler", "bioforge:sampler");
        EXPECTED.put("fermentation_barrel", "bioforge:fermentation_barrel");
        EXPECTED.put("microscope_workbench", "bioforge:microscope_workbench");
        EXPECTED.put("autoclave", "bioforge:autoclave");
        EXPECTED.put("shaker_incubator", "bioforge:shaker_incubator");
        EXPECTED.put("centrifuge", "bioforge:centrifuge");
        EXPECTED.put("pcr_thermal_cycler", "bioforge:pcr_thermal_cycler");
        EXPECTED.put("gene_editor", "bioforge:gene_editor");
        EXPECTED.put("gene_extractor", "bioforge:gene_extractor");
        EXPECTED.put("nutrient", "bioforge:nutrient");
        EXPECTED.put("machine_frame", "bioforge:machine_frame");
        EXPECTED.put("machine_glass", "bioforge:machine_glass");
        EXPECTED.put("machine_pipe", "bioforge:machine_pipe");
        EXPECTED.put("bioreactor", "bioforge:bioreactor");
        EXPECTED.put("fermentation_tank", "bioforge:fermentation_tank");
        EXPECTED.put("bioreactor_controller", "bioforge:bioreactor_controller");
        EXPECTED.put("agitator_blade", "bioforge:agitator_blade");
    }

    /** 按配方 ID 配置的禁止材料（已移除的奇怪材料，防止回退）。 */
    private static final Map<String, List<String>> BANNED = new HashMap<>();
    static {
        for (String name : EXPECTED.keySet()) {
            BANNED.put(name, new ArrayList<>(List.of("minecraft:end_stone", "minecraft:obsidian")));
        }
        BANNED.get("microscope_workbench").add("minecraft:glass_bottle");
        BANNED.get("centrifuge").add("minecraft:glass_bottle");
    }

    private static final Pattern STRING = Pattern.compile("\"([^\"\\\\]*)\"");

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    /** 取出 JSON 中首个匹配 "key" : "value" 的 value。 */
    private static String field(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"\\\\]*)\"")
                .matcher(json);
        return m.find() ? m.group(1) : "";
    }

    /** 解析 pattern 数组里的每一行（形如 " G ", "III"）。 */
    private static List<String> patternLines(String json) {
        int start = json.indexOf("\"pattern\"");
        require(start >= 0, "缺少 pattern 数组");
        int bracket = json.indexOf('[', start);
        int end = json.indexOf(']', bracket);
        require(bracket > 0 && end > bracket, "pattern 数组格式错误");
        List<String> lines = new ArrayList<>();
        Matcher m = STRING.matcher(json.substring(bracket, end));
        while (m.find()) lines.add(m.group(1));
        return lines;
    }

    /** 解析 key 映射里所有 "item": "..." 的材料 ID。 */
    private static Set<String> ingredients(String json) {
        int start = json.indexOf("\"key\"");
        require(start >= 0, "缺少 key 映射");
        int open = json.indexOf('{', start);
        int depth = 0;
        int close = -1;
        for (int i = open; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) { close = i; break; }
            }
        }
        require(open > 0 && close > open, "key 映射格式错误");
        Set<String> items = new HashSet<>();
        Matcher m = Pattern.compile("\"item\"\\s*:\\s*\"([^\"\\\\]+)\"")
                .matcher(json.substring(open, close));
        while (m.find()) items.add(m.group(1));
        require(!items.isEmpty(), "key 映射没有材料");
        return items;
    }

    private static void checkRecipe(Path dir, Path advDir, String name, String result) throws IOException {
        Path file = dir.resolve(name + ".json");
        require(Files.exists(file), "配方缺失: " + name + ".json");
        String json = Files.readString(file);
        require("minecraft:crafting_shaped".equals(field(json, "type")),
                "配方不是有序合成: " + name + ".json");
        require(!json.contains("crafting_shapeless"), "出现无序配方: " + name);

        List<String> rows = patternLines(json);
        require(rows.size() >= 1 && rows.size() <= 3, "pattern 行数异常: " + name);
        int width = rows.get(0).length();
        require(width >= 1 && width <= 3, "pattern 列数异常: " + name);
        for (String row : rows) {
            require(row.length() == width, "pattern 行宽不一致: " + name);
        }

        // key 的符号必须与 pattern 中出现的符号完全一致。
        int keyStart = json.indexOf("\"key\"");
        String keyBlock = json.substring(keyStart);
        Set<Character> used = new HashSet<>();
        for (String row : rows) {
            for (char c : row.toCharArray()) if (c != ' ') used.add(c);
        }
        Set<Character> declared = new HashSet<>();
        Matcher keyMatcher = Pattern.compile("\"([A-Za-z0-9])\"\\s*:\\s*\\{").matcher(keyBlock);
        while (keyMatcher.find()) declared.add(keyMatcher.group(1).charAt(0));
        require(used.equals(declared), "key 与 pattern 符号不一致: " + name
                + " (pattern=" + used + ", key=" + declared + ")");

        Set<String> items = ingredients(json);
        for (String banned : BANNED.getOrDefault(name, List.of())) {
            require(!items.contains(banned), "配方 " + name + " 使用了被禁止的材料: " + banned);
        }
        for (String item : items) {
            require(item.startsWith("minecraft:") || item.startsWith("bioforge:"),
                    "材料 ID 命名空间错误: " + item);
        }

        require(result.equals(field(json, "id")), "result.id 不符: " + name);
        String countMatch = json.substring(json.indexOf("\"result\""));
        require(countMatch.contains("\"count\"") , "result 缺少 count: " + name);
        Matcher count = Pattern.compile("\"count\"\\s*:\\s*(\\d+)").matcher(countMatch);
        require(count.find() && Integer.parseInt(count.group(1)) >= 1, "result.count 非法: " + name);

        Path adv = advDir.resolve(name + ".json");
        require(Files.exists(adv), "配方书解锁缺失: " + name + ".json");
        String advJson = Files.readString(adv);
        require(advJson.contains("minecraft:tick"), "配方书解锁触发器错误: " + name);
        require(advJson.contains(result), "配方书解锁未引用配方结果: " + name);
    }

    /**
     * 规范化签名：把 pattern 每格替换成对应材料 ID，忽略 key 字母差异。
     * 两个配方签名相同意味着同一输入网格，游戏内只会认其中一个，必须拦截。
     */
    private static String signature(String json) {
        List<String> rows = patternLines(json);
        Map<Character, String> key = new HashMap<>();
        int start = json.indexOf("\"key\"");
        require(start >= 0, "缺少 key 映射");
        Matcher m = Pattern.compile("\"([A-Za-z0-9])\"\\s*:\\s*\\{\\s*\"item\"\\s*:\\s*\"([^\"\\\\]+)\"")
                .matcher(json.substring(start));
        while (m.find()) key.put(m.group(1).charAt(0), m.group(2));
        StringBuilder sb = new StringBuilder();
        for (String row : rows) {
            for (char c : row.toCharArray()) {
                if (c == ' ') {
                    sb.append('·');
                } else {
                    String item = key.get(c);
                    require(item != null, "key 符号没有对应材料: " + c);
                    sb.append(item);
                }
                sb.append(',');
            }
            sb.append('|');
        }
        return sb.toString();
    }

    public static void main(String[] args) throws Exception {
        require(args.length == 2, "用法: RecipeSelfCheck <recipe目录> <advancement目录>");
        Path dir = Path.of(args[0]);
        Path advDir = Path.of(args[1]);

        for (String name : REMOVED) {
            require(!Files.exists(dir.resolve(name + ".json")), "灰模配方未删除: " + name);
        }
        for (Map.Entry<String, String> e : EXPECTED.entrySet()) {
            checkRecipe(dir, advDir, e.getKey(), e.getValue());
        }
        Map<String, String> signatures = new HashMap<>();
        for (String name : EXPECTED.keySet()) {
            String sig = signature(Files.readString(dir.resolve(name + ".json")));
            String prev = signatures.putIfAbsent(sig, name);
            require(prev == null, "配方图案+材料完全同构会互相冲突: " + name + " 与 " + prev);
        }
        long count;
        try (var stream = Files.list(dir)) {
            count = stream.filter(p -> p.toString().endsWith(".json")).count();
        }
        require(count == EXPECTED.size(), "配方数量异常: " + count + "，应为 " + EXPECTED.size());
        long advCount;
        try (var stream = Files.list(advDir)) {
            advCount = stream.filter(p -> p.toString().endsWith(".json")).count();
        }
        require(advCount == EXPECTED.size(),
                "配方书解锁数量异常: " + advCount + "，应为 " + EXPECTED.size());

        System.out.println("RECIPE CLOSURE OK: " + REMOVED.size() + " removed, "
                + EXPECTED.size() + " shaped recipes, " + advCount + " advancements");
    }
}
