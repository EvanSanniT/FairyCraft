package com.arcaneguilds.world.edolas;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.LostMagic;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * E1.3: Earth Land magic doesn't work in Edolas, where magic is a finite resource held in lacrima.
 * An X-Ball lets a mage cast there for a while. Dragon Slayers can't cast without one either, but
 * their hits still count as slayer damage (only slayer damage hurts the Dorma Anim, PLAN.md E4).
 */
public final class EdolasMagic {
    public static final String SUPPRESSED = "Your magic won't answer here.";
    public static final String HUNTER_SUPPRESSED = "The Crimson Huntress's spear smothers your X-Ball.";
    public static final String ALREADY_ACTIVE = "An X-Ball is already working.";
    /** The story chapter (arc 10) whose active quests let a mage cast in Edolas without an X-Ball. */
    public static final String STORY_CHAPTER = "edolas_story";
    public static final int X_BALL_TICKS = 20 * 60 * 10;
    public static final int X_BALL_COOLDOWN_TICKS = 20 * 60 * 30;

    /** What a mage can do: cast spells, forms and movement modes; and whether their hits are slayer damage. */
    public record Rule(boolean canCast, boolean slayerHits) {}

    private EdolasMagic() {}

    /** The whole rule table, kept pure so JUnit can check every row. */
    public static Rule rule(boolean inEdolas, boolean xBall, boolean dragonSlayer) {
        return new Rule(!inEdolas || xBall, dragonSlayer);
    }

    public static boolean inEdolas(Entity e) {
        return e.level().dimension() == Edolas.LEVEL;
    }

    public static Holder<MobEffect> xBallEffect() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(ModRegistry.X_BALL_EFFECT.get());
    }

    public static boolean hasXBall(LivingEntity e) {
        return e.hasEffect(xBallEffect());
    }

    public static boolean dragonSlayer(ServerPlayer p) {
        var rules = LostMagic.rules(PlayerStore.INSTANCE.magic(p).school);
        return rules != null && rules.slayer();
    }

    public static Rule rule(ServerPlayer p) {
        boolean edolas = inEdolas(p);
        // Only look up the effect where it matters, so the Overworld path costs one comparison.
        return rule(edolas, edolas && hasXBall(p), dragonSlayer(p));
    }

    /** True (and tells the player) when a cast, form or movement mode must not start here. */
    public static boolean blocks(ServerPlayer p) {
        if (com.arcaneguilds.quest.SkyLabyrinth.magicSleeps(p)) {
            p.displayClientMessage(Component.literal("Your magic sleeps in this room."), true);
            return true;
        }
        if (!inEdolas(p)) return false;
        // E4.1: the Fairy Hunter's anti-magic form smothers X-Balls near it.
        if (com.arcaneguilds.world.edolas.boss.FairyHunterBoss.suppresses(p)) {
            p.displayClientMessage(Component.literal(HUNTER_SUPPRESSED), true);
            return true;
        }
        if (hasXBall(p)) return false;
        // Step 4.11 (Evan, Dec 18): magic answers in Edolas during the Edolas story quests.
        if (com.arcaneguilds.quest.Quests.activeIn(p, STORY_CHAPTER)) return false;
        p.displayClientMessage(Component.literal(SUPPRESSED), true);
        return true;
    }

    /** Whether this attacker's hits count as slayer damage (E4: the only damage that hurts the Dorma Anim). */
    public static boolean slayerHit(ServerPlayer attacker) {
        return rule(attacker).slayerHits();
    }
}
