import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * 组装后整体模型的自检：确认外壳完整覆盖 3x3x3 结构、blockstate 具备
 * 4 朝向 x 2 状态共 8 个变体。纯 JDK 实现，CI 在编译前运行。
 */
public final class FormedModelSelfCheck {
    private static void require(boolean ok, String msg) {
        if (!ok) throw new IllegalStateException(msg);
    }

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        String model = Files.readString(root.resolve("models/block/gene_editor_formed.json"))
                .replaceAll("\\s+", "");
        String state = Files.readString(root.resolve("blockstates/gene_editor.json"))
                .replaceAll("\\s+", "");

        // 外壳必须覆盖 x[-16,32] y[-16,32] z[-32,16]
        require(model.contains("\"from\":[-16.4,-16.4,-32.4]"), "缺少左/底/前外壳角");
        require(model.contains("\"to\":[32.4,32.4,16.4]"), "缺少右侧/顶/后外壳角");
        int elementCount = model.split("\"from\":", -1).length - 1;
        require(elementCount >= 20, "整体模型部件过少: " + elementCount);

        // 8 个变体：facing x {false,true}
        String[] facings = {"north", "east", "south", "west"};
        for (String f : facings) {
            require(state.contains("\"facing=" + f + ",assembled=false\":"), "缺少 " + f + " 未组装变体");
            require(state.contains("\"facing=" + f + ",assembled=true\":"), "缺少 " + f + " 组装变体");
        }
        require(state.contains("bioforge:block/gene_editor_formed"), "blockstate 未引用整体模型");

        System.out.println("FORMED MODEL OK: " + elementCount + " elements, 8 variants");
    }
}
