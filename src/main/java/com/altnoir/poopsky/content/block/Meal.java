package com.altnoir.poopsky.content.block;

import com.altnoir.poopsky.content.item.p.MealPlateItem;
import com.altnoir.poopsky.impl.util.ItemStackUtil;
import com.altnoir.poopsky.init.PoComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.nio.ByteBuffer;
import java.util.*;

/** Insertion order is preserved. Each unsigned slot packs a six-bit food index and a two-bit position. */
public final class Meal {
    public static final int CAPACITY = 64;
    public static final int FIRST_TICKS = 32;
    public static final int NEXT_TICKS = 8;
    public static final Meal EMPTY = new Meal(List.of(), new byte[0]);
    public static final Codec<Meal> CODEC = RecordCodecBuilder.<Packed>create(instance -> instance.group(
            ItemStack.CODEC.listOf(0, CAPACITY).fieldOf("foods").forGetter(Packed::foods),
            Codec.BYTE_BUFFER.fieldOf("slots").forGetter(Packed::slots)
    ).apply(instance, Packed::new)).comapFlatMap(packed -> {
        var buffer = packed.slots();
        if (buffer.remaining() > CAPACITY) return DataResult.error(() -> "Too many meal slots");
        byte[] slots = new byte[buffer.remaining()];
        buffer.get(slots);
        return validate(packed.foods(), slots);
    }, meal -> new Packed(meal.foods, ByteBuffer.wrap(meal.slots.clone())));
    public static final StreamCodec<RegistryFriendlyByteBuf, Meal> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public Meal decode(RegistryFriendlyByteBuf buf) {
            int size = buf.readUnsignedByte();
            if (size > CAPACITY) throw new DecoderException("Meal palette too large");
            var foods = new ArrayList<ItemStack>(size);
            for (int i = 0; i < size; i++) foods.add(ItemStack.STREAM_CODEC.decode(buf));
            return validate(foods, buf.readByteArray(CAPACITY)).getOrThrow(DecoderException::new);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, Meal meal) {
            buf.writeByte(meal.foods.size());
            for (var food : meal.foods) ItemStack.STREAM_CODEC.encode(buf, food);
            buf.writeByteArray(meal.slots);
        }
    };
    private final List<ItemStack> foods;
    private final byte[] slots;
    private final byte[] counts;
    private Component name;
    private List<ItemStack> summary;
    private Meal(List<ItemStack> foods, byte[] slots) {
        this.foods = List.copyOf(foods);
        this.slots = slots;
        counts = new byte[foods.size()];
        for (byte slot : slots) counts[index(slot)]++;
    }

    private static int index(byte slot) {
        return Byte.toUnsignedInt(slot) >>> 2;
    }

    private static boolean nested(ItemStack stack) {
        return stack.getItem() instanceof MealPlateItem || stack.has(PoComponents.MEAL.get());
    }

    private static DataResult<Meal> validate(List<ItemStack> foods, byte[] slots) {
        int occupied = 0;
        long used = 0;
        for (int i = 0; i < slots.length; i++) {
            if (i % 4 == 0) occupied = 0;
            int bit = 1 << (slots[i] & 3);
            int id = index(slots[i]);
            if ((occupied & bit) != 0 || id >= foods.size()) {
                return DataResult.error(() -> "Invalid meal slot");
            }
            occupied |= bit;
            used |= 1L << id;
        }
        if (Long.bitCount(used) != foods.size()) return DataResult.error(() -> "Unused meal food");
        for (int i = 0; i < foods.size(); i++) {
            var food = foods.get(i);
            if (food.getCount() != 1 || nested(food)) return DataResult.error(() -> "Invalid meal food");
            for (int j = 0; j < i; j++) {
                if (ItemStack.isSameItemSameComponents(food, foods.get(j))) {
                    return DataResult.error(() -> "Duplicate meal food");
                }
            }
        }
        return DataResult.success(slots.length == 0 ? EMPTY : new Meal(foods, slots));
    }

    public static Meal of(ItemStack stack) {
        return stack.getOrDefault(PoComponents.MEAL.get(), EMPTY);
    }

    public static void consume(Player player, ItemStack original) {
        var stack = original.copyWithCount(1);
        if (nested(stack) || stack.get(DataComponents.FOOD) == null) return;
        var result = stack.finishUsingItem(player.level(), player);
        if (!player.hasInfiniteMaterials() && !result.isEmpty()) ItemStackUtil.giveOrDrop(player, result);
    }

    public int size() { return slots.length; }
    public boolean isEmpty() { return slots.length == 0; }
    public int kinds() { return foods.size(); }
    public int count(int id) { return counts[id]; }
    public int position(int i) { return slots[i] & 3; }

    // Shared templates are read-only. Copy before handing a serving to a player or food hook.
    public ItemStack template(int id) { return foods.get(id); }
    public ItemStack foodAt(int i) { return foods.get(index(slots[i])); }

    public List<ItemStack> summary() {
        if (summary == null) {
            var items = new ArrayList<ItemStack>(foods.size());
            for (int i = 0; i < foods.size(); i++) items.add(foods.get(i).copyWithCount(counts[i]));
            items.sort(Comparator.comparingInt(ItemStack::getCount).reversed());
            summary = List.copyOf(items);
        }
        return summary;
    }

    public Component name() {
        if (name != null) return name;
        // Names group by item type, while tooltip entries distinguish component variants.
        var totals = new LinkedHashMap<Item, ItemStack>();
        for (byte slot : slots) {
            var stack = foods.get(index(slot));
            var first = totals.get(stack.getItem());
            if (first == null) totals.put(stack.getItem(), stack.copy());
            else first.grow(1);
        }
        var sorted = new ArrayList<>(totals.values());
        sorted.sort(Comparator.comparingInt(ItemStack::getCount).reversed());
        name = switch (sorted.size()) {
            case 0 -> Component.translatable("block.poopsky.meal_plate");
            case 1 -> Component.translatable("item.poopsky.meal.single", sorted.getFirst().getHoverName());
            default -> Component.translatable("item.poopsky.meal.pair", sorted.getFirst().getHoverName(), sorted.get(1).getHoverName());
        };
        return name;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Meal meal) || !Arrays.equals(slots, meal.slots)) return false;
        for (int i = 0; i < foods.size(); i++) {
            if (!ItemStack.isSameItemSameComponents(foods.get(i), meal.foods.get(i))) return false;
        }
        return true;
    }

    @Override
    public int hashCode() {
        int hash = Arrays.hashCode(slots);
        for (var food : foods) hash = 31 * hash + ItemStack.hashItemAndComponents(food);
        return hash;
    }

    public Meal add(ItemStack stack, RandomSource random) {
        if (size() >= CAPACITY || stack.isEmpty() || nested(stack)) {
            throw new IllegalArgumentException("Invalid meal addition");
        }
        int id = 0;
        while (id < foods.size() && !ItemStack.isSameItemSameComponents(foods.get(id), stack)) id++;
        var nextFoods = foods;
        if (id == foods.size()) {
            nextFoods = new ArrayList<>(foods);
            nextFoods.add(stack.copyWithCount(1));
        }
        int free = 15;
        for (int i = size() - size() % 4; i < size(); i++) free &= ~(1 << position(i));
        int skip = random.nextInt(Integer.bitCount(free));
        while (skip-- > 0) free &= free - 1;
        byte[] next = Arrays.copyOf(slots, size() + 1);
        next[size()] = (byte) ((id << 2) | Integer.numberOfTrailingZeros(free));
        return new Meal(nextFoods, next);
    }

    public int nextBite(RandomSource random) {
        int start = (size() - 1) / 4 * 4;
        return start + random.nextInt(size() - start);
    }

    public Meal without(int i) {
        if (i < 0 || i >= size() || i / 4 != (size() - 1) / 4) throw new IllegalArgumentException("Not on top");
        if (size() == 1) return EMPTY;
        int removed = index(slots[i]);
        byte[] next = Arrays.copyOf(slots, size() - 1);
        System.arraycopy(slots, i + 1, next, i, next.length - i);
        if (counts[removed] > 1) return new Meal(foods, next);

        var remaining = new ArrayList<>(foods);
        remaining.remove(removed);
        for (int j = 0; j < next.length; j++) {
            if (index(next[j]) > removed) next[j] -= 4;
        }
        return new Meal(remaining, next);
    }

    public void eatAll(Player player) {
        byte[] remaining = slots.clone();
        for (int end = remaining.length; end > 0; end--) {
            int start = (end - 1) / 4 * 4;
            int chosen = start + player.getRandom().nextInt(end - start);
            var food = foods.get(index(remaining[chosen]));
            remaining[chosen] = remaining[end - 1];
            consume(player, food);
        }
    }

    private record Packed(List<ItemStack> foods, ByteBuffer slots) {}
}
