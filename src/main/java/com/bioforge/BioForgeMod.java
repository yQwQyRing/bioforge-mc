package com.bioforge;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import org.slf4j.Logger;

@Mod(BioForgeMod.MODID)
public class BioForgeMod {
    public static final String MODID = "bioforge";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // 阶段0：采集与简易发酵
    public static final DeferredItem<Item> SAMPLER = ITEMS.register("sampler", SamplerItem::new);
    public static final DeferredItem<Item> NUTRIENT = ITEMS.register("nutrient", () -> new TraitItem(""));
    public static final DeferredItem<Item> WILD_YEAST = ITEMS.register("wild_yeast", () -> new TraitItem(""));
    public static final DeferredItem<Item> SAMPLE_MICROBE = ITEMS.register("sample_microbe", () -> new TraitItem(""));
    public static final DeferredItem<Item> TISSUE_SAMPLE = ITEMS.register("tissue_sample", () -> new TraitItem(""));
    public static final DeferredItem<Item> FERMENT_MIX = ITEMS.register("ferment_mix", () -> new TraitItem(""));
    public static final DeferredItem<Item> ETHANOL = ITEMS.register("ethanol", () -> new TraitItem(""));
    public static final DeferredItem<Item> LACTIC_ACID = ITEMS.register("lactic_acid", () -> new TraitItem(""));

    // 阶段1：基础实验室
    public static final DeferredItem<Item> CULTURE_MEDIUM = ITEMS.register("culture_medium", () -> new TraitItem(""));
    public static final DeferredItem<Item> IDENTIFIED_SAMPLE = ITEMS.register("identified_sample", () -> new TraitItem(""));
    public static final DeferredItem<Item> CRUDE_PRODUCT = ITEMS.register("crude_product", () -> new TraitItem(""));
    public static final DeferredItem<Item> SPENT_BROTH = ITEMS.register("spent_broth", () -> new TraitItem(""));
    public static final DeferredItem<Item> SPOILED_BATCH = ITEMS.register("spoiled_batch", () -> new TraitItem(""));

    // 阶段2：基因工程（单方块质粒构建仪）
    public static final DeferredItem<Item> RESTRICTION_ENZYME = ITEMS.register("restriction_enzyme", () -> new TraitItem(""));
    public static final DeferredItem<Item> BUFFER_SOLUTION = ITEMS.register("buffer_solution", () -> new TraitItem(""));
    public static final DeferredItem<Item> RECOMBINANT_PLASMID = ITEMS.register("recombinant_plasmid", () -> new TraitItem(""));
    public static final DeferredItem<Item> FAILED_CULTURE = ITEMS.register("failed_culture", () -> new TraitItem(""));
    /** 所有基因片段共用一张贴图，性状由 gene_trait 组件区分。 */
    public static final DeferredItem<Item> GENE_FRAGMENT = ITEMS.register("gene_fragment", GeneFragmentItem::new);
    /** 使用后解锁一个玩家基因片段插槽（2→6）。 */
    public static final DeferredItem<Item> GENE_SLOT_UNLOCKER =
            ITEMS.register("gene_slot_unlocker", GeneSlotUnlockerItem::new);

    // 灰模流程物品
    public static final DeferredItem<Item> SAMPLE_CROP = ITEMS.register("sample_crop", () -> new TraitItem(""));
    public static final DeferredItem<Item> CULTURE = ITEMS.register("culture", () -> new TraitItem(""));
    public static final DeferredItem<Item> PLASMID_EMPTY = ITEMS.register("plasmid_empty", () -> new TraitItem(""));
    public static final DeferredItem<Item> GENE_YIELD = ITEMS.register("gene_yield", () -> new TraitItem("yield_up"));
    public static final DeferredItem<Item> GENE_GLOW = ITEMS.register("gene_glow", () -> new TraitItem("bioluminescent"));
    public static final DeferredItem<Item> GENE_HARDY = ITEMS.register("gene_hardy", () -> new TraitItem("stress_tolerant"));
    public static final DeferredItem<Item> STRAIN_ENGINEERED = ITEMS.register("strain_engineered", () -> new TraitItem(""));
    public static final DeferredItem<Item> STRAIN_STABLE = ITEMS.register("strain_stable", () -> new TraitItem(""));
    public static final DeferredItem<Item> METABOLITE = ITEMS.register("metabolite", () -> new TraitItem(""));

    // 阶段0/1 加工机器
    public static final DeferredBlock<Block> FERMENTATION_BARREL =
            BLOCKS.register("fermentation_barrel", MachineBlock::new);
    public static final DeferredBlock<Block> MICROSCOPE_WORKBENCH =
            BLOCKS.register("microscope_workbench", MachineBlock::new);
    public static final DeferredBlock<Block> AUTOCLAVE =
            BLOCKS.register("autoclave", MachineBlock::new);
    public static final DeferredBlock<Block> SHAKER_INCUBATOR =
            BLOCKS.register("shaker_incubator", MachineBlock::new);
    public static final DeferredBlock<Block> CENTRIFUGE =
            BLOCKS.register("centrifuge", MachineBlock::new);
    public static final DeferredBlock<Block> PCR_THERMAL_CYCLER =
            BLOCKS.register("pcr_thermal_cycler", MachineBlock::new);

    public static final DeferredItem<BlockItem> FERMENTATION_BARREL_ITEM =
            ITEMS.registerSimpleBlockItem("fermentation_barrel", FERMENTATION_BARREL);
    public static final DeferredItem<BlockItem> MICROSCOPE_WORKBENCH_ITEM =
            ITEMS.registerSimpleBlockItem("microscope_workbench", MICROSCOPE_WORKBENCH);
    public static final DeferredItem<BlockItem> AUTOCLAVE_ITEM =
            ITEMS.registerSimpleBlockItem("autoclave", AUTOCLAVE);
    public static final DeferredItem<BlockItem> SHAKER_INCUBATOR_ITEM =
            ITEMS.registerSimpleBlockItem("shaker_incubator", SHAKER_INCUBATOR);
    public static final DeferredItem<BlockItem> CENTRIFUGE_ITEM =
            ITEMS.registerSimpleBlockItem("centrifuge", CENTRIFUGE);
    public static final DeferredItem<BlockItem> PCR_THERMAL_CYCLER_ITEM =
            ITEMS.registerSimpleBlockItem("pcr_thermal_cycler", PCR_THERMAL_CYCLER);

    // 阶段2：单方块质粒构建仪（不再需要冷藏模块环绕或工程师锤）
    public static final DeferredBlock<Block> GENE_EDITOR =
            BLOCKS.register("gene_editor", GeneEditorBlock::new);
    public static final DeferredItem<BlockItem> GENE_EDITOR_ITEM =
            ITEMS.registerSimpleBlockItem("gene_editor", GENE_EDITOR);

    /** 阶段2：单方块基因提取器，组织样本 → 带标签的基因片段。 */
    public static final DeferredBlock<Block> GENE_EXTRACTOR =
            BLOCKS.register("gene_extractor", GeneExtractorBlock::new);
    public static final DeferredItem<BlockItem> GENE_EXTRACTOR_ITEM =
            ITEMS.registerSimpleBlockItem("gene_extractor", GENE_EXTRACTOR);

    // 阶段3：生物发酵工程——发酵罐像流体储罐一样相邻合并，控制器打开 GUI 驱动发酵。
    public static final DeferredItem<Item> AGITATOR_BLADE =
            ITEMS.register("agitator_blade", () -> new TraitItem(""));
    public static final DeferredBlock<Block> FERMENTATION_TANK =
            BLOCKS.register("fermentation_tank", FermentationTankBlock::new);
    public static final DeferredItem<BlockItem> FERMENTATION_TANK_ITEM =
            ITEMS.registerSimpleBlockItem("fermentation_tank", FERMENTATION_TANK);
    public static final DeferredBlock<Block> BIOREACTOR_CONTROLLER =
            BLOCKS.register("bioreactor_controller", BioreactorControllerBlock::new);
    public static final DeferredItem<BlockItem> BIOREACTOR_CONTROLLER_ITEM =
            ITEMS.registerSimpleBlockItem("bioreactor_controller", BIOREACTOR_CONTROLLER);

    // 阶段3 预留：工业结构部件（钢架 / 玻璃观察窗 / 铜管），阶段2暂不出现在创造模式
    public static final DeferredBlock<Block> MACHINE_FRAME =
            BLOCKS.register("machine_frame", () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(3.0f).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredBlock<Block> MACHINE_GLASS =
            BLOCKS.register("machine_glass", () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.5f).noOcclusion()));
    public static final DeferredBlock<Block> MACHINE_PIPE =
            BLOCKS.register("machine_pipe", () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE).strength(2.5f).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> MACHINE_FRAME_ITEM =
            ITEMS.registerSimpleBlockItem("machine_frame", MACHINE_FRAME);
    public static final DeferredItem<BlockItem> MACHINE_GLASS_ITEM =
            ITEMS.registerSimpleBlockItem("machine_glass", MACHINE_GLASS);
    public static final DeferredItem<BlockItem> MACHINE_PIPE_ITEM =
            ITEMS.registerSimpleBlockItem("machine_pipe", MACHINE_PIPE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GeneEditorBlockEntity>> GENE_EDITOR_BE =
            BLOCK_ENTITIES.register("gene_editor", () -> BlockEntityType.Builder.of(GeneEditorBlockEntity::new,
                    GENE_EDITOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GeneExtractorBlockEntity>> GENE_EXTRACTOR_BE =
            BLOCK_ENTITIES.register("gene_extractor", () -> BlockEntityType.Builder.of(GeneExtractorBlockEntity::new,
                    GENE_EXTRACTOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FermentationTankBlockEntity>>
            FERMENTATION_TANK_BE = BLOCK_ENTITIES.register("fermentation_tank",
            () -> BlockEntityType.Builder.of(FermentationTankBlockEntity::new,
                    FERMENTATION_TANK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BioreactorControllerBlockEntity>>
            BIOREACTOR_CONTROLLER_BE = BLOCK_ENTITIES.register("bioreactor_controller",
            () -> BlockEntityType.Builder.of(BioreactorControllerBlockEntity::new,
                    BIOREACTOR_CONTROLLER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProcessorBlockEntity>> PROCESSOR_BE =
            BLOCK_ENTITIES.register("processor", () -> BlockEntityType.Builder.of(ProcessorBlockEntity::new,
                    FERMENTATION_BARREL.get(),
                    MICROSCOPE_WORKBENCH.get(),
                    AUTOCLAVE.get(),
                    SHAKER_INCUBATOR.get(),
                    CENTRIFUGE.get(),
                    PCR_THERMAL_CYCLER.get()).build(null));

    /** 六台加工机器共用一个菜单，通过额外数据携带方块坐标与处理时长。 */
    public static final DeferredHolder<MenuType<?>, MenuType<ProcessorMenu>> PROCESSOR_MENU =
            MENUS.register("processor", () -> IMenuTypeExtension.create(ProcessorMenu::new));

    /** 单方块基因编辑器菜单：质粒 + 3~5 基因槽 + 缓冲液 + 限制酶 + 产物。 */
    public static final DeferredHolder<MenuType<?>, MenuType<GeneEditorMenu>> GENE_EDITOR_MENU =
            MENUS.register("gene_editor", () -> IMenuTypeExtension.create(GeneEditorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<GeneExtractorMenu>> GENE_EXTRACTOR_MENU =
            MENUS.register("gene_extractor", () -> IMenuTypeExtension.create(GeneExtractorMenu::new));

    /** 阶段3 发酵控制器菜单：培养液 + 搅拌片 + 菌种 + 产物。 */
    public static final DeferredHolder<MenuType<?>, MenuType<BioreactorMenu>> BIOREACTOR_MENU =
            MENUS.register("bioreactor", () -> IMenuTypeExtension.create(BioreactorMenu::new));

    /** 玩家生物面板菜单：基因槽 + 四维体质。 */
    public static final DeferredHolder<MenuType<?>, MenuType<PlayerBioMenu>> PLAYER_BIO_MENU =
            MENUS.register("player_bio", () -> IMenuTypeExtension.create(PlayerBioMenu::new));

    /** 恼鬼召唤技能专用实体：不再用原版 Vex，以便把玩家视为友方。 */
    public static final DeferredHolder<EntityType<?>, EntityType<SummonedVex>> SUMMONED_VEX =
            ENTITY_TYPES.register("summoned_vex", () -> EntityType.Builder
                    .of(SummonedVex::new, MobCategory.MISC)
                    .sized(0.4F, 0.8F)
                    .clientTrackingRange(8)
                    .build("bioforge:summoned_vex"));

    // 阶段3 占位方块，后续替换为分级生物反应器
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
                        output.accept(WILD_YEAST.get());
                        output.accept(SAMPLE_MICROBE.get());
                        output.accept(TISSUE_SAMPLE.get());
                        output.accept(FERMENT_MIX.get());
                        output.accept(ETHANOL.get());
                        output.accept(LACTIC_ACID.get());
                        output.accept(CULTURE_MEDIUM.get());
                        output.accept(IDENTIFIED_SAMPLE.get());
                        output.accept(CRUDE_PRODUCT.get());
                        output.accept(SPENT_BROTH.get());
                        output.accept(SPOILED_BATCH.get());
                        output.accept(FERMENTATION_BARREL_ITEM.get());
                        output.accept(MICROSCOPE_WORKBENCH_ITEM.get());
                        output.accept(AUTOCLAVE_ITEM.get());
                        output.accept(SHAKER_INCUBATOR_ITEM.get());
                        output.accept(CENTRIFUGE_ITEM.get());
                        output.accept(PCR_THERMAL_CYCLER_ITEM.get());
                        output.accept(GENE_EDITOR_ITEM.get());
                        output.accept(GENE_EXTRACTOR_ITEM.get());
                        output.accept(GENE_FRAGMENT.get());
                        output.accept(GENE_SLOT_UNLOCKER.get());
                        output.accept(RESTRICTION_ENZYME.get());
                        output.accept(BUFFER_SOLUTION.get());
                        output.accept(RECOMBINANT_PLASMID.get());
                        output.accept(FAILED_CULTURE.get());
                        output.accept(NUTRIENT.get());
                        output.accept(SAMPLE_CROP.get());
                        output.accept(CULTURE.get());
                        output.accept(PLASMID_EMPTY.get());
                        output.accept(GENE_YIELD.get());
                        output.accept(GENE_GLOW.get());
                        output.accept(GENE_HARDY.get());
                        output.accept(STRAIN_ENGINEERED.get());
                        output.accept(STRAIN_STABLE.get());
                        output.accept(METABOLITE.get());
                        output.accept(AGITATOR_BLADE.get());
                        output.accept(FERMENTATION_TANK_ITEM.get());
                        output.accept(BIOREACTOR_CONTROLLER_ITEM.get());
                        output.accept(BIOREACTOR_ITEM.get());
                    })
                    .build());

    public BioForgeMod(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        ModDataComponents.REGISTRAR.register(modEventBus);
        ModAttachments.ATTACHMENTS.register(modEventBus);
        modEventBus.addListener(BioForgeMod::registerAttributes);
        LOGGER.info("BioForge loaded. Minecraft 1.21.1 / NeoForge, stage 0-3.");
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(SUMMONED_VEX.get(), Vex.createAttributes().build());
    }
}
