package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;

import com.arcaneguilds.magic.*;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.registry.ModRegistry;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class LedgerTests {
    private static ServerPlayer mage(GameTestHelper h, School s) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
        p.setNoGravity(true);
        PlayerStore.INSTANCE.magic(p).bind(s, 0);
        ModNetwork.claim(p);
        return p;
    }

    // The wide ice wall is 3.2 blocks across: stand in the middle of the 5-wide test floor so it
    // clears the test's barrier walls.
    private static void centre(GameTestHelper h, ServerPlayer p) {
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 1))));
    }

    private static MoveDef def(String id) {
        return MagicKits.def(id);
    }

    private static <T extends net.minecraft.world.entity.LivingEntity> T tank(T e, float hp) {
        var attr = e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (attr != null) attr.setBaseValue(hp);
        e.setHealth(hp);
        return e;
    }

    private static void equip(ServerPlayer p, MoveDef m) {
        com.arcaneguilds.magic.SpellPlaytest.equipFocus(p, m);
    }

    private static void attack(GameTestHelper h, School school, MoveDef m) {
        var p = mage(h, school);
        equip(p, m);
        String id = m.id();
        int z = id.equals("arcaneguilds:heavens_wheel_blumenblatt") ? 5
                : (id.equals("arcaneguilds:purple_net")
                        || id.equals("arcaneguilds:animal_soul_penguin")
                        || id.equals("arcaneguilds:gravity_change")) ? 3 : 6;
        var target = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, z));
        target.setNoGravity(true);
        var feet = target.blockPosition();
        h.getLevel().setBlockAndUpdate(feet.below(), Blocks.STONE.defaultBlockState());
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        float hp = target.getHealth(), casterHp = p.getHealth();
        // Step 1.2: each move has its own key (slot 1 = Z, slot 2 = X).
        var d0 = PlayerStore.INSTANCE.magic(p);
        String start = m.equals(Casting.slotDef(d0, 2))
                        && !m.equals(Casting.slotDef(d0, 1))
                ? "start2"
                : "start1";
        long cast = p.server.overworld().getGameTime();
        Casting.input(p, start);
        Casting.input(p, start);
        h.assertTrue(PlayerStore.INSTANCE.magic(p).mana() == 100, "No charge during tell");
        int extra = id.equals("arcaneguilds:thunder_palace") ? Casting.PALACE_DELAY
                : id.equals("arcaneguilds:grand_chariot") ? Casting.CHARIOT_DELAY
                : id.equals("arcaneguilds:animal_soul_penguin") ? Casting.PENGUIN_DELAY : 0;
        h.runAfterDelay(
                m.windupTicks() + 13 + extra,
                () -> {
                    h.assertTrue(
                            target.getHealth() < hp,
                            id
                                    + " missed; mana "
                                    + PlayerStore.INSTANCE.magic(p).mana()
                                    + ", source "
                                    + p.position()
                                    + ", target "
                                    + target.position());
                    var d = PlayerStore.INSTANCE.magic(p);
                    h.assertTrue(
                            d.mana() == 100 - m.cost()
                                    && d.readyAt(m) >= cast + m.windupTicks() + m.scaledCooldown(),
                            id + " must pay once and start its own cooldown");
                    h.assertTrue(
                            h.getLevel().getBlockState(feet.below()).is(Blocks.STONE),
                            "Floor preserved");
                    // Evan (Dec 10): no spell hurts its own caster, except Aquarius's splash (self_damage)
                    // until the move reaches Level 5.
                    h.assertTrue(m.behavior().num("self_damage", 0) > 0 || p.getHealth() >= casterHp,
                            id + " hurt its own caster: " + casterHp + " -> " + p.getHealth());
                    h.succeed();
                });
    }

    // skyAccess: the wall's top (2.3 above the feet) would hit the test's barrier ceiling.
    @GameTest(template = "empty", batch = "guard", skyAccess = true)
    public static void shieldInterceptsTwoArrows(GameTestHelper h) {
        var p = mage(h, School.ICE_MAKE);
        centre(h, p);
        p.setYRot(0);
        p.setXRot(0);
        Casting.input(p, "start2");
        h.runAfterDelay(
                10,
                () -> {
                    Casting.input(p, "release");
                    var d = PlayerStore.INSTANCE.magic(p);
                    h.assertTrue(d.mana() == 100 - def("arcaneguilds:ice_make_shield").cost(),
                            "Guard commits once on release");
                    var a = p.position().add(1.4, 1.05, 3.2);
                    var bolts = new java.util.ArrayList<Arrow>();
                    for (int i = 0; i < 2; i++) {
                        var bolt =
                                new Arrow(
                                        p.serverLevel(),
                                        a.x,
                                        a.y,
                                        a.z,
                                        new ItemStack(Items.ARROW),
                                        null);
                        bolt.setNoGravity(true);
                        bolt.setDeltaMovement(0, 0, -1.8);
                        p.serverLevel().addFreshEntity(bolt);
                        bolts.add(bolt);
                    }
                    h.runAfterDelay(
                            4,
                            () -> {
                                h.assertTrue(
                                        bolts.stream().allMatch(Arrow::isRemoved),
                                        "Wide shield catches both real arrows");
                                h.succeed();
                            });
                });
    }

    @GameTest(template = "empty")
    public static void magicHitsMobsButNotNpcsOrPets(GameTestHelper h) {
        var p = mage(h, School.FIRE);
        var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 2, 3));
        var wolf = h.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(2, 2, 3));
        var golem = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 2, 3));
        var creeper = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 4));
        var villager = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(2, 2, 4));
        var stand = h.spawn(EntityType.ARMOR_STAND, new BlockPos(3, 2, 4));
        var pet = h.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(1, 2, 5));
        pet.tame(p);
        h.assertTrue(Casting.enemy(p, cow), "Passive mobs can be hit");
        h.assertTrue(Casting.enemy(p, wolf), "Neutral mobs can be hit");
        h.assertTrue(Casting.enemy(p, golem), "Golems can be hit");
        h.assertTrue(Casting.enemy(p, creeper), "Hostile mobs can be hit");
        h.assertFalse(Casting.enemy(p, villager), "Villagers (quest actors) are never hit");
        h.assertFalse(Casting.enemy(p, stand), "Armor stands are never hit");
        h.assertFalse(Casting.enemy(p, pet), "Your own pet is never hit");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "forms")
    public static void beastPunchesWhileFormHolds(GameTestHelper h) {
        var p = mage(h, School.BEAST);
        var mob = tank(h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 2)), 500f);
        float hp = mob.getHealth();
        Casting.input(p, "start");
        h.runAfterDelay(
                12,
                () -> {
                    h.assertTrue(mob.getHealth() == hp, "Morphing alone cannot damage a foe");
                    mob.hurt(p.damageSources().playerAttack(p), 1);
                    h.assertTrue(hp - mob.getHealth() == 120, "Unarmed Beast punch hits for 12 * 10 vs mob");
                    mob.invulnerableTime = 0;
                    mob.hurt(p.damageSources().playerAttack(p), .5f);
                    h.assertTrue(hp - mob.getHealth() == 180, "A half-charged iron punch hits for 60");
                    Casting.input(p, "exit");
                    mob.invulnerableTime = 0;
                    mob.hurt(p.damageSources().playerAttack(p), 1);
                    h.assertTrue(hp - mob.getHealth() == 200, "X lets the form go: mage bare-hand hits mob for 20");
                    h.succeed();
                });
    }

    // Step 1.7: death, logout and dimension change all call Casting.clear, which must leave
    // nothing of the mage's casts behind (one CasterState per mage, dropped whole).
    @GameTest(template = "empty", batch = "forms")
    public static void clearDropsEveryCast(GameTestHelper h) {
        var p = mage(h, School.BEAST);
        h.assertTrue(Casting.idle(p), "A fresh mage has nothing in flight");
        Casting.input(p, "start");
        h.runAfterDelay(
                12,
                () -> {
                    h.assertTrue(Casting.inForm(p, "arcaneguilds:beast_arm_iron_bull"), "Iron Bull holds");
                    h.assertFalse(Casting.idle(p), "The form is cast state");
                    Casting.clear(p);
                    h.assertFalse(Casting.inForm(p, "arcaneguilds:beast_arm_iron_bull"), "Clear ends the form");
                    h.assertTrue(Casting.idle(p), "Clear drops the whole cast state");
                    h.succeed();
                });
    }

    @GameTest(template = "empty", batch = "forms", timeoutTicks = 800)
    public static void formsBurnEthernanoUntilEmpty(GameTestHelper h) {
        var p = mage(h, School.BEAST);
        var d = PlayerStore.INSTANCE.magic(p);
        Casting.input(p, "start");
        h.runAfterDelay(
                12,
                () -> {
                    float entered = d.mana();
                    h.runAfterDelay(
                            20,
                            () -> {
                                h.assertTrue(
                                        Math.abs(entered - d.mana() - Casting.FORM_DRAIN) < .5f,
                                        "A form burns about FORM_DRAIN Ethernano a second; was "
                                                + entered + " now " + d.mana());
                                d.drain(d.mana() - .1f, p.server.overworld().getGameTime());
                                h.runAfterDelay(
                                        3,
                                        () -> {
                                            var mob = tank(h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 2)), 500f);
                                            float hp = mob.getHealth();
                                            mob.hurt(p.damageSources().playerAttack(p), 1);
                                            h.assertTrue(hp - mob.getHealth() == 20,
                                                    "At zero Ethernano the form drops to mage bare-hand 20 vs mob");
                                            h.succeed();
                                        });
                            });
                });
    }

    @GameTest(template = "empty", batch = "wings", skyAccess = true)
    public static void satanSoulWingsGlide(GameTestHelper h) {
        // Evan (Dec 11): the partial Satan Soul spell is gone, so the wings come with the full form (V, Prestige I).
        var p = mage(h, School.DEMON);
        PlayerStore.INSTANCE.magic(p).setProgress(20, com.arcaneguilds.magic.progress.XpCurve.xpForLevel(20, 1,
                com.arcaneguilds.magic.MagicKits.progression()), 1);
        p.moveTo(p.getX(), p.getY() + 2, p.getZ());
        p.setOnGround(false);
        h.assertFalse(p.tryToStartFallFlying(), "No wings, no flight without an elytra");
        Casting.input(p, "exit");
        h.runAfterDelay(
                def("arcaneguilds:satan_soul_full").windupTicks() + 2,
                () -> {
                    p.setOnGround(false);
                    h.assertTrue(Wings.active(p), "Satan Soul has working wings");
                    h.assertTrue(p.tryToStartFallFlying() && p.isFallFlying(), "The wings start a glide, lying flat");
                    Casting.input(p, "exit");
                    h.assertFalse(Wings.active(p), "Leaving the form takes the wings away");
                    h.succeed();
                });
    }

    /** Evan (Dec 11): Soul Extinctor needs no form now; it brings a short Satan Soul with it, like Penguin. */
    @GameTest(template = "empty", batch = "forms", timeoutTicks = 120)
    public static void oneSoulExtinctor(GameTestHelper h) {
        var p = mage(h, School.DEMON);
        var mob = tank(h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 5)), 500f);
        mob.setNoGravity(true);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        float hp = mob.getHealth();
        var d = PlayerStore.INSTANCE.magic(p);
        var extinctor = def("arcaneguilds:soul_extinctor");
        float before = d.mana();
        float hit = 140 * com.arcaneguilds.magic.kit.MagicRole.ATTACK_BONUS;
        Casting.input(p, "start1");
        Casting.input(p, "start1");
        h.runAfterDelay(extinctor.windupTicks() + 4, () -> {
            h.assertTrue(Math.abs(mob.getHealth() - (hp - hit)) < 0.05f,
                    "Soul Extinctor fires without a form: " + mob.getHealth());
            h.assertTrue(Math.abs(before - d.mana() - extinctor.cost()) < 0.05f, "It pays its cost once");
            h.assertTrue(Casting.inForm(p, extinctor.id()), "It brings a mini Satan Soul");
            Casting.input(p, "start1");
            Casting.input(p, "start1");
            h.runAfterDelay(extinctor.windupTicks() + 4, () -> {
                h.assertTrue(Math.abs(mob.getHealth() - (hp - hit)) < 0.05f, "Its cooldown stops a second shot");
                h.runAfterDelay(30, () -> {
                    h.assertFalse(Casting.hasForm(p), "The mini Satan Soul fades by itself");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "ledger")
    public static void pendingGearAndRecovery(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var d = PlayerStore.INSTANCE.magic(p);
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        d.bind(School.GUNS_MAGIC, 0);
        ModNetwork.claim(p);
        h.assertTrue(d.pending == 3, "Full inventory retains both claims");
        p.getInventory().setItem(0, ItemStack.EMPTY);
        ModNetwork.claim(p);
        var old = p.getInventory().getItem(0).copy();
        h.assertTrue(
                d.pending == 2 && ModNetwork.owns(p, def("arcaneguilds:tornado_shot")),
                "Issue exactly the first free piece");
        p.getInventory().setItem(1, ItemStack.EMPTY);
        ModNetwork.claim(p);
        ModNetwork.claim(p);
        // Tornado Shot is slot 2. Either Guns focus fires it, so swap to a plain stack mid-tell.
        Casting.input(p, "start2");
        p.getInventory().selected = 2;
        h.runAfterDelay(
                10,
                () -> {
                    h.assertTrue(
                            d.pending == 0 && d.mana() == 100,
                            "Mid-tell equipment swap cancels without cost");
                    ModNetwork.recover(p);
                    p.setItemInHand(InteractionHand.MAIN_HAND, old);
                    h.assertFalse(
                            ModNetwork.owns(p, def("arcaneguilds:tornado_shot")),
                            "Recovery invalidates previous generation");
                    h.succeed();
                });
    }

    /** Raises a wide ice wall in front of an Ice-Make mage standing mid-floor, facing +z. */
    private static ServerPlayer wallUp(GameTestHelper h, Runnable then) {
        var p = mage(h, School.ICE_MAKE);
        centre(h, p);
        p.setYRot(0);
        p.setXRot(0);
        Casting.input(p, "start2");
        h.runAfterDelay(10, () -> {
            Casting.input(p, "release");
            then.run();
        });
        return p;
    }

    @GameTest(template = "empty", batch = "guard_walk", skyAccess = true)
    public static void shieldStopsMobsAndPlayers(GameTestHelper h) {
        var holder = new ServerPlayer[1];
        holder[0] = wallUp(h, () -> {
            var p = holder[0];
            double wallZ = p.getZ() + IceGuard.REACH;
            var mob = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 2, 1));
            mob.setNoGravity(true);
            mob.moveTo(p.getX(), p.getY(), wallZ + 1.5, 180, 0);
            var walker = MagicTrainingTests.survivalPlayer(h);
            walker.setNoGravity(true);
            walker.moveTo(p.getX() - 1, p.getY(), wallZ + 1.5, 180, 0);
            h.runAfterDelay(1, () -> {
                h.assertTrue(
                        h.getLevel().getEntitiesOfClass(IceWallPart.class, p.getBoundingBox().inflate(4)).size() >= 7,
                        "The wide wall stands as solid columns");
                mob.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, 0, -3));
                walker.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, 0, -3));
                h.assertTrue(mob.getZ() > wallZ, "A mob cannot walk through the ice wall (z " + mob.getZ() + ")");
                h.assertTrue(walker.getZ() > wallZ, "A player cannot walk through the ice wall (z " + walker.getZ() + ")");
                // Near the end of the pane it is just as solid.
                mob.moveTo(p.getX() + 1.4, p.getY(), wallZ + 1.5, 180, 0);
                mob.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, 0, -3));
                h.assertTrue(mob.getZ() > wallZ, "The wall's edge is solid too");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "guard_end", skyAccess = true, timeoutTicks = 400)
    public static void shieldStandsUntilTwoHits(GameTestHelper h) {
        var holder = new ServerPlayer[1];
        var cast = new float[1];
        holder[0] = wallUp(h, () -> {
            cast[0] = PlayerStore.INSTANCE.magic(holder[0]).mana();
            h.runAfterDelay(30, () -> {
                var p = holder[0];
                var area = p.getBoundingBox().inflate(6);
                h.assertFalse(h.getLevel().getEntitiesOfClass(IceWallPart.class, area).isEmpty(),
                        "The solid wall still stands after 1.5 seconds");
                h.assertTrue(PlayerStore.INSTANCE.magic(p).mana() >= cast[0],
                        "Made ice costs Ethernano only when cast");
                var at = p.position().add(.5, 1.05, 3.2);
                for (int i = 0; i < 2; i++) {
                    var bolt = new Arrow(p.serverLevel(), at.x, at.y, at.z, new ItemStack(Items.ARROW), null);
                    bolt.setNoGravity(true);
                    bolt.setDeltaMovement(0, 0, -1.8);
                    p.serverLevel().addFreshEntity(bolt);
                }
                h.runAfterDelay(4, () -> {
                    h.assertTrue(h.getLevel().getEntitiesOfClass(IceWallPart.class, area).isEmpty(),
                            "The second blocked hit shatters the wall");
                    h.succeed();
                });
            });
        });
    }

    // Step 2.15 (Evan, Dec 10; 1-3 s by size since Dec 11): defensives time out, so made ice now melts on its own too.
    @GameTest(template = "empty", batch = "guard_timeout", skyAccess = true, timeoutTicks = 200)
    public static void shieldMeltsAfterItsTime(GameTestHelper h) {
        var holder = new ServerPlayer[1];
        holder[0] = wallUp(h, () -> h.runAfterDelay(com.arcaneguilds.magic.IceGuard.HELD_LIFE_TICKS + 4, () -> {
            var p = holder[0];
            h.assertTrue(h.getLevel().getEntitiesOfClass(IceWallPart.class, p.getBoundingBox().inflate(6)).isEmpty(),
                    "Ice-Make: Shield is gone after at most 3 s");
            h.succeed();
        }));
    }

    @GameTest(template = "empty", batch = "guard_exit", skyAccess = true)
    public static void exitLetsTheWallGo(GameTestHelper h) {
        var holder = new ServerPlayer[1];
        holder[0] = wallUp(h, () -> h.runAfterDelay(2, () -> {
            var p = holder[0];
            Casting.input(p, "exit");
            h.assertTrue(h.getLevel().getEntitiesOfClass(IceWallPart.class, p.getBoundingBox().inflate(6)).isEmpty(),
                    "Letting the form/wall go removes the solid ice at once");
            h.succeed();
        }));
    }

    @GameTest(template = "empty", batch = "guard_spell", skyAccess = true)
    public static void shieldStopsEnemySpells(GameTestHelper h) {
        var holder = new ServerPlayer[1];
        holder[0] = wallUp(h, () -> {
            var p = holder[0];
            var foe = mage(h, School.WATER);
            foe.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 6))));
            var mob = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(3, 2, 1));
            mob.setNoGravity(true);
            foe.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
            float hp = mob.getHealth();
            Casting.input(foe, "start2");
            h.runAfterDelay(20, () -> {
                h.assertTrue(mob.getHealth() == hp, "Water Slicer breaks on the ice wall, not the mob behind it");
                h.assertTrue(PlayerStore.INSTANCE.magic(foe).mana() < 100, "The blocked cast was still paid for");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "ledger")
    public static void solidWallStopsBothDamageAndLock(GameTestHelper h) {
        var p = mage(h, School.WATER);
        var mob = tank(h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 5)), 500f);
        mob.setNoGravity(true);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        var wall = h.absolutePos(new BlockPos(1, 3, 3));
        h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        h.getLevel().setBlockAndUpdate(wall.below(), Blocks.STONE.defaultBlockState());
        Casting.input(p, "start2");
        h.runAfterDelay(
                8,
                () -> {
                    h.assertTrue(
                            mob.getHealth() == mob.getMaxHealth()
                                    && PlayerStore.INSTANCE.magic(p).mana() == 100 - def("arcaneguilds:water_slicer").cost(),
                            "An obstructed legal wave pays and stops");
                    h.succeed();
                });
    }

    @GameTest(template = "empty", batch = "power")
    public static void highPowerKeepsWaterLaneAndCooldown(GameTestHelper h) {
        var p = mage(h, School.WATER);
        var data = PlayerStore.INSTANCE.magic(p);
        data.regen(45);
        p.setYRot(0);
        p.setXRot(0);
        var center = tank(h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 5)), 500f);
        var edge = tank(h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 5)), 500f);
        var outside = tank(h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 5)), 500f);
        var start = p.position();
        center.setPos(start.x, start.y, start.z + 4);
        edge.setPos(start.x + 1.5, start.y, start.z + 4);
        outside.setPos(start.x + 2.1, start.y, start.z + 4);
        for (var foe : java.util.List.of(center, edge, outside)) {
            foe.setNoGravity(true);
            foe.setNoAi(true);
        }
        Casting.input(p, "start2");
        Casting.input(p, "start2");
        float manaExpected = 100 - def("arcaneguilds:water_slicer").cost();
        h.runAfterDelay(
                12,
                () -> {
                    float expected = center.getMaxHealth() - 100f;
                    h.assertTrue(
                            Math.abs(center.getHealth() - expected) < .1
                                    && Math.abs(edge.getHealth() - expected) < .1,
                            "Broad water wave hits through its edge cleanly without old MageLevel inflation");
                    h.assertTrue(
                            outside.getHealth() == outside.getMaxHealth() && data.mana() == manaExpected,
                            "Water Slicer preserves the lane and charges one cast");
                    Casting.input(p, "start2");
                    h.runAfterDelay(
                            8,
                            () -> {
                                h.assertTrue(data.mana() == manaExpected, "Cooldown rejects repeat cast");
                                h.succeed();
                            });
                });
    }

    @GameTest(template = "empty", batch = "holder_reject")
    public static void foreignAndVanillaEquipmentCannotCast(GameTestHelper h) {
        var a = mage(h, School.SWORD_MAGIC);
        var b = mage(h, School.SWORD_MAGIC);
        var guild =
                com.arcaneguilds.guild.GuildData.get(a.server)
                        .create("Ledger" + a.getStringUUID().substring(0, 8), a.getUUID());
        com.arcaneguilds.guild.GuildData.get(a.server).addMember(guild, b.getUUID());
        b.setItemInHand(InteractionHand.MAIN_HAND, a.getMainHandItem().copy());
        Casting.input(b, "start");
        a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        Casting.input(a, "start");
        h.runAfterDelay(
                14,
                () -> {
                    h.assertTrue(
                            PlayerStore.INSTANCE.magic(a).mana() == 100
                                    && PlayerStore.INSTANCE.magic(b).mana() == 100,
                            "Foreign focus and vanilla swords must both be rejected");
                    h.succeed();
                });
    }

    @GameTest(template = "empty", batch = "tap_cover", skyAccess = true)
    public static void tapLeavesOuterLaneOpen(GameTestHelper h) {
        var p = mage(h, School.ICE_MAKE);
        centre(h, p);
        p.setYRot(0);
        p.setXRot(0);
        Casting.input(p, "start2");
        Casting.input(p, "release");
        var outer = p.position().add(1.25, 1.05, 3.2);
        var bolt =
                new Arrow(
                        p.serverLevel(),
                        outer.x,
                        outer.y,
                        outer.z,
                        new ItemStack(Items.ARROW),
                        null);
        bolt.setNoGravity(true);
        bolt.setDeltaMovement(0, 0, -1.6);
        p.serverLevel().addFreshEntity(bolt);
        h.runAfterDelay(
                3,
                () -> {
                    h.assertTrue(!bolt.isRemoved(), "Tap leaves space outside the smaller shield");
                    h.succeed();
                });
    }

    @GameTest(template = "empty", batch = "water_slicer")
    public static void water_slicer(GameTestHelper h) {
        attack(h, School.WATER, def("arcaneguilds:water_slicer"));
    }

    // Evan (Dec 11): Fire Blast is Fire's first spell; Purple Rain is a pool move now (BehaviourTests casts it).
    @GameTest(template = "empty", batch = "fire_blast")
    public static void fire_blast(GameTestHelper h) {
        attack(h, School.FIRE, def("arcaneguilds:fire_blast"));
    }

    @GameTest(template = "empty", batch = "storm_shred")
    public static void storm_shred(GameTestHelper h) {
        attack(h, School.WIND, def("arcaneguilds:storm_shred"));
    }

    @GameTest(template = "empty", batch = "yuri_lightning_magic")
    public static void yuri_lightning_magic(GameTestHelper h) {
        attack(h, School.LIGHTNING, def("arcaneguilds:yuri_lightning_magic"));
    }

    @GameTest(template = "empty", batch = "iron_rock_spikes")
    public static void iron_rock_spikes(GameTestHelper h) {
        attack(h, School.EARTH, def("arcaneguilds:iron_rock_spikes"));
    }

    // Step 1.2: a single-target move (max_targets 1) hits only the nearest of two foes in its lane.
    @GameTest(template = "empty", batch = "max_targets")
    public static void singleTargetHitsOnlyTheNearest(GameTestHelper h) {
        var p = mage(h, School.WIND);
        var near = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 4));
        var far = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 6));
        for (var foe : java.util.List.of(near, far)) {
            foe.setNoGravity(true);
            foe.setNoAi(true);
        }
        p.lookAt(EntityAnchorArgument.Anchor.EYES, far.getBoundingBox().getCenter());
        Casting.input(p, "start1");
        h.runAfterDelay(
                def("arcaneguilds:storm_shred").windupTicks() + 14,
                () -> {
                    h.assertTrue(near.getHealth() < near.getMaxHealth(), "The nearest foe is hit");
                    h.assertTrue(far.getHealth() == far.getMaxHealth(), "A single-target move stops at one foe");
                    h.succeed();
                });
    }

    @GameTest(template = "empty", batch = "heavens_wheel_blumenblatt")
    public static void heavens_wheel_blumenblatt(GameTestHelper h) {
        attack(h, School.SWORD_MAGIC, def("arcaneguilds:heavens_wheel_blumenblatt"));
    }

    /** Evan (Dec 11): Heaven's Wheel's ranged attack seemed to work only with full Mana. Cast it at 40 Mana. */
    @GameTest(template = "empty", batch = "heavens_wheel_blumenblatt", timeoutTicks = 80)
    public static void blumenblattWorksWithoutFullMana(GameTestHelper h) {
        var m = def("arcaneguilds:heavens_wheel_blumenblatt");
        var p = mage(h, School.SWORD_MAGIC);
        equip(p, m);
        var d = PlayerStore.INSTANCE.magic(p);
        long now = p.server.overworld().getGameTime();
        d.drain(60, now);
        var target = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 6));
        target.setNoGravity(true);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        float hp = target.getHealth(), before = d.mana();
        String start = m.equals(Casting.slotDef(d, 2)) && !m.equals(Casting.slotDef(d, 1)) ? "start2" : "start1";
        Casting.input(p, start);
        h.runAfterDelay(m.windupTicks() + 13, () -> {
            h.assertTrue(target.getHealth() < hp, "Blumenblatt missed at " + before + " Mana");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).mana() < before, "Blumenblatt paid its cost");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "thunderbolts_fate")
    public static void thunderbolts_fate(GameTestHelper h) {
        attack(h, School.CARD_MAGIC, def("arcaneguilds:thunderbolts_fate"));
    }

    @GameTest(template = "empty", batch = "tornado_shot")
    public static void tornado_shot(GameTestHelper h) {
        attack(h, School.GUNS_MAGIC, def("arcaneguilds:tornado_shot"));
    }

    @GameTest(template = "empty", batch = "homing_shot")
    public static void homing_shot(GameTestHelper h) {
        attack(h, School.GUNS_MAGIC, def("arcaneguilds:homing_shot"));
    }

    // ---- Step 1.3: the second move of every school ----

    @GameTest(template = "empty", batch = "water_lock")
    public static void water_lock(GameTestHelper h) {
        attack(h, School.WATER, def("arcaneguilds:water_lock"));
    }

    @GameTest(template = "empty", batch = "purple_net")
    public static void purple_net(GameTestHelper h) {
        attack(h, School.FIRE, def("arcaneguilds:purple_net"));
    }

    @GameTest(template = "empty", batch = "thunder_palace")
    public static void thunder_palace(GameTestHelper h) {
        attack(h, School.LIGHTNING, def("arcaneguilds:thunder_palace"));
    }

    @GameTest(template = "empty", batch = "black_wing_moon_flash")
    public static void black_wing_moon_flash(GameTestHelper h) {
        attack(h, School.SWORD_MAGIC, def("arcaneguilds:black_wing_moon_flash"));
    }

    @GameTest(template = "empty", batch = "explosion_cards")
    public static void explosion_cards(GameTestHelper h) {
        attack(h, School.CARD_MAGIC, def("arcaneguilds:explosion_cards"));
    }

    // Water Lock holds a foe and hurts it once a second for three seconds, then lets go.
    @GameTest(template = "empty", batch = "water_lock_hold", timeoutTicks = 200)
    public static void waterLockHurtsEverySecond(GameTestHelper h) {
        var p = mage(h, School.WATER);
        var mob = tank(h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 5)), 500f);
        mob.setNoGravity(true);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        float hp = mob.getHealth();
        Casting.input(p, "start1");
        h.runAfterDelay(
                def("arcaneguilds:water_lock").windupTicks() + 3,
                () -> {
                    float first = hp - mob.getHealth();
                    h.assertTrue(first > 0, "The sphere hurts as it closes");
                    h.runAfterDelay(
                            Casting.WATER_LOCK_TICKS + 5,
                            () -> {
                                float lost = hp - mob.getHealth();
                                h.assertTrue(lost > first * 2.5f, "Three hits in three seconds: lost " + lost
                                        + " after a first hit of " + first);
                                h.succeed();
                            });
                });
    }

    // Storm Mail: arrows and other projectiles lose 40%, melee attackers are thrown back, and the
    // wearer's own punches hit 15% harder.
    @GameTest(template = "empty", batch = "storm_mail")
    public static void stormMailTurnsProjectilesAndThrowsBack(GameTestHelper h) {
        var p = mage(h, School.WIND);
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        zombie.setNoGravity(true);
        Casting.input(p, "start2");
        h.runAfterDelay(
                def("arcaneguilds:storm_mail").windupTicks() + 2,
                () -> {
                    float shot = Casting.punch(p, p.damageSources().mobProjectile(zombie, zombie), 10);
                    // Power scale halves mob attacker damage first (10 -> 5), then Storm Mail cuts 40% (-> 3).
                    h.assertTrue(Math.abs(shot - 3) < .01, "Projectiles lose 40% after mob scaling: " + shot);
                    Vec3 before = zombie.getDeltaMovement();
                    float melee = Casting.punch(p, p.damageSources().mobAttack(zombie), 10);
                    h.assertTrue(Math.abs(melee - 5) < .01, "Melee keeps post-mob-scale damage: " + melee);
                    h.assertTrue(zombie.getDeltaMovement().distanceTo(before) > .1, "The attacker is thrown back");
                    h.assertTrue(PlayerStore.INSTANCE.magic(p).mana() == 100 - def("arcaneguilds:storm_mail").cost(),
                            "Storm Mail costs once");
                    h.succeed();
                });
    }

    // Beast Soul: Lizardman halves melee damage, cuts the rest by a quarter and bites back.
    @GameTest(template = "empty", batch = "lizardman")
    public static void lizardmanShrugsOffBlows(GameTestHelper h) {
        var p = mage(h, School.BEAST);
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        zombie.setNoGravity(true);
        float hp = zombie.getHealth();
        Casting.input(p, "start2");
        h.runAfterDelay(
                def("arcaneguilds:beast_soul_lizardman").windupTicks() + 2,
                () -> {
                    h.assertTrue(Casting.inForm(p, "arcaneguilds:beast_soul_lizardman"), "Lizardman is a form");
                    float melee = Casting.punch(p, p.damageSources().mobAttack(zombie), 10);
                    // Power scale halves mob attacker damage (10 -> 5), then Lizardman halves melee (-> 2.5);
                    // Step 2.8: Beast is a tank, so 10% less again.
                    float tank = com.arcaneguilds.magic.kit.MagicRole.TANK_TAKEN;
                    h.assertTrue(Math.abs(melee - 2.5f * tank) < .01, "Melee halved after mob scaling: " + melee);
                    h.assertTrue(zombie.getHealth() < hp, "The scales bite back");
                    float magic = Casting.punch(p, p.damageSources().magic(), 8);
                    h.assertTrue(Math.abs(magic - 6 * tank) < .01, "Other damage cut by a quarter: " + magic);
                    // Iron Bull, the other move, swaps the form (after the 6-tick gap between casts).
                    h.runAfterDelay(MagicData.CAST_GAP, () -> Casting.input(p, "start1"));
                    h.runAfterDelay(
                            MagicData.CAST_GAP + def("arcaneguilds:beast_arm_iron_bull").windupTicks() + 2,
                            () -> {
                                h.assertTrue(Casting.inForm(p, "arcaneguilds:beast_arm_iron_bull"), "Swapped to Iron Bull");
                                h.succeed();
                            });
                });
    }

    // Iron Rock Wall: solid stone columns rise in front of the mage (never blocks) and go after 4 s (held; 2 s tapped).
    @GameTest(template = "empty", batch = "rock_wall", skyAccess = true, timeoutTicks = 220)
    public static void rockWallStandsThenCrumbles(GameTestHelper h) {
        var p = mage(h, School.EARTH);
        centre(h, p);
        p.setYRot(0);
        Casting.input(p, "start2");
        h.runAfterDelay(
                def("arcaneguilds:iron_rock_wall").windupTicks() + 2,
                () -> {
                    var parts = h.getLevel().getEntities(ModRegistry.ROCK_WALL.get(),
                            p.getBoundingBox().inflate(6), e -> true);
                    h.assertTrue(parts.size() >= 5, "Solid columns along the wall: " + parts.size());
                    h.runAfterDelay(
                            Casting.ROCK_WALL_TICKS + 4,
                            () -> {
                                h.assertTrue(h.getLevel().getEntities(ModRegistry.ROCK_WALL.get(),
                                        p.getBoundingBox().inflate(6), e -> true).isEmpty(), "The wall goes");
                                h.succeed();
                            });
                });
    }

    // ---- Step 1.4: the 9 remaining starting schools (18 moves) ----

    @GameTest(template = "empty", batch = "step14_leo")
    public static void openGateLeo(GameTestHelper h) { attack(h, School.CELESTIAL_SPIRIT, def("arcaneguilds:open_gate_leo")); }

    @GameTest(template = "empty", batch = "step14_aquarius")
    public static void openGateAquarius(GameTestHelper h) { attack(h, School.CELESTIAL_SPIRIT, def("arcaneguilds:open_gate_aquarius")); }

    @GameTest(template = "empty", batch = "step14_script_fire")
    public static void solidScriptFire(GameTestHelper h) { attack(h, School.SOLID_SCRIPT, def("arcaneguilds:solid_script_fire")); }

    @GameTest(template = "empty", batch = "step14_pain")
    public static void darkEcriturePain(GameTestHelper h) { attack(h, School.SCRIPT_MAGIC, def("arcaneguilds:dark_ecriture_pain")); }

    @GameTest(template = "empty", batch = "step14_cat")
    public static void animalSoulCat(GameTestHelper h) { attack(h, School.ANIMAL_SOUL, def("arcaneguilds:animal_soul_cat")); }

    @GameTest(template = "empty", batch = "step14_penguin")
    public static void animalSoulPenguin(GameTestHelper h) { attack(h, School.ANIMAL_SOUL, def("arcaneguilds:animal_soul_penguin")); }

    @GameTest(template = "empty", batch = "step14_line")
    public static void lineFormation(GameTestHelper h) { attack(h, School.SEITH_MAGIC, def("arcaneguilds:line_formation")); }

    @GameTest(template = "empty", batch = "step14_wave")
    public static void groundShatteringWave(GameTestHelper h) {
        attack(h, School.EDOLAS_STAVES, def("arcaneguilds:ground_shattering_wave"));
    }

    @GameTest(template = "empty", batch = "step14_sacred_song")
    public static void fiveLayeredSacredSong(GameTestHelper h) {
        attack(h, School.EDOLAS_STAVES, def("arcaneguilds:five_layered_sacred_song"));
    }

    @GameTest(template = "empty", batch = "step14_eagle")
    public static void iceMakeEagle(GameTestHelper h) { attack(h, School.ICE_MAKE, def("arcaneguilds:ice_make_eagle")); }

    @GameTest(template = "empty", batch = "step14_slice_kata")
    public static void undrawnSliceKata(GameTestHelper h) {
        attack(h, School.GRAVITY_SWORD, def("arcaneguilds:undrawn_slice_kata"));
    }

    @GameTest(template = "empty", batch = "step14_gravity")
    public static void gravityChange(GameTestHelper h) { attack(h, School.GRAVITY_SWORD, def("arcaneguilds:gravity_change")); }

    @GameTest(template = "empty", batch = "step14_altairis")
    public static void altairis(GameTestHelper h) { attack(h, School.HEAVENLY_BODY, def("arcaneguilds:altairis")); }

    @GameTest(template = "empty", batch = "step14_grand_chariot")
    public static void grandChariot(GameTestHelper h) { attack(h, School.HEAVENLY_BODY, def("arcaneguilds:grand_chariot")); }

    @GameTest(template = "empty", batch = "step14_script_guard", skyAccess = true, timeoutTicks = 180)
    public static void solidScriptGuardStandsThenGoes(GameTestHelper h) {
        var p = mage(h, School.SOLID_SCRIPT);
        centre(h, p);
        p.setYRot(0);
        Casting.input(p, "start2");
        h.runAfterDelay(
                def("arcaneguilds:solid_script_guard").windupTicks() + 2,
                () -> {
                    var parts = h.getLevel().getEntities(ModRegistry.ROCK_WALL.get(),
                            p.getBoundingBox().inflate(6), e -> true);
                    h.assertTrue(parts.size() >= 4, "GUARD wall columns raised: " + parts.size());
                    h.runAfterDelay(
                            Casting.SCRIPT_GUARD_TICKS + 4,
                            () -> {
                                h.assertTrue(h.getLevel().getEntities(ModRegistry.ROCK_WALL.get(),
                                        p.getBoundingBox().inflate(6), e -> true).isEmpty(), "GUARD expires");
                                h.succeed();
                            });
                });
    }

    @GameTest(template = "empty", batch = "step14_reflection")
    public static void darkEcritureReflectionTurnsArrowBack(GameTestHelper h) {
        var p = mage(h, School.SCRIPT_MAGIC);
        centre(h, p);
        p.setYRot(0);
        p.setXRot(0);
        Casting.input(p, "start2");
        h.runAfterDelay(
                def("arcaneguilds:dark_ecriture_reflection").windupTicks() + 2,
                () -> {
                    var a = p.position().add(0, 1.3, 3.0);
                    var bolt = new Arrow(p.serverLevel(), a.x, a.y, a.z, new ItemStack(Items.ARROW), null);
                    bolt.setNoGravity(true);
                    bolt.setDeltaMovement(0, 0, -1.6);
                    p.serverLevel().addFreshEntity(bolt);
                    h.runAfterDelay(
                            4,
                            () -> {
                                h.assertTrue(!bolt.isRemoved(), "Reflected arrow stays flying");
                                h.assertTrue(bolt.getDeltaMovement().z > 0.2,
                                        "Reflection sends arrow back: vz=" + bolt.getDeltaMovement().z);
                                h.assertTrue(bolt.getOwner() == p, "Reflected arrow now owned by caster");
                                h.succeed();
                            });
                });
    }

    @GameTest(template = "empty", batch = "step14_x_formation")
    public static void xFormationInterceptsArrows(GameTestHelper h) {
        var p = mage(h, School.SEITH_MAGIC);
        equip(p, def("arcaneguilds:x_formation"));
        centre(h, p);
        p.setYRot(0);
        p.setXRot(0);
        Casting.input(p, "start2");
        h.runAfterDelay(
                def("arcaneguilds:x_formation").windupTicks() + 2,
                () -> {
                    var a = p.position().add(0, 1.3, 3.0);
                    var bolts = new java.util.ArrayList<Arrow>();
                    for (int i = 0; i < 2; i++) {
                        var bolt = new Arrow(p.serverLevel(), a.x, a.y, a.z, new ItemStack(Items.ARROW), null);
                        bolt.setNoGravity(true);
                        bolt.setDeltaMovement(0, 0, -1.6);
                        p.serverLevel().addFreshEntity(bolt);
                        bolts.add(bolt);
                    }
                    h.runAfterDelay(
                            4,
                            () -> {
                                h.assertTrue(bolts.stream().allMatch(Arrow::isRemoved),
                                        "X Formation intercepts both arrows");
                                h.succeed();
                            });
                });
    }

    @GameTest(template = "empty", batch = "step14_aquarius_splash", timeoutTicks = 120)
    public static void aquariusSplashesCasterToo(GameTestHelper h) {
        var p = mage(h, School.CELESTIAL_SPIRIT);
        equip(p, def("arcaneguilds:open_gate_aquarius"));
        var target = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 6));
        target.setNoGravity(true);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        h.runAfterDelay(62, () -> {
            float selfHp = p.getHealth();
            Casting.input(p, "start2");
            h.runAfterDelay(
                    def("arcaneguilds:open_gate_aquarius").windupTicks() + 4,
                    () -> {
                        h.assertTrue(p.getHealth() < selfHp, "Aquarius splashes Lucy for 1");
                        h.succeed();
                    });
        });
    }

    @GameTest(template = "empty", batch = "step14_pain_ticks", timeoutTicks = 120)
    public static void painPulsesThreeTimes(GameTestHelper h) {
        var p = mage(h, School.SCRIPT_MAGIC);
        var mob = tank(h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 5)), 500f);
        mob.setNoGravity(true);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        float hp = mob.getHealth();
        Casting.input(p, "start1");
        h.runAfterDelay(
                def("arcaneguilds:dark_ecriture_pain").windupTicks() + Casting.PAIN_TICKS + 4,
                () -> {
                    float lost = hp - mob.getHealth();
                    h.assertTrue(lost >= 115f, "Pain deals 3 pulsing hits (~120 mob-scaled dmg): lost " + lost);
                    h.succeed();
                });
    }

    @GameTest(template = "empty", batch = "step14_cat_combo")
    public static void catLandsThreeClawHits(GameTestHelper h) {
        var p = mage(h, School.ANIMAL_SOUL);
        var mob = tank(h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 4)), 500f);
        mob.setNoGravity(true);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, mob.getBoundingBox().getCenter());
        float hp = mob.getHealth();
        Casting.input(p, "start1");
        h.runAfterDelay(
                def("arcaneguilds:animal_soul_cat").windupTicks() + 8,
                () -> {
                    float lost = hp - mob.getHealth();
                    h.assertTrue(lost >= 115f, "Cat lands 3 rapid hits (120 mob-scaled dmg): lost " + lost);
                    h.succeed();
                });
    }

    @GameTest(template = "empty", batch = "step14_practice_arena", timeoutTicks = 200)
    public static void tryBeforeYouPickCastsAndCleansUp(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        Vec3 homePos = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1)));
        p.moveTo(homePos);
        p.setNoGravity(true);
        PracticeArena.enter(p, School.CELESTIAL_SPIRIT);
        h.assertTrue(PracticeArena.active(p), "Unbound player entered practice arena");
        h.assertTrue(!PlayerStore.INSTANCE.magic(p).hasChosen(), "Persistent school stays unbound during trial");
        h.assertTrue(PracticeArena.kind(p).equals("school"), "An unbound mage's practice shows as a school try-out");
        boolean hasTrialKey = false;
        for (int s = 0; s < p.getInventory().getContainerSize(); s++) {
            if (PracticeArena.isPracticeItem(p.getInventory().getItem(s))) hasTrialKey = true;
        }
        h.assertTrue(hasTrialKey, "Trial granted temporary Celestial keys");
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(
                        PracticeArena.dummy(p) instanceof net.minecraft.world.entity.animal.IronGolem g && g.isAlive(),
                        "Practice arena spawned dummy: " + PracticeArena.debug(p)))
                .thenExecute(() -> {
                    var dummy = PracticeArena.dummy(p);
                    p.lookAt(EntityAnchorArgument.Anchor.EYES, dummy.getBoundingBox().getCenter());
                    equip(p, def("arcaneguilds:open_gate_leo"));
                    Casting.input(p, "start1");
                })
                .thenIdle(def("arcaneguilds:open_gate_leo").windupTicks() + 12)
                .thenExecute(() -> {
                    var dummies = p.serverLevel().getEntitiesOfClass(
                            net.minecraft.world.entity.animal.IronGolem.class,
                            p.getBoundingBox().inflate(24),
                            PracticeArena::isDummy);
                    h.assertTrue(dummies.size() == 1,
                            "Practice arena spawned one dummy, found " + dummies.size()
                                    + " in " + p.serverLevel().dimension().location());
                    var dummy = dummies.getFirst();
                    h.assertTrue(dummy.getHealth() < dummy.getMaxHealth(),
                            "Trial spell hit practice dummy: hp=" + dummy.getHealth()
                                    + " mana=" + Casting.state(p).mana());
                    PracticeArena.enter(p, School.SOLID_SCRIPT);
                    PracticeArena.leave(p);
                    h.assertTrue(!PracticeArena.active(p), "Leave ended trial session");
                    h.assertTrue(!PlayerStore.INSTANCE.magic(p).hasChosen(),
                            "Persistent school stays unbound after leaving trial");
                    for (int s = 0; s < p.getInventory().getContainerSize(); s++) {
                        h.assertTrue(!PracticeArena.isPracticeItem(p.getInventory().getItem(s)),
                                "No temporary trial items survive leaving practice");
                    }
                    h.assertTrue(p.position().distanceTo(homePos) < 1.5,
                            "Leave restored original position");
                    PracticeArena.clearAll();
                    h.succeed();
                });
    }

    @GameTest(template = "empty", batch = "like_the_show_gifts")
    public static void everyMagesMagicHelpsOutsideOfSpells(GameTestHelper h) {
        var attr = net.minecraft.world.entity.ai.attributes.Attributes.FALL_DAMAGE_MULTIPLIER;
        var wind = mage(h, School.WIND);
        com.arcaneguilds.magic.Power.syncAttributes(wind);
        h.assertTrue(wind.getAttributeValue(attr) == 0, "Falls never hurt a Wind mage");
        var fire = mage(h, School.FIRE);
        com.arcaneguilds.magic.Power.syncAttributes(fire);
        h.assertTrue(fire.getAttributeValue(attr) == 1, "Other mages fall as before");
        var bolt = mage(h, School.LIGHTNING);
        var d = PlayerStore.INSTANCE.magic(bolt);
        d.bleed(d.mana());
        h.assertTrue(com.arcaneguilds.core.ArcaneGuilds.blocksDamage(bolt, bolt.damageSources().lightningBolt()) && d.mana() == d.maxMana(), "Lightning fills a Lightning mage's Mana");
        var ice = mage(h, School.ICE_MAKE);
        ice.setTicksFrozen(100);
        com.arcaneguilds.magic.Nature.tick(ice);
        h.assertTrue(ice.getTicksFrozen() == 0, "The cold can't touch an Ice-Make mage");
        var fall = net.minecraft.world.entity.ai.attributes.Attributes.SAFE_FALL_DISTANCE;
        var kagura = mage(h, School.GRAVITY_SWORD);
        com.arcaneguilds.magic.Power.syncAttributes(kagura);
        h.assertTrue(kagura.getAttributeValue(fall) == fire.getAttributeValue(fall) + 7, "A Gravity mage can fall further");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "like_the_show_slayers", timeoutTicks = 300)
    public static void aShadowDragonSlayerMeltsIntoTheDarkUntilTheyFight(GameTestHelper h) {
        for (int x = 0; x < 3; x++) for (int y = 1; y < 6; y++) for (int z = 0; z < 3; z++)
            if (x != 1 || z != 1 || y == 1 || y == 5) h.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.STONE);
        h.startSequence().thenIdle(20).thenWaitUntil(() -> // a busy server darkens the room later
                h.assertTrue(h.getLevel().getMaxLocalRawBrightness(h.absolutePos(new BlockPos(1, 2, 1))) <= 7, "The room goes dark")).thenExecute(() -> {
            var p = mage(h, School.FIRE);
            com.arcaneguilds.magic.LostMagic.switchSchool(PlayerStore.INSTANCE.magic(p), School.SHADOW_DRAGON_SLAYER);
            var invisible = net.minecraft.world.effect.MobEffects.INVISIBILITY;
            p.tickCount = 200;
            com.arcaneguilds.magic.Nature.tick(p);
            h.assertTrue(!p.hasEffect(invisible), "Standing up, everyone sees them");
            p.setShiftKeyDown(true);
            p.setPose(net.minecraft.world.entity.Pose.CROUCHING);
            com.arcaneguilds.magic.Nature.tick(p);
            h.assertTrue(p.hasEffect(invisible), "Sneaking in the dark hides them");
            p.removeEffect(invisible);
            var foe = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 6, 5));
            p.setLastHurtMob(foe);
            com.arcaneguilds.magic.Nature.tick(p);
            h.assertTrue(!p.hasEffect(invisible), "A blow gives them away");
            h.succeed();
        });
    }
}
