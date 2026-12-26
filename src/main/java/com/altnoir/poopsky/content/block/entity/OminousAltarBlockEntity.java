package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.content.block.AltarRitualAnimation;
import com.altnoir.poopsky.content.recipe.AltarRecipe;
import com.altnoir.poopsky.content.recipe.PoRecipeLookup;
import com.altnoir.poopsky.impl.util.BlockEntityUtil;
import com.altnoir.poopsky.impl.util.PoItemStorage;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.PoRecipes;
import com.altnoir.poopsky.init.PoSoundEvents;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.LongStream;

public class OminousAltarBlockEntity extends BlockEntity implements Overclockable {
    public static final List<BlockPos> PEDESTAL_OFFSETS = List.of(
            new BlockPos(0, 0, -3), new BlockPos(2, 0, -2), new BlockPos(3, 0, 0), new BlockPos(2, 0, 2),
            new BlockPos(0, 0, 3), new BlockPos(-2, 0, 2), new BlockPos(-3, 0, 0), new BlockPos(-2, 0, -2)
    );
    private static final int START_RETRY_INTERVAL = 20;
    private static final int INPUT = 0;
    private static final int OUTPUT = 1;
    private final PoItemStorage inventory = new PoItemStorage(2) {
        @Override
        protected int getCapacity(int slot, ItemResource resource) {
            return slot == INPUT ? 1 : 64;
        }

        @Override
        protected void onContentsChanged(int slot, ItemStack previousContents) {
            if (slot == INPUT) {
                inputVersion++;
                startRetryCooldown = 0;
            }
            setChanged();
            BlockEntityUtil.syncToClient(OminousAltarBlockEntity.this, Block.UPDATE_CLIENTS);
        }
    };
    private final ResourceHandler<ItemResource> top = new RangedResourceHandler<>(inventory, INPUT, INPUT + 1) {
        @Override
        public int extract(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }
    };
    private final ResourceHandler<ItemResource> bottom = new RangedResourceHandler<>(inventory, OUTPUT, OUTPUT + 1) {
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
    private final ResourceHandler<ItemResource> side = new RangedResourceHandler<>(inventory, INPUT, OUTPUT + 1) {
        @Override
        public int insert(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            return slot == INPUT ? super.insert(slot, resource, amount, transaction) : 0;
        }

        @Override
        public int extract(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            return slot == OUTPUT ? super.extract(slot, resource, amount, transaction) : 0;
        }
    };
    private final OverclockState overclockState = new OverclockState();
    private final Map<BlockPos, GlassJarBlockEntity> supplying = new LinkedHashMap<>();
    private final Map<BlockPos, PedestalBlockEntity> participants = new LinkedHashMap<>();
    private final Map<BlockPos, Long> participantVersions = new LinkedHashMap<>();
    private long inputVersion;
    private int startRetryCooldown;
    private @Nullable RecipeHolder<AltarRecipe> active;
    private List<ItemStack> snapshot = List.of();
    private long startInputVersion;
    private long rateRemainder;
    private int consumed;
    private int elapsedTicks;
    private @Nullable CompoundTag pendingRitual;
    private float clientProgress;
    private float clientProgressStep;
    private float lastSyncedProgress;
    private long lastProgressSyncTick;
    private List<BlockPos> clientJars = List.of();
    private List<BlockPos> clientPedestals = List.of();

    public OminousAltarBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.OMINOUS_ALTAR.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, OminousAltarBlockEntity altar) {
        if (level.isClientSide()) altar.tickClient();
        else altar.tickServer();
    }

    public ResourceHandler<ItemResource> getHandler(@Nullable Direction direction) {
        if (direction == Direction.UP) return top;
        if (direction == Direction.DOWN) return bottom;
        return side;
    }

    @Override
    public OverclockState getOverclockState() {
        return overclockState;
    }

    public ItemStack getInput() {
        return inventory.getStackInSlot(INPUT);
    }

    public ItemStack getOutput() {
        return inventory.getStackInSlot(OUTPUT);
    }

    public float getClientProgress() {
        return clientProgress;
    }

    public float getClientProgress(float partialTick) {
        return Math.min(1.0F, Math.max(0.0F, clientProgress + clientProgressStep * partialTick));
    }

    public List<BlockPos> getClientJars() {
        return clientJars;
    }

    public boolean isClientPedestal(BlockPos pos) {
        return clientPedestals.contains(pos);
    }

    public boolean insertOne(ItemStack stack) {
        return inventory.insertItem(INPUT, stack.copyWithCount(1), false).isEmpty();
    }

    public ItemStack removeInput() {
        return inventory.extractItem(INPUT, 1, false);
    }

    public ItemStack takeItem() {
        return !getOutput().isEmpty() ? inventory.extractItem(OUTPUT, 64, false) : inventory.extractItem(INPUT, 1, false);
    }

    public void dropContents() {
        if (level == null || level.isClientSide()) return;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.extractItem(slot, Integer.MAX_VALUE, false);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX() + 0.5D, worldPosition.getY() + 0.8D,
                        worldPosition.getZ() + 0.5D, stack);
            }
        }
    }

    private void tickClient() {
        clientProgress = Math.min(1.0F, clientProgress + clientProgressStep);
        if (clientProgress <= 0.0F || getInput().isEmpty()) return;

        double density = (double) clientProgress * clientProgress;
        double time = level.getGameTime();
        if (level.getRandom().nextDouble() < 0.04D + 0.14D * density) {
            AltarRitualAnimation.spawnSpark(level,
                    Vec3.atLowerCornerWithOffset(worldPosition, 0.5D, AltarRitualAnimation.altarItemY(time), 0.5D));
        }
        for (BlockPos pedestalPos : clientPedestals) {
            if (level.getRandom().nextDouble() < 0.015D + 0.065D * density
                    && level.isLoaded(pedestalPos)
                    && level.getBlockEntity(pedestalPos) instanceof PedestalBlockEntity pedestal
                    && !pedestal.getItem().isEmpty()) {
                Vec3 position = AltarRitualAnimation.orbitPosition(pedestalPos.subtract(worldPosition), time, getClientProgress(0.5F));
                AltarRitualAnimation.spawnSpark(level, position.add(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ()));
            }
        }
    }

    private static boolean isSavedProgressValid(CompoundTag saved, ListTag sources, AltarRecipe recipe) {
        int consumed = saved.getIntOr("consumed", 0);
        if (recipe.requiresFluid()) {
            return !saved.contains("elapsed_ticks") && consumed >= 0 && consumed < recipe.fluid().getAmount();
        }
        int elapsedTicks = saved.getIntOr("elapsed_ticks", 0);
        return saved.contains("elapsed_ticks") && elapsedTicks >= 0 && elapsedTicks < recipe.duration()
                && consumed == 0 && sources.isEmpty();
    }

    private void tickServer() {
        if (pendingRitual != null && !restoreRitual()) return;
        if (active != null) {
            if (level.getServer().getRecipeManager().byKey(active.id()).orElse(null) != active || !inputsUnchanged()
                    || inputVersion != startInputVersion
                    || participants.entrySet().stream().anyMatch(entry ->
                    !level.isLoaded(entry.getKey()) || level.getBlockEntity(entry.getKey()) != entry.getValue()
                            || entry.getValue().getContentsVersion() != participantVersions.get(entry.getKey()))
                    || !canOutput(active.value().result()) || supplying.entrySet().stream().anyMatch(entry ->
                    !level.isLoaded(entry.getKey()) || level.getBlockEntity(entry.getKey()) != entry.getValue())) {
                cancel();
                return;
            }
            advance();
            return;
        }
        if (startRetryCooldown > 0) startRetryCooldown--;
        if (getInput().isEmpty() || startRetryCooldown > 0) return;
        var input = captureInput();
        if (input == null) {
            startRetryCooldown = START_RETRY_INTERVAL;
            return;
        }
        var match = PoRecipeLookup.all(level, PoRecipes.ALTAR.type().get()).stream()
                .filter(holder -> holder.value().matches(input, level))
                .sorted(Comparator.comparing(holder -> holder.id().toString()))
                .findFirst().orElse(null);
        if (match == null || !canOutput(match.value().result())) {
            startRetryCooldown = START_RETRY_INTERVAL;
            return;
        }
        List<GlassJarBlockEntity> sources = List.of();
        if (match.value().requiresFluid()) {
            sources = findMatchingJars(match.value().fluid());
            long total = sources.stream().mapToLong(jar -> jar.getTank().getFluidAmount()).sum();
            if (total < match.value().fluid().getAmount()) {
                startRetryCooldown = START_RETRY_INTERVAL;
                return;
            }
        }
        active = match;
        snapshot = currentStacks();
        participants.clear();
        participantVersions.clear();
        supplying.clear();
        for (GlassJarBlockEntity jar : sources) {
            supplying.put(jar.getBlockPos().immutable(), jar);
        }
        startInputVersion = inputVersion;
        for (int i = 0; i < PEDESTAL_OFFSETS.size(); i++) {
            if (!snapshot.get(i + 1).isEmpty()) {
                BlockPos pos = worldPosition.offset(PEDESTAL_OFFSETS.get(i));
                if (level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal) {
                    participants.put(pos, pedestal);
                    participantVersions.put(pos, pedestal.getContentsVersion());
                }
            }
        }
        consumed = 0;
        rateRemainder = 0;
        elapsedTicks = 0;
        setChanged();
        BlockEntityUtil.syncToClient(this, Block.UPDATE_CLIENTS);
    }

    private List<GlassJarBlockEntity> findMatchingJars(FluidStack required) {
        if (required.isEmpty() || level == null) return List.of();
        List<GlassJarBlockEntity> found = new ArrayList<>();
        for (int i = 0; i < 49; i++) {
            BlockPos pos = worldPosition.offset(i / 7 - 3, 0, i % 7 - 3);
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof GlassJarBlockEntity jar
                    && !jar.getTank().isEmpty()
                    && FluidStack.isSameFluidSameComponents(jar.getTank().getFluid(), required)) {
                found.add(jar);
            }
        }
        found.sort(Comparator.comparingLong(jar -> jar.getBlockPos().asLong()));
        return found;
    }

    private List<GlassJarBlockEntity> supplyingJars(FluidStack required) {
        if (required.isEmpty()) return List.of();
        return supplying.entrySet().stream()
                .filter(entry -> level != null && level.isLoaded(entry.getKey())
                        && level.getBlockEntity(entry.getKey()) == entry.getValue())
                .map(Map.Entry::getValue)
                .filter(jar -> FluidStack.isSameFluidSameComponents(jar.getTank().getFluid(), required)
                        && !jar.getTank().isEmpty())
                .sorted(Comparator.comparingLong(jar -> jar.getBlockPos().asLong()))
                .toList();
    }

    private void advance() {
        AltarRecipe recipe = active.value();
        boolean finished;
        if (recipe.requiresFluid()) {
            List<GlassJarBlockEntity> available = supplyingJars(recipe.fluid());
            if (available.isEmpty()) {
                cancel();
                return;
            }
            drainFluid(recipe, available);
            finished = consumed >= recipe.fluid().getAmount();
        } else {
            long elapsed = (long) elapsedTicks + updateOverclock(level, worldPosition);
            elapsedTicks = (int) Math.min(elapsed, recipe.duration());
            finished = elapsed >= recipe.duration();
        }
        if (finished) {
            complete(recipe);
        } else {
            setChanged();
            BlockEntityUtil.syncToClient(this, Block.UPDATE_CLIENTS);
        }
    }

    private void complete(AltarRecipe recipe) {
        inventory.extractItem(INPUT, 1, false);
        for (BlockPos offset : PEDESTAL_OFFSETS) {
            BlockEntity entity = level.getBlockEntity(worldPosition.offset(offset));
            if (entity instanceof PedestalBlockEntity pedestal && !pedestal.getItem().isEmpty()) {
                pedestal.removeItem();
            }
        }
        if (!recipe.result().isEmpty()) {
            ItemStack output = getOutput();
            if (output.isEmpty()) inventory.setStackInSlot(OUTPUT, recipe.result().copy());
            else inventory.setStackInSlot(OUTPUT, output.copyWithCount(output.getCount() + recipe.result().getCount()));
        }
        cancel();
        if (level instanceof ServerLevel serverLevel) {
            if (!recipe.command().isBlank()) {
                serverLevel.getServer().getCommands().performPrefixedCommand(
                        serverLevel.getServer().createCommandSourceStack()
                                .withLevel(serverLevel)
                                .withPosition(Vec3.atCenterOf(worldPosition))
                                .withSuppressedOutput(),
                        recipe.command());
            }
            double y = worldPosition.getY() + AltarRitualAnimation.altarItemY(level.getGameTime());
            serverLevel.sendParticles(ParticleTypes.FIREWORK, worldPosition.getX() + 0.5D, y, worldPosition.getZ() + 0.5D,
                    12, 0.05D, 0.05D, 0.05D, 0.12D);
            serverLevel.playSound(null, worldPosition, PoSoundEvents.BLOCK_OMINOUS_ALTAR_COMPLETE.get(), SoundSource.BLOCKS, 0.65F, 1.1F);
        }
    }

    private boolean canOutput(ItemStack result) {
        if (result.isEmpty()) return true;
        ItemStack output = getOutput();
        return (output.isEmpty() || ItemStack.isSameItemSameComponents(output, result))
                && output.getCount() + result.getCount() <= Math.min(result.getMaxStackSize(), inventory.getSlotLimit(OUTPUT));
    }

    private @Nullable AltarRecipe.Input captureInput() {
        List<ItemStack> stacks = currentStacks();
        if (stacks.isEmpty()) return null;
        return new AltarRecipe.Input(stacks.getFirst(), stacks.subList(1, stacks.size()).stream().filter(s -> !s.isEmpty()).toList());
    }

    private List<ItemStack> currentStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(getInput().copy());
        for (BlockPos offset : PEDESTAL_OFFSETS) {
            BlockPos pos = worldPosition.offset(offset);
            if (!level.isLoaded(pos)) return List.of();
            if (level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal)
                stacks.add(pedestal.getItem().copy());
            else stacks.add(ItemStack.EMPTY);
        }
        return stacks;
    }

    private static boolean sameStacks(List<ItemStack> left, List<ItemStack> right) {
        if (left.size() != right.size()) return false;
        for (int i = 0; i < left.size(); i++) {
            if (!ItemStack.matches(left.get(i), right.get(i))) return false;
        }
        return true;
    }

    private boolean inputsUnchanged() {
        List<ItemStack> current = currentStacks();
        return sameStacks(current, snapshot);
    }

    private void drainFluid(AltarRecipe recipe, List<GlassJarBlockEntity> available) {
        rateRemainder += (long) updateOverclock(level, worldPosition) * recipe.fluid().getAmount();
        int budget = (int) Math.min(recipe.fluid().getAmount() - consumed, rateRemainder / recipe.duration());
        rateRemainder %= recipe.duration();
        supplying.clear();
        for (GlassJarBlockEntity jar : available) supplying.put(jar.getBlockPos().immutable(), jar);
        var resource = FluidResource.of(recipe.fluid());
        for (int i = 0; i < available.size(); i++) {
            GlassJarBlockEntity jar = available.get(i);
            if (budget <= 0) break;
            int amount = Math.min(budget, Math.max(1, (int) Math.ceil((double) budget / (available.size() - i))));
            int drained = jar.getTank().drain(resource, amount);
            consumed += drained;
            budget -= drained;
        }
        supplying.entrySet().removeIf(entry -> entry.getValue().getTank().isEmpty());
    }

    private void cancel() {
        active = null;
        pendingRitual = null;
        snapshot = List.of();
        supplying.clear();
        participants.clear();
        participantVersions.clear();
        consumed = 0;
        rateRemainder = 0;
        elapsedTicks = 0;
        setChanged();
        BlockEntityUtil.syncToClient(this, Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.readChild("inventory", inventory);
        pendingRitual = input.read("ritual", CompoundTag.CODEC).map(CompoundTag::copy).orElse(null);
        if (level != null && level.isClientSide()) {
            float nextProgress = input.getFloatOr("ritual_progress", 0.0F);
            long now = level.getGameTime();
            long elapsed = Math.max(1L, now - lastProgressSyncTick);
            clientProgressStep = nextProgress > lastSyncedProgress
                    ? (nextProgress - lastSyncedProgress) / elapsed : 0.0F;
            lastSyncedProgress = nextProgress;
            lastProgressSyncTick = now;
            if (nextProgress <= 0.0F) {
                clientProgress = 0.0F;
                clientProgressStep = 0.0F;
            }
            long[] positions = input.read("ritual_jars", Codec.LONG_STREAM).map(LongStream::toArray).orElseGet(() -> new long[0]);
            List<BlockPos> jarPositions = new ArrayList<>(positions.length);
            for (long pos : positions) jarPositions.add(BlockPos.of(pos));
            clientJars = List.copyOf(jarPositions);
            long[] pedestals = input.read("ritual_pedestals", Codec.LONG_STREAM).map(LongStream::toArray).orElseGet(() -> new long[0]);
            List<BlockPos> pedestalPositions = new ArrayList<>(pedestals.length);
            for (long pos : pedestals) pedestalPositions.add(BlockPos.of(pos));
            clientPedestals = List.copyOf(pedestalPositions);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        HolderLookup.Provider registries = level.registryAccess();
        output.putChild("inventory", inventory);
        if (pendingRitual != null) {
            tag.put("ritual", pendingRitual.copy());
        } else if (active != null) {
            CompoundTag ritual = new CompoundTag();
            ritual.putString("recipe", active.id().toString());
            ritual.putInt("consumed", consumed);
            ritual.putLong("remainder", rateRemainder);
            if (!active.value().requiresFluid()) {
                ritual.putInt("elapsed_ticks", elapsedTicks);
            }
            ritual.putBoolean("invalidated", inputVersion != startInputVersion
                    || participants.entrySet().stream().anyMatch(entry ->
                    entry.getValue().getContentsVersion() != participantVersions.get(entry.getKey())));
            ListTag items = new ListTag();
            for (ItemStack stack : snapshot) {
            var ops = registries.createSerializationContext(NbtOps.INSTANCE);
            items.add(stack.isEmpty() ? new CompoundTag() : ItemStack.CODEC.encodeStart(ops, stack).getOrThrow());
        }
            ritual.put("items", items);
            ListTag pedestals = new ListTag();
            for (var entry : participants.entrySet()) {
                CompoundTag item = new CompoundTag();
                item.putLong("pos", entry.getKey().asLong());
                item.store("id", UUIDUtil.CODEC, entry.getValue().getIdentity());
                item.putLong("version", participantVersions.get(entry.getKey()));
                pedestals.add(item);
            }
            ritual.put("pedestals", pedestals);
            ListTag sources = new ListTag();
            for (var entry : supplying.entrySet()) {
                CompoundTag item = new CompoundTag();
                item.putLong("pos", entry.getKey().asLong());
                item.store("id", UUIDUtil.CODEC, entry.getValue().getIdentity());
                sources.add(item);
            }
            ritual.put("sources", sources);
            tag.put("ritual", ritual);
        }
        output.store(tag);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        if (active != null) {
            AltarRecipe recipe = active.value();
            float progress = recipe.requiresFluid()
                    ? (float) ((consumed + (double) rateRemainder / recipe.duration()) / recipe.fluid().getAmount())
                    : (float) elapsedTicks / recipe.duration();
            tag.putFloat("ritual_progress", Math.max(0.001F, progress));
            tag.putLongArray("ritual_jars", supplying.keySet().stream().mapToLong(BlockPos::asLong).toArray());
            tag.putLongArray("ritual_pedestals", participants.keySet().stream().mapToLong(BlockPos::asLong).toArray());
        }
        return tag;
    }

    @SuppressWarnings("unchecked")
    private boolean restoreRitual() {
        CompoundTag saved = pendingRitual;
        ListTag pedestals = saved.getListOrEmpty("pedestals");
        ListTag sources = saved.getListOrEmpty("sources");
        for (BlockPos offset : PEDESTAL_OFFSETS) {
            if (!level.isLoaded(worldPosition.offset(offset))) return false;
        }
        for (ListTag list : List.of(pedestals, sources)) {
            for (int i = 0; i < list.size(); i++) {
                BlockPos pos = BlockPos.of(list.getCompoundOrEmpty(i).getLongOr("pos", 0));
                if (!level.isLoaded(pos)) return false;
            }
        }
        Identifier id = Identifier.tryParse(saved.getStringOr("recipe", ""));
        RecipeHolder<?> holder = id == null ? null : level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id)).orElse(null);
        if (saved.getBooleanOr("invalidated", false) || holder == null || !(holder.value() instanceof AltarRecipe recipe)
                || !isSavedProgressValid(saved, sources, recipe)) {
            cancel();
            return true;
        }
        List<ItemStack> items = new ArrayList<>();
        ListTag savedItems = saved.getListOrEmpty("items");
        for (int i = 0; i < savedItems.size(); i++) {
            items.add(ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
                    savedItems.getCompoundOrEmpty(i)).result().orElse(ItemStack.EMPTY));
        }
        if (items.size() != 9 || !sameStacks(items, currentStacks())
                || !recipe.matches(new AltarRecipe.Input(items.getFirst(),
                items.subList(1, items.size()).stream().filter(stack -> !stack.isEmpty()).toList()), level)) {
            cancel();
            return true;
        }
        participants.clear();
        participantVersions.clear();
        for (int i = 0; i < pedestals.size(); i++) {
            CompoundTag item = pedestals.getCompoundOrEmpty(i);
            BlockPos pos = BlockPos.of(item.getLongOr("pos", 0L));
            if (!item.read("id", UUIDUtil.CODEC).isPresent() || !(level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal)
                    || !pedestal.getIdentity().equals(item.read("id", UUIDUtil.CODEC).orElseThrow())
                    || pedestal.getContentsVersion() != item.getLongOr("version", 0L)) {
                cancel();
                return true;
            }
            participants.put(pos, pedestal);
            participantVersions.put(pos, pedestal.getContentsVersion());
        }
        supplying.clear();
        for (int i = 0; i < sources.size(); i++) {
            CompoundTag item = sources.getCompoundOrEmpty(i);
            BlockPos pos = BlockPos.of(item.getLongOr("pos", 0L));
            if (!item.read("id", UUIDUtil.CODEC).isPresent() || !(level.getBlockEntity(pos) instanceof GlassJarBlockEntity jar)
                    || !jar.getIdentity().equals(item.read("id", UUIDUtil.CODEC).orElseThrow())) {
                cancel();
                return true;
            }
            supplying.put(pos, jar);
        }
        active = (RecipeHolder<AltarRecipe>) holder;
        snapshot = List.copyOf(items);
        startInputVersion = inputVersion;
        consumed = saved.getIntOr("consumed", 0);
        rateRemainder = Math.max(0, saved.getLongOr("remainder", 0L));
        elapsedTicks = saved.getIntOr("elapsed_ticks", 0);
        pendingRitual = null;
        BlockEntityUtil.syncToClient(this, Block.UPDATE_CLIENTS);
        return true;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        dropContents();
    }

}
