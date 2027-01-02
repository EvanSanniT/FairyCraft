package com.arcaneguilds.world.edolas.sky;

import java.util.List;

/**
 * E3.5: the exiled couple's questline as pure rules. The player is sent to the Lacrima Isle, then to the sealed
 * archive behind the palace throne, and comes back to hear what the Queen keeps hidden.
 *
 * <p>All lines are original; the NPCs go by descriptive titles only.
 */
public final class ExileRules {
    public static final int NEW = 0, SEEK_CRYSTAL = 1, CRYSTAL_SEEN = 2, SEEK_LEDGER = 3, LEDGER_READ = 4, DONE = 5;
    /** Exceeds standing for hearing the secret, and Lacrima Shards to take home. */
    public static final int REWARD_REP = 150, REWARD_SHARDS = 6;
    public static final String FARMER = "Exiled Farmer", HERBALIST = "Exiled Herbalist";

    /** What talking to an exile does at {@code stage}: the stage after, and what they say. */
    public record Talk(int next, List<String> lines, boolean reward) {}

    private ExileRules() {}

    public static Talk talk(int stage) {
        return switch (stage) {
            case NEW -> new Talk(SEEK_CRYSTAL, List.of(
                    "Visitors? Up here? Mind the carrots.",
                    "We grew for the palace kitchens once, until we asked a question the palace didn't like.",
                    "Fly to the Lacrima Isle, east of Extalia. Tell us whether the great crystal still hums. If it does, we were right."), false);
            case SEEK_CRYSTAL -> new Talk(SEEK_CRYSTAL, List.of(
                    "The Lacrima Isle floats east of Extalia, a little higher. You'll see it glowing."), false);
            case CRYSTAL_SEEN -> new Talk(SEEK_LEDGER, List.of(
                    "Still humming? Then it's still drinking.",
                    "Behind the throne in the palace there's a small room no one is meant to enter. A ledger rests on the stand there.",
                    "Read it, then come back and tell us what it says."), false);
            case SEEK_LEDGER -> new Talk(SEEK_LEDGER, List.of(
                    "Behind the throne. Walk softly; the guards like their naps, but not that much."), false);
            case LEDGER_READ -> new Talk(DONE, List.of(
                    "So now you know. The Queen sees nothing coming.",
                    "The palace writes down what will happen, and then it sends our own young ones below to make it so.",
                    "We said that out loud once. That's why we live on a rock with a scarecrow.",
                    "Take these. If you tell anyone, tell them gently. Most Exstallians still believe."), true);
            default -> new Talk(DONE, List.of(
                    "The turnips are coming in nicely. Thank you for listening to two old fools."), false);
        };
    }

    /** Reaching the great crystal moves {@link #SEEK_CRYSTAL} on; any other stage is unchanged. */
    public static int crystalReached(int stage) {
        return stage == SEEK_CRYSTAL ? CRYSTAL_SEEN : stage;
    }

    /** Reading the ledger moves {@link #SEEK_LEDGER} on; any other stage is unchanged. */
    public static int ledgerRead(int stage) {
        return stage == SEEK_LEDGER ? LEDGER_READ : stage;
    }

    public static final String CRYSTAL_TEXT = "The crystal hums like a held breath. Up close, the light inside it moves, "
            + "drawn upward from somewhere far below.";
    public static final String LEDGER_TEXT = "The ledger lists next year's prophecies, already written out. Beside each one "
            + "is a name: the Exstallian to be sent below to see it done.";

    /** A short line for /edolas sky quest and the action bar: what the player should do next. */
    public static String goal(int stage) {
        return switch (stage) {
            case NEW -> "Find the exiles' farm isle, south of Extalia.";
            case SEEK_CRYSTAL -> "Visit the great crystal on the Lacrima Isle.";
            case CRYSTAL_SEEN -> "Tell the exiles what you saw.";
            case SEEK_LEDGER -> "Read the ledger behind the palace throne.";
            case LEDGER_READ -> "Return to the exiles.";
            default -> "Done: you know the Queen's secret.";
        };
    }
}
