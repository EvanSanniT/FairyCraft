package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.kit.MoveDef;
import dev.architectury.event.events.client.ClientTickEvent;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Unattended look-dev bench for CI: with {@code -Dfairycraft.autobench=true} (the {@code
 * runBenchClient} Gradle task) the client makes a flat creative world, captures the bench scenes
 * from fixed cameras into {@code screenshots/fairycraft-bench/auto/}, writes {@code DONE} and quits.
 * It never runs in a normal game.
 */
final class AutoBench {
    static final boolean ENABLED = Boolean.getBoolean("fairycraft.autobench");
    /**
     * Spirit World S1.2b and Tartaros: only views of the two dimensions (sky, builds, each Cube floor) and the
     * Spirit sky's frame cost. Set {@code -Dfairycraft.benchRealms=true} or the environment variable
     * {@code FAIRYCRAFT_BENCH_REALMS=1}.
     */
    static final boolean REALMS_ONLY = Boolean.getBoolean("fairycraft.benchRealms")
            || "1".equals(System.getenv("FAIRYCRAFT_BENCH_REALMS"));
    /** name, dimension, x, y, z, yaw, pitch */
    private static final String[][] REALM_SHOTS = {
            {"spirit-arrival-north", "spirit_world", "0.5", "101", "6.5", "180", "-8"},
            {"spirit-up", "spirit_world", "0.5", "101", "0.5", "0", "-89"},
            {"spirit-sky-east", "spirit_world", "0.5", "101", "0.5", "-90", "-30"},
            {"spirit-sky-south", "spirit_world", "0.5", "101", "0.5", "0", "-35"},
            {"spirit-plaza-wide", "spirit_world", "34.5", "118", "30.5", "135", "18"},
            {"spirit-hall-front", "spirit_world", "22.5", "112", "-48.5", "140", "10"},
            {"spirit-hall-inside", "spirit_world", "0.5", "102", "-80.5", "180", "-4"},
            {"spirit-throne", "spirit_world", "0.5", "106", "-96.5", "180", "-12"},
            {"spirit-isle-ring", "spirit_world", "0.5", "140", "20.5", "0", "16"},
            {"spirit-isle-aries", "spirit_world", "74.5", "113", "24.5", "-90", "14"},
            {"spirit-isle-leo", "spirit_world", "-42.5", "126", "65.5", "90", "18"},
            {"spirit-isle-scorpio", "spirit_world", "-48.5", "112", "-65.5", "90", "12"},
            {"spirit-isle-aquarius", "spirit_world", "48.5", "118", "-65.5", "-90", "14"},
            {"spirit-isle-host", "spirit_world", "24.5", "113", "90.5", "0", "6"},
            {"spirit-garden-bridge", "spirit_world", "-16.5", "112", "36.5", "-30", "12"},
            {"spirit-garden-wide", "spirit_world", "34.5", "124", "118.5", "35", "26"},
            {"spirit-garden-terrace", "spirit_world", "2.5", "103", "136.5", "-35", "6"},
            {"spirit-garden-beds", "spirit_world", "-2.5", "104", "134.5", "45", "16"},
            // detail pass: every host, in rows and close up (lined up by the staff command)
            {"spirit-hosts-1", "spirit_world", "0.5", "102.2", "14.5", "180", "8", "execute in arcaneguilds:spirit_world positioned 0.5 102.2 14.5 rotated 180 0 run spiritworld hosts lineup 0 5 9"},
            {"spirit-hosts-2", "spirit_world", "0.5", "102.2", "14.5", "180", "8", "execute in arcaneguilds:spirit_world positioned 0.5 102.2 14.5 rotated 180 0 run spiritworld hosts lineup 5 5 9"},
            {"spirit-hosts-3", "spirit_world", "0.5", "102.2", "14.5", "180", "8", "execute in arcaneguilds:spirit_world positioned 0.5 102.2 14.5 rotated 180 0 run spiritworld hosts lineup 10 4 9"},
            {"spirit-host-ram", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 0 1 3"},
            {"spirit-host-bull", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 1 1 3"},
            {"spirit-host-twins", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 2 1 3"},
            {"spirit-host-crab", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 3 1 3"},
            {"spirit-host-lion", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 4 1 3"},
            {"spirit-host-maiden", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 5 1 3"},
            {"spirit-host-scales", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 6 1 3"},
            {"spirit-host-scorpion", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 7 1 3"},
            {"spirit-host-archer", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 8 1 3"},
            {"spirit-host-seagoat", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 9 1 3"},
            {"spirit-host-waterbearer", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 10 1 3"},
            {"spirit-host-fishes", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 11 1 3"},
            {"spirit-host-gardener", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 12 1 3"},
            {"spirit-host-steward", "spirit_world", "0.5", "100.9", "9.5", "180", "-9", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 13 1 3"},
            {"spirit-host-scorpion-back", "spirit_world", "3.6", "101.4", "3.0", "42", "0", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 7 1 3"},
            {"spirit-host-archer-back", "spirit_world", "3.6", "101.4", "3.0", "42", "0", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 8 1 3"},
            {"spirit-host-seagoat-back", "spirit_world", "3.6", "101.4", "3.0", "42", "0", "execute in arcaneguilds:spirit_world positioned 0.5 101.4 9.5 rotated 180 0 run spiritworld hosts lineup 9 1 3"},
            // S1.8: the Celestial Gate block in the plaza's ring
            {"spirit-gate-block", "spirit_world", "1.6", "101.3", "-5.6", "160", "22", "spiritworld rebuild"},
            {"spirit-gate-ring", "spirit_world", "4.5", "103", "-1.5", "160", "-8"},
            {"tartaros-ledge", "tartaros", "0.5", "103", "6.5", "180", "-12"},
            {"tartaros-cube-wide", "tartaros", "52.5", "135", "18.5", "150", "8"},
            // T1.8: party copy 1 of the Cube, built by the staff command at the tp
            {"tartaros-run-copy", "tartaros", "1076.5", "135", "18.5", "150", "8", "tartaros runs prepare"},
            {"tartaros-gate-hall", "tartaros", "0.5", "102", "-45.5", "180", "-5"},
            {"tartaros-rebirth-hall", "tartaros", "10.5", "111", "-50.5", "150", "-6"},
            {"tartaros-nine-gates", "tartaros", "0.5", "120", "-43.5", "180", "-6"},
            {"tartaros-shades-room", "tartaros", "10.5", "132", "-60.5", "130", "-8"},
            {"tartaros-throne", "tartaros", "0.5", "143", "-55.5", "180", "-8"},
            {"tartaros-crown", "tartaros", "20.5", "160", "-45.5", "135", "-14"},
            {"tartaros-cloud-rebirth", "tartaros", "8.5", "111", "-60.5", "180", "-4"},
            {"tartaros-cloud-crown", "tartaros", "0.5", "159", "-58.5", "180", "-6"},
            // T1.4: each keeper on its dais (the 8th field runs at the tp, the 9th 20 ticks before the capture)
            {"tartaros-boss-bomb", "tartaros", "-17.5", "122", "-79.8", "180", "14", "tartaros boss 1", "tartaros boss 1 curse 1"},
            {"tartaros-boss-storm", "tartaros", "0.5", "122", "-79.8", "180", "14", "tartaros boss 2", "tartaros boss 2 curse 2"},
            {"tartaros-boss-winged", "tartaros", "17.5", "122", "-79.8", "180", "8", "tartaros boss 3", "tartaros boss 3 curse 2"},
            {"tartaros-boss-soul", "tartaros", "-17.5", "122", "-62.8", "180", "14", "tartaros boss 4", "tartaros boss 4 curse 1"},
            {"tartaros-boss-arms", "tartaros", "17.5", "122", "-62.8", "180", "14", "tartaros boss 5", "tartaros boss 5 curse 1"},
            {"tartaros-boss-frost", "tartaros", "-17.5", "122", "-46.3", "180", "14", "tartaros boss 6", "tartaros boss 6 curse 1"},
            {"tartaros-boss-thorn", "tartaros", "0.5", "122", "-46.3", "180", "14", "tartaros boss 7", "tartaros boss 7 curse 2"},
            {"tartaros-boss-plague", "tartaros", "17.5", "122", "-46.3", "180", "14", "tartaros boss 8", "tartaros boss 8 curse 1"},
            {"tartaros-boss-necro", "tartaros", "0.5", "122", "-63.3", "180", "14", "tartaros boss 9", "tartaros boss 9 curse 3"},
            {"tartaros-boss-king", "tartaros", "0.5", "159.5", "-61.5", "180", "6", "tartaros boss king", "tartaros boss king curse 3"},
            {"tartaros-demon-bomb", "tartaros", "-17.5", "122", "-79.8", "180", "14", "tartaros boss 1"},
            {"tartaros-demon-storm", "tartaros", "0.5", "122", "-79.8", "180", "14", "tartaros boss 2"},
            {"tartaros-demon-winged", "tartaros", "17.5", "122", "-79.8", "180", "8", "tartaros boss 3"},
            {"tartaros-demon-soul", "tartaros", "-17.5", "122", "-62.8", "180", "14", "tartaros boss 4"},
            {"tartaros-demon-arms", "tartaros", "17.5", "122", "-62.8", "180", "14", "tartaros boss 5"},
            {"tartaros-demon-frost", "tartaros", "-17.5", "122", "-46.3", "180", "14", "tartaros boss 6"},
            {"tartaros-demon-thorn", "tartaros", "0.5", "122", "-46.3", "180", "14", "tartaros boss 7"},
            {"tartaros-demon-plague", "tartaros", "17.5", "122", "-46.3", "180", "14", "tartaros boss 8"},
            {"tartaros-demon-necro", "tartaros", "0.5", "122", "-63.3", "180", "14", "tartaros boss 9"},
            {"tartaros-demon-king", "tartaros", "0.5", "159.5", "-61.5", "180", "6", "tartaros boss king"},
            // T1.6, the finale: Memento Mori gathering over the havens; a player (the camera, seen from behind) in Alegria's walls
            {"tartaros-finale-memento", "tartaros", "0.5", "170", "-48.5", "180", "32", "tartaros boss king", "tartaros boss king memento"},
            {"tartaros-finale-alegria-3p", "tartaros", "3.5", "159", "-62.5", "160", "30", "tartaros boss king ; tartaros boss king alegria"},
    };
    /** The realm shots to take: all, or those whose name contains FAIRYCRAFT_BENCH_ONLY. */
    private static final String[][] REALMS = filterRealms();

    private static String[][] filterRealms() {
        String only = System.getenv("FAIRYCRAFT_BENCH_ONLY");
        if (only == null || only.isBlank()) return REALM_SHOTS;
        return java.util.Arrays.stream(REALM_SHOTS).filter(s -> s[0].contains(only)).toArray(String[][]::new);
    }
    private static int realmStep, realmWait = -1;

    private enum Stage { TITLE, LOADING, SETTLE, RUN, DONE }

    private record Job(String name, String camera, Runnable start) {}

    static MoveDef handForm;

    private static Stage stage = Stage.TITLE;
    private static int wait, ticks;
    private static final Deque<Job> jobs = new ArrayDeque<>();
    private static Job job;
    private static boolean started, locked, ledgerSetup;
    private static float lockedYaw, lockedPitch;
    private static int ledgerStep = -1, ledgerWait, savedGuiScale;
    private static int menuStep = -1;
    // Step 2.5 player menu: every tab at GUI scales 2 and 4, then the HUD's new-best banner.
    private static final PlayerMenuScreen.Tab[] MENU_TABS = PlayerMenuScreen.Tab.values();
    private static final int[] MENU_SCALES = {2, 4};
    // Each magic's own Forms and Arsenal (Evan, Dec 9: specific for each magic school), at GUI scale 2.
    private static final Object[][] MENU_SCHOOLS = {
        {PlayerMenuScreen.Tab.FORMS, com.arcaneguilds.magic.School.BEAST},
        {PlayerMenuScreen.Tab.FORMS, com.arcaneguilds.magic.School.SWORD_MAGIC},
        {PlayerMenuScreen.Tab.FORMS, com.arcaneguilds.magic.School.FIRE},
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.CELESTIAL_SPIRIT},
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.ICE_MAKE},
        {PlayerMenuScreen.Tab.CHARACTER, com.arcaneguilds.magic.School.ICE_MAKE},
        // Step 2.6 loadout strip: 2 slots at D, 3 at C beside a Lacrima, 4 at B away from one, and the
        // spell HUD with 3 and 4 slots (null tab = HUD only).
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.ICE_MAKE, "d"},
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.ICE_MAKE, "c"},
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.ICE_MAKE, "b"},
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.ICE_MAKE, "b4"},
        {null, com.arcaneguilds.magic.School.ICE_MAKE, "c"},
        {null, com.arcaneguilds.magic.School.ICE_MAKE, "b"},
        {null, com.arcaneguilds.magic.School.ICE_MAKE, "b4"},
        // Step 2.7: the Arsenal shelf at rank D (3 slots) and B (8), mastery stars on cards and the HUD.
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.ICE_MAKE, "d"},
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.ICE_MAKE, "b"},
        // Step 2.10: Demon's normal loadout, full Satan Soul's own loadout, the spell HUD in it, and the Forms
        // tab with the full form equipped.
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.DEMON, "fn"},
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.DEMON, "fs"},
        {null, com.arcaneguilds.magic.School.DEMON, "fs"},
        {PlayerMenuScreen.Tab.FORMS, com.arcaneguilds.magic.School.DEMON, "ff"},
        // Step 2.13: the HUD while trying a school (unbound, with a dummy readout) and while practising a loadout.
        {null, com.arcaneguilds.magic.School.FIRE, "ts"},
        // Step 2.14: Requip with Heaven's Wheel Armor drawn (HUD) and its own loadout in the Techniques tab.
        {null, com.arcaneguilds.magic.School.SWORD_MAGIC, "it"},
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.SWORD_MAGIC, "it"},
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.SWORD_MAGIC, "it"},
        {null, com.arcaneguilds.magic.School.ICE_MAKE, "tl"},
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.ICE_MAKE, "dev"},
        {null, com.arcaneguilds.magic.School.ICE_MAKE, "dev"},
        {PlayerMenuScreen.Tab.FORMS, com.arcaneguilds.magic.School.FIRE_DRAGON_SLAYER, "powerup-cards"},
        {null, com.arcaneguilds.magic.School.FIRE_DRAGON_SLAYER, "powerup-active"},
        {null, com.arcaneguilds.magic.School.FIRE_DRAGON_SLAYER, "powerup-drained"},
        {null, com.arcaneguilds.magic.School.ICE_MAKE, "chain-counter"},
        {null, com.arcaneguilds.magic.School.ICE_MAKE, "chain"},
    };
    private static String benchLoadout = "";

    private static final int[] LEDGER_SCALES = {2, 2, 3, 4, 4, 2, 3, 4, 2, 2};
    private static final String[] LEDGER_FILES = {
        "ledger-scale2-empty.png",
        "ledger-scale2-fire.png",
        "ledger-scale3-fire.png",
        "ledger-scale4-compact-browse.png",
        "ledger-scale4-compact-details.png",
        "ledger-scale2-hover.png",
        "ledger-scale3-hover.png",
        "ledger-scale4-hover.png",
        "ledger-stat-sword.png",
        "ledger-stat-titan.png"
    };

    private AutoBench() {}

    static boolean running() {
        return ENABLED && (stage == Stage.SETTLE || stage == Stage.RUN);
    }

    static void init() {
        if (!ENABLED) return;
        ClientTickEvent.CLIENT_POST.register(AutoBench::tick);
    }

    private static Path root() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots/fairycraft-bench/auto");
    }

    private static void log(String message) {
        com.mojang.logging.LogUtils.getLogger().info("[FairyCraft bench] {}", message);
    }

    private static void tick(Minecraft mc) {
        ticks++;
        if (mc.screen instanceof PauseScreen) mc.setScreen(null);
        if (running()) {
            // A new player is offered the school picker; the bench needs a clear view except during Ledger shots.
            ClientPayloads.open = false;
            if (ledgerStep < 0 && menuStep < 0 && mc.screen != null) {
                log("closing " + mc.screen.getClass().getSimpleName());
                mc.setScreen(null);
            }
            // Keep the cursor ungrabbed so desktop mouse motion or focus loss never pans the camera.
            if (mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.releaseMouse();
            if (locked && mc.player != null) {
                mc.player.setYRot(lockedYaw);
                mc.player.setXRot(lockedPitch);
                mc.player.yRotO = lockedYaw;
                mc.player.xRotO = lockedPitch;
                mc.player.yHeadRot = lockedYaw;
                mc.player.yHeadRotO = lockedYaw;
            }
        }
        if (ticks % 600 == 0)
            log("tick " + ticks + ", stage " + stage + ", fps " + mc.getFps()
                    + (job != null ? ", job " + job.name + ", capturing " + LookBench.capturing() : ""));
        switch (stage) {
            case TITLE -> {
                if (mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen) {
                    log("creating a flat bench world");
                    createWorld(mc);
                    stage = Stage.LOADING;
                }
            }
            case LOADING -> {
                if (mc.player != null && mc.level != null && mc.screen == null) {
                    stage = Stage.SETTLE;
                    wait = 80;
                    server(mc, "gamerule doDaylightCycle false");
                    server(mc, "gamerule doWeatherCycle false");
                    server(mc, "gamerule doMobSpawning false");
                    server(mc, "weather clear");
                    server(mc, "time set 6000");
                }
            }
            case SETTLE -> {
                if (--wait > 0) return;
                int x = mc.player.getBlockX(), z = mc.player.getBlockZ();
                int y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                Vec3 o = new Vec3(x + .5, y, z + .5);
                LookBench.origin(o);
                log("bench origin " + o);
                server(mc, "gamemode spectator @a");
                // The gallery's dummies at 3, 10 and 15 blocks (the camera stands in for the caster).
                for (int d : new int[] {3, 10, 15})
                    server(mc, String.format(Locale.ROOT,
                            "summon minecraft:armor_stand %.2f %.2f %.2f {ShowArms:1b,NoGravity:1b,Invulnerable:1b}",
                            o.x, o.y, o.z + d));
                plan();
                stage = Stage.RUN;
            }
            case RUN -> {
                if (REALMS_ONLY) runRealms(mc);
                else run(mc);
            }
            case DONE -> {}
        }
    }

    private static void plan() {
        jobs.add(new Job("crowd-20", "crowd-20", () ->
                LookScenes.crowd20 = new CrowdLoadScene(Minecraft.getInstance(), LookBench.origin(), root().resolve("crowd-20"))));
        Path root = root();
        // Step 3.2: the Lost Magic teachers, and all seven dragons.
        jobs.add(new Job("teachers", "teachers", () -> {
            LookScenes.mirrorPhases = false;
            LookBench.show(LookScenes.Scene.TEACHERS, root.resolve("teachers"));
        }));
        // Evan (Dec 12): the Mirror Demon copying a full form, with its mask cracked, and as an Ice Devil Slayer.
        jobs.add(new Job("mirror-phases", "teachers", () -> {
            LookScenes.mirrorPhases = true;
            LookBench.show(LookScenes.Scene.TEACHERS, root.resolve("mirror-phases"));
        }));
        for (String el : java.util.List.of("fire", "iron", "sky", "white", "shadow", "lightning", "poison")) {
            jobs.add(new Job("dragon-" + el, "dragon", () -> {
                LookScenes.dragonElement = el;
                LookScenes.dragonState = 1;
                LookBench.show(LookScenes.Scene.DRAGONS, root.resolve("dragon-" + el));
            }));
        }
        jobs.add(new Job("dragon-asleep", "dragon", () -> {
            LookScenes.dragonElement = "iron";
            LookScenes.dragonState = 0;
            LookBench.show(LookScenes.Scene.DRAGONS, root.resolve("dragon-asleep"));
        }));
        jobs.add(new Job("lance-hero", "hero", () -> LookBench.show(LookScenes.Scene.LANCE, root.resolve("lance-hero"))));
        jobs.add(new Job("lance-side", "side", () -> LookBench.show(LookScenes.Scene.LANCE, root.resolve("lance-side"))));
        jobs.add(new Job("lance-caster", "caster", () -> LookBench.show(LookScenes.Scene.LANCE, root.resolve("lance-caster"))));
        jobs.add(new Job("lance-ten", "ten", () -> LookBench.show(LookScenes.Scene.LANCE, root.resolve("lance-ten"))));
        jobs.add(new Job("seals", "caster", () -> LookBench.show(LookScenes.Scene.SEALS, root.resolve("seals"))));
        jobs.add(new Job("reactions", "reactions", () -> LookBench.show(LookScenes.Scene.REACTIONS, root.resolve("reactions"))));
        jobs.add(new Job("crowd", "side", () -> LookBench.show(LookScenes.Scene.CROWD, root.resolve("crowd"))));
        jobs.add(new Job("impact-side", "side", () -> LookBench.show(LookScenes.Scene.IMPACT, root.resolve("impact-side"))));
        jobs.add(new Job("impact-close", "impact", () -> LookBench.show(LookScenes.Scene.IMPACT, root.resolve("impact-close"))));
        jobs.add(new Job("hero", "herocam", () -> LookBench.show(LookScenes.Scene.HERO, root.resolve("hero"))));
        jobs.add(new Job("hero-front", "poses", () -> LookBench.show(LookScenes.Scene.HERO, root.resolve("hero-front"))));
        // Purple Rain alone, square to its flight path 4 blocks away, so the volley's arcs read without the other two moves.
        jobs.add(new Job("rain", "hero", () -> {
            LookScenes.removeHeroes();
            LookScenes.heroOnly = 1;
            LookBench.show(LookScenes.Scene.HERO, root.resolve("rain"));
        }));
        // The complete power-up gallery, plus a closer view of the dual modes and their action effects.
        for (var raid : com.arcaneguilds.magic.UnisonRaids.catalog()) {
            for (boolean low : new boolean[]{false, true}) {
                String id = raid.id().substring("arcaneguilds:raid_".length());
                String folder = "raids-" + id + (low ? "-low" : "");
                jobs.add(new Job(folder, "raids", () -> {
                    LedgerEffects.setLow(low);
                    LookScenes.raid = raid;
                    LookBench.show(LookScenes.Scene.RAIDS, root.resolve(folder));
                }));
            }
        }
        jobs.add(new Job("powerups", "powerups", () -> {
            LookScenes.dualModesClose = false;
            LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("powerups"));
            LedgerEffects.resetFormCost();
        }));
        jobs.add(new Job("powerups-low", "powerups", () -> {
            LedgerEffects.setLow(true);
            LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("powerups-low"));
            LedgerEffects.resetFormCost();
        }));
        // Dec 13 (Evan: the power-ups need a lot of work): one close look at each power-up, three-quarter view.
        if ("1".equals(System.getenv("FC_BENCH_POWERUPS_REVIEW"))) {
            // Round 2: the eruption at five moments of its first second, all five power-ups side by side.
            jobs.add(new Job("powerups-erupt", "powerups", () -> {
                LookScenes.powerErupt = true;
                LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("powerups-erupt"));
            }));
            for (int i = 0; i < 5; i++) {
                String name = "powerups-close-" + i;
                jobs.add(new Job(name, "powerup-close-" + i, () -> {
                    LookScenes.powerErupt = false;
                    LookBench.show(LookScenes.Scene.POWERUPS, root.resolve(name));
                }));
            }
        }
        jobs.add(new Job("powerups-dual", "powerups-dual", () -> {
            LookScenes.removeFormers();
            LookScenes.dualModesClose = true;
            LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("powerups-dual"));
            LedgerEffects.resetFormCost();
        }));
        jobs.add(new Job("weapons", "weapons", () -> {
            LookScenes.resetWeaponCost();
            LookBench.show(LookScenes.Scene.WEAPONS, root.resolve("weapons"));
        }));
        jobs.add(new Job("weapons-low", "weapons", () -> {
            LedgerEffects.setLow(true);
            LookScenes.resetWeaponCost();
            LookBench.show(LookScenes.Scene.WEAPONS, root.resolve("weapons-low"));
        }));
        jobs.add(new Job("weapons-observer", "weapons-observer", () -> {
            LookScenes.resetWeaponCost();
            LookBench.show(LookScenes.Scene.WEAPONS, root.resolve("weapons-observer"));
        }));
        // L7 forms on two stand-ins facing the camera, then from the side.
        jobs.add(new Job("forms", "forms", () -> LookBench.show(LookScenes.Scene.FORMS, root.resolve("forms"))));
        jobs.add(new Job("forms-side", "forms-side", () -> LookBench.show(LookScenes.Scene.FORMS, root.resolve("forms-side"))));
        // The same forms with reduced motion on: every shape stays, particles drop to about a third.
        jobs.add(new Job("forms-low", "forms", () -> {
            LedgerEffects.setLow(true);
            LookBench.show(LookScenes.Scene.FORMS, root.resolve("forms-low"));
        }));
        // Four wearers side by side: callouts must not overlap, and the form cost is measured.
        jobs.add(new Job("forms-crowd", "forms-crowd", () -> {
            LedgerEffects.setLow(false);
            LookScenes.removeFormers();
            LookBench.show(LookScenes.Scene.FORMS, root.resolve("forms-crowd"));
            LookScenes.formCrowd = true;
            LedgerEffects.resetFormCost();
        }));
        // The same crowd from behind, where the full forms' wings and tails show (Evan, Dec 11).
        jobs.add(new Job("forms-crowd-back", "forms-crowd-back", () -> {
            LedgerEffects.setLow(false);
            LookScenes.removeFormers();
            LookBench.show(LookScenes.Scene.FORMS, root.resolve("forms-crowd-back"));
            LookScenes.formCrowd = true;
        }));
        // Step 3.9c (Evan, Dec 14): every soul's own full-form body, two at a time, from the front and from behind.
        int soulPages = com.arcaneguilds.magic.client.fx.SoulShapes.SLUGS.length / LookScenes.SOULS_PER_PAGE;
        for (String view : new String[] {"souls", "souls-back"})
            for (int page = 0; page < soulPages; page++) {
                int p = page;
                String name = view + "-" + page;
                jobs.add(new Job(name, view, () -> {
                    LedgerEffects.setLow(false);
                    LookScenes.removeFormers();
                    LookBench.show(LookScenes.Scene.FORMS, root.resolve(name));
                    LookScenes.soulPage = p;
                }));
            }
        // Step 3.12b: Dark Écriture: Darkness & Astral Body front and back, plus paginated movement spells.
        jobs.add(new Job("forms-312b", "souls", () -> {
            LedgerEffects.setLow(false);
            LookScenes.removeFormers();
            LookBench.show(LookScenes.Scene.FORMS, root.resolve("forms-312b"));
            LookScenes.forms312b = true;
        }));
        jobs.add(new Job("forms-312b-back", "souls-back", () -> {
            LedgerEffects.setLow(false);
            LookScenes.removeFormers();
            LookBench.show(LookScenes.Scene.FORMS, root.resolve("forms-312b-back"));
            LookScenes.forms312b = true;
        }));
        int dodgePages = LookScenes.dodgePages();
        for (int page = 0; page < dodgePages; page++) {
            int p = page;
            String name = "dodges-" + page;
            jobs.add(new Job(name, "dodges", () -> {
                LedgerEffects.setLow(false);
                LookScenes.dodgePage = p;
                LookBench.show(LookScenes.Scene.DODGES, root.resolve(name));
            }));
        }
        // Step 2.19: every movement form's own look, side by side.
        jobs.add(new Job("travel", "travel", () -> {
            LookScenes.travelPage = 0;
            LookBench.show(LookScenes.Scene.TRAVEL, root.resolve("travel"));
        }));
        // Dec 11: the movement forms every other school got, held forms then taps, one page each.
        jobs.add(new Job("travel-held", "travel", () -> {
            LookScenes.removeTravelers();
            LookScenes.travelPage = 1;
            LookBench.show(LookScenes.Scene.TRAVEL, root.resolve("travel-held"));
        }));
        jobs.add(new Job("travel-taps", "travel", () -> {
            LookScenes.removeTravelers();
            LookScenes.travelPage = 2;
            LookBench.show(LookScenes.Scene.TRAVEL, root.resolve("travel-taps"));
        }));
        // Step 3.12c: all 7 Exceed companions, idle on shoulder and carrying a Slayer in flight, front and back.
        jobs.add(new Job("exceeds-idle", "exceeds", () -> {
            LookScenes.removeExceeders();
            LookScenes.exceedCarry = false;
            LookBench.show(LookScenes.Scene.EXCEEDS, root.resolve("exceeds-idle"));
        }));
        jobs.add(new Job("exceeds-idle-back", "exceeds-back", () -> {
            LookScenes.removeExceeders();
            LookScenes.exceedCarry = false;
            LookBench.show(LookScenes.Scene.EXCEEDS, root.resolve("exceeds-idle-back"));
        }));
        jobs.add(new Job("exceeds-flight", "exceeds-flight", () -> {
            LookScenes.removeExceeders();
            LookScenes.exceedCarry = true;
            LookBench.show(LookScenes.Scene.EXCEEDS, root.resolve("exceeds-flight"));
        }));
        jobs.add(new Job("exceeds-flight-back", "exceeds-flight-back", () -> {
            LookScenes.removeExceeders();
            LookScenes.exceedCarry = true;
            LookBench.show(LookScenes.Scene.EXCEEDS, root.resolve("exceeds-flight-back"));
        }));
        jobs.add(new Job("shapes", "front", () -> LookBench.show(LookScenes.Scene.SHAPES, root.resolve("shapes"))));
        // A step review can limit the catalog pages while keeping the other scenes and budget checks.
        boolean slayerReview = "1".equals(System.getenv("FC_BENCH_SLAYER_REVIEW"));
        Predicate<MoveDef> slayers = move ->
                move.school().endsWith("_god_slayer") || move.school().equals("arcaneguilds:ice_devil_slayer");
        boolean lostReview = "1".equals(System.getenv("FC_BENCH_OTHER_LOST_REVIEW"));
        Predicate<MoveDef> otherLost = move -> switch (move.school()) {
            case "arcaneguilds:crash", "arcaneguilds:memory_make", "arcaneguilds:arc_of_time",
                    "arcaneguilds:arc_of_embodiment" -> true;
            default -> false;
        };
        Predicate<MoveDef> catalog = lostReview ? otherLost : slayerReview ? slayers : move -> true;
        boolean powerReview = "1".equals(System.getenv("FC_BENCH_POWERUPS_REVIEW"));
        if (!powerReview) {
            jobs.add(new Job("moves-side", "side", () -> LookBench.catalog(root.resolve("moves-side"), catalog)));
            jobs.add(new Job("moves-wide", "lane", () -> LookBench.catalog(root.resolve("moves-wide"), catalog)));
            jobs.add(new Job("moves-close", "hero", () -> LookBench.catalog(root.resolve("moves-close"), catalog)));
            if (!slayerReview && !lostReview) {
                jobs.add(new Job("moves-wave2-low", "lane", () -> {
                    LedgerEffects.setLow(true);
                    LookBench.catalog(root.resolve("moves-wave2-low"), move -> switch (move.school()) {
                        case "arcaneguilds:white_dragon_slayer", "arcaneguilds:shadow_dragon_slayer",
                                "arcaneguilds:poison_dragon_slayer" -> true;
                        default -> false;
                    });
                }));
            }
            if (!lostReview) jobs.add(new Job("moves-devil-god-low", "lane", () -> {
                LedgerEffects.setLow(true);
                LookBench.catalog(root.resolve("moves-devil-god-low"), slayers);
            }));
            if (!slayerReview) jobs.add(new Job("moves-other-lost-low", "lane", () -> {
                LedgerEffects.setLow(true);
                LookBench.catalog(root.resolve("moves-other-lost-low"), otherLost);
            }));
        }
        // Step 3.9a: the Legendary items' signature looks.
        if ("1".equals(System.getenv("FC_BENCH_ITEMS_REVIEW"))) {
            Predicate<MoveDef> signatures = move -> switch (move.id()) {
                case "arcaneguilds:nakagami_starlight", "arcaneguilds:armadura_fairy_blade_rain",
                        "arcaneguilds:royal_judgement", "arcaneguilds:card_world_deal" -> true;
                default -> false;
            };
            jobs.add(new Job("items-signatures", "lane", () -> LookBench.catalog(root.resolve("items-signatures"), signatures)));
            jobs.add(new Job("items-signatures-side", "side", () -> LookBench.catalog(root.resolve("items-signatures-side"), signatures)));
        }
        // Last, because it clears the dummies so all five casters stand in one clear row.
        jobs.add(new Job("poses", "poses", () -> {
            server(Minecraft.getInstance(), "kill @e[type=minecraft:armor_stand]");
            LookBench.show(LookScenes.Scene.POSES, root.resolve("poses"));
        }));
        jobs.add(new Job("ranks", "poses", () -> {
            ClientPayloads.state = new net.minecraft.nbt.CompoundTag();
            LookBench.keepHud = true;
            LookBench.show(LookScenes.Scene.RANKS, root.resolve("ranks"));
        }));
        // The spell HUD over the hero slice, as a Demon mage with Ethernano part spent and
        // Satan Soul cooling down. Last: it switches to survival so the hotbar shows.
        jobs.add(new Job("hud", "hudcam", () -> {
            var mc = Minecraft.getInstance();
            // Hide the bench's own chat lines so the frame shows only the HUD a player sees.
            mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
            server(mc, "gamemode survival @a");
            var demonStats = com.arcaneguilds.magic.progress.Stats.allocateFor(
                    63, com.arcaneguilds.magic.School.DEMON,
                    com.arcaneguilds.magic.MagicKits.stats());
            double demonHp = com.arcaneguilds.magic.progress.Stats.maxHealth(
                    true, demonStats.get(com.arcaneguilds.magic.progress.Stat.HEALTH),
                    com.arcaneguilds.magic.Power.config(), com.arcaneguilds.magic.MagicKits.stats());
            float demonMaxMana = com.arcaneguilds.magic.progress.Stats.maxMana(
                    true, demonStats.get(com.arcaneguilds.magic.progress.Stat.ETHERNANO),
                    com.arcaneguilds.magic.Power.config(), com.arcaneguilds.magic.MagicKits.stats());
            var srv = mc.getSingleplayerServer();
            if (srv != null) {
                srv.execute(() -> {
                    for (var sp : srv.getPlayerList().getPlayers()) {
                        var attr = sp.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                        if (attr != null) attr.setBaseValue(demonHp);
                        sp.setHealth((float) demonHp);
                    }
                });
            }
            var state = new net.minecraft.nbt.CompoundTag();
            state.putString("school", com.arcaneguilds.magic.School.DEMON.id);
            state.putInt("level", 63);
            state.putInt("prestige", 2);
            state.putFloat("xp_frac", 0.65f);
            var statsTag = new net.minecraft.nbt.CompoundTag();
            for (var e : demonStats.entrySet()) statsTag.putInt(e.getKey().id, e.getValue());
            state.put("stats", statsTag);
            state.putInt("jewel", 120);
            state.putFloat("mana", Math.min(38f, demonMaxMana));
            state.putFloat("max", demonMaxMana);
            state.putInt("cooldown", 160); // counts down through the captures, so the sweep shows
            ClientPayloads.state = state;
            ClientPayloads.syncedAt = mc.level.getGameTime();
            LookScenes.removeHeroes();
            LookScenes.heroOnly = -1;
            LookBench.keepHud = true;
            LookBench.show(LookScenes.Scene.HERO, root.resolve("hud"));
        }));
        // Step 3.9c: a few souls' own forearms in first person, too.
        for (String moveId : new String[]{"arcaneguilds:beast_arm_iron_bull", "arcaneguilds:soul_extinctor",
                "arcaneguilds:sitri_full", "arcaneguilds:gargoyle_full", "arcaneguilds:frog_full",
                "arcaneguilds:dolphin_full", "arcaneguilds:weretiger_partial",
                "arcaneguilds:goblin_partial", "arcaneguilds:crab_full"}) {
            var move = com.arcaneguilds.magic.MagicKits.def(moveId);
            String slug = moveId.substring(moveId.indexOf(':') + 1);
            String name = "hand-" + slug;
            jobs.add(new Job(name, "caster", () -> {
                var mc = Minecraft.getInstance();
                server(mc, "gamemode survival @a");
                server(mc, "item replace entity @a weapon.mainhand with minecraft:air");
                mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
                var state = new net.minecraft.nbt.CompoundTag();
                state.putString("school", move.school());
                state.putFloat("mana", 65);
                state.putFloat("max", 100);
                ClientPayloads.state = state;
                ClientPayloads.syncedAt = mc.level.getGameTime();
                handForm = move;
                LookBench.keepHud = true;
                LookBench.show(LookScenes.Scene.FORMS, root.resolve(name));
            }));
        }
        // Focused local runs use the same scenes and hooks as the full CI catalog.
        if (Boolean.getBoolean("fairycraft.benchFormsOnly"))
            jobs.removeIf(job -> !job.name.startsWith("forms") && !job.name.startsWith("hand-"));
    }

    private static void run(Minecraft mc) {
        if (job != null && started && LookScenes.crowd20 != null) {
            var crowd = LookScenes.crowd20;
            if (!crowd.tick(mc)) return;
            LookScenes.crowd20 = null;
            String report = crowd.finish(mc);
            log("crowd-20\n" + report);
            try {
                Files.writeString(root().resolve("crowd-20/budget.txt"), report);
            } catch (java.io.IOException e) {
                log("could not write crowd-20 budget: " + e);
            }
            job = null;
        }
        if (job != null && started) {
            if (LookBench.capturing() && --wait > 0) return;
            if (LookBench.capturing()) {
                log("gave up on " + job.name + " (no progress)");
                LookBench.reset();
            } else log("finished " + job.name);
            if (job.name.equals("moves-wave2-low") || job.name.equals("moves-devil-god-low")
                    || job.name.equals("moves-other-lost-low") || job.name.equals("powerups-low")
                    || job.name.equals("weapons-low")) LedgerEffects.setLow(false);
            if (job.name.startsWith("raids-")) {
                UnisonFx.clearStandIns();
                LedgerEffects.setLow(false);
            }
            if (job.name.startsWith("weapons")) log(job.name + " meshcost " + LookScenes.weaponCost());
            if (job.name.startsWith("powerups")) log(job.name + " formcost " + LedgerEffects.formCostReport());
            if (job.name.equals("forms-crowd")) {
                String report = LedgerEffects.formCostReport() + " peakLive=" + LookScenes.formPeakLive
                        + " cap=" + com.arcaneguilds.magic.client.fx.FxBudget.TOTAL;
                log("formcost " + report);
                try {
                    Files.createDirectories(root());
                    Files.writeString(root().resolve("formcost.txt"), report + "\n");
                } catch (java.io.IOException e) {
                    log("could not write formcost.txt: " + e);
                }
            }
            if (job.name.equals("crowd")) {
                String report = "casts=" + LookScenes.crowdCasts + " peakLive=" + LookScenes.peakLive
                        + " peakPlayer=" + LookScenes.peakPlayer + " peakCast=" + LookScenes.peakCast
                        + " caps=" + com.arcaneguilds.magic.client.fx.FxBudget.TOTAL + "/"
                        + com.arcaneguilds.magic.client.fx.FxBudget.PER_PLAYER + "/"
                        + com.arcaneguilds.magic.client.fx.FxBudget.PER_CAST_HEAVY;
                boolean ok = LookScenes.crowdCasts > 0
                        && LookScenes.peakLive <= com.arcaneguilds.magic.client.fx.FxBudget.TOTAL
                        && LookScenes.peakPlayer <= com.arcaneguilds.magic.client.fx.FxBudget.PER_PLAYER
                        && LookScenes.peakCast <= com.arcaneguilds.magic.client.fx.FxBudget.PER_CAST_HEAVY;
                report += ok ? " result=PASS" : " result=FAIL";
                log("budget " + report);
                try {
                    Files.createDirectories(root());
                    Files.writeString(root().resolve("budget.txt"), report + "\n");
                } catch (java.io.IOException e) {
                    log("could not write budget.txt: " + e);
                }
            }
            job = null;
        }
        if (ledgerStep >= 0) {
            runLedger(mc);
            return;
        }
        if (menuStep >= 0) {
            runMenu(mc);
            return;
        }
        if (job == null) {
            job = jobs.poll();
            started = false;
            locked = false;
            if (job == null) {
                if (!Boolean.getBoolean("fairycraft.benchFormsOnly")) {
                    LookBench.keepHud = false;
                    LookBench.reset();
                    savedGuiScale = mc.options.guiScale().get();
                    ledgerStep = 0;
                    ledgerSetup = false;
                    runLedger(mc);
                    return;
                }
                finish(mc);
                return;
            }
            camera(mc, job.camera);
            wait = 30;
            return;
        }
        if (--wait > 0) return;
        if (mc.player != null) {
            lockedYaw = mc.player.getYRot();
            lockedPitch = mc.player.getXRot();
            locked = true;
        }
        log("capturing " + job.name);
        job.start.run();
        started = true;
        wait = 20 * 60 * 8; // watchdog: eight minutes per job
    }

    private static void runLedger(Minecraft mc) {
        if (!ledgerSetup) {
            int scale = LEDGER_SCALES[ledgerStep];
            var school = switch (ledgerStep) {
                case 0 -> null;
                case 8 -> com.arcaneguilds.magic.School.SWORD_MAGIC;
                case 9 -> com.arcaneguilds.magic.School.TITAN;
                default -> com.arcaneguilds.magic.School.FIRE;
            };
            boolean stats = ledgerStep != 0 && ledgerStep != 3;
            var page = ledgerStep == 4 || ledgerStep == 7
                    ? MagicChoiceScreen.Page.DETAILS
                    : MagicChoiceScreen.Page.BROWSE;
            int hoverSlot = ledgerStep >= 5 && ledgerStep <= 7 ? 0 : -1;
            mc.options.guiScale().set(scale);
            mc.resizeDisplay();
            mc.setScreen(MagicChoiceScreen.benchPreview(school, stats, page, hoverSlot));
            ledgerSetup = true;
            ledgerWait = 4;
            log("capturing " + LEDGER_FILES[ledgerStep] + " (guiScale=" + scale + ")");
            return;
        }
        if (--ledgerWait > 0) return;
        Path dir = root().resolve("ledger");
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(dir);
            image.writeToFile(dir.resolve(LEDGER_FILES[ledgerStep]).toFile());
        } catch (java.io.IOException e) {
            log("could not save " + LEDGER_FILES[ledgerStep] + ": " + e);
        }
        ledgerStep++;
        ledgerSetup = false;
        if (ledgerStep >= LEDGER_FILES.length) {
            ledgerStep = -1;
            menuStep = 0;
            ledgerSetup = false;
        }
    }

    private static int menuShots() {
        return MENU_TABS.length * MENU_SCALES.length + MENU_SCHOOLS.length + 1;
    }

    private static String menuFile(int step) {
        int base = MENU_TABS.length * MENU_SCALES.length;
        if (step >= base + MENU_SCHOOLS.length) return "menu-hud-new-best.png";
        if (step >= base) {
            var row = MENU_SCHOOLS[step - base];
            if (row.length > 2)
                return (row[0] == null ? "loadout-hud-" : row[0] == PlayerMenuScreen.Tab.ARSENAL ? "arsenal-menu-" : "loadout-menu-") + row[2]
                        + (row[0] == null ? "" : "-scale" + (row[2].equals("b4") ? 4 : 2)) + ".png";
            return "menu-school-" + ((com.arcaneguilds.magic.School) row[1]).name().toLowerCase(java.util.Locale.ROOT) + "-"
                    + ((PlayerMenuScreen.Tab) row[0]).name().toLowerCase(java.util.Locale.ROOT) + ".png";
        }
        int scale = MENU_SCALES[step / MENU_TABS.length];
        return "menu-scale" + scale + "-" + MENU_TABS[step % MENU_TABS.length].name().toLowerCase(java.util.Locale.ROOT) + ".png";
    }

    /** A level-63 Demon mage with some records and unclaimed gear, so every tab has content. */
    private static void menuState(Minecraft mc, com.arcaneguilds.magic.School demon) {
        var st = ClientPayloads.state.copy();
        st.putString("school", demon.id);
        st.putInt("level", 63);
        st.putInt("prestige", 2);
        st.putFloat("xp_frac", 0.65f);
        var auto = com.arcaneguilds.magic.progress.Stats.allocateFor(
                63, demon, com.arcaneguilds.magic.MagicKits.stats());
        var statsTag = new net.minecraft.nbt.CompoundTag();
        for (var e : auto.entrySet()) statsTag.putInt(e.getKey().id, e.getValue());
        st.put("stats", statsTag);
        st.putFloat("mana", 38f);
        st.putFloat("max", 128f);
        var records = new net.minecraft.nbt.CompoundTag();
        records.putFloat("biggest_hit", 168f);
        records.putFloat("strongest_struggle", 46.5f);
        records.putInt("most_clashes_minute", 7);
        records.putInt("bosses_defeated", 3);
        records.putInt("highest_level", 63);
        st.put("records", records);
        st.putInt("pending", 1);
        st.remove("forms");
        st.putInt("clashes_won", 41);
        loadoutState(st, demon, benchLoadout);
        st.remove("powerup_equipped");
        st.remove("powerup_active");
        st.remove("powerup_drain");
        st.remove("powerup_ready");
        st.remove("powerup_drained");
        st.remove("chain_count");
        st.remove("chain_until");
        ClientPayloads.markChainCallout(0, "");
        ClientPayloads.markNewBest(0, "");
        if (benchLoadout.equals("chain-counter") && mc.level != null) {
            long now = mc.level.getGameTime();
            st.putInt("chain_count", 2);
            st.putLong("chain_until", now + 200);
        } else if (benchLoadout.equals("chain") && mc.level != null) {
            long now = mc.level.getGameTime();
            ClientPayloads.markChainCallout(now + 200, "Chain!");
            ClientPayloads.markNewBest(now + 200, "Chain!");
        }
        if (benchLoadout.startsWith("powerup-")) {
            String id = "arcaneguilds:dragon_force";
            st.putInt("level", 85);
            st.putInt("slayer_generation", 1);
            st.putString("powerup_equipped", id);
            if (benchLoadout.equals("powerup-active")) {
                st.putString("powerup_active", id);
                st.putFloat("powerup_drain", com.arcaneguilds.magic.MagicKits.active().powerUps().get(id).drainPerSec());
                st.putFloat("mana", 117);
            } else if (benchLoadout.equals("powerup-drained") && mc.level != null) {
                long now = mc.level.getGameTime();
                st.putLong("powerup_ready", now + com.arcaneguilds.magic.PowerUps.COOLDOWN);
                st.putLong("powerup_drained", now + com.arcaneguilds.magic.PowerUps.DRAINED);
                st.putFloat("mana", 0);
            }
        }
        ClientPayloads.state = st;
        if (mc.level != null) ClientPayloads.syncedAt = mc.level.getGameTime();
    }

    /**
     * Step 2.6 bench loadouts for Ice-Make (Snow Dragon learned from C): "d" 2 slots at a Lacrima, "c" 3 slots
     * at a Lacrima with a preset, "b"/"b4" 4 slots (one empty) away from one. Other magics carry their starters.
     */
    private static void loadoutState(net.minecraft.nbt.CompoundTag st, com.arcaneguilds.magic.School school, String variant) {
        var starters = school.starterDefs().stream().map(com.arcaneguilds.magic.kit.MoveDef::id).toList();
        var known = new java.util.ArrayList<>(starters);
        var active = new java.util.ArrayList<>(starters);
        int slots = 4;
        boolean swap = false;
        String dragon = "arcaneguilds:ice_make_snow_dragon";
        switch (variant) {
            case "d" -> {
                slots = 2;
                swap = true;
                st.putInt("level", 20);
                st.putInt("prestige", 0);
            }
            case "c" -> {
                slots = 3;
                swap = true;
                known.add(dragon);
                active.addFirst(dragon);
                st.putInt("level", 55);
                st.putInt("prestige", 0);
            }
            case "b", "b4" -> {
                known.add(dragon);
                active.add(dragon);
                st.putInt("level", 63);
                st.putInt("prestige", 0);
            }
            case "ts" -> {
                slots = 2;
                st.putInt("level", 1);
                st.putInt("prestige", 0);
                st.putBoolean("practice", true);
                st.putString("practice_kind", "school");
            }
            case "tl" -> {
                slots = 3;
                known.add(dragon);
                active.addFirst(dragon);
                st.putInt("level", 55);
                st.putInt("prestige", 0);
                st.putBoolean("practice", true);
                st.putString("practice_kind", "loadout");
            }
            default -> { }
        }
        if (!variant.startsWith("t")) {
            st.remove("practice");
            st.remove("practice_kind");
        }
        var benchMc = Minecraft.getInstance();
        long benchNow = benchMc.level == null ? 0 : benchMc.level.getGameTime();
        ClientPayloads.setBenchDummyDps(164, 23f, variant.equals("ts") ? benchNow + 60 : 0);
        // Step 2.10: a rank-B, Prestige I Demon who learned Evil Explosion and Darkness Stream; full Satan Soul
        // (V, no slot) has its own loadout. Evan (Dec 11): no partial Satan Soul spell; Soul Extinctor brings a short one.
        var formLoadouts = new net.minecraft.nbt.CompoundTag();
        if (variant.startsWith("f")) {
            String extinctor = "arcaneguilds:soul_extinctor";
            String full = "arcaneguilds:satan_soul_full";
            String evil = "arcaneguilds:evil_explosion", stream = "arcaneguilds:darkness_stream";
            String spark = "arcaneguilds:evil_spark"; // step 2.11: comes with full Satan Soul
            String blast = "arcaneguilds:demon_blast"; // step 2.12: the second full Satan Soul spell
            known.add(evil);
            known.add(stream);
            known.add(spark);
            known.add(blast);
            String wave = "arcaneguilds:darkness_wave", grip = "arcaneguilds:demon_grip"; // step 2.13
            known.add(wave);
            known.add(grip);
            st.putInt("level", 63);
            st.putInt("prestige", 1);
            swap = true;
            var ft = new net.minecraft.nbt.CompoundTag();
            ft.put("active", strings(java.util.List.of(spark, blast, wave, grip)));
            ft.put("choices", strings(java.util.List.of(spark, blast, wave, grip, extinctor, evil, stream)));
            formLoadouts.put(full, ft);
            var formsTag = new net.minecraft.nbt.CompoundTag();
            formsTag.putString("equipped", full);
            formsTag.put("options", strings(java.util.List.of(full)));
            formsTag.put("unlocked", strings(java.util.List.of()));
            st.put("forms", formsTag);
            if (variant.equals("fs")) {
                active.clear();
                active.addAll(java.util.List.of(spark, blast, wave, grip));
                st.putString("in_form", full);
                st.putFloat("form_drain", 6f); // step 2.11: the HUD's time-left bar
                st.putFloat("mana", 100f);
            }
        }
        st.remove("item");
        st.remove("item_title");
        if (!variant.equals("fs")) { // the full-form shot's state must not leak into later HUD shots
            st.remove("in_form");
            st.remove("form_drain");
        }
        if (variant.equals("it")) {
            // Step 2.14: Heaven's Wheel Armor drawn; its two spells lead its own bar.
            String hw = "arcaneguilds:armor_heavens_wheel";
            String trinity = "arcaneguilds:trinity_sword", storm = "arcaneguilds:heavens_wheel_sword_storm";
            st.putInt("level", 63);
            st.putInt("prestige", 0);
            swap = true;
            known.add(trinity);
            known.add(storm);
            var it = new net.minecraft.nbt.CompoundTag();
            var itemBar = new java.util.ArrayList<String>(java.util.List.of(trinity, storm));
            itemBar.addAll(starters);
            it.put("active", strings(itemBar));
            it.put("choices", strings(itemBar));
            it.putString("title", "Heaven's Wheel Armor");
            it.putBoolean("item", true);
            formLoadouts.put(hw, it);
            st.putString("item", hw);
            st.putString("item_title", "Heaven's Wheel Armor");
            active.clear();
            active.addAll(itemBar);
        }
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.put("forms", formLoadouts);
        tag.put("active", strings(active));
        tag.put("known", strings(known));
        var presets = new net.minecraft.nbt.ListTag();
        presets.add(strings(variant.equals("c") ? active : java.util.List.of()));
        presets.add(strings(java.util.List.of()));
        presets.add(strings(java.util.List.of()));
        tag.put("presets", presets);
        tag.putInt("slots", slots);
        tag.putBoolean("can_swap", swap);
        st.put("loadout", tag);
        for (int i = 1; i <= 4; i++) st.putString("slot" + i, i <= active.size() ? active.get(i - 1) : "");
        if (variant.equals("fs") || variant.equals("it")) tag.put("active", strings(starters)); // the normal loadout stays as saved
        // Step 2.7/2.8 mastery and Arsenal: Eagle at four stars, Shield at two; a Snow Tiger (and an Ape from B).
        var uses = new net.minecraft.nbt.CompoundTag();
        uses.putInt("arcaneguilds:ice_make_eagle", 1200);
        uses.putInt("arcaneguilds:ice_make_shield", 260);
        uses.putInt(dragon, 5);
        // Step 2.12: Evil Spark at Level 3 in the full-form HUD shot, with the level-up flash on its slot.
        uses.putInt("arcaneguilds:evil_spark", 500);
        SpellHud.benchLevelUp = variant.equals("fs") ? 0 : -1;
        st.put("uses", uses);
        for (int i = 1; i <= 4; i++) {
            String id = i <= active.size() ? active.get(i - 1) : "";
            st.putInt("lvl" + i, com.arcaneguilds.magic.progress.Mastery.level(uses.getInt(id)));
        }
        var ars = new net.minecraft.nbt.CompoundTag();
        ars.putInt("capacity", com.arcaneguilds.magic.ArsenalRules.capacity(st.getInt("level"), st.getInt("prestige")));
        var entries = new java.util.ArrayList<String>();
        if (school == com.arcaneguilds.magic.School.ICE_MAKE) {
            entries.add("arcaneguilds:creature_snow_tiger");
            if (variant.startsWith("b")) entries.add("arcaneguilds:creature_ape");
        }
        if (variant.equals("it")) { // step 2.14: two Requip armours with their own spells, shown with pictures
            entries.add("arcaneguilds:armor_heavens_wheel");
            entries.add("arcaneguilds:armor_morning_star");
        }
        ars.put("entries", strings(entries));
        st.put("arsenal", ars);
    }

    private static net.minecraft.nbt.ListTag strings(java.util.List<String> ids) {
        var l = new net.minecraft.nbt.ListTag();
        for (String id : ids) l.add(net.minecraft.nbt.StringTag.valueOf(id));
        return l;
    }

    private static void runMenu(Minecraft mc) {
        int shots = MENU_TABS.length * MENU_SCALES.length;
        if (!ledgerSetup) {
            int base = shots;
            var benchSchool = menuStep >= base && menuStep < base + MENU_SCHOOLS.length
                    ? (com.arcaneguilds.magic.School) MENU_SCHOOLS[menuStep - base][1]
                    : com.arcaneguilds.magic.School.DEMON;
            var row = menuStep >= base && menuStep < base + MENU_SCHOOLS.length ? MENU_SCHOOLS[menuStep - base] : null;
            benchLoadout = row != null && row.length > 2 ? (String) row[2] : "";
            if (benchLoadout.equals("dev")) {
                if (row[0] != null) {
                    // The magic set command takes one player; @a was refused, so the dev shots had no mage to score.
                    server(mc, "execute as @a run fc magic set @s ice_make");
                    server(mc, "execute as @a run fc devmode");
                }
                ClientEvents.selected = 0;
            } else {
                menuState(mc, benchSchool);
            }
            if (row != null && row[0] == null) {
                // Spell HUD only, over the world, with 3 or 4 slots.
                int scale = benchLoadout.equals("b4") ? 4 : 2;
                mc.options.guiScale().set(scale);
                mc.resizeDisplay();
                mc.setScreen(null);
                log("capturing " + menuFile(menuStep) + " (guiScale=" + scale + ")");
            } else if (row != null) {
                int scale = benchLoadout.equals("b4") ? 4 : 2;
                mc.options.guiScale().set(scale);
                mc.resizeDisplay();
                mc.setScreen(PlayerMenuScreen.benchPreview((PlayerMenuScreen.Tab) row[0],
                        benchLoadout.equals("fs") ? "arcaneguilds:satan_soul_full"
                                : benchLoadout.equals("it") ? "arcaneguilds:armor_heavens_wheel" : ""));
                log("capturing " + menuFile(menuStep) + " (guiScale=" + scale + ")");
            } else if (menuStep < shots) {
                int scale = MENU_SCALES[menuStep / MENU_TABS.length];
                mc.options.guiScale().set(scale);
                mc.resizeDisplay();
                mc.setScreen(PlayerMenuScreen.benchPreview(MENU_TABS[menuStep % MENU_TABS.length]));
                log("capturing " + menuFile(menuStep) + " (guiScale=" + scale + ")");
            } else {
                mc.options.guiScale().set(2);
                mc.resizeDisplay();
                mc.setScreen(null);
                long now = mc.level == null ? 0 : mc.level.getGameTime();
                ClientPayloads.markNewBest(now + 200, "NEW BEST · " + com.arcaneguilds.magic.progress.PersonalBests.Kind.BIGGEST_HIT.label + " " + com.arcaneguilds.magic.Power.shown(168));
                log("capturing " + menuFile(menuStep));
            }
            ledgerSetup = true;
            ledgerWait = benchLoadout.equals("dev") ? 30 : 6;
            return;
        }
        if (--ledgerWait > 0) return;
        if (benchLoadout.equals("dev") && (ClientPayloads.state.getString("slot_power1").isEmpty()
                || ClientPayloads.state.getCompound("move_power").isEmpty())) {
            throw new IllegalStateException("Dev mode power data did not arrive from the integrated server");
        }
        Path dir = root().resolve("menu");
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(dir);
            image.writeToFile(dir.resolve(menuFile(menuStep)).toFile());
        } catch (java.io.IOException e) {
            log("could not save " + menuFile(menuStep) + ": " + e);
        }
        if (benchLoadout.equals("dev") && mc.screen == null) server(mc, "execute as @a run fc devmode");
        menuStep++;
        ledgerSetup = false;
        if (menuStep >= menuShots()) {
            menuStep = -1;
            ClientPayloads.markNewBest(0, "");
            mc.options.guiScale().set(savedGuiScale);
            mc.resizeDisplay();
            mc.setScreen(null);
            finish(mc);
        }
    }

    private static void camera(Minecraft mc, String preset) {
        Vec3 o = LookBench.origin();
        String cmd =
                switch (preset) {
                    case "crowd-20" -> tp(o.add(11, 10, -12), o.add(0, 1, 7));
                    case "caster" -> tp(o.add(0, 0, -0.8), null);
                    // Square to the flight path, about 4 blocks away, like the concept render.
                    case "lane" -> tp(o.add(11, 2.5, 5), o.add(0, 0.5, 5));
                    case "hero" -> tp(o.add(4.2, 0.2, 4.2), o.add(0, 1.6, 4.6));
                    case "ten" -> tp(o.add(10, 1, 3), o.add(0, 1, 3));
                    // Four and a half blocks from the 10-block dummy, three-quarter view.
                    case "impact" -> tp(o.add(3.2, 1.7, 6.8), o.add(0, 0.8, 10));
                    // A second player watching five casters from the front.
                    // Three-quarter view across the hero casters towards the 10-block dummy.
                    case "herocam" -> tp(o.add(8.5, 3.2, -1.5), o.add(0, 1.2, 5.5));
                    // Over the Soul Extinctor caster's shoulder, so the HUD frame shows the scene too.
                    case "hudcam" -> tp(o.add(-1.9, 0, -1.4), o.add(-0.6, 1.5, 8));
                    case "raids" -> tp(o.add(10, 2.3, -4.5), o.add(0, 1.1, 4.6));
                    case "powerups" -> tp(o.add(0, 1.1, -10.4), o.add(0, 1.1, 1.5));
                    case "weapons" -> tp(o.add(0, 1.05, -5.5), o.add(0, 1.10, 1.5));
                    case "weapons-observer" -> tp(o.add(-4.3, 1.3, -7.5), o.add(0, 1.15, 1.5));
                    case "powerups-dual" -> tp(o.add(0, .95, -3.6), o.add(0, 1.1, 1.5));
                    case "powerup-close-0", "powerup-close-1", "powerup-close-2", "powerup-close-3", "powerup-close-4" -> {
                        double x = LookScenes.POWER_SPACING * (3.5 - (preset.charAt(preset.length() - 1) - '0'));
                        yield tp(o.add(x + 1.2, .1, -2.3), o.add(x, 1.0, 1.5));
                    }
                    case "forms" -> tp(o.add(.25, .1, -3.0), o.add(0, -.5, 1.5));
                    case "forms-crowd" -> tp(o.add(.25, .3, -4.2), o.add(0, -.2, 1.5));
                    case "forms-crowd-back" -> tp(o.add(.25, 1.2, 7.8), o.add(0, .3, 1.5));
                    case "souls" -> tp(o.add(.25, .15, -3.1), o.add(0, -.45, 1.5));
                    case "souls-back" -> tp(o.add(-.25, .45, 6.1), o.add(0, -.3, 1.5));
                    case "dodges" -> tp(o.add(0, 2.5, -2.5), o.add(0, .8, 4.2));
                    case "exceeds" -> tp(o.add(0, .9, -4.6), o.add(0, 1.15, 1.6));
                    case "exceeds-back" -> tp(o.add(0, 1.1, 7.6), o.add(0, 1.15, 1.6));
                    case "exceeds-flight" -> tp(o.add(0, 1.4, -4.6), o.add(0, 1.5, 1.6));
                    case "exceeds-flight-back" -> tp(o.add(0, 1.8, 7.6), o.add(0, 1.5, 1.6));
                    case "reactions" -> tp(o.add(0, 1.3, -2.5), o.add(0, 1.1, 4.8));
                    case "travel" -> tp(o.add(0, 1.9, -1.6), o.add(0, .7, 4.5));
                    case "teachers" -> tp(o.add(0, 1.8, 1), o.add(0, 1.6, 6));
                    case "dragon" -> tp(o.add(-5, 5, -5), o.add(0, 4.5, 16));
                    case "forms-side" -> tp(o.add(7, .5, 8.5), o.add(0, -.1, 1.5));
                    case "poses" -> tp(o.add(0, 1.6, -2.5), o.add(0, 1.3, 6));
                    case "front" -> tp(o.add(0, 1.4, -1.5), o.add(0, 1.2, 4));
                    default -> tp(o.add(6.5, 1, -3.5), o.add(0, 1, 3.5));
                };
        server(mc, cmd);
    }

    private static String tp(Vec3 at, Vec3 facing) {
        if (facing == null) return String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f 0 0", at.x, at.y, at.z);
        return String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f facing %.3f %.3f %.3f",
                at.x, at.y, at.z, facing.x, facing.y, facing.z);
    }

    private static void runRealms(Minecraft mc) {
        if (mc.player == null) return;
        if (realmStep >= REALMS.length) {
            String report = String.format(Locale.ROOT, "spirit sky frames=%d avgMs=%.4f budgetMs=0.5 result=%s",
                    com.arcaneguilds.world.spirit.client.SpiritSky.frames(),
                    com.arcaneguilds.world.spirit.client.SpiritSky.averageMillis(),
                    com.arcaneguilds.world.spirit.client.SpiritSky.frames() > 0
                            && com.arcaneguilds.world.spirit.client.SpiritSky.averageMillis() <= .5 ? "PASS" : "FAIL");
            log(report);
            try {
                Files.createDirectories(root());
                Files.writeString(root().resolve("realms-skycost.txt"), report + "\n");
            } catch (java.io.IOException e) {
                log("could not write realms-skycost.txt: " + e);
            }
            finish(mc);
            return;
        }
        String[] shot = REALMS[realmStep];
        if (realmWait < 0) {
            mc.options.hideGui = true;
            String name = mc.player.getGameProfile().getName();
            // the first visit to each dimension places its builds
            if (realmStep == 0 || !shot[1].equals(REALMS[realmStep - 1][1]))
                server(mc, (shot[1].equals("tartaros") ? "tartaros send " : "spiritworld send ") + name);
            server(mc, String.format(Locale.ROOT, "execute in arcaneguilds:%s run tp @a %s %s %s %s %s",
                    shot[1], shot[2], shot[3], shot[4], shot[5], shot[6]));
            boolean third = shot[0].endsWith("-3p");      // the camera stands in the fight, seen from behind
            server(mc, third ? "gamemode survival @a" : "gamemode spectator @a");
            mc.options.setCameraType(third ? net.minecraft.client.CameraType.THIRD_PERSON_BACK : net.minecraft.client.CameraType.FIRST_PERSON);
            if (shot.length > 7) for (String cmd : shot[7].split(" ; ")) server(mc, cmd);
            lockedYaw = Float.parseFloat(shot[5]);
            lockedPitch = Float.parseFloat(shot[6]);
            locked = true;
            boolean newDimension = realmStep == 0 || !shot[1].equals(REALMS[realmStep - 1][1]);
            realmWait = newDimension ? 300 : 60;
            if (realmStep == 0) com.arcaneguilds.world.spirit.client.SpiritSky.resetCost();
            return;
        }
        if (realmWait == 20 && shot.length > 8) server(mc, shot[8]);
        if (--realmWait > 0) return;
        Path dir = root().resolve("realms");
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(dir);
            image.writeToFile(dir.resolve(shot[0] + ".png").toFile());
            log("captured realms/" + shot[0] + " in " + mc.level.dimension().location());
        } catch (java.io.IOException e) {
            log("could not save " + shot[0] + ": " + e);
        }
        if (shot[0].endsWith("-3p")) {
            server(mc, "tartaros boss reset");
            server(mc, "gamemode spectator @a");
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        realmStep++;
        realmWait = -1;
    }

    private static void finish(Minecraft mc) {
        stage = Stage.DONE;
        try {
            Files.createDirectories(root());
            Files.writeString(root().resolve("DONE"), "ticks=" + ticks + "\n");
        } catch (java.io.IOException e) {
            log("could not write DONE: " + e);
        }
        log("all captures saved under " + root());
        mc.stop();
    }

    /** Runs a command on the integrated server with full permission (no cheats setting needed). */
    private static void server(Minecraft mc, String command) {
        var server = mc.getSingleplayerServer();
        if (server == null) return;
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }

    private static void createWorld(Minecraft mc) {
        String name = "fc-bench-" + System.currentTimeMillis();
        var settings =
                new LevelSettings(
                        name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(),
                        WorldDataConfiguration.DEFAULT);
        var options = new WorldOptions(20261206L, false, false);
        Function<HolderLookup.Provider, WorldDimensions> dims =
                p -> p.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions();
        // The parameter list of createFreshLevel moved between versions; match it by type.
        Object flows = mc.createWorldOpenFlows();
        for (Method m : flows.getClass().getMethods()) {
            if (!m.getName().equals("createFreshLevel")) continue;
            Class<?>[] types = m.getParameterTypes();
            Object[] args = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                Class<?> t = types[i];
                if (t == String.class) args[i] = name;
                else if (t == LevelSettings.class) args[i] = settings;
                else if (t == WorldOptions.class) args[i] = options;
                else if (t == Function.class) args[i] = dims;
                else if (Screen.class.isAssignableFrom(t)) args[i] = new TitleScreen();
            }
            try {
                m.invoke(flows, args);
                return;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Could not create the bench world", e);
            }
        }
        throw new IllegalStateException("WorldOpenFlows.createFreshLevel not found");
    }
}
