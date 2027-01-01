package com.arcaneguilds.world.spirit;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The Gate of Keys: who its veil lets through, where the veil is, and the build it stands in. */
class SpiritEntranceTest {
    private static final BlockPos RING = new BlockPos(100, 70, -40);

    @Test
    void itOpensToKeyMagicAndToTheStory() {
        assertEquals(SpiritRules.VEIL_SHUT, SpiritRules.entranceRefusal(false, false, false, true, false), "nobody else");
        assertNull(SpiritRules.entranceRefusal(false, true, false, true, false), "Celestial Spirit magic");
        assertNull(SpiritRules.entranceRefusal(false, false, true, true, false), "or the quest line");
        assertEquals(SpiritRules.CLOSED, SpiritRules.entranceRefusal(false, true, true, false, false), "closed is closed");
        assertNull(SpiritRules.entranceRefusal(true, false, false, false, false), "staff always");
        assertEquals(SpiritRules.ALREADY_THERE, SpiritRules.entranceRefusal(true, true, true, true, true));
    }

    @Test
    void theVeilIsInTheRing() {
        assertTrue(SpiritEntrance.inOpening(RING, new Vec3(100.5, 70, -39.5)), "walking through the middle");
        assertTrue(SpiritEntrance.inOpening(RING, new Vec3(103, 70, -39.2)), "and beside it");
        assertFalse(SpiritEntrance.inOpening(RING, new Vec3(100.5, 70, -37)), "not in front of it");
        assertFalse(SpiritEntrance.inOpening(RING, new Vec3(108, 70, -39.5)), "not past a key");
        for (double z : new double[] {-39.9, -39.1}) {
            Vec3 home = SpiritEntrance.before(RING, new Vec3(104, 72, z));
            assertFalse(SpiritEntrance.inOpening(RING, home), "whoever comes home stands clear of the veil");
            assertEquals(Math.signum(z + 39.5), Math.signum(home.z + 39.5), "on the side they came from");
            assertEquals(70, home.y, "on its floor");
        }
    }

    @Test
    void theQuestsThatOpenItAreThereAndGoThere() throws Exception {
        for (String id : SpiritEntrance.LINES) {
            String[] at = id.split("/");
            var chapter = JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/arcaneguilds/quests/" + at[0] + ".json"))).getAsJsonObject();
            boolean leads = false;
            for (var q : chapter.getAsJsonArray("quests"))
                if (q.getAsJsonObject().get("id").getAsString().equals(at[1])) leads = q.toString().contains("\"spirit_");
            assertTrue(leads, id + " leads into the Spirit World");
        }
    }

    @Test
    void theBuild() throws Exception {
        var l = com.arcaneguilds.world.BuildLayout.parse(Files.readString(Path.of("src/main/resources/data/arcaneguilds/spirit/entrance.json")));
        assertEquals(1, l.pieces().size());
        assertEquals(SpiritEntrance.OPENING_Y, l.spot("centre").getY(), "the veil's middle is where the build has it");
        assertTrue(Files.exists(Path.of("src/main/resources/data/arcaneguilds/structure/spirit/key_gate.nbt")));
    }
}
