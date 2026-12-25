package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.block.ToiletFluid;
import com.altnoir.poopsky.content.block.ToiletPortal;
import com.altnoir.poopsky.content.block.abs.AbstractLinkedToiletBlockEntity;
import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import com.altnoir.poopsky.impl.util.PoFluidTank;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.ToiletTypes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jetbrains.annotations.Nullable;

public class ToiletBlockEntity extends AbstractLinkedToiletBlockEntity {
    private ToiletType toiletType;

    private PoFluidTank fluidHandler;

    public ToiletBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.TOILET_BLOCK_ENTITY.get(), pos, state);
        this.toiletType = inferDefaultType(state);
    }

    private static ToiletType inferDefaultType(BlockState state) {
        if (state.getBlock() instanceof AbstractToiletBlock toiletBlock) {
            return toiletBlock.getDefaultToiletType();
        }
        return ToiletTypes.COBBLESTONE;
    }

    public ToiletType getToiletType() {
        return toiletType;
    }

    public boolean isEndPortal() {
        return ToiletPortal.isEndPortal(getBlockState());
    }

    public PoFluidTank getFluidHandler() {
        if (fluidHandler == null) {
            fluidHandler = new ToiletTank();
        }
        return fluidHandler;
    }

    public static Fluid sourceFluid(BlockState state) {
        return ToiletFluid.of(state).fluid();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    public void setToiletType(ToiletType toiletType) {
        this.toiletType = toiletType;
        this.setChanged();
        if (level instanceof ServerLevel serverLevel) {
            syncToiletTypeToBlockState();
            requestModelDataUpdate();
            serverLevel.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    private void syncToiletTypeToBlockState() {
        if (level == null) return;
        BlockState state = getBlockState();
        if (state.getBlock() instanceof AbstractToiletBlock toiletBlock) {
            BlockState updatedState = toiletBlock.applyToiletType(state, toiletType);
            if (updatedState != state) {
                level.setBlock(getBlockPos(), updatedState, 3);
            }
        }
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
        HolderLookup.Provider registries = input.lookup();
        loadLinkedData(tag);
        if (tag.contains("ToiletType")) {
            String id = tag.getStringOr("ToiletType", "");
            ToiletType type = ToiletType.byId(id);
            if (type != null) {
                this.toiletType = type;
            }
        }
        if (level != null && level.isClientSide()) {
            requestModelDataUpdate();
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        HolderLookup.Provider registries = level.registryAccess();
        saveLinkedData(tag);
        if (toiletType != null) {
            tag.putString("ToiletType", toiletType.id());
        }
        output.store(tag);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // 管道会缓存能力实例。液体由当前方块状态决定，只在访问时补满，保留同一刻内的抽取上限。
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel) clearLinkedBlock();
        super.preRemoveSideEffects(pos, state);
    }

    private final class ToiletTank extends PoFluidTank {
        private Fluid lastSource;
        private long lastChange;

        private ToiletTank() {
            super(8_888_000);
        }

        @Override
        protected void refresh() {
            Fluid source = sourceFluid(getBlockState());
            if (source != lastSource) {
                lastSource = source;
                stacks.set(0, source == Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(source, capacity));
            } else if (source != Fluids.EMPTY && stacks.get(0).getAmount() < capacity && level != null && lastChange != level.getGameTime()) {
                stacks.set(0, new FluidStack(source, capacity));
            }
        }

        @Override
        protected void onContentsChanged(int slot, FluidStack previous) {
            if (level != null) lastChange = level.getGameTime();
        }

        @Override
        public boolean isValid(int slot, FluidResource resource) {
            return resource.getFluid() == sourceFluid(getBlockState()) && resource.isComponentsPatchEmpty();
        }
    }
}
