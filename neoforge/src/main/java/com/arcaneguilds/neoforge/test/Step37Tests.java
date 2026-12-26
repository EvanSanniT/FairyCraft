package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SlayerPassives;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step37Tests {
    private static final String FORCE = "arcaneguilds:dragon_force";
    private static final String WHITE = "arcaneguilds:white_drive";
    private static final String SHADOW = "arcaneguilds:shadow_drive";
    private static final String DEVIL = "arcaneguilds:demonization";
    private static final String GOD = "arcaneguilds:god_slayer_state";
    private static final String STACK = "arcaneguilds:fixture_stack";

    private static BlockPos at(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    static ServerPlayer mage(GameTestHelper h, School school, int y, int x, int z, int level, int prestige) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(at(x, y, z))));
        p.setNoGravity(true);
        var data = data(p);
        h.assertTrue(data.bind(school.lostMagic ? School.FIRE : school, 0), "Bind a school");
        if (school.lostMagic) LostMagic.switchSchool(data, school);
        data.setProgress(level, 0, prestige);
        Stats.recompute(p);
        data.regen(data.maxMana());
        Power.syncAttributes(p);
        p.getFoodData().setFoodLevel(17);
        return p;
    }

    static MagicData data(ServerPlayer p) { return PlayerStore.INSTANCE.magic(p); }
    static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    static void cast(ServerPlayer p, String id, LivingEntity target) {
        PowerUps.skipEruptionForTest(p);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        Casting.castPoolForTest(p, id);
    }

    static LivingEntity foe(GameTestHelper h, int x, int y, int z) {
        var e = h.spawnWithNoFreeWill(EntityType.CREEPER, at(x, y, z));
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        e.setHealth(e.getMaxHealth());
        e.setNoGravity(true);
        return e;
    }

    @GameTest(template = "empty", batch = "step37", timeoutTicks = 420)
    public static void dragonForceSustainsPastTheOldTimeLimit(GameTestHelper h) {
        int y = 15;
        var p = mage(h, School.FIRE_DRAGON_SLAYER, y, 1, 1, 70, 0);
        var d = data(p);
        h.assertFalse(PowerUps.equip(p, FORCE), "A mage below Prestige III cannot equip Dragon Force");
        d.setProgress(70, 0, 3);
        Stats.recompute(p);
        // Prestige III now starts from the Level 1 spread with points to place (Evan, Dec 21); this test is about
        // Dragon Force, so give the mage the usual Level 70 spread as if those points were already placed.
        d.recomputeAutoStats(Stats.config());
        d.setManualStats(true, 0);  // placed, so later recomputes leave the spread alone
        d.setLost(d.lost().withOffer(p.getScoreboardName(), 0, "test", 3).awakened());
        d.regen(d.maxMana());
        var near = foe(h, 1, y, 5);
        var far = foe(h, 1, y, 21);  // a strong mage's Roar reaches further by itself, see FairFights.rangeGrowth
        float farHp = far.getHealth(), nearHp = near.getHealth();
        String roar = "arcaneguilds:fire_dragons_roar";
        cast(p, roar, near);
        float[] baseHit = {0};
        float[] afterStart = {0};
        h.runAfterDelay(25, () -> {
            baseHit[0] = nearHp - near.getHealth();
            h.assertTrue(baseHit[0] > 0 && far.getHealth() == farHp, "The normal Roar stops short of the far foe");
            near.discard();
            d.regen(d.maxMana());
            double speed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
            h.assertTrue(PowerUps.equip(p, FORCE), "Prestige III can equip Dragon Force at rank A");
            d.spend(d.mana() - 12, now(p));
            h.assertFalse(PowerUps.toggle(p), "The mage needs enough Mana to start and sustain the first tick");
            d.regen(d.maxMana());
            float mana = d.mana();
            h.assertTrue(PowerUps.toggle(p), "Prestige III can transform at rank A");
            afterStart[0] = d.mana();
            h.assertTrue(afterStart[0] == mana - 12, "Dragon Force pays the start cost");
            h.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) / speed - 1.2) < .001,
                    "Dragon Force adds 20 percent speed");
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(Math.abs(afterStart[0] - d.mana() - 9) < .51, "The held power-up drains 9 Mana per second");
            d.clearCooldownsForTest();
            cast(p, roar, far);
        });
        h.runAfterDelay(72, () -> {
            h.assertTrue(Math.abs(farHp - far.getHealth() - 1.3 * baseHit[0]) < .1,
                    "Dragon Force Roar damage " + (farHp - far.getHealth()) + " vs baseline " + baseHit[0]);
            d.regen(d.maxMana());
        });
        h.runAfterDelay(350, () -> {
            h.assertTrue(PowerUps.active(p) && d.mana() > 0, "Dragon Force has no timed expiry");
            h.assertTrue(PowerUps.toggle(p) && !PowerUps.active(p), "The second H press ends the power-up");
            h.assertTrue(d.lost().powerupReady() == now(p) + PowerUps.COOLDOWN,
                    "The shared 90-second cooldown starts on exit");
            // Evan's pick 2 (Dec 13): letting go early is clean; only running dry drains you.
            h.assertTrue(!p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !p.hasEffect(MobEffects.WEAKNESS),
                    "Releasing early with H does not leave the mage Drained");
            PowerUps.stop(p, true);
            h.assertTrue(!p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Stopping an ended power-up does nothing");
            Casting.clear(p);
            h.succeed();
        });
    }

    private static void drive(GameTestHelper h, School school, String id, String spell, int y, String wrong) {
        var p = mage(h, school, y, 1, 1, 59, 0);
        var d = data(p);
        h.assertFalse(PowerUps.equip(p, id), "Drive is locked before Prestige III");
        d.setProgress(60, 0, 3);
        Stats.recompute(p);
        h.assertFalse(PowerUps.equip(p, wrong), "Drive checks the school");
        var first = foe(h, 1, y, 4);
        float firstHp = first.getHealth();
        Vec3 origin = p.position();
        cast(p, spell, first);
        float[] normal = {0}, poweredHp = {0};
        LivingEntity[] powered = {null};
        h.runAfterDelay(17, () -> {
            normal[0] = firstHp - first.getHealth();
            h.assertTrue(normal[0] > 0, "The unpowered spell hits");
            first.discard();
        });
        h.runAfterDelay(36, () -> {
            p.moveTo(origin);
            powered[0] = foe(h, 1, y, 4);
            poweredHp[0] = powered[0].getHealth();
            h.assertTrue(PowerUps.equip(p, id) && PowerUps.toggle(p), "Drive starts at Prestige III");
            d.clearCooldownsForTest();
            cast(p, spell, powered[0]);
        });
        h.runAfterDelay(57, () -> {
            h.assertTrue(Math.abs(poweredHp[0] - powered[0].getHealth() - normal[0] * 1.15) < .1,
                    "Drive damage " + (poweredHp[0] - powered[0].getHealth()) + " vs baseline " + normal[0]);
            d.spend(d.mana(), now(p));
        });
        h.runAfterDelay(60, () -> {
            h.assertTrue(!PowerUps.active(p) && p.hasEffect(MobEffects.WEAKNESS), "Depletion ends Drive and drains the mage");
            d.setProgress(85, 0, 3);
            d.regen(d.maxMana());
            h.assertTrue(PowerUps.equip(p, FORCE), "A different power-up may be equipped");
            h.assertFalse(PowerUps.toggle(p), "Another power-up cannot bypass the shared cooldown");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step37")
    public static void whiteDriveBoostsDamageAndSharesCooldown(GameTestHelper h) {
        drive(h, School.WHITE_DRAGON_SLAYER, WHITE, "arcaneguilds:white_dragons_claw", 44, SHADOW);
    }

    @GameTest(template = "empty", batch = "step37")
    public static void shadowDriveBoostsDamageAndSharesCooldown(GameTestHelper h) {
        drive(h, School.SHADOW_DRAGON_SLAYER, SHADOW, "arcaneguilds:shadow_dragons_slash", 64, WHITE);
    }

    @GameTest(template = "empty", batch = "step37", timeoutTicks = 170)
    public static void demonizationExtendsIceAndDamagesSatanSoul(GameTestHelper h) {
        h.getLevel().getServer().setPvpAllowed(true);
        int y = 84;
        var p = mage(h, School.ICE_DEVIL_SLAYER, y, 1, 1, 84, 0);
        var demon = mage(h, School.DEMON, y, 1, 5, 80, 1);
        var witness = foe(h, 2, y, 5);
        h.assertFalse(PowerUps.equip(p, DEVIL), "Demonization opens at Prestige III");
        h.assertFalse(PowerUps.equip(demon, DEVIL), "A Demon mage cannot equip Demonization");
        data(p).setProgress(85, 0, 3);
        Stats.recompute(p);
        Casting.castPoolForTest(demon, "arcaneguilds:satan_soul_full");
        float[] before = {0}, firstHit = {0};
        String rage = "arcaneguilds:ice_devils_rage";
        h.runAfterDelay(65, () -> {
            h.assertTrue(Casting.hasForm(demon) && SlayerPassives.slays(demon, SlayerPassives.DEMONS),
                    "Held Satan Soul qualifies as a demon");
            before[0] = demon.getHealth();
            cast(p, rage, demon);
        });
        h.runAfterDelay(87, () -> {
            firstHit[0] = before[0] - demon.getHealth();
            h.assertTrue(firstHit[0] > 0, "The normal rage hits Satan Soul");
        });
        h.runAfterDelay(104, () -> {
            demon.moveTo(Vec3.atBottomCenterOf(h.absolutePos(at(1, y, 5))));
            witness.moveTo(Vec3.atBottomCenterOf(h.absolutePos(at(2, y, 5))));
            // The Satan Soul entrance shockwave and the first rage push the witness; in the air it keeps drifting.
            witness.setDeltaMovement(Vec3.ZERO);
            demon.setDeltaMovement(Vec3.ZERO);
            before[0] = demon.getHealth();
            h.assertTrue(PowerUps.equip(p, DEVIL) && PowerUps.toggle(p), "Ice Devil can Demonize at S");
            data(p).clearCooldownsForTest();
            cast(p, rage, demon);
        });
        h.runAfterDelay(128, () -> {
            h.assertTrue(Math.abs(before[0] - demon.getHealth() - firstHit[0] * 1.3) < .1,
                    "Demonization damage " + (before[0] - demon.getHealth()) + " vs baseline " + firstHit[0]);
            var slow = witness.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            h.assertTrue(slow != null && slow.getDuration() > 50 && slow.getDuration() <= 80,
                    "The ice slow was doubled to four seconds (slow " + (slow == null ? "none" : slow.getDuration())
                            + ", witness at " + witness.blockPosition() + " (placed at " + h.absolutePos(at(2, y, 5))
                            + "), alive " + witness.isAlive() + " " + witness.getRemovalReason()
                            + ", moving " + witness.getDeltaMovement() + ", hp " + witness.getHealth()
                            + ", demon at " + demon.blockPosition() + ", caster at " + p.blockPosition()
                            + ", enemy " + Casting.enemy(p, witness) + ")");
            PowerUps.stop(p, false);
            Casting.clear(p);
            Casting.clear(demon);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step37")
    public static void godsWrathAddsDamageAndPiercesDefence(GameTestHelper h) {
        int y = 104;
        var p = mage(h, School.FIRE_GOD_SLAYER, y, 1, 1, 84, 0);
        var defender = mage(h, School.WATER, y, 5, 1, 59, 0);
        var schoolData = data(p);
        h.assertFalse(PowerUps.equip(p, GOD), "God's Wrath opens at Prestige III");
        schoolData.setProgress(85, 0, 3);
        Stats.recompute(p);
        data(defender).setStat(Stat.DEFENSE, 70);
        double reduction = Stats.defenseReduction(defender);
        var damageSource = defender.damageSources().indirectMagic(p, p);
        // Between players the usual build's gain from every stat comes back out, see StatPower.even.
        var god = MagicKits.active().schools().get(School.FIRE_GOD_SLAYER.id);
        double even = com.arcaneguilds.magic.progress.StatPower.even(god.id(), god.statWeights(), god.role(), 85, 3, Stats.config());
        h.assertTrue(Math.abs(Casting.punch(defender, damageSource, 10) - 10 * even * (1 - reduction)) < .001,
                "Unpowered spells respect Defence");
        var first = foe(h, 1, y, 4);
        var second = foe(h, 4, y, 3);
        float firstHp = first.getHealth(), secondHp = second.getHealth();
        String supper = "arcaneguilds:fire_gods_supper";
        cast(p, supper, first);
        h.runAfterDelay(40, () -> {
            h.assertTrue(first.getHealth() < firstHp, "The unpowered strike lands");
            first.discard();
            h.assertTrue(PowerUps.equip(p, GOD) && PowerUps.toggle(p), "God's Wrath starts at S");
            h.assertTrue(Math.abs(Casting.punch(defender, damageSource, 10) - 10 * even * (1 - .8 * reduction)) < .001,
                    "God's Wrath ignores one fifth of the target's Defence");
            schoolData.clearCooldownsForTest();
            cast(p, supper, second);
        });
        h.runAfterDelay(61, () -> {
            h.assertTrue(Math.abs(secondHp - second.getHealth() - 1.25 * (firstHp - first.getHealth())) < .1,
                    "God's Wrath damage " + (secondHp - second.getHealth()) + " vs baseline " + (firstHp - first.getHealth()));
            PowerUps.stop(p, false);
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step37")
    public static void traitStacksWithMovementAndFullFormsButNeverAnotherPowerUp(GameTestHelper h) {
        var wind = mage(h, School.WIND, 124, 1, 1, 75, 2);
        var demon = mage(h, School.DEMON, 124, 6, 1, 80, 1);
        Casting.input(wind, "travel");
        Casting.castPoolForTest(demon, "arcaneguilds:satan_soul_full");
        h.runAfterDelay(24, () -> {
            h.assertTrue(TravelModes.activeMode(wind) != null && Casting.hasForm(demon),
                    "The movement form and full form started through their own entry points");
            h.assertTrue(PowerUps.equip(wind, STACK) && PowerUps.toggle(wind),
                    "A datapack can add a power-up usable on a movement mage");
            h.assertTrue(PowerUps.equip(demon, STACK) && PowerUps.toggle(demon),
                    "H stacks with the held full form");
            h.assertFalse(PowerUps.equip(wind, STACK), "The equipped slot cannot be replaced during a power-up");
            h.assertTrue(PowerUps.active(wind) && TravelModes.activeMode(wind) != null
                    && PowerUps.active(demon) && Casting.hasForm(demon), "Both other forms remain active");
            h.assertTrue(PowerUps.toggle(wind) && TravelModes.activeMode(wind) != null, "H only toggles the power-up slot");
            data(demon).unbind();
        });
        h.runAfterDelay(28, () -> {
            h.assertFalse(PowerUps.active(demon), "Leaving a magic clears its power-up");
            Casting.clear(wind);
            Casting.clear(demon);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step37")
    public static void transformingEitherSlayerDisablesSameElementImmunity(GameTestHelper h) {
        var a = mage(h, School.FIRE_DRAGON_SLAYER, 144, 1, 1, 85, 3);
        var b = mage(h, School.FIRE_DRAGON_SLAYER, 144, 1, 5, 85, 3);
        var roar = MagicKits.active().move("arcaneguilds:fire_dragons_roar");
        h.assertTrue(SlayerPassives.spell(a, b, roar), "Unpowered same-element Slayers absorb the spell");
        h.assertTrue(PowerUps.equip(a, FORCE) && PowerUps.toggle(a), "One Slayer powers up");
        h.assertTrue(!SlayerPassives.spell(a, b, roar) && !SlayerPassives.spell(b, a, roar),
                "The power-up disables immunity for both attack directions");
        h.assertTrue(SlayerPassives.vanilla(a, a.damageSources().lava()), "Vanilla element immunity still works");
        a.kill();
        h.runAfterDelay(2, () -> {
            h.assertFalse(PowerUps.active(a), "Death ends the power-up");
            h.assertTrue(data(a).lost().powerupReady() > now(a), "Death still starts the shared cooldown");
            h.succeed();
        });
    }

    /** Evan's pick 4 (Dec 13): eat your element at low health and burst into your power-up, once a day. */
    @GameTest(template = "empty", batch = "step37_polish")
    public static void eatingYourElementAtLowHealthStartsThePowerUp(GameTestHelper h) {
        var p = mage(h, School.FIRE_DRAGON_SLAYER, 200, 1, 1, 85, 3);
        var d = data(p);
        h.assertTrue(PowerUps.equip(p, FORCE), "Dragon Force equips at S");
        d.setLost(d.lost().withPowerUp(FORCE, now(p) + PowerUps.COOLDOWN));
        h.assertTrue(SlayerPassives.vanilla(p, p.damageSources().lava()), "Lava feeds the Fire Slayer");
        h.assertFalse(PowerUps.active(p), "Eating at full health is only a meal");
        p.setHealth(p.getMaxHealth() * .25f);
        d.regen(d.maxMana());
        float mana = d.mana();
        h.assertTrue(SlayerPassives.vanilla(p, p.damageSources().lava()), "Lava still feeds the Fire Slayer");
        h.assertTrue(PowerUps.active(p), "Eating fire at low health bursts into Dragon Force past the shared cooldown");
        h.assertTrue(d.mana() >= mana - .01f, "The feast pays no start cost");
        h.assertTrue(d.lost().feastReady() == now(p) + PowerUps.FEAST_COOLDOWN, "The feast comes back in a day");
        PowerUps.toggle(p);
        d.setLost(d.lost().withPowerUp(FORCE, 0));
        h.assertTrue(SlayerPassives.vanilla(p, p.damageSources().lava()) && !PowerUps.active(p),
                "Only once a day");
        Casting.clear(p);
        h.succeed();
    }

    /** Evan's pick 5 (Dec 13): the first spell that lands in a power-up bursts onto the foes round its target. */
    @GameTest(template = "empty", batch = "step37_polish", timeoutTicks = 80)
    public static void firstSpellInAPowerUpBursts(GameTestHelper h) {
        int y = 216;
        var p = mage(h, School.FIRE_DRAGON_SLAYER, y, 1, 1, 85, 3);
        var target = foe(h, 1, y, 4);
        var beside = foe(h, 3, y, 4);
        float targetHp = target.getHealth(), besideHp = beside.getHealth(), casterHp = p.getHealth();
        h.assertTrue(PowerUps.equip(p, FORCE) && PowerUps.toggle(p), "Dragon Force starts");
        var fist = "arcaneguilds:fire_dragons_iron_fist";
        cast(p, fist, target);
        float[] after = {0};
        h.runAfterDelay(14, () -> {
            float hit = targetHp - target.getHealth();
            h.assertTrue(hit > 0, "The fist lands");
            h.assertTrue(Math.abs(besideHp - beside.getHealth() - hit * PowerUps.FINISHER_SHARE) < .1f,
                    "The burst hits the foe beside the target for half the hit");
            h.assertTrue(p.getHealth() == casterHp, "The burst leaves its caster unharmed");
            after[0] = beside.getHealth();
            d(p).regen(d(p).maxMana());
        });
        h.runAfterDelay(28, () -> cast(p, fist, target));
        h.runAfterDelay(44, () -> {
            h.assertTrue(beside.getHealth() == after[0], "Only the first spell bursts");
            PowerUps.toggle(p);
            Casting.clear(p);
            h.succeed();
        });
    }

    private static MagicData d(ServerPlayer p) { return data(p); }

    /** Evan's pick 1 (Dec 13, round 2): the first second of a power-up is its eruption; no spells until it ends. */
    @GameTest(template = "empty", batch = "step37_polish", timeoutTicks = 60)
    public static void powerUpEruptsBeforeYouCanCast(GameTestHelper h) {
        int y = 232;
        var p = mage(h, School.FIRE_DRAGON_SLAYER, y, 1, 1, 85, 3);
        var target = foe(h, 1, y, 4);
        float hp = target.getHealth();
        var fist = "arcaneguilds:fire_dragons_iron_fist";
        h.assertTrue(PowerUps.equip(p, FORCE) && PowerUps.toggle(p), "Dragon Force starts");
        h.assertTrue(PowerUps.transforming(p), "The power-up erupts first");
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        Casting.castPoolForTest(p, fist);
        h.runAfterDelay(14, () -> {
            h.assertTrue(target.getHealth() == hp, "No spell during the eruption");
            h.assertTrue(PowerUps.transforming(p), "Still erupting at 14 ticks");
        });
        h.runAfterDelay(PowerUps.ERUPT_TICKS, () -> {
            h.assertFalse(PowerUps.transforming(p), "The eruption ends after a second");
            p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
            Casting.castPoolForTest(p, fist);
        });
        h.runAfterDelay(PowerUps.ERUPT_TICKS + 14, () -> {
            h.assertTrue(target.getHealth() < hp, "Spells work once the eruption is over");
            PowerUps.toggle(p);
            Casting.clear(p);
            h.succeed();
        });
    }
}
