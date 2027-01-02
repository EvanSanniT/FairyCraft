package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.magic.client.fx.Seals;
import com.arcaneguilds.magic.client.fx.SpellPaint;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.*;

class SpellStylesTest {
    private static int brightest(int rgb) {
        return Math.max(rgb >> 16 & 255, Math.max(rgb >> 8 & 255, rgb & 255));
    }

    @Test
    void blackStaysWithTheGodSlayers() {
        for (var s : SpellStyles.all()) {
            assertTrue(brightest(s.mid()) >= 160, s.id() + " is too dark");
            assertTrue(brightest(s.light()) >= 230, s.id() + " has no bright core");
        }
    }

    @Test
    void everyFeatEarnsSomethingAndSaysWhat() {
        var used = EnumSet.noneOf(SpellStyles.Feat.class);
        for (var s : SpellStyles.all()) {
            used.add(s.feat());
            assertTrue(s.need() > 0, s.id());
            assertFalse(s.hint().contains("%") || s.hint().contains(" 1 "), s.hint());
        }
        assertEquals(EnumSet.allOf(SpellStyles.Feat.class), used);
    }

    @Test
    void theSheetHasEveryCircle() throws Exception {
        var sheet = ImageIO.read(getClass().getResource("/assets/arcaneguilds/textures/fx/seals_plain.png"));
        int size = sheet.getWidth() / 8;
        assertEquals(size * Seals.PLAIN_ROWS, sheet.getHeight());
        for (int i = 0; i < SpellStyles.CIRCLES.size(); i++) {
            int drawn = 0, tile = (Seals.STYLES + i) * 3;
            assertTrue((tile + 2) / 8 < Seals.PLAIN_ROWS, "The sheet is too short");
            for (int y = 0; y < size; y++)
                for (int x = 0; x < size; x++) if (sheet.getRGB(tile % 8 * size + x, tile / 8 * size + y) >>> 24 > 100) drawn++;
            assertTrue(drawn > size * size / 40, SpellStyles.CIRCLES.get(i) + " is empty on the sheet");
        }
    }

    @Test
    void picksSurviveSavingAndRefuseNonsense() {
        var picks = SpellStyles.Picks.NONE;
        assertEquals("", picks.save());
        for (String id : new String[] {"style_colour_sunset", "style_circle_moons", "style_trail_coins", "style_burst_jackpot"})
            picks = picks.toggle(SpellStyles.get(id));
        assertEquals(new SpellStyles.Picks("style_colour_sunset", "style_circle_moons", "style_trail_coins", "style_burst_jackpot"), picks);
        assertEquals(picks, SpellStyles.Picks.read(picks.save()));
        assertEquals("", picks.toggle(SpellStyles.get("style_trail_coins")).trail(), "A second click takes it off");
        var withEntrance = picks.toggle(SpellStyles.get("style_entrance_star"));
        assertEquals("style_entrance_star", SpellStyles.Picks.read(withEntrance.save()).entrance());
        assertEquals(picks, SpellStyles.Picks.read("style_colour_sunset,style_circle_moons,style_trail_coins,style_burst_jackpot"), "Saved before there were entrances");
        assertEquals(SpellStyles.Picks.NONE, SpellStyles.Picks.read("rubbish"));
        assertEquals(SpellStyles.Picks.NONE, SpellStyles.Picks.read("style_trail_coins,nothing,,cape_scarlet_mantle"));
    }

    @Test
    void paintKeepsInkAndOpacityAndTheOrderOfShades() {
        for (var s : SpellStyles.all()) {
            if (s.category() != Wardrobe.Category.STYLE_COLOUR) continue;
            var paint = new SpellPaint(s.light(), s.mid(), s.dark());
            assertEquals(0xFF1A1420, paint.apply(0xFF1A1420), "Ink stays ink");
            assertEquals(0x80, paint.apply(0x80FF7020) >>> 24);
            assertEquals(s.light(), paint.apply(0xFFFFFFFF) & 0xFFFFFF, "A white core takes the light shade");
            assertEquals(s.mid(), paint.apply(0xFFFF0000) & 0xFFFFFF, "A full colour takes the main shade");
            assertTrue(brightest(paint.apply(0xFF802010)) < brightest(paint.apply(0xFFFF4020)), s.id() + " keeps its shadows darker");
        }
    }
}
