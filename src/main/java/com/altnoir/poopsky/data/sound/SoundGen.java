package com.altnoir.poopsky.data.sound;

import com.altnoir.abysslib.AbyssLib;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.common.data.SoundDefinition;
import net.neoforged.neoforge.common.data.SoundDefinitionsProvider;

import java.util.function.Supplier;

public class SoundGen extends SoundDefinitionsProvider {
    public SoundGen(PackOutput output, ExistingFileHelper helper) {
        super(output, PoopSky.MOD_ID, helper);
    }

    @Override
    public void registerSounds() {
        add(PoSoundEvents.FART, definition()
                .subtitle("subtitle.poopsky.fart")
                .with(
                        sound(PoopSky.loc("fart_1")),
                        sound(PoopSky.loc("fart_2"))
                ));

        add(PoSoundEvents.ENTITY_POOP_BALL_THROW, definition()
                .subtitle("subtitle.poopsky.poop_ball.throw")
                .with(
                        sound(mcloc("entity.snowball.throw"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ITEM_TOILET_LINKER_BOOP, definition()
                .subtitle("subtitle.poopsky.item.toilet_linker.boop")
                .with(
                        sound(mcloc("block.mud.break"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ITEM_TOILET_LINKER_SUCCESS, definition()
                .subtitle("subtitle.poopsky.item.toilet_linker.success")
                .with(
                        sound(mcloc("block.mud.place"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_POOP_BLOCK_SLIDE, definition()
                .subtitle("subtitle.poopsky.block.poop_block.slide")
                .with(
                        sound(mcloc("block.honey_block.slide"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_SALTPETER_CHIME, definition()
                .subtitle("subtitle.poopsky.block.saltpeter.chime")
                .with(
                        sound(mcloc("block.amethyst_block.chime"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_PIGSTY_CAPTURE, definition()
                .subtitle("subtitle.poopsky.block.pigsty.capture")
                .with(sound(mcloc("block.beehive.exit"), SoundDefinition.SoundType.EVENT)));

        add(PoSoundEvents.BLOCK_COMPOOPER_MAGGOTS, definition()
                .subtitle("subtitle.poopsky.compooper.maggots")
                .with(
                        sound(mcloc("block.pointed_dripstone.drip_water_into_cauldron"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_COMPOOPER_EMPTY, definition()
                .subtitle("subtitle.poopsky.block.compooper.empty")
                .with(sound(mcloc("block.composter.empty"), SoundDefinition.SoundType.EVENT)));

        add(PoSoundEvents.BLOCK_COMPOOPER_FILL, definition()
                .subtitle("subtitle.poopsky.block.compooper.fill")
                .with(sound(mcloc("block.composter.fill"), SoundDefinition.SoundType.EVENT)));

        add(PoSoundEvents.BLOCK_COMPOOPER_FILL_SUCCESS, definition()
                .subtitle("subtitle.poopsky.block.compooper.fill")
                .with(sound(mcloc("block.composter.fill_success"), SoundDefinition.SoundType.EVENT)));

        add(PoSoundEvents.BLOCK_COMPOOPER_READY, definition()
                .subtitle("subtitle.poopsky.block.compooper.ready")
                .with(sound(mcloc("block.composter.ready"), SoundDefinition.SoundType.EVENT)));

        add(PoSoundEvents.BLOCK_COMPOOPER_BUCKET_FILL, definition()
                .subtitle("subtitle.poopsky.block.compooper.bucket_fill")
                .with(
                        sound(mcloc("item.bucket.fill"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_COMPOOPER_BUCKET_FILL_LAVA, definition()
                .subtitle("subtitle.poopsky.block.compooper.bucket_fill")
                .with(
                        sound(mcloc("item.bucket.fill_lava"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_FLY_BARREL_OPEN, definition()
                .subtitle("subtitle.poopsky.fly_barrel.open")
                .with(
                        sound(mcloc("block.barrel.open"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_FLY_BARREL_CLOSE, definition()
                .subtitle("subtitle.poopsky.fly_barrel.close")
                .with(
                        sound(mcloc("block.barrel.close"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_FLUSH_TOILET_OPEN, definition()
                .subtitle("subtitle.poopsky.block.flush_toilet.open")
                .with(
                        sound(mcloc("block.bamboo_wood_trapdoor.open"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_FLUSH_TOILET_CLOSE, definition()
                .subtitle("subtitle.poopsky.block.flush_toilet.close")
                .with(
                        sound(mcloc("block.bamboo_wood_trapdoor.close"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_FECES_INSERT, definition()
                .subtitle("subtitle.poopsky.block.feces.insert")
                .with(sound(mcloc("block.decorated_pot.insert"), SoundDefinition.SoundType.EVENT)));

        add(PoSoundEvents.BLOCK_FECES_INSERT_FAIL, definition()
                .subtitle("subtitle.poopsky.block.feces.insert_fail")
                .with(sound(mcloc("block.decorated_pot.insert_fail"), SoundDefinition.SoundType.EVENT)));

        addVanillaSound(PoSoundEvents.BLOCK_ARCADE_CLICK, "block.lever.click", "block.arcade.click");
        addVanillaSound(PoSoundEvents.BLOCK_ARCADE_REWARD_FAIL, "block.dispenser.fail", "block.arcade.reward_fail");
        addVanillaSound(PoSoundEvents.BLOCK_GACHA_MACHINE_CLICK, "block.lever.click", "block.gacha_machine.click");
        addVanillaSound(PoSoundEvents.BLOCK_FLUSH_TOILET_FLUSH, "block.piston.extend", "block.flush_toilet.flush");
        addVanillaSound(PoSoundEvents.BLOCK_PORTABLE_TOILET_OPEN, "block.wooden_door.open", "block.portable_toilet.open");
        addVanillaSound(PoSoundEvents.BLOCK_PORTABLE_TOILET_CLOSE, "block.wooden_door.close", "block.portable_toilet.close");
        addVanillaSound(PoSoundEvents.BLOCK_OMINOUS_ALTAR_INSERT, "entity.item_frame.add_item", "block.ominous_altar.insert");
        addVanillaSound(PoSoundEvents.BLOCK_OMINOUS_ALTAR_REMOVE, "entity.item_frame.remove_item", "block.ominous_altar.remove");
        addVanillaSound(PoSoundEvents.BLOCK_OMINOUS_ALTAR_COMPLETE, "entity.firework_rocket.blast", "block.ominous_altar.complete");
        addVanillaSound(PoSoundEvents.BLOCK_PEDESTAL_INSERT, "entity.item_frame.add_item", "block.pedestal.insert");
        addVanillaSound(PoSoundEvents.BLOCK_PEDESTAL_REMOVE, "entity.item_frame.remove_item", "block.pedestal.remove");
        addVanillaSound(PoSoundEvents.BLOCK_COMPOOPER_PROCESS, "entity.firework_rocket.blast", "block.compooper.process");
        addVanillaSound(PoSoundEvents.BLOCK_COMPOOPER_BREW, "block.brewing_stand.brew", "block.compooper.brew");
        addVanillaSound(PoSoundEvents.BLOCK_CHILI_VINES_PICK, "block.cave_vines.pick_berries", "block.chili_vines.pick");
        addVanillaSound(PoSoundEvents.BLOCK_ROUNDWORM_VINES_PICK, "block.cave_vines.pick_berries", "block.roundworm_vines.pick");
        addVanillaSound(PoSoundEvents.BLOCK_POOP_CAKE_ADD_CANDLE, "block.cake.add_candle", "block.poop_cake.add_candle");
        addVanillaSound(PoSoundEvents.BLOCK_GLASS_JAR_FILL, "item.bucket.fill", "block.glass_jar.fill");
        addVanillaSound(PoSoundEvents.BLOCK_GLASS_JAR_EMPTY, "item.bucket.empty", "block.glass_jar.empty");
        addVanillaSound(PoSoundEvents.ITEM_TOILET_PLUG_DEPLOY, "entity.item_frame.remove_item", "item.toilet_plug.deploy");
        addVanillaSound(PoSoundEvents.ITEM_GACHAPON_THROW, "entity.egg.throw", "item.gachapon.throw");
        addVanillaSound(PoSoundEvents.ITEM_SAPLING_POOP_BALL_GROW, "entity.chicken.egg", "item.sapling_poop_ball.grow");
        addVanillaSound(PoSoundEvents.ITEM_TOTEM_OF_UNPOOPING_USE, "item.totem.use", "item.totem_of_unpooping.use");
        addVanillaSound(PoSoundEvents.ITEM_OMEN_ARMOR_EQUIP, "item.armor.equip_netherite", "item.omen_armor.equip");
        addVanillaSound(PoSoundEvents.ITEM_SNAIL_SHELL_EQUIP, "item.armor.equip_turtle", "item.snail_shell.equip");
        addVanillaSound(PoSoundEvents.ENTITY_FLY_EGG, "entity.chicken.egg", "entity.fly.egg");
        addVanillaSound(PoSoundEvents.ENTITY_GACHAPON_OPEN, "entity.chicken.egg", "entity.gachapon.open");
        addVanillaSound(PoSoundEvents.BLOCK_GLASS_JAR_FILL_LAVA, "item.bucket.fill_lava", "block.glass_jar.fill");
        addVanillaSound(PoSoundEvents.BLOCK_GLASS_JAR_EMPTY_LAVA, "item.bucket.empty_lava", "block.glass_jar.empty");
        addVanillaSound(PoSoundEvents.BLOCK_ARCADE_NOTE, "block.note_block.bit", "game.point");
        addVanillaSound(PoSoundEvents.GAME_ROUNDWORM_BUMP, "entity.slime.squish", "game.swing");
        addVanillaSound(PoSoundEvents.BLOCK_ARCADE_REWARD, "block.dispenser.dispense", "block.arcade.reward");
        addVanillaSound(PoSoundEvents.BLOCK_GACHA_MACHINE_DISPENSE, "block.dispenser.dispense", "block.gacha_machine.dispense");
        addVanillaSound(PoSoundEvents.GAME_PONG_BOUNCE, "block.bone_block.break", "game.swing");

        add(PoSoundEvents.BLOCK_FLY_BARREL_WORK, definition()
                .subtitle("subtitle.poopsky.fly_barrel.work")
                .with(
                        sound(mcloc("block.beehive.work"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_BREEDING_CHEST_WORK, definition()
                .subtitle("subtitle.poopsky.breeding_chest.work")
                .with(
                        sound(mcloc("block.beehive.work"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_TOILET_LAVA_EMPTY, definition()
                .subtitle("subtitle.poopsky.block.toilet.lava_empty")
                .with(
                        sound(mcloc("item.bucket.empty_lava"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.BLOCK_MAGGOTS_CHUNK_LOADER_ACTIVATE, definition()
                .subtitle("subtitle.poopsky.block.maggots_chunk_loader.activate")
                .with(sound(mcloc("block.beacon.activate"), SoundDefinition.SoundType.EVENT)));

        add(PoSoundEvents.BLOCK_MAGGOTS_CHUNK_LOADER_AMBIENT, definition()
                .subtitle("subtitle.poopsky.block.maggots_chunk_loader.ambient")
                .with(sound(mcloc("block.beacon.ambient"), SoundDefinition.SoundType.EVENT)));

        add(PoSoundEvents.BLOCK_MAGGOTS_CHUNK_LOADER_DEACTIVATE, definition()
                .subtitle("subtitle.poopsky.block.maggots_chunk_loader.deactivate")
                .with(sound(mcloc("block.beacon.deactivate"), SoundDefinition.SoundType.EVENT)));

        add(PoSoundEvents.ENTITY_VILLAGER_WORK_COMPOOPER, definition()
                .subtitle("subtitle.poopsky.villager.work_compooper")
                .with(
                        sound(PoopSky.loc("fart_1")),
                        sound(PoopSky.loc("fart_2")),
                        sound(PoopSky.loc("fart_1")).pitch(0.6),
                        sound(PoopSky.loc("fart_2")).pitch(1.4)
                ));

        add(PoSoundEvents.ENTITY_VILLAGER_WORK_TOILET, definition()
                .subtitle("subtitle.poopsky.villager.work_toilet")
                .with(
                        sound(mcloc("entity.generic.eat"), SoundDefinition.SoundType.EVENT),
                        sound(mcloc("entity.generic.drink"), SoundDefinition.SoundType.EVENT),
                        sound(mcloc("entity.player.burp"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_POOLIME_ATTACK, definition()
                .subtitle("subtitle.poopsky.poolime.attack")
                .with(
                        sound(mcloc("entity.slime.attack"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_POOLIME_DEATH, definition()
                .subtitle("subtitle.poopsky.poolime.death")
                .with(
                        sound(mcloc("entity.slime.death"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_POOLIME_DEATH_SMALL, definition()
                .subtitle("subtitle.poopsky.poolime.death")
                .with(
                        sound(mcloc("entity.slime.death_small"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_POOLIME_HURT, definition()
                .subtitle("subtitle.poopsky.poolime.hurt")
                .with(
                        sound(mcloc("entity.slime.hurt"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_POOLIME_HURT_SMALL, definition()
                .subtitle("subtitle.poopsky.poolime.hurt")
                .with(
                        sound(mcloc("entity.slime.hurt_small"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_POOLIME_JUMP, definition()
                .subtitle("subtitle.poopsky.poolime.squish")
                .with(
                        sound(mcloc("entity.slime.jump"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_POOLIME_JUMP_SMALL, definition()
                .subtitle("subtitle.poopsky.poolime.squish")
                .with(
                        sound(mcloc("entity.slime.jump_small"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_POOLIME_SQUISH, definition()
                .subtitle("subtitle.poopsky.poolime.squish")
                .with(
                        sound(mcloc("entity.slime.squish"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_POOLIME_SQUISH_SMALL, definition()
                .subtitle("subtitle.poopsky.poolime.squish")
                .with(
                        sound(mcloc("entity.slime.squish_small"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_POP_PRIMED, definition()
                .subtitle("subtitle.poopsky.pop.primed")
                .with(
                        sound(mcloc("entity.tnt.primed"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_FLY_AMBIENT, definition()
                .subtitle("subtitle.poopsky.fly.ambient")
                .with(
                        sound(mcloc("entity.bee.loop_aggressive"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_FLY_HURT, definition()
                .subtitle("subtitle.poopsky.fly.hurt")
                .with(
                        sound(mcloc("entity.bee.hurt"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_FLY_DEATH, definition()
                .subtitle("subtitle.poopsky.fly.death")
                .with(
                        sound(mcloc("entity.bee.death"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_FLY_CAPTURE, definition()
                .subtitle("subtitle.poopsky.fly.capture")
                .with(
                        sound(mcloc("block.beehive.exit"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ENTITY_SNAIL_HURT, definition()
                .subtitle("subtitle.poopsky.snail.hurt")
                .with(
                        sound(mcloc("mob/turtle/hurt1")),
                        sound(mcloc("mob/turtle/hurt2")),
                        sound(mcloc("mob/turtle/hurt3")),
                        sound(mcloc("mob/turtle/hurt4")),
                        sound(mcloc("mob/turtle/hurt5"))
                ));

        addVanillaSound(PoSoundEvents.ENTITY_DUNG_BEETLE_HURT, "entity.ocelot.hurt", "dung_beetle.hurt");
        addVanillaSound(PoSoundEvents.ENTITY_DUNG_BEETLE_DEATH, "entity.ocelot.death", "dung_beetle.death");

        add(PoSoundEvents.ITEM_JINKELA_USE, definition()
                .subtitle("subtitle.poopsky.item.jinkela.use")
                .with(
                        sound(mcloc("item.bone_meal.use"), SoundDefinition.SoundType.EVENT)
                ));

        add(PoSoundEvents.ITEM_TIME_BELL_OPEN, definition()
                .subtitle("subtitle.poopsky.item.time_bell.open")
                .with(sound(PoopSky.loc("the_world_open")).stream()));

        add(PoSoundEvents.ITEM_TIME_BELL_CLOSE, definition()
                .subtitle("subtitle.poopsky.item.time_bell.close")
                .with(sound(PoopSky.loc("the_world_close"))));

        add(PoSoundEvents.POOPSKY_INTRO, definition()
                .with(sound(PoopSky.loc("poopsky_intro"))));

        add(PoSoundEvents.THEME, definition()
                .with(sound(PoopSky.loc("disc/theme")).stream()));

        add(PoSoundEvents.LAWRENCE, definition()
                .with(sound(PoopSky.loc("disc/merry_christmas_mr_lawrence")).stream()));

        add(PoSoundEvents.LIGHT_DANCE, definition()
                .with(sound(PoopSky.loc("disc/light_dance")).stream()));

        add(PoSoundEvents.MOON_BOWL, definition()
                .with(sound(PoopSky.loc("disc/moon_bowl")).stream()));

        add(PoSoundEvents.POINT, definition()
                .subtitle("subtitle.poopsky.game.point")
                .with(sound(PoopSky.loc("game/point"))));
        add(PoSoundEvents.NEW_BEST, definition()
                .subtitle("subtitle.poopsky.game.new_best")
                .with(sound(PoopSky.loc("game/new_best"))));
        add(PoSoundEvents.GAME_OVER, definition()
                .subtitle("subtitle.poopsky.game.game_over")
                .with(sound(PoopSky.loc("game/game_over"))));
        add(PoSoundEvents.EXPLOSION, definition()
                .subtitle("subtitle.poopsky.game.explosion")
                .with(sound(PoopSky.loc("game/explosion"))));
        add(PoSoundEvents.SHOOT, definition()
                .subtitle("subtitle.poopsky.game.shoot")
                .with(sound(PoopSky.loc("game/shoot"))));
        add(PoSoundEvents.SWING, definition()
                .subtitle("subtitle.poopsky.game.swing")
                .with(sound(PoopSky.loc("game/swing"))));
    }

    private void addVanillaSound(Supplier<SoundEvent> event, String vanillaSound, String subtitle) {
        add(event, definition()
                .subtitle("subtitle.poopsky." + subtitle)
                .with(sound(mcloc(vanillaSound), SoundDefinition.SoundType.EVENT)));
    }

    public static ResourceLocation mcloc(String path) {
        return AbyssLib.mcloc(path);
    }
}
