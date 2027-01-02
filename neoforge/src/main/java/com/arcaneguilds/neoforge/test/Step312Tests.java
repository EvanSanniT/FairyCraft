package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.UnisonRaids;
import com.arcaneguilds.magic.kit.RaidDef;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class Step312Tests {
    private record Pair(ServerPlayer a, ServerPlayer b, Creeper foe) {}

    private static ServerPlayer mage(GameTestHelper h, School school, int x, int y, int z) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, y, z))));
        p.setNoGravity(true);
        var data = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(data.bind(School.FIRE, 0), "Can bind an initial school");
        if (school != School.FIRE) LostMagic.switchSchool(data, school);
        Power.syncAttributes(p);
        p.getFoodData().setFoodLevel(17);
        return p;
    }

    private static Pair pair(GameTestHelper h, int height, School a, School b) {
        var first = mage(h, a, 1, height, 1);
        var second = mage(h, b, 3, height, 1);
        var target = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, height, 5));
        target.setNoGravity(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000);
        target.setHealth(target.getMaxHealth());
        for (var p : new ServerPlayer[]{first, second})
            p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        return new Pair(first, second, target);
    }

    private static GuildData.Guild guild(Pair pair) {
        var data = GuildData.get(pair.a.server);
        var guild = data.create("Unison-" + pair.a.getUUID(), pair.a.getUUID());
        data.addMember(guild, pair.b.getUUID());
        return guild;
    }

    @GameTest(template = "empty", batch = "step312", timeoutTicks = 85)
    public static void guildRaidPaysBothAndRecordsBoth(GameTestHelper h) {
        var pair = pair(h, 12, School.WHITE_DRAGON_SLAYER, School.SHADOW_DRAGON_SLAYER);
        var guild = guild(pair);
        var a = PlayerStore.INSTANCE.magic(pair.a);
        var b = PlayerStore.INSTANCE.magic(pair.b);
        float hpA = pair.a.getHealth(), hpB = pair.b.getHealth(), foeHp = pair.foe.getHealth();
        String id = "arcaneguilds:raid_holy_shadow";
        int cost = UnisonRaids.match(UnisonRaids.catalog(), School.WHITE_DRAGON_SLAYER.id,
                School.SHADOW_DRAGON_SLAYER.id).costEach();
        UnisonRaids.press(pair.a);
        h.assertTrue(a.readyAt(UnisonRaids.COOLDOWN_ID) == 0, "The first press alone is free");
        h.runAfterDelay(29, () -> {
            long now = h.getLevel().getGameTime();
            float startA = a.mana(), startB = b.mana();
            UnisonRaids.press(pair.b);
            h.assertTrue(a.mana() == startA - cost && b.mana() == startB - cost, "Both pay the authored cost");
            h.assertTrue(a.readyAt(UnisonRaids.COOLDOWN_ID) == now + 1200
                    && b.readyAt(UnisonRaids.COOLDOWN_ID) == now + 1200, "Both use the 60-second cooldown");
            UnisonRaids.press(pair.a);
            h.assertTrue(a.mana() == startA - cost, "Repressing on cooldown cannot spend Mana");
        });
        h.runAfterDelay(43, () -> {
            h.assertTrue(pair.foe.getHealth() < foeHp, "The named lane lands");
            h.assertTrue(pair.a.getHealth() == hpA && pair.b.getHealth() == hpB, "Both casters stay unhurt");
            h.assertTrue(a.records().raids().equals(java.util.List.of(id)) && b.records().raids().equals(java.util.List.of(id)),
                    "Each mage receives one copy of the raid id");
            var first = a.records().raidDetails().get(id);
            var second = b.records().raidDetails().get(id);
            h.assertTrue(first.partner().equals(School.SHADOW_DRAGON_SLAYER.id)
                    && second.partner().equals(School.WHITE_DRAGON_SLAYER.id)
                    && !first.date().isEmpty() && first.date().equals(second.date()), "First discovery has the partner and date");
            GuildData.get(pair.a.server).disband(guild);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step312", timeoutTicks = 130)
    public static void latePressDoesNotSpend(GameTestHelper h) {
        var pair = pair(h, 24, School.FIRE, School.ICE_MAKE);
        var guild = guild(pair);
        UnisonRaids.press(pair.a);
        h.runAfterDelay(90, () -> UnisonRaids.press(pair.b));
        h.runAfterDelay(104, () -> {
            neverCast(h, pair);
            GuildData.get(pair.a.server).disband(guild);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step312")
    public static void differentGuildsAndTeamsDoNotPair(GameTestHelper h) {
        var pair = pair(h, 36, School.FIRE, School.ICE_MAKE);
        var guilds = GuildData.get(pair.a.server);
        var first = guilds.create("Unison-" + pair.a.getUUID(), pair.a.getUUID());
        var second = guilds.create("Unison-" + pair.b.getUUID(), pair.b.getUUID());
        var score = pair.a.getScoreboard();
        var teamA = score.addPlayerTeam("unison-a");
        var teamB = score.addPlayerTeam("unison-b");
        score.addPlayerToTeam(pair.a.getScoreboardName(), teamA);
        score.addPlayerToTeam(pair.b.getScoreboardName(), teamB);
        UnisonRaids.press(pair.a);
        UnisonRaids.press(pair.b);
        h.runAfterDelay(14, () -> {
            neverCast(h, pair);
            guilds.disband(first);
            guilds.disband(second);
            score.removePlayerTeam(teamA);
            score.removePlayerTeam(teamB);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step312")
    public static void scoreboardTeamGetsTheGenericRaid(GameTestHelper h) {
        var pair = pair(h, 48, School.FIRE, School.EARTH);
        var score = pair.a.getScoreboard();
        var team = score.addPlayerTeam("unison-generic");
        score.addPlayerToTeam(pair.a.getScoreboardName(), team);
        score.addPlayerToTeam(pair.b.getScoreboardName(), team);
        var ally = mage(h, School.EARTH, 1, 48, 5);
        score.addPlayerToTeam(ally.getScoreboardName(), team);
        float allyHp = ally.getHealth(), hpA = pair.a.getHealth(), hpB = pair.b.getHealth();
        UnisonRaids.press(pair.b);
        UnisonRaids.press(pair.a);
        h.runAfterDelay(14, () -> {
            h.assertTrue(pair.foe.getHealth() < pair.foe.getMaxHealth(), "The generic burst lands");
            for (var p : new ServerPlayer[]{pair.a, pair.b})
                h.assertTrue(PlayerStore.INSTANCE.magic(p).records().raids().contains(RaidDef.GENERIC),
                        "Both casters discover the fallback internally");
            h.assertTrue(ally.getHealth() == allyHp && pair.a.getHealth() == hpA && pair.b.getHealth() == hpB,
                    "The generic burst spares its casters and their team");
            score.removePlayerTeam(team);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step312")
    public static void insufficientManaDoesNotSpendEitherSide(GameTestHelper h) {
        var pair = pair(h, 60, School.FIRE, School.ICE_MAKE);
        var guild = guild(pair);
        var first = PlayerStore.INSTANCE.magic(pair.a);
        var second = PlayerStore.INSTANCE.magic(pair.b);
        float before = first.mana();
        second.spend(second.mana(), h.getLevel().getGameTime());
        UnisonRaids.press(pair.a);
        UnisonRaids.press(pair.b);
        h.assertTrue(first.mana() == before && second.mana() == 0, "An unaffordable raid changes neither Mana pool");
        neverCast(h, pair);
        GuildData.get(pair.a.server).disband(guild);
        h.succeed();
    }

    /** Two friends from different guilds, and time to answer (Evan's beta list, Jan 1 2027: "unison raid spells like how those work"). */
    @GameTest(template = "empty", batch = "step312", timeoutTicks = 130)
    public static void partyMatesCanAnswerWithinFourSeconds(GameTestHelper h) {
        var pair = pair(h, 72, School.FIRE, School.ICE_MAKE);
        party(pair);
        UnisonRaids.press(pair.a);
        h.runAfterDelay(70, () -> UnisonRaids.press(pair.b));
        h.runAfterDelay(90, () -> {
            h.assertTrue(pair.foe.getHealth() < pair.foe.getMaxHealth(), "Party mates of two guilds cast together");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step312", timeoutTicks = 60)
    public static void aRaidThatBreaksOffCostsNothing(GameTestHelper h) {
        var pair = pair(h, 84, School.FIRE, School.ICE_MAKE);
        party(pair);
        var first = PlayerStore.INSTANCE.magic(pair.a);
        float before = first.mana();
        UnisonRaids.press(pair.a);
        UnisonRaids.press(pair.b);
        h.assertTrue(first.mana() < before && first.readyAt(UnisonRaids.COOLDOWN_ID) > 0, "It is paid when it starts");
        PlayerStore.INSTANCE.magic(pair.b).revision++;                       // another set of spells
        h.runAfterDelay(20, () -> {
            h.assertTrue(first.mana() >= before, "Mana comes back: " + first.mana() + " of " + before);
            neverCast(h, pair);
            h.succeed();
        });
    }

    private static void party(Pair pair) {
        for (var c : java.util.List.of(java.util.Map.entry(pair.a, "party invite " + pair.b.getGameProfile().getName()),
                java.util.Map.entry(pair.b, "party join " + pair.a.getGameProfile().getName())))
            c.getKey().server.getCommands().performPrefixedCommand(c.getKey().createCommandSourceStack(), c.getValue());
        if (!com.arcaneguilds.land.Parties.same(pair.a, pair.b)) throw new IllegalStateException("no party");
    }

    private static void neverCast(GameTestHelper h, Pair pair) {
        h.assertTrue(pair.foe.getHealth() == pair.foe.getMaxHealth(), "The target was not hit");
        for (var p : new ServerPlayer[]{pair.a, pair.b}) {
            var data = PlayerStore.INSTANCE.magic(p);
            h.assertTrue(data.readyAt(UnisonRaids.COOLDOWN_ID) == 0 && data.records().raids().isEmpty(),
                    "No cooldown or raid discovery was written");
        }
    }
}
