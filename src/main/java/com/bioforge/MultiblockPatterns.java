package com.bioforge;

import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

/**
 * 多方块图纸库（阶段3 发酵工程预留）。
 *
 * <p>阶段2 的质粒构建仪已改为单方块机器，不再使用图纸；这里的通用校验框架
 * 与结构部件留给阶段3 分级生物反应器使用。
 *
 * <p>字符含义：F=钢架 G=玻璃观察窗 P=铜管 M=主控制器 *=内部空腔 .=必须空
 */
public final class MultiblockPatterns {
    private MultiblockPatterns() {
    }

    private static Map<Character, Supplier<? extends Block>> parts(Supplier<? extends Block> controller) {
        return Map.of(
                'F', () -> BioForgeMod.MACHINE_FRAME.get(),
                'G', () -> BioForgeMod.MACHINE_GLASS.get(),
                'P', () -> BioForgeMod.MACHINE_PIPE.get(),
                'M', controller
        );
    }

    /**
     * 阶段3 发酵罐图纸（预留）：5×5×5 工业发酵罐，使用 F/G/P 部件。
     * 主控制器位于前面板中心 (2,2,0)。
     */
    public static final MultiblockPattern BIOREACTOR = new MultiblockPattern(
            MultiblockBlueprints.bioreactorRows(),
            5, 5, 5, new BlockPos(2, 2, 0), parts(() -> BioForgeMod.BIOREACTOR.get()));
}
