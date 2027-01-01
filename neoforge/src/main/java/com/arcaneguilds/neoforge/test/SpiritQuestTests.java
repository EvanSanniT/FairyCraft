package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.SpiritQuests;
import com.arcaneguilds.quest.StoryArenas;
import com.arcaneguilds.quest.StoryBattleRules;
import com.arcaneguilds.quest.StoryBattles;
import com.arcaneguilds.world.spirit.GateRitual;
import com.arcaneguilds.world.spirit.GateRitualRules;
import com.arcaneguilds.world.spirit.SpiritRules;
import com.arcaneguilds.world.spirit.SpiritWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The stories that go through the Spirit World can be finished by a mage of any school (Evan, Jan 1 2027). */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class SpiritQuestTests {
    private static final String HALL = "spirit_king_hall", GROUND = "spirit_world_training_ground", PLAZA = "spirit_gate_plaza";

    /** A Fire mage on this test's own floor who has done everything before {@code quest} and taken it. */
    private static ServerPlayer on(GameTestHelper h, String quest) {
        var p = Step43Tests.mage(h);
        var floor = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 0, 2)));
        p.teleportTo(h.getLevel(), floor.x, floor.y, floor.z, 0, 0);
        p.setDeltaMovement(Vec3.ZERO);
        var q = Step43Tests.quest(quest);
        for (String need : q.requires()) {
            Quests.start(p, Step43Tests.quest(need));
            Quests.forceComplete(p, Step43Tests.quest(need));
        }
        Quests.start(p, q);
        Quests.track(p, quest);
        return p;
    }

    /** Puts a quest spot where {@code /fc quest setup} has it. */
    private static void place(ServerPlayer p, String id, BlockPos at) {
        var from = p.position();
        var level = p.serverLevel();
        SpiritWorld.enter(p);
        p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        QuestPlaces.of(p.server).set(id, p, 4);
        SpiritWorld.leave(p);
        p.teleportTo(level, from.x, from.y, from.z, 0, 0);
    }

    @GameTest(template = "empty", batch = "spirit_quests_1", timeoutTicks = 300)
    public static void aFireMageCrossesForTheirStoryAndOnlyForIt(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        String herald = QuestPlaces.NPC + "spirit_world_herald";
        place(p, PLAZA, SpiritWorld.ARRIVAL.north(4));
        place(p, herald, SpiritWorld.ARRIVAL.offset(-4, 0, -4));
        h.assertTrue(SpiritRules.NOT_CELESTIAL.equals(SpiritWorld.refusal(p)), "without the quest the gate stays shut: " + SpiritWorld.refusal(p));
        var q = on(h, "loke/crossing_the_gate");
        h.assertFalse(SpiritQuests.leads(q), "the shards come first");
        q.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.AMETHYST_SHARD, 4));
        Quests.check(q, Step43Tests.quest("loke/crossing_the_gate"));
        h.assertTrue(SpiritQuests.crosses(q) && SpiritWorld.refusal(q) == null, "then the story leads in: " + SpiritWorld.refusal(q));
        var ring = h.absolutePos(new BlockPos(1, 1, 1)).above(120);
        h.assertTrue(com.arcaneguilds.world.spirit.SpiritEntrance.set(h.getLevel(), ring), "the Gate of Keys is raised");
        h.assertTrue(ring.equals(Quests.trackedTargetPos(q)) && SpiritQuests.crosses(q), "the arrow leads to it, and the ride still goes straight in");
        com.arcaneguilds.world.spirit.SpiritEntrance.clear(h.getLevel().getServer());
        h.assertTrue(com.arcaneguilds.world.edolas.EdolasSpawn.ride(q) == 1 && GateRitual.opening(q), "/drive opens the gate, with no key");
        h.runAfterDelay(GateRitualRules.CHANNEL_TICKS + 6, () -> {
            h.assertTrue(SpiritWorld.contains(q), "and the mage goes through");
            SpiritWorld.leave(q);
            h.assertTrue(!SpiritWorld.contains(q) && GateRitual.begin(q) == 1, "who goes back for something needn't wait to return");
            GateRitual.cancel(q, null);
            QuestPlaces.of(q.server).remove(PLAZA);
            QuestPlaces.of(q.server).remove(herald);
            h.succeed();
        });
    }

    /** The king's portal and the training ground's: both stand in the Spirit World, the fights don't. */
    private static void fight(GameTestHelper h, String quest, String place, int index) {
        var p = on(h, quest);
        var q = Step43Tests.quest(quest);
        var task = q.tasks().get(index);
        h.assertTrue(place.equals(task.at()) && StoryBattles.isInstanced(q, task), quest + " is fought in an arena of its own");
        SpiritWorld.enter(p);
        Quests.check(p, q);
        h.assertTrue(StoryBattles.onWarpClick(p, place), "the portal lets a mage in who stands in the Spirit World");
        int slot = StoryBattles.battleOf(p.getUUID()).slot;
        var arena = new AABB(new BlockPos(StoryBattleRules.originX(slot), StoryBattleRules.BASE_Y, 0)).inflate(110);
        h.startSequence().thenIdle(2).thenWaitUntil(() -> h.assertFalse(StoryBattles.preparing(), "the arena is going up"))
                // the foes come once the arena's chunks are in, which takes more ticks on a busy machine
                .thenWaitUntil(() -> h.assertTrue(StoryBattles.contains(p) && !p.serverLevel().getEntitiesOfClass(Mob.class, arena, Mob::isAlive).isEmpty(), "the mage is in the arena, with foes"))
                .thenExecute(() -> {
                    var story = p.serverLevel();
                    var foe = story.getEntitiesOfClass(Mob.class, arena, Mob::isAlive).getFirst();
                    float before = foe.getHealth();
                    foe.invulnerableTime = 0;
                    foe.hurt(story.damageSources().playerAttack(p), 50);
                    h.assertTrue(foe.getHealth() < before, "who can be hurt");
                    StoryBattles.end(p.server, slot);
                })
                .thenExecuteAfter(5, () -> {
                    h.assertTrue(SpiritWorld.contains(p), "afterwards the mage is back at the portal in the Spirit World, was in " + p.level().dimension().location());
                    SpiritWorld.leave(p);
                    h.assertTrue(p.level() == h.getLevel(), "and the way home still works");
                }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "spirit_quests_2", timeoutTicks = 12000)
    public static void theCourtChampionsCanBeFought(GameTestHelper h) {
        fight(h, "loke/plead_with_the_king", HALL, 1);
    }

    @GameTest(template = "empty", batch = "spirit_quests_3", timeoutTicks = 12000)
    public static void theLionsTrialCanBeFought(GameTestHelper h) {
        fight(h, "loke/spirits_trial", HALL, 0);
    }

    @GameTest(template = "empty", batch = "spirit_quests_4", timeoutTicks = 12000)
    public static void theSparringPartnersCanBeFought(GameTestHelper h) {
        fight(h, "x791/three_months_in_one_day", GROUND, 1);
    }

    @GameTest(template = "empty", batch = "spirit_quests_5")
    public static void noStoryFightIsLeftInTheSpiritWorld(GameTestHelper h) {
        for (var q : QuestCatalog.active().quests().values()) {
            String last = "";
            for (var t : q.tasks()) {
                if (t.type() == QuestCatalog.TaskType.REACH) last = t.target();
                if (t.type() != QuestCatalog.TaskType.DEFEAT) continue;
                String at = t.at() == null || t.at().isBlank() ? last : t.at();
                if (at.startsWith("spirit_") && !at.equals("spirit_grave_hill"))
                    h.assertTrue(at.equals(t.at()) && StoryArenas.active().has(at), q.id() + ": nothing can be hurt at " + at + ", so its foes need an arena");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "spirit_quests_6")
    public static void aGuestOnTheirOwnStoryStaysWhenTheHostLeaves(GameTestHelper h) {
        var host = Step43Tests.mage(h);
        var guest = on(h, "loke/plead_with_the_king");
        place(guest, HALL, SpiritWorld.ARRIVAL.north(4));
        SpiritWorld.enter(host);
        SpiritWorld.enter(guest);
        com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(guest).putString(GateRitual.HOST, host.getUUID().toString());
        SpiritWorld.leave(host);
        h.assertTrue(SpiritWorld.contains(guest) && GateRitual.hostOf(guest) == null, "the story keeps the guest there");
        SpiritWorld.leave(guest);
        QuestPlaces.of(guest.server).remove(HALL);
        h.succeed();
    }
}
