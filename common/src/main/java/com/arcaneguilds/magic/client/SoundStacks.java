package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.Move;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Layered sound per move beat, played by each client from the fx messages it already gets (the
 * server plays no magic sounds). Phase 1 layers vanilla sound events with their own pitch, volume
 * and delay, with pitch randomised by up to 8% per play (style guide section 10). Big moves add a
 * quiet far-away tail heard from 16 to 48 blocks, where normal sounds have faded out.
 *
 * <p>Layer syntax: {@code event[@pitch][*volume][~delayTicks]}, joined with {@code +}.
 */
final class SoundStacks {
    private SoundStacks() {}

    enum Beat { WINDUP, RELEASE, IMPACT, END, FAR }

    record Layer(ResourceLocation sound, float pitch, float volume, int delay) {}

    private static final Map<Move, Map<Beat, List<Layer>>> STACKS = new EnumMap<>(Move.class);
    static final List<Layer> HIT = parse("entity.player.attack.crit@1.3*.45");
    static final List<Layer> HEAVY = parse("entity.player.attack.strong@0.9*.7+entity.generic.explode@1.6*.25");
    static final List<Layer> MISS = parse("entity.player.attack.nodamage@0.75*.45+block.wool.break@0.6*.35");
    static final List<Layer> CLASH = parse("item.shield.block@1.4*.8+block.anvil.land@2.0*.3+block.amethyst_block.hit@1.2*.8");
    static final List<Layer> FIZZLE = parse("block.fire.extinguish@1.8*.3+block.redstone_torch.burnout@1.2*.4");

    private static void stack(Move m, String windup, String release, String impact, String end, String far) {
        var beats = new EnumMap<Beat, List<Layer>>(Beat.class);
        beats.put(Beat.WINDUP, parse(windup));
        beats.put(Beat.RELEASE, parse(release));
        beats.put(Beat.IMPACT, parse(impact));
        beats.put(Beat.END, parse(end));
        beats.put(Beat.FAR, parse(far));
        STACKS.put(m, beats);
    }

    static {
        stack(Move.ICE_MAKE_SHIELD, "block.amethyst_block.resonate@1.2*.5",
                "block.amethyst_cluster.place*.9+block.glass.place@1.5*.6",
                "block.amethyst_block.hit", "block.glass.break@0.9*.9", "");
        stack(Move.WATER_SLICER, "ambient.underwater.enter*.4",
                "entity.player.splash.high_speed*.7+item.trident.riptide_1@1.4*.5",
                "entity.generic.splash*.8+block.pointed_dripstone.drip_water@1.2", "", "");
        stack(Move.PURPLE_RAIN, "block.fire.ambient@1.4*.6",
                "item.firecharge.use@1.3*.6+item.firecharge.use@1.1*.5~2+item.firecharge.use@1.4*.5~4",
                "entity.blaze.hurt@1.6*.4+block.fire.extinguish@1.8*.3", "", "item.firecharge.use@0.5");
        stack(Move.STORM_SHRED, "item.elytra.flying@1.6*.3",
                "entity.player.attack.sweep@1.7*.8+entity.breeze.wind_burst@1.2*.5",
                "entity.player.attack.strong*.6", "", "entity.breeze.wind_burst@0.6");
        stack(Move.TORNADO_SHOT, "block.tripwire.click_on@1.4*.5",
                "entity.firework_rocket.blast@1.4*.7+entity.breeze.shoot@1.2*.5",
                "entity.breeze.wind_burst@1.4*.6", "", "");
        stack(Move.YURI_LIGHTNING_MAGIC, "entity.creeper.primed@2.0*.3",
                "entity.lightning_bolt.impact@1.6*.5+block.respawn_anchor.deplete@2.0*.4",
                "entity.lightning_bolt.impact@2.0*.5", "", "entity.lightning_bolt.thunder@1.6");
        stack(Move.IRON_ROCK_SPIKES, "block.stone.hit@0.6*.7",
                "block.pointed_dripstone.land*.9+block.stone.break@0.8*.9+block.basalt.break@0.7*.6~2",
                "block.stone.break@1.1*.6+entity.player.attack.strong@0.9*.5", "", "entity.generic.explode@0.5");
        stack(Move.HEAVENS_WHEEL_BLUMENBLATT,
                "item.armor.equip_iron*.6+item.armor.equip_iron@1.2*.5~3+item.armor.equip_iron@1.4*.5~6",
                "entity.player.attack.sweep*.8+entity.player.attack.sweep@1.2*.7~2+item.trident.throw@1.4*.6",
                "entity.arrow.hit@1.2*.7+block.anvil.place@2.0*.25", "", "entity.player.attack.sweep@0.5");
        stack(Move.THUNDERBOLTS_FATE, "item.book.page_turn@1.2*.8+block.beacon.ambient@1.8*.4",
                "entity.lightning_bolt.thunder*.35+entity.lightning_bolt.impact*.7",
                "entity.lightning_bolt.impact@1.8*.5", "", "entity.lightning_bolt.thunder@1.2");
        stack(Move.HOMING_SHOT, "block.tripwire.click_on@1.6*.5",
                "entity.firework_rocket.launch@1.4*.6+item.crossbow.shoot@1.3*.6",
                "entity.firework_rocket.blast@1.6*.5", "", "");
        stack(Move.BEAST_ARM_IRON_BULL, "entity.ravager.step*.8",
                "entity.ravager.roar@1.3*.5+item.armor.equip_iron@0.8*.6",
                "entity.iron_golem.attack@0.9*.8+entity.player.attack.strong@0.8*.6", "",
                "entity.generic.explode@0.6");
        stack(Move.SATAN_SOUL, "entity.enderman.teleport@0.7*.5",
                "entity.wither.ambient@1.2*.4+block.respawn_anchor.charge@0.7*.6",
                "entity.wither.hurt@1.4*.4", "block.respawn_anchor.deplete@0.8*.6", "entity.wither.shoot@0.5");
        // Step 1.3 moves (vfx-specs.md sound lines, vanilla sounds only).
        stack(Move.ICE_MAKE_LANCE, "block.amethyst_block.resonate@1.2*.4",
                "block.amethyst_block.break@1.4*.7+entity.player.attack.sweep@1.6*.5",
                "block.glass.break@1.2*.6+block.powder_snow.break*.8", "", "");
        stack(Move.WATER_LOCK, "ambient.underwater.enter*.35",
                "entity.player.splash@1.3*.7+block.bubble_column.upwards_ambient*.8",
                "entity.generic.splash*.7", "entity.generic.splash@1.2*.8+block.pointed_dripstone.drip_water", "");
        stack(Move.PURPLE_NET, "block.fire.ambient@1.2*.6",
                "item.firecharge.use@0.8*.8+block.fire.ambient*1.0+block.fire.ambient@0.8*.6~6",
                "entity.blaze.hurt@1.6*.35", "block.fire.extinguish@1.4*.6", "item.firecharge.use@0.5");
        stack(Move.STORM_MAIL, "item.elytra.flying@1.4*.35",
                "entity.breeze.wind_burst@1.2*.6+item.elytra.flying@1.0*.4",
                "entity.breeze.deflect*.8", "entity.breeze.wind_burst@1.2*.6", "");
        stack(Move.THUNDER_PALACE, "block.beacon.ambient@1.8*.6",
                "block.beacon.activate@1.9*.5+entity.lightning_bolt.thunder*.3~15+entity.lightning_bolt.impact*.8~15",
                "entity.lightning_bolt.impact@1.8*.5", "", "entity.lightning_bolt.thunder@1.2");
        stack(Move.IRON_ROCK_WALL, "block.stone.hit@0.6*.6",
                "block.stone.place*.9+block.stone.place@0.8*.8~2+block.stone.place@0.7*.8~4+block.anvil.land@0.6*.25",
                "block.stone.hit@0.8*.7", "block.stone.break@0.7*.9+block.gravel.break@0.8*.6", "entity.generic.explode@0.5");
        stack(Move.BLACK_WING_MOON_FLASH, "item.armor.equip_iron@1.3*.5",
                "entity.player.attack.sweep@0.9*.9+item.trident.throw*.6",
                "entity.player.attack.crit*.8+block.anvil.place@2.0*.25", "", "entity.player.attack.sweep@0.5");
        stack(Move.EXPLOSION_CARDS, "item.book.page_turn*.8+item.book.page_turn@1.2*.7~3+item.book.page_turn@1.4*.7~6",
                "item.firecharge.use*.8",
                "entity.generic.explode@1.5*.35+block.fire.extinguish@1.6*.3", "", "");
        stack(Move.BEAST_SOUL_LIZARDMAN, "entity.turtle.shamble*.8",
                "item.armor.equip_turtle*.9+entity.ravager.roar@1.5*.35",
                "block.chain.hit*.8", "entity.turtle.egg_crack*.8", "");
        stack(Move.SOUL_EXTINCTOR, "block.beacon.power_select@0.6*.6",
                "entity.wither.shoot@0.6*.8+entity.warden.sonic_boom@1.4*.4",
                "entity.generic.explode@1.4*.5+entity.wither.hurt@1.2*.4", "", "entity.warden.sonic_boom@0.7");
        // Step 1.4 moves (vfx-specs.md sound lines, vanilla sounds only).
        stack(Move.OPEN_GATE_LEO, "block.bell.use@1.6*.7+block.amethyst_block.chime*.6",
                "entity.player.attack.crit*.8+entity.firework_rocket.twinkle*.6",
                "entity.iron_golem.attack@1.3*.7", "block.amethyst_block.chime@2.0*.5", "");
        stack(Move.OPEN_GATE_AQUARIUS, "block.bell.use*.7",
                "ambient.underwater.exit*.8+entity.player.splash.high_speed*.9",
                "entity.generic.splash*.8", "entity.generic.splash@1.2*.6", "entity.generic.splash@0.6");
        stack(Move.SOLID_SCRIPT_FIRE,
                "item.book.page_turn@1.8*.6+item.book.page_turn@1.8*.5~2+block.enchantment_table.use*.35",
                "item.firecharge.use*.8", "entity.blaze.shoot@1.4*.7", "", "");
        stack(Move.SOLID_SCRIPT_GUARD, "item.book.page_turn*.7+item.book.page_turn@1.2*.6~2",
                "block.glass.place@1.4*.8", "block.amethyst_block.hit*.7",
                "block.enchantment_table.use@0.6*.7", "");
        stack(Move.DARK_ECRITURE_PAIN, "item.trident.throw@1.6*.4+block.enchantment_table.use*.6",
                "entity.evoker.cast_spell@1.4*.6", "entity.evoker.cast_spell@1.6*.4",
                "block.fire.extinguish@1.8*.5", "");
        stack(Move.DARK_ECRITURE_REFLECTION, "block.enchantment_table.use@1.6*.7",
                "entity.evoker.cast_spell@1.2*.5", "entity.shulker.shoot*.7+block.amethyst_block.hit@1.6*.8",
                "block.amethyst_block.chime@0.8*.6", "");
        stack(Move.ANIMAL_SOUL_CAT, "entity.cat.ambient@1.2*.6",
                "entity.player.attack.sweep@1.8*.7+entity.player.attack.sweep@1.9*.6~2+entity.player.attack.sweep@2.0*.6~4",
                "entity.cat.hiss*.45", "", "");
        stack(Move.ANIMAL_SOUL_PENGUIN, "entity.slime.jump@0.8*.7",
                "entity.generic.big_fall*.9+block.snow.break*.8~6",
                "block.snow.break*.7", "entity.slime.squish*.6", "");
        stack(Move.LINE_FORMATION, "block.wood.place@1.6*.7+block.wood.place@1.7*.6~2",
                "entity.vex.charge*.6+entity.player.attack.sweep@1.4*.7",
                "entity.vex.hurt@1.2*.6", "", "");
        stack(Move.X_FORMATION, "block.wood.hit*.6+entity.vex.ambient*.4",
                "block.wood.hit@1.3*.7", "block.chain.hit*.8", "entity.vex.ambient@1.4*.5", "");
        stack(Move.GROUND_SHATTERING_WAVE, "block.wood.place*.7+block.wood.place@1.1*.6~2",
                "block.respawn_anchor.charge*.6+block.portal.trigger@1.6*.3",
                "block.stone.break@0.8*.6", "block.fire.extinguish@0.8*.5", "");
        stack(Move.FIVE_LAYERED_SACRED_SONG,
                "block.beacon.ambient*.5+block.beacon.ambient@1.3*.5~3+block.beacon.ambient@1.6*.5~6",
                "block.beacon.activate*.7+entity.warden.sonic_boom*.35",
                "entity.generic.explode@1.2*.6", "", "entity.generic.explode@0.6");
        stack(Move.ICE_MAKE_EAGLE, "block.amethyst_block.resonate@1.3*.5",
                "entity.phantom.flap@1.6*.7+block.glass.place*.6",
                "block.glass.break@1.3*.6", "", "");
        stack(Move.ICE_MAKE_SNOW_DRAGON, "block.powder_snow.place*.7",
                "entity.ender_dragon.growl@1.8*.35+block.glass.step@1.4*.6",
                "block.glass.break@0.9*.8", "", "entity.ender_dragon.growl@0.7");
        stack(Move.UNDRAWN_SLICE_KATA, "block.respawn_anchor.ambient@0.6*.4",
                "entity.player.attack.sweep@0.7*.8+item.trident.hit*.7",
                "entity.player.attack.knockback*.8", "", "");
        stack(Move.GRAVITY_CHANGE, "block.beacon.ambient@0.5*.5",
                "block.anvil.land@0.5*.6+entity.warden.heartbeat*.5",
                "block.anvil.land@0.6*.5", "entity.breeze.wind_burst@0.6*.5", "block.anvil.land@0.4");
        stack(Move.ALTAIRIS, "block.beacon.power_select@1.4*.6+entity.firework_rocket.twinkle_far*.5",
                "entity.ender_eye.launch*.8", "entity.generic.explode@1.4*.6+block.amethyst_block.chime*.6",
                "", "");
        stack(Move.GRAND_CHARIOT, "block.beacon.ambient@1.4*.5+entity.firework_rocket.twinkle*.6",
                "block.amethyst_block.break*.7+entity.lightning_bolt.impact@1.4*.4~10",
                "entity.lightning_bolt.impact@1.8*.5", "", "entity.lightning_bolt.thunder@1.1");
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
            out.add(new Layer(ResourceLocation.withDefaultNamespace(id.trim().toLowerCase(Locale.ROOT)), pitch, volume, delay));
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

    static List<Layer> of(Move m, Beat beat) {
        var beats = STACKS.get(m);
        return beats == null ? List.of() : beats.getOrDefault(beat, List.of());
    }

    private static final RandomSource RANDOM = RandomSource.create();

    static void play(Move m, Beat beat, Vec3 at) {
        play(of(m, beat), at);
        if (beat == Beat.RELEASE) tail(m, at);
    }

    /** Plays each layer at {@code at}, heard to 16 blocks like any vanilla sound. */
    static void play(List<Layer> layers, Vec3 at) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || layers.isEmpty()) return;
        for (Layer l : layers) {
            float pitch = l.pitch * (0.92f + RANDOM.nextFloat() * 0.16f);
            var sound = new SimpleSoundInstance(l.sound, SoundSource.PLAYERS, l.volume, pitch, RANDOM, false, 0,
                    SoundInstance.Attenuation.LINEAR, at.x, at.y, at.z, false);
            if (l.delay > 0) mc.getSoundManager().playDelayed(sound, l.delay);
            else mc.getSoundManager().play(sound);
        }
    }

    /** Far-away echo for big moves: only between 16 and 48 blocks, quieter with distance. */
    static void tail(Move m, Vec3 at) {
        var mc = Minecraft.getInstance();
        var layers = of(m, Beat.FAR);
        if (mc.level == null || layers.isEmpty()) return;
        double d = mc.gameRenderer.getMainCamera().getPosition().distanceTo(at);
        float volume = tailVolume(d);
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
