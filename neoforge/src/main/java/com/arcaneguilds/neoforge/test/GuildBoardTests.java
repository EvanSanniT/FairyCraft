package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.block.QuestBoardBlock;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.quest.GuildBoard;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Guild Quest Board: a guild's gift, six blocks that stand and fall together, and the requests pinned on it. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class GuildBoardTests {
    private static final int UNTIL = 200;

    private static ServerPlayer leader(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        GuildData.get(p.server).create("B" + p.getUUID().toString().substring(0, 8), p.getUUID());
        return p;
    }

    /** Uses a board item on the ground below {@code at}, with the player to the north of it. */
    private static void hang(GameTestHelper h, ServerPlayer p, BlockPos at) {
        for (int x = -4; x <= 4; x++) for (int z = -2; z <= 2; z++) h.getLevel().setBlockAndUpdate(at.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() - 1.5, 0, 0);                // looks south
        p.setNoGravity(true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistry.QUEST_BOARD_ITEM.get()));
        p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, .5, 0), Direction.UP, at.below(), false)));
    }

    /** A board is wider than the test's glass box, so the box makes way for it. */
    private static BlockPos wall(GameTestHelper h) {
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        for (var p : BlockPos.betweenClosed(at.offset(-5, 0, 0), at.offset(5, 3, 0))) h.getLevel().setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        return at;
    }

    private static int parts(GameTestHelper h, BlockPos at) {
        int n = 0;
        for (var p : BlockPos.betweenClosed(at.offset(-6, -1, -3), at.offset(6, 4, 3))) if (h.getLevel().getBlockState(p).is(ModRegistry.QUEST_BOARD.get())) n++;
        return n;
    }

    @GameTest(template = "empty", batch = "guild_board", timeoutTicks = UNTIL)
    public static void theBoardIsOnePieceThatComesDownTogether(GameTestHelper h) {
        var p = leader(h);
        var at = wall(h);
        hang(h, p, at);
        h.assertTrue(parts(h, at) == 15, "a board is five wide and three high, found " + parts(h, at));
        h.assertTrue(p.getMainHandItem().isEmpty(), "placing it uses the item up");
        var s = h.getLevel().getBlockState(at.east(2).above(2));
        h.assertTrue(s.is(ModRegistry.QUEST_BOARD.get()) && s.getValue(QuestBoardBlock.COLUMN) == 0 && s.getValue(QuestBoardBlock.ROW) == 2
                && s.getValue(QuestBoardBlock.FACING) == Direction.NORTH, "whoever reads it from the north has its first column in the east: " + s);
        h.assertTrue(p.gameMode.destroyBlock(at.west(2).above()), "the board can be taken down");
        h.assertTrue(parts(h, at) == 0, "all fifteen blocks go together, left: " + parts(h, at));
        int items = 0;
        for (var e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(7))) if (e.getItem().is(ModRegistry.QUEST_BOARD_ITEM.get())) items += e.getItem().getCount();
        h.assertTrue(items == 1, "one board comes back, not " + items);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guild_board")
    public static void theBoardNeedsRoom(GameTestHelper h) {
        var p = leader(h);
        var at = wall(h);
        h.getLevel().setBlockAndUpdate(at.east(), Blocks.STONE.defaultBlockState());
        h.getLevel().setBlockAndUpdate(at.west(3).above(), Blocks.STONE.defaultBlockState());
        hang(h, p, at);
        h.assertTrue(parts(h, at) == 0 && p.getMainHandItem().getCount() == 1, "no half boards, and the item is kept");
        h.getLevel().setBlockAndUpdate(at.west(3).above(), Blocks.AIR.defaultBlockState());
        hang(h, p, at);
        h.assertTrue(parts(h, at) == 15, "it moves over when only one side has room");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guild_board")
    public static void aGuildGetsItsBoardOnce(GameTestHelper h) {
        var p = leader(h);
        var friend = MagicTrainingTests.survivalPlayer(h);
        var guilds = GuildData.get(p.server);
        guilds.addMember(guilds.of(p.getUUID()), friend.getUUID());
        h.assertFalse(GuildBoard.gift(friend), "only the leader gets it");
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        h.assertFalse(GuildBoard.gift(p), "with full pockets it waits");
        p.getInventory().clearContent();
        h.assertTrue(GuildBoard.gift(p) && p.getInventory().countItem(ModRegistry.QUEST_BOARD_ITEM.get()) == 1, "the leader gets one board");
        h.assertFalse(GuildBoard.gift(p), "but only once");
        var saved = GuildData.load(guilds.save(new net.minecraft.nbt.CompoundTag(), p.registryAccess()), p.registryAccess());
        h.assertTrue(saved.of(p.getUUID()).boardGiven, "and the server remembers that after a restart");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guild_board")
    public static void questsAreTakenAndHandedInAtTheBoard(GameTestHelper h) {
        var p = leader(h);
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        hang(h, p, at);
        String herbs = "job_board/band_1_herb_run", key = "quest|" + herbs;
        GuildBoard.act(p, key);
        h.assertFalse(Quests.active(p, herbs), "nothing can be taken before the board is opened");
        GuildBoard.open(p, at);
        var notes = GuildBoard.notes(p);
        h.assertTrue(notes.contains("1 " + key), "the job is up: " + notes);
        h.assertTrue(notes.stream().filter(n -> n.contains("quest|contracts/")).count() >= 2 && notes.stream().filter(n -> n.contains("quest|") || n.contains("request|")).count() <= 24, "a few fresh requests for somebody new, not all thirty: " + notes);
        for (String n : notes) {
            var q = n.contains("quest|") ? QuestCatalog.active().quest(n.substring(n.indexOf('|') + 1)) : null;
            if (q == null) continue;
            var kind = QuestCatalog.active().chapter(q.chapter()).kind();
            h.assertTrue(kind != QuestCatalog.Kind.STORY && kind != QuestCatalog.Kind.TUTORIAL, "no story on the board: " + n);
            var giver = QuestCatalog.active().npcs().get(q.giver());
            h.assertFalse(giver != null && giver.hidden(), "hidden quests stay hidden: " + n);
        }
        var story = QuestCatalog.active().story().getFirst().questIds().getFirst();
        GuildBoard.act(p, "quest|" + story);
        h.assertFalse(Quests.active(p, story), "a story quest can't be taken here, even by asking for it");

        GuildBoard.act(p, key);
        h.assertTrue(Quests.active(p, herbs) && GuildBoard.notes(p).contains("2 " + key), "the job is taken");
        GuildBoard.act(p, key);
        h.assertTrue(Quests.active(p, herbs), "it isn't done without the berries");
        p.getInventory().add(new ItemStack(Items.SWEET_BERRIES, 10));
        h.assertTrue(GuildBoard.notes(p).contains("3 " + key), "with the berries it can be handed in");
        p.moveTo(at.getX() + 12, at.getY(), at.getZ());
        GuildBoard.act(p, key);
        h.assertTrue(Quests.active(p, herbs), "but not from across the hall");
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() - 1.5);
        GuildBoard.act(p, key);
        h.assertFalse(Quests.active(p, herbs), "handed in");
        h.assertTrue(p.getInventory().countItem(Items.SWEET_BERRIES) == 2 && GuildBoard.notes(p).contains("4 " + key), "eight berries are gone and the note says done");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guild_board")
    public static void strangersCannotUseIt(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        hang(h, p, at);
        GuildBoard.open(p, at);
        GuildBoard.act(p, "quest|job_board/band_1_herb_run");
        h.assertFalse(Quests.active(p, "job_board/band_1_herb_run"), "the board is for guild members");
        h.succeed();
    }

    /** Two hundred requests of every kind: their foes exist and rise with the right name, and items are real. */
    @GameTest(template = "empty", batch = "guild_board", timeoutTicks = 200)
    public static void everyFreshRequestCanBePlayed(GameTestHelper h) {
        var p = leader(h);
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        var kinds = new java.util.TreeSet<String>();
        for (var q : com.arcaneguilds.quest.QuestProbe.requests(200)) for (var t : q.tasks()) {
            switch (t.type()) {
                case DEFEAT -> {
                    if (!kinds.add(t.target() + t.look() + t.style() + t.role())) continue;
                    var foe = Quests.spawnFoe(h.getLevel(), t, q, p.getUUID(), at);
                    h.assertTrue(foe != null && foe.getName().getString().equals(t.name()), "a foe for " + q.title() + ": " + t);
                    foe.discard();
                }
                case COLLECT -> h.assertTrue(BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(t.target())), "an item for " + q.title() + ": " + t);
                default -> {}
            }
            for (var i : q.reward().items()) h.assertTrue(BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(i.id())), "a reward item " + i.id());
        }
        h.assertTrue(kinds.size() > 40, "a great many kinds of foes: " + kinds.size());
        h.succeed();
    }

    /** A treasure request lends the client's map once, counts the dig, and any request can be given back. */
    @GameTest(template = "empty", batch = "guild_board", timeoutTicks = 200)
    public static void aTreasureRequestLendsItsMapAndCanBeGivenBack(GameTestHelper h) {
        var p = leader(h);
        var q = com.arcaneguilds.quest.QuestProbe.treasure();
        p.getInventory().clearContent();
        Quests.start(p, q);
        Quests.check(p, q);
        h.assertTrue(p.getInventory().countItem(ModRegistry.TREASURE_MAP.get()) == 1, "one map, not more");
        h.assertTrue(GuildBoard.notes(p).stream().anyMatch(n -> n.contains(q.id())), "the board still shows it");
        com.arcaneguilds.quest.FindChests.open(p, h.absolutePos(new BlockPos(1, 2, 1)), com.arcaneguilds.quest.FindChests.TREASURE);
        h.assertTrue(Quests.progress(p, q.id()).length == 0 || Quests.progress(p, q.id())[0] == 1, "the treasure counts");
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        hang(h, p, at);
        GuildBoard.open(p, at);
        if (Quests.active(p, q.id())) GuildBoard.act(p, "drop|" + q.id());
        h.assertFalse(Quests.active(p, q.id()), "it is given back");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guild_board")
    public static void theBossOfAnSRankQuestIsAsToughAsAStoryBoss(GameTestHelper h) {
        var p = leader(h);
        var q = com.arcaneguilds.quest.QuestProbe.sRank(0);
        int at = q.tasks().size() - 1;
        p.moveTo(h.absolutePos(new BlockPos(3, 2, 3)).getCenter());
        com.arcaneguilds.quest.QuestProbe.raise(p, q, at);
        var foes = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(12), m -> m.hasCustomName() && m.getName().getString().equals(q.tasks().get(at).name()));
        h.assertTrue(foes.size() == 1, "one boss comes: " + foes);
        var boss = foes.getFirst();
        float lost = com.arcaneguilds.quest.QuestProbe.taken(boss, p, boss.getMaxHealth());
        h.assertTrue(lost > 0 && lost < boss.getMaxHealth() * .5, "a hit worth all its health doesn't fell it: " + lost + " of " + boss.getMaxHealth());
        boss.discard();
        h.succeed();
    }
}
