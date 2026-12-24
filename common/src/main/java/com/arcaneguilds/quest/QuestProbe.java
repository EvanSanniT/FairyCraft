package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Quest;

import java.util.ArrayList;
import java.util.List;

/** Requests from the quest boards' past, for tests that try many of them. */
public final class QuestProbe {
    private QuestProbe() {}

    public static List<Quest> requests(int many) {
        var out = new ArrayList<Quest>();
        long now = QuestGen.now();
        for (int i = 0; i < many; i++) {
            int slot = i % QuestGen.SLOTS;
            out.add(QuestCatalog.active().quest(QuestGen.CHAPTER + "/" + QuestGen.id(slot, QuestGen.current(slot, now) - i / QuestGen.SLOTS)));
        }
        return out;
    }

    /** One that starts with a treasure to dig up. */
    public static Quest treasure() {
        return requests(2000).stream().filter(q -> q.tasks().getFirst().target().equals("treasure")).findFirst().orElseThrow();
    }
}
