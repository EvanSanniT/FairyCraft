package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.LostSources;
import com.arcaneguilds.magic.LostTeacher;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.TeacherSpawns;
import com.arcaneguilds.quest.QuestProbe;
import com.arcaneguilds.quest.Quests;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Step 3.2: a Fire Dragon teaches both ways (1st gen training, 3rd gen quests + lacrima + easy duel), leaves
 * after teaching, lacrima gives the 2nd generation, tomes start their trial, and the mirror demon waits for
 * Tartaros. Cooldowns are skipped so 20 training days fit in one test.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step32Tests {
    private static ServerPlayer mage(GameTestHelper h, School school) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
        PlayerStore.INSTANCE.magic(p).bind(school, 0);
        return p;
    }

    private static LostTeacher teacher(GameTestHelper h, String source) {
        LostSources.skipCooldowns = true;
        return TeacherSpawns.spawn(h.getLevel(), h.absolutePos(new BlockPos(2, 2, 5)), LostSources.get(source));
    }

    @GameTest(template = "empty", batch = "step32", timeoutTicks = 40)
    public static void firstGenTrainingEndsInAnOfferAndTheDragonFliesOff(GameTestHelper h) {
        var p = mage(h, School.FIRE);
        var t = teacher(h, "fire_dragon");
        var src = LostSources.get("fire_dragon");
        var steps = src.routes().get("first_gen").steps();
        h.assertTrue(steps.stream().filter(s -> s.type().equals("train")).mapToInt(s -> LostSources.needed(p, src, s)).sum() == 15,
                "A Fire mage trains with the Fire Dragon in 15 sessions (affinity)");
        double last = 0;
        for (var step : steps) {
            if (step.type().equals("train")) for (int i = 0, n = LostSources.needed(p, src, step); i < n; i++) LostSources.talk(p, t);
            else {
                LostSources.talk(p, t);
                h.assertTrue(t.duelling() && t.getMaxHealth() >= last, "A duel closes every block of lessons");
                last = t.getMaxHealth();
                beat(p, t);
            }
        }
        var d = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(d.lost().offer().equals(School.FIRE_DRAGON_SLAYER.id) && d.lost().offerGeneration() == 1,
                "15 sessions must end in a 1st generation offer, got " + d.lost());
        LostMagic.respond(p, "lost_review", d.lost().offer(), d.revision);
        LostMagic.respond(p, "lost_accept", School.FIRE_DRAGON_SLAYER.id, d.revision);
        var now = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(now.school == School.FIRE_DRAGON_SLAYER && now.lost().generation() == 1, "Accepting makes a 1st gen Slayer");
        h.assertTrue(t.isRemoved(), "The dragon flies off after teaching");
        h.assertFalse(TeacherSpawns.canSpawn(h.getLevel().getServer(), "arcaneguilds:fire_dragon"),
                "The dragon stays away for leaves_for_ticks");
        h.assertTrue(p.getInventory().contains(new ItemStack(com.arcaneguilds.core.registry.ModRegistry.LOST_ITEMS.get("teacher_memento_fire_dragon").get())), "The memento scarf is given");
        h.succeed();
    }

    private static int beat(ServerPlayer p, LostTeacher t) {
        int hits = 0;
        while (t.duelling() && hits < 400) {
            t.invulnerableTime = 0;
            t.hurt(p.damageSources().playerAttack(p), 12);
            hits++;
        }
        return hits;
    }

    /** A boss of a quest as strong as {@code p}, fallen. */
    private static net.minecraft.world.entity.LivingEntity boss(GameTestHelper h, ServerPlayer p) {
        var foe = EntityType.ZOMBIE.create(h.getLevel());
        com.arcaneguilds.quest.QuestProbe.arm(foe, p, com.arcaneguilds.quest.QuestCatalog.Role.BOSS);
        return foe;
    }

    @GameTest(template = "empty", batch = "step32", timeoutTicks = 60)
    public static void thirdGenQuestsLacrimaAndRisingDuels(GameTestHelper h) {
        var p = mage(h, School.WATER);
        var t = teacher(h, "fire_dragon");
        p.setShiftKeyDown(true);
        LostSources.talk(p, t); // picks the quests
        p.setShiftKeyDown(false);
        h.assertTrue(LostSources.progress(p, "fire_dragon", "path") == 2, "Sneak + right-click picks the 3rd gen quests");
        for (int i = 0; i < 30; i++) LostSources.onKill(p, EntityType.SKELETON.create(h.getLevel()));
        p.getInventory().add(new ItemStack(Items.BLAZE_ROD, 16));
        LostSources.talk(p, t);
        LostSources.addSurvive(p, "fire_dragon", 30);
        LostSources.talk(p, t);
        h.assertTrue(t.duelling() && beat(p, t) < 100, "A first, easy duel");
        for (int i = 0; i < 5; i++) LostSources.onKill(p, EntityType.ZOMBIE.create(h.getLevel()));
        LostSources.talk(p, t);
        h.assertFalse(t.duelling(), "Common monsters don't count as bosses");
        for (int i = 0; i < 3; i++) LostSources.onKill(p, boss(h, p));
        LostSources.talk(p, t);
        h.assertTrue(t.duelling(), "A harder duel after three bosses");
        beat(p, t);
        LostSources.talk(p, t); // the lacrima
        LostSources.talk(p, t); // the last duel
        h.assertTrue(t.duelling(), "The duel starts after the lacrima, got step " + LostSources.progress(p, "fire_dragon", "step"));
        var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 2));
        h.assertFalse(t.hurt(p.damageSources().mobAttack(zombie), 50), "Nobody else can hit a duelling teacher");
        h.assertTrue(LostTeacher.arenaBlocks(p, p.damageSources().mobAttack(zombie)), "Nobody else can hit the student");
        int hits = beat(p, t);
        // One 12-damage spell a second (starter cooldown 20 ticks): the last duel must fit in its two minutes.
        h.assertTrue(hits * 20 <= LostTeacher.DUEL_TICKS * 3 / 4, "A level-matched mage beats the dragon in time, took " + hits + " hits");
        var d = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(d.lost().offerGeneration() == 3 && d.lost().offer().equals(School.FIRE_DRAGON_SLAYER.id),
                "Winning the duel ends in a 3rd gen offer, got " + d.lost());
        h.assertTrue(t.isAlive(), "The dragon never dies in the duel");
        zombie.discard();
        t.discard();
        h.succeed();
    }

    /** {@code /fc lost find} and {@code skip}: staff visit an awake teacher, get a tome, and can finish a trial step by step. */
    @GameTest(template = "empty", batch = "step32", timeoutTicks = 100)
    public static void staffFindLostMagicAndSkipThroughItsTrial(GameTestHelper h) {
        var p = mage(h, School.WATER);
        var t = teacher(h, "iron_dragon");
        p.teleportTo(p.getX() + 40, p.getY(), p.getZ());
        h.assertTrue(com.arcaneguilds.magic.LostFinder.find(p, "iron_dragon") != null && p.distanceTo(t) < 9, "Finding an awake dragon takes you to it, " + p.distanceTo(t) + " blocks off");
        h.assertTrue(com.arcaneguilds.magic.LostFinder.find(p, "crash_tome") != null
                && p.getInventory().contains(new ItemStack(com.arcaneguilds.core.registry.ModRegistry.LOST_ITEMS.get("lost_tome_crash").get())), "Finding a tome gives you one");
        h.assertTrue(com.arcaneguilds.magic.LostFinder.find(p, "nothing_real") == null, "Unknown names are refused");
        h.assertTrue(com.arcaneguilds.magic.LostFinder.list(p).size() == com.arcaneguilds.magic.LostFinder.names().size() + 1, "Everything is on the list");
        p.setShiftKeyDown(true);
        LostSources.talk(p, t);
        int steps = LostSources.get("iron_dragon").routes().get("third_gen").steps().size();
        for (int i = 0; i < steps; i++) h.assertTrue(LostSources.skipStep(p, "iron_dragon") == i + 1, "Each skip finishes one step");
        h.assertTrue(PlayerStore.INSTANCE.magic(p).lost().offer().equals(School.IRON_DRAGON_SLAYER.id), "The last step ends in the offer");
        t.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step32", timeoutTicks = 20)
    public static void lacrimaAndTomesAndTheTartarosLock(GameTestHelper h) {
        var lacrima = mage(h, School.WIND);
        h.assertTrue(LostSources.useLacrima(lacrima, "sky"), "A Sky Dragon Lacrima offers Sky Dragon Slayer");
        h.assertTrue(PlayerStore.INSTANCE.magic(lacrima).lost().offerGeneration() == 2, "Lacrima = 2nd generation");

        var reader = mage(h, School.EARTH);
        h.assertTrue(LostSources.useTome(reader, "crash_tome"), "Reading a lost tome starts its trial");
        for (int i = 0; i < 25; i++) LostSources.onKill(reader, EntityType.IRON_GOLEM.create(h.getLevel()));
        for (int i = 0; i < 7; i++) LostSources.onKill(reader, boss(h, reader));
        h.assertTrue(PlayerStore.INSTANCE.magic(reader).lost().offer().equals(School.CRASH.id), "The tome trial ends in a Crash offer");

        var gray = mage(h, School.ICE_MAKE);
        var demon = teacher(h, "ice_devil_mirror");
        LostSources.talk(gray, demon);
        h.assertFalse(demon.duelling(), "Before Tartaros the mirror demon ignores you");
        h.assertTrue(TeacherSpawns.mirrorHint(gray).getString().contains("The Hidden Island"), "The clue explains the story gate");
        // Simulate the island objectives, then use the normal quest giver and trial instead of a staff flag.
        var island = QuestProbe.side(gray, "tartaros/the_hidden_island", "");
        Quests.talk(gray, island.turnIn());
        h.assertTrue(Quests.done(gray, island.id()) && Quests.flag(gray, "tartaros_reached"), "Story turn-in unlocks the mirror");
        h.assertFalse(gray.getTags().contains(LostSources.FLAG + "tartaros_reached"), "No staff override");
        LostSources.talk(gray, demon);
        h.assertFalse(demon.duelling(), "It wants to see five bosses fall first");
        for (int i = 0; i < 4; i++) LostSources.onKill(gray, boss(h, gray));
        LostSources.onKill(gray, EntityType.ZOMBIE.create(h.getLevel()));
        h.assertTrue(TeacherSpawns.mirrorHint(gray).getString().contains("4/5"), "Ordinary kills do not count");
        LostSources.onKill(gray, boss(h, gray));
        LostSources.talk(gray, demon);
        h.assertTrue(demon.duelling(), "After Tartaros the mirror duel starts");
        var magic = PlayerStore.INSTANCE.magic(gray);
        demon.hurt(gray.damageSources().playerAttack(gray), 5000);
        h.assertTrue(demon.mirrorPhase() == 2 && magic.lost().offer().isEmpty(), "No offer after round one");
        demon.hurt(gray.damageSources().playerAttack(gray), 5000);
        String ice = School.ICE_DEVIL_SLAYER.id;
        h.assertTrue(magic.lost().offer().equals(ice), "The second round offers Ice Devil Slayer");
        LostMagic.respond(gray, "lost_review", ice, magic.revision);
        LostMagic.respond(gray, "lost_accept", ice, magic.revision);
        h.assertTrue(magic.school == School.ICE_DEVIL_SLAYER, "The story trial can teach Ice Devil Slayer without a raid");
        h.succeed();
    }
}
