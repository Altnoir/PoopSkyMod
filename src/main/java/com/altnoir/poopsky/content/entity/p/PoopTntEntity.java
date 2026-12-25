package com.altnoir.poopsky.content.entity.p;

import com.altnoir.poopsky.compat.PoMods;
import com.altnoir.poopsky.compat.sable.SableCompat;
import com.altnoir.poopsky.impl.PoTags;
import com.altnoir.poopsky.impl.util.PoopTntUtil;
import com.altnoir.poopsky.init.PoEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class PoopTntEntity extends Entity implements TraceableEntity {
    private static final EntityDataAccessor<Integer> DATA_FUSE_ID = SynchedEntityData.defineId(PoopTntEntity.class, EntityDataSerializers.INT);

    private static final int DEFAULT_FUSE_TIME = 80;
    private static final double MOMENTUM_PER_TICK = 1.0;
    private static final int MIN_EXPLOSION_RADIUS = 1;
    private static final int MAX_EXPLOSION_RADIUS = 9;
    private static final double INSTANT_EXPLOSION_THRESHOLD = 0.5;

    @Nullable
    private LivingEntity owner;

    public PoopTntEntity(EntityType<? extends PoopTntEntity> entityType, Level level) {
        super(entityType, level);
        this.blocksBuilding = true;
    }

    public PoopTntEntity(Level level, double x, double y, double z, @Nullable LivingEntity owner) {
        this(PoEntityType.POOP_TNT.get(), level);
        this.setPos(x, y, z);
        double d = level.getRandom().nextDouble() * (double) ((float) Math.PI * 2F);
        this.setDeltaMovement(-Math.sin(d) * 0.02, 0.2F, -Math.cos(d) * 0.02);
        this.setFuse(DEFAULT_FUSE_TIME);
        this.xo = x;
        this.yo = y;
        this.zo = z;
        this.owner = owner;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_FUSE_ID, DEFAULT_FUSE_TIME);
    }

    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.NONE;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
    }

    @Override
    public void tick() {
        this.handlePortal();

        Vec3 thrust = getStaticLogThrust();
        boolean checkStructure = thrust == null;
        if (checkStructure) thrust = getStructureLogThrust();
        if (thrust == null || thrust.y < -0.999999) {
            this.applyGravity();
        }

        Vec3 movement = this.getDeltaMovement();
        double impactSpeed = movement.length();
        Vec3 start = position();
        this.move(MoverType.SELF, movement);
        int radius = calculateExplosionRadius(impactSpeed);

        // A rotated bore can touch the world-aligned hitbox even on a clean exit.
        // Preserve axial momentum only when the shot completed its forward travel.
        double forward = checkStructure && thrust != null ? movement.dot(thrust) : 0;
        boolean clearBore = forward > 0 && position().subtract(start).dot(thrust) >= forward - 1.0E-5;
        boolean impact = !clearBore && impactSpeed > INSTANT_EXPLOSION_THRESHOLD
                && (horizontalCollision || verticalCollision);
        // Only recheck the destination when a detonation is possible, including entry on the last fuse tick.
        boolean insideLog = !level().isClientSide() && (impact || (thrust == null && getFuse() <= 1))
                && (getStaticLogThrust() != null || getStructureLogThrust() != null);
        if (!level().isClientSide() && impact && !insideLog
                && !level().getBlockState(getOnPos()).is(PoTags.Blocks.EMPTY_LOGS)) {
            setDeltaMovement(movement);
            discard();
            PoopTntUtil.triggerExplosion(this, radius + 1);
            return;
        }

        this.setDeltaMovement(this.getDeltaMovement().scale(0.98));
        if (this.onGround()) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.7, -0.5, 0.7));
        }
        if (thrust != null) {
            Vec3 velocity = getDeltaMovement();
            double lost = clearBore ? Math.max(0, forward * 0.98 - velocity.dot(thrust)) : 0;
            setDeltaMovement(velocity.add(thrust.scale(MOMENTUM_PER_TICK + lost)));
        }
        // The server owns the fuse. Pause through the launch tick, but allow a real impact outside.
        if (!level().isClientSide() && thrust == null && !insideLog) {
            setFuse(getFuse() - 1);
            if (getFuse() <= 0) {
                discard();
                PoopTntUtil.triggerExplosion(this, radius + 1);
                return;
            }
        }
        updateInWaterStateAndDoFluidPushing();
        if (level().isClientSide()) {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 0.0, 0.0, 0.0);
        }
    }

    @Nullable
    private Vec3 getStructureLogThrust() {
        if (level().isClientSide() || !PoMods.SABLE.isLoaded() || !PoMods.SABLECOMPANION.isLoaded()) return null;
        return SableCompat.logThrust(level(), getBoundingBox().getCenter());
    }

    @Nullable
    private Vec3 getStaticLogThrust() {
        if (level().isClientSide()) return null;
        Vec3 center = getBoundingBox().getCenter();
        BlockState state = level().getBlockState(BlockPos.containing(center));
        if (state.is(PoTags.Blocks.EMPTY_LOGS) && state.hasProperty(DirectionalBlock.FACING)) {
            return Vec3.atLowerCornerOf(state.getValue(DirectionalBlock.FACING).getNormal());
        }
        return null;
    }

    private static int calculateExplosionRadius(double velocity) {
        int radius = MIN_EXPLOSION_RADIUS + (int) (velocity / 0.5);
        return Mth.clamp(radius, MIN_EXPLOSION_RADIUS, MAX_EXPLOSION_RADIUS);
    }

    public void setFuse(int fuse) {
        this.entityData.set(DATA_FUSE_ID, fuse);
    }

    public int getFuse() {
        return this.entityData.get(DATA_FUSE_ID);
    }

    @Nullable
    public LivingEntity getOwner() {
        return owner;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putShort("fuse", (short) this.getFuse());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.setFuse(input.getShortOr("fuse", (short) DEFAULT_FUSE_TIME));
    }

    @Override
    public void restoreFrom(Entity entity) {
        super.restoreFrom(entity);
        if (entity instanceof PoopTntEntity tnt) {
            this.owner = tnt.owner;
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }
}
