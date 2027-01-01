package com.arcaneguilds.world.spirit;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.progress.Progression;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The twelve Star Climbs: a parkour course round each Zodiac Isle, from a gold plate beside the gate, over three rest
 * platforms, to the crown above (built by {@code tools/art/spirit/climbs.py}, which tries every jump). Stand on the plate
 * and the clock runs. Miss a stone and the stars set you back on your last platform. Everything is said over the
 * hotbar, never in the chat. Four keepers take the climb as their trial and add a rule of their own: see {@link
 * ZodiacRules#climbRule}.
 *
 * <p>Server cost: every tick for players on a climb, every half second for players near a plate. Runs live in memory.
 */
public final class StarClimb {
    private StarClimb() {}

    static final String BEST = "arcaneguilds.zodiac_climb_";
    /** Below the stone you left by this much, you have missed. */
    private static final double MISSED = 2.6;
    private static final int LONGEST = 15 * 60 * 20;

    /** A climb's spots, each the place a player's feet go: stone 0 is the plate, the last one the crown. */
    public record Course(List<BlockPos> stones, List<Integer> rests) {
        int last() {
            return stones.size() - 1;
        }

        /** How many platforms lie at or before a stone. */
        int restsBy(int stone) {
            int n = 0;
            for (int r : rests) if (r <= stone) n++;
            return n;
        }

        /** The stone a player stands on, or -1. Platforms and the crown are wider. */
        int under(double x, double y, double z) {
            for (int i = 0; i < stones.size(); i++) {
                BlockPos s = stones.get(i);
                double wide = .81 + (i == last() ? 2.7 : rests.contains(i) ? 1 : 0);
                if (Math.abs(y - s.getY()) < .05 && Math.abs(x - s.getX() - .5) < wide && Math.abs(z - s.getZ() - .5) < wide) return i;
            }
            return -1;
        }
    }

    static final class Run {
        final int sign;
        final Course course;
        long begun;
        int stone, rest, falls, stood;
        float yaw;

        Run(int sign, Course course, long now, float yaw) {
            this.sign = sign;
            this.course = course;
            this.begun = now;
            this.yaw = yaw;
        }
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();
    private static final Course[] COURSES = new Course[12];
    private static BuildsKey built;
    /** The Twins' stones between the first two platforms, as they look when they stand. */
    private static final Map<BlockPos, BlockState> TWINS = new HashMap<>();

    private record BuildsKey(Object layout) {}

    public static Course course(MinecraftServer server, int sign) {
        var layout = SpiritBuilds.layout(server);
        if (built == null || built.layout != layout) {
            java.util.Arrays.fill(COURSES, null);
            built = new BuildsKey(layout);
        }
        if (COURSES[sign] == null) COURSES[sign] = read(layout, ZodiacRules.IDS.get(sign));
        return COURSES[sign];
    }

    static Course read(com.arcaneguilds.world.BuildLayout.Layout layout, String id) {
        List<BlockPos> stones = new ArrayList<>();
        List<Integer> rests = new ArrayList<>();
        BlockPos start = layout.spot(id + "_climb_start"), top = layout.spot(id + "_climb_top");
        if (start == null || top == null) return new Course(stones, rests);
        stones.add(start);
        for (int i = 1; layout.spot(id + "_climb_" + i) != null; i++) stones.add(layout.spot(id + "_climb_" + i));
        stones.add(top);
        for (int j = 1; layout.spot(id + "_rest_" + j) != null; j++) rests.add(stones.indexOf(layout.spot(id + "_rest_" + j)));
        return new Course(stones, rests);
    }

    public static boolean running(ServerPlayer p) {
        return RUNS.containsKey(p.getUUID());
    }

    /** The sign whose climb a player is on, or -1. */
    public static int sign(ServerPlayer p) {
        Run r = RUNS.get(p.getUUID());
        return r == null ? -1 : r.sign;
    }

    /** Platforms reached on the climb a player is on, or -1. */
    public static int rest(ServerPlayer p) {
        Run r = RUNS.get(p.getUUID());
        return r == null ? -1 : r.rest;
    }

    /** Movement magic stays off on a climb and in a keeper's trial. True when this blocked one. */
    public static boolean blocksTravel(ServerPlayer p) {
        if (!running(p) && !ZodiacIsles.inTrial(p)) return false;
        say(p, running(p) ? sign(p) : ZodiacIsles.trialSign(p), "Here you go on foot.");
        return true;
    }

    private static void say(ServerPlayer p, int sign, String text) {
        p.displayClientMessage(Component.literal(text).withStyle(s -> s.withColor(ZodiacRules.COLOURS[sign])), true);
    }

    // ---- start and end ----

    /** Carries a player to a climb's plate and starts it (from a keeper whose trial it is). */
    public static boolean begin(ServerPlayer p, int sign) {
        ServerLevel level = p.server.getLevel(SpiritWorld.LEVEL);
        Course c = course(p.server, sign);
        if (level == null || c.stones.size() < 3) return false;
        p.teleportTo(level, c.stones.get(0).getX() + .5, c.stones.get(0).getY(), c.stones.get(0).getZ() + .5, facing(c, 0), 0);
        start(p, sign, c);
        return true;
    }

    private static void start(ServerPlayer p, int sign, Course c) {
        if (p.isPassenger() || p.getAbilities().flying || p.isFallFlying()) {
            say(p, sign, "The climb is done on foot.");
            return;
        }
        if (TravelModes.activeMode(p) != null) TravelModes.end(p, false);
        RUNS.put(p.getUUID(), new Run(sign, c, p.serverLevel().getGameTime(), facing(c, 0)));
        p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, .8f, 1.4f);
    }

    private static float facing(Course c, int stone) {
        BlockPos a = c.stones.get(stone), b = c.stones.get(Math.min(stone + 1, c.last()));
        return (float) Math.toDegrees(Math.atan2(b.getZ() - a.getZ(), b.getX() - a.getX())) - 90;
    }

    /** Ends a climb with no time. */
    public static void stop(ServerPlayer p, String why) {
        Run r = RUNS.remove(p.getUUID());
        if (r != null && why != null) say(p, r.sign, why);
    }

    private static void finish(ServerPlayer p, Run r, long now) {
        RUNS.remove(p.getUUID());
        String id = ZodiacRules.IDS.get(r.sign);
        long took = now - r.begun;
        var extra = PlayerStore.INSTANCE.extra(p);
        long best = extra.getLong(BEST + id);
        boolean first = best <= 0, better = first || took < best;
        if (better) extra.putLong(BEST + id, took);
        ServerLevel level = p.serverLevel();
        BlockPos top = r.course.stones.get(r.course.last());
        level.sendParticles(ParticleTypes.FIREWORK, top.getX() + .5, top.getY() + 2, top.getZ() + .5, 60, 1.5, 1, 1.5, .15);
        level.playSound(null, top, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .9f, 1.2f);
        ZodiacIsles.title(p, "Crown of " + ZodiacRules.sign(r.sign), ZodiacRules.time(took) + (first ? "" : better ? " · new best" : " · best " + ZodiacRules.time(best))
                + (r.falls == 0 ? " · no falls" : r.falls == 1 ? " · 1 fall" : " · " + r.falls + " falls"), ZodiacRules.COLOURS[r.sign]);
        if (first) Progression.addXp(p, ZodiacRules.CROWN_XP);
        StarTasks.did(p, StarTaskRules.Type.CLIMB, r.sign);
        if (r.falls <= StarTaskRules.STEADY) StarTasks.did(p, StarTaskRules.Type.STEADY, r.sign);
        if (better && !first) StarTasks.did(p, StarTaskRules.Type.BETTER, r.sign);
        if (ZodiacRules.kind(r.sign) != ZodiacRules.Kind.CLIMB) return;
        if (took <= ZodiacRules.Kind.CLIMB.ticks) ZodiacIsles.cleared(p, r.sign, took, false);
        else if (!ZodiacIsles.hasMark(p, r.sign))
            say(p, r.sign, "The keeper's time is " + ZodiacRules.time(ZodiacRules.Kind.CLIMB.ticks) + ". Once more, a little faster.");
    }

    // ---- each tick ----

    public static void tick(MinecraftServer server) {
        ServerLevel level = server.getLevel(SpiritWorld.LEVEL);
        if (level == null || level.players().isEmpty() && RUNS.isEmpty() && TWINS.isEmpty()) return;
        long now = level.getGameTime();
        for (var e : List.copyOf(RUNS.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || p.level() != level) RUNS.remove(e.getKey());
            else climb(level, p, e.getValue(), now);
        }
        if (now % 2 == 0) twins(level, now);
        if (now % 10 != 6) return;
        for (ServerPlayer p : List.copyOf(level.players())) {
            if (p.isSpectator() || ZodiacIsles.inTrial(p)) continue;
            for (int k = 0; k < 12; k++) {
                Course c = course(server, k);
                if (c.stones.isEmpty()) continue;
                BlockPos at = c.stones.get(0);
                double d = p.distanceToSqr(at.getX() + .5, at.getY(), at.getZ() + .5);
                if (d > 32 * 32) continue;
                level.sendParticles(p, ParticleTypes.END_ROD, true, at.getX() + .5, at.getY() + .6, at.getZ() + .5, 2, .15, .5, .15, .005);
                if (!running(p) && c.under(p.getX(), p.getY(), p.getZ()) == 0) start(p, k, c);
            }
        }
    }

    private static void climb(ServerLevel level, ServerPlayer p, Run r, long now) {
        if (p.isSpectator() || p.isPassenger() || p.getAbilities().flying || p.isFallFlying()) {
            stop(p, "The climb is done on foot.");
            return;
        }
        if (TravelModes.activeMode(p) != null) TravelModes.end(p, false);
        if (now - r.begun > LONGEST) {
            stop(p, "The climb has run out of time.");
            return;
        }
        int on = r.course.under(p.getX(), p.getY(), p.getZ());
        if (on == 0) {
            if (r.rest == 0) r.begun = now;                          // the clock starts as you leave the plate
            else {
                start(p, r.sign, r.course);                          // back at the plate: a new climb
                return;
            }
        }
        if (on >= 0 && on <= r.stone + 2) {
            if (on != r.stone) r.stood = 0;
            r.stone = on;
            int rests = r.course.restsBy(on);
            if (rests > r.rest) {
                r.rest = rests;
                p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, .9f, 1 + rests * .15f);
            }
            if (on == r.course.last()) {
                finish(p, r, now);
                return;
            }
            if (r.sign == 7 && on > 0 && !r.course.rests.contains(on)) {
                r.stood++;
                if (r.stood % 6 == 0) level.sendParticles(p, ParticleTypes.WITCH, true, p.getX(), p.getY() + .1, p.getZ(), 1 + r.stood / 8, .3, .1, .3, 0);
                if (r.stood > ZodiacRules.STING) {
                    back(level, p, r, "The sting found you.");
                    return;
                }
            }
        } else if (on >= 0) {
            back(level, p, r, "You skipped a stone.");
            return;
        } else if (r.stone == 0) {
            BlockPos s = r.course.stones.get(0);
            if (p.distanceToSqr(s.getX() + .5, s.getY(), s.getZ() + .5) > 7 * 7) {
                stop(p, null);                                       // wandered off without climbing
                return;
            }
        } else if (p.onGround() || p.getY() < r.course.stones.get(r.stone).getY() - MISSED || p.isInWater()) {
            back(level, p, r, "You missed.");
            return;
        }
        if (now % 4 != 0) return;
        say(p, r.sign, "Platform " + r.rest + "/" + r.course.rests.size() + " · " + ZodiacRules.time(now - r.begun)
                + (r.sign == 4 ? " · falls " + r.falls + "/" + ZodiacRules.PRIDE : ""));
        int next = Math.min(r.stone + 1, r.course.last());           // the next stone glints
        BlockPos n = r.course.stones.get(next);
        level.sendParticles(p, ParticleTypes.END_ROD, true, n.getX() + .5, n.getY() + .3, n.getZ() + .5, 1, .2, .1, .2, .01);
    }

    private static void back(ServerLevel level, ServerPlayer p, Run r, String why) {
        r.falls++;
        if (r.sign == 4 && r.falls > ZodiacRules.PRIDE) {
            BlockPos s = ZodiacIsles.isleSpot(p.server, r.sign, "arrive");
            stop(p, "Four falls. The Lion turns away. Begin again at the plate.");
            if (s != null) set(level, p, s, p.getYRot());
            return;
        }
        int stone = r.rest == 0 ? 0 : r.course.rests.get(r.rest - 1);
        r.stone = stone;
        r.stood = 0;
        set(level, p, r.course.stones.get(stone), facing(r.course, stone));
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, .8f, .7f);
        say(p, r.sign, why + " Back to " + (r.rest == 0 ? "the plate." : "platform " + r.rest + "."));
    }

    private static void set(ServerLevel level, ServerPlayer p, BlockPos at, float yaw) {
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, yaw, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.resetFallDistance();
    }

    /**
     * The Twins' stones take turns while someone is on that climb, and all stand when nobody is. Only blocks of our own
     * build are touched, and each comes back exactly as it was.
     */
    private static void twins(ServerLevel level, long now) {
        boolean anyone = RUNS.values().stream().anyMatch(r -> r.sign == 2);
        if (!anyone) {
            if (TWINS.isEmpty()) return;
            TWINS.forEach((at, state) -> level.setBlock(at, state, Block.UPDATE_CLIENTS));
            TWINS.clear();
            return;
        }
        Course c = course(level.getServer(), 2);
        if (c.rests.size() < 2) return;
        for (int i = c.rests.get(0) + 1; i < c.rests.get(1); i++) {
            BlockPos at = c.stones.get(i).below();
            BlockState there = level.getBlockState(at);
            if (!TWINS.containsKey(at)) TWINS.put(at, there.isAir() ? Blocks.QUARTZ_BRICKS.defaultBlockState() : there);
            boolean stands = ZodiacRules.twinStands(i, now);
            if (stands == !there.isAir()) continue;
            level.setBlock(at, stands ? TWINS.get(at) : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.sendParticles(ParticleTypes.END_ROD, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 4, .3, .3, .3, .01);
            level.playSound(null, at, stands ? SoundEvents.AMETHYST_BLOCK_PLACE : SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.BLOCKS, .6f, stands ? 1.4f : .8f);
        }
    }

    public static void forget(ServerPlayer p) {
        RUNS.remove(p.getUUID());
    }

    /** The server is stopping: the twin stones are put back before the world is saved. */
    public static void stopping(MinecraftServer server) {
        RUNS.clear();
        ServerLevel level = server.getLevel(SpiritWorld.LEVEL);
        if (level != null) twins(level, 0);
    }

    public static void reset() {
        RUNS.clear();
        TWINS.clear();
        built = null;
    }
}
