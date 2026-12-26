package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.law.Broker;
import com.arcaneguilds.law.Council;
import com.arcaneguilds.law.Dark;
import com.arcaneguilds.law.DarkRules;
import com.arcaneguilds.law.Law;
import com.arcaneguilds.law.LawRules.Crime;
import com.arcaneguilds.quest.DarkJobs;
import com.arcaneguilds.quest.GuildBoard;
import com.arcaneguilds.quest.QuestProbe;
import com.arcaneguilds.quest.Quests;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Dark guilds: turning to the dark side and back, their jobs and the black market. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class DarkTests {
    private static GuildData.Guild guild(ServerPlayer p, String name) {
        var data = GuildData.get(p.server);
        if (data.byName(name) != null) data.disband(data.byName(name));
        return data.create(name, p.getUUID());
    }

    /** Somebody the underworld trusts: C-Class, with quests behind them and the tribute in hand. */
    static ServerPlayer proven(GameTestHelper h) {
        var p = CouncilTests.officer(h);
        com.arcaneguilds.magic.progress.Progression.setLevel(p, DarkRules.LEVEL);
        QuestProbe.finished(p, DarkRules.QUESTS);
        com.arcaneguilds.land.Jewels.pay(p, DarkRules.TRIBUTE, "test");
        return p;
    }

    @GameTest(template = "empty", batch = "dark_1", timeoutTicks = 100)
    public static void aDarkGuildHasToBeEarned(GameTestHelper h) {
        var p = CouncilTests.officer(h);
        var g = guild(p, "DarkFive");
        com.arcaneguilds.land.Jewels.pay(p, DarkRules.TRIBUTE + 1_000, "test");
        h.assertTrue(Dark.turn(p) != null && !g.dark, "not for a beginner");
        com.arcaneguilds.magic.progress.Progression.setLevel(p, DarkRules.LEVEL);
        h.assertTrue(Dark.turn(p) != null && !g.dark, "not without quests behind them");
        QuestProbe.finished(p, DarkRules.QUESTS);
        long had = com.arcaneguilds.land.Jewels.balance(p);
        h.assertTrue(Dark.missing(p) == null && Dark.turn(p) == null && g.dark, "now they trust you");
        h.assertTrue(com.arcaneguilds.land.Jewels.balance(p) == had - DarkRules.TRIBUTE, "for the tribute");
        long before = com.arcaneguilds.land.Jewels.balance(p);
        Dark.done(p, 0, true, 40_000);
        h.assertTrue(com.arcaneguilds.land.Jewels.balance(p) == before + 10_000, "a job nobody saw pays a quarter more");
        Dark.done(p, 0, false, 40_000);
        h.assertTrue(com.arcaneguilds.land.Jewels.balance(p) <= before + 10_000, "one that was seen doesn't");
        GuildData.get(p.server).disband(g);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "dark_1", timeoutTicks = 100)
    public static void aGuildGoesDarkAndFindsItsWayBack(GameTestHelper h) {
        var p = proven(h);
        var member = CouncilTests.officer(h);
        h.assertTrue(Dark.turn(p) != null, "nobody without a guild");
        h.assertTrue(Council.join(p) == null, "an officer first");
        var g = guild(p, "DarkOne");
        GuildData.get(p.server).addMember(g, member.getUUID());
        Law.guild(p.server, g, 700);
        h.assertTrue(Dark.turn(member) != null && !g.dark, "only the Guild Master decides");
        String job = QuestProbe.job(0);
        h.assertFalse(Dark.offered(p, job), "a lawful guild gets no dark jobs");
        h.assertTrue(Dark.turn(p) == null && g.dark && g.standing() == 0, "dark now");
        h.assertFalse(Council.member(p), "and out of the Council");
        h.assertTrue(Council.join(member) != null, "nobody from a dark guild gets in");
        Law.good(p, "Helped", 50);
        h.assertTrue(g.infamy == 0 && g.reputation == 700, "good deeds don't make it feared");

        int name = Law.file(p).reputation;
        Dark.done(p, 0, true, 0);
        h.assertTrue(g.infamy == DarkRules.infamy(0, true) && Law.file(p).bounty == 0 && Law.file(p).crimesOf(Crime.DARK_JOB) == 0, "unseen");
        Dark.done(p, 0, false, 0);
        h.assertTrue(Law.file(p).crimesOf(Crime.DARK_JOB) == 1 && Law.file(p).bounty == Crime.DARK_JOB.price && Law.file(p).reputation == name, "seen: " + Law.file(p).bounty);

        String back = QuestProbe.job(DarkJobs.REDEMPTION);
        h.assertTrue(Dark.refusal(p, back) != null, "not with a bounty");
        Dark.done(member, DarkJobs.REDEMPTION, true, 0);
        h.assertTrue(g.dark, "a member can't bring the guild back");
        Dark.done(p, DarkJobs.REDEMPTION, true, 0);
        h.assertTrue(!g.dark && g.standing() > 600, "lawful again, with its old name");
        h.assertTrue(Dark.turn(p) != null, "and not dark again the same day");
        GuildData.get(p.server).disband(g);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "dark_1", timeoutTicks = 100)
    public static void whoeverLeavesADarkGuildLeavesItsJobs(GameTestHelper h) {
        var p = proven(h);
        var g = guild(p, "DarkTwo");
        Dark.turn(p);
        var q = QuestProbe.dark(p, "vault");
        h.assertTrue(Quests.active(p, q.id()), "on a job");
        GuildData.get(p.server).disband(g);
        Dark.check(p);
        h.assertFalse(Quests.active(p, q.id()), "no guild, no job");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "dark_1", timeoutTicks = 100)
    public static void aDarkGuildsBoardHasDarkJobs(GameTestHelper h) {
        var p = proven(h);
        var g = guild(p, "DarkThree");
        long before = GuildBoard.notes(p).stream().filter(DarkTests::dark).count();
        Dark.turn(p);
        long after = GuildBoard.notes(p).stream().filter(DarkTests::dark).count();
        long honest = GuildBoard.notes(p).stream().filter(n -> !dark(n) && (n.contains("quest|") || n.contains("request|") || n.contains("magic|"))).count();
        g.infamy = DarkRules.from(2);
        long feared = GuildBoard.notes(p).stream().filter(DarkTests::dark).count();
        GuildData.get(p.server).disband(g);
        h.assertTrue(before == 0 && after >= 5 && after <= 10 && feared > after && feared <= 25, "a handful and the way back, then more: " + before + ", " + after + ", " + feared);
        h.assertTrue(honest == 0, "and nothing for honest mages: " + honest);
        h.succeed();
    }

    private static boolean dark(String note) {
        return note.contains("quest|") && DarkJobs.tier(note.substring(note.indexOf('|') + 1)) >= 0;
    }

    @GameTest(template = "empty", batch = "dark_1", timeoutTicks = 100)
    public static void theBrokerSellsToTheRightPeople(GameTestHelper h) {
        var p = proven(h);
        h.assertTrue(Broker.buy(p, "papers", 1) != null, "not to honest mages");
        var g = guild(p, "DarkFour");
        Dark.turn(p);
        com.arcaneguilds.land.Jewels.pay(p, 10_000_000, "test");
        long now = System.currentTimeMillis(), had = com.arcaneguilds.land.Jewels.balance(p);
        h.assertTrue(Broker.buy(p, "papers", now) != null, "no bounty, no papers");
        Law.file(p).bounty = 400_000;
        String no = Broker.buy(p, "papers", now);
        h.assertTrue(no == null && Law.file(p).bounty == 200_000, "half of it is gone: " + no);
        h.assertTrue(com.arcaneguilds.land.Jewels.balance(p) == had - DarkRules.papersPrice(400_000), "and paid for");
        h.assertTrue(Broker.buy(p, "papers", now + 1000) != null, "once a day");
        h.assertTrue(Broker.buy(p, "trail", now) == null, "a false trail");
        String ware = Broker.stock(now / DarkRules.STOCK).getFirst().id();
        h.assertTrue(Broker.buy(p, ware, now) == null, "goods");
        h.assertTrue(Broker.buy(p, ware, now) != null, "one each");
        h.assertFalse(p.getInventory().isEmpty(), "in the bag");
        Law.file(p).bounty = 0;
        GuildData.get(p.server).disband(g);
        h.succeed();
    }

    private static void play(GameTestHelper h, String kind, int place) {
        CouncilTests.play(h, kind, place, p -> QuestProbe.dark(p, kind));
    }

    @GameTest(template = "empty", batch = "dark_2", timeoutTicks = 1200)
    public static void aVaultIsCracked(GameTestHelper h) { play(h, "vault", 8); }

    @GameTest(template = "empty", batch = "dark_2", timeoutTicks = 1200)
    public static void theCargoReachesTheBoat(GameTestHelper h) { play(h, "smuggle", 9); }

    @GameTest(template = "empty", batch = "dark_2", timeoutTicks = 1200)
    public static void aFriendReachesTheHideout(GameTestHelper h) { play(h, "escort", 10); }

    @GameTest(template = "empty", batch = "dark_2", timeoutTicks = 1200)
    public static void theDrawingsLeaveTheKnightsCamp(GameTestHelper h) { play(h, "sneak", 11); }

    @GameTest(template = "empty", batch = "dark_2", timeoutTicks = 1200)
    public static void theLootIsGoneBeforeTheKnightsCome(GameTestHelper h) { play(h, "crates", 12); }
}
