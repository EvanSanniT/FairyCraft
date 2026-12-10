package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step33Tests {
    private static ServerPlayer mage(GameTestHelper h, School school) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
        p.setNoGravity(true);
        var data = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(data.bind(School.FIRE, 0), "The mage can pick its initial school");
        LostMagic.switchSchool(data, school);
        return p;
    }

    private static IronGolem foe(GameTestHelper h, int x, int z) {
        var foe = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(x, 2, z));
        foe.setNoGravity(true);
        return foe;
    }

    private static MoveDef move(GameTestHelper h, String id) {
        var m = MagicKits.catalog().move("arcaneguilds:" + id);
        h.assertTrue(m != null, "The server has " + id);
        return m;
    }

    private static void attack(GameTestHelper h, School school, String id, boolean area,
                               int waitAfterRelease, Consumer<IronGolem> extra) {
        var p = mage(h, school);
        var m = move(h, id);
        var first = foe(h, 1, 4);
        var second = foe(h, area ? 2 : 3, area ? 5 : 4);
        var outside = foe(h, 6, 2);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, first.getBoundingBox().getCenter());
        float hp = p.getHealth();
        float targetHp = first.getHealth();
        long start = p.server.overworld().getGameTime();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + waitAfterRelease, () -> {
            h.assertTrue(first.getHealth() < targetHp, id + " hits the aimed target");
            h.assertTrue((second.getHealth() < targetHp) == area, id + " hits only its intended target set");
            h.assertTrue(outside.getHealth() == targetHp, id + " misses targets outside the cast");
            h.assertTrue(p.getHealth() == hp, id + " does not hurt its caster");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).readyAt(m) >= start + m.cooldownTicks(),
                    id + " applies its cooldown");
            extra.accept(first);
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step33")
    public static void fireIronFist(GameTestHelper h) {
        attack(h, School.FIRE_DRAGON_SLAYER, "fire_dragons_iron_fist", false, 3,
                target -> h.assertTrue(target.getRemainingFireTicks() >= 35, "Iron Fist sets its target on fire for 2 s"));
    }

    @GameTest(template = "empty", batch = "step33")
    public static void fireRoar(GameTestHelper h) {
        attack(h, School.FIRE_DRAGON_SLAYER, "fire_dragons_roar", true, 13, target -> {});
    }

    @GameTest(template = "empty", batch = "step33")
    public static void fireWingAttack(GameTestHelper h) {
        attack(h, School.FIRE_DRAGON_SLAYER, "fire_dragons_wing_attack", true, 8, target -> {});
    }

    @GameTest(template = "empty", batch = "step33")
    public static void fireClaw(GameTestHelper h) {
        attack(h, School.FIRE_DRAGON_SLAYER, "fire_dragons_claw", false, 4, target -> {});
    }

    @GameTest(template = "empty", batch = "step33")
    public static void ironClub(GameTestHelper h) {
        attack(h, School.IRON_DRAGON_SLAYER, "iron_dragons_club", false, 8, target -> {});
    }

    @GameTest(template = "empty", batch = "step33")
    public static void ironScales(GameTestHelper h) {
        var p = mage(h, School.IRON_DRAGON_SLAYER);
        var m = move(h, "iron_dragons_scales");
        var target = foe(h, 1, 4);
        var source = p.damageSources().mobAttack(target);
        float hp = p.getHealth(), targetHp = target.getHealth();
        float baseline = Casting.punch(p, source, 8);
        long start = p.server.overworld().getGameTime();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + 4, () -> {
            float guarded = Casting.punch(p, source, 8);
            h.assertTrue(Math.abs(guarded - baseline * .75) < .001, "Scales reduce damage taken by 25%");
            h.assertTrue(p.getHealth() == hp && target.getHealth() == targetHp, "Scales deal no damage");
            h.assertTrue(PlayerStore.INSTANCE.magic(p).readyAt(m) >= start + m.cooldownTicks(), "Scales apply cooldown");
        });
        h.runAfterDelay(m.windupTicks() + 62, () -> {
            h.assertTrue(Math.abs(Casting.punch(p, source, 8) - baseline) < .001, "Scales expire after 3 s");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step33")
    public static void ironRoar(GameTestHelper h) {
        attack(h, School.IRON_DRAGON_SLAYER, "iron_dragons_roar", true, 13, target -> {});
    }

    @GameTest(template = "empty", batch = "step33")
    public static void ironSword(GameTestHelper h) {
        attack(h, School.IRON_DRAGON_SLAYER, "iron_dragons_sword", false, 3, target -> {});
    }
}
