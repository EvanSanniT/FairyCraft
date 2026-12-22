package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.Trails;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.world.phys.Vec3;

/** What {@code SpellLingers} leaves in the world: the ice decoy, the stuck dagger, the circling stars and the star lines. */
final class LingerFx {
    private LingerFx() {}

    /** The same radius and speed the server checks hits with (SpellLingers). */
    private static final double ORBIT_RADIUS = 2.4, ORBIT_SPEED = .16;

    /**
     * Draws one phase. {@code at} and {@code dir} are relative to the camera; {@code clock} is the world's game time
     * with the partial tick, and {@code left} the ticks before it ends.
     */
    static void draw(FxCanvas canvas, String phase, MoveDef move, Vec3 at, Vec3 dir, double age, double left,
                     double clock, double size) {
        double grow = Math.min(1, Math.min((age + .5) / 5, Math.max(.05, left / 5)));
        switch (phase) {
            case "linger_decoy" -> decoy(LedgerEffects.basis(canvas, at, dir, move).with(Materials.ICE_GLASS), age);
            case "linger_dagger" -> {
                var m = LedgerEffects.basis(canvas, at, dir, move).with(Materials.STEEL);
                m.rod(0, .25, -.55, 0, .05, .1, .06, .01, 0xffe8ecf4);
                m.rod(-.16, .27, -.55, .16, .27, -.55, .04, .04, 0xffc9a24a);
                m.rod(0, .36, -.85, 0, .26, -.56, .045, .045, 0xff6b3f2a);
                m.glowRod(0, .25, -.55, 0, .05, .1, .1 + .02 * Math.sin(age * .4), .02, 0x70dbb6ff);
            }
            case "linger_orbit" -> {
                double turn = clock * ORBIT_SPEED;
                for (int i = 0; i < 2; i++) {
                    double a = turn + i * Math.PI;
                    Vec3 star = at.add(Math.cos(a) * ORBIT_RADIUS, 0, Math.sin(a) * ORBIT_RADIUS);
                    star(canvas, star, .3 * grow, i == 0 ? 0xffe38a : 0xa9c8ff, clock, move);
                    // A short tail along the circle shows which way it turns.
                    Vec3 last = star;
                    for (int j = 1; j <= 5; j++) {
                        double b = a - j * .13;
                        Vec3 next = at.add(Math.cos(b) * ORBIT_RADIUS, 0, Math.sin(b) * ORBIT_RADIUS);
                        beam(canvas, last, next, .07 * grow * (1 - j / 6.0), i == 0 ? 0xffe38a : 0xa9c8ff, clock);
                        last = next;
                    }
                }
            }
            case "linger_line" -> {
                Vec3 to = at.add(dir);
                beam(canvas, at, to, size > 1 ? .12 : .06, 0xffe38a, clock);
                star(canvas, at, .22, 0xffe38a, clock, move);
                star(canvas, to, .22, 0xffe38a, clock, move);
            }
            default -> {}
        }
    }

    private static void beam(FxCanvas canvas, Vec3 a, Vec3 b, double width, int rgb, double clock) {
        if (width < .004) return;
        Trails.layeredBeam(a.x, a.y, a.z, b.x, b.y, b.z, width, Materials.lighten(rgb, .6f), rgb, false,
                (long) (clock / 3), 4, canvas.glow());
    }

    /** A small four-pointed star: a solid core so it reads by day, with glowing points. */
    private static void star(FxCanvas canvas, Vec3 at, double r, int rgb, double clock, MoveDef move) {
        var m = LedgerEffects.basis(canvas, at, new Vec3(Math.cos(clock * .1), 0, Math.sin(clock * .1)), move)
                .with(Materials.CELESTIAL);
        int solid = 0xff000000 | rgb, glow = 0x60000000 | rgb;
        for (int i = 0; i < 4; i++) {
            double x = i == 0 ? 1 : i == 1 ? -1 : 0, y = i == 2 ? 1 : i == 3 ? -1 : 0;
            m.rod(0, 0, 0, x * r, y * r, 0, r * .3, .004, solid);
            m.glowRod(0, 0, 0, x * r * 1.5, y * r * 1.5, 0, r * .34, .004, glow);
        }
    }

    /** A mage-sized ice statue with a raised guard, feet at the origin, facing forward. */
    private static void decoy(LedgerEffects.Mesh m, double age) {
        double up = Math.min(1, (age + 1) / 4);
        int ice = 0xd886deff, pale = 0xe8d6f6ff;
        m.rod(-.13, 0, 0, -.13, .75 * up, 0, .15, .16, ice);
        m.rod(.13, 0, 0, .13, .75 * up, 0, .15, .16, ice);
        m.rod(0, .72 * up, 0, 0, 1.45 * up, 0, .27, .33, ice);
        m.rod(-.34, 1.36 * up, 0, -.36, .95 * up, .3, .12, .1, pale);
        m.rod(-.36, .95 * up, .3, -.12, 1.2 * up, .5, .1, .1, pale);
        m.rod(.34, 1.36 * up, 0, .4, .78 * up, .06, .12, .1, pale);
        m.rod(0, 1.45 * up, 0, 0, 1.86 * up, 0, .26, .25, pale);
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5;
            m.rod(Math.cos(a) * .3, 0, Math.sin(a) * .3, Math.cos(a) * .55, .28 * up, Math.sin(a) * .55, .08, .01, pale);
        }
    }

    /** Look bench: all four in a row across the "hero" camera, which stands at x 4.2 and looks toward -x. */
    static void bench(FxCanvas canvas, Vec3 origin, int age) {
        double clock = age + 7;
        Vec3 row = origin.add(-1, 0, 4.6);
        draw(canvas, "linger_decoy", com.arcaneguilds.magic.MagicKits.def("arcaneguilds:pool_p8_ice_make_clone"),
                row.add(0, 0, 3.4), new Vec3(1, 0, 0), age + 8, 40, clock, 1);
        draw(canvas, "linger_dagger", com.arcaneguilds.magic.MagicKits.def("arcaneguilds:pool_p8_requip_dagger_recall"),
                row.add(2.6, 1.3, 1.1), new Vec3(0, 0, 1), age + 8, 40, clock, 1);
        var orbit = com.arcaneguilds.magic.MagicKits.def("arcaneguilds:pool_p8_celestial_magic_binary_orbit");
        draw(canvas, "linger_orbit", orbit, row.add(-1.5, 1.3, -.4), new Vec3(1, 0, 0), age + 8, 40, clock, 1);
        draw(canvas, "linger_line", orbit, row.add(0, .7, -2.4), new Vec3(0, 1.4, -2.2), age + 8, 40, clock, 1);
    }
}
