package com.arcaneguilds.magic.kit;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Element identifiers and clash advantage rules (Step 2.1 Part A & Part C #10).
 * Pure data logic so unit tests and dedicated servers never load client classes.
 */
public final class Elements {
    private Elements() {}

    /** Canonical element identifiers accepted in move JSONs. */
    public static final Set<String> VALID_ELEMENTS = Set.of(
            "none", "ice", "water", "fire", "wind", "lightning", "earth",
            "physical", "light", "dark", "arcane", "celestial", "script",
            "gravity", "speed", "spatial", "sound", "iron", "poison", "time");

    /** Canonical damage_type identifiers accepted in move JSONs. */
    public static final Set<String> VALID_DAMAGE_TYPES = Set.of("magic", "physical", "true");

    /**
     * Advantage table: key element gains +50% effective clash damage against values when the
     * two clashing SpellShots start within 25% of each other's damage.
     */
    private static final Map<String, Set<String>> ADVANTAGES = Map.of(
            "water", Set.of("fire"),
            "fire", Set.of("ice"),
            "ice", Set.of("water"),
            "lightning", Set.of("water"));

    /** Step 3.11 two-caster element reactions (order does not matter). */
    public enum Reaction {
        FIRESTORM("firestorm", "Firestorm!", "fire", "wind"),
        SHOCK("shock", "Shock!", "water", "lightning"),
        FREEZE("freeze", "Freeze!", "ice", "water"),
        STEAM("steam", "Steam!", "fire", "ice"),
        ECLIPSE("eclipse", "Eclipse!", "light", "dark"),
        /** Any two different schools whose elements have no reaction of their own. */
        COMBO("combo", "Combo!", "", "");

        public final String id;
        public final String callout;
        public final String first;
        public final String second;

        Reaction(String id, String callout, String first, String second) {
            this.id = id;
            this.callout = callout;
            this.first = first;
            this.second = second;
        }
    }

    /** Every element pair with a reaction of its own, in both orders. */
    public static final Map<String, Map<String, Reaction>> REACTIONS = Map.of(
            "fire", Map.of("wind", Reaction.FIRESTORM, "poison", Reaction.FIRESTORM, "ice", Reaction.STEAM),
            "poison", Map.of("fire", Reaction.FIRESTORM),
            "wind", Map.of("fire", Reaction.FIRESTORM),
            "water", Map.of("lightning", Reaction.SHOCK, "ice", Reaction.FREEZE),
            "lightning", Map.of("water", Reaction.SHOCK, "iron", Reaction.SHOCK),
            "iron", Map.of("lightning", Reaction.SHOCK),
            "ice", Map.of("water", Reaction.FREEZE, "fire", Reaction.STEAM),
            "light", Map.of("dark", Reaction.ECLIPSE),
            "celestial", Map.of("dark", Reaction.ECLIPSE),
            "dark", Map.of("light", Reaction.ECLIPSE, "celestial", Reaction.ECLIPSE));

    /** Returns the element reaction triggered by hitting with {@code first} then {@code second}, or null. */
    public static Reaction reaction(String first, String second) {
        if (first == null || second == null) return null;
        return REACTIONS.getOrDefault(normalize(first), Map.of()).get(normalize(second));
    }

    /** Outcome of two clashing shots: remaining damage on A and B (0 = burst). */
    public record ClashOutcome(float remainingA, float remainingB) {}

    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) return "none";
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean isValidElement(String element) {
        return element != null && VALID_ELEMENTS.contains(normalize(element));
    }

    public static boolean isValidDamageType(String damageType) {
        return damageType != null && VALID_DAMAGE_TYPES.contains(normalize(damageType));
    }

    /** True when {@code attacker} has elemental advantage over {@code defender}. */
    public static boolean beats(String attacker, String defender) {
        if (attacker == null || defender == null) return false;
        return ADVANTAGES.getOrDefault(normalize(attacker), Set.of()).contains(normalize(defender));
    }

    /** True when {@code da} and {@code db} are close enough (within 25%) for element advantage to decide. */
    public static boolean withinAdvantageWindow(float da, float db) {
        float max = Math.max(da, db);
        return max > 0f && Math.abs(da - db) <= 0.25f * max + 1e-5f;
    }

    /**
     * Resolves a SpellShot clash given both shots' current clash damages and elements. When damages
     * are within 25%, an element advantage grants +50% clash power for the clash comparison only.
     * The surviving shot never gains damage above its incoming {@code da}/{@code db}.
     */
    public static ClashOutcome resolveClash(float da, String elemA, float db, String elemB) {
        if (da <= 0f && db <= 0f) return new ClashOutcome(0f, 0f);
        float powA = da, powB = db;
        if (withinAdvantageWindow(da, db)) {
            boolean aWins = beats(elemA, elemB);
            boolean bWins = beats(elemB, elemA);
            if (aWins && !bWins) powA = da * 1.5f;
            else if (bWins && !aWins) powB = db * 1.5f;
        }
        float diff = powA - powB;
        if (Math.abs(diff) <= 1e-4f) return new ClashOutcome(0f, 0f);
        if (diff > 0f) return new ClashOutcome(Math.min(da, diff), 0f);
        return new ClashOutcome(0f, Math.min(db, -diff));
    }
}
