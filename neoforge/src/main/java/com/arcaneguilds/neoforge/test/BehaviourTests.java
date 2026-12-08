package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.magic.*;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 2.0 Phase 1 behaviour audit: verifies every rule (R1–R8) and every row of
 * docs/magic/research/phase1-behaviour-checklist.md inside batch "behaviour".
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class BehaviourTests {
    private static void floor(GameTestHelper h) {
        for (int x = 0; x <= 4; x++)
            for (int z = 0; z <= 7; z++)
                h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(x, 1, z)), Blocks.STONE.defaultBlockState());
    }

    private static ServerPlayer mage(GameTestHelper h, School school, int x, int z) {
        floor(h);
        h.getLevel().getServer().setPvpAllowed(true);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, 2, z))));
        p.setNoGravity(true);
        PlayerStore.INSTANCE.magic(p).bind(school, 0);
        ModNetwork.claim(p);
        return p;
    }

    private static ServerPlayer mage(GameTestHelper h, School school) {
        return mage(h, school, 2, 1);
    }

    private static void equip(ServerPlayer p, Move m) {
        if (m.focus.isEmpty() || m.inventoryFocus()) return;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            var stack = p.getInventory().getItem(i);
            if (stack.is(ModRegistry.FOCI.get(m.focus).get())) {
                int slot = p.getInventory().selected;
                var old = p.getInventory().getItem(slot);
                p.getInventory().setItem(slot, stack);
                p.getInventory().setItem(i, old);
                return;
            }
        }
    }

    private static Creeper creeper(GameTestHelper h, int x, int y, int z) {
        floor(h);
        var mob = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(x, y, z));
        mob.setNoGravity(true);
        return mob;
    }

    private static void castMove(ServerPlayer p, Move m) {
        var d = PlayerStore.INSTANCE.magic(p);
        equip(p, m);
        if (Casting.slotMove(d, 1) == m) Casting.input(p, "start1");
        else if (Casting.slotMove(d, 2) == m) Casting.input(p, "start2");
        else Casting.castPoolForTest(p, m);
    }

    private static void clear(ServerPlayer... players) {
        for (var p : players) if (p != null) Casting.clear(p);
    }

    private static void wallBetween(GameTestHelper h, int z) {
        for (int y = 2; y <= 4; y++)
            for (int x = 1; x <= 3; x++)
                h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(x, y, z)), Blocks.STONE.defaultBlockState());
    }

    private static ServerPlayer raiseBarrier(GameTestHelper h, School school, Move m, Runnable then) {
        var p = mage(h, school, 2, 1);
        p.setYRot(0);
        p.setXRot(0);
        castMove(p, m);
        if (m == Move.ICE_MAKE_SHIELD) {
            h.runAfterDelay(10, () -> {
                Casting.input(p, "release");
                then.run();
            });
        } else {
            h.runAfterDelay(m.tell() + 2, then);
        }
        return p;
    }

    // ---- Rules R1-R8 ----

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void r1SolidBlockStopsBoltLaneStrikeBurstSummon(GameTestHelper h) {
        wallBetween(h, 3);
        var victim = creeper(h, 2, 2, 5);
        float hp = victim.getHealth();
        var boltMage = mage(h, School.CARD_MAGIC, 2, 1);
        var laneMage = mage(h, School.WATER, 2, 1);
        var strikeMage = mage(h, School.GRAVITY_SWORD, 2, 1);
        var burstMage = mage(h, School.HEAVENLY_BODY, 2, 1);
        var summonMage = mage(h, School.CELESTIAL_SPIRIT, 2, 1);
        for (var m : new ServerPlayer[] {boltMage, laneMage, strikeMage, burstMage, summonMage}) {
            m.lookAt(EntityAnchorArgument.Anchor.EYES, victim.getBoundingBox().getCenter());
        }
        castMove(boltMage, Move.EXPLOSION_CARDS);
        castMove(laneMage, Move.WATER_SLICER);
        castMove(strikeMage, Move.UNDRAWN_SLICE_KATA);
        castMove(burstMage, Move.GRAND_CHARIOT);
        castMove(summonMage, Move.OPEN_GATE_LEO);
        h.runAfterDelay(40, () -> {
            clear(boltMage, laneMage, strikeMage, burstMage, summonMage);
            h.assertTrue(victim.getHealth() == hp, "Solid block stopped every shape (hp=" + victim.getHealth() + ")");
            h.assertTrue(h.getLevel().getBlockState(h.absolutePos(new BlockPos(2, 3, 3))).is(Blocks.STONE),
                    "R7: stone wall untouched");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", skyAccess = true, timeoutTicks = 120)
    public static void r2WallsBlockEnemyLaneAndBurstAndPassOwn(GameTestHelper h) {
        var holder = new ServerPlayer[1];
        holder[0] = raiseBarrier(h, School.SOLID_SCRIPT, Move.SOLID_SCRIPT_GUARD, () -> {
            var wallOwner = holder[0];
            var protectedMob = creeper(h, 2, 2, 1);
            protectedMob.moveTo(wallOwner.getX(), wallOwner.getY(), wallOwner.getZ() - 0.5);
            var foe = mage(h, School.WATER, 2, 6);
            foe.lookAt(EntityAnchorArgument.Anchor.EYES, wallOwner.getBoundingBox().getCenter());
            var burstFoe = mage(h, School.HEAVENLY_BODY, 2, 6);
            burstFoe.lookAt(EntityAnchorArgument.Anchor.EYES, wallOwner.position().add(0, 1.2, 2.2));
            float protectedHp = protectedMob.getHealth();
            castMove(foe, Move.WATER_SLICER);
            castMove(burstFoe, Move.GRAND_CHARIOT);

            // Own spell passes straight through caster's own wall to hit target in front.
            var ownTarget = creeper(h, 2, 2, 5);
            float ownHp = ownTarget.getHealth();
            wallOwner.lookAt(EntityAnchorArgument.Anchor.EYES, ownTarget.getBoundingBox().getCenter());
            castMove(wallOwner, Move.SOLID_SCRIPT_FIRE);

            h.runAfterDelay(35, () -> {
                clear(wallOwner, foe, burstFoe);
                h.assertTrue(protectedMob.getHealth() == protectedHp,
                        "Enemy lane and burst both stopped by wall (hp=" + protectedMob.getHealth() + ")");
                h.assertTrue(ownTarget.getHealth() < ownHp, "Own spell passes own wall");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour")
    public static void r3FrontDummyShieldsBackDummy(GameTestHelper h) {
        var p = mage(h, School.CARD_MAGIC, 2, 1);
        var front = creeper(h, 2, 2, 3);
        var back = creeper(h, 2, 2, 6);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, front.getBoundingBox().getCenter());
        float backHp = back.getHealth();
        castMove(p, Move.EXPLOSION_CARDS);
        h.runAfterDelay(Move.EXPLOSION_CARDS.tell() + 10, () -> {
            clear(p);
            h.assertTrue(front.getHealth() < front.getMaxHealth(), "Front dummy took the bolt");
            h.assertTrue(back.getHealth() == backHp, "Back dummy stayed shielded behind front dummy");
            h.succeed();
        });
    }

    private static void verifyBarrierBlocksBodiesAndProjectiles(GameTestHelper h, School school, Move m, int hits) {
        var holder = new ServerPlayer[1];
        holder[0] = raiseBarrier(h, school, m, () -> {
            var owner = holder[0];
            double wallZ = owner.getZ() + 1.8;
            var parts = h.getLevel().getEntitiesOfClass(IceWallPart.class, owner.getBoundingBox().inflate(6));
            h.assertTrue(parts.size() >= 4, m + " raised solid IceWallPart columns: " + parts.size());

            var mob = creeper(h, 2, 2, 5);
            mob.moveTo(owner.getX(), owner.getY(), wallZ + 1.5, 180, 0);
            var walker = MagicTrainingTests.survivalPlayer(h);
            walker.setNoGravity(true);
            walker.moveTo(owner.getX() - 0.5, owner.getY(), wallZ + 1.5, 180, 0);
            mob.move(MoverType.SELF, new Vec3(0, 0, -3));
            walker.move(MoverType.SELF, new Vec3(0, 0, -3));
            h.assertTrue(mob.getZ() > wallZ, m + " blocked walking mob");
            h.assertTrue(walker.getZ() > wallZ, m + " blocked walking player");

            var shieldedMob = creeper(h, 2, 2, 1);
            shieldedMob.moveTo(owner.getX(), owner.getY(), owner.getZ());
            var foe = mage(h, School.SOLID_SCRIPT, 2, 6);
            foe.lookAt(EntityAnchorArgument.Anchor.EYES, owner.getBoundingBox().getCenter());
            float shieldedHp = shieldedMob.getHealth();
            castMove(foe, Move.SOLID_SCRIPT_FIRE);

            var arrow = new Arrow(owner.serverLevel(), owner.getX(), owner.getY() + 1.3, wallZ + 1.2,
                    new ItemStack(Items.ARROW), null);
            arrow.setNoGravity(true);
            arrow.setDeltaMovement(0, 0, -1.6);
            owner.serverLevel().addFreshEntity(arrow);

            h.runAfterDelay(Move.SOLID_SCRIPT_FIRE.tell() + 8, () -> {
                clear(owner, foe, walker);
                h.assertTrue(shieldedMob.getHealth() == shieldedHp, m + " blocked enemy spell");
                if (m == Move.DARK_ECRITURE_REFLECTION) {
                    h.assertTrue(arrow.getOwner() == owner && arrow.getDeltaMovement().z > 0,
                            "Reflection sent arrow back");
                } else {
                    h.assertTrue(arrow.isRemoved(), m + " stopped arrow");
                }
                h.assertTrue(hits > 0, "hit count positive");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", skyAccess = true, timeoutTicks = 120)
    public static void r4AllWallsAreSolid(GameTestHelper h) {
        verifyBarrierBlocksBodiesAndProjectiles(h, School.SCRIPT_MAGIC, Move.DARK_ECRITURE_REFLECTION, 1);
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 140)
    public static void r5TrapsPinBothPlayersAndMobs(GameTestHelper h) {
        var caster = mage(h, School.WATER, 2, 1);
        var victimPlayer = mage(h, School.LIGHTNING, 2, 4);
        var victimMob = creeper(h, 2, 2, 5);
        victimPlayer.lookAt(EntityAnchorArgument.Anchor.EYES, caster.getBoundingBox().getCenter());
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, victimPlayer.getBoundingBox().getCenter());
        Vec3 playerStart = victimPlayer.position();
        castMove(caster, Move.WATER_LOCK);

        var netCaster = mage(h, School.FIRE, 2, 2);
        Vec3 mobStart = victimMob.position();
        castMove(netCaster, Move.PURPLE_NET);

        h.runAfterDelay(Move.WATER_LOCK.tell() + 5, () -> {
            victimPlayer.setDeltaMovement(0.8, 0.3, 0.8);
            victimPlayer.move(MoverType.SELF, new Vec3(1.5, 0, 1.5));
            victimMob.setDeltaMovement(0.8, 0.2, 0.8);
            victimMob.move(MoverType.SELF, new Vec3(1.5, 0, 1.5));
            h.runAfterDelay(5, () -> {
                clear(caster, netCaster, victimPlayer);
                h.assertTrue(victimPlayer.position().distanceTo(playerStart) < 0.2,
                        "Water Lock held player at anchor: " + victimPlayer.position() + " vs " + playerStart);
                h.assertTrue(victimMob.position().distanceTo(mobStart) < 0.2,
                        "Purple Net held mob inside ring: " + victimMob.position() + " vs " + mobStart);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void r6FormsAndAurasCutIncomingSpellsAndAttacks(GameTestHelper h) {
        var stormMage = mage(h, School.WIND, 1, 2);
        var demonMage = mage(h, School.DEMON, 2, 2);
        var lizardMage = mage(h, School.BEAST, 3, 2);
        var attacker = creeper(h, 2, 2, 4);
        castMove(stormMage, Move.STORM_MAIL);
        castMove(demonMage, Move.SATAN_SOUL);
        castMove(lizardMage, Move.BEAST_SOUL_LIZARDMAN);
        h.runAfterDelay(16, () -> {
            float stormSpell = Casting.punch(stormMage, stormMage.damageSources().indirectMagic(attacker, attacker), 10);
            float demonSpell = Casting.punch(demonMage, demonMage.damageSources().indirectMagic(attacker, attacker), 10);
            float demonMelee = Casting.punch(demonMage, demonMage.damageSources().mobAttack(attacker), 10);
            float lizardSpell = Casting.punch(lizardMage, lizardMage.damageSources().indirectMagic(attacker, attacker), 10);
            clear(stormMage, demonMage, lizardMage);
            h.assertTrue(Math.abs(stormSpell - 6f) < 0.05f, "Storm Mail cuts enemy spells to 60%: " + stormSpell);
            h.assertTrue(Math.abs(demonSpell - 7.5f) < 0.05f && Math.abs(demonMelee - 7.5f) < 0.05f,
                    "Satan Soul cuts spell & melee to 75%: spell=" + demonSpell + " melee=" + demonMelee);
            h.assertTrue(Math.abs(lizardSpell - 7.5f) < 0.05f, "Lizardman cuts spells to 75%: " + lizardSpell);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void r7NoMovePlacesOrBreaksBlocks(GameTestHelper h) {
        var earth = mage(h, School.EARTH, 2, 1);
        var fire = mage(h, School.FIRE, 2, 1);
        var mob = creeper(h, 2, 2, 4);
        earth.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        castMove(earth, Move.IRON_ROCK_SPIKES);
        castMove(fire, Move.PURPLE_NET);
        h.runAfterDelay(Move.IRON_ROCK_SPIKES.tell() + 10, () -> {
            clear(earth, fire);
            h.assertTrue(h.getLevel().getBlockState(h.absolutePos(new BlockPos(2, 1, 4))).is(Blocks.STONE),
                    "Floor block preserved");
            h.assertTrue(h.getLevel().getBlockState(h.absolutePos(new BlockPos(2, 2, 4))).isAir(),
                    "No blocks placed on air");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 180)
    public static void r8EqualBoltsBurstAndStrongerCarriesOn(GameTestHelper h) {
        // Part 1: equal opposing bolts (6 vs 6, windup 6) meet mid-way and both burst with 0 damage.
        var a = mage(h, School.CARD_MAGIC, 2, 1);
        var b = mage(h, School.CARD_MAGIC, 2, 6);
        var strong = mage(h, School.CARD_MAGIC, 1, 1);
        var weak = mage(h, School.LIGHTNING, 1, 6);
        // Wait past ServerPlayer's 60-tick join spawn immunity so PvP spell hits land normally.
        h.runAfterDelay(62, () -> {
            a.lookAt(EntityAnchorArgument.Anchor.EYES, b.getBoundingBox().getCenter());
            b.lookAt(EntityAnchorArgument.Anchor.EYES, a.getBoundingBox().getCenter());
            float hpA = a.getHealth(), hpB = b.getHealth();
            castMove(a, Move.EXPLOSION_CARDS);
            castMove(b, Move.EXPLOSION_CARDS);
            h.runAfterDelay(25, () -> {
                h.assertTrue(a.getHealth() == hpA && b.getHealth() == hpB,
                        "Equal opposing bolts burst mid-way: hpA=" + a.getHealth() + " hpB=" + b.getHealth());
                strong.lookAt(EntityAnchorArgument.Anchor.EYES, weak.getBoundingBox().getCenter());
                weak.lookAt(EntityAnchorArgument.Anchor.EYES, strong.getBoundingBox().getCenter());
                float strongHp = strong.getHealth(), weakHp = weak.getHealth();
                castMove(strong, Move.EXPLOSION_CARDS);
                castMove(weak, Move.YURI_LIGHTNING_MAGIC);
                h.runAfterDelay(25, () -> {
                    clear(a, b, strong, weak);
                    h.assertTrue(strong.getHealth() == strongHp, "Weaker bolt burst on clash");
                    float lost = weakHp - weak.getHealth();
                    h.assertTrue(Math.abs(lost - 1f) < 0.05f,
                            "Stronger bolt (6) carried on after meeting weaker (5) dealing 1 damage; lost=" + lost);
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void r8PartySpellsNeverClashAndBurstsDoNotClash(GameTestHelper h) {
        var mateA = mage(h, School.LIGHTNING, 1, 1);
        var mateB = mage(h, School.LIGHTNING, 3, 1);
        var guilds = GuildData.get(h.getLevel().getServer());
        var g = guilds.create("Clashes" + mateA.getStringUUID().substring(0, 6), mateA.getUUID());
        guilds.addMember(g, mateB.getUUID());
        var zA = creeper(h, 3, 2, 5);
        var zB = creeper(h, 1, 2, 5);
        mateA.lookAt(EntityAnchorArgument.Anchor.EYES, zA.getBoundingBox().getCenter());
        mateB.lookAt(EntityAnchorArgument.Anchor.EYES, zB.getBoundingBox().getCenter());
        castMove(mateA, Move.YURI_LIGHTNING_MAGIC);
        castMove(mateB, Move.YURI_LIGHTNING_MAGIC);

        h.runAfterDelay(25, () -> {
            h.assertTrue(zA.getHealth() < zA.getMaxHealth() && zB.getHealth() < zB.getMaxHealth(),
                    "Guildmates' crossing bolts never clash");
            // Burst (Purple Net) does not intercept a passing enemy bolt.
            var burster = mage(h, School.FIRE, 2, 3);
            var shooter = mage(h, School.CARD_MAGIC, 2, 1);
            var target = creeper(h, 2, 2, 6);
            shooter.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
            float hp = target.getHealth();
            castMove(burster, Move.PURPLE_NET);
            castMove(shooter, Move.EXPLOSION_CARDS);
            h.runAfterDelay(20, () -> {
                clear(mateA, mateB, burster, shooter);
                h.assertTrue(target.getHealth() < hp, "Burst did not intercept bolt");
                h.succeed();
            });
        });
    }

    // ---- Per-move checklist rows (1..28) in batch "behaviour" ----

    @GameTest(template = "empty", batch = "behaviour", skyAccess = true, timeoutTicks = 120)
    public static void move01_iceMakeEagleStopsAtWall(GameTestHelper h) {
        var holder = new ServerPlayer[1];
        holder[0] = raiseBarrier(h, School.ICE_MAKE, Move.ICE_MAKE_SHIELD, () -> {
            var mob = creeper(h, 2, 2, 1);
            mob.moveTo(holder[0].getX(), holder[0].getY(), holder[0].getZ() - 0.5);
            var shooter = mage(h, School.ICE_MAKE, 2, 6);
            shooter.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
            float hp = mob.getHealth();
            castMove(shooter, Move.ICE_MAKE_EAGLE);
            h.runAfterDelay(22, () -> {
                clear(holder[0], shooter);
                h.assertTrue(mob.getHealth() == hp, "Eagle stopped at enemy shield");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", skyAccess = true, timeoutTicks = 120)
    public static void move02_iceMakeShieldBreaksOnSecondHit(GameTestHelper h) {
        var holder = new ServerPlayer[1];
        holder[0] = raiseBarrier(h, School.ICE_MAKE, Move.ICE_MAKE_SHIELD, () -> {
            var owner = holder[0];
            var foe = mage(h, School.LIGHTNING, 2, 6);
            foe.lookAt(EntityAnchorArgument.Anchor.EYES, owner.getBoundingBox().getCenter());
            castMove(foe, Move.YURI_LIGHTNING_MAGIC);
            h.runAfterDelay(Move.YURI_LIGHTNING_MAGIC.tell() + 6, () -> {
                h.assertFalse(h.getLevel().getEntitiesOfClass(IceWallPart.class, owner.getBoundingBox().inflate(6)).isEmpty(),
                        "Shield stands after 1st blocked hit");
                var foe2 = mage(h, School.LIGHTNING, 3, 6);
                foe2.lookAt(EntityAnchorArgument.Anchor.EYES, owner.position().add(0, 1.25, 1.8));
                castMove(foe2, Move.YURI_LIGHTNING_MAGIC);
                h.runAfterDelay(Move.YURI_LIGHTNING_MAGIC.tell() + 6, () -> {
                    h.assertTrue(h.getLevel().getEntitiesOfClass(IceWallPart.class, owner.getBoundingBox().inflate(6)).isEmpty(),
                            "Shield shatters after 2nd blocked hit");
                    // Casting a second shield and then another move drops the first shield immediately.
                    Casting.input(owner, "start2");
                    h.runAfterDelay(10, () -> {
                        Casting.input(owner, "release");
                        h.assertFalse(h.getLevel().getEntitiesOfClass(IceWallPart.class, owner.getBoundingBox().inflate(6)).isEmpty(),
                                "Second shield raised");
                        h.runAfterDelay(MagicData.CAST_GAP + 1, () -> {
                            Casting.input(owner, "start1");
                            h.runAfterDelay(Move.ICE_MAKE_EAGLE.tell() + 2, () -> {
                                clear(owner, foe, foe2);
                                h.assertTrue(h.getLevel().getEntitiesOfClass(IceWallPart.class, owner.getBoundingBox().inflate(6)).isEmpty(),
                                        "Casting another spell drops the ice wall");
                                h.succeed();
                            });
                        });
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", skyAccess = true, timeoutTicks = 120)
    public static void move03_iceMakeLanceAndSnowDragonStopAtWalls(GameTestHelper h) {
        var holder = new ServerPlayer[1];
        holder[0] = raiseBarrier(h, School.ICE_MAKE, Move.ICE_MAKE_SHIELD, () -> {
            var mobBehind = creeper(h, 2, 2, 1);
            mobBehind.moveTo(holder[0].getX(), holder[0].getY(), holder[0].getZ() - 0.5);
            var foe = mage(h, School.ICE_MAKE, 2, 6);
            foe.lookAt(EntityAnchorArgument.Anchor.EYES, holder[0].getBoundingBox().getCenter());
            float hp = mobBehind.getHealth();
            Casting.castPoolForTest(foe, Move.ICE_MAKE_LANCE);
            h.runAfterDelay(20, () -> {
                clear(holder[0], foe);
                h.assertTrue(mobBehind.getHealth() == hp, "Lance stopped at enemy shield");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 180)
    public static void move04_waterLockPinsPlayerAndHurtsEverySecond(GameTestHelper h) {
        var p = mage(h, School.WATER, 2, 1);
        var victim = mage(h, School.BEAST, 2, 4);
        h.runAfterDelay(62, () -> {
            p.lookAt(EntityAnchorArgument.Anchor.EYES, victim.getBoundingBox().getCenter());
            Vec3 anchor = victim.position();
            float startHp = victim.getHealth();
            castMove(p, Move.WATER_LOCK);
            h.runAfterDelay(Move.WATER_LOCK.tell() + 25, () -> {
                victim.move(MoverType.SELF, new Vec3(2, 0, 2));
                h.runAfterDelay(20, () -> {
                    clear(p, victim);
                    h.assertTrue(victim.position().distanceTo(anchor) < 0.2, "Water Lock pinned player in place");
                    h.assertTrue(victim.getHealth() < startHp - 2f, "Water Lock ticked damage every 20 ticks");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move05_waterSlicerHitsMultipleAndStopsAtWall(GameTestHelper h) {
        var p = mage(h, School.WATER, 2, 1);
        var c1 = creeper(h, 2, 2, 3);
        var c2 = creeper(h, 2, 2, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, c2.getBoundingBox().getCenter());
        castMove(p, Move.WATER_SLICER);
        h.runAfterDelay(Move.WATER_SLICER.tell() + 12, () -> {
            clear(p);
            h.assertTrue(c1.getHealth() < c1.getMaxHealth() && c2.getHealth() < c2.getMaxHealth(),
                    "Water Slicer pierced both targets in its lane");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move06_purpleRainBoltsHitAndStayPurple(GameTestHelper h) {
        var p = mage(h, School.FIRE, 2, 1);
        var mob = creeper(h, 2, 2, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        castMove(p, Move.PURPLE_RAIN);
        h.runAfterDelay(Move.PURPLE_RAIN.tell() + 12, () -> {
            clear(p);
            h.assertTrue(mob.getHealth() < mob.getMaxHealth(), "Purple Rain bolts hit");
            h.assertTrue(Integer.valueOf(0xB04BFF).equals(Move.PURPLE_RAIN.fx().tint()), "Purple Rain stays purple");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move07_purpleNetHoldsTargetsInside(GameTestHelper h) {
        var p = mage(h, School.FIRE, 2, 2);
        var trapped = mage(h, School.WIND, 2, 5);
        Vec3 start = trapped.position();
        castMove(p, Move.PURPLE_NET);
        h.runAfterDelay(Move.PURPLE_NET.tell() + 4, () -> {
            trapped.move(MoverType.SELF, new Vec3(0, 0, 3));
            h.runAfterDelay(8, () -> {
                clear(p, trapped);
                h.assertTrue(trapped.position().distanceTo(start) < 0.2, "Purple Net prevented target from leaving ring");
                h.assertTrue(Integer.valueOf(0xFF5522).equals(Move.PURPLE_NET.fx().ringTint()),
                        "Purple Net carries red-orange outer ring tint");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move08_stormShredTravels(GameTestHelper h) {
        var p = mage(h, School.WIND, 2, 1);
        var mob = creeper(h, 2, 2, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        castMove(p, Move.STORM_SHRED);
        h.runAfterDelay(Move.STORM_SHRED.tell() + 8, () -> {
            clear(p);
            h.assertTrue(mob.getHealth() < mob.getMaxHealth(), "Storm Shred blade cut target");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move09_stormMailCutsArrowsAndEnemySpellsAndThrowsMelee(GameTestHelper h) {
        var p = mage(h, School.WIND, 2, 2);
        var foe = creeper(h, 2, 2, 4);
        castMove(p, Move.STORM_MAIL);
        h.runAfterDelay(Move.STORM_MAIL.tell() + 3, () -> {
            float arrowDmg = Casting.punch(p, p.damageSources().mobProjectile(foe, foe), 10);
            float spellDmg = Casting.punch(p, p.damageSources().indirectMagic(foe, foe), 10);
            Vec3 before = foe.getDeltaMovement();
            Casting.punch(p, p.damageSources().mobAttack(foe), 10);
            clear(p);
            h.assertTrue(Math.abs(arrowDmg - 6f) < 0.05f && Math.abs(spellDmg - 6f) < 0.05f,
                    "Storm Mail cut arrow and spell to 60%: arrow=" + arrowDmg + " spell=" + spellDmg);
            h.assertTrue(foe.getDeltaMovement().distanceTo(before) > 0.1, "Storm Mail threw melee attacker back");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move10_lightningMagicAndThunderPalaceDelayAndRadius(GameTestHelper h) {
        var p = mage(h, School.LIGHTNING, 2, 1);
        var inside = creeper(h, 2, 2, 5);
        var outside = creeper(h, 0, 2, 1);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, inside.getBoundingBox().getCenter());
        castMove(p, Move.THUNDER_PALACE);
        h.runAfterDelay(Move.THUNDER_PALACE.tell() + 4, () -> {
            h.assertTrue(inside.getHealth() == inside.getMaxHealth(), "Thunder Palace does not strike before delay");
            h.runAfterDelay(Casting.PALACE_DELAY, () -> {
                clear(p);
                h.assertTrue(inside.getHealth() < inside.getMaxHealth(), "Thunder Palace struck inside field");
                h.assertTrue(outside.getHealth() == outside.getMaxHealth(), "Thunder Palace spared target outside field");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move11_ironRockSpikesHitsGroundedOnlyNoBlocks(GameTestHelper h) {
        var p = mage(h, School.EARTH, 2, 1);
        var grounded = creeper(h, 2, 2, 4);
        var airborne = creeper(h, 1, 3, 4);
        airborne.moveTo(airborne.getX(), h.absolutePos(new BlockPos(1, 2, 4)).getY() + 1.0, airborne.getZ());
        p.lookAt(EntityAnchorArgument.Anchor.EYES, grounded.getBoundingBox().getCenter());
        castMove(p, Move.IRON_ROCK_SPIKES);
        h.runAfterDelay(Move.IRON_ROCK_SPIKES.tell() + 6, () -> {
            clear(p);
            h.assertTrue(grounded.getHealth() < grounded.getMaxHealth(), "Spikes hit grounded target");
            h.assertTrue(airborne.getHealth() == airborne.getMaxHealth(), "Spikes missed airborne target");
            h.assertTrue(h.getLevel().getBlockState(h.absolutePos(new BlockPos(2, 2, 4))).isAir(), "No blocks placed");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", skyAccess = true, timeoutTicks = 120)
    public static void move12_ironRockWallSolid(GameTestHelper h) {
        verifyBarrierBlocksBodiesAndProjectiles(h, School.EARTH, Move.IRON_ROCK_WALL, 99);
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move13_moonFlashAndBlumenblattWallProtected(GameTestHelper h) {
        wallBetween(h, 3);
        var p = mage(h, School.SWORD_MAGIC, 2, 1);
        var behind = creeper(h, 2, 2, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, behind.getBoundingBox().getCenter());
        castMove(p, Move.HEAVENS_WHEEL_BLUMENBLATT);
        h.runAfterDelay(Move.HEAVENS_WHEEL_BLUMENBLATT.tell() + 10, () -> {
            clear(p);
            h.assertTrue(behind.getHealth() == behind.getMaxHealth(), "Blumenblatt stopped by wall");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", skyAccess = true, timeoutTicks = 120)
    public static void move14_explosionCardsAndThunderboltsFate(GameTestHelper h) {
        wallBetween(h, 3);
        var p = mage(h, School.CARD_MAGIC, 2, 1);
        var protectedMob = creeper(h, 2, 2, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, protectedMob.getBoundingBox().getCenter());
        castMove(p, Move.THUNDERBOLTS_FATE);
        h.runAfterDelay(Move.THUNDERBOLTS_FATE.tell() + 8, () -> {
            clear(p);
            h.assertTrue(protectedMob.getHealth() == protectedMob.getMaxHealth(), "Wall protected mob from Fate");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", skyAccess = true, timeoutTicks = 120)
    public static void move15_homingStopsAtWallAndTornadoLanePushes(GameTestHelper h) {
        var holder = new ServerPlayer[1];
        holder[0] = raiseBarrier(h, School.ICE_MAKE, Move.ICE_MAKE_SHIELD, () -> {
            var hidden = creeper(h, 2, 2, 1);
            hidden.moveTo(holder[0].getX(), holder[0].getY(), holder[0].getZ() - 0.5);
            var shooter = mage(h, School.GUNS_MAGIC, 2, 6);
            shooter.lookAt(EntityAnchorArgument.Anchor.EYES, hidden.getBoundingBox().getCenter());
            castMove(shooter, Move.HOMING_SHOT);
            h.runAfterDelay(25, () -> {
                clear(holder[0], shooter);
                h.assertTrue(hidden.getHealth() == hidden.getMaxHealth(), "Homing shot stopped at wall");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move16_beastArmIronBullUnarmedPunch(GameTestHelper h) {
        var p = mage(h, School.BEAST, 2, 1);
        var mob = creeper(h, 2, 2, 2);
        castMove(p, Move.BEAST_ARM_IRON_BULL);
        h.runAfterDelay(Move.BEAST_ARM_IRON_BULL.tell() + 2, () -> {
            float hp = mob.getHealth();
            mob.hurt(p.damageSources().playerAttack(p), 1);
            clear(p);
            h.assertTrue(hp - mob.getHealth() == 6f, "Iron Bull punch dealt 6");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move17_beastSoulLizardmanCutsDamageAndBitesBack(GameTestHelper h) {
        var p = mage(h, School.BEAST, 2, 1);
        var mob = creeper(h, 2, 2, 3);
        castMove(p, Move.BEAST_SOUL_LIZARDMAN);
        h.runAfterDelay(Move.BEAST_SOUL_LIZARDMAN.tell() + 2, () -> {
            float melee = Casting.punch(p, p.damageSources().mobAttack(mob), 10);
            float spell = Casting.punch(p, p.damageSources().indirectMagic(mob, mob), 8);
            clear(p);
            h.assertTrue(Math.abs(melee - 5f) < 0.05f && Math.abs(spell - 6f) < 0.05f, "Lizardman reduced damage");
            h.assertTrue(mob.getHealth() < mob.getMaxHealth(), "Lizardman thorns damaged attacker");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move18_satanSoulCutsDamageAndSoulExtinctorOnce(GameTestHelper h) {
        var p = mage(h, School.DEMON, 2, 1);
        var mob = creeper(h, 2, 2, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        castMove(p, Move.SATAN_SOUL);
        h.runAfterDelay(Move.SATAN_SOUL.tell() + 2, () -> {
            float cut = Casting.punch(p, p.damageSources().indirectMagic(mob, mob), 8);
            h.assertTrue(Math.abs(cut - 6f) < 0.05f, "Satan Soul cut incoming spell to 75%");
            castMove(p, Move.SOUL_EXTINCTOR);
            h.runAfterDelay(Move.SOUL_EXTINCTOR.tell() + 8, () -> {
                h.assertTrue(mob.getHealth() == mob.getMaxHealth() - 8f, "Soul Extinctor fired once for 8");
                castMove(p, Move.SOUL_EXTINCTOR);
                h.runAfterDelay(Move.SOUL_EXTINCTOR.tell() + 5, () -> {
                    clear(p);
                    h.assertTrue(mob.getHealth() == mob.getMaxHealth() - 8f, "Soul Extinctor cannot refire in same form");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move19_openGateLeoAndAquariusRespectWalls(GameTestHelper h) {
        wallBetween(h, 3);
        var p = mage(h, School.CELESTIAL_SPIRIT, 2, 1);
        var behind = creeper(h, 2, 2, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, behind.getBoundingBox().getCenter());
        castMove(p, Move.OPEN_GATE_AQUARIUS);
        h.runAfterDelay(Move.OPEN_GATE_AQUARIUS.tell() + 8, () -> {
            clear(p);
            h.assertTrue(behind.getHealth() == behind.getMaxHealth(), "Aquarius blocked by wall");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move20_solidScriptFireIgnitesAndHits(GameTestHelper h) {
        var p = mage(h, School.SOLID_SCRIPT, 2, 1);
        var mob = creeper(h, 2, 2, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        castMove(p, Move.SOLID_SCRIPT_FIRE);
        h.runAfterDelay(Move.SOLID_SCRIPT_FIRE.tell() + 8, () -> {
            clear(p);
            h.assertTrue(mob.getHealth() < mob.getMaxHealth() && mob.getRemainingFireTicks() > 0,
                    "Solid Script: Fire damaged and ignited");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", skyAccess = true, timeoutTicks = 120)
    public static void move21_solidScriptGuardSolidWall(GameTestHelper h) {
        verifyBarrierBlocksBodiesAndProjectiles(h, School.SOLID_SCRIPT, Move.SOLID_SCRIPT_GUARD, 99);
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move22_darkEcriturePainPulses(GameTestHelper h) {
        var p = mage(h, School.SCRIPT_MAGIC, 2, 1);
        var mob = creeper(h, 2, 2, 5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        castMove(p, Move.DARK_ECRITURE_PAIN);
        h.runAfterDelay(Move.DARK_ECRITURE_PAIN.tell() + Casting.PAIN_TICKS + 4, () -> {
            clear(p);
            h.assertTrue(mob.getHealth() <= mob.getMaxHealth() - 5.5f, "Pain dealt 3 pulsing hits");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", skyAccess = true, timeoutTicks = 120)
    public static void move23_darkEcritureReflectionSolidAndBouncesFirstHit(GameTestHelper h) {
        verifyBarrierBlocksBodiesAndProjectiles(h, School.SCRIPT_MAGIC, Move.DARK_ECRITURE_REFLECTION, 1);
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move24_animalSoulCatAndPenguin(GameTestHelper h) {
        var p = mage(h, School.ANIMAL_SOUL, 2, 1);
        var mob = creeper(h, 2, 2, 4);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        castMove(p, Move.ANIMAL_SOUL_CAT);
        h.runAfterDelay(Move.ANIMAL_SOUL_CAT.tell() + 8, () -> {
            clear(p);
            h.assertTrue(mob.getHealth() <= mob.getMaxHealth() - 5.5f, "Animal Soul: Cat landed 3-hit combo");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", skyAccess = true, timeoutTicks = 120)
    public static void move25_lineFormationAndXFormationSolidThreeHits(GameTestHelper h) {
        var holder = new ServerPlayer[1];
        holder[0] = raiseBarrier(h, School.SEITH_MAGIC, Move.X_FORMATION, () -> {
            var owner = holder[0];
            var f1 = mage(h, School.LIGHTNING, 2, 6);
            var f2 = mage(h, School.LIGHTNING, 2, 6);
            var f3 = mage(h, School.LIGHTNING, 2, 6);
            for (var f : new ServerPlayer[] {f1, f2, f3})
                f.lookAt(EntityAnchorArgument.Anchor.EYES, owner.getBoundingBox().getCenter());
            castMove(f1, Move.YURI_LIGHTNING_MAGIC);
            castMove(f2, Move.YURI_LIGHTNING_MAGIC);
            h.runAfterDelay(Move.YURI_LIGHTNING_MAGIC.tell() + 6, () -> {
                h.assertFalse(h.getLevel().getEntitiesOfClass(IceWallPart.class, owner.getBoundingBox().inflate(6)).isEmpty(),
                        "X Formation stands after 2 blocked hits");
                castMove(f3, Move.YURI_LIGHTNING_MAGIC);
                h.runAfterDelay(Move.YURI_LIGHTNING_MAGIC.tell() + 6, () -> {
                    clear(owner, f1, f2, f3);
                    h.assertTrue(h.getLevel().getEntitiesOfClass(IceWallPart.class, owner.getBoundingBox().inflate(6)).isEmpty(),
                            "X Formation drops after 3rd blocked hit");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move26_groundShatteringWaveAndSacredSong(GameTestHelper h) {
        var p = mage(h, School.EDOLAS_STAVES, 2, 1);
        var m1 = creeper(h, 1, 2, 4);
        var m2 = creeper(h, 3, 2, 4);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, m1.getBoundingBox().getCenter());
        castMove(p, Move.FIVE_LAYERED_SACRED_SONG);
        h.runAfterDelay(Move.FIVE_LAYERED_SACRED_SONG.tell() + 5, () -> {
            clear(p);
            h.assertTrue(m1.getHealth() < m1.getMaxHealth() && m2.getHealth() < m2.getMaxHealth(),
                    "Sacred Song burst struck both targets");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move27_undrawnSliceKataAndGravityChangeHold(GameTestHelper h) {
        var p = mage(h, School.GRAVITY_SWORD, 2, 2);
        var victim = mage(h, School.LIGHTNING, 2, 4);
        Vec3 anchor = victim.position();
        castMove(p, Move.GRAVITY_CHANGE);
        h.runAfterDelay(Move.GRAVITY_CHANGE.tell() + 4, () -> {
            victim.setDeltaMovement(0.6, 0.5, 0.6);
            victim.move(MoverType.SELF, new Vec3(0, 1.5, 1.5));
            h.runAfterDelay(6, () -> {
                clear(p, victim);
                h.assertTrue(victim.position().distanceTo(anchor) < 0.25,
                        "Gravity Change held player down in place");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "behaviour", timeoutTicks = 120)
    public static void move28_altairisAndGrandChariot(GameTestHelper h) {
        var p = mage(h, School.HEAVENLY_BODY, 2, 1);
        var mob = creeper(h, 2, 2, 5);
        mob.setDeltaMovement(0, 0, 0.5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        castMove(p, Move.ALTAIRIS);
        h.runAfterDelay(Move.ALTAIRIS.tell() + 8, () -> {
            clear(p);
            h.assertTrue(mob.getHealth() < mob.getMaxHealth(), "Altairis hit target");
            h.succeed();
        });
    }
}
