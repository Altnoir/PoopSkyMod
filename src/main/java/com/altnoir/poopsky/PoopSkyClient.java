package com.altnoir.poopsky;

import java.util.Set;
import java.util.List;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import com.altnoir.poopsky.compat.jei.PSJeiRecipeCache;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.client.multiplayer.ClientLevel;
import com.altnoir.poopsky.client.*;
import com.altnoir.poopsky.client.model.BakedModelEventHandler;
import com.altnoir.poopsky.client.model.SnailShellArmorModel;
import com.altnoir.poopsky.client.particle.*;
import com.altnoir.poopsky.client.renderer.*;
import com.altnoir.poopsky.client.sound.BlackHoleAmbientSound;
import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.block.Meal;
import com.altnoir.poopsky.content.block.ToiletFluid;
import com.altnoir.poopsky.content.block.abs.AbstractCompooperBlock;
import com.altnoir.poopsky.content.block.entity.BlackHoleBlockEntity;
import com.altnoir.poopsky.content.block.renderer.*;
import com.altnoir.poopsky.content.entity.model.FlyModel;
import com.altnoir.poopsky.content.entity.p.ToiletPlugEntity;
import com.altnoir.poopsky.content.entity.renderer.PoBoatRenderer;
import com.altnoir.poopsky.content.item.p.MealPlateItem;
import com.altnoir.poopsky.content.item.p.SnailShellItem;
import com.altnoir.poopsky.content.item.p.ToiletBlockItem;
import com.altnoir.poopsky.client.renderer.GachaponItemRenderer;
import com.altnoir.poopsky.content.item.renderer.GlassJarItemRenderer;
import com.altnoir.poopsky.content.item.renderer.ToiletPlugItemRenderer;
import com.altnoir.poopsky.game.client.ArcadeControlSession;
import com.altnoir.poopsky.game.client.arcade.ArcadeWorldScreenRenderer;
import com.altnoir.poopsky.impl.network.PlugActionPayload;
import com.altnoir.poopsky.impl.network.PlugDismountPayload;
import com.altnoir.poopsky.init.*;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.PlayerHeartTypeEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

@Mod(value = PoopSky.MOD_ID, dist = Dist.CLIENT)
public class PoopSkyClient {
    public PoopSkyClient(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.CLIENT_SPEC);
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        var gameEventBus = NeoForge.EVENT_BUS;
        PoopSkyClient.registerMod(modEventBus);
        PoopSkyClient.registerGame(gameEventBus);
    }

    public static void registerMod(IEventBus modEventBus) {
        BakedModelEventHandler.register(modEventBus);
        modEventBus.addListener(com.altnoir.poopsky.init.PoRenderTypes::registerPipelines);
        modEventBus.addListener(PoKeyBoardInput::registerKeyMappings);
        modEventBus.addListener(ArcadeWorldScreenRenderer::onRegisterReloadListeners);
        modEventBus.addListener(PoBedrockModelResources::onRegisterV2BedrockResources);
        modEventBus.addListener(ClientModEvents::modLoad);
        modEventBus.addListener(ClientModEvents::registerLayers);
        modEventBus.addListener(ChamberProjection::setup);
        modEventBus.addListener(ClientModEvents::registerRenderers);
        modEventBus.addListener(ClientModEvents::registerItemProperties);
        modEventBus.addListener(PoGuiRenderPipelines::register);
        modEventBus.addListener(ClientModEvents::registerParticleProviders);
        modEventBus.addListener(ClientModEvents::registerBlockColors);
        modEventBus.addListener(ClientModEvents::registerItemColors);
        modEventBus.addListener(ClientModEvents::registerBlockRenderBuffers);
        modEventBus.addListener(ClientModEvents::registerRecipeBookCategories);
        modEventBus.addListener(ClientModEvents::registerGuiOverlays);
        modEventBus.addListener(ClientModEvents::registerClientExtensions);
        modEventBus.addListener((RegisterClientTooltipComponentFactoriesEvent event) ->
                event.register(MealPlateItem.Preview.class, preview -> new MealTooltip(preview.meal().summary())));
    }

    public static void registerGame(IEventBus modEventBus) {
        BlackHoleBlockEntity.setClientLoadListener(BlackHoleAmbientSound::track);
        modEventBus.addListener(BlackHoleAmbientSound::onClientTick);
        modEventBus.addListener(EventPriority.LOWEST, BlackHoleLens::onRenderLevel);
        modEventBus.addListener(BlackHoleLens::onLoggingOut);
        modEventBus.addListener(ClientGameEvents::onScreenOpen);
        modEventBus.addListener(ClientGameEvents::onClientTick);
        modEventBus.addListener(DragonFruitWandMiningOverlay::onClientTick);
        modEventBus.addListener(ArcadeControlSession::onKeyInput);
        modEventBus.addListener(ClientGameEvents::onComputeFov);
        modEventBus.addListener(ClientGameEvents::onComputeFogColor);
        modEventBus.addListener(ClientGameEvents::onRenderFog);
        modEventBus.addListener(ClientGameEvents::onPlayerHeartType);
        modEventBus.addListener(ClientGameEvents::onRenderPlayer);
        modEventBus.addListener(TransferCamera::tick);
        modEventBus.addListener(TransferCamera::hud);
        modEventBus.addListener(TransferCamera::hand);
        modEventBus.addListener(TransferCamera::move);
        modEventBus.addListener(TransferCamera::interact);
        modEventBus.addListener(ChamberProjection::renderPortraits);
        modEventBus.addListener(ChamberProjection::tick);
        modEventBus.addListener(WormRenderer::preview);
        modEventBus.addListener(ChamberProjection::renderDeath);
        modEventBus.addListener(ArcadeWorldScreenRenderer::onRenderFrame);
        modEventBus.addListener(ArcadeWorldScreenRenderer::onClientTick);
        modEventBus.addListener(ArcadeWorldScreenRenderer::onLoggingOut);
        modEventBus.addListener(ArcadeWorldScreenRenderer::onLevelUnload);
        modEventBus.addListener(ToiletHighlightRenderer::onRenderLevel);
        modEventBus.addListener(VoidBlackHoleRenderer::onRenderLevel);
        modEventBus.addListener(VoidBlackHoleRenderer::onLoggingOut);
        modEventBus.addListener(PoopSkyWandPreview::onClientTick);
        modEventBus.addListener(PoopSkyWandPreview::onRenderLevel);
        modEventBus.addListener(MaggotsChunkLoaderBlockEntityRenderer::onLevelUnload);
        modEventBus.addListener(IntroController::onLoggingOut);
        modEventBus.addListener(IntroController::onSelectMusic);
        modEventBus.addListener(PoAnimationController::onLoggingOut);
        modEventBus.addListener(ArcadeControlSession::onKeyInput);
        modEventBus.addListener(ArcadeWorldScreenRenderer::onRenderFrame);
        modEventBus.addListener(ArcadeWorldScreenRenderer::onLoggingOut);
        modEventBus.addListener(PSJeiRecipeCache::update);
    }

    public static class ClientModEvents {
        public static void modLoad(final ModConfigEvent event) {
            ClientConfig.onLoad(event.getConfig());
        }

        public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(FlyModel.LAYER_LOCATION, FlyModel::createBodyLayer);
            event.registerLayerDefinition(FlyModel.SADDLE_LAYER_LOCATION, FlyModel::createBodyLayer);
            event.registerLayerDefinition(PoBoatRenderer.boatLayer("ginkgo"), BoatModel::createBoatModel);
            event.registerLayerDefinition(PoBoatRenderer.chestBoatLayer("ginkgo"), BoatModel::createChestBoatModel);
            event.registerLayerDefinition(PoBoatRenderer.boatLayer("primo"), BoatModel::createBoatModel);
            event.registerLayerDefinition(PoBoatRenderer.chestBoatLayer("primo"), BoatModel::createChestBoatModel);
        }

        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(PoBlockEntityType.COBBLESTONER.get(), CobblestonerBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(PoBlockEntityType.MEAL_PLATE.get(), MealPlateRenderer::new);
            event.registerBlockEntityRenderer(PoBlockEntityType.GLASS_JAR.get(), GlassJarBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(PoBlockEntityType.PEDESTAL.get(), PedestalBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(PoBlockEntityType.OMINOUS_ALTAR.get(), OminousAltarBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(PoBlockEntityType.PENROSE_RECEIVER.get(), PenroseReceiverRenderer::new);
            event.registerBlockEntityRenderer(PoBlockEntityType.ANUS.get(), WormRenderer::new);
            event.registerBlockEntityRenderer(PoBlockEntityType.REGENERATION_CHAMBER.get(), RegenerationChamberRenderer::new);
            event.registerBlockEntityRenderer(PoBlockEntityType.BLACK_HOLE.get(), BlackHoleBlockEntityRenderer::new);
        }

        public static void registerGuiOverlays(RegisterGuiLayersEvent event) {
            event.registerBelow(VanillaGuiLayers.CAMERA_OVERLAYS, PoopSky.loc("time_bell_overlay"), TimeBellOverlay::render);
        }

        public static void registerItemProperties(RegisterRangeSelectItemModelPropertyEvent event) {
            event.register(PoopSky.loc("toilet_type"), ToiletTypeProperty.MAP_CODEC);
            event.register(PoopSky.loc("filled"), MealPlateProperty.CODEC);
        }

        public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(PoParticles.POOP_PARTICLE.get(), PoopParticle.Provider::new);
            event.registerSpriteSet(PoParticles.TOILET_PARTICLE.get(), ToiletParticle.Provider::new);
            event.registerSpriteSet(PoParticles.DEATH_BLIGHT.get(), DeathBlightParticle.Provider::new);
            event.registerSpriteSet(PoParticles.DUNG_BEETLE_SPARKLE.get(), DungBeetleSparkleParticle.Provider::new);
            event.registerSpriteSet(PoParticles.DUNG_BEETLE_GOLD_SPARKLE.get(), DungBeetleGoldParticle.Provider::new);
            event.registerSpriteSet(PoParticles.LEAVES_PARTICLE.get(), LeavesParticle.Provider::new);
        }

        public static void registerBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
            event.register(List.of(BlockTintSources.constant(-1), new BlockTintSource() {
                @Override
                public int color(BlockState state) {
                    return state.getValue(AbstractCompooperBlock.LEVEL) == AbstractCompooperBlock.MIN_LEVEL
                            ? 0x47311A
                            : 0x3F76E4;
                }

                @Override
                public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                    return state.getValue(AbstractCompooperBlock.LEVEL) == AbstractCompooperBlock.MIN_LEVEL
                            ? 0x47311A
                            : BiomeColors.getAverageWaterColor(level, pos);
                }

                @Override
                public Set<Property<?>> relevantProperties() {
                    return Set.of(AbstractCompooperBlock.LEVEL);
                }
            }), PoBlocks.WATER_COMPOOPER.get());
        }

        public static void registerItemColors(RegisterColorHandlersEvent.ItemTintSources event) {
            event.register(PoopSky.loc("water_compooper"), WaterCompooperTintSource.MAP_CODEC);
        }

        public static void registerBlockRenderBuffers(RegisterRenderBuffersEvent event) {
            event.registerRenderBuffer(PoRenderTypes.blackHole());
            event.registerRenderBuffer(RenderTypes.lightning());
            event.registerRenderBuffer(PoRenderTypes.chunkLoaderGlow());
        }

        public static void registerRecipeBookCategories(RegisterRecipeBookSearchCategoriesEvent event) {
        }

        public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
            event.registerBlock(ToiletClientBlockExtensions.INSTANCE, PoBlocks.WOODEN_TOILET.get(), PoBlocks.HARD_TOILET.get());

        }
    }

    private static final class ToiletTypeProperty implements RangeSelectItemModelProperty {
        private static final MapCodec<ToiletTypeProperty> MAP_CODEC = MapCodec.unit(new ToiletTypeProperty());

        @Override
        public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
            ToiletType type = stack.get(PoComponents.TOILET_TYPE.get());
            if (type == null) {
                return 0.0F;
            }
            int index = 0;
            for (ToiletType candidate : ToiletType.getByCategory(type.category()).values()) {
                if (candidate.equals(type)) {
                    return index;
                }
                index++;
            }
            return 0.0F;
        }

        @Override
        public MapCodec<ToiletTypeProperty> type() {
            return MAP_CODEC;
        }
    }

    public static final class WaterCompooperTintSource implements ItemTintSource {
        public static final WaterCompooperTintSource INSTANCE = new WaterCompooperTintSource();
        public static final MapCodec<WaterCompooperTintSource> MAP_CODEC = MapCodec.unit(INSTANCE);

        private WaterCompooperTintSource() {
        }

        @Override
        public int calculate(ItemStack stack, ClientLevel level, LivingEntity entity) {
            return ARGB.opaque(0x3F76E4);
        }

        @Override
        public MapCodec<WaterCompooperTintSource> type() {
            return MAP_CODEC;
        }
    }

    private static final class MealPlateProperty implements RangeSelectItemModelProperty {
        private static final MapCodec<MealPlateProperty> CODEC = MapCodec.unit(new MealPlateProperty());

        @Override
        public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
            return Meal.of(stack).isEmpty() ? 0 : 1;
        }

        @Override
        public MapCodec<MealPlateProperty> type() {
            return CODEC;
        }
    }

    public static class ClientGameEvents {
        public static Holder<WorldPreset> originalDefaultWorldPreset;

        public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
            if (!(event.getRenderState().chestEquipment.getItem() instanceof SnailShellItem)) {
                return;
            }
            if (!(event.getRenderer().getModel() instanceof PlayerModel model)) return;
            model.leftLeg.visible = false;
            model.rightLeg.visible = false;
            model.leftPants.visible = false;
            model.rightPants.visible = false;
        }

        public static void onScreenOpen(ScreenEvent.Opening event) {
            if (event.getNewScreen() instanceof CreateWorldScreen screen) {
                var uiState = screen.getUiState();
                var originalPreset = uiState.getWorldType().preset();

                if (originalPreset != null) {
                    if (originalDefaultWorldPreset == null) {
                        originalDefaultWorldPreset = originalPreset;
                    }
                    if (originalDefaultWorldPreset.unwrapKey().equals(originalPreset.unwrapKey())) {
                        uiState.getSettings()
                                .worldgenLoadContext()
                                .lookupOrThrow(Registries.WORLD_PRESET)
                                .get(PoWorldPreset.overrideDefaultWorldPreset())
                                .ifPresent(voidWorldPreset -> uiState.setWorldType(
                                        new WorldCreationUiState.WorldTypeEntry(voidWorldPreset)));
                    }
                }
            }
        }

        public static void onComputeFov(ViewportEvent.ComputeFov event) {
            double multiplier = TimeBellOverlay.getFovMultiplier() * ArcadeControlSession.getFovMultiplier();
            if (multiplier != 1.0) {
                event.setFOV((float) Math.min(event.getFOV() * multiplier, TimeBellOverlay.MAX_FOV));
            }
        }

        public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
            FluidFog fog = cameraFog(event.getCamera());
            if (fog == FluidFog.NONE) return;
            if (fog == FluidFog.END_MATTER) {
                event.setRed(0.145F);
                event.setGreen(0.082F);
                event.setBlue(0.314F);
                return;
            }

            event.setRed(0.5255F);
            event.setGreen(0.3804F);
            event.setBlue(0.1765F);
        }

        public static void onRenderFog(ViewportEvent.RenderFog event) {
            Camera camera = event.getCamera();
            FluidFog fog = cameraFog(camera);
            if (fog == FluidFog.NONE) return;
            if (fog == FluidFog.END_MATTER) {
                event.setNearPlaneDistance(-1.0F);
                event.setFarPlaneDistance(Math.min(event.getFarPlaneDistance(), 12.0F));
                
                return;
            }

            boolean hasOmener = camera.entity() instanceof LivingEntity livingEntity
                    && livingEntity.hasEffect(PoEffects.OMENER);
            event.setNearPlaneDistance(hasOmener ? 0.0F : 0.25F);
            event.setFarPlaneDistance(hasOmener ? 5.0F : 1.0F);
            
        }

        private static FluidFog cameraFog(Camera camera) {
            var level = camera.entity().level();
            var pos = camera.blockPosition();
            var state = level.getFluidState(pos);
            if (state.isEmpty()) return FluidFog.NONE;
            var type = state.getFluidType();
            FluidFog fog;
            if (type == PoFluids.END_MATTER_FLUID_TYPE.get()) {
                fog = FluidFog.END_MATTER;
            } else if (type == PoFluids.URINE_FLUID_TYPE.get()) {
                fog = FluidFog.URINE;
            } else {
                return FluidFog.NONE;
            }
            return camera.position().y < pos.getY() + state.getHeight(level, pos) ? fog : FluidFog.NONE;
        }

        private enum FluidFog {
            NONE, URINE, END_MATTER
        }

        public static void onPlayerHeartType(PlayerHeartTypeEvent event) {
            if (event.getEntity().hasEffect(PoEffects.DEATH_BLIGHT)) {
                event.setType(Gui.HeartType.WITHERED);
            }
        }

        public static void onClientTick(ClientTickEvent.Pre event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;

            boolean isRidingPlug = mc.player.getVehicle() instanceof ToiletPlugEntity;

            while (PoKeyBoardInput.USE_PLUG_KEY.consumeClick()) {
                ClientPacketDistributor.sendToServer(new PlugActionPayload());
            }
            if (isRidingPlug && PoKeyBoardInput.DISMOUNT_PLUG_KEY.consumeClick()) {
                ClientPacketDistributor.sendToServer(new PlugDismountPayload());
            }
        }
    }
}
