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

    /** The last S-rank quest that went up for a place of {@link SRankQuests}. */
    public static Quest sRank(int place) {
        int slot = QuestGen.SLOTS + place;
        return QuestCatalog.active().quest(QuestGen.CHAPTER + "/" + QuestGen.id(slot, QuestGen.current(slot, QuestGen.now())));
    }

    /** Raises the foes of one step around a player, as when they get to it out in the world. */
    public static void raise(net.minecraft.server.level.ServerPlayer p, Quest q, int task) {
        Quests.raise(p, q, q.tasks().get(task), 1);
    }

    /** What a spell hit of {@code amount} takes from a quest foe. */
    public static float taken(net.minecraft.world.entity.Mob foe, net.minecraft.server.level.ServerPlayer by, float amount) {
        return StoryFights.taken(foe, by.damageSources().playerAttack(by), amount);
    }
}
