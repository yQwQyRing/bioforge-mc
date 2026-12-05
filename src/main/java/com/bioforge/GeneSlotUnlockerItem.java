package com.bioforge;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** 基因槽解锁剂：使用后玩家基因槽 +1（2→3→4→5→6），满槽时提示并不消耗。 */
public class GeneSlotUnlockerItem extends Item {
    public GeneSlotUnlockerItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) return InteractionResultHolder.success(stack);

        PlayerBioData data = ConstitutionEffects.data(player);
        if (!data.unlockSlot()) {
            player.displayClientMessage(
                    Component.translatable("message.bioforge.gene_slot.full"), true);
            return InteractionResultHolder.pass(stack);
        }
        player.setData(ModAttachments.PLAYER_BIO.get(), data);
        if (player instanceof ServerPlayer serverPlayer) {
            ConstitutionEffects.refresh(serverPlayer);
        }
        player.displayClientMessage(
                Component.translatable("message.bioforge.gene_slot.unlocked", data.unlockedSlots()),
                false);
        stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bioforge.gene_slot_unlocker")
                .withStyle(net.minecraft.ChatFormatting.BLUE));
    }
}
