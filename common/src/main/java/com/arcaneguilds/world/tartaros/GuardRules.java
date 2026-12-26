package com.arcaneguilds.world.tartaros;

import java.util.List;

/**
 * The soldiers a gate demon calls to its fight: pure rules. A wave comes every {@link #WAVE_EVERY} ticks, and at two
 * points in the demon's health a Captain comes with one. While its Captain stands the demon is warded and takes only
 * {@link #WARDED_TAKES} of each blow, so a party has to turn on the Captain first. (Titles are descriptions.)
 */
public final class GuardRules {
    private GuardRules() {}

    /** A demon's soldiers: their title, and skin and extras for StoryMageRenderer; the same for their Captain. */
    public record Troop(String soldier, String look, String extra, String captain, String captainLook, String captainExtra) {}

    private static final List<Troop> TROOPS = List.of(
            new Troop("Powder Soldier", "cube_soldier", "helm", "Powder Captain", "cube_captain", "horns,shoulder,axe"),
            new Troop("Thunder Scout", "cube_scout", "staff", "Thunder Captain", "cube_captain", "cape,shoulder,staff"),
            new Troop("Winged Scout", "cube_scout", "wings", "Winged Captain", "cube_captain", "wings,shoulder"),
            new Troop("Hollow Soldier", "shade_soldier", "hood", "Hollow Captain", "shade_soldier", "horns,cape"),
            new Troop("Iron Soldier", "cube_soldier", "sword", "Iron Captain", "cube_captain", "shoulder,hammer"),
            new Troop("Crown Guard", "face_warden", "helm,sword", "Crown Captain", "face_warden", "horns,cape,axe"),
            new Troop("Frost Soldier", "frozen_echo", "sword", "Frost Captain", "frozen_echo", "horns,shoulder"),
            new Troop("Briar Soldier", "cube_scout", "horns", "Briar Captain", "cube_captain", "horns,cape"),
            new Troop("Plague Soldier", "cube_soldier", "hood", "Plague Captain", "cube_captain", "hood,staff"),
            new Troop("Risen Soldier", "graveyard_specter", "sword", "Risen Captain", "graveyard_specter", "horns,shoulder,axe"));

    public static Troop troop(int kind) {
        return TROOPS.get(kind);
    }

    public static final int FIRST_WAVE = 20 * 8, WAVE_EVERY = 20 * 25;
    /** Shares of the demon's health at which its Captain comes. */
    public static final double[] CAPTAIN_AT = {2 / 3.0, 1 / 3.0};
    public static final double WARDED_TAKES = .3;
    /** A soldier's health is this share of its demon's (within bounds); a Captain has this many soldiers' health. */
    private static final double HEALTH_SHARE = 1 / 20.0, LEAST = 1_400, MOST = 2_800, CAPTAIN_HEALTH = 8;
    /** A soldier's blow before the target's defences, as a share of a full life. A Captain hits harder. */
    public static final double BLOW = .3, CAPTAIN_BLOW = .5;

    /** How many soldiers come in a wave. */
    public static int wave(int players) {
        return Math.clamp(2 + players / 2, 2, 6);
    }

    /** The most soldiers that stand at once (a Captain comes on top). */
    public static int most(int players) {
        return Math.clamp(4 + players, 5, 10);
    }

    /** Whether the next Captain is due: {@code called} have come so far, {@code left} is the demon's share of health. */
    public static boolean captainDue(int called, double left) {
        return called < CAPTAIN_AT.length && left <= CAPTAIN_AT[called];
    }

    public static double health(int kind, boolean captain, int players) {
        double soldier = Math.clamp(GateBossRules.health(kind, 1) * HEALTH_SHARE, LEAST, MOST);
        return captain ? soldier * CAPTAIN_HEALTH * (1 + GateBossRules.PARTY_HEALTH * Math.max(0, players - GateBossRules.PARTY)) : soldier;
    }
}
