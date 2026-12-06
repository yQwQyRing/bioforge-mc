package com.bioforge;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 玩家生物面板菜单：7 个基因槽（6 普通 + 1 隐藏，按解锁状态开放）+ 玩家背包。 */
public class PlayerBioMenu extends AbstractContainerMenu {
    private static final int GENE_END = PlayerBioData.GENE_SLOTS;
    private static final int MAIN_END = GENE_END + 27;
    private static final int HOTBAR_END = MAIN_END + 9;

    private final PlayerBioData data;
    private final Player player;
    private final int[] effective = new int[ConstitutionRules.STAT_IDS.length];
    private int unlocked;
    private boolean hiddenUnlocked;
    private int overflowUses;
    private int geneLoad;
    private boolean overloaded;

    /** 客户端重建用：额外数据为空，体质/槽位状态由 DataSlot 同步。 */
    public PlayerBioMenu(int containerId, Inventory playerInventory,
                         net.minecraft.network.RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, new PlayerBioData());
    }

    public PlayerBioMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new PlayerBioData());
    }

    public PlayerBioMenu(int containerId, Inventory playerInventory, PlayerBioData data) {
        super(BioForgeMod.PLAYER_BIO_MENU.get(), containerId);
        this.player = playerInventory.player;
        this.data = data;
        this.unlocked = data.unlockedSlots();
        this.hiddenUnlocked = data.hiddenUnlocked();
        this.overflowUses = data.overflowUses();
        this.geneLoad = data.geneLoad();
        this.overloaded = data.hiddenSlotFilled();
        for (int i = 0; i < ConstitutionRules.STAT_IDS.length; i++) {
            effective[i] = data.effective(ConstitutionRules.STAT_IDS[i]);
        }

        Container container = data;
        for (int i = 0; i < PlayerBioData.GENE_SLOTS; i++) {
            addSlot(new GeneSlot(container, i,
                    PlayerBioLayout.geneX(i), PlayerBioLayout.GENE_Y));
        }

        // 体质有效值 + 槽位状态：通过 DataSlot 同步给客户端显示。
        for (int i = 0; i < ConstitutionRules.STAT_IDS.length; i++) {
            final int index = i;
            addDataSlot(new DataSlot() {
                @Override
                public int get() {
                    return index < effective.length ? effective[index] : 0;
                }

                @Override
                public void set(int value) {
                    effective[index] = value;
                }
            });
        }
        addDataSlot(new DataSlot() {
            @Override
            public int get() { return unlocked; }
            @Override
            public void set(int value) { unlocked = value; }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() { return hiddenUnlocked ? 1 : 0; }
            @Override
            public void set(int value) { hiddenUnlocked = value != 0; }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() { return overflowUses; }
            @Override
            public void set(int value) { overflowUses = value; }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() { return geneLoad; }
            @Override
            public void set(int value) { geneLoad = value; }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() { return overloaded ? 1 : 0; }
            @Override
            public void set(int value) { overloaded = value != 0; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9,
                        PlayerBioLayout.INV_X0 + col * PlayerBioLayout.INV_STEP,
                        PlayerBioLayout.INV_Y0 + row * PlayerBioLayout.INV_STEP));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col,
                    PlayerBioLayout.INV_X0 + col * PlayerBioLayout.INV_STEP,
                    PlayerBioLayout.HOTBAR_Y));
        }
    }

    /** 基因槽：只接受带 gene_trait 的基因片段，未解锁槽不可放/取。 */
    private final class GeneSlot extends Slot {
        private final int geneIndex;

        GeneSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.geneIndex = index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (stack.isEmpty() || !isGeneSlotUnlocked(geneIndex)) return false;
            boolean knownFragment = stack.is(BioForgeMod.GENE_FRAGMENT.get())
                    || stack.is(BioForgeMod.GENE_YIELD.get())
                    || stack.is(BioForgeMod.GENE_GLOW.get())
                    || stack.is(BioForgeMod.GENE_HARDY.get());
            if (!knownFragment) return false;
            String trait = stack.getOrDefault(ModDataComponents.GENE_TRAIT.get(), "");
            if (trait.isEmpty()) return true; // 旧存档片段仍可放入，只是不表达效果
            return GeneEffectRules.isKnown(trait)
                    && GeneEffectRules.slotCost(trait) <= freeSlots();
        }

        @Override
        public boolean mayPickup(Player p) {
            return isGeneSlotUnlocked(geneIndex);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    /** 仍可容纳的槽数（Boss 基因占 2 槽），含隐藏槽。 */
    private int freeSlots() {
        int count = 0;
        for (int i = 0; i < PlayerBioData.GENE_SLOTS; i++) {
            if (isGeneSlotUnlocked(i) && data.getItem(i).isEmpty()) count++;
        }
        return count;
    }

    public int effectiveStat(int index) {
        return index >= 0 && index < effective.length ? effective[index] : 0;
    }

    public int unlockedSlots() {
        return unlocked;
    }

    public boolean hiddenUnlocked() {
        return hiddenUnlocked;
    }

    public int overflowUses() {
        return overflowUses;
    }

    public int geneLoad() {
        return geneLoad;
    }

    public boolean overloaded() {
        return overloaded;
    }

    /** 供 Screen 显示槽位是否解锁（隐藏槽由 hiddenUnlocked 单独控制）。 */
    public boolean isGeneSlotUnlocked(int index) {
        return ConstitutionRules.slotUsable(index, unlocked, hiddenUnlocked);
    }

    private void refreshEffective() {
        for (int i = 0; i < ConstitutionRules.STAT_IDS.length; i++) {
            effective[i] = data.effective(ConstitutionRules.STAT_IDS[i]);
        }
        unlocked = data.unlockedSlots();
        hiddenUnlocked = data.hiddenUnlocked();
        overflowUses = data.overflowUses();
        geneLoad = data.geneLoad();
        overloaded = data.hiddenSlotFilled();
    }

    @Override
    public boolean stillValid(Player p) {
        return true;
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        data.setChanged();
        // 附件只在服务端持有权威数据；客户端不要用自己的临时副本覆盖同步结果。
        if (!player.level().isClientSide()) {
            player.setData(ModAttachments.PLAYER_BIO.get(), data);
        }
        refreshEffective();
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            ConstitutionEffects.refresh(serverPlayer);
            GeneEffects.refresh(serverPlayer);
        }
    }

    @Override
    public void removed(Player p) {
        if (!player.level().isClientSide()) {
            player.setData(ModAttachments.PLAYER_BIO.get(), data);
        }
        super.removed(p);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack raw = slot.getItem();
        ItemStack result = raw.copy();
        if (slotIndex < GENE_END) {
            if (!moveItemStackTo(raw, GENE_END, HOTBAR_END, true)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(raw, 0, GENE_END, false)) return ItemStack.EMPTY;
        }
        if (raw.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
    }
}
