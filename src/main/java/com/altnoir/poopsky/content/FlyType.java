package com.altnoir.poopsky.content;

import com.altnoir.poopsky.init.FlyTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

public class FlyType {
    public static final List<String> FLY_TYPES = Arrays.stream(FlyTypes.values())
            .map(FlyTypes::id).toList();

    public static Map<String, Type> getAll() {
        return FlyTypeManager.INSTANCE.types();
    }

    public static int size() {
        return FlyTypeManager.INSTANCE.size();
    }

    public static int getIndex(String id) {
        return FlyTypeManager.INSTANCE.getIndex(id);
    }

    public static Type byId(String id) {
        Type type = FlyTypeManager.INSTANCE.types().get(id);
        return type != null ? type : FlyTypes.NORMAL.get();
    }

    public record Type(String id) {
        public Component getDisplayName() {
            FlyTypeDefinition definition = FlyTypeManager.INSTANCE.getDefinition(id);
            if (definition != null && definition.displayName() != null) {
                return Component.literal(definition.displayName());
            }
            return Component.translatable("fly_type.poopsky." + id);
        }

        public ResourceLocation texture() {
            FlyTypeDefinition definition = FlyTypeManager.INSTANCE.getDefinition(id);
            return definition != null ? definition.texture() : FlyTypeDefinition.defaultOf(id).texture();
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof Type(String id1) && this.id.equals(id1);
        }

        @Override
        public String toString() {
            return "FlyType[" + id + "]";
        }
    }
}
