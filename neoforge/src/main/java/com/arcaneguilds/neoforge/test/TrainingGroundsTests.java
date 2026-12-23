package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.quest.Lessons;
import com.arcaneguilds.quest.QuestNpc;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.QuestWorld;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.TrainingGrounds;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** The Training Grounds: they are built with their people, and a new mage walks from stop to stop to the end of the tutorial. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class TrainingGroundsTests {
    /** Far from every other test. */
    private static final BlockPos SPOT = new BlockPos(-26000, 0, 27200);

    private static CompoundTag hud(ServerPlayer p) {
        var t = new CompoundTag();
        Quests.writeHud(p, t);
        return t.getCompound("quest");
    }

    private static BlockPos arrow(ServerPlayer p) {
        var t = hud(p);
        return t.contains("tx") ? new BlockPos(t.getInt("tx"), t.getInt("ty"), t.getInt("tz")) : null;
    }

    private static void go(ServerPlayer p, BlockPos at) {
        p.teleportTo(p.server.overworld(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
    }

    private static void run(ServerPlayer p, String command, int level) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(level), command);
    }

    /** Hands the lesson in to whoever stands where the arrow points. */
    private static void handIn(GameTestHelper h, ServerPlayer p, String person) {
        var at = arrow(p);
        h.assertTrue(at != null && !p.serverLevel().getEntitiesOfClass(QuestNpc.class, new AABB(at).inflate(2), n -> n.person().equals(person)).isEmpty(),
                "The arrow leads to a " + person + ": " + hud(p));
        go(p, at);
        Quests.talk(p, person);
    }

    /** The lesson waits until the player is at {@code place}, where the arrow points. */
    private static void walk(GameTestHelper h, ServerPlayer p, String lesson, String place, String name) {
        h.assertTrue(Quests.active(p, "how_it_works/" + lesson), lesson + " starts by itself on the grounds");
        var stop = QuestPlaces.of(p.server).get(place).pos();
        h.assertTrue(hud(p).getString("task").equals("Walk to the " + name) && stop.equals(arrow(p)), "First walk to the " + name + ": " + hud(p));
        go(p, stop);
        h.assertFalse(hud(p).getString("task").startsWith("Walk"), "then the lesson begins: " + hud(p));
    }

    @GameTest(template = "empty", batch = "training_grounds", timeoutTicks = 12000)
    public static void aNewMageWalksTheWholeTutorial(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var level = p.server.overworld();
        var places = QuestPlaces.of(p.server);
        for (String person : List.of("guild_trainer", "guild_master")) places.remove(QuestPlaces.NPC + person);
        keepLoaded(p, true);
        go(p, SPOT.atY(level.getMaxBuildHeight() - 20));
        p.setNoGravity(true);
        p.setInvulnerable(true);
        run(p, "warp training", 0);
        h.assertFalse(EdolasSpawn.warmingUp(p), "/warp training needs the grounds");
        run(p, "fc quest setup site training_grounds", 2);
        int[] stage = {0};
        Throwable[] broke = {null};                                 // succeedWhen tries again; a stage must not
        h.succeedWhen(() -> {
            if (broke[0] != null) h.fail(broke[0].getMessage());
            h.assertTrue(!QuestWorld.busy(), "still at work");
            // a test player loads no chunks, so the ring needs a moment after they were asked for
            if (stage[0] == 2) h.assertTrue(foes(p).size() == 3, "Three foes rise in the ring, got " + foes(p).size());
            try {
                if (step(h, p, stage[0])) return;
            } catch (RuntimeException e) {
                broke[0] = e;
                throw e;
            }
            stage[0]++;
            h.fail("on to stage " + stage[0]);
        });
    }

    /** The whole of the grounds, or a test player's foes would stand in chunks that never tick. */
    private static void keepLoaded(ServerPlayer p, boolean on) {
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++)
            p.server.overworld().setChunkForced((SPOT.getX() >> 4) + x, (SPOT.getZ() >> 4) + z, on);
    }

    private static List<Mob> foes(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(60),
                m -> m.isAlive() && m.hasCustomName() && "Training Foe".equals(m.getCustomName().getString()));
    }

    /** It is a public server: anyone may walk here, nobody may change a block. */
    private static void visitorsBreakNothing(GameTestHelper h, ServerPlayer p) {
        var level = p.server.overworld();
        for (var stop : List.of("training_landing", "training_range", "training_footwork", "training_ring", "training_armoury", "training_library")) {
            var at = QuestPlaces.of(p.server).get(stop).pos();
            var floor = level.getBlockState(at.below());
            h.assertTrue(Land.blocksBreak(level, at.below(), p) && Land.blocksPlace(level, at, p), "no digging or building at " + stop);
            for (var item : List.of(Items.LAVA_BUCKET, Items.FLINT_AND_STEEL)) {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
                h.assertTrue(Land.blocksUse(p, InteractionHand.MAIN_HAND, at.below()), "no " + item + " at " + stop);
            }
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            level.explode(null, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 4, true, Level.ExplosionInteraction.TNT);
            h.assertTrue(level.getBlockState(at.below()) == floor, "TNT leaves " + stop + " as it was");
        }
    }

    /** One stretch of the walk. True after the last. */
    private static boolean step(GameTestHelper h, ServerPlayer p, int stage) {
        var level = p.server.overworld();
        var places = QuestPlaces.of(p.server);
        switch (stage) {
            case 0 -> {
                h.assertTrue(TrainingGrounds.stands(p.server), "The grounds stand");
                visitorsBreakNothing(h, p);
                var home = h.absolutePos(new BlockPos(3, 2, 3));
                go(p, home);
                ModNetwork.bindSchool(p, School.FIRE, 0);
                h.assertFalse(Quests.active(p, Quests.FIRST_SPELLS), "Nobody gets a quest in the city where they joined");
                h.assertTrue(Welcome.next(p).line().getString().contains("Training Grounds"), "and /guide offers the way there");
                TrainingGrounds.arrive(p);
                h.assertTrue(TrainingGrounds.on(p), "/warp training lands there");
                h.assertTrue(Quests.active(p, Quests.FIRST_SPELLS), "and the first lesson starts there");
                Quests.onAction(p, "pick_spell");
                h.assertTrue(hud(p).getInt("step") == 1, "Nothing counts on the way");
                walk(h, p, "first_spells", "training_range", "Spell Range");
                Quests.onAction(p, "pick_spell");
                Quests.onAction(p, "cast_spell");
                var target = Lessons.targetOf(p);
                h.assertTrue(target != null && target.blockPosition().closerThan(places.get("training_target").pos(), 2), "The target stands down the range");
                for (int i = 0; i < 5; i++) Quests.onSpellHit(p);
                handIn(h, p, "guild_trainer");
                walk(h, p, "mage_basics", "training_footwork", "Hammer Lane");
                Quests.onAction(p, "dodge");
                go(p, places.get("training_ring").pos());
                Quests.onAction(p, "dodge");
                h.assertTrue(hud(p).getInt("have") == 2, "A dodge out of the lane still counts: " + hud(p));
                Quests.onAction(p, "dodge");
                Quests.onAction(p, "charge_mana");
                handIn(h, p, "guild_trainer");
                Quests.check(p, Step43Tests.quest("how_it_works/real_fight"));
            }
            case 1 -> {
                walk(h, p, "real_fight", "training_ring", "Sparring Ring");
                Quests.check(p, Step43Tests.quest("how_it_works/real_fight"));
            }
            case 2 -> {
                foes(p).forEach(Entity::kill);
                handIn(h, p, "guild_trainer");
                walk(h, p, "dress_for_the_job", "training_armoury", "Great Helmet");
                Quests.onAction(p, "wear_armour");
                handIn(h, p, "guild_trainer");
                walk(h, p, "the_quest_book", "training_library", "Library");
                Quests.onAction(p, "quest_book");
                Quests.onAction(p, "guide");
                handIn(h, p, "guild_master");
                h.assertTrue(Quests.done(p, Quests.LAST_LESSON), "The Guild Master in the Library ends the tutorial");
                run(p, "fc quest setup undo training_grounds", 2);
            }
            default -> {
                h.assertFalse(TrainingGrounds.stands(p.server), "Undo takes the stops back");
                h.assertTrue(Quests.unplaced(p, "guild_trainer") && Quests.unplaced(p, "guild_master"), "and every trainer");
                h.assertTrue(level.getEntitiesOfClass(QuestNpc.class, new AABB(SPOT.atY(-55)).inflate(70)).isEmpty(), "who leave");
                keepLoaded(p, false);
                p.discard();
                return true;
            }
        }
        return false;
    }
}
