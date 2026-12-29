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
        // Only the asked keys on the ring, in this order: Taurus and Plue come with the magic.
        d.setCollection(d.collection().withArsenal(java.util.List.of()));
        for (String k : keys)
            h.assertTrue(com.arcaneguilds.magic.ArsenalRules.grant(com.arcaneguilds.magic.MagicKits.active(), d, k),
                    "Grant " + k + ": " + com.arcaneguilds.magic.ArsenalRules.problem(com.arcaneguilds.magic.MagicKits.active(), d, k));
        PlayerStore.INSTANCE.setMagic(p, d);
        return p;
    }

    private static void giveWaterBottle(net.minecraft.server.level.ServerPlayer p) {
        p.getInventory().add(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                net.minecraft.world.item.Items.POTION, net.minecraft.world.item.alchemy.Potions.WATER));
    }

    @GameTest(template = "empty", batch = "step48_spirits")
    public static void aPickedSpiritComesOutAtPrestigeOneAndCostsMana(GameTestHelper h) {
        var none = celestial(h, 0, "arcaneguilds:key_aquarius");
        giveWaterBottle(none);
        SpiritCompanions.toggle(none);
        h.assertTrue(SpiritCompanions.out(none).isEmpty(), "No spirit walks with an unprestiged mage");
        var p = celestial(h, 1, "arcaneguilds:key_aquarius");
        giveWaterBottle(p);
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

    /** Spells used to hit spirits ten times as hard, as if they were monsters, so any hit sent them home for a minute. */
    @GameTest(template = "empty", batch = "step48_spirits")
    public static void aSpiritIsNotHitLikeAMonster(GameTestHelper h) {
        var p = celestial(h, 1, "arcaneguilds:key_taurus");
        SpiritCompanions.toggle(p);
        var s = SpiritCompanions.out(p).get(0);
        var husk = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new net.minecraft.core.BlockPos(1, 1, 1));
        h.assertTrue(com.arcaneguilds.magic.Power.monsterMultiplier(husk) > 1, "Monsters take the bonus");
        h.assertTrue(com.arcaneguilds.magic.Power.monsterMultiplier(s) == 1, "A spirit doesn't");
        s.hurt(p.damageSources().magic(), 12);
        h.assertTrue(s.isAlive() && SpiritCompanions.out(p).contains(s), "Taurus takes a 12 damage spell and fights on");
        SpiritCompanions.toggle(p);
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
        giveWaterBottle(p);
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
        giveWaterBottle(p);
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
                && SpiritCompanions.role("arcaneguilds:key_sagittarius") == SpiritCompanions.Role.RANGED
                && SpiritCompanions.role("arcaneguilds:key_lyra") == SpiritCompanions.Role.GUARD
                && SpiritCompanions.role("arcaneguilds:key_libra") == SpiritCompanions.Role.AREA
                && SpiritCompanions.role("arcaneguilds:key_gemini") == SpiritCompanions.Role.GUARD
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

    // ---- Phase 4 Part 2: canon spirit behaviours ----

    @GameTest(template = "empty", batch = "step48_spirits")
    public static void horologiumSheltersBlocksHitsBlocksCastRelaysChatAndXEndsEarly(GameTestHelper h) {
        var p = celestial(h, 1, "arcaneguilds:key_horologium");
        var catalog = com.arcaneguilds.magic.MagicKits.active();
        Casting.setDrawnItem(p, "arcaneguilds:key_horologium");
        SpiritCompanions.drawn(p, com.arcaneguilds.magic.ItemKits.item(catalog, PlayerStore.INSTANCE.magic(p), "arcaneguilds:key_horologium"));
        var out = SpiritCompanions.out(p);
        h.assertTrue(out.size() == 1, "Horologium summoned");
        var clock = out.get(0);
        var foe = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new net.minecraft.world.phys.Vec3(3, 1, 2));

        var d = PlayerStore.INSTANCE.magic(p);
        d.regen(d.maxMana());
        float manaStart = d.mana();

        var shelterMove = com.arcaneguilds.magic.MagicKits.def("arcaneguilds:horologium_shelter");
        SpiritCompanions.use(p, clock, shelterMove, foe);
        h.assertTrue(SpiritCompanions.sheltered(p), "Horologium enters Shelter");

        // No Mana drain while Shelter is up
        SpiritCompanions.charge(p);
        h.assertTrue(Math.abs(PlayerStore.INSTANCE.magic(p).mana() - manaStart) < 0.01f, "Horologium skips drain while sheltering");

        // Burn, poison/magic, and wither ticks are blocked without using up Shelter hits
        float hpBefore = p.getHealth();
        for (int i = 0; i < 5; i++) {
            p.hurt(p.damageSources().onFire(), 2f);
            p.hurt(p.damageSources().magic(), 2f);
            p.hurt(p.damageSources().wither(), 2f);
        }
        h.assertTrue(p.getHealth() == hpBefore, "Fire, poison and wither ticks are blocked inside Horologium");
        h.assertTrue(SpiritCompanions.sheltered(p), "Status ticks never shatter Horologium's casing");

        // 2 incoming attacker hits are blocked without hurting summoner
        p.hurt(p.damageSources().mobAttack(foe), 6f);
        p.hurt(p.damageSources().mobAttack(foe), 6f);
        h.assertTrue(p.getHealth() == hpBefore, "Summoner takes no damage inside Horologium");

        // Cannot cast directly while inside
        Casting.castPoolForTest(p, "arcaneguilds:open_gate_leo");
        h.assertTrue(Math.abs(PlayerStore.INSTANCE.magic(p).mana() - manaStart) < 0.01f, "Summoner cannot cast inside Shelter");
        h.assertTrue(SpiritCompanions.sheltered(p), "Still sheltered before X press");

        // Chat line relays through Horologium format
        h.assertTrue(SpiritCompanions.relayHorologiumChat(p, net.minecraft.network.chat.Component.literal("Get them!")),
                "Horologium relays chat while sheltering");
        h.assertTrue(SpiritCompanions.formatHorologiumRelay("Lucy", "Get them!").equals("Horologium: \"Get them!,\" says Lucy"),
                "Horologium relay format");
        String staffed = p.getGameProfile().getName();
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), "staff mute " + staffed + " 1h test");
        h.assertFalse(SpiritCompanions.relayHorologiumChat(p, net.minecraft.network.chat.Component.literal("I am muted")),
                "Horologium doesn't speak for a muted player");
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), "staff unmute " + staffed);

        // X (item input) ends Shelter early without closing Horologium's gate
        Casting.input(p, "item");
        h.assertFalse(SpiritCompanions.sheltered(p), "Pressing X ends Shelter early");
        h.assertFalse(SpiritCompanions.out(p).isEmpty(), "Horologium stays out after exiting Shelter");

        // Cannot chain Shelter back-to-back before cooldown expires (Part 4 rule F3)
        SpiritCompanions.use(p, clock, shelterMove, foe);
        h.assertFalse(SpiritCompanions.sheltered(p), "Shelter cannot be chained while on cooldown");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step48_aquarius")
    public static void aquariusRequiresWaterAndSweepsAlliesLightly(GameTestHelper h) {
        var p = celestial(h, 1, "arcaneguilds:key_aquarius");
        var catalog = com.arcaneguilds.magic.MagicKits.active();
        var aqEntry = com.arcaneguilds.magic.ItemKits.item(catalog, PlayerStore.INSTANCE.magic(p), "arcaneguilds:key_aquarius");
        Casting.setDrawnItem(p, "arcaneguilds:key_aquarius");
        SpiritCompanions.drawn(p, aqEntry);
        h.assertTrue(SpiritCompanions.out(p).isEmpty(), "Aquarius refuses to open her gate without water");

        giveWaterBottle(p);
        SpiritCompanions.drawn(p, aqEntry);
        var out = SpiritCompanions.out(p);
        h.assertTrue(out.size() == 1, "Aquarius answers once a water bottle is carried");
        var aquarius = out.get(0);

        // Place an allied mage in a shared party and an enemy Husk inside Tidal Wave range
        var ally = MagicTrainingTests.survivalPlayer(h);
        var aqAt = aquarius.position();
        ally.teleportTo(h.getLevel(), aqAt.x + 2.0, aqAt.y, aqAt.z, 0, 0);
        try {
            var disp = h.getLevel().getServer().getCommands().getDispatcher();
            disp.execute("party invite " + ally.getGameProfile().getName(), p.createCommandSourceStack().withPermission(2));
            disp.execute("party join " + p.getGameProfile().getName(), ally.createCommandSourceStack().withPermission(2));
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new AssertionError(e);
        }

        // Wait past vanilla 60-tick spawn invulnerability on mock ServerPlayer ally, then spawn foe right beside Aquarius
        h.runAfterDelay(62, () -> {
            var curAqAt = aquarius.position();
            var foe = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK,
                    new net.minecraft.world.phys.Vec3(1, 1, 1));
            foe.teleportTo(curAqAt.x - 2.0, curAqAt.y, curAqAt.z);
            float summonerHp = p.getHealth();
            float allyHp = ally.getHealth();
            float foeHp = foe.getHealth();
            var wave = com.arcaneguilds.magic.MagicKits.def("arcaneguilds:aquarius_tidal_wave");
            SpiritCompanions.use(p, aquarius, wave, foe);

            float allyLoss = allyHp - ally.getHealth();
            float foeLoss = foeHp - foe.getHealth();
            h.assertTrue(p.getHealth() == summonerHp, "Aquarius never deals damage to her own summoner");
            h.assertTrue(allyLoss > 0 && foeLoss > allyLoss, "Aquarius splashes allies lightly (" + allyLoss + " vs foe " + foeLoss + ")");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step48_virgo")
    public static void virgoDigLaunchesTargetWithoutChangingBlocks(GameTestHelper h) {
        var p = celestial(h, 1, "arcaneguilds:key_virgo");
        var catalog = com.arcaneguilds.magic.MagicKits.active();
        Casting.setDrawnItem(p, "arcaneguilds:key_virgo");
        SpiritCompanions.drawn(p, com.arcaneguilds.magic.ItemKits.item(catalog, PlayerStore.INSTANCE.magic(p), "arcaneguilds:key_virgo"));
        var virgo = SpiritCompanions.out(p).get(0);
        var rel = new net.minecraft.core.BlockPos(4, 1, 2);
        var foe = h.spawn(net.minecraft.world.entity.EntityType.HUSK, rel);
        var level = h.getLevel();
        var abs = foe.blockPosition();
        var before = new java.util.ArrayList<net.minecraft.world.level.block.state.BlockState>();
        for (var pos : net.minecraft.core.BlockPos.betweenClosed(abs.offset(-2, -1, -2), abs.offset(2, 2, 2))) {
            before.add(level.getBlockState(pos));
        }

        double startY = foe.getY();
        float foeHp = foe.getHealth();
        SpiritCompanions.use(p, virgo, com.arcaneguilds.magic.MagicKits.def("arcaneguilds:virgo_dig"), foe);
        h.assertTrue(virgo.isInvisible(), "Virgo vanishes underground during burrow");

        h.runAfterDelay(SpiritCompanions.VIRGO_BURROW_TICKS + 2, () -> {
            h.assertFalse(virgo.isInvisible(), "Virgo rises back out beside target");
            h.assertTrue(foe.getHealth() < foeHp, "Virgo Dig hits the foe");
            h.assertTrue(foe.getY() > startY + 0.3 || foe.getDeltaMovement().y > 0.2,
                    "Virgo Dig launches target upward: y=" + foe.getY() + " startY=" + startY + " vy=" + foe.getDeltaMovement().y);
            int idx = 0;
            for (var pos : net.minecraft.core.BlockPos.betweenClosed(abs.offset(-2, -1, -2), abs.offset(2, 2, 2))) {
                h.assertTrue(level.getBlockState(pos).equals(before.get(idx++)), "Virgo Dig never changes terrain");
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step48_spirits")
    public static void geminiCopiesLastSpellAtSeventyPercentPower(GameTestHelper h) {
        var p = celestial(h, 1, "arcaneguilds:key_gemini");
        var spell = com.arcaneguilds.magic.MagicKits.def("arcaneguilds:open_gate_leo");
        SpiritCompanions.noteLastSpell(p, spell);

        var catalog = com.arcaneguilds.magic.MagicKits.active();
        Casting.setDrawnItem(p, "arcaneguilds:key_gemini");
        SpiritCompanions.drawn(p, com.arcaneguilds.magic.ItemKits.item(catalog, PlayerStore.INSTANCE.magic(p), "arcaneguilds:key_gemini"));
        var gemini = SpiritCompanions.out(p).get(0);
        h.assertTrue(SpiritCompanions.role("arcaneguilds:key_gemini") == SpiritCompanions.Role.GUARD, "Gemini starts as GUARD");

        var foe = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new net.minecraft.world.phys.Vec3(3, 1, 2));
        foe.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000.0);
        foe.setHealth(1000.0f);
        var fullTarget = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new net.minecraft.world.phys.Vec3(4, 1, 2));
        fullTarget.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000.0);
        fullTarget.setHealth(1000.0f);

        var copyMove = com.arcaneguilds.magic.MagicKits.def("arcaneguilds:gemini_copy");
        // First activation touches summoner & copies the spell
        SpiritCompanions.use(p, gemini, copyMove, foe);
        h.assertTrue(SpiritCompanions.copiedMove(gemini) == spell, "Gemini locked onto summoner's last spell");

        // Compare full spell power from summoner vs 70% power from Gemini
        float beforeMage = fullTarget.getHealth();
        SpiritCompanions.fullPowerHitForTest(p, spell, fullTarget);
        float mageDealt = beforeMage - fullTarget.getHealth();

        float beforeHp = foe.getHealth();
        SpiritCompanions.use(p, gemini, copyMove, foe);
        float dealt = beforeHp - foe.getHealth();
        h.assertTrue(mageDealt > 0 && Math.abs(dealt / mageDealt - SpiritCompanions.GEMINI_COPY_POWER) < 0.08f,
                "Gemini casts copied spell at 70% power (dealt=" + dealt + ", mageFull=" + mageDealt + ")");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step48_crux")
    public static void cruxDozesWithoutDrainThenRevealsInvisibleAndQuestTargets(GameTestHelper h) {
        var p = celestial(h, 1, "arcaneguilds:key_crux");
        var catalog = com.arcaneguilds.magic.MagicKits.active();
        Casting.setDrawnItem(p, "arcaneguilds:key_crux");
        SpiritCompanions.drawn(p, com.arcaneguilds.magic.ItemKits.item(catalog, PlayerStore.INSTANCE.magic(p), "arcaneguilds:key_crux"));
        var crux = SpiritCompanions.out(p).get(0);

        var hiddenFoe = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new net.minecraft.world.phys.Vec3(4, 1, 2));
        hiddenFoe.setInvisible(true);

        var task = new com.arcaneguilds.quest.QuestCatalog.Task(
                com.arcaneguilds.quest.QuestCatalog.TaskType.DEFEAT, "minecraft:husk", 1, "", "Rogue Mage",
                com.arcaneguilds.quest.QuestCatalog.Role.MINIBOSS, "", 1.0, -1, "");
        var q = com.arcaneguilds.quest.QuestCatalog.active().quests().values().iterator().next();
        var questFoe = com.arcaneguilds.quest.Quests.spawnFoe(h.getLevel(), task, q, p.getUUID(), h.absolutePos(new net.minecraft.core.BlockPos(5, 1, 2)));
        h.assertTrue(questFoe != null, "Quest foe spawned");

        var d = PlayerStore.INSTANCE.magic(p);
        d.regen(d.maxMana());
        float manaBefore = d.mana();

        SpiritCompanions.use(p, crux, com.arcaneguilds.magic.MagicKits.def("arcaneguilds:crux_search"), hiddenFoe);
        SpiritCompanions.charge(p);
        h.assertTrue(Math.abs(PlayerStore.INSTANCE.magic(p).mana() - manaBefore) < 0.01f, "Crux does not drain Mana while dozing");

        h.runAfterDelay(SpiritCompanions.DOZE_TICKS + 4, () -> {
            h.assertTrue(hiddenFoe.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING),
                    "Crux reveals invisible foe with Glowing (cruxRemoved=" + crux.isRemoved()
                            + ", dist=" + crux.distanceTo(hiddenFoe) + ", tickCount=" + crux.tickCount
                            + ", state=" + crux.aiState() + ", hiddenAlive=" + hiddenFoe.isAlive() + ")");
            h.assertTrue(questFoe.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING), "Crux reveals quest foe with Glowing");
            SpiritCompanions.charge(p);
            h.assertTrue(Math.abs(PlayerStore.INSTANCE.magic(p).mana() - manaBefore) < 0.01f, "Crux does not drain Mana while reveal is active");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step48_spirits")
    public static void caelumFiresFromSummonerAimAndPlueDoesNoRealDamage(GameTestHelper h) {
        var p = celestial(h, 1, "arcaneguilds:key_caelum", "arcaneguilds:key_canis_minor");
        var catalog = com.arcaneguilds.magic.MagicKits.active();
        Casting.setDrawnItem(p, "arcaneguilds:key_caelum");
        SpiritCompanions.drawn(p, com.arcaneguilds.magic.ItemKits.item(catalog, PlayerStore.INSTANCE.magic(p), "arcaneguilds:key_caelum"));
        var caelum = SpiritCompanions.out(p).get(0);
        // Move Caelum well off to the side while summoner looks directly south (+Z) at target
        caelum.teleportTo(p.getX() + 6.0, p.getY(), p.getZ());
        p.setYRot(0f);
        p.setXRot(0f);
        var aimTarget = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new net.minecraft.world.phys.Vec3(2, 1, 6));
        aimTarget.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100.0);
        aimTarget.setHealth(100.0f);
        aimTarget.teleportTo(p.getX(), p.getY(), p.getZ() + 4.5);
        float beforeAim = aimTarget.getHealth();
        SpiritCompanions.use(p, caelum, com.arcaneguilds.magic.MagicKits.def("arcaneguilds:caelum_beam"), aimTarget);
        h.assertTrue(aimTarget.getHealth() < beforeAim, "Caelum Beam fires along summoner's aim regardless of spirit position");

        // Now check Plue deals zero damage on Shiver
        Casting.setDrawnItem(p, "arcaneguilds:key_canis_minor");
        SpiritCompanions.drawn(p, com.arcaneguilds.magic.ItemKits.item(catalog, PlayerStore.INSTANCE.magic(p), "arcaneguilds:key_canis_minor"));
        var plue = SpiritCompanions.out(p).get(0);
        float beforePlue = aimTarget.getHealth();
        SpiritCompanions.use(p, plue, com.arcaneguilds.magic.MagicKits.def("arcaneguilds:plue_shiver"), aimTarget);
        h.assertTrue(aimTarget.getHealth() == beforePlue, "Plue does no real combat damage (canon non-fighter)");
        h.assertTrue(Casting.isPinned(aimTarget), "Plue Shiver applies a tiny stun");
        h.succeed();
    }
}
