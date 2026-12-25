package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.Meal;
import com.altnoir.poopsky.impl.util.ItemStackUtil;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.PoComponents;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MealPlateBlockEntity extends BlockEntity {
    // Conservative NBT memory budget for new ingredients, including component patches.
    private static final int MAX_MEAL_BYTES = 64 * 1024;
    private final Map<UUID, Dining> diners = new HashMap<>();
    private Tag unreadableMeal;
    private Meal meal = Meal.EMPTY;
    public MealPlateBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.MEAL_PLATE.get(), pos, state);
    }

    private static Tag encode(Meal value, HolderLookup.Provider registries) {
        return Meal.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), value).getOrThrow();
    }

    public Meal meal() {
        return meal;
    }

    public boolean canAdd() {
        return unreadableMeal == null && meal.size() < Meal.CAPACITY;
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter input) {
        super.applyImplicitComponents(input);
        meal = input.getOrDefault(PoComponents.MEAL.get(), Meal.EMPTY);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (!meal.isEmpty()) builder.set(PoComponents.MEAL.get(), meal);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        HolderLookup.Provider registries = level.registryAccess();
        if (unreadableMeal != null) tag.put("Meal", unreadableMeal.copy());
        else if (!meal.isEmpty()) tag.put("Meal", encode(meal, registries));
        output.store(tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
        HolderLookup.Provider registries = input.lookup();
        meal = Meal.EMPTY;
        unreadableMeal = null;
        var raw = tag.get("Meal");
        if (raw == null) return;
        var result = Meal.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), raw);
        if (result.isSuccess()) {
            meal = result.getOrThrow();
        } else {
            unreadableMeal = raw.copy();
            PoopSky.LOGGER.warn("Preserving unreadable meal at {}: {}", worldPosition,
                    result.error().orElseThrow().message());
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        // NeoForge skips empty update tags, so the last bite must explicitly clear the client plate.
        tag.put("Meal", encode(meal, registries));
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void update(Meal next) {
        meal = next;
        if (meal.isEmpty()) diners.clear();
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public boolean add(Player player, ItemStack food) {
        if (!canAdd() || food.has(PoComponents.MEAL.get())) return false;
        var next = meal.add(food, level.getRandom());
        // A repeat consumes just one extra byte. Reserve room for all remaining slots.
        if (next.kinds() != meal.kinds()) {
            var encoded = Meal.CODEC.encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), next);
            if (!encoded.isSuccess() || encoded.getOrThrow().sizeInBytes() + Meal.CAPACITY > MAX_MEAL_BYTES) {
                return false;
            }
        }
        update(next);
        food.consume(1, player);
        level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1);
        return true;
    }

    public void takeLast(Player player) {
        var food = meal.foodAt(meal.size() - 1).copy();
        update(meal.without(meal.size() - 1));
        ItemStackUtil.giveOrDrop(player, food);
        level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.6F, 1);
    }

    public void stop(Player player) {
        diners.remove(player.getUUID());
    }

    public void eat(Player player) {
        // Vanilla repeats block use every four ticks. Only actual interactions advance a meal.
        long now = level.getGameTime();
        diners.values().removeIf(dining -> now - dining.lastUse > 7);
        UUID id = player.getUUID();
        Dining dining = diners.get(id);
        long due = dining == null ? now + Meal.FIRST_TICKS : dining.nextBite;
        if (dining != null && dining.lastUse == now) return;
        diners.put(id, new Dining(now, now >= due ? now + Meal.NEXT_TICKS : due));
        level.playSound(null, worldPosition, SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.45F, 1);
        if (now < due) return;

        int index = meal.nextBite(level.getRandom());
        ItemStack food = meal.foodAt(index);
        // Remove before invoking third-party food hooks, which may change the world.
        update(meal.without(index));
        Meal.consume(player, food);
    }

    private record Dining(long lastUse, long nextBite) {}
}
