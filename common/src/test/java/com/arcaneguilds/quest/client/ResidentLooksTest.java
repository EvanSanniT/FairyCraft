package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.QuestCatalog;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ResidentLooksTest {
    @Test void everyResidentHasAnIndividualCostume() {
        var residents = QuestCatalog.bundled().npcs();
        assertEquals(residents.keySet(), ResidentLooks.ALL.keySet());
        assertEquals(residents.size(), new HashSet<>(ResidentLooks.ALL.values()).size());
    }
}
