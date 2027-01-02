package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.ExceedShapes;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.cosmetic.ExceedLook;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** How everyone's Exceeds look, as the server told us, their names above them, and the picture on the My Look page. */
public final class ExceedClient {
    private ExceedClient() {}

    /** Names can be read from this far, in blocks. */
    private static final double NAME_RANGE = 16, AWAY = 3;
    private static final Map<Integer, ExceedLook> LOOKS = new HashMap<>();
    private static final Map<Integer, Vec3> NAMED = new HashMap<>();
    private static final MoveShapes.Frame STAND = new MoveShapes.Frame().set(0, 0, 0,
            new double[]{-1, 0, 0}, new double[]{0, 1, 0}, new double[]{0, 0, 1});
    private static ExceedLook own = ExceedLook.DEFAULT;

    static void receiveState(CompoundTag state) {
        own = ExceedLook.fromTag(state.getCompound("exceed_look"));
    }

    static void receive(int owner, CompoundTag rank) {
        put(owner, ExceedLook.fromTag(rank.getCompound("exceed_look")));
    }

    static void put(int owner, ExceedLook look) {
        if (look.equals(ExceedLook.DEFAULT)) LOOKS.remove(owner);
        else LOOKS.put(owner, look);
    }

    static ExceedLook own() {
        return own;
    }

    static ExceedLook look(int owner) {
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == owner && !LookBench.active()) return own;
        return LOOKS.getOrDefault(owner, ExceedLook.DEFAULT);
    }

    /** An Exceed was drawn beside {@code owner} this frame; one with a name of its own shows it. */
    static void shown(Entity owner, PlayerFormLayer.ExceedPose pose) {
        if (pose.look.name().isEmpty() || pose.in.carry || !(owner instanceof LivingEntity mage)) return;
        double yaw = Math.toRadians(mage.yBodyRot), side = pose.motion.side(), ahead = pose.motion.ahead();
        NAMED.put(owner.getId(), new Vec3(-Math.cos(yaw) * side - Math.sin(yaw) * ahead, pose.motion.height() + .93 + (tall(pose.look) ? .2 : 0),
                -Math.sin(yaw) * side + Math.cos(yaw) * ahead));
    }

    /** {@code owner} cast a spell: their Exceed cheers. */
    static void cast(int owner) {
        var motion = PlayerFormLayer.exceedMotion(owner);
        if (motion != null) motion.cheer(now());
    }

    /** The ability of {@code owner}'s Exceed, or a piece of the trail it leaves in a rush. */
    static void tapped(int owner, Vec3 from, Vec3 to) {
        var motion = PlayerFormLayer.exceedMotion(owner);
        if (motion == null) return;
        if (com.arcaneguilds.magic.Exceeds.rushTrail(from, to)) motion.rushStep(now());
        else motion.tap(now());
    }

    private static double now() {
        var level = Minecraft.getInstance().level;
        return level == null ? 0 : level.getGameTime();
    }

    private static boolean tall(ExceedLook look) {
        return switch (look.hat()) {
            case "wizard", "top_hat", "halo", "horns" -> true;
            default -> false;
        };
    }

    static void renderNames(PoseStack pose, Vec3 camera, float partial) {
        if (NAMED.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        for (var e : NAMED.entrySet()) {
            Entity owner = mc.level == null ? null : mc.level.getEntity(e.getKey());
            if (owner == null || mc.options.hideGui) continue;
            Vec3 at = owner.getPosition(partial).add(e.getValue()).subtract(camera);
            double far = at.length();
            if (far > NAME_RANGE) continue;
            var text = net.minecraft.network.chat.Component.literal(look(owner.getId()).name()).getVisualOrderText();
            int alpha = (int) (255 * Mth.clamp((NAME_RANGE - far) / 3, .1, 1)) << 24;
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            pose.scale(.014f, -.014f, .014f);
            mc.font.drawInBatch8xOutline(text, -mc.font.width(text) / 2f, 0, alpha | 0xFFF0C8, alpha | (Materials.INK & 0xFFFFFF),
                    pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        NAMED.clear();
        buffers.endBatch();
    }

    /** The Exceed on its own in a menu, turned by {@code turn} degrees. */
    static void portrait(GuiGraphics g, int x0, int y0, int x1, int y1, float turn, String slug, ExceedLook look) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        g.flush();
        float scale = Math.min((y1 - y0) / 1.2f, (x1 - x0) / .95f);
        var stack = g.pose();
        stack.pushPose();
        stack.translate((x0 + x1) / 2f, (y0 + y1) / 2f + .42f * scale, 200);
        stack.scale(scale, -scale, scale);
        stack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(8));
        stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(turn));
        // The light comes partly from the eye, which spell shapes take to be at the origin: stand this far away from it.
        double yaw = Math.toRadians(turn), sx = Math.sin(yaw) * AWAY, sz = -Math.cos(yaw) * AWAY;
        stack.translate(-sx, 0, -sz);
        STAND.ox = sx;
        STAND.oz = sz;
        g.enableScissor(x0, y0, x1, y1);
        FxCanvas canvas = FxCanvas.begin(stack.last()).light(MeshFx.FULL_BRIGHT);
        ExceedShapes.portrait(canvas, STAND, slug, look, mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false), MeshFx.FULL_BRIGHT);
        canvas.end();
        g.disableScissor();
        stack.popPose();
    }
}
