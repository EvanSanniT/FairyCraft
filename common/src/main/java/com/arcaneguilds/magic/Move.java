package com.arcaneguilds.magic;

import java.util.Locale;

/** Built-in moves. Ranges: Evan asked for much longer reach on every spell (2026-12-07). */
public enum Move {
    // Slot 1 single-target, slot 2 AoE or defensive (step 1.2 kit rule). These numbers mirror the
    // move JSONs in data/arcaneguilds/magic/moves (the server reads those); clients use them for
    // the Ledger and visuals. Cooldowns about 1 second (Evan, 2026-12-07).
    ICE_MAKE_LANCE("Ice-Make: Lance", 17, 20, 6, 24, 6),
    ICE_MAKE_SHIELD("Ice-Make: Shield", 16, 20, 16, 2, 0),
    WATER_LOCK("Water Lock", 18, 20, 6, 20, 2),
    WATER_SLICER("Water Slicer", 15, 20, 6, 24, 5),
    PURPLE_RAIN("Purple Rain", 17, 20, 7, 20, 2),
    PURPLE_NET("Purple Net", 19, 20, 6, 0, 5),
    STORM_SHRED("Storm Shred", 16, 20, 8, 28, 3),
    STORM_MAIL("Storm Mail", 18, 20, 4, 0, 0),
    YURI_LIGHTNING_MAGIC("Lightning Magic", 18, 20, 6, 24, 5),
    THUNDER_PALACE("Thunder Palace", 21, 20, 4, 24, 6),
    IRON_ROCK_SPIKES("Iron Rock Spikes", 18, 20, 11, 20, 3),
    IRON_ROCK_WALL("Iron Rock Wall", 18, 20, 4, 0, 0),
    BLACK_WING_MOON_FLASH("Black Wing: Moon Flash", 18, 20, 4, 14, 7, "heavens_wheel_blade"),
    HEAVENS_WHEEL_BLUMENBLATT(
            "Heaven’s Wheel: Blumenblatt", 23, 20, 12, 16, 7, "heavens_wheel_blade"),
    EXPLOSION_CARDS("Explosion Cards", 17, 20, 6, 24, 6, "cana_magic_deck"),
    THUNDERBOLTS_FATE("Thunderbolt’s Fate", 22, 20, 14, 24, 7, "cana_magic_deck"),
    TORNADO_SHOT("Tornado Shot", 19, 20, 8, 28, 5, "alzack_focus"),
    HOMING_SHOT("Homing Shot", 22, 20, 14, 32, 6, "bisca_focus"),
    BEAST_ARM_IRON_BULL("Beast Arm: Iron Bull", 20, 20, 10, 0, 6),
    BEAST_SOUL_LIZARDMAN("Beast Soul: Lizardman", 20, 20, 10, 0, 0),
    SATAN_SOUL("Satan Soul", 22, 20, 12, 0, 0),
    SOUL_EXTINCTOR("Soul Extinctor", 13, 0, 12, 28, 8),
    // Step 1.4: the 9 remaining starting schools (18 moves -> 40 starter moves total).
    OPEN_GATE_LEO("Open Gate of the Lion: Leo", 18, 20, 8, 20, 6, "celestial_key_leo"),
    OPEN_GATE_AQUARIUS("Open Gate of the Water Bearer: Aquarius", 20, 20, 10, 20, 5, "celestial_key_aquarius"),
    SOLID_SCRIPT_FIRE("Solid Script: Fire", 17, 20, 8, 24, 6),
    SOLID_SCRIPT_GUARD("Solid Script: Guard", 18, 20, 6, 0, 0),
    DARK_ECRITURE_PAIN("Dark Écriture: Pain", 18, 20, 7, 20, 2),
    DARK_ECRITURE_REFLECTION("Dark Écriture: Reflection", 18, 20, 4, 0, 0),
    ANIMAL_SOUL_CAT("Animal Soul: Cat", 16, 20, 5, 10, 2),
    ANIMAL_SOUL_PENGUIN("Animal Soul: Penguin", 19, 20, 6, 0, 6),
    LINE_FORMATION("Line Formation", 17, 20, 8, 24, 6, "seith_dolls"),
    X_FORMATION("X Formation", 18, 20, 5, 0, 0, "seith_dolls"),
    GROUND_SHATTERING_WAVE("Ground Shattering Wave", 18, 20, 8, 20, 6, "edolas_staff_bundle"),
    FIVE_LAYERED_SACRED_SONG(
            "Five Layered Magic Circle: Sacred Song", 21, 20, 12, 24, 6, "edolas_staff_bundle"),
    ICE_MAKE_EAGLE("Ice-Make: Eagle", 17, 20, 8, 24, 6),
    ICE_MAKE_SNOW_DRAGON("Ice-Make: Snow Dragon", 20, 20, 8, 24, 6),
    UNDRAWN_SLICE_KATA("Undrawn Long Sword Style: \"Slice\" Kata", 18, 20, 6, 10, 6, "archenemy_sword"),
    GRAVITY_CHANGE("Gravity Change", 19, 20, 8, 0, 5, "archenemy_sword"),
    ALTAIRIS("Altairis", 18, 20, 10, 24, 6),
    GRAND_CHARIOT("Grand Chariot", 22, 20, 14, 24, 6);
    public final String title, focus, id;

    /** Celestial keys work from anywhere in the inventory rather than requiring the main hand. */
    public boolean inventoryFocus() {
        return focus.equals("celestial_key_leo") || focus.equals("celestial_key_aquarius");
    }

    public net.minecraft.network.chat.Component display() {
        return net.minecraft.network.chat.Component.translatableWithFallback(
                "move." + id.replace(':', '.'), title);
    }

    /** Fallback numbers; the server uses the loaded data ({@link MagicKits}) when it has it. */
    public final int cost, cooldown, tell, range, damage;

    /** The built-in move with this id ("arcaneguilds:water_slicer"), or null. */
    public static Move byId(String id) {
        for (Move m : values()) if (m.id.equals(id)) return m;
        return null;
    }

    public com.arcaneguilds.magic.kit.MoveDef def() {
        return MagicKits.def(this);
    }

    public int cost() {
        var d = def();
        return d == null ? cost : d.cost();
    }

    public int cooldown() {
        var d = def();
        int base = d == null ? cooldown : d.cooldownTicks();
        return (int) Math.round(base * com.arcaneguilds.core.config.ServerSettings.cooldownMultiplier());
    }

    /** Wind-up ticks between the tell and the release. */
    public int tell() {
        var d = def();
        return d == null ? tell : d.windupTicks();
    }

    public double range() {
        var d = def();
        return d == null ? range : d.range();
    }

    public float damage() {
        var d = def();
        float base = d == null ? damage : (float) d.damage();
        return base * (float) com.arcaneguilds.core.config.ServerSettings.damageMultiplier();
    }

    /** At most this many foes are hit by one cast; the nearest first. */
    public int maxTargets() {
        var d = def();
        return d == null ? Integer.MAX_VALUE : Math.max(1, d.maxTargets());
    }

    public com.arcaneguilds.magic.kit.MoveDef.Fx fx() {
        var d = def();
        return d == null ? com.arcaneguilds.magic.kit.MoveDef.Fx.NONE : d.fx();
    }

    Move(String title, int cost, int cooldown, int tell, int range, int damage) {
        this(title, cost, cooldown, tell, range, damage, "");
    }

    Move(String title, int cost, int cooldown, int tell, int range, int damage, String focus) {
        this.title = title;
        this.cost = cost;
        this.cooldown = cooldown;
        this.tell = tell;
        this.range = range;
        this.damage = damage;
        this.focus = focus;
        id = "arcaneguilds:" + name().toLowerCase(Locale.ROOT);
    }
}
