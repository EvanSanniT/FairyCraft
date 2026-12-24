package com.arcaneguilds.quest;

import net.minecraft.util.Mth;

/**
 * Fiore's outer provinces: twelve great biomes in a ring round the hub map's country, each some 1,500 blocks across and set
 * where the show's Fiore has its like, so the kingdom reaches 3,000 blocks from the city. They lie on the land the world makes by itself;
 * where that would be open sea, new land rises, so Fiore stays one mainland. The south-west stays sea, as in the show.
 *
 * <p>Only land that nobody has seen yet is shaped, while it is being made: near older land the new ground sinks to a shore.
 * This class is the drawing alone; {@link WildLands} asks it.</p>
 */
final class Provinces {
    private Provinces() {}

    /** Blocks from the middle of the world to where Fiore ends and the wilds begin. */
    static final int OUTER = 3000;
    /** Within this many blocks of older land the new ground goes down to the shore. */
    static final int SHORE = 150;

    /** A province: its biome and its middle. */
    record Province(String biome, int x, int z) {}

    /** Clockwise from the north. Each continues the country that lies there on the mainland, or is new to that side. */
    static final Province[] ALL = {
            new Province("hakobe_snowfields", 0, -2100), new Province("lacrima_vale", 1150, -2050), new Province("ashen_wastes", 2050, -1400),
            new Province("desierto", 2350, -300), new Province("clover_canyonlands", 2200, 800), new Province("clover_hills", 1650, 1700),
            new Province("tenrou_jungle", 700, 2250), new Province("crocus_fields", -350, 2300), new Province("oshibana_woods", -2100, 1230),
            new Province("worth_woodsea", -2250, 250), new Province("east_forest", -2100, -950), new Province("moonlit_glade", -1250, -1950)};

    /** The province whose middle is nearest. The caller wanders the spot a little first, so borders aren't straight. */
    static Province at(double x, double z) {
        Province best = ALL[0];
        double least = Double.MAX_VALUE;
        for (var p : ALL) {
            double d = Mth.square(p.x - x) + Mth.square(p.z - z);
            if (d < least) {
                least = d;
                best = p;
            }
        }
        return best;
    }

    /** The middle of a province on Fiore's own map, for the arrow of a request that sends someone there; null elsewhere. */
    static @org.jetbrains.annotations.Nullable QuestPlaces.Place middle(net.minecraft.server.level.ServerLevel level, String biome) {
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD || !QuestWorld.hub()) return null;
        for (var p : ALL) if (p.biome.equals(biome)) return new QuestPlaces.Place(level.dimension(), new net.minecraft.core.BlockPos(p.x, 80, p.z), 200);
        return null;
    }

    static double smooth(double from, double to, double v) {
        double t = Math.clamp((v - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** How much of the Southern Sea a spot is, 0 to 1: the wedge of water to the south-west. */
    static double gulf(double x, double z) {
        double off = Math.abs(Math.toDegrees(Math.atan2(z, x)) - 126);
        return 1 - smooth(14, 23, off);
    }

    /**
     * The ground's height where new land rises from the sea, or 0 for none. {@code inland}: the world's continentalness there
     * (below -0.19 it makes sea). {@code hills} and {@code ridge}: smooth noise from -1 to 1. {@code old}: blocks to the nearest older land.
     */
    static int top(double x, double z, double inland, double hills, double ridge, double old) {
        double far = Math.hypot(x, z) + 110 * (1 + hills);
        if (inland >= -.13 || far >= OUTER) return 0;
        double t = smooth(-.13, -.3, inland) * (1 - gulf(x, z)) * (1 - smooth(OUTER - 260, OUTER, far)) * smooth(8, SHORE, old);
        if (t <= .02) return 0;
        double crest = 1 - Math.abs(ridge), y = 30 + 31 * smooth(0, .22, t) + t * (6 + 7 * (hills + 1) + 24 * crest * crest * crest);
        return (int) Math.round(y);
    }
}
