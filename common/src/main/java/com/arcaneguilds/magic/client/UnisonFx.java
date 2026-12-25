package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.Seals;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.client.fx.Step33Shapes;
import com.arcaneguilds.magic.client.fx.Trails;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.UnisonRaids;
import com.arcaneguilds.magic.kit.MoveShape;
import com.arcaneguilds.magic.kit.RaidDef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.UUID;

/** The same visual timeline drives live raids and the two-mage bench. */
final class UnisonFx {
    static final int END = 48;
    private static final int MAX_TRACKS = 8;
    private static final FxMesh RING = Primitives.ring(1, .045, 24, 4);
    private static final FxMesh SHARD = Primitives.crystal(1, .38, 5);
    private static final FxPose POSE = new FxPose();
    private static final double[] UP = {0, 0, 1}, NORMAL = {0, 1, 0};
    private static final ArrayList<Track> active = new ArrayList<>();
    private static final RemotePlayer[] standIns = new RemotePlayer[2];

    private record Look(MoveShape shape, String schoolA, String schoolB, Vec3 a, Vec3 b, Vec3 from, Vec3 to,
                        double radius, int tintA, int tintB) {}
    private record Track(ClientLevel level, long started, Look look) {}

    private UnisonFx() {}

    static void receive(CompoundTag tag) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        MoveShape shape;
        try {
            shape = MoveShape.valueOf(tag.getString("shape"));
        } catch (IllegalArgumentException ex) {
            return;
        }
        String a = tag.getString("school_a"), b = tag.getString("school_b");
        boolean generic = tag.getBoolean("generic");
        var look = new Look(shape, a, b, vec(tag, "a"), vec(tag, "b"), vec(tag, "from"), vec(tag, "to"),
                tag.getDouble("radius"), generic ? schoolTint(a) : tag.getInt("tint_a"),
                generic ? schoolTint(b) : tag.getInt("tint_b"));
        if (active.size() == MAX_TRACKS) active.removeFirst();
        active.add(new Track(mc.level, mc.level.getGameTime(), look));
        var title = Component.translatableWithFallback("raid." + tag.getString("raid").replace(':', '.'), tag.getString("title"));
        mc.gui.setOverlayMessage(Component.translatable("unison.arcaneguilds.callout",
                tag.getString("first"), tag.getString("second"), title), false);
        Vec3 from = look.from();
        mc.level.playLocalSound(from.x, from.y, from.z, SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, .7f, 1.15f, true);
    }

    private static Vec3 vec(CompoundTag tag, String prefix) {
        return new Vec3(tag.getDouble(prefix + "x"), tag.getDouble(prefix + "y"), tag.getDouble(prefix + "z"));
    }

    static boolean idle() {
        return active.isEmpty();
    }

    static void clear() {
        active.clear();
        clearStandIns();
    }

    static void world(FxCanvas out, Vec3 camera, float partial) {
        var level = Minecraft.getInstance().level;
        if (level == null || idle()) return;
        long now = level.getGameTime();
        active.removeIf(track -> track.level() != level || now - track.started() >= END);
        for (Track track : active)
            draw(out, track.look(), camera, now - track.started() + partial, LedgerEffects.low());
    }

    static void bench(FxCanvas canvas, RaidDef raid, Vec3 origin, int age) {
        String schoolA = raid.generic() ? "arcaneguilds:earth" : raid.first().getFirst();
        String schoolB = raid.generic() ? "arcaneguilds:lightning" : raid.second().getFirst();
        int a = raid.generic() ? schoolTint(schoolA) : raid.tintA();
        int b = raid.generic() ? schoolTint(schoolB) : raid.tintB();
        draw(canvas, new Look(raid.shape(), schoolA, schoolB, origin.add(-1.6, 0, 0), origin.add(1.6, 0, 0),
                origin.add(0, 1.45, 0), origin.add(0, 1.05, 10), raid.radius(), a, b),
                Vec3.ZERO, age, LedgerEffects.low());
    }

    static void standIns(Vec3 origin) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        for (int i = 0; i < standIns.length; i++) {
            if (standIns[i] != null && standIns[i].level() == level && !standIns[i].isRemoved()) continue;
            var name = "RaidMage" + (i + 1);
            var profile = new com.mojang.authlib.GameProfile(
                    UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name);
            var mage = new RemotePlayer(level, profile);
            Vec3 at = origin.add(i == 0 ? -1.6 : 1.6, 0, 0);
            float yaw = i == 0 ? -9 : 9;
            mage.moveTo(at.x, at.y, at.z, yaw, 0);
            mage.setYHeadRot(yaw);
            mage.yBodyRot = mage.yBodyRotO = yaw;
            level.addEntity(mage);
            standIns[i] = mage;
        }
    }

    static void clearStandIns() {
        for (int i = 0; i < standIns.length; i++) {
            var mage = standIns[i];
            if (mage != null && mage.level() instanceof ClientLevel level)
                level.removeEntity(mage.getId(), Entity.RemovalReason.DISCARDED);
            standIns[i] = null;
        }
    }

    private static void draw(FxCanvas out, Look look, Vec3 camera, double age, boolean low) {
        Vec3 from = look.from().subtract(camera), to = look.to().subtract(camera);
        int a = look.tintA(), b = look.tintB();
        if (age < 18) {
            double join = Math.clamp((age - 1) / 9, 0, 1);
            Vec3 middle = look.a().lerp(look.b(), .5).subtract(camera).add(0, .05, 0);
            Vec3 left = look.a().subtract(camera).add(0, .05, 0).lerp(middle, join);
            Vec3 right = look.b().subtract(camera).add(0, .05, 0).lerp(middle, join);
            seal(out, look.schoolA(), left, age, 1.3 + .35 * join);
            seal(out, look.schoolB(), right.add(0, .025, 0), age, 1.3 + .35 * join);
            if (join > .5) {
                ring(out, middle, 1.6 * join, .65f, a, low ? 0 : age * .08);
                ring(out, middle.add(0, .06, 0), 1.38 * join, .65f, b, low ? 0 : -age * .09);
            }
        }
        double released = age - RaidDef.WINDUP;
        if (released < 0) return;
        float fade = (float) Math.clamp((END - age) / 18, 0, 1);
        double grow = Math.clamp((released + 1) / 7, 0, 1);
        Vec3 front = from.lerp(to, grow);
        switch (look.shape()) {
            case LANE -> {
                double width = Math.max(.25, look.radius() * .45);
                beam(out, from.add(0, .19, 0), front.add(0, .19, 0), width, a, fade);
                beam(out, from.add(0, -.19, 0), front.add(0, -.19, 0), width, b, fade);
                beam(out, from, front, width * .18, 0xfffffc, fade);
            }
            case BURST -> {
                ring(out, to, look.radius() * grow, fade, a, 0);
                ring(out, to.add(0, .22, 0), look.radius() * .72 * grow, fade, b, 0);
                int shards = low ? 6 : 12;
                for (int i = 0; i < shards; i++) {
                    double angle = i * Math.TAU / shards;
                    Vec3 at = to.add(Math.cos(angle) * look.radius() * .7 * grow, .22,
                            Math.sin(angle) * look.radius() * .7 * grow);
                    crystal(out, at, new Vec3(Math.cos(angle), 1.4, Math.sin(angle)), 1.5 * grow, i % 2 == 0 ? a : b, fade);
                }
            }
            case RAIN -> {
                ring(out, to.add(0, 5.5, 0), look.radius(), .75f * fade, a, 0);
                ring(out, to, look.radius(), .6f * fade, b, 0);
                double fall = (released % UnisonRaids.RAIN_INTERVAL) / UnisonRaids.RAIN_INTERVAL;
                int count = low ? 5 : 10;
                for (int i = 0; i < count; i++) {
                    double angle = i * 2.4, r = look.radius() * Math.sqrt((i + 1.0) / count) * .88;
                    Vec3 at = to.add(Math.cos(angle) * r, 5.4 * (1 - fall) + .18, Math.sin(angle) * r);
                    crystal(out, at, new Vec3(.12, -1, 0), 1.5, i % 2 == 0 ? a : b, fade);
                }
            }
            case CONE -> {
                Vec3 side = front.subtract(from).cross(new Vec3(0, 1, 0)).normalize();
                double width = from.distanceTo(front) * Math.tan(Math.toRadians(RaidDef.CONE_ANGLE)) * .78;
                for (int i = -2; i <= 2; i++) {
                    Vec3 tip = front.add(side.scale(i * width / 2)).add(0, .16 * Math.abs(i), 0);
                    beam(out, from, tip, .26, i % 2 == 0 ? a : b, fade * .75f);
                    crystal(out, tip, tip.subtract(from), 1.1, i % 2 == 0 ? b : a, fade);
                }
            }
            default -> { }
        }
        int count = low ? 3 : 9;
        for (int i = 0; i < count; i++) {
            double t = (i + 1.0) / count, angle = i * 2.4 + (low ? 0 : released * .14);
            boolean moving = look.shape() == MoveShape.LANE || look.shape() == MoveShape.CONE;
            Vec3 at = moving ? from.lerp(front, t) : to;
            double r = moving ? .32 : look.radius() * grow * t * .78;
            at = at.add(Math.cos(angle) * r, .28 + .8 * t + released * .028, Math.sin(angle) * r);
            Step33Shapes.risingPuff(out, "rainbow", i % 2 == 0 ? a : b, i % 3 == 0,
                    at.x, at.y, at.z, .35 + t * .38, low ? 0 : .16 * Math.sin(angle), .78f * fade);
        }
    }

    private static com.arcaneguilds.magic.kit.MoveDef firstMove(String school) {
        var kit = MagicKits.active();
        var definition = kit.schools().get(school);
        return definition == null || definition.starterMoves().isEmpty()
                ? null : kit.move(definition.starterMoves().getFirst());
    }

    /** Lost schools borrow a palette, but pair the actual authored starter colours in a generic raid. */
    private static int schoolTint(String school) {
        var dedicated = SchoolFx.of(school);
        if (dedicated != null) return dedicated.primary;
        var starter = firstMove(school);
        return starter == null ? MagicFx.school(school).primary : starter.fx().resolvedTint(0, MagicFx.school(starter).primary);
    }

    private static void seal(FxCanvas out, String school, Vec3 at, double age, double radius) {
        var dedicated = SchoolFx.of(school);
        int row = dedicated == null ? MagicFx.seal(firstMove(school)) : dedicated.ordinal();
        Seals.draw(row, at.x, at.y, at.z, NORMAL, UP, radius, age, 0,
                Seals.Mode.CAST, out.seal(), out.sealGlow());
    }

    private static void ring(FxCanvas out, Vec3 at, double radius, float alpha, int rgb, double angle) {
        POSE.origin(at.x, at.y, at.z).aim(0, 0, 1).roll(angle).scale(Math.max(.01, radius));
        MeshFx.glow(RING, POSE, Materials.argb(alpha, rgb), out.glow());
    }

    private static void beam(FxCanvas out, Vec3 from, Vec3 to, double width, int rgb, float alpha) {
        if (from.distanceToSqr(to) < .001) return;
        Trails.beam(from.x, from.y, from.z, to.x, to.y, to.z, width,
                Materials.argb(alpha, rgb), out.translucent());
        Trails.beam(from.x, from.y, from.z, to.x, to.y, to.z, width * .45,
                Materials.argb(alpha * .65f, rgb), out.glow());
    }

    private static void crystal(FxCanvas out, Vec3 at, Vec3 direction, double size, int rgb, float fade) {
        POSE.origin(at.x, at.y, at.z).aim(direction.x, direction.y, direction.z).scale(.19, .19, Math.max(.04, size));
        MeshFx.body(SHARD, POSE, Materials.Tile.WHITE, Materials.argb(fade, rgb),
                Materials.argb(fade, Materials.darken(rgb, .56f)), MeshFx.FULL_BRIGHT, out.translucent());
        MeshFx.glow(SHARD, POSE, Materials.argb(fade * .34f, rgb), out.glow());
    }
}
