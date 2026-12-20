package com.altnoir.poopsky.game.model;

import com.altnoir.poopsky.game.Button;
import net.minecraft.nbt.CompoundTag;

import java.util.Arrays;
import java.util.Random;

public final class PopSweepGameState {
    public static final int SIZE = 9;
    public static final int CELLS = SIZE * SIZE;
    public static final int POP_COUNT = 10;
    public static final int SAFE_CELLS = CELLS - POP_COUNT;

    // 0 至 8 是已揭开的数字，其余值对应图集中的特殊格子。
    public static final byte COVERED = 9;
    public static final byte FLAG = 10;
    public static final byte POP = 11;
    public static final byte HIT = 12;
    public static final byte WRONG_FLAG = 13;
    private static final int[][] NEIGHBORS = buildNeighbors();

    private final boolean[] mine = new boolean[CELLS];
    private final byte[] visible = new byte[CELLS];
    private int cursor;
    private int flags;
    private int opened;

    private static int[][] buildNeighbors() {
        int[][] neighbors = new int[CELLS][];
        for (int i = 0; i < CELLS; i++) {
            int[] cells = new int[8];
            int count = 0;
            int x = i % SIZE;
            int y = i / SIZE;
            for (int row = Math.max(0, y - 1); row <= Math.min(SIZE - 1, y + 1); row++) {
                for (int col = Math.max(0, x - 1); col <= Math.min(SIZE - 1, x + 1); col++) {
                    int cell = row * SIZE + col;
                    if (cell != i) cells[count++] = cell;
                }
            }
            neighbors[i] = Arrays.copyOf(cells, count);
        }
        return neighbors;
    }

    public void reset() {
        Arrays.fill(mine, false);
        Arrays.fill(visible, COVERED);
        cursor = CELLS / 2;
        flags = 0;
        opened = 0;
    }

    public boolean move(Button button) {
        int x = cursor % SIZE;
        int y = cursor / SIZE;
        int previous = cursor;
        switch (button) {
            case UP -> { if (y > 0) cursor -= SIZE; }
            case DOWN -> { if (y < SIZE - 1) cursor += SIZE; }
            case LEFT -> { if (x > 0) cursor--; }
            case RIGHT -> { if (x < SIZE - 1) cursor++; }
        }
        return previous != cursor;
    }

    public boolean toggleFlag() {
        if (visible[cursor] == FLAG) {
            visible[cursor] = COVERED;
            flags--;
        } else if (visible[cursor] == COVERED && flags < POP_COUNT) {
            visible[cursor] = FLAG;
            flags++;
        } else {
            return false;
        }
        return true;
    }

    public Result reveal(Random random) {
        if (visible[cursor] == FLAG) return Result.UNCHANGED;
        if (opened == 0) placeMines(random);

        int before = opened;
        if (visible[cursor] == COVERED) {
            if (mine[cursor]) return lose(cursor);
            openSafe(cursor);
        } else {
            // 数字周围的旗数吻合才可快速揭开，插错旗仍会触发 POP。
            int marked = 0;
            for (int neighbor : NEIGHBORS[cursor]) {
                if (visible[neighbor] == FLAG) marked++;
            }
            if (marked != visible[cursor]) return Result.UNCHANGED;
            for (int neighbor : NEIGHBORS[cursor]) {
                if (visible[neighbor] != COVERED) continue;
                if (mine[neighbor]) return lose(neighbor);
                openSafe(neighbor);
            }
        }

        if (opened == SAFE_CELLS) {
            for (int i = 0; i < CELLS; i++) {
                if (mine[i]) visible[i] = FLAG;
            }
            flags = POP_COUNT;
            return Result.WON;
        }
        return opened == before ? Result.UNCHANGED : Result.OPENED;
    }

    private void placeMines(Random random) {
        // 首次揭开时才布雷，排除光标与相邻八格，再从候选格中不放回抽取。
        int[] pool = new int[CELLS];
        int count = 0;
        for (int i = 0; i < CELLS; i++) {
            if (Math.abs(i % SIZE - cursor % SIZE) > 1 || Math.abs(i / SIZE - cursor / SIZE) > 1) {
                pool[count++] = i;
            }
        }
        for (int i = 0; i < POP_COUNT; i++) {
            int choice = random.nextInt(count);
            mine[pool[choice]] = true;
            pool[choice] = pool[--count];
        }
    }

    private void openSafe(int cell) {
        if (visible[cell] != COVERED) return;
        byte nearby = 0;
        for (int neighbor : NEIGHBORS[cell]) {
            if (mine[neighbor]) nearby++;
        }
        visible[cell] = nearby;
        if (nearby == 0) {
            for (int neighbor : NEIGHBORS[cell]) openSafe(neighbor);
        }
        opened++;
    }

    private Result lose(int hit) {
        for (int i = 0; i < CELLS; i++) {
            if (mine[i] && visible[i] != FLAG) visible[i] = POP;
            if (!mine[i] && visible[i] == FLAG) visible[i] = WRONG_FLAG;
        }
        visible[hit] = HIT;
        return Result.LOST;
    }

    public void writeSnapshot(CompoundTag tag) {
        // 游玩中只同步已公开的格子，旁观者也收不到雷位。
        tag.putByteArray("cells", visible.clone());
        tag.putInt("cursor", cursor);
        tag.putInt("flags", flags);
        tag.putInt("opened", opened);
    }

    public enum Result {
        UNCHANGED, OPENED, LOST, WON
    }
}
