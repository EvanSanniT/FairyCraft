package com.arcaneguilds.magic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Step 4.2 (Evan, Dec 18: "add a button to charge mana"): while a mage holds the charge key, motes of their element
 * drift in from round them and sink into the body, so everyone nearby can see who is drawing Mana in. Small, like the
 * prestige motes: charging is a quiet moment, not a power-up.
 */
final class ManaChargeFx {
    private ManaChargeFx() {}

    private static final double TAU = Math.PI * 2;
    /** The server refreshes a charging mage every 40 ticks; an entry it stops refreshing fades out. */
    private static final int KEEP_TICKS = 60;
    private static final Map<Integer, Long> CHARGING = new HashMap<>();

    static void receive(int owner, boolean on, long now) {
        if (on) CHARGING.put(owner, now + KEEP_TICKS);
        else CHARGING.remove(owner);
    }

    static void tick(Minecraft mc, long now) {
        if (mc.level == null) {
            CHARGING.clear();
            return;
        }
        boolean low = LedgerEffects.low();
        var it = CHARGING.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            var who = mc.level.getEntity(e.getKey());
            if (who == null || now > e.getValue()) {
                it.remove();
                continue;
            }
            if (who.isInvisible() || now % (low ? 4 : 2) != 0) continue;
            var rank = ClientPayloads.ranks().get(who.getId());
            String school = rank == null || rank.school() == null ? "" : rank.school();
            int id = who.getId();
            double a = (now * 2.39996 + id) % TAU, r = 1.1, h = .2 + (now * .618 % 1) * 1.4;
            Vec3 at = who.position().add(Math.cos(a) * r, h, Math.sin(a) * r);
            Vec3 core = who.position().add(0, who.getBbHeight() * .55, 0);
            Vec3 in = core.subtract(at).scale(.09);
            MagicFx.prestigeMote(school, id, now, at, in);
        }
    }
}
