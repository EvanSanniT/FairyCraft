package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.EdolasMagic;
import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import com.arcaneguilds.world.edolas.arms.ArmsRegistry;
import com.arcaneguilds.world.edolas.arms.Legendaries;
import com.arcaneguilds.world.edolas.boss.BossData;
import com.arcaneguilds.world.edolas.boss.BossMark;
import com.arcaneguilds.world.edolas.boss.BossRules;
import com.arcaneguilds.world.edolas.boss.BossRules.Boss;
import com.arcaneguilds.world.edolas.boss.Bosses;
import com.arcaneguilds.world.edolas.boss.EdolasBoss;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E3.7: the four captains' mechanics, the rewards, and waking at an arena. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class BossTests {
    static void cleanUp(GameTestHelper h, Boss b, ServerPlayer... players) {
        var server = h.getLevel().getServer();
        var data = BossData.get(server);
        var slot = data.slot(b);
        slot.alive = null;
        slot.anchor = null;
        slot.readyAt = 0;
        slot.defeats = 0;
        data.setDirty();
        for (var p : players) server.getPlayerList().remove(p);
    }

    static EdolasBoss boss(GameTestHelper h, Boss b, int players) {
        var e = Bosses.spawn(h.getLevel(), b, h.absolutePos(new BlockPos(2, 1, 2)), players);
        h.assertTrue(e != null, b.title + " wakes");
        e.setNoAi(true);  // still for the test: mechanics are fired by hand
        return e;
    }

    static ServerPlayer standing(GameTestHelper h, EdolasBoss e, double dx, double dz) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.teleportTo(h.getLevel(), e.getX() + dx, e.getY(), e.getZ() + dz, 0, 0);
        p.setOnGround(true);
        return p;
    }

    @GameTest(template = "empty", batch = "boss-bar")
    public static void aBossCarriesItsBarAboveItsHead(GameTestHelper h) {
        var e = boss(h, Boss.ROSE_CAPTAIN, 1);
        try {
            h.assertTrue(com.arcaneguilds.quest.OverheadBarRules.entity(e.bar().getId()) == e.getId(), "the bar tells the client whose it is");
            h.assertTrue(e.bar().getName().getString().equals(Boss.ROSE_CAPTAIN.title), "and its name");
        } finally {
            e.discard();
            cleanUp(h, Boss.ROSE_CAPTAIN);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "boss-rose", timeoutTicks = 200)
    public static void roseWaveSoftensThoseOnTheGround(GameTestHelper h) {
        var floor = h.getLevel().getBlockState(h.absolutePos(new BlockPos(2, 0, 2)));
        var e = boss(h, Boss.ROSE_CAPTAIN, 3);
        h.assertTrue(Math.abs(e.getMaxHealth() - BossRules.health(Boss.ROSE_CAPTAIN, 3)) < 0.01, "health scales with challengers");
        var p = standing(h, e, 4, 0);
        e.mechanic(h.getLevel());
        h.assertTrue(!h.getLevel().getEntitiesOfClass(BossMark.class, e.getBoundingBox().inflate(2)).isEmpty(), "a wave goes out");
        h.runAfterDelay(14, () -> {
            try {
                h.assertTrue(p.hasEffect(ArmsRegistry.softened()), "the wave Softens a player on the ground at its edge");
                h.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && p.hasEffect(MobEffects.WEAKNESS), "and slows and weakens them");
                h.assertTrue(h.getLevel().getBlockState(h.absolutePos(new BlockPos(2, 0, 2))) == floor, "no block is touched");
            } finally {
                e.discard();
                cleanUp(h, Boss.ROSE_CAPTAIN, p);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "boss-chief")
    public static void chiefOfStaffCountermandsBoons(GameTestHelper h) {
        var e = boss(h, Boss.CHIEF_OF_STAFF, 1);
        var p = standing(h, e, 5, 0);
        try {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600));
            p.addEffect(new MobEffectInstance(EdolasMagic.xBallEffect(), 600));
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
            e.mechanic(h.getLevel());
            h.assertFalse(p.hasEffect(MobEffects.MOVEMENT_SPEED), "Speed is lifted");
            h.assertFalse(p.hasEffect(EdolasMagic.xBallEffect()), "the X-Ball is cancelled");
            h.assertTrue(p.hasEffect(MobEffects.POISON), "harmful effects stay");
        } finally {
            e.discard();
            cleanUp(h, Boss.CHIEF_OF_STAFF, p);
        }
        h.succeed();
    }

    /** Fresh players can't be hurt for their first 60 ticks. */
    static final int SPAWN_SAFE = 62;

    @GameTest(template = "empty", batch = "boss-panther", timeoutTicks = 600)
    public static void pantherSlicesCutAfterTheWarning(GameTestHelper h) {
        var server = h.getLevel().getServer();
        MagicTrainingTests.clearStrays(h);   // a stray player nearby would become his target
        Difficulty.normal(server);  // on Peaceful, mobs can't hurt players at all
        var e = boss(h, Boss.PANTHER_CAPTAIN, 1);
        h.assertTrue(BossRules.reach(2) > BossRules.reach(0), "his reach grows with the phases");
        var inLine = standing(h, e, 0, 6);   // yaw 0 points along +z
        var aside = standing(h, e, 4, 6);
        // Keep the chunks they stand in ticking, or the players never tick and stay spawn-safe.
        var level = h.getLevel();
        var chunks = java.util.stream.Stream.of(e, inLine, aside).map(x -> x.chunkPosition()).distinct()
                .filter(c -> level.setChunkForced(c.x, c.z, true)).toList();
        float[] before = new float[2];
        // A new player can't be hurt until it has ticked 60 times, and on a busy CI server the test's chunks are
        // sometimes not entity-ticking yet (seen: "player ticks 0" after 100 ticks), so wait for real ticks.
        TestWait.until(h, SPAWN_SAFE, 300, () -> inLine.tickCount > SPAWN_SAFE && aside.tickCount > SPAWN_SAFE, () -> {
            // The slice aims at the boss's target when it has one (a player from an earlier test could still be it):
            // clear it so the blade follows the yaw this test sets.
            e.setTarget(null);
            e.setYRot(0);
            e.mechanic(h.getLevel());
            before[0] = inLine.getHealth();
            before[1] = aside.getHealth();
            h.runAfterDelay(BossRules.SLICE_WARN - 2,
                    () -> h.assertTrue(inLine.getHealth() == before[0], "harmless while it is only a warning"));
            TestWait.until(h, BossRules.SLICE_WARN + 4, 20, () -> inLine.getHealth() < before[0], () -> {
            try {
                h.assertTrue(inLine.getHealth() < before[0], "the blade cuts whoever stands in it: boss at " + e.position()
                        + " yaw " + e.getYRot() + " target " + e.getTarget() + ", player at " + inLine.position()
                        + " HP " + inLine.getHealth() + "/" + before[0] + " hurt time " + inLine.invulnerableTime
                        + ", player ticks " + inLine.tickCount + " (spawn-safe until 60)"
                        + ", difficulty " + h.getLevel().getDifficulty()
                        + ", immune " + inLine.isInvulnerableTo(h.getLevel().damageSources().mobAttack(e))
                        + ", marks " + h.getLevel().getEntitiesOfClass(com.arcaneguilds.world.edolas.boss.BossMark.class,
                                e.getBoundingBox().inflate(16)).size());
                h.assertTrue(aside.getHealth() == before[1], "and no one beside it");
            } finally {
                e.discard();
                cleanUp(h, Boss.PANTHER_CAPTAIN, inLine, aside);
                Difficulty.release(server);
                chunks.forEach(c -> level.setChunkForced(c.x, c.z, false));
            }
            h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "boss-conductor", timeoutTicks = 300)
    public static void conductorsCartsAreHazardsNotLoot(GameTestHelper h) {
        var e = boss(h, Boss.CONDUCTOR, 1);
        var p = standing(h, e, 30, 30);  // far enough that no cart reaches them in the test
        e.mechanic(h.getLevel());
        var carts = h.getLevel().getEntitiesOfClass(AbstractMinecart.class, e.getBoundingBox().inflate(6),
                c -> c.getTags().contains(EdolasBoss.CART_TAG));
        h.assertTrue(carts.size() == BossRules.carts(0), "it launches its carts");
        h.assertTrue(carts.stream().allMatch(c -> c.isInvulnerable()), "they can't be broken for a free minecart");
        e.discard();
        h.assertTrue(carts.stream().allMatch(c -> c.isRemoved()), "they go with the Conductor");
        cleanUp(h, Boss.CONDUCTOR, p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "boss-reward")
    public static void beatingACaptainRewardsThoseWhoFought(GameTestHelper h) {
        var level = h.getLevel();
        var e = boss(h, Boss.ROSE_CAPTAIN, 1);
        var fighter = standing(h, e, 2, 0);
        var watcher = standing(h, e, 3, 0);
        try {
            e.setInvulnerable(false);
            e.hurt(level.damageSources().playerAttack(fighter), 50);
            h.assertTrue(e.dealt().getOrDefault(fighter.getUUID(), 0f) > 0, "damage is counted per player");
            e.hurt(level.damageSources().playerAttack(fighter), 10_000);
            h.assertFalse(e.isAlive(), "the captain falls");
            h.assertTrue(Legendaries.claim(fighter, Kind.ROSE_SWORD) != null, "the fighter gets the Rose Sword");
            h.assertTrue(Legendaries.claim(watcher, Kind.ROSE_SWORD) == null, "a bystander gets nothing");
            var slot = BossData.get(level.getServer()).slot(Boss.ROSE_CAPTAIN);
            h.assertTrue(slot.alive == null && slot.readyAt > level.getServer().overworld().getGameTime() && slot.defeats == 1,
                    "it waits out its cooldown");

            // A second win: the sword is already theirs, so shards instead.
            var again = boss(h, Boss.ROSE_CAPTAIN, 1);
            again.hurt(level.damageSources().playerAttack(fighter), 10_000);
            int shards = fighter.getInventory().countItem(EdolasRegistry.LACRIMA_SHARD.get());
            h.assertTrue(shards >= 16, "a second win gives shards, not a second sword (" + shards + ")");
        } finally {
            cleanUp(h, Boss.ROSE_CAPTAIN, fighter, watcher);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "boss-wake")
    public static void aCaptainWakesAtItsArenaOnce(GameTestHelper h) {
        var level = h.getLevel();
        var data = BossData.get(level.getServer());
        var at = h.absolutePos(new BlockPos(2, 1, 2));
        // Mages an earlier test left standing about would wake it too.
        for (var left : java.util.List.copyOf(level.players()))
            if (left.blockPosition().closerThan(at, 2 * BossRules.WAKE)) level.getServer().getPlayerList().remove(left);
        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            data.slot(Boss.CONDUCTOR).anchor = at;
            p.teleportTo(level, at.getX() + 6.5, at.getY(), at.getZ() + 0.5, 0, 0);
            data.slot(Boss.CONDUCTOR).readyAt = level.getServer().overworld().getGameTime() + 1000;
            Bosses.wake(level);
            h.assertTrue(data.slot(Boss.CONDUCTOR).alive == null, "on its cooldown it keeps waiting");
            data.slot(Boss.CONDUCTOR).readyAt = 0;
            // On a parkour run they aren't a challenger (the Spire Climb passes over the Chief of Staff).
            var pad = new BlockPos(6, 1, 2);
            h.setBlock(pad, com.arcaneguilds.world.edolas.parkour.ParkourRegistry.START.get());
            ParkourTests.step(h, p, h.absolutePos(pad));
            Bosses.wake(level);
            h.assertTrue(data.slot(Boss.CONDUCTOR).alive == null, "someone on a parkour run doesn't wake it");
            com.arcaneguilds.world.edolas.parkour.Parkour.cancel(p, null);
            Bosses.wake(level);
            var id = data.slot(Boss.CONDUCTOR).alive;
            h.assertTrue(id != null && level.getEntity(id) instanceof EdolasBoss b && b.boss() == Boss.CONDUCTOR, "a challenger near wakes it");
            Bosses.wake(level);
            h.assertTrue(id.equals(data.slot(Boss.CONDUCTOR).alive)
                            && level.getEntitiesOfClass(EdolasBoss.class, new net.minecraft.world.phys.AABB(at).inflate(8)).size() == 1,
                    "only one at a time");
            level.getEntity(id).discard();
        } finally {
            cleanUp(h, Boss.CONDUCTOR, p);
        }
        h.succeed();
    }
}
