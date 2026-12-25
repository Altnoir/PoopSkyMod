package com.altnoir.poopsky.content.entity.p;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoParticles;
import com.altnoir.poopsky.init.PoSoundEvents;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public class DungBeetleEntity extends PathfinderMob {
    private static final EntityDataAccessor<String> VARIANT =
            SynchedEntityData.defineId(DungBeetleEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> POSITION_REVISION =
            SynchedEntityData.defineId(DungBeetleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> EPIC_LOOT =
            SynchedEntityData.defineId(DungBeetleEntity.class, EntityDataSerializers.BOOLEAN);
    public static final float BALL_RADIUS = 7.0F / 16.0F;
    public static final float BALL_DISTANCE = 1.0F;
    private static final float SPARKLE_SURFACE = BALL_RADIUS + 0.035F;
    private static final float STRIDE_DISTANCE = 0.6F;

    private int lastPositionRevision;
    private int skippedMotionTicks;
    private float previousStridePhase;
    private float stridePhase;
    private float previousStrideWeight;
    private float strideWeight;

    public DungBeetleEntity(EntityType<? extends DungBeetleEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FleeAttackerGoal(this));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, Variant.COMMON.getSerializedName());
        builder.define(POSITION_REVISION, 0);
        builder.define(EPIC_LOOT, false);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                                  @Nullable SpawnGroupData spawnData) {
        Variant variant = Variant.VALUES[this.getRandom().nextInt(Variant.VALUES.length)];
        this.entityData.set(VARIANT, variant.getSerializedName());
        this.entityData.set(EPIC_LOOT, this.getRandom().nextInt(10) == 0);
        return super.finalizeSpawn(level, difficulty, reason, spawnData);
    }

    public Variant getVariant() {
        return Variant.byName(this.entityData.get(VARIANT));
    }

    public LootTier getLootTier() {
        return this.entityData.get(EPIC_LOOT) ? LootTier.EPIC : LootTier.RARE;
    }

    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource source, boolean playerKilled) {
        dropFromLootTable(level, source, playerKilled, getLootTier().lootTable());
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        CompoundTag tag = new CompoundTag();
        tag.putString("Variant", this.getVariant().getSerializedName());
        tag.putString("LootTier", this.getLootTier().getSerializedName());
        output.store(tag);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        CompoundTag tag = input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
        this.entityData.set(VARIANT, Variant.byName(tag.getStringOr("Variant", "")).getSerializedName());
        this.entityData.set(EPIC_LOOT, LootTier.EPIC.getSerializedName().equals(tag.getStringOr("LootTier", "")));
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.SPIDER_STEP, 0.15F, 1.0F);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return PoSoundEvents.ENTITY_DUNG_BEETLE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PoSoundEvents.ENTITY_DUNG_BEETLE_DEATH.get();
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (sound == PoSoundEvents.ENTITY_DUNG_BEETLE_HURT.get() || sound == PoSoundEvents.ENTITY_DUNG_BEETLE_DEATH.get()) {
            pitch -= 0.5F;
        }
        super.playSound(sound, volume, pitch);
    }

    @Override
    public void snapTo(double x, double y, double z, float yRot, float xRot) {
        if (!this.level().isClientSide() && this.tickCount > 0 && this.distanceToSqr(x, y, z) > 1.0E-6) {
            // Remote clients interpolate even short teleports, so distance alone cannot distinguish them from walking.
            this.entityData.set(POSITION_REVISION, this.entityData.get(POSITION_REVISION) + 1);
        }
        super.snapTo(x, y, z, yRot, xRot);
    }

    @Override
    public void tick() {
        double oldX = this.getX();
        double oldZ = this.getZ();
        super.tick();
        double dx = this.getX() - oldX;
        double dz = this.getZ() - oldZ;
        if (this.level().isClientSide()) {
            this.updateStrideAnimation(dx, dz);
            boolean moving = dx * dx + dz * dz > 1.0E-6;
            if (this.isAlive() && !this.isInvisible() && (moving || (this.tickCount + this.getId()) % 4 == 0)) {
                this.spawnBallSparkle();
            }
        } else if (this.isAlive() && this.onGround() && !this.isPassenger() && (dx != 0.0 || dz != 0.0)) {
            this.leavePoopTrail();
        }
    }

    private void leavePoopTrail() {
        if (!(this.level() instanceof ServerLevel level)) return;
        BlockPos pos = this.blockPosition();
        BlockState piece = PoBlocks.POOP_PIECE.get().defaultBlockState();
        if (level.getBlockState(pos).isAir() && piece.canSurvive(level, pos)
                && EventHooks.canEntityGrief(level, this) && level.setBlockAndUpdate(pos, piece)) {
            level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(this, piece));
        }
    }

    private void spawnBallSparkle() {
        Direction face = Direction.getRandom(this.random);
        Vec3 surface = new Vec3(
                face.getStepX() == 0 ? Mth.nextFloat(this.random, -BALL_RADIUS, BALL_RADIUS) : face.getStepX() * SPARKLE_SURFACE,
                face.getStepY() == 0 ? Mth.nextFloat(this.random, -BALL_RADIUS, BALL_RADIUS) : face.getStepY() * SPARKLE_SURFACE,
                face.getStepZ() == 0 ? Mth.nextFloat(this.random, -BALL_RADIUS, BALL_RADIUS) : face.getStepZ() * SPARKLE_SURFACE);
        // Roll around the ball's own center, then rotate its forward offset with the beetle's body.
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        float scale = this.getScale();
        float roll = this.getBallRoll(1.0F);
        Vec3 offset = surface.xRot(-roll).add(0.0, getBallCenterHeight(roll), BALL_DISTANCE).yRot(-yaw).scale(scale);
        this.level().addParticle(this.getSparkleParticle(),
                this.getX() + offset.x, this.getY() + Math.max(offset.y, 0.035 * scale), this.getZ() + offset.z,
                this.random.triangle(0.0, 0.012), 0.0, this.random.triangle(0.0, 0.012));
    }

    private SimpleParticleType getSparkleParticle() {
        return this.getLootTier() == LootTier.EPIC ? PoParticles.DUNG_BEETLE_GOLD_SPARKLE.get() : PoParticles.DUNG_BEETLE_SPARKLE.get();
    }

    private void updateStrideAnimation(double dx, double dz) {
        this.stridePhase %= Mth.TWO_PI;
        this.previousStridePhase = this.stridePhase;
        this.previousStrideWeight = this.strideWeight;
        if (!this.isAlive()) {
            return;
        }

        int positionRevision = this.entityData.get(POSITION_REVISION);
        if (positionRevision != this.lastPositionRevision) {
            this.lastPositionRevision = positionRevision;
            this.skippedMotionTicks = InterpolationHandler.DEFAULT_INTERPOLATION_STEPS + 1;
        }

        float distance = (float) Math.hypot(dx, dz);
        float weight = 0.0F;
        if (this.skippedMotionTicks > 0) {
            this.skippedMotionTicks--;
        } else if (this.onGround() && !this.isPassenger() && distance > 0.001F && distance <= 1.0F) {
            this.stridePhase += distance * Mth.TWO_PI / STRIDE_DISTANCE;
            weight = Math.min(distance * 10.0F, 1.0F);
        }
        this.strideWeight = Mth.lerp(0.45F, this.strideWeight, weight);
    }

    public float getBallRoll(float partialTick) {
        // Vanilla walk animation advances by four units per block at ordinary walking speeds.
        return this.walkAnimation.position(partialTick) / (4.0F * BALL_RADIUS);
    }

    public static float getBallCenterHeight(float roll) {
        return BALL_RADIUS * (Math.abs(Mth.sin(roll)) + Math.abs(Mth.cos(roll)));
    }

    public float getStrideSwing(float partialTick) {
        return Mth.sin(Mth.lerp(partialTick, this.previousStridePhase, this.stridePhase))
                * Mth.lerp(partialTick, this.previousStrideWeight, this.strideWeight);
    }

    public enum LootTier {
        RARE("rare", "entities/dung_beetle"),
        EPIC("epic", "entities/dung_beetle_epic");

        private final String name;
        private final ResourceKey<LootTable> lootTable;

        LootTier(String name, String lootPath) {
            this.name = name;
            this.lootTable = ResourceKey.create(Registries.LOOT_TABLE, PoopSky.loc(lootPath));
        }

        public String getSerializedName() {
            return this.name;
        }

        public ResourceKey<LootTable> lootTable() {
            return this.lootTable;
        }
    }

    public enum Variant implements StringRepresentable {
        COMMON("common"),
        RHINOCEROS("rhinoceros"),
        SHOVEL("shovel"),
        STAGJAW("stagjaw"),
        TRICORN("tricorn");

        private static final Variant[] VALUES = values();
        private static final Function<String, Variant> BY_NAME = Arrays.stream(VALUES).collect(Collectors.toUnmodifiableMap(Variant::getSerializedName, Function.identity()))::get;
        private final String name;

        Variant(String name) {
            this.name = name;
        }

        private static Variant byName(String name) {
            return Objects.requireNonNullElse(BY_NAME.apply(name), COMMON);
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    private static class FleeAttackerGoal extends PanicGoal {
        @Nullable
        private LivingEntity attacker;

        FleeAttackerGoal(DungBeetleEntity beetle) {
            super(beetle, 1.3);
        }

        @Override
        public boolean canUse() {
            LivingEntity recentAttacker = this.mob.getLastHurtByMob();
            if (!this.isValidAttacker(recentAttacker)) {
                return false;
            }

            Vec3 destination = DefaultRandomPos.getPosAway(this.mob, 16, 7, recentAttacker.position());
            if (destination == null || recentAttacker.distanceToSqr(destination) <= recentAttacker.distanceToSqr(this.mob)) {
                return false;
            }
            this.attacker = recentAttacker;
            this.posX = destination.x;
            this.posY = destination.y;
            this.posZ = destination.z;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return this.attacker == this.mob.getLastHurtByMob() && this.isValidAttacker(this.attacker) && super.canContinueToUse();
        }

        @Override
        public void stop() {
            super.stop();
            this.attacker = null;
            this.mob.getNavigation().stop();
        }

        private boolean isValidAttacker(@Nullable LivingEntity attacker) {
            return attacker != null && attacker.isAlive() && attacker.level() == this.mob.level();
        }
    }
}
