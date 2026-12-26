package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.law.Council;
import com.arcaneguilds.law.CouncilRules.Rank;
import com.arcaneguilds.law.Law;
import com.arcaneguilds.law.LawRules;
import com.arcaneguilds.law.LawRules.Crime;
import com.arcaneguilds.quest.GuildBoard;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestProbe;
import com.arcaneguilds.quest.QuestScenes;
import com.arcaneguilds.quest.Quests;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;

/** The Magic Council: joining it, losing it, and every kind of scene its missions are made of. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class CouncilTests {
    static ServerPlayer officer(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(h.absolutePos(new BlockPos(1, 2, 1)).getCenter());
        com.arcaneguilds.magic.progress.Progression.setLevel(p, LawRules.NEW_LEVEL);
        return p;
    }

    @GameTest(template = "empty", batch = "council_1", timeoutTicks = 100)
    public static void anOfficerRisesByTrustAndACrimeEndsIt(GameTestHelper h) {
        var p = officer(h);
        GuildBoard.actCouncil(p, "quest|anything");
        h.assertTrue(Council.rank(p) == null, "nobody starts as an officer");
        var no = Council.join(p);
        h.assertTrue(no == null && Council.rank(p) == Rank.RECRUIT, "a clean record gets in: " + no);
        for (int i = 0; i < 4; i++) Council.done(p, 0, true);
        h.assertTrue(Council.rank(p) == Rank.KNIGHT, "missions earn a rank: " + Law.file(p).trust);
        var q = QuestProbe.scene(p, "clues");
        h.assertTrue(Quests.active(p, q.id()), "on a mission");
        Law.crime(p, Crime.TOWNSFOLK, "a baker");
        h.assertTrue(Council.rank(p) == null && !Quests.active(p, q.id()), "a crime costs the rank and the missions");
        Law.file(p).bounty = 0;
        h.assertTrue(Council.join(p) != null, "and nobody walks back in the same day");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "council_1", timeoutTicks = 100)
    public static void theWantedMayNotKillAnOfficerWhoComesForThem(GameTestHelper h) {
        var land = com.arcaneguilds.land.LandData.get(h.getLevel().getServer());
        boolean pvp = land.pvpOutsideZones();
        land.setPvpOutsideZones(true);
        var v = officer(h);
        var a = officer(h);
        Council.join(v);
        Law.crime(a, Crime.KILLING, "a stranger");
        long before = Law.file(a).bounty;
        a.hurt(a.damageSources().playerAttack(v), 1);
        v.die(v.damageSources().playerAttack(a));
        land.setPvpOutsideZones(pvp);
        h.assertTrue(Law.file(a).crimesOf(Crime.OFFICER) == 1 && Law.file(a).bounty == before + Crime.OFFICER.price, "a crime, even in self-defence: " + Law.file(a).bounty);
        h.assertTrue(Council.member(v), "and the officer did nothing wrong");
        h.succeed();
    }

    private static void play(GameTestHelper h, String kind, int place) {
        play(h, kind, place, p -> QuestProbe.scene(p, kind));
    }

    static void play(GameTestHelper h, String kind, int place, java.util.function.Function<ServerPlayer, QuestCatalog.Quest> take) {
        var p = officer(h);
        var level = h.getLevel();
        p.setInvulnerable(true);
        int x = 6000 + place * 600, z = 6000;
        for (int cx = -7; cx <= 7; cx++) for (int cz = -7; cz <= 7; cz++) level.setChunkForced((x >> 4) + cx, (z >> 4) + cz, true);
        p.teleportTo(level, x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z, 0, 0);
        p.hasChangedDimension();
        var q = take.apply(p);
        int[] people = {0};
        h.onEachTick(() -> {
            if (h.getTick() % 5 != 0 || QuestProbe.past(p, q, kind)) return;
            Quests.check(p, q);
            people[0] = Math.max(people[0], QuestScenes.here(p).size());
            if (h.getTick() % 10 == 0) QuestProbe.officer(p, q, kind);
        });
        h.succeedWhen(() -> {
            h.assertTrue(QuestProbe.past(p, q, kind), kind + " in " + q.title() + ": " + Arrays.toString(Quests.progress(p, q.id())) + ", " + people[0] + " here");
            h.assertTrue(people[0] > 0, "the scene was really there");
            h.assertFalse(QuestProbe.sloppy(p, q), "played without a mistake");
            h.assertTrue(QuestScenes.everybody(p).isEmpty() || Quests.active(p, q.id()), "nothing stays behind");
            Quests.drop(p, q.id());
            for (int cx = -7; cx <= 7; cx++) for (int cz = -7; cz <= 7; cz++) level.setChunkForced((x >> 4) + cx, (z >> 4) + cz, false);
        });
    }

    @GameTest(template = "empty", batch = "council_2", timeoutTicks = 1200)
    public static void cluesAreFound(GameTestHelper h) { play(h, "clues", 0); }

    @GameTest(template = "empty", batch = "council_2", timeoutTicks = 1200)
    public static void theRightOneIsAccused(GameTestHelper h) { play(h, "accuse", 1); }

    @GameTest(template = "empty", batch = "council_2", timeoutTicks = 1200)
    public static void thePrisonerReachesTheWagon(GameTestHelper h) { play(h, "escort", 2); }

    @GameTest(template = "empty", batch = "council_2", timeoutTicks = 1200)
    public static void thePapersLeaveTheCamp(GameTestHelper h) { play(h, "sneak", 3); }

    @GameTest(template = "empty", batch = "council_2", timeoutTicks = 1600)
    public static void theSealHolds(GameTestHelper h) { play(h, "seal", 4); }

    @GameTest(template = "empty", batch = "council_2", timeoutTicks = 1200)
    public static void theWantedComeAlongAlive(GameTestHelper h) { play(h, "arrest", 5); }

    /** A squad is a scene of its own: whoever asks who is in a mission must not get the knights instead, whatever the order. */
    @GameTest(template = "empty", batch = "council_2", timeoutTicks = 200)
    public static void aSquadNeverHidesTheWanted(GameTestHelper h) {
        var level = h.getLevel();
        int x = 6000 + 7 * 600, z = 6000;
        for (int cx = -7; cx <= 7; cx++) for (int cz = -7; cz <= 7; cz++) level.setChunkForced((x >> 4) + cx, (z >> 4) + cz, true);
        var captains = new java.util.LinkedHashMap<ServerPlayer, QuestCatalog.Quest>();
        for (int i = 0; i < 8; i++) {
            var p = officer(h);
            p.setInvulnerable(true);
            p.teleportTo(level, x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z, 0, 0);
            p.hasChangedDimension();
            captains.put(p, QuestProbe.captain(p, "arrest"));
        }
        h.onEachTick(() -> {
            if (h.getTick() % 5 == 0) captains.forEach(Quests::check);
        });
        h.succeedWhen(() -> {
            captains.forEach((p, q) -> {
                h.assertTrue(QuestScenes.everybody(p).stream().anyMatch(CouncilTests::knight), "the squad came along");
                h.assertTrue(!QuestScenes.here(p).isEmpty() && QuestScenes.here(p).stream().noneMatch(CouncilTests::knight), "the wanted are found, not the squad: " + QuestScenes.here(p));
            });
            captains.forEach((p, q) -> Quests.drop(p, q.id()));
            for (int cx = -7; cx <= 7; cx++) for (int cz = -7; cz <= 7; cz++) level.setChunkForced((x >> 4) + cx, (z >> 4) + cz, false);
        });
    }

    private static boolean knight(net.minecraft.world.entity.Entity e) {
        return e instanceof com.arcaneguilds.quest.SceneMage m && m.look().equals("rune_knight");
    }

    @GameTest(template = "empty", batch = "council_2", timeoutTicks = 1200)
    public static void theEvidenceIsSaved(GameTestHelper h) { play(h, "crates", 6); }

    @GameTest(template = "empty", batch = "council_1")
    public static void officersOnlySeeWhatTheirRankMayDo(GameTestHelper h) {
        var p = officer(h);
        Council.join(p);
        var catalog = QuestCatalog.active();
        for (var q : catalog.quests(catalog.chapter("contracts"))) {
            if (com.arcaneguilds.quest.CouncilMissions.tier(q.id()) <= 0) continue;
            GuildBoard.actCouncil(p, "quest|" + q.id());
            h.assertFalse(Quests.active(p, q.id()), "a recruit can't take " + q.title());
        }
        h.succeed();
    }
}
