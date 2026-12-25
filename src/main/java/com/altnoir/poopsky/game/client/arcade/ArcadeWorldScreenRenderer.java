package com.altnoir.poopsky.game.client.arcade;

import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.ArcadeBlockEntity;
import com.altnoir.poopsky.content.item.p.GameDiskItem;
import com.altnoir.poopsky.game.GameStage;
import com.altnoir.poopsky.game.client.ArcadeControlSession;
import com.altnoir.poopsky.game.client.ClientGame;
import com.altnoir.poopsky.game.client.ClientGameTypes;
import com.altnoir.poopsky.init.PoKeyBoardInput;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;

import java.util.*;
import java.util.concurrent.TimeUnit;

public final class ArcadeWorldScreenRenderer {
    private static final int TEXTURE_WIDTH = 448;
    private static final int TEXTURE_HEIGHT = 320;
    private static final long TEXTURE_IDLE_NANOS = TimeUnit.SECONDS.toNanos(5);
    private static final Matrix4f PROJECTION = new Matrix4f()
            .setOrtho(0.0F, ClientGame.WIDTH, ClientGame.HEIGHT, 0.0F, 1000.0F, 3000.0F);

    private static final Map<BlockPos, ScreenState> SCREENS = new HashMap<>();
    private static final Set<ScreenState> VISIBLE_SCREENS = new LinkedHashSet<>();
    private static long frameNanos;
    private static int displayRevision;
    private static InputConstants.Key button1;
    private static InputConstants.Key button2;
    private static ByteBufferBuilder bufferBuilder;
    private static MultiBufferSource.BufferSource bufferSource;

    private ArcadeWorldScreenRenderer() {
    }

    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        frameNanos = System.nanoTime();
        if (VISIBLE_SCREENS.isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        updateKeyBindings();
        try {
            // The world renderer records the screens submitted in the previous frame.
            for (ScreenState state : VISIBLE_SCREENS) {
                if (state.isCurrent(minecraft.level)) {
                    state.updateScreen(minecraft);
                }
            }
        } finally {
            VISIBLE_SCREENS.clear();
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        if (SCREENS.isEmpty()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        long now = System.nanoTime();
        Iterator<ScreenState> screens = SCREENS.values().iterator();
        while (screens.hasNext()) {
            ScreenState state = screens.next();
            if (!state.isCurrent(level)) {
                screens.remove();
                VISIBLE_SCREENS.remove(state);
                state.close();
            } else if (now - state.lastVisibleNanos >= TEXTURE_IDLE_NANOS) {
                state.releaseTexture();
            }
        }
    }

    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> displayRevision++);
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ArcadeControlSession.clear();
        onClientStop();
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) {
            onClientStop();
        }
    }

    public static RenderType getScreenRenderType(ArcadeBlockEntity arcade) {
        ScreenState state = getOrCreate(arcade);
        if (state == null) {
            return null;
        }
        state.lastVisibleNanos = frameNanos;
        VISIBLE_SCREENS.add(state);
        return state.renderType;
    }

    public static void applyRemoteSnapshot(ArcadeBlockEntity arcade) {
        ScreenState state = SCREENS.get(arcade.getBlockPos());
        if (state != null && state.arcade == arcade && state.cartridgeSession == arcade.getCartridgeSession()
                && VISIBLE_SCREENS.contains(state)) {
            state.applyLatestSnapshot();
        }
    }

    private static void onClientStop() {
        SCREENS.values().forEach(ScreenState::close);
        SCREENS.clear();
        VISIBLE_SCREENS.clear();
        if (bufferBuilder != null) {
            bufferBuilder.close();
            bufferBuilder = null;
            bufferSource = null;
        }
    }

    private static void updateKeyBindings() {
        InputConstants.Key currentButton1 = PoKeyBoardInput.ARCADE_BUTTON1.getKey();
        InputConstants.Key currentButton2 = PoKeyBoardInput.ARCADE_BUTTON2.getKey();
        if (!currentButton1.equals(button1) || !currentButton2.equals(button2)) {
            button1 = currentButton1;
            button2 = currentButton2;
            displayRevision++;
        }
    }

    private static ScreenState getOrCreate(ArcadeBlockEntity arcade) {
        BlockPos pos = arcade.getBlockPos();
        ScreenState state = SCREENS.get(pos);
        if (state != null && state.arcade == arcade && state.isCurrent(Minecraft.getInstance().level)) {
            return state;
        }

        if (state != null) {
            SCREENS.remove(pos);
            VISIBLE_SCREENS.remove(state);
            state.close();
        }
        if (arcade.getClientSnapshot() == null || !(arcade.getCartridge().getItem() instanceof GameDiskItem disc)) {
            return null;
        }
        state = new ScreenState(arcade, disc);
        SCREENS.put(pos, state);
        return state;
    }

    private static void renderState(Minecraft minecraft, ScreenState state) {
        if (bufferSource == null) {
            bufferBuilder = new ByteBufferBuilder(786432);
            bufferSource = MultiBufferSource.immediate(bufferBuilder);
        }

        RenderSystem.backupProjectionMatrix();
        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix();
        try {
            modelViewStack.translation(0.0F, 0.0F, -2000.0F);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(PROJECTION, VertexSorting.ORTHOGRAPHIC_Z);

            state.ensureTexture(minecraft);
            state.target.clear(false);
            state.target.bindWrite(true);
            RenderSystem.disableDepthTest();

            GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(minecraft, bufferSource);
            state.cartridgeClientGame.render(graphics, 0, 0);
            graphics.flush();

            // The world quad uses a cutout shader. Only the composited RGB should affect it.
            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT, false);
        } finally {
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.enableDepthTest();
            modelViewStack.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
            minecraft.getMainRenderTarget().bindWrite(true);
        }
    }

    private static final class ScreenState {
        private final ArcadeBlockEntity arcade;
        private final Identifier textureLocation;
        private final long cartridgeSession;
        private final ClientGame cartridgeClientGame;
        private long lastVisibleNanos;
        private int renderedDisplayRevision = -1;
        private int renderedBestScore;
        private boolean dirty = true;
        private CompoundTag appliedSnapshot;
        private RenderType renderType;
        private RenderTarget target;

        private ScreenState(ArcadeBlockEntity arcade, GameDiskItem cartridge) {
            this.arcade = arcade;
            this.cartridgeSession = arcade.getCartridgeSession();
            BlockPos pos = arcade.getBlockPos();
            this.textureLocation = PoopSky.loc(texturePath(pos));
            this.cartridgeClientGame = ClientGameTypes.newGameFor(cartridge);
            this.cartridgeClientGame.setArcadeMachine(pos);
        }

        private boolean isCurrent(ClientLevel level) {
            return arcade.getLevel() == level && !arcade.isRemoved() && arcade.getCartridgeSession() == cartridgeSession;
        }

        private void applyLatestSnapshot() {
            CompoundTag snapshot = arcade.getClientSnapshot();
            if (snapshot != null && snapshot != appliedSnapshot) {
                cartridgeClientGame.applySnapshot(snapshot);
                appliedSnapshot = snapshot;
                dirty = true;
            }
        }

        private void updateScreen(Minecraft minecraft) {
            applyLatestSnapshot();
            GameStage stage = cartridgeClientGame.getStage();
            int bestScore = minecraft.player != null && (stage == GameStage.DIED || stage == GameStage.WON)
                    ? arcade.getBestScore(minecraft.player.getUUID(), cartridgeClientGame.getGameName()) : 0;
            if (appliedSnapshot != null && (target == null || dirty || cartridgeClientGame.requiresPerFrameRender()
                    || renderedDisplayRevision != displayRevision || renderedBestScore != bestScore)) {
                renderState(minecraft, this);
                dirty = false;
                renderedDisplayRevision = displayRevision;
                renderedBestScore = bestScore;
            }
        }

        private void ensureTexture(Minecraft minecraft) {
            if (target == null) {
                target = new TextureTarget(TEXTURE_WIDTH, TEXTURE_HEIGHT, false, false);
                target.setClearColor(0.0F, 0.0F, 0.0F, 1.0F);
                minecraft.getTextureManager().register(textureLocation, new ScreenTexture(target));
                renderType = PoRenderTypes.arcadeScreen(textureLocation);
            }
        }

        private void releaseTexture() {
            if (target != null) {
                Minecraft.getInstance().getTextureManager().release(textureLocation);
                target.destroyBuffers();
                target = null;
                renderType = null;
            }
        }

        private void close() {
            cartridgeClientGame.onRemoved();
            releaseTexture();
        }

        private static String texturePath(BlockPos pos) {
            return "dynamic/arcade_" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
        }
    }

    private static final class ScreenTexture extends AbstractTexture {
        private final RenderTarget target;

        private ScreenTexture(RenderTarget target) {
            this.target = target;
        }

        @Override
        public int getId() {
            return target.getColorTextureId();
        }

        @Override
        public void load(ResourceManager manager) {
        }

        @Override
        public void releaseId() {
            // The render target owns the attachment and deletes it with the framebuffer.
        }
    }
}
