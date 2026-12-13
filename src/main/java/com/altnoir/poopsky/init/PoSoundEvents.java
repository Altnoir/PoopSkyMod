package com.altnoir.poopsky.init;

import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.util.entry.RegistryEntry;
import com.altnoir.poopsky.PoopSky;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.JukeboxSong;

public class PoSoundEvents {
    private static final Reginth REGISTRATE = PoopSky.registrate();

    public static final RegistryEntry<SoundEvent, SoundEvent> FART = registerSoundEvent("fart");
    public static final RegistryEntry<SoundEvent, SoundEvent> POOPSKY_INTRO = registerSoundEvent("poopsky_intro");

    public static final RegistryEntry<SoundEvent, SoundEvent> THEME = registerSoundEvent("theme");
    public static final ResourceKey<JukeboxSong> THEME_KEY = registerJukeboxSong("theme");
    public static final RegistryEntry<SoundEvent, SoundEvent> LAWRENCE = registerSoundEvent("lawrence");
    public static final ResourceKey<JukeboxSong> LAWRENCE_KEY = registerJukeboxSong("lawrence");
    public static final RegistryEntry<SoundEvent, SoundEvent> LIGHT_DANCE = registerSoundEvent("light_dance");
    public static final ResourceKey<JukeboxSong> LIGHT_DANCE_KEY = registerJukeboxSong("light_dance");
    public static final RegistryEntry<SoundEvent, SoundEvent> MOON_BOWL = registerSoundEvent("moon_bowl");
    public static final ResourceKey<JukeboxSong> MOON_BOWL_KEY = registerJukeboxSong("moon_bowl");

    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_POOP_BLOCK_SLIDE = registerSoundEvent("block.poop_block.slide");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_SALTPETER_CHIME = registerSoundEvent("block.saltpeter.chime");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_PIGSTY_CAPTURE = registerSoundEvent("block.pigsty.capture");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_COMPOOPER_MAGGOTS = registerSoundEvent("block.compooper.maggots");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_COMPOOPER_EMPTY = registerSoundEvent("block.compooper.empty");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_COMPOOPER_FILL = registerSoundEvent("block.compooper.fill");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_COMPOOPER_FILL_SUCCESS = registerSoundEvent("block.compooper.fill_success");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_COMPOOPER_READY = registerSoundEvent("block.compooper.ready");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_COMPOOPER_BUCKET_FILL = registerSoundEvent("block.compooper.bucket_fill");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_COMPOOPER_BUCKET_FILL_LAVA = registerSoundEvent("block.compooper.bucket_fill_lava");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_FLY_BARREL_OPEN = registerSoundEvent("block.fly_barrel.open");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_FLY_BARREL_CLOSE = registerSoundEvent("block.fly_barrel.close");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_FLY_BARREL_WORK = registerSoundEvent("block.fly_barrel.work");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_FLUSH_TOILET_OPEN = registerSoundEvent("block.flush_toilet.open");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_FLUSH_TOILET_CLOSE = registerSoundEvent("block.flush_toilet.close");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_FECES_INSERT = registerSoundEvent("block.feces.insert");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_FECES_INSERT_FAIL = registerSoundEvent("block.feces.insert_fail");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_ARCADE_CLICK = registerSoundEvent("block.arcade.click");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_ARCADE_REWARD_FAIL = registerSoundEvent("block.arcade.reward_fail");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_GACHA_MACHINE_CLICK = registerSoundEvent("block.gacha_machine.click");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_FLUSH_TOILET_FLUSH = registerSoundEvent("block.flush_toilet.flush");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_PORTABLE_TOILET_OPEN = registerSoundEvent("block.portable_toilet.open");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_PORTABLE_TOILET_CLOSE = registerSoundEvent("block.portable_toilet.close");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_OMINOUS_ALTAR_INSERT = registerSoundEvent("block.ominous_altar.insert");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_OMINOUS_ALTAR_REMOVE = registerSoundEvent("block.ominous_altar.remove");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_OMINOUS_ALTAR_COMPLETE = registerSoundEvent("block.ominous_altar.complete");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_PEDESTAL_INSERT = registerSoundEvent("block.pedestal.insert");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_PEDESTAL_REMOVE = registerSoundEvent("block.pedestal.remove");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_COMPOOPER_PROCESS = registerSoundEvent("block.compooper.process");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_COMPOOPER_BREW = registerSoundEvent("block.compooper.brew");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_CHILI_VINES_PICK = registerSoundEvent("block.chili_vines.pick");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_ROUNDWORM_VINES_PICK = registerSoundEvent("block.roundworm_vines.pick");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_POOP_CAKE_ADD_CANDLE = registerSoundEvent("block.poop_cake.add_candle");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_GLASS_JAR_FILL = registerSoundEvent("block.glass_jar.fill");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_GLASS_JAR_EMPTY = registerSoundEvent("block.glass_jar.empty");
    public static final RegistryEntry<SoundEvent, SoundEvent> ITEM_TOILET_PLUG_DEPLOY = registerSoundEvent("item.toilet_plug.deploy");
    public static final RegistryEntry<SoundEvent, SoundEvent> ITEM_GACHAPON_THROW = registerSoundEvent("item.gachapon.throw");
    public static final RegistryEntry<SoundEvent, SoundEvent> ITEM_SAPLING_POOP_BALL_GROW = registerSoundEvent("item.sapling_poop_ball.grow");
    public static final RegistryEntry<SoundEvent, SoundEvent> ITEM_TOTEM_OF_UNPOOPING_USE = registerSoundEvent("item.totem_of_unpooping.use");
    public static final RegistryEntry<SoundEvent, SoundEvent> ITEM_OMEN_ARMOR_EQUIP = registerSoundEvent("item.omen_armor.equip");
    public static final RegistryEntry<SoundEvent, SoundEvent> ITEM_SNAIL_SHELL_EQUIP = registerSoundEvent("item.snail_shell.equip");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_FLY_EGG = registerSoundEvent("entity.fly.egg");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_GACHAPON_OPEN = registerSoundEvent("entity.gachapon.open");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_GLASS_JAR_FILL_LAVA = registerSoundEvent("block.glass_jar.fill_lava");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_GLASS_JAR_EMPTY_LAVA = registerSoundEvent("block.glass_jar.empty_lava");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_ARCADE_NOTE = registerSoundEvent("block.arcade.note");
    public static final RegistryEntry<SoundEvent, SoundEvent> GAME_ROUNDWORM_BUMP = registerSoundEvent("game.roundworm_bump");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_ARCADE_REWARD = registerSoundEvent("block.arcade.reward");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_GACHA_MACHINE_DISPENSE = registerSoundEvent("block.gacha_machine.dispense");
    public static final RegistryEntry<SoundEvent, SoundEvent> GAME_PONG_BOUNCE = registerSoundEvent("game.pong_bounce");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_BREEDING_CHEST_WORK = registerSoundEvent("block.breeding_chest.work");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_TOILET_LAVA_EMPTY = registerSoundEvent("block.toilet.lava_empty");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_MAGGOTS_CHUNK_LOADER_ACTIVATE = registerSoundEvent("block.maggots_chunk_loader.activate");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_MAGGOTS_CHUNK_LOADER_AMBIENT = registerSoundEvent("block.maggots_chunk_loader.ambient");
    public static final RegistryEntry<SoundEvent, SoundEvent> BLOCK_MAGGOTS_CHUNK_LOADER_DEACTIVATE = registerSoundEvent("block.maggots_chunk_loader.deactivate");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_VILLAGER_WORK_COMPOOPER = registerSoundEvent("entity.villager.work_compooper");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_VILLAGER_WORK_TOILET = registerSoundEvent("entity.villager.work_toilet");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_POOLIME_ATTACK = registerSoundEvent("entity.poolime.attack");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_POOLIME_DEATH = registerSoundEvent("entity.poolime.death");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_POOLIME_DEATH_SMALL = registerSoundEvent("entity.poolime.death_small");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_POOLIME_HURT = registerSoundEvent("entity.poolime.hurt");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_POOLIME_HURT_SMALL = registerSoundEvent("entity.poolime.hurt_small");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_POOLIME_JUMP = registerSoundEvent("entity.poolime.jump");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_POOLIME_JUMP_SMALL = registerSoundEvent("entity.poolime.jump_small");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_POOLIME_SQUISH = registerSoundEvent("entity.poolime.squish");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_POOLIME_SQUISH_SMALL = registerSoundEvent("entity.poolime.squish_small");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_POOP_BALL_THROW = registerSoundEvent("entity.poop_ball.throw");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_POP_PRIMED = registerSoundEvent("entity.pop.primed");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_FLY_AMBIENT = registerSoundEvent("entity.fly.ambient");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_FLY_HURT = registerSoundEvent("entity.fly.hurt");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_FLY_DEATH = registerSoundEvent("entity.fly.death");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_FLY_CAPTURE = registerSoundEvent("entity.fly.capture");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_SNAIL_HURT = registerSoundEvent("entity.snail.hurt");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_DUNG_BEETLE_HURT = registerSoundEvent("entity.dung_beetle.hurt");
    public static final RegistryEntry<SoundEvent, SoundEvent> ENTITY_DUNG_BEETLE_DEATH = registerSoundEvent("entity.dung_beetle.death");

    public static final RegistryEntry<SoundEvent, SoundEvent> ITEM_TOILET_LINKER_BOOP = registerSoundEvent("item.toilet_linker.boop");
    public static final RegistryEntry<SoundEvent, SoundEvent> ITEM_TOILET_LINKER_SUCCESS = registerSoundEvent("item.toilet_linker.success");
    public static final RegistryEntry<SoundEvent, SoundEvent> ITEM_JINKELA_USE = registerSoundEvent("item.jinkela.use");
    public static final RegistryEntry<SoundEvent, SoundEvent> ITEM_TIME_BELL_OPEN = registerSoundEvent("item.time_bell.open");
    public static final RegistryEntry<SoundEvent, SoundEvent> ITEM_TIME_BELL_CLOSE = registerSoundEvent("item.time_bell.close");

    public static final RegistryEntry<SoundEvent, SoundEvent> POINT = registerSoundEvent("game.point");
    public static final RegistryEntry<SoundEvent, SoundEvent> NEW_BEST = registerSoundEvent("game.new_best");
    public static final RegistryEntry<SoundEvent, SoundEvent> GAME_OVER = registerSoundEvent("game.game_over");
    public static final RegistryEntry<SoundEvent, SoundEvent> EXPLOSION = registerSoundEvent("game.explosion");
    public static final RegistryEntry<SoundEvent, SoundEvent> SHOOT = registerSoundEvent("game.shoot");
    public static final RegistryEntry<SoundEvent, SoundEvent> SWING = registerSoundEvent("game.swing");

    private static RegistryEntry<SoundEvent, SoundEvent> registerSoundEvent(String name) {
        ResourceLocation id = PoopSky.loc(name);
        return REGISTRATE.simple(name, Registries.SOUND_EVENT, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static ResourceKey<JukeboxSong> registerJukeboxSong(String name) {
        ResourceLocation id = PoopSky.loc(name);
        return ResourceKey.create(Registries.JUKEBOX_SONG, id);
    }

    public static void register() {
    }
}
