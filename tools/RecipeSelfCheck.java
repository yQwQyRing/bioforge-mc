import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** 配方闭环自检：灰模替代配方必须删除，保留的原料与解锁剂配方必须存在。 */
public final class RecipeSelfCheck {
    private static final List<String> REMOVED = List.of(
            "plasmid_empty", "gene_yield", "gene_glow", "gene_hardy",
            "plasmid_yield", "plasmid_glow", "plasmid_hardy",
            "strain_engineered_yield", "strain_engineered_glow", "strain_engineered_hardy",
            "strain_stable", "tissue_sample", "culture", "sample_crop", "metabolite");
    private static final List<String> KEPT = List.of(
            "culture_medium", "buffer_solution", "restriction_enzyme", "ferment_mix",
            "gene_slot_unlocker");

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args[0]);
        for (String name : REMOVED) {
            require(!Files.exists(dir.resolve(name + ".json")),
                    "灰模配方未删除: " + name + ".json");
        }
        for (String name : KEPT) {
            require(Files.exists(dir.resolve(name + ".json")),
                    "原料配方缺失: " + name + ".json");
        }
        long count = 0;
        try (var stream = Files.list(dir)) {
            count = stream.filter(p -> p.toString().endsWith(".json")).count();
        }
        require(count == KEPT.size(), "配方数量异常: " + count + "，应为 " + KEPT.size());
        System.out.println("RECIPE CLOSURE OK: " + REMOVED.size() + " removed, " + KEPT.size() + " kept");
    }
}
