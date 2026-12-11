package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LostMagic;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step34Tests {
    private static final School WHITE = School.WHITE_DRAGON_SLAYER;
    private static final School SHADOW = School.SHADOW_DRAGON_SLAYER;
    private static final School POISON = School.POISON_DRAGON_SLAYER;

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 0, z);
    }

    // The shared structures are only 5 blocks wide; 24-block lanes can overlap other tests in the batch.
    private static int arenaHeight(MoveDef move) {
        int school = switch (move.school()) {
            case "arcaneguilds:white_dragon_slayer" -> 0;
            case "arcaneguilds:shadow_dragon_slayer" -> 1;
            case "arcaneguilds:poison_dragon_slayer" -> 2;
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
            h.assertFalse(p.hasEffect(MobEffects.POISON) || outside.hasEffect(MobEffects.POISON),
                    id + " never poisons its caster or targets outside the cast");
            cooldown(h, p, m, start);
            extra.accept(first);
            Casting.clear(p);
            h.succeed();
        });
    }

    private static void poison(GameTestHelper h, Creeper target, int ticks, int settle) {
        var effect = target.getEffect(MobEffects.POISON);
        h.assertTrue(effect != null && effect.getAmplifier() == 0
                && effect.getDuration() <= ticks && effect.getDuration() >= ticks - settle,
                "Vanilla Poison I applied for " + ticks + " ticks");
    }

    @GameTest(template = "empty", batch = "step34", timeoutTicks = 120)
    public static void whiteClaw(GameTestHelper h) {
        var m = move(h, "white_dragons_claw");
        int height = arenaHeight(m);
        var p = mage(h, WHITE, height, 1, 1);
        var other = mage(h, WHITE, height, 6, 1);
        var target = foe(h, height, 1, 4);
        var witness = foe(h, height, 3, 4);
        float hp = p.getHealth(), targetHp = target.getHealth(), witnessHp = witness.getHealth();
        var casterSource = target.damageSources().indirectMagic(p, p);
        var otherSource = target.damageSources().indirectMagic(other, other);
        float neutral = Casting.punch(target, casterSource, 10);
        aim(p, target.getBoundingBox().getCenter());
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + 3, () -> {
            h.assertTrue(target.getHealth() < targetHp && witness.getHealth() == witnessHp
                    && p.getHealth() == hp, "Claw damages only the aimed target");
            h.assertTrue(Math.abs(Casting.punch(target, casterSource, 10) - neutral * 1.15f) < .001f,
                    "Stigma increases the marker's damage by 15%");
            h.assertTrue(Casting.punch(target, otherSource, 10) == neutral
                    && Casting.punch(witness, casterSource, 10) == neutral, "Stigma belongs to one caster and target");
            cooldown(h, p, m, start);
        });
        h.runAfterDelay(m.windupTicks() + 76, () ->
                h.assertTrue(Casting.punch(target, casterSource, 10) > neutral, "Stigma remains just before 4 s"));
        h.runAfterDelay(m.windupTicks() + 82, () -> {
            h.assertTrue(Casting.punch(target, casterSource, 10) == neutral, "Stigma expires after 4 s");
            Casting.clear(p);
            Casting.clear(other);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step34")
    public static void holyRay(GameTestHelper h) {
        attack(h, WHITE, "holy_ray", at(2, 4), true, 16, foe -> {});
    }

    @GameTest(template = "empty", batch = "step34")
    public static void whiteRoar(GameTestHelper h) {
        attack(h, WHITE, "white_dragons_roar", at(1, 5), true, 10, foe -> {});
    }

    @GameTest(template = "empty", batch = "step34")
    public static void holyNova(GameTestHelper h) {
        attack(h, WHITE, "holy_nova", at(2, 3), true, 3, foe -> {});
    }

    @GameTest(template = "empty", batch = "step34")
    public static void shadowSlash(GameTestHelper h) {
        attack(h, SHADOW, "shadow_dragons_slash", at(3, 4), false, 4, foe -> {});
    }

    @GameTest(template = "empty", batch = "step34")
    public static void shadowRoar(GameTestHelper h) {
        attack(h, SHADOW, "shadow_dragons_roar", at(2, 5), true, 4, foe -> {});
    }

    @GameTest(template = "empty", batch = "step34")
    public static void waxwingFlash(GameTestHelper h) {
        attack(h, SHADOW, "waxwing_flash", at(3, 4), false, 18,
                target -> h.assertTrue(Casting.isPinned(target), "Waxwing Flash pins the bound foe"));
    }

    @GameTest(template = "empty", batch = "step34")
    public static void shadowStep(GameTestHelper h) {
        var move = move(h, "shadow_step");
        int height = arenaHeight(move);
        var p = mage(h, SHADOW, height, 1, 1);
        var foe = foe(h, height, 2, 3);
        float hp = p.getHealth(), foeHp = foe.getHealth();
        Vec3 start = p.position();
        BlockPos obstacle = h.absolutePos(at(1, 5).above(height));
        h.getLevel().setBlockAndUpdate(obstacle, Blocks.STONE.defaultBlockState());
        h.getLevel().setBlockAndUpdate(obstacle.above(), Blocks.STONE.defaultBlockState());
        aim(p, p.getEyePosition().add(0, 0, 1));
        long startTick = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, move);
        h.runAfterDelay(move.windupTicks() + 4, () -> {
            h.assertTrue(p.getZ() > start.z + 2 && p.getZ() < obstacle.getZ(),
                    "Shadow Step blinks forward and stops at the wall");
            h.assertTrue(p.getHealth() == hp && foe.getHealth() == foeHp, "Shadow Step hurts nobody");
            h.assertTrue(h.getLevel().getBlockState(obstacle).is(Blocks.STONE), "Shadow Step preserves terrain");
            cooldown(h, p, move, startTick);
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step34")
    public static void poisonTwinFang(GameTestHelper h) {
        attack(h, POISON, "poison_dragons_twin_fang", at(3, 4), false, 4, target -> poison(h, target, 80, 5));
    }

    @GameTest(template = "empty", batch = "step34")
    public static void poisonRoar(GameTestHelper h) {
        attack(h, POISON, "poison_dragons_roar", at(2, 5), true, 4, target -> poison(h, target, 60, 5));
    }

    @GameTest(template = "empty", batch = "step34")
    public static void scaleFangs(GameTestHelper h) {
        attack(h, POISON, "poison_dragons_scale", at(1, 5), true, 10, target -> poison(h, target, 40, 11));
    }

    @GameTest(template = "empty", batch = "step34")
    public static void poisonMist(GameTestHelper h) {
        attack(h, POISON, "poison_mist", at(2, 3), true, 3, target -> {
            poison(h, target, 40, 4);
            var slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            h.assertTrue(slow != null && slow.getDuration() >= 56, "Poison Mist slows for 3 seconds");
        });
    }
}
