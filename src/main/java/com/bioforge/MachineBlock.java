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
 * 阶段0/1 加工机器：手持原料右键快速投料，空手右键取出产物；
 * 潜行右键或空槽右键打开 GUI，GUI 内可直接管理四个槽位。
 */
public class MachineBlock extends Block implements EntityBlock {
    public MachineBlock() {
        // 机器模型是带凹陷缝隙的部件组合，不是完整立方体。必须用 noOcclusion
        // 告诉引擎不要在邻居方块上剔除朝向本方块的面，否则从缝隙会看穿到后方。
        super(Block.Properties.of().mapColor(MapColor.STONE).strength(2.5f)
                .requiresCorrectToolForDrops().noOcclusion());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ProcessorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != BioForgeMod.PROCESSOR_BE.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<ProcessorBlockEntity>) ProcessorBlockEntity::tick;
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
        if (!(entity instanceof ProcessorBlockEntity machine)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (machine.accept(stack)) {
            return ItemInteractionResult.CONSUME;
        }
        if (player.isSecondaryUseActive()) {
            openGui(player, machine, pos);
            return ItemInteractionResult.CONSUME;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity entity = level.getBlockEntity(pos);
        if (!(entity instanceof ProcessorBlockEntity machine)) {
            return InteractionResult.PASS;
        }
        if (!player.isSecondaryUseActive() && machine.hasOutput()) {
            machine.collect(player);
            return InteractionResult.SUCCESS;
        }
        openGui(player, machine, pos);
        return InteractionResult.CONSUME;
    }

    private static void openGui(Player player, ProcessorBlockEntity machine, BlockPos pos) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(machine, buffer -> {
                buffer.writeBlockPos(pos);
                buffer.writeInt(machine.processingTicks());
            });
        }
    }
}
