package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxParticles;
import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.pet.PetKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Pets as this game sees them (docs/crates/DESIGN.md, section 4b). The server says whose pet is out; walking, standing
 * still, tricks and particles are worked out here, so every player may see it stand somewhere slightly different.
 */
final class PetFx {
    private PetFx() {}

    /** Ticks: until it starts its standing-still animation, that animation, and the animation with its rest. */
    static final int SETTLE = 60, IDLE = 100, IDLE_AND_REST = 144;
    static final int TRICK = 64;
    private static final double RANGE = 48, CLOSE = 24, NAMED = 12, REACH = 6;
    /** A walking pet sets off when its owner is this far away, and stops this close. */
    private static final double SET_OFF = 2.7, STOP = 1.7;

    /** What the server last said about somebody's pet. */
    private record Told(PetKind kind, String name, boolean fight, int[][] keepOut) {}

    private static final class Pet {
        PetKind kind;
        Vec3 at, before;
        /** The egg it hatched from a moment ago. */
        Vec3 from;
        float yaw, yawBefore;
        double walk, walkBefore, moving, movingBefore;
        int still, lost, trick = -1000, born, hatched = -1000;
        boolean walking, away;
    }

    private static final Map<Integer, Told> TOLD = new HashMap<>();
    private static final Map<Integer, Pet> PETS = new HashMap<>();
    private static final PetPose.Moment MOMENT = new PetPose.Moment();
    private static final Matrix4f VIEW = new Matrix4f();
    private static Level world;
    private static int ticks, sneaked = -100;
    private static boolean sneaking;

    // ---------------------------------------------------------------- what the server says

    static void receive(int owner, CompoundTag t) {
        var kind = PetKind.of(t.getString("pet"));
        if (kind == null) {
            TOLD.remove(owner);
            return;
        }
        var zones = t.getList("keep_out", Tag.TAG_INT_ARRAY);
        var boxes = new int[zones.size()][];
        for (int i = 0; i < boxes.length; i++) boxes[i] = zones.getIntArray(i);
        TOLD.put(owner, new Told(kind, t.getString("name"), t.getBoolean("fight"), boxes));
    }

    static void trick(int owner) {
        var pet = PETS.get(owner);
        if (pet == null || pet.away) return;
        pet.trick = ticks;
        pet.still = 0;
        sound(pet.at, "pet." + pet.kind.id(), .6f, 1);
    }

    /** Where this player's pet is, or null. */
    static Vec3 where(int owner) {
        var pet = PETS.get(owner);
        return pet == null || pet.away ? null : pet.at;
    }

    static boolean idle() {
        return PETS.isEmpty() && EGGS.isEmpty();
    }

    // ---------------------------------------------------------------- settings

    private static Boolean others;

    private static Path settings() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/fairycraft-only-my-pet");
    }

    /** Whether other players' pets are drawn on this screen. */
    static boolean others() {
        if (others == null) others = !Files.exists(settings());
        return others;
    }

    static void setOthers(boolean show) {
        others = show;
        try {
            if (show) Files.deleteIfExists(settings());
            else {
                Files.createDirectories(settings().getParent());
                Files.writeString(settings(), "hidden");
            }
        } catch (IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("FairyCraft: could not save the pet setting", e);
        }
    }

    // ---------------------------------------------------------------- following

    static void tick(Minecraft mc) {
        ticks++;
        if (mc.level != world) {
            PETS.clear();
            EGGS.clear();
            world = mc.level;
        }
        if (mc.level == null) {
            TOLD.clear();
            return;
        }
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        for (var it = PETS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            var told = TOLD.get(e.getKey());
            var owner = mc.level.getEntity(e.getKey());
            boolean mine = owner == mc.player;
            if (told != null && told.kind == e.getValue().kind && owner != null && (mine || others()) && owner.position().distanceToSqr(eye) < RANGE * RANGE) continue;
            if (owner != null && !e.getValue().away) puff(e.getValue(), mine);
            it.remove();
        }
        for (var e : TOLD.entrySet()) {
            if (!(mc.level.getEntity(e.getKey()) instanceof AbstractClientPlayer owner)) continue;
            if (owner != mc.player && !others() || owner.position().distanceToSqr(eye) >= RANGE * RANGE) continue;
            var egg = EGGS.get(e.getKey());
            if (egg != null && ticks - egg.born < com.arcaneguilds.pet.MysteryEggs.SHOW) {
                PETS.remove(e.getKey());                         // it isn't out yet
                continue;
            }
            var pet = PETS.get(e.getKey());
            if (pet == null) {
                pet = new Pet();
                pet.kind = e.getValue().kind;
                pet.born = ticks;
                pet.away = true;
                pet.yaw = pet.yawBefore = owner.getYRot();
                pet.from = egg == null ? null : egg.at;
                PETS.put(e.getKey(), pet);
            }
            follow(pet, owner, e.getValue(), owner == mc.player);
            if (!pet.away) sprinkle(mc, pet, owner, owner == mc.player, eye);
        }
        eggs(mc, eye);
        ask(mc);
    }

    private static void follow(Pet pet, AbstractClientPlayer owner, Told told, boolean mine) {
        var level = owner.level();
        pet.before = pet.at;
        pet.yawBefore = pet.yaw;
        pet.walkBefore = pet.walk;
        pet.movingBefore = pet.moving;
        double floor = ground(level, owner.getX(), owner.getY(), owner.getZ());
        if (pet.away || pet.at.distanceToSqr(owner.position()) > 14 * 14 || pet.lost > 30) {
            // far up in the air there is nowhere to stand: it waits until its owner lands
            if (Double.isNaN(floor) && !pet.kind.floats()) {
                if (!pet.away) puff(pet, mine);
                pet.away = true;
                return;
            }
            Vec3 at = pet.from != null ? pet.from : beside(level, owner, told);
            if (pet.from != null) pet.hatched = ticks;
            pet.from = null;
            if (!pet.away) puff(pet, mine);
            pet.at = pet.before = at;
            pet.away = pet.walking = false;
            pet.lost = pet.still = 0;
            pet.yaw = pet.yawBefore = owner.getYRot();
            puff(pet, mine);
            sound(at, "pet.come", .4f, 1);
            return;
        }

        Vec3 goal = owner.position();
        if (told.fight || pet.kind.floats()) {
            double yaw = Math.toRadians(owner.yBodyRot), fx = -Math.sin(yaw), fz = Math.cos(yaw), back = told.fight ? 2.6 : -.5, side = told.fight ? .6 : 1.5;
            goal = goal.add(-fx * back - fz * side, 0, -fz * back + fx * side);
        }
        double dx = goal.x - pet.at.x, dz = goal.z - pet.at.z, far = Math.hypot(dx, dz);
        // a floating pet stays where it is while its owner looks round, so they can look at it
        double off = told.fight ? .45 : pet.kind.floats() ? 1.6 : SET_OFF, stop = told.fight || pet.kind.floats() ? .15 : STOP;
        // fresh out of the egg it looks at its owner first
        pet.walking = far > (ticks - pet.hatched < 40 ? 6 : pet.walking ? stop : off);
        double speed = pet.walking ? Math.min(far - stop * .9, .07 + (far - stop) * .13) : 0, x = pet.at.x, z = pet.at.z;
        if (speed > 0) {
            x += dx / far * speed;
            z += dz / far * speed;
        }
        double from = pet.kind.floats() ? Math.max(pet.at.y, owner.getY()) : pet.at.y, y = ground(level, x, from, z);
        boolean wall = y > from + 1.2 || !pet.kind.floats() && Double.isNaN(y);
        if (keptOut(told, x, y, z)) {                            // it waits at the border of a PvP zone
            x = pet.at.x;
            z = pet.at.z;
            y = pet.at.y;
            speed = 0;
        } else if (wall && !pet.kind.floats()) {
            x = pet.at.x;
            z = pet.at.z;
            y = ground(level, x, pet.at.y, z);
            if (Double.isNaN(y)) y = pet.at.y;
            pet.lost++;
            speed = 0;
        } else if (Math.abs(owner.getY() - pet.at.y) > 4) pet.lost++;
        else pet.lost = 0;
        if (pet.kind.floats() && (Double.isNaN(y) || y < owner.getY() - 1.5 || y > owner.getY() + 1.5)) y = owner.getY();
        double rise = y - pet.at.y;
        pet.at = new Vec3(x, pet.at.y + (pet.kind.floats() ? rise * .25 : rise > 0 ? rise * .5 : Math.max(rise, -.45)), z);

        double gone = Math.hypot(pet.at.x - pet.before.x, pet.at.z - pet.before.z);
        pet.moving += (Math.min(1, gone / .12) - pet.moving) * .3;
        pet.walk += gone * switch (pet.kind) {
            case SNAIL -> 5;
            case RABBIT -> 6;
            case MIMIC, TURTLE -> 6;
            default -> 8;
        };
        boolean trick = ticks - pet.trick < TRICK;
        pet.still = gone > .01 || trick ? 0 : pet.still + 1;
        double tx = gone > .01 ? dx : owner.getX() - pet.at.x, tz = gone > .01 ? dz : owner.getZ() - pet.at.z;
        if (tx * tx + tz * tz > .01 && !(pet.kind == PetKind.FOX && trick) && (gone > .01 || pet.still < SETTLE))
            pet.yaw = Mth.approachDegrees(pet.yaw, (float) Math.toDegrees(Math.atan2(-tx, tz)), gone > .01 ? 18 : 7);
        if (pet.kind == PetKind.CAT && pet.moving > .5 && (ticks + owner.getId()) % 9 == 0) sound(pet.at, "pet.bell", .12f, .95f + level.random.nextFloat() * .15f);
    }

    /** The top of whatever can be stood on (or swum on) at this spot, near {@code y}; NaN if there is nothing within 5 blocks. */
    private static double ground(Level level, double x, double y, double z) {
        var hit = level.clip(new ClipContext(new Vec3(x, y + 1.25, z), new Vec3(x, y - 5, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY,
                net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? Double.NaN : hit.isInside() ? y + 9 : hit.getLocation().y;
    }

    private static boolean keptOut(Told told, double x, double y, double z) {
        for (int[] b : told.keepOut)
            if (b.length == 6 && x >= b[0] - .4 && x < b[3] + 1.4 && z >= b[2] - .4 && z < b[5] + 1.4 && (Double.isNaN(y) || y >= b[1] - 1 && y < b[4] + 1)) return true;
        return false;
    }

    /** A free spot next to its owner. */
    private static Vec3 beside(Level level, AbstractClientPlayer owner, Told told) {
        double yaw = Math.toRadians(owner.yBodyRot);
        for (double turn : new double[]{2.2, -2.2, Math.PI, 1.2, -1.2}) {
            double x = owner.getX() - Math.sin(yaw + turn) * 1.4, z = owner.getZ() + Math.cos(yaw + turn) * 1.4, y = ground(level, x, owner.getY(), z);
            if (!Double.isNaN(y) && y < owner.getY() + 1.2 && !keptOut(told, x, y, z)) return new Vec3(x, y, z);
        }
        return owner.position();
    }

    /** Sneak twice quickly while looking at a pet, and it does its trick. */
    private static void ask(Minecraft mc) {
        boolean sneak = mc.options.keyShift.isDown() && mc.screen == null, pressed = sneak && !sneaking;
        sneaking = sneak;
        if (!pressed || mc.player == null) return;
        boolean twice = ticks - sneaked <= ShowPieceFx.TWICE;
        sneaked = ticks;
        if (!twice) return;
        Vec3 eye = mc.player.getEyePosition(), end = eye.add(mc.player.getLookAngle().scale(REACH));
        int best = -1;
        double near = Double.MAX_VALUE;
        for (var e : PETS.entrySet()) {
            var pet = e.getValue();
            if (pet.away) continue;
            var hit = new AABB(pet.at, pet.at).inflate(.65, 0, .65).expandTowards(0, pet.kind.floats() ? 1.9 : 1.2, 0).clip(eye, end);
            if (hit.isPresent() && hit.get().distanceToSqr(eye) < near) {
                near = hit.get().distanceToSqr(eye);
                best = e.getKey();
            }
        }
        if (best >= 0) ClientPayloads.intent("pet", "trick|" + best);
    }

    // ---------------------------------------------------------------- particles

    private record Look(Sprite sprite, double up, int life, float size) {}

    private static final Map<Look, FxParticles.Style> STYLES = new HashMap<>();

    /** One particle at a place on the pet, in sixteenths of a block with its front towards +z; {@code up} is sixteenths a second. */
    private static void add(Pet pet, boolean mine, Sprite sprite, double x, double y, double z, double up, double seconds, double size, int rgb) {
        double yaw = Math.toRadians(pet.yaw), c = Math.cos(yaw), s = Math.sin(yaw);
        double wx = pet.at.x + (x * c - z * s) / 16, wy = pet.at.y + y / 16, wz = pet.at.z + (x * s + z * c) / 16;
        var style = STYLES.computeIfAbsent(new Look(sprite, up, (int) (seconds * 20), (float) size), l -> {
            double speed = Math.max(.004, Math.abs(l.up) / 320);
            return new FxParticles.Style(SchoolFx.CELESTIAL_SPIRIT, speed, .45, Math.signum(l.up), 0, 1, l.size * .16f, l.life * 3 / 4, l.life, l.sprite, 0xFFFFFF);
        });
        double far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(new Vec3(wx, wy, wz));
        MagicFx.PARTICLES.burst(style, 1, wx, wy, wz, 0, 0, 0, far, -7000 - pet.kind.ordinal(), pet.born, mine, false, rgb);
    }

    /** The small puff of light it comes and goes in. */
    private static void puff(Pet pet, boolean mine) {
        if (LedgerEffects.low() || pet.at == null) return;
        var r = world.random;
        for (int i = 0; i < 10; i++) add(pet, mine, i % 3 == 0 ? Sprite.STAR : Sprite.GLINT, (r.nextDouble() - .5) * 12, 2 + r.nextDouble() * 11, (r.nextDouble() - .5) * 12, 6, .8, 1.1, pet.kind.colour);
    }

    private static void sprinkle(Minecraft mc, Pet pet, AbstractClientPlayer owner, boolean mine, Vec3 eye) {
        if (LedgerEffects.low() || pet.at.distanceToSqr(eye) > CLOSE * CLOSE) return;
        var r = mc.level.random;
        double a = idleAmount(pet, 0), k = (ticks - pet.trick) / (double) TRICK;
        boolean trick = k < 1, resting = a > .5, run = pet.moving > .5, night = night(mc.level);
        double u = r.nextDouble(), w = r.nextDouble() - .5, v = r.nextDouble() - .5;
        // so many a second
        java.util.function.DoublePredicate now = n -> r.nextDouble() < n / 20;
        switch (pet.kind) {
            case CAT -> {
                if (resting ? now.test(1.3) : now.test(run ? .8 : .3))
                    if (resting) add(pet, mine, Sprite.ZED, 3, 12, 8, 5, 1.8, 1.2, 0xCFE0FF);
                    else add(pet, mine, Sprite.NOTE, 0, 5, 9, 7, 1, 1, 0xF0C040);
            }
            case SPROUT -> {
                if (now.test(resting ? 3 : .6)) add(pet, mine, u < .5 ? Sprite.LEAF : Sprite.GLINT, w * 12, 16, v * 4, resting ? 5 : -4, 1.7, 1, u < .5 ? 0x8BD062 : 0xFFE58A);
            }
            case RABBIT -> {
                if (trick) {
                    if (now.test(10)) add(pet, mine, Sprite.STAR, w * 5, 3 + Math.sin(k * Math.PI) * 13, v * 5, 0, .5, 1.1, 0xA8E4FF);
                } else if (run && night && ticks % 5 == 0) add(pet, mine, Sprite.GLINT, ticks % 10 == 0 ? 2 : -2, .6, -3, 0, 2.2, 1, 0xA8E4FF);
                else if (now.test(resting ? 3.2 : .6)) {
                    double q = u * 6.28;
                    boolean moon = w < -.1;
                    add(pet, mine, moon ? Sprite.MOON : Sprite.STAR, Math.sin(q) * 8, 4 + (v + .5) * 10, Math.cos(q) * 8, 4, 1.6, 1, moon ? 0xFFE08A : 0xA8E4FF);
                }
            }
            case SNAIL -> {
                if (trick ? now.test(7) : now.test(resting ? 4 : .8)) add(pet, mine, Sprite.GLINT, w * 12, 6 + u * 10, -2 + v * 8, 1, .9, 1.2, u < .5 ? 0xE9DEFF : 0xC9B0F8);
                if (trick && ticks % 8 == 0) sound(pet.at, "pet.chime", .35f, new float[]{1, 1.26f, 1.5f, 1.26f, 1.68f, 1.5f, 2, 1.5f}[(ticks - pet.trick) / 8 % 8]);
            }
            case FOX -> {
                if (trick || now.test(resting ? 7 : run ? 6 : 1)) add(pet, mine, Sprite.BOLT, w * 7, 13 + u * 8, -8 - (v + .5) * 4, 1, .45, 1.1, u < .3 ? 0xFFF6C0 : 0xFFE45E);
            }
            case OWL -> {
                boolean plane = trick && k > .12 && k < .88;
                if (trick && !plane ? now.test(12) : now.test(resting ? 1.7 : .35)) add(pet, mine, Sprite.PAGE, w * 16, 16 + u * 6, v * 8, -6, 2, 1.3, 0xFBF4DF);
            }
            case DRAKE -> {
                if (trick && k > .35 && k < .75) {
                    double z = 10 + ((ticks - pet.trick) % 5) * 3;
                    add(pet, mine, Sprite.FLAME, w * 3, 10.4, z, 2, .4, 1.5, u < .33 ? 0xFFE08A : u < .66 ? 0xF0A030 : 0xE8562E);
                } else {
                    if (resting && (pet.still - SETTLE) % IDLE_AND_REST % 30 == 18) add(pet, mine, Sprite.RING, 0, 14, 15, 8, 1.4, 1.5, 0xD8D2CC);
                    if (now.test(1.6)) add(pet, mine, Sprite.EMBER, w * 10, 5 + u * 6, v * 8, 8, 1.3, .8, u < .5 ? 0xF0A030 : 0xFFE08A);
                }
            }
            case JELLY -> {
                if (now.test(resting ? 3.4 : .9)) {
                    double q = u * 6.28;
                    add(pet, mine, Sprite.LAMP, Math.sin(q) * 10, 6 + (v + .5) * 12, Math.cos(q) * 10, 5, 1.8, 1.05, w < 0 ? 0xFFC46B : 0xF7A8C8);
                }
            }
            case PUP -> {
                if (trick ? k > .75 && now.test(9) : now.test(resting ? 1.2 : .2)) add(pet, mine, trick ? Sprite.STAR : Sprite.HEART, w * 9, 13, 4 + v * 5, 6, 1.2, 1, trick ? 0xFFE58A : 0xF0708A);
                else if (run && now.test(3)) add(pet, mine, Sprite.PUFF, w * 5, 1, -5, 2, .5, .9, 0xD9CBB4);
            }
            case GOLEM -> {
                int beat = ticks - pet.trick;
                if (beat == 54) {
                    for (int i = 0; i < 14; i++) add(pet, mine, i % 2 == 0 ? Sprite.CHIP : Sprite.PUFF, Math.sin(i * .45) * 11, 1, Math.cos(i * .45) * 11, 7, .7, 1.4, i % 2 == 0 ? 0x9B9488 : 0xD8D2C4);
                    sound(pet.at, "pet.thud", .6f, 1);
                } else if (now.test(resting ? 2 : .5)) add(pet, mine, u < .4 ? Sprite.LEAF : Sprite.GLINT, w * 11, 14 + u * 3, v * 6, -4, 1.6, 1, u < .4 ? 0x8BB85F : 0x7FE0F0);
            }
            case MIMIC -> {
                if (trick ? now.test(12) : now.test(.7)) add(pet, mine, Sprite.GLINT, w * 9, 8 + u * 3, v * 6, 7, .9, 1.2, 0xFFD75A);
                if (resting && now.test(1.2)) add(pet, mine, Sprite.ZED, 4, 11, 4, 5, 1.8, 1.2, 0xFFE9A8);
                if (trick && ticks % 7 == 0) sound(pet.at, "pet.coin", .3f, 1 + (float) k * .4f);
            }
            case LAMB -> {
                if (trick ? now.test(12) : now.test(run ? 5 : 1.4)) add(pet, mine, Sprite.PUFF, w * 9, 3 + u * 3, -3 + v * 6, -2, 1.1, 1.4, u < .5 ? 0xFFFFFF : 0xD5E6F6);
                if (resting && now.test(1.3)) add(pet, mine, Sprite.ZED, 3, 12, 6, 5, 1.8, 1.2, 0xCFE0FF);
            }
            case TURTLE -> {
                if (trick && k > .95 && k < .98) for (int i = 0; i < 6; i++) add(pet, mine, Sprite.DROP, w * 6 + i - 3, 20, 12 + v * 5, -9, .7, 1.2, 0x9FDCFF);
                else if (now.test(resting ? 2.2 : .6)) add(pet, mine, Sprite.BUBBLE, w * 8, 4 + u * 5, 5 + v * 6, 5, 1.5, .9 + u * .5, 0xBFEAFF);
            }
            case PENGUIN -> {
                if (trick ? now.test(6) : now.test(run ? 1.4 : .3)) add(pet, mine, Sprite.PAGE, w * 6 - 4, 7 + u * 4, v * 6, trick ? 5 : -5, 1.5, 1.1, 0xFFFAF0);
                if (resting && now.test(1.3)) add(pet, mine, Sprite.ZED, 3, 16, 4, 5, 1.8, 1.2, 0xCFE0FF);
            }
            case BAT -> {
                if (trick ? now.test(14) : now.test(night ? 3 : 1)) add(pet, mine, u < .25 ? Sprite.MOON : Sprite.STAR, w * 18, 5 + u * 9, v * 6, -3, 1.3, .9, u < .5 ? 0xFFE38A : 0xB49CF5);
            }
            case CHICKEN -> {
                if (trick ? now.test(16) : now.test(.4)) add(pet, mine, trick && u < .6 ? Sprite.CONFETTI : Sprite.FEATHER, w * 12, 9 + u * 9, v * 9, trick && u < .6 ? 7 : -4, 1.5, 1.2,
                        !trick || u >= .6 ? 0xFFFFFF : new int[]{0xF0C040, 0xE8567A, 0x58A7D6}[r.nextInt(3)]);
            }
        }
    }

    // ---------------------------------------------------------------- a Mystery Egg hatches

    private static final class Egg {
        Vec3 at;
        float yaw;
        int born;
    }

    private static final Map<Integer, Egg> EGGS = new HashMap<>();
    /** The egg's own burst has no pet yet, so it borrows one. */
    private static final Pet SHELL = new Pet();

    static void hatch(int owner) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(owner) instanceof AbstractClientPlayer p) || p != mc.player && !others()) return;
        double yaw = Math.toRadians(p.yBodyRot), x = p.getX() - Math.sin(yaw) * 1.9, z = p.getZ() + Math.cos(yaw) * 1.9, y = ground(mc.level, x, p.getY(), z);
        boolean wall = Double.isNaN(y) || y > p.getY() + 1.2;
        var egg = new Egg();
        egg.at = wall ? p.position() : new Vec3(x, y, z);
        egg.yaw = p.yBodyRot + 180;
        egg.born = ticks;
        EGGS.put(owner, egg);
    }

    /** Three knocks, each harder, then the cap flies off. */
    private static double knock(double t) {
        double at = t < 16 ? 6 : t < 32 ? 22 : 38, since = t - at;
        return since < 0 || since > 12 ? 0 : Math.sin(since * 1.6) * (1 - since / 12) * (at < 10 ? .12 : at < 30 ? .2 : .32);
    }

    private static void eggs(Minecraft mc, Vec3 eye) {
        int open = com.arcaneguilds.pet.MysteryEggs.SHOW;
        for (var it = EGGS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            var egg = e.getValue();
            int t = ticks - egg.born;
            if (t > open + 24) {
                it.remove();
                continue;
            }
            boolean mine = mc.player != null && e.getKey() == mc.player.getId(), near = !LedgerEffects.low() && egg.at.distanceToSqr(eye) < CLOSE * CLOSE;
            if (t == 6 || t == 22 || t == 38) sound(egg.at, "pet.egg", .7f, .8f + t * .012f);
            SHELL.kind = PetKind.CHICKEN;
            SHELL.at = egg.at;
            SHELL.yaw = egg.yaw;
            SHELL.born = egg.born;
            var r = mc.level.random;
            if (t == open) sound(egg.at, "pet.hatch", .9f, 1);
            if (!near) continue;
            if (t < open && r.nextInt(open) < t) add(SHELL, mine, Sprite.GLINT, (r.nextDouble() - .5) * 10, 6 + r.nextDouble() * 3, (r.nextDouble() - .5) * 10, 7, .8, 1.1, 0xFFE9A0);
            if (t == open) for (int i = 0; i < 26; i++) {
                double a = i * 2.4, far = 2 + r.nextDouble() * 7;
                add(SHELL, mine, i % 3 == 0 ? Sprite.CHIP : i % 3 == 1 ? Sprite.STAR : Sprite.CONFETTI, Math.sin(a) * far, 5 + r.nextDouble() * 5, Math.cos(a) * far, 10, 1, 1.4,
                        i % 3 == 0 ? 0xF3E6CF : i % 3 == 1 ? 0xFFE58A : i % 2 == 0 ? 0x8E6FD0 : 0x4FB6A8);
            }
        }
    }

    private static void eggs(FxCanvas canvas, Vec3 camera, float partial) {
        if (EGGS.isEmpty()) return;
        var model = VoxelModel.get("pet", "egg");
        if (model == null) return;
        boolean low = LedgerEffects.low();
        for (var egg : EGGS.values()) {
            double t = ticks - egg.born + partial - com.arcaneguilds.pet.MysteryEggs.SHOW, before = t + com.arcaneguilds.pet.MysteryEggs.SHOW;
            Vec3 p = egg.at.subtract(camera);
            if (!FxBudget.inRange(p.length())) continue;
            float size = (float) Math.clamp(Math.min(before / 6, (22 - t) / 8), .01, 1);
            model.reset();
            if (!low && t < 0) model.turn("g", 0, 0, (float) knock(before));
            var cap = model.bones.get("cap");
            if (t >= 0) {
                if (low) cap.visible = false;
                else {
                    model.move("cap", 0, (float) (-t * 1.7 + t * t * .1), (float) (-t * .9));
                    model.turn("cap", (float) (t * .22), 0, 0);
                }
            } else if (!low) model.turn("cap", 0, 0, (float) knock(before));
            shadow(canvas, p, .3);
            var stack = new PoseStack();
            canvas.copyPose(stack);
            stack.last().pose().invert(VIEW);
            stand(stack, p, egg.yaw, size);
            SpiritFx.draw(model, stack, LevelRenderer.getLightColor(world, BlockPos.containing(egg.at.x, egg.at.y + .4, egg.at.z)), 0xFFFFFF, 1, false);
            if (p.length() < CLOSE && com.arcaneguilds.magic.client.fx.Warmth.inked()) model.ink(stack, VIEW, canvas, .016f);
        }
    }

    private static void sound(Vec3 at, String id, float volume, float pitch) {
        if (world != null) world.playLocalSound(at.x, at.y + .4, at.z, SoundEvent.createVariableRangeEvent(ArcaneGuilds.id(id)), SoundSource.NEUTRAL, volume, pitch, false);
    }

    // ---------------------------------------------------------------- drawing

    private static boolean night(Level level) {
        long t = level.getDayTime() % 24000;
        return t > 12500 && t < 23500;
    }

    private static double idleAmount(Pet pet, float partial) {
        double s = pet.still + partial - SETTLE;
        if (pet.still < SETTLE) return 0;
        if (LedgerEffects.low()) return CrateFx.ease((float) s / 10);  // it keeps the pose
        s %= IDLE_AND_REST;
        return CrateFx.ease((float) s / 10) * (1 - CrateFx.ease((float) (s - IDLE) / 10));
    }

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        if (idle() || world == null) return;
        eggs(canvas, camera, partial);
        boolean low = LedgerEffects.low(), night = night(world);
        for (var e : PETS.entrySet()) {
            var pet = e.getValue();
            var owner = world.getEntity(e.getKey());
            if (pet.away || owner == null) continue;
            Vec3 at = pet.before.lerp(pet.at, partial);
            float yaw = Mth.rotLerp(partial, pet.yawBefore, pet.yaw);
            double far = at.distanceTo(camera);
            if (!FxBudget.inRange(far)) continue;
            var model = VoxelModel.get("pet", pet.kind.id());
            if (model == null) continue;
            var m = MOMENT;
            double k = (ticks - pet.trick + partial) / TRICK;
            m.trick = k < 1 && !low ? k : -1;
            m.time = low ? 0 : (ticks + partial) / 20.0 + (e.getKey() & 63);
            m.walk = Mth.lerp(partial, pet.walkBefore, pet.walk);
            m.moving = Mth.lerp(partial, pet.movingBefore, pet.moving);
            m.idle = idleAmount(pet, partial);
            m.since = low ? 0 : Math.max(0, (pet.still + partial - SETTLE) % IDLE_AND_REST / 20);
            m.night = night;
            m.rain = world.isRaining() && world.isRainingAt(BlockPos.containing(at).above());
            if (m.trick >= 0 && pet.kind == PetKind.FOX && !told(e.getKey())) {
                // twice round its owner, ending where it began
                Vec3 mid = owner.getPosition(partial);
                double x = at.x - mid.x, z = at.z - mid.z, a = CrateFx.ease((float) k) * Math.PI * 4, c = Math.cos(a), s = Math.sin(a);
                at = new Vec3(mid.x + x * c - z * s, at.y, mid.z + x * s + z * c);
                yaw = (float) Math.toDegrees(Math.atan2(-(-z * c - x * s), x * c - z * s));
                m.walk = k * 60;
                m.moving = 1;
            }
            int light = LevelRenderer.getLightColor(world, BlockPos.containing(at.x, at.y + .4, at.z));
            if (pet.kind == PetKind.JELLY && night) light = LightTexture.FULL_BRIGHT;
            PetPose.pose(model, pet.kind, m);
            Vec3 p = at.subtract(camera);
            shadow(canvas, p, pet.kind == PetKind.JELLY || pet.kind == PetKind.LAMB ? .4 : pet.kind == PetKind.SNAIL ? .36 : .32);
            float grown = Math.clamp((ticks - pet.born + partial) / 6, .1f, 1);
            var stack = new PoseStack();
            canvas.copyPose(stack);
            stack.last().pose().invert(VIEW);
            stand(stack, p, yaw, low ? 1 : grown);
            SpiritFx.draw(model, stack, light, 0xFFFFFF, 1, false);
            if (far < CLOSE && com.arcaneguilds.magic.client.fx.Warmth.inked()) model.ink(stack, VIEW, canvas, .016f);
        }
    }

    private static boolean told(int owner) {
        var t = TOLD.get(owner);
        return t != null && t.keepOut.length > 0;
    }

    private static void stand(PoseStack stack, Vec3 p, float yaw, float size) {
        stack.translate(p.x, p.y, p.z);
        stack.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        stack.scale(-size, -size, size);
        stack.translate(0, -1.5, 0);
    }

    private static void shadow(FxCanvas canvas, Vec3 p, double r) {
        float u = Materials.Tile.WHITE.u(.5f), v = Materials.Tile.WHITE.v(.5f), y = (float) p.y + .015f;
        int in = 0x48000000, none = 0x00000000;
        var out = canvas.translucent();
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * .2 * i, b = Math.PI * .2 * (i + 1);
            out.vertex((float) p.x, y, (float) p.z, in, u, v, canvas.light());
            out.vertex((float) p.x, y, (float) p.z, in, u, v, canvas.light());
            out.vertex((float) (p.x + Math.cos(b) * r), y, (float) (p.z + Math.sin(b) * r), none, u, v, canvas.light());
            out.vertex((float) (p.x + Math.cos(a) * r), y, (float) (p.z + Math.sin(a) * r), none, u, v, canvas.light());
        }
    }

    /** Only pets their owner named have a tag. */
    static void names(PoseStack pose, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (PETS.isEmpty() || mc.options.hideGui) return;
        var buffers = mc.renderBuffers().bufferSource();
        boolean any = false;
        for (var e : PETS.entrySet()) {
            var pet = e.getValue();
            var told = TOLD.get(e.getKey());
            if (pet.away || told == null || told.name.isEmpty()) continue;
            Vec3 at = pet.before.lerp(pet.at, partial).add(0, top(pet.kind), 0).subtract(camera);
            double far = at.length();
            if (far > NAMED) continue;
            var text = Component.literal(told.name).getVisualOrderText();
            int alpha = (int) (255 * Mth.clamp((NAMED - far) / 3, .1, 1)) << 24;
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            pose.scale(.02f, -.02f, .02f);
            mc.font.drawInBatch8xOutline(text, -mc.font.width(text) / 2f, 0, alpha | pet.kind.colour, alpha | (Materials.INK & 0xFFFFFF), pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
            any = true;
        }
        if (any) buffers.endBatch();
    }

    private static double top(PetKind kind) {
        return switch (kind) {
            case RABBIT -> 1.55;
            case OWL -> 1.6;
            case JELLY, BAT -> 1.95;
            case LAMB, PENGUIN -> 1.6;
            default -> 1.35;
        };
    }

    /** The pet on its own on the My Look page. */
    static void portrait(GuiGraphics g, int x0, int y0, int x1, int y1, float turn, PetKind kind) {
        var model = VoxelModel.get("pet", kind.id());
        if (model == null) return;
        var mc = Minecraft.getInstance();
        MOMENT.time = LedgerEffects.low() ? 0 : (ticks + mc.getTimer().getGameTimeDeltaPartialTick(false)) / 20.0;
        MOMENT.walk = MOMENT.moving = MOMENT.idle = MOMENT.since = 0;
        MOMENT.trick = -1;
        MOMENT.night = MOMENT.rain = false;
        PetPose.pose(model, kind, MOMENT);
        g.flush();
        float scale = Math.min((y1 - y0) / 2.1f, (x1 - x0) / 1.3f);
        var stack = g.pose();
        stack.pushPose();
        stack.translate((x0 + x1) / 2f, (y0 + y1) / 2f + (kind == PetKind.JELLY || kind == PetKind.LAMB || kind == PetKind.BAT ? .75f : .55f) * scale, 200);
        stack.scale(scale, -scale, scale);
        stack.mulPose(Axis.XP.rotationDegrees(10));
        stand(stack, Vec3.ZERO, turn, 1);
        g.enableScissor(x0, y0, x1, y1);
        com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory();
        var buffers = g.bufferSource();
        model.draw(stack, buffers.getBuffer(model.type(1)), LightTexture.FULL_BRIGHT, -1, false);
        model.inkInMenu(stack, buffers.getBuffer(CrateRenderer.HULL), .016f * scale);
        g.flush();
        com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
        g.disableScissor();
        stack.popPose();
    }
}
