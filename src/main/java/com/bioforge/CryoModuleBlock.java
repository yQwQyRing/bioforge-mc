package com.bioforge;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;

/**
 * 阶段2 基因编辑器的环绕冷藏模块。纯结构方块，
 * 四个正交方向均就位后核心编辑器才能工作。
 */
public class CryoModuleBlock extends Block {
    public CryoModuleBlock() {
        super(Block.Properties.of().mapColor(MapColor.ICE).strength(2.0f)
                .requiresCorrectToolForDrops().noOcclusion());
    }
}
