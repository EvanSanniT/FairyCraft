package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.city.RoyalCity;
import com.arcaneguilds.world.edolas.city.RoyalCityRules;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** E2.1: raises the whole Royal City, checks it stands as drawn, then has a player run every jump of the Spire Climb. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class SpireClimbTests {
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    /** A survival player moved by its own keys (a ServerPlayer only moves when a client says so). */
    private static final class Runner extends Player {
        Runner(ServerLevel level) {
            super(level, BlockPos.ZERO, 0, new GameProfile(new UUID(0, 45), "runner"));
        }

        @Override public boolean isSpectator() { return false; }

        @Override public boolean isCreative() { return false; }

        @Override public boolean isControlledByLocalInstance() { return true; }

        void put(double x, double y, double z) {
            moveTo(x, y, z, 0, 0);
            setDeltaMovement(Vec3.ZERO);
            for (int i = 0; i < 3; i++) tick(0, false, false);           // falls onto the block: one tick to start, one to land
        }

        /** One tick with the keys held; heading in radians from +x. */
        void keys(double heading, boolean forward, boolean jump) {
            setYRot((float) (Math.toDegrees(heading) - 90));
            setSprinting(forward);
            zza = forward ? 1 : 0;
            xxa = 0;
            setJumping(jump);
        }

        void tick(double heading, boolean forward, boolean jump) {
            keys(heading, forward, jump);
            aiStep();
        }
    }

    private static JsonArray read(GameTestHelper h, String file) {
        var id = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "edolas/" + file);
        try (var in = h.getLevel().getServer().getResourceManager().getResourceOrThrow(id).open()) {
            JsonElement e = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            return e.isJsonArray() ? e.getAsJsonArray() : e.getAsJsonObject().getAsJsonArray("course");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static double[] numbers(JsonArray a) {
        double[] out = new double[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsDouble();
        return out;
    }

    /** What the layout says stands at each place, from its boxes in order. */
    private static Map<BlockPos, BlockState> drawn(RoyalCityRules.Layout l) throws Exception {
        var states = new HashMap<String, BlockState>();
        var out = new HashMap<BlockPos, BlockState>();
        for (var b : l.boxes()) {
            var state = states.get(b.block());
            if (state == null) states.put(b.block(), state = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), b.block(), false).blockState());
            for (int x = b.x0(); x <= b.x1(); x++)
                for (int y = b.y0(); y <= b.y1(); y++)
                    for (int z = b.z0(); z <= b.z1(); z++)
                        if (b.sets(x, y, z)) out.put(new BlockPos(x, y, z), state);
        }
        return out;
    }

    /** One try at a jump along a line {x, z, heading, run-up, turn, forward ticks, turn start, most it turns}, as in JumpSim. */
    private static boolean lands(Runner p, BlockPos o, double[] from, double[] to, double[] ladder, double[] a) {
        p.put(o.getX() + a[0], o.getY() + from[4], o.getZ() + a[1]);
        if (!p.onGround()) return false;
        for (int t = 0; t < Math.round(a[3]); t++) {
            p.tick(a[2], true, false);
            if (!p.onGround()) return false;
        }
        double low = Math.min(from[4], to != null ? to[4] : ladder[2]) - 1;
        for (int t = 0; t < 40 && p.getY() - o.getY() > low; t++) {
            p.tick(a[2] + Mth.clamp(Math.max(0, t - a[6]) * a[4], -a[7], a[7]), t < a[5], t == 0);
            double x = p.getX() - o.getX(), y = p.getY() - o.getY(), z = p.getZ() - o.getZ();
            if (to == null) {
                if (Mth.floor(x) == ladder[0] && Mth.floor(z) == ladder[1] && y >= ladder[2] && y < ladder[3] + 1) return p.onClimbable();
                if (p.onGround()) return false;
            } else if (p.onGround())
                return Math.abs(y - to[4]) < 0.01 && x > to[0] - .3 && x < to[2] + .3 && z > to[1] - .3 && z < to[3] + .3;
        }
        return false;
    }

    @GameTest(template = "empty", batch = "royal-city", timeoutTicks = 400)
    public static void theCityStandsAsDrawnAndEveryJumpOfTheClimbCanBeMade(GameTestHelper h) throws Exception {
        var level = h.getLevel();
        var l = RoyalCity.layout(level.getServer());
        var o = new BlockPos(6000, 100, 6000);
        long t0 = System.nanoTime();
        RoyalCity.raiseNow(level, o, l);
        LOGGER.info("Royal City raised in {} ms", (System.nanoTime() - t0) / 1_000_000);
        var drawn = drawn(l);

        var course = read(h, "royal_city.json");
        var lines = read(h, "spire_lines.json");
        var runner = new Runner(level);
        var r = new Random(5);
        var missed = new ArrayList<String>();
        for (int i = 0; i < course.size(); i++) {
            var j = course.get(i).getAsJsonObject();
            double[] from = numbers(j.getAsJsonArray("from")), to = j.has("to") ? numbers(j.getAsJsonArray("to")) : null,
                    ladder = j.has("ladder") ? numbers(j.getAsJsonArray("ladder")) : null, line = numbers(lines.get(i).getAsJsonObject().getAsJsonArray("line"));
            int tries = 100, hit = 0;
            boolean exact = lands(runner, o, from, to, ladder, line);
            for (int k = 0; k < tries; k++) {                 // the same jump with a person's small errors
                double[] b = {line[0] + r.nextGaussian() * .08, line[1] + r.nextGaussian() * .08, line[2] + Math.toRadians(r.nextGaussian() * 3),
                        Math.max(0, line[3] + Math.round(r.nextGaussian() * .8)), line[4] * (1 + r.nextGaussian() * .12), line[5] + Math.round(r.nextGaussian() * 1.2), line[6], line[7]};
                if (lands(runner, o, from, to, ladder, b)) hit++;
            }
            String name = lines.get(i).getAsJsonObject().get("name").getAsString();
            LOGGER.info("Spire Climb {}: {} exact, {}% with small errors", name, exact ? "lands" : "misses", hit);
            if (!exact && hit < 5) missed.add(name);
        }
        h.assertTrue(missed.isEmpty(), "a player can't make: " + missed);

        h.runAfterDelay(60, () -> {                           // time for loose water to run and unsupported blocks to drop
            var wrong = new ArrayList<String>();
            int count = 0;
            for (var e : drawn.entrySet()) {
                var is = level.getBlockState(o.offset(e.getKey()));
                if (is != e.getValue() && count++ < 12) wrong.add(e.getKey().toShortString() + " is " + is + ", not " + e.getValue());
            }
            h.assertTrue(count == 0, count + " blocks differ: " + wrong);
            var loose = new java.util.TreeMap<String, Integer>();  // blocks that would pop off at the first update beside them
            for (var e : drawn.entrySet())
                if (!e.getValue().canSurvive(level, o.offset(e.getKey()))) {
                    boolean hangs = e.getValue().toString().contains("hanging=true");
                    var held = drawn.get(hangs ? e.getKey().above() : e.getKey().below());
                    if (loose.merge(BuiltInRegistries.BLOCK.getKey(e.getValue().getBlock()) + (hangs ? " under " : " on ") + held, 1, Integer::sum) == 1)
                        wrong.add(e.getKey().toShortString() + " " + e.getValue());
                }
            h.assertTrue(loose.isEmpty(), "blocks with nothing to hold them: " + loose + ", for example " + wrong);
            var box = new AABB(Vec3.atLowerCornerOf(o.offset(-8, -12, -8)), Vec3.atLowerCornerOf(o.offset(200, 65, 200)));
            h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, box).isEmpty(), "blocks dropped as items");
            h.succeed();
        });
    }
}
