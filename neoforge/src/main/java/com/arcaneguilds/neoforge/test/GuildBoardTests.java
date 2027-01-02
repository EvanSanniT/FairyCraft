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
        h.assertTrue(notes.stream().filter(n -> n.contains("quest|contracts/")).count() >= 1 && notes.stream().filter(n -> n.contains("quest|") || n.contains("request|")).count() <= 24, "a few fresh requests for somebody new, not all thirty: " + notes);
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

    private static final String SILK = "side_acalypha/missing_silk";

    /** Evan, Jan 1 2027: every board takes finished work back, whoever asked for it. */
    @GameTest(template = "empty", batch = "guild_board")
    public static void everyBoardTakesFinishedWorkBack(GameTestHelper h) {
        var p = leader(h);
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        hang(h, p, at);
        var silk = QuestCatalog.active().quest(SILK);
        Quests.start(p, silk);
        GuildBoard.open(p, at);
        GuildBoard.act(p, "quest|" + SILK);
        h.assertTrue(Quests.active(p, SILK) && GuildBoard.notes(p).contains("2 quest|" + SILK), "not before the work is done: " + GuildBoard.notes(p));
        com.arcaneguilds.quest.QuestProbe.work(p, silk);
        h.assertTrue(Quests.active(p, SILK) && GuildBoard.notes(p).contains("3 quest|" + SILK), "then it can be handed in: " + GuildBoard.notes(p));
        GuildBoard.act(p, "quest|" + SILK);
        h.assertTrue(Quests.done(p, SILK), "and the board takes it");
        h.assertTrue(GuildBoard.notes(p).stream().noneMatch(n -> n.endsWith(SILK)), "a side quest's paper is gone for good");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guild_board")
    public static void aMageWithoutAGuildAndTheClerkHandInToo(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        hang(h, p, at);
        var silk = QuestCatalog.active().quest(SILK);
        Quests.start(p, silk);
        com.arcaneguilds.quest.QuestProbe.work(p, silk);
        GuildBoard.open(p, at);
        h.assertTrue(Quests.done(p, SILK), "no guild needed to hand in");

        var q = MagicTrainingTests.survivalPlayer(h);
        Quests.start(q, silk);
        Quests.talk(q, "job_board_clerk");
        h.assertTrue(Quests.active(q, SILK), "the clerk wants the work done as well");
        com.arcaneguilds.quest.QuestProbe.work(q, silk);
        Quests.talk(q, "job_board_clerk");
        h.assertTrue(Quests.done(q, SILK), "then the clerk takes it");

        var story = QuestCatalog.active().story().getFirst().questIds().stream().map(QuestCatalog.active()::quest)
                .filter(s -> !s.turnIn().isBlank() && !s.turnIn().equals("job_board_clerk") && s.tasks().stream().noneMatch(t -> t.type() == QuestCatalog.TaskType.COLLECT)).findFirst().orElseThrow();
        Quests.start(q, story);
        com.arcaneguilds.quest.QuestProbe.work(q, story);
        Quests.talk(q, "job_board_clerk");
        h.assertTrue(Quests.active(q, story.id()) && !GuildBoard.handIn(q), "the story still ends with its people: " + story.id());
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guild_board")
    public static void theArrowLeadsToTheCloserOne(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var places = com.arcaneguilds.quest.QuestPlaces.of(p.server);
        var silk = QuestCatalog.active().quest(SILK);
        String giver = com.arcaneguilds.quest.QuestPlaces.NPC + silk.turnIn(), clerk = com.arcaneguilds.quest.QuestPlaces.NPC + "job_board_clerk";
        var here = p.position();
        p.moveTo(here.x + 50, here.y, here.z);
        places.set(giver, p, 3);
        p.moveTo(here.x + 20, here.y, here.z);
        places.set(clerk, p, 3);
        p.moveTo(here);
        Quests.start(p, silk);
        Quests.track(p, SILK);
        com.arcaneguilds.quest.QuestProbe.work(p, silk);
        h.assertTrue(com.arcaneguilds.quest.QuestProbe.toClerk(p) && Quests.trackedTargetPos(p).getX() == net.minecraft.util.Mth.floor(here.x + 20), "the clerk is closer");
        p.moveTo(here.x + 48, here.y, here.z);
        h.assertFalse(com.arcaneguilds.quest.QuestProbe.toClerk(p), "here the person who asked is");
        places.remove(giver);
        places.remove(clerk);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guild_board", timeoutTicks = 200)
    public static void aCursedRequestHungersUntilItIsOver(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var free = MagicTrainingTests.survivalPlayer(h);
        var q = com.arcaneguilds.quest.QuestProbe.cursed();
        p.setInvulnerable(true);                                     // being hit by the request's foes makes hungry as well
        Quests.start(p, q);
        h.runAfterDelay(45, () -> {
            h.assertTrue(com.arcaneguilds.quest.CursedRequests.regenShare(p) < 1 && p.getFoodData().getExhaustionLevel() + 20 - p.getFoodData().getFoodLevel() > 0, "the curse gnaws at its mage");
            h.assertTrue(com.arcaneguilds.quest.CursedRequests.regenShare(free) == 1, "and at nobody else");
            h.assertTrue(com.arcaneguilds.magic.Casting.manaRegenMultiplier(p) < com.arcaneguilds.magic.Casting.manaRegenMultiplier(free), "Mana comes back slower");
            p.getFoodData().setFoodLevel(8);
            p.getFoodData().setExhaustion(0);
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(p.getFoodData().getFoodLevel() == 8 && p.getFoodData().getExhaustionLevel() < .05, "it starves nobody: " + p.getFoodData().getExhaustionLevel());
            Quests.drop(p, q.id());
            h.assertTrue(com.arcaneguilds.quest.CursedRequests.regenShare(p) == 1, "giving the work up ends it");
        });
        h.runAfterDelay(120, () -> {
            h.assertTrue(com.arcaneguilds.quest.CursedRequests.regenShare(p) == 1, "for good");
            h.succeed();
        });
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
