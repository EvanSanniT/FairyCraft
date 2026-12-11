package com.arcaneguilds.world.edolas.hall;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** E2.2: the moving hall's schedule, the sigil's pointer, the layout file and the shipped template. */
class HallScheduleTest {
    @Test
    void movesWhenDueAndWarnsAMinuteBefore() {
        long next = 1_000_000;
        assertFalse(HallSchedule.due(next - 1, next));
        assertTrue(HallSchedule.due(next, next));
        assertTrue(HallSchedule.warning(next - 30_000, next));
        assertFalse(HallSchedule.warning(next - 61_000, next));
        assertFalse(HallSchedule.due(5, 0), "an unscheduled hall never moves");
    }

    @Test
    void anOverdueMoveDoesNotChain() {
        long now = 50_000_000;
        assertEquals(now + 180 * 60_000L, HallSchedule.nextAfter(now, 180));
        assertEquals(now + 60_000L, HallSchedule.nextAfter(now, 0), "at least a minute");
    }

    @Test
    void sitesGoRoundInOrder() {
        assertEquals(1, HallSchedule.nextSite(0, 5));
        assertEquals(0, HallSchedule.nextSite(4, 5));
        assertEquals(0, HallSchedule.nextSite(0, 0));
    }

    @Test
    void sigilPointsTheRightWay() {
        // Yaw 0 faces south (+z); east (+x) is then on your left.
        assertEquals("↑", HallSchedule.arrow(0, 100, 0));
        assertEquals("←", HallSchedule.arrow(100, 0, 0));
        assertEquals("→", HallSchedule.arrow(-100, 0, 0));
        assertEquals("↓", HallSchedule.arrow(0, -100, 0));
        assertEquals("↑", HallSchedule.arrow(100, 0, -90), "facing east, east is ahead");
        assertEquals("↗", HallSchedule.arrow(-100, 100, 0));
        assertEquals("Guild hall ↑ 300 blocks", HallSchedule.sigil(0, 300, 0));
        assertEquals("The guild hall is right here.", HallSchedule.sigil(3, 4, 0));
    }

    @Test
    void countdownReads() {
        assertEquals("2h 05m", HallSchedule.countdown((2 * 3600 + 5 * 60) * 1000L));
        assertEquals("0m 42s", HallSchedule.countdown(42_000));
        assertEquals("0m 00s", HallSchedule.countdown(-5));
    }

    @Test
    void layoutFileParsesAndBadFilesFallBack() throws Exception {
        var shipped = HallLayout.parse(Files.readString(Path.of("src/main/resources/data/arcaneguilds/edolas/guild_hall.json")));
        assertEquals(HallLayout.DEFAULT, shipped);
        assertEquals(HallLayout.DEFAULT, HallLayout.parse("nope"));
        assertEquals(new BlockPos(1, 2, 3), HallLayout.parse("{\"spawn\":[1,2,3]}").spawn());
    }

    @Test
    void shippedTemplateMatchesItsLayout() throws Exception {
        CompoundTag root = NbtIo.readCompressed(Path.of("src/main/resources/data/arcaneguilds/structure/edolas/guild_hall.nbt"),
                NbtAccounter.unlimitedHeap());
        ListTag size = root.getList("size", Tag.TAG_INT);
        int sx = size.getInt(0), sy = size.getInt(1), sz = size.getInt(2);
        var layout = HallLayout.DEFAULT;
        assertTrue(layout.ringMax().getX() <= sx && layout.ringMax().getY() <= sy && layout.ringMax().getZ() <= sz, "the ring is inside");
        assertEquals("minecraft:lodestone", blockAt(root, layout.hearth()), "the hearth is a lodestone");
        assertEquals("minecraft:air", blockAt(root, layout.spawn().above()), "there's headroom at the spawn spot");
        assertEquals("minecraft:crying_obsidian", blockAt(root, new BlockPos(layout.ringMin().getX(), layout.ringMax().getY(), 16)), "the ring has a top");
    }

    @Test
    void savedDataRoundTrips() {
        var d = new GuildHallData();
        d.configure(net.minecraft.world.level.Level.NETHER, List.of(new BlockPos(1, 64, 2), new BlockPos(500, 70, -300)));
        d.schedule(true, 123456789L);
        var copy = GuildHallData.load(d.save(new CompoundTag(), null), null);
        assertEquals(d.sites(), copy.sites());
        assertTrue(copy.active());
        assertEquals(123456789L, copy.nextMove());
        assertEquals(d.dimension(), copy.dimension());
    }

    private static String blockAt(CompoundTag root, BlockPos pos) {
        ListTag palette = root.getList("palette", Tag.TAG_COMPOUND);
        ListTag blocks = root.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) {
            var b = blocks.getCompound(i);
            var p = b.getList("pos", Tag.TAG_INT);
            if (p.getInt(0) == pos.getX() && p.getInt(1) == pos.getY() && p.getInt(2) == pos.getZ())
                return palette.getCompound(b.getInt("state")).getString("Name");
        }
        return "?";
    }
}
