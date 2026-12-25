package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.Config;
import com.altnoir.poopsky.client.inventory.CloneInventoryMenu;
import com.altnoir.poopsky.content.block.p.RegenerationChamberBlock;
import com.altnoir.poopsky.content.item.p.ClayFigureItem;
import com.altnoir.poopsky.impl.ChamberSelector;
import com.altnoir.poopsky.impl.CloneSavedData;
import com.altnoir.poopsky.impl.StoredBody;
import com.altnoir.poopsky.impl.network.ChamberViewPayload;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.PoComponents;
import com.altnoir.poopsky.init.PoItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

public class RegenerationChamberBlockEntity extends BlockEntity implements IEnergyStorage {
    private final ChamberSelector selector = new ChamberSelector();
    private StoredBody body;
    private CompoundTag appearance = new CompoundTag();

    private UUID owner;
    private String name = "";
    private UUID cloneId;
    private int required;
    private int energy;
    private int legacyPoop;
    private boolean pendingSync;

    public RegenerationChamberBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.REGENERATION_CHAMBER.get(), pos, state);
    }

    private static CompoundTag visibleEquipment(StoredBody stored, HolderLookup.Provider registries) {
        return ContainerHelper.saveAllItems(new CompoundTag(), stored.equipment(), registries);
    }

    public UUID owner() { return owner; }

    public String ownerName() { return name; }

    public UUID cloneId() { return cloneId; }

    public float progress() { return required > 0 ? (float) energy / required : 0; }

    public boolean growing() { return owner != null && cloneId == null; }

    public StoredBody body() { return body; }

    public ChamberSelector selector() { return selector; }

    public CompoundTag appearance() { return appearance; }

    private void attach(StoredBody stored) {
        body = stored;
        stored.addListener(changed -> {
            if (body == changed && level instanceof ServerLevel && !isRemoved()) sync();
        });
    }

    public void store(ServerPlayer player, StoredBody stored) {
        owner = player.getUUID();
        name = player.getGameProfile().getName();
        required = energy = Config.CLONE_ENERGY.get();
        attach(stored);
        finish((ServerLevel) level);
    }

    private void finish(ServerLevel server) {
        cloneId = UUID.randomUUID();
        CloneSavedData.get(server.getServer()).add(server, this);
        sync();
    }

    public void wake(ServerPlayer player, boolean respawn) {
        StoredBody incoming = body;
        clear((ServerLevel) level, false);
        incoming.apply(player, respawn);
    }

    public void interact(Player player, ItemStack stack) {
        if (!(level instanceof ServerLevel server)) return;
        refundLegacy(server);
        if (body != null && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, viewer) -> new CloneInventoryMenu(id, inventory, this),
                    Component.translatable("container.poopsky.clone", name)));
            return;
        }
        if (owner == null) {
            if (!stack.is(PoItems.CLAY_FIGURE.get())) {
                player.displayClientMessage(Component.translatable("message.poopsky.chamber.insert"), true);
                return;
            }
            if (!server.getEntitiesOfClass(Player.class, new AABB(worldPosition).expandTowards(0, 1, 0),
                    occupant -> !occupant.isSpectator()).isEmpty()) return;
            var bound = ClayFigureItem.bind(stack, player).get(PoComponents.CLONE_OWNER);
            if (bound == null) return;
            stack.shrink(1);
            owner = bound.id();
            name = bound.name();
            selector.reset();
            required = Config.CLONE_ENERGY.get();
            sync();
        } else if (growing() && stack.isEmpty() && player.isShiftKeyDown() && owner.equals(player.getUUID())) {
            clear(server, true);
            player.displayClientMessage(Component.translatable("message.poopsky.chamber.cancel"), true);
            return;
        }
        player.displayClientMessage(Component.translatable("message.poopsky.chamber.status",
                name, energy, required, 100L * energy / required), true);
    }

    @Override
    public int receiveEnergy(int offered, boolean simulate) {
        if (offered <= 0 || !canReceive() || !(level instanceof ServerLevel server)) return 0;
        int accepted = Math.min(offered, required - energy);
        if (simulate) return accepted;
        energy += accepted;
        if (energy == required) {
            attach(new StoredBody());
            finish(server);
        } else {
            setChanged();
            pendingSync = true;
        }
        return accepted;
    }

    @Override
    public boolean canReceive() { return !isRemoved() && growing() && energy < required; }

    @Override
    public int getEnergyStored() { return energy; }

    @Override
    public int getMaxEnergyStored() { return required; }

    @Override
    public boolean canExtract() { return false; }

    @Override
    public int extractEnergy(int requested, boolean simulate) { return 0; }

    public void tick(ServerLevel server) {
        refundLegacy(server);
        selector.tick(this, server);
        if (pendingSync && server.getGameTime() % 10 == 0) sync();
    }

    // Old unfinished cultures have no clay figure. Return their inputs once on the server.
    private void refundLegacy(ServerLevel server) {
        if (legacyPoop <= 0) return;
        Block.popResource(server, worldPosition, new ItemStack(PoItems.POOP.get(), legacyPoop));
        legacyPoop = 0;
        setChanged();
    }

    public void clear(ServerLevel server, boolean refund) {
        refundLegacy(server);
        selector.removed(server);
        if (cloneId != null) {
            CloneSavedData.get(server.getServer()).remove(cloneId);
            StoredBody old = body;
            body = null;
            if (refund && old != null) {
                CompoundTag view = getUpdateTag(server.registryAccess());
                view.put("Equipment", visibleEquipment(old, server.registryAccess()));
                view.putInt("Facing", getBlockState().getValue(RegenerationChamberBlock.FACING).get2DDataValue());
                view.putBoolean("Death", true);
                PacketDistributor.sendToPlayersTrackingChunk(server, server.getChunkAt(worldPosition).getPos(),
                        new ChamberViewPayload(worldPosition, view));
                server.playSound(null, worldPosition, SoundEvents.PLAYER_DEATH, SoundSource.PLAYERS, 1, 1);
                old.die(server, worldPosition);
            }
        } else if (refund && owner != null) {
            ItemStack figure = new ItemStack(PoItems.CLAY_FIGURE.get());
            figure.set(PoComponents.CLONE_OWNER, new ClayFigureItem.Owner(owner, name));
            Block.popResource(server, worldPosition, figure);
        }
        owner = cloneId = null;
        name = "";
        energy = required = 0;
        if (server.getBlockState(worldPosition).is(getBlockState().getBlock())) sync();
    }

    private void sync() {
        pendingSync = false;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (body != null) tag.put("Body", body.save(registries));
        writeState(tag);
    }

    private void writeState(CompoundTag tag) {
        if (legacyPoop > 0) tag.putInt("Amount", legacyPoop);
        if (owner == null) return;
        tag.putUUID("Owner", owner);
        tag.putString("Name", name);
        if (cloneId != null) tag.putUUID("Clone", cloneId);
        tag.putInt("RequiredFE", required);
        tag.putInt("Energy", energy);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        name = tag.getString("Name");
        cloneId = tag.hasUUID("Clone") ? tag.getUUID("Clone") : null;
        body = null;
        appearance = tag.getCompound("Equipment");
        if (cloneId != null && !tag.contains("Equipment")) {
            attach(StoredBody.load(tag.getCompound("Body"), registries));
        }
        legacyPoop = 0;
        required = tag.getInt("RequiredFE");
        if (required <= 0 && cloneId == null) {
            owner = null;
            name = "";
            legacyPoop = Math.clamp(tag.getInt("Amount"), 0, 88);
        }
        if (cloneId != null && required <= 0) required = 1;
        energy = cloneId != null ? required : Math.clamp(tag.getInt("Energy"), 0, required);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeState(tag);
        // NeoForge skips empty block entity packets, so even an emptied chamber needs a payload.
        tag.put("Equipment", body == null ? new CompoundTag() : visibleEquipment(body, registries));
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
