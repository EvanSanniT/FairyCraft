package com.arcaneguilds.world.edolas.parkour;

import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParkourRulesTest {
    @Test
    void checkpointsGoInOrderWithNoSkipping() {
        assertEquals(ParkourRules.Step.NEW, ParkourRules.checkpoint(0, 1));
        assertEquals(ParkourRules.Step.SKIPPED, ParkourRules.checkpoint(0, 2));
        assertEquals(ParkourRules.Step.SAME, ParkourRules.checkpoint(3, 3));
        assertEquals(ParkourRules.Step.SAME, ParkourRules.checkpoint(3, 1), "going back over an old one changes nothing");
        assertEquals(ParkourRules.Step.NEW, ParkourRules.checkpoint(4, 5));
    }

    @Test
    void finishNeedsEveryStage() {
        assertFalse(ParkourRules.canFinish(4, 5));
        assertTrue(ParkourRules.canFinish(5, 5));
    }

    @Test
    void timesReadAsMinutesSecondsHundredths() {
        assertEquals("0:00.00", ParkourRules.time(0));
        assertEquals("0:00.05", ParkourRules.time(1));
        assertEquals("0:01.00", ParkourRules.time(20));
        assertEquals("1:23.45", ParkourRules.time(1669));
        assertEquals("12:00.00", ParkourRules.time(20 * 720));
    }

    @Test
    void weeksAreIsoWeeksInUtc() {
        long monday = LocalDate.of(2026, 12, 7).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
        assertEquals("2026-W50", ParkourRules.week(monday));
        assertEquals("2026-W50", ParkourRules.week(monday + 6L * 86_400_000 + 86_399_000), "Sunday night is the same week");
        assertEquals("2026-W51", ParkourRules.week(monday + 7L * 86_400_000));
        long newYear = LocalDate.of(2027, 1, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
        assertEquals("2026-W53", ParkourRules.week(newYear), "the turn of the year keeps its ISO week");
    }

    @Test
    void boardKeepsEachPlayersBestAndSortsFastestFirst() {
        var b = new ParkourRules.Board();
        UUID a = UUID.randomUUID(), c = UUID.randomUUID(), d = UUID.randomUUID();
        assertTrue(b.submit(new ParkourRules.Entry(a, "Ari", 900)));
        assertTrue(b.submit(new ParkourRules.Entry(c, "Cole", 700)));
        assertFalse(b.submit(new ParkourRules.Entry(a, "Ari", 950)), "a slower time isn't a best");
        assertTrue(b.submit(new ParkourRules.Entry(a, "Ari", 650)));
        assertTrue(b.submit(new ParkourRules.Entry(d, "Bea", 700)));
        var top = b.top(10);
        assertEquals(3, top.size());
        assertEquals("Ari", top.get(0).name());
        assertEquals("Bea", top.get(1).name(), "a tie goes to the name");
        assertEquals(1, b.rank(a));
        assertEquals(3, b.rank(c));
        assertEquals(0, b.rank(UUID.randomUUID()));
        b.submit(new ParkourRules.Entry(a, "AriRenamed", 999));
        assertEquals("AriRenamed", b.best(a).name(), "a new name is kept even when the time isn't a best");
        assertEquals(650, b.best(a).ticks());
    }

    @Test
    void boardShowsTopTenOnly() {
        var b = new ParkourRules.Board();
        for (int i = 0; i < 15; i++) b.submit(new ParkourRules.Entry(UUID.randomUUID(), "p" + i, 1000 - i));
        assertEquals(ParkourRules.TOP, b.top(ParkourRules.TOP).size());
        assertEquals("p14", b.top(1).get(0).name());
    }

    /** The shipped placeholder course has its pads where parkour.json says, with the right stages. */
    @Test
    void templateMatchesItsMeta() throws Exception {
        var meta = JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/arcaneguilds/edolas/parkour.json"))).getAsJsonObject();
        CompoundTag root = NbtIo.readCompressed(Path.of("src/main/resources/data/arcaneguilds/structure/edolas/capital_parkour.nbt"),
                NbtAccounter.unlimitedHeap());
        var palette = root.getList("palette", Tag.TAG_COMPOUND);
        var at = new HashMap<String, CompoundTag>();
        var blocks = root.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) {
            var b = blocks.getCompound(i);
            var pos = b.getList("pos", Tag.TAG_INT);
            at.put(pos.getInt(0) + "," + pos.getInt(1) + "," + pos.getInt(2), palette.getCompound(b.getInt("state")));
        }
        assertEquals("arcaneguilds:parkour_start", at.get(key(meta.getAsJsonArray("start"))).getString("Name"));
        assertEquals("arcaneguilds:parkour_finish", at.get(key(meta.getAsJsonArray("finish"))).getString("Name"));
        int stages = meta.get("stages").getAsInt();
        assertEquals(ParkourRules.DEFAULT_STAGES, stages);
        for (int s = 1; s <= stages; s++) {
            var state = at.get(key(meta.getAsJsonObject("checkpoints").getAsJsonArray(String.valueOf(s))));
            assertEquals("arcaneguilds:parkour_checkpoint", state.getString("Name"), "checkpoint " + s);
            assertEquals(String.valueOf(s), state.getCompound("Properties").getString("stage"), "checkpoint " + s + "'s stage");
        }
    }

    private static String key(com.google.gson.JsonArray a) {
        return a.get(0).getAsInt() + "," + a.get(1).getAsInt() + "," + a.get(2).getAsInt();
    }
}
