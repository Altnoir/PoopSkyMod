package com.altnoir.poopsky;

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
import com.altnoir.poopsky.content.item.renderer.GachaponItemRenderer;
import com.altnoir.poopsky.content.item.renderer.GlassJarItemRenderer;
import com.altnoir.poopsky.content.item.renderer.ToiletPlugItemRenderer;
import com.altnoir.poopsky.game.client.ArcadeControlSession;
import com.altnoir.poopsky.game.client.arcade.ArcadeWorldScreenRenderer;
import com.altnoir.poopsky.impl.network.PlugActionPayload;
import com.altnoir.poopsky.impl.network.PlugDismountPayload;
import com.altnoir.poopsky.init.*;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.RecipeBookCategories;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.ChestBoatModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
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
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerHeartTypeEvent;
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
        modEventBus.addListener(PoKeyBoardInput::registerKeyMappings);
        modEventBus.addListener(ArcadeWorldScreenRenderer::onRegisterReloadListeners);
        modEventBus.addListener(PoBedrockModelResources::onRegisterV2BedrockResources);
        modEventBus.addListener(ClientModEvents::modLoad);
        modEventBus.addListener(ClientModEvents::registerLayers);
        modEventBus.addListener(ChamberProjection::setup);
        modEventBus.addListener(ClientModEvents::registerRenderers);
        modEventBus.addListener(BlackHoleRenderer::registerShader);
        modEventBus.addListener(BlackHoleLens::registerShader);
        modEventBus.addListener(VoidBlackHoleRenderer::registerShader);
        modEventBus.addListener(VoidPenroseBlockRenderer::registerShader);
        modEventBus.addListener(ClientModEvents::registerFluidRenderTypes);
        modEventBus.addListener(ClientModEvents::registerItemProperties);
        modEventBus.addListener(ClientModEvents::registerRenderTypes);
        modEventBus.addListener(ClientModEvents::registerParticleProviders);
        modEventBus.addListener(ClientModEvents::registerRecipeBookCategories);
        modEventBus.addListener(ClientModEvents::registerBlockColors);
        modEventBus.addListener(ClientModEvents::registerItemColors);
        modEventBus.addListener(ClientModEvents::registerBlockRenderBuffers);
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
        modEventBus.addListener(EventPriority.LOWEST, VoidBlackHoleRenderer::onComputeFov);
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
    }

    public static class ClientModEvents {
        public static void modLoad(final ModConfigEvent event) {
            ClientConfig.onLoad(event.getConfig());
        }

        public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(FlyModel.LAYER_LOCATION, FlyModel::createFlyBodyLayer);
            event.registerLayerDefinition(FlyModel.SADDLE_LAYER_LOCATION, FlyModel::createSaddleLayer);
            event.registerLayerDefinition(PoBoatRenderer.boatLayer("ginkgo"), BoatModel::createBodyModel);
            event.registerLayerDefinition(PoBoatRenderer.chestBoatLayer("ginkgo"), ChestBoatModel::createBodyModel);
            event.registerLayerDefinition(PoBoatRenderer.boatLayer("primo"), BoatModel::createBodyModel);
            event.registerLayerDefinition(PoBoatRenderer.chestBoatLayer("primo"), ChestBoatModel::createBodyModel);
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

        public static void registerFluidRenderTypes(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemBlockRenderTypes.setRenderLayer(PoFluids.URINE.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(PoFluids.FLOWING_URINE.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(PoFluids.END_MATTER.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(PoFluids.FLOWING_END_MATTER.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(PoBlocks.GLASS_JAR.get(), RenderType.translucent());
            });
        }

        public static void registerGuiOverlays(RegisterGuiLayersEvent event) {
            event.registerBelow(VanillaGuiLayers.CAMERA_OVERLAYS, PoopSky.loc("time_bell_overlay"), TimeBellOverlay::render);
        }

        public static void registerRenderTypes(RegisterNamedRenderTypesEvent event) {
            event.register(PoopSky.loc("poop_empty_log"), RenderType.cutout(), RenderType.entityCutout(PoBlocks.POOP_EMPTY_LOG.getId()));
        }

        public static void registerRecipeBookCategories(RegisterRecipeBookCategoriesEvent event) {
            event.registerRecipeCategoryFinder(PoRecipes.SIEVE.type().get(), recipe -> RecipeBookCategories.UNKNOWN);
            event.registerRecipeCategoryFinder(PoRecipes.FLY_BARREL.type().get(), recipe -> RecipeBookCategories.UNKNOWN);
            event.registerRecipeCategoryFinder(PoRecipes.BREEDING_CHEST.type().get(), recipe -> RecipeBookCategories.UNKNOWN);
            event.registerRecipeCategoryFinder(PoRecipes.POP_EXPLOSION.type().get(), recipe -> RecipeBookCategories.UNKNOWN);
            event.registerRecipeCategoryFinder(PoRecipes.ANAL_PRESSING.type().get(), recipe -> RecipeBookCategories.UNKNOWN);
        }

        public static void registerItemProperties(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemProperties.register(PoBlocks.MEAL_PLATE.asItem(), PoopSky.loc("filled"),
                        (stack, level, entity, seed) -> Meal.of(stack).isEmpty() ? 0F : 1F);
                for (Item item : PoItems.getAllItems()) {
                    if (item instanceof ToiletBlockItem && item != Items.AIR) {
                        ItemProperties.register(item, PoopSky.loc("toilet_type"),
                                (stack, level, entity, seed) -> {
                                    ToiletType type = stack.get(PoComponents.TOILET_TYPE.get());
                                    if (type == null) return 0;
                                    var categoryTypes = ToiletType.getByCategory(type.category());
                                    int localIndex = 0;
                                    for (var entry : categoryTypes.entrySet()) {
                                        if (entry.getValue().equals(type)) return (float) localIndex;
                                        localIndex++;
                                    }
                                    return 0;
                                });
                    }
                }
            });
        }

        public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(PoParticles.POOP_PARTICLE.get(), PoopParticle.Provider::new);
            event.registerSpriteSet(PoParticles.TOILET_PARTICLE.get(), ToiletParticle.Provider::new);
            event.registerSpriteSet(PoParticles.DEATH_BLIGHT.get(), DeathBlightParticle.Provider::new);
            event.registerSpriteSet(PoParticles.DUNG_BEETLE_SPARKLE.get(), DungBeetleSparkleParticle.Provider::new);
            event.registerSpriteSet(PoParticles.DUNG_BEETLE_GOLD_SPARKLE.get(), DungBeetleGoldParticle.Provider::new);
            event.registerSpriteSet(PoParticles.LEAVES_PARTICLE.get(), LeavesParticle.provider());
        }

        public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
            event.register((state, world, pos, tint) -> {
                if (tint != 1 || ToiletFluid.of(state) != ToiletFluid.WATER) return -1;
                if (world == null || pos == null) return 0xFF3F76E4;
                return IClientFluidTypeExtensions.of(Fluids.WATER).getTintColor(Fluids.WATER.defaultFluidState(), world, pos);
            }, PoBlocks.WOODEN_TOILET.get(), PoBlocks.HARD_TOILET.get());
            event.register((state, world, pos, tintIndex) -> {
                if (tintIndex == 1) {
                    if (state.getValue(AbstractCompooperBlock.LEVEL) != AbstractCompooperBlock.MIN_LEVEL) {
                        return world != null && pos != null
                                ? BiomeColors.getAverageWaterColor(world, pos)
                                : 0x3F76E4;
                    }
                    return 0x47311A;
                }
                return -1;
            }, PoBlocks.WATER_COMPOOPER.get());
        }

        public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
            event.register((stack, tintIndex) -> tintIndex == 1 ? 0x3F76E4 : -1, PoBlocks.WATER_COMPOOPER.get());
        }

        public static void registerBlockRenderBuffers(RegisterRenderBuffersEvent event) {
            event.registerRenderBuffer(PoRenderTypes.blackHole());
            event.registerRenderBuffer(RenderType.translucent());
            event.registerRenderBuffer(RenderType.lightning());
            event.registerRenderBuffer(PoRenderTypes.chunkLoaderGlow());
        }

        public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
            event.registerBlock(ToiletClientBlockExtensions.INSTANCE, PoBlocks.WOODEN_TOILET.get(), PoBlocks.HARD_TOILET.get());

            event.registerItem(new IClientItemExtensions() {
                private final SnailShellArmorModel model = new SnailShellArmorModel();

                @Override
                public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                        EquipmentSlot slot, HumanoidModel<?> original) {
                    return model;
                }
            }, PoItems.SNAIL_SHELL.get(), PoItems.RED_SNAIL_SHELL.get(),
                    PoItems.BROWN_SNAIL_SHELL.get(), PoItems.BLACK_SNAIL_SHELL.get());

            var toiletPlugRenderer = new ToiletPlugItemRenderer();
            event.registerItem(new IClientItemExtensions() {
                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return toiletPlugRenderer;
                }
            }, PoItems.TOILET_PLUG.get());

            var gachaponItemRenderer = new GachaponItemRenderer();
            event.registerItem(new IClientItemExtensions() {
                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return gachaponItemRenderer;
                }
            }, PoItems.GACHAPON.get());

            var glassJarRenderer = new GlassJarItemRenderer();
            event.registerItem(new IClientItemExtensions() {
                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return glassJarRenderer;
                }
            }, PoBlocks.GLASS_JAR.asItem());

            event.registerFluidType(new IClientFluidTypeExtensions() {
                @Override
                public @NotNull ResourceLocation getStillTexture() {
                    return PFluidTypes.URINE_STILL_TEXTURE;
                }

                @Override
                public @NotNull ResourceLocation getFlowingTexture() {
                    return PFluidTypes.URINE_FLOWING_TEXTURE;
                }

                @Override
                public ResourceLocation getOverlayTexture() {
                    return null;
                }
            }, PFluidTypes.URINE_FLUID_TYPE.get());
            event.registerFluidType(new IClientFluidTypeExtensions() {
                @Override
                public @NotNull ResourceLocation getStillTexture() {
                    return PoFluids.END_MATTER_TEXTURE;
                }

                @Override
                public @NotNull ResourceLocation getFlowingTexture() {
                    return PoFluids.END_MATTER_TEXTURE;
                }
            }, PoFluids.END_MATTER_FLUID_TYPE.get());
        }
    }

    public static class ClientGameEvents {
        public static Holder<WorldPreset> originalDefaultWorldPreset;

        public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
            if (!(event.getEntity().getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SnailShellItem)) {
                return;
            }
            PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
            model.leftLeg.visible = false;
            model.rightLeg.visible = false;
            model.leftPants.visible = false;
            model.rightPants.visible = false;
        }

        public static void onScreenOpen(ScreenEvent.Opening event) {
            if (ArcadeControlSession.isActive()) {
                ArcadeControlSession.exit();
            }
            if (event.getNewScreen() instanceof CreateWorldScreen screen) {
                var uiState = screen.getUiState();
                var originalPreset = uiState.getWorldType().preset();

                if (originalPreset != null) {
                    if (originalDefaultWorldPreset == null) {
                        originalDefaultWorldPreset = originalPreset;
                    }
                    if (originalDefaultWorldPreset.unwrapKey().equals(originalPreset.unwrapKey())) {
                        var voidWorldPreset = uiState.getSettings().worldgenLoadContext().registryOrThrow(Registries.WORLD_PRESET).getHolder(PoWorldPreset.overrideDefaultWorldPreset()).orElse(null);
                        uiState.setWorldType(new WorldCreationUiState.WorldTypeEntry(voidWorldPreset));
                    }
                }
            }
        }

        public static void onComputeFov(ViewportEvent.ComputeFov event) {
            double multiplier = TimeBellOverlay.getFovMultiplier() * ArcadeControlSession.getFovMultiplier();
            if (multiplier != 1.0) {
                event.setFOV(Math.min(event.getFOV() * multiplier, TimeBellOverlay.MAX_FOV));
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
                event.setCanceled(true);
                return;
            }

            boolean hasOmener = camera.getEntity() instanceof LivingEntity livingEntity
                    && livingEntity.hasEffect(PoEffects.OMENER);
            event.setNearPlaneDistance(hasOmener ? 0.0F : 0.25F);
            event.setFarPlaneDistance(hasOmener ? 5.0F : 1.0F);
            event.setCanceled(true);
        }

        private static FluidFog cameraFog(Camera camera) {
            var level = camera.getEntity().level();
            var pos = camera.getBlockPosition();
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
            return camera.getPosition().y < pos.getY() + state.getHeight(level, pos) ? fog : FluidFog.NONE;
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
            var mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) {
                ArcadeControlSession.clear();
                return;
            }
            ArcadeControlSession.tick(mc);

            boolean isRidingPlug = mc.player.getVehicle() instanceof ToiletPlugEntity;

            while (PoKeyBoardInput.USE_PLUG_KEY.consumeClick()) {
                PacketDistributor.sendToServer(new PlugActionPayload());
            }
            if (isRidingPlug && PoKeyBoardInput.DISMOUNT_PLUG_KEY.consumeClick()) {
                PacketDistributor.sendToServer(new PlugDismountPayload());
            }
        }
    }
}
