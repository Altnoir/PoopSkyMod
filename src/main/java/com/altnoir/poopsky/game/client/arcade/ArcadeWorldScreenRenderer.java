package com.altnoir.poopsky.game.client.arcade;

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
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.*;
import java.util.concurrent.TimeUnit;

public final class ArcadeWorldScreenRenderer {
    private static final int TEXTURE_WIDTH = 448;
    private static final int TEXTURE_HEIGHT = 320;
    private static final long TEXTURE_IDLE_NANOS = TimeUnit.SECONDS.toNanos(5);

    private static final Map<BlockPos, ScreenState> SCREENS = new HashMap<>();
    private static final Set<ScreenState> VISIBLE_SCREENS = new LinkedHashSet<>();
    private static long frameNanos;
    private static int displayRevision;
    private static InputConstants.Key button1;
    private static InputConstants.Key button2;
    private static ByteBufferBuilder bufferBuilder;
    private static GuiRenderer renderer;
    private static GuiRenderState renderState;
    private static RenderTarget drawTarget;

    public static RenderTarget currentDrawTarget() {
        return drawTarget;
    }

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

    public static void onRegisterReloadListeners(AddClientReloadListenersEvent event) {
        event.addListener(PoopSky.loc("arcade_screens"), (ResourceManagerReloadListener) manager -> displayRevision++);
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
            renderer.close();
            renderer = null;
            renderState = null;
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
        if (renderer == null) {
            bufferBuilder = new ByteBufferBuilder(786432);
            var buffers = MultiBufferSource.immediate(bufferBuilder);
            var nodes = new SubmitNodeStorage();
            var features = new FeatureRenderDispatcher(nodes, minecraft.getModelManager(), buffers, minecraft.getAtlasManager(),
                    new OutlineBufferSource(), buffers, minecraft.font, minecraft.gameRenderer.getGameRenderState());
            renderState = new GuiRenderState();
            renderer = new GuiRenderer(renderState, buffers, nodes, features, List.of());
        }

        state.ensureTexture(minecraft);
        var window = minecraft.gameRenderer.getGameRenderState().windowRenderState;
        var oldWidth = window.width;
        var oldHeight = window.height;
        var oldScale = window.guiScale;
        var modelView = RenderSystem.getModelViewStack();
        drawTarget = state.target;
        window.width = TEXTURE_WIDTH;
        window.height = TEXTURE_HEIGHT;
        window.guiScale = 2;
        RenderSystem.backupProjectionMatrix();
        modelView.pushMatrix().identity();
        try {
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(
                    drawTarget.getColorTexture(), 0xFF000000, drawTarget.getDepthTexture(), 1);
            renderState.reset();
            GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(minecraft, renderState, 0, 0);
            state.cartridgeClientGame.extractRenderState(graphics, 0, 0);
            renderer.render(RenderSystem.getShaderFog());
            renderer.endFrame();
        } finally {
            modelView.popMatrix();
            RenderSystem.restoreProjectionMatrix();
            drawTarget = null;
            window.width = oldWidth;
            window.height = oldHeight;
            window.guiScale = oldScale;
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
                target = new TextureTarget("PoopSky arcade", TEXTURE_WIDTH, TEXTURE_HEIGHT, true);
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
        public GpuTexture getTexture() {
            return target.getColorTexture();
        }

        @Override
        public GpuTextureView getTextureView() {
            return target.getColorTextureView();
        }

        @Override
        public GpuSampler getSampler() {
            return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        }
    }
}
