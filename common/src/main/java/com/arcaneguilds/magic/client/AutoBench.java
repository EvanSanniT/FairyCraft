package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;
import com.arcaneguilds.world.edolas.vehicle.VehiclePart;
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
    /** Edolas E1.2: only the sky shots (day, dusk, night from five headings) and the sky's frame cost. */
    static final boolean EDOLAS_ONLY = Boolean.getBoolean("fairycraft.benchEdolasOnly");
    private static final boolean VEHICLES_ONLY = "1".equals(System.getenv("FAIRYCRAFT_BENCH_VEHICLES"));
    private static final VehicleFrame[] ENGINEERING_FRAMES = {
            VehicleFrame.MAGIC_MOBILE, VehicleFrame.FOUR_WHEEL, VehicleFrame.MAGIC_BIKE, VehicleFrame.RIVER_BOAT,
            VehicleFrame.PARTY_AIRSHIP, VehicleFrame.SUBMARINE, VehicleFrame.DUNE_GLIDER
    };
    private static int engineeringStep = -1, engineeringWait;
    private static final String[][] SKY_TIMES = {{"day", "6000"}, {"afternoon", "8000"}, {"golden", "12100"}, {"sunset", "12800"}, {"dusk", "13300"}, {"night", "18000"}};
    private static final float[][] SKY_VIEWS = {{-90, -30}, {0, -30}, {90, -30}, {180, -30}, {0, -89}};
    private static final String[] SKY_VIEW_NAMES = {"east", "south", "west", "north", "up"};
    private static int skyStep, skyWait = -1;
    // E1 exit gate: a scripted playthrough (gate in, /spawn home, die in Edolas and respawn there).
    private static int journeyStep = -1, journeyWait;
    private static final StringBuilder journeyLog = new StringBuilder();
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
            // the Cube's outside: the block of water, its rock crust, the beast's maw and legs
            {"tartaros-cube-front", "tartaros", "0.5", "122", "34.5", "180", "14"},
            {"tartaros-cube-maw", "tartaros", "-34.5", "88", "8.5", "221", "-2"},
            {"tartaros-cube-legs", "tartaros", "62.5", "66", "-8.5", "134", "-14"},
            {"tartaros-cube-west", "tartaros", "-95.5", "118", "-69.5", "-90", "4"},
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
            // the Sky Bank, built by the first row's command with its anchor at 3000 220 3000
            {"bank-approach", "overworld", "3000.5", "238", "3080.5", "180", "8", "skybank build at 3000 220 3000"},
            {"bank-aerial", "overworld", "3072.5", "290", "3072.5", "135", "32"},
            {"bank-arrival", "overworld", "3000.5", "221.6", "3029.5", "180", "-10"},
            {"bank-portico", "overworld", "3008.5", "225", "3017.5", "160", "-28"},
            {"bank-hall", "overworld", "3000.5", "226", "3006.5", "180", "4"},
            {"bank-tellers", "overworld", "3002.5", "225.6", "2988.5", "180", "6"},
            {"bank-dome-up", "overworld", "3000.5", "225", "2993.5", "180", "-82"},
            {"bank-balcony", "overworld", "3016.5", "232", "3005.5", "125", "14"},
            {"bank-stairs", "overworld", "3016.5", "225.6", "2983.5", "0", "40"},
            {"bank-vault-door", "overworld", "3000.5", "207.6", "3011.5", "180", "2"},
            {"bank-vault", "overworld", "3010.5", "213", "2999.5", "135", "28"},
            {"bank-towers", "overworld", "2948.5", "252", "3044.5", "-140", "8"},
            {"bank-garden", "overworld", "3040.5", "224", "3010.5", "180", "16"},
            {"bank-pavilion", "overworld", "2952.5", "227", "3026.5", "125", "8"},
            {"bank-below", "overworld", "3034.5", "140", "3064.5", "150", "-38"},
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
        {PlayerMenuScreen.Tab.ARMOUR, com.arcaneguilds.magic.School.ICE_MAKE, "armour-personal"},
        {PlayerMenuScreen.Tab.ARMOUR, com.arcaneguilds.magic.School.SWORD_MAGIC, "armour-requip"},
        // Holder items (Evan, Dec 24): a gun mage's shelf, the bar of the gun in hand, and the HUD.
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.GUNS_MAGIC, "gun"},
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.GUNS_MAGIC, "gun"},
        {null, com.arcaneguilds.magic.School.GUNS_MAGIC, "gun"},
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.CARD_MAGIC, "card"},
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.CARD_MAGIC, "card"},
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.GRAVITY_SWORD, "sword"},
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.GRAVITY_SWORD, "sword"},
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.SEITH_MAGIC, "doll"},
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.EDOLAS_STAVES, "staff"},
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.CELESTIAL_SPIRIT, "key"},
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.CELESTIAL_SPIRIT, "key"},
        {PlayerMenuScreen.Tab.ARSENAL, com.arcaneguilds.magic.School.SWORD_MAGIC, "requip"},
        {PlayerMenuScreen.Tab.TECHNIQUES, com.arcaneguilds.magic.School.SWORD_MAGIC, "requip"},
        {PlayerMenuScreen.Tab.GUIDE, com.arcaneguilds.magic.School.FIRE, "gear:2"},
        // The Guidebook: "chapter:page".
        {PlayerMenuScreen.Tab.GUIDE, com.arcaneguilds.magic.School.FIRE, "controls:0"},
        {PlayerMenuScreen.Tab.GUIDE, com.arcaneguilds.magic.School.FIRE, "ranks:0"},
        {PlayerMenuScreen.Tab.GUIDE, com.arcaneguilds.magic.School.FIRE, "schools:2"},
        {PlayerMenuScreen.Tab.GUIDE, com.arcaneguilds.magic.School.FIRE, "schools:5"},
        {PlayerMenuScreen.Tab.GUIDE, com.arcaneguilds.magic.School.FIRE, "quests:4"},
        // Evan (Dec 20): the inventory's FairyCraft armour and cosmetic columns.
        {null, com.arcaneguilds.magic.School.ICE_MAKE, "armour-inventory"},
        // Phase 4 Part 10: HUD readability contact sheet at GUI scales 2, 3, and 4.
        {null, com.arcaneguilds.magic.School.ICE_MAKE, "hud-s2"},
        {null, com.arcaneguilds.magic.School.ICE_MAKE, "hud-s3"},
        {null, com.arcaneguilds.magic.School.ICE_MAKE, "hud-s4"},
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

    /** Holds the camera at this angle. */
    static void aim(float yaw, float pitch) {
        lockedYaw = yaw;
        lockedPitch = pitch;
        locked = true;
    }

    static boolean running() {
        return ENABLED && (stage == Stage.SETTLE || stage == Stage.RUN);
    }

    static void init() {
        if (!ENABLED) return;
        ClientTickEvent.CLIENT_POST.register(AutoBench::tick);
    }

    /** Every Celestial spirit's body, then the four canon behaviours. */
    private static void spiritJobs(Path root) {
        // Evan (Dec 20): every Celestial spirit's own body, eight per page, beside a mage for scale.
        for (int page = 0; page * 8 < LookScenes.SPIRITS.length; page++) {
            final int p = page;
            jobs.add(new Job("spirits-" + p, "powerups", () -> {
                LookScenes.removeFormers();
                LookScenes.dualModesClose = false;
                LookScenes.powerErupt = false;
                LookScenes.dragonForceElements = false;
                LookScenes.originBench = false;
                LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("spirits-" + p));
                LookScenes.spiritPage = p;
            }));
        }
        // Phase 4 Part 2: canon spirit behaviours (0=Horologium shelter, 1=Aquarius wave, 2=Virgo dig, 3=Gemini copy).
        for (int cp = 0; cp < 4; cp++) {
            final int p = cp;
            jobs.add(new Job("spirits-canon-" + p, "spirits-canon", () -> {
                LookScenes.removeFormers();
                LookScenes.dualModesClose = false;
                LookScenes.powerErupt = false;
                LookScenes.dragonForceElements = false;
                LookScenes.originBench = false;
                LookScenes.spiritCanonPage = p;
                LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("spirits-canon-" + p));
            }));
        }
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
            if (ledgerStep < 0 && menuStep < 0 && mc.screen != null && !(mc.screen instanceof StaffScreen) && !(mc.screen instanceof com.arcaneguilds.crate.client.CrateScreen)
                    && !ContentBench.ONLY && !BossFightBench.ONLY && !RelicBench.ONLY && !CurseBench.ONLY && !EntranceBench.ONLY && !StyleBench.ONLY && !PandemoniumBench.ONLY && !VaultBench.ONLY && !SkyLabyrinthBench.ONLY && !((PetBench.ONLY || GemBench.ONLY) && (mc.screen instanceof PlayerMenuScreen || mc.screen instanceof com.arcaneguilds.gem.client.GemShopScreen))) {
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
                if (HUD_ONLY) {
                    server(mc, "gamemode survival @a");
                    server(mc, "fc magic set @p fire");
                    wait = 200;
                } else if (VEHICLES_ONLY) engineeringStep = 0;
                else plan();
                stage = Stage.RUN;
            }
            case RUN -> {
                if (HUD_ONLY) {
                    mc.options.hideGui = false;
                    if (--wait > 0) return;
                    try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                        Files.createDirectories(root());
                        image.writeToFile(root().resolve("hud.png").toFile());
                    } catch (java.io.IOException e) {
                        log("could not save the HUD: " + e);
                    }
                    finish(mc);
                } else if (GemBench.ONLY) {
                    if (GemBench.tick(mc, root().resolve("gems"))) finish(mc);
                } else if (VaultBench.ONLY) {
                    if (VaultBench.tick(mc, root().resolve("vault"))) finish(mc);
                } else if (EntranceBench.ONLY) {
                    if (EntranceBench.tick(mc, root().resolve("entrances"))) finish(mc);
                } else if (CurseBench.ONLY) {
                    if (CurseBench.tick(mc, root().resolve("curses"))) finish(mc);
                } else if (RelicBench.ONLY) {
                    if (RelicBench.tick(mc, root().resolve("relics"))) finish(mc);
                } else if (PetBench.ONLY) {
                    if (PetBench.tick(mc, root().resolve("pets"))) finish(mc);
                } else if (SkyLabyrinthBench.ONLY) {
                    if (SkyLabyrinthBench.tick(mc, root().resolve("labyrinth"))) finish(mc);
                } else if (PandemoniumBench.ONLY) {
                    if (PandemoniumBench.tick(mc, root().resolve("pandemonium"))) finish(mc);
                } else if (StyleBench.ONLY) {
                    if (StyleBench.tick(mc, root().resolve("styles"))) finish(mc);
                } else if (BossFightBench.ONLY) {
                    if (BossFightBench.tick(mc, root().resolve("boss"))) finish(mc);
                } else if (CrateBench.ONLY) {
                    if (CrateBench.tick(mc, root().resolve("crates"))) finish(mc);
                } else if (ContentBench.ONLY) {
                    if (ContentBench.tick(mc, root().resolve("content"))) finish(mc);
                } else if (EventsBench.ONLY) {
                    if (EventsBench.tick(mc, root().resolve("events"))) finish(mc);
                } else if (engineeringStep >= 0) runEngineering(mc);
                else if (EDOLAS_ONLY) runSky(mc);
                else if (REALMS_ONLY) runRealms(mc);
                else run(mc);
            }
            case DONE -> {}
        }
    }

    /** Frame times only: a crowd casting at each "Magic effects" setting, then one spell of every kind to look at. */
    /** One picture of the screen as a player sees it, to check the pack's other mods against our panels. */
    private static final boolean HUD_ONLY = "1".equals(System.getenv("FC_BENCH_HUD"));
    private static final boolean LAG_ONLY = "1".equals(System.getenv("FC_BENCH_LAG"));

    private static void planLag(Path root) {
        // The first pass only warms up the compiler and the driver; the ones after it count.
        for (String name : java.util.List.of("warm-up", "no-magic", "minimal", "balanced", "full", "no-magic-2", "full-2")) {
            var level = name.startsWith("no-magic") ? null : name.equals("minimal") ? FxBudget.Level.MINIMAL
                    : name.equals("balanced") ? FxBudget.Level.BALANCED : FxBudget.Level.FULL;
            jobs.add(new Job("lag-" + name, "crowd-20", () -> LookScenes.crowd20 =
                    new CrowdLoadScene(Minecraft.getInstance(), LookBench.origin(), root.resolve("lag"), name, level)));
        }
        var kinds = new java.util.HashSet<String>();
        var ids = new java.util.HashSet<String>();
        for (var look : com.arcaneguilds.magic.kit.CasterLookTable.LOOKS.values()) if (kinds.add("c" + look.kind())) ids.add(look.id());
        for (var look : com.arcaneguilds.magic.kit.SlayerLookTable.LOOKS.values()) if (kinds.add("s" + look.kind())) ids.add(look.id());
        jobs.add(new Job("lag-looks", "hero", () -> LookBench.catalog(root.resolve("lag-looks"), move -> ids.contains(move.id()))));
        jobs.add(new Job("lag-powerups", "powerups", () -> LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("lag-powerups"))));
        jobs.add(new Job("lag-seals", "caster", () -> LookBench.show(LookScenes.Scene.SEALS, root.resolve("lag-seals"))));
    }

    private static void plan() {
        Path root = root();
        if ("1".equals(System.getenv("FC_BENCH_CELESTIAL_REQUIP"))) {
            String only = System.getenv("FAIRYCRAFT_BENCH_ONLY");
            for (int page = 0; page * 8 < LookScenes.SPIRITS.length; page++) {
                final int p = page;
                String name = "spirits-" + p;
                if (only != null && !only.isBlank() && !name.contains(only)) continue;
                jobs.add(new Job(name, "powerups", () -> {
                    LookScenes.removeFormers();
                    LookScenes.dualModesClose = false;
                    LookScenes.powerErupt = false;
                    LookScenes.dragonForceElements = false;
                    LookScenes.originBench = false;
                    LookBench.show(LookScenes.Scene.POWERUPS, root.resolve(name));
                    // show resets the formers on a scene change, clearing spiritPage.
                    LookScenes.spiritPage = p;
                }));
            }
            for (int p = 0; p < 7; p++) {
                final String rmode = "requip-" + p;
                String f = "wardrobe-" + rmode, b = f + "-back";
                if (only == null || only.isBlank() || f.contains(only))
                    addWardrobeJob(jobs, root, f, "wardrobe-close-front", rmode);
                if (only == null || only.isBlank() || b.contains(only))
                    addWardrobeJob(jobs, root, b, "wardrobe-close-back", rmode);
            }
            if (only == null || only.isBlank() || "wardrobe-requip-swap".contains(only))
                addWardrobeJob(jobs, root, "wardrobe-requip-swap", "wardrobe-close-front", "requip-swap");
            for (int p = 0; p < 4; p++) {
                final String smode = "stardress-" + p;
                String f = "wardrobe-" + smode, b = f + "-back";
                if (only == null || only.isBlank() || f.contains(only))
                    addWardrobeJob(jobs, root, f, "wardrobe-close-front", smode);
                if (only == null || only.isBlank() || b.contains(only))
                    addWardrobeJob(jobs, root, b, "wardrobe-close-back", smode);
            }
            return;
        }
        if ("1".equals(System.getenv("FC_BENCH_MENUS"))) return;       // no spells: straight to the Ledger and menus
        if ("1".equals(System.getenv("FC_BENCH_TRAVEL"))) {     // the movement forms alone
            for (int page = 0; page < 3; page++) {
                int p = page;
                jobs.add(new Job("travel-" + p, "travel", () -> {
                    LookScenes.removeTravelers();
                    LookScenes.travelPage = p;
                    LookBench.show(LookScenes.Scene.TRAVEL, root.resolve("travel-" + p));
                }));
            }
            return;
        }
        if (System.getenv("FC_BENCH_HELD") != null) {
            heldJobs(root, System.getenv("FC_BENCH_HELD"));
            return;
        }
        if ("1".equals(System.getenv("FC_BENCH_P8_GEAR"))) {
            // What the decoy, dagger, orbit and star chart spells leave in the world.
            addWardrobeJob(jobs, root, "lingers", "hero", "lingers");
            for (int page = 0; page < LookScenes.GEAR_SAMPLES.length / 3; page++) {
                String mode = "gear-" + page;
                boolean back = page == 5;  // staffs, blades and mauls hang on the back
                addWardrobeJob(jobs, root, mode, back ? "wardrobe-close-back" : "wardrobe-close-front", mode);
                addWardrobeJob(jobs, root, mode + "-3q", "wardrobe-close-3q", mode);
            }
            return;
        }
        if ("1".equals(System.getenv("FC_BENCH_EXCEEDS"))) {
            exceedMoves(root);
            if (!"1".equals(System.getenv("FC_BENCH_EXCEED_MOVES"))) exceedLooks(root);
            return;
        }
        if ("1".equals(System.getenv("FC_BENCH_GROW"))) {
            jobs.add(new Job("grow-clear", "show-front", () -> server(Minecraft.getInstance(), "kill @e[type=minecraft:armor_stand]")));
            for (int stage = 1; stage <= com.arcaneguilds.magic.cosmetic.GrowingLooks.STAGES; stage++) {
                addWardrobeJob(jobs, root, "grow-" + stage, "show-front", "grow-" + stage);
                addWardrobeJob(jobs, root, "grow-" + stage + "-back", "show-back", "grow-" + stage);
            }
            return;
        }
        if ("1".equals(System.getenv("FC_BENCH_SHOW"))) {
            jobs.add(new Job("show-clear", "show-front", () -> server(Minecraft.getInstance(), "kill @e[type=minecraft:armor_stand]")));
            // Items from the show: the everyday look from both sides, then every trick with each of its outcomes.
            for (int page = 0; page < LookScenes.showPages(); page++) {
                addWardrobeJob(jobs, root, "show-" + page, "show-front", "show-" + page);
                addWardrobeJob(jobs, root, "show-" + page + "-back", "show-back", "show-" + page);
                for (int v = 0; v < 3; v++) addWardrobeJob(jobs, root, "trick-" + page + "-" + v, "show-front", "trick-" + page + "-" + v);
            }
            return;
        }
        if (LAG_ONLY) {
            planLag(root);
            return;
        }
        String auditSchools = System.getenv("FC_AUDIT_SCHOOLS");
        if (auditSchools != null && !auditSchools.isBlank()) {
            boolean live = "1".equals(System.getenv("FC_LIVE"));
            for (String school : auditSchools.split(",")) {
                String schoolId = "arcaneguilds:" + school;
                String name = "audit-" + school;
                jobs.add(new Job(name, "side", () -> {
                    if (live) LivePlaytest.start(schoolId, root.resolve(name));
                    else LookBench.catalog(root.resolve(name), move -> move.school().equals(schoolId));
                }));
            }
            return;
        }

        // Phase 4 Part 6 review mode: only the Slayer moves that now work like the show (fast, close and side).
        if ("1".equals(System.getenv("FC_BENCH_P6_SLAYERS"))) {
            Predicate<MoveDef> p6 = move -> com.arcaneguilds.magic.client.fx.SlayerShapes.SPECS.containsKey(move.id())
                    || "arcaneguilds:lightning_flame_dragons_brilliant_flame".equals(move.id());
            jobs.add(new Job("p6-close", "hero", () -> LookBench.catalog(root.resolve("p6-close"), p6)));
            jobs.add(new Job("p6-side", "side", () -> LookBench.catalog(root.resolve("p6-side"), p6)));
            // No early return: the rest of the bench (budgets, menus, catalogs) still has to run and pass.
        }

        // Phase 4 Part 7 review mode: the branch magic/p4-looks-<school> captures that school's spells; the slayers,
        // souls, holders and casters branches (several schools) capture one spell of each motion, because all would not fit the job.
        String looks = System.getenv("FC_BENCH_LOOKS");
        if (looks != null && looks.startsWith("magic/p4-looks-")) {
            String school = "arcaneguilds:" + looks.substring("magic/p4-looks-".length());
            Predicate<MoveDef> shown;
            var table = school.endsWith(":slayers") ? com.arcaneguilds.magic.kit.SlayerLookTable.LOOKS
                    : school.endsWith(":souls") ? com.arcaneguilds.magic.kit.SoulLookTable.LOOKS
                    : school.endsWith(":holders") ? com.arcaneguilds.magic.kit.HolderLookTable.LOOKS
                    : school.endsWith(":casters") ? com.arcaneguilds.magic.kit.CasterLookTable.LOOKS : null;
            if (table != null) {
                var kinds = new java.util.HashSet<String>();
                var ids = new java.util.HashSet<String>();
                for (var look : table.values())
                    if (kinds.add(look.kind())) ids.add(look.id());
                shown = move -> ids.contains(move.id());
            } else shown = move -> school.equals(move.school());
            jobs.add(new Job("p7-looks", "hero", () -> LookBench.catalog(root.resolve("p7-looks"), shown)));
            // No early return: budgets, menus and catalogs still have to run and pass.
        }

        // Only the Celestial spirits' bodies and canon behaviours.
        if ("1".equals(System.getenv("FC_BENCH_STARLIGHT"))) {
            // The first scene of a run resets the page it was asked for, so a plain one goes first.
            jobs.add(new Job("warm-up", "hero", () -> LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("warm-up"))));
            spiritJobs(root);
            return;
        }

        // Every Take Over body, six at a time: front, back and running (the four-legged ones), then first person.
        if ("1".equals(System.getenv("FC_BENCH_TAKE_OVER"))) {
            jobs.add(new Job("warm-up", "hero", () -> LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("warm-up"))));
            takeOverJobs(root);
            return;
        }
        // FC_BENCH_DRAGON_FORMS=all (or page numbers): every Dragon Slayer form held, erupting and through its own eyes.
        if (System.getenv("FC_BENCH_DRAGON_FORMS") != null) {
            dragonFormJobs(root, System.getenv("FC_BENCH_DRAGON_FORMS"));
            return;
        }
        if (System.getenv("FC_BENCH_SPELLS") != null) {
            spellJobs(root, System.getenv("FC_BENCH_SPELLS"));
            return;
        }

        // Phase 4 Part 7 review mode: Beast Soul (beast) contact sheets (release + impact).
        if ("1".equals(System.getenv("FC_BENCH_LOOKS_BEAST"))) {
            Predicate<MoveDef> beast = move -> com.arcaneguilds.magic.kit.BeastLookTable.LOOKS.containsKey(move.id());
            jobs.add(new Job("p7-beast", "hero", () -> LookBench.catalog(root.resolve("p7-beast"), beast)));
        }

        // Phase 4 Part 7 review mode: Requip (sword_magic) contact sheets (release + impact).
        if ("1".equals(System.getenv("FC_BENCH_LOOKS_SWORD_MAGIC"))) {
            Predicate<MoveDef> req = move -> com.arcaneguilds.magic.client.fx.RequipShapes.SPECS.containsKey(move.id());
            jobs.add(new Job("p7-sword-magic", "hero", () -> LookBench.catalog(root.resolve("p7-sword-magic"), req)));
        }

        // Step 4.1 items 2-5 review mode (before / after captures).
        String review41 = System.getenv("FC_BENCH_41_REVIEW");
        if (review41 != null && !review41.isEmpty()) {
            String dir = "before".equals(review41) ? "step41-before" : "step41-after";
            Predicate<MoveDef> laneTargets = move -> switch (move.id()) {
                case "arcaneguilds:purple_rain", "arcaneguilds:fire_blast", "arcaneguilds:blue_fire",
                        "arcaneguilds:rainbow_fire_stink_flame",
                        "arcaneguilds:lightning_flame_dragons_brilliant_flame",
                        "arcaneguilds:gravity_change", "arcaneguilds:undrawn_slice_kata",
                        "arcaneguilds:flight_kata",
                        "arcaneguilds:bat_full_swarm", "arcaneguilds:alegria_full_carnival" -> true;
                default -> false;
            };
            jobs.add(new Job(dir, "hero", () -> LookBench.catalog(root.resolve(dir), laneTargets)));
            jobs.add(new Job(dir + "-self", "self-close", () -> LookBench.catalog(root.resolve(dir),
                    move -> "arcaneguilds:beast_arm_iron_bull".equals(move.id())
                            || "arcaneguilds:giant_stomp".equals(move.id()))));
            return;
        }
        // Step 4.1 Ice-Make pilot fast review mode: Lance & Snow Dragon (day+night close+side) + powerups & dual modes.
        if ("1".equals(System.getenv("FC_BENCH_41_PILOT"))) {
            Predicate<MoveDef> pilot = move -> "arcaneguilds:ice_make_lance".equals(move.id())
                    || "arcaneguilds:ice_make_snow_dragon".equals(move.id());
            jobs.add(new Job("pilot-close", "hero", () -> LookBench.catalog(root.resolve("pilot-close"), pilot)));
            jobs.add(new Job("pilot-side", "side", () -> LookBench.catalog(root.resolve("pilot-side"), pilot)));
            jobs.add(new Job("powerups", "powerups", () -> {
                LookScenes.removeFormers();
                LookScenes.dualModesClose = false;
                LookScenes.dragonForceElements = false;
                LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("powerups"));
            }));
            jobs.add(new Job("powerups-dual", "powerups-dual", () -> {
                LookScenes.removeFormers();
                LookScenes.dualModesClose = true;
                LookScenes.dragonForceElements = false;
                LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("powerups-dual"));
            }));
            return;
        }
        // Step 4.17 targeted review mode: captures only the PR #143 review targets quickly.
        if ("1".equals(System.getenv("FC_BENCH_417_REVIEW"))) {
            Predicate<MoveDef> targets = move -> switch (move.id()) {
                case "arcaneguilds:blue_fire", "arcaneguilds:fire_dragons_wing_attack",
                        "arcaneguilds:capricorn_goat_kick", "arcaneguilds:capricorn_guard",
                        "arcaneguilds:cancer_scissor_cut", "arcaneguilds:taurus_axe_smash",
                        "arcaneguilds:aquarius_tidal_wave" -> true;
                default -> false;
            };
            Predicate<MoveDef> sideTargets = move -> switch (move.id()) {
                case "arcaneguilds:blue_fire", "arcaneguilds:fire_dragons_wing_attack" -> true;
                default -> false;
            };
            jobs.add(new Job("step417-close", "hero", () -> LookBench.catalog(root.resolve("step417-close"), targets)));
            jobs.add(new Job("step417-side", "side", () -> LookBench.catalog(root.resolve("step417-side"), sideTargets)));
            jobs.add(new Job("dragon-force-elements", "powerups", () -> {
                LookScenes.removeFormers();
                LookScenes.dualModesClose = false;
                LookScenes.powerErupt = false;
                LookScenes.dragonForceElements = true;
                LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("dragon-force-elements"));
            }));
            for (int i = 0; i < 7; i++) {
                String name = "df-close-" + i;
                jobs.add(new Job(name, "df-close-" + i, () -> {
                    LookScenes.dualModesClose = false;
                    LookScenes.powerErupt = false;
                    LookScenes.dragonForceElements = true;
                    LookBench.show(LookScenes.Scene.POWERUPS, root.resolve(name));
                }));
            }
            return;
        }
        jobs.add(new Job("crowd-20", "crowd-20", () ->
                LookScenes.crowd20 = new CrowdLoadScene(Minecraft.getInstance(), LookBench.origin(), root().resolve("crowd-20"))));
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
        // Step 4.17: close-ups of all 7 Dragon Force elements + Fire Dragon's Wing Attack in normal CI bench.
        jobs.add(new Job("dragon-force-elements", "powerups", () -> {
            LookScenes.removeFormers();
            LookScenes.dualModesClose = false;
            LookScenes.powerErupt = false;
            LookScenes.dragonForceElements = true;
            LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("dragon-force-elements"));
        }));
        // Step 4.8: Second Origin releases and auras, and Celestial spirit companions.
        jobs.add(new Job("second-origin", "powerups", () -> {
            LookScenes.removeFormers();
            LookScenes.dualModesClose = false;
            LookScenes.powerErupt = false;
            LookScenes.dragonForceElements = false;
            LookScenes.armourPage = -1;
            LookScenes.originBench = true;
            LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("second-origin"));
        }));
        // Evan (Dec 20): every FairyCraft armour set worn in 3D, eight per page.
        for (int page = 0; page * 8 < ArmourModels.SETS.length; page++) {
            final int p = page;
            jobs.add(new Job("armour-sets-" + p, "powerups", () -> {
                LookScenes.removeFormers();
                LookScenes.dualModesClose = false;
                LookScenes.powerErupt = false;
                LookScenes.dragonForceElements = false;
                LookScenes.originBench = false;
                LookScenes.armourPage = p;
                LookBench.show(LookScenes.Scene.POWERUPS, root.resolve("armour-sets-" + p));
            }));
        }
        spiritJobs(root);
        jobs.add(new Job("wing-attack-close", "hero", () -> LookBench.catalog(root.resolve("wing-attack-close"),
                move -> "arcaneguilds:fire_dragons_wing_attack".equals(move.id()))));
        jobs.add(new Job("wing-attack-side", "side", () -> LookBench.catalog(root.resolve("wing-attack-side"),
                move -> "arcaneguilds:fire_dragons_wing_attack".equals(move.id()))));
        // Step 4.1 pilot: Ice-Make: Lance and Ice-Make: Snow Dragon close-ups & side views in normal CI bench.
        jobs.add(new Job("pilot-close", "hero", () -> LookBench.catalog(root.resolve("pilot-close"),
                move -> "arcaneguilds:ice_make_lance".equals(move.id())
                        || "arcaneguilds:ice_make_snow_dragon".equals(move.id()))));
        jobs.add(new Job("pilot-side", "side", () -> LookBench.catalog(root.resolve("pilot-side"),
                move -> "arcaneguilds:ice_make_lance".equals(move.id())
                        || "arcaneguilds:ice_make_snow_dragon".equals(move.id()))));
        // Step 4.1 items 2-5 review shots in normal CI bench (centered self-close camera for Iron Bull & Giant Stomp).
        Predicate<MoveDef> step41Lane = move -> switch (move.id()) {
            case "arcaneguilds:purple_rain", "arcaneguilds:fire_blast", "arcaneguilds:blue_fire",
                    "arcaneguilds:rainbow_fire_stink_flame",
                    "arcaneguilds:lightning_flame_dragons_brilliant_flame",
                    "arcaneguilds:gravity_change", "arcaneguilds:undrawn_slice_kata",
                    "arcaneguilds:flight_kata",
                    "arcaneguilds:bat_full_swarm", "arcaneguilds:alegria_full_carnival" -> true;
            default -> false;
        };
        jobs.add(new Job("step41-after", "hero", () -> LookBench.catalog(root.resolve("step41-after"), step41Lane)));
        jobs.add(new Job("step41-self", "self-close", () -> LookBench.catalog(root.resolve("step41-after"),
                move -> "arcaneguilds:beast_arm_iron_bull".equals(move.id())
                        || "arcaneguilds:giant_stomp".equals(move.id()))));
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
            LookScenes.removeTravelers();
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
        exceedLooks(root);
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
        // Step 4.9: one item spell per school (each Legendary item's first spell), for the contact sheet.
        if ("1".equals(System.getenv("FC_BENCH_ITEMS49_REVIEW"))) {
            Predicate<MoveDef> items49 = move -> move.behavior().flag("step49", false) && move.slot() == 1
                    && move.id().equals(firstLegendarySpell(move));
            jobs.add(new Job("items49", "lane", () -> LookBench.catalog(root.resolve("items49"), items49)));
        }
        // Wave B's Prestige move from every school, captured at the same beats as the item spells.
        if ("1".equals(System.getenv("FC_BENCH_POOLS412_REVIEW"))) {
            Predicate<MoveDef> prestige = move -> move.behavior().flag("step412", false)
                    && move.behavior().integer("ladder_prestige", 0) > 0;
            jobs.add(new Job("pools412", "lane", () -> LookBench.catalog(root.resolve("pools412"), prestige)));
        }
        // Last, because it clears the dummies so all five casters stand in one clear row.
        jobs.add(new Job("poses", "poses", () -> {
            server(Minecraft.getInstance(), "kill @e[type=minecraft:armor_stand]");
            LookBench.show(LookScenes.Scene.POSES, root.resolve("poses"));
        }));
        // Step 4.13 close-ups (2-4 players per frame, zero armour-stand clutter):
        // Guild marks (front, 3/4 view for shoulder/thigh, back), 12 capes (4 pages front+back), 12 outfits (4 pages front+back), 8 auras (2 pages).
        for (int p = 0; p < 2; p++) {
            final String mode = "marks-" + p;
            addWardrobeJob(jobs, root, "wardrobe-" + mode, "wardrobe-close-front", mode);
            addWardrobeJob(jobs, root, "wardrobe-" + mode + "-3q", "wardrobe-close-3q", mode);
            addWardrobeJob(jobs, root, "wardrobe-" + mode + "-back", "wardrobe-close-back", mode);
        }
        for (int p = 0; p < 4; p++) {
            final String cmode = "capes-" + p;
            addWardrobeJob(jobs, root, "wardrobe-" + cmode, "wardrobe-close-front", cmode);
            addWardrobeJob(jobs, root, "wardrobe-" + cmode + "-back", "wardrobe-close-back", cmode);
            final String omode = "outfits-" + p;
            addWardrobeJob(jobs, root, "wardrobe-" + omode, "wardrobe-close-front", omode);
            addWardrobeJob(jobs, root, "wardrobe-" + omode + "-back", "wardrobe-close-back", omode);
        }
        for (int p = 0; p < 2; p++) {
            final String amode = "auras-" + p;
            addWardrobeJob(jobs, root, "wardrobe-" + amode, "wardrobe-close-auras", amode);
        }
        // Step 4.13 Requip revamp: all 19 original 3D Requip armours (front + back) + swap effect mid-way.
        for (int p = 0; p < 7; p++) {
            final String rmode = "requip-" + p;
            addWardrobeJob(jobs, root, "wardrobe-" + rmode, "wardrobe-close-front", rmode);
            addWardrobeJob(jobs, root, "wardrobe-" + rmode + "-back", "wardrobe-close-back", rmode);
        }
        addWardrobeJob(jobs, root, "wardrobe-requip-swap", "wardrobe-close-front", "requip-swap");
        jobs.add(new Job("ranks", "poses", () -> {
            LookScenes.removeFormers();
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
        handJobs(root, "beast_arm_iron_bull", "soul_extinctor", "sitri_full", "gargoyle_full", "frog_full", "dolphin_full",
                "weretiger_partial", "goblin_partial", "crab_full");
        // Focused local runs use the same scenes and hooks as the full CI catalog.
        if (Boolean.getBoolean("fairycraft.benchFormsOnly"))
            jobs.removeIf(job -> !job.name.startsWith("forms") && !job.name.startsWith("hand-"));
    }

    /**
     * FC_BENCH_HELD: Holder items in the hand, by name ({@code gun_royal_fiore,key_leo}) or by the start of it ({@code gun_}).
     * Three mages a page from the front and the side; with FC_BENCH_ARMOUR=1 in armour, with FC_BENCH_FIRST=1 each in the player's own hand instead.
     */
    private static void heldJobs(Path root, String wanted) {
        var ids = new java.util.LinkedHashSet<String>();
        for (String want : wanted.split(","))
            for (var school : com.arcaneguilds.magic.MagicKits.active().schools().values())
                for (var item : school.arsenal())
                    if (item.id().startsWith("arcaneguilds:" + want) && HeldItems.model(item.id()) != null) ids.add(item.id());
        LookScenes.heldBench = java.util.List.copyOf(ids);
        log("held " + String.join(" ", ids));
        if (System.getenv("FC_BENCH_FIRST") == null) {
            jobs.add(new Job("held-clear", "show-front", () -> server(Minecraft.getInstance(), "kill @e[type=minecraft:armor_stand]")));
            for (int page = 0; page * 3 < ids.size(); page++)
                for (String view : new String[] {"front", "3q"})
                    addWardrobeJob(jobs, root, "held-" + page + "-" + view, "wardrobe-close-" + view, "held-" + page);
            return;
        }
        for (String id : ids) {
            String name = "held-hand-" + id.substring(id.indexOf(':') + 1);
            jobs.add(new Job(name, "caster", () -> {
                var mc = Minecraft.getInstance();
                server(mc, "gamemode survival @a");
                server(mc, "item replace entity @a weapon.mainhand with minecraft:air");
                mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
                LookScenes.handItem = id;
                LookBench.keepHud = true;
                LookBench.show(LookScenes.Scene.FORMS, root.resolve(name));
            }));
        }
    }

    /** The local player's own hands in each of these forms. */
    private static void handJobs(Path root, String... slugs) {
        for (String slug : slugs) {
            var move = com.arcaneguilds.magic.MagicKits.def("arcaneguilds:" + slug);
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
    }

    /** Evan (Dec 25): Exceeds in clothes and colours their Slayers can pick, from the front, the back and in the air. */
    /** Everything the Exceeds do, five moments of each (Brad, Dec 27 2026). */
    private static void exceedMoves(Path root) {
        for (String what : new String[] {"idle", "signature", "wash", "stretch", "wave", "dance", "walk", "run", "circle", "sit", "doze", "cheer", "flinch",
                "carry", "climb", "dive", "bank", "rush", "summon", "land", "tap"}) {
            boolean air = java.util.Set.of("carry", "climb", "dive", "bank", "rush", "tap").contains(what);
            jobs.add(new Job("exceeds-move-" + what, air ? "exceeds-flight-back" : "exceeds", () -> {
                LookScenes.removeExceeders();
                LookScenes.exceedCarry = air;
                LookScenes.exceedShow = what;
                LookBench.dayOnly = true;
                LookBench.show(LookScenes.Scene.EXCEEDS, root.resolve("exceeds-move-" + what));
            }));
        }
    }

    private static void exceedLooks(Path root) {
        for (int i = 1; i <= 2; i++) {
            int set = i;
            for (String view : new String[] {"", "-back", "-flight-back"}) {
                String id = "exceeds-dressed-" + set + view;
                jobs.add(new Job(id, "exceeds" + view, () -> {
                    LookScenes.removeExceeders();
                    LookScenes.exceedSet = set;
                    LookBench.dayOnly = false;
                    LookScenes.exceedCarry = view.startsWith("-flight");
                    LookBench.show(LookScenes.Scene.EXCEEDS, root.resolve(id));
                }));
            }
        }
    }

    /**
     * FC_BENCH_SPELLS: every spell of the listed schools (or single move names), four mages to a page, seen from the
     * side. The pictures' folder names list the spells. With FC_BENCH_FIRST=1 the player casts them, one to a page, in
     * first person.
     */
    private static void spellJobs(Path root, String wanted) {
        var ids = new java.util.LinkedHashSet<String>();
        for (String want : wanted.split(","))
            for (var m : com.arcaneguilds.magic.MagicKits.active().moves().values())
                if (m.id().equals("arcaneguilds:" + want) || m.school().equals("arcaneguilds:" + want)) ids.add(m.id());
        var all = new java.util.ArrayList<>(ids);
        boolean first = System.getenv("FC_BENCH_FIRST") != null;
        int size = first ? 1 : 4;
        for (int page = 0; page * size < all.size(); page++) {
            var four = java.util.List.copyOf(all.subList(page * size, Math.min(all.size(), page * size + size)));
            String name = String.format(java.util.Locale.ROOT, "spells-%02d", page);
            log(name + " " + String.join(" ", four));
            jobs.add(new Job(name, first ? "caster" : "spells", () -> {
                LedgerEffects.setLow(false);
                LookBench.dayOnly = true;
                LookBench.show(LookScenes.Scene.SPELLS, root.resolve(name));
                LookScenes.spells = four;
                LookScenes.spellsByPlayer = first;
                if (first) {    // hands only show in survival, with nothing in them
                    var mc = Minecraft.getInstance();
                    server(mc, "gamemode survival @a");
                    server(mc, "item replace entity @a weapon.mainhand with minecraft:air");
                    mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
                    LookBench.keepHud = true;
                }
            }));
        }
    }

    private static void dragonFormJobs(Path root, String wanted) {
        String views = System.getenv().getOrDefault("FC_BENCH_FORM_VIEWS", "held,erupt,own");
        for (String view : views.split(","))
            for (int p = 0; p * 3 < LookScenes.DRAGON_FORMS.length; p++) {
                int page = p;
                if (!wanted.equals("all") && !java.util.Arrays.asList(wanted.split(",")).contains("" + p)) continue;
                String name = "forms-" + view + "-" + p;
                jobs.add(new Job(name, view.equals("own") ? "caster" : "dragon-forms", () -> {
                    LedgerEffects.setLow(views.contains("low"));
                    LookScenes.removeFormers();
                    LookScenes.powerErupt = view.equals("erupt");
                    LookScenes.formsOwn = view.equals("own");
                    LookScenes.formsPoses = view.equals("poses");
                    LookBench.dayOnly = !view.equals("held");
                    if (view.equals("own")) {
                        var mc = Minecraft.getInstance();
                        server(mc, "gamemode survival @a");
                        server(mc, "item replace entity @a weapon.mainhand with minecraft:air");
                        mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
                        LookBench.keepHud = true;
                    }
                    LookBench.show(LookScenes.Scene.POWERUPS, root.resolve(name));
                    LookScenes.formsPage = page;
                }));
            }
    }

    private static void takeOverJobs(Path root) {
        var all = new java.util.ArrayList<String>(java.util.List.of("beast_arm_iron_bull", "beast_soul_lizardman",
                "beast_soul_full", "satan_soul_full", "animal_soul_harpy", "animal_soul_cat"));
        for (String soul : com.arcaneguilds.magic.client.fx.SoulShapes.SLUGS) all.add(soul + "_full");
        for (String soul : new String[] {"weretiger", "wolf", "sitri", "gargoyle", "fox", "rhino"}) all.add(soul + "_partial");
        String only = System.getenv("FC_BENCH_TAKE_OVER_PAGES");
        if ("hands".equals(only)) {
            handJobs(root, "beast_arm_iron_bull", "weretiger_partial", "satan_soul_full", "wolf_full", "fox_full", "gorilla_full");
            var cast = java.util.Set.of("beast_arm_black_bull", "beast_arm_bear", "animal_soul_rabbit_kick", "animal_soul_bird_dive",
                    "evil_spark", "weretiger_pounce", "animal_soul_cat_claw", "beast_arm_tail_sweep");
            jobs.add(new Job("take-over-spells", "hero", () -> LookBench.catalog(root.resolve("take-over-spells"),
                    move -> cast.contains(move.id().substring(move.id().indexOf(':') + 1)))));
            return;
        }
        for (int page = 0; page * 6 < all.size(); page++) {
            if (only != null && !java.util.List.of(only.split(",")).contains("" + page)) continue;
            var six = all.subList(page * 6, Math.min(all.size(), page * 6 + 6)).stream()
                    .map(s -> "arcaneguilds:" + s).toArray(String[]::new);
            for (String view : new String[] {"front", "back", "run"}) {
                String name = "take-over-" + page + "-" + view;
                jobs.add(new Job(name, view.equals("back") ? "forms-crowd-back" : "forms-crowd", () -> {
                    LedgerEffects.setLow(false);
                    LookScenes.removeFormers();
                    LookBench.show(LookScenes.Scene.FORMS, root.resolve(name));
                    LookScenes.formCrowd = true;
                    LookScenes.crowd = six;
                    TakeOverWorn.benchRun = view.equals("run");
                }));
            }
        }
    }

    private static void addWardrobeJob(java.util.Collection<Job> list, Path root, String jobName, String cam, String mode) {
        list.add(new Job(jobName, cam, () -> {
            LookScenes.removeFormers();
            LookScenes.dualModesClose = false;
            LookScenes.powerErupt = false;
            LookScenes.dragonForceElements = false;
            LookScenes.originBench = false;
            LookScenes.armourPage = -1;
            LookScenes.spiritPage = -1;
            LookBench.show(LookScenes.Scene.POWERUPS, root.resolve(jobName));
            // show resets the formers on a scene change, including the wardrobe selection.
            LookScenes.wardrobeBench = mode;
        }));
    }

    private static void run(Minecraft mc) {
        if (LivePlaytest.running()) LivePlaytest.tick(mc);
        if (job != null && started && LookScenes.crowd20 != null) {
            var crowd = LookScenes.crowd20;
            if (!crowd.tick(mc)) return;
            LookScenes.crowd20 = null;
            String report = crowd.finish(mc);
            log("crowd-20\n" + report);
            if (LAG_ONLY) log("LAGROW " + crowd.row());
            else try {
                Files.writeString(root().resolve("crowd-20/budget.txt"), report);
            } catch (java.io.IOException e) {
                log("could not write crowd-20 budget: " + e);
            }
            job = null;
        }
        if (job != null && started) {
            boolean busy = LookBench.capturing() || LivePlaytest.running();
            if (busy && --wait > 0) return;
            if (busy) {
                log("gave up on " + job.name + " (no progress)");
                if (job.name.startsWith("audit-"))
                    throw new IllegalStateException("Spell audit bench timed out: " + job.name);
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
            if (job.name.startsWith("powerups") || job.name.startsWith("dragon-force-") || job.name.startsWith("df-close-")) {
                log(job.name + " formcost " + LedgerEffects.formCostReport());
                LookScenes.dragonForceElements = false;
            }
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
                if (System.getenv("FC_AUDIT_SCHOOLS") == null
                        && !LAG_ONLY
                        && !"1".equals(System.getenv("FC_BENCH_P8_GEAR"))
                        && !"1".equals(System.getenv("FC_BENCH_CELESTIAL_REQUIP"))
                        && !"1".equals(System.getenv("FC_BENCH_TAKE_OVER"))
                        && !"1".equals(System.getenv("FC_BENCH_EXCEEDS"))
                        && !Boolean.getBoolean("fairycraft.benchFormsOnly")
                        && !"1".equals(System.getenv("FC_BENCH_41_PILOT"))
                        && (System.getenv("FC_BENCH_41_REVIEW") == null || System.getenv("FC_BENCH_41_REVIEW").isEmpty())) {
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
        wait = 20 * 60 * (job.name.startsWith("audit-") ? 25 : 8);
    }

    private static void runSky(Minecraft mc) {
        int shots = SKY_TIMES.length * SKY_VIEWS.length;
        if (skyStep >= shots) {
            String report = String.format(Locale.ROOT, "frames=%d avgMs=%.4f budgetMs=0.5 result=%s",
                    com.arcaneguilds.world.edolas.client.EdolasSky.frames(),
                    com.arcaneguilds.world.edolas.client.EdolasSky.averageMillis(),
                    com.arcaneguilds.world.edolas.client.EdolasSky.frames() > 0
                            && com.arcaneguilds.world.edolas.client.EdolasSky.averageMillis() <= .5 ? "PASS" : "FAIL");
            if (journeyStep < 0) {
                log("skycost " + report);
                try {
                    Files.createDirectories(root());
                    Files.writeString(root().resolve("skycost.txt"), report + "\n");
                } catch (java.io.IOException e) {
                    log("could not write skycost.txt: " + e);
                }
                journeyStep = 0;
                journeyWait = 0;
                if (Boolean.getBoolean("fairycraft.benchSkyOnly")) {  // just the sky shots, for quick looks
                    finish(mc);
                    return;
                }
            }
            runJourney(mc);
            return;
        }
        var time = SKY_TIMES[skyStep / SKY_VIEWS.length];
        var view = SKY_VIEWS[skyStep % SKY_VIEWS.length];
        String file = time[0] + "-" + SKY_VIEW_NAMES[skyStep % SKY_VIEWS.length] + ".png";
        if (skyWait < 0) {
            mc.options.hideGui = true;
            server(mc, "time set " + time[1]);
            server(mc, String.format(Locale.ROOT, "execute in arcaneguilds:edolas run tp @a 0.5 230 0.5 %.0f %.0f", view[0], view[1]));
            lockedYaw = view[0];
            lockedPitch = view[1];
            locked = true;
            // The first shot waits for the dimension change and the chunks around the camera.
            skyWait = skyStep == 0 ? 400 : 30;
            if (skyStep == 0) com.arcaneguilds.world.edolas.client.EdolasSky.resetCost();
            return;
        }
        if (--skyWait > 0) return;
        if (mc.level == null || mc.level.dimension() != com.arcaneguilds.world.edolas.Edolas.LEVEL) {
            log("not in Edolas yet for " + file);
            skyWait = 20;
            return;
        }
        Path dir = root().resolve("edolas-sky");
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(dir);
            image.writeToFile(dir.resolve(file).toFile());
            log("captured edolas-sky/" + file);
        } catch (java.io.IOException e) {
            log("could not save " + file + ": " + e);
        }
        skyStep++;
        skyWait = -1;
    }

    private static boolean inEdolas(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == com.arcaneguilds.world.edolas.Edolas.LEVEL;
    }

    private static void journeyShot(Minecraft mc, String name, boolean ok, String what) {
        journeyLog.append(name).append(' ').append(ok ? "PASS" : "FAIL").append(' ').append(what).append('\n');
        log("journey " + name + " " + (ok ? "PASS" : "FAIL") + " " + what);
        Path dir = root().resolve("edolas-journey");
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(dir);
            image.writeToFile(dir.resolve(name + ".png").toFile());
        } catch (java.io.IOException e) {
            log("could not save " + name + ": " + e);
        }
    }

    /** Waits up to {@code limit} ticks for a condition; returns true once it holds, or once time runs out. */
    private static boolean waited(boolean condition, int limit) {
        return condition || ++journeyWait > limit;
    }

    private static net.minecraft.world.phys.Vec3 driveStart = net.minecraft.world.phys.Vec3.ZERO;
    private static double driveFuel;
    private static net.minecraft.core.BlockPos hallSite = net.minecraft.core.BlockPos.ZERO;
    private static net.minecraft.world.phys.Vec3 hallOffset = net.minecraft.world.phys.Vec3.ZERO;
    private static net.minecraft.core.BlockPos hazeSpot = net.minecraft.core.BlockPos.ZERO;
    private static net.minecraft.core.BlockPos parkourStart = net.minecraft.core.BlockPos.ZERO;
    private static int parkourPad, parkourMissed;
    private static boolean parkourOk;
    private static String parkourResult = "";
    private static double hallWorstTickMs;

    private static void runJourney(Minecraft mc) {
        if (mc.player == null) return;
        switch (journeyStep) {
            case 0 -> { // Out of Edolas, survival, standing in the Overworld; build the gate around the player.
                // The bench world is kept between runs, and the last run ended with the finale: undo that first.
                var fsrv = mc.getSingleplayerServer();
                fsrv.execute(() -> {
                    var fin = com.arcaneguilds.world.edolas.finale.FinaleData.get(fsrv);
                    fin.done = fin.ready = fin.warned = false;
                    fin.date = -1;
                    fin.setDirty();
                    com.arcaneguilds.world.edolas.lacrima.Charges.setOver(false);
                    com.arcaneguilds.world.edolas.lacrima.MagicReserves.get(fsrv).set(fsrv, 100);
                });
                mc.options.hideGui = false;
                locked = false;
                server(mc, "gamemode survival @a");
                server(mc, "gamerule doImmediateRespawn true");
                server(mc, "time set 6000");
                server(mc, "execute in minecraft:overworld run tp @a 8.5 -60 8.5 0 0");
                journeyStep = 1;
                journeyWait = 0;
            }
            case 1 -> {
                if (++journeyWait < 40) return;
                server(mc, "execute as @a at @s run edolas gate set");
                journeyStep = 2;
                journeyWait = 0;
            }
            case 2 -> { // The player stands in the ring's opening; the gate should take them.
                if (!waited(inEdolas(mc), 400)) return;
                journeyStep = 3;
                journeyWait = 0;
            }
            case 3 -> {
                if (++journeyWait < 30) return;
                journeyShot(mc, "1-arrival", inEdolas(mc), "walked through the Anima Gate into Edolas");
                journeyStep = 4;
                journeyWait = 0;
            }
            case 4 -> {
                if (++journeyWait < 80) return;
                journeyShot(mc, "2-edolas", inEdolas(mc), "standing at the arrival point");
                mc.player.connection.sendCommand("spawn");
                journeyStep = 5;
                journeyWait = 0;
            }
            case 5 -> {
                if (!waited(mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD, 300)) return;
                journeyStep = 6;
                journeyWait = 0;
            }
            case 6 -> {
                if (++journeyWait < 30) return;
                journeyShot(mc, "3-home", mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD, "/spawn took the player home");
                server(mc, "execute in arcaneguilds:edolas run tp @a 0.5 200 0.5");
                journeyStep = 7;
                journeyWait = 0;
            }
            case 7 -> {
                if (!waited(inEdolas(mc), 300)) return;
                if (++journeyWait < 40) return;
                server(mc, "kill @a");
                journeyStep = 8;
                journeyWait = 0;
            }
            case 8 -> {
                if (++journeyWait < 20) return;
                if (mc.player.isDeadOrDying()) mc.player.respawn();
                journeyStep = 9;
                journeyWait = 0;
            }
            case 9 -> {
                if (++journeyWait < 60) return;
                journeyShot(mc, "4-respawn", inEdolas(mc) && mc.player.isAlive(), "died in Edolas and came back in Edolas");
                journeyStep = 10;
                journeyWait = 0;
            }
            // E2.4: the vehicles. A line-up, then really driving (the forward key, through the client) and flying.
            case 10 -> {
                server(mc, "gamemode creative @a");
                server(mc, "execute in minecraft:overworld run tp @a 48.5 -57 30.5 0 15");
                String[][] row = {{"lacrima_cart", "spark", "41"}, {"magic_four_wheel", "flame", "46"},
                        {"river_skiff", "flame", "51"}, {"sky_skiff", "sky", "57"}};
                for (var v : row)
                    server(mc, "execute in minecraft:overworld run summon arcaneguilds:" + v[0] + " " + v[2] + " -60 40 "
                            + "{Rotation:[150f,0f],fuel:8d,engine:{id:\"arcaneguilds:" + v[1] + "_engine\",count:1}}");
                lockedYaw = 0;
                lockedPitch = 15;
                locked = true;
                mc.options.hideGui = true;
                journeyStep = 11;
                journeyWait = 0;
            }
            case 11 -> {
                if (++journeyWait < 80) return;
                long seen = java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                        .filter(e -> e instanceof com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle).count();
                journeyShot(mc, "5-vehicles", seen == 4, "the four vehicles are set out (" + seen + " seen)");
                locked = false;
                journeyStep = 40;
                journeyWait = 0;
            }
            // A three-quarter close-up of each vehicle (the line-up is too far away to judge the models).
            case 40, 41, 42, 43 -> {
                int i = journeyStep - 40;
                String[] names = {"lacrima_cart", "magic_four_wheel", "river_skiff", "sky_skiff"};
                double[] xs = {41, 46, 51, 57};
                double back = i == 3 ? 4.6 : i == 1 ? 2.6 : 2.1, up = i == 3 ? 2.4 : 1.1;
                if (journeyWait == 0)
                    server(mc, String.format(Locale.ROOT, "execute in minecraft:overworld run tp @a %.1f %.1f %.1f facing %.1f %.1f 40",
                            xs[i] - back, -60 + up, 40 - back, xs[i], i == 3 ? -58.0 : -59.6));
                if (++journeyWait < 40) return;
                journeyShot(mc, "5" + (char) ('a' + i) + "-" + names[i], true, "close-up of the " + names[i]);
                journeyWait = 0;
                if (i < 3) {
                    journeyStep++;
                    return;
                }
                mc.options.hideGui = false;
                server(mc, "execute in minecraft:overworld run tp @a 41 -60 37 0 0");
                journeyStep = 12;
            }
            case 12 -> {
                if (++journeyWait < 20) return;
                server(mc, "execute as @a at @s run ride @s mount @e[type=arcaneguilds:lacrima_cart,limit=1,sort=nearest]");
                journeyStep = 20;
                journeyWait = 0;
            }
            case 20 -> {
                if (!waited(mc.player.getVehicle() instanceof com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle, 200)) return;
                driveStart = mc.player.position();
                driveFuel = mc.player.getVehicle() instanceof com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle v ? v.fuel() : -1;
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                mc.player.setYRot(0);
                mc.options.keyUp.setDown(true);
                journeyStep = 13;
                journeyWait = 0;
            }
            case 13 -> {
                if (++journeyWait < 60) return;
                mc.options.keyUp.setDown(false);
                double moved = mc.player.position().distanceTo(driveStart);
                double fuel = mc.player.getVehicle() instanceof com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle v ? v.fuel() : -1;
                journeyShot(mc, "6-driving", moved > 8 && fuel >= 0 && fuel < driveFuel,
                        String.format(Locale.ROOT, "drove the Lacrima Cart %.1f blocks with the forward key; fuel %.3f -> %.3f", moved, driveFuel, fuel));
                server(mc, "execute as @a run ride @s dismount");
                server(mc, "execute in minecraft:overworld run tp @a 57 -59 37 0 0");
                journeyStep = 14;
                journeyWait = 0;
            }
            case 14 -> {
                if (++journeyWait < 20) return;
                server(mc, "execute as @a at @s run ride @s mount @e[type=arcaneguilds:sky_skiff,limit=1,sort=nearest]");
                journeyStep = 21;
                journeyWait = 0;
            }
            case 21 -> {
                if (!waited(mc.player.getVehicle() instanceof com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle, 200)) return;
                driveStart = mc.player.position();
                mc.player.setYRot(0);
                mc.player.setXRot(-35);
                mc.options.keyUp.setDown(true);
                journeyStep = 15;
                journeyWait = 0;
            }
            case 15 -> {
                mc.player.setXRot(-35);
                if (++journeyWait < 80) return;
                mc.options.keyUp.setDown(false);
                double rose = mc.player.getY() - driveStart.y;
                journeyShot(mc, "7-flying", rose > 3, String.format(Locale.ROOT, "the Sky Skiff climbed %.1f blocks looking up", rose));
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                server(mc, "execute as @a run ride @s dismount");
                server(mc, "edolas hall start");
                journeyStep = 30;
                journeyWait = 0;
            }
            // E2.2: the moving guild hall, started for real in Edolas (finds Hollow Woods sites), seen, then moved.
            case 30 -> {
                var srv = mc.getSingleplayerServer();
                if (!waited(srv != null && com.arcaneguilds.world.edolas.hall.GuildHall.currentSite(srv) != null, 1200)) return;
                var site = srv == null ? null : com.arcaneguilds.world.edolas.hall.GuildHall.currentSite(srv);
                if (site == null) {
                    journeyShot(mc, "8-hall-outside", false, "the guild hall never rose");
                    journeyStep = 99;
                    return;
                }
                hallSite = site;
                // An aerial view: the Hollow Woods are hilly, and a low camera ends up behind a slope.
                server(mc, "gamemode spectator @a");  // a camera that doesn't fall
                server(mc, String.format(Locale.ROOT, "execute in arcaneguilds:edolas run tp @a %d %d %d 0 45",
                        site.getX(), site.getY() + 34, site.getZ() - 34));
                mc.options.hideGui = true;
                lockedYaw = 0;
                lockedPitch = 45;
                locked = true;
                journeyStep = 31;
                journeyWait = 0;
            }
            case 31 -> {
                if (++journeyWait < 160) return;
                var srv = mc.getSingleplayerServer();
                var hearth = com.arcaneguilds.world.edolas.hall.GuildHall.hearth(srv);
                boolean seen = inEdolas(mc) && hearth != null && mc.level.getBlockState(hearth).is(net.minecraft.world.level.block.Blocks.LODESTONE);
                var d = com.arcaneguilds.world.edolas.hall.GuildHallData.get(srv);
                var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                var spreads = new StringBuilder();
                for (var s : d.sites()) {
                    int lo = 999, hi = -999;
                    for (int dx = -16; dx <= 16; dx += 16)
                        for (int dz = -16; dz <= 16; dz += 16) {
                            int y = lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s.getX() + dx, s.getZ() + dz);
                            lo = Math.min(lo, y);
                            hi = Math.max(hi, y);
                        }
                    spreads.append(spreads.isEmpty() ? "" : ",").append(hi - lo);
                }
                journeyShot(mc, "8-hall-outside", seen, "the guild hall stands at " + hallSite.toShortString() + " ("
                        + d.sites().size() + " Hollow Woods sites found; surface spread per site " + spreads + ")");
                var spot = com.arcaneguilds.world.edolas.hall.GuildHall.spawnPoint(srv);
                server(mc, "gamemode creative @a");
                server(mc, String.format(Locale.ROOT, "execute in arcaneguilds:edolas run tp @a %d %d %d 0 8",
                        spot.getX(), spot.getY(), spot.getZ() - 12));
                lockedYaw = 0;
                lockedPitch = 8;
                journeyStep = 32;
                journeyWait = 0;
            }
            case 32 -> {
                if (++journeyWait < 40) return;
                journeyShot(mc, "9-hall-inside", inEdolas(mc) && com.arcaneguilds.world.edolas.client.EdolasFog.haze() < 0.1F,
                        String.format(Locale.ROOT, "inside the hall, looking at the hearth (ground haze %.2f indoors)",
                                com.arcaneguilds.world.edolas.client.EdolasFog.haze()));
                hallOffset = mc.player.position().subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(hallSite));
                // The real schedule: due in 15 s, so the warning (rumble, next-site preload) runs first.
                var srv = mc.getSingleplayerServer();
                srv.execute(() -> com.arcaneguilds.world.edolas.hall.GuildHallData.get(srv)
                        .schedule(true, com.arcaneguilds.world.edolas.hall.GuildHall.now() + 15_000));
                journeyStep = 34;
                journeyWait = 0;
            }
            case 34 -> {
                var srv = mc.getSingleplayerServer();
                var site = com.arcaneguilds.world.edolas.hall.GuildHall.currentSite(srv);
                if (!waited(site != null && !site.equals(hallSite), 1200)) return;
                long worst = 0;
                for (long t : srv.getTickTimesNanos()) worst = Math.max(worst, t);
                hallWorstTickMs = worst / 1e6;
                journeyStep = 33;
                journeyWait = 0;
            }
            case 33 -> {
                if (++journeyWait < 240) return;
                var srv = mc.getSingleplayerServer();
                var now = com.arcaneguilds.world.edolas.hall.GuildHall.currentSite(srv);
                var hearthNow = com.arcaneguilds.world.edolas.hall.GuildHall.hearth(srv);
                var edolasLevel = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                boolean moved = now != null && !now.equals(hallSite) && hearthNow != null && edolasLevel != null
                        && edolasLevel.getBlockState(hearthNow).is(net.minecraft.world.level.block.Blocks.LODESTONE);
                double off = moved ? mc.player.position().subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(now)).distanceTo(hallOffset) : -1;
                journeyShot(mc, "10-hall-moved", moved && off >= 0 && off < 2.5 && inEdolas(mc), String.format(Locale.ROOT,
                        "on schedule, the hall moved %s -> %s (its hearth is there) and carried the player (offset error %.2f); slowest tick around the move %.0f ms",
                        hallSite.toShortString(), now == null ? "?" : now.toShortString(), off, hallWorstTickMs));
                // Ground haze: stand outside the hall's front looking out over the woods, then rise 45 blocks.
                int gx = now == null ? 0 : now.getX() + 16, gz = now == null ? 0 : now.getZ() - 4;
                int gy = edolasLevel == null ? 80 : edolasLevel.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
                hazeSpot = new net.minecraft.core.BlockPos(gx, gy, gz);
                server(mc, "gamemode spectator @a");  // hovers for the shot from above
                server(mc, String.format(Locale.ROOT, "execute in arcaneguilds:edolas run tp @a %d %d %d 180 0", gx, gy, gz));
                lockedYaw = 180;
                lockedPitch = 0;
                locked = true;
                mc.options.hideGui = true;
                journeyStep = 35;
                journeyWait = 0;
            }
            case 35, 36 -> {
                boolean high = journeyStep == 36;
                if (++journeyWait < 100) return;
                float haze = com.arcaneguilds.world.edolas.client.EdolasFog.haze();
                journeyShot(mc, high ? "12-haze-above" : "11-ground-haze", high ? haze < 0.1F : haze > 0.9F, String.format(Locale.ROOT,
                        "%s: ground haze %.2f (%s)", high ? "45 blocks up" : "at ground level outside the hall", haze,
                        high ? "the skyline stays clear" : "the woods fade into pale green"));
                journeyWait = 0;
                if (!high) {
                    server(mc, String.format(Locale.ROOT, "execute in arcaneguilds:edolas run tp @a %d %d %d 180 20",
                            hazeSpot.getX(), hazeSpot.getY() + 45, hazeSpot.getZ()));
                    lockedPitch = 20;
                    journeyStep = 36;
                    return;
                }
                locked = false;
                mc.options.hideGui = false;
                journeyStep = 50;
                journeyWait = 0;
            }
            // E2.5: the Capital Parkour placeholder, built on a flat Hollow Woods site, seen, then really run (the
            // player is put on each pad in turn, so the pads fire from real movement, through the real client).
            case 50 -> {
                var srv = mc.getSingleplayerServer();
                var sites = com.arcaneguilds.world.edolas.hall.GuildHallData.get(srv).sites();
                var edolasLevel = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                var site = sites.size() > 3 ? sites.get(3) : new net.minecraft.core.BlockPos(600, 0, 600);
                parkourStart = new net.minecraft.core.BlockPos(site.getX(), 0, site.getZ());
                server(mc, "gamemode spectator @a");  // go there first, so its chunk is loaded before the ground is read
                server(mc, String.format(Locale.ROOT, "execute in arcaneguilds:edolas run tp @a %d 120 %d", site.getX(), site.getZ()));
                journeyStep = 51;
                journeyWait = 0;
            }
            case 51 -> {
                if (++journeyWait < 40) return;
                var srv = mc.getSingleplayerServer();
                var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                parkourStart = new net.minecraft.core.BlockPos(parkourStart.getX(), lvl.getHeight(
                        net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, parkourStart.getX(), parkourStart.getZ()),
                        parkourStart.getZ());
                srv.execute(() -> com.arcaneguilds.world.edolas.parkour.Parkour.build(
                        srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL), parkourStart));
                server(mc, "gamemode spectator @a");
                // High over the course's near corner, looking down across it (the bench's render distance is short).
                server(mc, String.format(Locale.ROOT, "execute in arcaneguilds:edolas run tp @a %d %d %d facing %d %d %d",
                        parkourStart.getX() - 14, parkourStart.getY() + 62, parkourStart.getZ() + 4,
                        parkourStart.getX() + 22, parkourStart.getY() + 10, parkourStart.getZ() + 40));
                mc.options.hideGui = true;
                journeyStep = 52;
                journeyWait = 0;
            }
            case 52 -> {
                if (++journeyWait < 120) return;
                var lvl = mc.getSingleplayerServer().getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                // Placing the course is one big server task; give it time on a slow machine.
                if (!lvl.getBlockState(parkourStart).is(com.arcaneguilds.world.edolas.parkour.ParkourRegistry.START.get()) && journeyWait < 1200) return;
                boolean built = parkourStart.getY() > lvl.getSeaLevel() - 8
                        && lvl.getBlockState(parkourStart).is(com.arcaneguilds.world.edolas.parkour.ParkourRegistry.START.get());
                journeyShot(mc, "13-parkour-course", built, "the Capital Parkour placeholder stands at " + parkourStart.toShortString());
                server(mc, String.format(Locale.ROOT, "execute in arcaneguilds:edolas run tp @a %.1f %.1f %.1f facing %.1f %.1f %.1f",
                        parkourStart.getX() + 0.5, parkourStart.getY() + 1.0, parkourStart.getZ() + 3.5,
                        parkourStart.getX() + 0.5, parkourStart.getY() + 1.6, parkourStart.getZ() - 2.5));
                journeyStep = 53;
                journeyWait = 0;
            }
            case 53 -> {
                if (++journeyWait < 60) return;
                long boards = java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                        .filter(e -> e instanceof net.minecraft.world.entity.Display.TextDisplay).count();
                journeyShot(mc, "14-parkour-board", boards >= 1, "the start pad and its leaderboard (" + boards + " board seen)");
                mc.options.hideGui = false;
                server(mc, "gamemode survival @a");
                parkourPad = 0;
                journeyStep = 54;
                journeyWait = 0;
            }
            case 54 -> {  // pads in turn: start, checkpoints 1-5, finish
                var srv = mc.getSingleplayerServer();
                var meta = com.arcaneguilds.world.edolas.parkour.Parkour.metaForBench(srv);
                if (journeyWait == 0) {
                    var rel = meta.get(parkourPad);
                    var at = parkourStart.offset(rel);
                    server(mc, String.format(Locale.ROOT, "execute in arcaneguilds:edolas run tp @a %.1f %d %.1f",
                            at.getX() + 0.5, at.getY(), at.getZ() + 0.5));
                }
                if (++journeyWait < 15) return;
                var sp = srv.getPlayerList().getPlayers().get(0);
                int expect = parkourPad == 0 ? 0 : parkourPad;
                if (parkourPad < meta.size() - 1 && com.arcaneguilds.world.edolas.parkour.Parkour.stage(sp) != expect) parkourMissed++;
                journeyWait = 0;
                if (++parkourPad < meta.size()) return;
                var data = com.arcaneguilds.world.edolas.parkour.ParkourData.get(srv);
                var best = data.allTime.best(sp.getUUID());
                boolean ok = parkourMissed == 0 && best != null && data.cleared.contains(sp.getUUID())
                        && !com.arcaneguilds.world.edolas.parkour.Parkour.running(sp);
                // Look back from the isle at the tower for the picture.
                var isle = parkourStart.offset(meta.get(meta.size() - 1));
                server(mc, "gamemode spectator @a");
                server(mc, String.format(Locale.ROOT, "execute in arcaneguilds:edolas run tp @a %.1f %d %.1f facing %d %d %d",
                        isle.getX() + 6.5, isle.getY() + 3, isle.getZ() + 0.5, isle.getX() - 12, isle.getY() - 4, isle.getZ()));
                parkourResult = String.format(Locale.ROOT, "ran start -> every checkpoint -> finish on the real pads (%d missed); time %s, first clear %s",
                        parkourMissed, best == null ? "none" : com.arcaneguilds.world.edolas.parkour.ParkourRules.time(best.ticks()),
                        data.cleared.contains(sp.getUUID()) ? "rewarded" : "not rewarded");
                parkourOk = ok;
                journeyStep = 55;
                journeyWait = 0;
            }
            case 55 -> {
                if (++journeyWait < 60) return;
                journeyShot(mc, "15-parkour-run", parkourOk, parkourResult);
                journeyStep = 56;
                journeyWait = 0;
            }
            // E3.2: a Royal Army patrol and a Fairy Hunter catch a Wanted player (4 stars, so the bar shows).
            case 56 -> {
                var srv = mc.getSingleplayerServer();
                server(mc, "gamemode survival @a");
                srv.execute(() -> {
                    var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                    int x = parkourStart.getX() - 24, z = parkourStart.getZ() - 6;
                    int y = lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    var sp = srv.getPlayerList().getPlayers().get(0);
                    sp.teleportTo(lvl, x + 0.5, y, z + 0.5, 0, 8);  // facing south (+z)
                    String[] kinds = {"royal_soldier", "fairy_hunter", "royal_soldier"};
                    double[][] at = {{-1.6, 4.5}, {0, 5.5}, {1.6, 4.5}};
                    for (int i = 0; i < 3; i++) {
                        var type = i == 1 ? com.arcaneguilds.world.edolas.wanted.WantedRegistry.FAIRY_HUNTER.get()
                                : com.arcaneguilds.world.edolas.wanted.WantedRegistry.ROYAL_SOLDIER.get();
                        var s = type.create(lvl);
                        double sx = x + 0.5 + at[i][0], sz = z + 0.5 + at[i][1];
                        int sy = lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(sx), (int) Math.floor(sz));
                        s.moveTo(sx, sy, sz, 180, 0);
                        s.setYHeadRot(180);
                        s.setYBodyRot(180);
                        s.setNoAi(true);  // stand for the picture
                        s.addTag("arcaneguilds.bench_patrol");
                        lvl.addFreshEntity(s);
                    }
                    // E4.1: four stars would call the Fairy Hunter; keep it back until its own shot.
                    var bosses = com.arcaneguilds.world.edolas.boss.BossData.get(srv);
                    // Hold every boss, so none wakes near the camera on its own; the bench calls them up itself.
                    for (var b : com.arcaneguilds.world.edolas.boss.BossRules.Boss.values()) bosses.slot(b).readyAt = Long.MAX_VALUE / 2;
                    com.arcaneguilds.world.edolas.wanted.Wanted.setStars(sp, 4);
                });
                mc.options.hideGui = false;
                journeyStep = 57;
                journeyWait = 0;
            }
            case 57 -> {
                if (++journeyWait < 80) return;
                var srv = mc.getSingleplayerServer();
                var sp = srv.getPlayerList().getPlayers().get(0);
                long seen = java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                        .filter(e -> e instanceof com.arcaneguilds.world.edolas.wanted.RoyalSoldier).count();
                int stars = com.arcaneguilds.world.edolas.wanted.Wanted.stars(sp);
                journeyShot(mc, "16-royal-patrol", seen >= 3 && stars == 4,
                        "two Royal Soldiers and a Fairy Hunter in view (" + seen + " drawn), Wanted " + stars + " stars with its bar");
                srv.execute(() -> {
                    com.arcaneguilds.world.edolas.wanted.Wanted.setStars(sp, 0);
                    var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                    // The posed patrol, and any real one the four stars called up, so nothing knocks the player about.
                    for (var e : lvl.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(96),
                            e -> e.getTags().contains("arcaneguilds.bench_patrol") || e instanceof com.arcaneguilds.world.edolas.wanted.RoyalSoldier
                                    || e.getType() == com.arcaneguilds.world.edolas.wanted.WantedRegistry.FAIRY_HUNTER.get())) e.discard();
                    sp.setHealth(sp.getMaxHealth());
                    sp.fallDistance = 0;
                });
                server(mc, "gamemode creative @a");
                journeyStep = 58;
                journeyWait = 0;
            }
            // E3.3: the Sealed Flame Blade's sweep and the Ten-Form Spear's ultimate thrust into a line of pigs (peaceful world).
            case 58 -> {
                var srv = mc.getSingleplayerServer();
                server(mc, "gamemode survival @a");
                srv.execute(() -> {
                    var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                    int x = parkourStart.getX() - 24, z = parkourStart.getZ() + 14;
                    int y = lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    var sp = srv.getPlayerList().getPlayers().get(0);
                    sp.teleportTo(lvl, x + 0.5, y, z + 0.5, 0, 6);
                    var spear = new net.minecraft.world.item.ItemStack(com.arcaneguilds.world.edolas.arms.ArmsRegistry.item(
                            com.arcaneguilds.world.edolas.arms.ArmRules.Kind.TEN_FORM_SPEAR).get());
                    sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, spear);
                    for (int i = 0; i < 4; i++) {
                        var husk = net.minecraft.world.entity.EntityType.PIG.create(lvl);  // the bench world is peaceful
                        double hx = x + 0.5 + (i - 1.5) * 1.2, hz = z + 0.5 + 3 + (i % 2) * 2.5;
                        int hy = lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(hx), (int) Math.floor(hz));
                        husk.moveTo(hx, hy, hz, 180, 0);
                        husk.setNoAi(true);
                        husk.addTag("arcaneguilds.bench_arms");
                        lvl.addFreshEntity(husk);
                    }
                });
                journeyStep = 59;
                journeyWait = 0;
            }
            case 59 -> {
                if (++journeyWait < 50) return;
                var srv = mc.getSingleplayerServer();
                srv.execute(() -> {
                    var sp = srv.getPlayerList().getPlayers().get(0);
                    var spear = sp.getMainHandItem();
                    spear.inventoryTick(sp.level(), sp, sp.getInventory().selected, true);  // binds and charges it
                    net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, spear,
                            t -> t.putString(com.arcaneguilds.world.edolas.arms.Arms.FORM, "ULTIMATE"));
                    var blade = new net.minecraft.world.item.ItemStack(com.arcaneguilds.world.edolas.arms.ArmsRegistry.item(
                            com.arcaneguilds.world.edolas.arms.ArmRules.Kind.SEALED_FLAME_BLADE).get());
                    com.arcaneguilds.world.edolas.lacrima.Charges.set(blade, 24, 24);
                    var bi = (com.arcaneguilds.world.edolas.arms.EdolasArmItem) blade.getItem();
                    bi.releaseUsing(blade, sp.level(), sp, bi.getUseDuration(blade, sp) - 25);
                    var si = (com.arcaneguilds.world.edolas.arms.EdolasArmItem) spear.getItem();
                    si.releaseUsing(spear, sp.level(), sp, si.getUseDuration(spear, sp) - 25);
                });
                journeyStep = 60;
                journeyWait = 0;
            }
            case 60 -> {
                if (++journeyWait < 4) return;
                var srv = mc.getSingleplayerServer();
                var sp = srv.getPlayerList().getPlayers().get(0);
                int live = MagicFx.PARTICLES.live();
                var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                var husks = lvl.getEntitiesOfClass(net.minecraft.world.entity.animal.Pig.class, sp.getBoundingBox().inflate(16),
                        e -> e.getTags().contains("arcaneguilds.bench_arms"));
                long hurt = husks.stream().filter(e -> e.getHealth() < e.getMaxHealth() || e.isDeadOrDying()).count();
                int charge = com.arcaneguilds.world.edolas.lacrima.Charges.get(sp.getMainHandItem());
                journeyShot(mc, "17-edolas-arms", live > 20 && hurt >= 1 && charge == 48 - 12,
                        "flame sweep and ultimate spear thrust: " + live + " particles live, " + hurt + "/" + husks.size()
                                + " pigs hit, spear charge " + charge + "/48 (3x cost, ultimate doubles)");
                srv.execute(() -> {
                    husks.forEach(net.minecraft.world.entity.Entity::discard);
                    sp.getInventory().clearContent();
                });
                server(mc, "gamemode creative @a");
                journeyStep = 61;
                journeyWait = 0;
            }
            // E3.4: everyone on their own model: the army's four ranks, a Legion, an Exceed, a mite, a husk and a ray.
            case 61 -> {
                var srv = mc.getSingleplayerServer();
                srv.execute(() -> {
                    benchDifficulty = srv.getWorldData().getDifficulty();
                    srv.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);  // so the hostile ones stay
                    var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                    int x = parkourStart.getX() - 24, z = parkourStart.getZ() + 30;
                    int y = lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    // A flat, open stage so everyone is in view.
                    var floor = com.arcaneguilds.world.edolas.terrain.EdolasTerrain.GRASS_BLOCK.get().defaultBlockState();
                    for (int dx = -14; dx <= 10; dx++)
                        for (int dz = -2; dz <= 16; dz++) {
                            lvl.setBlock(new net.minecraft.core.BlockPos(x + dx, y - 1, z + dz), floor, 2);
                            for (int dy = 0; dy < 12; dy++)
                                lvl.setBlock(new net.minecraft.core.BlockPos(x + dx, y + dy, z + dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                        }
                    var sp = srv.getPlayerList().getPlayers().get(0);
                    sp.teleportTo(lvl, x + 0.5, y, z + 0.5, 0, 8);
                    Object[][] cast = {
                            {com.arcaneguilds.world.edolas.mobs.MobsRegistry.LEGION.get(), -7.0, 9.5, 0.0},
                            {com.arcaneguilds.world.edolas.wanted.WantedRegistry.ROYAL_SOLDIER.get(), -3.0, 6.0, 0.0},
                            {com.arcaneguilds.world.edolas.wanted.WantedRegistry.ROYAL_LANCER.get(), -1.6, 7.0, 0.0},
                            {com.arcaneguilds.world.edolas.wanted.WantedRegistry.ROYAL_RIFLEMAN.get(), -0.2, 7.0, 0.0},
                            {com.arcaneguilds.world.edolas.wanted.WantedRegistry.FAIRY_HUNTER.get(), 1.2, 6.5, 0.0},
                            {com.arcaneguilds.world.edolas.mobs.MobsRegistry.EXCEED_CITIZEN.get(), 1.8, 3.5, 0.0},
                            {com.arcaneguilds.world.edolas.mobs.MobsRegistry.LACRIMA_MITE.get(), -0.8, 3.0, 0.0},
                            {com.arcaneguilds.world.edolas.mobs.MobsRegistry.DRAINED_HUSK.get(), 3.6, 6.0, 0.0},
                            {com.arcaneguilds.world.edolas.mobs.MobsRegistry.SKYFIN_RAY.get(), 4.5, 11.0, 5.0},
                            {com.arcaneguilds.world.edolas.mobs.MobsRegistry.LEGION.get(), 7.5, 11.0, 0.0}};
                    int legions = 0;
                    for (Object[] c : cast) {
                        var type = (net.minecraft.world.entity.EntityType<?>) c[0];
                        var e = (net.minecraft.world.entity.Mob) type.create(lvl);
                        double ex = x + 0.5 + (double) c[1], ez = z + 0.5 + (double) c[2];
                        e.moveTo(ex, y + (double) c[3], ez, 180, 0);
                        e.setYHeadRot(180);
                        e.setYBodyRot(180);
                        e.setNoAi(true);
                        // The first Legion is a common one, the second a White Legion (its UUID picks the variant).
                        if (e instanceof com.arcaneguilds.world.edolas.mobs.Legion)
                            e.setUUID(new java.util.UUID(7, legions++ == 0 ? 21 : 20));
                        // Lancer and rifleman in their fighting stance, to show the weapons.
                        if (e instanceof com.arcaneguilds.world.edolas.wanted.RoyalSoldier rs
                                && (type == com.arcaneguilds.world.edolas.wanted.WantedRegistry.ROYAL_LANCER.get()
                                    || type == com.arcaneguilds.world.edolas.wanted.WantedRegistry.ROYAL_RIFLEMAN.get()))
                            rs.setAggressive(true);
                        e.addTag("arcaneguilds.bench_mobs");
                        lvl.addFreshEntity(e);
                    }
                });
                journeyStep = 62;
                journeyWait = 0;
            }
            case 62 -> {
                if (++journeyWait < 80) return;
                var srv = mc.getSingleplayerServer();
                java.util.Set<net.minecraft.world.entity.EntityType<?>> kinds = new java.util.HashSet<>();
                for (var e : mc.level.entitiesForRendering())
                    if (e.getTags().contains("arcaneguilds.bench_mobs") || e instanceof com.arcaneguilds.world.edolas.wanted.RoyalSoldier
                            || e.getType().getDescriptionId().startsWith("entity.arcaneguilds.")) kinds.add(e.getType());
                kinds.removeIf(t -> !t.getDescriptionId().startsWith("entity.arcaneguilds."));
                journeyShot(mc, "18-edolas-mobs", kinds.size() >= 9,
                        kinds.size() + "/9 kinds drawn: Legion, the army's four ranks, Exceed, Lacrima Mite, Drained Husk, Skyfin Ray");
                srv.execute(() -> {
                    var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                    var sp = srv.getPlayerList().getPlayers().get(0);
                    for (var e : lvl.getEntities((net.minecraft.world.entity.Entity) null, sp.getBoundingBox().inflate(32),
                            e -> e.getTags().contains("arcaneguilds.bench_mobs"))) e.discard();
                    if (benchDifficulty != null) srv.setDifficulty(benchDifficulty, true);
                });
                journeyStep = 63;
                journeyWait = 0;
            }
            // E3.5: raise Extalia over the bench's spot, send up the Royal transport, and look at both.
            case 63 -> {
                var srv = mc.getSingleplayerServer();
                srv.execute(() -> {
                    benchDifficulty = srv.getWorldData().getDifficulty();
                    srv.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);  // the airship's Royal crew are hostiles
                    var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                    var c = new net.minecraft.core.BlockPos(parkourStart.getX() + 300, 200, parkourStart.getZ());
                    long t0 = System.nanoTime();
                    com.arcaneguilds.world.edolas.sky.SkyIslands.buildNow(lvl, c);
                    log("Extalia raised in " + (System.nanoTime() - t0) / 1_000_000 + " ms");
                    com.arcaneguilds.world.edolas.sky.RoyalAirship.launch(srv);
                    look(srv, c.getX() + 0.5, c.getY() + 46, c.getZ() - 175.5, c.getX() + 0.5, c.getY() + 4, c.getZ() + 0.5);
                });
                journeyStep = 64;
                journeyWait = 0;
            }
            case 64 -> {
                var srv = mc.getSingleplayerServer();
                var data = com.arcaneguilds.world.edolas.sky.SkyData.get(srv);
                // The build runs on the server thread and takes a while in software GL: wait for it, then for chunks.
                if (!data.built || data.extalia == null) {
                    if (++journeyWait < 6000) return;
                    journeyShot(mc, "19-extalia", false, "Extalia never finished building");
                    journeyStep = 99;
                    return;
                }
                if (++journeyWait < 240 || builtAt < 0 && (builtAt = journeyWait) < 0) return;
                if (journeyWait - builtAt < 200) return;
                if (!framed) {
                    // The build lifts Extalia clear of the ground, so frame it from where it ended up, above the hills.
                    framed = true;
                    var c = data.extalia;
                    srv.execute(() -> {
                        var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                        int x = c.getX(), z = c.getZ() - 96;
                        int ground = lvl.getChunkSource().getGenerator().getBaseHeight(x, z,
                                net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, lvl, lvl.getChunkSource().randomState());
                        log("Extalia centre " + c.toShortString() + "; ground under the camera " + ground + "; airship crew " + crewOf(srv));
                        look(srv, x + 0.5, Math.max(c.getY() + 34, ground + 12), z + 0.5, c.getX() + 0.5, c.getY() + 10, c.getZ() + 0.5);
                    });
                    builtAt = journeyWait;
                    return;
                }
                if (journeyWait - builtAt < 100 || !lit(mc) && journeyWait - builtAt < 3000) return;
                var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                boolean palace = data.built && (lvl.getBlockState(data.throne).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK)
                        || lvl.getBlockState(data.throne).is(com.arcaneguilds.world.edolas.station.StationRegistry.STATION.get()));
                journeyShot(mc, "19-extalia", palace, "Extalia raised at " + data.extalia.toShortString() + "; throne "
                        + (palace ? "in place" : "missing") + "; Lacrima Isle and farm isle beside it");
                srv.execute(() -> {
                    var ship = com.arcaneguilds.world.edolas.sky.RoyalAirship.current(srv);
                    if (ship == null) return;
                    // Freeze it for the portrait: off the autopilot, side on.
                    ship.autopilot = v -> v.simulate(0, 0, 0);
                    var side = ship.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, ship.getYRot() + 90).scale(11));
                    look(srv, side.x, ship.getY() + 4, side.z, ship.getX(), ship.getY() + 1.8, ship.getZ());
                });
                journeyStep = 65;
                journeyWait = 0;
            }
            case 65 -> {
                if (++journeyWait < 60 || !lit(mc) && journeyWait < 2400) return;
                var srv = mc.getSingleplayerServer();
                int crew = 0;
                boolean drawn = false;
                for (var e : mc.level.entitiesForRendering())
                    if (e instanceof com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle v
                            && v.frame == com.arcaneguilds.world.edolas.vehicle.VehicleFrame.ROYAL_AIRSHIP) {
                        drawn = true;
                        crew = v.getPassengers().size();
                    }
                var seen = new StringBuilder();
                for (var e : mc.level.entitiesForRendering())
                    if (e instanceof com.arcaneguilds.world.edolas.wanted.RoyalSoldier r)
                        seen.append(r.getType().toShortString()).append(" at ").append(r.blockPosition().toShortString())
                                .append(" riding ").append(r.getVehicle() == null ? "nothing" : r.getVehicle().getType().toShortString()).append("; ");
                log("airship crew server-side: " + crewOf(srv) + "; client sees soldiers: " + (seen.isEmpty() ? "none" : seen));
                journeyShot(mc, "20-royal-airship", drawn && crew == 3, "Royal transport airship " + (drawn ? "drawn" : "missing")
                        + " with " + crew + "/3 crew aboard");
                srv.execute(() -> {
                    var data = com.arcaneguilds.world.edolas.sky.SkyData.get(srv);
                    var f = data.farm;
                    look(srv, f.getX() + 0.5, f.getY() + 16, f.getZ() - 24.5, f.getX() + 0.5, f.getY() + 1, f.getZ() + 0.5);
                });
                journeyStep = 66;
                journeyWait = 0;
            }
            case 66 -> {
                if (++journeyWait < 80 || !lit(mc) && journeyWait < 2400) return;
                var srv = mc.getSingleplayerServer();
                long exiles = 0;
                for (var e : mc.level.entitiesForRendering())
                    if (e instanceof com.arcaneguilds.world.edolas.mobs.ExceedCitizen && e.hasCustomName()) exiles++;
                journeyShot(mc, "21-exile-farm", exiles == 2, exiles + "/2 exiles at the farm isle");
                // E3.7: the four captains in a row on Extalia, the Rose Captain's wave and a Panther slice going out.
                srv.execute(() -> {
                    var data = com.arcaneguilds.world.edolas.sky.SkyData.get(srv);
                    var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                    var c = data.extalia.offset(0, 0, 40);
                    lvl.getChunk(c.getX() >> 4, c.getZ() >> 4);  // load it first, or the ground reads as the world's bottom
                    int y = lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
                    var bosses = java.util.Arrays.stream(com.arcaneguilds.world.edolas.boss.BossRules.Boss.values())
                            .filter(b -> b != com.arcaneguilds.world.edolas.boss.BossRules.Boss.FAIRY_HUNTER).toArray(com.arcaneguilds.world.edolas.boss.BossRules.Boss[]::new);
                    for (int i = 0; i < bosses.length; i++) {
                        var at = new net.minecraft.core.BlockPos(c.getX() - 9 + i * 6, y, c.getZ());
                        var e = com.arcaneguilds.world.edolas.boss.Bosses.spawn(lvl, bosses[i], at, 1);
                        if (e == null) continue;
                        e.setNoAi(true);
                        e.setYRot(180);
                        e.setYHeadRot(180);
                        e.yBodyRot = 180;
                        captains.add(e);
                    }
                    look(srv, c.getX() + 0.5, y + 4, c.getZ() - 12.5, c.getX() + 0.5, y + 1.5, c.getZ() + 0.5);
                });
                journeyStep = 67;
                journeyWait = 0;
            }
            case 67 -> {
                var srv = mc.getSingleplayerServer();
                // Wait for light first, then fire: the slice (warning 1 s) at once, the wave (1.6 s life) a little later,
                // so both are on screen for the shot.
                if (fired < 0) {
                    if (++journeyWait < 50 || !lit(mc) && journeyWait < 2400) return;
                    fired = journeyWait;
                    fire(srv, com.arcaneguilds.world.edolas.boss.BossRules.Boss.PANTHER_CAPTAIN);
                    return;
                }
                ++journeyWait;
                if (journeyWait - fired == 12) fire(srv, com.arcaneguilds.world.edolas.boss.BossRules.Boss.ROSE_CAPTAIN);
                if (journeyWait - fired < 26) return;
                int seen = 0, marks = 0;
                for (var e : mc.level.entitiesForRendering()) {
                    if (e instanceof com.arcaneguilds.world.edolas.boss.EdolasBoss
                            && !(e instanceof com.arcaneguilds.world.edolas.boss.FairyHunterBoss)) seen++;
                    if (e instanceof com.arcaneguilds.world.edolas.boss.BossMark) marks++;
                }
                journeyShot(mc, "22-captains", seen == 4 && marks >= 2, seen + "/4 captains drawn on the army model; "
                        + marks + " wave/slice marks on screen");
                srv.execute(() -> {
                    captains.forEach(net.minecraft.world.entity.Entity::discard);
                    captains.clear();
                    var data = com.arcaneguilds.world.edolas.boss.BossData.get(srv);
                    for (var b : com.arcaneguilds.world.edolas.boss.BossRules.Boss.values()) data.slot(b).alive = null;
                    data.setDirty();
                    if (benchDifficulty != null) srv.setDifficulty(benchDifficulty, true);
                    // E3.8: put the journey at "Reach Extalia" and look at the island from below and away, so the
                    // panel, the arrow and the gold pillar on Extalia's centre are all in view.
                    var sp = srv.getPlayerList().getPlayers().get(0);
                    var tag = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(sp);
                    var j = new net.minecraft.nbt.CompoundTag();
                    j.putInt("done", com.arcaneguilds.world.edolas.journey.JourneyRules.through(
                            com.arcaneguilds.world.edolas.journey.JourneyRules.Step.LEGION));
                    tag.put(com.arcaneguilds.world.edolas.journey.Journey.KEY, j);
                    var x = com.arcaneguilds.world.edolas.sky.SkyData.get(srv).extalia;
                    look(srv, x.getX() + 0.5, x.getY() + 10, x.getZ() - 150.5, x.getX() + 0.5, x.getY() + 20, x.getZ() + 0.5);
                });
                journeyStep = 68;
                journeyWait = 0;
            }
            case 68 -> {
                if (++journeyWait < 80 || !lit(mc) && journeyWait < 2400) return;
                String panel = JourneyHud.showing();
                journeyShot(mc, "23-journey", "Reach Extalia".equals(panel), "journey panel shows \"" + panel + "\" with a marker");
                // E4.1: the Fairy Hunter on its Legion beside Extalia, facing the camera.
                var srv = mc.getSingleplayerServer();
                srv.execute(() -> {
                    var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                    var x = com.arcaneguilds.world.edolas.sky.SkyData.get(srv).extalia;
                    var at = x.offset(0, 30, 60);
                    var e = com.arcaneguilds.world.edolas.boss.Bosses.spawn(lvl, com.arcaneguilds.world.edolas.boss.BossRules.Boss.FAIRY_HUNTER, at, 1);
                    if (e != null) {
                        e.setNoAi(true);
                        captains.add(e);
                        if (e.getVehicle() != null) {
                            e.getVehicle().setYRot(180);
                            if (e.getVehicle() instanceof net.minecraft.world.entity.LivingEntity l) l.yBodyRot = l.yHeadRot = 180;
                        }
                        e.setYRot(180);
                        e.setYHeadRot(180);
                    }
                    look(srv, at.getX() + 7.5, at.getY() + 3, at.getZ() - 9.5, at.getX() + 0.5, at.getY() + 2, at.getZ() + 0.5);
                });
                journeyStep = 69;
                journeyWait = 0;
                fired = -1;
            }
            case 69 -> {
                var srv = mc.getSingleplayerServer();
                if (++journeyWait < 60 || !lit(mc) && journeyWait < 2400) return;
                if (fired < 0) {
                    fired = journeyWait;
                    srv.execute(() -> {
                        var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                        for (var e : captains) e.mechanic(lvl);  // the fire form's breath
                    });
                    return;
                }
                if (journeyWait - fired < 6) return;
                boolean seen = false, riding = false;
                for (var e : mc.level.entitiesForRendering())
                    if (e instanceof com.arcaneguilds.world.edolas.boss.FairyHunterBoss h) {
                        seen = true;
                        riding = h.getVehicle() instanceof com.arcaneguilds.world.edolas.mobs.Legion;
                    }
                journeyShot(mc, "24-fairy-hunter", seen && riding, "the Fairy Hunter " + (seen ? "drawn" : "missing")
                        + (riding ? " riding her Legion" : " on foot") + ", breathing fire");
                srv.execute(() -> {
                    captains.forEach(net.minecraft.world.entity.Entity::discard);
                    captains.clear();
                    var data = com.arcaneguilds.world.edolas.boss.BossData.get(srv);
                    var slot = data.slot(com.arcaneguilds.world.edolas.boss.BossRules.Boss.FAIRY_HUNTER);
                    slot.alive = null;
                    slot.readyAt = 0;
                    data.setDirty();
                    // E4.2: the Dorma Anim in a hangar on Extalia, shield up, with its turrets around it.
                    var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
                    var x = com.arcaneguilds.world.edolas.sky.SkyData.get(srv).extalia.offset(0, 0, 40);
                    lvl.getChunk(x.getX() >> 4, x.getZ() >> 4);
                    int y = lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x.getX(), x.getZ());
                    var at = new net.minecraft.core.BlockPos(x.getX(), y, x.getZ());
                    var d = com.arcaneguilds.world.edolas.raid.Raid.start(lvl, at, true, new java.util.ArrayList<>());
                    if (d != null) {
                        d.setNoAi(true);
                        d.setYRot(200);
                        d.yBodyRot = d.yHeadRot = 200;
                        d.raiseShield();
                    }
                    look(srv, at.getX() + 9.5, at.getY() + 6, at.getZ() - 17.5, at.getX() + 0.5, at.getY() + 4.5, at.getZ() + 0.5);
                });
                journeyStep = 70;
                journeyWait = 0;
            }
            case 70 -> {
                if (++journeyWait < 80 || !lit(mc) && journeyWait < 2400) return;
                boolean seen = false, shielded = false;
                int turrets = 0;
                for (var e : mc.level.entitiesForRendering()) {
                    if (e instanceof com.arcaneguilds.world.edolas.raid.DormaAnim d) {
                        seen = true;
                        shielded = d.shielded();
                    }
                    if (e instanceof com.arcaneguilds.world.edolas.raid.RaidTurret) turrets++;
                }
                journeyShot(mc, "25-dorma-anim", seen && shielded && turrets > 0, "the Dorma Anim " + (seen ? "drawn" : "missing")
                        + (shielded ? " behind its lacrima shield" : "") + ", " + turrets + " turret(s) in the hangar");
                var srv = mc.getSingleplayerServer();
                srv.execute(() -> {
                    com.arcaneguilds.world.edolas.raid.Raid.stop(srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL));
                    var bosses = com.arcaneguilds.world.edolas.boss.BossData.get(srv);
                    for (var b : com.arcaneguilds.world.edolas.boss.BossRules.Boss.values()) bosses.slot(b).readyAt = 0;
                    bosses.setDirty();
                    // E4.4: the finale, run for real on the bench world (it's thrown away afterwards).
                    var fin = com.arcaneguilds.world.edolas.finale.FinaleData.get(srv);
                    var spawn = srv.overworld().getSharedSpawnPos().offset(160, 0, 160);
                    fin.village = spawn;
                    fin.setDirty();
                    var why = new java.util.ArrayList<String>();
                    if (!com.arcaneguilds.world.edolas.finale.Finale.start(srv, null, why)) log("finale would not start: " + why);
                    var e = com.arcaneguilds.world.edolas.sky.SkyData.get(srv).extalia;
                    look(srv, e.getX() + 150, e.getY() + 50, e.getZ() - 150, e.getX(), e.getY(), e.getZ());
                });
                journeyStep = 71;
                journeyWait = 0;
            }
            case 71 -> {
                ++journeyWait;
                if (com.arcaneguilds.world.edolas.finale.Finale.running() && journeyWait < 20 * 600) return;
                var srv = mc.getSingleplayerServer();
                srv.execute(() -> {
                    var e = com.arcaneguilds.world.edolas.sky.SkyData.get(srv).extalia;
                    look(srv, e.getX() + 40, e.getY() + 22, e.getZ() - 52, e.getX() + 5, e.getY() + 4, e.getZ() - 5);
                });
                log("finale ran in " + journeyWait + " ticks");
                journeyStep = 72;
                journeyWait = 0;
            }
            case 72 -> {
                if (++journeyWait < 100 || !lit(mc) && journeyWait < 2400) return;
                var srv = mc.getSingleplayerServer();
                boolean done = com.arcaneguilds.world.edolas.finale.FinaleData.get(srv).done && com.arcaneguilds.world.edolas.lacrima.Charges.over();
                journeyShot(mc, "26-extalia-ruins", done, done ? "Reverse Anima done: Extalia in ruins" : "the finale never finished");
                srv.execute(() -> {
                    var v = com.arcaneguilds.world.edolas.finale.FinaleData.get(srv).village;
                    look(srv.overworld(), v.getX() + 30.5, v.getY() + 20, v.getZ() - 34.5, v.getX() + 0.5, v.getY() + 1, v.getZ() + 0.5);
                });
                journeyStep = 73;
                journeyWait = 0;
            }
            case 73 -> {
                if (++journeyWait < 100 || !lit(mc) && journeyWait < 2400) return;
                int settlers = 0;
                for (var e : mc.level.entitiesForRendering())
                    if (e instanceof com.arcaneguilds.world.edolas.mobs.ExceedCitizen) settlers++;
                journeyShot(mc, "27-exceed-village", settlers > 0, "the Exceed Village with " + settlers + " Exceed");
                journeyStep = 99;
            }
            case 99 -> {
                try {
                    Files.createDirectories(root());
                    Files.writeString(root().resolve("journey.txt"), journeyLog.toString());
                } catch (java.io.IOException e) {
                    log("could not write journey.txt: " + e);
                }
                finish(mc);
            }
            default -> finish(mc);
        }
    }

    private static net.minecraft.world.Difficulty benchDifficulty;
    private static final java.util.List<com.arcaneguilds.world.edolas.boss.EdolasBoss> captains = new java.util.ArrayList<>();
    private static int fired = -1;

    private static void fire(net.minecraft.server.MinecraftServer srv, com.arcaneguilds.world.edolas.boss.BossRules.Boss which) {
        srv.execute(() -> {
            var lvl = srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL);
            for (var e : captains)
                if (e.boss() == which) {
                    e.setYRot(180);
                    e.mechanic(lvl);
                }
        });
    }
    private static int builtAt = -1;
    private static boolean framed;

    private static String crewOf(net.minecraft.server.MinecraftServer srv) {
        var ship = com.arcaneguilds.world.edolas.sky.RoyalAirship.current(srv);
        if (ship == null) return "no ship";
        var sb = new StringBuilder().append(ship.getPassengers().size()).append(" [");
        for (var e : ship.getPassengers()) sb.append(e.getType().toShortString()).append(' ');
        return sb.append("] at ").append(ship.blockPosition().toShortString()).toString();
    }

    /** True once the sky light where the camera is has caught up (a huge build leaves the light engine behind). */
    private static boolean lit(Minecraft mc) {
        var at = net.minecraft.core.BlockPos.containing(mc.gameRenderer.getMainCamera().getPosition());
        if (mc.level.getGameTime() % 200 == 0)
            log("waiting for light at " + at.toShortString() + " (player " + mc.player.blockPosition().toShortString()
                    + "): chunk " + mc.level.getChunkSource().hasChunk(at.getX() >> 4, at.getZ() >> 4)
                    + ", sky " + mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, at)
                    + ", sections drawn " + mc.levelRenderer.countRenderedSections()
                    + ", chunks " + mc.level.getChunkSource().getLoadedChunksCount());
        return mc.level.getChunkSource().hasChunk(at.getX() >> 4, at.getZ() >> 4)
                && mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, at) >= 14;
    }

    /** Puts the bench player, flying, at (x, y, z) looking at (tx, ty, tz) in Edolas. */
    private static void look(net.minecraft.server.MinecraftServer srv, double x, double y, double z, double tx, double ty, double tz) {
        look(srv.getLevel(com.arcaneguilds.world.edolas.Edolas.LEVEL), x, y, z, tx, ty, tz);
    }

    private static void look(net.minecraft.server.level.ServerLevel lvl, double x, double y, double z, double tx, double ty, double tz) {
        var srv = lvl.getServer();
        var sp = srv.getPlayerList().getPlayers().get(0);
        double dx = tx - x, dy = ty - y, dz = tz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        sp.getAbilities().flying = true;
        sp.onUpdateAbilities();
        sp.teleportTo(lvl, x, y, z, yaw, pitch);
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
            if (row.length > 2 && (row[0] == PlayerMenuScreen.Tab.ARMOUR || "armour-inventory".equals(row[2]))) return row[2] + ".png";
            if (row[0] == PlayerMenuScreen.Tab.GUIDE) return "guide-" + ((String) row[2]).replace(':', '-') + ".png";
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
            st.putInt("prestige", 3);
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

    /** A real Holder mage from the server: the starting items, four found ones, four carried and one in hand. */
    private static void setupHolderMenu(Minecraft mc, com.arcaneguilds.magic.School school) {
        var host = mc.getSingleplayerServer();
        if (host == null || mc.player == null) return;
        var id = mc.player.getUUID();
        var shelf = HOLDER_SHELF.get(benchLoadout);
        host.execute(() -> {
            var player = host.getPlayerList().getPlayer(id);
            if (player == null) return;
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var catalog = com.arcaneguilds.magic.MagicKits.active();
            var data = com.arcaneguilds.magic.Casting.state(player);
            com.arcaneguilds.magic.Casting.clear(player);
            data.school = school;
            data.setProgress(65, 0, 0);
            com.arcaneguilds.magic.HolderItems.start(catalog, data);
            for (String item : shelf) com.arcaneguilds.magic.ArsenalRules.grant(catalog, data, item);
            com.arcaneguilds.magic.Casting.setDrawnItem(player, shelf.getFirst());
            com.arcaneguilds.core.network.ModNetwork.sync(player);
        });
    }

    /** The four items a bench Holder mage bought or found, by picture name; the first is in hand. */
    private static final java.util.Map<String, java.util.List<String>> HOLDER_SHELF = java.util.Map.of(
            "gun", java.util.List.of("arcaneguilds:gun_spark_revolver", "arcaneguilds:gun_bisca_rifle",
                    "arcaneguilds:gun_oak_musket", "arcaneguilds:gun_starfall_rifle"),
            "card", java.util.List.of("arcaneguilds:card_the_lovers", "arcaneguilds:card_fountain",
                    "arcaneguilds:card_breeze", "arcaneguilds:card_the_world"),
            "sword", java.util.List.of("arcaneguilds:gear_gravity_sword_archenemy", "arcaneguilds:gear_gravity_sword_lodestone_sword",
                    "arcaneguilds:gear_gravity_sword_sealed_gravity_blade"),
            "doll", java.util.List.of("arcaneguilds:gear_seith_magic_soul_dolls", "arcaneguilds:gear_seith_magic_masked_orbit_totems",
                    "arcaneguilds:gear_seith_magic_soul_totem_ring"),
            "staff", java.util.List.of("arcaneguilds:gear_edolas_staves_five_magic_staves",
                    "arcaneguilds:gear_edolas_staves_illusion_lacrima_staff", "arcaneguilds:gear_edolas_staves_layered_circle_staves"),
            "key", java.util.List.of("arcaneguilds:key_sagittarius", "arcaneguilds:key_lyra",
                    "arcaneguilds:key_delphinus", "arcaneguilds:key_aquarius"),
            "requip", java.util.List.of("arcaneguilds:armor_heavens_wheel", "arcaneguilds:armor_black_wing",
                    "arcaneguilds:armor_seduction", "arcaneguilds:armor_nakagami"));

    private static void setupArmourMenu(Minecraft mc, com.arcaneguilds.magic.School school, boolean requip) {
        var host = mc.getSingleplayerServer();
        if (host == null || mc.player == null) return;
        var id = mc.player.getUUID();
        host.execute(() -> {
            var player = host.getPlayerList().getPlayer(id);
            if (player == null) return;
            // Review modes that stop after their own shots leave the bench camera in spectator, and a spectator's
            // armour reads as none, so the menu check failed (PR 180). Armour shots always need a real player.
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var data = com.arcaneguilds.magic.Casting.state(player);
            com.arcaneguilds.magic.Casting.clear(player);
            data.school = school;
            data.setProgress(65, 0, 0);
            data.earnJewel(85);
            String uniform = "arcaneguilds:guild_uniform";
            String knight = "arcaneguilds:rune_knight_armour";
            com.arcaneguilds.magic.Armour.grantSet(player, knight);
            for (var slot : com.arcaneguilds.magic.kit.ArmourCatalog.Slot.values()) {
                com.arcaneguilds.magic.Armour.equip(player, slot, slot.ordinal() < 2 ? knight : uniform);
            }
            if (requip) {
                String set = "arcaneguilds:armor_heavens_wheel";
                com.arcaneguilds.magic.Armour.grantReward(player, set);
                com.arcaneguilds.magic.Casting.setDrawnItem(player, set);
            }
            if (benchLoadout.equals("armour-inventory")) {
                // Cosmetics on, a vanilla chestplate (normal stats, not drawn) in the vanilla slot, a spare FairyCraft piece in the bag.
                var gear = com.arcaneguilds.magic.gear.GearSlots.ready(player);
                gear.setItem(com.arcaneguilds.magic.gear.GearSlots.COSMETIC,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_HELMET));
                gear.setItem(com.arcaneguilds.magic.gear.GearSlots.COSMETIC + 2,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_LEGGINGS));
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE));
                player.getInventory().add(com.arcaneguilds.magic.gear.FairyArmourItem.stack(
                        com.arcaneguilds.magic.kit.ArmourCatalog.Slot.FEET, knight));
            }
            com.arcaneguilds.core.network.ModNetwork.sync(player);
        });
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
            if (benchLoadout.startsWith("armour-")) {
                setupArmourMenu(mc, benchSchool, benchLoadout.equals("armour-requip"));
            } else if (HOLDER_SHELF.containsKey(benchLoadout)) {
                setupHolderMenu(mc, benchSchool);
            } else if (benchLoadout.equals("dev")) {
                if (row[0] != null) {
                    // The magic set command takes one player; @a was refused, so the dev shots had no mage to score.
                    server(mc, "execute as @a run fc magic set @s ice_make");
                    server(mc, "execute as @a run fc devmode");
                }
                ClientEvents.selected = 0;
            } else {
                menuState(mc, benchSchool);
            }
            if (row != null && benchLoadout.equals("armour-inventory")) {
                mc.options.guiScale().set(3);
                mc.resizeDisplay();
                mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
                log("capturing " + menuFile(menuStep) + " (guiScale=3)");
            } else if (row != null && row[0] == null) {
                // Spell HUD only, over the world, with 3 or 4 slots.
                int scale = benchLoadout.equals("b4") ? 4
                        : benchLoadout.startsWith("hud-s") ? Integer.parseInt(benchLoadout.substring(5)) : 2;
                if (benchLoadout.startsWith("hud-s")) {
                    var st = ClientPayloads.state;
                    st.putString("school", com.arcaneguilds.magic.School.ICE_MAKE.id);
                    st.putInt("level", 63);
                    st.putInt("prestige", 2);
                    st.putFloat("mana", 14f);
                    st.putFloat("max", 100f);
                    st.putBoolean("exceed_carrying", true);
                    st.putString("exceed", "happy");
                    st.putString("exceed_name", "Happy");
                    st.putString("exceed_tap", "Max Speed");
                    st.putFloat("travel_drain", 9f);
                    st.putString("slot1", "arcaneguilds:ice_make_eagle");
                    st.putString("slot2", "arcaneguilds:ice_make_shield");
                    st.putString("slot3", "arcaneguilds:ice_make_lance");
                    st.putString("slot4", "arcaneguilds:iced_shell");
                    st.putInt("cd1", 0);
                    st.putInt("cdt1", 40);
                    st.putInt("cost1", 10);
                    st.putInt("cd2", 32);
                    st.putInt("cdt2", 80);
                    st.putInt("cost2", 12);
                    st.putInt("cd3", 100);
                    st.putInt("cdt3", 160);
                    st.putInt("cost3", 18);
                    st.putInt("cd4", 0);
                    st.putInt("cdt4", 120);
                    st.putInt("cost4", 40);
                    st.putInt("dodge_cd", 24);
                    st.putInt("dodge_cdt", 40);
                    st.putInt("dodge_cost", 6);
                    st.putInt("slots", 4);
                    ClientEvents.selected = 0;
                    ClientPayloads.syncedAt = mc.level == null ? 0 : mc.level.getGameTime();
                }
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
                                : benchLoadout.equals("it") ? "arcaneguilds:armor_heavens_wheel"
                                : HOLDER_SHELF.containsKey(benchLoadout) ? HOLDER_SHELF.get(benchLoadout).getFirst()
                                : row[0] == PlayerMenuScreen.Tab.GUIDE ? benchLoadout : ""));
                log("capturing " + menuFile(menuStep) + " (guiScale=" + scale + ")");
            } else if (menuStep < shots) {
                var targetTab = MENU_TABS[menuStep % MENU_TABS.length];
                WardrobeClient.setBenchOverride(targetTab == PlayerMenuScreen.Tab.LOOK
                        ? new com.arcaneguilds.magic.cosmetic.Wardrobe.Look("right_shoulder", "crest_winged",
                                "mark_gold", "cape_scarlet_mantle", "outfit_astronomer_coat", "",
                                "aura_sunflare", "tint_warm_amber", 0)
                        : null);
                int scale = MENU_SCALES[menuStep / MENU_TABS.length];
                mc.options.guiScale().set(scale);
                mc.resizeDisplay();
                mc.setScreen(PlayerMenuScreen.benchPreview(targetTab));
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
            ledgerWait = benchLoadout.equals("dev") || HOLDER_SHELF.containsKey(benchLoadout) || benchLoadout.startsWith("armour-") ? 30 : 6;
            return;
        }
        if (--ledgerWait > 0) return;
        if (benchLoadout.equals("dev") && (ClientPayloads.state.getString("slot_power1").isEmpty()
                || ClientPayloads.state.getCompound("move_power").isEmpty())) {
            throw new IllegalStateException("Dev mode power data did not arrive from the integrated server");
        }
        if (benchLoadout.startsWith("armour-")) {
            var armour = ClientPayloads.state.getCompound("armour");
            boolean requip = benchLoadout.equals("armour-requip");
            if (armour.getInt("defense") <= 0 || requip == armour.getString("requip").isEmpty())
                throw new IllegalStateException("The Armour menu did not receive its server equipment");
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
            WardrobeClient.setBenchOverride(null);
            ClientPayloads.markNewBest(0, "");
            mc.options.guiScale().set(savedGuiScale);
            mc.resizeDisplay();
            mc.setScreen(null);
            engineeringStep = 0;
        }
    }

    private static void runEngineering(Minecraft mc) {
        if (engineeringStep >= ENGINEERING_FRAMES.length) {
            finish(mc);
            return;
        }
        var frame = ENGINEERING_FRAMES[engineeringStep];
        Vec3 at = LookBench.origin().add(engineeringStep * 12, 0, -14);
        if (engineeringWait == 0) {
            mc.options.hideGui = true;
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            server(mc, "gamemode spectator @a");
            server(mc, "time set 5500");
            server(mc, "weather clear");
            if (engineeringStep > 0) server(mc, "kill @e[tag=bench_engineering_vehicle]");
            String floor = frame == VehicleFrame.RIVER_BOAT || frame == VehicleFrame.SUBMARINE ? "water" : frame == VehicleFrame.DUNE_GLIDER ? "sand" : "polished_andesite";
            server(mc, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:%s",
                    (int) Math.floor(at.x) - 4, (int) at.y - 1, (int) Math.floor(at.z) - 4,
                    (int) Math.floor(at.x) + 4, (int) at.y - 1, (int) Math.floor(at.z) + 4, floor));
            if (frame != VehicleFrame.RIVER_BOAT && frame != VehicleFrame.SUBMARINE)
                server(mc, String.format(Locale.ROOT, "setblock %d %d %d arcaneguilds:engineering_bench",
                        (int) Math.floor(at.x) - 3, (int) at.y, (int) Math.floor(at.z) - 2));
            int equipment = VehiclePart.SE_PLUG.bit;
            if (frame == VehicleFrame.FOUR_WHEEL) equipment |= VehiclePart.ARMOUR.bit | VehiclePart.CANNON.bit | VehiclePart.BOOST.bit;
            server(mc, String.format(Locale.ROOT,
                    "summon arcaneguilds:%s %.3f %.3f %.3f {Tags:[\"bench_engineering_vehicle\"],equipment:%d,engine:{id:\"arcaneguilds:%s_engine\",count:1}}",
                    frame.id, at.x, at.y, at.z, equipment, frame.minTier.name().toLowerCase(Locale.ROOT)));
            double back = frame == VehicleFrame.MAGIC_BIKE ? 2.6 : frame == VehicleFrame.FOUR_WHEEL ? 3.6
                    : frame == VehicleFrame.PARTY_AIRSHIP ? 6.5 : frame == VehicleFrame.SUBMARINE ? 3.8 : 3.2;
            Vec3 camera = at.add(back, 1.0, back);
            lockedYaw = 135;
            lockedPitch = (float) Math.toDegrees(Math.atan2(1.0 + mc.player.getEyeHeight() - .65, Math.hypot(back, back)));
            locked = true;
            server(mc, String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f %.1f %.1f",
                    camera.x, camera.y, camera.z, lockedYaw, lockedPitch));
        }
        if (++engineeringWait < 55) return;
        boolean seen = java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                .anyMatch(e -> e instanceof LacrimaVehicle vehicle && vehicle.frame == frame
                        && vehicle.distanceToSqr(at) < 16 && vehicle.fitted(VehiclePart.SE_PLUG) && vehicle.engineTier() != null);
        if (!seen) {
            if (engineeringWait < 200) return;
            throw new IllegalStateException("Engineering bench fixture did not spawn " + frame.id);
        }
        Path output = root().resolve("engineering");
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(output);
            image.writeToFile(output.resolve(frame.id.replace('_', '-') + ".png").toFile());
            log("captured engineering/" + frame.id);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Could not save the engineering bench capture", e);
        }
        engineeringWait = 0;
        engineeringStep++;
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
                    case "self-close" -> tp(o.add(3.4, 1.35, 3.6), o.add(0, 1.1, 0.15));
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
                    case "spirits-canon" -> tp(o.add(0, 1.35, -4.4), o.add(-.6, 1.1, 1.5));
                    case "powerups-back" -> tp(o.add(0, 1.25, 11.4), o.add(0, 1.05, 1.5));
                    case "wardrobe-close-front" -> tp(o.add(0, 1.12, -2.9), o.add(0, 1.05, 1.5));
                    case "show-front" -> tp(o.add(0, 1.6, -2.7), o.add(0, 1.3, 1.5));
                    case "show-back" -> tp(o.add(0, 1.6, 5.7), o.add(0, 1.3, 1.5));
                    case "wardrobe-close-back" -> tp(o.add(0, 1.18, 5.9), o.add(0, 1.05, 1.5));
                    case "wardrobe-close-3q" -> tp(o.add(-3.0, 1.22, -1.75), o.add(0, 1.02, 1.5));
                    case "wardrobe-close-auras" -> tp(o.add(0, 1.20, -3.7), o.add(0, 1.05, 1.5));
                    case "weapons" -> tp(o.add(0, 1.05, -5.5), o.add(0, 1.10, 1.5));
                    case "weapons-observer" -> tp(o.add(-4.3, 1.3, -7.5), o.add(0, 1.15, 1.5));
                    case "dragon-forms" -> tp(o.add(0, .75, -2.9), o.add(0, 1.3, 1.5));
                    case "powerups-dual" -> tp(o.add(0, .95, -3.6), o.add(0, 1.1, 1.5));
                    case "powerup-close-0", "powerup-close-1", "powerup-close-2", "powerup-close-3", "powerup-close-4" -> {
                        double x = LookScenes.POWER_SPACING * (3.5 - (preset.charAt(preset.length() - 1) - '0'));
                        yield tp(o.add(x + 1.2, .1, -2.3), o.add(x, 1.0, 1.5));
                    }
                    case "df-close-0", "df-close-1", "df-close-2", "df-close-3", "df-close-4", "df-close-5", "df-close-6" -> {
                        double x = LookScenes.POWER_SPACING * (3.0 - (preset.charAt(preset.length() - 1) - '0'));
                        yield tp(o.add(x + 1.15, .15, -2.2), o.add(x, 1.0, 1.5));
                    }
                    case "forms" -> tp(o.add(.25, .1, -3.0), o.add(0, -.5, 1.5));
                    case "forms-crowd" -> tp(o.add(.25, .3, -4.2), o.add(0, -.2, 1.5));
                    case "spells" -> tp(o.add(.4, 4.4, -5.2), o.add(.4, -.6, 3.6));
                    case "forms-crowd-back" -> tp(o.add(.25, 1.2, 7.8), o.add(0, .3, 1.5));
                    case "souls" -> tp(o.add(.25, .15, -3.1), o.add(0, -.45, 1.5));
                    case "souls-back" -> tp(o.add(-.25, .45, 6.1), o.add(0, -.3, 1.5));
                    case "dodges" -> tp(o.add(0, 2.5, -2.5), o.add(0, .8, 4.2));
                    case "exceeds" -> tp(o.add(0, 1.1, -4.6), o.add(0, 1.1, 0.0));
                    case "exceeds-back" -> tp(o.add(0, 1.25, 4.4), o.add(0, 1.1, 0.0));
                    case "exceeds-flight" -> tp(o.add(0, 2.0, -4.4), o.add(0, 1.55, 0.0));
                    case "exceeds-flight-back" -> tp(o.add(0, 2.1, 4.6), o.add(0, 1.55, 0.0));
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
            boolean overworld = shot[1].equals("overworld");
            // the Sky Bank is big: draw far enough to see all of it from the approach
            if (overworld && mc.options.renderDistance().get() < 12) mc.options.renderDistance().set(12);
            if (!overworld && (realmStep == 0 || !shot[1].equals(REALMS[realmStep - 1][1])))
                server(mc, (shot[1].equals("tartaros") ? "tartaros send " : "spiritworld send ") + name);
            server(mc, String.format(Locale.ROOT, "execute in %s:%s run tp @a %s %s %s %s %s",
                    overworld ? "minecraft" : "arcaneguilds", shot[1], shot[2], shot[3], shot[4], shot[5], shot[6]));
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
    static void server(Minecraft mc, String command) {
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
                p -> p.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(ContentBench.ONLY ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions();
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

    /** Step 4.9 bench: the first spell of the Legendary item that {@code move}'s item belongs to's school carries. */
    private static String firstLegendarySpell(MoveDef move) {
        var school = com.arcaneguilds.magic.MagicKits.active().schools().get(move.school());
        if (school == null) return "";
        for (var e : school.arsenal())
            if (e.rarity() == com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.LEGENDARY)
                for (var spell : com.arcaneguilds.magic.ItemKits.spells(com.arcaneguilds.magic.MagicKits.active(), e))
                    return spell.id();
        return "";
    }
}
