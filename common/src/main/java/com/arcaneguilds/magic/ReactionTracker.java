package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.Elements;

import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Step 3.11 Part B: per-target timing and 40-tick cooldown for two-caster element reactions
 * (window 20 ticks, order-independent, Eclipse +10% damage taken for 60 ticks).
 */
public final class ReactionTracker {
    private ReactionTracker() {}

    public static final int WINDOW_TICKS = 20;
    public static final int COOLDOWN_TICKS = 40;
    public static final double FIRESTORM_RADIUS = 3.0;
    public static final float FIRESTORM_RATIO = 0.5f;
    public static final int SHOCK_STUN_TICKS = 10;
    public static final int FREEZE_BIND_TICKS = 20;
    public static final int STEAM_BLIND_TICKS = 40;
    public static final float ECLIPSE_BONUS = 1.10f;
    public static final int ECLIPSE_TICKS = 60;

    public record PrimedHit(UUID caster, String element, long tick) {}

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

    /** Records an elemental hit on {@code target} and returns a reaction if two eligible casters match within 20 ticks. */
    public static Match onHit(LivingEntity target, UUID caster, String element, long now, AllyCheck alliesIfPlayer) {
        if (target == null || caster == null) return null;
        return onHit(STATES.computeIfAbsent(target, ignored -> new TargetState()), caster, element, now, alliesIfPlayer);
    }

    /** Pure rule tested in JUnit without live entities. */
    public static Match onHit(TargetState st, UUID caster, String element, long now, AllyCheck alliesIfPlayer) {
        if (st == null || caster == null) return null;
        String el = Elements.normalize(element);
        if (el.equals("none")) return null;
        st.hits.removeIf(h -> now - h.tick > WINDOW_TICKS);
        if (now < st.cooldownUntil) return null;

        for (int i = st.hits.size() - 1; i >= 0; i--) {
            PrimedHit prev = st.hits.get(i);
            if (prev.caster.equals(caster)) continue;
            Elements.Reaction rx = Elements.reaction(prev.element, el);
            if (rx == null) continue;
            if (alliesIfPlayer != null && !alliesIfPlayer.sameSide(prev.caster, caster)) continue;
            st.hits.clear();
            st.cooldownUntil = now + COOLDOWN_TICKS;
            if (rx == Elements.Reaction.ECLIPSE) st.eclipseUntil = now + ECLIPSE_TICKS;
            return new Match(rx, prev.caster, prev.element, el);
        }

        st.hits.removeIf(h -> h.caster.equals(caster));
        if (st.hits.size() >= 4) st.hits.removeFirst();
        st.hits.add(new PrimedHit(caster, el, now));
        return null;
    }
}
