package com.arcaneguilds.land;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.arcaneguilds.land.ChampionRules.Tally;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

class ChampionRulesTest {
    private static Tally tally(int id, int wins, int losses, long last) {
        return new Tally(new UUID(0, id), wins, losses, last);
    }

    @Test
    void aMonthEndsAtMidnightUtc() {
        assertEquals("2026-12", ChampionRules.month(Instant.parse("2026-12-31T23:59:59Z").toEpochMilli()));
        assertEquals("2027-01", ChampionRules.month(Instant.parse("2027-01-01T00:00:00Z").toEpochMilli()));
    }

    @Test
    void mostWinsThenFewerLossesThenWhoWasFirst() {
        var order = ChampionRules.ranking(List.of(tally(1, 0, 0, 0), tally(2, 3, 2, 10), tally(3, 3, 1, 90), tally(4, 5, 9, 99), tally(5, 3, 1, 80)));
        assertEquals(List.of(4L, 5L, 3L, 2L), order.stream().map(t -> t.who().getLeastSignificantBits()).toList());
    }

    @Test
    void theSaveKeepsTheMonthAndTheChampion() {
        var one = new CompoundTag();
        one.putUUID("id", new UUID(1, 2));
        one.putInt("wins", 4);
        one.putInt("losses", 1);
        one.putLong("last", 77);
        var list = new ListTag();
        list.add(one);
        var tag = new CompoundTag();
        tag.putString("month", "2027-01");
        tag.putString("crowned", "2026-12");
        tag.putUUID("champion", new UUID(3, 4));
        tag.putBoolean("told", false);
        tag.put("players", list);
        assertEquals(tag, DuelChampions.load(tag, null).save(new CompoundTag(), null));
        assertEquals(new ListTag(), DuelChampions.load(new CompoundTag(), null).save(new CompoundTag(), null).get("players"));
    }
}
