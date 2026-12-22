package com.arcaneguilds.magic.kit;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Phase 4 Part 10: a sound palette per element, so every spell without its own hand-made sound stack
 * still sounds like its school. Specs use the SoundStacks layer syntax {@code event[@pitch][*volume][~delay]}
 * joined with {@code +}, built only from vanilla sound events (original mixes, no copied audio).
 * Pure data so unit tests and dedicated servers never load client classes.
 */
public final class ElementSounds {
    private ElementSounds() {}

    /** The four beats of one element: gathering, letting go, landing, and the guard a defensive spell raises. */
    public record Palette(String windup, String release, String impact, String guard, String far) {}

    public static final Map<String, Palette> PALETTES = new LinkedHashMap<>();

    private static void put(String element, String windup, String release, String impact, String guard, String far) {
        PALETTES.put(element, new Palette(windup, release, impact, guard, far));
    }

    static {
        put("fire", "block.fire.ambient@1.3*.55",
                "item.firecharge.use@1.1*.75+entity.blaze.shoot@1.25*.4",
                "entity.blaze.hurt@1.5*.35+block.fire.extinguish@1.6*.3",
                "block.fire.ambient@0.8*.7+item.firecharge.use@0.7*.5", "item.firecharge.use@0.55");
        put("water", "ambient.underwater.enter@1.3*.35",
                "entity.player.splash.high_speed@1.1*.6+item.bucket.empty@1.3*.45",
                "entity.generic.splash@1.0*.7+block.pointed_dripstone.drip_water@1.2*.8",
                "item.bucket.empty@0.8*.6+ambient.underwater.exit@1.2*.4", "entity.generic.splash@0.5");
        put("ice", "block.amethyst_block.resonate@1.4*.45",
                "block.glass.place@1.5*.6+block.amethyst_cluster.place@1.3*.7",
                "block.glass.break@1.3*.55+block.amethyst_block.hit@1.4*.6",
                "block.amethyst_cluster.place@0.9*.8+block.glass.place@1.1*.5", "block.glass.break@0.6");
        put("wind", "item.elytra.flying@1.5*.25",
                "entity.breeze.shoot@1.2*.55+entity.player.attack.sweep@1.5*.5",
                "entity.breeze.wind_burst@1.3*.55",
                "entity.breeze.wind_burst@0.8*.5+item.elytra.flying@1.2*.3", "entity.breeze.wind_burst@0.6");
        put("lightning", "entity.creeper.primed@2.0*.25",
                "entity.lightning_bolt.impact@1.7*.45+block.respawn_anchor.deplete@2.0*.35",
                "entity.lightning_bolt.impact@2.0*.4+block.copper_bulb.turn_on@1.6*.5",
                "block.respawn_anchor.charge@1.8*.5+entity.lightning_bolt.impact@2.0*.25",
                "entity.lightning_bolt.thunder@1.7");
        put("earth", "block.stone.hit@0.6*.6",
                "block.basalt.break@0.8*.7+block.pointed_dripstone.land@0.9*.6",
                "block.stone.break@0.7*.75+block.rooted_dirt.break@0.8*.5",
                "block.stone.place@0.6*.8+block.basalt.place@0.7*.6", "block.stone.break@0.5");
        put("iron", "block.chain.step@0.9*.6",
                "block.anvil.place@1.6*.35+block.chain.place@0.9*.6",
                "block.anvil.land@1.7*.3+entity.iron_golem.hurt@1.4*.35",
                "block.anvil.place@1.2*.45+item.armor.equip_iron@0.8*.8", "block.anvil.land@0.7");
        put("physical", "item.armor.equip_leather@1.2*.4",
                "entity.player.attack.sweep@1.2*.6+entity.player.attack.knockback@1.0*.45",
                "entity.player.attack.strong@1.0*.6",
                "item.shield.block@1.1*.55+item.armor.equip_chain@1.0*.6", "");
        put("dark", "block.respawn_anchor.charge@0.7*.4",
                "entity.wither.shoot@1.5*.3+block.sculk.spread@0.8*.7",
                "block.sculk_catalyst.bloom@1.2*.6+entity.vex.hurt@0.7*.35",
                "block.sculk.spread@0.6*.8+block.respawn_anchor.charge@0.6*.35", "entity.wither.shoot@0.6");
        put("light", "block.beacon.ambient@1.8*.45",
                "block.amethyst_block.chime@1.7*.8+block.beacon.power_select@1.8*.3",
                "block.amethyst_cluster.break@1.5*.5+block.beacon.activate@2.0*.25",
                "block.beacon.activate@1.6*.35+block.amethyst_block.chime@1.3*.7", "block.beacon.power_select@0.9");
        put("arcane", "block.enchantment_table.use@1.1*.55",
                "entity.illusioner.cast_spell@1.2*.5+block.amethyst_block.chime@1.1*.5",
                "block.amethyst_block.hit@1.2*.6+entity.evoker.cast_spell@1.5*.25",
                "block.enchantment_table.use@0.8*.6+block.amethyst_cluster.place@1.0*.5",
                "entity.illusioner.cast_spell@0.6");
        put("celestial", "block.bell.resonate@1.7*.25",
                "block.note_block.chime@1.4*.6+block.amethyst_block.chime@1.5*.6",
                "block.amethyst_cluster.hit@1.6*.55+block.note_block.bell@1.2*.4",
                "block.bell.use@1.5*.35+block.amethyst_block.resonate@1.3*.5", "block.bell.use@0.7");
        put("poison", "block.brewing_stand.brew@1.3*.4",
                "entity.slime.squish@1.2*.55+entity.llama.spit@0.9*.6",
                "block.slime_block.hit@1.1*.6+block.fire.extinguish@1.9*.25",
                "block.honey_block.slide@0.8*.6+entity.slime.squish@0.7*.4", "entity.llama.spit@0.5");
        put("time", "block.respawn_anchor.set_spawn@1.6*.35",
                "item.lodestone_compass.lock@1.3*.6+block.note_block.hat@0.7*.5",
                "block.amethyst_cluster.hit@0.7*.6+item.lodestone_compass.lock@0.8*.4",
                "block.respawn_anchor.set_spawn@1.2*.4+block.note_block.hat@0.6*.5~3", "block.respawn_anchor.set_spawn@0.6");
        put("spatial", "block.portal.ambient@1.8*.15",
                "entity.enderman.teleport@1.4*.45+entity.shulker.teleport@1.2*.4",
                "block.end_portal_frame.fill@1.2*.6+entity.shulker.teleport@1.6*.3",
                "block.end_portal_frame.fill@0.8*.6+block.portal.ambient@1.4*.15", "entity.enderman.teleport@0.6");
        put("speed", "item.elytra.flying@1.9*.2",
                "entity.player.attack.sweep@1.9*.55+entity.breeze.jump@1.5*.4",
                "entity.player.attack.crit@1.4*.55",
                "entity.breeze.jump@1.2*.45+item.elytra.flying@1.6*.25", "");
        put("gravity", "block.beacon.deactivate@0.6*.4",
                "block.respawn_anchor.deplete@0.6*.55+entity.warden.sonic_charge@1.4*.2",
                "block.anvil.land@0.5*.4+block.respawn_anchor.deplete@0.5*.4",
                "block.beacon.deactivate@0.5*.5+block.anvil.place@0.6*.3", "block.anvil.land@0.4");
        put("script", "item.book.page_turn@1.2*.7",
                "item.book.put@1.3*.6+block.enchantment_table.use@1.5*.35",
                "item.book.page_turn@0.8*.7+block.amethyst_block.hit@1.4*.45",
                "item.book.put@0.9*.7+item.book.page_turn@0.7*.6", "");
        put("sound", "block.note_block.bass@0.8*.5",
                "block.note_block.harp@1.2*.6+block.note_block.harp@1.5*.5~2+block.note_block.harp@1.8*.4~4",
                "block.note_block.bell@1.0*.55+block.note_block.basedrum@0.8*.5",
                "block.note_block.chime@1.0*.6+block.note_block.bass@0.7*.5", "block.note_block.bell@0.6");
    }

    /** Fallback palette for an unknown element or "none". */
    public static final Palette NEUTRAL = new Palette("block.enchantment_table.use@1.3*.35",
            "entity.illusioner.cast_spell@1.4*.4", "block.amethyst_block.hit@1.3*.5",
            "item.shield.block@1.2*.5", "");

    public static Palette palette(String element) {
        return element == null ? NEUTRAL : PALETTES.getOrDefault(element, NEUTRAL);
    }

    /** Beat names match SoundStacks.Beat. */
    public enum Beat { WINDUP, RELEASE, IMPACT, END, FAR }

    /** The layer spec one spell plays on a beat, shaped by how the spell reaches its targets. */
    public static String spec(String element, MoveShape shape, Beat beat) {
        var p = palette(element);
        boolean guard = shape != null && shape.defensive();
        return switch (beat) {
            case WINDUP -> p.windup();
            case RELEASE -> {
                if (guard) yield p.guard();
                if (shape == MoveShape.RAIN) yield p.release() + "+" + delayed(p.release(), 3, .6f);
                if (shape == MoveShape.SUMMON) yield p.release() + "+entity.evoker.prepare_summon@1.4*.3";
                if (shape == MoveShape.CONE || shape == MoveShape.BURST)
                    yield p.release() + "+entity.generic.explode@1.7*.18";
                yield p.release();
            }
            case IMPACT -> guard ? "" : p.impact();
            case END -> guard ? first(p.impact()) : "";
            case FAR -> shape == MoveShape.BURST || shape == MoveShape.CONE || shape == MoveShape.RAIN ? p.far() : "";
        };
    }

    /** The same layers, quieter and a few ticks later (a rain's second wave). */
    static String delayed(String spec, int ticks, float volume) {
        var out = new StringBuilder();
        for (String part : spec.split("\\+")) {
            if (part.isBlank()) continue;
            String base = part.replaceAll("~\\d+", "");
            float vol = 1;
            int star = base.indexOf('*');
            if (star >= 0) {
                int end = star + 1;
                while (end < base.length() && (Character.isDigit(base.charAt(end)) || base.charAt(end) == '.')) end++;
                vol = Float.parseFloat(base.substring(star + 1, end));
                base = base.substring(0, star) + base.substring(end);
            }
            if (!out.isEmpty()) out.append('+');
            out.append(base).append('*').append(String.format(java.util.Locale.ROOT, "%.2f", vol * volume))
                    .append('~').append(ticks);
        }
        return out.toString();
    }

    private static String first(String spec) {
        int plus = spec.indexOf('+');
        return plus < 0 ? spec : spec.substring(0, plus);
    }

    /** Every vanilla event id the palettes use, for the registry check. */
    public static java.util.Set<String> eventIds() {
        var out = new java.util.TreeSet<String>();
        var all = new java.util.ArrayList<Palette>(PALETTES.values());
        all.add(NEUTRAL);
        for (var p : all)
            for (String s : new String[] {p.windup(), p.release(), p.impact(), p.guard(), p.far(),
                    "entity.evoker.prepare_summon", "entity.generic.explode"})
                for (String part : s.split("\\+"))
                    if (!part.isBlank()) out.add(part.replaceAll("[@*~].*", "").trim());
        return out;
    }
}
