package com.bioforge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 阶段2 基因编辑器核心方块（生物安全柜）。
 * 多方块结构由四周的冷藏模块组成，结构校验在 BlockEntity 中进行。
 * 右键直接打开编辑界面；空手且产物槽有物品时优先取出产物。
 */
public class GeneEditorBlock extends Block implements EntityBlock {
    public GeneEditorBlock() {
        super(Block.Properties.of().mapColor(MapColor.STONE).strength(3.0f)
                .requiresCorrectToolForDrops().noOcclusion());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GeneEditorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != BioForgeMod.GENE_EDITOR_BE.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<GeneEditorBlockEntity>) GeneEditorBlockEntity::tick;
    }

    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        return entity instanceof MenuProvider provider ? provider : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide() || hand != InteractionHand.MAIN_HAND) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BlockEntity entity = level.getBlockEntity(pos);
        if (!(entity instanceof GeneEditorBlockEntity)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        openGui(player, (GeneEditorBlockEntity) entity, pos);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity entity = level.getBlockEntity(pos);
        if (!(entity instanceof GeneEditorBlockEntity editor)) {
            return InteractionResult.PASS;
        }
        if (!player.isSecondaryUseActive() && editor.hasOutput()) {
            editor.collect(player);
            return InteractionResult.SUCCESS;
        }
        openGui(player, editor, pos);
        return InteractionResult.CONSUME;
    }

    private static void openGui(Player player, GeneEditorBlockEntity editor, BlockPos pos) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(editor, buffer -> buffer.writeBlockPos(pos));
        }
    }
}
