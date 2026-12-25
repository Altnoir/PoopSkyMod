package com.altnoir.poopsky.content.block.entity;

import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.core.UUIDUtil;
import com.mojang.serialization.MapCodec;
import com.altnoir.poopsky.impl.util.BlockEntityUtil;
import com.altnoir.poopsky.init.PoBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.UUID;

public class GlassJarBlockEntity extends BlockEntity {
    public static final int CAPACITY = 4000;
    private final FluidTank tank = new FluidTank(CAPACITY) {
        @Override
        public void setFluid(FluidStack stack) {
            super.setFluid(stack);
            onContentsChanged();
        }

        @Override
        protected void onContentsChanged() {
            setChanged();
            updateLightIfPresenceChanged();
            BlockEntityUtil.syncToClient(GlassJarBlockEntity.this, Block.UPDATE_CLIENTS);
        }
    };
    private UUID identity = UUID.randomUUID();
    private boolean hasFluid;

    public GlassJarBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.GLASS_JAR.get(), pos, state);
    }

    public FluidTank getTank() {
        return tank;
    }

    public UUID getIdentity() {
        return identity;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        updateLightIfPresenceChanged();
    }

    // 仅空/非空切换时写入光照，避免每次增减液体都经过光照管理器。
    private void updateLightIfPresenceChanged() {
        if (level == null || level.isClientSide() || isRemoved()) return;
        boolean nonEmpty = !tank.isEmpty();
        if (nonEmpty == hasFluid) return;
        var lightManager = level.getAuxLightManager(worldPosition);
        if (lightManager == null) return;
        hasFluid = nonEmpty;
        if (nonEmpty) {
            FluidStack fluid = tank.getFluid();
            lightManager.setLightAt(worldPosition, fluid.getFluidType().getLightLevel(fluid));
        } else {
            lightManager.setLightAt(worldPosition, 0);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        HolderLookup.Provider registries = level.registryAccess();
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.store("identity", UUIDUtil.CODEC, identity);
        output.store(tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
        HolderLookup.Provider registries = input.lookup();
        tank.readFromNBT(registries, tag.getCompoundOrEmpty("tank"));
        if (tag.read("identity", UUIDUtil.CODEC).isPresent()) identity = tag.read("identity", UUIDUtil.CODEC).orElseThrow();
        updateLightIfPresenceChanged();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
