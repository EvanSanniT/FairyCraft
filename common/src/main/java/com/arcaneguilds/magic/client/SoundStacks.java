package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SoundCrowd;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Layered sound per move beat, played by each client from fx messages keyed by preset or move id.
 * Layer syntax: {@code event[@pitch][*volume][~delayTicks]}, joined with {@code +}.
 */
final class SoundStacks {
    private SoundStacks() {}

    enum Beat { WINDUP, RELEASE, IMPACT, END, FAR }

    record Layer(ResourceLocation sound, float pitch, float volume, int delay) {}

    private static final Map<String, Map<Beat, List<Layer>>> STACKS = new HashMap<>();
    static final List<Layer> HIT = parse("entity.player.attack.crit@1.3*.45");
    static final List<Layer> HEAVY = parse("entity.player.attack.strong@0.9*.7+entity.generic.explode@1.6*.25");
    static final List<Layer> MISS = parse("entity.player.attack.nodamage@0.75*.45+block.wool.break@0.6*.35");
    static final List<Layer> CLASH = parse("item.shield.block@1.4*.8+block.anvil.land@2.0*.3+block.amethyst_block.hit@1.2*.8");
    static final List<Layer> FIZZLE = parse("block.fire.extinguish@1.8*.3+block.redstone_torch.burnout@1.2*.4");
    static final List<Layer> BREAKFREE = parse("block.glass.break@1.4*.75+entity.breeze.wind_burst@1.4*.7");
    static final List<Layer> BREAKFREE_CRACK = parse("block.amethyst_cluster.hit@1.5*.6+block.glass.step@1.7*.45");
    static final List<Layer> RANK_UP = parse("ui.toast.challenge_complete@1.2*.75+block.amethyst_cluster.chime@1.4*.8+block.anvil.place@1.8*.3");

    private static void alias(String key, String source) {
        var beats = STACKS.get(source);
        if (beats != null) STACKS.putIfAbsent(key, beats);
    }

    /** Several moves, named without the mod id and split by spaces, that sound like {@code source}. */
    private static void aliases(String source, String moves) {
        for (String move : moves.split(" ")) alias("arcaneguilds:" + move, source);
    }

    private static void stack(String key, String windup, String release, String impact, String end, String far) {
        var beats = new EnumMap<Beat, List<Layer>>(Beat.class);
        beats.put(Beat.WINDUP, parse(windup));
        beats.put(Beat.RELEASE, parse(release));
        beats.put(Beat.IMPACT, parse(impact));
        beats.put(Beat.END, parse(end));
        beats.put(Beat.FAR, parse(far));
        STACKS.put(key, beats);
    }

    static {
        stack("arcaneguilds:ice_shield", "block.amethyst_block.resonate@1.2*.5",
                "block.amethyst_cluster.place*.9+block.glass.place@1.5*.6",
                "block.amethyst_block.hit", "block.glass.break@0.9*.9", "");
        stack("arcaneguilds:water_slicer", "ambient.underwater.enter*.4",
                "entity.player.splash.high_speed*.7+item.trident.riptide_1@1.4*.5",
                "entity.generic.splash*.8+block.pointed_dripstone.drip_water@1.2", "", "");
        stack("arcaneguilds:purple_rain", "block.fire.ambient@1.4*.6",
                "item.firecharge.use@1.3*.6+item.firecharge.use@1.1*.5~2+item.firecharge.use@1.4*.5~4",
                "entity.blaze.hurt@1.6*.4+block.fire.extinguish@1.8*.3", "", "item.firecharge.use@0.5");
        stack("arcaneguilds:storm_shred", "item.elytra.flying@1.6*.3",
                "entity.player.attack.sweep@1.7*.8+entity.breeze.wind_burst@1.2*.5",
                "entity.player.attack.strong*.6", "", "entity.breeze.wind_burst@0.6");
        stack("arcaneguilds:fire_dragons_wing_attack", "block.fire.ambient@1.3*.55+item.elytra.flying@1.2*.3",
                "item.firecharge.use@1.05*.85+entity.player.attack.sweep@0.85*.9+entity.blaze.shoot@1.2*.55",
                "entity.generic.explode@1.25*.55+entity.blaze.hurt@1.1*.45", "",
                "item.firecharge.use@0.6+entity.generic.explode@0.5");
        stack("arcaneguilds:tornado_shot", "block.tripwire.click_on@1.4*.5",
                "entity.firework_rocket.blast@1.4*.7+entity.breeze.shoot@1.2*.5",
                "entity.breeze.wind_burst@1.4*.6", "", "");
        stack("arcaneguilds:lightning_bolt", "entity.creeper.primed@2.0*.3",
                "entity.lightning_bolt.impact@1.6*.5+block.respawn_anchor.deplete@2.0*.4",
                "entity.lightning_bolt.impact@2.0*.5", "", "entity.lightning_bolt.thunder@1.6");
        stack("arcaneguilds:iron_rock_spikes", "block.stone.hit@0.6*.7",
                "block.pointed_dripstone.land*.9+block.stone.break@0.8*.9+block.basalt.break@0.7*.6~2",
                "block.stone.break@1.1*.6+entity.player.attack.strong@0.9*.5", "", "entity.generic.explode@0.5");
        stack("arcaneguilds:blumenblatt",
                "item.armor.equip_iron*.6+item.armor.equip_iron@1.2*.5~3+item.armor.equip_iron@1.4*.5~6",
                "entity.player.attack.sweep*.8+entity.player.attack.sweep@1.2*.7~2+item.trident.throw@1.4*.6",
                "entity.arrow.hit@1.2*.7+block.anvil.place@2.0*.25", "", "entity.player.attack.sweep@0.5");
        stack("arcaneguilds:thunderbolts_fate", "item.book.page_turn@1.2*.8+block.beacon.ambient@1.8*.4",
                "entity.lightning_bolt.thunder*.35+entity.lightning_bolt.impact*.7",
                "entity.lightning_bolt.impact@1.8*.5", "", "entity.lightning_bolt.thunder@1.2");
        stack("arcaneguilds:homing_shot", "block.tripwire.click_on@1.6*.5",
                "entity.firework_rocket.launch@1.4*.6+item.crossbow.shoot@1.3*.6",
                "entity.firework_rocket.blast@1.6*.5", "", "");
        stack("arcaneguilds:beast_arm", "entity.ravager.step*.8",
                "entity.ravager.roar@1.3*.5+item.armor.equip_iron@0.8*.6",
                "entity.iron_golem.attack@0.9*.8+entity.player.attack.strong@0.8*.6", "",
                "entity.generic.explode@0.6");
        stack("arcaneguilds:satan_soul", "entity.enderman.teleport@0.7*.5",
                "entity.wither.ambient@1.2*.4+block.respawn_anchor.charge@0.7*.6",
                "entity.wither.hurt@1.4*.4", "block.respawn_anchor.deplete@0.8*.6", "entity.wither.shoot@0.5");
        stack("arcaneguilds:ice_lance", "block.amethyst_block.resonate@1.2*.4",
                "block.amethyst_block.break@1.4*.7+entity.player.attack.sweep@1.6*.5",
                "block.glass.break@1.2*.6+block.powder_snow.break*.8", "", "");
        stack("arcaneguilds:water_lock", "ambient.underwater.enter*.35",
                "entity.player.splash@1.3*.7+block.bubble_column.upwards_ambient*.8",
                "entity.generic.splash*.7", "entity.generic.splash@1.2*.8+block.pointed_dripstone.drip_water", "");
        stack("arcaneguilds:purple_net", "block.fire.ambient@1.2*.6",
                "item.firecharge.use@0.8*.8+block.fire.ambient*1.0+block.fire.ambient@0.8*.6~6",
                "entity.blaze.hurt@1.6*.35", "block.fire.extinguish@1.4*.6", "item.firecharge.use@0.5");
        stack("arcaneguilds:storm_mail", "item.elytra.flying@1.4*.35",
                "entity.breeze.wind_burst@1.2*.6+item.elytra.flying@1.0*.4",
                "entity.breeze.deflect*.8", "entity.breeze.wind_burst@1.2*.6", "");
        stack("arcaneguilds:thunder_palace", "block.beacon.ambient@1.8*.6",
                "block.beacon.activate@1.9*.5+entity.lightning_bolt.thunder*.3~15+entity.lightning_bolt.impact*.8~15",
                "entity.lightning_bolt.impact@1.8*.5", "", "entity.lightning_bolt.thunder@1.2");
        stack("arcaneguilds:iron_rock_wall", "block.stone.hit@0.6*.6",
                "block.stone.place*.9+block.stone.place@0.8*.8~2+block.stone.place@0.7*.8~4+block.anvil.land@0.6*.25",
                "block.stone.hit@0.8*.7", "block.stone.break@0.7*.9+block.gravel.break@0.8*.6", "entity.generic.explode@0.5");
        stack("arcaneguilds:moon_flash", "item.armor.equip_iron@1.3*.5",
                "entity.player.attack.sweep@0.9*.9+item.trident.throw*.6",
                "entity.player.attack.crit*.8+block.anvil.place@2.0*.25", "", "entity.player.attack.sweep@0.5");
        stack("arcaneguilds:explosion_cards", "item.book.page_turn*.8+item.book.page_turn@1.2*.7~3+item.book.page_turn@1.4*.7~6",
                "item.firecharge.use*.8",
                "entity.generic.explode@1.5*.35+block.fire.extinguish@1.6*.3", "", "");
        stack("arcaneguilds:lizardman", "entity.turtle.shamble*.8",
                "item.armor.equip_turtle*.9+entity.ravager.roar@1.5*.35",
                "block.chain.hit*.8", "entity.turtle.egg_crack*.8", "");
        stack("arcaneguilds:soul_extinctor", "block.beacon.power_select@0.6*.6",
                "entity.wither.shoot@0.6*.8+entity.warden.sonic_boom@1.4*.4",
                "entity.generic.explode@1.4*.5+entity.wither.hurt@1.2*.4", "", "entity.warden.sonic_boom@0.7");
        stack("arcaneguilds:open_gate_leo", "block.bell.use@1.6*.7+block.amethyst_block.chime*.6",
                "entity.player.attack.crit*.8+entity.firework_rocket.twinkle*.6",
                "entity.iron_golem.attack@1.3*.7", "block.amethyst_block.chime@2.0*.5", "");
        stack("arcaneguilds:open_gate_aquarius", "block.bell.use*.7",
                "ambient.underwater.exit*.8+entity.player.splash.high_speed*.9",
                "entity.generic.splash*.8", "entity.generic.splash@1.2*.6", "entity.generic.splash@0.6");
        stack("arcaneguilds:solid_script_fire",
                "item.book.page_turn@1.8*.6+item.book.page_turn@1.8*.5~2+block.enchantment_table.use*.35",
                "item.firecharge.use*.8", "entity.blaze.shoot@1.4*.7", "", "");
        stack("arcaneguilds:solid_script_guard", "item.book.page_turn*.7+item.book.page_turn@1.2*.6~2",
                "block.glass.place@1.4*.8", "block.amethyst_block.hit*.7",
                "block.enchantment_table.use@0.6*.7", "");
        stack("arcaneguilds:dark_ecriture_pain", "item.trident.throw@1.6*.4+block.enchantment_table.use*.6",
                "entity.evoker.cast_spell@1.4*.6", "entity.evoker.cast_spell@1.6*.4",
                "block.fire.extinguish@1.8*.5", "");
        stack("arcaneguilds:dark_ecriture_reflection", "block.enchantment_table.use@1.6*.7",
                "entity.evoker.cast_spell@1.2*.5", "entity.shulker.shoot*.7+block.amethyst_block.hit@1.6*.8",
                "block.amethyst_block.chime@0.8*.6", "");
        stack("arcaneguilds:animal_soul_cat", "entity.cat.ambient@1.2*.6",
                "entity.player.attack.sweep@1.8*.7+entity.player.attack.sweep@1.9*.6~2+entity.player.attack.sweep@2.0*.6~4",
                "entity.cat.hiss*.45", "", "");
        stack("arcaneguilds:animal_soul_penguin", "entity.slime.jump@0.8*.7",
                "entity.generic.big_fall*.9+block.snow.break*.8~6",
                "block.snow.break*.7", "entity.slime.squish*.6", "");
        stack("arcaneguilds:line_formation", "block.wood.place@1.6*.7+block.wood.place@1.7*.6~2",
                "entity.vex.charge*.6+entity.player.attack.sweep@1.4*.7",
                "entity.vex.hurt@1.2*.6", "", "");
        stack("arcaneguilds:x_formation", "block.wood.hit*.6+entity.vex.ambient*.4",
                "block.wood.hit@1.3*.7", "block.chain.hit*.8", "entity.vex.ambient@1.4*.5", "");
        stack("arcaneguilds:ground_shattering_wave", "block.wood.place*.7+block.wood.place@1.1*.6~2",
                "block.respawn_anchor.charge*.6+block.portal.trigger@1.6*.3",
                "block.stone.break@0.8*.6", "block.fire.extinguish@0.8*.5", "");
        stack("arcaneguilds:sacred_song",
                "block.beacon.ambient*.5+block.beacon.ambient@1.3*.5~3+block.beacon.ambient@1.6*.5~6",
                "block.beacon.activate*.7+entity.warden.sonic_boom*.35",
                "entity.generic.explode@1.2*.6", "", "entity.generic.explode@0.6");
        stack("arcaneguilds:ice_eagle", "block.amethyst_block.resonate@1.3*.5",
                "entity.phantom.flap@1.6*.7+block.glass.place*.6",
                "block.glass.break@1.3*.6", "", "");
        stack("arcaneguilds:snow_dragon", "block.powder_snow.place*.7",
                "entity.ender_dragon.growl@1.8*.35+block.glass.step@1.4*.6",
                "block.glass.break@0.9*.8", "", "entity.ender_dragon.growl@0.7");
        stack("arcaneguilds:slice_kata", "block.respawn_anchor.ambient@0.6*.4",
                "entity.player.attack.sweep@0.7*.8+item.trident.hit*.7",
                "entity.player.attack.knockback*.8", "", "");
        stack("arcaneguilds:gravity_change", "block.beacon.ambient@0.5*.5",
                "block.anvil.land@0.5*.6+entity.warden.heartbeat*.5",
                "block.anvil.land@0.6*.5", "entity.breeze.wind_burst@0.6*.5", "block.anvil.land@0.4");
        stack("arcaneguilds:altairis", "block.beacon.power_select@1.4*.6+entity.firework_rocket.twinkle_far*.5",
                "entity.ender_eye.launch*.8", "entity.generic.explode@1.4*.6+block.amethyst_block.chime*.6",
                "", "");
        stack("arcaneguilds:grand_chariot", "block.beacon.ambient@1.4*.5+entity.firework_rocket.twinkle*.6",
                "block.amethyst_block.break*.7+entity.lightning_bolt.impact@1.4*.4~10",
                "entity.lightning_bolt.impact@1.8*.5", "", "entity.lightning_bolt.thunder@1.1");
        stack("arcaneguilds:falcon_heavenward", "item.elytra.flying@1.4*.45",
                "entity.player.attack.sweep@1.6*.75+entity.breeze.shoot@1.5*.55",
                "entity.player.attack.knockback@1.1*.8+entity.breeze.wind_burst@1.4*.4", "", "");
        stack("arcaneguilds:high_speed_rush", "entity.breeze.inhale@1.4*.4",
                "entity.breeze.wind_burst@1.4*.75+entity.player.attack.sweep@1.8*.6",
                "entity.player.attack.strong@1.1*.65", "", "entity.breeze.wind_burst@0.8");
        stack("arcaneguilds:direct_line", "block.amethyst_block.resonate@1.6*.4",
                "entity.enderman.teleport@1.4*.7+entity.player.attack.sweep@1.5*.6",
                "entity.player.attack.crit@1.4*.7+block.glass.hit@1.6*.4", "", "");
        stack("arcaneguilds:direct_line_rescue", "block.beacon.ambient@1.8*.35",
                "entity.enderman.teleport@1.6*.65+entity.shulker.teleport@1.4*.5",
                "block.amethyst_block.chime@1.4*.6", "", "");
        stack("arcaneguilds:giant_fist", "entity.iron_golem.step@0.7*.6+entity.ravager.step@0.8*.4",
                "entity.iron_golem.attack@0.75*.85+entity.player.attack.sweep@0.65*.6",
                "entity.generic.explode@0.9*.45+entity.player.attack.strong@0.7*.8", "", "entity.generic.explode@0.5");
        stack("arcaneguilds:giant_stomp", "entity.ravager.step@0.6*.7",
                "entity.generic.explode@0.7*.6+block.anvil.land@0.65*.5",
                "entity.iron_golem.damage@0.7*.75+block.stone.break@0.75*.6", "", "entity.generic.explode@0.6");
        stack("arcaneguilds:maguilty_sodom", "block.amethyst_block.chime@1.5*.5",
                "item.trident.throw@1.4*.75+entity.player.attack.sweep@1.4*.5",
                "entity.player.attack.crit@1.2*.6+block.glass.break@1.7*.35", "", "");
        stack("arcaneguilds:maguilty_rays", "block.amethyst_cluster.resonate@1.5*.55",
                "item.trident.throw@1.6*.6+item.trident.throw@1.8*.5~4+item.trident.throw@1.5*.5~8",
                "entity.arrow.hit@1.5*.6+block.amethyst_block.hit@1.6*.4", "", "item.trident.throw@0.6");
        // Step 2.15: the full-form and item spells got their own looks (own preset ids); until they get
        // their own sounds they keep the sound of the look they used to borrow.
        alias("arcaneguilds:trinity_sword", "arcaneguilds:moon_flash");
        alias("arcaneguilds:heavens_wheel_sword_storm", "arcaneguilds:ice_lance");
        alias("arcaneguilds:photon_slicer", "arcaneguilds:snow_dragon");
        alias("arcaneguilds:morning_star_light_burst", "arcaneguilds:giant_stomp");
        alias("arcaneguilds:target_lock", "arcaneguilds:homing_shot");
        alias("arcaneguilds:rifle_pierce_shot", "arcaneguilds:homing_shot");
        alias("arcaneguilds:revolvers_quick_draw", "arcaneguilds:homing_shot");
        alias("arcaneguilds:revolvers_ricochet", "arcaneguilds:homing_shot");
        alias("arcaneguilds:card_lovers", "arcaneguilds:water_lock");
        alias("arcaneguilds:card_summon_lightning", "arcaneguilds:thunder_palace");
        alias("arcaneguilds:card_storm", "arcaneguilds:explosion_cards");
        alias("arcaneguilds:regulus_impact", "arcaneguilds:open_gate_leo");
        alias("arcaneguilds:lion_brilliance", "arcaneguilds:giant_stomp");
        alias("arcaneguilds:wool_bomb", "arcaneguilds:thunder_palace");
        alias("arcaneguilds:wool_wall", "arcaneguilds:iron_rock_wall");
        alias("arcaneguilds:evil_spark", "arcaneguilds:thunder_palace");
        alias("arcaneguilds:darkness_wave", "arcaneguilds:snow_dragon");
        alias("arcaneguilds:demon_grip", "arcaneguilds:water_lock");
        alias("arcaneguilds:demon_blast", "arcaneguilds:thunderbolts_fate");
        alias("arcaneguilds:open_gate_taurus", "arcaneguilds:giant_stomp");
        alias("arcaneguilds:evil_explosion", "arcaneguilds:soul_extinctor");
        // Dec 12: Poison Dragon's own looks keep the sounds they had.
        alias("arcaneguilds:poison_mist", "arcaneguilds:thunderbolts_fate");
        alias("arcaneguilds:poison_scale_fangs", "arcaneguilds:storm_shred");
        alias("arcaneguilds:beast_soul_rampage", "arcaneguilds:giant_fist");
        stack("arcaneguilds:dragon_roar", "block.beacon.ambient@1.3*.45",
                "entity.ravager.roar@1.35*.7+entity.blaze.shoot@0.9*.45", "entity.generic.explode@1.25*.45", "", "");
        powerUpStack("dragon_force");
        powerUpStack("white_drive");
        powerUpStack("shadow_drive");
        powerUpStack("demonization");
        powerUpStack("god_slayer_state");
        dualModeStack("lightning_flame_mode");
        dualModeStack("iron_shadow_mode");
        dualModeStack("white_shadow_mode");
        layeredStack("crash", "crash");
        layeredStack("crash_wave", "crash");
        layeredStack("crash_fist", "crash");
        layeredStack("shatter_line", "crash");
        layeredStack("memory_copy", "memory_make");
        layeredStack("night_of_falling_stars", "memory_make");
        layeredStack("burning_earth_dance", "memory_make");
        layeredStack("frozen_earth_rendition", "memory_make");
        layeredStack("flash_forward", "arc_of_time");
        layeredStack("restore", "arc_of_time");
        layeredStack("luminous_minutes", "arc_of_time");
        layeredStack("second_origin_release", "arc_of_time");
        layeredStack("belcusas_the_golden_arm", "arc_of_embodiment");
        layeredStack("tower_of_dingir", "arc_of_embodiment");
        layeredStack("embodied_beast", "arc_of_embodiment");
        layeredStack("iron_maiden", "arc_of_embodiment");
        layeredStack("ice_devil_sword", "ice_devil");
        layeredStack("fire_god_jaws", "fire_god");
        layeredStack("fire_god_scythe", "fire_god");
        layeredStack("god_slayer_lane", "god_slayer");
        layeredStack("god_slayer_ball", "god_slayer");
        layeredStack("god_slayer_burst", "god_slayer");
        layeredStack("god_slayer_armour", "god_slayer");
        layeredStack("ice_devils_rage", "ice_devil");
        layeredStack("glittering_ice", "ice_devil");
        layeredStack("sky_gods_bellow", "god_slayer");
        layeredStack("lightning_gods_bellow", "god_slayer");
        layeredStack("fire_gods_bellow", "fire_god");
        layeredStack("fire_gods_kagutsuchi", "fire_god");
        alias("arcaneguilds:white_dragon_roar", "arcaneguilds:photon_slicer");
        alias("arcaneguilds:dragon_claw_strike", "arcaneguilds:giant_fist");
        stack("arcaneguilds:iron_dragon_scales", "item.armor.equip_chain@1.4*.65",
                "item.armor.equip_iron@0.8*.9+block.chain.place@0.8*.45", "block.anvil.hit@1.5*.45",
                "block.chain.break@1.15*.45", "");
        alias("arcaneguilds:beast_soul_roar", "arcaneguilds:giant_stomp");
        alias("arcaneguilds:gravity_meteor", "arcaneguilds:giant_stomp");
        alias("arcaneguilds:stink_flame", "arcaneguilds:purple_net");
        alias("arcaneguilds:beast_soul_iron_hide", "arcaneguilds:giant_stomp");
        alias("arcaneguilds:beast_soul_charge", "arcaneguilds:high_speed_rush");
        alias("arcaneguilds:dark_ecriture_darkness_full", "arcaneguilds:satan_soul");
        alias("arcaneguilds:dark_ecriture_death", "arcaneguilds:demon_grip");
        alias("arcaneguilds:dark_ecriture_destruction", "arcaneguilds:demon_blast");
        alias("arcaneguilds:dark_ecriture_absolute_shadow", "arcaneguilds:iron_dragon_scales");
        alias("arcaneguilds:dark_ecriture_doom", "arcaneguilds:dark_ecriture_pain");
        alias("arcaneguilds:astral_body_full", "arcaneguilds:grand_chariot");
        alias("arcaneguilds:heavenly_body_jiu_leixing", "arcaneguilds:lightning_bolt");
        alias("arcaneguilds:heavenly_body_sema", "arcaneguilds:grand_chariot");
        alias("arcaneguilds:heavenly_body_abyss_break", "arcaneguilds:darkness_wave");
        alias("arcaneguilds:heavenly_body_bind_snake", "arcaneguilds:demon_grip");
        alias("arcaneguilds:dodge_dash", "arcaneguilds:high_speed_rush");
        alias("arcaneguilds:dodge_blink", "arcaneguilds:direct_line_rescue");
        alias("arcaneguilds:dodge_slide", "arcaneguilds:ice_lance");
        alias("arcaneguilds:dodge_glide", "arcaneguilds:storm_shred");
        alias("arcaneguilds:dodge_back", "arcaneguilds:high_speed_rush");
        for (var spec : com.arcaneguilds.magic.client.fx.CelestialKeyShapes.SPECS.values()) {
            String target = switch (spec.mode()) {
                case "wave", "spiral" -> "arcaneguilds:open_gate_aquarius";
                case "guard", "wall" -> "arcaneguilds:dark_ecriture_reflection";
                case "burst" -> "arcaneguilds:lion_brilliance";
                case "rain", "volley" -> "arcaneguilds:maguilty_rays";
                case "lane" -> "arcaneguilds:photon_slicer";
                case "bind" -> "arcaneguilds:water_lock";
                default -> "arcaneguilds:regulus_impact";
            };
            alias(spec.id(), target);
        }
        // Step 4.17: keep sound stacks tailored for the newly un-shared presets.
        alias("arcaneguilds:fire_blast", "arcaneguilds:purple_rain");
        alias("arcaneguilds:blue_fire", "arcaneguilds:ice_lance");
        alias("arcaneguilds:talus", "arcaneguilds:iron_rock_spikes");
        alias("arcaneguilds:sky_dragons_wing_attack", "arcaneguilds:storm_shred");
        alias("arcaneguilds:sky_dragons_claw", "arcaneguilds:storm_shred");
        alias("arcaneguilds:vernier", "arcaneguilds:storm_mail");
        alias("arcaneguilds:troia", "arcaneguilds:storm_mail");
        alias("arcaneguilds:wind_edge", "arcaneguilds:storm_shred");
        alias("arcaneguilds:maguilty_lash", "arcaneguilds:storm_shred");
        alias("arcaneguilds:the_prayers_fountain", "arcaneguilds:water_lock");
        alias("arcaneguilds:mist_veil", "arcaneguilds:purple_net");
        alias("arcaneguilds:giant_palm", "arcaneguilds:giant_fist");
        alias("arcaneguilds:giant_grip", "arcaneguilds:giant_fist");
        alias("arcaneguilds:rock_avalanche", "arcaneguilds:iron_rock_spikes");
        alias("arcaneguilds:beast_arm_bear", "arcaneguilds:beast_arm");
        alias("arcaneguilds:beast_takeover", "arcaneguilds:beast_arm");
        alias("arcaneguilds:animal_soul_takeover", "arcaneguilds:high_speed_rush");
        alias("arcaneguilds:demon_takeover", "arcaneguilds:satan_soul");
        alias("arcaneguilds:bat_full_swarm", "arcaneguilds:tornado_shot");
        alias("arcaneguilds:alegria_full_carnival", "arcaneguilds:satan_soul");
        alias("arcaneguilds:lightning_flame_brilliant", "arcaneguilds:dragon_roar");
        alias("arcaneguilds:flight_kata", "arcaneguilds:direct_line");
        alias("arcaneguilds:animal_soul_rabbit", "arcaneguilds:high_speed_rush");
        alias("arcaneguilds:water_cane", "arcaneguilds:water_slicer");
        alias("arcaneguilds:water_nebula", "arcaneguilds:water_lock");
        alias("arcaneguilds:magic_wind_palm", "arcaneguilds:storm_shred");
        alias("arcaneguilds:storm_bringer", "arcaneguilds:tornado_shot");
        alias("arcaneguilds:lightning_magic_chain_bolt", "arcaneguilds:lightning_bolt");
        alias("arcaneguilds:lightning_body", "arcaneguilds:lightning_bolt");
        alias("arcaneguilds:holy_ray", "arcaneguilds:maguilty_rays");
        alias("arcaneguilds:holy_nova", "arcaneguilds:lion_brilliance");
        alias("arcaneguilds:meteor", "arcaneguilds:high_speed_rush");
        alias("arcaneguilds:pleiades", "arcaneguilds:maguilty_rays");
        alias("arcaneguilds:dark_ecriture_wings", "arcaneguilds:storm_mail");
        alias("arcaneguilds:dark_ecriture_fear", "arcaneguilds:dark_ecriture_pain");
        alias("arcaneguilds:ice_devils_zeroth_destruction_fist", "arcaneguilds:ice_lance");
        alias("arcaneguilds:high_speed_kick_barrage", "arcaneguilds:high_speed_rush");
        alias("arcaneguilds:high_speed_afterimage", "arcaneguilds:high_speed_rush");
        alias("arcaneguilds:direct_line_recall", "arcaneguilds:direct_line_rescue");
        alias("arcaneguilds:direct_line_drop", "arcaneguilds:direct_line");
        alias("arcaneguilds:shadow_dragons_slash", "arcaneguilds:trinity_sword");
        alias("arcaneguilds:waxwing_flash", "arcaneguilds:dark_ecriture_pain");
        alias("arcaneguilds:spark_shot", "arcaneguilds:thunderbolts_fate");
        alias("arcaneguilds:paralyze_bullet", "arcaneguilds:homing_shot");
        alias("arcaneguilds:human_possession", "arcaneguilds:water_lock");
        alias("arcaneguilds:victory_formation", "arcaneguilds:line_formation");
        // Part 7: these Requip spells got their own look id; they keep the sound they had.
        alias("arcaneguilds:black_wing_moon_flash", "arcaneguilds:moon_flash");
        alias("arcaneguilds:heavens_wheel_blumenblatt", "arcaneguilds:blumenblatt");
        alias("arcaneguilds:parry_step", "arcaneguilds:dodge_dash");
        alias("arcaneguilds:speed_armor_evade", "arcaneguilds:dodge_dash");
        alias("arcaneguilds:heavens_wheel_pentagram_sword", "arcaneguilds:blumenblatt");
        alias("arcaneguilds:heavens_wheel_circle_sword", "arcaneguilds:blumenblatt");

        // Phase 4 Part 7: Slayer spells that got their own look keep the sound they had.
        // Power balance step B4: the 18 spells Slayers can't eat keep the sound of the spell they first looked like.
        alias("arcaneguilds:pool_c_gale_shrapnel", "arcaneguilds:pool_b_gravel_bolt");
        alias("arcaneguilds:pool_c_pressure_drop", "arcaneguilds:pool_b_giant_basin_slam");
        alias("arcaneguilds:pool_c_tailwind_kick", "arcaneguilds:capricorn_goat_kick");
        alias("arcaneguilds:pool_c_cinder_shrapnel", "arcaneguilds:vulcan_boulder_toss");
        alias("arcaneguilds:pool_c_smokescreen_kick", "arcaneguilds:deer_full_hoof_kick");
        alias("arcaneguilds:pool_c_ashfall", "arcaneguilds:gargoyle_full_rubble_storm");
        alias("arcaneguilds:pool_c_thunder_drum", "arcaneguilds:vulcan_full_thunder_clap");
        alias("arcaneguilds:pool_c_magnet_toss", "arcaneguilds:gorilla_full_rock_hurl");
        alias("arcaneguilds:pool_c_static_palm", "arcaneguilds:item_titan_titan_knuckle");
        alias("arcaneguilds:pool_c_bare_knuckle_rush", "arcaneguilds:gorilla_full_knuckle_rush");
        alias("arcaneguilds:pool_c_cold_shoulder", "arcaneguilds:goat_full_ram_charge");
        alias("arcaneguilds:pool_c_permafrost_stomp", "arcaneguilds:rhino_full_quake_stomp");
        alias("arcaneguilds:pool_c_rapier_lunge", "arcaneguilds:pool_p8_requip_estoc");
        alias("arcaneguilds:pool_c_jutsu_shiki_weight", "arcaneguilds:pool_b_jutsu_shiki_binding_clause");
        alias("arcaneguilds:pool_c_winged_dive", "arcaneguilds:falcon_heavenward");
        alias("arcaneguilds:pool_c_totem_crash", "arcaneguilds:forest_vulcan_full_timber_fall");
        alias("arcaneguilds:pool_c_doll_pile_up", "arcaneguilds:forest_vulcan_tree_slam");
        alias("arcaneguilds:pool_c_splinter_volley", "arcaneguilds:squirrel_full_acorn_storm");
        aliases("arcaneguilds:burning_earth_dance", "milky_way shadow_dragons_eclipse");
        aliases("arcaneguilds:crash_fist", "fire_dragons_flame_elbow fire_gods_pyre_guard iron_dragons_hard_fist megaton_red_lightning "
                + "poison_dragons_jaw shadow_dragons_grasp sky_gods_healing_wind white_dragons_holy_lance");
        aliases("arcaneguilds:direct_line_rescue", "shadow_dragons_shade_wall shadow_step");
        aliases("arcaneguilds:dragon_claw_strike", "poison_dragons_twin_fang white_shadow_dragons_dusk_fang");
        aliases("arcaneguilds:dragon_fist", "arms fire_gods_black_spiral ice_devils_black_ice_lance iron_dragons_drill "
                + "lightning_dragons_iron_hammer lightning_dragons_jaw lightning_gods_dark_arc "
                + "shadow_dragons_umbra_dive sky_gods_wind_lance white_dragons_dawn_dive");
        aliases("arcaneguilds:dragon_roar", "fire_gods_funeral_pyre iron_dragons_scrap_rain lightning_gods_judgment "
                + "shadow_dragons_hollow_roar white_shadow_dragons_rough_silk");
        aliases("arcaneguilds:fire_dragons_wing_attack", "lightning_gods_thunder_rain");
        aliases("arcaneguilds:fire_god_scythe", "fire_gods_black_claw iron_dragons_lance_demon_logs lightning_dragons_thunder_claw "
                + "sky_gods_feather white_dragons_holy_breath");
        aliases("arcaneguilds:frozen_earth_rendition", "ice_devils_zeroth_spear");
        aliases("arcaneguilds:god_slayer_armour", "lightning_gods_static_ward");
        aliases("arcaneguilds:god_slayer_ball", "black_lightning_ball crimson_lotus_exploding_flame_blade leading_sky_arrow "
                + "lightning_gods_charged_particle_cannon poison_dragons_fang_thrust shadow_dragons_fang "
                + "sky_gods_spiral");
        aliases("arcaneguilds:god_slayer_burst", "fire_gods_ash_rain glittering_ice heavenly_gods_dance ice_devils_zeroth_destruction_bow "
                + "poison_dragons_venom_rain sky_gods_dark_breeze");
        aliases("arcaneguilds:god_slayer_lane", "black_lightning_cannon_120mm heavenly_gods_boreas");
        aliases("arcaneguilds:high_speed_rush", "fire_dragons_claw fire_gods_burning_fang lightning_flame_dragons_thunder_fist "
                + "lightning_gods_black_spear shadow_dragons_dark_claw white_dragons_halo");
        aliases("arcaneguilds:holy_nova", "poison_dragons_rot_burst sky_dragons_wave_wind sky_gods_storm_crown white_dragons_brilliance");
        aliases("arcaneguilds:ice_devils_zeroth_destruction_fist", "fire_gods_cinder_dive hidden_fire_form_crimson_lotus_phoenix_blade ice_devils_frost_fang "
                + "karma_demon_iron_god_sword lightning_gods_black_dive sky_gods_black_gale");
        aliases("arcaneguilds:iron_dragon_club", "iron_shadow_dragons_club");
        aliases("arcaneguilds:iron_dragon_scales", "fire_gods_ember_wall ice_devils_zeroth_wall iron_dragons_spike_wall "
                + "lightning_dragons_heavenward_halberd poison_dragons_toxic_wall white_dragons_radiant_wall");
        aliases("arcaneguilds:iron_maiden", "iron_dragons_chain");
        aliases("arcaneguilds:lightning_bolt", "raging_bolt");
        aliases("arcaneguilds:lion_brilliance", "white_shadow_dragons_eclipse_burst");
        aliases("arcaneguilds:luminous_minutes", "ice_devils_cold_grip");
        aliases("arcaneguilds:photon_slicer", "fire_dragons_freestyle iron_dragons_lance iron_dragons_sword iron_shadow_dragons_shade_lance "
                + "lightning_dragons_static_guard");
        aliases("arcaneguilds:poison_mist", "lightning_dragons_storm_field poison_dragons_twin_wings");
        aliases("arcaneguilds:poison_scale_fangs", "poison_dragons_spiral_jaw shadow_dragons_night_rain");
        aliases("arcaneguilds:shatter_line", "ice_devils_frozen_field roaring_thunder shattering_light_sky_drill");
        aliases("arcaneguilds:storm_mail", "god_slayer_heal sky_gods_tempest_wall");
        aliases("arcaneguilds:thunder_palace", "lightning_flame_dragons_crimson_bolt_dive");
        aliases("arcaneguilds:trinity_sword", "iron_shadow_dragons_sinking_blade");
        aliases("arcaneguilds:troia", "armor");
        aliases("arcaneguilds:waxwing_flash", "fire_dragons_grip_strike lightning_gods_storm_cage");
        aliases("arcaneguilds:white_dragon_roar", "ice_devils_rime_rain white_dragons_light_rain");

        // Animal Soul and Demon spells, the same way.
        aliases("arcaneguilds:dark_ecriture_fear", "demonic_chains");
        aliases("arcaneguilds:falcon_heavenward", "animal_soul_bird hell_lance");
        aliases("arcaneguilds:giant_fist", "animal_soul_burrow");
        aliases("arcaneguilds:human_possession", "satan_grip");
        aliases("arcaneguilds:lightning_body", "animal_soul_bird_dive");
        aliases("arcaneguilds:meteor", "animal_soul_fur_guard");
        aliases("arcaneguilds:mist_veil", "demon_wall");
        aliases("arcaneguilds:moon_flash", "animal_soul_feather_shot");
        aliases("arcaneguilds:rock_avalanche", "eclipse_dive");
        aliases("arcaneguilds:sacred_song", "dark_pulse");
        aliases("arcaneguilds:snow_dragon", "animal_soul_rabbit_kick darkness_stream");
        aliases("arcaneguilds:storm_bringer", "fox_impact");
        aliases("arcaneguilds:water_cane", "animal_soul_penguin_slide");

        // Celestial Spirit, Card and Guns spells, the same way.
        aliases("arcaneguilds:blue_fire", "sniper_shot");
        aliases("arcaneguilds:dark_ecriture_fear", "sleep_card");
        aliases("arcaneguilds:dark_ecriture_wings", "celestial_guard");
        aliases("arcaneguilds:giant_grip", "ricochet");
        aliases("arcaneguilds:gravity_meteor", "earth_wave");
        aliases("arcaneguilds:heavens_wheel_circle_sword", "star_shot");
        aliases("arcaneguilds:human_possession", "fleuve_detoiles card_magic_bind");
        aliases("arcaneguilds:lightning_body", "suns_strength smoke_round");
        aliases("arcaneguilds:mist_veil", "wool_shield card_magic_shield_card");
        aliases("arcaneguilds:moon_flash", "lucy_kick freeze_round");
        aliases("arcaneguilds:purple_rain", "wind_shot");
        aliases("arcaneguilds:snow_dragon", "card_magic_mirror_card");
        aliases("arcaneguilds:talus", "double_lucy_kick icicle");
        aliases("arcaneguilds:the_prayers_fountain", "random_throwing");
        aliases("arcaneguilds:wind_edge", "lucy_punch summoned_lightning rapid_fire");

        // The last twenty schools, the same way.
        aliases("arcaneguilds:beast_arm_bear", "rock_mountain");
        aliases("arcaneguilds:blue_fire", "boulder_throw bolt_spear solid_script_shine water_bubbles");
        aliases("arcaneguilds:burning_earth_dance", "crash_breaker");
        aliases("arcaneguilds:crash_fist", "arc_of_embodiment_golem_fist");
        aliases("arcaneguilds:dark_ecriture_fear", "sleep_magic anchor_kata thunder_snare link_snare solid_script_hole direct_line_blink_strike");
        aliases("arcaneguilds:dark_ecriture_pain", "sensory_link");
        aliases("arcaneguilds:dark_ecriture_wings", "totem_guard tailwind_veil");
        aliases("arcaneguilds:direct_line", "undrawn_long_sword_style_crawl_kata");
        aliases("arcaneguilds:dragon_fist", "jet_black_sword arc_of_time_decay memory_make_sword_of_frozen_black_lightning");
        aliases("arcaneguilds:falcon_heavenward", "ice_make_super_freeze_arrow dark_ecriture_slow direct_line_escape");
        aliases("arcaneguilds:fire_god_scythe", "memory_make_shrine_of_turbulent_fang");
        aliases("arcaneguilds:giant_fist", "ember_whip rise_kata high_speed_shock_step ice_make_cold_excalibur");
        aliases("arcaneguilds:giant_grip", "fire_pillar ice_make_battle_axe jutsu_shiki spirit_lance solid_script_bullet");
        aliases("arcaneguilds:giant_palm", "staff_volley high_speed_relay_rush doll_volley giant_knuckle_rain");
        aliases("arcaneguilds:god_slayer_ball", "arc_of_embodiment_labyrinth memory_make_line_of_ancient_master_swordsmen");
        aliases("arcaneguilds:god_slayer_burst", "last_ages crash_fracture_field");
        aliases("arcaneguilds:gravity_meteor", "purple_fog strength_kata high_speed_whirlwind_kick maguilty_rain");
        aliases("arcaneguilds:heavens_wheel_circle_sword", "iron_rock_powder_explosion giant_ground_pound");
        aliases("arcaneguilds:heavens_wheel_pentagram_sword", "direct_line_doorway");
        aliases("arcaneguilds:high_speed_kick_barrage", "high_speed_gale_strike");
        aliases("arcaneguilds:high_speed_rush", "ghosts_of_brittia");
        aliases("arcaneguilds:holy_nova", "crash_shatter_shot");
        aliases("arcaneguilds:human_possession", "quicksand_grip illusion_magic flame_coil bind_kata ice_make_prison rune_trap maguilty_chain solid_script_silent direct_line_swap cyclone_snare");
        aliases("arcaneguilds:ice_devils_zeroth_destruction_fist", "arc_of_time_stop");
        aliases("arcaneguilds:ice_lance", "seven_layered_seal ice_make_hammer iced_shell solid_script_thunder");
        aliases("arcaneguilds:iron_dragon_scales", "golden_shield memory_make_mirror_shield");
        aliases("arcaneguilds:iron_maiden", "arc_of_embodiment_chain_beast infinite_sphere");
        aliases("arcaneguilds:lightning_body", "solid_script_drill giant_pebble_flick sierra downdraft");
        aliases("arcaneguilds:lightning_magic_chain_bolt", "searing_brand maguilty_bloom");
        aliases("arcaneguilds:luminous_minutes", "memory_make_shadow_bind");
        aliases("arcaneguilds:magic_wind_palm", "heavy_draw static_net direct_line_pitfall giant_hammer_fist emera_baram");
        aliases("arcaneguilds:maguilty_lash", "gravity_well solid_script_water giant_shadow water_claw gale_lance");
        aliases("arcaneguilds:mist_veil", "iron_rock_wall_continuous_formation firewall_sweep arc_shield maguilty_ward giant_body_wall water_dome wind_barrier");
        aliases("arcaneguilds:moon_flash", "weightless_step heavenly_body_singularity high_speed_sonic_heel dark_ecriture_silence water_ray");
        aliases("arcaneguilds:photon_slicer", "pegasus_wings arc_of_time_age");
        aliases("arcaneguilds:pleiades", "high_speed_cross_dash maguilty_pulse direct_line_scatter tidal_sweep");
        aliases("arcaneguilds:poison_scale_fangs", "crash_collapse");
        aliases("arcaneguilds:purple_rain", "orange_fire thunder_crack giant_clap razor_gust");
        aliases("arcaneguilds:rock_avalanche", "dark_ecriture_suffering");
        aliases("arcaneguilds:sacred_song", "skyscraper");
        aliases("arcaneguilds:shatter_line", "crash_splinter memory_make_showering_ancient_wisdom");
        aliases("arcaneguilds:snow_dragon", "three_layered_magic_circle_mist_lance ice_make_ice_geyser soul_lantern");
        aliases("arcaneguilds:solid_script_fire", "solid_script_iron direct_line_ambush");
        aliases("arcaneguilds:spark_shot", "supreme_king_rock_crush");
        aliases("arcaneguilds:stink_flame", "heat_haze");
        aliases("arcaneguilds:storm_bringer", "sky_pillar high_speed_comet_drop");
        aliases("arcaneguilds:talus", "heavenly_body_star_lance figure_eyes");
        aliases("arcaneguilds:the_prayers_fountain", "heavenly_body_orbit");
        aliases("arcaneguilds:tornado_shot", "heavenly_body_eclipse solid_script_storm");
        aliases("arcaneguilds:victory_formation", "heavenly_body_corona baryon_formation");
        aliases("arcaneguilds:water_cane", "overcharge dark_ecriture_ruin");
        aliases("arcaneguilds:water_nebula", "ice_make_ice_impact water_cyclone");
        aliases("arcaneguilds:white_dragon_roar", "arc_of_time_slow_field");
        aliases("arcaneguilds:wind_edge", "heavenly_body_shooting_star crumble");
        // Part 7: Beast Soul spells that got their own look id keep the sound they had.
        for (String soul : List.of("badger", "bison", "boar", "croc", "forest_vulcan", "goat", "gorilla", "hyena",
                "jackal", "lynx", "rhino", "sand_beast", "vulcan", "weretiger", "wolf", "wyvern")) {
            alias("arcaneguilds:" + soul + "_full", "arcaneguilds:beast_takeover");
            alias("arcaneguilds:" + soul + "_partial", "arcaneguilds:beast_takeover");
        }
        alias("arcaneguilds:beast_soul_full", "arcaneguilds:beast_takeover");
        alias("arcaneguilds:beast_arm_iron_bull", "arcaneguilds:beast_takeover");
        alias("arcaneguilds:beast_soul_lizardman", "arcaneguilds:lizardman");
        alias("arcaneguilds:beast_arm_black_bull", "arcaneguilds:giant_fist");
        alias("arcaneguilds:beast_arm_stone_bull", "arcaneguilds:giant_fist");
        alias("arcaneguilds:beast_arm_claw", "arcaneguilds:wind_edge");
        alias("arcaneguilds:beast_pounce", "arcaneguilds:dodge_dash");
        alias("arcaneguilds:feral_vault", "arcaneguilds:dodge_back");
    }

    private static void dualModeStack(String id) {
        String sound = "arcaneguilds:" + id + ".";
        String action = switch (id) {
            case "lightning_flame_mode", "iron_shadow_mode" -> sound + "action*.6+" + sound + "action_accent*.42";
            default -> "";
        };
        stack("arcaneguilds:" + id, "", sound + "start*.72+" + sound + "start_accent*.48", action,
                sound + "end*.63+" + sound + "end_accent*.4", "");
    }

    private static void powerUpStack(String id) {
        String sound = "arcaneguilds:" + id + ".";
        stack("arcaneguilds:" + id, "", sound + "start*.7+" + sound + "start_accent*.48",
                "", sound + "end*.6+" + sound + "end_accent*.35", "");
    }

    private static void layeredStack(String preset, String palette) {
        String sound = "arcaneguilds:" + palette + ".";
        stack("arcaneguilds:" + preset, sound + "windup*.55+" + sound + "windup_accent*.25",
                sound + "release+" + sound + "release_accent*.4",
                sound + "impact+" + sound + "impact_accent*.35", "", "");
    }

    static List<Layer> parse(String spec) {
        var out = new ArrayList<Layer>();
        if (spec.isBlank()) return out;
        for (String part : spec.split("\\+")) {
            String id = part;
            float pitch = 1, volume = 1;
            int delay = 0;
            int cut = firstOf(id);
            String rest = cut < 0 ? "" : id.substring(cut);
            if (cut >= 0) id = id.substring(0, cut);
            for (String token : rest.split("(?=[@*~])")) {
                if (token.isEmpty()) continue;
                String value = token.substring(1);
                switch (token.charAt(0)) {
                    case '@' -> pitch = Float.parseFloat(value);
                    case '*' -> volume = Float.parseFloat(value);
                    case '~' -> delay = Integer.parseInt(value);
                    default -> throw new IllegalArgumentException(part);
                }
            }
            out.add(new Layer(ResourceLocation.parse(id.trim().toLowerCase(Locale.ROOT)), pitch, volume, delay));
        }
        return List.copyOf(out);
    }

    private static int firstOf(String s) {
        int best = -1;
        for (char c : new char[] {'@', '*', '~'}) {
            int i = s.indexOf(c);
            if (i >= 0 && (best < 0 || i < best)) best = i;
        }
        return best;
    }

    static List<Layer> of(MoveDef m, Beat beat) {
        if (m == null) return List.of();
        var beats = STACKS.get(m.id());
        if (beats == null && m.fx().hasPreset()) beats = STACKS.get(m.fx().preset());
        if (beats != null) return beats.getOrDefault(beat, List.of());
        return elementLayers(m, beat);
    }

    private static final Map<String, List<Layer>> ELEMENT_CACHE = new HashMap<>();

    /** Phase 4 Part 10: spells without a hand-made stack still sound like their element. */
    static List<Layer> elementLayers(MoveDef m, Beat beat) {
        String key = m.element() + "|" + m.shape() + "|" + beat;
        return ELEMENT_CACHE.computeIfAbsent(key, k -> parse(com.arcaneguilds.magic.kit.ElementSounds.spec(
                m.element(), m.shape(), com.arcaneguilds.magic.kit.ElementSounds.Beat.valueOf(beat.name()))));
    }

    private static final RandomSource RANDOM = RandomSource.create();
    private static final SoundCrowd CROWD = new SoundCrowd();

    /** From the player's body, not the camera, so third person hears its own casts at full volume. */
    private static double toListener(Minecraft mc, Vec3 at) {
        return mc.player == null ? 0 : mc.player.position().distanceTo(at);
    }

    static void play(MoveDef m, Beat beat, Vec3 at) {
        play(of(m, beat), at);
        if (beat == Beat.RELEASE) tail(m, at);
    }

    static void play(List<Layer> layers, Vec3 at) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || layers.isEmpty()) return;
        long now = mc.level.getGameTime();
        float crowd = CROWD.add(now, toListener(mc, at));
        for (Layer l : layers) {
            if (!CROWD.allow(now, l)) continue;
            float pitch = l.pitch * (0.92f + RANDOM.nextFloat() * 0.16f);
            var sound = new SimpleSoundInstance(l.sound, SoundSource.PLAYERS, l.volume * crowd, pitch, RANDOM, false, 0,
                    SoundInstance.Attenuation.LINEAR, at.x, at.y, at.z, false);
            if (l.delay > 0) mc.getSoundManager().playDelayed(sound, l.delay);
            else mc.getSoundManager().play(sound);
        }
    }

    static void tail(MoveDef m, Vec3 at) {
        var mc = Minecraft.getInstance();
        var layers = of(m, Beat.FAR);
        if (mc.level == null || layers.isEmpty()) return;
        double d = mc.gameRenderer.getMainCamera().getPosition().distanceTo(at);
        float volume = tailVolume(d) * CROWD.gain(mc.level.getGameTime(), toListener(mc, at));
        if (volume <= 0) return;
        for (Layer l : layers)
            mc.getSoundManager().play(new SimpleSoundInstance(l.sound, SoundSource.PLAYERS, volume * l.volume,
                    l.pitch * (0.95f + RANDOM.nextFloat() * 0.1f), RANDOM, false, 0, SoundInstance.Attenuation.NONE,
                    at.x, at.y, at.z, false));
    }

    static float tailVolume(double distance) {
        if (distance <= 16 || distance > 48) return 0;
        return (float) (.45 * (1 - (distance - 16) / 32));
    }
}
