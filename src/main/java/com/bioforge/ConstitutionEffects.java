package com.bioforge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 体质效果的实际接入点：
 * <ul>
 *   <li>力量：近战伤害倍率（LivingDamageEvent.Pre）；</li>
 *   <li>幸运：映射为原版 Attributes.LUCK，影响战利品与钓鱼；</li>
 *   <li>专注度：编辑/提取的成功率（由对应 BlockEntity 调用）；</li>
 *   <li>免疫力：感染概率倍率，预留给后续感染系统。</li>
 * </ul>
 */
@EventBusSubscriber(modid = BioForgeMod.MODID)
public final class ConstitutionEffects {
    private ConstitutionEffects() {
    }

    private static final ResourceLocation LUCK_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "constitution_luck");

    /** 获取（必要时创建）玩家的生物档案。 */
    public static PlayerBioData data(Player player) {
        return player.getData(ModAttachments.PLAYER_BIO.get());
    }

    /** 力量：玩家作为近战伤害来源时按倍率调整伤害。 */
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity().level().isClientSide()) return;

        // 基因负荷：仅第 7 隐藏槽装入基因片段时触发排异反应，受到伤害翻倍。
        if (event.getEntity() instanceof Player target) {
            double taken = ConstitutionRules.damageTakenMultiplier(data(target).hiddenSlotFilled());
            if (taken != 1.0D) {
                event.setNewDamage((float) (event.getNewDamage() * taken));
            }
        }

        // 力量：玩家作为伤害来源时按倍率调整伤害。
        if (!(event.getSource().getEntity() instanceof Player player)) return;
        int strength = data(player).effective("strength");
        if (strength == 0) return;
        event.setNewDamage((float) (event.getNewDamage()
                * ConstitutionRules.damageMultiplier(strength)));
    }

    /** 登录/重生/维度切换后同步幸运属性。 */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        applyLuck(event.getEntity());
        if (event.getEntity() instanceof ServerPlayer player) GeneEffects.refresh(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        applyLuck(event.getEntity());
        if (event.getEntity() instanceof ServerPlayer player) GeneEffects.refresh(player);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        applyLuck(event.getEntity());
        if (event.getEntity() instanceof ServerPlayer player) GeneEffects.refresh(player);
    }

    /** 把有效幸运值写成原版 LUCK 属性修饰（ADD_VALUE）。 */
    public static void applyLuck(Player player) {
        var attribute = player.getAttribute(Attributes.LUCK);
        if (attribute == null) return;
        attribute.removeModifier(LUCK_MODIFIER_ID);
        int luck = data(player).effective("luck");
        if (luck == 0) return;
        attribute.addOrUpdateTransientModifier(new AttributeModifier(
                LUCK_MODIFIER_ID, ConstitutionRules.luckAttribute(luck),
                AttributeModifier.Operation.ADD_VALUE));
    }

    /** 体质变化后由 GUI/道具调用，即时刷新幸运属性。 */
    public static void refresh(ServerPlayer player) {
        applyLuck(player);
    }

    /** 专注度修正成功率（百分点），供编辑器与提取器调用。 */
    public static int successChance(Player player, int baseChance) {
        return ConstitutionRules.successChance(baseChance, data(player).effective("focus"));
    }

    /** 免疫力修正感染概率，预留给后续感染系统。 */
    public static double infectionChance(Player player, double baseChance) {
        return baseChance * ConstitutionRules.infectionMultiplier(data(player).effective("immunity"));
    }
}
