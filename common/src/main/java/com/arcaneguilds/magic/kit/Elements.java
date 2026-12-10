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
