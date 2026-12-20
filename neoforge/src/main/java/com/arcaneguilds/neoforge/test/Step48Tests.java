package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SecondOrigin;
import com.arcaneguilds.magic.progress.Progression;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;

/** Step 4.8: Second Origin at Prestige I. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step48Tests {

    @GameTest(template = "empty", batch = "step48_origin")
    public static void prestigeOneReleasesTheSecondOriginOnce(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(p).bind(School.FIRE, 0), "Bind Fire Magic");
        float before = PlayerStore.INSTANCE.magic(p).maxMana();
        h.assertFalse(SecondOrigin.released(p), "Not released before Prestige I");
        Progression.setLevel(p, 100);
        h.assertTrue(Progression.prestigeUp(p), "Prestige up from level 100");
        var d = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(SecondOrigin.released(p), "Prestige I releases the Second Origin");
        h.assertTrue(SecondOrigin.releasing(p), "The release is an eruption: no casting yet");
        float after = d.maxMana();
        h.assertTrue(Math.abs(after - before * SecondOrigin.MANA_MULT) < .01f,
                "Max Mana rises by 25%: " + before + " -> " + after);
        h.assertTrue(Math.abs(d.mana() - after) < .01f, "The release fills the Mana bar");
        SecondOrigin.skipReleaseForTest(p);
        h.assertFalse(SecondOrigin.releasing(p), "The eruption ends");
        Progression.setLevel(p, 100);
        h.assertTrue(Progression.prestigeUp(p), "Prestige II");
        h.assertFalse(SecondOrigin.releasing(p), "A later prestige doesn't release it again");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step48_origin")
    public static void anOlderPrestigeTwoSaveGetsItsReleaseOnLogin(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(p).bind(School.WATER, 0), "Bind Water Magic");
        Progression.setPrestige(p, 2);
        h.assertFalse(SecondOrigin.released(p), "Setting prestige directly (an old save) hasn't released it");
        SecondOrigin.login(p);
        h.assertTrue(SecondOrigin.released(p), "The next login releases it");
        SecondOrigin.skipReleaseForTest(p);
        SecondOrigin.login(p);
        h.assertFalse(SecondOrigin.releasing(p), "Only once");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step48_origin")
    public static void theAuraShowsInCombatUnlessHidden(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(p).bind(School.WIND, 0), "Bind Wind Magic");
        Progression.setPrestige(p, 1);
        var seen = new ArrayList<String>();
        ModNetwork.setEffectSinkForTest((viewer, tag) -> {
            if (tag.getString("phase").equals("second_origin") && tag.getInt("owner") == p.getId())
                seen.add(tag.getString("kind") + ":" + tag.getInt("ticks"));
        });
        try {
            SecondOrigin.combat(p);
            h.assertTrue(seen.contains("combat:" + SecondOrigin.COMBAT_TICKS), "A cast or hit shows the aura: " + seen);
            seen.clear();
            SecondOrigin.toggleAura(p);
            h.assertTrue(SecondOrigin.auraHidden(p), "The K menu toggle hides it");
            seen.clear();
            h.runAfterDelay(SecondOriginPulse.WAIT, () -> {
                SecondOrigin.combat(p);
                h.assertTrue(seen.isEmpty(), "No aura while hidden: " + seen);
                SecondOrigin.toggleAura(p);
                ModNetwork.setEffectSinkForTest(null);
                h.succeed();
            });
        } catch (RuntimeException ex) {
            ModNetwork.setEffectSinkForTest(null);
            throw ex;
        }
    }

    /** The combat pulse is throttled; wait past it before checking the hidden aura. */
    private static final class SecondOriginPulse {
        static final int WAIT = 45;
    }
}
