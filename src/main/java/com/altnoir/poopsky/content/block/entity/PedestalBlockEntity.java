package com.altnoir.poopsky.content.block.entity;

import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import com.altnoir.poopsky.impl.util.PoItemStorage;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.core.UUIDUtil;
import com.mojang.serialization.MapCodec;
import com.altnoir.poopsky.impl.util.BlockEntityUtil;
import com.altnoir.poopsky.init.PoBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class PedestalBlockEntity extends BlockEntity {
    private final PoItemStorage inventory = new PoItemStorage(1) {
        @Override
        protected int getCapacity(int slot, ItemResource resource) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot, ItemStack previousContents) {
            contentsVersion++;
            setChanged();
            BlockEntityUtil.syncToClient(PedestalBlockEntity.this, Block.UPDATE_CLIENTS);
        }
    };
    private final ResourceHandler<ItemResource> input = new RangedResourceHandler<>(inventory, 0, 1) {
        @Override
        public int extract(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }
    };
    private final ResourceHandler<ItemResource> output = new RangedResourceHandler<>(inventory, 0, 1) {
        @Override
        public int insert(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public boolean isValid(int slot, ItemResource resource) {
            ItemStack stack = resource.toStack(1);
            return false;
        }
    };
    private long contentsVersion;
    private UUID identity = UUID.randomUUID();

    public PedestalBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.PEDESTAL.get(), pos, state);
    }

    public ResourceHandler<ItemResource> getHandler(@Nullable Direction direction) {
        if (direction == Direction.UP) return input;
        if (direction == Direction.DOWN) return output;
        return inventory;
    }

    public ItemStack getItem() {
        return inventory.getStackInSlot(0);
    }

    public long getContentsVersion() {
        return contentsVersion;
    }

    public UUID getIdentity() {
        return identity;
    }

    public boolean insertOne(ItemStack stack) {
        return inventory.insertItem(0, stack.copyWithCount(1), false).isEmpty();
    }

    public ItemStack removeItem() {
        return inventory.extractItem(0, 1, false);
    }

    public void dropContents() {
        if (level != null && !level.isClientSide()) {
            ItemStack item = removeItem();
            if (!item.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX() + 0.5D, worldPosition.getY() + 0.7D,
                        worldPosition.getZ() + 0.5D, item);
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        HolderLookup.Provider registries = level.registryAccess();
        output.putChild("inventory", inventory);
        tag.store("identity", UUIDUtil.CODEC, identity);
        tag.putLong("contents_version", contentsVersion);
        output.store(tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
        HolderLookup.Provider registries = input.lookup();
        input.readChild("inventory", inventory);
        if (tag.read("identity", UUIDUtil.CODEC).isPresent()) identity = tag.read("identity", UUIDUtil.CODEC).orElseThrow();
        contentsVersion = tag.getLongOr("contents_version", 0L);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        dropContents();
    }

}
