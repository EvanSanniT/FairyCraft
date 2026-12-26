package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.world.tartaros.GateBossRules;
import com.arcaneguilds.world.tartaros.GateBosses;
import com.arcaneguilds.world.tartaros.Tartaros;
import com.arcaneguilds.world.tartaros.TartarosRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step T1.4: the gate bosses: rising in their arenas, Curses that can be dodged but not blocked, seals, the King. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class GateBossTests {
    private static ServerPlayer veteran(GameTestHelper h, School school) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var d = PlayerStore.INSTANCE.magic(p);
        if (school == School.ICE_DEVIL_SLAYER) com.arcaneguilds.magic.LostMagic.switchSchool(d, school);   // Lost Magic
        else d.bind(school, 0);
        Progression.setPrestige(p, TartarosRules.MIN_PRESTIGE);
        PlayerStore.INSTANCE.extra(p).remove(GateBosses.SEALS);
        Tartaros.enter(p);
        p.hasChangedDimension();      // what a real client's arrival does; a mock player otherwise stays unhurtable
        return p;
    }

    /** Sends home anyone a failed test left in Tartaros, so they don't join this test's fights. */
    private static void clear(GameTestHelper h) {
        GateBosses.reset();
        var level = h.getLevel().getServer().getLevel(Tartaros.LEVEL);
        if (level != null) for (var p : java.util.List.copyOf(level.players())) Tartaros.leave(p);
    }

    /** A player who just crossed into a dimension is spared harm for 3 s; Curse tests wait it out. */
    static final int SETTLE = 65;

    /** Puts a player on the chamber floor, offset from the keeper's dais centre. */
    private static void standIn(ServerPlayer p, BlockPos centre, double dx, double dz) {
        p.teleportTo(p.serverLevel(), centre.getX() + .5 + dx, centre.getY() - 1, centre.getZ() + .5 + dz, 0, 0);
    }

    private static void done(GameTestHelper h, ServerPlayer... ps) {
        GateBosses.reset();
        for (var p : ps) Tartaros.leave(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "gate_bosses_1", timeoutTicks = 700)
    public static void walkingIntoAChamberRaisesItsKeeper(GameTestHelper h) {
        clear(h);
        var p = veteran(h, School.SWORD_MAGIC);
        var centre = GateBosses.centre(p.server, GateBossRules.STORM);
        h.assertTrue(centre != null, "the Storm Demon's chamber is in the layout");
        h.assertFalse(p.serverLevel().getBlockState(centre.below()).isAir(), "its dais is built");
        standIn(p, centre, 4, 4);
        h.runAfterDelay(30, () -> {
            var d = GateBosses.active(GateBossRules.STORM);
            h.assertTrue(d != null, "the keeper rises when someone walks in");
            h.assertTrue(d.getCustomName().getString().equals("Storm Demon"), "a descriptive title: " + d.getCustomName().getString());
            h.assertTrue(Math.abs(d.fullHealth() - GateBossRules.health(GateBossRules.STORM, 1)) < 1, "solo health: " + d.fullHealth());
            h.assertTrue(d.getType().is(com.arcaneguilds.magic.Power.BOSSES), "counted as a boss");
            h.assertTrue(GateBosses.active(GateBossRules.BOMB) == null, "only the chamber you're in wakes");
            p.teleportTo(p.serverLevel(), Tartaros.ARRIVAL.getX() + .5, Tartaros.ARRIVAL.getY(), Tartaros.ARRIVAL.getZ() + .5, 0, 0);
        });
        TestWait.until(h, 30 + GateBossRules.EMPTY_TICKS + 40, 180, () -> GateBosses.active(GateBossRules.STORM) == null, () -> {
            var d = GateBosses.active(GateBossRules.STORM);
            h.assertTrue(d == null, "an empty arena resets its keeper: still up, casting "
                    + (d == null ? null : d.casting()) + " at " + (d == null ? null : d.position()) + ", player " + p.position());
            done(h, p);
        });
    }

    @GameTest(template = "empty", batch = "gate_bosses_2", timeoutTicks = 300)
    public static void aCurseCanBeDodgedNotBlocked(GameTestHelper h) {
        clear(h);
        var near = veteran(h, School.SWORD_MAGIC);
        var far = veteran(h, School.SWORD_MAGIC);
        var level = near.serverLevel();
        var centre = GateBosses.centre(near.server, GateBossRules.STORM);
        standIn(near, centre, 0, 5);                   // inside the storm wall's ring (3.5 to 7 from the demon)
        standIn(far, centre, 6, -6);                    // the far corner, 8.5 out: beyond it
        var d = GateBosses.spawn(level, GateBossRules.STORM, centre, 2, GateBosses.arena(level, GateBossRules.STORM, centre));
        h.assertTrue(Math.abs(d.fullHealth() - GateBossRules.health(GateBossRules.STORM, 2)) < 1, "two players: more health " + d.fullHealth());
        var source = GateBosses.curse(level, d);
        h.assertTrue(source.is(DamageTypeTags.BYPASSES_SHIELD), "a Curse goes through shields");
        h.assertFalse(source.is(DamageTypeTags.IS_PROJECTILE), "and is nothing a projectile guard would stop");
        h.runAfterDelay(SETTLE, () -> {
            near.setHealth(near.getMaxHealth());
            far.setHealth(far.getMaxHealth());
            near.invulnerableTime = far.invulnerableTime = 0;
            d.getNavigation().stop();                   // it walked toward the near player meanwhile: back to the dais
            d.teleportTo(centre.getX() + .5, centre.getY(), centre.getZ() + .5);
            int ticks = d.castNow(1);                   // the storm wall
            h.assertTrue(d.casting() != null && d.casting().shape() == GateBossRules.Shape.RING, "the storm wall is marked");
            h.assertTrue(ticks >= 18, "with time to read it");
            h.assertTrue(d.inMarks(near.getX(), near.getZ()), "the near player stands in the mark: demon " + d.position() + " player " + near.position());
            h.assertFalse(d.inMarks(far.getX(), far.getZ()), "the far one doesn't");
            float before = near.getHealth();
            h.assertTrue(before == near.getMaxHealth(), "nothing lands before the mark runs out");
            TestWait.until(h, ticks + 3, 30, () -> near.getHealth() < near.getMaxHealth(), () -> {
                h.assertTrue(near.getHealth() < near.getMaxHealth(), "the player in the ring is hit: " + near.getHealth()
                        + "/" + near.getMaxHealth() + " casting " + d.casting() + " alive " + d.isAlive() + " demon " + d.position()
                        + " player " + near.position());
                h.assertTrue(far.getHealth() == far.getMaxHealth(), "the player outside it is not: " + far.getHealth());
                done(h, near, far);
            });
        });
    }

    @GameTest(template = "empty", batch = "gate_bosses_3", timeoutTicks = 300)
    public static void devilSlayersHitHarderAndTheFallenKeeperPaysItsSeal(GameTestHelper h) {
        clear(h);
        var slayer = veteran(h, School.ICE_DEVIL_SLAYER);
        var sword = veteran(h, School.SWORD_MAGIC);
        var level = slayer.serverLevel();
        var centre = GateBosses.centre(slayer.server, GateBossRules.BOMB);
        standIn(slayer, centre, 4, 4);
        standIn(sword, centre, -4, 4);
        var d = GateBosses.spawn(level, GateBossRules.BOMB, centre, 2, GateBosses.arena(level, GateBossRules.BOMB, centre));
        h.assertTrue(GateBossRules.devilSlayer(PlayerStore.INSTANCE.magic(slayer).school.id), "the slayer is an Ice Devil Slayer");
        h.runAfterDelay(2, () -> {
            float h0 = d.getHealth();
            d.invulnerableTime = 0;
            d.hurt(level.damageSources().indirectMagic(sword, sword), 20);
            float plain = h0 - d.getHealth();
            float h1 = d.getHealth();
            d.invulnerableTime = 0;
            d.hurt(level.damageSources().indirectMagic(slayer, slayer), 20);
            float devil = h1 - d.getHealth();
            h.assertTrue(plain > 0 && Math.abs(devil / plain - GateBossRules.DEVIL_SLAYER_BONUS) < .02,
                    "a Devil Slayer deals +25%: " + plain + " vs " + devil);
            long xp = PlayerStore.INSTANCE.magic(sword).xp() + PlayerStore.INSTANCE.magic(sword).level() * 1_000_000_000L;
            d.kill();
            h.assertTrue(GateBossRules.hasSeal(GateBosses.seals(sword), GateBossRules.BOMB), "the seal is paid: " + GateBosses.seals(sword));
            h.assertTrue(GateBossRules.hasSeal(GateBosses.seals(slayer), GateBossRules.BOMB), "to everyone in the arena");
            h.assertTrue(PlayerStore.INSTANCE.magic(sword).xp() + PlayerStore.INSTANCE.magic(sword).level() * 1_000_000_000L > xp, "and XP");
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(GateBosses.active(GateBossRules.BOMB) == null, "a fallen keeper doesn't rise straight back");
            done(h, slayer, sword);
        });
    }

    @GameTest(template = "empty", batch = "gate_bosses_4", timeoutTicks = 200)
    public static void theKingWaitsForFiveSeals(GameTestHelper h) {
        clear(h);
        var p = veteran(h, School.SWORD_MAGIC);
        var crown = GateBosses.centre(p.server, GateBossRules.KING);
        h.assertFalse(p.serverLevel().getBlockState(crown.below()).isAir(), "the Crown is built");
        p.teleportTo(p.serverLevel(), crown.getX() + 5.5, crown.getY(), crown.getZ() + 5.5, 0, 0);
        h.runAfterDelay(25, () -> {
            h.assertTrue(GateBosses.active(GateBossRules.KING) == null, "no King without the seals");
            PlayerStore.INSTANCE.extra(p).putInt(GateBosses.SEALS, 0b11111);
        });
        h.runAfterDelay(50, () -> {
            var king = GateBosses.active(GateBossRules.KING);
            h.assertTrue(king != null, "with all five, the Underworld King rises");
            h.assertTrue(king.getCustomName().getString().equals("Underworld King"), "titled, not named");
            h.assertTrue(Math.abs(king.fullHealth() - GateBossRules.health(GateBossRules.KING, 1)) < 1,
                    "past the game's health cap, the King keeps its full share: " + king.fullHealth());
            done(h, p);
        });
    }

    @GameTest(template = "empty", batch = "gate_bosses_5", timeoutTicks = 100)
    public static void blastsDoNotBreakTheCube(GameTestHelper h) {
        var p = veteran(h, School.SWORD_MAGIC);
        var level = p.serverLevel();
        var hall = Tartaros.spot(p.server, "hall");
        var floor = hall.below();
        var before = level.getBlockState(floor);
        h.assertFalse(before.isAir(), "the Gate Hall floor is there");
        level.explode(null, hall.getX() + .5, hall.getY(), hall.getZ() + .5, 4f, Level.ExplosionInteraction.TNT);
        h.runAfterDelay(2, () -> {
            h.assertTrue(level.getBlockState(floor).equals(before), "a blast leaves the Cube whole");
            done(h, p);
        });
    }

    @GameTest(template = "empty", batch = "gate_bosses_6", timeoutTicks = 500)
    public static void theLastFourGatesHaveKeepers(GameTestHelper h) {
        clear(h);
        var p = veteran(h, School.SWORD_MAGIC);
        var level = p.serverLevel();
        int[] kinds = {GateBossRules.FROST, GateBossRules.THORN, GateBossRules.PLAGUE, GateBossRules.NECRO};
        for (int k : kinds) {
            var centre = GateBosses.centre(p.server, k);
            h.assertTrue(centre != null, "gate " + GateBossRules.gate(k) + " is in the layout");
            h.assertFalse(level.getBlockState(centre.below()).isAir(), "its dais is built");
            h.assertTrue(level.getBlockState(centre).isAir() && level.getBlockState(centre.above()).isAir(),
                    "room to stand on the dais of gate " + GateBossRules.gate(k));
        }
        var necro = GateBosses.centre(p.server, GateBossRules.NECRO);
        standIn(p, necro, 3, 3);
        h.runAfterDelay(SETTLE, () -> {
            var d = GateBosses.active(GateBossRules.NECRO);
            h.assertTrue(d != null, "the Necromancer Demon rises in the middle chamber");
            h.assertTrue(d.getCustomName().getString().equals("Necromancer Demon"), "titled, not named");
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
            int ticks = d.castNow(0);                        // grasping dead: circles under the player
            h.assertTrue(d.inMarks(p.getX(), p.getZ()), "marked under the player");
            h.runAfterDelay(ticks + 3, () -> {
                h.assertTrue(p.getHealth() < p.getMaxHealth(), "its Curse lands");
                h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.WITHER), "and the grave clings (wither)");
                done(h, p);
            });
        });
    }

    /** T1.6: Alegria swallows a marked player into the Crown's walls until an ally pulls them out; Memento Mori
     *  unmakes everything on the Crown but its havens of light. */
    @GameTest(template = "empty", batch = "gate_bosses_7", timeoutTicks = 800)
    public static void theFinaleTrapsAndUnmakes(GameTestHelper h) {
        clear(h);
        var a = veteran(h, School.SWORD_MAGIC);
        var b = veteran(h, School.SWORD_MAGIC);
        var level = a.serverLevel();
        var crown = GateBosses.centre(a.server, GateBossRules.KING);
        a.teleportTo(level, crown.getX() + 6.5, crown.getY(), crown.getZ() + .5, 0, 0);
        b.teleportTo(level, crown.getX() - 5.5, crown.getY(), crown.getZ() + .5, 0, 0);
        var king = GateBosses.spawn(level, GateBossRules.KING, crown, 2, GateBosses.arena(level, GateBossRules.KING, crown));
        h.assertTrue(king != null, "the King rises");
        king.fightAlone();                            // its soldiers have their own test
        h.runAfterDelay(SETTLE, () -> {
            for (var p : new ServerPlayer[]{a, b}) {
                p.setHealth(p.getMaxHealth());
                p.invulnerableTime = 0;
            }
            int ticks = king.castFinaleNow(false);
            h.assertTrue(king.casting() == GateBossRules.ALEGRIA, "Alegria is marked");
            h.assertTrue(king.plutogrim(), "the Cube is awake");
            boolean inA = king.inMarks(a.getX(), a.getZ()), inB = king.inMarks(b.getX(), b.getZ());
            h.assertTrue(inA != inB, "with two players it reaches for one, so the other stays free: " + inA + " " + inB);
            var held = inA ? a : b;
            var ally = inA ? b : a;
            // On a busy CI host the boss's chunk can start ticking late: wait for the trap instead of one fixed tick.
            TestWait.until(h, ticks + 3, 150, () -> king.trapped(held.getUUID()), () -> {
                h.assertTrue(king.trapped(held.getUUID()), "the marked player is swallowed by the walls");
                h.assertFalse(king.trapped(ally.getUUID()), "the other is not");
                double hx = held.getX(), hz = held.getZ();
                held.teleportTo(hx + 4, held.getY(), hz);
                h.runAfterDelay(4, () -> {
                    h.assertTrue(Math.hypot(held.getX() - hx, held.getZ() - hz) < .5, "the walls hold them where they stand");
                    ally.teleportTo(hx + 1.2, held.getY(), hz);
                    ally.setShiftKeyDown(true);
                });
                h.runAfterDelay(8 + GateBossRules.FREE_TICKS, () -> {
                    h.assertFalse(king.trapped(held.getUUID()), "a crouching ally pulls them out");
                    ally.setShiftKeyDown(false);
                    // Memento Mori: one in the light, one not
                    for (var p : new ServerPlayer[]{a, b}) {
                        p.setHealth(p.getMaxHealth());
                        p.invulnerableTime = 0;
                    }
                    int wait = king.castFinaleNow(true);
                    h.assertTrue(king.casting() == GateBossRules.MEMENTO_MORI && king.chargingMemento(), "Memento Mori gathers");
                    h.assertTrue(wait >= 80, "with a long warning: " + wait);
                    var haven = king.markCentres().get(0);
                    a.teleportTo(haven.x, crown.getY(), haven.z);
                    b.teleportTo(crown.getX() + 3.5, crown.getY(), crown.getZ() + 3.5);
                    h.assertFalse(king.inMarks(a.getX(), a.getZ()), "the haven is safe ground");
                    h.assertTrue(king.inMarks(b.getX(), b.getZ()), "the rest of the Crown is not");
                    h.runAfterDelay(wait + 3, () -> {
                        h.assertTrue(a.getHealth() == a.getMaxHealth(), "the light held: " + a.getHealth());
                        // (Defense still softens it, as it does every Curse)
                        h.assertTrue(b.getHealth() < b.getMaxHealth() * .8, "outside it, a heavy share of life is gone: "
                                + b.getHealth() + "/" + b.getMaxHealth());
                        h.assertTrue(b.isAlive(), "but one Memento Mori alone leaves a full-health player standing");
                        done(h, a, b);
                    });
                });
            });
        });
    }
}
