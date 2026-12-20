package com.altnoir.poopsky.impl.event;

import com.altnoir.poopsky.Config;
import com.altnoir.poopsky.client.inventory.PoopCraftingMenu;
import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.block.ToiletPortal;
import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import com.altnoir.poopsky.content.block.entity.Overclockable;
import com.altnoir.poopsky.content.block.entity.ToiletBlockEntity;
import com.altnoir.poopsky.content.block.p.BaseToiletLavaBlock;
import com.altnoir.poopsky.content.block.p.PigstyBlock;
import com.altnoir.poopsky.content.block.p.PortableToiletBlock;
import com.altnoir.poopsky.content.entity.p.DungBeetleEntity;
import com.altnoir.poopsky.content.entity.p.ToiletPlugEntity;
import com.altnoir.poopsky.content.item.p.ScalePelletItem;
import com.altnoir.poopsky.content.item.p.SnailShellItem;
import com.altnoir.poopsky.content.item.p.TimeBellItem;
import com.altnoir.poopsky.content.villager.PVillagerBehaviors;
import com.altnoir.poopsky.content.villager.PVillagerTrades;
import com.altnoir.poopsky.impl.PenroseReceiverCleanup;
import com.altnoir.poopsky.impl.PoAnimationSavedData;
import com.altnoir.poopsky.impl.VoidBlackHoleSavedData;
import com.altnoir.poopsky.impl.command.PoCommands;
import com.altnoir.poopsky.impl.network.PlayAnimationPayload;
import com.altnoir.poopsky.impl.network.PoAnimation;
import com.altnoir.poopsky.impl.network.UnpoopingTotemActivationPayload;
import com.altnoir.poopsky.impl.util.PoopTntUtil;
import com.altnoir.poopsky.impl.util.ToiletUtil;
import com.altnoir.poopsky.impl.util.TotemEffectUtil;
import com.altnoir.poopsky.init.*;
import com.altnoir.poopsky.worldgen.PoVoidChunkGenerator;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FungusBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class PoGameEvents {
    private static final Map<ResourceKey<Level>, Set<BlockPos>> OVERCLOCK_RESYNCS = new HashMap<>();

    public static void registerGame(IEventBus gameEventBus) {
        gameEventBus.addListener(PoGameEvents::onItemCrafted);
        gameEventBus.addListener(PoGameEvents::onRightClickBlock);
        gameEventBus.addListener(PoGameEvents::onRightClickItem);
        gameEventBus.addListener(PoGameEvents::onPigstyInteract);
        gameEventBus.addListener(PoGameEvents::onPigstyInteractSpecific);
        gameEventBus.addListener(PoGameEvents::onBrewingRecipeRegistry);
        gameEventBus.addListener(PoGameEvents::onVillagerTrades);
        gameEventBus.addListener(PoGameEvents::onEntityDismount);
        gameEventBus.addListener(PoGameEvents::onProjectileImpact);
        gameEventBus.addListener(PoGameEvents::onMobEffectApplicable);
        gameEventBus.addListener(PoGameEvents::onEntityTick);
        gameEventBus.addListener(PoGameEvents::onPigstyPigTick);
        gameEventBus.addListener(PoGameEvents::onPenroseMaterialTick);
        gameEventBus.addListener(PoGameEvents::onFinalizeSpawn);
        gameEventBus.addListener(PoGameEvents::onLivingDeath);
        gameEventBus.addListener(PoGameEvents::onBonemeal);
        gameEventBus.addListener(PoGameEvents::onCreateSpawnToilet);
        gameEventBus.addListener(PoGameEvents::onPlayerLoggedIn);
        gameEventBus.addListener(PoGameEvents::onPlayerLoggedOut);
        gameEventBus.addListener(PoGameEvents::onPlayerClone);
        gameEventBus.addListener(PoGameEvents::onPlayerRespawn);
        gameEventBus.addListener(PoGameEvents::onPlayerTick);
        gameEventBus.addListener(PoGameEvents::onServerTick);
        gameEventBus.addListener(PenroseReceiverCleanup::cleanLoadedParts);
        gameEventBus.addListener(PoGameEvents::onChunkLoad);
        gameEventBus.addListener(PoGameEvents::onChunkUnload);
        gameEventBus.addListener(PoCommands::register);
    }

    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof Player player
                && !player.level().isClientSide
                && player.containerMenu instanceof PoopCraftingMenu menu) {
            menu.consumeCraftingTable();
        }
    }

    private static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof DungBeetleEntity beetle)) {
            return;
        }

        var projectile = event.getProjectile();
        Vec3 start = projectile.position();
        Vec3 end = start.add(projectile.getDeltaMovement());
        var body = beetle.getBoundingBox();
        // Vanilla expands projectile targets. Require contact with the beetle's actual body.
        Vec3 unobstructedEnd = projectile.level().clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile)).getLocation();
        if (!body.contains(start) && body.clip(start, unobstructedEnd).isEmpty()) {
            event.setCanceled(true);
        }
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        var level = event.getLevel();
        var player = event.getEntity();
        var pos = event.getPos();
        var hand = event.getHand();
        var heldItem = player.getItemInHand(hand);

        if (!(heldItem.getItem() instanceof BottleItem) && !heldItem.is(Tags.Items.BUCKETS_EMPTY)) return;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AbstractToiletBlock)) return;
        if (state.getBlock() instanceof BaseToiletLavaBlock && state.getValue(BaseToiletLavaBlock.LAVA)) return;

        if (!level.isClientSide) {
            SoundEvent sound;
            Item item;
            boolean portal = ToiletPortal.isEndPortal(state);
            if (heldItem.is(Tags.Items.BUCKETS_EMPTY)) {
                sound = SoundEvents.BUCKET_FILL;
                item = portal ? PoItems.END_MATTER_BUCKET.get() : PoItems.URINE_BUCKET.get();
            } else {
                sound = SoundEvents.BOTTLE_FILL;
                item = portal ? PoItems.END_MATTER_BOTTLE.get() : PoItems.URINE_BOTTLE.get();
            }
            level.playSound(null, pos, sound, SoundSource.PLAYERS, 1.0F, 0.6F);
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);

            var result = ItemUtils.createFilledResult(heldItem, player, new ItemStack(item));

            player.setItemInHand(hand, result);
        }

        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        Level level = event.getLevel();

        if (!stack.isEmpty() && stack.getItem() instanceof BottleItem) {
            BlockHitResult blockhitresult = Item.getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
            BlockPos blockpos = blockhitresult.getBlockPos();
            if (blockhitresult.getType() != HitResult.Type.BLOCK || !level.mayInteract(player, blockpos)) return;

            var fluid = level.getFluidState(blockpos);
            boolean endMatter = fluid.is(PoFluids.END_MATTER.get());
            if (endMatter || fluid.is(PoFluids.URINE.get())) {
                if (!level.isClientSide) {
                    level.playSound(null, blockpos, SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 0.6F);
                    level.gameEvent(player, GameEvent.FLUID_PICKUP, blockpos);

                    Item bottle = endMatter ? PoItems.END_MATTER_BOTTLE.get() : PoItems.URINE_BOTTLE.get();
                    ItemStack itemStack = ItemUtils.createFilledResult(stack, player, new ItemStack(bottle));
                    player.setItemInHand(event.getHand(), itemStack);
                }

                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
        }
    }

    public static void onPigstyInteract(PlayerInteractEvent.EntityInteract event) {
        if (feedPigstyPig(event.getEntity(), event.getHand(), event.getTarget())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    public static void onPigstyInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (feedPigstyPig(event.getEntity(), event.getHand(), event.getTarget())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean feedPigstyPig(Player player, InteractionHand hand, Entity target) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || !stack.is(PoItems.DRAGON_BREATH_CHILI.get())
                || !(target instanceof Pig pig) || !pig.isAlive() || !PigstyBlock.isConfined(pig)) {
            return false;
        }
        if (!player.level().isClientSide) {
            stack.copyWithCount(1).finishUsingItem(player.level(), pig);
            stack.consume(1, player);
        }
        return true;
    }

    public static void onBrewingRecipeRegistry(RegisterBrewingRecipesEvent event) {
        PotionBrewing.Builder builder = event.getBuilder();

        builder.addMix(Potions.AWKWARD, PoItems.FOLIUM_SENNAE.get(), PoPotions.FECAL_INCONTINENCE_POTION);
        builder.addMix(PoPotions.FECAL_INCONTINENCE_POTION, Items.REDSTONE, PoPotions.LONG_FECAL_INCONTINENCE_POTION);
        builder.addMix(PoPotions.FECAL_INCONTINENCE_POTION, Items.GLOWSTONE_DUST, PoPotions.STRONG_FECAL_INCONTINENCE_POTION);
        builder.addMix(PoPotions.FECAL_INCONTINENCE_POTION, Items.GLOWSTONE, PoPotions.SUPER_FECAL_INCONTINENCE_POTION);

        builder.addMix(Potions.AWKWARD, PoItems.KING_OF_DRAGON_FRUIT.get(), PoPotions.ON_THE_VGE_POTION);
        builder.addMix(PoPotions.ON_THE_VGE_POTION, Items.REDSTONE, PoPotions.LONG_ON_THE_VGE_POTION);
        builder.addMix(PoPotions.ON_THE_VGE_POTION, Items.GLOWSTONE_DUST, PoPotions.STRONG_ON_THE_VGE_POTION);

        builder.addMix(Potions.AWKWARD, PoItems.MAGGOTS_SEEDS.get(), PoPotions.INFESTATION_POTION);
        builder.addMix(PoPotions.INFESTATION_POTION, Items.REDSTONE, PoPotions.LONG_INFESTATION_POTION);
        builder.addMix(PoPotions.INFESTATION_POTION, Items.GLOWSTONE_DUST, PoPotions.STRONG_INFESTATION_POTION);
    }

    public static void onVillagerTrades(VillagerTradesEvent event) {
        PVillagerTrades.registerTrades(event.getType(), event.getTrades());
    }

    public static void onEntityDismount(EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityBeingMounted() instanceof ToiletPlugEntity &&
                event.getEntity() instanceof Player player && player.isShiftKeyDown()) {
            event.setCanceled(true);
        }
    }

    public static void onMobEffectApplicable(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        MobEffectInstance effectInstance = event.getEffectInstance();

        if (effectInstance.is(PoEffects.INFESTATION)
                && entity.getType().is(EntityTypeTags.IMMUNE_TO_INFESTED)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            return;
        }

        if (OMEN_EFFECTS.contains(effectInstance.getEffect()) && entity.hasEffect(PoEffects.OMENER)) {
            if (!effectInstance.is(MobEffects.CONFUSION) && !entity.hasEffect(MobEffects.REGENERATION)) {
                int amplifier = entity.getEffect(PoEffects.OMENER).getAmplifier();
                entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, amplifier + 1));
            }
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    private static final Set<Holder<MobEffect>> OMEN_EFFECTS = Set.of(
            MobEffects.POISON,
            MobEffects.WITHER,
            MobEffects.CONFUSION
    );

    public static void onEntityTick(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Villager villager) || entity.level().isClientSide || entity.tickCount % 10 != 0) return;

        PVillagerBehaviors.tickPoopTemptation(villager);
    }

    public static void onPigstyPigTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Pig pig) PigstyBlock.tickPig(pig);
    }

    public static void onPenroseMaterialTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !item.isAlive()
                || !(item.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD
                || item.getY() > level.getMinBuildHeight() - VoidBlackHoleSavedData.VOID_TRIGGER_DEPTH
                || !item.getItem().is(PoItems.PENROSE_MATERIAL.get())) {
            return;
        }
        if (VoidBlackHoleSavedData.get(level.getServer()).absorbPenroseMaterials(item.getItem().getCount())) {
            item.discard();
        }
    }

    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (event.getLevel().isClientSide() || !Config.desperateWorld) return;
        Mob mob = event.getEntity();

        if (mob.hasEffect(PoEffects.FECAL_INCONTINENCE)) return;
        mob.addEffect(new MobEffectInstance(PoEffects.FECAL_INCONTINENCE, MobEffectInstance.INFINITE_DURATION, 3));
    }

    public static void onCreateSpawnToilet(LevelEvent.CreateSpawnPosition event) {
        if (event.getLevel() instanceof ServerLevel level && level.getChunkSource().getGenerator() instanceof PoVoidChunkGenerator generator) {
            BlockPos pos = PoVoidChunkGenerator.defaultSpawnPosition(level.getSeed());

            placeSpawnToilet(level, pos);

            event.setCanceled(true);
            BlockPos spawn = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, pos);
            event.getSettings().setSpawn(spawn, 90.0F);
            level.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, level.getServer());

            if (Config.generatePoopIslands) {
                BlockPos islandCenter = generator.registerGuaranteedSpawn(level.getSeed(), spawn);
                ChunkPos islandChunk = new ChunkPos(islandCenter);
                level.getChunk(islandChunk.x, islandChunk.z);
            }
        }
    }

    private static void placeSpawnToilet(ServerLevel level, BlockPos pos) {
        switch (Config.spawnToiletMode) {
            case WOODEN_TOILET -> level.setBlock(pos, PoBlocks.WOODEN_TOILET.get().defaultBlockState(), 2);
            case SKY_FLUSH_TOILET -> level.setBlock(pos, PoBlocks.FLUSH_TOILET.get().defaultBlockState(), 2);
            case RANDOM_TOILET -> {
                ToiletType[] pool = ToiletType.getByCategory(ToiletType.Category.HARD)
                        .values()
                        .toArray(ToiletType[]::new);
                ToiletType type = pool[level.random.nextInt(pool.length)];
                level.setBlock(pos, PoBlocks.HARD_TOILET.get().defaultBlockState(), 2);
                if (level.getBlockEntity(pos) instanceof ToiletBlockEntity blockEntity) {
                    blockEntity.setToiletType(type);
                }
            }
        }
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        TimeBellItem.onLogin(player);
        var server = Objects.requireNonNull(player.getServer());
        PacketDistributor.sendToPlayer(player, VoidBlackHoleSavedData.get(server).createPayload());
        ServerLevel overworld = server.overworld();
        if (!(overworld.getChunkSource().getGenerator() instanceof PoVoidChunkGenerator)) return;

        PoAnimationSavedData legacy = PoAnimationSavedData.get(overworld);
        if (player.getData(PoAttachments.SEEN_INTRO.get())) {
            return;
        }
        player.setData(PoAttachments.SEEN_INTRO.get(), true);
        if (!legacy.hasPlayed(PoAnimation.INTRO, player.getUUID(), player.getGameProfile().getName())) {
            PacketDistributor.sendToPlayer(player, new PlayAnimationPayload(PoAnimation.INTRO));
            if ("zh_cn".equalsIgnoreCase(player.getLanguage())) {
                player.sendSystemMessage(Component.literal(
                        "温馨提示：如果您正在直播或录制，可在资源包中启用空中厕所的“认知滤网”资源包"
                ));
            }
        }
    }

    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TimeBellItem.onLogout(player);
            ToiletUtil.clearPendingEndToiletTeleport(player);
        }
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        boolean crawling = player.isAlive()
                && !player.isPassenger()
                && !player.isSleeping()
                && !player.isFallFlying()
                && !player.getAbilities().flying
                && player.getForcedPose() == null
                && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SnailShellItem;

        if (crawling && player.getPose() != Pose.SWIMMING) {
            player.setPose(Pose.SWIMMING);
        }
    }

    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            ScalePelletItem.resetScaleAfterDeath(event.getEntity());
        }
    }

    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        BlockPos respawn = player.getRespawnPosition();
        if (respawn == null) return;

        ServerLevel respawnLevel = player.server.getLevel(player.getRespawnDimension());
        if (respawnLevel == null || !(respawnLevel.getBlockState(respawn).getBlock() instanceof PortableToiletBlock)) {
            return;
        }

        player.setForcedPose(Pose.SWIMMING);
        player.setPose(Pose.SWIMMING);
        player.server.tell(new TickTask(player.server.getTickCount() + 1, () -> player.setForcedPose(null)));
    }

    public static void onBonemeal(BonemealEvent event) {
        BlockState state = event.getState();
        if (!(state.getBlock() instanceof FungusBlock)) {
            return;
        }

        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!level.getBlockState(pos.below()).is(PoBlocks.CHILI_POOP_BLOCK.get())) {
            return;
        }

        Block grownOn = state.is(Blocks.WARPED_FUNGUS) ? Blocks.WARPED_NYLIUM
                : state.is(Blocks.CRIMSON_FUNGUS) ? Blocks.CRIMSON_NYLIUM : null;
        if (grownOn == null) {
            return;
        }

        event.setSuccessful(true);
        if (!(level instanceof ServerLevel serverLevel) || !(state.getBlock() instanceof BonemealableBlock bonemealable)) {
            return;
        }

        event.getStack().shrink(1);
        if (!bonemealable.isBonemealSuccess(serverLevel, serverLevel.getRandom(), pos, state)) {
            return;
        }

        serverLevel.setBlock(pos.below(), grownOn.defaultBlockState(), 3);
        try {
            bonemealable.performBonemeal(serverLevel, serverLevel.getRandom(), pos, state);
        } finally {
            serverLevel.setBlock(pos.below(), PoBlocks.CHILI_POOP_BLOCK.get().defaultBlockState(), 3);
        }
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }

        InteractionHand hand = null;
        for (InteractionHand possibleHand : InteractionHand.values()) {
            if (entity.getItemInHand(possibleHand).is(PoItems.TOTEM_OF_UNPOOPING.get())) {
                hand = possibleHand;
                break;
            }
        }
        if (hand == null) {
            return;
        }

        ItemStack totem = entity.getItemInHand(hand).copy();
        entity.getItemInHand(hand).shrink(1);
        event.setCanceled(true);

        entity.setHealth(1.0F);
        entity.removeAllEffects();
        entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 0));
        entity.setDeltaMovement(entity.getDeltaMovement().add(new Vec3(0, 1.6, 0)));

        if (entity instanceof ServerPlayer serverPlayer) {
            serverPlayer.awardStat(Stats.ITEM_USED.get(PoItems.TOTEM_OF_UNPOOPING.get()));
            CriteriaTriggers.USED_TOTEM.trigger(serverPlayer, totem);
            entity.gameEvent(GameEvent.ITEM_INTERACT_FINISH);
            PacketDistributor.sendToPlayer(serverPlayer, new UnpoopingTotemActivationPayload(totem));
        }
        if (entity.level() instanceof ServerLevel serverLevel) {
            TotemEffectUtil.spawnActivationParticles(serverLevel, entity.position());
            TotemEffectUtil.playActivationSound(serverLevel, entity.position());
        }

        PoopTntUtil.triggerExplosion(entity, 6);
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        TimeBellItem.freezeTick(event.getServer());
        resyncBoundaryOverclocks(event.getServer());
    }

    public static void onChunkLoad(ChunkEvent.Load event) {
        scheduleBoundaryResync(event);
    }

    public static void onChunkUnload(ChunkEvent.Unload event) {
        scheduleBoundaryResync(event);
    }

    private static void scheduleBoundaryResync(ChunkEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        // Most chunks contain no overclock units. Reject whole sections from their palettes first.
        var sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(PoBlocks.OVERCLOCK_UNIT.get()))) continue;

            int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    checkBoundary(level, chunk.getPos(), section, baseY, x, y, 0);
                    checkBoundary(level, chunk.getPos(), section, baseY, x, y, 15);
                }
                for (int z = 1; z < 15; z++) {
                    checkBoundary(level, chunk.getPos(), section, baseY, 0, y, z);
                    checkBoundary(level, chunk.getPos(), section, baseY, 15, y, z);
                }
            }
        }
    }

    private static void checkBoundary(ServerLevel level, ChunkPos chunk, LevelChunkSection section,
                                      int baseY, int x, int y, int z) {
        if (!section.getBlockState(x, y, z).is(PoBlocks.OVERCLOCK_UNIT.get())) return;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int localX = x + dx;
                int localZ = z + dz;
                if (localX >= 0 && localX < 16 && localZ >= 0 && localZ < 16) continue;
                int worldX = chunk.getMinBlockX() + localX;
                int worldZ = chunk.getMinBlockZ() + localZ;
                if (!level.hasChunk(worldX >> 4, worldZ >> 4)) continue;
                Set<BlockPos> targets = OVERCLOCK_RESYNCS.computeIfAbsent(level.dimension(), key -> new HashSet<>());
                for (int dy = -1; dy <= 1; dy++) {
                    targets.add(new BlockPos(worldX, baseY + y + dy, worldZ));
                }
            }
        }
    }

    private static void resyncBoundaryOverclocks(MinecraftServer server) {
        if (OVERCLOCK_RESYNCS.isEmpty()) return;
        var iterator = OVERCLOCK_RESYNCS.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            ServerLevel level = server.getLevel(entry.getKey());
            if (level != null) {
                for (BlockPos target : entry.getValue()) {
                    if (level.hasChunkAt(target) && level.getBlockEntity(target) instanceof Overclockable machine) {
                        machine.getOverclockState().refresh(level, target);
                    }
                }
            }
            iterator.remove();
        }
    }
}
