package com.arcaneguilds.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/** Milestone A unit tests for the Greenhollow Hills continuous expedition rules. */
class QuestFlowTest {
    private static final QuestCatalog CAT = QuestCatalog.bundled();

    @BeforeAll
    static void registries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** Most quests end where their work is done (Evan, Jan 1 2027); deliveries, lessons, board requests and new people don't. */
    @Test
    void mostQuestsEndWhereTheirWorkIsDone() {
        int field = 0;
        for (var q : CAT.quests().values()) {
            if (!QuestFlow.endsInField(CAT, q)) continue;
            field++;
            assertEquals(q.giver(), q.turnIn(), q.id());
            assertTrue(q.tasks().stream().noneMatch(t -> t.type() == TaskType.COLLECT), q.id());
            assertFalse(QuestFlow.allowsFieldReport(q) || QuestFlow.STAGE_4.equals(q.id()), q.id());
        }
        assertTrue(field > 120, "only " + field);
    }

    @Test
    void exactThreeDirectedLinksNoRemoteStartOrFinale() {
        assertEquals(3, QuestFlow.LINKS.size());
        assertEquals(QuestFlow.STAGE_1, QuestFlow.LINKS.get(0).from());
        assertEquals(QuestFlow.STAGE_2, QuestFlow.LINKS.get(0).to());
        assertEquals(QuestFlow.STAGE_2, QuestFlow.LINKS.get(1).from());
        assertEquals(QuestFlow.STAGE_3, QuestFlow.LINKS.get(1).to());
        assertEquals(QuestFlow.STAGE_3, QuestFlow.LINKS.get(2).from());
        assertEquals(QuestFlow.STAGE_4, QuestFlow.LINKS.get(2).to());

        assertTrue(QuestFlow.allowsFieldReport(CAT.quest(QuestFlow.STAGE_1)));
        assertTrue(QuestFlow.allowsFieldReport(CAT.quest(QuestFlow.STAGE_2)));
        assertTrue(QuestFlow.allowsFieldReport(CAT.quest(QuestFlow.STAGE_3)));
        assertFalse(QuestFlow.allowsFieldReport(CAT.quest(QuestFlow.STAGE_4)), "Finale must return to Sweeper");

        assertFalse(QuestFlow.allowsFieldStart(CAT.quest(QuestFlow.STAGE_1)), "Opening must begin with Sweeper");
        assertTrue(QuestFlow.allowsFieldStart(CAT.quest(QuestFlow.STAGE_2)));
        assertTrue(QuestFlow.allowsFieldStart(CAT.quest(QuestFlow.STAGE_3)));
        assertTrue(QuestFlow.allowsFieldStart(CAT.quest(QuestFlow.STAGE_4)));

        // Return target clears on reportable stages and stays on the finale.
        assertEquals("", Quests.targetPlace(CAT.quest(QuestFlow.STAGE_1), -1));
        assertEquals("", Quests.targetPlace(CAT.quest(QuestFlow.STAGE_2), -1));
        assertEquals("", Quests.targetPlace(CAT.quest(QuestFlow.STAGE_3), -1));
        assertEquals(QuestPlaces.NPC + "old_hall_sweeper", Quests.targetPlace(CAT.quest(QuestFlow.STAGE_4), -1));

        // Unknown / other chapters always fall back to normal NPC behavior.
        assertFalse(QuestFlow.allowsFieldReport(CAT.quest("hakobe/missing_father")));
        assertFalse(QuestFlow.allowsFieldStart(CAT.quest("hakobe/missing_father")));
        assertNull(QuestFlow.after("unknown/id"));
        assertNull(QuestFlow.before("unknown/id"));
    }

    @Test
    void tamperedLayoutsFallBackToNormalNpcBehavior() {
        Quest s1 = CAT.quest(QuestFlow.STAGE_1);
        assertNotNull(s1);
        var withCollect = new ArrayList<>(s1.tasks());
        withCollect.set(2, new Task(TaskType.COLLECT, "minecraft:oak_log", 1, "Bring log", "", Role.MINION, "", 1, -1, ""));
        Quest badCollect = new Quest(s1.id(), s1.chapter(), s1.title(), s1.summary(), s1.giver(), s1.turnIn(),
                s1.rating(), s1.size(), s1.requires(), withCollect, s1.reward(), s1.startText(), s1.doneText(), s1.x(), s1.y());
        assertFalse(QuestFlow.allowsFieldReport(badCollect), "Delivery task disables field report");

        Quest wrongCount = new Quest(s1.id(), s1.chapter(), s1.title(), s1.summary(), s1.giver(), s1.turnIn(),
                s1.rating(), s1.size(), s1.requires(), List.of(s1.tasks().get(0)), s1.reward(),
                s1.startText(), s1.doneText(), s1.x(), s1.y());
        assertFalse(QuestFlow.allowsFieldReport(wrongCount), "Changed task count disables field report");

        var noFind = new ArrayList<>(s1.tasks());
        noFind.set(0, new Task(TaskType.TALK, "old_hall_sweeper", 1, "Talk", "", Role.MINION, "", 1, -1, ""));
        Quest badStart = new Quest(s1.id(), s1.chapter(), s1.title(), s1.summary(), s1.giver(), s1.turnIn(),
                s1.rating(), s1.size(), s1.requires(), noFind, s1.reward(), s1.startText(), s1.doneText(), s1.x(), s1.y());
        assertFalse(QuestFlow.allowsFieldReport(badStart), "Missing leading FIND disables field report");
    }

    @Test
    void bookNodeFlagsFollowExactProgressAndPrerequisites() {
        var log = new CompoundTag();
        var active = new CompoundTag();
        var done = new CompoundTag();
        log.put("active", active);
        log.put("done", done);

        // Stage 1 incomplete (5/6 goblins).
        active.putIntArray(QuestFlow.STAGE_1, new int[]{1, 5, 3});
        var n1Incomplete = Quests.node(CAT, log, CAT.quest(QuestFlow.STAGE_1));
        assertFalse(n1Incomplete.getBoolean("fieldReport"));
        assertFalse(n1Incomplete.getBoolean("fieldStart"));

        // Stage 1 complete -> reportable, Stage 2 still locked.
        active.putIntArray(QuestFlow.STAGE_1, new int[]{1, 6, 3});
        var n1Ready = Quests.node(CAT, log, CAT.quest(QuestFlow.STAGE_1));
        assertTrue(n1Ready.getBoolean("fieldReport"));
        assertFalse(n1Ready.getBoolean("fieldStart"));
        assertEquals("quest.arcaneguilds.flow.report_here", n1Ready.getString("actionKey"));
        assertFalse(Quests.node(CAT, log, CAT.quest(QuestFlow.STAGE_2)).getBoolean("fieldStart"));

        // Stage 1 paid -> no longer reportable, Stage 2 now continuable with lead key.
        active.remove(QuestFlow.STAGE_1);
        done.putLong(QuestFlow.STAGE_1, 1);
        assertFalse(Quests.node(CAT, log, CAT.quest(QuestFlow.STAGE_1)).getBoolean("fieldReport"));
        var n2Offer = Quests.node(CAT, log, CAT.quest(QuestFlow.STAGE_2));
        assertTrue(n2Offer.getBoolean("fieldStart"));
        assertEquals("quest.arcaneguilds.flow.follow_trail", n2Offer.getString("actionKey"));
        assertEquals("quest.arcaneguilds.flow.lead_1", n2Offer.getString("leadKey"));
        // Cannot skip directly to Stage 3.
        assertFalse(Quests.node(CAT, log, CAT.quest(QuestFlow.STAGE_3)).getBoolean("fieldStart"));
    }

    @Test
    void dailyAllowlistOnlyCoversSweepAndBigGameAndAttachesPeriod() {
        assertTrue(QuestFlow.isDailyReportable(CAT.quest(QuestFlow.DAILY_SWEEP)));
        assertTrue(QuestFlow.isDailyReportable(CAT.quest(QuestFlow.DAILY_BIG_GAME)));
        assertFalse(QuestFlow.isDailyReportable(CAT.quest("dailies/daily_spell_practice")));
        assertFalse(QuestFlow.isDailyReportable(CAT.quest("dailies/daily_supply_gather")));
        assertFalse(QuestFlow.isDailyReportable(CAT.quest("dailies/daily_hold_the_road")));
        assertFalse(QuestFlow.isDailyReportable(CAT.quest("dailies/daily_wanted_alive")));

        var log = new CompoundTag();
        var active = new CompoundTag();
        log.put("active", active);
        // 9/10 sweep is NOT reportable.
        active.putIntArray(QuestFlow.DAILY_SWEEP, new int[]{9});
        assertFalse(Quests.node(CAT, log, CAT.quest(QuestFlow.DAILY_SWEEP)).getBoolean("fieldReport"));
        // 10/10 sweep IS reportable with a server period stamp.
        active.putIntArray(QuestFlow.DAILY_SWEEP, new int[]{10});
        var sweepNode = Quests.node(CAT, log, CAT.quest(QuestFlow.DAILY_SWEEP));
        assertTrue(sweepNode.getBoolean("fieldReport"));
        assertTrue(sweepNode.getLong("reportPeriod") > 0);
        // Big game requires BOTH 4 Pack Wolves AND the Pack Leader miniboss.
        active.putIntArray(QuestFlow.DAILY_BIG_GAME, new int[]{4, 0});
        assertFalse(Quests.node(CAT, log, CAT.quest(QuestFlow.DAILY_BIG_GAME)).getBoolean("fieldReport"));
        active.putIntArray(QuestFlow.DAILY_BIG_GAME, new int[]{4, 1});
        assertTrue(Quests.node(CAT, log, CAT.quest(QuestFlow.DAILY_BIG_GAME)).getBoolean("fieldReport"));

        // Tampered sweep with a delivery task disables remote reporting.
        Quest sweep = CAT.quest(QuestFlow.DAILY_SWEEP);
        Quest badSweep = new Quest(sweep.id(), sweep.chapter(), sweep.title(), sweep.summary(), sweep.giver(), sweep.turnIn(),
                sweep.rating(), sweep.size(), sweep.requires(),
                List.of(new Task(TaskType.COLLECT, "minecraft:bread", 1, "Bring bread", "", Role.MINION, "", 1, -1, "")),
                sweep.reward(), sweep.startText(), sweep.doneText(), sweep.x(), sweep.y());
        assertFalse(QuestFlow.allowsFieldReport(badSweep));
    }

    @Test
    void drumBelowRouteChoiceDefaultsToHordeAndShowsSealTaskWhenChosen() {
        var log = new CompoundTag();
        var active = new CompoundTag();
        var done = new CompoundTag();
        log.put("active", active);
        log.put("done", done);
        done.putLong(QuestFlow.STAGE_1, 1);
        done.putLong(QuestFlow.STAGE_2, 1);

        // Old save without routes defaults to horde.
        assertEquals(QuestFlow.ROUTE_HORDE, Quests.route(log, QuestFlow.STAGE_3));
        // Pre-start Stage 3 exposes routeChoice; Stage 2/4 do not.
        var s3Offer = Quests.node(CAT, log, CAT.quest(QuestFlow.STAGE_3));
        assertTrue(s3Offer.getBoolean("routeChoice"));
        assertFalse(Quests.node(CAT, log, CAT.quest(QuestFlow.STAGE_2)).getBoolean("routeChoice"));

        // Active seal route keeps task array untouched while switching displayed task text.
        var routes = new CompoundTag();
        routes.putString(QuestFlow.STAGE_3, QuestFlow.ROUTE_SEAL);
        log.put("routes", routes);
        active.putIntArray(QuestFlow.STAGE_3, new int[]{1, 0});
        var s3Active = Quests.node(CAT, log, CAT.quest(QuestFlow.STAGE_3));
        assertEquals(QuestFlow.ROUTE_SEAL, s3Active.getString("route"));
        assertEquals(2, s3Active.getList("tasks", 10).size());
        assertEquals("quest.arcaneguilds.flow.drum_seal_task",
                s3Active.getList("tasks", 10).getCompound(1).getString("text"));
    }
}
