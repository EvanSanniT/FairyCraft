package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.quest.FindChests;
import com.arcaneguilds.quest.TreasureMap;
import com.arcaneguilds.quest.WildFinds;
import com.arcaneguilds.quest.WildLords;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.HashSet;

/** Ruins, dungeons, treasure maps and the lords of the wild. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class WildFindTests {
    /** A wide floor of stone in the air to build on. */
    private static BlockPos floor(ServerLevel level, int x0, int z0) {
        for (int x = -26; x <= 26; x++) for (int z = -26; z <= 26; z++) level.setBlock(new BlockPos(x0 + x, 60, z0 + z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        return new BlockPos(x0, 61, z0);
    }

    private static BlockPos find(ServerLevel level, BlockPos at, Block what) {
        for (var p : BlockPos.betweenClosed(at.offset(-23, -22, -23), at.offset(23, 20, 23))) if (level.getBlockState(p).is(what)) return p.immutable();
        return null;
    }

    private static int count(GameTestHelper h, ServerPlayer p) {
        int n = 0;
        for (var s : p.getInventory().items) n += s.getCount();
        return n;
    }

    @GameTest(template = "empty", batch = "wild_finds")
    public static void everyRuinHasAChestForEveryone(GameTestHelper h) {
        var level = h.getLevel();
        int i = 0;
        for (var kind : new WildFinds.Kind[]{WildFinds.Kind.TOWER, WildFinds.Kind.SHRINE, WildFinds.Kind.HALL, WildFinds.Kind.COURT}) {
            var at = floor(level, 41000 + 80 * i++, 24008);
            h.assertTrue(WildFinds.build(level, at, kind, "desierto", RandomSource.create(5)), kind + " is built");
            var chest = find(level, at, Blocks.CHEST);
            h.assertTrue(chest != null && level.getBlockEntity(chest) instanceof RandomizableContainerBlockEntity c && FindChests.RUIN.equals(c.getLootTable()), kind + " has its chest");
            for (int n = 0; n < 2; n++) {                                    // the second one finds as much as the first
                ServerPlayer p = MagicTrainingTests.survivalPlayer(h);
                p.teleportTo(level, chest.getX() + .5, chest.getY() + 1, chest.getZ() + .5, 0, 0);
                int before = count(h, p);
                long jewelBefore = Jewels.balance(p);
                var hit = new BlockHitResult(chest.getCenter(), Direction.UP, chest, false);
                p.gameMode.useItemOn(p, level, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
                h.assertTrue(p.containerMenu != p.inventoryMenu, "opens the private find menu for player " + (n + 1));
                var menu = p.containerMenu;
                h.assertTrue(menu.getSlot(53).hasItem(), "jewel claim button is shown for player " + (n + 1));
                for (int s = 0; s < 53; s++) if (menu.getSlot(s).hasItem()) menu.clicked(s, 0, ClickType.QUICK_MOVE, p);
                menu.clicked(53, 0, ClickType.PICKUP, p);
                int once = count(h, p);
                long jewelOnce = Jewels.balance(p);
                h.assertTrue(once > before, "something is in it for player " + (n + 1));
                h.assertTrue(jewelOnce > jewelBefore && !menu.getSlot(53).hasItem(), "jewel claimed for player " + (n + 1));
                p.closeContainer();
                p.gameMode.useItemOn(p, level, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
                var reopen = p.containerMenu;
                for (int s = 0; s < 54; s++) h.assertFalse(reopen.getSlot(s).hasItem(), "reopen stays empty at slot " + s);
                p.closeContainer();
                h.assertTrue(count(h, p) == once && Jewels.balance(p) == jewelOnce, "but only once");
                h.assertTrue(!p.gameMode.destroyBlock(chest) && level.getBlockState(chest).is(Blocks.CHEST), "and nobody breaks it");
                p.discard();
            }
        }
        h.succeed();
    }

    /** From the gate down the stair, through every hall and to the vault on foot, a step up or down at a time. */
    @GameTest(template = "empty", batch = "wild_dungeon")
    public static void aDungeonCanBeWalkedToItsVault(GameTestHelper h) {
        var level = h.getLevel();
        var at = floor(level, 41500, 24008);
        h.assertTrue(WildFinds.build(level, at, WildFinds.Kind.DUNGEON, "hakobe_snowfields", RandomSource.create(5)), "a dungeon is built");
        var vault = find(level, at, Blocks.VAULT);
        h.assertTrue(vault != null, "it has a vault");
        int spawners = 0;
        for (var p : BlockPos.betweenClosed(at.offset(-23, -22, -23), at.offset(23, 5, 23))) if (level.getBlockState(p).is(Blocks.TRIAL_SPAWNER)) {
            spawners++;
            var tag = level.getBlockEntity(p).saveWithoutMetadata(level.registryAccess());
            String mob = tag.getCompound("normal_config").getList("spawn_potentials", 10).getCompound(0).getCompound("data").getCompound("entity").getString("id");
            h.assertTrue(mob.startsWith("arcaneguilds:"), "our own guards: " + tag);
        }
        h.assertTrue(spawners == 4, "guards in every hall: " + spawners);
        var config = level.getBlockEntity(vault).saveWithoutMetadata(level.registryAccess()).getCompound("config");
        h.assertTrue(config.getString("loot_table").equals(FindChests.DUNGEON.location().toString()), "the vault holds the dungeon's treasure: " + config);
        var start = at.offset(0, 0, -21);
        var seen = new HashSet<BlockPos>();
        var next = new ArrayDeque<BlockPos>();
        next.add(start);
        seen.add(start);
        boolean chest = false, door = false;
        while (!next.isEmpty()) {
            var p = next.poll();
            for (var d : Direction.Plane.HORIZONTAL) {
                door |= p.relative(d).equals(vault);
                chest |= level.getBlockState(p.relative(d)).is(Blocks.CHEST);
                for (int up = 1; up >= -1; up--) {
                    var q = p.relative(d).above(up);
                    if (Math.abs(q.getX() - at.getX()) > 23 || Math.abs(q.getZ() - at.getZ()) > 23 || !clear(level, q) || !clear(level, q.above())
                            || clear(level, q.below()) || up > 0 && !clear(level, p.above(2)) || !seen.add(q)) continue;
                    next.add(q);
                }
            }
        }
        h.assertTrue(door, "one can walk to the vault; reached " + seen.size() + " spots");
        h.assertTrue(chest, "and to the store's chest");
        h.succeed();
    }

    private static boolean clear(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty() && !(level.getBlockState(p).getBlock() instanceof StairBlock);
    }

    @GameTest(template = "empty", batch = "wild_treasure")
    public static void aTreasureMapLeadsToItsTreasure(GameTestHelper h) {
        var level = h.getLevel();
        var at = floor(level, 42000, 24008);
        ServerPlayer p = MagicTrainingTests.survivalPlayer(h);
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        var map = new ItemStack(ModRegistry.TREASURE_MAP.get());
        TreasureMap.mark(map, at.offset(60, 0, 0));
        p.setItemInHand(InteractionHand.MAIN_HAND, map);
        p.gameMode.useItem(p, level, map, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(ModRegistry.TREASURE_MAP.get()), "60 blocks off there is nothing to dig up");
        TreasureMap.mark(map, at.offset(2, 0, 0));
        p.gameMode.useItem(p, level, map, InteractionHand.MAIN_HAND);
        h.assertTrue(TreasureMap.spot(p.getMainHandItem()) == null, "here the map is used up");
        h.assertTrue(count(h, p) > 3, "for a treasure: " + count(h, p));
        p.getInventory().clearContent();                                      // nobody can dig in Fiore: walking there with the map is enough
        var pocket = new ItemStack(ModRegistry.TREASURE_MAP.get());
        TreasureMap.mark(pocket, at.offset(1, 0, 0));
        p.getInventory().setItem(20, pocket);
        p.tickCount = 20;
        p.setOnGround(true);
        p.getInventory().getItem(20).inventoryTick(level, p, 20, false);
        h.assertTrue(p.getInventory().countItem(ModRegistry.TREASURE_MAP.get()) == 0 && count(h, p) > 0, "it comes up by itself: " + count(h, p));
        for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new net.minecraft.world.phys.AABB(at).inflate(20))) e.discard();
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wild_lords", timeoutTicks = 200)
    public static void aLordOfTheWildLastsAndPaysEveryoneWhoHelps(GameTestHelper h) {
        var level = h.getLevel();
        Difficulty.normal(level.getServer());
        var at = floor(level, 42500, 24008);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true);
        ServerPlayer a = MagicTrainingTests.survivalPlayer(h), b = MagicTrainingTests.survivalPlayer(h);
        a.teleportTo(level, at.getX() + 15.5, at.getY(), at.getZ() + .5, 0, 0);
        b.teleportTo(level, at.getX() - 14.5, at.getY(), at.getZ() + .5, 0, 0);
        h.runAfterDelay(20, () -> {
            h.assertTrue(WildLords.call(a, "clover_canyonlands", at), "it comes");
            var foe = WildLords.foe();
            h.assertTrue(foe.getScale() > 2 && foe.getMaxHealth() > 200, "it is a giant: " + foe.getScale() + " " + foe.getMaxHealth());
            for (var p : new ServerPlayer[]{a, b}) {
                foe.invulnerableTime = 0;
                foe.hurt(level.damageSources().playerAttack(p), 1000);
            }
            h.assertTrue(foe.isAlive(), "two great blows don't fell it");
            foe.invulnerableTime = 0;
            for (int i = 0; i < 36; i++)
                b.getInventory().setItem(i, new ItemStack(net.minecraft.world.item.Items.STONE, 64));
            foe.setHealth(1);
            foe.hurt(level.damageSources().genericKill(), 1e6f);
            h.assertTrue(WildLords.foe() == null, "it is beaten");
            h.assertTrue(b.getInventory().countItem(ModRegistry.TREASURE_MAP.get()) == 0, "Full inventory");
            b.getInventory().clearContent();
            com.arcaneguilds.crate.Crates.claim(b);
            com.arcaneguilds.crate.Crates.claim(b);
            h.assertTrue(b.getInventory().countItem(ModRegistry.TREASURE_MAP.get()) == 1, "Saved map claimed exactly once");
            for (var p : new ServerPlayer[]{a, b}) {
                h.assertTrue(p.getInventory().contains(new ItemStack(ModRegistry.TREASURE_MAP.get())), "both helpers get a map");
                p.discard();
            }
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, false);
            Difficulty.release(level.getServer());
            h.succeed();
        });
    }
}
