package com.altnoir.poopsky.data.lang;

import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.providers.ProviderType;
import com.altnoir.abysslib.reginth.providers.ReginthLangProvider;
import com.altnoir.poopsky.PoItemGroups;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.FlyType;
import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.init.PoPotions;

import java.util.Map;

public final class LangGen {
    private static final Reginth REGISTRATE = PoopSky.registrate();
    private static ReginthLangProvider provider; // 静态字段

    private LangGen() {
    }

    public static void register() {
        REGISTRATE.addDataGenerator(ProviderType.LANG, LangGen::generateEnUs);
    }

    private static void generateEnUs(ReginthLangProvider provider) {
        provider.add("item.poopsky.meal.single", "%s Meal");
        provider.add("item.poopsky.meal.pair", "%1$s and %2$s Meal");
        LangGen.provider = provider;
        provider.add("gui.poopsky.worm.hint", "Right-click the output port, then sneak-right-click the input port");
        provider.add("gui.poopsky.worm.start", "Start %s · Sneak right-click to link, aim at air to cancel");
        provider.add("gui.poopsky.worm.invalid", "Check ports, duplicate links and range (%s blocks max.)");
        provider.add("gui.poopsky.worm.allow", "Allow list");
        provider.add("gui.poopsky.worm.deny", "Deny list");
        provider.add("gui.poopsky.worm.reverse", "Reverse");
        provider.add("gui.poopsky.worm.clear", "Clear filters");
        provider.add("tooltip.poopsky.clay_figure.bound", "Bound to: %s");
        provider.add("container.poopsky.clone", "%s's body");
        provider.add("message.poopsky.chamber.empty", "No bodies available.");
        provider.add("message.poopsky.chamber.unavailable", "Check the target body and the space outside its chamber.");
        provider.add("message.poopsky.chamber.insert", "Right-click with a Clay Figure to insert it.");
        provider.add("message.poopsky.chamber.cancel", "Clay Figure returned. Charge lost.");
        provider.add("message.poopsky.chamber.status", "%s · Charge %s/%s FE · %s%%");
        provider.add("message.poopsky.chamber.return", "Consciousness transferred. Clones remaining: %s");
        provider.add("poopsky.configuration.regenerationChamberEnergy", "Energy per clone (FE)");
        provider.add("poopsky.configuration.regenerationChamberAllowHardcore", "Allow clones in Hardcore");
        provider.add("poopsky.configuration.regenerationChamberCrossDimension", "Allow cross-dimensional recovery");
        addAdvancements();
        addToiletTypes();
        addFlyTypes();
        addPotions();
        addItemExtras();
        addKeybindings();
        addMessages();
        addSubtitles();
        addStats();
        addItemGroups();
        addMisc();
        addTags();
        addTooltips();
        addJei();
        addCreate();
        addTasks();
        addConfigs();
    }

    private static void addAdvancements() {
        addAdvancement("root", "POOPSKY", "It all began with a pile of poop");
        addAdvancement("poop_block", "Want to Get Rich? Poop First!", "Craft a Poop Block with four pieces of Poop");
        addAdvancement("poop_block_slide", "Master of Poop Sliding", "Slide on a poop block");
        addAdvancement("poop_crafting_table", "Breaks in One Use", "Craft a disposable Poop Crafting Table with two pieces of Poop");
        addAdvancement("saltpeter_cluster", "Potassium Nitrate", "Place a Poop Block below a Toilet, and Saltpeter Clusters will randomly grow around it\nSaltpeter Clusters can be matured with Poop");
        addAdvancement("powder_snow", "Chemical Ice Making", "When Saltpeter Clusters are waterlogged, they freeze. When attached to ice and waterlogged, they turn into Powder Snow");
        addAdvancement("poop_sapling", "Fecalith", "Grow a Poop Block to obtain a Poop Sapling");
        addAdvancement("sapling", "Going Green", "Obtain a Sapling Poop Ball from composting, then use it");
        addAdvancement("maggots", "Maggotchain", "Obtain Maggots from a Compooper filled with poop\nMaggots can be planted as crops and crafted into blocks");
        addAdvancement("summon_villager", "Playing God", "Place a Carved Pumpkin on a Poop Block");
        addAdvancement("toilet_plug", "\"Magical Girl\"", "Craft a Toilet Plug at an Ominous Altar");
        addAdvancement("placer", "Midas Touch", "Craft a Placer using a Toilet Plug");
        addAdvancement("omen_armor", "Avatar of Omen", "Upgrade Golden Equipment into Omen Armor");
        addAdvancement("chili", "Gunpowder Fruit", "Sieve a Cactus on a Sieve to obtain a King of Dragon Fruit");
        addAdvancement("dried_poop_block", "Hard Lump", "Smelt a Poop Block in a furnace\nUsing bone meal on a Dried Poop Block near water may grow Sugar Cane");
        addAdvancement("chili_poop", "Chili Poop", "While affected by Intestinal Spasm, you can poop out Chili Poop\nThe crafted Chili Poop Block can be grown with bone meal");
        addAdvancement("chili_poop_block", "My Poop Is Even Hotter!", "Craft a Chili Poop Block\nIt can be grown with bone meal");
        addAdvancement("flush_toilet", "Got It Covered", "Craft a Flush Toilet with Quartz Blocks");
        addAdvancement("rainbow_toilet", "Rainbow Toilet", "Buy a Rainbow Toilet from a Poopmaker");
        addAdvancement("fly_catcher", "Fly-Catching Expert", "Capture a fly with a Fly Catcher");
        addAdvancement("fly_barrel", "Billions in a Second", "Craft a Fly Barrel");
        addAdvancement("breeding_chest", "Gene Splicer", "Craft a Breeding Chest");
        addAdvancement("foliium_senna", "Folium Sennae", "Fish in non-open water for a chance to obtain Folium Sennae");
        addAdvancement("king_of_dragon_fruit", "Gunpowder Fruit", "Sieve a Cactus on a Sieve to obtain a King of Dragon Fruit");
        addAdvancement("poolime_maggots_block", "Poolime Maggot Block", "Craft a Poolime Maggot Block using Poop Blocks");
        addAdvancement("pooop_tnt", "POP", "A special TNT that can crush cobblestone and gravel, with partial destructive power");
        addAdvancement("poop_ball", "Jinkela!", "Kill a Poolime to obtain a Poop Ball");
        addAdvancement("poolime_block", "Artificial Slime Block", "Crafted from Poop Balls, can be dyed to become Slime Blocks");
        addAdvancement("brown_tile_block", "Clean and Sanitary", "Smelt Poolime Blocks to obtain Brown Tiles, which can be dyed into other color variants");
        addAdvancement("pointed_dripstone", "Artificial Dirt", "Place a solid block under a Poop Block, then place a Pointed Dripstone under the solid block and wait for it to naturally turn into Dirt");
        addAdvancement("roundworm", "Parasite", "Roundworms can be grown with bone meal just like glow berries");
        addAdvancement("sea_poop_ball", "A Crappy Catch", "Fish in Poop Liquid to obtain a Sea Poop Ball");
        addAdvancement("sieve", "Ex Nihilo", "Sieve the entire world out of poop!");
        addAdvancement("string", "Dried Roundworm", "Roast a Roundworm on a Campfire to obtain String");
        addAdvancement("urine_compooper", "Night-Soil Collector", "Use a Compooper to scoop liquid poop out of a toilet");
        addAdvancement("wither_poop_ball", "Severely Poisoned!", "Craft a Wither Poop Ball using a Poop Ball and a Wither Rose");
        addAdvancement("compooper", "Compooper", "Break a Poop Log to craft a Compooper\nCompoopers can also collect rainwater and snow");
        addAdvancement("fly", "!? Fly?!", "Place a Carved Pumpkin on a Maggot Block");
        addAdvancement("coal_block", "Carbonized Poop", "Encase a Poop Log in solid blocks and wait for it to turn into a Block of Coal");
        addAdvancement("cocoa", "\"Chocolate\"", "Roast Poop on a Campfire to obtain Cocoa Beans");
        addAdvancement("ominous_filthy_ingot", "A Bad Omen", "Craft an Ominous Filthy Ingot with 4 Seedbed Curses and 4 Iron Ingots");
        addAdvancement("ominous_altar", "Hocus Poocus", "Craft an Ominous Altar with 3 Ominous Filthy Ingots and 4 Mossy Cobblestone");
        addAdvancement("poopsky_wand", "Heaven Sent", "Combine a Toilet Plunger and a Poopsky Block to craft a Poopsky Wand");
        addAdvancement("toilet_portal", "All Roads Lead to the Loo", "Arrange nine lava-free hard toilets in a 3×3 square facing the same way. Hold a Shadow Block offhand and use a Dragon Fruit Wand on the center toilet");
        addAdvancement("end_matter_bucket", "Into the Void", "Scoop End Matter from an active toilet portal with an empty bucket");
        addAdvancement("glass_jar", "Jars Everywhere", "Craft a Glass Jar with 7 glass panes and a Roundworm Block");
        addAdvancement("cobblestoner", "Industrial Revolution", "Craft a Cobblestoner with 5 Mossy Cobblestone Slabs and Redstone Dust");
        addAdvancement("meal_plate", "Three Square Meals", "Craft a Meal Plate with two planks and a bowl");
        addAdvancement("flush_toilet_cart", "Toilet Drift", "Place an iron ingot on either side of a Flush Toilet to craft a Toilet Cart");
        addAdvancement("golden_flush_toilet_cart", "Royal Ride", "Place an iron ingot on either side of a Golden Toilet to craft a Golden Toilet Cart");
        addAdvancement("first_gacha", "Just One More Spin", "Hold use on a Gacha Machine with a token to win a capsule");
        addAdvancement("arcade", "Ready Player One", "Craft a brown arcade with Ominous Filthy Ingots, Shit, a Glow Primo Cap and a dropper. Red and blue work too");
        addAdvancement("game_disk", "Pro Gamer", "Kill a tiny Poop Slime with a Toilet Plunger and hold a game disk");
        addAdvancement("all_game_disks", "One More Round!", "Collect all six game disks over time");
        addAdvancement("bottled_void", "Bottled Void", "Bottle a little starlight from an active toilet portal");
        addAdvancement("toilet_sink", "Kitchen Sink", "Pour a water bucket into an empty toilet. Finally, a normal toilet!");
        addAdvancement("single_meal", "Group Order", "Finish a handheld meal with just one serving. Where did everyone go?");
        addAdvancement("full_meal", "Buffet Bonus", "Finish all 64 servings in one sitting. Your prize is an empty plate");


    }

    private static void addAdvancement(String key, String title, String desc) {
        if (!title.isEmpty()) {
            provider.add("advancements.poopsky." + key + ".title", title);
        }
        if (!desc.isEmpty()) {
            provider.add("advancements.poopsky." + key + ".description", desc);
        }
    }

    private static void addToiletTypes() {
        for (ToiletType type : ToiletType.getAll().values()) {
            String nameKey = type.nameKey();
            if (nameKey != null && nameKey.startsWith("block.poopsky.toilet.")) {
                String key = nameKey.substring("block.poopsky.toilet.".length());
                String displayName = formatToiletName(key);
                addToilet(key, displayName);
            }
        }
    }

    private static String formatToiletName(String key) {
        StringBuilder sb = new StringBuilder();
        String[] parts = key.split("_");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(' ');
            String part = parts[i];
            sb.append(Character.toUpperCase(part.charAt(0)));
            sb.append(part.substring(1));
        }
        return sb.toString();
    }

    private static void addToilet(String key, String value) {
        provider.add("block.poopsky.toilet." + key, value);
    }

    private static void addPotions() {
        PoPotions.all().stream()
                .map(entry -> entry.get().name())
                .distinct()
                .forEach(name -> {
                    String potionName = potionDisplayName(name);
                    String arrowName = arrowDisplayName(name);
                    provider.add("item.minecraft.potion.effect." + name, potionName);
                    provider.add("item.minecraft.splash_potion.effect." + name, potionName);
                    provider.add("item.minecraft.lingering_potion.effect." + name, potionName);
                    provider.add("item.minecraft.tipped_arrow.effect." + name, arrowName);
                });
    }

    private static String potionDisplayName(String baseName) {
        String name = baseName;
        if (name.startsWith("long_")) name = name.substring(5);
        else if (name.startsWith("strong_")) name = name.substring(7);
        else if (name.startsWith("super_")) name = name.substring(6);
        return titleCase(name);
    }

    private static String arrowDisplayName(String baseName) {
        String name = baseName.startsWith("long_") ? baseName.substring(5) : baseName;
        return titleCase(name);
    }

    private static String titleCase(String snakeCase) {
        String[] parts = snakeCase.split("_");
        var sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(" ");
            String part = parts[i];
            if (i == 0 || !isMinorWord(part)) {
                sb.append(Character.toUpperCase(part.charAt(0)));
                if (part.length() > 1) sb.append(part.substring(1));
            } else {
                sb.append(part);
            }
        }
        return sb.toString();
    }

    private static boolean isMinorWord(String word) {
        return switch (word) {
            case "the", "of", "a", "an", "in", "on", "at", "to", "for" -> true;
            default -> false;
        };
    }

    private static void addItemExtras() {
        provider.add("item.poopsky.totem_of_unpooping", "No \"Oh Shit\" Totem");
        provider.add("upgrade.poopsky.omen_upgrade", "Omen Upgrade");
        provider.add("item.poopsky.smithing_template.omen_upgrade.applies_to", "Golden Equipment");
        provider.add("item.poopsky.smithing_template.omen_upgrade.ingredients", "Ominous Filthy Ingot");
        provider.add("item.poopsky.smithing_template.omen_upgrade.base_slot_description", "Upgrade golden equipment here.");
        provider.add("item.poopsky.smithing_template.omen_upgrade.additions_slot_description", "Add Ominous Filthy Ingot here.");
        provider.add("item.poopsky.music_disc_lawrence.desc", "Ryuichi Sakamoto - Merry Christmas Mr. Lawrence");
        provider.add("item.poopsky.music_disc_light_dance.desc", "Sakanaction - Light Dance");
        provider.add("item.poopsky.music_disc_moon_bowl.desc", "Sakanaction - Moon Bowl");
    }

    private static void addKeybindings() {
        provider.add("key.category.poopsky", "POOPSKY");
        provider.add("key.poopsky.arcade.up", "Arcade Up");
        provider.add("key.poopsky.arcade.down", "Arcade Down");
        provider.add("key.poopsky.arcade.left", "Arcade Left");
        provider.add("key.poopsky.arcade.right", "Arcade Right");
        provider.add("key.poopsky.arcade.button1", "Arcade Button 1");
        provider.add("key.poopsky.arcade.button2", "Arcade Button 2");
        provider.add("key.poopsky.dismount_plug", "Dismount Toilet Plug");
        provider.add("key.poopsky.down", "Descend");
        provider.add("key.poopsky.up", "Up");
        provider.add("key.poopsky.use_plug", "Summon Toilet Plug");
    }

    private static void addMessages() {
        provider.add("message.poopsky.time_bell.frozen", "Game time frozen");
        provider.add("message.poopsky.time_bell.unfrozen", "Game time unfrozen");
        provider.add("message.poopsky.toilet_linker.1", "Link Toilet ①");
        provider.add("message.poopsky.toilet_linker.2", "Link Toilet ②");
        provider.add("message.poopsky.toilet_linker.3", "Linked");
        provider.add("message.poopsky.toilet_linker.4", "Cleared");
        provider.add("message.poopsky.return_totem.not_bound", "Not bound to a Portable Toilet");
        provider.add("message.poopsky.return_totem.obstructed", "The Portable Toilet is obstructed");
        provider.add("message.poopsky.toilet_plug.dismount", "Press %s to dismount Toilet Plug");
    }

    private static void addFlyTypes() {
        for (String id : FlyType.FLY_TYPES) {
            addFlyType(id, formatFlyTypeName(id));
        }
    }

    private static String formatFlyTypeName(String id) {
        StringBuilder sb = new StringBuilder();
        String[] parts = id.split("_");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(' ');
            String part = parts[i];
            sb.append(Character.toUpperCase(part.charAt(0)));
            sb.append(part.substring(1));
        }
        sb.append(" Fly");
        return sb.toString();
    }

    private static void addFlyType(String key, String value) {
        provider.add("fly_type.poopsky." + key, value);
    }

    private static void addSubtitles() {
        addSubtitle("fart", "Fart Sound");
        addSubtitle("block.poop_block.slide", "Poop block slides");
        addSubtitle("compooper.maggots", "Compooper maggots");
        addSubtitle("fly_barrel.open", "Fly Barrel opens");
        addSubtitle("fly_barrel.close", "Fly Barrel closes");
        addSubtitle("fly_barrel.work", "Fly Barrel buzzes");
        addSubtitle("breeding_chest.work", "Breeding Box buzzes");
        addSubtitle("villager.work_compooper", "Poopmaker works");
        addSubtitle("villager.work_toilet", "Gastronome eats");
        addSubtitle("poolime.attack", "Poolime attacks");
        addSubtitle("poolime.death", "Poolime dies");
        addSubtitle("poolime.hurt", "Poolime hurts");
        addSubtitle("poolime.squish", "Poolime squishes");
        addSubtitle("poop_ball.throw", "Poop Ball flies");
        addSubtitle("fly.ambient", "Fly buzzes");
        addSubtitle("fly.hurt", "Fly hurts");
        addSubtitle("fly.death", "Fly dies");
        addSubtitle("snail.hurt", "Snail hurts");
        addSubtitle("dung_beetle.hurt", "Dung Beetle hurts");
        addSubtitle("dung_beetle.death", "Dung Beetle dies");
        addSubtitle("fly.capture", "Fly captured");
        addSubtitle("block.pigsty.capture", "Pig captured");
        addSubtitle("pop.primed", "POP fizzes");
        addSubtitle("item.toilet_linker.boop", "Toilet Plug Wand links");
        addSubtitle("item.toilet_linker.success", "Toilet Plug Wand binds");
        addSubtitle("block.saltpeter.chime", "Saltpeter chimes");
        addSubtitle("block.toilet.lava_empty", "Toilet empties lava");
        addSubtitle("block.flush_toilet.open", "Toilet lid opens");
        addSubtitle("block.flush_toilet.close", "Toilet lid closes");
        addSubtitle("block.feces.insert", "Feces fills");
        addSubtitle("block.feces.insert_fail", "Feces wobbles");
        addSubtitle("block.arcade.click", "Arcade clicks");
        addSubtitle("block.arcade.reward_fail", "Arcade has no rewards to dispense");
        addSubtitle("block.gacha_machine.click", "Gachapon Machine clicks");
        addSubtitle("block.flush_toilet.flush", "Toilet flushes");
        addSubtitle("block.portable_toilet.open", "Portable Toilet opens");
        addSubtitle("block.portable_toilet.close", "Portable Toilet closes");
        addSubtitle("block.ominous_altar.insert", "Item placed on Ominous Altar");
        addSubtitle("block.ominous_altar.remove", "Item taken from Ominous Altar");
        addSubtitle("block.ominous_altar.complete", "Ominous Altar ritual completes");
        addSubtitle("block.pedestal.insert", "Item placed on Pedestal");
        addSubtitle("block.pedestal.remove", "Item taken from Pedestal");
        addSubtitle("block.compooper.process", "Compooper finishes processing");
        addSubtitle("block.compooper.brew", "Compooper bubbles");
        addSubtitle("block.chili_vines.pick", "Dragon Breath Chili picked");
        addSubtitle("block.roundworm_vines.pick", "Roundworm harvested");
        addSubtitle("block.poop_cake.add_candle", "Poop Cake squishes");
        addSubtitle("block.glass_jar.fill", "Glass Jar fills");
        addSubtitle("block.glass_jar.empty", "Glass Jar pours");
        addSubtitle("item.toilet_plug.deploy", "Toilet Plug deployed");
        addSubtitle("item.gachapon.throw", "Gachapon flies");
        addSubtitle("item.sapling_poop_ball.grow", "Sapling pops out");
        addSubtitle("item.totem_of_unpooping.use", "Totem of Unpooping activates");
        addSubtitle("item.omen_armor.equip", "Omen Armor clanks");
        addSubtitle("item.snail_shell.equip", "Snail Shell equips");
        addSubtitle("entity.fly.egg", "Fly lays eggs");
        addSubtitle("entity.gachapon.open", "Gachapon opens");
        addSubtitle("block.arcade.reward", "Arcade dispenses a reward");
        addSubtitle("block.gacha_machine.dispense", "Gachapon Machine dispenses a capsule");
        addSubtitle("block.compooper.bucket_fill", "Compooper fills");
        addSubtitle("block.compooper.empty", "Compooper emptied");
        addSubtitle("block.compooper.fill", "Compooper filled");
        addSubtitle("block.compooper.ready", "Compooper composts");
        addSubtitle("block.maggots_chunk_loader.activate", "Maggots Chunk Loader activates");
        addSubtitle("block.maggots_chunk_loader.ambient", "Maggots Chunk Loader hums");
        addSubtitle("block.maggots_chunk_loader.deactivate", "Maggots Chunk Loader deactivates");
        addSubtitle("item.jinkela.use", "Jinkela crinkles");
        addSubtitle("item.time_bell.open", "Time Bell activates");
        addSubtitle("item.time_bell.close", "Time Bell deactivates");
        addSubtitle("game.point", "Arcade Game sound");
        addSubtitle("game.new_best", "Arcade Game sound");
        addSubtitle("game.game_over", "Arcade Game sound");
        addSubtitle("game.explosion", "Arcade Game sound");
        addSubtitle("game.shoot", "Arcade Game sound");
        addSubtitle("game.swing", "Arcade Game sound");
    }

    private static void addSubtitle(String key, String value) {
        provider.add("subtitle.poopsky." + key, value);
    }


    private static void addStats() {
        provider.add("stat.poopsky.poop_stats", "Poop Stats");
        provider.add("stat.poopsky.inspect_placer", "Inspect Placer Stats");
        provider.add("stat.poopsky.poop_stat", "Poop Stat");
    }

    private static void addItemGroups() {
        Map<String, String> labels = Map.of(
                PoItemGroups.POOPSKY_TAB_KEY, "POOPSKY",
                PoItemGroups.POOPSKY_DECO_TAB_KEY, "PoopSky Builder Block",
                PoItemGroups.TS_ITEMS.translationKey(), "Basic Items",
                PoItemGroups.TS_BLOCKS.translationKey(), "Functional Blocks",
                PoItemGroups.TS_MOBS.translationKey(), "Mobs",
                PoItemGroups.TS_FLIES.translationKey(), "Flies",
                PoItemGroups.TS_POTIONS.translationKey(), "Potions",
                PoItemGroups.TS_DECO_MATERIALS.translationKey(), "Building Blocks",
                PoItemGroups.TS_DECO_TILES.translationKey(), "Tiles",
                PoItemGroups.TS_DECO_TOILETS.translationKey(), "Toilets"
        );
        for (String key : PoItemGroups.translationKeys()) {
            provider.add(key, labels.get(key));
        }
    }

    private static void addMisc() {
        provider.add("container.placer", "Placer");
        provider.add("generator.poopsky.poopsky", "PoopSky");
        provider.add("structure.poopsky.poop_island", "Poolime Sky Island");
        provider.add("death.attack.roundworm", "%1$s died from Roundworm");
        provider.add("death.attack.roundworm.player", "%1$s was killed by %2$s by Roundworm");
        provider.add("death.attack.poop_ball", "%1$s died from Poop Ball");
        provider.add("death.attack.poop_ball.player", "%1$s was killed by %2$s by Poop Ball");
        provider.add("item.poopsky.music_disc_theme.desc", "下村陽子 - 森のキノコにご用心");
        provider.add("pack.poopsky.official.name", "Cognitive Filter");
        provider.add("pack.poopsky.community.name", "Cognitive Filter (Community Edition)");
        provider.add("text.poopsky.book.title", "The Scripture of Filthy Soil");

        // Effects
        provider.add("effect.poopsky.fecal_incontinence", "Fecal Incontinence");
        provider.add("effect.poopsky.intestinal_spasm", "Intestinal Spasm");
        provider.add("effect.poopsky.on_the_verge", "On the Verge");
        provider.add("effect.poopsky.omener", "Omener");
        provider.add("effect.poopsky.seedbed_curse", "Seedbed Curse");
        provider.add("effect.poopsky.bleeding", "Bleeding");
        provider.add("effect.poopsky.moment_of_ptyme", "Moment of Ptyme");
        provider.add("effect.poopsky.infestation", "Infestation");
        provider.add("effect.poopsky.death_blight", "Death Blight");

        // Blocks
        provider.add("block.poopsky.urine", "Urine");
        provider.add("block.poopsky.toilet_block", "Toilet");
        provider.add("block.poopsky.toilet_format", "%s Toilet");
        provider.add("block.poopsky.rainbow_toilet", "Rainbow Toilet");

        // Game
        provider.add("gamedisks.roundworm", "Roundworm");
        provider.add("gamedisks.blocktris", "Blocktris");
        provider.add("gamedisks.pong", "Pong");
        provider.add("gamedisks.800", "800");
        provider.add("gamedisks.pop_sweep", "POP Sweeper");
        provider.add("gamedisks.touhou", "Block Dung Beetle Record");
        provider.add("message.gamedisks.light_arcade.no_cartridge", "No game disk");
        provider.add("message.poopsky.arcade.reward_full", "Reward capacity is full");

        provider.add("gui.gamingconsole.title", "Arcade Machine");
        provider.add("gui.gamingconsole.press_any_key", "Press any key");
        provider.add("gui.gamingconsole.score", "Score");
        provider.add("gui.gamingconsole.best_score", "Best");
        provider.add("gui.gamingconsole.new_best_score", "New Best");
        provider.add("gui.gamingconsole.won", "You won!");
        provider.add("gui.gamingconsole.died", "You lost!");
        provider.add("gui.gamingconsole.next", "Next");
        provider.add("gui.gamingconsole.token_points", "Reward pts");
        provider.add("gui.gamingconsole.pop_sweep.reveal", "Press [%s] to reveal");
        provider.add("gui.gamingconsole.pop_sweep.flag", "Press [%s] to flag");
        provider.add("gui.gamingconsole.blocktris.botton_1", "Press [%s] to fall");
        provider.add("gui.gamingconsole.blocktris.botton_2", "Press [%s] to rotate");
        provider.add("gui.gamingconsole.touhou.shoot", "Press %s to fire danmaku");
        provider.add("gui.gamingconsole.touhou.slow", "Press %s to slow down");
        provider.add("gui.gamingconsole.touhou.wave", "Wave");
        provider.add("gui.gamingconsole.touhou.next_boss", "Next Boss");
        provider.add("gui.gamingconsole.touhou.boss_hp", "Boss HP");
        provider.add("gui.gamingconsole.touhou.speed_up", "Speed Up");
        provider.add("gui.gamingconsole.touhou.double_shot", "Double Shot");
        provider.add("gui.gamingconsole.touhou.ding", "Extreme Speed");

        provider.add("text.poopsky.arcade.total_reward", "Total Score[%s]");

        // Containers
        provider.add("container.poopsky.fly_barrel", "Fly Barrel");
        provider.add("container.poopsky.breeding_chest", "Breeding Box");
        provider.add("container.poopsky.flush_toilet", "Flush Toilet");
        provider.add("container.poopsky.portable_toilet", "Portable Toilet");
        provider.add("gui.poopsky.penrose_receiver.progress", "Total");
        provider.add("gui.poopsky.penrose_receiver.stage_progress", "Stage");
        provider.add("gui.poopsky.penrose_receiver.complete", "Complete");
        provider.add("gui.poopsky.penrose_receiver.black_hole_missing", "Black hole not found");
        provider.add("gui.poopsky.penrose_receiver.part.frame", "Frame");
        provider.add("gui.poopsky.penrose_receiver.part.membrane", "Structural membrane %s/%s");
        provider.add("gui.poopsky.penrose_receiver.part.ring", "Twin outer rings");
        provider.add("gui.poopsky.penrose_receiver.generation", "Generation");
        provider.add("gui.poopsky.penrose_receiver.output", "Usage");
        provider.add("message.poopsky.penrose_receiver.incomplete", "The Penrose Receiver is incomplete or some parts are unloaded.");

        // Painting
        provider.add("painting.poopsky.poop.title", "Poop");
        provider.add("painting.poopsky.poop.author", "yinianzhihai");
        provider.add("painting.poopsky.poop_king.title", "Poop King");
        provider.add("painting.poopsky.poop_king.author", "Xiris");
        provider.add("painting.poopsky.toilet.title", "Within Reach");
        provider.add("painting.poopsky.toilet.author", "EEK");
        provider.add("painting.poopsky.vip.title", "Membership-based Restaurant");
        provider.add("painting.poopsky.vip.author", "EEK");

        // Entities
        provider.add("entity.minecraft.villager.poopsky.poopmaker", "Poopmaker");
        provider.add("entity.minecraft.villager.poopsky.gastronome", "Gastronome");
        provider.add("entity.minecraft.villager.poopmaker", "Poopmaker");
        provider.add("entity.minecraft.villager.gastronome", "Gastronome");
        provider.add("entity.poopsky.toilet_plug", "Toilet Plug");
        provider.add("entity.poopsky.stool_entity", "Poop Stool");
        provider.add("entity.poopsky.poolime", "Poolime");
        provider.add("entity.poopsky.fly", "Fly");
        provider.add("entity.poopsky.poop_tnt", "POP");
    }

    private static void addTags() {
        provider.add("tag.item.poopsky.compooper_saplings", "Compooper can produce saplings");
        provider.add("tag.item.poopsky.can_compooper", "Can be composted");
        provider.add("tag.item.poopsky.arcades", "Arcades");
        provider.add("tag.item.poopsky.breeding_chest_accelerator", "Breeding Accelerators");
        provider.add("tag.item.poopsky.breeding_chest_parallelism", "Breeding Yield Boosters");
        provider.add("tag.item.poopsky.feces", "Feces");
        provider.add("tag.item.poopsky.flush_toilet_blocks", "Flush Toilets");
        provider.add("tag.item.poopsky.flush_toilet_save", "Flush Toilet Contents");
        provider.add("tag.item.poopsky.fly_like", "Fly Food");
        provider.add("tag.item.poopsky.game_disks", "Game Disks");
        provider.add("tag.item.poopsky.ginkgo_logs", "Ginkgo Logs");
        provider.add("tag.item.poopsky.maggots", "Maggots");
        provider.add("tag.item.poopsky.poop_blocks", "Poop Blocks");
        provider.add("tag.item.poopsky.poop_mooncakes", "Poop Mooncakes");
        provider.add("tag.item.poopsky.poops", "Poop");
        provider.add("tag.item.poopsky.pop_chicken_like", "POP Chicken Food");
        provider.add("tag.item.poopsky.primo_fungi", "Primo Fungi");
        provider.add("tag.item.poopsky.primo_stems", "Primo Stems");
        provider.add("tag.item.poopsky.shits", "Shit");
        provider.add("tag.item.poopsky.snail_like", "Snail Food");
        provider.add("tag.item.poopsky.snail_shells", "Snail Shells");
        provider.add("tag.item.poopsky.tile_blocks", "Tile Blocks");
        provider.add("tag.item.poopsky.tile_slabs", "Tile Slabs");
        provider.add("tag.item.poopsky.tile_stairs", "Tile Stairs");
        provider.add("tag.item.poopsky.tile_vertical_slabs", "Vertical Tile Slabs");
        provider.add("tag.item.poopsky.tile_walls", "Tile Walls");
        provider.add("tag.item.poopsky.toilet_blocks", "Toilets");
        provider.add("tag.item.poopsky.villager_like", "Villager Food");
        provider.add("tag.fluid.poopsky.fan_processing_catalysts.digesting", "Fan Processing Fluids");
        provider.add("tag.block.poopsky.fan_processing_catalysts.digesting", "Fan Processing Blocks");
    }

    private static void addTooltips() {
        provider.add("tooltip.poopsky.equippable", "Can be worn on %s");
        provider.add("tooltip.poopsky.equipment_slot.head", "Head");
        provider.add("tooltip.poopsky.equipment_slot.chest", "Chest");

        provider.add("tooltip.poopsky.pigsty.captured", "Pig captured");
        provider.add("tooltip.poopsky.glass_jar.fluid_amount", "%1$s: %2$s mB");
        provider.add("tooltip.poopsky.glass_jar.empty", "Empty jar");
        provider.add("message.poopsky.scale_pellet.minimum", "You've reached the smallest size.");
        provider.add("message.poopsky.scale_pellet.maximum", "You've reached the largest size.");
        provider.add("tooltip.poopsky.item.info_0", "§7Hold §6[Shift] §7to show details");
        provider.add("tooltip.poopsky.item.info_1", "§8Right-click two different toilet blocks to link channels");
        provider.add("tooltip.poopsky.toilet_linker.info_1", "Toilet① - DimID: %1$s, Coordinates: %2$s, %3$s, %4$s");
        provider.add("tooltip.poopsky.toilet_linker.info_2", "Toilet② - DimID: %1$s, Coordinates: %2$s, %3$s, %4$s");
        provider.add("tooltip.poopsky.jinkela.info", "§8Fertilizer mixed with Jinkela: one bag spreads like two");
        provider.add("tooltip.poopsky.fly_type", "Type");
        provider.add("tooltip.poopsky.toilet_type", "Type");
        provider.add("tooltip.poopsky.gachapon", "Mob");
    }

    private static void addJei() {
        provider.add("jei.category.poopsky.compooper", "Compooper");
        provider.add("jei.category.poopsky.sieve", "Sieve");
        provider.add("jei.category.poopsky.digesting", "Digesting");
        provider.add("jei.category.poopsky.digesting.fan", "Fan behind Urine Liquid");
        provider.add("jei.category.poopsky.pop_explosion", "POP Explosion");
        provider.add("jei.category.poopsky.anal_pressing", "Anal Pressing");
        provider.add("jei.category.poopsky.fly_barrel", "Fly Barrel");
        provider.add("jei.category.poopsky.breeding_chest", "Breeding Box");
        provider.add("jei.category.poopsky.liquid_interaction", "Liquid Interaction");
        provider.add("jei.category.poopsky.arcade", "Arcade Rewards");
        provider.add("jei.poopsky.liquid_interaction.source_flowing", "Source and flowing fluids produce different results");
        provider.add("jei.poopsky.liquid_interaction.replace_left", "The result replaces the left fluid");
        provider.add("jei.poopsky.liquid_interaction.below", "The block below must be: %s");
        provider.add("jei.poopsky.cobblestoner.source", "Requires a fluid source");
        provider.add("jei.poopsky.altar.description.rain", "Summon Rain");
        provider.add("jei.poopsky.altar.description.thunder", "Summon Thunderstorm");
        provider.add("jei.poopsky.altar_duration", "%s ticks");
        provider.add("jei.poopsky.sieve_chance", "Chance: %s");
        provider.add("jei.poopsky.arcade_chance", "Chance: %s");
        provider.add("jei.poopsky.pop_explosion_radius", "Radius > %s");
        provider.add("jei.poopsky.anal_pressing_replace", "Max Press %s");
        provider.add("jei.poopsky.anal_pressing_portal", "Press the center of a 3×3 grid of hard toilets facing the same way.");
        provider.add("jei.poopsky.toilet_end_portal", "Portal to the End");
        provider.add("jei.poopsky.digesting_chance", "Chance: %.2f%%");
        provider.add("jei.poopsky.breeding_chest_chance", "Mutation Chance: %.0f%%");
        provider.add("jei.poopsky.breeding_chest_desc", "The Breeding Box is a workstation for fly mutations. Place two different flies and consume poop to mutate them. Poop blocks within a 5x5x5 area around the Breeding Box accelerate work efficiency, and Maggot Blocks increase output.");
        provider.add("jei.poopsky.folium_senna", "Obtained by fishing with a chance");
        provider.add("jei.poopsky.sea_poop_ball", "Obtained by fishing in Poop Liquid with a chance");
        provider.add("jei.poopsky.sapling_poop_ball", "Sapling Poop Balls are obtained from the Compooper. Eating one grants a sapling.");
        provider.add("jei.poopsky.maggots_seeds", "A Compooper filled with poop can produce Maggots");
        provider.add("jei.poopsky.colored_maggots", "Dropped by flies of the corresponding color. Can be crafted into dye of the same color.");
        provider.add("jei.poopsky.poop_farmland", "Right-click a Poop Block with a hoe to create it; it does not require water.\nRight-click it with a shovel to automatically harvest the crop above.\nRight-click it with Jinkela to accelerate the growth of the crop above.");
        provider.add("jei.poopsky.cactus", "Cactus");
        provider.add("jei.poopsky.sugar_cane", "Sugar Cane");
        provider.add("jei.poopsky.fly_desc.black", "A fly becomes black when struck by lightning");
        provider.add("jei.poopsky.fly_desc.red", "Obtained by feeding chili");
        provider.add("jei.poopsky.fly_desc.green", "A fly becomes green when damaged by a cactus");
        provider.add("jei.poopsky.fly_desc.blue", "A fly becomes blue when damaged by drowning");
        provider.add("jei.poopsky.fly_desc.dragon_fruit", "Breed a green fly and a yellow fly in a breeding chest");
        provider.add("jei.poopsky.urea", "Place a urine-filled Compooper on a campfire and wait for it to turn into a water-filled Compooper");
        provider.add("jei.poopsky.saltpeter_shard", "Obtained by mining saltpeter clusters.\nPlacing a poop block below a toilet has a chance to spawn saltpeter clusters nearby");
        provider.add("jei.poopsky.saltpeter_cluster", "When waterlogged, it turns into ice. When attached to ice and waterlogged, it turns into Powder Snow");
        provider.add("jei.poopsky.slug", "Dropped when a normal snail is killed. Affected by Looting.");
        provider.add("jei.poopsky.power_slug", "Dropped when a lightning-powered snail is killed. Used to craft the Overclock Unit.");
        provider.add("jei.poopsky.snail_shell", "Dropped by snails in four colors. Can be worn in the chestplate slot, providing armor and changing the wearer's crawling pose.");
        provider.add("jei.poopsky.shrinking_pellet", "Reduces your size by 0.25 when eaten. Made at the Ominous Altar with Primo Fungus or Glow Primo Fungus, Kelp, and Urine.");
        provider.add("jei.poopsky.growing_pellet", "Increases your size by 0.25 when eaten, up to a maximum of 2. Made at the Ominous Altar with Primo Fungus or Glow Primo Fungus, Nether Wart, and Urine.");
        provider.add("jei.poopsky.fly_catcher", "Use on an adult, unridden fly to catch it as an item of the same type. Costs 1 durability each time.");
        provider.add("jei.poopsky.poopsky_wand", "Hold right-click toward where you want to place blocks to place them at a distance of up to 88 blocks. Blocks in the offhand are placed first.");
        provider.add("jei.poopsky.dragon_fruit_wand", "Hold in your main hand to mine a 3×3 area on the targeted face in survival mode. Right-click a target while holding a material in your offhand to press it, consuming 1 material on success.");
        provider.add("jei.poopsky.glass_jar", "Stores up to 4000 mB of fluid. Place around the Ominous Altar to supply rituals. Does not benefit from overclocking.");
        provider.add("jei.poopsky.ominous_altar", "Place Pedestals around it for items and Glass Jars for fluids, then perform ritual crafting recipes. Can be accelerated by Overclock Units.");
        provider.add("jei.poopsky.pedestal", "Place around the Ominous Altar to hold one ritual ingredient. Right-click with an empty hand to insert or remove it.");
        provider.add("jei.poopsky.overclock_unit", "Place within the 3×3×3 area around a machine to speed it up. Each unit doubles its speed, with multiple units stacking as powers of 2. Works only on the Cobblestoner, Sieve Stable, Fly Barrel, Breeding Chest, and Ominous Altar.");
        provider.add("jei.poopsky.pigsty", "Right-click an adult pig with an empty Pigsty to capture it. Once placed, it produces poop that can be extracted with a hopper from below. Feed it chili to produce Chili Poop.");
        provider.add("jei.poopsky.filthy_seedbed", "Spawns hostile mobs when light and space requirements are met, without requiring the player to be nearby.");
    }

    private static void addCreate() {
        provider.add("create.item_attributes.can_be_digested", "Can be processed by an Encased Fan");
    }

    private static void addTasks() {
        provider.add("task.poopsky.defecate", "Defecate");
        provider.add("task.poopsky.defecate.desc", "Maid will search for toilets around");
    }

    private static void addConfigs() {
        provider.add("config.jade.plugin_poopsky.penrose_receiver", "Penrose Receiver");
        provider.add("config.jade.plugin_poopsky.cobblestoner_output", "Cobblestoner Output");
        provider.add("config.jade.plugin_poopsky.meal_plate_contents", "Meal Plate Contents");
        addConfig("title", "%s Options");
        addConfig("world", "World");
        addConfig("setPoopskyDefault", "Default Dedicated Server World Type");
        addConfig("setPoopskyDefault.tooltip", "Makes dedicated servers use the PoopSky world preset by default");
        addConfig("voidNetherGeneration", "Void Nether Generation");
        addConfig("voidNetherGeneration.tooltip", "Keeps the Nether empty when using the Poopsky custom void generator");
        addConfig("generatePoopIslands", "Poop Island Generation");
        addConfig("generatePoopIslands.tooltip", "Whether to generate poop islands, including the guaranteed spawn island");
        addConfig("spawnToiletMode", "Spawn Toilet Mode");
        addConfig("spawnToiletMode.tooltip", "Which toilet to generate at the PoopSky world spawn. RANDOM_TOILET selects a random HARD toilet variant");
        addConfig("spawnToiletMode.wooden_toilet", "Wooden Toilet");
        addConfig("spawnToiletMode.sky_flush_toilet", "Sky Flush Toilet");
        addConfig("spawnToiletMode.random_toilet", "Random Hard Toilet");
        addConfig("desperateWorld", "Desperate World");
        addConfig("desperateWorld.tooltip", "Enables Desperate World generation. This can cause lag");
        addConfig("lavaFluid", "Disable Underground Lava Lakes");
        addConfig("lavaFluid.tooltip", "Disables underground lava lakes during PoopSky world generation");

        addConfig("crafting", "Crafting");
        addConfig("compooperCrafting", "Keep Liquid When Crafting Sticks");
        addConfig("compooperCrafting.tooltip", "Prevents liquid in the compooper from being consumed when crafting sticks");

        addConfig("trades", "Trades");
        addConfig("upgradeTemplate", "Disable Upgrade Template Trades");
        addConfig("upgradeTemplate.tooltip", "Whether to disable upgrade template trading");

        addConfig("timeStop", "Time Stop");
        addConfig("unlimitedFreeze", "Unlimited Freeze");
        addConfig("unlimitedFreeze.tooltip", "Whether to enable unlimited freeze");
        addConfig("freezeFilter", "Freeze Filter");
        addConfig("freezeFilter.tooltip", "Whether to disable freeze filter");

        addConfig("introAnimation", "Play Intro Animation");
        addConfig("introAnimation.tooltip", "Whether to play the intro animation when entering a PoopSky world for the first time");
        addConfig("endAnimation", "Toilet End Poem");
        addConfig("endAnimation.tooltip", "Whether to play the Toilet End Poem before traveling through an End Toilet for the first time");
        addConfig("introText", "Intro Text");
        addConfig("introYear", "Intro Number");
    }

    private static void addConfig(String key, String value) {
        provider.add("poopsky.configuration." + key, value);
    }
}
