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
        ctx.addAura(duration);
        var feet = ctx.caster().position();
        ctx.fx("aura", feet, feet.add(ctx.look()), duration, 1);
        return true;
    }
}
