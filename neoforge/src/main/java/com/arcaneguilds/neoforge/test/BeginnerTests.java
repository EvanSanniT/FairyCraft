package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.School;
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
        h.assertTrue("First Spells".equals(hud(p).getString("title")) && hud(p).getInt("need") == 5,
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
        for (int i = 0; i < 5; i++) Quests.onSpellHit(p);
        h.assertTrue(Quests.done(p, Quests.FIRST_SPELLS), "Five hits finish it with no trainer to return to");
        h.assertTrue(PlayerStore.INSTANCE.magic(p).jewel() >= 50, "and pay its Jewel");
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
                h.assertTrue(hud(p).getString("task").contains("Quests tab"),
                        "With no Guild Master it asks for the Quest Book: " + hud(p).getString("task"));
                Quests.openBook(p);
                h.assertTrue(Quests.done(p, BOOK), "Opening the book finishes the tutorial");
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
        for (int i = 0; i < 5; i++) Quests.onSpellHit(p);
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
