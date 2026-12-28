package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;

/** What the last two stages of a growing look shed: embers from the cloak, glints from the scarf, letters from the hat. */
final class GrownFx {
    private GrownFx() {}

    private static final FxParticles.Style EMBER = style(Sprite.EMBER, 1, .035, .15f, 26), GLINT = style(Sprite.GLINT, 1, .012, .15f, 16), PAGE = style(Sprite.PAGE, -1, .02, .17f, 34);

    private static FxParticles.Style style(Sprite sprite, int up, double speed, float size, int life) {
        return new FxParticles.Style(SchoolFx.CELESTIAL_SPIRIT, speed, .45, up, 0, 1, size, life * 3 / 4, life, sprite, 0xFFFFFF);
    }

    static void tick(Minecraft mc) {
        if (mc.level == null || LedgerEffects.low()) return;
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        for (var p : mc.level.players()) {
            if (p.isInvisible() || p.isSpectator() || p.distanceToSqr(eye) > 32 * 32 || p == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            if (!GearLook.requip(p.getId()).isEmpty()) continue;
            var look = WardrobeClient.look(p.getId());
            int cape = stage(look.cape(), "cape_battle_cloak_"), scarf = stage(look.accessory(), "acc_scale_scarf_"), hat = stage(look.accessory(), "acc_courier_hat_");
            if (cape >= 4) shed(mc, p, EMBER, cape == 5 ? .3 : .12, .2 + mc.level.random.nextDouble() * .5, -.42, .7, mc.level.random.nextBoolean() ? 0xFF9A3C : 0xFFE08A, eye);
            if (scarf >= 4) shed(mc, p, GLINT, scarf == 5 ? .16 : .07, 1 + mc.level.random.nextDouble() * .5, -.25, .6, 0xFFE9A0, eye);
            if (hat >= 4) shed(mc, p, PAGE, hat == 5 ? .035 : .015, 2, 0, .5, 0xFFFAF0, eye);
        }
    }

    private static int stage(String id, String of) {
        return id != null && id.startsWith(of) ? id.charAt(id.length() - 1) - '0' : 0;
    }

    private static void shed(Minecraft mc, AbstractClientPlayer p, FxParticles.Style style, double chance, double up, double front, double wide, int rgb, Vec3 eye) {
        var r = mc.level.random;
        if (r.nextDouble() >= chance) return;
        double yaw = Math.toRadians(p.yBodyRot), side = (r.nextDouble() - .5) * wide;
        double x = p.getX() - Math.sin(yaw) * front + Math.cos(yaw) * side, y = p.getY() + up, z = p.getZ() + Math.cos(yaw) * front + Math.sin(yaw) * side;
        MagicFx.PARTICLES.burst(style, 1, x, y, z, 0, 0, 0, eye.distanceTo(new Vec3(x, y, z)), -7200 - p.getId(), 0, p == mc.player, false, rgb);
    }
}
