package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** A ten-second batch of normal effect payloads delivered to the client bench, at one "Magic effects" setting or with none. */
final class CrowdLoadScene {
    static final int TICKS = 200;
    private static final int CASTERS = 20, PERIOD = 24, CAPTURE_TICK = 104;
    private static final List<String> MOVES = List.of(
            "purple_rain", "soul_extinctor", "fire_dragons_roar", "beast_soul_roar");

    private final RemotePlayer[] players = new RemotePlayer[CASTERS];
    private final MoveDef[] moves = new MoveDef[CASTERS];
    private final List<Long> frames = new ArrayList<>();
    private final Vec3 origin;
    private final Path output;
    private final List<Long> drawing = new ArrayList<>(), shaping = new ArrayList<>(), scattering = new ArrayList<>(),
            sending = new ArrayList<>();
    private final String name;
    private final FxBudget.Level level;
    private long lastFrame;
    private int tick, peakLive, peakPlayer, peakRegular, peakHeavy, peakShapes, peakDecals, casts;
    private boolean screenshot;

    CrowdLoadScene(Minecraft mc, Vec3 origin, Path output) {
        this(mc, origin, output, "crowd-20", FxBudget.Level.FULL);
    }

    /** With no {@code level} the same players stand there without casting: what the scene costs by itself. */
    CrowdLoadScene(Minecraft mc, Vec3 origin, Path output, String name, FxBudget.Level level) {
        this.origin = origin;
        this.output = output;
        this.name = name;
        this.level = level;
        MagicFx.clear();
        MagicFx.PARTICLES.budget().level(level == null ? FxBudget.Level.FULL : level);
        for (int i = 0; i < CASTERS; i++) {
            String mage = "CrowdMage" + i;
            var profile = new GameProfile(UUID.nameUUIDFromBytes(mage.getBytes(StandardCharsets.UTF_8)), mage);
            var player = new RemotePlayer(mc.level, profile);
            Vec3 at = origin.add((i % 5 - 2) * 2.8, 0, i / 5 * 2.8);
            player.moveTo(at.x, at.y, at.z, 0, 0);
            mc.level.addEntity(player);
            players[i] = player;
            moves[i] = MagicKits.def("arcaneguilds:" + MOVES.get(i % MOVES.size()));
        }
    }

    /** Frame intervals from the same render phase. The screenshot frame is excluded. */
    void rendered(int shapes, long shapeNanos, long particleNanos, long sendNanos) {
        long now = System.nanoTime();
        if (lastFrame != 0) {
            frames.add(now - lastFrame);
            drawing.add(shapeNanos + particleNanos + sendNanos);
            shaping.add(shapeNanos);
            scattering.add(particleNanos);
            sending.add(sendNanos);
        }
        lastFrame = now;
        peakShapes = Math.max(peakShapes, shapes);
    }

    boolean tick(Minecraft mc) {
        if (tick == CAPTURE_TICK) capture(mc);
        int phase = tick % PERIOD;
        long stamp = tick / PERIOD;
        for (int i = 0; i < CASTERS; i++) {
            var m = moves[i];
            if (m == null || level == null) continue;
            var player = players[i];
            int owner = player.getId();
            Vec3 hand = player.position().add(0, 1.4, 0);
            Vec3 target = origin.add((i % 5 - 2) * 2.5, 1, 11 + i / 5 * 1.6);
            boolean heavy = (i & 1) != 0;
            if (phase == 0) {
                casts++;
                LedgerEffects.receive(LookScenes.fx(m, "tell", owner, hand, target, 4, 1, stamp));
            }
            if (phase == 4) {
                for (int strand = 0; strand < 3; strand++) {
                    LedgerEffects.receive(LookScenes.fx(m, "strike", owner,
                            hand.add((strand - 1) * .2, 0, 0), target.add((strand - 1) * .45, 0, 0),
                            12, .7, stamp));
                }
            }
            if (phase == 7) {
                for (int hit = 0; hit < 5; hit++) {
                    Vec3 impact = target.add((hit - 2) * .45, 0, 0);
                    LedgerEffects.receive(LookScenes.fx(m, "hit", owner, impact, impact, 1, heavy ? 1 : 0, stamp));
                }
            }
            var particles = MagicFx.PARTICLES;
            peakPlayer = Math.max(peakPlayer, particles.liveFrom(owner));
            for (long cast = Math.max(0, stamp - 2); cast <= stamp; cast++) {
                int count = particles.liveFromCast(owner, cast);
                if (heavy) peakHeavy = Math.max(peakHeavy, count);
                else peakRegular = Math.max(peakRegular, count);
            }
        }
        peakLive = Math.max(peakLive, MagicFx.PARTICLES.live());
        peakDecals = Math.max(peakDecals, ImpactFx.DECALS.live());
        return ++tick >= TICKS;
    }

    private void capture(Minecraft mc) {
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(output);
            image.writeToFile(output.resolve(name + ".png").toFile());
            screenshot = true;
        } catch (IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Could not save crowd-20 screenshot", e);
        }
        lastFrame = 0;
    }

    /** One table row: frame times, and how much of a frame our own drawing takes (spell shapes / particles and impacts / handing it over). */
    String row() {
        return String.format(Locale.ROOT, "| %s | %d | %.2f | %.2f | %.2f | %.2f | %.2f / %.2f / %.2f |", name, frames.size(),
                percentile(frames, .5), percentile(frames, .95), percentile(drawing, .5), percentile(drawing, .95),
                percentile(shaping, .95), percentile(scattering, .95), percentile(sending, .95));
    }

    private static double percentile(List<Long> nanos, double share) {
        if (nanos.isEmpty()) return 0;
        var sorted = nanos.stream().sorted().toList();
        return sorted.get((int) Math.ceil(sorted.size() * share) - 1) / 1e6;
    }

    String finish(Minecraft mc) {
        for (var player : players) mc.level.removeEntity(player.getId(), Entity.RemovalReason.DISCARDED);
        MagicFx.clear();
        MagicFx.PARTICLES.budget().level(FxBudget.Level.FULL);
        var sorted = frames.stream().mapToLong(Long::longValue).sorted().toArray();
        double avg = frames.stream().mapToLong(Long::longValue).average().orElse(0) / 1e6;
        double p95 = sorted.length == 0 ? 0 : sorted[(int) Math.ceil(sorted.length * .95) - 1] / 1e6;
        boolean ok = casts == CASTERS * ((TICKS - 1) / PERIOD + 1) && screenshot && sorted.length >= 20
                && peakLive > 0 && peakRegular > 0 && peakHeavy > 0 && peakShapes > 0 && peakDecals > 0
                && peakLive <= FxBudget.TOTAL && peakPlayer <= FxBudget.PER_PLAYER
                && peakRegular <= FxBudget.PER_CAST && peakHeavy <= FxBudget.PER_CAST_HEAVY
                && peakShapes <= FxBudget.SHAPES && peakDecals <= FxBudget.DECALS;
        return String.format(Locale.ROOT, """
                | Crowd-20 client metric | Measured | Cap |
                | --- | ---: | ---: |
                | Client ticks | %d | |
                | Stand-in casts | %d | |
                | Frame samples | %d | |
                | Average frame ms | %.3f | |
                | p95 frame ms | %.3f | |
                | Live particles | %d | %d |
                | Particles from one player | %d | %d |
                | Particles from a regular cast | %d | %d |
                | Particles from a heavy cast | %d | %d |
                | Rendered spell shapes | %d | %d |
                | Live decals | %d | %d |

                result=%s
                """, tick, casts, sorted.length, avg, p95, peakLive, FxBudget.TOTAL, peakPlayer, FxBudget.PER_PLAYER,
                peakRegular, FxBudget.PER_CAST, peakHeavy, FxBudget.PER_CAST_HEAVY, peakShapes, FxBudget.SHAPES,
                peakDecals, FxBudget.DECALS, ok ? "PASS" : "FAIL");
    }
}
