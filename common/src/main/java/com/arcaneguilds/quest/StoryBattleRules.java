package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Chapter;
import com.arcaneguilds.quest.QuestCatalog.Kind;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;

/**
 * Part 1: pure rules for private story battles in {@code arcaneguilds:story}.
 * Each running battle gets one slot spaced {@value #SPACING} blocks apart along X, up to {@value #MAX_SLOTS} slots.
 */
public final class StoryBattleRules {
    private StoryBattleRules() {}

    /** Blocks between adjacent arena slots along X. */
    public static final int SPACING = 1024;
    /** Base Y coordinate of every arena slot origin. */
    public static final int BASE_Y = 64;
    /** Maximum concurrent private story battles. */
    public static final int MAX_SLOTS = 16;
    /** How long party invitations stay clickable (60 seconds). */
    public static final int INVITE_TICKS = 20 * 60;
    /** Delay after the owner arrives before foes spawn (3 seconds). */
    public static final int START_DELAY_TICKS = 20 * 3;
    /** Pause after winning before everyone returns home (8 seconds). */
    public static final int WIN_DELAY_TICKS = 20 * 8;
    /** Empty battle grace window before cleanup frees the slot (30 seconds). */
    public static final int EMPTY_GRACE_TICKS = 20 * 30;
    /** Max players per story battle (matches {@link Party#QUEST_MAX}). */
    public static final int MAX_PLAYERS = Party.QUEST_MAX;
    /** Maximum allowed arena dimensions. */
    public static final int MAX_WIDTH = 64;
    public static final int MAX_HEIGHT = 40;
    public static final int MAX_LENGTH = 64;
    /** Per-tick block-placement time budget so building never stalls the server past 50 ms. */
    public static final long BUILD_BUDGET_NANOS = 12_000_000L;

    public static final String ALL_BUSY = "All story battle arenas are busy right now. Try again in a moment.";
    public static final String NOT_INVITED = "That battle has not invited you, or the invitation expired.";
    public static final String FULL = "That story battle is already full (4 players max).";
    public static final String NO_BATTLE = "There is no active story battle to join.";

    /** World X origin of {@code slot}. */
    public static int originX(int slot) {
        return slot * SPACING;
    }

    /** Slot index matching an X coordinate, or -1 if outside valid slots. */
    public static int slotAt(double x) {
        int slot = (int) Math.floor((x + SPACING / 2.0) / SPACING);
        return slot < 0 || slot >= MAX_SLOTS ? -1 : slot;
    }

    /** First free slot index in {@code 0..MAX_SLOTS-1}, or -1 when all are busy. */
    public static int freeSlot(boolean[] busy) {
        for (int i = 0; i < MAX_SLOTS && i < busy.length; i++) {
            if (!busy[i]) return i;
        }
        return -1;
    }

    /** True when a quest step uses a private story battle copy. */
    public static boolean isInstanced(Chapter chapter, Task task, boolean hasArena) {
        return hasArena
                && chapter != null
                && chapter.kind() == Kind.STORY
                && task != null
                && task.type() == TaskType.DEFEAT;
    }

    /** True when a battle with nobody inside should end and free its slot. */
    public static boolean emptyTimedOut(long emptySince, long now) {
        return emptySince >= 0 && now - emptySince >= EMPTY_GRACE_TICKS;
    }

    /** Why a player cannot join a battle via invitation (null when allowed). */
    public static String joinRefusal(boolean alreadyMember, boolean invited, long now, long invitedUntil, int members) {
        if (alreadyMember) return null;
        if (!invited || now > invitedUntil) return NOT_INVITED;
        if (members >= MAX_PLAYERS) return FULL;
        return null;
    }

    /** True when {@code [x, y, z]} fits inside a structure of size {@code [sx, sy, sz]}. */
    public static boolean insideBounds(int x, int y, int z, int sx, int sy, int sz) {
        return x >= 0 && x < sx && y >= 0 && y < sy && z >= 0 && z < sz;
    }

    /** True when a structure size fits inside the {@code 64 x 40 x 64} arena limit. */
    public static boolean validSize(int sx, int sy, int sz) {
        return sx > 0 && sy > 0 && sz > 0 && sx <= MAX_WIDTH && sy <= MAX_HEIGHT && sz <= MAX_LENGTH;
    }
}
