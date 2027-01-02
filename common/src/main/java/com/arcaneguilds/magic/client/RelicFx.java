package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.relic.Relic;
import com.arcaneguilds.relic.Relics;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/** A numbered relic shown off: it rises over its owner, turns in its own light and tells its number (docs/magic/relics.md). */
final class RelicFx {
    private RelicFx() {}

    private static final double RANGE = 48;

    private record Show(Relic relic, String line, String finder, int born) {}

    private static final Map<Integer, Show> SHOWS = new HashMap<>();
    private static final Matrix4f VIEW = new Matrix4f();
    private static Level world;
    private static int ticks;

    static void receive(CompoundTag t) {
        var relic = Relic.of(t.getString("relic"));
        var mc = Minecraft.getInstance();
        if (relic == null || mc.level == null) return;
        int n = t.getInt("number"), owner = t.getInt("owner");
        SHOWS.put(owner, new Show(relic, n == 0 ? "" : "No. " + n + " of " + Relic.COPIES, t.getString("finder"), ticks));
        var at = mc.level.getEntity(owner);
        if (at != null) mc.level.playLocalSound(at.getX(), at.getY() + 1, at.getZ(), SoundEvent.createVariableRangeEvent(ArcaneGuilds.id("relic." + relic.id())), SoundSource.PLAYERS, .8f, 1, false);
    }

    static boolean idle() {
        return SHOWS.isEmpty();
    }

    static void tick(Minecraft mc) {
        ticks++;
        if (mc.level != world) {
            SHOWS.clear();
            world = mc.level;
        }
        if (mc.level == null) return;
        SHOWS.entrySet().removeIf(e -> ticks - e.getValue().born > Relics.SHOW || mc.level.getEntity(e.getKey()) == null);
        if (LedgerEffects.low()) return;
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        for (var e : SHOWS.entrySet()) {
            var owner = mc.level.getEntity(e.getKey());
            var show = e.getValue();
            int t = ticks - show.born;
            if (owner == null || owner.position().distanceToSqr(eye) > RANGE * RANGE || t < 6 || t > Relics.SHOW - 14) continue;
            var at = place(owner, t, 1);
            for (int i = 0; i < 2; i++) sparkle(show.relic, at, owner == mc.player, show.born, eye);
        }
    }

    private static Vec3 place(Entity owner, double t, float partial) {
        double up = CrateFx.ease((float) Math.min(1, t / 14));
        return owner.getPosition(partial).add(0, owner.getBbHeight() * .7 + up * 1.05 + Math.sin(t * .11) * .05, 0);
    }

    private static final Map<Sprite, FxParticles.Style[]> STYLES = new HashMap<>();

    /** Each relic sheds what it is made of. */
    private static void sparkle(Relic relic, Vec3 at, boolean mine, int born, Vec3 eye) {
        var r = world.random;
        double a = r.nextDouble() * Math.PI * 2, far = .35 + r.nextDouble() * .3;
        Sprite s = r.nextInt(3) == 0 ? Sprite.GLINT : switch (relic) {
            case CROWN, STAMP -> Sprite.STAR;
            case COMPASS -> Sprite.RUNE;
            case TOOTH -> Sprite.FLAKE;
            case FLUTE -> Sprite.NOTE;
            case BOLT -> Sprite.EMBER;
            case BELL -> Sprite.BUBBLE;
            case BOOT -> Sprite.COIN;
            case MOON -> Sprite.MOON;
            case STAR -> Sprite.STAR;
        };
        boolean falls = relic == Relic.TOOTH || relic == Relic.STAR || relic == Relic.BOOT;
        var both = STYLES.computeIfAbsent(s, k -> new FxParticles.Style[2]);
        int i = falls ? 1 : 0;
        if (both[i] == null) both[i] = new FxParticles.Style(SchoolFx.CELESTIAL_SPIRIT, .025, .45, falls ? -1 : 1, 0, 1, .18f, 18, 26, s, 0xFFFFFF);
        double x = at.x + Math.sin(a) * far, y = at.y + r.nextDouble() * .8, z = at.z + Math.cos(a) * far;
        MagicFx.PARTICLES.burst(both[i], 1, x, y, z, 0, 0, 0, eye.distanceTo(new Vec3(x, y, z)), -7100 - relic.ordinal(), born, mine, false, relic.colour);
    }

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        if (SHOWS.isEmpty() || world == null) return;
        boolean low = LedgerEffects.low();
        for (var e : SHOWS.entrySet()) {
            var owner = world.getEntity(e.getKey());
            var model = VoxelModel.get("relic", e.getValue().relic.id());
            if (owner == null || model == null) continue;
            double t = ticks - e.getValue().born + partial;
            Vec3 at = place(owner, low ? 30 : t, partial), p = at.subtract(camera);
            if (!FxBudget.inRange(p.length())) continue;
            float size = (float) Math.clamp(Math.min(t / 10, (Relics.SHOW - t) / 10), .01, 1) * .85f;
            if (!low) rays(canvas, p.add(0, .38, 0), t, size, e.getValue().relic.colour);
            model.reset();
            var stack = new PoseStack();
            canvas.copyPose(stack);
            stack.last().pose().invert(VIEW);
            stack.translate(p.x, p.y, p.z);
            stack.mulPose(Axis.YP.rotationDegrees(low ? 180 - owner.getYRot() : (float) (t * 5)));
            stack.scale(-size, -size, size);
            stack.translate(0, -1.5, 0);
            SpiritFx.draw(model, stack, LightTexture.FULL_BRIGHT, 0xFFFFFF, 1, false);
            if (p.length() < 24 && com.arcaneguilds.magic.client.fx.Warmth.inked()) model.ink(stack, VIEW, canvas, .016f);
        }
    }

    /** A slow wheel of light behind it, facing the camera. */
    private static void rays(FxCanvas canvas, Vec3 p, double t, float size, int rgb) {
        Vec3 look = p.normalize(), side = Math.abs(look.y) > .98 ? new Vec3(1, 0, 0) : look.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(look);
        Vec3 mid = p.add(look.scale(.45));
        float u = Materials.Tile.WHITE.u(.5f), v = Materials.Tile.WHITE.v(.5f);
        var out = canvas.glow();
        int in = 0x66000000 | rgb & 0xFFFFFF, none = rgb & 0xFFFFFF;
        for (int i = 0; i < 9; i++) {
            double a = t * .02 + i * Math.PI * 2 / 9, far = size * (i % 2 == 0 ? 1.25 : .9) * (1 + Math.sin(t * .13 + i) * .06);
            Vec3 b = ray(side, up, a - .13, far), c = ray(side, up, a + .13, far);
            for (Vec3 q : new Vec3[]{Vec3.ZERO, Vec3.ZERO, b, c}) {
                Vec3 at = mid.add(q);
                out.vertex((float) at.x, (float) at.y, (float) at.z, q == Vec3.ZERO ? in : none, u, v, canvas.light());
            }
        }
    }

    private static Vec3 ray(Vec3 side, Vec3 up, double a, double far) {
        return side.scale(Math.cos(a) * far).add(up.scale(Math.sin(a) * far));
    }

    /** Its name, its number and who found it. */
    static void names(PoseStack pose, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (SHOWS.isEmpty() || world == null || mc.options.hideGui) return;
        var buffers = mc.renderBuffers().bufferSource();
        for (var e : SHOWS.entrySet()) {
            var owner = world.getEntity(e.getKey());
            var show = e.getValue();
            double t = ticks - show.born + partial;
            if (owner == null || t < 10 || t > Relics.SHOW - 8) continue;
            Vec3 at = place(owner, LedgerEffects.low() ? 30 : t, partial).add(0, 1.42, 0).subtract(camera);
            if (at.length() > 24) continue;
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            pose.scale(.018f, -.018f, .018f);
            String[] lines = {Component.translatable("item.arcaneguilds.relic_" + show.relic.id()).getString(), show.line, show.finder.isEmpty() ? "" : "Found by " + show.finder};
            for (int i = 0; i < lines.length; i++) if (!lines[i].isEmpty()) {
                var text = Component.literal(lines[i]).getVisualOrderText();
                mc.font.drawInBatch8xOutline(text, -mc.font.width(text) / 2f, i * 11, 0xFF000000 | (i == 0 ? show.relic.colour : i == 1 ? 0xFFFFFF : 0xD8D0C0), 0xFF000000 | (Materials.INK & 0xFFFFFF),
                        pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
            }
            pose.popPose();
        }
        buffers.endBatch();
    }
}
