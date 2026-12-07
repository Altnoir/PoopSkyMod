package com.altnoir.poopsky.game.client.arcade;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.ArcadeBlockEntity;
import com.altnoir.poopsky.content.item.p.GameDiskItem;
import com.altnoir.poopsky.game.client.ArcadeControlSession;
import com.altnoir.poopsky.game.client.ClientGame;
import com.altnoir.poopsky.game.client.ClientGameTypes;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public final class ArcadeWorldScreenRenderer {
    private static final int TEXTURE_WIDTH = 448;
    private static final int TEXTURE_HEIGHT = 320;

    private static final Map<BlockPos, ScreenState> SCREENS = new HashMap<>();

    private ArcadeWorldScreenRenderer() {
    }

    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        renderFrame();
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
        state.ensureResources();
        return state.renderType;
    }

    public static void applyRemoteSnapshot(ArcadeBlockEntity arcade, CompoundTag snapshot) {
        ScreenState state = getOrCreate(arcade);
        if (state != null) {
            state.hasSnapshot = !snapshot.isEmpty();
            state.cartridgeClientGame.applySnapshot(snapshot);
        }
    }

    private static void onClientStop() {
        SCREENS.values().forEach(ScreenState::close);
        SCREENS.clear();
    }

    private static void renderFrame() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        Iterator<ScreenState> screens = SCREENS.values().iterator();
        while (screens.hasNext()) {
            ScreenState state = screens.next();
            if (state.arcade.getLevel() != level || state.arcade.isRemoved() || !state.hasCartridge()) {
                screens.remove();
                state.close();
            } else if (state.target != null && state.hasSnapshot) {
                renderState(state);
            }
        }
    }

    private static ScreenState getOrCreate(ArcadeBlockEntity arcade) {
        BlockPos pos = arcade.getBlockPos();
        ScreenState state = SCREENS.get(pos);
        if (state != null && state.arcade == arcade && state.hasCartridge()) {
            return state;
        }

        if (state != null) {
            SCREENS.remove(pos);
            state.close();
        }
        if (arcade.getCartridge().isEmpty() || !(arcade.getCartridge().getItem() instanceof GameDiskItem disc)) {
            return null;
        }
        state = new ScreenState(arcade, disc);
        SCREENS.put(pos, state);
        return state;
    }

    private static void renderState(ScreenState state) {
        RenderSystem.backupProjectionMatrix();
        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix();
        modelViewStack.identity();
        modelViewStack.translation(0.0F, 0.0F, -2000.0F);
        RenderSystem.applyModelViewMatrix();

        state.target.setClearColor(0.0F, 0.0F, 0.0F, 1.0F);
        state.target.clear(false);
        state.target.bindWrite(true);
        RenderSystem.disableDepthTest();
        RenderSystem.setProjectionMatrix(
                new Matrix4f().setOrtho(0.0F, ClientGame.WIDTH, ClientGame.HEIGHT, 0.0F, 1000.0F, 3000.0F),
                VertexSorting.ORTHOGRAPHIC_Z
        );

        GuiGraphics graphics = new GuiGraphics(Minecraft.getInstance(), state.bufferSource);
        state.cartridgeClientGame.render(graphics, 0, 0);
        graphics.flush();

        NativeImage pixels = state.texture.getPixels();
        if (pixels != null) {
            state.target.bindRead();
            pixels.downloadTexture(0, true);
            state.target.unbindRead();
            state.texture.upload();
        }

        modelViewStack.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }

    private static final class ScreenState {
        private final ArcadeBlockEntity arcade;
        private final ResourceLocation textureLocation;
        private final GameDiskItem cartridge;
        private final ClientGame cartridgeClientGame;
        private boolean hasSnapshot;
        private RenderType renderType;
        private RenderTarget target;
        private DynamicTexture texture;
        private ByteBufferBuilder bufferBuilder;
        private MultiBufferSource.BufferSource bufferSource;

        private ScreenState(ArcadeBlockEntity arcade, GameDiskItem cartridge) {
            this.arcade = arcade;
            this.cartridge = cartridge;
            BlockPos pos = arcade.getBlockPos();
            this.textureLocation = PoopSky.loc(texturePath(pos));
            this.cartridgeClientGame = ClientGameTypes.newGameFor(cartridge);
            this.cartridgeClientGame.setArcadeMachine(pos);
        }

        private boolean hasCartridge() {
            return arcade.hasCartridge() && arcade.getCartridge().is(cartridge);
        }

        private void ensureResources() {
            if (target == null) {
                target = new RenderTarget(false) {
                };
                target.resize(TEXTURE_WIDTH, TEXTURE_HEIGHT, false);
            }
            if (texture == null) {
                texture = new DynamicTexture(TEXTURE_WIDTH, TEXTURE_HEIGHT, false);
                Minecraft.getInstance().getTextureManager().register(textureLocation, texture);
                renderType = PoRenderTypes.arcadeScreen(textureLocation);
            }
            if (bufferBuilder == null) {
                bufferBuilder = new ByteBufferBuilder(786432);
                bufferSource = MultiBufferSource.immediate(bufferBuilder);
            }
        }

        private void close() {
            cartridgeClientGame.onRemoved();
            if (bufferBuilder != null) {
                bufferBuilder.close();
                bufferBuilder = null;
                bufferSource = null;
            }
            if (texture != null) {
                Minecraft.getInstance().getTextureManager().release(textureLocation);
                texture = null;
                renderType = null;
            }
            if (target != null) {
                target.destroyBuffers();
                target = null;
            }
        }

        private static String texturePath(BlockPos pos) {
            return "dynamic/arcade_" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
        }
    }
}
