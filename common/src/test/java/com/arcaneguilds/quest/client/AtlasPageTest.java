package com.arcaneguilds.quest.client;

import java.util.Collections;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AtlasPageTest {
    @Test void pinRequiresButtonAndMapTab() {
        var page = new AtlasPage();
        assertNull(page.click(205,220));
        var site = new AtlasPage.Place("Rail","Oak",1,2,3,"Free train");
        page.places = java.util.List.of(site);
        assertNull(page.click(30,225));
        assertSame(site,page.click(205,220));
        page.click(380,20);
        assertEquals(1,page.tab);
        assertNull(page.click(205,220));
    }

    @Test void scrollAndSelectRespectShortLastPage() {
        var page = new AtlasPage();
        page.places = Collections.nCopies(13,new AtlasPage.Place("Site","Oak",1,2,3,""));
        page.scroll(100);
        assertEquals(3,page.offset);
        page.click(320,219);
        assertEquals(12,page.selected);
        page.click(375,20);
        assertEquals(0,page.offset);
        assertEquals(0,page.selected);
        page.scroll(-50);
        assertEquals(0,page.offset);
        page.click(400,255);
        assertEquals(0,page.offset);
    }
}
