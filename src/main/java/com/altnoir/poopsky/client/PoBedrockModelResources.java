package com.altnoir.poopsky.client;

import com.altnoir.poopsky.PoopSky;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.baked.BakerOptions;
import com.github.mcmodderanchor.simplebedrockmodel.v2.event.RegisterV2BedrockResourcesEvent;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

public final class PoBedrockModelResources {
    public static final ResourceLocation FLUSH_TOILET_CART = PoopSky.loc("flush_toilet_cart.geo");
    public static final ResourceLocation GACHAPON = PoopSky.loc("gachapon.geo");
    public static final ResourceLocation SNAIL_MODEL = PoopSky.loc("snail.geo");
    public static final ResourceLocation SNAIL_POWER_MODEL = PoopSky.loc("snail_power.geo");
    public static final ResourceLocation SNAIL_ANIMATION = PoopSky.loc("snail.animation");
    public static final ResourceLocation MAGGOT_MODEL = PoopSky.loc("maggot.geo");
    public static final ResourceLocation POP_CHICKEN_MODEL = PoopSky.loc("pop_chicken.geo");
    public static final ResourceLocation DUNG_BEETLE_MODEL = PoopSky.loc("dung_beetle.geo");
    public static final ResourceLocation TOILET_PLUG_MODEL = PoopSky.loc("toilet_plug.geo");
    public static final ResourceLocation PENROSE_RING = PoopSky.loc("penrose_ring.geo");

    private PoBedrockModelResources() {
    }

    public static void onRegisterV2BedrockResources(RegisterV2BedrockResourcesEvent event) {
        event.treeModel(FLUSH_TOILET_CART)
                .register();
        event.treeModel(PENROSE_RING)
                .register();
        event.bakedModel(GACHAPON)
                .register();
        event.bakedModel(SNAIL_MODEL)
                .animation(SNAIL_ANIMATION)
                .register();
        event.bakedModel(SNAIL_POWER_MODEL)
                .animation(SNAIL_ANIMATION)
                .register();
        event.bakedModel(MAGGOT_MODEL)
                .options(BakerOptions.ofAnimatedBones(Set.of(
                        "bodyPart_0",
                        "bodyPart_1",
                        "bodyPart_2",
                        "bodyPart_3",
                        "bodyPart_4",
                        "bodyPart_5",
                        "bodyPart_6"
                )))
                .register();
        event.bakedModel(TOILET_PLUG_MODEL)
                .register();
        event.bakedModel(POP_CHICKEN_MODEL)
                .options(BakerOptions.ofAnimatedBones(Set.of("left", "right")))
                .register();
        event.bakedModel(DUNG_BEETLE_MODEL)
                .options(BakerOptions.ofAnimatedBones(Set.of("left_1", "left_2", "left_3", "right_1", "right_2", "right_3")))
                .register();
    }
}
