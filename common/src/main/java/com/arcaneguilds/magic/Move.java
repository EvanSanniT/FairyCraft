package com.arcaneguilds.magic;

import java.util.Locale;

/** Ranges: Evan asked for much longer reach on every spell (2026-12-07). */
public enum Move {
    ICE_MAKE_SHIELD("Ice-Make: Shield", 16, 95, 16, 2, 0),
    WATER_SLICER("Water Slicer", 15, 50, 6, 24, 5),
    PURPLE_RAIN("Purple Rain", 17, 62, 7, 20, 2),
    STORM_SHRED("Storm Shred", 16, 64, 8, 28, 3),
    YURI_LIGHTNING_MAGIC("Lightning Magic", 18, 70, 6, 24, 5),
    IRON_ROCK_SPIKES("Iron Rock Spikes", 18, 80, 11, 20, 3),
    HEAVENS_WHEEL_BLUMENBLATT(
            "Heaven’s Wheel: Blumenblatt", 23, 100, 12, 16, 7, "heavens_wheel_blade"),
    THUNDERBOLTS_FATE("Thunderbolt’s Fate", 22, 105, 14, 24, 7, "cana_magic_deck"),
    TORNADO_SHOT("Tornado Shot", 19, 72, 8, 28, 5, "alzack_focus"),
    HOMING_SHOT("Homing Shot", 22, 95, 14, 32, 6, "bisca_focus"),
    BEAST_ARM_IRON_BULL("Beast Arm: Iron Bull", 20, 120, 10, 0, 6),
    SATAN_SOUL("Satan Soul", 22, 170, 12, 0, 0),
    SOUL_EXTINCTOR("Soul Extinctor", 13, 0, 12, 28, 8);
    public final String title, focus, id;

    public net.minecraft.network.chat.Component display() {
        return net.minecraft.network.chat.Component.translatableWithFallback(
                "move." + id.replace(':', '.'), title);
    }

    /** The 0.8.1 numbers; the server uses the loaded data ({@link MagicKits}) when it has it. */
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
        return d == null ? cooldown : d.cooldownTicks();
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
        return d == null ? damage : (float) d.damage();
    }

    /** At most this many foes are hit by one cast; the nearest first. */
    public int maxTargets() {
        var d = def();
        return d == null ? Integer.MAX_VALUE : Math.max(1, d.maxTargets());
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
