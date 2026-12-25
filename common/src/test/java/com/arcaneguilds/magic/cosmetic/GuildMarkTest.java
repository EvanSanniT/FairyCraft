package com.arcaneguilds.magic.cosmetic;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class GuildMarkTest {
    @Test
    void drawingsSurviveTheTripAndBrokenOnesAreDropped() {
        var cells = new boolean[GuildMark.SIZE * GuildMark.SIZE];
        var r = new Random(4);
        for (int i = 0; i < cells.length; i++) cells[i] = r.nextBoolean();
        String art = GuildMark.encode(cells);
        assertEquals(256, art.length());
        assertTrue(GuildMark.valid(art));
        assertArrayEquals(cells, GuildMark.decode(art));
        assertEquals(art, GuildMark.clean(art.toUpperCase(java.util.Locale.ROOT)));
        for (String bad : new String[] {"", "abc", art + "0", "g" + art.substring(1), art.substring(1) + "\u0663", art.substring(1) + "\uff11"}) {
            assertFalse(GuildMark.valid(bad), bad);
            assertEquals("", GuildMark.clean(bad));
        }
        assertEquals("", GuildMark.clean("0".repeat(256)), "an empty drawing is the plain crest");
    }

    @Test
    void emblemsHaveAPictureAndNothingElsePassesAsOne() {
        for (String e : GuildMark.EMBLEMS) {
            assertEquals("@" + e, GuildMark.clean("@" + e));
            assertNotNull(GuildMark.class.getResource("/assets/arcaneguilds/textures/cosmetic/crest_" + e + ".png"), e);
        }
        for (String bad : new String[] {"@", "@guild2", "@../x", "@Wolf"}) assertEquals("", GuildMark.clean(bad), bad);
    }

    @Test
    void inkIsDeeperThanChatColoursAndSilverStaysPale() {
        int pink = Wardrobe.ink(0xFFFF55FF), silver = Wardrobe.ink(0xFFDCE4F0);
        assertTrue((pink >> 16 & 255) < 205 && (pink & 255) < 205, Integer.toHexString(pink));
        assertTrue((silver >> 8 & 255) > 205, Integer.toHexString(silver));
    }

    @Test
    void everyPlaceIsOnTheBodyAtEverySizeAndNudge() {
        var spots = Wardrobe.byCategory(Wardrobe.Category.MARK_SPOT).stream().map(Wardrobe.Entry::id).filter(s -> !s.equals("hidden")).toList();
        assertEquals(new java.util.HashSet<>(spots), new java.util.HashSet<>(GuildMark.spots()));
        assertNull(GuildMark.place("hidden", false, 1, 0, 0));
        for (String spot : spots)
            for (int size = 0; size < 3; size++)
                for (boolean slim : new boolean[] {false, true})
                    for (int n = -GuildMark.NUDGE; n <= GuildMark.NUDGE; n++) {
                        var q = GuildMark.place(spot, slim, size, n, -n);
                        boolean head = q.part() == GuildMark.Part.HEAD, body = q.part() == GuildMark.Part.BODY;
                        boolean arm = q.part() == GuildMark.Part.RIGHT_ARM || q.part() == GuildMark.Part.LEFT_ARM;
                        double wide = head || body ? 4 : 2, top = head ? -8 : arm ? -2 : 0;
                        for (float[] c : q.corner()) {
                            boolean side = q.face() == GuildMark.Face.LEFT || q.face() == GuildMark.Face.RIGHT;
                            assertTrue(Math.abs(side ? c[2] : c[0]) <= wide + 1e-4, spot);
                            assertTrue(c[1] >= top - 1e-4 && c[1] <= top + (head ? 8 : 12) + 1e-4, spot);
                            double skin = head ? 4 : arm ? slim ? 2 : 3 : 2;
                            assertEquals(skin + .3, Math.abs(side ? c[0] : c[2]), 1e-4, spot);
                        }
                    }
    }

    /** Lettering on a mark must read the right way round: its left edge is on the left of whoever looks at it. */
    @Test
    void marksAreNotMirrored() {
        // Model space: the wearer's right is -x, their front is -z.
        var chest = GuildMark.place("chest", false, 1, 0, 0).corner();
        assertTrue(chest[0][0] < chest[1][0], "seen from the front, the wearer's right is on the left");
        var back = GuildMark.place("back", false, 1, 0, 0).corner();
        assertTrue(back[0][0] > back[1][0]);
        var right = GuildMark.place("right_shoulder", false, 1, 0, 0).corner();
        assertTrue(right[0][2] > right[1][2], "seen from their right, they face right");
        var left = GuildMark.place("left_shoulder", false, 1, 0, 0).corner();
        assertTrue(left[0][2] < left[1][2]);
    }

    @Test
    void looksFromOlderSavesStillLoad() {
        var old = new CompoundTag();
        old.putString("mark_spot", "back");
        old.putString("cape", "cape_scarlet_mantle");
        var look = Wardrobe.Look.fromTag(old);
        assertEquals("back", look.markSpot());
        assertEquals(1, look.markSize());
        assertEquals("", look.markArt());
        assertEquals("mark_guild", look.markColour());
        assertEquals(look, Wardrobe.Look.fromTag(look.toTag()));
    }
}
