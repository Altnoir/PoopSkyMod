package com.altnoir.poopsky.init;

import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.providers.ProviderType;
import com.altnoir.abysslib.reginth.providers.loot.ReginthBlockLootTables;
import com.altnoir.abysslib.reginth.util.entry.BlockEntry;
import com.altnoir.abysslib.reginth.util.entry.FluidEntry;
import com.altnoir.abysslib.reginth.util.entry.ItemEntry;
import com.altnoir.abysslib.reginth.util.entry.RegistryEntry;
import com.altnoir.abysslib.reginth.util.nullness.NonNullBiConsumer;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.fluid.EndMatterLiquidBlock;
import com.altnoir.poopsky.content.block.fluid.UrineLiquidBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class PoFluids {
    public static final Identifier URINE_STILL_TEXTURE = PoopSky.loc("block/urine_liquid");
    public static final Identifier URINE_FLOWING_TEXTURE = PoopSky.loc("block/urine_liquid_flowing");
    private static final Reginth REGISTRATE = PoopSky.registrate();

    public static final RegistryEntry<FluidType, FluidType> URINE_FLUID_TYPE = REGISTRATE.simple(
            "urine",
            NeoForgeRegistries.Keys.FLUID_TYPES,
            PoFluids::createUrineFluidType);

    public static final FluidEntry<BaseFlowingFluid.Flowing> FLOWING_URINE = REGISTRATE
            .fluid("urine", URINE_STILL_TEXTURE, URINE_FLOWING_TEXTURE, URINE_FLUID_TYPE, PoFluids::createFlowingUrine)
            .source(PoFluids::createSourceUrine)
            .noBlock()
            .fluidProperties(properties -> properties
                    .slopeFindDistance(2)
                    .levelDecreasePerBlock(1)
                    .block(PoFluids.URINE_LIQUID))
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .bucket()
            .model(() -> (ctx, prov) -> {
            })
            .build()
            .register();

    public static final RegistryEntry<Fluid, FlowingFluid> URINE = REGISTRATE.get("urine", Registries.FLUID);
    public static final ItemEntry<BucketItem> URINE_BUCKET = ItemEntry.cast(REGISTRATE.get("urine_bucket", Registries.ITEM));
    public static final BlockEntry<UrineLiquidBlock> URINE_LIQUID = REGISTRATE
            .block("urine_liquid", properties -> new UrineLiquidBlock(URINE.get(), urineLiquidProperties(properties)))
            .blockstate(() -> (ctx, prov) -> {
            })
            .loot(ReginthBlockLootTables::dropSelf)
            .register();

    public static final Identifier END_MATTER_TEXTURE = PoopSky.loc("block/end_matter");
    public static final RegistryEntry<FluidType, FluidType> END_MATTER_FLUID_TYPE = REGISTRATE.simple(
            "end_matter", NeoForgeRegistries.Keys.FLUID_TYPES,
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("block.poopsky.end_matter")
                    .canConvertToSource(false)
                    .canPushEntity(false)
                    .canDrown(false)
                    .lightLevel(7)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

    public static final FluidEntry<BaseFlowingFluid.Flowing> FLOWING_END_MATTER = REGISTRATE
            .fluid("end_matter", END_MATTER_TEXTURE, END_MATTER_TEXTURE, END_MATTER_FLUID_TYPE, PoFluids::createFlowingEndMatter)
            .source(PoFluids::createSourceEndMatter)
            .noBlock()
            .fluidProperties(properties -> properties.block(PoFluids.END_MATTER_BLOCK))
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .bucket()
            .model(() -> (ctx, prov) -> {
            })
            .build()
            .register();

    public static final RegistryEntry<Fluid, FlowingFluid> END_MATTER = REGISTRATE.get("end_matter", Registries.FLUID);
    public static final ItemEntry<BucketItem> END_MATTER_BUCKET = ItemEntry.cast(REGISTRATE.get("end_matter_bucket", Registries.ITEM));
    public static final BlockEntry<EndMatterLiquidBlock> END_MATTER_BLOCK = REGISTRATE
            .block("end_matter", properties -> new EndMatterLiquidBlock(END_MATTER.get(), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .replaceable()
                    .noCollision()
                    .strength(100.0F)
                    .lightLevel(state -> 7)
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable()
                    .liquid()
                    .sound(SoundType.EMPTY)))
            .blockstate(() -> (ctx, prov) -> {
            })
            .register();

    // LiquidBlock 需要源和流动两种状态。两者均不传播，也不产生流速或倾斜的流动 UV。
    private static BaseFlowingFluid.Source createSourceEndMatter(BaseFlowingFluid.Properties properties) {
        return new BaseFlowingFluid.Source(properties) {
            @Override
            public void tick(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState blockState, FluidState state) {
            }

            @Override
            public Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState state) {
                return Vec3.ZERO;
            }
        };
    }

    private static BaseFlowingFluid.Flowing createFlowingEndMatter(BaseFlowingFluid.Properties properties) {
        return new BaseFlowingFluid.Flowing(properties) {
            @Override
            public void tick(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState blockState, FluidState state) {
            }

            @Override
            public Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState state) {
                return Vec3.ZERO;
            }
        };
    }

    private PoFluids() {
    }

    public static void register() {
    }

    private static FluidType createUrineFluidType() {
        return new FluidType(FluidType.Properties.create()
                .descriptionId("block.poopsky.urine_liquid")
                .fallDistanceModifier(0F)
                .canExtinguish(true)
                .supportsBoating(true)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
                .canHydrate(true)
                .canDrown(true)
                .canPushEntity(true)
                .lightLevel(7)
                .density(3000)
                .viscosity(6000)
        ) {
            @Override
            public boolean canConvertToSource(FluidState state, LevelReader reader, BlockPos pos) {
                if (reader instanceof ServerLevel level) {
                    return level.getGameRules().get(GameRules.WATER_SOURCE_CONVERSION);
                }
                return true;
            }

            @Override
            public double motionScale(Entity entity) {
                if (entity instanceof LivingEntity livingEntity && livingEntity.hasEffect(PoEffects.OMENER)) {
                    return 0.014D;
                }
                return 0.0023D;
            }
        };
    }

    private static BlockBehaviour.Properties urineLiquidProperties(BlockBehaviour.Properties properties) {
        return properties
                .mapColor(MapColor.COLOR_BROWN)
                .replaceable()
                .noCollision()
                .randomTicks()
                .strength(100.0F)
                .lightLevel(state -> 7)
                .pushReaction(PushReaction.DESTROY)
                .noLootTable()
                .liquid()
                .sound(SoundType.EMPTY);
    }

    private static BaseFlowingFluid.Source createSourceUrine(BaseFlowingFluid.Properties properties) {
        return new BaseFlowingFluid.Source(properties) {
            @Override
            public int getTickDelay(LevelReader level) {
                return 10;
            }
        };
    }

    private static BaseFlowingFluid.Flowing createFlowingUrine(BaseFlowingFluid.Properties properties) {
        return new BaseFlowingFluid.Flowing(properties) {
            @Override
            public int getTickDelay(LevelReader level) {
                return 10;
            }
        };
    }
}
