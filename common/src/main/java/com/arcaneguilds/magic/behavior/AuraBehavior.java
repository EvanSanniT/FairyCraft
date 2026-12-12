package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.KnownBehaviors;

/** Self-buff aura protecting against projectiles/spells and boosting melee blows. */
public final class AuraBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.AURA;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        int duration = Math.max(1, ctx.params().integer("duration_ticks", 160));
        if (ctx.params().integer("restore_ticks", 0) > 0) {
            ctx.restoreRecentHealth();
            return true;
        }
        if (ctx.params().num("mana_regen_bonus", 0) > 0) {
            ctx.grantSecondOrigin(duration, ctx.params().num("ally_radius", 8), ctx.move().maxTargets());
            return true;
        }
        ctx.addAura(duration);
        double heal = ctx.params().num("heal_hp", 0);
        if (heal > 0) {
            // A tethered heal stays on the ally it picked at the start of its wind-up while they stay close.
            var tethered = ctx.params().flag("tether", false) ? ctx.tellTarget() : null;
            double reach = ctx.move().range() + 2;
            var patient = tethered != null && tethered.isAlive()
                    && tethered.getBoundingBox().getCenter().distanceToSqr(ctx.eye()) <= reach * reach ? tethered
                    : ctx.params().flag("heal_ally", false)
                    ? ctx.firstAllyIn(ctx.eye(), ctx.eye().add(ctx.look().scale(ctx.move().range())), 0.65) : null;
            boolean visible = patient != null && ctx.clip(ctx.eye(), patient.getBoundingBox().getCenter())
                    .distanceToSqr(patient.getBoundingBox().getCenter()) <= 0.01;
            if (visible) ctx.heal(patient, heal);
            else if (!ctx.params().flag("ally_only", false)) ctx.heal(ctx.caster(), heal);
        }
        double allies = ctx.params().num("ally_radius", 0);
        if (allies > 0) ctx.buffAllies(allies, ctx.params().text("self_effects", ""));
        var feet = ctx.caster().position();
        ctx.fx("aura", feet, feet.add(ctx.look()), duration, 1);
        return true;
    }
}
