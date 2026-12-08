package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;

import net.minecraft.world.phys.Vec3;

/** Multi-wave falling volley striking enemies inside an aimed radius (e.g. Maguilty Rays). */
public final class RainBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.RAIN;
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        BehaviorDef b = ctx.params();
        int waves = Math.max(1, b.integer("waves", 3));
        int interval = Math.max(1, b.integer("wave_interval_ticks", 4));
        double radius = ctx.netRadius();
        Vec3 spot = ctx.aimedSpot(1.0);
        double perWave = BehaviorMath.splitWaveDamage(ctx.move().damage(), waves);
        ctx.fx("strike", spot, spot.add(0, b.num("fx_height", 6.0), 0), waves * interval + 8, radius);
        ctx.addRain(spot.add(0, 0.9, 0), radius, perWave, waves, interval, ctx.now());
        return true;
    }
}
