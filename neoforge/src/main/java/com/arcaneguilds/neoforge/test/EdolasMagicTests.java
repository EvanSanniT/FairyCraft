package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasMagic;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E1.3: magic is suppressed in Edolas unless the mage has swallowed an X-Ball. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class EdolasMagicTests {
    private static final String LANCE = "arcaneguilds:ice_make_lance";

    private static ServerPlayer mage(GameTestHelper h, boolean edolas) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).bind(School.ICE_MAKE, 0);
        ModNetwork.claim(p);
        p.setNoGravity(true);
        if (edolas) {
            var level = p.server.getLevel(Edolas.LEVEL);
            h.assertTrue(level != null, "Edolas must be loaded");
            // Above the island band, so nothing is in the lance's way.
            p.teleportTo(level, 0.5, 315, 0.5, 0, 0);
        } else {
            var o = h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 4, 1.5));
            p.teleportTo(h.getLevel(), o.x, o.y, o.z, 0, 0);
        }
        return p;
    }

    /** Casts the lance and reports whether Mana was spent once the wind-up is over. */
    private static void castAndCheck(GameTestHelper h, ServerPlayer p, boolean expectCast, String what) {
        var d = PlayerStore.INSTANCE.magic(p);
        float before = d.mana();
        h.assertTrue(before > 0, "the mage needs Mana for this test");
        var lance = MagicKits.def(LANCE);
        Casting.castPoolForTest(p, lance);
        h.runAfterDelay(lance.windupTicks() + 3, () -> {
            boolean spent = d.mana() < before;
            h.assertTrue(spent == expectCast, what + ": Mana " + before + " -> " + d.mana());
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-magic", timeoutTicks = 100)
    public static void castWorksInTheOverworld(GameTestHelper h) {
        castAndCheck(h, mage(h, false), true, "Overworld cast");
    }

    @GameTest(template = "empty", batch = "edolas-magic", timeoutTicks = 100)
    public static void castFailsInEdolasWithoutXBall(GameTestHelper h) {
        var p = mage(h, true);
        h.assertTrue(EdolasMagic.inEdolas(p), "the mage must be in Edolas");
        castAndCheck(h, p, false, "Edolas cast without an X-Ball");
    }

    @GameTest(template = "empty", batch = "edolas-magic", timeoutTicks = 100)
    public static void xBallLetsMagicWorkInEdolas(GameTestHelper h) {
        var p = mage(h, true);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModRegistry.X_BALL.get(), 2));
        ModRegistry.X_BALL.get().use(p.serverLevel(), p, InteractionHand.OFF_HAND);
        h.assertTrue(EdolasMagic.hasXBall(p), "swallowing an X-Ball gives the effect");
        h.assertTrue(p.getEffect(EdolasMagic.xBallEffect()).getDuration() == EdolasMagic.X_BALL_TICKS, "it lasts 10 minutes");
        h.assertTrue(p.getOffhandItem().getCount() == 1, "one X-Ball is used");
        h.assertTrue(p.getCooldowns().isOnCooldown(ModRegistry.X_BALL.get()), "the X-Ball goes on cooldown");
        castAndCheck(h, p, true, "Edolas cast with an X-Ball");
    }

    /** A movement spell is a spell: it sleeps in Edolas like the rest and comes back with an X-Ball. */
    @GameTest(template = "empty", batch = "edolas-magic", timeoutTicks = 40)
    public static void movementSpellsSleepInEdolasToo(GameTestHelper h) {
        var p = mage(h, true);
        var d = PlayerStore.INSTANCE.magic(p);
        float before = d.mana();
        var from = p.position();
        Casting.input(p, "dodge1");
        h.assertTrue(d.mana() == before && p.position().distanceTo(from) < .01, "no movement spell without an X-Ball: Mana " + d.mana());
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(EdolasMagic.xBallEffect(), 200));
        Casting.input(p, "dodge1");
        h.assertTrue(d.mana() < before, "with an X-Ball it works");
        Casting.clear(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-magic", timeoutTicks = 40)
    public static void onlyOneXBallAtATime(GameTestHelper h) {
        var p = mage(h, true);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModRegistry.X_BALL.get(), 2));
        ModRegistry.X_BALL.get().use(p.serverLevel(), p, InteractionHand.OFF_HAND);
        p.getCooldowns().removeCooldown(ModRegistry.X_BALL.get());
        var second = ModRegistry.X_BALL.get().use(p.serverLevel(), p, InteractionHand.OFF_HAND);
        h.assertFalse(second.getResult().consumesAction(), "a second X-Ball is refused while one works");
        h.assertTrue(p.getOffhandItem().getCount() == 1, "the refused X-Ball is not used up");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-magic", timeoutTicks = 40)
    public static void dragonSlayerHitsStaySlayerDamage(GameTestHelper h) {
        var p = mage(h, true);
        // Lost magic is switched to, not bound (as in Step31Tests).
        com.arcaneguilds.magic.LostMagic.switchSchool(PlayerStore.INSTANCE.magic(p), School.FIRE_DRAGON_SLAYER);
        h.assertTrue(PlayerStore.INSTANCE.magic(p).school == School.FIRE_DRAGON_SLAYER, "the mage is a Dragon Slayer");
        h.assertTrue(EdolasMagic.slayerHit(p), "a Dragon Slayer's hits count as slayer damage in Edolas");
        h.assertFalse(EdolasMagic.rule(p).canCast(), "but they still can't cast without an X-Ball");
        var ice = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(ice).bind(School.ICE_MAKE, 0);
        h.assertFalse(EdolasMagic.slayerHit(ice), "other schools' hits are not slayer damage");
        h.succeed();
    }
}
