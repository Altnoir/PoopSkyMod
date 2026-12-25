package com.altnoir.poopsky.impl;

import com.altnoir.poopsky.compat.curios.CloneAccessories;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class StoredBody extends SimpleContainer {
    public static final int SIZE = 41;
    private final CompoundTag stats;
    private final ListTag accessories;
    private final int selected;
    private Consumer<StoredBody> changeListener;

    public void setChangeListener(Consumer<StoredBody> listener) {
        changeListener = listener;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (changeListener != null) changeListener.accept(this);
    }

    public StoredBody() {
        this(new CompoundTag());
    }

    private StoredBody(CompoundTag stats) {
        super(SIZE);
        this.stats = stats;
        selected = Math.clamp(stats.getIntOr("Selected", 0), 0, 8);
        accessories = stats.getListOrEmpty("Accessories");
    }

    public static StoredBody load(CompoundTag tag, HolderLookup.Provider registries) {
        StoredBody body = new StoredBody(tag.getCompoundOrEmpty("Stats"));
        ContainerHelper.loadAllItems(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag), body.getItems());
        return body;
    }

    public static StoredBody take(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Selected", player.getInventory().getSelectedSlot());
        tag.putFloat("Health", player.getHealth());
        tag.putFloat("Absorption", player.getAbsorptionAmount());
        tag.putInt("Level", player.experienceLevel);
        tag.putInt("Total", player.totalExperience);
        tag.putFloat("Progress", player.experienceProgress);
        var foodOutput = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
        player.getFoodData().addAdditionalSaveData(foodOutput);
        tag.merge(foodOutput.buildResult());
        ListTag effects = new ListTag();
        for (var effect : player.getActiveEffects()) effects.add(MobEffectInstance.CODEC.encodeStart(player.registryAccess().createSerializationContext(NbtOps.INSTANCE), effect).getOrThrow());
        tag.put("Effects", effects);
        ListTag accessories = new ListTag();
        CloneAccessories.slots(player).forEach((key, handler) -> {
            for (int i = 0; i < handler.size(); i++) {
                ItemStack stack = handler.getResource(i).toStack(handler.getAmountAsInt(i));
                if (stack.isEmpty()) continue;
                CompoundTag entry = new CompoundTag();
                entry.putString("Group", key);
                entry.putInt("Slot", i);
                entry.store("Item", ItemStack.CODEC, player.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack);
                accessories.add(entry);
                handler.set(i, ItemResource.EMPTY, 0);
            }
        });
        tag.put("Accessories", accessories);
        StoredBody body = new StoredBody(tag);
        var inventory = player.getInventory();
        for (int i = 0; i < SIZE; i++) body.getItems().set(i, inventory.removeItemNoUpdate(i));
        return body;
    }

    // totalExperience counts historical gains even after enchanting. Merge only unspent XP.
    private static int currentPoints(ServerPlayer player) {
        return (int) Math.min(Integer.MAX_VALUE, levelCost(player.experienceLevel)
                + Math.round(player.experienceProgress * player.getXpNeededForNextLevel()));
    }

    private static long levelCost(long level) {
        if (level <= 16) return level * (level + 6);
        if (level <= 31) return (5 * level * level - 81 * level + 720) / 2;
        return (9 * level * level - 325 * level + 4440) / 2;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        output.store("Stats", CompoundTag.CODEC, stats);
        ContainerHelper.saveAllItems(output, getItems());
        return output.buildResult();
    }

    // Only the selected hand, offhand and armour are sent to nearby clients.
    public NonNullList<ItemStack> equipment() {
        var items = NonNullList.withSize(6, ItemStack.EMPTY);
        items.set(0, getItem(selected).copy());
        items.set(1, getItem(40).copy());
        for (int i = 0; i < 4; i++) items.set(i + 2, getItem(36 + i).copy());
        return items;
    }

    public void apply(ServerPlayer player, boolean respawn) {
        var inventory = player.getInventory();
        List<ItemStack> overflow = new ArrayList<>();
        // Keep items already restored by keepInventory or other mods, even when the same slot is occupied.
        for (int i = 0; i < SIZE; i++) {
            ItemStack incoming = getItems().set(i, ItemStack.EMPTY);
            if (incoming.isEmpty()) continue;
            if (!inventory.getItem(i).isEmpty()) overflow.add(inventory.removeItemNoUpdate(i));
            inventory.setItem(i, incoming);
        }
        var slots = CloneAccessories.slots(player);
        for (Tag raw : accessories) {
            CompoundTag entry = (CompoundTag) raw;
            ItemStack stack = entry.read("Item", ItemStack.OPTIONAL_CODEC, player.registryAccess().createSerializationContext(NbtOps.INSTANCE)).orElse(ItemStack.EMPTY);
            if (stack.isEmpty()) continue;
            var handler = slots.get(entry.getStringOr("Group", ""));
            int index = entry.getIntOr("Slot", 0);
            ItemResource resource = ItemResource.of(stack);
            if (handler != null && index >= 0 && index < handler.size() && handler.getResource(index).isEmpty()
                    && handler.isValid(index, resource)) {
                handler.set(index, resource, stack.getCount());
            } else {
                overflow.add(stack);
            }
        }
        for (ItemStack stack : overflow) inventory.placeItemBackInInventory(stack);
        inventory.setSelectedSlot(selected);
        player.connection.send(new ClientboundSetHeldSlotPacket(selected));
        player.inventoryMenu.broadcastFullState();

        int retained = respawn ? currentPoints(player) : 0;
        player.setExperienceLevels(stats.getIntOr("Level", 0));
        player.totalExperience = stats.getIntOr("Total", 0);
        player.experienceProgress = stats.getFloatOr("Progress", 0.0F);
        if (retained > 0) {
            long points = (long) retained + currentPoints(player);
            int low = 0, high = 65536;
            while (high - low > 1) {
                int mid = (low + high) >>> 1;
                if (levelCost(mid) <= points) low = mid;
                else high = mid;
            }
            player.setExperienceLevels(low);
            player.setExperiencePoints((int) (points - levelCost(low)));
            player.totalExperience = (int) Math.min(Integer.MAX_VALUE, (long) player.totalExperience + retained);
        }
        player.removeAllEffects();
        for (Tag raw : stats.getListOrEmpty("Effects")) {
            var effect = MobEffectInstance.CODEC.parse(player.registryAccess().createSerializationContext(NbtOps.INSTANCE), raw).result().orElse(null);
            if (effect != null) player.addEffect(effect);
        }
        player.getFoodData().readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, player.registryAccess(), stats));
        player.setHealth(stats.contains("Health") ? Math.max(1, stats.getFloatOr("Health", 0.0F)) : player.getMaxHealth());
        player.setAbsorptionAmount(stats.getFloatOr("Absorption", 0.0F));
        player.clearFire();
        player.setTicksFrozen(0);
        player.setAirSupply(player.getMaxAirSupply());
        player.fallDistance = 0;
    }

    public void die(ServerLevel level, BlockPos pos) {
        var drops = removeAllItems();
        for (Tag raw : accessories) {
            drops.add(((CompoundTag) raw).read("Item", ItemStack.OPTIONAL_CODEC, level.registryAccess().createSerializationContext(NbtOps.INSTANCE)).orElse(ItemStack.EMPTY));
        }
        drops.removeIf(stack -> EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP));
        for (ItemStack stack : drops) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        if (level.getGameRules().get(GameRules.MOB_DROPS)) {
            ExperienceOrb.award(level, Vec3.atCenterOf(pos), Math.min(100, 7 * stats.getIntOr("Level", 0)));
        }
    }
}
