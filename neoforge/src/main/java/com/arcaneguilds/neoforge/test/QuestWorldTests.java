package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.land.Land;
import com.arcaneguilds.quest.QuestNpc;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.QuestWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** {@code /fc quest setup}: a landmark goes up with its people and places, keeps its blocks, and undo puts the ground back. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class QuestWorldTests {
    /** Far from every other test. */
    static final BlockPos SPOT = new BlockPos(-26000, 0, 26000);

    private static ServerPlayer staff(GameTestHelper h, BlockPos at) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var level = p.server.overworld();
        level.getChunk(at);
        p.teleportTo(level, at.getX() + .5, level.getMaxBuildHeight() - 20, at.getZ() + .5, 0, 0);
        p.setNoGravity(true);
        p.setInvulnerable(true);
        return p;
    }

    private static void run(ServerPlayer p, String command) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2), command);
    }

    private static long solid(ServerLevel level, BlockPos at, int r) {
        int y = level.getMinBuildHeight();
        return BlockPos.betweenClosedStream(at.offset(-r, 0, -r).atY(y), at.offset(r, 0, r).atY(y + 70)).filter(b -> !level.getBlockState(b).isAir()).count();
    }

    @GameTest(template = "empty", batch = "quest_world_1", timeoutTicks = 12000)
    public static void aLandmarkGoesUpWithItsPeopleAndUndoPutsTheGroundBack(GameTestHelper h) {
        var p = staff(h, SPOT);
        var level = p.server.overworld();
        var places = QuestPlaces.of(p.server);
        places.remove("councillor_house");
        long before = solid(level, SPOT, 24);
        run(p, "fc quest setup site councillor_house");
        h.assertTrue(QuestWorld.busy(), "the build starts");
        boolean[] undone = {false};
        h.succeedWhen(() -> {
            h.assertTrue(!QuestWorld.busy(), "still at work");
            if (!undone[0]) {
                var place = places.get("councillor_house");
                h.assertTrue(place != null, "its place is set");
                BlockPos at = place.pos();
                h.assertTrue(!level.getBlockState(at.below()).isAir() && level.getBlockState(at).isAir() && level.getBlockState(at.above()).isAir(), "you can stand there");
                var people = level.getEntitiesOfClass(QuestNpc.class, new AABB(at).inflate(12), n -> n.person().equals("last_council_survivor"));
                h.assertTrue(people.size() == 1, "one Last Council Survivor (" + people.size() + ")");
                h.assertTrue(places.get(QuestPlaces.NPC + "last_council_survivor") != null, "and quest directions know where");
                h.assertTrue(Land.blocksBreak(level, at.below(), p), "players can't dig it up");
                h.assertTrue(solid(level, SPOT, 24) > before + 1000, "it is really built");
                undone[0] = true;
                run(p, "fc quest setup undo councillor_house");
                h.fail("now the undo");
            }
            h.assertTrue(places.get("councillor_house") == null && places.get(QuestPlaces.NPC + "last_council_survivor") == null, "undo takes its spots back");
            long after = solid(level, SPOT, 24);
            h.assertTrue(after == before, "undo puts every block back: " + before + " before, " + after + " after");
            h.assertTrue(level.getEntitiesOfClass(QuestNpc.class, new AABB(SPOT).inflate(40)).isEmpty(), "and its people leave");
            p.discard();
        });
    }

    @GameTest(template = "empty", batch = "quest_world_2", timeoutTicks = 12000)
    public static void aPlaceStaffSetStaysAndABuildIsNeverCovered(GameTestHelper h) {
        var spot = SPOT.offset(600, 0, 0);
        var p = staff(h, spot);
        var level = p.server.overworld();
        var places = QuestPlaces.of(p.server);
        // somebody's planks lie where the staff member stands
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, spot.getX(), spot.getZ());
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) level.setBlockAndUpdate(new BlockPos(spot.getX() + x, y, spot.getZ() + z), Blocks.OAK_PLANKS.defaultBlockState());
        run(p, "fc quest place councillor_house 7");
        var mine = places.get("councillor_house");
        run(p, "fc quest setup site councillor_house");
        boolean[] undone = {false};
        h.succeedWhen(() -> {
            h.assertTrue(!QuestWorld.busy(), "still at work");
            for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++)
                h.assertTrue(level.getBlockState(new BlockPos(spot.getX() + x, y, spot.getZ() + z)).is(Blocks.OAK_PLANKS), "the planks are untouched");
            h.assertTrue(mine.equals(places.get("councillor_house")), "the staff's place stays");
            if (!undone[0]) {
                var who = places.get(QuestPlaces.NPC + "last_council_survivor");
                h.assertTrue(who != null, "it was built beside the planks instead");
                undone[0] = true;
                run(p, "fc quest setup undo councillor_house");
                h.fail("now the undo");
            }
            places.remove("councillor_house");
            p.discard();
        });
    }

    /** A world set up before the Quest Village has those people in its city: they move, but not one staff placed. */
    @GameTest(template = "empty", batch = "quest_world_3", timeoutTicks = 12000)
    public static void theCitysQuestPeopleMoveToTheQuestVillage(GameTestHelper h) {
        var spot = SPOT.offset(0, 0, 2600);
        var p = staff(h, spot);
        var level = p.server.overworld();
        var places = QuestPlaces.of(p.server);
        String boy = QuestPlaces.NPC + "worried_boy", keeper = QuestPlaces.NPC + "guild_barkeep";
        var city = h.absolutePos(new BlockPos(1, 2, 1));
        for (String s : new String[]{boy, keeper, "kardia_cathedral", "magnolia_square"}) places.remove(s);
        QuestWorld.setAsBefore(level, boy, city);
        QuestWorld.setAsBefore(level, "kardia_cathedral", city);
        places.set("magnolia_square", p, 9);
        var mine = places.get("magnolia_square");
        run(p, "warp quests");
        h.assertFalse(com.arcaneguilds.world.edolas.EdolasSpawn.warmingUp(p), "/warp quests needs the village");
        run(p, "fc quest setup site quest_village");
        boolean[] undone = {false};
        h.succeedWhen(() -> {
            h.assertTrue(!QuestWorld.busy(), "still at work");
            if (!undone[0]) {
                var gate = places.get("quest_village");
                h.assertTrue(gate != null, "the village stands");
                for (String s : new String[]{boy, keeper, "kardia_cathedral"})
                    h.assertTrue(places.get(s) != null && places.get(s).pos().closerThan(gate.pos(), 125), s + " is in the village");
                h.assertTrue(mine.equals(places.get("magnolia_square")), "the staff's place stays");
                h.assertTrue(level.getEntitiesOfClass(QuestNpc.class, new AABB(city).inflate(3), n -> n.person().equals("worried_boy")).isEmpty(), "nobody is left in the city");
                var now = new net.minecraft.world.level.ChunkPos(places.get(boy).pos());
                level.setChunkForced(now.x, now.z, true);                    // people of a chunk come in a moment after it
                h.assertTrue(level.getEntitiesOfClass(QuestNpc.class, new AABB(places.get(boy).pos()).inflate(3), n -> n.person().equals("worried_boy")).size() == 1, "one Worried Boy");
                var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
                var at = gate.pos();
                h.assertTrue(QuestWorld.blocksSpawn(zombie, level, at.getX(), at.getY(), at.getZ(), net.minecraft.world.entity.MobSpawnType.NATURAL), "no monster comes by itself at the village");
                h.assertFalse(QuestWorld.blocksSpawn(zombie, level, at.getX(), at.getY(), at.getZ(), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG), "staff can still place one");
                h.assertFalse(QuestWorld.blocksSpawn(zombie, level, at.getX() + 700, at.getY(), at.getZ(), net.minecraft.world.entity.MobSpawnType.NATURAL), "and the wilds keep theirs");
                com.arcaneguilds.quest.QuestVillage.arrive(p);
                h.assertTrue(p.blockPosition().closerThan(gate.pos(), 2), "/warp quests lands at its gate");
                level.setChunkForced(now.x, now.z, false);
                undone[0] = true;
                run(p, "fc quest setup undo quest_village");
                h.fail("now the undo");
            }
            h.assertTrue(places.get(boy) == null && places.get("quest_village") == null, "undo takes them back");
            places.remove("magnolia_square");
            p.discard();
        });
    }
}
