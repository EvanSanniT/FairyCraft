package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Persistent transformation or timed combat stance form with optional melee combo follow-up. */
public final class FormBehavior implements SpellBehavior {
    private static final int FORM_FX_TICKS = 24000;

    @Override
    public String id() {
        return KnownBehaviors.FORM;
    }

    @Override
    public PreCast preCast(ServerPlayer p, MoveDef m, BehaviorDef b, LivingEntity lockedTarget, Vec3 aimedFloor,
                           String activeFormId, boolean finisherSpent) {
        if (b.flag("persist", true) && m.id().equals(activeFormId)) {
            String msg = b.text("already_hint", "Already transformed. Let the form go with {key:exit_form}.");
            return PreCast.deny(msg);
        }
        return PreCast.ok(lockedTarget, aimedFloor);
    }

    @Override
    public boolean execute(BehaviorContext ctx) {
        BehaviorDef b = ctx.params();
        MoveDef m = ctx.move();
        if (b.flag("persist", true)) {
            ctx.enterForm(Long.MAX_VALUE);
            ctx.fx("form", ctx.eye(), ctx.eye().add(ctx.look()), FORM_FX_TICKS, 1);
            return true;
        }
        int duration = Math.max(1, b.integer("duration_ticks", 24));
        ctx.enterForm(ctx.now() + duration);
        ctx.fx("form", ctx.eye(), ctx.eye().add(ctx.look()), duration, 1);

        int comboHits = b.integer("combo_hits", 1);
        int gap = Math.max(1, b.integer("combo_gap", 2));
        double width = b.num("width", 0.7);
        double dashOffset = b.num("dash_offset", 1.5);
        Vec3 a = ctx.eye(), dir = ctx.look();
        Vec3 end = ctx.lane(a, a.add(dir.scale(m.range())));
        LivingEntity first = ctx.firstIn(a, end, width);
        Vec3 flat = ctx.flatDir();
        if (first != null) {
            double reach = Math.max(0, Math.sqrt(ctx.caster().distanceToSqr(first)) - dashOffset);
            if (reach > 0.4) ctx.dashCaster(flat, Math.min(reach, m.range()));
        }
        Vec3 from = ctx.caster().getEyePosition().add(0, -0.3, 0);
        ctx.fx("strike", from, first == null ? from.add(flat.scale(3)) : first.getBoundingBox().getCenter(), 12, 1);
        if (first != null && com.arcaneguilds.magic.Casting.enemy(ctx.caster(), first)) {
            ctx.hit(first, m.damage());
            for (int hit = 1; hit < comboHits; hit++)
                ctx.addComboLanding(first, m.damage(), ctx.now() + (long) hit * gap, true);
        }
        return true;
    }
}
