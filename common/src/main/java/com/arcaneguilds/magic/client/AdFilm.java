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
    /** Drawn this many times larger, then shrunk: smooth edges instead of jagged ones. */
    private static final int SHARP = Integer.getInteger("fairycraft.film.sharp", 2);

    private static final Deque<String> script = new ArrayDeque<>();
    private static int wait, ticks;
    private static boolean opened, ready, answered;

    // the player
    private static int forward, jump;
    private static boolean god, aimLocked;
    private static float yaw, pitch;
    private static String aimAt = "";
    /** Played by a person: held keys, and a hand on the mouse that overshoots a little and never sits quite still. */
    private static boolean hand;
    private static java.util.Set<String> keys = java.util.Set.of();
    private static float turning, nodding;
    /** Nobody but the hero and the one tagged {@code foe} or {@code film}: passers-by walk into the picture and draw the boss away. */
    private static volatile boolean empty;
    private static double handheld, shake, shakeAt;

    private AdFilm() {}

    public static void init() {
        if (!ENABLED) return;
        ClientTickEvent.CLIENT_POST.register(AdFilm::tick);
        dev.architectury.event.events.common.EntityEvent.ADD.register((e, level) -> empty && !level.isClientSide() && e instanceof com.arcaneguilds.quest.Townsperson && !e.getTags().contains("folk")
                ? dev.architectury.event.EventResult.interruptFalse() : dev.architectury.event.EventResult.pass());
        dev.architectury.event.events.common.TickEvent.SERVER_POST.register(server -> {
            tickRival(server);
            if (alone) for (var p : server.getPlayerList().getPlayers())
                if (com.arcaneguilds.magic.SpiritCompanions.wantsOut(p)) com.arcaneguilds.magic.SpiritCompanions.toggle(p);
            if (stamina) for (var p : server.getPlayerList().getPlayers()) {    // forms burn mana: neither may drop out in the middle of a shot
                Casting.state(p).regen(Casting.state(p).maxMana());
                p.setHealth(p.getMaxHealth());
            }
            if (empty && server.getTickCount() % 3 == 0) for (var p : server.getPlayerList().getPlayers())
                for (var m : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(110), m -> m.tickCount > 20 && !m.getTags().contains("foe") && !m.getTags().contains("film") && !m.getTags().contains("folk"))) m.discard();
        });
    }

    private static void log(String s) {
        com.mojang.logging.LogUtils.getLogger().info("[FairyCraft film] {}", s);
        try {
            Files.writeString(Path.of(DIR, "log.txt"), System.currentTimeMillis() + " " + s + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }

    // ---- the film's clock ----------------------------------------------------------------------------------------------

    /** How many times slower than life a take is played while it is recorded: slow motion then has real frames to show. */
    private static final int SLOW = Integer.getInteger("fairycraft.film.slow", 4);
    /** Pictures for every second of game time: a wide 4K take keeps 120, which the computer can write without dropping any. */
    private static final int RATE = Integer.getInteger("fairycraft.film.rate", FPS * SLOW);
    private static double clock;
    private static long clockAt;

    /** Seconds of game time: runs slower when the game does ({@code /tick rate}), so camera, sounds and world stay together. */
    private static double clock() {
        long now = System.nanoTime();
        var level = Minecraft.getInstance().level;
        double speed = level == null ? 1 : Math.min(1, level.tickRateManager().tickrate() / 20.0);
        if (clockAt != 0) clock += (now - clockAt) / 1e9 * speed;
        clockAt = now;
        return clock;
    }

    /** For models that sway by the wall clock: the same milliseconds in a normal game, the film's clock while filming. */
    public static long millis() {
        return ENABLED ? 1_000_000L + (long) (clock() * 1000) : System.currentTimeMillis();
    }

    /** Shader packs move water and leaves by the wall clock too: keep them on the film's. */
    private static void shaderClock() {
        try {
            if (shaderTimer == null) {
                shaderTimer = Class.forName("net.irisshaders.iris.uniforms.SystemTimeUniforms").getField("TIMER").get(null);
                shaderTime = shaderTimer.getClass().getDeclaredField("frameTimeCounter");
                shaderTime.setAccessible(true);
            }
            if (shaderTime != null) shaderTime.setFloat(shaderTimer, (float) (clock() % 3600));
        } catch (Throwable e) {
            if (shaderTimer == null) shaderTimer = e;
            shaderTime = null;
        }
    }

    private static Object shaderTimer;
    private static java.lang.reflect.Field shaderTime;

    // ---- waiting for the world -------------------------------------------------------------------------------------------

    private static final int LOOKS = 24;
    private static int look = -1, calm, lookFrames;
    private static long lookSince, settleSince;
    private static String take;
    /** False while filming without names: also hides the labels on a boss's parts. */
    static boolean labels = true;
    /** How bright the flash on a struck foe is while filming: a big foe's fills a phone screen with white. */
    static float flashes = 1;

    /** Freezes the game and looks all round from the start, middle and end of the camera's path, until every part of the world is drawn. */
    private static void settle() {
        command("tick freeze");
        look = 0;
        calm = lookFrames = 0;
        lookSince = settleSince = System.nanoTime();
    }

    private static void settling(Minecraft mc) {
        long now = System.nanoTime();
        lookFrames++;
        calm = drawn(mc) ? calm + 1 : 0;
        boolean late = now - lookSince > 30_000_000_000L;
        if (calm < 4 && !late) return;
        if (late) log("  look " + look + " still loading, " + missing(mc) + " chunks missing");
        calm = 0;
        lookSince = now;
        if (++look < LOOKS) return;
        look = -1;
        smooth = null;
        duel = Double.NaN;
        near = 1;
        shotStart = clock();
        command("tick unfreeze");
        log("  world drawn in " + (now - settleSince) / 1_000_000 + " ms");
    }

    private static boolean drawn(Minecraft mc) {
        return mc.levelRenderer.hasRenderedAllSections() && missing(mc) == 0;
    }

    private static int missing(Minecraft mc) {
        int r = mc.options.getEffectiveRenderDistance() - 1, none = 0;
        var at = mc.player.chunkPosition();
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++)
            if (x * x + z * z < r * r && !mc.level.getChunkSource().hasChunk(at.x + x, at.z + z)) none++;
        return none;
    }

    // ---- a smooth sunrise ------------------------------------------------------------------------------------------------

    private static long sunFrom, sunTo;
    private static double sunStart, sunSeconds;

    private static void sun(Minecraft mc) {
        if (sunSeconds > 0) mc.level.setDayTime(sunFrom + Math.round((sunTo - sunFrom) * Mth.clamp((clock() - sunStart) / sunSeconds, 0, 1)));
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
        if (look >= 0 || take != null) return;
        if (take == null && !script.isEmpty() && new java.io.File(DIR, "skip").delete()) {    // drop the rest of this script
            script.clear();
            wait = 0;
            look = -1;
            log("skipped the rest");
        }
        if (script.isEmpty() && wait <= 0) inbox();
        if (wait > 0 && --wait > 0) return;
        while (wait <= 0 && look < 0 && take == null && !script.isEmpty()) {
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

    private static final String[] FOLK = {"townsfolk", "town_baker", "town_farmer", "town_fisher", "town_florist", "town_grandmother", "town_guest", "town_merchant", "town_miner", "town_smith", "town_student", "village_elder",
            "festival_red", "festival_blue", "festival_green", "festival_plum", "festival_red", "festival_blue", "festival_green", "festival_plum"};

    /** The town keeps these to itself. */
    private static void town(Entity who, String what, Class<?> kind, Object value) {
        try {
            var m = com.arcaneguilds.quest.Townsperson.class.getDeclaredMethod(what, kind);
            m.setAccessible(true);
            m.invoke(who, value);
        } catch (ReflectiveOperationException e) {
            log("folk: " + e);
        }
    }

    private static Entity tagged(ServerPlayer p, String tag) {
        for (Entity e : p.serverLevel().getAllEntities()) if (e.getTags().contains(tag)) return e;
        return null;
    }

    private static void put(net.minecraft.nbt.CompoundTag t, String name, Vec3 v) {
        t.putDouble(name + "x", v.x);
        t.putDouble(name + "y", v.y);
        t.putDouble(name + "z", v.z);
    }

    private static void server(Consumer<ServerPlayer> what) {
        var s = Minecraft.getInstance().getSingleplayerServer();
        if (s == null) return;
        boolean second = forRival;
        s.execute(() -> {
            var all = s.getPlayerList().getPlayers();
            if (all.isEmpty() || second && rival == null) return;
            try {
                what.accept(second ? rival : all.getFirst());
            } catch (Throwable e) {
                log("server step failed: " + e);
            }
        });
    }

    // ---- the second fighter: a real player on this world whom the script plays, so forms and spells are the game's own ----

    private static volatile ServerPlayer rival;
    private static io.netty.channel.embedded.EmbeddedChannel rivalLine;
    private static boolean forRival;
    /** Where the rival glides to: from and to position, ticks in all and ticks done. */
    private static Vec3 rivalFrom, rivalTo;
    private static int rivalTicks, rivalDone;
    private static volatile boolean rivalLooks = true, stamina, alone;

    /** {@code rival <default skin 0 to 17> <x> <y> <z>}, or {@code rival off}. */
    private static void rival(ServerPlayer p, String[] a) {
        if (rival != null) {
            Casting.clear(rival);
            p.server.getPlayerList().remove(rival);
            rival = null;
        }
        if (a[1].equals("off")) return;
        java.util.UUID id;
        int n = 0;
        do id = java.util.UUID.nameUUIDFromBytes(("fairycraft-film-rival-" + n++).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        while (Math.floorMod(id.hashCode(), 18) != Integer.parseInt(a[1]));
        var profile = new com.mojang.authlib.GameProfile(id, "Rival" + a[1]);
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false);
        var all = new net.minecraft.server.level.ClientInformation("en_us", 12, net.minecraft.world.entity.player.ChatVisiblity.FULL, true, 127, net.minecraft.world.entity.HumanoidArm.RIGHT, false, false);
        var r = new ServerPlayer(p.server, p.serverLevel(), profile, all);
        var line = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        rivalLine = new io.netty.channel.embedded.EmbeddedChannel(line);
        p.server.getPlayerList().placeNewPlayer(line, r, cookie);
        try {    // a real client answers the version check with its own build; the rival runs this very one
            var hello = com.arcaneguilds.core.network.Handshake.class.getDeclaredMethod("received", ServerPlayer.class, com.arcaneguilds.core.network.BuildCheck.Build.class);
            hello.setAccessible(true);
            hello.invoke(null, r, com.arcaneguilds.core.network.Handshake.local());
        } catch (ReflectiveOperationException e) {
            log("rival: no answer to the version check, " + e);
        }
        r.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        r.teleportTo(p.serverLevel(), Double.parseDouble(a[2]), Double.parseDouble(a[3]), Double.parseDouble(a[4]), p.getYRot() + 180, 0);
        r.setNoGravity(true);
        r.addTag("rival");
        rivalTicks = 0;
        rival = r;
        log("rival " + r.getGameProfile().getName() + " at " + r.position());
    }

    /** Nobody sits behind the rival's connection, so the film ticks it, turns it to the hero and moves it along. */
    private static void tickRival(net.minecraft.server.MinecraftServer server) {
        var r = rival;
        if (r == null || server.getPlayerList().getPlayers().isEmpty()) return;
        var p = server.getPlayerList().getPlayers().getFirst();
        Vec3 at = r.position();
        if (rivalDone < rivalTicks) at = rivalFrom.lerp(rivalTo, ++rivalDone / (double) rivalTicks);
        float turn = r.getYRot(), nod = r.getXRot();
        if (rivalLooks) {
            var d = p.getEyePosition().subtract(at.add(0, r.getEyeHeight(), 0));
            turn = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            nod = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        }
        r.absMoveTo(at.x, at.y, at.z, turn, nod);
        r.setYHeadRot(turn);
        r.setYBodyRot(turn);
        r.setDeltaMovement(Vec3.ZERO);
        r.doTick();
        r.serverLevel().getChunkSource().move(r);
        if (rivalLine != null)
            for (Object m; (m = rivalLine.readOutbound()) != null; ) io.netty.util.ReferenceCountUtil.release(m);
    }

    private static net.minecraft.client.player.AbstractClientPlayer rivalSeen(Minecraft mc) {
        for (var p : mc.level.players()) if (p != mc.player && p.getGameProfile().getName().startsWith("Rival")) return p;
        return null;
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
        for (var e : p.serverLevel().getAllEntities()) if (e instanceof Mob m && m.isAlive() && (BossFights.fighting(m) || m == com.arcaneguilds.quest.WildLords.foe() || m instanceof com.arcaneguilds.magic.LostTeacher)) what.accept(m);
    }

    private static void run(Minecraft mc, String line) {
        String[] a = line.split("\\s+");
        String rest = line.length() > a[0].length() ? line.substring(a[0].length()).trim() : "";
        switch (a[0]) {
            case "say" -> log(rest);
            case "rival" -> server(p -> rival(p, a));
            // r <command>: the same step, done by the rival
            case "r" -> {
                forRival = true;
                try { run(mc, rest); } finally { forRival = false; }
            }
            case "rgo" -> server(p -> {    // rgo <x> <y> <z> <ticks>
                if (rival == null) return;
                rivalFrom = rival.position();
                rivalTo = new Vec3(Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]));
                rivalDone = 0;
                rivalTicks = Integer.parseInt(a[4]);
            });
            case "stamina" -> stamina = a[1].equals("on");
            // spirits off: drawing a celestial key calls its spirit out, right in front of the camera; send it home at once
            case "spirits" -> alone = a[1].equals("off");
            case "rlook" -> rivalLooks = a[1].equals("on");
            case "rlie" -> server(p -> { if (rival != null) lie(rival, a[1].equals("on")); });
            case "rswing" -> server(p -> { if (rival != null) rival.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); });
            // flinch <me|rival>: a blow that shows, without the damage of one
            case "flinch" -> server(p -> {
                var hit = a[1].equals("me") ? p : rival;
                if (hit == null) return;
                hit.setHealth(hit.getMaxHealth());
                hit.invulnerableTime = 0;
                p.serverLevel().broadcastDamageEvent(hit, p.damageSources().magic());
            });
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
                if (PowerUps.active(p)) PowerUps.toggle(p);    // still on from the last take: start afresh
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
            // lord <land> <x> <y> <z>: the giant of that land, with its own attacks
            case "lord" -> server(p -> log("lord " + a[1] + " " + com.arcaneguilds.quest.WildLords.call(p, a[1].equals("any") ? "" : a[1],
                    net.minecraft.core.BlockPos.containing(Double.parseDouble(a[2]), Double.parseDouble(a[3]), Double.parseDouble(a[4])))));
            // hurt <share of its health>: a real hit, so it flinches; it never dies from this
            case "hurt" -> server(p -> boss(p, m -> {
                m.invulnerableTime = 0;
                m.hurt(p.damageSources().playerAttack(p), .01f);
                m.setHealth(Math.max(1, m.getHealth() - m.getMaxHealth() * Float.parseFloat(a[1])));
            }));
            case "slay" -> server(p -> boss(p, m -> { m.setHealth(.01f); m.invulnerableTime = 0; m.hurt(p.damageSources().playerAttack(p), 1000); }));
            // foecast <spell> <phase> <ticks> <size>: the boss shows a spell, aimed at the player
            case "foecast" -> server(p -> boss(p, m -> com.arcaneguilds.quest.BossSpells.broadcast(p.serverLevel(), m, a[1].contains(":") ? a[1] : "arcaneguilds:" + a[1], a[2],
                    a[2].equals("impact") ? p.position() : m.getEyePosition(), a[2].equals("impact") ? p.position() : p.getEyePosition(), Integer.parseInt(a[3]), Double.parseDouble(a[4]))));
            case "leave" -> server(p -> { StoryBattles.leave(p); com.arcaneguilds.quest.WildLords.stop(); });
            case "bossinfo" -> server(p -> boss(p, m -> log("boss " + m.getName().getString() + " at " + m.position() + " hp " + m.getHealth() + "/" + m.getMaxHealth() + " me " + p.position())));
            case "bosshp" -> server(p -> boss(p, m -> m.setHealth(m.getMaxHealth() * Float.parseFloat(a[1]))));
            case "bossai" -> server(p -> boss(p, m -> {
                m.setNoAi(!a[1].equals("on"));
                m.setTarget(a[1].equals("on") ? p : null);    // a still boss that remembers its target keeps casting
            }));
            // stands the boss this far in front of the player, facing them
            case "bossfront" -> server(p -> boss(p, m -> {
                double d = Double.parseDouble(a[1]), r = Math.toRadians(yaw);
                m.teleportTo(p.getX() - Math.sin(r) * d, p.getY(), p.getZ() + Math.cos(r) * d);
                m.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
            }));
            case "face" -> { yaw = Float.parseFloat(a[1]); pitch = Float.parseFloat(a[2]); aimAt = ""; aimLocked = true; }
            case "aim" -> { aimAt = a[1]; aimLocked = true; }
            case "free" -> { aimLocked = false; aimAt = ""; }
            case "hand" -> { hand = a[1].equals("on"); turning = nodding = 0; if (!hand) {
                keys = java.util.Set.of();
                // let go of what is held: a key left down walks the hero out of every shot that follows
                for (var k : List.of(mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyShift, mc.options.keySprint)) k.setDown(false);
            } }
            case "keys" -> { keys = java.util.Set.of(Arrays.copyOfRange(a, 1, a.length)); hand = true; }
            case "look" -> { yaw += Float.parseFloat(a[1]); pitch += Float.parseFloat(a[2]); aimAt = ""; aimLocked = true; }
            case "handheld" -> handheld = Double.parseDouble(a[1]);
            case "shake" -> { shake = Double.parseDouble(a[1]); shakeAt = clock(); }
            case "walk" -> forward = Integer.parseInt(a[1]);
            case "jump" -> jump = Integer.parseInt(a[1]);
            // teacher <0 asleep | 1 awake | 2 duelling>: how the Lost Magic teacher in view holds itself
            case "teacher" -> { for (Entity e : mc.level.entitiesForRendering()) if (e instanceof com.arcaneguilds.magic.LostTeacher t) {
                t.benchState(Integer.parseInt(a[1]));
                t.yBodyRot = t.yBodyRotO = t.yHeadRot = t.yHeadRotO = t.getYRot();
            } }
            // lie on|off: flat on the ground, knocked out
            case "lie" -> lie(mc.player, a[1].equals("on"));
            case "sneak" -> mc.options.keyShift.setDown(a[1].equals("on"));
            case "sprint" -> mc.options.keySprint.setDown(a[1].equals("on"));
            case "swing" -> mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            case "use" -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
            case "attack" -> server(p -> boss(p, p::attack));
            case "screen" -> {
                if (a[1].equals("off")) mc.setScreen(null);
                else if (a[1].equals("menu")) mc.setScreen(new PlayerMenuScreen());
            }
            case "entrance" -> EntranceFx.play(mc.player.getId(), a[1], mc.player.position(), mc.player.getYRot());
            case "exceed" -> server(p -> {
                var d = Casting.state(p);
                d.setLost(d.lost().withHideExceed(a[1].equals("off")));
                com.arcaneguilds.core.network.ModNetwork.sync(p);
                com.arcaneguilds.core.network.ModNetwork.broadcastRank(p, false);
            });
            // catlook <wish> [wish...]: the player's Exceed dressed as on the My Look page (tint_coat=8, outfit=waistcoat)
            case "catlook" -> server(p -> { for (int i = 1; i < a.length; i++) log("look " + a[i] + " " + com.arcaneguilds.magic.cosmetic.ExceedLooks.set(p, a[i])); });
            // down <tag> on|off: everybody with this tag lies on the ground (a slept-in pose needs a bed; a plain one does not)
            case "down" -> server(p -> { for (Entity e : p.serverLevel().getAllEntities()) if (e.getTags().contains(a[1]))
                e.setPose(a[2].equals("on") ? net.minecraft.world.entity.Pose.SLEEPING : net.minecraft.world.entity.Pose.STANDING); });
            case "empty" -> empty = a[1].equals("on");
            // folk <x> <y, or top> <z> <yaw> <mood> [look]: somebody of the town who stays where they are put; mood <mood>: all of them at once
            case "folk" -> server(p -> {
                var f = com.arcaneguilds.core.registry.ModRegistry.TOWNSPERSON.get().create(p.serverLevel());
                double x = Double.parseDouble(a[1]), z = Double.parseDouble(a[3]);
                f.moveTo(x, a[2].equals("top") ? p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z)) : Double.parseDouble(a[2]), z, Float.parseFloat(a[4]), 0);
                f.yBodyRot = f.yHeadRot = f.getYRot();
                f.setNoAi(true);
                f.addTag("folk");
                town(f, "setLook", String.class, a.length > 6 ? a[6] : FOLK[p.getRandom().nextInt(FOLK.length)]);
                town(f, "setMood", com.arcaneguilds.quest.Townsperson.Mood.class, com.arcaneguilds.quest.Townsperson.Mood.valueOf(a[5]));
                p.serverLevel().addFreshEntity(f);
            });
            // travel / carry on|off: the way a school moves (a Titan grows), and an Exceed that takes its mage up
            case "travel" -> server(p -> {
                com.arcaneguilds.magic.TravelModes.clear(p);
                if (a[1].equals("on")) log("travel " + com.arcaneguilds.magic.TravelModes.use(p, Casting.state(p)));
            });
            case "carry" -> server(p -> {
                com.arcaneguilds.magic.Exceeds.clear(p);
                if (a[1].equals("on")) log("carry " + com.arcaneguilds.magic.Exceeds.use(p, Casting.state(p)));
            });
            // demon <kind> <x> <y> <z> <yaw> <scale> <tag>: a keeper of the Dark Cube, or its King (5), standing still
            case "demon" -> server(p -> {
                var d = com.arcaneguilds.core.registry.ModRegistry.GATE_DEMON.get().create(p.serverLevel());
                try {
                    var setup = d.getClass().getDeclaredMethod("setup", int.class, net.minecraft.core.BlockPos.class, int.class);
                    setup.setAccessible(true);
                    setup.invoke(d, Integer.parseInt(a[1]), net.minecraft.core.BlockPos.containing(Double.parseDouble(a[2]), Double.parseDouble(a[3]), Double.parseDouble(a[4])), 1);
                } catch (ReflectiveOperationException e) { log("demon: " + e); }
                d.moveTo(Double.parseDouble(a[2]), Double.parseDouble(a[3]), Double.parseDouble(a[4]), Float.parseFloat(a[5]), 0);
                d.setYHeadRot(Float.parseFloat(a[5]));
                d.setYBodyRot(Float.parseFloat(a[5]));
                d.setNoAi(true);
                d.setCustomNameVisible(false);
                d.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(Double.parseDouble(a[6]));
                d.addTag("foe");
                d.addTag(a[7]);
                p.serverLevel().addFreshEntity(d);
            });
            // double <x> <y> <z> <yaw>: the player's Edolas counterpart, standing still
            case "double" -> server(p -> {
                var c = com.arcaneguilds.world.edolas.counterpart.CounterpartRegistry.COUNTERPART.get().create(p.serverLevel());
                c.moveTo(Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]), Float.parseFloat(a[4]), 0);
                c.setOwner(p.getUUID(), "");
                c.setCustomNameVisible(false);
                c.setNoAi(true);
                c.setYHeadRot(Float.parseFloat(a[4]));
                c.setYBodyRot(Float.parseFloat(a[4]));
                c.addTag("foe");
                c.addTag("double");
                p.serverLevel().addFreshEntity(c);
            });
            // npc <tag> <spell> <phase> <ticks> <size> [tag it aims at]: a tagged mob shows a spell, aimed at the player if nobody is named
            case "npc" -> server(p -> {
                Entity who = tagged(p, a[1]), at = a.length > 6 ? tagged(p, a[6]) : p;
                if (!(who instanceof Mob m) || at == null) { log("npc: nobody is " + a[1]); return; }
                boolean hit = a[3].equals("impact");
                if (a[3].equals("release")) m.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                com.arcaneguilds.quest.BossSpells.broadcast(p.serverLevel(), m, a[2].contains(":") ? a[2] : "arcaneguilds:" + a[2], a[3],
                        hit ? at.position() : m.getEyePosition(), hit ? at.position() : at.getEyePosition(), Integer.parseInt(a[4]), Double.parseDouble(a[5]));
            });
            // unison <shape> <school> <school> <radius> <tint> <tint> <ally's tag> <foe's tag>: the spell two mages cast together
            case "unison" -> server(p -> {
                Entity ally = tagged(p, a[7]), foe = tagged(p, a[8]);
                if (ally == null || foe == null) { log("unison: somebody is missing"); return; }
                var t = new net.minecraft.nbt.CompoundTag();
                t.putString("shape", a[1]);
                t.putString("school_a", "arcaneguilds:" + a[2]);
                t.putString("school_b", "arcaneguilds:" + a[3]);
                t.putDouble("radius", Double.parseDouble(a[4]));
                t.putInt("tint_a", Integer.parseInt(a[5], 16));
                t.putInt("tint_b", Integer.parseInt(a[6], 16));
                put(t, "a", p.position());
                put(t, "b", ally.position());
                put(t, "from", p.position().lerp(ally.position(), .5).add(0, 1.2, 0));
                put(t, "to", foe.position().add(0, foe.getBbHeight() * .4, 0));
                mc.execute(() -> UnisonFx.receive(t));
            });
            case "mood" -> server(p -> { for (Entity e : p.serverLevel().getAllEntities()) if (e.getTags().contains("folk"))
                town(e, "setMood", com.arcaneguilds.quest.Townsperson.Mood.class, com.arcaneguilds.quest.Townsperson.Mood.valueOf(a[1])); });
            case "names" -> {
                labels = a[1].equals("on");
                CastFx.callouts(labels);
            }
            case "flashes" -> flashes = Float.parseFloat(a[1]);
            case "numbers" -> CastFx.damageNumbers(a[1].equals("on"));
            case "shader" -> shader(a[1].equals("on"), a.length > 2 ? a[2] : null);
            case "cam" -> view(a);
            case "fly" -> fly(a);
            case "camoff" -> shots.clear();
            case "rec" -> {
                take = a[1];
                command("tick rate " + 20.0 / SLOW);
            }
            case "stop" -> {
                Recorder.stop();
                sunSeconds = 0;
                command("tick rate 20");
            }
            case "sun" -> {
                sunFrom = Long.parseLong(a[1]);
                sunTo = Long.parseLong(a[2]);
                sunSeconds = Integer.parseInt(a[3]) / 20.0;
                sunStart = clock();
            }
            case "still" -> still = a[1];
            case "where" -> log("me " + mc.player.position() + " yaw " + mc.player.getYRot() + " in " + mc.level.dimension().location() + " fps " + mc.getFps());
            case "quit" -> { Recorder.stop(); mc.stop(); }
            default -> log("unknown step " + line);
        }
    }

    /** The game stands a player up again every tick; NeoForge's forced pose is the way round it. */
    private static void lie(net.minecraft.world.entity.player.Player p, boolean on) {
        try {
            net.minecraft.world.entity.player.Player.class.getMethod("setForcedPose", net.minecraft.world.entity.Pose.class).invoke(p, on ? net.minecraft.world.entity.Pose.SLEEPING : null);
        } catch (ReflectiveOperationException e) {
            log("lie: " + e);
        }
    }

    private static void shader(boolean on, String pack) {
        try {
            var iris = Class.forName("net.irisshaders.iris.Iris");
            var config = iris.getMethod("getIrisConfig").invoke(null);
            config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, on);
            if (pack != null) config.getClass().getMethod("setShaderPackName", String.class).invoke(config, pack);
            config.getClass().getMethod("save").invoke(config);
            iris.getMethod("reload").invoke(null);
            log("shaders " + on + (pack == null ? "" : " " + pack));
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
            if (hand) {
                double c = ticks;
                float wantYaw = yaw + (float) (.9 * Math.sin(c * .13) + .55 * Math.sin(c * .31 + 1.3) + .35 * Math.sin(c * .83 + .4));
                float wantPitch = pitch + (float) (.6 * Math.sin(c * .11 + 2) + .35 * Math.sin(c * .37) + .25 * Math.sin(c * .71 + 1));
                turning = turning * .42f + Mth.wrapDegrees(wantYaw - p.getYRot()) * .34f;
                nodding = nodding * .42f + (wantPitch - p.getXRot()) * .34f;
                p.setYRot(p.getYRot() + turning);
                p.setXRot(Mth.clamp(p.getXRot() + nodding, -89, 89));
            } else {
                p.setYRot(p.getYRot() + Mth.wrapDegrees(yaw - p.getYRot()) * .5f);
                p.setXRot(p.getXRot() + (pitch - p.getXRot()) * .5f);
            }
        }
        boolean held = look >= 0 || take != null;
        mc.options.keyUp.setDown((forward > 0 || keys.contains("w")) && !held);
        mc.options.keyJump.setDown(jump > 0 || keys.contains("jump") && !held);
        if (hand) {
            mc.options.keyDown.setDown(keys.contains("s") && !held);
            mc.options.keyLeft.setDown(keys.contains("a") && !held);
            mc.options.keyRight.setDown(keys.contains("d") && !held);
            mc.options.keyShift.setDown(keys.contains("sneak"));
            mc.options.keySprint.setDown(keys.contains("sprint"));
        }
        if (forward > 0 && !held) forward--;
        if (jump > 0) jump--;
        if (!shots.isEmpty() && mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    // ---- the camera ------------------------------------------------------------------------------------------------

    /** Circles {@code target}: turn (degrees off the player's facing at the start), distance and height, eased from one to the other. */
    private record Shot(String target, double seconds, double[] from, double[] to, double base) {}

    private static final List<Shot> shots = new ArrayList<>();
    private static double shotStart;
    private static Vec3 smooth;
    private static double smoothAt;
    private static double fov = 70, duel = Double.NaN, near = 1;
    private static double duelAt, nearAt;

    /** {@code cam <target> <ticks> turn dist height fov up  turn dist height fov up}; "+" as a last word queues it after the one before. */
    private static void view(String[] a) {
        boolean add = a[a.length - 1].equals("+");
        double[] n = Arrays.stream(a, 3, add ? a.length - 1 : a.length).mapToDouble(Double::parseDouble).toArray();
        double[] from = Arrays.copyOfRange(n, 0, 5), to = n.length >= 10 ? Arrays.copyOfRange(n, 5, 10) : from;
        if (!add) {
            shots.clear();
            shotStart = clock();
            smooth = null;
            duel = Double.NaN;
            near = 1;
        }
        shots.add(new Shot(a[1], Integer.parseInt(a[2]) / 20.0, from, to, aimLocked ? yaw : Minecraft.getInstance().player.getYRot()));
        if (!add) settle();
    }

/** {@code fly <ticks> x y z lookX lookY lookZ fov  x y z lookX lookY lookZ fov}: a camera on its own, even paced; "+" queues it. */
private static void fly(String[] a) {
    boolean add = a[a.length - 1].equals("+");
    double[] n = Arrays.stream(a, 2, add ? a.length - 1 : a.length).mapToDouble(Double::parseDouble).toArray();
    double[] from = Arrays.copyOfRange(n, 0, 7), to = n.length >= 14 ? Arrays.copyOfRange(n, 7, 14) : from;
    if (!add) {
        shots.clear();
        shotStart = clock();
    }
    shots.add(new Shot("fly", Integer.parseInt(a[1]) / 20.0, from, to, 0));
    if (!add) settle();
}

private static Vec3 focus(Minecraft mc, String target, float partial) {
        if (target.contains(",")) {
            var n = Arrays.stream(target.split(",")).mapToDouble(Double::parseDouble).toArray();
            return new Vec3(n[0], n[1], n[2]);
        }
        Vec3 me = mc.player.getPosition(partial).add(0, 1, 0);
        if (target.equals("me")) return me;
        if (target.equals("rival") || target.equals("both")) {
            var r = rivalSeen(mc);
            if (r == null) return me;
            Vec3 there = r.getPosition(partial).add(0, 1, 0);
            return target.equals("both") ? me.lerp(there, .5) : there;
        }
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
        sun(mc);
        if (look < 0) return path(mc, partial, clock() - shotStart);
        double all = shots.stream().mapToDouble(Shot::seconds).sum();
        smooth = null;
        duel = Double.NaN;
        near = 1;
        double[] at = path(mc, partial, all * (look / 8) / 2);
        fov = 100;
        if (at != null && look % 8 != 0) {
            at[3] += look % 8 * 45;
            at[4] = 10;
        }
        return at;
    }

    private static double[] path(Minecraft mc, float partial, double t) {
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
        double now = clock();
        if (smooth == null || smooth.distanceToSqr(f) > 400) smooth = f;
        else smooth = smooth.lerp(f, 1 - Math.exp(-(now - smoothAt) * 9));
        smoothAt = now;
double base = s.base();
if (s.target().equals("duel")) {    // behind the player, looking past them at the foe
    Vec3 foe = focus(mc, "boss", partial), me = focus(mc, "me", partial);
    double want = foe.distanceToSqr(me) < 1 ? duel : Math.toDegrees(Math.atan2(-(foe.x - me.x), foe.z - me.z));
    duel = Double.isNaN(duel) ? want : duel + Mth.wrapDegrees(want - duel) * (1 - Math.exp(-(now - duelAt) * 3.5));
    duelAt = now;
    if (!Double.isNaN(duel)) base = duel;    // no foe yet: a camera at nowhere would hang the game
}
double r = Math.toRadians(base + 180 + v[0]);
Vec3 at = smooth.add(-Math.sin(r) * v[1], v[2], Math.cos(r) * v[1]);
// a wall in between: come in front of it
var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(smooth, at, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
double share = hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? 1 : Math.max(.65, hit.getLocation().distanceTo(smooth) / at.distanceTo(smooth) - .06);
near = share < near ? share : near + (share - near) * (1 - Math.exp(-(now - nearAt) * 2));
nearAt = now;
at = smooth.lerp(at, near);
        Vec3 look = smooth.add(0, v[4], 0).subtract(at);
        fov = v[3];
        return aimed(at, look);
    }

    private static double[] aimed(Vec3 at, Vec3 look) {
        double c = clock(), big = shake * Math.exp(-Math.max(0, c - shakeAt) * 6);
        if (handheld > 0 || big > .002) {
            double d = look.length();
            at = at.add(handheld * .07 * Math.sin(c * 2.9), handheld * .045 * Math.sin(c * 4.6 + 1), 0)
                    .add(Math.sin(c * 71) * big, Math.sin(c * 87 + 1) * big, Math.sin(c * 59 + 2) * big);
            look = look.add(d * handheld * .012 * (Math.sin(c * 3.7 + 2) + .4 * Math.sin(c * 9.4)), d * handheld * .009 * (Math.sin(c * 2.4) + .4 * Math.sin(c * 11.2 + 1)),
                    d * handheld * .010 * Math.sin(c * 3.3)).add(Math.sin(c * 83 + 1) * big, Math.sin(c * 67) * big, 0);
        }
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
        if (window.getWidth() != W * SHARP || window.getHeight() != H * SHARP) {
            window.setWidth(W * SHARP);
            window.setHeight(H * SHARP);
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
        shaderClock();
        if (look >= 0) settling(mc);
        else if (take != null && mc.level.tickRateManager().tickrate() < 20.0 / SLOW + .01) {
            Recorder.start(take);
            take = null;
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
        private static int at, late, small;
        private static long written;
        private static double start;
        private static int bare, longest;
        private static volatile boolean on;
        private static Thread writer;
        private static String name;
        private static final StringBuilder sounds = new StringBuilder();

        static void sound(String line) {
            if (on) sounds.append(String.format(Locale.ROOT, "%.3f\t%s\n", clock() - start, line));
        }

        static void start(String clip) {
            stop();
            name = clip;
            try {
                if (writer != null) writer.join();
            } catch (InterruptedException e) {
                log("start: " + e);
            }
            int many = W * H > 4_000_000 ? 48 : 26;
            out = new ArrayBlockingQueue<>(many);
            if (free == null) {
                free = new ArrayBlockingQueue<>(many);
                for (int i = 0; i < many; i++) free.add(ByteBuffer.allocateDirect(W * H * 4));
            }
            sounds.setLength(0);
            Arrays.fill(due, -1);
            at = late = 0;
            written = 0;
            var queue = out;
            var pool = free;
            var thread = new Thread(() -> write(clip, queue, pool), "film-" + clip);
            writer = thread;
            thread.start();
            start = clock();
            bare = longest = 0;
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
            log("cut " + name + ", " + written + " frames, " + late + " dropped, longest hold " + longest + ", world unfinished in " + bare + ", fps " + Minecraft.getInstance().getFps());
        }

        private static void write(String clip, ArrayBlockingQueue<Frame> queue, ArrayBlockingQueue<ByteBuffer> pool) {
            // a local connection: a pipe to another program is nine times slower, too slow for 4K pictures
            try (var door = java.nio.channels.ServerSocketChannel.open().bind(new java.net.InetSocketAddress("127.0.0.1", 0))) {
                Files.createDirectories(Path.of(DIR, "clips"));
                String from = "tcp://127.0.0.1:" + ((java.net.InetSocketAddress) door.getLocalAddress()).getPort() + "?recv_buffer_size=8388608";
                var process = new ProcessBuilder(System.getProperty("fairycraft.film.ffmpeg"), "-hide_banner", "-loglevel", "error", "-y",
                        "-f", "rawvideo", "-pix_fmt", "bgr0", "-s", W + "x" + H, "-r", "" + RATE, "-i", from, "-vf", "vflip",
                        "-c:v", "h264_nvenc", "-preset", "p4", "-profile:v", "high", "-rc", "vbr", "-cq", "14", "-b:v", "0", Path.of(DIR, "clips", clip + ".mp4").toString())
                        .redirectErrorStream(true).redirectOutput(Path.of(DIR, "clips", clip + ".log").toFile()).start();
                try (WritableByteChannel to = door.accept().setOption(java.net.StandardSocketOptions.SO_SNDBUF, 1 << 23)) {
                    for (Frame f = queue.take(); f != END; f = queue.take()) {
                        for (int i = 0; i < f.times(); i++) {
                            for (int part = 0, all = f.data().capacity(); part < all; ) {
                                f.data().limit(Math.min(all, part + (1 << 22))).position(part);
                                part += to.write(f.data());
                            }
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
            long now = (long) ((clock() - start) * RATE);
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
                    longest = Math.max(longest, times);
                    if (!drawn(mc)) bare++;
                    if (!out.offer(new Frame(to, times))) { late++; free.add(to); written -= times; }
                }
            }
            int old = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
            int source = mc.getMainRenderTarget().frameBufferId;
            if (SHARP > 1) {
                if (small == 0) {
                    small = GL30.glGenFramebuffers();
                    int picture = GL30.glGenRenderbuffers();
                    GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, picture);
                    GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL11.GL_RGBA8, W, H);
                    GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, 0);
                    GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, small);
                    GL30.glFramebufferRenderbuffer(GL30.GL_READ_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL30.GL_RENDERBUFFER, picture);
                }
                int drawing = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
                boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
                GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source);
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, small);
                GL30.glBlitFramebuffer(0, 0, W * SHARP, H * SHARP, 0, 0, W, H, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawing);
                if (scissor) GL11.glEnable(GL11.GL_SCISSOR_TEST);
                source = small;
            }
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source);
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
