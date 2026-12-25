package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.cosmetic.GuildMark;

/** Shapes a leader can start the guild's drawing from. */
enum MarkShapes {
    STAR("Star") {
        @Override
        boolean ink(double x, double y) {
            // Five points: inside when the point is within the edge between a tip and the notch next to it.
            double a = Math.atan2(x, -y - .06), r = Math.hypot(x, y + .06), step = Math.PI / 5;
            double part = Math.abs(Math.IEEEremainder(a, 2 * step));
            double tip = 1, notch = .42;
            return r * (notch * Math.sin(step - part) + tip * Math.sin(part)) <= tip * notch * Math.sin(step);
        }
    },
    MOON("Moon") {
        @Override
        boolean ink(double x, double y) {
            return Math.hypot(x, y) <= .95 && Math.hypot(x - .42, y + .12) > .74;
        }
    },
    FLAME("Flame") {
        @Override
        boolean ink(double x, double y) {
            double h = (y + 1) / 2;                       // 0 at the tip, 1 at the base
            double sway = .22 * Math.sin(h * 5.2) * (1 - h);
            double wide = h < .68 ? .72 * Math.pow(h / .68, 1.25) : .72 * Math.sqrt(Math.max(0, 1 - Math.pow((h - .68) / .32, 2)));
            boolean core = h > .55 && Math.abs(x - .02) < .3 * Math.sin((h - .55) / .45 * Math.PI) && h < .97;
            return Math.abs(x - sway) <= wide && !core;
        }
    },
    SHIELD("Shield") {
        @Override
        boolean ink(double x, double y) {
            double out = edge(y, .82), in = edge(y + .02, .56);
            return y > -.92 && Math.abs(x) <= out && !(y > -.68 && y < .5 && Math.abs(x) <= in);
        }

        private double edge(double y, double wide) {
            return y < 0 ? wide : wide * Math.sqrt(Math.max(0, 1 - y * y / .95));
        }
    },
    WINGS("Wings") {
        @Override
        boolean ink(double x, double y) {
            double a = Math.abs(x);
            if (a < .1) return y > -.45 && y < .75;
            double top = -.85 + 1.1 * Math.pow(1 - a, 2), feather = .16 * Math.abs(Math.sin(a * 9));
            return a < .97 && y > top && y < .55 - a * .75 + feather;
        }
    };

    final String label;

    MarkShapes(String label) {
        this.label = label;
    }

    /** Whether there is ink at {@code x, y}, both -1 to 1, y down. */
    abstract boolean ink(double x, double y);

    boolean[] cells() {
        int n = GuildMark.SIZE;
        var out = new boolean[n * n];
        for (int i = 0; i < out.length; i++) out[i] = ink((i % n + .5) / n * 2 - 1, (i / n + .5) / n * 2 - 1);
        return out;
    }
}
