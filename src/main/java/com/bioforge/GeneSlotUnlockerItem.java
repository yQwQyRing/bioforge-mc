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

/**
 * 潜力开放药：前 4 次右键开放普通槽（2→3→4→5→6）。
 * 满 6 槽后每次使用仍消耗道具，累计 10 次额外解锁第 7 隐藏槽；
 * 隐藏槽也解锁后继续使用仍消耗，只提示已达上限。
 */
public class GeneSlotUnlockerItem extends Item {
    public GeneSlotUnlockerItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) return InteractionResultHolder.success(stack);

        PlayerBioData data = ConstitutionEffects.data(player);
        PlayerBioData.UnlockerResult result = data.useUnlocker();
        player.setData(ModAttachments.PLAYER_BIO.get(), data);

        switch (result) {
            case UNLOCKED -> player.displayClientMessage(
                    Component.translatable("message.bioforge.gene_slot.unlocked", data.unlockedSlots()),
                    false);
            case OVERFLOW -> player.displayClientMessage(
                    Component.translatable("message.bioforge.gene_slot.full",
                            ConstitutionRules.usesUntilHidden(data.overflowUses())), false);
            case HIDDEN_UNLOCKED -> player.displayClientMessage(
                    Component.translatable("message.bioforge.gene_slot.hidden_unlocked"), false);
            case MAXED -> player.displayClientMessage(
                    Component.translatable("message.bioforge.gene_slot.maxed"), false);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            ConstitutionEffects.refresh(serverPlayer);
            GeneEffects.refresh(serverPlayer);
        }
        // 无论是否产生新槽位都消耗：玩家要求满槽后再次使用仍然消耗。
        stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bioforge.gene_slot_unlocker")
                .withStyle(net.minecraft.ChatFormatting.BLUE));
        tooltip.add(Component.translatable("tooltip.bioforge.gene_slot_unlocker.hidden")
                .withStyle(net.minecraft.ChatFormatting.DARK_PURPLE));
    }
}
