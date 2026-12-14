package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.world.edolas.finale.Finale;
import com.arcaneguilds.world.edolas.finale.FinaleData;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import com.arcaneguilds.world.edolas.mobs.ExceedCitizen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;

/**
 * E4.4: the finale's pieces, each on its own (the whole run is never started here: it would change the shared test
 * world and drain every test's items).
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class FinaleTests {
    @GameTest(template = "empty", batch = "finale")
    public static void aDrainedRelicKeepsItsNameAndDoesNothing(GameTestHelper h) {
        var blade = new ItemStack(Items.IRON_SWORD);
        Charges.set(blade, 6, 8);
        h.assertTrue(Charges.spend(blade, 1, null), "a charged relic spends before the finale");
        Charges.drain(blade);
        h.assertTrue(Charges.drained(blade) && Charges.get(blade) == 0, "draining empties it");
        h.assertFalse(Charges.spend(blade, 1, null), "and it won't spend");
        h.assertTrue(Charges.shardsToFill(blade) == 0, "or take shards at a Charging Station");
        var lore = blade.get(DataComponents.LORE);
        h.assertTrue(lore != null && lore.lines().stream().anyMatch(l -> l.getString().startsWith("Drained relic")), "it says why under its name");
        Charges.drain(blade);
        h.assertTrue(blade.get(DataComponents.LORE).lines().size() == 1, "draining twice adds nothing");

        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            var ball = new ItemStack(ModRegistry.X_BALL.get(), 2);
            Charges.drain(ball);
            p.setItemInHand(InteractionHand.MAIN_HAND, ball);
            var r = ball.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertFalse(r.getResult().consumesAction(), "a drained X-Ball can't be swallowed");
            h.assertTrue(p.getMainHandItem().getCount() == 2, "and isn't used up");
            h.assertTrue(Finale.relic(new ItemStack(ModRegistry.X_BALL.get())) && !Finale.relic(new ItemStack(Items.STICK)), "X-Balls count as relics");
            var spare = new ItemStack(Items.GOLDEN_SWORD);
            Charges.set(spare, 3, 3);
            p.getInventory().add(spare);
            h.assertTrue(Finale.drain(p) == 1, "drain() finds the charged relic in an inventory (the X-Ball was already drained)");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "finale")
    public static void ruinCracksBricksTakesGlassAndKeepsChests(GameTestHelper h) {
        var level = h.getLevel();
        var base = h.absolutePos(new BlockPos(0, 24, 0));
        int bricks = 0, glass = 0;
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 5; y++)
                for (int z = 0; z < 5; z++) {
                    var pos = base.offset(x, y, z);
                    level.setBlock(pos, y == 4 ? Blocks.GLASS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState(), 3);
                    if (y == 4) glass++;
                    else bricks++;
                }
        var chest = base.offset(2, 5, 2);
        level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 6; y++)
                for (int z = 0; z < 5; z++) Finale.ruin(level, base.offset(x, y, z));
        int glassLeft = 0, intact = 0, cracked = 0;
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 5; y++)
                for (int z = 0; z < 5; z++) {
                    var st = level.getBlockState(base.offset(x, y, z));
                    if (st.is(Blocks.GLASS)) glassLeft++;
                    if (st.is(Blocks.STONE_BRICKS)) intact++;
                    if (st.is(Blocks.CRACKED_STONE_BRICKS) || st.is(Blocks.MOSSY_STONE_BRICKS)) cracked++;
                }
        boolean chestKept = level.getBlockState(chest).is(Blocks.CHEST);
        int total = bricks;
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 6; y++)
                for (int z = 0; z < 5; z++) level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
        h.assertTrue(glassLeft == 0, "every pane of glass is gone (" + glassLeft + " left)");
        h.assertTrue(intact < total / 2 && cracked > total / 3, "most bricks are cracked or mossy (" + intact + " intact, " + cracked + " worn)");
        h.assertTrue(chestKept, "containers are never touched");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "finale")
    public static void theExceedSettleInARoundHut(GameTestHelper h) {
        var level = h.getLevel();
        var at = h.absolutePos(new BlockPos(2, 30, 4));
        var door = Finale.hut(level, at, 0);
        boolean roof = level.getBlockState(at.above(5)).is(Blocks.GOLD_BLOCK);
        boolean wall = level.getBlockState(at.offset(0, 0, 3)).is(Blocks.WHITE_CONCRETE);
        boolean open = level.getBlockState(door).isAir() && level.getBlockState(door.above()).isAir();
        boolean floor = level.getBlockState(at.offset(1, -1, 1)).is(Blocks.BIRCH_PLANKS);
        for (int x = -4; x <= 4; x++)
            for (int y = -5; y <= 6; y++)
                for (int z = -4; z <= 4; z++) level.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
        h.assertTrue(roof && wall && open && floor, "a hut has its finial, walls, an open door and a floor ("
                + roof + ", " + wall + ", " + open + ", " + floor + ")");

        // The village proper uses Extalia's house templates.
        var hat = h.absolutePos(new BlockPos(2, 50, 4));
        var corner = Finale.house(level, hat, 0, 1);
        int solid = 0;
        boolean hasDoor = false;
        if (corner != null)
            for (var p : BlockPos.betweenClosed(corner, corner.offset(16, 20, 16))) {
                var st = level.getBlockState(p);
                if (!st.isAir()) solid++;
                if (st.is(Blocks.SPRUCE_DOOR)) hasDoor = true;
            }
        if (corner != null)
            for (var p : BlockPos.betweenClosed(corner.offset(-1, -7, -1), corner.offset(17, 22, 17))) level.setBlock(p.immutable(), Blocks.AIR.defaultBlockState(), 2);
        h.assertTrue(corner != null && solid > 800 && hasDoor, "an Extalia house stands in the village (" + solid + " blocks, door " + hasDoor + ")");

        var centre = h.absolutePos(new BlockPos(2, 1, 4));
        int placed = Finale.settle(level, centre, 3);
        var settlers = level.getEntitiesOfClass(ExceedCitizen.class, new AABB(centre).inflate(8), e -> e.getTags().contains(Finale.SETTLER_TAG));
        boolean kept = settlers.stream().allMatch(e -> e.isPersistenceRequired());
        settlers.forEach(e -> e.discard());
        h.assertTrue(placed == 3 && settlers.size() == 3, "three Exceed settle (" + placed + ", " + settlers.size() + ")");
        h.assertTrue(kept, "and they stay");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "finale")
    public static void aDryRunChangesNothing(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var d = FinaleData.get(server);
        boolean warned = d.warned, ready = d.ready, done = d.done;
        var why = new ArrayList<String>();
        var lines = Finale.dryRun(server, why);
        h.assertTrue(!lines.isEmpty() || !why.isEmpty(), "a dry run reports something");
        h.assertTrue(d.warned == warned && d.ready == ready && d.done == done && !Finale.running() && !Charges.over(),
                "and changes nothing");
        h.succeed();
    }
}
