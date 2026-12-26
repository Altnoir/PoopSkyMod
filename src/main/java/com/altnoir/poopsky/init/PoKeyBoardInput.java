package com.altnoir.poopsky.init;

import com.altnoir.poopsky.PoopSky;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public class PoKeyBoardInput {
    private static final KeyMapping.Category POOPSKY_CATEGORY = new KeyMapping.Category(PoopSky.loc("poopsky"));
    public static final KeyMapping USE_PLUG_KEY = new KeyMapping("key.poopsky.use_plug",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            POOPSKY_CATEGORY);
    public static final KeyMapping DISMOUNT_PLUG_KEY = new KeyMapping("key.poopsky.dismount_plug",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            POOPSKY_CATEGORY);

    public static final KeyMapping ARCADE_UP = new ArcadeKeyMapping("key.poopsky.arcade.up",
            ArcadeKeyConflictContext.INSTANCE,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_W,
            POOPSKY_CATEGORY);
    public static final KeyMapping ARCADE_DOWN = new ArcadeKeyMapping("key.poopsky.arcade.down",
            ArcadeKeyConflictContext.INSTANCE,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_S,
            POOPSKY_CATEGORY);
    public static final KeyMapping ARCADE_LEFT = new ArcadeKeyMapping("key.poopsky.arcade.left",
            ArcadeKeyConflictContext.INSTANCE,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_A,
            POOPSKY_CATEGORY);
    public static final KeyMapping ARCADE_RIGHT = new ArcadeKeyMapping("key.poopsky.arcade.right",
            ArcadeKeyConflictContext.INSTANCE,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_D,
            POOPSKY_CATEGORY);
    public static final KeyMapping ARCADE_BUTTON1 = new ArcadeKeyMapping("key.poopsky.arcade.button1",
            ArcadeKeyConflictContext.INSTANCE,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            POOPSKY_CATEGORY);
    public static final KeyMapping ARCADE_BUTTON2 = new ArcadeKeyMapping("key.poopsky.arcade.button2",
            ArcadeKeyConflictContext.INSTANCE,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            POOPSKY_CATEGORY);

    public static Component getLocalizedKeyMessage(KeyMapping keyMapping) {
        return Component.translatableWithFallback(keyMapping.saveString(), keyMapping.getTranslatedKeyMessage().getString());
    }

    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(POOPSKY_CATEGORY);
        event.register(USE_PLUG_KEY);
        event.register(DISMOUNT_PLUG_KEY);

        event.register(ARCADE_UP);
        event.register(ARCADE_DOWN);
        event.register(ARCADE_LEFT);
        event.register(ARCADE_RIGHT);
        event.register(ARCADE_BUTTON1);
        event.register(ARCADE_BUTTON2);
    }

    public enum ArcadeKeyConflictContext implements IKeyConflictContext {
        INSTANCE;

        @Override
        public boolean isActive() {
            return KeyConflictContext.IN_GAME.isActive();
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return this == other;
        }
    }

    public static class ArcadeKeyMapping extends KeyMapping {
        public ArcadeKeyMapping(String description, IKeyConflictContext conflictContext, InputConstants.Type type, int keyCode, Category category) {
            super(description, conflictContext, type, keyCode, category);
        }

        @Override
        public boolean same(KeyMapping other) {
            return other.getKeyConflictContext() instanceof ArcadeKeyConflictContext && super.same(other);
        }
    }
}
