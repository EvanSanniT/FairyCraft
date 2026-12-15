package com.arcaneguilds.magic.progress;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.MagicData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Step 2.5 personal bests for the Records tab (Evan approved, Dec 9): biggest hit, strongest clash
 * struggle won, most clashes won in one minute, bosses defeated and highest level. Beating one of the
 * first three flashes "New best" on the mage's own screen; the very first value is set quietly.
 */
public final class PersonalBests {
    private PersonalBests() {}

    public enum Kind {
        BIGGEST_HIT("Biggest hit"),
        STRONGEST_STRUGGLE("Strongest struggle win"),
        CLASHES_MINUTE("Most clashes won in a minute"),
        BOSSES("Bosses defeated"),
        HIGHEST_LEVEL("Highest level");

        public final String label;

        Kind(String label) {
            this.label = label;
        }

        /** Only true bests flash; counters (bosses) and levels (rank-up has its own moment) do not. */
        public boolean flashes() {
            return this == BIGGEST_HIT || this == STRONGEST_STRUGGLE || this == CLASHES_MINUTE;
        }
    }

    /** One clash-per-minute window, in ticks. */
    public static final int MINUTE = 1200;
    /** At most one "New best" flash per mage in this many ticks, so a burst of hits shows once. */
    public static final int FLASH_GAP = 60;

    /** The result of offering a value: the records to keep and whether it beat a previous best. */
    public record Update(MagicData.Records records, boolean improved, boolean newBest) {}

    /**
     * Pure rule, unit-tested: offers {@code value} for {@code kind}. Bests improve when the value is
     * higher by at least 1 (so rounding noise never flashes); {@code BOSSES} adds {@code value}.
     * {@code newBest} is true only when a non-zero previous best was beaten for a kind that flashes.
     */
    public static Update offer(MagicData.Records r, Kind kind, double value) {
        if (r == null) r = MagicData.Records.EMPTY;
        if (!(value > 0) || Double.isInfinite(value)) return new Update(r, false, false);
        return switch (kind) {
            case BIGGEST_HIT -> best(r, kind, r.biggestHit(), value,
                    new MagicData.Records((float) value, r.strongestStruggle(), r.mostClashesMinute(),
                            r.bossesDefeated(), r.highestLevel(), r.raids(), r.raidDetails()));
            case STRONGEST_STRUGGLE -> best(r, kind, r.strongestStruggle(), value,
                    new MagicData.Records(r.biggestHit(), (float) value, r.mostClashesMinute(),
                            r.bossesDefeated(), r.highestLevel(), r.raids(), r.raidDetails()));
            case CLASHES_MINUTE -> best(r, kind, r.mostClashesMinute(), Math.floor(value),
                    new MagicData.Records(r.biggestHit(), r.strongestStruggle(), (int) value,
                            r.bossesDefeated(), r.highestLevel(), r.raids(), r.raidDetails()));
            case HIGHEST_LEVEL -> best(r, kind, r.highestLevel(), Math.floor(value),
                    new MagicData.Records(r.biggestHit(), r.strongestStruggle(), r.mostClashesMinute(),
                            r.bossesDefeated(), (int) value, r.raids(), r.raidDetails()));
            case BOSSES -> new Update(new MagicData.Records(r.biggestHit(), r.strongestStruggle(),
                    r.mostClashesMinute(), (int) Math.min(Integer.MAX_VALUE, (long) r.bossesDefeated() + (long) value),
                    r.highestLevel(), r.raids(), r.raidDetails()), true, false);
        };
    }

    private static Update best(MagicData.Records r, Kind kind, double previous, double value, MagicData.Records next) {
        if (value < previous + 1) return new Update(r, false, false);
        return new Update(next, true, kind.flashes() && previous > 0);
    }

    private static final Map<UUID, Deque<Long>> CLASH_WINDOWS = new HashMap<>();
    private static final Map<UUID, Long> LAST_FLASH = new HashMap<>();

    public static void reset() {
        CLASH_WINDOWS.clear();
        LAST_FLASH.clear();
    }

    /** Pure rule, unit-tested: records a clash win at {@code now} and returns wins in the last minute. */
    public static int clashesInWindow(Deque<Long> window, long now) {
        window.addLast(now);
        while (!window.isEmpty() && now - window.peekFirst() >= MINUTE) window.pollFirst();
        return window.size();
    }

    public static void onHit(ServerPlayer p, float dealt) {
        record(p, Kind.BIGGEST_HIT, dealt);
    }

    public static void onStruggleWin(ServerPlayer p, float power) {
        record(p, Kind.STRONGEST_STRUGGLE, power);
    }

    public static void onClashWin(ServerPlayer p) {
        if (p == null || p.server == null) return;
        long now = p.server.overworld().getGameTime();
        if (CLASH_WINDOWS.size() > 512) CLASH_WINDOWS.clear();
        int n = clashesInWindow(CLASH_WINDOWS.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>()), now);
        record(p, Kind.CLASHES_MINUTE, n);
    }

    public static void onBossKill(ServerPlayer p) {
        record(p, Kind.BOSSES, 1);
    }

    public static void onLevel(ServerPlayer p, int level) {
        record(p, Kind.HIGHEST_LEVEL, level);
    }

    private static void record(ServerPlayer p, Kind kind, double value) {
        if (p == null) return;
        MagicData d = PlayerStore.INSTANCE.magic(p);
        if (!d.hasChosen()) return;
        Update u = offer(d.records(), kind, value);
        if (!u.improved()) return;
        d.setRecords(u.records());
        if (!u.newBest() || p.server == null) return;
        long now = p.server.overworld().getGameTime();
        Long last = LAST_FLASH.get(p.getUUID());
        if (last != null && now - last < FLASH_GAP) return;
        if (LAST_FLASH.size() > 512) LAST_FLASH.clear();
        LAST_FLASH.put(p.getUUID(), now);
        var t = new CompoundTag();
        t.putString("phase", "new_best");
        t.putInt("owner", p.getId());
        t.putString("kind", kind.name());
        t.putString("label", kind.label);
        t.putFloat("value", (float) value);
        ModNetwork.sendEffect(p, t);
    }

    /** "168", "46.5": whole numbers stay whole. */
    public static String format(double value) {
        long rounded = Math.round(value);
        if (Math.abs(value - rounded) < 0.05) return Long.toString(rounded);
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }
}
