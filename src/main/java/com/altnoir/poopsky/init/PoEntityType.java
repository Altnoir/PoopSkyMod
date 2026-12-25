package com.altnoir.poopsky.init;

import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.providers.ProviderType;
import com.altnoir.abysslib.reginth.util.entry.EntityEntry;
import com.altnoir.abysslib.reginth.util.nullness.NonNullBiConsumer;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.entity.p.*;
import com.altnoir.poopsky.content.entity.renderer.*;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.world.entity.MobCategory;

public class PoEntityType {
    private static final Reginth REGISTRATE = PoopSky.registrate();

    public static final EntityEntry<ToiletPlugEntity> TOILET_PLUG = REGISTRATE
            .entity("toilet_plug", ToiletPlugEntity::new, MobCategory.MISC)
            .properties(properties -> properties
                    .fireImmune()
                    .clientTrackingRange(10)
                    .sized(0.75F, 0.35F))
            .renderer(() -> ToiletPlugRenderer::new)
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .register();

    public static final EntityEntry<PoolimeEntity> POOLIME = REGISTRATE
            .entity("poolime", PoolimeEntity::new, MobCategory.MONSTER)
            .properties(properties -> properties
                    .sized(0.52F, 0.52F)
                    .eyeHeight(0.325F)
                    .spawnDimensionsScale(4.0F)
                    .clientTrackingRange(10))
            .renderer(() -> PoolimeRenderer::new)
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .register();

    public static final EntityEntry<FlyEntity> FLY = REGISTRATE
            .entity("fly", FlyEntity::new, MobCategory.CREATURE)
            .properties(properties -> properties
                    .sized(0.5F, 0.6F)
                    .eyeHeight(0.3F)
                    .passengerAttachments(0.625F)
                    .clientTrackingRange(8))
            .renderer(() -> FlyRenderer::new)
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .register();

    public static final EntityEntry<ExplosiveChickenEntity> POP_CHICKEN = REGISTRATE
            .entity("pop_chicken", ExplosiveChickenEntity::new, MobCategory.CREATURE)
            .properties(properties -> properties
                    .sized(0.4F, 0.7F)
                    .eyeHeight(0.644F)
                    .clientTrackingRange(10))
            .renderer(() -> PopChickenRenderer::new)
            .lang("POP Chicken")
            .register();

    public static final EntityEntry<SnailEntity> SNAIL = REGISTRATE
            .entity("snail", SnailEntity::new, MobCategory.CREATURE)
            .properties(properties -> properties
                    .sized(0.65F, 0.55F)
                    .eyeHeight(0.35F)
                    .clientTrackingRange(8))
            .renderer(() -> SnailRenderer::new)
            .lang("Snail")
            .register();

    public static final EntityEntry<DungBeetleEntity> DUNG_BEETLE = REGISTRATE
            .entity("dung_beetle", DungBeetleEntity::new, MobCategory.CREATURE)
            .properties(properties -> properties
                    // Keep the box inside the gap to the rolling ball even at diagonal yaw.
                    .sized(0.5F, 0.65F)
                    .eyeHeight(0.35F)
                    .clientTrackingRange(8))
            .renderer(() -> DungBeetleRenderer::new)
            .lang("Dung Beetle")
            .register();

    public static final EntityEntry<ChairEntity> STOOL = REGISTRATE
            .entity("stool_entity", ChairEntity::new, MobCategory.MISC)
            .properties(properties -> properties
                    .sized(0.5F, 0.5F))
            .renderer(() -> ChairRenderer::new)
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .register();

    public static final EntityEntry<FlushToiletEntity> FLUSH_TOILET = REGISTRATE
            .entity("flush_toilet_entity", FlushToiletEntity::new, MobCategory.MISC)
            .properties(properties -> properties
                    .sized(0.5F, 0.5F))
            .renderer(() -> FlushToiletRenderer::new)
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .register();

    public static final EntityEntry<FlushToiletCartEntity> FLUSH_TOILET_CART = REGISTRATE
            .entity("flush_toilet_cart", FlushToiletCartEntity::new, MobCategory.MISC)
            .properties(properties -> properties
                    .sized(0.75F, 0.5F)
                    .eyeHeight(0.375F)
                    .updateInterval(1)
                    .clientTrackingRange(10))
            .renderer(() -> FlushToiletCartRenderer::new)
            .lang("Flush Toilet Cart")
            .register();
    public static final EntityEntry<FlushToiletCartEntity> GOLDEN_FLUSH_TOILET_CART = REGISTRATE
            .entity("golden_flush_toilet_cart", FlushToiletCartEntity::new, MobCategory.MISC)
            .properties(properties -> properties
                    .sized(0.75F, 0.5F)
                    .eyeHeight(0.375F)
                    .updateInterval(1)
                    .clientTrackingRange(10))
            .renderer(() -> FlushToiletCartRenderer::new)
            .lang("Golden Flush Toilet Cart")
            .register();

    public static final EntityEntry<PoopTntEntity> POOP_TNT = REGISTRATE
            .<PoopTntEntity>entity("poop_tnt", PoopTntEntity::new, MobCategory.MISC)
            .properties(properties -> properties
                    .sized(0.75F, 0.75F)
                    .eyeHeight(0.15F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .fireImmune())
            .renderer(() -> PoopTntRenderer::new)
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .register();

    public static final EntityEntry<PopTntMinecartEntity> POP_TNT_MINECART = REGISTRATE
            .entity("pop_tnt_minecart", PopTntMinecartEntity::new, MobCategory.MISC)
            .properties(properties -> properties
                    .sized(0.98F, 0.7F)
                    .clientTrackingRange(8)
                    .updateInterval(3))
            .renderer(() -> TntMinecartRenderer::new)
            .lang("Minecart with POP")
            .register();

    public static final EntityEntry<PoBoatEntity> GINKGO_BOAT = REGISTRATE
            .<PoBoatEntity>entity("ginkgo_boat",
                    (type, level) -> new PoBoatEntity(PoItems.GINKGO_BOAT.get(), type, level), MobCategory.MISC)
            .properties(properties -> properties
                    .sized(1.375F, 0.5625F)
                    .eyeHeight(0.5625F)
                    .clientTrackingRange(10))
            .renderer(() -> PoBoatRenderer.provider("ginkgo", false))
            .register();
    public static final EntityEntry<PoBoatEntity> PRIMO_BOAT = REGISTRATE
            .<PoBoatEntity>entity("primo_boat",
                    (type, level) -> new PoBoatEntity(PoItems.PRIMO_BOAT.get(), type, level), MobCategory.MISC)
            .properties(properties -> properties
                    .sized(1.375F, 0.5625F)
                    .eyeHeight(0.5625F)
                    .clientTrackingRange(10))
            .renderer(() -> PoBoatRenderer.provider("primo", false))
            .register();

    public static final EntityEntry<PoChestBoatEntity> GINKGO_CHEST_BOAT = REGISTRATE
            .<PoChestBoatEntity>entity("ginkgo_chest_boat",
                    (type, level) -> new PoChestBoatEntity(PoItems.GINKGO_CHEST_BOAT.get(), type, level), MobCategory.MISC)
            .properties(properties -> properties
                    .sized(1.375F, 0.5625F)
                    .eyeHeight(0.5625F)
                    .clientTrackingRange(10))
            .renderer(() -> PoBoatRenderer.provider("ginkgo", true))
            .lang("Ginkgo Boat with Chest")
            .register();
    public static final EntityEntry<PoChestBoatEntity> PRIMO_CHEST_BOAT = REGISTRATE
            .<PoChestBoatEntity>entity("primo_chest_boat",
                    (type, level) -> new PoChestBoatEntity(PoItems.PRIMO_CHEST_BOAT.get(), type, level), MobCategory.MISC)
            .properties(properties -> properties
                    .sized(1.375F, 0.5625F)
                    .eyeHeight(0.5625F)
                    .clientTrackingRange(10))
            .renderer(() -> PoBoatRenderer.provider("primo", true))
            .lang("Primo Boat with Chest")
            .register();

    public static final EntityEntry<GachaponEntity> GACHAPON = REGISTRATE
            .entity("gachapon", GachaponEntity::create, MobCategory.MISC)
            .properties(properties -> properties
                    .sized(0.5F, 0.75F)
                    .eyeHeight(0.375F)
                    .clientTrackingRange(10))
            .renderer(() -> GachaponRenderer::new)
            .lang("Gachapon")
            .register();

    public static final EntityEntry<BlackHoleEntity> BLACK_HOLE = REGISTRATE
            .entity("black_hole", BlackHoleEntity::new, MobCategory.MISC)
            .properties(properties -> properties
                    .sized(0.45F, 0.45F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .fireImmune())
            .renderer(() -> BlackHoleEntityRenderer::new)
            .lang("Black Hole")
            .register();

    public static void register() {
    }
}
