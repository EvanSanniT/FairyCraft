package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.ChainTracker;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.ReactionTracker;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.progress.XpCurve;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Step 3.11 GameTests: 3-move school chains and two-caster element reactions. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step311Tests {
    private static final String FIRE_BLAST = "arcaneguilds:fire_blast";
    private static final String PURPLE_NET = "arcaneguilds:purple_net";
    private static final String BLUE_FIRE = "arcaneguilds:blue_fire";

    private static ServerPlayer mage(GameTestHelper h, School school, BlockPos pos) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(pos)));
        p.setNoGravity(true);
        var d = PlayerStore.INSTANCE.magic(p);
        if (school.lostMagic) d.rebind(school);
        else d.bind(school, 0);
        d.setProgress(63, XpCurve.xpForLevel(63, 0, MagicKits.progression()), 0);
        d.recomputeAutoStats(MagicKits.stats());
        d.regen(d.maxMana());
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        return p;
    }

    private static void refill(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        d.regen(d.maxMana());
    }

    private static void equipFireChainBar(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        LoadoutRules.learn(MagicKits.active(), d, BLUE_FIRE);
        d.setLoadout(d.loadout().withSlots(List.of(FIRE_BLAST, PURPLE_NET, BLUE_FIRE)));
    }

    private static Creeper targetMob(GameTestHelper h, BlockPos pos) {
        var mob = h.spawnWithNoFreeWill(EntityType.CREEPER, pos);
        mob.setNoGravity(true);
        var maxHp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) maxHp.setBaseValue(2000.0);
        var kb = mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) kb.setBaseValue(1.0);
        mob.setHealth(2000.0f);
        h.getLevel().setBlockAndUpdate(mob.blockPosition().below(), Blocks.STONE.defaultBlockState());
        return mob;
    }

    private static void aim(ServerPlayer caster, Vec3 target) {
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, target);
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 200)
    public static void chainThreeDifferentMovesBoostsThirdHitByTwentyFivePercent(GameTestHelper h) {
        var p = mage(h, School.FIRE, new BlockPos(2, 2, 1));
        equipFireChainBar(p);
        var baselineMob = targetMob(h, new BlockPos(2, 2, 3));
        var chainMob = targetMob(h, new BlockPos(2, 2, 3));
        float casterHp = p.getHealth();

        // Measure unchained Blue Fire hit first, then reset ChainTracker.
        aim(p, baselineMob.getBoundingBox().getCenter());
        float hpBaseBefore = baselineMob.getHealth();
        Casting.input(p, "slot3");
        Casting.input(p, "start3");

        h.runAfterDelay(24, () -> {
            float baseDamage = hpBaseBefore - baselineMob.getHealth();
            h.assertTrue(baseDamage > 1f, "Baseline Blue Fire dealt damage: " + baseDamage);
            h.assertTrue(p.getHealth() >= casterHp, "Caster unhurt on baseline cast");
            baselineMob.discard();
            Casting.clear(p);
            PlayerStore.INSTANCE.magic(p).clearCooldownsForTest();
            ChainTracker.clear(p.getUUID());
            refill(p);

            // Cast 3 different moves within 80 ticks: Fire Blast (1), Purple Net (2), Blue Fire (3).
            aim(p, chainMob.getBoundingBox().getCenter());
            Casting.input(p, "start1");
            h.runAfterDelay(24, () -> {
                Casting.input(p, "start2");
                h.runAfterDelay(24, () -> {
                    float beforeThird = chainMob.getHealth();
                    Casting.input(p, "start3");
                    h.runAfterDelay(24, () -> {
                        float thirdDamage = beforeThird - chainMob.getHealth();
                        // Purple Net opened the foe up, but Blue Fire slows too and so never uses an opening.
                        float expected = baseDamage * 1.25f;
                        h.assertTrue(Math.abs(thirdDamage - expected) < 0.25f,
                                "3rd hit deals +25% (got " + thirdDamage + ", expected " + expected + ")");
                        h.assertTrue(ChainTracker.snapshot(p.getUUID(), h.getLevel().getServer().overworld().getGameTime()).count() == 0,
                                "Chain counter resets after 3rd hit");
                        h.assertTrue(p.getHealth() >= casterHp, "Caster unhurt after 3-hit chain");
                        Casting.clear(p);
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 200)
    public static void chainSameMoveThreeTimesDoesNotChain(GameTestHelper h) {
        var p = mage(h, School.FIRE, new BlockPos(2, 2, 1));
        equipFireChainBar(p);
        var mob = targetMob(h, new BlockPos(2, 2, 3));
        float casterHp = p.getHealth();
        aim(p, mob.getBoundingBox().getCenter());
        float hp0 = mob.getHealth();
        Casting.input(p, "start1");

        h.runAfterDelay(28, () -> {
            float hit1 = hp0 - mob.getHealth();
            h.assertTrue(hit1 > 1f, "First Fire Blast hit");
            Casting.input(p, "start1");
            h.runAfterDelay(28, () -> {
                float before3 = mob.getHealth();
                Casting.input(p, "start1");
                h.runAfterDelay(28, () -> {
                    float hit3 = before3 - mob.getHealth();
                    h.assertTrue(Math.abs(hit3 - hit1) < 0.2f,
                            "Same move 3 times gets no +25% bonus (hit1=" + hit1 + ", hit3=" + hit3 + ")");
                    h.assertTrue(p.getHealth() >= casterHp, "Caster unhurt");
                    Casting.clear(p);
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 240)
    public static void chainBrokenByWindowDoesNotTrigger(GameTestHelper h) {
        var p = mage(h, School.FIRE, new BlockPos(2, 2, 1));
        equipFireChainBar(p);
        var baseMob = targetMob(h, new BlockPos(2, 2, 3));
        float casterHp = p.getHealth();
        aim(p, baseMob.getBoundingBox().getCenter());
        float hpBase = baseMob.getHealth();
        Casting.input(p, "start3");

        h.runAfterDelay(24, () -> {
            float baseDamage = hpBase - baseMob.getHealth();
            baseMob.discard();
            Casting.clear(p);
            PlayerStore.INSTANCE.magic(p).clearCooldownsForTest();
            ChainTracker.clear(p.getUUID());
            refill(p);

            var mob = targetMob(h, new BlockPos(2, 2, 3));
            aim(p, mob.getBoundingBox().getCenter());
            Casting.input(p, "start1");
            h.runAfterDelay(24, () -> {
                Casting.input(p, "start2");
                // Wait 90 ticks (> 80-tick window) before 3rd move so the chain breaks cleanly.
                h.runAfterDelay(90, () -> {
                    float before3 = mob.getHealth();
                    Casting.input(p, "start3");
                    h.runAfterDelay(24, () -> {
                        float dmg3 = before3 - mob.getHealth();
                        h.assertTrue(Math.abs(dmg3 - baseDamage) < 0.25f,
                                "Broken chain gets no +25% (got " + dmg3 + ", base " + baseDamage + ")");
                        h.assertTrue(ChainTracker.snapshot(p.getUUID(), h.getLevel().getServer().overworld().getGameTime()).count() == 1,
                                "Fresh chain starts at 1 after expired window");
                        h.assertTrue(p.getHealth() >= casterHp, "Caster unhurt");
                        Casting.clear(p);
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 180)
    public static void fireThenWindFromTwoCastersTriggersFirestormWithoutHurtingCasters(GameTestHelper h) {
        var fireMage = mage(h, School.FIRE, new BlockPos(1, 2, 1));
        var windMage = mage(h, School.WIND, new BlockPos(3, 2, 1));
        var target = targetMob(h, new BlockPos(2, 2, 3));
        var bystander = targetMob(h, new BlockPos(0, 2, 3)); // 2 blocks west of target, out of line-of-fire
        float hpFire = fireMage.getHealth(), hpWind = windMage.getHealth();

        aim(fireMage, target.getBoundingBox().getCenter());
        Casting.input(fireMage, "start1");

        h.runAfterDelay(12, () -> {
            float bystanderBefore = bystander.getHealth();
            aim(windMage, target.getBoundingBox().getCenter());
            Casting.input(windMage, "start1");
            h.runAfterDelay(16, () -> {
                h.assertTrue(bystander.getHealth() < bystanderBefore,
                        "Firestorm burst damaged nearby mob within 3 blocks");
                h.assertTrue(fireMage.getHealth() >= hpFire, "Fire caster unhurt by Firestorm");
                h.assertTrue(windMage.getHealth() >= hpWind, "Wind caster unhurt by Firestorm");
                Casting.clear(fireMage);
                Casting.clear(windMage);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 160)
    public static void waterThenLightningStunsTarget(GameTestHelper h) {
        var waterMage = mage(h, School.WATER, new BlockPos(1, 2, 1));
        var lightningMage = mage(h, School.LIGHTNING, new BlockPos(3, 2, 1));
        var target = targetMob(h, new BlockPos(2, 2, 3));
        float hpW = waterMage.getHealth(), hpL = lightningMage.getHealth();

        aim(waterMage, target.getBoundingBox().getCenter());
        Casting.input(waterMage, "slot2");
        Casting.input(waterMage, "start2"); // water_slicer (water, no stun)

        h.runAfterDelay(10, () -> {
            aim(lightningMage, target.getBoundingBox().getCenter());
            Casting.input(lightningMage, "start1"); // yuri_lightning_magic (lightning, no stun)
            h.runAfterDelay(12, () -> {
                h.assertTrue(Casting.isStunned(target), "Shock stuns target after water + lightning");
                h.assertTrue(waterMage.getHealth() >= hpW, "Water caster unhurt");
                h.assertTrue(lightningMage.getHealth() >= hpL, "Lightning caster unhurt");
                h.runAfterDelay(14, () -> {
                    h.assertFalse(Casting.isStunned(target), "Shock stun expires after 10 ticks");
                    Casting.clear(waterMage);
                    Casting.clear(lightningMage);
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 220)
    public static void reactionFortyTickCooldownHolds(GameTestHelper h) {
        var fireMage = mage(h, School.FIRE, new BlockPos(1, 2, 1));
        var windMage = mage(h, School.WIND, new BlockPos(3, 2, 1));
        var target = targetMob(h, new BlockPos(2, 2, 3));
        var bystander = targetMob(h, new BlockPos(0, 2, 3));
        float hpF = fireMage.getHealth(), hpW = windMage.getHealth();

        aim(fireMage, target.getBoundingBox().getCenter());
        Casting.input(fireMage, "start1");
        h.runAfterDelay(12, () -> {
            aim(windMage, target.getBoundingBox().getCenter());
            Casting.input(windMage, "start1");
            h.runAfterDelay(16, () -> {
                float afterFirstBurst = bystander.getHealth();
                h.assertTrue(afterFirstBurst < 1024f, "First Firestorm hit bystander (hp=" + afterFirstBurst + ")");
                Casting.clear(fireMage);
                Casting.clear(windMage);
                refill(fireMage);
                refill(windMage);

                // Second fire + wind inside the 40-tick reaction cooldown must NOT trigger Firestorm.
                aim(fireMage, target.getBoundingBox().getCenter());
                Casting.input(fireMage, "start1");
                h.runAfterDelay(10, () -> {
                    aim(windMage, target.getBoundingBox().getCenter());
                    Casting.input(windMage, "start1");
                    h.runAfterDelay(16, () -> {
                        h.assertTrue(bystander.getHealth() == afterFirstBurst,
                                "40-tick reaction cooldown prevents back-to-back Firestorm (before=" + afterFirstBurst
                                        + ", after=" + bystander.getHealth() + ", targetHp=" + target.getHealth() + ")");

                        // After >= 40 ticks, a new fire + wind pair triggers again.
                        h.runAfterDelay(26, () -> {
                            refill(fireMage);
                            refill(windMage);
                            aim(fireMage, target.getBoundingBox().getCenter());
                            Casting.input(fireMage, "start1");
                            h.runAfterDelay(12, () -> {
                                aim(windMage, target.getBoundingBox().getCenter());
                                Casting.input(windMage, "start1");
                                h.runAfterDelay(16, () -> {
                                    h.assertTrue(bystander.getHealth() < afterFirstBurst,
                                            "Firestorm fires again once 40-tick cooldown expires");
                                    h.assertTrue(fireMage.getHealth() >= hpF && windMage.getHealth() >= hpW,
                                            "Casters unhurt");
                                    Casting.clear(fireMage);
                                    Casting.clear(windMage);
                                    h.succeed();
                                });
                            });
                        });
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 220)
    public static void differentGuildsHittingPlayerMakeNoReaction(GameTestHelper h) {
        var server = h.getLevel().getServer();
        boolean oldPvp = server.isPvpAllowed();
        server.setPvpAllowed(true);

        var fireMage = mage(h, School.FIRE, new BlockPos(1, 2, 1));
        var windMage = mage(h, School.WIND, new BlockPos(3, 2, 1));
        var victim = mage(h, School.ICE_MAKE, new BlockPos(2, 2, 3));
        var vmax = victim.getAttribute(Attributes.MAX_HEALTH);
        if (vmax != null) vmax.setBaseValue(2000.0);
        var vkb = victim.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (vkb != null) vkb.setBaseValue(1.0);
        victim.setHealth(2000.0f);
        var bystander = targetMob(h, new BlockPos(0, 2, 3));

        GuildData guilds = GuildData.get(server);
        var guildA = guilds.create("GuildA-" + fireMage.getStringUUID().substring(0, 6), fireMage.getUUID());
        guilds.create("GuildB-" + windMage.getStringUUID().substring(0, 6), windMage.getUUID());

        float hpF = fireMage.getHealth(), hpW = windMage.getHealth();
        float bystanderBefore = bystander.getHealth();

        aim(fireMage, victim.getBoundingBox().getCenter());
        Casting.input(fireMage, "start1");
        h.runAfterDelay(12, () -> {
            aim(windMage, victim.getBoundingBox().getCenter());
            Casting.input(windMage, "start1");
            h.runAfterDelay(16, () -> {
                h.assertTrue(bystander.getHealth() == bystanderBefore,
                        "Different guilds hitting a player must not trigger Firestorm");
                h.assertTrue(fireMage.getHealth() >= hpF && windMage.getHealth() >= hpW, "Casters unhurt");

                // Contrast: putting both casters in the same guild allows the reaction on victim after cooldown/window.
                guilds.addMember(guildA, windMage.getUUID());
                h.runAfterDelay(45, () -> {
                    refill(fireMage);
                    refill(windMage);
                    aim(fireMage, victim.getBoundingBox().getCenter());
                    Casting.input(fireMage, "start1");
                    h.runAfterDelay(12, () -> {
                        aim(windMage, victim.getBoundingBox().getCenter());
                        Casting.input(windMage, "start1");
                        h.runAfterDelay(16, () -> {
                            h.assertTrue(bystander.getHealth() < bystanderBefore,
                                    "Same guild allies trigger Firestorm on enemy player");
                            server.setPvpAllowed(oldPvp);
                            Casting.clear(fireMage);
                            Casting.clear(windMage);
                            Casting.clear(victim);
                            h.succeed();
                        });
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 140)
    public static void freezeReactionBindsTarget(GameTestHelper h) {
        var iceMage = mage(h, School.ICE_MAKE, new BlockPos(1, 2, 1));
        var waterMage = mage(h, School.WATER, new BlockPos(3, 2, 1));
        var freezeMob = targetMob(h, new BlockPos(2, 2, 3));
        float hpI = iceMage.getHealth(), hpW = waterMage.getHealth();

        aim(iceMage, freezeMob.getBoundingBox().getCenter());
        Casting.input(iceMage, "start1"); // ice_make_eagle (ice starter)
        h.runAfterDelay(15, () -> {
            aim(waterMage, freezeMob.getBoundingBox().getCenter());
            Casting.input(waterMage, "slot2");
            Casting.input(waterMage, "start2"); // water_slicer (water starter)
            h.runAfterDelay(14, () -> {
                h.assertTrue(Casting.isPinned(freezeMob), "Freeze binds target");
                h.assertTrue(iceMage.getHealth() >= hpI && waterMage.getHealth() >= hpW, "Casters unhurt");
                Casting.clear(iceMage);
                Casting.clear(waterMage);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 140)
    public static void steamReactionBlindsTarget(GameTestHelper h) {
        var iceMage = mage(h, School.ICE_MAKE, new BlockPos(1, 2, 1));
        var fireMage = mage(h, School.FIRE, new BlockPos(3, 2, 1));
        var steamMob = targetMob(h, new BlockPos(2, 2, 3));
        float hpI = iceMage.getHealth(), hpF = fireMage.getHealth();

        aim(iceMage, steamMob.getBoundingBox().getCenter());
        Casting.input(iceMage, "start1"); // ice_make_eagle (ice starter)
        h.runAfterDelay(14, () -> {
            aim(fireMage, steamMob.getBoundingBox().getCenter());
            Casting.input(fireMage, "start1"); // fire_blast (fire starter)
            h.runAfterDelay(16, () -> {
                h.assertTrue(steamMob.hasEffect(MobEffects.BLINDNESS), "Steam blinds target");
                h.assertTrue(iceMage.getHealth() >= hpI && fireMage.getHealth() >= hpF, "Casters unhurt");
                Casting.clear(iceMage);
                Casting.clear(fireMage);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 140)
    public static void eclipseReactionBoostsDamageTaken(GameTestHelper h) {
        var whiteMage = mage(h, School.WHITE_DRAGON_SLAYER, new BlockPos(1, 2, 2));
        var shadowMage = mage(h, School.SHADOW_DRAGON_SLAYER, new BlockPos(3, 2, 2));
        var eclipseMob = targetMob(h, new BlockPos(2, 2, 3));
        float hpW = whiteMage.getHealth(), hpS = shadowMage.getHealth();

        aim(whiteMage, eclipseMob.getBoundingBox().getCenter());
        Casting.input(whiteMage, "start1");
        h.runAfterDelay(14, () -> {
            aim(shadowMage, eclipseMob.getBoundingBox().getCenter());
            Casting.input(shadowMage, "start2");
            h.runAfterDelay(16, () -> {
                long now = h.getLevel().getServer().overworld().getGameTime();
                h.assertTrue(Math.abs(ReactionTracker.damageMultiplier(eclipseMob, now) - 1.10f) < 0.01f,
                        "Eclipse applies +10% damage taken for 3 s");
                h.assertTrue(whiteMage.getHealth() >= hpW && shadowMage.getHealth() >= hpS, "Casters unhurt");
                Casting.clear(whiteMage);
                Casting.clear(shadowMage);
                h.succeed();
            });
        });
    }

    private static final String SHADOW_ROAR = "arcaneguilds:shadow_dragons_roar";

    /** Damage of a Shadow Dragon's Roar on a fresh target, cast 15 ticks after {@code before}. */
    private static void roarAfter(GameTestHelper h, ServerPlayer p, String before, java.util.function.Consumer<Float> then) {
        Vec3 spot = p.position();
        Casting.clear(p);
        PlayerStore.INSTANCE.magic(p).clearCooldownsForTest();
        refill(p);
        var mob = targetMob(h, new BlockPos(2, 2, 3));
        aim(p, mob.getBoundingBox().getCenter());
        if (!before.isEmpty()) Casting.input(p, before);
        h.runAfterDelay(15, () -> {
            p.moveTo(spot);
            p.setDeltaMovement(Vec3.ZERO);
            aim(p, mob.getBoundingBox().getCenter());
            float hp = mob.getHealth();
            Casting.input(p, "start1");
            h.runAfterDelay(30, () -> {
                float dealt = hp - mob.getHealth();
                mob.discard();
                then.accept(dealt);
            });
        });
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 200)
    public static void movementSpellFromTheBarOpensButTheDodgeKeyDoesNot(GameTestHelper h) {
        var p = mage(h, School.SHADOW_DRAGON_SLAYER, new BlockPos(2, 2, 1));
        var d = PlayerStore.INSTANCE.magic(p);
        LoadoutRules.learn(MagicKits.active(), d, "arcaneguilds:shadow_step");
        d.setLoadout(d.loadout().withSlots(List.of(SHADOW_ROAR, "arcaneguilds:shadow_step")));
        roarAfter(h, p, "", plain -> {
            h.assertTrue(plain > 1f, "Roar dealt damage: " + plain);
            roarAfter(h, p, "dodge", dodged -> {
                h.assertTrue(Math.abs(dodged - plain) < 0.25f, "The dodge key opens nothing: " + dodged + " vs " + plain);
                roarAfter(h, p, "start2", opened -> {
                    double more = FairFights.openingDamage(FairFights.Opening.MOVEMENT);
                    h.assertTrue(Math.abs(opened - plain * more) < 0.25f,
                            "Shadow Step opens the foe up: " + opened + " vs " + plain + " x " + more);
                    Casting.clear(p);
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step311", timeoutTicks = 200)
    public static void twoDifferentSchoolsHitHarderTogether(GameTestHelper h) {
        var p = mage(h, School.SHADOW_DRAGON_SLAYER, new BlockPos(3, 2, 1));
        var fire = mage(h, School.FIRE, new BlockPos(1, 2, 1));
        var d = PlayerStore.INSTANCE.magic(p);
        d.setLoadout(d.loadout().withSlots(List.of(SHADOW_ROAR)));
        var mob = targetMob(h, new BlockPos(2, 2, 3));
        float full = mob.getHealth();
        aim(fire, mob.getBoundingBox().getCenter());
        Casting.input(fire, "start1");
        h.runAfterDelay(50, () -> {
            aim(p, mob.getBoundingBox().getCenter());
            float hp = mob.getHealth();
            h.assertTrue(hp < full, "Fire Blast hit first");
            Casting.input(p, "start1");
            h.runAfterDelay(30, () -> {
                float dealt = hp - mob.getHealth();
                mob.discard();
                Casting.clear(fire);
                roarAfter(h, p, "", plain -> {
                    h.assertTrue(plain > 1f && Math.abs(dealt - plain * (1 + ReactionTracker.COMBO_BONUS)) < 0.25f,
                            "Fire then dark is a combo: " + dealt + " vs " + plain);
                    Casting.clear(p);
                    h.succeed();
                });
            });
        });
    }
}
