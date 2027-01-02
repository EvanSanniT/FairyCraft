package com.arcaneguilds.magic;

import com.arcaneguilds.gem.Wayfarer;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;

/**
 * A mage has six times a player's health or more, but Minecraft gives the same half hearts back to everyone: a full
 * food bar healed an eighth of it, so the first hunts ended in long waits (launch audit, Jan 2 2027). Out of a fight a
 * mage who isn't hungry gets a share of their own health back every second, so everybody rests equally long.
 */
public final class RestHealing {
    private RestHealing() {}

    /** Ten seconds without a fight first; then from nothing to full in twenty-five. */
    public static final int CALM_TICKS = 200;
    public static final float SHARE = .04f;
    /** As much food as running takes. */
    public static final int FOOD = 7;

    /** Once a second. */
    public static void tick(ServerPlayer p) {
        if (p.tickCount < CALM_TICKS || !p.isAlive() || p.isCreative() || p.isSpectator() || p.getHealth() >= p.getMaxHealth() || p.getFoodData().getFoodLevel() < FOOD) return;
        if (!p.serverLevel().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION) || EdolasSpawn.foughtWithin(p, CALM_TICKS) || Duels.inDuel(p)) return;
        p.heal(p.getMaxHealth() * SHARE * (Wayfarer.lit(p) ? 1.5f : 1));
    }
}
