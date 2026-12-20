package com.arcaneguilds.magic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Step 4.8: the Second Origin aura, drawn for any player the server says is releasing, fighting (a cast or a hit in
 * the last 5 s) or boosted by Arc of Time. It is the school's own motes rising round the body in a slow spiral,
 * a few more with each prestige. Ordinary magic stays small (Evan, Dec 13: nobody should look overpowered); Lost
 * Magic gets a fuller ring. The release adds a 1.5 s eruption: a ring bursting out at the feet and a column of motes.
 * Seal marks on the body come from {@link SecondOriginSkin} while {@link #marks} is true.
 */
public final class SecondOriginFx {
    private SecondOriginFx() {}

    private static final double TAU = Math.PI * 2;

    private record Shown(long start, long until, String kind, int prestige, String school, boolean lost) {}

    private static final Map<Integer, Shown> SHOWN = new HashMap<>();

    static void receive(CompoundTag t, long now) {
        int id = t.getInt("owner");
        int ticks = t.getInt("ticks");
        if (ticks <= 0) {
            SHOWN.remove(id);
            return;
        }
        String kind = t.getString("kind");
        var old = SHOWN.get(id);
        // A combat pulse never cuts a release short.
        if (old != null && "release".equals(old.kind()) && now < old.until() && !"release".equals(kind)) return;
        long start = old != null && now < old.until() && kind.equals(old.kind()) ? old.start() : now;
        SHOWN.put(id, new Shown(start, now + ticks, kind, Math.max(1, t.getInt("prestige")), t.getString("school"),
                t.getBoolean("lost")));
    }

    /** Ticks since this player's release began, or -1 when they aren't releasing. */
    static double releaseAge(int id, double now) {
        var s = SHOWN.get(id);
        return s != null && "release".equals(s.kind()) && now < s.until() ? now - s.start() : -1;
    }

    /** True while the aura shows on this player (any reason). */
    static boolean showing(int id, long now) {
        var s = SHOWN.get(id);
        return s != null && now < s.until();
    }

    /** Seal marks show during the release; power-ups add them for prestiged mages in {@link PlayerFormLayer}. */
    static boolean marks(int id, long now) {
        return releaseAge(id, now) >= 0;
    }

    static String school(int id) {
        var s = SHOWN.get(id);
        return s == null ? "" : s.school();
    }

    static int prestige(int id) {
        var s = SHOWN.get(id);
        return s == null ? 0 : s.prestige();
    }

    static void clear() {
        SHOWN.clear();
    }

    static void tick(Minecraft mc, long now) {
        if (mc.level == null) {
            SHOWN.clear();
            return;
        }
        boolean low = LedgerEffects.low();
        var it = SHOWN.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            var s = e.getValue();
            if (now >= s.until()) {
                it.remove();
                continue;
            }
            var who = mc.level.getEntity(e.getKey());
            if (who == null || who.isInvisible() || who.isSpectator()) continue;
            String school = s.school().isEmpty() ? "arcane" : s.school();
            Vec3 feet = who.position();
            int id = e.getKey();
            long age = now - s.start();
            if ("release".equals(s.kind()) && age < 30) {
                eruption(school, id, now, feet, age, s.lost(), low);
                continue;
            }
            int prestige = Math.min(5, s.prestige());
            // How many motes rise this tick: ordinary magic one every few ticks, more each prestige; Lost Magic more.
            int every = s.lost() ? Math.max(1, 4 - prestige / 2) : Math.max(2, 7 - prestige);
            if (low) every *= 2;
            if ((now + id) % every != 0) continue;
            int count = s.lost() ? 2 + prestige / 2 : 1 + prestige / 3;
            double radius = s.lost() ? .55 + prestige * .05 : .45 + prestige * .03;
            for (int k = 0; k < count; k++) {
                double a = now * .21 + k * TAU / count + id;
                double h = .1 + ((now * .37 + k * .29) % 1) * (s.lost() ? 2.0 : 1.6);
                Vec3 at = feet.add(Math.cos(a) * radius, h, Math.sin(a) * radius);
                MagicFx.prestigeMote(school, id, now + k, at, new Vec3(-Math.sin(a) * .02, .06, Math.cos(a) * .02));
            }
        }
    }

    /** The release: a ring bursting outward at the feet, then a rising column. */
    private static void eruption(String school, int id, long now, Vec3 feet, long age, boolean lost, boolean low) {
        if (age < 8) {
            int n = (lost ? 18 : 12) / (low ? 2 : 1);
            double r = .4 + age * .25;
            for (int k = 0; k < n; k++) {
                double a = k * TAU / n + age * .3;
                Vec3 at = feet.add(Math.cos(a) * r, .1, Math.sin(a) * r);
                MagicFx.prestigeMote(school, id, now + k, at, new Vec3(Math.cos(a) * .12, .03, Math.sin(a) * .12));
            }
        }
        int n = (lost ? 6 : 4) / (low ? 2 : 1);
        for (int k = 0; k < n; k++) {
            double a = now * .5 + k * TAU / n;
            Vec3 at = feet.add(Math.cos(a) * .5, .2 + (age % 10) * .18, Math.sin(a) * .5);
            MagicFx.prestigeMote(school, id, now + 31 * k, at, new Vec3(0, .16, 0));
        }
    }
}
