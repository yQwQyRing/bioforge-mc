package com.bioforge;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(BioForgeMod.MODID)
public class BioForgeMod {
    public static final String MODID = "bioforge";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // 原料与工具
    public static final DeferredItem<Item> SAMPLER = ITEMS.register("sampler", () -> new TraitItem(""));
    public static final DeferredItem<Item> NUTRIENT = ITEMS.register("nutrient", () -> new TraitItem(""));
    public static final DeferredItem<Item> SAMPLE_CROP = ITEMS.register("sample_crop", () -> new TraitItem(""));
    public static final DeferredItem<Item> CULTURE = ITEMS.register("culture", () -> new TraitItem(""));
    public static final DeferredItem<Item> PLASMID_EMPTY = ITEMS.register("plasmid_empty", () -> new TraitItem(""));

    // 基因片段：灰模用词条表达性状，不做真实序列
    public static final DeferredItem<Item> GENE_YIELD = ITEMS.register("gene_yield", () -> new TraitItem("yield_up"));
    public static final DeferredItem<Item> GENE_GLOW = ITEMS.register("gene_glow", () -> new TraitItem("bioluminescent"));
    public static final DeferredItem<Item> GENE_HARDY = ITEMS.register("gene_hardy", () -> new TraitItem("stress_tolerant"));

    // 工程质粒与菌株
    public static final DeferredItem<Item> PLASMID_YIELD = ITEMS.register("plasmid_yield", () -> new TraitItem("yield_up"));
    public static final DeferredItem<Item> PLASMID_GLOW = ITEMS.register("plasmid_glow", () -> new TraitItem("bioluminescent"));
    public static final DeferredItem<Item> PLASMID_HARDY = ITEMS.register("plasmid_hardy", () -> new TraitItem("stress_tolerant"));
    public static final DeferredItem<Item> STRAIN_ENGINEERED = ITEMS.register("strain_engineered", () -> new TraitItem(""));
    public static final DeferredItem<Item> STRAIN_STABLE = ITEMS.register("strain_stable", () -> new TraitItem(""));
    public static final DeferredItem<Item> METABOLITE = ITEMS.register("metabolite", () -> new TraitItem(""));

    // 方块：生物反应器占位，第二阶段替换为可交互设备
    public static final DeferredBlock<Block> BIOREACTOR = BLOCKS.registerSimpleBlock("bioreactor",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0f).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> BIOREACTOR_ITEM =
            ITEMS.registerSimpleBlockItem("bioreactor", BIOREACTOR);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB =
            CREATIVE_MODE_TABS.register("tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.bioforge"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> CULTURE.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(SAMPLER.get());
                        output.accept(NUTRIENT.get());
                        output.accept(SAMPLE_CROP.get());
                        output.accept(CULTURE.get());
                        output.accept(PLASMID_EMPTY.get());
                        output.accept(GENE_YIELD.get());
                        output.accept(GENE_GLOW.get());
                        output.accept(GENE_HARDY.get());
                        output.accept(PLASMID_YIELD.get());
                        output.accept(PLASMID_GLOW.get());
                        output.accept(PLASMID_HARDY.get());
                        output.accept(STRAIN_ENGINEERED.get());
                        output.accept(STRAIN_STABLE.get());
                        output.accept(METABOLITE.get());
                        output.accept(BIOREACTOR_ITEM.get());
                    })
                    .build());

    public BioForgeMod(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        ModDataComponents.REGISTRAR.register(modEventBus);
        LOGGER.info("BioForge gray-box loaded. Minecraft 1.21.1 / NeoForge.");
    }
}
