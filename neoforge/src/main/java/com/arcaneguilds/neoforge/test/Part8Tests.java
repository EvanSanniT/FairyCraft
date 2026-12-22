package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SpellPlaytest;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Part8Tests {
    @GameTest(template = "empty", batch = "part8-mice")
    public static void miceSeekSeparateFoesAndRespectAim(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 24, 1))));
        p.setNoGravity(true);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.ICE_MAKE, 0), "Bind Ice-Make");
        var left = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 24, 6));
        var right = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(3, 24, 6));
        var behind = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 24, -2));
        for (var foe : java.util.List.of(left, right, behind)) {
            foe.setNoGravity(true);
            // Spells hit monsters far harder than their listed damage; a normal creeper dies before it can glow.
            foe.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            foe.setHealth(1000);
        }
        p.lookAt(EntityAnchorArgument.Anchor.EYES, left.getBoundingBox().getCenter().lerp(right.getBoundingBox().getCenter(), .5));
        var move = MagicKits.def("arcaneguilds:pool_p8_ice_make_mouse");
        data.regen(data.maxMana());
        data.clearCooldownsForTest();
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, move);
        h.runAfterDelay(25, () -> {
            h.assertTrue(data.readyAt(move) >= start + move.cooldownTicks(),
                    "The mouse spell went off (ready at " + data.readyAt(move) + ", cast at " + start + ")");
            h.assertTrue(left.hasEffect(MobEffects.GLOWING) && right.hasEffect(MobEffects.GLOWING),
                    "Each mouse marks a separate target (left hp " + left.getHealth() + " glow " + left.hasEffect(MobEffects.GLOWING)
                            + ", right hp " + right.getHealth() + " glow " + right.hasEffect(MobEffects.GLOWING) + ")");
            h.assertTrue(!behind.hasEffect(MobEffects.GLOWING), "No shot behind the caster");
            h.assertTrue(data.readyAt(move) >= start + move.cooldownTicks(), "Mouse pays cooldown");
            Casting.clear(p);
            h.succeed();
        });
    }

    /** Evening Wish waits: nothing at full health, then one heal once the wearer drops below half. */
    @GameTest(template = "empty", batch = "part8-wish")
    public static void eveningWishWaitsForHalfHealth(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.CELESTIAL_SPIRIT, 0), "Bind Celestial Spirit");
        var wish = MagicKits.def("arcaneguilds:pool_p8_celestial_magic_evening_wish");
        com.arcaneguilds.core.network.ModNetwork.claim(p);
        SpellPlaytest.equipFocus(p, wish);
        data.regen(data.maxMana());
        data.clearCooldownsForTest();
        p.getFoodData().setFoodLevel(10);  // no natural healing during the test
        p.setHealth(p.getMaxHealth());
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, wish);
        float low = p.getMaxHealth() * .4f;
        h.runAfterDelay(20, () -> {
            h.assertTrue(data.readyAt(wish) >= start + wish.cooldownTicks(), "The wish was cast");
            p.setHealth(low);
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(p.getHealth() > low + 5, "The wish healed at low health: " + p.getHealth() + " from " + low);
            p.setHealth(low);
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(p.getHealth() < low + 1, "It heals only once: " + p.getHealth());
            Casting.clear(p);
            h.succeed();
        });
    }

    // ---- Spells that leave something behind (SpellLingers) ----

    /** A mage of {@code school} in the air at (2, 24, 1) looking along +z, ready to cast {@code move}. */
    private static ServerPlayer caster(GameTestHelper h, School school, MoveDef move) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 24, 1))));
        p.setNoGravity(true);
        var data = Casting.state(p);
        h.assertTrue(data.bind(school, 0), "Bind " + school);
        com.arcaneguilds.core.network.ModNetwork.claim(p);
        SpellPlaytest.equipFocus(p, move);
        look(h, p, new Vec3(2.5, 25, 12));
        ready(p);
        return p;
    }

    private static void ready(ServerPlayer p) {
        var data = Casting.state(p);
        data.regen(data.maxMana());
        data.clearCooldownsForTest();
    }

    private static void look(GameTestHelper h, ServerPlayer p, Vec3 at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, h.absoluteVec(at));
    }

    private static Creeper foe(GameTestHelper h, double x, double y, double z) {
        var foe = h.spawnWithNoFreeWill(EntityType.CREEPER, new Vec3(x, y, z));
        foe.setNoGravity(true);
        foe.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        foe.setHealth(1000);
        return foe;
    }

    @GameTest(template = "empty", batch = "part8-clone")
    public static void cloneBurstsWhenStruck(GameTestHelper h) {
        var move = MagicKits.def("arcaneguilds:pool_p8_ice_make_clone");
        var p = caster(h, School.ICE_MAKE, move);
        Vec3 stood = p.position();
        Casting.castPoolForTest(p, move);
        h.runAfterDelay(15, () -> {
            h.assertTrue(p.position().distanceTo(stood) > 2, "Stepped back " + p.position().distanceTo(stood));
            var foe = foe(h, 2.5, 24, 2.2);  // walks into the decoy left where the mage stood
            h.runAfterDelay(4, () -> {
                h.assertTrue(foe.getHealth() < 1000, "The burst hurts");
                h.assertTrue(foe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "The shards slow");
                Casting.clear(p);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "part8-joker")
    public static void jokerSwitchNeedsAClearPath(GameTestHelper h) {
        var move = MagicKits.def("arcaneguilds:pool_p8_card_magic_jokers_switch");
        var p = caster(h, School.CARD_MAGIC, move);
        Vec3 stood = p.position();
        var foe = foe(h, 2.5, 24, 5);
        Casting.castPoolForTest(p, move);
        h.runAfterDelay(20, () -> {
            h.assertTrue(p.position().distanceTo(stood) < 1, "A foe in the way keeps the mage in place");
            foe.discard();
            p.moveTo(stood);
            ready(p);
            Casting.castPoolForTest(p, move);
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(p.getZ() - stood.z > 5, "Switched places ahead: " + (p.getZ() - stood.z));
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "part8-diamond")
    public static void diamondSplitsOnTheSecondPress(GameTestHelper h) {
        var move = MagicKits.def("arcaneguilds:pool_p8_card_magic_diamond_cut");
        var p = caster(h, School.CARD_MAGIC, move);
        // Beside the flight path: only the cutters reach them.
        var left = foe(h, 5.5, 24, 14);
        var right = foe(h, -.5, 24, 14);
        Casting.castPoolForTest(p, move);
        waitForShot(h, p, move, 40, () -> h.runAfterDelay(2, () -> {
            float mana = Casting.state(p).mana();
            Casting.castPoolForTest(p, move);
            h.assertTrue(Casting.state(p).mana() >= mana, "The second press is free");
            h.runAfterDelay(25, () -> {
                h.assertTrue(left.getHealth() < 1000 && right.getHealth() < 1000,
                        "Both cutters hit: " + left.getHealth() + ", " + right.getHealth());
                Casting.clear(p);
                h.succeed();
            });
        }));
    }

    /** Runs {@code then} once {@code move} has gone off (its cooldown started). */
    private static void waitForShot(GameTestHelper h, ServerPlayer p, MoveDef move, int left, Runnable then) {
        if (Casting.state(p).readyAt(move) > h.getLevel().getGameTime()) then.run();
        else if (left <= 0) h.fail("The spell never went off");
        else h.runAfterDelay(1, () -> waitForShot(h, p, move, left - 1, then));
    }

    @GameTest(template = "empty", batch = "part8-dagger")
    public static void daggerComesBackThroughPursuers(GameTestHelper h) {
        var move = MagicKits.def("arcaneguilds:pool_p8_requip_dagger_recall");
        var p = caster(h, School.SWORD_MAGIC, move);
        var stuck = foe(h, 2.5, 24, 10);
        // A foe stays hurt-proof after the throw until it has ticked, so its chunk must tick (seen on a busy CI
        // server: the recall did nothing to it) and the recall waits for that to wear off.
        var level = h.getLevel();
        var chunk = stuck.chunkPosition();
        boolean forced = level.setChunkForced(chunk.x, chunk.z, true);
        Casting.castPoolForTest(p, move);
        TestWait.until(h, 30, 40, () -> stuck.invulnerableTime <= 10, () -> {
            float afterThrow = stuck.getHealth();
            stuck.invulnerableTime = 0;             // on a fast CI server the forced chunk may still not tick by now
            h.assertTrue(afterThrow < 1000, "The dagger landed");
            var pursuer = foe(h, 2.5, 24, 5);
            Casting.castPoolForTest(p, move);
            h.runAfterDelay(3, () -> {
                if (forced) level.setChunkForced(chunk.x, chunk.z, false);
                h.assertTrue(pursuer.getHealth() < 1000, "The dagger cuts through the pursuer");
                h.assertTrue(stuck.getHealth() < afterThrow, "Pulling it out hurts (hurt-proof for "
                        + stuck.invulnerableTime + " more ticks)");
                Casting.clear(p);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "part8-orbit", timeoutTicks = 180)
    public static void orbitStrikesWhoeverPassesBetweenTheStars(GameTestHelper h) {
        var move = MagicKits.def("arcaneguilds:pool_p8_celestial_magic_binary_orbit");
        var p = caster(h, School.CELESTIAL_SPIRIT, move);
        var ringed = foe(h, 2.5, 24, 9);
        // As in the dagger test: the foe must tick for the first hit's hurt-proof time to wear off, which it doesn't
        // always do on a busy CI server. Without that the second hit does nothing.
        var level = h.getLevel();
        var chunk = ringed.chunkPosition();
        boolean forced = level.setChunkForced(chunk.x, chunk.z, true);
        // Spells only find a foe whose chunk is up, and a forced chunk can take a few ticks.
        TestWait.until(h, 1, 40, () -> level.getEntity(ringed.getId()) == ringed, () -> {
            Casting.castPoolForTest(p, move);
            TestWait.until(h, 20, 40, () -> ringed.invulnerableTime <= 10, () -> {
                float first = ringed.getHealth();
                ringed.invulnerableTime = 0;            // on a fast CI server the forced chunk may still not tick by now
                h.assertTrue(first < 1000, "The stars find their foe");
                var other = foe(h, 4, 24, 9);
                var outside = foe(h, 2.5, 24, 15);
                h.runAfterDelay(30, () -> {
                    if (forced) level.setChunkForced(chunk.x, chunk.z, false);
                    h.assertTrue(other.getHealth() < 1000, "Passing between the stars hurts");
                    h.assertTrue(ringed.getHealth() < first, "and strikes the ringed foe again (hurt-proof for "
                            + ringed.invulnerableTime + " more ticks)");
                    h.assertTrue(outside.getHealth() == 1000, "but nobody outside the circle");
                    Casting.clear(p);
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "part8-chart", timeoutTicks = 140)
    public static void starChartCatchesWhoeverCrossesItsLines(GameTestHelper h) {
        var move = MagicKits.def("arcaneguilds:pool_p8_celestial_magic_star_chart");
        var p = caster(h, School.CELESTIAL_SPIRIT, move);
        var a = foe(h, -.5, 24, 9);
        var b = foe(h, 5.5, 24, 9);
        Casting.castPoolForTest(p, move);
        h.runAfterDelay(20, () -> {
            h.assertTrue(a.getHealth() < 1000 && b.getHealth() < 1000, "Both stars are lit");
            // The first hit pushes both stars back, so step onto the line where it is now.
            var crosser = foe(h, 2.5, 24, 9);
            crosser.setPos(a.position().add(b.position()).scale(.5));
            h.runAfterDelay(5, () -> {
                float once = crosser.getHealth();
                h.assertTrue(once < 1000, "Crossing the line hurts");
                h.runAfterDelay(20, () -> {
                    h.assertTrue(crosser.getHealth() == once, "but only once");
                    Casting.clear(p);
                    h.succeed();
                });
            });
        });
    }
}
