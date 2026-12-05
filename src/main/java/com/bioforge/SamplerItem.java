package com.bioforge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;

/** 阶段0：采样管 / 无菌棉签。右键泥土类方块采集微生物样本，偶尔获得野生酵母。 */
public class SamplerItem extends Item {
    public SamplerItem() {
        super(new Item.Properties().durability(64));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CropBlock) {
            // 作物样本改为实地采样，不再由工作台合成。
            give(player, new ItemStack(BioForgeMod.SAMPLE_CROP.get()));
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                context.getItemInHand().hurtAndBreak(1, serverLevel, serverPlayer, broken -> { });
            }
            player.getCooldowns().addCooldown(this, 20);
            return InteractionResult.SUCCESS;
        }
        if (!state.is(BlockTags.DIRT)) {
            return InteractionResult.PASS;
        }

        ItemStack sample = new ItemStack(BioForgeMod.SAMPLE_MICROBE.get());
        sample.set(ModDataComponents.CONTAMINATION.get(), level.getRandom().nextInt(31));
        give(player, sample);

        if (level.getRandom().nextFloat() < 0.25f) {
            give(player, new ItemStack(BioForgeMod.WILD_YEAST.get()));
        }

        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            context.getItemInHand().hurtAndBreak(1, serverLevel, serverPlayer, broken -> { });
        }
        player.getCooldowns().addCooldown(this, 20);
        return InteractionResult.SUCCESS;
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
