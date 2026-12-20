package com.altnoir.poopsky.content.block;

import com.altnoir.poopsky.content.block.p.HardToiletBlock;
import com.altnoir.poopsky.init.PoFluids;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public enum ToiletFluid implements StringRepresentable {
    URINE("urine"),
    EMPTY("empty"),
    WATER("water"),
    LAVA("lava"),
    END_MATTER("end_matter");

    // Portal parts override the stored contents until the structure is dismantled.
    public static final EnumProperty<ToiletFluid> HARD = EnumProperty.create("fluid", ToiletFluid.class, URINE, EMPTY, WATER, LAVA);
    public static final EnumProperty<ToiletFluid> WOOD = EnumProperty.create("fluid", ToiletFluid.class, URINE, EMPTY, WATER);

    private final String name;

    ToiletFluid(String name) {
        this.name = name;
    }

    public static EnumProperty<ToiletFluid> property(BlockState state) {
        return state.getBlock() instanceof HardToiletBlock ? HARD : WOOD;
    }

    public static ToiletFluid of(BlockState state) {
        return ToiletPortal.isEndPortal(state) ? END_MATTER : state.getValue(property(state));
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Fluid fluid() {
        return switch (this) {
            case URINE -> PoFluids.URINE.get();
            case WATER -> Fluids.WATER;
            case LAVA -> Fluids.LAVA;
            case END_MATTER -> PoFluids.END_MATTER.get();
            case EMPTY -> Fluids.EMPTY;
        };
    }
}
