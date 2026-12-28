package com.arcaneguilds.quest;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/** The numbers of the Sky Labyrinth: which doors stand open, how hard the rooms behind them are and what they bring. */
public final class SkyLabyrinthRules {
    private SkyLabyrinthRules() {}

    /** The level it opens at, and the rooms of a whole run; the last one is the Keeper's. */
    public static final int LEVEL = 30, ROOMS = 8;
    /** A fall costs this share of the pot. */
    public static final double FALL = .5;
    /** The chance that one of the three doors is a secret one. */
    public static final double SECRET = .12;
    private static final int KEEPER = 40;
    private static final int BASIC = 12, CORE = 70;
    /** A whole run of middling doors pays this share of a boss's Jewel on the first visit of the day, later ones a quarter. */
    private static final double SHARE = 1, AGAIN = .25;
    private static final int WHOLE = 150;

    public enum Room {
        GUARDS("Guards", "Beat everyone in the room.", 8),
        BEAST("Beast", "One big beast lives here.", 11),
        RACE("Race", "Reach the flag before the time is up.", 9),
        RUNES("Runes", "Watch the runes, then step on them in the same order.", 8),
        FALLING("Falling floor", "The floor falls away. Stay up until the bell.", 9),
        CLIMB("Climb", "The labyrinth turns and you weigh little. Jump to the top.", 8),
        SECRET("Secret room", "Nobody has been here for years. Take what you find.", 14),
        KEEPER("The Keeper", "The last room. Beat the Keeper of the labyrinth.", SkyLabyrinthRules.KEEPER);

        public final String title, task;
        public final int points;

        Room(String title, String task, int points) {
            this.title = title;
            this.task = task;
            this.points = points;
        }

        public boolean fight() {
            return this == GUARDS || this == BEAST || this == KEEPER;
        }
    }

    /** What a room brings beside its points. */
    public enum Prize {
        JEWEL("Half again as much Jewel"), PARTS("Armour materials"), REST("Heals half of your health");

        public final String text;

        Prize(String text) {
            this.text = text;
        }
    }

    /** One way on: what is behind it, how dangerous it is (1 to 3), and its prize. */
    public record Door(Room room, int danger, Prize prize) {
        public int points() {
            return (int) Math.round(room.points * worth(danger) * (prize == Prize.JEWEL ? 1.5 : 1));
        }

        public int parts() {
            return prize == Prize.PARTS ? 1 + danger : 0;
        }
    }

    private static double worth(int danger) {
        return .5 + .5 * danger;
    }

    /**
     * The doors after {@code done} rooms: three different rooms, none like the last one, one of each danger, each with another
     * prize. Before the last room there is only the Keeper's.
     */
    public static List<Door> doors(int done, Room last, RandomSource random) {
        if (done >= ROOMS - 1) return List.of(new Door(Room.KEEPER, 1, Prize.PARTS));
        var rooms = new ArrayList<>(List.of(Room.GUARDS, Room.BEAST, Room.RACE, Room.RUNES, Room.FALLING, Room.CLIMB));
        rooms.remove(last);
        var prizes = new ArrayList<>(List.of(Prize.values()));
        var out = new ArrayList<Door>();
        int secret = last != Room.SECRET && random.nextDouble() < SECRET ? 1 + random.nextInt(3) : 0;
        for (int danger = 1; danger <= 3; danger++) {
            var room = rooms.remove(random.nextInt(rooms.size()));
            var prize = prizes.remove(random.nextInt(prizes.size()));
            out.add(danger == secret ? new Door(Room.SECRET, 1, prize) : new Door(room, danger, prize));
        }
        // so nobody can tell the danger from the place of the door
        for (int i = out.size() - 1; i > 0; i--) out.set(i, out.set(random.nextInt(i + 1), out.get(i)));
        return out;
    }

    /** Seconds a room of this danger gives, or asks for. */
    public static int seconds(Room room, int danger) {
        return switch (room) {
            case RACE -> 40 - 7 * danger;
            case FALLING -> 15 + 5 * danger;
            case CLIMB -> 65 - 10 * danger;
            default -> 0;
        };
    }

    /** How many runes light up. */
    public static int runes(int danger) {
        return 3 + danger;
    }

    /** Guards come in this many waves, each of so many. */
    public static int waves(int danger) {
        return 1 + danger;
    }

    public static int guards(int danger, int players) {
        return 3 + danger + 2 * (Math.max(1, players) - 1);
    }

    /** Foes get a little stronger behind every door. */
    public static double strength(int done, int danger) {
        return (.5 + .3 * danger) * (1 + .05 * done);
    }

    public static int afterFall(int pot) {
        return (int) Math.floor(pot * (1 - FALL));
    }

    public static int jewel(int points, int rating, boolean firstToday) {
        return (int) Math.round(points / (double) WHOLE * SHARE * QuestPay.jewel(rating, 6) * (firstToday ? 1 : AGAIN) / 10) * 10;
    }

    /** Materials a pot of {@code points} holds, beside those behind the doors. */
    public static int materials(int points) {
        return points / BASIC;
    }

    public static int cores(int points) {
        return points / CORE;
    }
}
