package com.arcaneguilds.magic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Evan (Dec 13): the higher a mage's prestige, the more their element hangs round them. For ordinary magic it stays
 * minuscule, so nobody looks overpowered: a single faint mote now and then, a little more often each prestige. Lost
 * Magic shows more: motes rising round the body, and at Prestige V a slow ring of them orbiting the waist.
 */
final class PrestigeMotes {
    private PrestigeMotes() {}

    private static final double TAU = Math.PI * 2;

    static void tick(Minecraft mc, long now) {
        if (mc.level == null) return;
        boolean low = LedgerEffects.low();
        for (var player : mc.level.players()) {
            var rank = ClientPayloads.ranks().get(player.getId());
            if (rank == null || rank.prestige() <= 0 || rank.school() == null || rank.school().isEmpty()) continue;
            if (player.isInvisible() || player.isSpectator()) continue;
            int prestige = Math.min(5, rank.prestige()), id = player.getId();
            Vec3 feet = player.position();
            if (!rank.lost()) {
                int every = (40 - prestige * 5) * (low ? 2 : 1);
                if ((now + id) % every != 0) continue;
                mote(rank.school(), id, now, feet, .3, now * 2.39996 + id);
                continue;
            }
            int every = Math.max(2, 12 - prestige * 2) * (low ? 2 : 1);
            if ((now + id) % every == 0) mote(rank.school(), id, now, feet, .45, now * 2.39996 + id);
            if (prestige >= 5 && now % (low ? 6 : 3) == 0) {
                for (int k = 0; k < 3; k++) {
                    double a = now * .12 + k * TAU / 3 + id;
                    Vec3 at = feet.add(Math.cos(a) * .8, .95 + .12 * Math.sin(now * .07 + k), Math.sin(a) * .8);
                    MagicFx.prestigeMote(rank.school(), id, now + k, at, new Vec3(-Math.sin(a) * .03, .01, Math.cos(a) * .03));
                }
            }
        }
    }

    private static void mote(String school, int id, long now, Vec3 feet, double radius, double angle) {
        double a = angle % TAU, h = .25 + (now * .618 % 1) * 1.5;
        MagicFx.prestigeMote(school, id, now, feet.add(Math.cos(a) * radius, h, Math.sin(a) * radius),
                new Vec3(0, .07, 0));
    }
}
