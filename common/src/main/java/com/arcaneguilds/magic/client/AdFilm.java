package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SpellPlaytest;
import com.arcaneguilds.magic.gear.FairyArmourItem;
import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.quest.BossFights;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.StoryBattles;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.function.Consumer;

/**
 * Films the server's advertisement videos from the development client. With {@code -Dfairycraft.film=<folder>} the
 * client opens the world {@code FC_FILM_WORLD}, then plays every script dropped into {@code <folder>/inbox}: it stages
 * real fights on the integrated server, flies the camera and records vertical video, with a list of every sound.
 * Never runs in a normal game.
 */
public final class AdFilm {
    private static final String DIR = System.getProperty("fairycraft.film", "");
    public static final boolean ENABLED = !DIR.isEmpty();
    private static final int W = Integer.getInteger("fairycraft.film.width", 1080), H = Integer.getInteger("fairycraft.film.height", 1920);
    private static final int FPS = 60;

    private static final Deque<String> script = new ArrayDeque<>();
    private static int wait, ticks;
    private static boolean opened, ready, answered;

    // the player
    private static int forward, jump;
    private static boolean god, aimLocked;
    private static float yaw, pitch;
    private static String aimAt = "";

    private AdFilm() {}

    public static void init() {
        if (!ENABLED) return;
        ClientTickEvent.CLIENT_POST.register(AdFilm::tick);
    }

    private static void log(String s) {
        com.mojang.logging.LogUtils.getLogger().info("[FairyCraft film] {}", s);
        try {
            Files.writeString(Path.of(DIR, "log.txt"), System.currentTimeMillis() + " " + s + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }

    private static void tick(Minecraft mc) {
        ticks++;
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof PauseScreen) mc.setScreen(null);
        if (!opened) {
            if (mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen) {
                opened = true;
                String world = System.getenv().getOrDefault("FC_FILM_WORLD", "hub");
                log("opening " + world);
                mc.createWorldOpenFlows().openWorld(world, () -> log("the world did not open"));
            }
            return;
        }
        if (mc.player == null || mc.level == null) {
            // This is a throwaway copy of the world: go on without a backup.
            if (mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen ask && !answered && (answered = true))
                ask.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.Button).map(c -> (net.minecraft.client.gui.components.Button) c)
                        .filter(b -> b.getMessage().equals(Component.translatable("selectWorld.backupJoinSkipButton"))).findFirst().ifPresent(b -> b.onPress());
            if (ticks % 200 == 0) log("waiting, screen " + (mc.screen == null ? "none" : mc.screen.getClass().getName() + " " + mc.screen.getTitle().getString()));
            return;
        }
        if (!ready) {
            ready = true;
            mc.getSoundManager().addListener((sound, events, range) -> heard(mc, sound.getSound().getPath().toString(), sound.getVolume(), sound.getPitch(),
                    sound.isRelative(), sound.getX(), sound.getY(), sound.getZ(), sound.getSource().getName(), range));
            log("ready in " + mc.level.dimension().location() + " at " + mc.player.position());
        }
        ClientPayloads.open = false;
        mc.getToasts().clear();
        if (mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.releaseMouse();
        steer(mc);
        if (god) server(p -> {
            var d = Casting.state(p);
            d.regen(d.maxMana());
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(20);
        });
        if (script.isEmpty() && wait <= 0) inbox();
        if (wait > 0 && --wait > 0) return;
        while (wait <= 0 && !script.isEmpty()) {
            String line = script.poll().trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            try {
                run(mc, line);
            } catch (Throwable e) {
                log("FAILED " + line + ": " + e);
            }
        }
    }

    private static void inbox() {
        try (var files = Files.list(Path.of(DIR, "inbox"))) {
            var next = files.filter(f -> f.toString().endsWith(".txt")).sorted().findFirst().orElse(null);
            if (next == null) return;
            script.addAll(Files.readAllLines(next));
            Files.createDirectories(Path.of(DIR, "done"));
            Files.move(next, Path.of(DIR, "done", next.getFileName().toString()), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            log("playing " + next.getFileName());
            String name = next.getFileName().toString();
            script.add("say finished " + name);
        } catch (IOException e) {
            log("inbox: " + e);
        }
    }

    private static void server(Consumer<ServerPlayer> what) {
        var s = Minecraft.getInstance().getSingleplayerServer();
        if (s == null) return;
        s.execute(() -> {
            var all = s.getPlayerList().getPlayers();
            if (all.isEmpty()) return;
            try {
                what.accept(all.getFirst());
            } catch (Throwable e) {
                log("server step failed: " + e);
            }
        });
    }

    private static void command(String text) {
        server(p -> p.server.getCommands().performPrefixedCommand(new net.minecraft.commands.CommandSourceStack(new CommandSource() {
            @Override public void sendSystemMessage(Component c) { log("  > " + c.getString()); }
            @Override public boolean acceptsSuccess() { return true; }
            @Override public boolean acceptsFailure() { return true; }
            @Override public boolean shouldInformAdmins() { return false; }
        }, p.position(), p.getRotationVector(), p.serverLevel(), 4, p.getGameProfile().getName(), p.getDisplayName(), p.server, p), text));
    }

    private static com.arcaneguilds.magic.kit.MoveDef move(String id) {
        var m = MagicKits.active().moves().get(id.contains(":") ? id : "arcaneguilds:" + id);
        if (m == null) log("no such move " + id);
        return m;
    }

    private static void boss(ServerPlayer p, Consumer<Mob> what) {
        for (var e : p.serverLevel().getAllEntities()) if (e instanceof Mob m && m.isAlive() && BossFights.fighting(m)) what.accept(m);
    }

    private static void run(Minecraft mc, String line) {
        String[] a = line.split("\\s+");
        String rest = line.length() > a[0].length() ? line.substring(a[0].length()).trim() : "";
        switch (a[0]) {
            case "say" -> log(rest);
            case "wait" -> wait = Integer.parseInt(a[1]);
            case "cmd" -> command(rest);
            case "hud" -> mc.options.hideGui = !a[1].equals("on");
            case "gui" -> { mc.options.guiScale().set(Integer.parseInt(a[1])); mc.resizeDisplay(); }
            case "dist" -> mc.options.renderDistance().set(Integer.parseInt(a[1]));
            case "god" -> {
                god = a[1].equals("on");
                server(p -> p.setInvulnerable(god));
            }
            case "school" -> server(p -> {
                Casting.clear(p);
                PowerUps.stop(p, false);
                var d = Casting.state(p);
                d.setProgress(100, Long.MAX_VALUE, 5);
                var s = School.find("arcaneguilds:" + a[1]);
                if (s == null) { log("no such school " + a[1]); return; }
                d.rebind(s);
                d.setProgress(100, Long.MAX_VALUE, 5);
                d.regen(d.maxMana());
                ModNetwork.claim(p);
                ModNetwork.sync(p);
            });
            case "prepare" -> { var m = move(a[1]); if (m != null) server(p -> SpellPlaytest.prepare(p, m)); }
            case "cast" -> { var m = move(a[1]); if (m != null) server(p -> SpellPlaytest.cast(p, m)); }
            case "pool" -> { var m = move(a[1]); if (m != null) server(p -> { SpellPlaytest.equipFocus(p, m); Casting.castPoolForTest(p, m); }); }
            case "input" -> server(p -> Casting.input(p, a[1], a.length > 2 ? a[2] : ""));
            case "clear" -> server(p -> { Casting.clear(p); PowerUps.stop(p, false); });
            case "power" -> server(p -> {
                String id = a[1].contains(":") ? a[1] : "arcaneguilds:" + a[1];
                var d = Casting.state(p);
                SpellPlaytest.readyFor(p, id);
                d.setLost(d.lost().withPowerUp(d.lost().equippedPowerup(), 0));
                log("power " + id + " unlock " + PowerUps.unlock(p, id) + " equip " + PowerUps.equip(p, id) + " on " + PowerUps.toggle(p));
            });
            case "item" -> server(p -> Casting.draw(p, a[1].contains(":") ? a[1] : "arcaneguilds:" + a[1]));
            case "wear" -> server(p -> {
                for (Slot slot : Slot.values()) {
                    GearSlots.ready(p).setItem(slot.ordinal(), FairyArmourItem.stack(slot, "arcaneguilds:" + a[1]));
                    if (!GearSlots.shown(p, slot)) GearSlots.toggleShown(p, slot);
                }
            });
            case "boss" -> server(p -> {
                var q = QuestCatalog.active().quest(a[1]);
                if (q == null) { log("no such quest " + a[1]); return; }
                StoryBattles.leave(p);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                for (var r : q.requires()) { var rq = QuestCatalog.active().quest(r); Quests.start(p, rq); Quests.forceComplete(p, rq); }
                Quests.start(p, q);
                Quests.forceComplete(p, q);
                log("boss " + a[1] + " slot " + com.arcaneguilds.quest.BossRematches.start(p, a[1], Integer.parseInt(a[2])));
            });
            case "leave" -> server(StoryBattles::leave);
            case "bossinfo" -> server(p -> boss(p, m -> log("boss " + m.getName().getString() + " at " + m.position() + " hp " + m.getHealth() + "/" + m.getMaxHealth() + " me " + p.position())));
            case "bosshp" -> server(p -> boss(p, m -> m.setHealth(m.getMaxHealth() * Float.parseFloat(a[1]))));
            case "bossai" -> server(p -> boss(p, m -> m.setNoAi(!a[1].equals("on"))));
            // stands the boss this far in front of the player, facing them
            case "bossfront" -> server(p -> boss(p, m -> {
                double d = Double.parseDouble(a[1]), r = Math.toRadians(yaw);
                m.teleportTo(p.getX() - Math.sin(r) * d, p.getY(), p.getZ() + Math.cos(r) * d);
                m.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
            }));
            case "face" -> { yaw = Float.parseFloat(a[1]); pitch = Float.parseFloat(a[2]); aimAt = ""; aimLocked = true; }
            case "aim" -> { aimAt = a[1]; aimLocked = true; }
            case "free" -> { aimLocked = false; aimAt = ""; }
            case "walk" -> forward = Integer.parseInt(a[1]);
            case "jump" -> jump = Integer.parseInt(a[1]);
            case "sneak" -> mc.options.keyShift.setDown(a[1].equals("on"));
            case "sprint" -> mc.options.keySprint.setDown(a[1].equals("on"));
            case "swing" -> mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            case "attack" -> server(p -> boss(p, p::attack));
            case "screen" -> {
                if (a[1].equals("off")) mc.setScreen(null);
                else if (a[1].equals("menu")) mc.setScreen(new PlayerMenuScreen());
            }
            case "entrance" -> EntranceFx.play(mc.player.getId(), a[1], mc.player.position(), mc.player.getYRot());
            case "names" -> CastFx.callouts(a[1].equals("on"));
            case "numbers" -> CastFx.damageNumbers(a[1].equals("on"));
            case "shader" -> shader(a[1].equals("on"));
            case "cam" -> view(a);
            case "fly" -> fly(a);
            case "camoff" -> shots.clear();
            case "rec" -> Recorder.start(a[1]);
            case "stop" -> Recorder.stop();
            case "still" -> still = a[1];
            case "where" -> log("me " + mc.player.position() + " yaw " + mc.player.getYRot() + " in " + mc.level.dimension().location() + " fps " + mc.getFps());
            case "quit" -> { Recorder.stop(); mc.stop(); }
            default -> log("unknown step " + line);
        }
    }

    private static void shader(boolean on) {
        try {
            var iris = Class.forName("net.irisshaders.iris.Iris");
            var config = iris.getMethod("getIrisConfig").invoke(null);
            config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, on);
            config.getClass().getMethod("save").invoke(config);
            iris.getMethod("reload").invoke(null);
            log("shaders " + on);
        } catch (Throwable e) {
            log("shaders: " + e + " " + e.getCause());
        }
    }

    private static void steer(Minecraft mc) {
        var p = mc.player;
        if (aimLocked) {
            if (!aimAt.isEmpty()) {
                var target = focus(mc, aimAt, 1);
                if (target != null) {
                    var d = target.subtract(p.getEyePosition());
                    yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
                    pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
                }
            }
            p.setYRot(p.getYRot() + Mth.wrapDegrees(yaw - p.getYRot()) * .5f);
            p.setXRot(p.getXRot() + (pitch - p.getXRot()) * .5f);
        }
        mc.options.keyUp.setDown(forward > 0);
        mc.options.keyJump.setDown(jump > 0);
        if (forward > 0) forward--;
        if (jump > 0) jump--;
        if (!shots.isEmpty() && mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    // ---- the camera ------------------------------------------------------------------------------------------------

    /** Circles {@code target}: turn (degrees off the player's facing at the start), distance and height, eased from one to the other. */
    private record Shot(String target, double seconds, double[] from, double[] to, double base) {}

    private static final List<Shot> shots = new ArrayList<>();
    private static long shotStart;
    private static Vec3 smooth;
    private static long smoothAt;
    private static double fov = 70, duel = Double.NaN, near = 1;
    private static long duelAt, nearAt;

    /** {@code cam <target> <ticks> turn dist height fov up  turn dist height fov up}; "+" as a last word queues it after the one before. */
    private static void view(String[] a) {
        boolean add = a[a.length - 1].equals("+");
        double[] n = Arrays.stream(a, 3, add ? a.length - 1 : a.length).mapToDouble(Double::parseDouble).toArray();
        double[] from = Arrays.copyOfRange(n, 0, 5), to = n.length >= 10 ? Arrays.copyOfRange(n, 5, 10) : from;
        if (!add) {
            shots.clear();
            shotStart = System.nanoTime();
            smooth = null;
            duel = Double.NaN;
            near = 1;
        }
        shots.add(new Shot(a[1], Integer.parseInt(a[2]) / 20.0, from, to, aimLocked ? yaw : Minecraft.getInstance().player.getYRot()));
    }

/** {@code fly <ticks> x y z lookX lookY lookZ fov  x y z lookX lookY lookZ fov}: a camera on its own, even paced; "+" queues it. */
private static void fly(String[] a) {
    boolean add = a[a.length - 1].equals("+");
    double[] n = Arrays.stream(a, 2, add ? a.length - 1 : a.length).mapToDouble(Double::parseDouble).toArray();
    double[] from = Arrays.copyOfRange(n, 0, 7), to = n.length >= 14 ? Arrays.copyOfRange(n, 7, 14) : from;
    if (!add) {
        shots.clear();
        shotStart = System.nanoTime();
    }
    shots.add(new Shot("fly", Integer.parseInt(a[1]) / 20.0, from, to, 0));
}

private static Vec3 focus(Minecraft mc, String target, float partial) {
        if (target.contains(",")) {
            var n = Arrays.stream(target.split(",")).mapToDouble(Double::parseDouble).toArray();
            return new Vec3(n[0], n[1], n[2]);
        }
        Vec3 me = mc.player.getPosition(partial).add(0, 1, 0);
        if (target.equals("me")) return me;
        LivingEntity foe = null;
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof Mob m && m.isAlive() && (foe == null || m.getMaxHealth() > foe.getMaxHealth()
                    || m.getMaxHealth() == foe.getMaxHealth() && m.distanceToSqr(mc.player) < foe.distanceToSqr(mc.player)) && m.distanceTo(mc.player) < 60) foe = m;
        if (foe == null) return me;
        Vec3 at = foe.getPosition(partial).add(0, foe.getBbHeight() * .55, 0);
        return target.equals("mid") ? me.lerp(at, .5) : target.equals("duel") ? me.lerp(at, .3) : at;
    }

    /** From the camera mixin: where to look from this frame, or null to leave the game's own camera. */
    public static double[] camera(float partial) {
        if (!ENABLED || shots.isEmpty()) return null;
        var mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        double t = (System.nanoTime() - shotStart) / 1e9;
        int i = 0;
        while (i < shots.size() - 1 && t > shots.get(i).seconds()) t -= shots.get(i++).seconds();
        var s = shots.get(i);
        double u = Mth.clamp(t / Math.max(.01, s.seconds()), 0, 1);
if (s.target().equals("fly")) {
    double[] v = new double[7];
    for (int k = 0; k < 7; k++) v[k] = s.from()[k] + (s.to()[k] - s.from()[k]) * u;
    fov = v[6];
    return aimed(new Vec3(v[0], v[1], v[2]), new Vec3(v[3] - v[0], v[4] - v[1], v[5] - v[2]));
}
u = u * u * (3 - 2 * u);
double[] v = new double[5];
for (int k = 0; k < 5; k++) v[k] = s.from()[k] + (s.to()[k] - s.from()[k]) * u;
        Vec3 f = focus(mc, s.target(), partial);
        long now = System.nanoTime();
        if (smooth == null || smooth.distanceToSqr(f) > 400) smooth = f;
        else smooth = smooth.lerp(f, 1 - Math.exp(-(now - smoothAt) / 1e9 * 9));
        smoothAt = now;
double base = s.base();
if (s.target().equals("duel")) {    // behind the player, looking past them at the foe
    Vec3 foe = focus(mc, "boss", partial), me = focus(mc, "me", partial);
    double want = foe.distanceToSqr(me) < 1 ? duel : Math.toDegrees(Math.atan2(-(foe.x - me.x), foe.z - me.z));
    duel = Double.isNaN(duel) ? want : duel + Mth.wrapDegrees(want - duel) * (1 - Math.exp(-(now - duelAt) / 1e9 * 3.5));
    duelAt = now;
    base = duel;
}
double r = Math.toRadians(base + 180 + v[0]);
Vec3 at = smooth.add(-Math.sin(r) * v[1], v[2], Math.cos(r) * v[1]);
// a wall in between: come in front of it
var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(smooth, at, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
double share = hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? 1 : Math.max(.65, hit.getLocation().distanceTo(smooth) / at.distanceTo(smooth) - .06);
near = share < near ? share : near + (share - near) * (1 - Math.exp(-(now - nearAt) / 1e9 * 2));
nearAt = now;
at = smooth.lerp(at, near);
        Vec3 look = smooth.add(0, v[4], 0).subtract(at);
        fov = v[3];
        return aimed(at, look);
    }

    private static double[] aimed(Vec3 at, Vec3 look) {
        return new double[] {at.x, at.y, at.z, Math.toDegrees(Math.atan2(-look.x, look.z)), -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)))};
    }

    /** The field of view while the director's camera runs, or 0. */
    public static double fov() {
        return ENABLED && !shots.isEmpty() ? fov : 0;
    }

    // ---- recording ---------------------------------------------------------------------------------------------------

    private static String still;

    /** At the end of every drawn frame. */
    public static void frame() {
        if (!ENABLED) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var window = mc.getWindow();
        if (window.getWidth() != W || window.getHeight() != H) {
            window.setWidth(W);
            window.setHeight(H);
            mc.resizeDisplay();
            return;
        }
        if (still != null) {
            String name = still;
            still = null;
            try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                Files.createDirectories(Path.of(DIR, "stills"));
                image.writeToFile(Path.of(DIR, "stills", name + ".png"));
            } catch (IOException e) {
                log("still: " + e);
            }
        }
        Recorder.frame(mc);
    }

    private static void heard(Minecraft mc, String file, float volume, float pitch, boolean relative, double x, double y, double z, String source, float range) {
        Camera cam = mc.gameRenderer.getMainCamera();
        double d = relative ? 0 : cam.getPosition().distanceTo(new Vec3(x, y, z));
        double pan = 0;
        if (!relative && d > .5) pan = new Vec3(x, y, z).subtract(cam.getPosition()).normalize().dot(new Vec3(cam.getLeftVector())) * -1;
        Recorder.sound(String.format(Locale.ROOT, "%s\t%.3f\t%.3f\t%.2f\t%.1f\t%.2f\t%s", file, volume, pitch, d, range, pan, source));
    }

    private static final class Recorder {
        private record Frame(ByteBuffer data, int times) {}

        private static final Frame END = new Frame(null, 0);
        private static ArrayBlockingQueue<Frame> out;
        private static ArrayBlockingQueue<ByteBuffer> free;
        private static final int[] pbo = new int[3];
        private static final long[] due = new long[3];
        private static int at, late;
        private static long start, written;
        private static volatile boolean on;
        private static String name;
        private static final StringBuilder sounds = new StringBuilder();

        static void sound(String line) {
            if (on) sounds.append(String.format(Locale.ROOT, "%.3f\t%s\n", (System.nanoTime() - start) / 1e9, line));
        }

        static void start(String clip) {
            stop();
            name = clip;
            out = new ArrayBlockingQueue<>(24);
            free = new ArrayBlockingQueue<>(26);
            for (int i = 0; i < 26; i++) free.add(ByteBuffer.allocateDirect(W * H * 4));
            sounds.setLength(0);
            Arrays.fill(due, -1);
            at = late = 0;
            written = 0;
            var queue = out;
            var pool = free;
            var thread = new Thread(() -> write(clip, queue, pool), "film-" + clip);
            thread.start();
            start = System.nanoTime();
            on = true;
            log("rec " + clip);
        }

        static void stop() {
            if (!on) return;
            on = false;
            try {
                out.put(END);
                Files.writeString(Path.of(DIR, "clips", name + ".sounds.tsv"), sounds.toString());
            } catch (IOException | InterruptedException e) {
                log("stop: " + e);
            }
            log("cut " + name + ", " + written + " frames, " + late + " dropped, fps " + Minecraft.getInstance().getFps());
        }

        private static void write(String clip, ArrayBlockingQueue<Frame> queue, ArrayBlockingQueue<ByteBuffer> pool) {
            try {
                Files.createDirectories(Path.of(DIR, "clips"));
                var process = new ProcessBuilder(System.getProperty("fairycraft.film.ffmpeg"), "-hide_banner", "-loglevel", "error", "-y",
                        "-f", "rawvideo", "-pix_fmt", "bgra", "-s", W + "x" + H, "-r", "" + FPS, "-i", "-", "-vf", "vflip",
                        "-c:v", "h264_nvenc", "-preset", "p4", "-rc", "vbr", "-cq", "16", "-b:v", "0", "-pix_fmt", "yuv420p", Path.of(DIR, "clips", clip + ".mp4").toString())
                        .redirectErrorStream(true).redirectOutput(Path.of(DIR, "clips", clip + ".log").toFile()).start();
                try (WritableByteChannel to = Channels.newChannel(process.getOutputStream())) {
                    for (Frame f = queue.take(); f != END; f = queue.take()) {
                        for (int i = 0; i < f.times(); i++) {
                            f.data().rewind();
                            while (f.data().hasRemaining()) to.write(f.data());
                        }
                        pool.add(f.data());
                    }
                }
                log("saved " + clip + " (" + process.waitFor() + ")");
            } catch (IOException | InterruptedException e) {
                log("writing " + clip + ": " + e);
            }
        }

        static void frame(Minecraft mc) {
            if (!on) return;
            RenderSystem.assertOnRenderThread();
            long now = (System.nanoTime() - start) * FPS / 1_000_000_000L;
            int prev = (at + pbo.length - 1) % pbo.length;
            if (due[prev] == now) return;
            if (pbo[0] == 0) for (int i = 0; i < pbo.length; i++) {
                pbo[i] = GL15.glGenBuffers();
                GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, pbo[i]);
                GL15.glBufferData(GL21.GL_PIXEL_PACK_BUFFER, (long) W * H * 4, GL15.GL_STREAM_READ);
            }
            GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, pbo[at]);
            if (due[at] >= 0) {
                ByteBuffer to = free.poll();
                if (to == null) late++;
                else {
                    ByteBuffer from = GL15.glMapBuffer(GL21.GL_PIXEL_PACK_BUFFER, GL15.GL_READ_ONLY);
                    if (from != null) {
                        to.clear();
                        to.put(from);
                        GL15.glUnmapBuffer(GL21.GL_PIXEL_PACK_BUFFER);
                    }
                    int times = (int) Math.max(1, due[at] + 1 - written);
                    written += times;
                    if (!out.offer(new Frame(to, times))) { late++; free.add(to); written -= times; }
                }
            }
            int old = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, mc.getMainRenderTarget().frameBufferId);
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 4);
            GL11.glPixelStorei(GL11.GL_PACK_ROW_LENGTH, 0);
            GL11.glReadPixels(0, 0, W, H, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, 0L);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, old);
            GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
            due[at] = now;
            at = (at + 1) % pbo.length;
        }
    }
}
