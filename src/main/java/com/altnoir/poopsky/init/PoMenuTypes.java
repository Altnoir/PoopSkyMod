package com.altnoir.poopsky.init;

import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.builders.MenuBuilder;
import com.altnoir.abysslib.reginth.util.entry.MenuEntry;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.inventory.*;

public final class PoMenuTypes {
    private static final Reginth REGISTRATE = PoopSky.registrate();

    public static final MenuEntry<CloneInventoryMenu> CLONE_INVENTORY = REGISTRATE.menu("clone_inventory",
            (MenuBuilder.MenuFactory<CloneInventoryMenu>) CloneInventoryMenu::new, () -> CloneInventoryScreen::new).register();

    public static final MenuEntry<FlyBarrelMenu> FLY_BARREL = REGISTRATE.menu("fly_barrel",
            (MenuBuilder.MenuFactory<FlyBarrelMenu>) FlyBarrelMenu::new, () -> FlyBarrelScreen::new).register();

    public static final MenuEntry<BreedingChestMenu> BREEDING_CHEST = REGISTRATE.menu("breeding_chest",
            (MenuBuilder.MenuFactory<BreedingChestMenu>) BreedingChestMenu::new, () -> BreedingChestScreen::new).register();

    public static final MenuEntry<PortableToiletMenu> PORTABLE_TOILET = REGISTRATE.menu("portable_toilet",
            PortableToiletMenu::new, () -> PortableToiletScreen::new).register();

    public static final MenuEntry<FlushToiletMenu> FLUSH_TOILET = REGISTRATE.menu("flush_toilet",
            (MenuBuilder.MenuFactory<FlushToiletMenu>) FlushToiletMenu::new, () -> FlushToiletScreen::new).register();

    public static final MenuEntry<PenroseReceiverMenu> PENROSE_RECEIVER = REGISTRATE.menu("penrose_receiver",
            (MenuBuilder.MenuFactory<PenroseReceiverMenu>) PenroseReceiverMenu::new, () -> PenroseReceiverScreen::new).register();

    private PoMenuTypes() {
    }

    public static void register() {
    }
}
