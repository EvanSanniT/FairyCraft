package com.arcaneguilds.world.edolas.arms;

import java.util.Locale;

/**
 * E3.3: the numbers behind the legendary and illegal arms, kept free of game classes so they can be unit-tested.
 * Every arm runs on lacrima charges ({@link com.arcaneguilds.world.edolas.lacrima.Charges}); legendaries pay a
 * multiple of the base cost.
 */
public final class ArmRules {
    /** Ticks a charged attack must be held before it fires on release. */
    public static final int CHARGE_TICKS = 20;
    /** Shifting Greatsword: hits closer together than this keep the combo going. */
    public static final int COMBO_WINDOW = 40;
    public static final double REACH_PER_HIT = 0.5, MAX_REACH = 3.0;
    /** Rose Sword: armour taken per stack, the most stacks, and how long a stack lasts. */
    public static final int ARMOUR_PER_STACK = 4, MAX_STACKS = 3, SOFTEN_TICKS = 160;

    private ArmRules() {}

    public enum Kind {
        SEALED_FLAME_BLADE("sealed_flame_blade", false, 1, 2, 24),
        AIR_SHATTER_CANNON("air_shatter_cannon", false, 1, 3, 24),
        TEN_FORM_SPEAR("ten_form_spear", true, 3, 2, 48),
        SHIFTING_GREATSWORD("shifting_greatsword", true, 2, 1, 48),
        CONDUCTORS_BATON("conductors_baton", true, 2, 1, 48),
        ROSE_SWORD("rose_sword", true, 2, 1, 48);

        public final String id;
        public final boolean legendary;
        /** The legendary's charge-cost multiplier (1 for illegal arms). */
        public final int multiplier;
        public final int baseCost, maxCharges;

        Kind(String id, boolean legendary, int multiplier, int baseCost, int maxCharges) {
            this.id = id;
            this.legendary = legendary;
            this.multiplier = multiplier;
            this.baseCost = baseCost;
            this.maxCharges = maxCharges;
        }

        public boolean illegal() {
            return !legendary;
        }

        /** Charges one use costs. */
        public int cost() {
            return baseCost * multiplier;
        }

        /** Whether the arm's power fires on releasing a held use (rather than on a click or a melee hit). */
        public boolean charged() {
            return this == SEALED_FLAME_BLADE || this == AIR_SHATTER_CANNON || this == TEN_FORM_SPEAR;
        }

        public static Kind byId(String id) {
            for (Kind k : values()) if (k.id.equals(id)) return k;
            return null;
        }
    }

    /** The Ten-Form Spear's forms, cycled with a sneaking use. The ultimate form costs twice as much. */
    public enum Form {
        FIRE(1), ICE(1), ANTI_MAGIC(1), ULTIMATE(2);

        public final int costScale;

        Form(int costScale) {
            this.costScale = costScale;
        }

        public Form next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public String title() {
            return switch (this) {
                case FIRE -> "Fire form";
                case ICE -> "Ice form";
                case ANTI_MAGIC -> "Anti-magic form";
                case ULTIMATE -> "Ultimate form";
            };
        }

        public static Form of(String name) {
            try {
                return valueOf(name.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return FIRE;
            }
        }
    }

    /** Charges a use of {@code kind} costs in {@code form} (the form matters only for the spear). */
    public static int cost(Kind kind, Form form) {
        return kind == Kind.TEN_FORM_SPEAR ? kind.cost() * form.costScale : kind.cost();
    }

    /** Whether a held use of {@code held} ticks is long enough to fire. */
    public static boolean charged(int held) {
        return held >= CHARGE_TICKS;
    }

    /** Shifting Greatsword: the combo after a hit at {@code now}, given the last hit's tick and combo. */
    public static int combo(int previous, long lastHit, long now) {
        return now - lastHit <= COMBO_WINDOW ? previous + 1 : 1;
    }

    /** Extra reach (blocks) for a combo: the first hit adds nothing, each one after adds {@link #REACH_PER_HIT}. */
    public static double reach(int combo) {
        return Math.min(MAX_REACH, Math.max(0, combo - 1) * REACH_PER_HIT);
    }

    /** Rose Sword: the next stack (0-based amplifier) after a hit on a target holding {@code current} (-1 if none). */
    public static int nextStack(int current) {
        return Math.min(MAX_STACKS - 1, current + 1);
    }

    /** Armour removed by a stack amplifier. */
    public static int armourCut(int amplifier) {
        return ARMOUR_PER_STACK * (amplifier + 1);
    }
}
