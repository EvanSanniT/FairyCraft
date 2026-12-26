package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.crate.CrateData;
import com.arcaneguilds.crate.CrateKind;
import com.arcaneguilds.crate.CrateRegistry;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.crate.VoteSites;
import com.arcaneguilds.crate.Votes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Votes: one locked key each, counted by day, only from the console, and none lost while the player is away. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class VoteTests {
    private static final List<VoteSites.Site> TWO = List.of(new VoteSites.Site("One", "https://one.example/vote", "one.example"),
            new VoteSites.Site("Two Words", "https://two.example/vote", ""));

    private static ServerPlayer player(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.getInventory().clearContent();
        return p;
    }

    private static void console(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), cmd);
    }

    @GameTest(template = "empty", batch = "vote_1", timeoutTicks = 100)
    public static void aVoteFromTheConsoleGivesALockedKey(GameTestHelper h) {
        var p = player(h);
        String name = p.getGameProfile().getName();
        try {
            VoteSites.use(List.of());
            console(p, "crate vote " + name);
            h.assertTrue(p.getInventory().isEmpty(), "nothing while no sites are listed");
            VoteSites.use(TWO);
            p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "/crate vote " + name);
            p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack().withPermission(2), "/crate vote " + name);
            h.assertTrue(p.getInventory().isEmpty(), "neither an operator in game nor a command block can fake a vote");
            console(p, "crate vote " + name + " ONE.example");
            h.assertTrue(Crates.keys(p, CrateKind.VOTE) == 1, "one vote, one key");
            var key = p.getInventory().items.stream().filter(s -> s.is(CrateRegistry.KEYS.get(CrateKind.VOTE).get())).findFirst().orElseThrow();
            h.assertTrue(p.getUUID().equals(Crates.owner(key)), "locked to the voter");
            console(p, "crate vote " + name + " One");
            console(p, "crate vote " + name + " somewhere.else");
            h.assertTrue(Crates.keys(p, CrateKind.VOTE) == 1, "the same site and an unknown one don't count");
            console(p, "/crate vote " + name.toLowerCase(java.util.Locale.ROOT) + " two words");
            h.assertTrue(Crates.keys(p, CrateKind.VOTE) == 2, "the other site does, in any case and with a slash");
            console(p, "crate vote " + name);
            h.assertTrue(Crates.keys(p, CrateKind.VOTE) == 2, "and then the day is full");
            console(p, "crate vote Nobody_Ever_Here");
            p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "/vote");
        } finally {
            VoteSites.use(List.of());
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "vote_2", timeoutTicks = 100)
    public static void aStreakPaysLockedFragmentsAndSurvivesASave(GameTestHelper h) {
        var p = player(h);
        var server = p.server;
        var who = p.getGameProfile();
        long day = 20_000;
        try {
            VoteSites.use(TWO);
            for (int i = 0; i < 6; i++) h.assertTrue(Votes.receive(server, who, "", day + i), "day " + i);
            h.assertTrue(Crates.fragments(p, CrateKind.RARE) == 0, "nothing extra yet");
            var again = CrateData.load(CrateData.get(server).save(new CompoundTag(), server.registryAccess()), server.registryAccess());
            h.assertTrue(again.votes(p.getUUID()).equals(CrateData.get(server).votes(p.getUUID())), "the streak is saved");

            server.getPlayerList().remove(p);
            for (int i = 6; i < 14; i++) h.assertTrue(Votes.receive(server, who, "One", day + i), "away on day " + i);
            var waiting = CrateData.get(server).waiting(p.getUUID());
            int keys = 0, rare = 0, cosmetic = 0;
            for (var s : waiting) {
                h.assertTrue(p.getUUID().equals(Crates.owner(s)), "all of it is locked");
                if (s.is(CrateRegistry.KEYS.get(CrateKind.VOTE).get())) keys += s.getCount();
                if (s.is(CrateRegistry.FRAGMENTS.get(CrateKind.RARE).get())) rare += s.getCount();
                if (s.is(CrateRegistry.FRAGMENTS.get(CrateKind.COSMETIC).get())) cosmetic += s.getCount();
            }
            h.assertTrue(keys == 8 && rare == 12 && cosmetic == 6, "it waits for them: " + keys + ", " + rare + ", " + cosmetic);
        } finally {
            VoteSites.use(List.of());
        }
        h.succeed();
    }
}
