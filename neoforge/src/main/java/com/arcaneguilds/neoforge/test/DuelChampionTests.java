package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.gem.Gems;
import com.arcaneguilds.land.DuelChampions;
import com.arcaneguilds.quest.Quests;

import dev.architectury.event.events.common.PlayerEvent;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.time.Instant;

/** The monthly duel Champion: crowned once when the month turns, with 500 gems and a gold, bold title, online or not. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class DuelChampionTests {
    private static void at(String when) {
        DuelChampions.useTestTime(Instant.parse(when).toEpochMilli());
    }

    /** True when "Champion" stands in the name in gold and bold. */
    private static boolean gold(Component name) {
        return name.toFlatList().stream().anyMatch(c -> c.getString().equals("Champion") && c.getStyle().isBold()
                && TextColor.fromLegacyFormat(ChatFormatting.GOLD).equals(c.getStyle().getColor()));
    }

    private static long gems(ServerPlayer p) {
        return Gems.balance(p.server, p.getUUID());
    }

    @GameTest(template = "empty", batch = "duel_champion", timeoutTicks = 300)
    public static void theBestOfTheMonthIsCrownedOnce(GameTestHelper h) {
        var s = h.getLevel().getServer();
        var a = MagicTrainingTests.survivalPlayer(h);
        var b = MagicTrainingTests.survivalPlayer(h);
        at("2100-01-05T12:00:00Z");
        h.runAfterDelay(25, () -> {
            DuelChampions.won(s, a.getUUID(), b.getUUID());
            DuelChampions.won(s, b.getUUID(), a.getUUID());
            DuelChampions.won(s, a.getUUID(), b.getUUID());
            at("2100-01-31T23:59:59Z");
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(!DuelChampions.is(a) && gems(a) == 0 && !gold(a.getDisplayName()), "not before the month is over");
            at("2100-02-01T00:00:00Z");
        });
        h.runAfterDelay(75, () -> {
            h.assertTrue(DuelChampions.is(a) && gems(a) == 500 && gems(b) == 0, "the best one gets 500 gems, was " + gems(a));
            h.assertTrue(gold(a.getDisplayName()) && gold(a.getTabListDisplayName()) && !gold(b.getDisplayName()), "and the gold title");
            h.assertTrue(Quests.titles(a).contains("Duel Champion, January 2100"), "kept in /titles, was " + Quests.titles(a));
            h.assertTrue(DuelChampions.wins(s, a.getUUID()) == 0, "everyone starts over");
        });
        h.runAfterDelay(100, () -> {
            h.assertTrue(gems(a) == 500, "paid once");
            at("2100-03-01T00:00:00Z");
        });
        h.runAfterDelay(125, () -> {
            h.assertTrue(DuelChampions.is(a) && gems(a) == 500, "a month without duels crowns nobody");
            DuelChampions.won(s, b.getUUID(), a.getUUID());
            s.getPlayerList().remove(b);
            at("2100-04-02T00:00:00Z");
        });
        h.runAfterDelay(150, () -> {
            try {
                h.assertTrue(DuelChampions.is(b) && gems(b) == 500, "crowned while away");
                h.assertFalse(DuelChampions.is(a) || gold(a.getDisplayName()), "the old Champion's title ends");
                h.assertFalse(Quests.titles(b).contains("Duel Champion, March 2100"), "not told yet");
                PlayerEvent.PLAYER_JOIN.invoker().join(b);
                h.assertTrue(Quests.titles(b).contains("Duel Champion, March 2100") && gems(b) == 500, "told at login, paid once");
                h.succeed();
            } finally {
                DuelChampions.useTestTime(null);
            }
        });
    }
}
