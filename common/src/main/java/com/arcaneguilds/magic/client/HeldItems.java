package com.arcaneguilds.magic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Evan (Dec 25): a Holder item looks like itself in the hand, not only in the menu. Every gun, card, key, sword, doll and
 * staff has a model of its own ({@code tools/art/voxel/held.py}), held in a way that suits it, for everyone to see.
 *
 * <p>The server names the drawn item with the rank sync; a quick draw names another one for the length of its spell. Guns,
 * staves, keys, cards and dolls are kept level whatever the arm does; swords follow the arm.
 */
public final class HeldItems {
    private HeldItems() {}

    private record Brief(String item, long until) {}

    private static final Map<Integer, String> DRAWN = new HashMap<>();
    private static final Map<Integer, Brief> QUICK = new HashMap<>();
    /** Until when the item is not in the hand, because a spell is swinging or throwing it. */
    private static final Map<Integer, Long> AWAY = new HashMap<>();
    /** When the mage last fired the item in hand. */
    private static final Map<Integer, Long> SHOTS = new HashMap<>();
    private static final double SHOT_TICKS = 9;

    static void receive(CompoundTag rank) {
        String item = rank.getString("held");
        if (item.isEmpty()) DRAWN.remove(rank.getInt("owner"));
        else DRAWN.put(rank.getInt("owner"), item);
    }

    static void quickDraw(int owner, String item, long until) { QUICK.put(owner, new Brief(item, until)); }

    static void away(int owner) { AWAY.put(owner, now() + 2); }

    static void shot(int owner) { SHOTS.put(owner, now()); }

    static void clear() {
        DRAWN.clear();
        QUICK.clear();
        AWAY.clear();
        SHOTS.clear();
    }

    private static long now() {
        var level = Minecraft.getInstance().level;
        return level == null ? 0 : level.getGameTime();
    }

    static VoxelModel model(String item) {
        return item == null || item.isEmpty() ? null : VoxelModel.get("held", item.substring(item.indexOf(':') + 1));
    }

    /** What this player holds, or null. */
    private static VoxelModel of(int id) {
        if (DRAWN.isEmpty() && QUICK.isEmpty()) return null;
        var quick = QUICK.get(id);
        if (quick != null && now() >= quick.until) {
            QUICK.remove(id);
            quick = null;
        }
        return model(quick != null ? quick.item : DRAWN.get(id));
    }

    /** Whether the item in this player's hand has a model of its own, so that no plain weapon is drawn for it. */
    static boolean shows(int id) { return of(id) != null; }

    /** The item now in the hand; nothing while a real item, an armour or a changed body takes its place. */
    private static VoxelModel inHand(LivingEntity e) {
        var m = of(e.getId());
        if (m == null || !e.getMainHandItem().isEmpty() || RequipWorn.hasBody(e.getId())) return null;
        return m;
    }

    private static boolean gone(int id) {
        var until = AWAY.get(id);
        if (until == null) return false;
        if (now() < until) return true;
        AWAY.remove(id);
        return false;
    }

    private static String hold(VoxelModel m) {
        for (String h : new String[] {"pistol", "rifle", "card", "key", "totem", "staff"}) if (m.flags.contains(h)) return h;
        return "blade";
    }

    /** How the arms rest with each kind of item: main arm x, y, z, other arm x, y, z (NaN leaves that arm alone). */
    private static float[] rest(String hold) {
        float n = Float.NaN;
        return switch (hold) {
            case "pistol" -> new float[] {-.6f, 0, 0, n, n, n};
            case "rifle" -> new float[] {-.78f, -.28f, 0, -1.0f, .62f, 0};
            case "card" -> new float[] {-1.1f, -.12f, 0, n, n, n};
            case "key" -> new float[] {-1.05f, -.1f, 0, n, n, n};
            case "totem" -> new float[] {-.95f, 0, 0, n, n, n};
            case "staff" -> new float[] {-.78f, .08f, 0, n, n, n};
            default -> new float[] {-.31f, 0, 0, n, n, n};
        };
    }

    /** Called at the end of {@code HumanoidModel.setupAnim}, before a spell's own pose. */
    static void pose(HumanoidModel<?> model, LivingEntity e, float partial) {
        if (DRAWN.isEmpty() && QUICK.isEmpty()) return;
        var held = inHand(e);
        if (held == null || gone(e.getId()) || e.isSwimming() || e.isFallFlying()) return;
        String hold = hold(held);
        float[] to = rest(hold);
        boolean left = e.getMainArm() == HumanoidArm.LEFT, both = held.flags.contains("left");
        float side = left ? -1 : 1;
        var main = left ? model.leftArm : model.rightArm;
        var off = left ? model.rightArm : model.leftArm;
        // Guns come up to aim with the look when they fire, and sink again.
        double fired = 0;
        var shot = SHOTS.get(e.getId());
        if (shot != null) {
            double t = now() + partial - shot;
            if (t >= SHOT_TICKS || t < 0) SHOTS.remove(e.getId());
            else fired = t < 5 ? 1 : (SHOT_TICKS - t) / (SHOT_TICKS - 5);
        }
        float swing = e.attackAnim > 0 ? .8f : .3f, aim = model.head.xRot - (float) Math.PI / 2;
        boolean gun = hold.equals("pistol") || hold.equals("rifle");
        float raised = gun ? aim : -1.5f;
        main.xRot = lerp(to[0] + main.xRot * swing, raised, fired);
        main.yRot = lerp(main.yRot + to[1] * side, model.head.yRot + (hold.equals("rifle") ? -.1f * side : 0), fired);
        if (both) {
            off.xRot = lerp(to[0] + off.xRot * swing, raised, fired);
            off.yRot = lerp(off.yRot, model.head.yRot, fired);
        } else if (!Float.isNaN(to[3])) {
            off.xRot = lerp(to[3], raised, fired);
            off.yRot = lerp(to[4] * side, model.head.yRot + .55f * side, fired);
            off.zRot = 0;
        }
    }

    private static float lerp(float from, float to, double k) { return (float) (from + (to - from) * k); }

    /** Draws the item in the hands, and whatever hangs on the back or floats beside the mage. */
    static void render(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity e, PlayerModel<?> parent, float partial) {
        var m = inHand(e);
        if (m == null) return;
        m.reset();
        boolean left = e.getMainArm() == HumanoidArm.LEFT, gone = gone(e.getId());
        follow(m, "body", parent.body);
        follow(m, "right_arm", parent.rightArm);
        follow(m, "left_arm", parent.leftArm);
        stir(m, e.tickCount + partial);
        // Pitch of the look, softened: a rifle at rest does not stare at the ceiling.
        float pitch = parent.head.xRot * .35f;
        level(m, "aim_r", parent.rightArm, pitch);
        level(m, "aim_l", parent.leftArm, pitch);
        var out = buffers.getBuffer(m.type(1));
        for (var b : m.roots) {
            if (gone && !b.name.equals("body")) continue;
            boolean arm = b.name.equals("right_arm");
            if (left && arm && !m.flags.contains("left")) {
                // Left-handed: the item changes hands.
                b.part.copyFrom(parent.leftArm);
                level(m, "aim_r", parent.leftArm, pitch);
                var hand = m.bones.get("aim_r");
                if (hand == null) hand = m.bones.get("fix_r");
                if (hand != null) hand.part.x = -hand.part.x;
            }
            b.draw(stack, out, light, OverlayTexture.NO_OVERLAY, -1, true);
        }
    }

    private static final Quaternionf TURN = new Quaternionf();
    private static final Vector3f ANGLES = new Vector3f();

    /** Undoes the arm's turn, so the item points where the mage faces. */
    private static void level(VoxelModel m, String bone, ModelPart arm, float pitch) {
        var b = m.bones.get(bone);
        if (b == null) return;
        TURN.rotationZYX(arm.zRot, arm.yRot, arm.xRot).invert().rotateX(pitch).getEulerAnglesZYX(ANGLES);
        b.part.setRotation(ANGLES.x, ANGLES.y, ANGLES.z);
        if (m.flags.contains("key")) b.part.xScale = b.part.yScale = b.part.zScale = .8f;
    }

    private static void follow(VoxelModel m, String bone, ModelPart part) {
        var b = m.bones.get(bone);
        if (b != null) b.part.copyFrom(part);
    }

    /** Rings turn, and the dolls about the shoulders bob. */
    private static void stir(VoxelModel m, double age) {
        for (var b : m.bones.values()) {
            if (!b.own) continue;
            if (b.name.startsWith("spin_")) b.part.yRot += (float) (age * .09 * (b.name.endsWith("1") ? -1 : 1));
            else if (b.name.startsWith("bob")) {
                int i = b.name.charAt(3) - '0';
                b.part.y += (float) (1.2 * Math.sin(age * .11 + i * 1.7));
                b.part.yRot += (float) (.35 * Math.sin(age * .05 + i * 2.1));
            }
        }
    }

    /** The same item in the mage's own view, in the drawn hand. */
    static void firstPersonArm(PoseStack stack, MultiBufferSource buffers, int light, LivingEntity player, ModelPart drawnArm, boolean left) {
        var m = inHand(player);
        if (m == null || gone(player.getId())) return;
        m.reset();
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        stir(m, player.tickCount + partial);
        var arm = m.bones.get("right_arm");
        arm.part.copyFrom(drawnArm);
        var aim = m.bones.get("aim_r");
        if (left) {
            var hand = aim != null ? aim : m.bones.get("fix_r");
            hand.part.x = -hand.part.x;
        }
        float s = left ? -1 : 1;
        if (aim != null) switch (hold(m)) {
            case "pistol", "rifle" -> aim.part.setRotation(1.35f, .1f * s, 0);
            case "key" -> aim.part.setRotation(1.2f, .1f * s, 1.1f * s);
            default -> aim.part.setRotation(.55f, 0, 0);
        }
        var shot = SHOTS.get(player.getId());
        if (shot != null && aim != null) {
            double t = now() + partial - shot;
            if (t < 5) aim.part.xRot -= (float) (.3 * (1 - t / 5));
        }
        arm.draw(stack, buffers.getBuffer(m.type(1)), light, OverlayTexture.NO_OVERLAY, -1, true);
    }
}
