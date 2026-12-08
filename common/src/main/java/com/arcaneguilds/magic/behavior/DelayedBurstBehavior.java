package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.world.phys.Vec3;

/** Telegraphed AoE detonation at an aimed spot or caster hop slam. */
public final class DelayedBurstBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.DELAYED_BURST;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        MoveDef m = ctx.move();
        BehaviorDef b = ctx.params();
        int delay = Math.max(1, b.integer("delay_ticks", 15));
        double radius = ctx.netRadius();

        int formTicks = b.integer("form_ticks", 0);
        if (formTicks > 0) {
            ctx.enterForm(ctx.now() + formTicks);
            ctx.fx("form", ctx.eye(), ctx.eye().add(ctx.look()), formTicks, 1);
            double hopY = b.num("hop_y", 0.38);
            if (hopY > 0) {
                ctx.caster().push(0, hopY, 0);
                ctx.caster().hurtMarked = true;
            }
            Vec3 slam = ctx.caster().position().add(0, 0.3, 0);
            ctx.fx("strike", slam, slam.add(ctx.flatDir()), delay + 12, radius);
            ctx.addDelayed(ctx.caster().position().add(0, 0.9, 0), radius, m.damage(), ctx.now() + delay);
            return true;
        }

        Vec3 spot = ctx.aimedSpot(1.0);
        int duration = b.integer("duration_ticks", delay + 12);
        double fxHeight = b.num("fx_height", 3.0);
        ctx.fx("strike", spot, spot.add(0, fxHeight, 0), duration, radius);
        ctx.addDelayed(spot.add(0, 0.9, 0), radius, m.damage(), ctx.now() + delay);
        return true;
    }
}
