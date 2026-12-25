package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.init.PoBlockEntityType;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

import java.util.Optional;

public class FilthySeedbedBlockEntity extends BlockEntity {
    private static final int SPAWN_INTERVAL = 200;
    private static final int BASE_SPAWN_CHANCE = 8;
    private static final int START_RANGE = 4;
    private static final int START_WIDTH = START_RANGE * 2 + 1;
    private static final int OUTER_STARTS = 4;
    private static final int STEPS_PER_START = 4;

    private final int spawnPhase;

    public FilthySeedbedBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.FILTHY_SEEDBED.get(), pos, state);
        this.spawnPhase = Math.floorMod(HashCommon.mix(pos.asLong()), SPAWN_INTERVAL);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, FilthySeedbedBlockEntity seedbed) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        if (Math.floorMod(serverLevel.getGameTime(), SPAWN_INTERVAL) != seedbed.spawnPhase
                || !serverLevel.getGameRules().get(GameRules.SPAWN_MOBS)) {
            return;
        }

        BlockPos spawnPos = pos.above();
        if (!serverLevel.isInWorldBounds(spawnPos) || !serverLevel.getWorldBorder().isWithinBounds(spawnPos)
                || !serverLevel.hasChunkAt(spawnPos) || !serverLevel.isPositionEntityTicking(spawnPos)) {
            return;
        }

        RandomSource random = serverLevel.getRandom();
        if (!shouldAttemptSpawn(serverLevel, spawnPos, random)) {
            return;
        }

        Optional<MobSpawnSettings.SpawnerData> spawnData = getRandomSpawnData(serverLevel, spawnPos, random);
        if (spawnData.isEmpty()) {
            return;
        }

        EntityType<?> entityType = spawnData.get().type();
        Vec3 spawn = Vec3.atBottomCenterOf(spawnPos);
        if (!entityType.canSummon()
                || !SpawnPlacements.isSpawnPositionOk(entityType, serverLevel, spawnPos)
                || !SpawnPlacements.checkSpawnRules(entityType, serverLevel, EntitySpawnReason.NATURAL, spawnPos, random)
                || !serverLevel.noCollision(entityType.getSpawnAABB(spawn.x, spawn.y, spawn.z))) {
            return;
        }

        if (!(entityType.create(serverLevel, EntitySpawnReason.SPAWNER) instanceof Mob mob)) {
            return;
        }

        mob.snapTo(spawn, random.nextFloat() * 360.0F, 0.0F);
        if (!EventHooks.checkSpawnPosition(mob, serverLevel, EntitySpawnReason.NATURAL)) {
            return;
        }

        EventHooks.finalizeMobSpawn(mob, serverLevel, serverLevel.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.NATURAL, null);
        serverLevel.addFreshEntityWithPassengers(mob);
    }

    private static boolean shouldAttemptSpawn(ServerLevel level, BlockPos spawnPos, RandomSource random) {
        if (random.nextInt(BASE_SPAWN_CHANCE) == 0) {
            return true;
        }

        int startArea = START_WIDTH * START_WIDTH;
        int center = startArea / 2;
        for (int attempt = 0; attempt < OUTER_STARTS; attempt++) {
            // Exclude the center without giving its neighbors a larger share of initial rolls.
            int index = random.nextInt(startArea - 1);
            if (index >= center) index++;
            BlockPos start = spawnPos.offset(index % START_WIDTH - START_RANGE, 0, index / START_WIDTH - START_RANGE);
            if (isPackOrigin(level, start) && canReachSpawn(start, spawnPos, random)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPackOrigin(ServerLevel level, BlockPos start) {
        if (!level.getWorldBorder().isWithinBounds(start)) {
            return false;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(
                SectionPos.blockToSectionCoord(start.getX()), SectionPos.blockToSectionCoord(start.getZ()));
        // Vanilla can choose a start as high as one block above the column's tallest non-air block.
        return chunk != null && chunk.getHeight(Heightmap.Types.WORLD_SURFACE, start.getX(), start.getZ()) + 1 >= start.getY()
                && !chunk.getBlockState(start).isRedstoneConductor(chunk, start);
    }

    private static boolean canReachSpawn(BlockPos start, BlockPos spawnPos, RandomSource random) {
        int x = start.getX();
        int z = start.getZ();
        for (int step = 0; step < STEPS_PER_START; step++) {
            x += random.nextInt(6) - random.nextInt(6);
            z += random.nextInt(6) - random.nextInt(6);
            if (x == spawnPos.getX() && z == spawnPos.getZ()) {
                return true;
            }
        }
        return false;
    }

    private static Optional<MobSpawnSettings.SpawnerData> getRandomSpawnData(
            ServerLevel level, BlockPos pos, RandomSource random) {
        WeightedList<MobSpawnSettings.SpawnerData> spawns = level.getChunkSource()
                .getGenerator()
                .getMobsAt(level.getBiome(pos), level.structureManager(), MobCategory.MONSTER, pos);
        return EventHooks.getPotentialSpawns(level, MobCategory.MONSTER, pos, spawns).getRandom(random);
    }
}
