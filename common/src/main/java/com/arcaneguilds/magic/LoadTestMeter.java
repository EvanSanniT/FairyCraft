package com.arcaneguilds.magic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Server-thread metrics enabled only inside the dedicated 20-mage GameTest JVM. */
public final class LoadTestMeter {
    private static final boolean OPT_IN = Boolean.getBoolean("fairycraft.loadTest");
    private static LoadTestMeter active;

    private record Cost(long nanos, int count) {
        double mean() { return (double) nanos / count; }
    }

    private final List<ServerPlayer> players = new ArrayList<>();
    private final Set<Integer> bots = new HashSet<>();
    private final IdentityHashMap<CompoundTag, Boolean> effectTags = new IdentityHashMap<>();
    private final Map<String, Cost> costs = new HashMap<>();
    private final long[] total, casting, hitsTime;
    private int sample, casts, hits, hitDepth, effects, deliveries, peakShots, peakEntities;
    private long castingNanos, hitNanos;

    public LoadTestMeter(int ticks) {
        total = new long[ticks];
        casting = new long[ticks];
        hitsTime = new long[ticks];
    }

    /** A bot that joined as a player: the server already ticks its magic, so it is only counted here. */
    public void addConnected(ServerPlayer bot) {
        bots.add(bot.getId());
    }

    public void addBot(ServerPlayer bot) {
        bots.add(bot.getId());
        players.add(bot);
    }

    static List<ServerPlayer> players() { return active.players; }
    public boolean isBot(int entityId) { return bots.contains(entityId); }

    public void start() {
        if (!OPT_IN || active != null) throw new IllegalStateException("Load test meter unavailable");
        active = this;
    }

    public void stop() { active = null; }

    static boolean enabled() { return OPT_IN && active != null; }

    static void cast(ServerPlayer player, String move, long nanos) {
        var meter = active;
        if (!meter.isBot(player.getId())) return;
        meter.casts++;
        meter.costs.merge(move, new Cost(nanos, 1), (a, b) -> new Cost(a.nanos + b.nanos, a.count + b.count));
    }

    static long beginHit() {
        return active.hitDepth++ == 0 ? System.nanoTime() : 0;
    }

    static void endHit(ServerPlayer player, long start, boolean landed) {
        var meter = active;
        meter.hitDepth--;
        if (start != 0) meter.hitNanos += System.nanoTime() - start;
        if (landed && meter.isBot(player.getId())) meter.hits++;
    }

    static void castingTick(long nanos, int shots) {
        active.castingNanos += nanos;
        active.peakShots = Math.max(active.peakShots, shots);
    }

    /** Count send attempts before a fake player's connection drops them. Tag identity deduplicates fan-out. */
    public static void effect(ServerPlayer recipient, CompoundTag tag) {
        var meter = active;
        if (meter == null || !meter.isBot(recipient.getId()) || !meter.isBot(tag.getInt("owner"))) return;
        meter.deliveries++;
        if (meter.effectTags.put(tag, Boolean.TRUE) == null) meter.effects++;
    }

    public void sample(long fullTick, int liveEntities) {
        total[sample] = fullTick;
        casting[sample] = castingNanos;
        hitsTime[sample] = hitNanos;
        sample++;
        castingNanos = hitNanos = 0;
        effectTags.clear();
        peakEntities = Math.max(peakEntities, liveEntities);
    }

    public int samples() { return sample; }
    public int casts() { return casts; }
    public int hits() { return hits; }
    public int deliveries() { return deliveries; }
    public double tickMax() { return percentile(sorted(total), 1) / 1e6; }
    public double tickP95() { return percentile(sorted(total), .95) / 1e6; }

    public String report() {
        var out = new StringBuilder("""
                | Server metric | p50 ms | p95 ms | p99 ms | max ms |
                | --- | ---: | ---: | ---: | ---: |
                """);
        row(out, "Server tick including post-tick handlers", total);
        row(out, "Casting.tick", casting);
        row(out, "Hit resolution (overlaps Casting.tick)", hitsTime);
        out.append(String.format(Locale.ROOT, """

                | Workload | Count |
                | --- | ---: |
                | Sampled ticks | %d |
                | Committed casts | %d |
                | Damage hits | %d |
                | Peak live simulated spell projectiles | %d |
                | Peak live mod entities or bot-owned projectiles | %d |
                | Logical effect messages | %d |
                | Recipient effect send attempts | %d |
                | Logical effect messages per committed cast | %.2f |
                | Recipient effect attempts per committed cast | %.2f |

                | Slowest synchronous cast commits | Samples | Mean ms |
                | --- | ---: | ---: |
                """, sample, casts, hits, peakShots, peakEntities, effects, deliveries,
                (double) effects / Math.max(1, casts), (double) deliveries / Math.max(1, casts)));
        costs.entrySet().stream()
                .sorted(Comparator.<Map.Entry<String, Cost>>comparingDouble(entry -> entry.getValue().mean())
                        .reversed().thenComparing(Map.Entry::getKey))
                .limit(5)
                .forEach(entry -> out.append(String.format(Locale.ROOT, "| %s | %d | %.3f |%n",
                        entry.getKey(), entry.getValue().count, entry.getValue().mean() / 1e6)));
        return out.toString();
    }

    private void row(StringBuilder out, String name, long[] samples) {
        var sorted = sorted(samples);
        out.append(String.format(Locale.ROOT, "| %s | %.3f | %.3f | %.3f | %.3f |%n", name,
                percentile(sorted, .50) / 1e6, percentile(sorted, .95) / 1e6,
                percentile(sorted, .99) / 1e6, sorted[sorted.length - 1] / 1e6));
    }

    private long[] sorted(long[] values) {
        var sorted = Arrays.copyOf(values, sample);
        Arrays.sort(sorted);
        return sorted;
    }

    private static long percentile(long[] sorted, double quantile) {
        return sorted[(int) Math.ceil(quantile * sorted.length) - 1];
    }
}
