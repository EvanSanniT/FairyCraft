package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.GuildGoals;
import com.arcaneguilds.guild.GuildLevels;
import com.arcaneguilds.guild.Wars;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.Parties;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.quest.Helpers;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.WorldEvents;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Arrow;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

/** What players do for each other: healing at events, helping with quests, guild goals and war pots (Evan, Jan 2 2027). */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class TogetherTests {
    private static void run(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), cmd);
    }

    @GameTest(template = "empty", batch = "together_1", timeoutTicks = 100)
    public static void aHealerIsPaidAtAWorldEvent(GameTestHelper h) {
        var server = h.getLevel().getServer();
        WorldEvents.stop(server, false);
        var fighter = CouncilTests.officer(h);
        var healer = CouncilTests.officer(h);
        var idle = CouncilTests.officer(h);
        var bank = new HashMap<UUID, Long>();
        Jewels.useTestBank(bank);
        try {
            fighter.setHealth(2);
            Helpers.heal(healer, fighter, 10);
            h.assertTrue(WorldEvents.start(server, WorldEvents.Kind.DARK_GUILD_RAID, fighter), "an event");
            WorldEvents.stop(server, true);
            h.assertTrue(bank.isEmpty(), "healing before it counts for nothing: " + bank);

            h.assertTrue(WorldEvents.start(server, WorldEvents.Kind.DARK_GUILD_RAID, fighter), "another");
            var foe = WorldEvents.foes().getFirst();
            foe.hurt(foe.damageSources().playerAttack(fighter), 4);
            for (int i = 0; i < 2; i++) {
                fighter.setHealth(1);
                Helpers.heal(healer, fighter, fighter.getMaxHealth());
            }
            Helpers.heal(healer, fighter, 10);                                // nothing left to heal
            WorldEvents.stop(server, true);
            long paid = bank.getOrDefault(healer.getUUID(), 0L);
            h.assertTrue(paid > 0 && paid == bank.getOrDefault(fighter.getUUID(), 0L), "both are paid in full: " + bank);
            h.assertFalse(bank.containsKey(idle.getUUID()), "standing by pays nothing");
        } finally {
            Jewels.useTestBank(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "together_2", timeoutTicks = 100)
    public static void aFriendWhoDidTheQuestBeforeGetsAShare(GameTestHelper h) {
        var owner = CouncilTests.officer(h);
        var friend = CouncilTests.officer(h);
        var q = Step43Tests.quest("dailies/daily_monster_sweep");
        Quests.start(friend, q);
        h.assertTrue(Quests.forceComplete(friend, q), "the friend did it earlier");
        run(owner, "party invite " + friend.getGameProfile().getName());
        run(friend, "party join " + owner.getGameProfile().getName());
        h.assertTrue(Parties.same(owner, friend), "one party");
        Quests.start(owner, q);
        var bank = new HashMap<UUID, Long>();
        Jewels.useTestBank(bank);
        try {
            long xp = PlayerStore.INSTANCE.magic(friend).xp();
            for (int i = 0; i < 10; i++) {
                var z = EntityType.ZOMBIE.create(h.getLevel());
                z.moveTo(owner.position());
                z.die(z.damageSources().playerAttack(owner));
            }
            if (Quests.active(owner, q.id())) Quests.talk(owner, q.turnIn());
            h.assertFalse(Quests.active(owner, q.id()), "the quest is done");
            long mine = bank.getOrDefault(owner.getUUID(), 0L), theirs = bank.getOrDefault(friend.getUUID(), 0L);
            h.assertTrue(theirs == Math.round(q.reward().jewel() * .5) && mine > theirs, "half the Jewel: " + theirs + " next to " + mine);
            h.assertTrue(PlayerStore.INSTANCE.magic(friend).xp() > xp, "and some XP");
        } finally {
            Jewels.useTestBank(null);
            run(owner, "party leave");
            run(friend, "party leave");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "together_3", timeoutTicks = 100)
    public static void aWarPotGoesToTheWinnerOrBack(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var a = CouncilTests.officer(h);
        var b = CouncilTests.officer(h);
        String na = "PotA" + System.nanoTime() % 1000000, nb = "PotB" + System.nanoTime() % 1000000;
        run(a, "guild create " + na);
        run(b, "guild create " + nb);
        var bank = new HashMap<UUID, Long>();
        Jewels.useTestBank(bank);
        try {
            bank.put(a.getUUID(), 9_000L);
            bank.put(b.getUUID(), 20_000L);
            run(a, "war declare " + nb);
            run(b, "war accept");
            h.assertFalse(Wars.enemies(a, b), "nobody bets what they don't have");
            bank.put(a.getUUID(), 20_000L);
            run(a, "war declare " + nb + " 15000");
            h.assertTrue(bank.get(a.getUUID()) == 20_000, "nothing is taken before they accept");
            h.assertTrue(Wars.declare(b, na, 5_000) != null && !Wars.enemies(a, b), "another sum is no yes");
            run(b, "war accept");
            h.assertTrue(Wars.enemies(a, b) && bank.get(a.getUUID()) == 5_000 && bank.get(b.getUUID()) == 5_000, "both paid in: " + bank);
            h.assertTrue(Wars.peace(a) == null && Wars.peace(b) == null, "peace");
            h.assertTrue(bank.get(a.getUUID()) == 20_000 && bank.get(b.getUUID()) == 20_000, "both halves go back: " + bank);
            run(a, "war declare " + nb + " 15000");
            run(b, "war accept");
            run(b, "war surrender confirm");
            h.assertTrue(bank.get(a.getUUID()) == 35_000 && bank.get(b.getUUID()) == 5_000, "the winner takes it all: " + bank);
        } finally {
            Jewels.useTestBank(null);
        }
        for (var p : List.of(a, b)) GuildData.get(server).disband(GuildData.get(server).of(p.getUUID()));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "together_4", timeoutTicks = 100)
    public static void aGuildReachesAWeeklyGoalAndGrows(GameTestHelper h) {
        var data = GuildData.get(h.getLevel().getServer());
        var a = CouncilTests.officer(h);
        var b = CouncilTests.officer(h);
        run(a, "guild create Goal" + System.nanoTime() % 1000000);
        var g = data.of(a.getUUID());
        data.addMember(g, b.getUUID());
        var bank = new HashMap<UUID, Long>();
        Jewels.useTestBank(bank);
        long[] week = {5000};
        GuildGoals.useTestWeek(() -> week[0]);
        try {
            for (int i = 0; i < 1; i++) GuildGoals.helped(a);   // two members need two
            week[0]++;
            GuildGoals.helped(a);
            h.assertTrue(bank.isEmpty() && GuildGoals.lines(g, a.getUUID()).get(2).have() == 1, "a new week starts at nothing");
            for (int i = 0; i < 4; i++) GuildGoals.helped(a);
            h.assertTrue(bank.getOrDefault(a.getUUID(), 0L) > 0 && !bank.containsKey(b.getUUID()), "whoever did their part is paid: " + bank);
            h.assertTrue(g.guildXp == GuildGoals.XP && GuildGoals.lines(g, a.getUUID()).get(2).done(), "and the guild learns from it");
            long paid = bank.get(a.getUUID());
            for (int i = 0; i < 5; i++) GuildGoals.helped(a);
            h.assertTrue(bank.get(a.getUUID()) == paid && g.guildXp == GuildGoals.XP, "once a week");
            GuildLevels.earn(a.server, g, GuildLevels.from(3) - g.guildXp);
            h.assertTrue(GuildLevels.level(g.guildXp) == 3 && GuildLevels.land(g.guildXp) == 1, "levels bring land");
            var back = GuildData.load(data.save(new net.minecraft.nbt.CompoundTag(), h.getLevel().registryAccess()), h.getLevel().registryAccess());
            h.assertTrue(GuildGoals.lines(back.of(a.getUUID()), a.getUUID()).get(2).done(), "and it is all saved");
        } finally {
            GuildGoals.useTestWeek(null);
            Jewels.useTestBank(null);
            data.disband(g);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "together_5", timeoutTicks = 100)
    public static void aLastMomentDodgeGivesOneAttackBack(GameTestHelper h) {
        var p = CouncilTests.officer(h);
        var d = PlayerStore.INSTANCE.magic(p);
        if (!d.hasChosen()) d.bind(School.FIRE, 0);
        d.regen(d.maxMana());
        var attack = MagicKits.active().schools().get(d.schoolId()).starterMoves().stream().map(MagicKits::def)
                .filter(m -> m != null && FairFights.breathCost(m) >= 1).findFirst().orElseThrow();
        for (boolean close : new boolean[]{false, true}) {
            Casting.clear(p);
            d.regen(d.maxMana());
            long now = h.getLevel().getServer().overworld().getGameTime();
            d.clearCooldownsForTest();
            for (int i = 0; i < 4; i++) d.breathe(attack, now);
            long wait = d.breathLeft(attack, now);
            h.assertTrue(wait > 0, "out of breath");
            var arrow = new Arrow(EntityType.ARROW, h.getLevel());
            arrow.moveTo(p.getX() + (close ? 4 : 14), p.getY() + 1, p.getZ());
            arrow.setDeltaMovement(-1, 0, 0);
            h.getLevel().addFreshEntity(arrow);
            Casting.input(p, "dodge");
            arrow.discard();
            long left = d.breathLeft(attack, now);
            h.assertTrue(close ? left == 0 : left == wait, (close ? "one attack is back" : "too early brings nothing") + ": " + left + " of " + wait);
        }
        h.succeed();
    }

    /** Leaving before the end costs nobody their share: an event, a friend's quest and a broken Unison Raid wait for the next login. */
    @GameTest(template = "empty", batch = "together_away", timeoutTicks = 100)
    public static void whatSomebodyEarnedWaitsForThem(GameTestHelper h) {
        var server = h.getLevel().getServer();
        WorldEvents.stop(server, false);
        var stays = CouncilTests.officer(h);
        var left = CouncilTests.officer(h);
        PlayerStore.INSTANCE.magic(left).bind(School.FIRE, 0);
        var q = Step43Tests.quest("dailies/daily_monster_sweep");
        Quests.start(left, q);
        Quests.forceComplete(left, q);
        run(stays, "party invite " + left.getGameProfile().getName());
        run(left, "party join " + stays.getGameProfile().getName());
        Quests.start(stays, q);
        var bank = new HashMap<UUID, Long>();
        Jewels.useTestBank(bank);
        try {
            h.assertTrue(WorldEvents.start(server, WorldEvents.Kind.DARK_GUILD_RAID, stays), "an event");
            var foe = WorldEvents.foes().getFirst();
            for (var p : List.of(stays, left)) {
                foe.invulnerableTime = 0;
                foe.hurt(foe.damageSources().playerAttack(p), 2);
            }
            for (int i = 0; i < 10; i++) {
                var z = EntityType.ZOMBIE.create(h.getLevel());
                z.moveTo(stays.position());
                z.die(z.damageSources().playerAttack(stays));
            }
            server.getPlayerList().remove(left);
            WorldEvents.stop(server, true);
            long event = bank.getOrDefault(stays.getUUID(), 0L);
            if (Quests.active(stays, q.id())) Quests.talk(stays, q.turnIn());
            com.arcaneguilds.quest.WhileAway.keep(server, left.getUUID(), new com.arcaneguilds.quest.WhileAway.Due("", 0, 0, false, 15));
            h.assertTrue(event > 0 && !bank.containsKey(left.getUUID()), "nothing comes while they are away: " + bank);
            var d = PlayerStore.INSTANCE.magic(left);
            d.spend(d.mana(), h.getLevel().getGameTime());
            long xp = d.xp();
            com.arcaneguilds.quest.WhileAway.arrive(left);
            d = PlayerStore.INSTANCE.magic(left);
            long friend = Math.round(q.reward().jewel() * .5);
            h.assertTrue(bank.getOrDefault(left.getUUID(), 0L) == event + friend, "the event's share and the friend's, " + event + " + " + friend + ": " + bank);
            h.assertTrue(d.xp() > xp && d.mana() >= 15, "XP and the Mana of the raid: " + d.mana());
            com.arcaneguilds.quest.WhileAway.arrive(left);
            h.assertTrue(bank.get(left.getUUID()) == event + friend, "once");
        } finally {
            Jewels.useTestBank(null);
            WorldEvents.stop(server, false);
            run(stays, "party leave");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "together_bag", timeoutTicks = 100)
    public static void armourNeverFallsOutOfAFullBag(GameTestHelper h) {
        var p = CouncilTests.officer(h);
        PlayerStore.INSTANCE.magic(p).bind(School.FIRE, 0);
        var chest = com.arcaneguilds.magic.kit.ArmourCatalog.Slot.CHEST;
        h.assertTrue(com.arcaneguilds.magic.Armour.equip(p, chest, "arcaneguilds:guild_uniform"), "the uniform is on");
        for (int i = 0; i < p.getInventory().items.size(); i++) p.getInventory().items.set(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK, 64));
        h.assertFalse(com.arcaneguilds.magic.Armour.equip(p, chest, ""), "no room to take it off");
        h.assertTrue(com.arcaneguilds.magic.Armour.holds(p, chest, "arcaneguilds:guild_uniform"), "so it stays on");
        h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(4)).isEmpty(), "and nothing lies on the ground");
        p.getInventory().items.set(5, net.minecraft.world.item.ItemStack.EMPTY);
        h.assertTrue(com.arcaneguilds.magic.Armour.equip(p, chest, "") && !p.getInventory().items.get(5).isEmpty(), "with a free slot it goes there");
        h.succeed();
    }
}
