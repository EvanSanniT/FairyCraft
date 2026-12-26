package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.LostSources;
import com.arcaneguilds.magic.TeacherSpawns;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Consumer;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step35Tests {
    private static final School ICE = School.ICE_DEVIL_SLAYER;
    private static final School SKY = School.SKY_GOD_SLAYER;
    private static final School LIGHTNING = School.LIGHTNING_GOD_SLAYER;
    private static final School FIRE = School.FIRE_GOD_SLAYER;

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 0, z);
    }

    // The shared structures are only 5 blocks wide; 24-block lanes can overlap other tests in the batch.
    private static int arenaHeight(MoveDef move) {
        int school = switch (move.school()) {
            case "arcaneguilds:ice_devil_slayer" -> 0;
            case "arcaneguilds:sky_god_slayer" -> 1;
            case "arcaneguilds:lightning_god_slayer" -> 2;
            case "arcaneguilds:fire_god_slayer" -> 3;
            default -> throw new IllegalArgumentException(move.school());
        };
        return 12 + (school * 4 + move.slot() - 1) * 8;
    }

    private static ServerPlayer mage(GameTestHelper h, School school, int height, int x, int z) {
        var player = MagicTrainingTests.survivalPlayer(h);
        player.moveTo(Vec3.atBottomCenterOf(h.absolutePos(at(x, z).above(height))));
        player.setNoGravity(true);
        var data = PlayerStore.INSTANCE.magic(player);
        h.assertTrue(data.bind(School.FIRE, 0), "The mage can pick its initial school");
        LostMagic.switchSchool(data, school);
        Power.syncAttributes(player);
        player.getFoodData().setFoodLevel(17);
        return player;
    }

    private static Creeper foe(GameTestHelper h, int height, int x, int z) {
        var foe = h.spawnWithNoFreeWill(EntityType.CREEPER, at(x, z).above(height));
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        foe.setHealth(foe.getMaxHealth());
        foe.setNoGravity(true);
        return foe;
    }

    private static MoveDef move(GameTestHelper h, String id) {
        var move = MagicKits.catalog().move("arcaneguilds:" + id);
        h.assertTrue(move != null, "Missing " + id);
        return move;
    }

    private static void aim(ServerPlayer p, Vec3 at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
    }

    private static void cooldown(GameTestHelper h, ServerPlayer caster, MoveDef move, long start) {
        h.assertTrue(PlayerStore.INSTANCE.magic(caster).readyAt(move) >= start + move.cooldownTicks(),
                move.id() + " applies its cooldown");
    }

    private static void attack(GameTestHelper h, School school, String id, BlockPos secondAt, boolean area,
                               int settle, Consumer<Creeper> extra) {
        var m = move(h, id);
        int height = arenaHeight(m);
        var p = mage(h, school, height, 1, 1);
        var first = foe(h, height, 1, 4);
        var second = foe(h, height, secondAt.getX(), secondAt.getZ());
        var outside = foe(h, height, 7, 1);
        float hp = p.getHealth(), firstHp = first.getHealth(), secondHp = second.getHealth(), outsideHp = outside.getHealth();
        aim(p, first.getBoundingBox().getCenter());
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + settle, () -> {
            h.assertTrue(first.getHealth() < firstHp, id + " hits the aimed target");
            h.assertTrue((second.getHealth() < secondHp) == area, id + " hits only its intended target set");
            h.assertTrue(outside.getHealth() == outsideHp, id + " misses the distant target, HP " + outside.getHealth());
            h.assertTrue(p.getHealth() == hp, id + " never hurts its caster, HP " + p.getHealth());
            cooldown(h, p, m, start);
            extra.accept(first);
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step35")
    public static void iceSword(GameTestHelper h) {
        attack(h, ICE, "ice_devils_zeroth_long_sword", at(3, 4), false, 3, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void iceRage(GameTestHelper h) {
        attack(h, ICE, "ice_devils_rage", at(2, 5), true, 4, target -> h.assertTrue(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Rage slows foes"));
    }

    @GameTest(template = "empty", batch = "step35")
    public static void iceFist(GameTestHelper h) {
        attack(h, ICE, "ice_devils_zeroth_destruction_fist", at(3, 4), false, 3, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void glitteringIce(GameTestHelper h) {
        attack(h, ICE, "glittering_ice", at(2, 3), true, 3, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void boreas(GameTestHelper h) {
        attack(h, SKY, "heavenly_gods_boreas", at(1, 6), false, 8, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void skyBellow(GameTestHelper h) {
        attack(h, SKY, "sky_gods_bellow", at(2, 5), true, 4, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void heavenlyDance(GameTestHelper h) {
        attack(h, SKY, "heavenly_gods_dance", at(2, 3), true, 3, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void blackLightningCannon(GameTestHelper h) {
        attack(h, LIGHTNING, "black_lightning_cannon_120mm", at(1, 6), false, 8, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void lightningBellow(GameTestHelper h) {
        attack(h, LIGHTNING, "lightning_gods_bellow", at(2, 5), true, 4, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void blackLightningBall(GameTestHelper h) {
        attack(h, LIGHTNING, "black_lightning_ball", at(1, 6), false, 8, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void fireSupper(GameTestHelper h) {
        attack(h, FIRE, "fire_gods_supper", at(3, 4), false, 3, target -> h.assertTrue(Casting.isPinned(target), "The jaws pin their target"));
    }

    @GameTest(template = "empty", batch = "step35")
    public static void fireBellow(GameTestHelper h) {
        attack(h, FIRE, "fire_gods_bellow", at(2, 5), true, 4, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void kagutsuchi(GameTestHelper h) {
        attack(h, FIRE, "fire_gods_kagutsuchi", at(2, 3), true, 3, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void fireScythe(GameTestHelper h) {
        attack(h, FIRE, "fire_gods_scythe", at(3, 4), false, 3, target -> {});
    }

    @GameTest(template = "empty", batch = "step35")
    public static void godSlayerHeal(GameTestHelper h) {
        var m = move(h, "god_slayer_heal");
        int height = arenaHeight(m);
        var p = mage(h, SKY, height, 1, 1);
        var ally = mage(h, SKY, height, 1, 4);
        var board = h.getLevel().getScoreboard();
        var team = board.addPlayerTeam("step35_heal");
        board.addPlayerToTeam(p.getScoreboardName(), team);
        board.addPlayerToTeam(ally.getScoreboardName(), team);
        var foe = foe(h, height, 2, 3);
        float hp = p.getHealth(), foeHp = foe.getHealth(), allyHp = ally.getMaxHealth() - 10;
        ally.setHealth(allyHp);
        aim(p, ally.getBoundingBox().getCenter());
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(20, () -> h.assertTrue(ally.getHealth() == allyHp, "Healing has a long wind-up"));
        h.runAfterDelay(m.windupTicks() + 3, () -> {
            h.assertTrue(ally.getHealth() == allyHp + 6, "The targeted ally recovers 6 HP");
            h.assertTrue(p.getHealth() == hp && foe.getHealth() == foeHp, "The heal hurts nobody");
            cooldown(h, p, m, start);
            board.removePlayerTeam(team);
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step35", timeoutTicks = 100)
    public static void lightningArmour(GameTestHelper h) {
        var m = move(h, "lightning_gods_armour");
        int height = arenaHeight(m);
        var p = mage(h, LIGHTNING, height, 1, 1);
        var target = foe(h, height, 1, 4);
        var source = p.damageSources().mobAttack(target);
        float hp = p.getHealth(), targetHp = target.getHealth();
        float baseline = Casting.punch(p, source, 8);
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + 4, () -> {
            h.assertTrue(Math.abs(Casting.punch(p, source, 8) - baseline * .8) < .001,
                    "Armour reduces damage taken by 20%");
            // Evan (Dec 12): the armour zaps a melee attacker for a small flat 3.
            h.assertTrue(p.getHealth() == hp, "The armour never hurts its wearer");
            h.assertTrue(target.getHealth() < targetHp && target.getHealth() >= targetHp - 3.01f,
                    "The armour shocks the melee attacker for 3, HP " + target.getHealth());
            cooldown(h, p, m, start);
        });
        h.runAfterDelay(m.windupTicks() + 62, () -> {
            h.assertTrue(Math.abs(Casting.punch(p, source, 8) - baseline) < .001, "Armour expires after 3 s");
            Casting.clear(p);
            h.succeed();
        });
    }
    @GameTest(template = "empty", batch = "step35_mirror_offer", timeoutTicks = 100)
    public static void mirrorDuelCastsAndOffersIceDevil(GameTestHelper h) {
        int height = 160;
        var p = mage(h, School.ICE_MAKE, height, 1, 1);
        var data = PlayerStore.INSTANCE.magic(p);
        // The learned projectile distinguishes the snapshot from the two starter slots.
        var lance = "arcaneguilds:ice_make_lance";
        data.setLoadout(new MagicData.Loadout(List.of(lance), List.of(), List.of(lance)));
        var source = LostSources.get("ice_devil_mirror");
        var mirror = TeacherSpawns.spawn(h.getLevel(), h.absolutePos(at(1, 4).above(height)), source);
        mirror.setNoGravity(true);
        mirror.setNoAi(true);
        LostSources.talk(p, mirror);
        h.assertFalse(mirror.duelling(), "The route requires Tartaros");
        // A newly joined player has 60 ticks of vanilla spawn invulnerability.
        h.runAfterDelay(65, () -> LostSources.talk(p, mirror));
        LostSources.setFlag(p, "tartaros_reached");
        LostSources.skipStep(p, "ice_devil_mirror");               // the five bosses before it
        float hp = p.getHealth();
        h.runAfterDelay(66, () -> h.assertTrue(mirror.duelling() && mirror.mirrorRank() == MageRank.C,
                "The mirror copies a D mage at rank C"));
        h.runAfterDelay(89, () -> {
            h.assertTrue(p.getHealth() < hp, "The stationary Mirror Demon lands the equipped projectile");
            var outsider = foe(h, height, 2, 3);
            h.assertTrue(com.arcaneguilds.magic.LostTeacher.arenaBlocks(p, p.damageSources().mobAttack(outsider)),
                    "The arena keeps outsiders from hitting the student");
            h.assertFalse(mirror.hurt(p.damageSources().mobAttack(outsider), 500), "Outsiders cannot hit the mirror");
            mirror.hurt(p.damageSources().playerAttack(p), 500);
            // Evan (Dec 12): beaten once, your father turns Ice Devil Slayer and you must beat that too.
            h.assertTrue(mirror.duelling() && mirror.mirrorPhase() == 2 && mirror.mirrorSchool() == ICE,
                    "The first win turns the Mirror Demon into an Ice Devil Slayer");
            h.assertTrue(Math.abs(mirror.getHealth() - mirror.getMaxHealth() * .75f) < .01f,
                    "The Devil Slayer round starts at three quarters health");
            h.assertTrue(data.lost().offer().isEmpty() || !data.lost().offer().equals(ICE.id),
                    "No offer until the Devil Slayer round is won too");
            mirror.hurt(p.damageSources().playerAttack(p), 500);
            h.assertTrue(!mirror.duelling() && data.lost().offer().equals(ICE.id), "Winning makes the Ice Devil offer");
            h.assertTrue(mirror.mirrorPhase() == 0, "The duel's looks reset afterwards");
            LostMagic.respond(p, "lost_review", ICE.id, data.revision);
            LostMagic.respond(p, "lost_accept", ICE.id, data.revision);
            h.assertTrue(data.school == ICE && mirror.isRemoved(), "Accepting teaches the kit and dismisses the teacher");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step35")
    public static void mirrorCapsAtSAndAddsTenPercentToStats(GameTestHelper h) {
        var p = mage(h, School.ICE_MAKE, 184, 1, 1);
        var data = PlayerStore.INSTANCE.magic(p);
        data.setProgress(MageRank.S.minLevel, 0, 0);
        data.setStat(Stat.HEALTH, 50);
        var mirror = ModRegistry.MIRROR_DEMON.get().create(h.getLevel());
        mirror.setSource("arcaneguilds:ice_devil_mirror");
        h.assertTrue(mirror.startDuel(p, 1), "The S-rank mirror starts a duel");
        h.assertTrue(mirror.mirrorRank() == MageRank.S, "The reflected rank stays at S");
        double expected = Stats.maxHealth(true, 55, Power.config(), Stats.config());
        h.assertTrue(Math.abs(mirror.getMaxHealth() - expected) < .001,
                "The mirror uses 55 Health points for a student's 50");
        mirror.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step35", timeoutTicks = 100)
    public static void fireGodBellowHurtsFireDragon(GameTestHelper h) {
        h.getLevel().getServer().setPvpAllowed(true);
        var m = move(h, "fire_gods_bellow");
        var p = mage(h, FIRE, 172, 1, 1);
        var dragon = mage(h, School.FIRE_DRAGON_SLAYER, 172, 1, 4);
        float casterHp = p.getHealth(), targetHp = dragon.getHealth();
        h.runAfterDelay(65, () -> {
            aim(p, dragon.getBoundingBox().getCenter());
            Casting.castPoolForTest(p, m);
        });
        h.runAfterDelay(65 + m.windupTicks() + 12, () -> {
            h.assertTrue(dragon.getHealth() < targetHp, "Black fire hits Fire Dragon Slayer");
            h.assertTrue(p.getHealth() == casterHp, "The Bellow leaves its caster unharmed");
            Casting.clear(p);
            h.succeed();
        });
    }

    /** Evan (Dec 12): at half health the mask cracks, once. */
    @GameTest(template = "empty", batch = "step35", timeoutTicks = 100)
    public static void mirrorMaskCracksAtHalfHealth(GameTestHelper h) {
        int height = 196;
        var p = mage(h, School.ICE_MAKE, height, 1, 1);
        var mirror = TeacherSpawns.spawn(h.getLevel(), h.absolutePos(at(1, 4).above(height)),
                LostSources.get("ice_devil_mirror"));
        mirror.setNoGravity(true);
        mirror.setNoAi(true);
        h.assertTrue(mirror.startDuel(p, 1), "The duel starts");
        h.runAfterDelay(3, () -> {
            h.assertTrue(mirror.mirrorPhase() == 0, "The mask holds above half health");
            mirror.setHealth(mirror.getMaxHealth() * .45f);
        });
        h.runAfterDelay(6, () -> {
            h.assertTrue(mirror.mirrorPhase() == 1 && mirror.duelling(), "The mask cracks below half health");
            mirror.discard();
            h.succeed();
        });
    }

    /** Evan (Dec 12): the Mirror Demon copies your held movement form while you hold it. */
    @GameTest(template = "empty", batch = "step35", timeoutTicks = 100)
    public static void mirrorCopiesHeldMovementForm(GameTestHelper h) {
        int height = 204;
        var p = mage(h, School.HIGH_SPEED, height, 1, 1);
        var data = PlayerStore.INSTANCE.magic(p);
        data.setProgress(20, 0, 2);
        var mirror = TeacherSpawns.spawn(h.getLevel(), h.absolutePos(at(1, 4).above(height)),
                LostSources.get("ice_devil_mirror"));
        mirror.setNoGravity(true);
        mirror.setNoAi(true);
        h.assertTrue(mirror.startDuel(p, 1), "The duel starts");
        double[] base = new double[1];
        h.runAfterDelay(2, () -> {
            base[0] = mirror.getAttributeValue(Attributes.MOVEMENT_SPEED);
            h.assertTrue(com.arcaneguilds.magic.TravelModes.use(p, data)
                    && com.arcaneguilds.magic.TravelModes.activeMode(p) != null, "High Speed: Run starts");
        });
        h.runAfterDelay(5, () -> {
            h.assertTrue(mirror.getAttributeValue(Attributes.MOVEMENT_SPEED) > base[0] * 1.2,
                    "The demon runs with your High Speed");
            com.arcaneguilds.magic.TravelModes.end(p, false);
        });
        h.runAfterDelay(8, () -> {
            h.assertTrue(Math.abs(mirror.getAttributeValue(Attributes.MOVEMENT_SPEED) - base[0]) < 1e-6,
                    "Letting go of the form lets go of the copy");
            com.arcaneguilds.magic.TravelModes.clear(p);
            mirror.discard();
            h.succeed();
        });
    }

    /** Evan (Dec 12): Devil Slayers hunt demons, and a Demon mage in Satan Soul counts as one. */
    @GameTest(template = "empty", batch = "step35", timeoutTicks = 100)
    public static void satanSoulCountsAsDemon(GameTestHelper h) {
        int height = 212;
        var p = mage(h, School.DEMON, height, 1, 1);
        var target = foe(h, height, 1, 4);
        h.assertFalse(com.arcaneguilds.magic.SlayerPassives.slays(p, com.arcaneguilds.magic.SlayerPassives.DEMONS),
                "A Demon mage out of form is no demon");
        aim(p, target.getBoundingBox().getCenter());
        var extinctor = move(h, "soul_extinctor");
        Casting.castPoolForTest(p, extinctor);
        h.runAfterDelay(extinctor.windupTicks() + 3, () -> {
            h.assertTrue(com.arcaneguilds.magic.SlayerPassives.slays(p, com.arcaneguilds.magic.SlayerPassives.DEMONS),
                    "In the mini Satan Soul they count as a demon");
            Casting.clear(p);
            h.succeed();
        });
    }

    /** Evan (Dec 12): God Slayer Heal stays on the ally its wind-up tethered, even if the healer looks away. */
    @GameTest(template = "empty", batch = "step35")
    public static void godSlayerHealFollowsTether(GameTestHelper h) {
        var m = move(h, "god_slayer_heal");
        int height = 220;
        var p = mage(h, SKY, height, 1, 1);
        var ally = mage(h, SKY, height, 1, 4);
        var board = h.getLevel().getScoreboard();
        var team = board.addPlayerTeam("step35_tether");
        board.addPlayerToTeam(p.getScoreboardName(), team);
        board.addPlayerToTeam(ally.getScoreboardName(), team);
        float allyHp = ally.getMaxHealth() - 10;
        ally.setHealth(allyHp);
        aim(p, ally.getBoundingBox().getCenter());
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(5, () -> aim(p, p.position().add(6, 1.6, 0)));
        h.runAfterDelay(m.windupTicks() + 3, () -> {
            h.assertTrue(ally.getHealth() == allyHp + 6, "The tethered ally is healed, HP " + ally.getHealth());
            board.removePlayerTeam(team);
            Casting.clear(p);
            h.succeed();
        });
    }
    @GameTest(template = "empty", batch = "step35")
    public static void mirrorDuelBarIsPrivateAndFollowsBothRounds(GameTestHelper h) {
        var student = mage(h, School.ICE_MAKE, 192, 1, 1);
        var spectator = mage(h, School.WIND, 192, 3, 1);
        var demon = ModRegistry.MIRROR_DEMON.get().create(h.getLevel());
        demon.setSource("arcaneguilds:ice_devil_mirror");
        demon.moveTo(Vec3.atBottomCenterOf(h.absolutePos(at(1, 4).above(192))));
        demon.setNoAi(true);
        demon.setNoGravity(true);
        h.getLevel().addFreshEntity(demon);
        h.assertTrue(demon.startDuel(student, 1), "Start the duel");
        var bar = demon.duelBar();
        h.assertTrue(bar.getPlayers().contains(student) && !bar.getPlayers().contains(spectator),
                "Only the student sees the boss bar");
        h.assertTrue(bar.getColor() == net.minecraft.world.BossEvent.BossBarColor.PURPLE
                && bar.getOverlay() == net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_10,
                "The masked demon starts with a purple notched bar");
        demon.hurt(student.damageSources().playerAttack(student), 10);
        h.runAfterDelay(3, () -> {
            h.assertTrue(bar.getProgress() < 1, "The bar loses progress after a hit");
            demon.invulnerableTime = 0;
            demon.hurt(student.damageSources().playerAttack(student), demon.getHealth() * .8f);
        });
        h.runAfterDelay(6, () -> {
            h.assertTrue(demon.mirrorPhase() == 1 && bar.getColor() == net.minecraft.world.BossEvent.BossBarColor.RED,
                    "The bar turns red when the mask cracks");
            demon.hurt(student.damageSources().playerAttack(student), 10000);
            h.assertTrue(bar.getColor() == net.minecraft.world.BossEvent.BossBarColor.BLUE
                    && Math.abs(bar.getProgress() - .75f) < .001
                    && bar.getName().equals(net.minecraft.network.chat.Component.translatable(
                            "entity.arcaneguilds.teacher.ice_devil_mirror.round_two")),
                    "Round two renames the bar, turns it blue and refills to 75 percent");
            demon.hurt(student.damageSources().playerAttack(student), 10000);
            h.assertTrue(bar.getPlayers().isEmpty() && demon.duelBar() == null, "Winning clears the bar");
            h.assertTrue(demon.startDuel(student, 1), "The teacher can duel again");
            var second = demon.duelBar();
            demon.discard();
            h.assertTrue(second.getPlayers().isEmpty(), "Discard clears the bar immediately");
            h.succeed();
        });
    }
}
