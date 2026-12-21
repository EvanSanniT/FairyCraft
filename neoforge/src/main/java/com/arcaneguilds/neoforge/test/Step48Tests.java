package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SecondOrigin;
import com.arcaneguilds.magic.SpiritCompanions;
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

    // ---- Step 4.8b: Celestial spirit companions ----

    private static net.minecraft.server.level.ServerPlayer celestial(GameTestHelper h, int prestige, String... keys) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var floor = net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new net.minecraft.core.BlockPos(2, 0, 2)));
        p.teleportTo(h.getLevel(), floor.x, floor.y, floor.z, 0, 0);
        h.assertTrue(Casting.state(p).bind(School.CELESTIAL_SPIRIT, 0), "Bind Celestial Spirit Magic");
        Progression.setPrestige(p, prestige);
        var d = PlayerStore.INSTANCE.magic(p);
        for (String k : keys)
            h.assertTrue(com.arcaneguilds.magic.ArsenalRules.grant(com.arcaneguilds.magic.MagicKits.active(), d, k),
                    "Grant " + k + ": " + com.arcaneguilds.magic.ArsenalRules.problem(com.arcaneguilds.magic.MagicKits.active(), d, k));
        PlayerStore.INSTANCE.setMagic(p, d);
        return p;
    }

    @GameTest(template = "empty", batch = "step48_spirits")
    public static void aPickedSpiritComesOutAtPrestigeOneAndCostsMana(GameTestHelper h) {
        var none = celestial(h, 0, "arcaneguilds:key_aquarius");
        SpiritCompanions.toggle(none);
        h.assertTrue(SpiritCompanions.out(none).isEmpty(), "No spirit walks with an unprestiged mage");
        var p = celestial(h, 1, "arcaneguilds:key_aquarius");
        h.assertTrue(SpiritCompanions.slots(PlayerStore.INSTANCE.magic(p)) == 1, "One spirit at Prestige I");
        SpiritCompanions.toggle(p);
        var out = SpiritCompanions.out(p);
        h.assertTrue(out.size() == 1 && out.get(0).key().equals("arcaneguilds:key_aquarius"), "Aquarius comes out: " + out);
        h.assertTrue(out.get(0).distanceTo(p) < 4, "beside the mage");
        h.assertTrue(SpiritCompanions.moves("arcaneguilds:key_aquarius").size() == 2, "with its own two moves");
        var d = PlayerStore.INSTANCE.magic(p);
        d.regen(d.maxMana());
        float before = d.mana();
        SpiritCompanions.charge(p);
        float spent = before - PlayerStore.INSTANCE.magic(p).mana();
        h.assertTrue(Math.abs(spent - SpiritCompanions.DRAIN_ZODIAC) < .01f, "A Zodiac gate costs its Mana each second: " + spent);
        d = PlayerStore.INSTANCE.magic(p);
        d.bleed(d.mana() - .1f);
        SpiritCompanions.charge(p);
        h.assertTrue(SpiritCompanions.out(p).isEmpty(), "Running dry sends the spirit home");
        h.assertFalse(SpiritCompanions.wantsOut(p), "and closes the gate");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step48_spirits")
    public static void leoOpensHisOwnGate(GameTestHelper h) {
        var p = celestial(h, 1, "arcaneguilds:key_leo");
        SpiritCompanions.toggle(p);
        h.assertTrue(SpiritCompanions.out(p).size() == 1, "Leo comes out");
        var d = PlayerStore.INSTANCE.magic(p);
        d.bleed(d.mana());
        SpiritCompanions.charge(p);
        h.assertTrue(SpiritCompanions.out(p).size() == 1, "and stays with no Mana at all");
        SpiritCompanions.toggle(p);
        h.assertTrue(SpiritCompanions.out(p).isEmpty(), "until he is sent home");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step48_spirits")
    public static void aKnockedOutSpiritRestsSixtySeconds(GameTestHelper h) {
        var p = celestial(h, 1, "arcaneguilds:key_taurus");
        SpiritCompanions.toggle(p);
        var s = SpiritCompanions.out(p).get(0);
        s.kill();
        long now = h.getLevel().getGameTime();
        h.assertTrue(SpiritCompanions.restingUntil(p, "arcaneguilds:key_taurus") >= now + SpiritCompanions.REST_TICKS - 1,
                "Knocked out: back to the Spirit World for 60 s");
        h.runAfterDelay(25, () -> {
            h.assertTrue(SpiritCompanions.out(p).isEmpty(), "It doesn't come straight back");
            h.assertTrue(SpiritCompanions.wantsOut(p), "but the gate stays meant to open");
            SpiritCompanions.toggle(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step48_spirits")
    public static void twoSpiritsWalkAtPrestigeThree(GameTestHelper h) {
        var p = celestial(h, 3, "arcaneguilds:key_aquarius", "arcaneguilds:key_lyra");
        h.assertTrue(SpiritCompanions.slots(PlayerStore.INSTANCE.magic(p)) == 2, "Two slots at Prestige III");
        SpiritCompanions.cycle(p, 0);
        SpiritCompanions.cycle(p, 1);
        var picked = SpiritCompanions.picked(p);
        h.assertTrue(picked.size() == 2 && !picked.get(0).equals(picked.get(1)) && !picked.get(1).isEmpty(),
                "Two different keys picked: " + picked);
        SpiritCompanions.toggle(p);
        h.assertTrue(SpiritCompanions.out(p).size() == 2, "Both come out: " + SpiritCompanions.out(p));
        SpiritCompanions.toggle(p);
        h.assertTrue(SpiritCompanions.out(p).isEmpty(), "Both go home together");
        h.succeed();
    }

    /** The combat pulse is throttled; wait past it before checking the hidden aura. */
    private static final class SecondOriginPulse {
        static final int WAIT = 45;
    }

    /** Evan (Dec 20): spirits are called in battle by drawing their key with X, not from the K menu. */
    @GameTest(template = "empty", batch = "step48_spirits")
    public static void drawingAKeyCallsItsSpiritAndPuttingItAwaySendsItHome(GameTestHelper h) {
        var p = celestial(h, 1, "arcaneguilds:key_leo", "arcaneguilds:key_aquarius");
        var d = PlayerStore.INSTANCE.magic(p);
        Casting.swapItem(p, d);
        String first = Casting.drawnItem(p);
        h.assertTrue(first.contains(":key_"), "X draws a key: " + first);
        var out = SpiritCompanions.out(p);
        h.assertTrue(out.size() == 1 && out.get(0).key().equals(first), "and its spirit steps out: " + out);
        var catalog = com.arcaneguilds.magic.MagicKits.active();
        String second = com.arcaneguilds.magic.ItemKits.next(catalog, d, first);
        Casting.setDrawnItem(p, second);
        SpiritCompanions.drawn(p, com.arcaneguilds.magic.ItemKits.item(catalog, d, second));
        out = SpiritCompanions.out(p);
        h.assertTrue(out.size() == 1 && out.get(0).key().equals(second), "The next key swaps spirits at Prestige I: " + out);
        Casting.setDrawnItem(p, "");
        SpiritCompanions.drawn(p, null);
        h.assertTrue(SpiritCompanions.out(p).isEmpty() && !SpiritCompanions.wantsOut(p), "Empty hands send it home");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step48_spirits")
    public static void atPrestigeThreeTheLastKeysSpiritStaysOut(GameTestHelper h) {
        var p = celestial(h, 3, "arcaneguilds:key_taurus", "arcaneguilds:key_lyra");
        var d = PlayerStore.INSTANCE.magic(p);
        var catalog = com.arcaneguilds.magic.MagicKits.active();
        for (String k : new String[] {"arcaneguilds:key_taurus", "arcaneguilds:key_lyra"}) {
            Casting.setDrawnItem(p, k);
            SpiritCompanions.drawn(p, com.arcaneguilds.magic.ItemKits.item(catalog, d, k));
        }
        h.assertTrue(SpiritCompanions.out(p).size() == 2, "Both spirits fight: " + SpiritCompanions.out(p));
        h.assertTrue(SpiritCompanions.role("arcaneguilds:key_taurus") == SpiritCompanions.Role.MELEE
                && SpiritCompanions.role("arcaneguilds:key_lyra") == SpiritCompanions.Role.RANGED
                && SpiritCompanions.role("arcaneguilds:key_virgo") == SpiritCompanions.Role.AMBUSH,
                "Each spirit fights its own way");
        Casting.setDrawnItem(p, "");
        SpiritCompanions.tick(p);  // keys put away some other way (death, a command): the gates close
        h.runAfterDelay(12, () -> {
            SpiritCompanions.tick(p);
            h.assertFalse(SpiritCompanions.wantsOut(p), "Putting the keys away closes the gates");
            h.succeed();
        });
    }
}
