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
}
