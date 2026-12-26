package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.LostSources;
import com.arcaneguilds.magic.TeacherSpawns;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SlayerPassives;
import com.arcaneguilds.magic.progress.Stats;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.arcaneguilds.neoforge.test.Step37Tests.*;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step38Tests {
    private static final String FLAME = "arcaneguilds:lightning_flame_mode";
    private static final String IRON = "arcaneguilds:iron_shadow_mode";
    private static final String WHITE = "arcaneguilds:white_shadow_mode";

    private static void meal(GameTestHelper h, School recipient, School donor, String move, String id, int y) {
        h.getLevel().getServer().setPvpAllowed(true);
        var a = mage(h, donor, y, 1, 1, 12, 0);
        var b = mage(h, recipient, y, 1, 5, 40, 0);
        var third = mage(h, School.WIND, y, 5, 5, 50, 0);
        float casterHealth = a.getHealth();
        h.assertFalse(PowerUps.equip(b, id), "The recipe is initially locked");
        b.hurt(b.damageSources().lightningBolt(), 1);
        h.assertTrue(data(b).lost().powerups().isEmpty(), "Vanilla lightning cannot teach a mode");
        cast(b, recipient.starterDefs().getFirst().id(), third);
        float[] initial = {0};
        h.runAfterDelay(65, () -> {
            b.invulnerableTime = 0;
            b.hurt(b.damageSources().lightningBolt(), 1);
            h.assertTrue(data(b).lost().powerups().isEmpty(), "Vanilla lightning and the caster's spells cannot teach the mode");
            b.invulnerableTime = 0;
            cast(third, School.WIND.starterDefs().getFirst().id(), b);
        });
        h.runAfterDelay(97, () -> {
            h.assertTrue(data(b).lost().powerups().isEmpty(), "A spell from the wrong school cannot teach the mode");
            b.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, y, 5))));
            b.setDeltaMovement(Vec3.ZERO);
            b.invulnerableTime = 0;
            initial[0] = b.getHealth();
            cast(a, "arcaneguilds:" + move, b);
        });
        h.runAfterDelay(129, () -> {
            h.assertTrue(data(b).lost().powerups().contains(id) && b.getHealth() < initial[0],
                    "A matching foreign spell hurts and teaches " + id + " (HP " + initial[0] + " -> " + b.getHealth()
                            + ", learned " + data(b).lost().powerups() + ", PvP target " + Casting.enemy(a, b) + ")");
            h.assertTrue(a.getHealth() == casterHealth, "The spell leaves its caster unhurt");
            h.assertFalse(PowerUps.equip(b, id), "Learning the mode early does not bypass Prestige III");
            data(b).setProgress(40, 0, 3);
            Stats.recompute(b);
            h.assertTrue(PowerUps.equip(b, id), "Prestige III can equip a learned mode");
            Casting.clear(a);
            Casting.clear(b);
            Casting.clear(third);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step38", timeoutTicks = 160)
    public static void fireEatsLightningGodSpell(GameTestHelper h) {
        meal(h, School.FIRE_DRAGON_SLAYER, School.LIGHTNING_GOD_SLAYER, "lightning_gods_bellow", FLAME, 14);
    }

    @GameTest(template = "empty", batch = "step38", timeoutTicks = 160)
    public static void ironEatsShadowDragonSpell(GameTestHelper h) {
        meal(h, School.IRON_DRAGON_SLAYER, School.SHADOW_DRAGON_SLAYER, "shadow_dragons_roar", IRON, 34);
    }

    @GameTest(template = "empty", batch = "step38", timeoutTicks = 160)
    public static void shadowEatsWhiteDragonSpell(GameTestHelper h) {
        meal(h, School.SHADOW_DRAGON_SLAYER, School.WHITE_DRAGON_SLAYER, "white_dragons_roar", WHITE, 54);
    }

    private static void mirrorMeal(GameTestHelper h, School snapshot, School recipient, String id, int y) {
        var student = mage(h, snapshot, y, 1, 2, 40, 0);
        var mirror = ModRegistry.MIRROR_DEMON.get().create(h.getLevel());
        mirror.setSource("arcaneguilds:ice_devil_mirror");
        mirror.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, y, 5))));
        mirror.setNoGravity(true);
        mirror.setNoAi(true);
        h.getLevel().addFreshEntity(mirror);
        h.assertTrue(mirror.startDuel(student, 1), "A Mirror Demon takes the source school snapshot");
        LostMagic.switchSchool(data(student), recipient);
        Stats.recompute(student);
        float health = student.getHealth();
        float mirrorHealth = mirror.getHealth();
        // A player who just joined can't be hurt for three seconds, so a fast mirror's first spell may not count.
        h.runAfterDelay(98, () -> {
            h.assertTrue(student.getHealth() < health && data(student).lost().powerups().contains(id),
                    "A matching reflected spell hurts and teaches " + id
                            + ": " + health + " to " + student.getHealth() + ", knows " + data(student).lost().powerups());
            h.assertTrue(mirror.getHealth() == mirrorHealth, "The reflected spell leaves its caster unhurt");
            mirror.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step38")
    public static void lightningMirrorTeachesFlame(GameTestHelper h) {
        mirrorMeal(h, School.LIGHTNING_DRAGON_SLAYER, School.FIRE_DRAGON_SLAYER, FLAME, 74);
    }

    @GameTest(template = "empty", batch = "step38")
    public static void shadowMirrorTeachesIron(GameTestHelper h) {
        mirrorMeal(h, School.SHADOW_DRAGON_SLAYER, School.IRON_DRAGON_SLAYER, IRON, 94);
    }

    @GameTest(template = "empty", batch = "step38")
    public static void whiteMirrorTeachesShadow(GameTestHelper h) {
        mirrorMeal(h, School.WHITE_DRAGON_SLAYER, School.SHADOW_DRAGON_SLAYER, WHITE, 114);
    }

    @GameTest(template = "empty", batch = "step38")
    public static void lightningFlameChainsToOneEnemyAndUsesTheSharedSlot(GameTestHelper h) {
        int y = 134;
        var p = mage(h, School.FIRE_DRAGON_SLAYER, y, 1, 1, 85, 3);
        h.assertTrue(PowerUps.unlock(p, FLAME) && PowerUps.equip(p, FLAME), "Fire unlocks and equips the mode");
        var d = data(p);
        float startingMana = d.mana(), health = p.getHealth();
        h.assertTrue(PowerUps.toggle(p) && d.mana() == startingMana - 10, "H pays ten Mana");
        h.assertFalse(PowerUps.equip(p, "arcaneguilds:dragon_force"), "Another power-up cannot stack");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Math.abs(startingMana - 10 - d.mana() - 8) < .45, "One second drains eight Mana");
            var primary = foe(h, 1, y, 4);
            var second = foe(h, 5, y, 4);
            var untouched = foe(h, 6, y, 4);
            float initial = primary.getHealth();
            cast(p, "arcaneguilds:fire_dragons_iron_fist", primary);
            h.runAfterDelay(20, () -> {
                float hit = initial - primary.getHealth();
                h.assertTrue(hit > 0 && Math.abs(initial - second.getHealth() - .4 * hit) < .1,
                        "Only the nearest second foe takes 40 percent arc damage");
                h.assertTrue(untouched.getHealth() == initial && p.getHealth() == health,
                        "The arc leaves other foes and the caster unhurt");
                d.spend(d.mana(), now(p));
            });
        });
        h.runAfterDelay(43, () -> {
            h.assertFalse(PowerUps.active(p), "Mana exhaustion ends the mode");
            h.assertTrue(p.hasEffect(MobEffects.WEAKNESS) && p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "Mana exhaustion applies Drained");
            h.assertTrue(d.lost().powerupReady() > now(p) + 1795, "The 90-second shared timer starts on exit");
            h.assertTrue(PowerUps.equip(p, "arcaneguilds:dragon_force"), "Another equipped mode shares that timer");
            d.regen(d.maxMana());
            h.assertFalse(PowerUps.toggle(p), "Dragon Force cannot bypass the shared timer");
            LostMagic.switchSchool(d, School.IRON_DRAGON_SLAYER);
            h.assertTrue(d.lost().powerups().isEmpty(), "Switching Lost Magic clears the learned mode");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step38")
    public static void ironShadowPiercesAndDives(GameTestHelper h) {
        int y = 154;
        var p = mage(h, School.IRON_DRAGON_SLAYER, y, 1, 1, 60, 3);
        var front = foe(h, 1, y, 4);
        var back = foe(h, 1, y, 6);
        var furthest = foe(h, 1, y, 8);
        var d = data(p);
        float targetHealth = front.getHealth(), casterHealth = p.getHealth();
        h.assertTrue(PowerUps.unlock(p, IRON) && PowerUps.equip(p, IRON) && PowerUps.toggle(p), "Iron Shadow starts");
        cast(p, "arcaneguilds:iron_dragons_club", front);
        h.runAfterDelay(24, () -> {
            h.assertTrue(front.getHealth() < targetHealth && back.getHealth() < targetHealth
                    && furthest.getHealth() < targetHealth, "The iron lane continues through every foe in reach");
            Vec3 from = p.position();
            p.setXRot(0);
            p.setYRot(-90);
            float mana = d.mana();
            Casting.input(p, "travel");
            h.assertTrue(Math.abs(p.position().distanceTo(from) - 6) < .001 && d.mana() == mana - 8,
                    "B dives six blocks along the aim for eight Mana");
            Vec3 after = p.position();
            Casting.input(p, "travel");
            h.assertTrue(p.position().equals(after), "B cannot dive again inside one second");
            h.assertTrue(p.getHealth() == casterHealth, "The caster is unhurt");
            h.assertTrue(PowerUps.toggle(p) && !p.hasEffect(MobEffects.WEAKNESS)
                    && !p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Releasing H is clean");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step38_teacher")
    public static void teacherSpellTeachesTheMode(GameTestHelper h) {
        int y = 34;
        var student = mage(h, School.FIRE_DRAGON_SLAYER, y, 1, 2, 41, 0);
        var teacher = TeacherSpawns.spawn(h.getLevel(), h.absolutePos(new BlockPos(1, y, 5)),
                LostSources.get("lightning_dragon"));
        teacher.setNoAi(true);
        teacher.setNoGravity(true);
        float health = student.getHealth();
        h.assertTrue(teacher.startDuel(student, .5), "The lightning teacher starts a duel");
        h.runAfterDelay(70, () -> {
            h.assertTrue(student.getHealth() < health && data(student).lost().powerups().contains(FLAME),
                    "A lightning teacher's own spell hurts and teaches Lightning Flame");
            h.assertTrue(teacher.getHealth() == teacher.getMaxHealth(), "The teacher is unhurt");
            teacher.discard();
            h.succeed();
        });
    }

    /** Evan's pick 3 after step 3.8: talking to the donor element's teacher asks it for the lesson duel. */
    @GameTest(template = "empty", batch = "step38_lesson")
    public static void talkingToTheDonorTeacherStartsTheLesson(GameTestHelper h) {
        int y = 34;
        var student = mage(h, School.FIRE_DRAGON_SLAYER, y, 1, 2, 41, 0);
        var teacher = TeacherSpawns.spawn(h.getLevel(), h.absolutePos(new BlockPos(1, y, 5)),
                LostSources.get("lightning_dragon"));
        teacher.setNoAi(true);
        teacher.setNoGravity(true);
        LostSources.talk(student, teacher);
        h.assertTrue(teacher.duelling(), "A Fire Slayer who can still earn Lightning Flame gets the lesson duel");
        h.assertTrue(data(student).school == School.FIRE_DRAGON_SLAYER, "The lesson doesn't change their magic");
        h.runAfterDelay(70, () -> {
            h.assertTrue(data(student).lost().powerups().contains(FLAME), "The lesson teaches Lightning Flame");
            teacher.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step38")
    public static void whiteShadowAddsLightAndHitsAWhiteSlayer(GameTestHelper h) {
        whiteShadowHit(h, School.WHITE_DRAGON_SLAYER, 174);
    }

    @GameTest(template = "empty", batch = "step38")
    public static void whiteShadowRetainsDarkAndHitsAShadowSlayer(GameTestHelper h) {
        whiteShadowHit(h, School.SHADOW_DRAGON_SLAYER, 194);
    }

    private static void whiteShadowHit(GameTestHelper h, School defender, int y) {
        h.getLevel().getServer().setPvpAllowed(true);
        var p = mage(h, School.SHADOW_DRAGON_SLAYER, y, 1, 1, 60, 3);
        var target = mage(h, defender, y, 1, 5, 60, 0);
        var move = MagicKits.active().move("arcaneguilds:shadow_dragons_roar");
        if (defender == School.SHADOW_DRAGON_SLAYER)
            h.assertTrue(SlayerPassives.spell(p, target, move), "Shadow Slayers normally eat dark spells");
        h.assertTrue(PowerUps.unlock(p, WHITE) && PowerUps.equip(p, WHITE), "White Shadow equips");
        float casterHealth = p.getHealth(), defenderHealth = target.getHealth();
        h.runAfterDelay(65, () -> {
            h.assertTrue(PowerUps.toggle(p) && Casting.enemy(p, target), "White Shadow starts with a PvP target");
            h.assertTrue(move.element().equals("dark") && PowerUps.extraElement(p, move).equals("light"),
                    "White Shadow keeps dark and adds light for hit and meal checks");
            h.assertFalse(SlayerPassives.spell(p, target, move), "Transforming suspends Slayer spell immunity");
            cast(p, move.id(), target);
        });
        h.runAfterDelay(98, () -> {
            h.assertTrue(target.getHealth() < defenderHealth,
                    "The dual-element hit hurts " + defender.id + " (" + defenderHealth + " -> " + target.getHealth() + ")");
            h.assertTrue(p.getHealth() == casterHealth, "The caster is unhurt");
            PowerUps.stop(p, false);
            Casting.clear(p);
            h.succeed();
        });
    }
}
