package com.bioforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 阶段3 发酵罐方块实体：每个罐持有一份培养液（最多 {@link FermentationClusterRules#MB_PER_TANK} mB）。
 *
 * <p>相邻罐体由控制器的连通遍历组成一个罐组，对外表现为容量叠加的单个大储罐；
 * 液体均匀分摊到各罐，挖走一个罐只损失该罐的那份，符合流体储罐的直觉。
 */
public class FermentationTankBlockEntity extends BlockEntity {
    public int brothMb = 0;

    public FermentationTankBlockEntity(BlockPos pos, BlockState state) {
        super(BioForgeMod.FERMENTATION_TANK_BE.get(), pos, state);
    }

    /** 注入液体，返回实际注入量（受单罐容量限制）。 */
    public int addBroth(int amount) {
        if (amount <= 0) return 0;
        int added = Math.min(amount, FermentationClusterRules.MB_PER_TANK - brothMb);
        brothMb += added;
        if (added > 0) setChanged();
        return added;
    }

    /** 抽出液体，返回实际抽出量（受现有液体限制）。 */
    public int drainBroth(int amount) {
        if (amount <= 0) return 0;
        int drained = Math.min(amount, brothMb);
        brothMb -= drained;
        if (drained > 0) setChanged();
        return drained;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("BrothMb", brothMb);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        brothMb = Math.max(0, Math.min(FermentationClusterRules.MB_PER_TANK, tag.getInt("BrothMb")));
    }
}
