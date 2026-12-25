package com.altnoir.poopsky.init;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.block.Meal;
import com.altnoir.poopsky.content.block.ToiletComponent;
import com.altnoir.poopsky.content.item.p.ClayFigureItem.Owner;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PoComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, PoopSky.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Owner>> CLONE_OWNER =
            COMPONENTS.registerComponentType("clone_owner", builder -> builder
                    .persistent(Owner.CODEC)
                    .networkSynchronized(Owner.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Meal>> MEAL =
            COMPONENTS.registerComponentType("meal", builder -> builder
                    .persistent(Meal.CODEC)
                    .networkSynchronized(Meal.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ToiletComponent>> TOILET_COMPONENT =
            COMPONENTS.registerComponentType("toilet_component", builder -> builder
                    .persistent(ToiletComponent.BASIC_CODEC)
                    .networkSynchronized(ToiletComponent.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> FLY_TYPE =
            COMPONENTS.registerComponentType("fly_type", builder -> builder
                    .persistent(ExtraCodecs.NON_EMPTY_STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> WORM_START =
            COMPONENTS.registerComponentType("worm_start", builder -> builder
                    .persistent(CustomData.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG.map(CustomData::of, CustomData::copyTag)));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> PIGSTY_PIG =
            COMPONENTS.registerComponentType("pigsty_pig", builder -> builder
                    .persistent(CustomData.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG.map(CustomData::of, CustomData::copyTag)));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ToiletType>> TOILET_TYPE =
            COMPONENTS.registerComponentType("toilet_type", builder -> builder
                    .persistent(ToiletType.CODEC)
                    .networkSynchronized(ToiletType.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> GACHAPON_COLOR =
            COMPONENTS.registerComponentType("gachapon_color", builder -> builder
                    .persistent(ExtraCodecs.NON_EMPTY_STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> GACHAPON_MOB =
            COMPONENTS.registerComponentType("gachapon_mob", builder -> builder
                    .persistent(ExtraCodecs.NON_EMPTY_STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
            );

    public static void register(IEventBus eventBus) {
        COMPONENTS.register(eventBus);
    }
}
