package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.quest.LivingTowns;
import com.arcaneguilds.quest.LivingTowns.Front;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** The atlas and the local sky use the same clock. No weather packets or changes to the world's rain state. */
public final class RegionalWeather {
    private RegionalWeather() {}

    private static final int WEATHER = Integer.MIN_VALUE + 73;
    private static final FxParticles.Style SNOW = style(Sprite.FLAKE, .13, .13f, 0xDEFAFF);
    private static final FxParticles.Style ASH = style(Sprite.EMBER, .14, .1f, 0xFF9656);
    private static final FxParticles.Style DUST = style(Sprite.PUFF, .23, .28f, 0xD3AE79);
    private static final FxParticles.Style RAIN = style(Sprite.DROP, .38, .09f, 0x8ED2FA);
    private static final FxParticles.Style PETALS = style(Sprite.PETAL, .12, .15f, 0xFFB1D1);
    private static final FxParticles.Style MIST = style(Sprite.WISP, .07, .24f, 0xA9ECFF);

    private static FxParticles.Style style(Sprite sprite, double speed, float size, int tint) {
        return new FxParticles.Style(SchoolFx.WIND, speed, .12, 0, 0, .99f, size, 20, 30, sprite, tint);
    }

    public static void init() {
        ClientTickEvent.CLIENT_POST.register(mc -> {
            var level = mc.level;
            var p = mc.player;
            if (level == null || p == null || mc.isPaused() || level.dimension() != Level.OVERWORLD
                    || MagicFx.level() == FxBudget.Level.MINIMAL || MagicFx.PARTICLES.live() >= FxBudget.TOTAL - 90) return;
            long time = level.getGameTime();
            if (time % (LedgerEffects.low() ? 6 : MagicFx.level() == FxBudget.Level.FULL ? 1 : 2) != 0) return;
            var key = level.getBiome(p.blockPosition()).unwrapKey().orElse(null);
            if (key == null || !key.location().getNamespace().equals("arcaneguilds")) return;
            var front = LivingTowns.weather(key.location().getPath(), time);
            if (front == Front.CLEAR || !level.canSeeSky(p.blockPosition().above())) return;
            var style = switch (front) {
                case SNOW -> SNOW;
                case ASH -> ASH;
                case DUST -> DUST;
                case RAIN -> RAIN;
                case PETALS -> PETALS;
                case MIST -> MIST;
                default -> throw new IllegalStateException();
            };
            var random = level.getRandom();
            var pos = p.position().add(random.nextDouble() * 16 - 8,
                    (front == Front.RAIN ? 6 : front == Front.SNOW ? 3 : .6) + random.nextDouble() * 3,
                    random.nextDouble() * 16 - 8);
            if (!level.canSeeSky(BlockPos.containing(pos))) return;
            double down = switch (front) {
                case SNOW -> -1.2;
                case RAIN -> -6;
                case PETALS -> -.5;
                case ASH, MIST -> .3;
                default -> 0;
            };
            MagicFx.PARTICLES.burst(style, 1, pos.x, pos.y, pos.z, 1, down, .3,
                    pos.distanceTo(p.position()), WEATHER, time / 40, false, false);
        });
    }
}
