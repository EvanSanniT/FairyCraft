package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.Elements;

import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Combos between two mages: one mage's hit leaves its element on the target for {@value #WINDOW_TICKS} ticks, and a
 * hit from another mage of a different school uses it up for extra damage. Fitting elements also react (step 3.11
 * Part B, for two mages of any school), in either order. A target rests {@value #COOLDOWN_TICKS} ticks between two.
 */
public final class ReactionTracker {
    private ReactionTracker() {}

    public static final int WINDOW_TICKS = 80;
    public static final int COOLDOWN_TICKS = 40;
    public static final double FIRESTORM_RADIUS = 3.0;
    public static final float FIRESTORM_RATIO = 0.5f;
    public static final int SHOCK_STUN_TICKS = 10;
    public static final int FREEZE_BIND_TICKS = 20;
    public static final int STEAM_BLIND_TICKS = 40;
    public static final float ECLIPSE_BONUS = 1.10f;
    public static final int ECLIPSE_TICKS = 60;
    /** Extra damage of the second hit when the elements react, and when only the schools differ. */
    public static final float REACTION_BONUS = 0.25f, COMBO_BONUS = 0.15f;

    public record PrimedHit(UUID caster, String school, String element, long tick) {}

    public record Match(Elements.Reaction reaction, UUID firstCaster, String firstElement, String secondElement) {}

    @FunctionalInterface
    public interface AllyCheck {
        boolean sameSide(UUID firstCaster, UUID secondCaster);
    }

    public static final class TargetState {
        final List<PrimedHit> hits = new ArrayList<>(4);
        long cooldownUntil;
        long eclipseUntil;
    }

    private static final Map<LivingEntity, TargetState> STATES = new WeakHashMap<>();

    public static void reset() {
        STATES.clear();
    }

    /** Damage taken multiplier active on {@code target} from Eclipse (+10% for 3 s), or 1.0. */
    public static float damageMultiplier(LivingEntity target, long now) {
        if (target == null) return 1.0f;
        TargetState st = STATES.get(target);
        return st != null && now < st.eclipseUntil ? ECLIPSE_BONUS : 1.0f;
    }

    /** How much more the hit that completes {@code match} does; a Firestorm's burst already strikes the target too. */
    public static float bonus(Match match) {
        if (match == null || match.reaction() == Elements.Reaction.FIRESTORM) return 0;
        return match.reaction() == Elements.Reaction.COMBO ? COMBO_BONUS : REACTION_BONUS;
    }

    /** The combo a hit would complete right now, or null; changes nothing. */
    public static Match peek(LivingEntity target, UUID caster, String school, String element, long now, AllyCheck allies) {
        return target == null ? null : peek(STATES.get(target), caster, school, element, now, allies);
    }

    /**
     * Records a hit on {@code target} and returns the combo it completes, or null.
     *
     * @param allies who may combine their hits, or null for everyone
     */
    public static Match onHit(LivingEntity target, UUID caster, String school, String element, long now, AllyCheck allies) {
        if (target == null || caster == null) return null;
        return onHit(STATES.computeIfAbsent(target, ignored -> new TargetState()), caster, school, element, now, allies);
    }

    static Match peek(TargetState st, UUID caster, String school, String element, long now, AllyCheck allies) {
        String el = Elements.normalize(element);
        if (st == null || caster == null || el.equals("none") || now < st.cooldownUntil) return null;
        Match combo = null;
        for (int i = st.hits.size() - 1; i >= 0; i--) {
            PrimedHit prev = st.hits.get(i);
            if (now - prev.tick > WINDOW_TICKS || prev.caster.equals(caster)) continue;
            Elements.Reaction rx = Elements.reaction(prev.element, el);
            if (rx == null && (combo != null || prev.school.equals(school))) continue;
            if (allies != null && !allies.sameSide(prev.caster, caster)) continue;
            if (rx != null) return new Match(rx, prev.caster, prev.element, el);
            combo = new Match(Elements.Reaction.COMBO, prev.caster, prev.element, el);
        }
        return combo;
    }

    /** Pure rule tested in JUnit without live entities. */
    static Match onHit(TargetState st, UUID caster, String school, String element, long now, AllyCheck allies) {
        String el = Elements.normalize(element);
        if (st == null || caster == null || el.equals("none")) return null;
        st.hits.removeIf(h -> now - h.tick > WINDOW_TICKS);
        if (now < st.cooldownUntil) return null;

        Match match = peek(st, caster, school, el, now, allies);
        if (match != null) {
            st.hits.clear();
            st.cooldownUntil = now + COOLDOWN_TICKS;
            if (match.reaction() == Elements.Reaction.ECLIPSE) st.eclipseUntil = now + ECLIPSE_TICKS;
            return match;
        }
        st.hits.removeIf(h -> h.caster.equals(caster));
        if (st.hits.size() >= 4) st.hits.removeFirst();
        st.hits.add(new PrimedHit(caster, school == null ? "" : school, el, now));
        return null;
    }
}
