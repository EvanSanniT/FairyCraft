package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SlayerPassives;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Step 3.1 (Lost Magic engine): Slayers ignore and eat their own element, a God Slayer's version of it
 * still lands on the Dragon Slayer, and riding makes a Slayer sick.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step31Tests {
    /** Lost Magic can't be a first pick, so bind an ordinary school and switch, as an accepted offer does. */
    private static ServerPlayer slayer(GameTestHelper h, School lost) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
        var d = PlayerStore.INSTANCE.magic(p);
        d.bind(School.FIRE, 0);
        LostMagic.switchSchool(d, lost);
        ModNetwork.claim(p);
        return p;
    }

    private static ServerPlayer mage(GameTestHelper h, School school) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3, 2, 3))));
        var d = PlayerStore.INSTANCE.magic(p);
        if (school.lostMagic) {
            d.bind(School.FIRE, 0);
            LostMagic.switchSchool(d, school);
        } else {
            d.bind(school, 0);
        }
        return p;
    }

    /** Mock players have no network tick, so tick them by hand: this also runs out the 60-tick spawn shield. */
    private static void live(GameTestHelper h, ServerPlayer p) {
        h.onEachTick(p::doTick);
    }

    @GameTest(template = "empty", batch = "step31", timeoutTicks = 200)
    public static void lavaNeverHurtsAFireDragonSlayerAndFeedsMana(GameTestHelper h) {
        var p = slayer(h, School.FIRE_DRAGON_SLAYER);
        live(h, p);
        var d = PlayerStore.INSTANCE.magic(p);
        float[] mana = {0};
        float hp = p.getHealth();
        float[] lowest = {hp};
        h.onEachTick(() -> lowest[0] = Math.min(lowest[0], p.getHealth()));
        // After the spawn shield (60 ticks): spend half the Mana, then five lava hits, more than the three
        // that make a Slayer Full: the world's own fire never does.
        h.runAfterDelay(64, () -> {
            d.spend(d.maxMana() / 2, h.getLevel().getGameTime());
            mana[0] = d.mana();
        });
        for (int i = 0; i < 5; i++) h.runAfterDelay(65 + i * 12, () -> p.hurt(p.damageSources().lava(), 4));
        // Checked before natural regen resumes (spending pauses it for 20 ticks), so only the meal can explain it.
        h.runAfterDelay(67, () -> h.assertTrue(d.mana() >= mana[0] + 10, "Eating fire must give Mana back (" + d.mana() + " vs " + mana[0] + ")"));
        h.runAfterDelay(140, () -> {
            h.assertTrue(lowest[0] == hp, "Lava must not hurt a Fire Dragon Slayer (lowest hp " + lowest[0] + " of " + hp + ")");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step31", timeoutTicks = 40)
    public static void fireGodFlameLandsOnAFireDragonSlayerButFireMagicDoesNot(GameTestHelper h) {
        var dragon = slayer(h, School.FIRE_DRAGON_SLAYER);
        var god = mage(h, School.FIRE_GOD_SLAYER);
        var fireMage = mage(h, School.FIRE);
        // No Fire God move ships until step 3.5, so use a fire-element spell: immunity reads the caster's magic.
        var flame = MagicKits.def("arcaneguilds:purple_rain");
        h.assertTrue("fire".equals(flame.element()), "Test spell must be fire element");
        h.assertFalse(SlayerPassives.spell(god, dragon, flame), "A Fire God Slayer's flames must land on a Fire Dragon Slayer");
        h.assertTrue(SlayerPassives.spell(fireMage, dragon, flame), "A Fire mage's flames are eaten by a Fire Dragon Slayer");
        h.assertTrue(SlayerPassives.spell(dragon, god, flame), "A Fire God Slayer eats a Fire Dragon Slayer's flames");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step31", timeoutTicks = 720)
    public static void ridingABoatMakesASlayerSickThenHurts(GameTestHelper h) {
        var p = slayer(h, School.IRON_DRAGON_SLAYER);
        var boat = h.spawn(EntityType.BOAT, new BlockPos(1, 2, 1));
        boat.setNoGravity(true);
        p.startRiding(boat, true);
        live(h, p);
        float hp = p.getHealth();
        float[] lowest = {hp};
        // Food regen heals between hits, so watch for any dip rather than the final number.
        h.onEachTick(() -> lowest[0] = Math.min(lowest[0], p.getHealth()));
        h.runAfterDelay(100, () -> h.assertTrue(p.hasEffect(MobEffects.CONFUSION), "A riding Slayer gets Nausea within a few seconds"));
        h.runAfterDelay(680, () -> {
            h.assertTrue(lowest[0] < hp, "After 30 s of riding a Slayer takes damage (lowest hp " + lowest[0] + " of " + hp + ")");
            p.stopRiding();
            h.succeed();
        });
    }
}
