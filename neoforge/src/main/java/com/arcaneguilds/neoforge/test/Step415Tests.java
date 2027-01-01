package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.bounty.JewelBank;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.DuelRules;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.LostSources;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.Arena;
import com.arcaneguilds.quest.FaceCountdown;
import com.arcaneguilds.quest.PlayerRequests;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.Saints;
import com.arcaneguilds.quest.SeasonRules;
import com.arcaneguilds.quest.Seasons;
import com.arcaneguilds.world.tartaros.GateBossRules;
import com.arcaneguilds.world.tartaros.GateBosses;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.UUID;

/** Steps 4.14 and 4.15: seasons, themes, player requests, the arena, the Wizard Saints and the Face countdown. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step415Tests {
    /** A Monday week whose theme is {@code t}. */
    private static long weekOf(SeasonRules.Theme t) {
        long w = SeasonRules.FIRST_WEEK + 400;
        while (SeasonRules.theme(w) != t) w++;
        return w;
    }

    @GameTest(template = "empty", batch = "step414_seasons")
    public static void seasonMarksPayEachTierOnceAndStartOver(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        try {
            Seasons.useTestWeek(SeasonRules.FIRST_WEEK + 400);
            Seasons.add(p, 19);
            h.assertFalse(Quests.titles(p).contains("Season Legend"), "No tier yet");
            Seasons.add(p, 300);
            h.assertTrue(Seasons.marks(p) == 319, "Marks add up");
            h.assertTrue(Quests.titles(p).contains("Season Legend"), "The last tier gives its title");
            int slots = used(p);
            Seasons.add(p, 50);
            h.assertTrue(used(p) == slots, "No tier pays twice");
            Seasons.useTestWeek(SeasonRules.FIRST_WEEK + 404);
            h.assertTrue(Seasons.marks(p) == 0, "A new season starts from nothing");
            h.assertTrue(Quests.titles(p).contains("Season Legend"), "but titles stay");
        } finally {
            Seasons.useTestWeek(null);
        }
        h.succeed();
    }

    private static int used(ServerPlayer p) {
        int n = 0;
        for (var s : p.getInventory().items) n += s.getCount();
        return n;
    }

    @GameTest(template = "empty", batch = "step414_requests")
    public static void aRequestHoldsTheJewelAndPaysWhoeverFillsIt(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var a = Step43Tests.mage(h);
        var b = Step43Tests.mage(h);
        var bank = new HashMap<UUID, Long>();
        JewelBank.useTestBank(bank);
        try {
            Jewels.pay(server, a.getUUID(), 1000, "test");
            long had = Jewels.balance(server, a.getUUID()), other = Jewels.balance(server, b.getUUID());
            var bread = ResourceLocation.parse("minecraft:bread");
            h.assertTrue(PlayerRequests.post(a, ResourceLocation.parse("minecraft:nothing_real"), 1, 1) != null, "Only real items");
            h.assertTrue(PlayerRequests.post(a, bread, 10, had + 1) != null, "Only Jewel you have");
            String no = PlayerRequests.post(a, bread, 10, 400);
            h.assertTrue(no == null, "The request goes up: " + no);
            h.assertTrue(Jewels.balance(server, a.getUUID()) == had - 400, "Its Jewel is held");
            int id = PlayerRequests.newest(server);
            h.assertTrue(PlayerRequests.fill(a, id) != null, "Nobody fills their own");
            b.getInventory().add(new ItemStack(Items.BREAD, 9));
            h.assertTrue(PlayerRequests.fill(b, id) != null, "Nine aren't ten");
            var named = new ItemStack(Items.BREAD, 5);
            named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Keepsake"));
            b.getInventory().add(named);
            h.assertTrue(PlayerRequests.fill(b, id) != null, "A renamed item is never taken");
            b.getInventory().add(new ItemStack(Items.BREAD, 3));
            no = PlayerRequests.fill(b, id);
            h.assertTrue(no == null, "Filled: " + no);
            h.assertTrue(b.getInventory().countItem(Items.BREAD) == 7, "Ten taken, two and the keepsakes left");
            h.assertTrue(Jewels.balance(server, b.getUUID()) == other + 400, "and paid");
            h.assertTrue(PlayerRequests.fill(b, id) != null, "Only once");
            PlayerRequests.collect(a);
            h.assertTrue(a.getInventory().countItem(Items.BREAD) == 10, "The bread reaches its owner");

            h.assertTrue(PlayerRequests.post(a, bread, 2, 100) == null, "One more");
            a.setHealth(0);
            no = PlayerRequests.fill(b, PlayerRequests.newest(server));
            h.assertTrue(no == null, "It can be filled while its owner is on the death screen: " + no);
            PlayerRequests.collect(a);
            h.assertTrue(a.getInventory().countItem(Items.BREAD) == 10, "Nothing goes into a bag that is about to be emptied");
            a.setHealth(a.getMaxHealth());
            PlayerRequests.collect(a);
            h.assertTrue(a.getInventory().countItem(Items.BREAD) == 12, "It waited until they were back");
            had -= 100;

            h.assertTrue(PlayerRequests.post(a, bread, 1, 100) == null, "Another one");
            int second = PlayerRequests.newest(server);
            h.assertTrue(PlayerRequests.cancel(b, second) != null, "Only its owner takes it down");
            h.assertTrue(PlayerRequests.cancel(a, second) == null, "The owner can");
            h.assertTrue(Jewels.balance(server, a.getUUID()) == had - 400, "and the Jewel comes back");
        } finally {
            JewelBank.useTestBank(null);
        }
        h.succeed();
    }

    /** Beats the Saint rules' bar: Prestige V and the King's seal. */
    private static ServerPlayer saintly(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        Progression.setPrestige(p, 5);
        PlayerStore.INSTANCE.extra(p).putInt(GateBosses.SEALS, 1 << GateBossRules.KING);
        return p;
    }

    @GameTest(template = "empty", batch = "step414_saints", timeoutTicks = 600)
    public static void aChallengerWinsASaintsSeatInTheArena(GameTestHelper h) {
        var server = h.getLevel().getServer();
        for (int i = 1; i <= 10; i++) Saints.empty(server, i);
        var plain = Step43Tests.mage(h);
        h.assertTrue(Saints.claim(plain) != null, "A new mage can't sign");
        var a = saintly(h);
        var b = saintly(h);
        String no = Saints.claim(a);
        h.assertTrue(no == null && Saints.seatOf(server, a.getUUID()) == 1, "The first to sign takes seat 1: " + no);
        h.assertTrue(Quests.titles(a).contains("God of Ishgar"), "with its title");
        h.assertTrue(Saints.challenge(b, 2) != null, "An empty seat can't be challenged");
        no = Saints.challenge(b, 1);
        h.assertTrue(no == null, "The challenge stands: " + no);
        var mid = h.absolutePos(new BlockPos(2, 1, 2));
        var old = plain.position();
        plain.teleportTo(mid.getX() + .5, mid.getY(), mid.getZ() + .5);
        QuestPlaces.of(server).set(Arena.PLACE, plain, 24);
        plain.teleportTo(old.x, old.y, old.z);
        var from = a.position();
        no = Saints.accept(a);
        h.assertTrue(no == null, "The duel starts: " + no);
        h.assertTrue(Duels.inDuel(a) && Duels.inDuel(b) && Arena.busy(), "Both are fighting in the arena");
        h.assertTrue(a.position().distanceTo(from) > 1, "They were brought in");
        h.runAfterDelay(DuelRules.COUNTDOWN_SECONDS * 20 + 15, () -> {
            a.setHealth(a.getMaxHealth());
            h.assertTrue(Duels.intercept(a, a.damageSources().playerAttack(b)), "The last blow is called off");
            h.assertFalse(Arena.busy(), "The arena is free");
            h.assertTrue(Saints.seatOf(server, b.getUUID()) == 1 && Saints.seatOf(server, a.getUUID()) == 0, "The winner sits");
            h.assertFalse(Quests.titles(a).contains("God of Ishgar"), "and the title moves with the seat");
            h.assertTrue(Quests.titles(b).contains("God of Ishgar"), "to the winner");
            h.runAfterDelay(100, () -> {
                h.assertTrue(a.position().distanceTo(from) < 1.5, "Everyone goes back to where they were");
                QuestPlaces.of(server).remove(Arena.PLACE);
                Saints.empty(server, 1);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step415_faces", timeoutTicks = 200)
    public static void silencingEveryFacePaysAndLeavesNothingBehind(GameTestHelper h) {
        var level = h.getLevel();
        var server = level.getServer();
        FaceCountdown.stop(server);
        var p = Step43Tests.mage(h);
        if (level != server.overworld()) {
            h.succeed();
            return;
        }
        try {
            Seasons.useTestWeek(SeasonRules.FIRST_WEEK + 500);
            var q = Step43Tests.quest("tartaros/three_thousand_faces");
            Quests.start(p, q);
            // A mage whose surroundings aren't loaded gets no Face: nobody could reach its Warden.
            for (int i = 1; i <= 6; i++) Step43Tests.mage(h).setPos(i * 100_000, p.getY(), 0);
            var area = new AABB(p.blockPosition()).inflate(160);
            int blocks = level.getEntitiesOfClass(Display.BlockDisplay.class, area).size();
            // Players other tests left behind would get Faces of their own, out where nothing is loaded.
            for (var other : level.players()) if (other != p) other.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            h.assertTrue(FaceCountdown.start(server, p), "The countdown starts");
            h.assertFalse(FaceCountdown.start(server, p), "one at a time");
            var wardens = FaceCountdown.wardens();
            h.assertTrue(wardens.size() >= 3, "Every Face has a Warden: " + wardens.size());
            h.assertTrue(level.getEntitiesOfClass(Display.BlockDisplay.class, area).size() > blocks, "and is seen");
            long xp = PlayerStore.INSTANCE.magic(p).xp();
            for (var w : wardens) {
                w.invulnerableTime = 0;
                w.hurt(level.damageSources().playerAttack(p), 1_000_000);
            }
            h.assertFalse(FaceCountdown.running(), "Silencing them all ends it");
            h.assertTrue(level.getEntitiesOfClass(Display.BlockDisplay.class, area).size() == blocks, "No piece is left");
            h.assertTrue(Quests.done(p, q.id()) || Quests.progress(p, q.id())[0] >= 3, "The quest counted them");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).xp() > xp, "and it paid");
            h.assertTrue(Seasons.marks(p) >= SeasonRules.EVENT_MARKS, "with Season Marks");
            h.assertTrue(FaceCountdown.regenShare(p) == 1, "Mana is untouched");

            h.assertTrue(FaceCountdown.start(server, p), "Another");
            FaceCountdown.runOut(server);
            h.assertTrue(FaceCountdown.wardens().isEmpty(), "The Wardens leave with the pulse");
            h.assertTrue(FaceCountdown.regenShare(p) == .5f, "Mana returns at half speed");
        } finally {
            FaceCountdown.stop(server);
            Seasons.useTestWeek(null);
        }
        h.assertTrue(FaceCountdown.regenShare(p) == 1, "until it is over");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void gatesCountForTheTartarosQuestsAndTheStoryWakesTheMirror(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var any = Step43Tests.quest("tartaros/seals_of_the_nine_gates");
        var king = Step43Tests.quest("tartaros/the_underworld_king");
        Quests.start(p, any);
        Quests.start(p, king);
        Quests.onGateBroken(p, false);
        h.assertTrue(Quests.progress(p, any.id())[0] == 1 && Quests.progress(p, king.id())[0] == 0, "A keeper isn't the King");
        Quests.onGateBroken(p, true);
        h.assertTrue(Quests.progress(p, any.id())[0] == 1, "and the King isn't a keeper");
        h.assertFalse(LostSources.hasFlag(p, "tartaros_reached"), "The mirror still sleeps");
        var island = Step43Tests.quest("tartaros/the_hidden_island");
        Quests.start(p, island);
        Quests.forceComplete(p, island);
        h.assertTrue(LostSources.hasFlag(p, "tartaros_reached"), "Finding the Cube wakes it");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step415_foes")
    public static void questFoesAreGrownStayThemselvesAndComeForTheirMage(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var level = h.getLevel();
        var quest = Step43Tests.quest("tartaros/guard_the_old_councillors");
        var at = h.absolutePos(new BlockPos(2, 2, 2));
        for (String type : new String[]{"zombified_piglin", "zoglin", "husk", "piglin_brute", "hoglin"}) {
            var task = new QuestCatalog.Task(QuestCatalog.TaskType.DEFEAT, "minecraft:" + type, 1, "", "Test Foe",
                    QuestCatalog.Role.MINIBOSS, "", 1.3, 0x9E3D22, "");
            for (int i = 0; i < 40; i++) {
                var foe = Quests.spawnFoe(level, task, quest, p.getUUID(), at);
                h.assertTrue(foe != null, type + " spawns");
                h.assertFalse(foe.isBaby() || foe.isPassenger(), type + " is never a baby or a rider");
                if (foe instanceof AbstractPiglin piglin) h.assertFalse(piglin.isConverting(), type + " stays itself");
                if (foe instanceof Hoglin hoglin) h.assertFalse(hoglin.isConverting(), type + " stays itself");
                if (foe instanceof NeutralMob neutral)
                    h.assertTrue(p.getUUID().equals(neutral.getPersistentAngerTarget()) && neutral.isAngry(), type + " is after its mage");
                foe.discard();
            }
        }
        h.succeed();
    }
}
