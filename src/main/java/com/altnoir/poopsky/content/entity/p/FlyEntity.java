package com.altnoir.poopsky.content.entity.p;

import com.altnoir.poopsky.client.sound.FlyBuzzSoundWrapper;
import com.altnoir.poopsky.content.block.p.ShitBlock;
import com.altnoir.poopsky.impl.PoTags;
import com.altnoir.poopsky.impl.type.damageType.PoDamageTypes;
import com.altnoir.poopsky.init.PoEntityType;
import com.altnoir.poopsky.init.PoItems;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.ai.util.AirAndWaterRandomPos;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

public class FlyEntity extends Animal implements FlyingAnimal, Saddleable, ItemSteerable {
    public static final int TICKS_PER_FLAP = Mth.ceil(1.4959966F);
    private static final double RIDE_SCALE_LIMIT = 0.5D;
    private static final double FLIGHT_ACCELERATION = 0.25;
    // Ridden motion sets velocity directly. Match the usual AI cruising speed after vanilla air drag.
    private static final double RIDDEN_FLIGHT_SPEED_MULTIPLIER = 0.36;
    private static final EntityDataAccessor<Boolean> DATA_SADDLED = SynchedEntityData.defineId(FlyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_BOOST_TIME = SynchedEntityData.defineId(FlyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(FlyEntity.class, EntityDataSerializers.INT);

    public float flap;
    public float flapSpeed;
    public float oFlapSpeed;
    public float oFlap;
    public float flapping = 1.0F;
    public int eggTime = this.random.nextInt(6000) + 6000;
    private int underWaterTicks;
    private final ItemBasedSteering steering = new ItemBasedSteering(this.entityData, DATA_BOOST_TIME, DATA_SADDLED);

    private FlyBuzzSoundWrapper buzzSound;

    public FlyEntity(EntityType<FlyEntity> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new FlyingMoveControl(this, 10, false);
        this.setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        this.setPathfindingMalus(PathType.WATER, -1.0F);
        this.setPathfindingMalus(PathType.WATER_BORDER, 16.0F);
        this.setPathfindingMalus(PathType.COCOA, -1.0F);
        this.setPathfindingMalus(PathType.FENCE, -1.0F);
        if (level.isClientSide()) {
            initClient();
        }
    }

    @Override
    public float maxUpStep() {
        return this.isBaby() ? 0.5F : super.maxUpStep();
    }

    @OnlyIn(Dist.CLIENT)
    private void initClient() {
        buzzSound = new FlyBuzzSoundWrapper(this);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(0, new FloatGoal(this)); // 防止溺水
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.4)); // 受到伤害时逃跑
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0)); // 繁殖行为
        this.goalSelector.addGoal(3, new AttractedByShitGoal(this, 1.25));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.25, itemStack -> itemStack.is(PoTags.Items.FLY_LIKE), false));
        this.goalSelector.addGoal(4, new FlyToToiletGoal(this, 1.1)); // 主动寻找厕所
        this.goalSelector.addGoal(5, new IdleMovementGoal(this, 1.0));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F)); // 看向附近的玩家
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this)); // 随机环顾四周
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return this.createFlyingNavigation(level);
    }

    private FlyingPathNavigation createFlyingNavigation(Level level) {
        FlyingPathNavigation flyingPathNavigation = new FlyingPathNavigation(this, level);
        flyingPathNavigation.setCanOpenDoors(false);
        flyingPathNavigation.setCanFloat(true);
        flyingPathNavigation.setCanPassDoors(true);
        return flyingPathNavigation;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.FLYING_SPEED, 0.6F)
                .add(Attributes.MOVEMENT_SPEED, 0.1F);
    }

    @Override
    public void aiStep() {
        this.refreshMovementMode();
        super.aiStep();
        if (this.level().isClientSide && buzzSound != null) {
            if (this.isBaby()) {
                buzzSound.stop();
            } else {
                buzzSound.tick();
            }
        }
        this.oFlap = this.flap;
        this.oFlapSpeed = this.flapSpeed;

        // 根据是否在飞行调整翅膀扇动速度
        if (this.isFlying()) {
            this.flapSpeed = Mth.clamp(this.flapSpeed + 0.2F, 0.0F, 1.0F);
            if (this.flapping < 1.0F) {
                this.flapping = 1.0F;
            }
        } else {
            this.flapSpeed = Mth.clamp(this.flapSpeed - 0.2F, 0.0F, 1.0F);
            this.flapping *= 0.9F;
        }

        // 减缓下落速度
        Vec3 vec3 = this.getDeltaMovement();
        if (!this.isBaby() && this.getControllingPassenger() == null && !this.onGround() && vec3.y < 0.0) {
            this.setDeltaMovement(vec3.x, vec3.y * 0.6, vec3.z);
        }
        this.flap = this.flap + this.flapping * 2.0F;

        // 产卵逻辑
        if (!this.level().isClientSide && this.isAlive() && !this.isBaby() && --this.eggTime <= 0) {
            this.playSound(PoSoundEvents.ENTITY_FLY_EGG.get(), 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
            DyeColor color = this.getColor();
            this.spawnAtLocation(color == DyeColor.WHITE
                    ? PoItems.MAGGOTS_SEEDS.get()
                    : PoItems.COLORED_MAGGOTS.get(color).get());
            this.gameEvent(GameEvent.ENTITY_PLACE);
            this.eggTime = this.random.nextInt(6000) + 6000;
        }
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && this.getFirstPassenger() instanceof Player player && !this.canRide(player)) {
            player.stopRiding();
        }
        this.steering.tickBoost();
        super.tick();
    }

    @Override
    protected void updateControlFlags() {
        super.updateControlFlags();
        if (this.getControllingPassenger() != null) {
            this.goalSelector.disableControlFlag(Goal.Flag.MOVE);
            this.goalSelector.disableControlFlag(Goal.Flag.JUMP);
            this.goalSelector.disableControlFlag(Goal.Flag.LOOK);
        }
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        this.getNavigation().stop();
        this.setJumping(false);
        this.setRot(player.getYRot(), player.getXRot());
        this.yRotO = this.getYRot();
        this.setYBodyRot(this.getYRot());
        this.setYHeadRot(this.getYRot());
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        if (!this.isHoldingPoopOnAStick(player)) {
            return Vec3.ZERO;
        }
        float pitch = player.getXRot() * Mth.DEG_TO_RAD;
        return new Vec3(0.0, -Mth.sin(pitch), Mth.cos(pitch));
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) this.getAttributeValue(Attributes.FLYING_SPEED) * this.steering.boostFactor();
    }

    @Override
    public boolean boost() {
        if (this.level().isClientSide || !(this.getControllingPassenger() instanceof Player)
                || !this.steering.boost(this.getRandom())) {
            return false;
        }

        // Send the boost again even when it rolls the previous duration.
        this.entityData.set(DATA_BOOST_TIME, this.entityData.get(DATA_BOOST_TIME), true);
        return true;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.getControllingPassenger() == null || this.isInWaterOrBubble() || this.isInLava()) {
            super.travel(travelVector);
            return;
        }

        if (this.isControlledByLocalInstance()) {
            Vec3 target = travelVector.yRot(-this.getYRot() * Mth.DEG_TO_RAD)
                    .scale(this.getSpeed() * RIDDEN_FLIGHT_SPEED_MULTIPLIER);
            Vec3 motion = this.getDeltaMovement().lerp(target, FLIGHT_ACCELERATION);
            if (target.equals(Vec3.ZERO) && motion.lengthSqr() < 1.0E-6) {
                motion = Vec3.ZERO;
            }
            this.setDeltaMovement(motion);
            this.move(MoverType.SELF, motion);
            if (this.verticalCollision) {
                this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, 0.0, 1.0));
            }
        }
        this.calculateEntityAnimation(true);
    }

    private boolean isHoldingPoopOnAStick(Player player) {
        return player.getMainHandItem().is(PoItems.POOP_ON_A_STICK.get())
                || player.getOffhandItem().is(PoItems.POOP_ON_A_STICK.get());
    }

    private boolean canRide(Player player) {
        return this.isSaddleable() && this.isSaddled() && player.isAlive() && !player.isSpectator()
                && player.getAttributeValue(Attributes.SCALE) <= RIDE_SCALE_LIMIT;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (this.isAlive() && stack.getItem() instanceof DyeItem dye && dye.getDyeColor() != this.getColor()) {
            this.level().playSound(player, this, SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            if (!this.level().isClientSide) {
                this.setColor(dye.getDyeColor());
                stack.consume(1, player);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if ((!stack.isEmpty() && !stack.is(PoItems.POOP_ON_A_STICK.get()))
                || player.isSecondaryUseActive() || this.isVehicle() || !this.canRide(player)) {
            return super.mobInteract(player, hand);
        }

        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty()
                && passenger instanceof Player player
                && this.canRide(player);
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        return this.getFirstPassenger() instanceof Player player && this.canRide(player)
                ? player
                : super.getControllingPassenger();
    }

    @Override
    public boolean isNoGravity() {
        // Vanilla's vehicle movement check consults this while the fly is hovering.
        return super.isNoGravity() || this.getControllingPassenger() instanceof Player;
    }

    @Override
    public boolean isSaddleable() {
        return this.isAlive() && !this.isBaby();
    }

    @Override
    public boolean isSaddled() {
        return this.steering.hasSaddle();
    }

    @Override
    public void equipSaddle(ItemStack stack, @Nullable SoundSource soundSource) {
        this.steering.setSaddle(true);
        if (soundSource != null) {
            this.level().playSound(null, this, SoundEvents.PIG_SADDLE, soundSource, 0.5F, 1.0F);
        }
    }

    public void dropSaddle() {
        if (!this.level().isClientSide && this.isSaddled()) {
            this.steering.setSaddle(false);
            this.spawnAtLocation(Items.SADDLE);
        }
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        this.dropSaddle();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.isInWaterOrBubble()) {
            this.underWaterTicks++;
        } else {
            this.underWaterTicks = 0;
        }
        if (this.underWaterTicks > 20 && !this.isBaby()) {
            this.hurt(this.damageSources().drown(), 1.0F);
        }
    }

    @Override
    public boolean isFlapping() {
        return !this.isBaby() && this.isFlying() && this.tickCount % TICKS_PER_FLAP == 0;
    }

    @Override
    public boolean isFlying() {
        return !this.isBaby() && !this.onGround();
    }

    private void refreshMovementMode() {
        var jumpStrength = this.getAttribute(Attributes.JUMP_STRENGTH);
        if (jumpStrength != null) {
            jumpStrength.setBaseValue(this.isBaby() ? 0.0 : 0.42);
        }
        if (this.isBaby()) {
            if (this.moveControl instanceof FlyingMoveControl) {
                this.moveControl = new BabyGroundMoveControl(this);
                this.navigation = new GroundPathNavigation(this, this.level());
                this.setNoGravity(false);
            }
        } else if (!(this.moveControl instanceof FlyingMoveControl)) {
            this.moveControl = new FlyingMoveControl(this, 10, false);
            this.navigation = this.createFlyingNavigation(this.level());
        }
    }

    private static class BabyGroundMoveControl extends MoveControl {
        private BabyGroundMoveControl(FlyEntity fly) {
            super(fly);
        }

        @Override
        public void tick() {
            if (this.operation == MoveControl.Operation.MOVE_TO && this.wantedY - this.mob.getY() > 0.5F) {
                this.mob.getNavigation().stop();
                this.operation = MoveControl.Operation.WAIT;
                return;
            }
            super.tick();
        }
    }

    private static class IdleMovementGoal extends RandomStrollGoal {
        private final FlyEntity fly;

        private IdleMovementGoal(FlyEntity fly, double speedModifier) {
            super(fly, speedModifier, 40, false);
            this.fly = fly;
        }

        @Override
        protected Vec3 getPosition() {
            if (this.fly.isBaby()) {
                return DefaultRandomPos.getPos(this.fly, 8, 4);
            }

            Vec3 viewVector = this.fly.getViewVector(0.0F);
            Vec3 hoverPosition = HoverRandomPos.getPos(
                    this.fly,
                    8,
                    7,
                    viewVector.x,
                    viewVector.z,
                    Mth.HALF_PI,
                    3,
                    1
            );
            return hoverPosition != null
                    ? hoverPosition
                    : AirAndWaterRandomPos.getPos(this.fly, 8, 4, -2, viewVector.x, viewVector.z, Mth.HALF_PI);
        }
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(PoTags.Items.FLY_LIKE);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.steering.readAdditionalSaveData(compound);
        this.setColor(DyeColor.byId(compound.getInt("Color")));
        if (compound.contains("EggLayTime")) {
            this.eggTime = compound.getInt("EggLayTime");
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        if (!super.isNoGravity()) {
            compound.remove("NoGravity");
        }
        this.steering.addAdditionalSaveData(compound);
        compound.putInt("Color", this.getColor().getId());
        compound.putInt("EggLayTime", this.eggTime);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (this.level().isClientSide && buzzSound != null) {
            buzzSound.stop();
        }
        super.remove(reason);
    }

    @Override
    public int getAmbientSoundInterval() {
        return Integer.MAX_VALUE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return PoSoundEvents.ENTITY_FLY_HURT.get();
    }

    @Override
    protected void playHurtSound(DamageSource source) {
        if (this.isBaby()) {
            this.playSound(this.getHurtSound(source), this.getSoundVolume(), this.getVoicePitch() - 0.75F);
        } else {
            super.playHurtSound(source);
        }
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PoSoundEvents.ENTITY_FLY_DEATH.get();
    }

    @Override
    public @Nullable FlyEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        FlyEntity child = PoEntityType.FLY.get().create(level);
        if (child != null && otherParent instanceof FlyEntity otherFly) {
            DyeColor firstColor = this.getColor();
            DyeColor secondColor = otherFly.getColor();
            CraftingInput input = CraftingInput.of(2, 1, List.of(
                    new ItemStack(DyeItem.byColor(firstColor)),
                    new ItemStack(DyeItem.byColor(secondColor))));
            DyeColor childColor = level.getRecipeManager()
                    .getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(recipe -> recipe.value().assemble(input, level.registryAccess()))
                    .map(ItemStack::getItem)
                    .filter(DyeItem.class::isInstance)
                    .map(DyeItem.class::cast)
                    .map(DyeItem::getDyeColor)
                    .orElseGet(() -> level.random.nextBoolean() ? firstColor : secondColor);
            child.setColor(childColor);
        }
        return child;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && this.isAlive() && !this.isBaby() && !this.isInvulnerableTo(source)) {
            if (source.is(DamageTypes.DROWN)) {
                this.setColor(DyeColor.BLUE);
                return true;
            }
            if (source.is(DamageTypes.CACTUS)) {
                this.setColor(DyeColor.GREEN);
                return true;
            }
            if (source.is(PoDamageTypes.POOP_BALL)) {
                this.setColor(DyeColor.BROWN);
                return true;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightning) {
        if (!this.level().isClientSide && !this.isBaby()) {
            this.setColor(DyeColor.BLACK);
        }
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource damageSource) {
        return false;
    }

    public static boolean checkFlySpawnRules(EntityType<FlyEntity> fly, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return MobSpawnType.isSpawner(spawnType);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SADDLED, false);
        builder.define(DATA_BOOST_TIME, 0);
        builder.define(DATA_COLOR, DyeColor.WHITE.getId());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DATA_BOOST_TIME.equals(key) && this.level().isClientSide) {
            this.steering.onSynced();
        }
        super.onSyncedDataUpdated(key);
    }

    public DyeColor getColor() {
        return DyeColor.byId(this.entityData.get(DATA_COLOR));
    }

    public void setColor(DyeColor color) {
        this.entityData.set(DATA_COLOR, color.getId());
    }

    private static class AttractedByShitGoal extends Goal {
        private static final double STOP_DISTANCE_SQR = 6.25;
        private static final TargetingConditions TARGETING = TargetingConditions.forNonCombat()
                .range(12.0)
                .ignoreLineOfSight()
                .selector(ShitBlock::isWearing);

        private final FlyEntity fly;
        private final double speedModifier;
        @Nullable
        private Player player;

        private AttractedByShitGoal(FlyEntity fly, double speedModifier) {
            this.fly = fly;
            this.speedModifier = speedModifier;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            this.player = this.fly.level().getNearestPlayer(TARGETING, this.fly);
            return this.player != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.player != null && TARGETING.test(this.fly, this.player);
        }

        @Override
        public void stop() {
            this.player = null;
            this.fly.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.player == null) {
                return;
            }
            this.fly.getLookControl().setLookAt(
                    this.player,
                    this.fly.getMaxHeadYRot() + 20,
                    this.fly.getMaxHeadXRot()
            );
            if (this.fly.distanceToSqr(this.player) < STOP_DISTANCE_SQR) {
                this.fly.getNavigation().stop();
            } else {
                this.fly.getNavigation().moveTo(this.player, this.speedModifier);
            }
        }
    }

    private static class FlyToToiletGoal extends Goal {
        private static final int SEARCH_RADIUS = 12;
        private static final int VERTICAL_SEARCH_RADIUS = 6;
        private static final int SEARCH_COOLDOWN = 40;

        private final FlyEntity fly;
        private final double speedModifier;
        private BlockPos targetPos;
        private long nextSearchTick;

        private FlyToToiletGoal(FlyEntity fly, double speedModifier) {
            this.fly = fly;
            this.speedModifier = speedModifier;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (this.fly.level().getGameTime() < this.nextSearchTick) {
                return false;
            }
            this.nextSearchTick = this.fly.level().getGameTime() + SEARCH_COOLDOWN + this.fly.getRandom().nextInt(SEARCH_COOLDOWN);
            this.targetPos = this.findNearestToilet();
            return this.targetPos != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.targetPos != null
                    && !this.fly.getNavigation().isDone()
                    && this.fly.level().getBlockState(this.targetPos).is(PoTags.Blocks.FLY_LOVE)
                    && this.fly.blockPosition().distSqr(this.targetPos) > 4.0;
        }

        @Override
        public void start() {
            this.moveToTarget();
        }

        @Override
        public void tick() {
            if (this.targetPos != null && this.fly.tickCount % 20 == 0) {
                this.moveToTarget();
            }
        }

        private void moveToTarget() {
            this.fly.getNavigation().moveTo(
                    this.targetPos.getX() + 0.5,
                    this.targetPos.getY() + 1.0,
                    this.targetPos.getZ() + 0.5,
                    this.speedModifier
            );
        }

        @Nullable
        private BlockPos findNearestToilet() {
            BlockPos origin = this.fly.blockPosition();
            BlockPos nearest = null;
            double nearestDistance = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.withinManhattan(origin, SEARCH_RADIUS, VERTICAL_SEARCH_RADIUS, SEARCH_RADIUS)) {
                if (!this.fly.level().getBlockState(pos).is(PoTags.Blocks.FLY_LOVE)) {
                    continue;
                }
                double distance = origin.distSqr(pos);
                if (distance < nearestDistance) {
                    nearest = pos.immutable();
                    nearestDistance = distance;
                }
            }
            return nearest;
        }
    }
}
