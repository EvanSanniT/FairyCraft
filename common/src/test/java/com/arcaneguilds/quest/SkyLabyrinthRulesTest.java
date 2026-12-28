package com.arcaneguilds.quest;

import com.arcaneguilds.quest.SkyLabyrinthRules.Door;
import com.arcaneguilds.quest.SkyLabyrinthRules.Room;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class SkyLabyrinthRulesTest {
    @Test
    void threeDifferentDoorsEveryTime() {
        var random = RandomSource.create(7);
        int secret = 0;
        for (int i = 0; i < 2000; i++) for (var last : Room.values()) {
            var doors = SkyLabyrinthRules.doors(i % (SkyLabyrinthRules.ROOMS - 1), last, random);
            assertEquals(3, doors.size());
            assertEquals(3, doors.stream().map(Door::room).collect(Collectors.toSet()).size());
            assertEquals(3, doors.stream().map(Door::prize).collect(Collectors.toSet()).size());
            assertTrue(doors.stream().noneMatch(d -> d.room() == last || d.room() == Room.KEEPER));
            secret += (int) doors.stream().filter(d -> d.room() == Room.SECRET).count();
        }
        assertEquals(SkyLabyrinthRules.SECRET * 7 / 8, secret / 16000., .02);
        assertEquals(Room.KEEPER, SkyLabyrinthRules.doors(SkyLabyrinthRules.ROOMS - 1, Room.RACE, random).getFirst().room());
    }

    @Test
    void dangerPays() {
        for (var room : Room.values()) for (var prize : SkyLabyrinthRules.Prize.values()) for (int d = 1; d < 3; d++) {
            assertTrue(new Door(room, d + 1, prize).points() > new Door(room, d, prize).points());
            assertTrue(SkyLabyrinthRules.strength(0, d + 1) > SkyLabyrinthRules.strength(0, d));
        }
        for (var room : new Room[] {Room.RACE, Room.CLIMB}) assertTrue(SkyLabyrinthRules.seconds(room, 3) >= 15);
    }

    @Test
    void aWholeRunPaysAboutABoss() {
        var random = RandomSource.create(3);
        double all = 0;
        for (int run = 0; run < 500; run++) {
            Room last = null;
            for (int done = 0; done < SkyLabyrinthRules.ROOMS; done++) {
                var doors = SkyLabyrinthRules.doors(done, last, random);
                var door = doors.get(random.nextInt(doors.size()));
                all += door.points();
                last = door.room();
            }
        }
        int pay = SkyLabyrinthRules.jewel((int) (all / 500), 100, true);
        assertEquals(1, pay / (double) QuestPay.jewel(100, 6), .15);
        assertEquals(50, SkyLabyrinthRules.afterFall(100));
    }
}
