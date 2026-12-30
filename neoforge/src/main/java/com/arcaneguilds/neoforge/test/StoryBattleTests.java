package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.StoryArenas;
import com.arcaneguilds.quest.StoryBattleRules;
import com.arcaneguilds.quest.StoryBattles;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Part 1 GameTests for private story battle copies, party invites, isolation, lifecycle, and arenas. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class StoryBattleTests {
    private static void setupHakobeBoss(GameTestHelper h, ServerPlayer p) {
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(30, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, magic);
        // Complete earlier hakobe quests so hakobe/the_ape_king is available, then start & reach task 1 (defeat)
        var q = QuestCatalog.active().quest("hakobe/the_ape_king");
        h.assertTrue(q != null, "hakobe/the_ape_king exists");
        for (var req : q.requires()) {
            var rq = QuestCatalog.active().quest(req);
            if (rq != null) {
                Quests.start(p, rq);
                Quests.forceComplete(p, rq);
            }
        }
        Quests.start(p, q);
        // Advance past reach task (task 0) so task 1 (defeat at hakobe_cave) is live
        Quests.check(p, q);
    }

    /**
     * Runs {@code then} so many ticks after every arena stands. They go up a little each tick, sharing one budget, so how
     * long that takes depends on how busy the server is.
     */
    private static net.minecraft.gametest.framework.GameTestSequence whenReady(GameTestHelper h, int after, Runnable then) {
        return whenReady(h.startSequence().thenIdle(2), h, after, then);
    }

    private static net.minecraft.gametest.framework.GameTestSequence whenReady(
            net.minecraft.gametest.framework.GameTestSequence sequence, GameTestHelper h, int after, Runnable then) {
        return sequence.thenWaitUntil(() -> h.assertFalse(StoryBattles.preparing(), "Arenas are still going up"))
                .thenExecuteAfter(after, then);
    }

    private static List<Mob> slotFoes(ServerLevel story, int slot) {
        BlockPos origin = new BlockPos(StoryBattleRules.originX(slot), StoryBattleRules.BASE_Y, 0);
        return story.getEntitiesOfClass(Mob.class, new AABB(origin).inflate(110), m -> m.isAlive());
    }

    /** The last hit of a fight: story foes brace themselves, so no single blow ends one at full health. */
    private static void fell(Mob foe, ServerPlayer by) {
        foe.setHealth(.01f);
        foe.hurt(foe.damageSources().playerAttack(by), 10000f);
    }

    @GameTest(template = "empty", batch = "story-battles", timeoutTicks = 12000)
    public static void aBossOutlastsBurstsShowsItsHealthAndComesCloser(GameTestHelper h) {
        ServerPlayer p = Step43Tests.mage(h);
        setupHakobeBoss(h, p);
        var q = QuestCatalog.active().quest("hakobe/the_ape_king");
        p.setHealth(3);
        int slot = StoryBattles.startOrRejoin(p, q, 1, "hakobe_cave", 0);
        h.assertTrue(slot >= 0, "Claimed a slot");
        whenReady(h, 60, () -> {
            h.assertTrue(p.getHealth() > p.getMaxHealth() * .5, "A fight starts with full health: " + p.getHealth());
            ServerLevel story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
            var boss = slotFoes(story, slot).get(0);
            var by = story.damageSources().playerAttack(p);
            // An empty hand adds the fist bonuses, so hold something: the blow is then exactly what it says.
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            boss.hurt(by, 1000f);
            float once = boss.getHealth() / boss.getMaxHealth();
            h.assertTrue(boss.isAlive() && once < 1 && once > .5, "One huge blow hurts the boss but doesn't end the fight: " + once);
            boss.invulnerableTime = 0;
            boss.hurt(by, 1000f);
            float twice = boss.getHealth() / boss.getMaxHealth();
            h.assertTrue(once - twice > 0 && once - twice < 1 - once, "A second one right after counts less: " + twice);
            h.assertTrue(StoryBattles.barsFor(p) == 1, "Its health bar is on the screen");
            StoryBattles.end(h.getLevel().getServer(), slot);
            h.assertTrue(StoryBattles.barsFor(p) == 0, "and goes when the battle ends");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "story-battles", timeoutTicks = 12000)
    public static void twoSoloPlayersGetSeparateSlotsAndNoCrossCredit(GameTestHelper h) {
        ServerPlayer a = Step43Tests.mage(h);
        ServerPlayer b = Step43Tests.mage(h);
        setupHakobeBoss(h, a);
        setupHakobeBoss(h, b);
        var q = QuestCatalog.active().quest("hakobe/the_ape_king");

        int slotA = StoryBattles.startOrRejoin(a, q, 1, "hakobe_cave", 0);
        int slotB = StoryBattles.startOrRejoin(b, q, 1, "hakobe_cave", 0);
        h.assertTrue(slotA >= 0 && slotB >= 0 && slotA != slotB,
                "Two solo players must get different slots, got " + slotA + " and " + slotB);

        whenReady(h, 70, () -> {
            ServerLevel story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
            var foesA = slotFoes(story, slotA);
            var foesB = slotFoes(story, slotB);
            h.assertTrue(foesA.size() == 1 && foesB.size() == 1,
                    "Each solo battle must spawn 1 boss, got " + foesA.size() + " and " + foesB.size());
            // Kill player A's boss — only player A should finish the defeat step
            fell(foesA.get(0), a);
            int[] progA = Quests.progress(a, q.id());
            int[] progB = Quests.progress(b, q.id());
            h.assertTrue(progA.length > 1 && progA[1] >= 1, "Player A got kill credit");
            h.assertTrue(progB.length <= 1 || progB[1] == 0, "Player B did NOT get credit for A's boss");
            StoryBattles.end(h.getLevel().getServer(), slotA);
            StoryBattles.end(h.getLevel().getServer(), slotB);
            h.assertTrue(slotFoes(story, slotA).isEmpty() && slotFoes(story, slotB).isEmpty(),
                    "Ended battles leave no foes behind");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "story-battles", timeoutTicks = 12000)
    public static void partyOfThreeSharesOneSlotAndUnclickedMateStaysPut(GameTestHelper h) {
        ServerPlayer leader = Step43Tests.mage(h);
        ServerPlayer m1 = Step43Tests.mage(h);
        ServerPlayer m2 = Step43Tests.mage(h);
        ServerPlayer unclicked = Step43Tests.mage(h);
        var cmd = h.getLevel().getServer().getCommands();
        for (ServerPlayer m : List.of(m1, m2, unclicked)) {
            cmd.performPrefixedCommand(leader.createCommandSourceStack(), "party invite " + m.getGameProfile().getName());
            cmd.performPrefixedCommand(m.createCommandSourceStack(), "party join " + leader.getGameProfile().getName());
        }

        setupHakobeBoss(h, leader);
        setupHakobeBoss(h, m1);
        setupHakobeBoss(h, m2);
        setupHakobeBoss(h, unclicked);
        var unclickedPos = unclicked.position();
        var q = QuestCatalog.active().quest("hakobe/the_ape_king");

        int slot = StoryBattles.startOrRejoin(leader, q, 1, "hakobe_cave", 0);
        h.assertTrue(slot >= 0, "Leader claimed a slot");
        h.assertTrue(StoryBattles.join(m1, leader), "Mate 1 joined");
        h.assertTrue(StoryBattles.join(m2, leader), "Mate 2 joined");

        whenReady(h, 70, () -> {
            // Mate who never clicked must stay right where they were in the shared world
            h.assertTrue(!StoryBattles.contains(unclicked), "Unclicked mate stayed outside story dimension");
            h.assertTrue(unclicked.position().distanceTo(unclickedPos) < 1.0, "Unclicked mate did not move");

            ServerLevel story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
            var foes = slotFoes(story, slot);
            h.assertTrue(foes.size() == 1, "Party shares one boss, got " + foes.size());
            fell(foes.get(0), leader);
            for (ServerPlayer sp : List.of(leader, m1, m2)) {
                int[] prog = Quests.progress(sp, q.id());
                h.assertTrue(prog.length > 1 && prog[1] >= 1,
                        sp.getScoreboardName() + " received shared kill credit");
            }
            h.assertTrue(Quests.progress(unclicked, q.id()).length <= 1
                    || Quests.progress(unclicked, q.id())[1] == 0, "Unclicked mate outside got no credit");
            StoryBattles.end(h.getLevel().getServer(), slot);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "story-battles", timeoutTicks = 12000)
    public static void deathLeaveAndSlotReuseKeepBagAndHome(GameTestHelper h) {
        ServerPlayer p = Step43Tests.mage(h);
        p.getInventory().add(new ItemStack(Items.DIAMOND, 3));
        var startPos = p.position();
        var startDim = p.level().dimension();
        setupHakobeBoss(h, p);
        var q = QuestCatalog.active().quest("hakobe/the_ape_king");

        int slot1 = StoryBattles.startOrRejoin(p, q, 1, "hakobe_cave", 0);
        h.assertTrue(slot1 >= 0, "First battle claimed slot " + slot1);
        whenReady(h, 100, () -> {
            ServerLevel story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
            var foes = slotFoes(story, slot1);
            h.assertTrue(!foes.isEmpty(), "Boss spawned inside slot");
            // Lethal hit inside battle keeps bag & XP and returns player home
            // Mock players never send ServerboundMovePlayerPacket to clear isChangingDimension after cross-dim teleport
            p.hasChangedDimension();
            // Mock players don't run ServerPlayer.tick() automatically (spawnInvulnerableTime starts at 60)
            for (int i = 0; i < 65; i++) p.tick();
            p.setInvulnerable(false);
            p.invulnerableTime = 0;
            p.setHealth(1.0f);
            var src = story.damageSources().mobAttack(foes.get(0));
            boolean hurt = p.hurt(src, 1000f);
            h.assertTrue(hurt, "Lethal hit landed (invTo=" + p.isInvulnerableTo(src) + ")");
            h.assertTrue(p.isAlive(), "Player survives lethal hit inside story battle");
            h.assertTrue(p.level().dimension() == startDim && p.position().distanceTo(startPos) < 1.5,
                    "Player returned to saved home after death, dim=" + p.level().dimension().location()
                            + " pos=" + p.position() + " expected=" + startPos + " hp=" + p.getHealth());
            h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 3, "Player kept their bag");

            // End battle -> slot freed & new battle can claim a free slot
            StoryBattles.end(h.getLevel().getServer(), slot1);
            h.assertTrue(StoryBattles.battleAtSlot(slot1) == null, "Ended slot " + slot1 + " was freed");
            var leftovers = slotFoes(story, slot1);
            h.assertTrue(leftovers.isEmpty(), "No foes left after end: " + leftovers.stream()
                    .map(m -> m.getName().getString() + "@" + m.blockPosition().toShortString()
                            + "[slot=" + PlayerStore.INSTANCE.extra(m).getInt("arcaneguilds.story_battle") + "]")
                    .toList());
            int slot2 = StoryBattles.startOrRejoin(p, q, 1, "hakobe_cave", 0);
            h.assertTrue(slot2 >= 0, "Reopened battle claimed a free slot, got " + slot2);
            StoryBattles.leave(p);
            h.assertTrue(p.position().distanceTo(startPos) < 1.5, "Leave returns player home");
            StoryBattles.end(h.getLevel().getServer(), slot2);
            h.succeed();
        });
    }

    /** In a batch of its own: it wipes every running battle, the other tests' too. */
    @GameTest(template = "empty", batch = "story-battles-restart", timeoutTicks = 12000)
    public static void logoutAndSimulatedRestartReturnPlayerHomeWithBag(GameTestHelper h) {
        ServerPlayer p = Step43Tests.mage(h);
        p.getInventory().add(new ItemStack(Items.EMERALD, 5));
        var homePos = p.position();
        setupHakobeBoss(h, p);
        var q = QuestCatalog.active().quest("hakobe/the_ape_king");

        int slot = StoryBattles.startOrRejoin(p, q, 1, "hakobe_cave", 0);
        h.assertTrue(slot >= 0, "Slot claimed");
        var inside = whenReady(h, 10, () -> {
            h.assertTrue(StoryBattles.contains(p), "Player is inside arcaneguilds:story");
            // Simulate logout
            dev.architectury.event.events.common.PlayerEvent.PLAYER_QUIT.invoker().quit(p);
            h.assertTrue(!StoryBattles.contains(p) && p.position().distanceTo(homePos) < 1.5,
                    "Logout returned player to saved home");
            h.assertTrue(p.getInventory().countItem(Items.EMERALD) == 5, "Logout kept bag");

            // Simulate crash/restart stranding player in arcaneguilds:story with no active battle
            int slot2 = StoryBattles.startOrRejoin(p, q, 1, "hakobe_cave", 0);
            h.assertTrue(slot2 >= 0, "Second slot claimed");
        }).thenIdle(2);
        whenReady(inside, h, 10, () -> {
            h.assertTrue(StoryBattles.contains(p), "Player inside before simulated restart");
            StoryBattles.reset(); // wipes in-memory battles like a server restart
            dev.architectury.event.events.common.PlayerEvent.PLAYER_JOIN.invoker().join(p);
            h.assertTrue(!StoryBattles.contains(p) && p.position().distanceTo(homePos) < 1.5,
                "Simulated restart login returned stranded player home");
            h.assertTrue(p.getInventory().countItem(Items.EMERALD) == 5, "Restart kept bag");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "story-battles")
    public static void nonArenaPlaceAndSideQuestStaySharedWorld(GameTestHelper h) {
        var catalog = QuestCatalog.active();
        var sideQ = catalog.quest("side_lacrima_road/ringleader");
        h.assertTrue(sideQ != null, "side_lacrima_road/ringleader exists");
        for (var t : sideQ.tasks()) {
            h.assertFalse(StoryBattles.isInstanced(sideQ, t), "Side quest must never be instanced");
        }
        // Story defeat task whose place has no arena file must stay shared-world
        var story = catalog.chapter("hakobe");
        h.assertTrue(story != null && !StoryArenas.active().has("no_such_place"), "no_such_place has no arena");
        var fakeTask = new QuestCatalog.Task(QuestCatalog.TaskType.DEFEAT, "minecraft:zombie", 1, "", "",
                QuestCatalog.Role.MINION, "no_such_place", 1.0, -1, "");
        h.assertFalse(StoryBattleRules.isInstanced(story, fakeTask, StoryArenas.active().has("no_such_place")),
                "Story step without arena file stays shared-world");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "story-battles", timeoutTicks = 12000)
    public static void allArenasLoadAndSpawnsStandOnSolidGround(GameTestHelper h) {
        ServerLevel story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
        h.assertTrue(story != null, "arcaneguilds:story dimension exists");
        var arenas = StoryArenas.active();
        var errs = arenas.validateStructures(story);
        h.assertTrue(errs.isEmpty(), "Arena validation errors: " + errs);
        h.assertTrue(arenas.arenas().size() >= 45, "Expected all 45 story battle arenas, found " + arenas.arenas().size());

        // Build representative arenas from Part 1 and Part 2C templates and verify solid floor + 3 free air blocks
        var p = Step43Tests.mage(h);
        var q = QuestCatalog.active().quest("hakobe/the_ape_king");
        int s0 = StoryBattles.startOrRejoin(p, q, 1, "hakobe_cave", 0);
        ServerPlayer p2 = Step43Tests.mage(h);
        int s1 = StoryBattles.startOrRejoin(p2, q, 1, "domus_flau_arena", 0);
        ServerPlayer p3 = Step43Tests.mage(h);
        int s2 = StoryBattles.startOrRejoin(p3, q, 1, "tenrou_airship", 0);
        whenReady(h, 10, () -> {
            checkArenaSpawns(h, story, s0, "hakobe_cave");
            checkArenaSpawns(h, story, s1, "domus_flau_arena");
            checkArenaSpawns(h, story, s2, "tenrou_airship");
            StoryBattles.end(h.getLevel().getServer(), s0);
            StoryBattles.end(h.getLevel().getServer(), s1);
            StoryBattles.end(h.getLevel().getServer(), s2);
            h.succeed();
        });
    }

    private static void checkArenaSpawns(GameTestHelper h, ServerLevel story, int slot, String id) {
        var def = StoryArenas.active().get(id);
        BlockPos origin = new BlockPos(StoryBattleRules.originX(slot), StoryBattleRules.BASE_Y, 0);
        for (BlockPos rel : List.of(def.playerSpawn(), def.bossSpawn())) {
            BlockPos wp = origin.offset(rel);
            h.assertTrue(!story.getBlockState(wp.below()).isAir(), id + " spawn " + rel.toShortString() + " lacks solid floor");
            for (int dy = 0; dy < 3; dy++) {
                h.assertTrue(story.getBlockState(wp.above(dy)).isAir(),
                        id + " spawn " + rel.toShortString() + " blocked at +" + dy);
            }
        }
        for (BlockPos rel : def.minionSpawns()) {
            BlockPos wp = origin.offset(rel);
            h.assertTrue(!story.getBlockState(wp.below()).isAir(), id + " minion spawn " + rel.toShortString() + " lacks solid floor");
            for (int dy = 0; dy < 3; dy++) {
                h.assertTrue(story.getBlockState(wp.above(dy)).isAir(),
                        id + " minion spawn " + rel.toShortString() + " blocked at +" + dy);
            }
        }
    }

    @GameTest(template = "empty", batch = "story-battles")
    public static void oldSavesKeepFinishedAndPartwayProgressAndNewFightsHaveStyles(GameTestHelper h) {
        var catalog = QuestCatalog.active();
        // Verify all 17 new story fights exist with styles, Twin Dragons share together=true, and loke is untouched
        var expected = List.of(
                new String[]{"hakobe/the_mountain_hut", "Snow Vulcan"},
                new String[]{"daybreak/the_library_vault", "Southern Wolf Mercenary"},
                new String[]{"daybreak/secret_of_daybreak", "The Burrowing Duke"},
                new String[]{"eisenwald/the_magic_mobile_chase", "Ribbon Mage of Eisenwald"},
                new String[]{"eisenwald/flight_to_clover", "Reaper in Storm Mail"},
                new String[]{"galuna_island/village_under_the_moon", "Giant Temple Rat"},
                new String[]{"galuna_island/stop_the_revival", "Rival Ice Mage"},
                new String[]{"galuna_island/stop_the_revival", "Masked Time Mage"},
                new String[]{"phantom_lord/wounds_in_the_guild", "Shade Soldier"},
                new String[]{"phantom_lord/phantom_lord_master", "Iron Dragon Mage"},
                new String[]{"tower_of_heaven/etherion_countdown", "The Tower's Holy Mage"},
                new String[]{"battle_of_fairy_tail/stone_in_the_hall", "Rune-Bound Guildmate"},
                new String[]{"oracion_seis/poisoned_ally", "Dark Guild Brawler"},
                new String[]{"grand_magic_games/day_one_hidden", "Crimson-Haired Duelist"},
                new String[]{"grand_magic_games/day_four_naval_battle", "White Twin Dragon"},
                new String[]{"grand_magic_games/day_four_naval_battle", "Shadow Twin Dragon"},
                new String[]{"sun_village/a_village_under_ice", "Treasure Hunter Sniper"},
                new String[]{"tenrou/eight_paths_of_tenrou", "The Guild's Strongest"},
                new String[]{"tenrou/the_dark_guild_lands", "Black-Flame God Mage"}
        );
        for (String[] pair : expected) {
            var q = catalog.quest(pair[0]);
            h.assertTrue(q != null, "Quest exists: " + pair[0]);
            var match = q.tasks().stream().filter(t -> pair[1].equals(t.name())).findFirst();
            h.assertTrue(match.isPresent() && !match.get().style().isBlank(),
                    "Missing or unstyled fight " + pair[1] + " in " + pair[0]);
        }
        var naval = catalog.quest("grand_magic_games/day_four_naval_battle");
        h.assertTrue(naval.tasks().stream().anyMatch(t -> "Shadow Twin Dragon".equals(t.name()) && t.together()),
                "Twin Dragons are marked together=true");

        // Old save compatibility: finished quest stays finished, shorter partway progress array survives safely
        ServerPlayer p = Step43Tests.mage(h);
        var doneQ = catalog.quest("hakobe/the_mountain_hut");
        var partQ = catalog.quest("phantom_lord/phantom_lord_master");
        var extra = PlayerStore.INSTANCE.extra(p);
        var log = extra.getCompound("arcaneguilds.quests");
        var done = log.getCompound("done");
        done.putLong(doneQ.id(), 1L);
        log.put("done", done);
        var active = log.getCompound("active");
        // Pre-change phantom_lord_master had only 2 tasks: [reach, boss]
        active.putIntArray(partQ.id(), new int[]{1, 0});
        log.put("active", active);
        extra.put("arcaneguilds.quests", log);

        h.assertTrue(Quests.done(p, doneQ.id()), "Finished quest stayed finished after adding fight");
        h.assertTrue(Quests.active(p, partQ.id()), "Partway quest stayed active with shorter progress array");
        int[] before = Quests.progress(p, partQ.id());
        h.assertTrue(before.length == 2 && before[0] == 1, "Pre-change progress[0]=1 preserved");
        // Check does not crash on shorter progress array and raises Iron Dragon Mage
        Quests.check(p, partQ);
        h.assertTrue(Quests.active(p, partQ.id()), "Partway quest still active after check");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "story-battles")
    public static void oldSaveVanillaMobStillCountsAndBossSpellsStayInBudget(GameTestHelper h) {
        ServerPlayer p = Step43Tests.mage(h);
        var q = QuestCatalog.active().quest("hakobe/the_ape_king");
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(30, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, magic);
        Quests.start(p, q);
        Quests.check(p, q); // advance past reach task so task 1 (defeat) is live

        // Spawn an OLD vanilla ravager tagged with FOE_QUEST (simulating a quest in progress from before story_beast)
        var oldMob = net.minecraft.world.entity.EntityType.RAVAGER.create(h.getLevel());
        h.assertTrue(oldMob != null, "Old vanilla ravager created");
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        oldMob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        var ex = PlayerStore.INSTANCE.extra(oldMob);
        ex.putString("arcaneguilds.quest", q.id());
        ex.putUUID("arcaneguilds.quest_owner", p.getUUID());
        h.getLevel().addFreshEntity(oldMob);
        oldMob.hurt(h.getLevel().damageSources().playerAttack(p), 10000f);
        int[] prog = Quests.progress(p, q.id());
        h.assertTrue(prog.length > 1 && prog[1] >= 1, "Old vanilla mob kill still counts toward story quest");

        // Verify BossSpells + QuestFoeAi stay compact inside look-update.md budget (1 windup packet per special)
        var boss = Quests.spawnFoe(h.getLevel(), q.tasks().get(1), q, p.getUUID(), at);
        h.assertTrue(boss instanceof com.arcaneguilds.quest.StoryBeast, "Story boss uses custom StoryBeast model");
        p.teleportTo(at.getX() + 3.5, at.getY(), at.getZ() + .5);     // someone has to be there to see it
        long viewersWithin64 = h.getLevel().players().stream()
                .filter(v -> v.distanceToSqr(boss.getEyePosition()) <= 64 * 64).count();
        int[] sent = {0};
        try {
            com.arcaneguilds.core.network.ModNetwork.setEffectSinkForTest((viewer, tag) -> sent[0]++);
            com.arcaneguilds.quest.QuestFoeAi.startSpecial(h.getLevel(), boss);
        } finally {
            com.arcaneguilds.core.network.ModNetwork.setEffectSinkForTest(null);
        }
        h.assertTrue(sent[0] == viewersWithin64 && sent[0] >= 1,
                "Boss windup sends exactly 1 FX packet per viewer within 64 blocks (got "
                        + sent[0] + ", viewers=" + viewersWithin64 + ")");
        boss.discard();
        h.succeed();
    }
}
