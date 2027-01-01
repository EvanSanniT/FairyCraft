package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Kind;
import com.arcaneguilds.world.spirit.SpiritWorld;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Stories that lead into the Spirit World. Its gate opens only to Celestial Spirit mages, but everybody's story goes
 * there, so a mage whose next step is inside may cross without a key ({@link com.arcaneguilds.world.spirit.GateRitual}).
 */
public final class SpiritQuests {
    private SpiritQuests() {}

    /** Whether the next step of one of this mage's quests, or the giver of their next story quest, is in the Spirit World. */
    public static boolean leads(ServerPlayer p) {
        var log = Quests.log(p);
        var catalog = QuestCatalog.active();
        var active = log.getCompound("active");
        for (String id : active.getAllKeys()) {
            var q = catalog.quest(id);
            if (q != null && inside(p, Quests.targetPlace(q, Quests.current(q, active.getIntArray(id))))) return true;
        }
        for (var q : catalog.quests().values()) {
            var c = catalog.chapter(q.chapter());
            if (c != null && c.kind() == Kind.STORY && inside(p, QuestPlaces.NPC + q.giver()) && Quests.available(log, catalog, q)) return true;
        }
        return false;
    }

    private static boolean inside(ServerPlayer p, @Nullable String spot) {
        if (spot == null || spot.isBlank()) return false;
        var places = QuestPlaces.of(p.server);
        var at = spot.startsWith(QuestPlaces.NPC) ? places.nearest(spot.substring(QuestPlaces.NPC.length()), p) : places.get(spot);
        return at != null && at.dimension() == SpiritWorld.LEVEL;
    }

    /** Whether the tracked quest waits in the Spirit World and the mage isn't there: {@code /drive} opens the gate. */
    public static boolean crosses(ServerPlayer p) {
        var to = Quests.trackedPlace(p);
        return to != null && to.dimension() == SpiritWorld.LEVEL && !SpiritWorld.contains(p) && !StoryBattles.contains(p) && leads(p);
    }

    /** Whether the mage is in the Spirit World and the tracked quest goes on outside: {@code /drive} takes them home. */
    public static boolean returns(ServerPlayer p) {
        var to = Quests.trackedPlace(p);
        return to != null && to.dimension() != SpiritWorld.LEVEL && SpiritWorld.contains(p);
    }
}
