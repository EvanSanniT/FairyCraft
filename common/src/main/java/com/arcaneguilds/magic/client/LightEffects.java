package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxBudget;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Lighter magic effects for slow computers. While a player has never picked a "Magic effects" setting, a game that
 * runs slowly for a while goes one step lighter by itself (full, balanced, minimal) and says so. A setting the player
 * picked is never overruled.
 */
final class LightEffects {
    private LightEffects() {}

    /** Below this many frames a second counts as slow, once it lasts this many seconds in a row. */
    static final int SLOW_FPS = 28, SLOW_SECONDS = 20;
    /** The first seconds in a world are slow on every computer, while the land loads. */
    static final int SETTLE_SECONDS = 45;

    private static int ticks, seconds, slow;
    private static Object world;
    /** The level this class set, so it can go one step further while the player leaves it alone. */
    private static FxBudget.Level ours;

    /** How many slow seconds in a row there are after this one. A player who caps the game low isn't slow. */
    static int slowAfter(int slowSoFar, int fps, int limit) {
        return fps < SLOW_FPS && limit > SLOW_FPS + 2 ? slowSoFar + 1 : 0;
    }

    static void tick(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            ticks = seconds = slow = 0;
        }
        var level = MagicFx.level();
        // Menus and other windows slow the game down on purpose. The benches time every setting themselves.
        if (MagicFx.chosen() && level != ours || level == FxBudget.Level.MINIMAL || mc.screen != null
                || !mc.isWindowActive() || mc.isPaused() || AutoBench.ENABLED) {
            slow = 0;
            return;
        }
        if (++ticks % 20 != 0 || ++seconds < SETTLE_SECONDS) return;
        slow = slowAfter(slow, mc.getFps(), mc.options.framerateLimit().get());
        if (slow < SLOW_SECONDS) return;
        slow = 0;
        ours = level.next();
        MagicFx.set(ours);
        mc.gui.getChat().addMessage(Component.translatable("arcaneguilds.effects.auto",
                Component.translatable("arcaneguilds.effects." + ours.name().toLowerCase(java.util.Locale.ROOT)))
                .withStyle(ChatFormatting.GRAY));
    }
}
