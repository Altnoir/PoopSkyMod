package com.altnoir.poopsky.game.model;

import com.altnoir.poopsky.game.Button;
import net.minecraft.nbt.CompoundTag;

import java.util.Arrays;
import java.util.Random;

public final class StarMergeGameState {
    public static final int SIZE = 4;
    public static final int CELLS = SIZE * SIZE;
    public static final int GOAL = 11;
    public static final int POINTS_PER_TOKEN = 64;

    // 格子存指数，0 表示空格，1 表示 2，11 表示 2048。
    private byte[] tiles = new byte[CELLS];
    private byte[] destinations = new byte[CELLS];
    private int turn;
    private byte next;

    private static byte roll(Random random) {
        return (byte) (random.nextInt(10) == 0 ? 2 : 1);
    }

    // 从靠近移动方向的一端依次读写，每条线都只保留一个可合并的位置。
    private static int index(Button direction, int line, int distance) {
        return switch (direction) {
            case LEFT -> line * SIZE + distance;
            case RIGHT -> line * SIZE + SIZE - 1 - distance;
            case UP -> distance * SIZE + line;
            case DOWN -> (SIZE - 1 - distance) * SIZE + line;
            default -> throw new IllegalArgumentException("Expected a direction");
        };
    }

    public void reset(Random random) {
        tiles = new byte[CELLS];
        destinations = new byte[CELLS];
        turn = 0;
        int first = random.nextInt(CELLS);
        int second = random.nextInt(CELLS - 1);
        tiles[first] = 1;
        tiles[second >= first ? second + 1 : second] = roll(random);
        next = roll(random);
    }

    /** 返回本步得分，-1 表示局面未变化，不能消耗预告方块。 */
    public int move(Button direction, Random random) {
        if (direction == Button.BUTTON1 || direction == Button.BUTTON2) return -1;

        byte[] moved = new byte[CELLS];
        byte[] targets = new byte[CELLS];
        int points = 0;
        for (int line = 0; line < SIZE; line++) {
            int write = 0;
            int pending = -1;
            for (int offset = 0; offset < SIZE; offset++) {
                int from = index(direction, line, offset);
                byte rank = tiles[from];
                if (rank == 0) continue;

                if (pending >= 0 && moved[pending] == rank) {
                    moved[pending]++;
                    points += 1 << (rank - 1);
                    targets[from] = (byte) pending;
                    pending = -1;
                } else {
                    pending = index(direction, line, write++);
                    moved[pending] = rank;
                    targets[from] = (byte) pending;
                }
            }
        }
        if (Arrays.equals(tiles, moved)) return -1;

        tiles = moved;
        destinations = targets;
        turn++;
        if (!hasGoal()) {
            // 有效移动必定在反方向边缘留下空位，预告方块从该边进入。
            int choices = 0;
            int entry = -1;
            for (int line = 0; line < SIZE; line++) {
                int edge = index(direction, line, SIZE - 1);
                if (tiles[edge] != 0) continue;
                choices++;
                if (random.nextInt(choices) == 0) entry = edge;
            }
            tiles[entry] = next;
            next = roll(random);
        }
        return points;
    }

    public boolean hasGoal() {
        return highestRank() >= GOAL;
    }

    public int highestRank() {
        int highest = 0;
        for (byte tile : tiles) {
            highest = Math.max(highest, tile);
        }
        return highest;
    }

    public boolean canMove() {
        for (int i = 0; i < CELLS; i++) {
            if (tiles[i] == 0 || (i % SIZE != 0 && tiles[i] == tiles[i - 1])
                    || (i >= SIZE && tiles[i] == tiles[i - SIZE])) return true;
        }
        return false;
    }

    public int tile(int index) {
        return tiles[index];
    }

    public int destination(int index) {
        return destinations[index];
    }

    public int turn() {
        return turn;
    }

    public int next() {
        return next;
    }

    public void writeSnapshot(CompoundTag tag) {
        tag.putByteArray("tiles", tiles);
        tag.putByteArray("destinations", destinations);
        tag.putInt("turn", turn);
        tag.putByte("next", next);
    }

    public void readSnapshot(CompoundTag tag) {
        tiles = tag.getByteArray("tiles").orElseGet(() -> new byte[0]);
        destinations = tag.getByteArray("destinations").orElseGet(() -> new byte[0]);
        turn = tag.getIntOr("turn", 0);
        next = tag.getByteOr("next", (byte) 0);
    }
}
