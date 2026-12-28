package com.arcaneguilds.moderation;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.moderation.ModerationRules.Action;
import com.arcaneguilds.moderation.ModerationRules.Change;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Mute and ban times, block log lines, which changes a rollback undoes, and which backups are kept. */
class ModerationRulesTest {
    @Test
    void durationsReadTheWayStaffTypeThem() {
        assertEquals(30 * ModerationRules.MINUTE, ModerationRules.parseDuration("30m"));
        assertEquals(30 * ModerationRules.MINUTE, ModerationRules.parseDuration("30"));
        assertEquals(2 * ModerationRules.HOUR, ModerationRules.parseDuration("2H"));
        assertEquals(ModerationRules.DAY, ModerationRules.parseDuration("1d"));
        assertEquals(14 * ModerationRules.DAY, ModerationRules.parseDuration("2w"));
        assertEquals(-1, ModerationRules.parseDuration("10s"), "under a minute");
        assertEquals(-1, ModerationRules.parseDuration("0m"));
        assertEquals(-1, ModerationRules.parseDuration("-5m"));
        assertEquals(-1, ModerationRules.parseDuration("2y"));
        assertEquals(-1, ModerationRules.parseDuration("abc"));
        assertEquals(-1, ModerationRules.parseDuration("53w"), "over a year");
        assertEquals(-1, ModerationRules.parseDuration("99999999999999999d"));
    }

    @Test
    void timesReadAsWords() {
        assertEquals("under a minute", ModerationRules.describe(5_000));
        assertEquals("1 minute", ModerationRules.describe(ModerationRules.MINUTE));
        assertEquals("2 hours 5 minutes", ModerationRules.describe(2 * ModerationRules.HOUR + 5 * ModerationRules.MINUTE));
        assertEquals("1 day 3 hours", ModerationRules.describe(ModerationRules.DAY + 3 * ModerationRules.HOUR + 7 * ModerationRules.MINUTE));
    }

    @Test
    void logLinesSurviveTabsAndNewlinesInChestContents() {
        var c = new Change(123L, UUID.randomUUID(), "Grief\\er", "minecraft:overworld", -5, 64, 900, Action.BREAK,
                "minecraft:chest[facing=north]", "minecraft:air", "{Items:[{id:\"a\tb\nc\\\\d\"}]}");
        String line = c.line();
        assertFalse(line.contains("\n"));
        assertEquals(10, line.chars().filter(ch -> ch == '\t').count());
        assertEquals(c, Change.parse(line));
        assertNull(Change.parse("half a line\t12"));
        assertNull(Change.parse(line.replace("BREAK", "NOPE")));
    }

    @Test
    void rollbackTakesOnePlayersRecentChangesNewestFirst() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        var log = List.of(
                change(100, a, 0, 64, 0),
                change(200, b, 1, 64, 0),
                change(300, a, 50, 64, 0),
                change(400, a, 2, 64, 0),
                change(50, a, 3, 64, 0));
        var all = ModerationRules.toUndo(log, a, 90, "minecraft:overworld", 0, 64, 0, -1);
        assertEquals(List.of(400L, 300L, 100L), all.stream().map(Change::time).toList());
        var near = ModerationRules.toUndo(log, a, 90, "minecraft:overworld", 0, 64, 0, 10);
        assertEquals(List.of(400L, 100L), near.stream().map(Change::time).toList());
        assertTrue(ModerationRules.toUndo(log, a, 90, "minecraft:the_nether", 0, 64, 0, 10).isEmpty());
    }

    @Test
    void rollbackTakesTheLaterOfTwoChangesInOneMillisecondFirst() {
        UUID a = UUID.randomUUID();
        var log = List.of(change(100, a, 1, 64, 0), change(100, a, 2, 64, 0), change(90, a, 3, 64, 0));
        assertEquals(List.of(2, 1, 3), ModerationRules.toUndo(log, a, 0, "minecraft:overworld", 0, 64, 0, -1).stream().map(Change::x).toList());
    }

    @Test
    void theNextBackupCountsFromTheLastOneNotFromTheStart() {
        long now = 1_000 * ModerationRules.HOUR;
        assertEquals(now + 6 * ModerationRules.HOUR, ModerationRules.nextBackup(0, 6, now), "none yet");
        assertEquals(now + ModerationRules.HOUR, ModerationRules.nextBackup(now - 5 * ModerationRules.HOUR, 6, now), "a restart doesn't start over");
        assertEquals(now + ModerationRules.FIRST_BACKUP, ModerationRules.nextBackup(now - 50 * ModerationRules.HOUR, 6, now), "overdue: soon, not at once");
        assertEquals(now + 6 * ModerationRules.HOUR, ModerationRules.nextBackup(now + ModerationRules.DAY, 6, now), "a clock that was set back");
    }

    private static Change change(long t, UUID who, int x, int y, int z) {
        return new Change(t, who, "p", "minecraft:overworld", x, y, z, Action.PLACE, "minecraft:air", "minecraft:stone", "");
    }

    @Test
    void logFilesAreOneADayAndKeptTwoWeeks() {
        long now = LocalDate.of(2026, 12, 24).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() + 5 * ModerationRules.HOUR;
        assertEquals("2026-12-24.log", ModerationRules.fileName(now));
        assertEquals(List.of("2026-12-23.log", "2026-12-24.log"), ModerationRules.filesSince(now - 24 * ModerationRules.HOUR, now));
        assertEquals(ModerationRules.KEEP_DAYS + 1, ModerationRules.filesSince(0, now).size());
        assertTrue(ModerationRules.expired("2026-12-01.log", now));
        assertFalse(ModerationRules.expired("2026-12-10.log", now));
        assertFalse(ModerationRules.expired("notes.txt", now));
        assertFalse(ModerationRules.expired("junk.log", now));
    }

    @Test
    void onlyTheNewestBackupsStay() {
        var names = List.of("auto-world-2026-12-24_06-00-00.zip", "auto-world-2026-12-23_18-00-00.zip",
                "auto-world-2026-12-24_00-00-00.zip", "auto-world-2026-12-23_12-00-00.zip");
        assertEquals(List.of("auto-world-2026-12-23_12-00-00.zip", "auto-world-2026-12-23_18-00-00.zip"), ModerationRules.oldBackups(names, 2));
        assertTrue(ModerationRules.oldBackups(names, 4).isEmpty());
    }
}
