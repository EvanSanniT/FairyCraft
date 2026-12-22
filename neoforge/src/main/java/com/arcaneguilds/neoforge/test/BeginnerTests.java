package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.quest.Lessons;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.Quests;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.KeybindContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A brand-new player learns the game without staff: the tutorial starts by itself, needs no NPC, and /guide leads on. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class BeginnerTests {
    private static final String BOOK = "how_it_works/the_quest_book";

    /** A player who never picked a magic, in a world where nobody placed the tutorial's people. */
    private static ServerPlayer newcomer(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        for (String person : List.of("guild_trainer", "guild_master"))
            QuestPlaces.of(p.server).remove(QuestPlaces.NPC + person);
        return p;
    }

    private static CompoundTag hud(ServerPlayer p) {
        var t = new CompoundTag();
        Quests.writeHud(p, t);
        return t.getCompound("quest");
    }

    /** Plays First Spells the way a player does: pick, cast, then hit the target that rises. */
    private static void firstSpells(GameTestHelper h, ServerPlayer p) {
        Quests.onSpellHit(p);
        Quests.onAction(p, "cast_spell");
        h.assertTrue(hud(p).getInt("step") == 1 && Lessons.targetOf(p) == null, "Picking a spell comes first: " + hud(p));
        Quests.onAction(p, "pick_spell");
        h.assertTrue(hud(p).getInt("step") == 2, "then casting it: " + hud(p));
        Quests.onAction(p, "cast_spell");
        var target = Lessons.targetOf(p);
        h.assertTrue(target != null && target.isCurrentlyGlowing(), "Casting raises a practice target");
        for (int i = 0; i < 5; i++) Quests.onSpellHit(p);
        h.assertTrue(target.isRemoved() && Lessons.targetOf(p) == null, "which goes when the step is done");
    }

    private static void run(ServerPlayer p, String command) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(0), command);
    }

    @GameTest(template = "empty", batch = "beginner-start")
    public static void theFirstPickStartsTheTutorialOnce(GameTestHelper h) {
        var p = newcomer(h);
        h.assertTrue("pick".equals(Welcome.next(p).id()), "/guide first asks for a magic");
        h.assertFalse(Quests.active(p, Quests.FIRST_SPELLS), "Nothing starts before the pick");
        h.assertTrue(ModNetwork.bindSchool(p, School.FIRE, 0), "A new player signs the Ledger");
        h.assertTrue(Quests.active(p, Quests.FIRST_SPELLS), "The first pick starts First Spells");
        h.assertTrue("First Spells".equals(hud(p).getString("title")) && "pick_spell".equals(hud(p).getString("action")),
                "and the HUD follows it: " + hud(p));
        h.assertTrue("quest".equals(Welcome.next(p).id()), "/guide names the tracked quest");

        Quests.reset(p, Quests.FIRST_SPELLS);
        h.assertFalse(Quests.welcome(p), "It never starts by itself a second time");
        h.assertFalse(Quests.active(p, Quests.FIRST_SPELLS), "so dropping it sticks");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "beginner-existing")
    public static void anExistingMageIsLeftAlone(GameTestHelper h) {
        var p = newcomer(h);
        // A mage from before this feature: bound, nothing in the quest log.
        h.assertTrue(PlayerStore.INSTANCE.magic(p).bind(School.FIRE, 0), "An old save's mage");
        h.assertFalse(ModNetwork.bindSchool(p, School.WATER, PlayerStore.INSTANCE.magic(p).revision), "can't pick again");
        Quests.check(p, Step43Tests.quest(Quests.FIRST_SPELLS));
        h.assertTrue(hud(p).isEmpty(), "and gets no quest");
        // Staff reset the magic and the mage picks a new one: still not a newcomer.
        var d = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(d.unbind() && ModNetwork.bindSchool(p, School.WATER, d.revision), "A reset mage signs again");
        h.assertFalse(Quests.active(p, Quests.FIRST_SPELLS), "The tutorial isn't forced on them");
        h.assertTrue("tutorial".equals(Welcome.next(p).id()), "/guide offers it instead");
        run(p, "guide tutorial");
        h.assertTrue(Quests.active(p, Quests.FIRST_SPELLS), "and starts it when asked");
        h.succeed();
    }

    /** Walks the whole chapter as loaded, so it keeps holding when steps are added to the tutorial. */
    @GameTest(template = "empty", batch = "beginner-alone", timeoutTicks = 200)
    public static void theTutorialFinishesWithoutAnyNpc(GameTestHelper h) {
        var p = newcomer(h);
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        p.setInvulnerable(true);
        ModNetwork.bindSchool(p, School.FIRE, 0);
        firstSpells(h, p);
        h.assertTrue(Quests.done(p, Quests.FIRST_SPELLS), "Five hits finish it with no trainer to return to");
        var chapter = QuestCatalog.active().quests(QuestCatalog.active().chapter("how_it_works"));
        String second = chapter.get(1).id();
        h.assertTrue(Quests.active(p, second) && !hud(p).isEmpty(), "The next lesson follows by itself: " + second);
        // Steps other than the fight are covered by their own tests; get to the fight.
        for (var q : chapter) {
            if (q.id().equals("how_it_works/real_fight")) break;
            if (Quests.active(p, q.id())) Quests.forceComplete(p, q);
        }
        h.assertTrue(Quests.active(p, "how_it_works/real_fight"), "The fight starts by itself");
        h.runAfterDelay(2, () -> {
            var foes = h.getLevel().getEntitiesOfClass(Mob.class, new AABB(at).inflate(20),
                    m -> m.isAlive() && m.hasCustomName() && "Training Foe".equals(m.getCustomName().getString()));
            h.assertTrue(foes.size() == 3, "Three training foes rise, got " + foes.size());
            foes.forEach(Entity::kill);
            h.runAfterDelay(2, () -> {
                h.assertTrue(Quests.done(p, "how_it_works/real_fight"), "Beating them finishes the fight");
                h.assertTrue(Quests.active(p, BOOK), "and starts the last lesson");
                h.assertTrue("quest_book".equals(hud(p).getString("action")), "which asks for the Quest Book: " + hud(p));
                int before = PlayerStore.INSTANCE.magic(p).jewel();
                Quests.openBook(p);
                h.assertFalse(Quests.done(p, BOOK), "then for the guide");
                run(p, "guide money");
                h.assertTrue(Quests.done(p, BOOK), "With no Guild Master, opening a topic finishes the tutorial");
                h.assertTrue(PlayerStore.INSTANCE.magic(p).jewel() - before == 50_000, "and pays 50,000 Jewel");
                h.assertTrue("guild".equals(Welcome.next(p).id()), "/guide moves on to guilds");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "beginner-npc")
    public static void aPlacedTrainerStillTakesTheQuestIn(GameTestHelper h) {
        var p = newcomer(h);
        var npc = ModRegistry.QUEST_NPC.get().create(h.getLevel());
        npc.setPerson(QuestCatalog.active().npcs().get("guild_trainer"));
        var at = h.absolutePos(new BlockPos(2, 2, 2));
        npc.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        h.getLevel().addFreshEntity(npc);
        QuestPlaces.of(p.server).noteNpc("guild_trainer", h.getLevel(), at);
        ModNetwork.bindSchool(p, School.FIRE, 0);
        var q = Step43Tests.quest(Quests.FIRST_SPELLS);
        firstSpells(h, p);
        h.assertTrue(Quests.active(p, q.id()), "With a trainer about, the quest goes back to them");
        h.assertTrue(hud(p).getString("task").equals("Return to the Guild Trainer"), "and the HUD says so");
        npc.discard();
        h.assertTrue(Quests.unplaced(p, "guild_trainer"), "A removed trainer is forgotten");
        Quests.check(p, q);
        h.assertTrue(Quests.done(p, q.id()), "and the waiting quest finishes by itself");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "beginner-guide")
    public static void guideTopicsAreShortAndUseLiveKeys(GameTestHelper h) {
        var p = newcomer(h);
        var keys = new HashSet<String>();
        for (var topic : Welcome.Topic.values()) {
            var lines = Welcome.topic(p.server, topic);
            h.assertTrue(!lines.isEmpty() && lines.size() <= 6, topic + " is short: " + lines.size());
            for (var line : lines) {
                collectKeys(line, keys);
                h.assertFalse(line.getString().startsWith("guide.arcaneguilds."), "Missing text: " + line.getString());
            }
            h.assertTrue(p.server.getCommands().getDispatcher().getRoot().getChild("guide").getChild(topic.id()) != null,
                    "/guide " + topic.id() + " is a command");
        }
        for (String need : List.of("key.sneak", "key.arcaneguilds.cast", "key.arcaneguilds.ledger",
                "key.arcaneguilds.dodge_key", "key.arcaneguilds.charge_mana_hold"))
            h.assertTrue(keys.contains(need), "The guide names " + need + " as a live key: " + keys);
        h.assertTrue(clicks(Welcome.next(p).line()), "The first step can be clicked");
        h.succeed();
    }

    /** With Jewel Economy on the server, quests and jobs pay its bank, and nothing is left behind in the old wallet. */
    @GameTest(template = "empty", batch = "beginner-bank")
    public static void questsPayTheJewelEconomyBank(GameTestHelper h) {
        var p = newcomer(h);
        ModNetwork.bindSchool(p, School.FIRE, 0);
        PlayerStore.INSTANCE.magic(p).earnJewel(300);
        var bank = new java.util.HashMap<java.util.UUID, Long>();
        Jewels.useTestBank(bank);
        try {
            Jewels.moveWallet(p);
            h.assertTrue(Jewels.balance(p) == 300 && PlayerStore.INSTANCE.magic(p).jewel() == 0, "The old wallet moves over");
            Jewels.moveWallet(p);
            h.assertTrue(Jewels.balance(p) == 300, "only once");
            var q = Step43Tests.quest("hakobe/pack_for_snow");
            Quests.start(p, q);
            Quests.forceComplete(p, q);
            h.assertTrue(q.reward().jewel() >= 20_000 && Jewels.balance(p) == 300 + q.reward().jewel(),
                    "A quest pays the bank: " + Jewels.balance(p));
            h.assertTrue(PlayerStore.INSTANCE.magic(p).jewel() == 0, "and not the wallet");
            h.assertFalse(Jewels.charge(p, 10_000_000, "test"), "Nobody spends more than they have");
            h.assertTrue(Jewels.charge(p, 300, "test") && Jewels.balance(p) == q.reward().jewel(), "Spending takes from it");
        } finally {
            Jewels.useTestBank(null);
        }
        h.succeed();
    }

    /** Quest text names keys as tokens: each player reads their own, and no letter is written into the data. */
    @GameTest(template = "empty", batch = "beginner-guide")
    public static void tutorialTextUsesLiveKeys(GameTestHelper h) {
        var keys = new HashSet<String>();
        for (var q : QuestCatalog.active().quests(QuestCatalog.active().chapter("how_it_works"))) {
            var texts = new java.util.ArrayList<>(List.of(q.summary(), q.startText(), q.doneText()));
            q.tasks().forEach(t -> texts.add(t.text()));
            for (String text : texts) {
                var line = com.arcaneguilds.core.KeyText.of(text);
                collectKeys(line, keys);
                h.assertFalse(text.replaceAll("Rank [A-Z]", "").matches(".*\\b[B-HJ-Z]\\b.*"), "A fixed key letter: " + text);
                h.assertFalse(line.getString().contains("{key"), "An unread key: " + text);
            }
        }
        h.assertTrue(keys.containsAll(List.of("key.sneak", "key.chat", "key.arcaneguilds.cast", "key.arcaneguilds.ledger",
                "key.arcaneguilds.dodge_key", "key.arcaneguilds.charge_mana_hold")), "The keys it teaches: " + keys);
        h.succeed();
    }

    private static void collectKeys(Component c, Set<String> out) {
        if (c.getContents() instanceof KeybindContents k) out.add(k.getName());
        if (c.getContents() instanceof TranslatableContents t)
            for (Object arg : t.getArgs()) if (arg instanceof Component a) collectKeys(a, out);
        for (var s : c.getSiblings()) collectKeys(s, out);
    }

    private static boolean clicks(Component c) {
        if (c.getStyle().getClickEvent() != null
                && c.getStyle().getClickEvent().getAction() == ClickEvent.Action.RUN_COMMAND) return true;
        if (c.getContents() instanceof TranslatableContents t)
            for (Object arg : t.getArgs()) if (arg instanceof Component a && clicks(a)) return true;
        return c.getSiblings().stream().anyMatch(BeginnerTests::clicks);
    }
}
