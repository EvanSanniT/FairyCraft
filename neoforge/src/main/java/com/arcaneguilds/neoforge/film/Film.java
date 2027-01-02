package com.arcaneguilds.neoforge.film;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SpellPlaytest;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Trailer camera. Off unless {@code -Dfairycraft.film=<folder>} is set ({@code runFilmClient}); it never runs in a
 * normal game. It reads *.film scripts dropped into the folder, moves a free camera, acts out the player and records
 * frames in lockstep: the game waits for every frame, so a slow computer still films smooth 30 fps video.
 * The commands are listed in tools/film/README.md.
 */
public final class Film {
    private static final String DIR = System.getProperty("fairycraft.film", "");
    public static final boolean ON = !DIR.isEmpty();
    private static final int FPS = 30;

    private static final Deque<String[]> LINES = new ArrayDeque<>();
    private static String script;
    private static int wait;
    // lockstep
    private static volatile boolean recording;
    private static double clock = -1;
    private static final Semaphore SERVER_GO = new Semaphore(0);
    private static final Semaphore SERVER_DONE = new Semaphore(0);
    private static Process encoder;
    private static WritableByteChannel pipe;
    private static ByteBuffer pixels;
    private static int frames;
    private static String snap;
    // stage
    private static Vec3 base = Vec3.ZERO;
    private static float baseYaw;
    // camera: from and to, each eye x y z, target x y z, fov
    private static double[] camA, camB;
    private static int camTicks, camAge;
    private static boolean follow, linear;
    private static double shake;
    private static net.minecraft.world.entity.Entity tracked;
    private static String awaitType;
    private static double awaitRadius;
    private static int awaitLeft;
    // actor
    private static Vec3 walkTo;
    private static double walkSpeed;
    private static Float holdYaw, holdPitch;
    private static ResourceLocation skin;
    private static boolean slim;
    // played by hand: held keys, and a mouse that flicks, overshoots a little and never sits quite still
    private static boolean human;
    private static String[] keys = {};
    private static double yawFrom, pitchFrom, yawTo, pitchTo;
    private static int lookAge, lookTicks;
    private static Vec3 aim;
    private static boolean aimActor;
    private static double aimOff;
    private static double handheld;
    // hold the script until the world around the player is loaded and drawn
    private static int readyLeft, readyFor;
    // or until the real fight is over
    private static int untilLeft;

    private Film() {}

    static Vec3 middle() {
        return base;
    }

    public static boolean lockstep() {
        return recording;
    }

    /** The game clock: while recording, each drawn frame is exactly one film frame long. */
    public static long clock(long real) {
        if (!recording) {
            clock = real;
            return real;
        }
        clock += 1000.0 / FPS;   // goes on from the last frame, so no ticks are skipped when a take starts
        return (long) clock;
    }

    private static long shaderNanos = -1;

    /** The shader pack's clock, in nanoseconds: one film frame a frame while recording. */
    public static long shaderClock(long real) {
        if (shaderNanos < 0) shaderNanos = real;
        shaderNanos += 1_000_000_000L / FPS;
        return shaderNanos;
    }

    /** Server thread, before each server tick: wait for the camera. */
    public static void serverGate() {
        if (!recording) return;
        try {
            while (recording && !SERVER_GO.tryAcquire(50, TimeUnit.MILLISECONDS)) { }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void serverTicked() {
        if (recording) SERVER_DONE.release();
    }

    public static PlayerSkin skin(PlayerSkin old) {
        if (skin == null) return old;
        return new PlayerSkin(skin, null, null, null, slim ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE, true);
    }

    public static boolean camera() {
        return camA != null && Minecraft.getInstance().player != null;
    }

    /** eye x y z, yaw, pitch */
    public static double[] view(float partial) {
        double t = camTicks <= 0 ? 1 : Mth.clamp((camAge + partial) / camTicks, 0, 1);
        if (!linear) t = t * t * (3 - 2 * t);
        double[] v = new double[7];
        for (int i = 0; i < 7; i++) v[i] = Mth.lerp(t, camA[i], camB[i]);
        Vec3 eye = new Vec3(v[0], v[1], v[2]), at = new Vec3(v[3], v[4], v[5]);
        if (follow) {
            Vec3 p = (tracked != null && !tracked.isRemoved() ? tracked : Minecraft.getInstance().player).getPosition(partial);
            eye = eye.add(p);
            at = at.add(p);
        }
        if (handheld > 0) {
            double s = (camAge + partial) * 0.11;
            eye = eye.add(handheld * 0.10 * Math.sin(s * 1.3), handheld * 0.06 * Math.sin(s * 2.1 + 1), 0);
            at = at.add(handheld * (0.16 * Math.sin(s * 1.7 + 2) + 0.07 * Math.sin(s * 4.3)),
                    handheld * (0.12 * Math.sin(s * 1.1) + 0.05 * Math.sin(s * 5.1 + 1)), handheld * 0.14 * Math.sin(s * 1.5));
        }
        if (shake > 0) {
            double s = (camAge + partial) * 1.9;
            eye = eye.add(Math.sin(s * 1.7) * shake, Math.sin(s * 2.3 + 1) * shake, Math.sin(s * 1.3 + 2) * shake);
        }
        Vec3 d = at.subtract(eye);
        return new double[] {eye.x, eye.y, eye.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
                -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))), v[6]};
    }

    public static double fov(double old, float partial) {
        return camera() ? view(partial)[5] : old;
    }

    public static void clientTickStart(Minecraft mc) {
        if (recording) SERVER_GO.release();
        if (mc.player == null || mc.level == null) return;
        mc.getToasts().clear();
        noTutorial();
        camAge++;
        if (shake > 0) shake = Math.max(0, shake - 0.012);
        if (awaitType != null) {
            boolean here = --awaitLeft <= 0;
            for (var e : mc.level.entitiesForRendering()) here |= is(e, awaitType) && e.distanceToSqr(base) < awaitRadius * awaitRadius;
            if (here) awaitType = null;
        }
        if (readyLeft > 0) {
            readyLeft--;
            readyFor = drawn(mc) ? readyFor + 1 : 0;
            if (readyFor > 15 || readyLeft == 0) {
                LogUtils.getLogger().info("[film] world {}", readyFor > 15 ? "ready" : "NOT ready");
                readyLeft = 0;
            }
        }
        if (untilLeft > 0 && (--untilLeft == 0 || Duel.over)) untilLeft = 0;
        while (wait <= 0 && awaitType == null && readyLeft == 0 && untilLeft == 0) {
            if (LINES.isEmpty() && !load()) break;
            String[] w = LINES.poll();
            if (w == null) break;
            try {
                run(mc, w);
            } catch (Throwable e) {
                LogUtils.getLogger().error("[film] {} line {} failed", script, String.join(" ", w), e);
            }
            if (LINES.isEmpty()) finish();
        }
        if (wait > 0) wait--;
        act(mc);
        if (Duel.on) onServer(Duel::tick);
    }

    public static void clientTickEnd() {
        if (!recording) return;
        try {
            SERVER_DONE.tryAcquire(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void act(Minecraft mc) {
        var p = mc.player;
        if (human) play(mc);
        if (holdYaw != null) {
            p.setYRot(holdYaw);
            p.setYHeadRot(holdYaw);
            p.setXRot(holdPitch);
        }
        if (walkTo != null) {
            Vec3 d = walkTo.subtract(p.position()).multiply(1, 0, 1);
            if (d.length() < walkSpeed * 1.2) {
                walkTo = null;
                p.setDeltaMovement(0, p.getDeltaMovement().y, 0);
            } else {
                Vec3 v = d.normalize().scale(walkSpeed);
                p.setDeltaMovement(v.x, p.getDeltaMovement().y, v.z);
                float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
                p.setYRot(yaw);
                p.setYHeadRot(yaw);
                p.setYBodyRot(yaw);
                p.setXRot(0);
            }
        }
    }

    /** The hero is no beginner, so the tutorial panel stays off the screen. */
    private static void noTutorial() {
        try {
            var f = Class.forName("com.arcaneguilds.magic.client.ClientPayloads").getDeclaredField("state");
            f.setAccessible(true);
            var tag = (net.minecraft.nbt.CompoundTag) f.get(null);
            tag.remove("quest");
            tag.remove("quest_next");
        } catch (ReflectiveOperationException ignored) {
        }
    }

    /** Everything in view distance has arrived and is built. */
    private static boolean drawn(Minecraft mc) {
        int r = mc.options.getEffectiveRenderDistance() - 1;
        var at = mc.player.chunkPosition();
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++)
            if (x * x + z * z <= r * r && !mc.level.getChunkSource().hasChunk(at.x + x, at.z + z)) return false;
        return mc.levelRenderer.hasRenderedAllSections();
    }

    private static void play(Minecraft mc) {
        var p = mc.player;
        var o = mc.options;
        if (Duel.on && Duel.aim != null) {        // the mouse trails behind the boss instead of sticking to it
            keys = Duel.keys;
            aim = aim == null ? Duel.aim : aim.lerp(Duel.aim, 0.16);
        }
        var held = List.of(keys);
        o.keyUp.setDown(held.contains("w"));
        o.keyDown.setDown(held.contains("s"));
        o.keyLeft.setDown(held.contains("a"));
        o.keyRight.setDown(held.contains("d"));
        o.keyJump.setDown(held.contains("jump"));
        o.keyShift.setDown(held.contains("sneak"));
        o.keySprint.setDown(held.contains("sprint"));
        if (aimActor) {
            net.minecraft.world.entity.Entity best = null;
            for (var e : mc.level.entitiesForRendering())
                if (e instanceof net.minecraft.world.entity.Mob m && m.getBbHeight() > 3 && e.distanceTo(p) < 40
                        && (best == null || e.distanceTo(p) < best.distanceTo(p))) best = e;
            if (best != null) aim = best.position().add(0, best.getBbHeight() * 0.55, 0);
        }
        lookAge++;
        if (aim != null) {
            Vec3 d = aim.subtract(p.getEyePosition());
            yawTo = Math.toDegrees(Math.atan2(-d.x, d.z)) + aimOff;
            pitchTo = -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        }
        double t = lookTicks <= 0 ? 1 : Mth.clamp((double) lookAge / lookTicks, 0, 1);
        double ease = t * t * t * (10 - 15 * t + 6 * t * t);
        // a hand goes a few degrees too far, then comes back
        double after = Math.max(0, lookAge - lookTicks);
        double over = t < 1 ? 0.07 * Math.sin(Math.PI * t * 0.5) : 0.07 * Math.exp(-after / 3.0);
        double turn = Mth.wrapDegrees(yawTo - yawFrom);
        double c = lookAge + 40;
        double wob = 0.9 * Math.sin(c * 0.13) + 0.55 * Math.sin(c * 0.31 + 1.3) + 0.35 * Math.sin(c * 0.83 + 0.4);
        double nod = 0.6 * Math.sin(c * 0.11 + 2) + 0.35 * Math.sin(c * 0.37) + 0.25 * Math.sin(c * 0.71 + 1);
        p.setYRot((float) (yawFrom + turn * (ease + (Math.abs(turn) > 6 ? over : 0)) + wob));
        p.setXRot((float) Mth.clamp(pitchFrom + (pitchTo - pitchFrom) * ease + nod, -89, 89));
    }

    private static void turnTo(net.minecraft.world.entity.player.Player p, double yaw, double pitch, int ticks) {
        yawFrom = p.getYRot();
        pitchFrom = p.getXRot();
        yawTo = yaw;
        pitchTo = pitch;
        lookTicks = ticks;
        lookAge = 0;
        human = true;
        holdYaw = null;
        walkTo = null;
    }

    private static boolean load() {
        try (var list = Files.list(Path.of(DIR))) {
            var next = list.filter(f -> f.toString().endsWith(".film")).sorted().findFirst().orElse(null);
            if (next == null) return false;
            script = next.getFileName().toString();
            for (String line : Files.readAllLines(next)) {
                line = line.strip();
                if (!line.isEmpty() && !line.startsWith("#")) LINES.add(line.split("\\s+"));
            }
            Files.move(next, next.resolveSibling(script + ".running"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (java.io.IOException e) {
            return false;
        }
    }

    private static void finish() {
        try {
            Path run = Path.of(DIR, script + ".running");
            if (Files.exists(run)) Files.move(run, Path.of(DIR, script + ".done"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (java.io.IOException ignored) {
        }
    }

    private static double num(String s) {
        return Double.parseDouble(s);
    }

    /** Stage coordinates to world: x to the right, z ahead of the stage's facing. */
    private static Vec3 stage(double x, double y, double z) {
        double a = Math.toRadians(baseYaw);
        return base.add(-x * Math.cos(a) - z * Math.sin(a), y, -x * Math.sin(a) + z * Math.cos(a));
    }

    private static double[] pose(String[] w, int at) {
        Vec3 eye = stage(num(w[at]), num(w[at + 1]), num(w[at + 2]));
        Vec3 look = stage(num(w[at + 3]), num(w[at + 4]), num(w[at + 5]));
        if (follow) {
            eye = eye.subtract(base);
            look = look.subtract(base);
        }
        return new double[] {eye.x, eye.y, eye.z, look.x, look.y, look.z, num(w[at + 6])};
    }

    private static void run(Minecraft mc, String[] w) throws Exception {
        var p = mc.player;
        switch (w[0].toLowerCase(Locale.ROOT)) {
            case "wait" -> wait = Integer.parseInt(w[1]);
            case "cmd" -> {
                String c = String.join(" ", List.of(w).subList(1, w.length));
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("@\\{([-\\d.]+) ([-\\d.]+) ([-\\d.]+)}").matcher(c);
                String text = m.replaceAll(r -> {
                    Vec3 v = stage(num(r.group(1)), num(r.group(2)), num(r.group(3)));
                    return String.format(Locale.ROOT, "%.3f %.3f %.3f", v.x, v.y, v.z);
                });
                String line = text.replace("@yaw", String.format(Locale.ROOT, "%.1ff", baseYaw))
                        .replace("@back", String.format(Locale.ROOT, "%.1ff", Mth.wrapDegrees(baseYaw + 180)));
                onServer(sp -> sp.server.getCommands().performPrefixedCommand(
                        sp.createCommandSourceStack().withPermission(4).withSuppressedOutput(), line));
            }
            case "base" -> {
                base = new Vec3(num(w[1]), num(w[2]), num(w[3]));
                baseYaw = (float) num(w[4]);
            }
            case "place" -> {   // place x y z [yaw offset]: stand here
                Vec3 v = stage(num(w[1]), num(w[2]), num(w[3]));
                float yaw = Mth.wrapDegrees(baseYaw + (w.length > 4 ? (float) num(w[4]) : 0));
                walkTo = null;
                holdYaw = null;
                human = false;
                aim = null;
                aimActor = false;
                keys = new String[0];
                for (var k : List.of(mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight,
                        mc.options.keyJump, mc.options.keyShift, mc.options.keySprint)) k.setDown(false);
                onServer(sp -> sp.teleportTo(sp.serverLevel(), v.x, v.y, v.z, yaw, 0));
                p.setDeltaMovement(Vec3.ZERO);
            }
            case "face" -> {
                human = false;
                holdYaw = Mth.wrapDegrees(baseYaw + (float) num(w[1]));
                holdPitch = w.length > 2 ? (float) num(w[2]) : 0;
                p.setYBodyRot(holdYaw);
            }
            // ready [seconds]: wait until every chunk in view has loaded and been drawn
            case "ready" -> {
                readyLeft = 20 * (w.length > 1 ? Integer.parseInt(w[1]) : 90);
                readyFor = 0;
            }
            // keys w sprint jump ...: hold these keys (none: let go). look, aim, aimboss: move the mouse there in n ticks
            case "keys" -> {
                if (!human) turnTo(p, p.getYRot(), p.getXRot(), 0);
                keys = java.util.Arrays.copyOfRange(w, 1, w.length);
            }
            case "look" -> {
                aim = null;
                aimActor = false;
                turnTo(p, baseYaw + num(w[1]), num(w[2]), Integer.parseInt(w[3]));
            }
            case "aim" -> {
                aimActor = false;
                aim = stage(num(w[1]), num(w[2]), num(w[3]));
                turnTo(p, 0, 0, Integer.parseInt(w[4]));
            }
            case "aimboss" -> {
                aimActor = true;
                turnTo(p, p.getYRot(), p.getXRot(), Integer.parseInt(w[1]));
            }
            // view first|back|front: the game's own camera, with the HUD
            case "view" -> {
                camA = null;
                mc.options.hideGui = w.length > 2;
                mc.options.setCameraType(switch (w[1]) {
                    case "first" -> CameraType.FIRST_PERSON;
                    case "front" -> CameraType.THIRD_PERSON_FRONT;
                    default -> CameraType.THIRD_PERSON_BACK;
                });
            }
            // aimoff <degrees>: aim that far beside the target, so the player does not cover it
            case "aimoff" -> aimOff = num(w[1]);
            case "handheld" -> handheld = num(w[1]);
            // a real fight, see Duel: mage <school> <level> <prestige> <spells>, lord <x> <y> <z>, duel on|off|hold, until <ticks>
            case "mage" -> onServer(sp -> Duel.mage(sp, w[1], Integer.parseInt(w[2]), Integer.parseInt(w[3]), Integer.parseInt(w[4])));
            case "lord" -> {
                Vec3 at = stage(num(w[1]), num(w[2]), num(w[3]));
                onServer(sp -> {
                    try {
                        Duel.lord(sp, at);
                        Duel.freeze(true);
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                });
            }
            case "duel" -> {
                if (w[1].equals("on")) {
                    turnTo(p, p.getYRot(), p.getXRot(), 0);
                    aimActor = false;
                    Duel.over = false;
                    onServer(Duel::start);
                } else {
                    Duel.stop();
                    keys = new String[0];
                    aim = null;
                }
            }
            case "until" -> untilLeft = Integer.parseInt(w[1]);
            case "clearchat" -> {
                mc.gui.getChat().clearMessages(false);
                mc.gui.clear();
            }
            case "respawn" -> p.respawn();
            case "fight" -> onServer(sp -> actor(sp).ifPresent(m -> m.setTarget(sp)));
            case "ride" -> onServer(sp -> sp.serverLevel().getEntities(sp, sp.getBoundingBox().inflate(80), e -> is(e, w[1]))
                    .stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(sp))).ifPresent(e -> sp.startRiding(e, true)));
            case "free" -> holdYaw = null;
            case "walk" -> {
                holdYaw = null;
                walkTo = stage(num(w[1]), 0, num(w[2]));
                walkSpeed = num(w[3]);
                p.setSprinting(walkSpeed > 0.25);
            }
            case "stop" -> walkTo = null;
            case "jump" -> p.jumpFromGround();
            case "swing" -> p.swing(InteractionHand.MAIN_HAND);
            case "school" -> onServer(sp -> {
                var d = Casting.state(sp);
                d.setProgress(100, Long.MAX_VALUE, 5);
                var s = School.find(w[1]);
                if (s != null) d.rebind(s);
                d.regen(d.maxMana());
                ModNetwork.claim(sp);
                ModNetwork.sync(sp);
            });
            case "prep" -> onServer(sp -> {
                Casting.clear(sp);
                Casting.state(sp).regen(Casting.state(sp).maxMana());
                SpellPlaytest.prepare(sp, MagicKits.active().moves().get(w[1]));
            });
            case "cast" -> onServer(sp -> {
                Casting.state(sp).regen(Casting.state(sp).maxMana());
                SpellPlaytest.cast(sp, MagicKits.active().moves().get(w[1]));
            });
            case "power" -> onServer(sp -> {
                var d = Casting.state(sp);
                d.setLost(d.lost().withPowerUp(d.lost().equippedPowerup(), 0));
                com.arcaneguilds.magic.PowerUps.unlock(sp, w[1]);
                com.arcaneguilds.magic.PowerUps.equip(sp, w[1]);
                com.arcaneguilds.magic.PowerUps.toggle(sp);
            });
            case "poweroff" -> onServer(sp -> com.arcaneguilds.magic.PowerUps.stop(sp, false));
            case "teacher" -> onServer(sp -> com.arcaneguilds.magic.LostTeacher.LIVE.forEach(t -> t.benchState(Integer.parseInt(w[1]))));
            case "train" -> onServer(sp -> com.arcaneguilds.magic.LostTeacher.LIVE.forEach(t -> t.trainFx(sp)));
            // mobs: the nearest one plays an attack, or steps towards a stage spot
            case "mobswing" -> onServer(sp -> actor(sp).ifPresent(m -> m.swing(InteractionHand.MAIN_HAND, true)));
            case "mobleap" -> onServer(sp -> actor(sp).ifPresent(m -> {
                Vec3 to = stage(num(w[1]), 0, num(w[2])).subtract(m.position()).multiply(1, 0, 1);
                m.setDeltaMovement(to.normalize().scale(num(w[3])).add(0, num(w[4]), 0));
                m.hasImpulse = true;
            }));
            case "mobhurt" -> onServer(sp -> actor(sp).ifPresent(m -> sp.serverLevel().broadcastDamageEvent(m, sp.damageSources().generic())));
            case "ouch" -> onServer(sp -> sp.serverLevel().broadcastDamageEvent(sp, sp.damageSources().generic()));
            case "push" -> {
                Vec3 v = stage(num(w[1]), 0, num(w[2])).subtract(base);
                p.setDeltaMovement(v.x, num(w[3]), v.z);
            }
            // await <entity type> <radius>: hold the script until such an entity is that near the stage's middle
            case "await" -> {
                awaitType = w[1];
                awaitRadius = num(w[2]);
                awaitLeft = 20 * 260;
            }
            // track <entity type>: camf follows the nearest one instead of the player; track player: back again
            case "track" -> {
                tracked = null;
                if (!w[1].equals("player")) for (var e : mc.level.entitiesForRendering())
                    if (is(e, w[1]) && (tracked == null || e.distanceToSqr(base) < tracked.distanceToSqr(base))) tracked = e;
            }
            case "lie" -> p.setForcedPose(w[1].equals("on") ? net.minecraft.world.entity.Pose.SWIMMING : null);
            case "close" -> mc.setScreen(null);
            case "input" -> onServer(sp -> Casting.input(sp, w[1]));
            case "skin" -> {
                var image = NativeImage.read(Files.newInputStream(Path.of(w[1])));
                slim = w.length > 2 && w[2].equals("slim");
                skin = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "film_skin_" + System.nanoTime());
                mc.getTextureManager().register(skin, new DynamicTexture(image));
            }
            // cam <ticks> <eye> <look> <fov> [<eye> <look> <fov>]; camf is the same, moving along with the player
            case "cam", "camf", "caml" -> {
                follow = w[0].equalsIgnoreCase("camf");
                linear = !w[0].equalsIgnoreCase("cam");
                camTicks = Integer.parseInt(w[1]);
                camAge = 0;
                camA = pose(w, 2);
                camB = w.length > 9 ? pose(w, 9) : camA;
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case "camoff" -> camA = null;
            case "shake" -> shake = num(w[1]);
            case "gui" -> mc.options.hideGui = !w[1].equals("on");
            case "rec" -> start(mc, w[1]);
            case "cut" -> stop();
            case "snap" -> snap = w[1];
            case "log" -> LogUtils.getLogger().info("[film] {} at {}", String.join(" ", w), p.position());
            case "quit" -> {
                stop();
                mc.stop();
            }
            default -> LogUtils.getLogger().warn("[film] unknown command {}", w[0]);
        }
    }

    private static ProcessBuilder ffmpeg(Minecraft mc, String... out) {
        var t = mc.getMainRenderTarget();
        var args = new java.util.ArrayList<>(List.of("ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24",
                "-s", t.width + "x" + t.height, "-r", "" + FPS, "-i", "-", "-vf", "vflip"));
        args.addAll(List.of(out));
        return new ProcessBuilder(args).redirectError(ProcessBuilder.Redirect.INHERIT);
    }

    private static void start(Minecraft mc, String name) throws java.io.IOException {
        stop();
        Files.createDirectories(Path.of(DIR, "out"));
        encoder = ffmpeg(mc, "-c:v", "libx264", "-preset", "veryfast", "-crf", "14", "-pix_fmt", "yuv420p",
                Path.of(DIR, "out", name + ".mp4").toString()).start();
        pipe = Channels.newChannel(encoder.getOutputStream());
        frames = 0;
        SERVER_GO.drainPermits();
        SERVER_DONE.drainPermits();
        SERVER_GO.release();
        recording = true;
    }

    private static void stop() throws java.io.IOException {
        if (!recording) return;
        recording = false;
        SERVER_GO.release(4);
        pipe.close();
        try {
            encoder.waitFor(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        LogUtils.getLogger().info("[film] recorded {} frames", frames);
    }

    /** After each drawn frame. */
    public static void frame(Minecraft mc) {
        if (!recording && snap == null || mc.level == null) return;
        var t = mc.getMainRenderTarget();
        int size = t.width * t.height * 3;
        if (pixels == null || pixels.capacity() != size) pixels = BufferUtils.createByteBuffer(size);
        pixels.clear();
        t.bindRead();
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glReadPixels(0, 0, t.width, t.height, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, pixels);
        try {
            if (snap != null) {
                Files.createDirectories(Path.of(DIR, "out"));
                var one = ffmpeg(mc, "-frames:v", "1", "-q:v", "3", Path.of(DIR, "out", snap + ".jpg").toString()).start();
                snap = null;
                try (var out = Channels.newChannel(one.getOutputStream())) {
                    var copy = pixels.duplicate();
                    while (copy.hasRemaining()) out.write(copy);
                }
            }
            if (recording) {
                while (pixels.hasRemaining()) pipe.write(pixels);
                frames++;
            }
        } catch (java.io.IOException e) {
            LogUtils.getLogger().error("[film] could not write a frame", e);
            recording = false;
            SERVER_GO.release(4);
        }
    }

    private static boolean is(net.minecraft.world.entity.Entity e, String type) {
        return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals(type);
    }

    private static java.util.Optional<net.minecraft.world.entity.Mob> actor(ServerPlayer sp) {
        return sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(48),
                m -> m.getTags().contains("actor")).stream().min(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(sp)));
    }

    private static void onServer(java.util.function.Consumer<ServerPlayer> action) {
        var mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        var id = mc.player.getUUID();
        server.execute(() -> {
            var sp = server.getPlayerList().getPlayer(id);
            if (sp == null) return;
            try {
                action.accept(sp);
            } catch (Throwable e) {
                LogUtils.getLogger().error("[film] server action failed", e);
            }
        });
    }
}
