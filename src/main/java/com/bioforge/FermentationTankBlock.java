package com.bioforge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * 阶段3 发酵罐：像流体储罐一样，摆放时六向相邻的同种方块自动连成一个罐组。
 * 液体分摊存储在各罐的方块实体中，控制器负责汇总容量、注液与发酵。
 */
public class FermentationTankBlock extends Block implements EntityBlock {
    public FermentationTankBlock() {
        super(Block.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3.0f)
                .requiresCorrectToolForDrops().noOcclusion());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FermentationTankBlockEntity(pos, state);
    }

    /** 从控制器出发做六向洪水填充，收集与之连通的发酵罐方块实体。 */
    public static java.util.List<FermentationTankBlockEntity> connectedTanks(Level level, BlockPos controllerPos) {
        java.util.List<FermentationTankBlockEntity> result = new java.util.ArrayList<>();
        java.util.Set<BlockPos> visited = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
            BlockPos neighbor = controllerPos.relative(dir);
            if (isTank(level, neighbor) && visited.add(neighbor)) queue.add(neighbor);
        }
        while (!queue.isEmpty() && result.size() < FermentationClusterRules.MAX_TANKS) {
            BlockPos current = queue.poll();
            BlockEntity entity = level.getBlockEntity(current);
            if (entity instanceof FermentationTankBlockEntity tank) {
                result.add(tank);
            }
            // 相邻判定与容量规则共用 FermentationClusterRules，自检覆盖的就是生产逻辑。
            FermentationClusterRules.IntPos currentPos = pos(current);
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                BlockPos neighbor = current.relative(dir);
                if (!FermentationClusterRules.adjacent(currentPos, pos(neighbor))) continue;
                if (isTank(level, neighbor) && visited.add(neighbor)) queue.add(neighbor);
            }
        }
        return result;
    }

    private static FermentationClusterRules.IntPos pos(BlockPos pos) {
        return new FermentationClusterRules.IntPos(pos.getX(), pos.getY(), pos.getZ());
    }

    private static boolean isTank(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(BioForgeMod.FERMENTATION_TANK.get());
    }
}
