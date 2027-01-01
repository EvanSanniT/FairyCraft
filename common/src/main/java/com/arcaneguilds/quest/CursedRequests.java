package com.arcaneguilds.quest;

import com.arcaneguilds.land.Duels;
import com.arcaneguilds.magic.PracticeArena;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A few of the fresh requests are cursed ({@link QuestGen#cursed}) and say so on their paper. Until the work is handed in
 * or given up, whoever took one gets hungry faster and their Mana comes back slower. It pays half as much again.
 *
 * <p>The curse rests in duels, in practice and in story battles, so it never decides a fight between mages, and it never
 * starves anyone: it stops while there is still food enough to run.
 */
public final class CursedRequests {
    private CursedRequests() {}

    /** What the client adds to the story of a cursed request. */
    static final String WARNING = " This job is cursed: until you hand it in you get hungry faster and your Mana comes back slower. It pays half as much again.";
    static final double PAY = 1.5;
    /** The share of Mana regen a cursed mage keeps. */
    public static final float REGEN = .75f;
    /** Exhaustion a second: a point of food every 40 seconds. */
    static final float HUNGER = .1f;
    /** The curse eats no further than this. At 6 and below nobody can run. */
    static final int FOOD_LEFT = 8;

    private static final Set<UUID> CURSED = new HashSet<>();

    /** Once a second, for every mage: {@code quests} are the ones they are on. */
    static void tick(ServerPlayer p, Set<String> quests) {
        if (quests.stream().noneMatch(QuestGen::cursed) || rests(p)) {
            CURSED.remove(p.getUUID());
            return;
        }
        CURSED.add(p.getUUID());
        if (p.getFoodData().getFoodLevel() > FOOD_LEFT) p.causeFoodExhaustion(HUNGER);
        if (p.server.getTickCount() % 60 == 0)
            p.serverLevel().sendParticles(ParticleTypes.WITCH, p.getX(), p.getY() + 1, p.getZ(), 4, .3, .5, .3, 0);
    }

    private static boolean rests(ServerPlayer p) {
        return !p.isAlive() || p.isCreative() || p.isSpectator() || Duels.inDuel(p) || PracticeArena.active(p) || StoryBattles.contains(p);
    }

    static void forget(Set<UUID> online) {
        CURSED.retainAll(online);
    }

    /** How much of their Mana regen a mage keeps. */
    public static float regenShare(ServerPlayer p) {
        return CURSED.contains(p.getUUID()) && !rests(p) ? REGEN : 1;
    }

    /** The work is handed in or given up. */
    static void lift(ServerPlayer p, String quest) {
        if (!QuestGen.cursed(quest)) return;
        CURSED.remove(p.getUUID());                    // the next second knows whether another one is left
        p.sendSystemMessage(Component.literal("The curse lifts.").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
