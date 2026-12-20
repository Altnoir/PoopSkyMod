package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.block.ToiletPortal;
import com.altnoir.poopsky.content.block.abs.AbstractLinkedToiletBlockEntity;
import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import com.altnoir.poopsky.content.block.p.BaseToiletLavaBlock;
import com.altnoir.poopsky.content.block.p.HardToiletBlock;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.PoFluids;
import com.altnoir.poopsky.init.ToiletTypes;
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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

public class ToiletBlockEntity extends AbstractLinkedToiletBlockEntity {
    private ToiletType toiletType;

    private IFluidHandler fluidHandler;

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

    public IFluidHandler getFluidHandler() {
        if (fluidHandler == null) {
            fluidHandler = new ToiletTank();
        }
        return fluidHandler;
    }

    public static Fluid sourceFluid(BlockState state) {
        if (ToiletPortal.isEndPortal(state)) return PoFluids.END_MATTER.get();
        if (state.getValues().get(BaseToiletLavaBlock.LAVA) == Boolean.TRUE) return Fluids.LAVA;
        return PoFluids.URINE.get();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    public void setToiletType(ToiletType toiletType) {
        this.toiletType = toiletType;
        this.setChanged();
        if (level instanceof ServerLevel serverLevel) {
            syncToiletModeToBlockState();
            requestModelDataUpdate();
            serverLevel.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    private void syncToiletModeToBlockState() {
        if (level == null) return;
        BlockState state = getBlockState();
        boolean shouldBeRedstone = toiletType != null && toiletType.isRedstone();
        if (state.getBlock() instanceof HardToiletBlock) {
            HardToiletBlock.ToiletMode currentMode = state.getValue(HardToiletBlock.TOILET_MODE);
            HardToiletBlock.ToiletMode targetMode = shouldBeRedstone ? HardToiletBlock.ToiletMode.REDSTONE : HardToiletBlock.ToiletMode.DEFAULT;
            if (currentMode != targetMode) {
                level.setBlock(getBlockPos(), state.setValue(HardToiletBlock.TOILET_MODE, targetMode), 3);
            }
        }
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadLinkedData(tag);
        if (tag.contains("ToiletType")) {
            String id = tag.getString("ToiletType");
            ToiletType type = ToiletType.byId(id);
            if (type != null) {
                this.toiletType = type;
            }
        }
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveLinkedData(tag);
        if (toiletType != null) {
            tag.putString("ToiletType", toiletType.id());
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // 管道会缓存能力实例。液体由当前方块状态决定，只在访问时补满，保留同一刻内的抽取上限。
    private final class ToiletTank extends FluidTank {
        private Fluid lastSource;
        private long lastChange;

        private ToiletTank() {
            super(8_888_000);
        }

        private void refresh() {
            Fluid source = sourceFluid(getBlockState());
            if (source != lastSource) {
                lastSource = source;
                setFluid(new FluidStack(source, capacity));
            } else if (fluid.getAmount() < capacity && level != null && lastChange != level.getGameTime()) {
                fluid.setAmount(capacity);
            }
        }

        @Override
        protected void onContentsChanged() {
            if (level != null) lastChange = level.getGameTime();
        }

        @Override
        public FluidStack getFluid() {
            refresh();
            return super.getFluid();
        }

        @Override
        public int getFluidAmount() {
            return getFluid().getAmount();
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            refresh();
            return super.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            refresh();
            return super.drain(maxDrain, action);
        }

        @Override
        public boolean isFluidValid(FluidStack stack) {
            return stack.is(sourceFluid(getBlockState())) && stack.getComponentsPatch().isEmpty();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            refresh();
            return super.fill(resource, action);
        }
    }
}
