package com.bioforge;

import com.mojang.serialization.Codec;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    private ModDataComponents() {
    }

    public static final DeferredRegister.DataComponents REGISTRAR =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, BioForgeMod.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> TRAITS =
            REGISTRAR.registerComponentType("traits", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> EXPRESSION =
            REGISTRAR.registerComponentType("expression", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    /** 批次污染值，0~100。超过 50 时摇床培养会报废。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CONTAMINATION =
            REGISTRAR.registerComponentType("contamination", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /**
     * 阶段2：重组质粒/工程菌株携带的基因槽位。
     * 以逗号分隔的性状 ID 存储，例如 "yield_up,stress_tolerant"。
     * 单方块编辑器按填入数量动态开放 3~5 个槽位，最多记录 5 个性状。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> GENE_SLOTS =
            REGISTRAR.registerComponentType("gene_slots", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** 单个基因片段携带的性状 ID，由基因提取器按生物来源写入。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> GENE_TRAIT =
            REGISTRAR.registerComponentType("gene_trait", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** 组织样本的生物来源 ID，例如 minecraft:frog。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> GENE_SOURCE =
            REGISTRAR.registerComponentType("gene_source", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));
}
