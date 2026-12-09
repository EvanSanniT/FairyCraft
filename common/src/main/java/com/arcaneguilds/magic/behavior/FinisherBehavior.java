package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.SpellGeometry;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Once-per-form finisher beam that detonates in a blast dome at impact or end of range. */
public final class FinisherBehavior implements SpellBehavior {
    @Override
    public String id() {
        return KnownBehaviors.FINISHER;
    }

    @Override
    public boolean bypassesCooldown() {
        return true;
    }

    /** The required form itself, or a full form of the same family (step 2.10: full Satan Soul counts). */
    static boolean inRequiredForm(String req, String activeFormId) {
        if (activeFormId == null) return false;
        if (req.equals(activeFormId)) return true;
        var form = com.arcaneguilds.magic.MagicKits.def(activeFormId);
        return form != null && req.equals(form.form());
    }

    @Override
    public PreCast preCast(ServerPlayer p, MoveDef m, BehaviorDef b, LivingEntity lockedTarget, Vec3 aimedFloor,
                           String activeFormId, boolean finisherSpent) {
        String req = b.text("required_form", m.school());
        if (!inRequiredForm(req, activeFormId)) return PreCast.deny("Enter Satan Soul first.");
        if (finisherSpent) return PreCast.deny(m.title() + " is spent. Leave Satan Soul to recover.");
        return PreCast.ok(lockedTarget, aimedFloor);
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        BehaviorDef b = ctx.params();
        String req = b.text("required_form", ctx.move().school());
        if (!inRequiredForm(req, ctx.activeFormId()) || ctx.isFormSpent()) return false;
        ctx.markFormSpent();
        double speed = b.num("speed", 2.8);
        double width = b.num("width", 0.45);
        double domeRadius = b.num("dome_radius", SpellGeometry.DOME_RADIUS);
        double range = ctx.move().range();
        Vec3 a = ctx.eye(), dir = ctx.look();
        Vec3 end = ctx.clip(a, a.add(dir.scale(range)));
        int ticks = Math.max(2, (int) Math.round(a.distanceTo(end) / speed));
        ctx.fx("strike", a, end, ticks, 1);
        ctx.spawnShot(a, dir, speed, width, range, null, 0, false, true, domeRadius,
                ctx.effectiveDamage(ctx.move().damage()), null);
        return true;
    }
}
