package com.arcaneguilds.magic;

import com.arcaneguilds.guild.MagicRequests;
import com.arcaneguilds.magic.progress.AntiFarm;
import com.arcaneguilds.magic.progress.Leaderboards;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class Step418RulesTest {
    @Test
    void antiFarmHalvesEachRepeatDownToTenPercentFloor() {
        var tr = new AntiFarm.Tracker();
        UUID p = UUID.randomUUID();
        // Normal play: the first FREE_HITS hits on a mob type in a day pay in full.
        for (int i = 0; i < AntiFarm.FREE_HITS; i++) assertEquals(1.0, tr.recordHit(p, 0, "minecraft:zombie"), 1e-6, "hit " + i);
        // Then it halves every FALLOFF_STEP more hits, down to the 10% floor.
        for (int i = 0; i < AntiFarm.FALLOFF_STEP; i++) assertEquals(0.5, tr.recordHit(p, 0, "minecraft:zombie"), 1e-6);
        for (int i = 0; i < AntiFarm.FALLOFF_STEP; i++) assertEquals(0.25, tr.recordHit(p, 0, "minecraft:zombie"), 1e-6);
        for (int i = 0; i < AntiFarm.FALLOFF_STEP; i++) assertEquals(0.125, tr.recordHit(p, 0, "minecraft:zombie"), 1e-6);
        assertEquals(0.1, tr.recordHit(p, 0, "minecraft:zombie"), 1e-6);
        assertEquals(0.1, tr.lastHitMult(p, 0, "minecraft:zombie"), 1e-6);
        // Kills get FREE_KILLS full ones.
        for (int i = 0; i < AntiFarm.FREE_KILLS; i++) assertEquals(1.0, tr.recordKill(p, 0, "minecraft:zombie"), 1e-6);
        assertEquals(0.5, tr.recordKill(p, 0, "minecraft:zombie"), 1e-6);

        // Different mob type starts fresh at 1.0
        assertEquals(1.0, tr.recordHit(p, 0, "minecraft:skeleton"), 1e-6);
        // Next Minecraft day resets falloff
        assertEquals(1.0, tr.recordHit(p, 1, "minecraft:zombie"), 1e-6);

        // XP scaling obeys 10% floor and stays >= 1 for positive base XP
        assertEquals(10, AntiFarm.scaleXp(10, 1.0));
        assertEquals(5, AntiFarm.scaleXp(10, 0.5));
        assertEquals(1, AntiFarm.scaleXp(10, 0.1));
        assertEquals(1, AntiFarm.scaleXp(2, 0.1));

        // Fractional mastery accumulator grants 1 use after 10 floor-rate hits
        int earned = 0;
        for (int i = 0; i < 9; i++) earned += tr.addMasteryCredit(p, "arcaneguilds:fire_blast", 0.1);
        assertEquals(0, earned);
        earned += tr.addMasteryCredit(p, "arcaneguilds:fire_blast", 0.1);
        assertEquals(1, earned);
    }

    @Test
    void magicGuildJobsCoverAllThreeTaskTypesAndTrackProgress() {
        var jobs = MagicRequests.jobsFor(5);
        assertEquals(3, jobs.size());
        assertEquals(MagicRequests.TaskType.CAST_ELEMENT, jobs.get(0).type());
        assertEquals(MagicRequests.TaskType.BEAT_BOSS_SCHOOL, jobs.get(1).type());
        assertEquals(MagicRequests.TaskType.MASTERY_STARS, jobs.get(2).type());

        var pr = new MagicRequests.Progress();
        UUID p = UUID.randomUUID();
        var castJob = jobs.get(0);
        for (int i = 0; i < castJob.goal() - 1; i++) pr.recordElementCast(p, 5, castJob.target());
        assertFalse(pr.complete(p, 5, castJob));
        pr.recordElementCast(p, 5, castJob.target());
        assertTrue(pr.complete(p, 5, castJob));

        var bossJob = jobs.get(1);
        assertFalse(pr.complete(p, 5, bossJob));
        pr.recordBossSchool(p, 5, bossJob.target());
        assertTrue(pr.complete(p, 5, bossJob));

        var masteryJob = jobs.get(2);
        pr.recordMastery(p, 5, masteryJob.goal());
        assertTrue(pr.complete(p, 5, masteryJob));

        // New day clears daily counters
        assertFalse(pr.complete(p, 6, castJob));
    }

    @Test
    void leaderboardsRankTopTenAcrossAllFiveCategories() {
        assertEquals(Leaderboards.Category.LEVEL, Leaderboards.Category.parse("level"));
        assertEquals(Leaderboards.Category.PRESTIGE, Leaderboards.Category.parse("prestige"));
        assertEquals(Leaderboards.Category.MASTERY, Leaderboards.Category.parse("mastery"));
        assertEquals(Leaderboards.Category.BOSSES, Leaderboards.Category.parse("bosses"));
        assertEquals(Leaderboards.Category.DUELS, Leaderboards.Category.parse("duels"));
        assertNull(Leaderboards.Category.parse("unknown"));

        List<Leaderboards.Snapshot> all = new ArrayList<>();
        for (int i = 1; i <= 15; i++) {
            all.add(new Leaderboards.Snapshot(UUID.randomUUID(), "Mage" + i, "arcaneguilds:fire",
                    i, i % 4, i > 10, i * 2, i * 3, i * 4, 1, 0, List.of("Fire Blast (10)")));
        }
        for (var cat : Leaderboards.Category.values()) {
            var top = Leaderboards.rank(all, cat, Leaderboards.TOP_LIMIT);
            assertEquals(10, top.size(), cat.id);
            for (int i = 1; i < top.size(); i++) {
                assertTrue(top.get(i - 1).score(cat) >= top.get(i).score(cat),
                        cat.id + " must sort descending");
            }
        }
    }
}
