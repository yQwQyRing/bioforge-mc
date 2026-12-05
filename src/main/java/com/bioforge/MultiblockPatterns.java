package com.bioforge;

import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

/**
 * BioForge 多方块图纸库（沉浸工程风格）。
 * 阶段2 基因编辑器与阶段3 发酵罐共用同一套结构部件与校验框架，
 * 只替换图纸和主控制器方块。
 *
 * <p>字符含义：F=钢架 G=玻璃观察窗 C=冷藏模块 P=铜管 M=主控制器 *=内部空腔 .=必须空
 */
public final class MultiblockPatterns {
    private MultiblockPatterns() {
    }

    private static Map<Character, Supplier<? extends Block>> parts(Supplier<? extends Block> controller) {
        return Map.of(
                'F', () -> BioForgeMod.MACHINE_FRAME.get(),
                'G', () -> BioForgeMod.MACHINE_GLASS.get(),
                'C', () -> BioForgeMod.CRYO_MODULE.get(),
                'P', () -> BioForgeMod.MACHINE_PIPE.get(),
                'M', controller
        );
    }

    /**
     * 阶段2 基因编辑器：3×3×3 生物安全柜。
     * 前面板嵌入控制器与玻璃观察窗，两侧冷藏模块，顶部排风铜管。
     * 主控制器位于前面板中心 (1,1,0)。
     */
    public static final MultiblockPattern GENE_EDITOR = new MultiblockPattern(
            MultiblockBlueprints.geneEditorRows(),
            3, 3, 3, new BlockPos(1, 1, 0), parts(() -> BioForgeMod.GENE_EDITOR.get()));

    /**
     * 阶段3 发酵罐图纸（预留）：5×5×5 工业发酵罐，同样使用 F/G/C/P 部件。
     * 阶段3 实现生物反应器方块时直接复用本图纸与 {@link MultiblockPattern} 校验框架。
     * 主控制器位于前面板中心 (2,2,0)。
     */
    public static final MultiblockPattern BIOREACTOR = new MultiblockPattern(
            MultiblockBlueprints.bioreactorRows(),
            5, 5, 5, new BlockPos(2, 2, 0), parts(() -> BioForgeMod.BIOREACTOR.get()));
}
