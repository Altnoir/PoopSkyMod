package com.altnoir.poopsky.game.render;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.game.client.ClientGame;
import com.altnoir.poopsky.game.client.graphics.BlocktrisPiece;
import com.altnoir.poopsky.game.client.graphics.Grid;
import com.altnoir.poopsky.game.client.graphics.MultiImage;
import com.altnoir.poopsky.game.model.BlocktrisGameState;
import com.altnoir.poopsky.init.PoKeyBoardInput;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public class ClientBlocktrisGame extends ClientGame {
    private static final Identifier BOARD = PoopSky.loc("textures/games/background/blocktris_background.png");
    private static final int TILE_SIZE = 8;
    private static final int GRID_WIDTH = BlocktrisGameState.GRID_WIDTH;
    private static final int GRID_HEIGHT = BlocktrisGameState.VISIBLE_HEIGHT;
    private static final int BOARD_X = 72;
    private static final int NEXT_CELL_X = 23;

    public Grid grid = createGrid();
    private final BlocktrisGameState state = new BlocktrisGameState();
    private BlocktrisPiece piece = new BlocktrisPiece(0, 4, 1, 0, grid);
    private final List<BlocktrisPiece> nexts = new ArrayList<>();

    @Override
    public Identifier getBackground() {
        return BOARD;
    }

    @Override
    public boolean showScore() {
        return false;
    }

    private static Grid createGrid() {
        return new Grid(
                GRID_WIDTH,
                GRID_HEIGHT,
                TILE_SIZE,
                new MultiImage(PoopSky.loc("textures/games/sprite/cubes.png"), 8, 64, 8)
        );
    }

    @Override
    public void applySnapshot(CompoundTag tag) {
        super.applySnapshot(tag);
        state.applySnapshot(tag);

        grid = createGrid();
        for (int y = 0; y < GRID_HEIGHT; y++) {
            for (int x = 0; x < GRID_WIDTH; x++) {
                grid.set(x, y, state.getVisibleGrid(x, y));
            }
        }

        int type = state.getCurrentType();
        piece = new BlocktrisPiece(type, state.getCurrentX(), state.getCurrentY(), type, grid);
        piece.setRotation(state.getCurrentRotation());

        nexts.clear();
        int[] nextTypes = state.nextTypes();
        for (int i = 0; i < nextTypes.length; i++) {
            BlocktrisPiece next = new BlocktrisPiece(nextTypes[i], NEXT_CELL_X, 4 + i * 3, nextTypes[i], grid);
            next.setRotation(1);
            nexts.add(next);
        }
    }

    @Override
    protected void renderGame(GuiGraphicsExtractor graphics, int posX, int posY) {
        grid.render(graphics, posX + BOARD_X, posY);
        piece.render(graphics, posX + BOARD_X, posY);

        for (BlocktrisPiece next : nexts) {
            next.renderCentered(graphics, posX, posY);
        }

        label(graphics, Component.translatable("gui.gamingconsole.score"), posX + 35, posY + 8, 51, 0x61412B);
        label(graphics, Component.literal(String.valueOf(getScore())), posX + 35, posY + 20, 46, 0xFFDC78);
        label(graphics, Component.translatable("gui.gamingconsole.next"), posX + 188, posY + 10, 36, 0x61412B);

        Component keyName1 = PoKeyBoardInput.ARCADE_BUTTON1.getTranslatedKeyMessage();
        Component keyName2 = PoKeyBoardInput.ARCADE_BUTTON2.getTranslatedKeyMessage();

        label(graphics, Component.translatable("gui.gamingconsole.blocktris.botton_1", keyName1),
                posX + 188, posY + 104, 54, 0x61412B);
        label(graphics, Component.translatable("gui.gamingconsole.blocktris.botton_2", keyName2),
                posX + 188, posY + 120, 54, 0x61412B);
    }
}
