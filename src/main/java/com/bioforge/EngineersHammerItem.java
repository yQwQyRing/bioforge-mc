package com.bioforge;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 工程师锤：沉浸工程风格的多方块激活工具。
 * 右键基因编辑器主控制器，若 3D 结构完整则把多方块标记为已组装；
 * 已组装时再次右键可拆散（方便改造结构）。
 */
public class EngineersHammerItem extends Item {
    public EngineersHammerItem() {
        super(new Item.Properties().durability(250));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (level.isClientSide() || player == null) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof GeneEditorBlockEntity editor)) {
            return InteractionResult.PASS;
        }
        if (editor.isAssembled()) {
            editor.setAssembled(false);
            player.sendSystemMessage(Component.translatable("message.bioforge.multiblock_disassembled"));
        } else {
            int invalid = editor.countInvalidBlocks();
            if (invalid == 0) {
                editor.setAssembled(true);
                player.sendSystemMessage(Component.translatable("message.bioforge.multiblock_assembled"));
            } else {
                player.sendSystemMessage(Component.translatable(
                        "message.bioforge.multiblock_incomplete", invalid));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bioforge.hammer"));
    }
}
