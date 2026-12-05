package com.bioforge;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * 通用多方块图案（沉浸工程风格），阶段2基因编辑器与阶段3发酵罐共用。
 *
 * <p>图纸用字符串数组按 y(层) → z(行) → x(列) 顺序描述，每个字符代表该格所需的方块类型：
 * <ul>
 *   <li>'*' 任意方块（不检查）</li>
 *   <li>'.' 必须为空</li>
 *   <li>其余字符查 blocks 映射得到期望方块</li>
 * </ul>
 * 校验时以主控制器为锚点，按主控制器的水平朝向把局部坐标旋转到世界坐标。
 */
public final class MultiblockPattern {
    public static final char ANY = '*';
    public static final char EMPTY = '.';

    private final char[][][] grid; // [y][z][x]
    private final int width;
    private final int height;
    private final int depth;
    private final BlockPos controllerLocal;
    private final Map<Character, Supplier<? extends Block>> blocks;

    public MultiblockPattern(String[] rows, int width, int height, int depth,
                             BlockPos controllerLocal,
                             Map<Character, Supplier<? extends Block>> blocks) {
        if (rows.length != height * depth) {
            throw new IllegalArgumentException("图纸行数 " + rows.length
                    + " 与 height×depth=" + height + "x" + depth + " 不符（每层 depth 行、每行 width 字符）");
        }
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.controllerLocal = controllerLocal;
        this.blocks = new HashMap<>(blocks);
        this.grid = new char[height][depth][width];
        int i = 0;
        for (int y = 0; y < height; y++) {
            for (int z = 0; z < depth; z++) {
                String row = rows[i++];
                if (row.length() != width) {
                    throw new IllegalArgumentException("图纸第 " + i + " 行宽度为 " + row.length()
                            + "，期望 " + width);
                }
                for (int x = 0; x < width; x++) {
                    grid[y][z][x] = row.charAt(x);
                }
            }
        }
    }

    public int width() { return width; }
    public int height() { return height; }
    public int depth() { return depth; }
    public BlockPos controllerLocal() { return controllerLocal; }
    public char at(int lx, int ly, int lz) { return grid[ly][lz][lx]; }

    /** 局部坐标 → 世界坐标：局部 x 为玩家右侧，z 为远离玩家方向，y 向上。 */
    public BlockPos toWorld(BlockPos masterPos, Direction facing, int lx, int ly, int lz) {
        int dx = lx - controllerLocal.getX();
        int dy = ly - controllerLocal.getY();
        int dz = lz - controllerLocal.getZ();
        Direction right = facing.getClockWise();
        return new BlockPos(
                masterPos.getX() + right.getStepX() * dx + facing.getStepX() * dz,
                masterPos.getY() + dy,
                masterPos.getZ() + right.getStepZ() * dx + facing.getStepZ() * dz);
    }

    /** 返回不匹配格数；0 表示结构完整。 */
    public int countInvalid(Level level, BlockPos masterPos, Direction facing) {
        int invalid = 0;
        for (int y = 0; y < height; y++) {
            for (int z = 0; z < depth; z++) {
                for (int x = 0; x < width; x++) {
                    char c = grid[y][z][x];
                    if (c == ANY) continue;
                    BlockPos worldPos = toWorld(masterPos, facing, x, y, z);
                    if (c == EMPTY) {
                        if (!level.getBlockState(worldPos).isAir()) invalid++;
                        continue;
                    }
                    Supplier<? extends Block> supplier = blocks.get(c);
                    if (supplier == null) continue;
                    if (!level.getBlockState(worldPos).is(supplier.get())) invalid++;
                }
            }
        }
        return invalid;
    }
}
