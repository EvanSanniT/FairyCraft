package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.Step38bShapes;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxModels;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.client.fx.Seals;

import net.minecraft.world.phys.Vec3;

/**
 * Look-update bench scenes that are not moves yet. LANCE is the L2 gate: three ice lances in flight
 * towards the 10-block dummy, as in the concept render. SHAPES shows every MeshFx primitive in a
 * material, plus the sample spell shapes, for review.
 */
final class LookScenes {
    private LookScenes() {}

    static CrowdLoadScene crowd20;

    enum Scene {
        LANCE,
        SHAPES,
        /** L3 gate: every school's seal at the size cast in hand, 15 blocks from the caster. */
        SEALS,
        /** L3 gate: four casters spamming bursts; FxBudget must hold every cap. */
        CROWD,
        /**
         * L4 gate: a heavy earth hit on the 10-block dummy, a heavy demon hit on the 15-block one, a
         * normal purple-flame hit on the 3-block one, a miss and a clash. Each captured beat shows a
         * later stage of the same impacts: marks, flash, ring and debris, falling debris, the marks left.
         */
        IMPACT,
        /**
         * L5 gate: five stand-in casters (client-only player models) facing the camera, one per cast
         * pose, with seals, silhouettes and callouts. Beats: tell starting, tell held, release, release
         * held, easing out.
         */
        POSES,
        /**
         * L6 hero slice: Ice-Make: Shield, Purple Rain and Soul Extinctor cast by three stand-ins at
         * the 10-block dummy. Beats: charging, firing, impact, cracks and burns, shield shatter.
         */
        HERO,
        /**
         * L7 forms: two stand-ins facing the camera wearing Beast Arm: Iron Bull and Satan Soul,
         * moving through cast poses so the gauntlet and horns can be seen following the arm and head.
         * Beats: resting, wind-up starting, wind-up held, release, after.
         */
        FORMS,
        POWERUPS,
        WEAPONS,
        /**
         * Step 2.3 overhead rank seals & prestige numerals: two mages at different ranks/prestige
         * captured in daylight and at night.
         */
        RANKS,
        /**
         * Step 2.19 movement forms: six stand-ins in a row, drawn as if running (High Speed: Run, Ice-Make: Floor,
         * Wind Ride, Water Ride, Giant, Animal Soul: Bird), with a Teleport blink and a Lightning Travel bolt
         * fired behind them each beat.
         */
        TRAVEL,
        /** Step 3.2: the Lost Magic teachers (a dragon awake, one asleep, one duelling, a shrine keeper, the mirror demon). */
        TEACHERS,
        /** Step 3.2: all seven dragons side by side. */
        DRAGONS,
        /** Step 3.11: all five two-caster element reactions side by side with puffs and callouts. */
        REACTIONS,
        /** Step 3.12b: paginated gallery of all 38 schools' 2 movement spells. */
        DODGES,
        /** Step 3.12c: all 7 Dragon Slayer Exceed companions, idle on shoulder and carrying in Aera flight. */
        EXCEEDS,
        /** Dec 25: up to four mages casting real spells side by side, seen from the side: the page in {@link #spells}. */
        SPELLS,
        RAIDS
    }

    private static final int LANCE_TICKS = 24, SHAPES_TICKS = 80, IMPACT_TICKS = 40, RANKS_TICKS = 24;
    private static final FxPose POSE = new FxPose();

    static com.arcaneguilds.magic.kit.RaidDef raid;

    static int duration(Scene scene) {
        if (scene == Scene.RAIDS) return UnisonFx.END;
        return scene == Scene.LANCE || scene == Scene.RANKS ? LANCE_TICKS
                : scene == Scene.IMPACT || scene == Scene.POSES || scene == Scene.HERO || scene == Scene.FORMS
                || scene == Scene.TRAVEL || scene == Scene.TEACHERS || scene == Scene.DRAGONS
                || scene == Scene.REACTIONS || scene == Scene.DODGES || scene == Scene.EXCEEDS || scene == Scene.SPELLS
                ? IMPACT_TICKS : SHAPES_TICKS;
    }

    // Peaks seen while CROWD runs: live particles, most from one player, most from one cast.
    static int peakLive, peakPlayer, peakCast, crowdCasts;
    private static int crowdClock;

    static void resetPeaks() {
        peakLive = peakPlayer = peakCast = crowdCasts = 0;
        impactAge = -1;
        impactBeat = -2;
        ImpactFx.clear();
        removeCasters();
        removeHeroes();
        removeFormers();
        removeRankers();
        removeTravelers();
        removeExceeders();
        spellBeat = -2;
        UnisonFx.clearStandIns();
        removeTeachers();
        ReactionFx.clear();
        reactionBeat = -2;
        dodgeBeat = -2;
        crowdClock = 0;
    }

    private static final SchoolFx[] CROWD_SCHOOLS = {SchoolFx.FIRE, SchoolFx.ICE_MAKE, SchoolFx.LIGHTNING, SchoolFx.DEMON};

    private static Vec3 crowdCaster(int k) {
        return new Vec3(k < 2 ? -4 + k * 1.5 : 2.5 + (k - 2) * 1.5, 0, 5 + (k % 2) * 2);
    }

    /** Called every client tick while a scene is shown (even when the frame is frozen for capture). */
    static void tick(Scene scene, Vec3 origin) {
        if (scene == Scene.IMPACT) impacts(origin);
        if (scene == Scene.POSES) poses(origin);
        if (scene == Scene.HERO) hero(origin);
        if (scene == Scene.FORMS) forms(origin);
        if (scene == Scene.POWERUPS) powerUps(origin);
        if (scene == Scene.RAIDS) UnisonFx.standIns(origin);
        if (scene == Scene.WEAPONS) weaponStandIns(origin);
        if (scene == Scene.RANKS) ranks(origin);
        if (scene == Scene.TRAVEL) travel(origin);
        if (scene == Scene.TEACHERS || scene == Scene.DRAGONS) teachers(scene, origin);
        if (scene == Scene.REACTIONS) reactions(origin);
        if (scene == Scene.DODGES) dodges(origin);
        if (scene == Scene.EXCEEDS) exceeds(origin);
        if (scene == Scene.SPELLS) spells(origin);
        if (scene != Scene.CROWD) return;
        int clock = crowdClock++;
        Vec3 target = origin.add(0, 1.2, 10.5);
        for (int k = 0; k < 4; k++) {
            int owner = -1000 - k;
            long cast = (clock + k * 2) / 8;
            Vec3 hand = origin.add(crowdCaster(k)).add(0, 1.4, 0);
            Vec3 dir = target.subtract(hand);
            int phase = (clock + k * 2) % 8;
            if (phase == 0) {
                crowdCasts++;
                MagicFx.benchBurst(CROWD_SCHOOLS[k], 0, 10, hand, dir, owner, cast, false);
            }
            // Five bolts in flight each tick, as a heavy multi-projectile cast.
            for (int b = 0; b < 5; b++) {
                Vec3 at = hand.add(dir.scale((phase + 1) / 8.0)).add((b - 2) * .3, 0, 0);
                MagicFx.benchBurst(CROWD_SCHOOLS[k], 1, 2, at, dir.scale(-1), owner, cast, false);
                if (phase == 7) MagicFx.benchBurst(CROWD_SCHOOLS[k], 2, 18, target.add((b - 2) * .3, 0, 0), new Vec3(0, 1, 0), owner, cast, false);
            }
            peakPlayer = Math.max(peakPlayer, MagicFx.PARTICLES.liveFrom(owner));
            peakCast = Math.max(peakCast, MagicFx.PARTICLES.liveFromCast(owner, cast));
        }
        peakLive = Math.max(peakLive, MagicFx.PARTICLES.live());
    }

    private static int impactAge = -1, impactBeat = -2;
    /** How long ago (fx ticks) the impacts happened for each captured beat. */
    private static final int[] IMPACT_STAGE = {40, 0, 3, 6, 16};

    private static void impacts(Vec3 origin) {
        int age = LookBench.age(), beat = LookBench.beat();
        if (age == impactAge && beat == impactBeat) return;
        impactAge = age;
        impactBeat = beat;
        int aged;
        if (beat >= 0) {
            // Each captured beat shows one clean stage, not leftovers from the previous beat.
            ImpactFx.clear();
            aged = IMPACT_STAGE[beat];
        }
        else if (age % 20 == 0) aged = 0;
        else return;
        ImpactFx.hit(def("arcaneguilds:iron_rock_spikes"), origin.add(0, 1.2, 10), true, aged);
        ImpactFx.hit(def("arcaneguilds:soul_extinctor"), origin.add(0, 1.2, 15), true, aged);
        ImpactFx.hit(def("arcaneguilds:purple_rain"), origin.add(0, 1.2, 3), false, aged);
        ImpactFx.miss(def("arcaneguilds:water_slicer"), origin.add(2.5, .1, 6));
        ImpactFx.clash(def("arcaneguilds:ice_make_shield"), origin.add(-2, 1.2, 6));
        LookBench.redraw();
    }

    private static com.arcaneguilds.magic.kit.MoveDef def(String id) {
        return com.arcaneguilds.magic.MagicKits.def(id);
    }

    // ---- POSES ----

    private static final String[] POSE_MOVES = {
        "arcaneguilds:ice_make_shield",
        "arcaneguilds:water_slicer",
        "arcaneguilds:iron_rock_spikes",
        "arcaneguilds:soul_extinctor",
        "arcaneguilds:heavens_wheel_blumenblatt"
    };
    private static final double[][] CASTER_AT = {{-5.2, 6.5}, {-2.6, 6.5}, {0, 6.5}, {2.6, 6.5}, {5.2, 6.5}};
    private static final net.minecraft.client.player.RemotePlayer[] CASTERS = new net.minecraft.client.player.RemotePlayer[5];
    // For each captured beat: ticks since the tell began, and since the release (-1 = not yet).
    private static final int[][] POSE_STAGE = {{1, -1}, {8, -1}, {15, 1}, {18, 4}, {23, 9}};
    private static int poseAge = -1, poseBeat = -2;

    static void removeCasters() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        for (int k = 0; k < CASTERS.length; k++) {
            if (CASTERS[k] != null && level != null)
                level.removeEntity(CASTERS[k].getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            CASTERS[k] = null;
        }
        poseAge = -1;
        poseBeat = -2;
    }

    private static void spawnCasters(Vec3 origin) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        for (int k = 0; k < CASTERS.length; k++) {
            if (CASTERS[k] != null && CASTERS[k].level() == level && !CASTERS[k].isRemoved()) continue;
            var profile = new com.mojang.authlib.GameProfile(
                    java.util.UUID.nameUUIDFromBytes(("fairycraft-bench-caster-" + k).getBytes()), "Caster" + (k + 1));
            var p = new net.minecraft.client.player.RemotePlayer(level, profile);
            Vec3 at = origin.add(CASTER_AT[k][0], 0, CASTER_AT[k][1]);
            p.moveTo(at.x, at.y, at.z, 180, 0);
            p.setYHeadRot(180);
            p.yBodyRot = p.yBodyRotO = 180;
            level.addEntity(p);
            CASTERS[k] = p;
        }
    }

    static net.minecraft.nbt.CompoundTag fx(com.arcaneguilds.magic.kit.MoveDef m, String phase, int owner, Vec3 a, Vec3 b,
                                                    int ticks, double size, long stamp) {
        var t = new net.minecraft.nbt.CompoundTag();
        t.putString("move", m.id());
        t.putString("phase", phase);
        t.putInt("owner", owner);
        t.putLong("stamp", stamp);
        t.putInt("ticks", ticks);
        t.putDouble("size", size);
        t.putDouble("x", a.x);
        t.putDouble("y", a.y);
        t.putDouble("z", a.z);
        t.putDouble("u", b.x);
        t.putDouble("v", b.y);
        t.putDouble("w", b.z);
        return t;
    }

    private static long poseStamp;

    private static void poses(Vec3 origin) {
        spawnCasters(origin);
        int age = LookBench.age(), beat = LookBench.beat();
        if (age == poseAge && beat == poseBeat) return;
        poseAge = age;
        poseBeat = beat;
        int sinceTell, sinceRelease;
        if (beat >= 0) {
            sinceTell = POSE_STAGE[beat][0];
            sinceRelease = POSE_STAGE[beat][1];
            LedgerEffects.clear();
        } else if (age % 30 == 0) {
            sinceTell = 0;
            sinceRelease = -1;
        } else if (age % 30 == 14) {
            sinceTell = -1;
            sinceRelease = 0;
        } else return;
        poseStamp++;
        for (int k = 0; k < CASTERS.length; k++) {
            var c = CASTERS[k];
            if (c == null) continue;
            var m = def(POSE_MOVES[k]);
            Vec3 eye = c.getEyePosition(), ahead = eye.add(0, -.2, -3);
            if (sinceTell >= 0)
                LedgerEffects.benchReceive(fx(m, "tell", c.getId(), eye, ahead, 40, 1, poseStamp), sinceTell);
            if (sinceRelease >= 0) {
                String phase = "arcaneguilds:ice_make_shield".equals(m.id()) ? "guard" : "strike";
                Vec3 a = eye.add(0, -.35, -.5);
                LedgerEffects.benchReceive(fx(m, phase, c.getId(), a, a.add(0, 0, -2.5), 12,
                        phase.equals("guard") ? 1.4 : .5, poseStamp), sinceRelease);
            }
        }
        LookBench.redraw();
    }

    // ---- HERO ----

    private static final String[] HERO_MOVES = {
        "arcaneguilds:ice_make_shield", "arcaneguilds:purple_rain", "arcaneguilds:soul_extinctor"
    };
    private static final double[] HERO_X = {3.5, 0, -3.5};
    private static final net.minecraft.client.player.RemotePlayer[] HEROES = new net.minecraft.client.player.RemotePlayer[3];
    // Per beat: ticks since tell, since release (-1 none), since the purple hit (-1 none), shield hits, shattered ago (-1 not).
    private static final int[][] HERO_STAGE = {{6, -1, -1, 0, -1}, {14, 2, -1, 0, -1}, {17, 5, 0, 1, -1},
        {21, 9, 4, 1, -1}, {-1, -1, 10, 1, 3}};
    private static int heroAge = -1, heroBeat = -2;
    /** Bench: when 0 to 2, only that hero caster stands and casts (a close-up of one move). */
    static int heroOnly = -1;

    static void removeHeroes() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        for (int k = 0; k < HEROES.length; k++) {
            if (HEROES[k] != null && level != null)
                level.removeEntity(HEROES[k].getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            HEROES[k] = null;
        }
        heroAge = -1;
        heroBeat = -2;
    }

    private static void hero(Vec3 origin) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        for (int k = 0; k < HEROES.length; k++) {
            if (heroOnly >= 0 && k != heroOnly) continue;
            if (HEROES[k] != null && HEROES[k].level() == level && !HEROES[k].isRemoved()) continue;
            var profile = new com.mojang.authlib.GameProfile(
                    java.util.UUID.nameUUIDFromBytes(("fairycraft-bench-hero-" + k).getBytes()), "Hero" + (k + 1));
            var p = new net.minecraft.client.player.RemotePlayer(level, profile);
            Vec3 at = origin.add(HERO_X[k], 0, 1.5);
            p.moveTo(at.x, at.y, at.z, 0, 0);
            p.setYHeadRot(0);
            p.yBodyRot = p.yBodyRotO = 0;
            level.addEntity(p);
            HEROES[k] = p;
        }
        int age = LookBench.age(), beat = LookBench.beat();
        if (age == heroAge && beat == heroBeat) return;
        heroAge = age;
        heroBeat = beat;
        int[] st;
        if (beat >= 0) {
            st = HERO_STAGE[beat];
            LedgerEffects.clear();
            ImpactFx.clear();
        } else if (age % 40 == 0) st = new int[] {0, -1, -1, 0, -1};
        else if (age % 40 == 14) st = new int[] {-1, 0, -1, 0, -1};
        else if (age % 40 == 17) st = new int[] {-1, -1, 0, 1, -1};
        else return;
        poseStamp++;
        Vec3 dummy = origin.add(0, 1.2, 10);
        for (int k = 0; k < HEROES.length; k++) {
            var c = HEROES[k];
            if (c == null) continue;
            var m = def(HERO_MOVES[k]);
            int id = c.getId();
            Vec3 eye = c.getEyePosition(), hand = eye.add(0, -.35, .5);
            Vec3 target = dummy.add(HERO_X[k] * .5, 0, 0);
            if (st[0] >= 0) LedgerEffects.benchReceive(fx(m, "tell", id, eye, target, 40, 1, poseStamp), st[0]);
            if (st[1] >= 0) {
                if ("arcaneguilds:ice_make_shield".equals(m.id())) {
                    Vec3 center = c.position().add(0, com.arcaneguilds.magic.IceGuard.LIFT, com.arcaneguilds.magic.IceGuard.REACH);
                    LedgerEffects.benchReceive(fx(m, "guard", id, center, center.add(0, 0, 1), 45, com.arcaneguilds.magic.IceGuard.WIDE, poseStamp), st[1]);
                } else if ("arcaneguilds:purple_rain".equals(m.id())) {
                    for (int i = -2; i <= 2; i++)
                        LedgerEffects.benchReceive(fx(m, "strike", id, hand,
                                hand.add(target.subtract(hand).yRot(i * 0.105f)), 9, 1, poseStamp), st[1]);
                } else LedgerEffects.benchReceive(fx(m, "strike", id, hand, target, 10, .45, poseStamp), st[1]);
            }
            if ("arcaneguilds:purple_rain".equals(m.id()) && st[2] >= 0)
                ImpactFx.hit(m, dummy, false, st[2]);
            if ("arcaneguilds:ice_make_shield".equals(m.id())) {
                Vec3 center = c.position().add(0, com.arcaneguilds.magic.IceGuard.LIFT, com.arcaneguilds.magic.IceGuard.REACH);
                if (st[3] > 0 && st[1] < 0 && st[4] < 0)
                    LedgerEffects.benchReceive(fx(m, "guard", id, center, center.add(0, 0, 1), 45, com.arcaneguilds.magic.IceGuard.WIDE, poseStamp), 8);
                for (int h = 0; h < st[3]; h++)
                    LedgerEffects.benchReceive(fx(m, "clash", id, center.add(.3, .2, 0), center.add(.3, .2, 1), 1, 1, poseStamp), 0);
                if (st[4] >= 0) {
                    LedgerEffects.benchReceive(fx(m, "guard", id, center, center.add(0, 0, 1), 45, com.arcaneguilds.magic.IceGuard.WIDE, poseStamp), 20);
                    LedgerEffects.benchReceive(fx(m, "end", id, center, center.add(0, 0, 1), 2, 1, poseStamp), 0);
                    for (int i = 0; i < st[4]; i++) ImpactFx.tickDebrisForBench();
                }
            }
        }
        LookBench.redraw();
    }

    // ---- FORMS ----

    private static final String[] FORM_MOVES = {
        "arcaneguilds:beast_arm_iron_bull", "arcaneguilds:soul_extinctor"
    };
    /** The crowd: three partial forms, then the same three magics' full transformations (Evan, Dec 11). */
    private static final String[] CROWD_MOVES = {
        "arcaneguilds:beast_arm_iron_bull", "arcaneguilds:soul_extinctor", "arcaneguilds:animal_soul_cat",
        "arcaneguilds:beast_soul_full", "arcaneguilds:satan_soul_full", "arcaneguilds:animal_soul_harpy"
    };
    private static final String[] FORM_POSES = {
        "arcaneguilds:beast_arm_iron_bull", "arcaneguilds:soul_extinctor"
    };
    private static final double[] FORM_X = {1.1, -1.1}, CROWD_X = {3.25, 1.95, .65, -.65, -1.95, -3.25};
    private static final net.minecraft.client.player.RemotePlayer[] FORMERS = new net.minecraft.client.player.RemotePlayer[8];
    /** Bench: four wearers (Iron Bull, Satan Soul, Iron Bull, Satan Soul) to check the frame cost and callouts. */
    static boolean formCrowd;
    /** What the crowd wears: the forms above, or a page of FC_BENCH_TAKE_OVER. */
    static String[] crowd = CROWD_MOVES;
    /** Step 3.12b: Dark Écriture: Darkness & Astral Body front and back. */
    private static final String[] FORMS_312B = {
        "arcaneguilds:dark_ecriture_darkness_full", "arcaneguilds:astral_body_full"
    };
    static boolean forms312b;
    /** Step 3.9c bench: the page of soul full forms shown two at a time (-1 = off). */
    static int soulPage = -1;
    static final int SOULS_PER_PAGE = 2;
    static int dodgePage = 0;
    static final int DODGES_PER_PAGE = 8;
    private static int dodgeBeat = -2;
    private static final double[] SOUL_X = {1.5, -1.5};
    static int formPeakLive;
    // Per beat: ticks since the tell (-1 none), since the release (-1 none).
    private static final int[][] FORM_STAGE = {{-1, -1}, {2, -1}, {9, -1}, {14, 1}, {-1, -1}};
    private static int formAge = -1, formBeat = -2;

    static void removeFormers() {
        BENCH_COMPANIONS.clear();
        StarDressFx.clearBench();
        var level = net.minecraft.client.Minecraft.getInstance().level;
        for (int k = 0; k < FORMERS.length; k++) {
            if (FORMERS[k] != null && level != null)
                level.removeEntity(FORMERS[k].getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            FORMERS[k] = null;
        }
        formAge = -1;
        formBeat = -2;
        formCrowd = false;
        crowd = CROWD_MOVES;
        TakeOverWorn.benchRun = false;
        forms312b = false;
        armourPage = -1;
        wardrobeBench = "";
        WardrobeClient.clearBenchLooks();
        GearLook.clear();
        spiritPage = -1;
        spiritCanonPage = -1;
        soulPage = -1;
        formPeakLive = 0;
    }

    private static final String[] POWER_IDS = {"dragon_force", "white_drive", "shadow_drive",
            "demonization", "god_slayer_state", "lightning_flame_mode", "iron_shadow_mode", "white_shadow_mode"};
    private static final String[] POWER_SCHOOLS = {"fire_dragon_slayer", "white_dragon_slayer", "shadow_dragon_slayer",
            "ice_devil_slayer", "fire_god_slayer", "fire_dragon_slayer", "iron_dragon_slayer", "shadow_dragon_slayer"};
    static boolean dualModesClose;
    /** Step 4.17: line up all 7 Dragon Force elements side-by-side in the POWERUPS scene. */
    static boolean dragonForceElements;
    private static final String[] DF_SCHOOLS = {"fire_dragon_slayer", "iron_dragon_slayer", "sky_dragon_slayer",
            "lightning_dragon_slayer", "poison_dragon_slayer", "white_dragon_slayer", "shadow_dragon_slayer"};
    private static final String[] DF_NAMES = {"FireDF", "IronDF", "SkyDF", "BoltDF", "PoisonDF", "WhiteDF", "ShadowDF"};

    /** Bench: every Dragon Slayer form, three mages a page (-1 = off); each beat turns them, the last one runs and punches. */
    static int formsPage = -1;
    /** Bench: the page's first form on the player themselves, seen through their own eyes. */
    static boolean formsOwn;
    /** Bench: how the page's three forms hold themselves: sneaking, swimming (two beats) and punching (two). */
    static boolean formsPoses;
    static final String[][] DRAGON_FORMS = {
            {"dragon_force", "fire_dragon_slayer"}, {"dragon_force", "lightning_dragon_slayer"}, {"dragon_force", "iron_dragon_slayer"},
            {"dragon_force", "sky_dragon_slayer"}, {"dragon_force", "poison_dragon_slayer"}, {"dragon_force", "white_dragon_slayer"},
            {"dragon_force", "shadow_dragon_slayer"}, {"white_drive", "white_dragon_slayer"}, {"shadow_drive", "shadow_dragon_slayer"},
            {"lightning_flame_mode", "fire_dragon_slayer"}, {"iron_shadow_mode", "iron_dragon_slayer"}, {"white_shadow_mode", "shadow_dragon_slayer"},
            {"fire_dragon_king_mode", "fire_dragon_slayer"}};
    private static final float[] TURNS = {180, 140, 90, 0, 200};

    private static void dragonForms(Vec3 origin) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        int age = LookBench.age(), beat = LookBench.beat();
        for (int i = 0; i < 3 && formsPage * 3 + i < DRAGON_FORMS.length; i++) {
            String[] form = DRAGON_FORMS[formsPage * 3 + i];
            net.minecraft.world.entity.LivingEntity who = mc.player;
            if (!formsOwn) {
                if (FORMERS[i] == null || FORMERS[i].isRemoved() || FORMERS[i].level() != mc.level) {
                    FORMERS[i] = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(
                            java.util.UUID.nameUUIDFromBytes(("fairycraft-bench-form-" + form[0] + form[1]).getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                            "Form" + (formsPage * 3 + i)));
                    Vec3 pos = origin.add(3.3 * (1 - i), 0, 1.5);
                    FORMERS[i].moveTo(pos.x, pos.y, pos.z, 180, 0);
                    mc.level.addEntity(FORMERS[i]);
                }
                who = FORMERS[i];
                float turn = powerErupt ? 180 : TURNS[Math.max(0, beat)];
                who.setYRot(turn);
                who.yRotO = turn;
                who.setYHeadRot(turn);
                who.yHeadRotO = who.yBodyRot = who.yBodyRotO = turn;
                boolean runs = !powerErupt && beat == 4;
                who.zo = who.getZ() + (runs ? .2 : 0);
                who.walkAnimation.setSpeed(runs ? 1 : 0);
                who.attackAnim = who.oAttackAnim = runs ? .35f : 0;
                if (formsPoses) {
                    boolean swims = beat == 1 || beat == 2;
                    who.setPose(beat == 0 ? net.minecraft.world.entity.Pose.CROUCHING : swims ? net.minecraft.world.entity.Pose.SWIMMING : net.minecraft.world.entity.Pose.STANDING);
                    who.setShiftKeyDown(beat == 0);
                    who.setSwimming(swims);
                    who.attackAnim = who.oAttackAnim = beat >= 3 ? .3f : 0;
                }
            }
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.putInt("owner", who.getId());
            boolean erupt = powerErupt && beat != eruptBeat[i];
            if (erupt) eruptBeat[i] = beat;
            tag.putString("phase", erupt ? "powerup_start" : "powerup_track");
            tag.putString("powerup", "arcaneguilds:" + form[0]);
            tag.putString("school", "arcaneguilds:" + form[1]);
            LedgerEffects.benchReceive(tag, erupt ? ERUPT_AGES[Math.clamp(beat, 0, 4)] : 4);
            if (formsOwn) break;
        }
        if (age != formAge || beat != formBeat) {
            formAge = age;
            formBeat = beat;
            LookBench.redraw();
        }
    }

    /** The eruption bench job: each beat shows the power-ups this many ticks into their eruption. */
    static boolean powerErupt;
    /** Bench: the page of armour sets worn by the power-up line (-1 = off). */
    static int armourPage = -1;
    /** Step 4.13 bench: showcase guild marks, capes, outfits, or aura colours along the power-up line. */
    static String wardrobeBench = "";
    /** Bench: the Holder items shown in the hand, three mages a page. */
    static java.util.List<String> heldBench = java.util.List.of();
    /** Part 8 gear bench: one item per accessory shape, three mages a page. */
    static final String[] GEAR_SAMPLES = {
            "water/rainwater_vial", "water/tideglass_bracelet", "water/cloudburst_pendant",
            "titan/titan_belt", "seith_magic/soul_dolls", "sky_dragon_slayer/sky_dragon_wind_chimes",
            "sky_dragon_slayer/reed_flute", "wind/gale_fan", "arc_of_time/reversing_pocket_watch",
            "fire_dragon_slayer/kiln_tooth_pendant", "poison_dragon_slayer/poison_dragon_lacrima_focus", "sky_god_slayer/inkwind_sash",
            "lightning/storm_lacrima_headset", "script_magic/black_letter_grimoire", "high_speed/sprint_spikes",
            "edolas_staves/illusion_lacrima_staff", "gravity_sword/archenemy", "crash/crash_lacrima_maul"};
    /** Evan (Dec 20): the page of Celestial spirit bodies shown beside the power-up line (-1 = off). */
    static int spiritPage = -1;
    /** Phase 4 Part 2: canon spirit showcase pages (0=Horologium shelter, 1=Aquarius wave, 2=Virgo dig, 3=Gemini copy). */
    static int spiritCanonPage = -1;
    /** Every Celestial spirit, in key order (Zodiac, silver, bronze). */
    static final String[] SPIRITS = {"leo", "aries", "aquarius", "gemini", "capricorn", "taurus", "cancer", "virgo",
            "libra", "scorpio", "sagittarius", "pisces", "canis_minor", "lyra", "horologium", "crux", "pyxis", "caelum",
            "ophiuchus", "corvus", "lepus", "delphinus", "columba", "grus", "lacerta", "tucana", "sculptor", "fornax",
            "sagitta", "triangulum", "apus", "norma", "cygnus", "draco", "pegasus", "orion", "perseus", "cassiopeia",
            "andromeda", "phoenix", "ursa_minor", "hydra"};
    /** Step 4.8 bench: the power-up line shows Second Origin releases and auras, with Celestial companions. */
    static boolean originBench;
    private static final int[] ORIGIN_PRESTIGE = {1, 3, 5, 5, 1, 2, 4, 5};
    private static final String[] ORIGIN_SCHOOLS = {"fire_dragon_slayer", "ice_make", "lightning_dragon_slayer",
            "arc_of_time", "celestial_spirit", "celestial_spirit", "celestial_spirit", "celestial_spirit"};
    private static final String[] ORIGIN_KEYS = {"", "", "", "", "leo", "aquarius", "taurus", "canis_minor"};
    /** Bench companions drawn by {@link TeacherFx}: feet position, key, synced AI state, and optional copy tint. */
    record BenchCompanion(Vec3 feet, String key, byte state, int tint) {
        BenchCompanion(Vec3 feet, String key) {
            this(feet, key, com.arcaneguilds.magic.SpiritCompanion.STATE_NORMAL, -1);
        }
    }
    static final java.util.List<BenchCompanion> BENCH_COMPANIONS = new java.util.ArrayList<>();
    private static final int[] ERUPT_AGES = {1, 3, 6, 11, 20};
    private static final int[] eruptBeat = new int[POWER_IDS.length];
    static {
        java.util.Arrays.fill(eruptBeat, -9);
    }

    /** Blocks between the bench's power-up mages: wide enough that the new auras don't overlap (Dec 13). */
    static final double POWER_SPACING = 2.4;

    private static void powerUps(Vec3 origin) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        int age = LookBench.age(), beat = LookBench.beat();
        if (formsPage >= 0) {
            dragonForms(origin);
            return;
        }
        int first = dualModesClose ? 5 : 0;
        int last = spiritCanonPage >= 0 ? 2 : !wardrobeBench.isEmpty() ? wardrobeCount()
                : dragonForceElements ? DF_SCHOOLS.length : POWER_IDS.length;
        for (int i = first; i < last; i++) {
            String id = i < POWER_IDS.length ? POWER_IDS[i] : POWER_IDS[0];
            String sch = dragonForceElements ? DF_SCHOOLS[i]
                    : i < POWER_SCHOOLS.length ? POWER_SCHOOLS[i] : POWER_SCHOOLS[0];
            if (FORMERS[i] == null || FORMERS[i].isRemoved() || FORMERS[i].level() != level) {
                var profile = new com.mojang.authlib.GameProfile(
                        java.util.UUID.nameUUIDFromBytes(("fairycraft-bench-powerup-" + (dragonForceElements ? "df-" + sch : id + "-" + i))
                                .getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                        dragonForceElements ? DF_NAMES[i] : switch (i) {
                            case 0 -> "DragonForce";
                            case 1 -> "WhiteDrive";
                            case 2 -> "ShadowDrive";
                            case 3 -> "Demonization";
                            case 4 -> "GodsWrath";
                            case 5 -> "LightningFlame";
                            case 6 -> "IronShadow";
                            default -> "WhiteShadow";
                        });
                var player = new net.minecraft.client.player.RemotePlayer(level, profile);
                double x = spiritCanonPage >= 0 ? (i == 0 ? 0.0 : -2.2)
                        : !wardrobeBench.isEmpty() ? wardrobeSlotX(i, last)
                        : dualModesClose ? (6 - i) * 2.05
                        : dragonForceElements ? POWER_SPACING * (3.0 - i)
                        : POWER_SPACING * (3.5 - i);
                Vec3 pos = origin.add(x, spiritCanonPage == 2 && i == 1 ? 0.75 : 0, 1.5);
                player.moveTo(pos.x, pos.y, pos.z, 180, 0);
                player.setYHeadRot(180);
                player.yBodyRot = player.yBodyRotO = 180;
                level.addEntity(player);
                FORMERS[i] = player;
            }
            if (spiritCanonPage >= 0) {
                if (i == 0) {
                    Vec3 cpos = FORMERS[0].position();
                    if (spiritCanonPage == 0) {
                        if (BENCH_COMPANIONS.isEmpty()) {
                            BENCH_COMPANIONS.add(new BenchCompanion(cpos, "horologium",
                                    com.arcaneguilds.magic.SpiritCompanion.STATE_SHELTER, -1));
                        }
                        if (formBeat != beat) {
                            fireCanonBenchFx(FORMERS[0], "arcaneguilds:horologium_shelter",
                                    cpos.add(0, 1, 0), cpos.add(0, 1.5, 0), 24, 1.8);
                        }
                    } else if (spiritCanonPage == 1) {
                        if (BENCH_COMPANIONS.isEmpty()) {
                            BENCH_COMPANIONS.add(new BenchCompanion(cpos.add(1.3, 0, .2), "aquarius"));
                        }
                        if (formBeat != beat) {
                            fireCanonBenchFx(FORMERS[0], "arcaneguilds:aquarius_tidal_wave",
                                    cpos.add(1.3, .8, .2), cpos.add(-1.2, 1.0, .2), 22, 4.5);
                        }
                    } else if (spiritCanonPage == 2) {
                        Vec3 foeAt = FORMERS.length > 1 && FORMERS[1] != null ? FORMERS[1].position() : cpos.add(-2.2, 0, 0);
                        if (BENCH_COMPANIONS.isEmpty()) {
                            BENCH_COMPANIONS.add(new BenchCompanion(foeAt.subtract(0, foeAt.y - origin.y, 0), "virgo"));
                        }
                        if (formBeat != beat) {
                            var gate = new net.minecraft.nbt.CompoundTag();
                            gate.putString("kind", "rise");
                            gate.putString("key", "arcaneguilds:key_virgo");
                            gate.putDouble("x", foeAt.x);
                            gate.putDouble("y", origin.y);
                            gate.putDouble("z", foeAt.z);
                            CompanionFx.receive(gate, level.getGameTime());
                            fireCanonBenchFx(FORMERS[0], "arcaneguilds:virgo_dig",
                                    new Vec3(foeAt.x, origin.y, foeAt.z), foeAt.add(0, 1.2, 0), 18, 2.5);
                        }
                    } else if (spiritCanonPage == 3) {
                        if (BENCH_COMPANIONS.isEmpty()) {
                            BENCH_COMPANIONS.add(new BenchCompanion(cpos.add(1.1, 0, .2), "gemini",
                                    com.arcaneguilds.magic.SpiritCompanion.STATE_COPIED, 0xFF7B33));
                        }
                        if (formBeat != beat) {
                            fireCanonBenchFx(FORMERS[0], "arcaneguilds:gemini_copy",
                                    cpos.add(0, 1.2, 0), cpos.add(1.1, 1.2, .2), 18, 1.6);
                        }
                    }
                }
                continue;
            }
            if (originBench) {
                // Step 4.8: releases (seal marks + eruption) on the left, steady auras with companions on the right.
                if (age == 0 || formBeat != beat) {
                    var t = new net.minecraft.nbt.CompoundTag();
                    t.putInt("owner", FORMERS[i].getId());
                    t.putInt("ticks", 400);
                    t.putString("kind", i < 4 && (age == 0 || beat <= 0) ? "release" : "combat");
                    t.putInt("prestige", ORIGIN_PRESTIGE[i]);
                    t.putString("school", "arcaneguilds:" + ORIGIN_SCHOOLS[i]);
                    t.putBoolean("lost", i == 3);
                    SecondOriginFx.receive(t, level.getGameTime());
                }
                if (!ORIGIN_KEYS[i].isEmpty() && BENCH_COMPANIONS.size() < 4)
                    BENCH_COMPANIONS.add(new BenchCompanion(FORMERS[i].position().add(-1.0, 0, -.5), ORIGIN_KEYS[i]));
                continue;
            }
            if (spiritPage >= 0) {
                int idx = spiritPage * 8 + i;
                int onPage = Math.min(8, SPIRITS.length - spiritPage * 8);
                if (idx < SPIRITS.length && BENCH_COMPANIONS.size() < onPage
                        && BENCH_COMPANIONS.stream().noneMatch(b -> b.key().equals(SPIRITS[idx])))
                    BENCH_COMPANIONS.add(new BenchCompanion(FORMERS[i].position().add(-1.1, 0, -.5), SPIRITS[idx]));
                continue;
            }
            if (armourPage >= 0) {
                // Evan (Dec 20): eight armour sets per page, each worn in full in its own 3D look.
                GearLook.benchLook(FORMERS[i].getId(), armourPage * 8 + i);
                continue;
            }
            if (!wardrobeBench.isEmpty()) {
                configureWardrobeBench(i, FORMERS[i].getId(), age, beat, level.getGameTime());
                continue;
            }
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.putInt("owner", FORMERS[i].getId());
            // Round 2 (Dec 13): the eruption bench restarts each power-up on every beat, a few ticks further in.
            boolean erupt = powerErupt && beat != eruptBeat[i];
            if (erupt) eruptBeat[i] = beat;
            tag.putString("phase", erupt ? "powerup_start" : "powerup_track");
            tag.putString("powerup", "arcaneguilds:" + id);
            tag.putString("school", "arcaneguilds:" + sch);
            LedgerEffects.benchReceive(tag, erupt ? ERUPT_AGES[Math.clamp(beat, 0, 4)] : Math.max(0, beat) * 5 + 4);
            if (!dragonForceElements && dualModesClose && beat == 3 && (i == 5 || i == 6)) {
                Vec3 from = FORMERS[i].position().add(0, i == 5 ? 1 : 0, 0);
                Vec3 to = from.add(i == 5 ? -.7 : .85, 0, i == 5 ? -1.1 : .5);
                tag.putString("phase", i == 5 ? "powerup_chain" : "powerup_dive");
                tag.putDouble("ax", from.x);
                tag.putDouble("ay", from.y);
                tag.putDouble("az", from.z);
                tag.putDouble("bx", to.x);
                tag.putDouble("by", to.y);
                tag.putDouble("bz", to.z);
                if (formBeat != beat) LedgerEffects.benchReceive(tag, 0);
            }
        }
        if (age != formAge || beat != formBeat) {
            formAge = age;
            formBeat = beat;
            LookBench.redraw();
        }
    }

    private static void fireCanonBenchFx(net.minecraft.client.player.RemotePlayer owner, String moveId,
                                         Vec3 from, Vec3 to, int ticks, double size) {
        var m = def(moveId);
        if (m == null) return;
        LedgerEffects.benchReceive(fx(m, "strike", owner.getId(), from, to, ticks, size, ++poseStamp), 6);
    }

    private static int wardrobeCount() {
        if (wardrobeBench.equals("lingers")) return 1;
        if (wardrobeBench.startsWith("requip-swap")) return 3;
        if (wardrobeBench.startsWith("stardress-")) {
            int page = Integer.parseInt(wardrobeBench.substring("stardress-".length()));
            return Math.min(3, STAR_DRESS_BENCH.length - page * 3);
        }
        if (wardrobeBench.startsWith("requip-")) {
            int page = Integer.parseInt(wardrobeBench.substring("requip-".length()));
            return Math.min(3, REQUIPS_BENCH.size() - page * 3);
        }
        return wardrobeBench.startsWith("auras") ? 4 : 3;
    }

    private static final String[] STAR_DRESS_BENCH = {
            "aries", "taurus", "gemini", "cancer", "leo", "virgo",
            "libra", "scorpio", "sagittarius", "capricorn", "aquarius", "pisces"
    };

    private static final java.util.List<String> REQUIPS_BENCH = com.arcaneguilds.magic.MagicKits.active()
            .schools().get(com.arcaneguilds.magic.School.SWORD_MAGIC.id).arsenal().stream()
            .map(com.arcaneguilds.magic.kit.ArsenalEntry::id)
            .filter(RequipModels::has)
            .toList();

    static int showPages() {
        return (com.arcaneguilds.magic.cosmetic.ShowPieces.ALL.size() + 2) / 3;
    }

    private static double wardrobeSlotX(int idx, int count) {
        double spacing = wardrobeBench.startsWith("show-") || wardrobeBench.startsWith("trick-") || wardrobeBench.startsWith("grow-") ? 2.6 : count == 4 ? 1.55 : 1.75;
        return spacing * ((count - 1) * 0.5 - idx);
    }

    private static void configureWardrobeBench(int idx, int entityId, int age, int beat, long gameTime) {
        if (wardrobeBench.equals("lingers")) return;
        if (wardrobeBench.startsWith("held-")) {
            int k = Integer.parseInt(wardrobeBench.substring("held-".length())) * 3 + idx;
            benchHeld(entityId, k < heldBench.size() ? heldBench.get(k) : "");
            if (System.getenv("FC_BENCH_ARMOUR") != null) GearLook.benchLook(entityId, k * 5 % ArmourModels.SETS.length);
            if (beat == 3) HeldItems.shot(entityId);    // the last pictures show guns aimed
            return;
        }
        if (wardrobeBench.startsWith("gear-")) {
            String[] entry = GEAR_SAMPLES[Integer.parseInt(wardrobeBench.substring("gear-".length())) * 3 + idx].split("/");
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.putInt("owner", entityId);
            tag.putString("school", "arcaneguilds:" + entry[0]);
            tag.putString("held", "arcaneguilds:gear_" + entry[0] + "_" + entry[1]);
            GearLook.receive(tag);
            return;
        }
        var def = com.arcaneguilds.magic.cosmetic.Wardrobe.Look.DEFAULT;
        if (wardrobeBench.equals("requip-swap")) {
            String[] sample = {"arcaneguilds:armor_heavens_wheel", "arcaneguilds:armor_black_wing", "arcaneguilds:armor_nakagami"};
            String armId = sample[idx % sample.length];
            GearLook.benchRequip(entityId, armId);
            // Trigger mid-way swap effect (3 ticks into 7-tick animation) on capture beats
            if (age == 0 || formBeat != beat) {
                RequipFx.benchStart(entityId, armId, gameTime - 3);
            }
            return;
        }
        if (wardrobeBench.startsWith("stardress-")) {
            int page = Integer.parseInt(wardrobeBench.substring("stardress-".length()));
            int j = page * 3 + idx;
            String sign = j < STAR_DRESS_BENCH.length ? STAR_DRESS_BENCH[j] : "";
            GearLook.benchRequip(entityId, "");
            StarDressFx.bench(entityId, sign.isEmpty() ? "" : com.arcaneguilds.magic.StarDress.id(sign));
            return;
        }
        if (wardrobeBench.startsWith("requip-")) {
            int page = Integer.parseInt(wardrobeBench.substring("requip-".length()));
            int j = page * 3 + idx;
            String armId = j < REQUIPS_BENCH.size() ? REQUIPS_BENCH.get(j) : "";
            GearLook.benchRequip(entityId, armId);
            return;
        }
        if (wardrobeBench.startsWith("grow-")) {
            var kinds = com.arcaneguilds.magic.cosmetic.GrowingLooks.Kind.values();
            String id = kinds[idx % kinds.length].id + wardrobeBench.substring("grow".length()).replace('-', '_');
            WardrobeClient.setBenchLook(entityId, new com.arcaneguilds.magic.cosmetic.Wardrobe.Look("hidden", def.markMotif(), def.markColour(),
                    id.startsWith("cape_") ? id : "", "", id.startsWith("acc_") ? id : "", "aura_default", "tint_natural", 0));
            return;
        }
        if (wardrobeBench.startsWith("show-") || wardrobeBench.startsWith("trick-")) {
            String[] mode = wardrobeBench.split("-");
            var ids = java.util.List.copyOf(com.arcaneguilds.magic.cosmetic.ShowPieces.ALL.keySet());
            int j = Integer.parseInt(mode[1]) * 3 + idx;
            String id = j < ids.size() ? ids.get(j) : "";
            // Gray's trick needs something to lose.
            String cape = id.startsWith("cape_") ? id : id.equals("acc_gray_necklace") ? "cape_laxus_coat" : "";
            WardrobeClient.setBenchLook(entityId, new com.arcaneguilds.magic.cosmetic.Wardrobe.Look("hidden", def.markMotif(),
                    def.markColour(), cape, id.startsWith("outfit_") ? id : "", id.startsWith("acc_") ? id : "", "aura_default", "tint_natural", 0));
            int want = mode.length > 2 ? Integer.parseInt(mode[2]) : 0, seed = 1;
            while ((int) (com.arcaneguilds.magic.client.fx.MoveShapes.hash(seed, 1) * 3) != want) seed++;
            boolean trick = mode[0].equals("trick");
            ShowPieceFx.bench(FORMERS[idx], trick ? id : "", 5 + 11 * Math.max(0, beat), seed, gameTime);
            return;
        }
        if (wardrobeBench.startsWith("marks-")) {
            int page = wardrobeBench.endsWith("1") ? 1 : 0;
            String[] spots = {"right_shoulder", "left_hand", "back", "chest", "neck", "thigh"};
            String[] motifs = {"crest_winged", "crest_guild", "crest_scales", "crest_spark", "crest_winged", "crest_scales"};
            String[] inks = {"mark_crimson", "mark_cobalt", "mark_gold", "mark_emerald", "mark_violet", "mark_rose"};
            int j = page * 3 + idx;
            if (j < spots.length) {
                WardrobeClient.setBenchLook(entityId, new com.arcaneguilds.magic.cosmetic.Wardrobe.Look(
                        spots[j], motifs[j], inks[j], "", "", "", "aura_default", "tint_natural", 0));
            }
            return;
        }
        if (wardrobeBench.startsWith("capes-")) {
            var capes = com.arcaneguilds.magic.cosmetic.Wardrobe.byCategory(
                    com.arcaneguilds.magic.cosmetic.Wardrobe.Category.CAPE);
            int page = Integer.parseInt(wardrobeBench.substring("capes-".length()));
            int j = page * 3 + idx;
            String cape = j < capes.size() ? capes.get(j).id() : "";
            WardrobeClient.setBenchLook(entityId, new com.arcaneguilds.magic.cosmetic.Wardrobe.Look(
                    "hidden", def.markMotif(), def.markColour(), cape, "", "", "aura_default", "tint_natural", 0));
            return;
        }
        if (wardrobeBench.startsWith("outfits-")) {
            var outfits = com.arcaneguilds.magic.cosmetic.Wardrobe.byCategory(
                    com.arcaneguilds.magic.cosmetic.Wardrobe.Category.OUTFIT);
            int page = Integer.parseInt(wardrobeBench.substring("outfits-".length()));
            int j = page * 3 + idx;
            String outfit = j < outfits.size() ? outfits.get(j).id() : "";
            WardrobeClient.setBenchLook(entityId, new com.arcaneguilds.magic.cosmetic.Wardrobe.Look(
                    "hidden", def.markMotif(), def.markColour(), "", outfit, "", "aura_default", "tint_natural", 0));
            return;
        }
        if (wardrobeBench.startsWith("auras-")) {
            var auras = com.arcaneguilds.magic.cosmetic.Wardrobe.byCategory(
                    com.arcaneguilds.magic.cosmetic.Wardrobe.Category.AURA_COLOUR);
            int page = Integer.parseInt(wardrobeBench.substring("auras-".length()));
            int j = page * 4 + idx;
            String auraId = j < auras.size() ? auras.get(j).id() : "aura_default";
            WardrobeClient.setBenchLook(entityId, new com.arcaneguilds.magic.cosmetic.Wardrobe.Look(
                    "hidden", def.markMotif(), def.markColour(), "", "", "", auraId, "tint_natural", 0));
            if (age == 0 || formBeat != beat) {
                var t = new net.minecraft.nbt.CompoundTag();
                t.putInt("owner", entityId);
                t.putInt("ticks", 400);
                // Show full release seals + bright rising motes on ALL 8 aura swatches
                t.putString("kind", "release");
                t.putInt("prestige", 4);
                t.putString("school", "arcaneguilds:fire");
                t.putBoolean("lost", false);
                SecondOriginFx.receive(t, gameTime);
            }
        }
    }

    private static void forms(Vec3 origin) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        if (handItem != null) {
            handItem();
            return;
        }
        if (AutoBench.handForm != null) {
            handForm();
            return;
        }
        int wearers = (soulPage >= 0 || forms312b) ? SOULS_PER_PAGE : formCrowd ? crowd.length : 2;
        formPeakLive = Math.max(formPeakLive, MagicFx.PARTICLES.live());
        for (int k = 0; k < wearers; k++) {
            if (FORMERS[k] != null && FORMERS[k].level() == level && !FORMERS[k].isRemoved()) continue;
            var profile = new com.mojang.authlib.GameProfile(
                    java.util.UUID.nameUUIDFromBytes(("fairycraft-bench-form-" + k).getBytes()), "Form" + (k + 1));
            var p = new net.minecraft.client.player.RemotePlayer(level, profile);
            Vec3 at = origin.add((soulPage >= 0 || forms312b) ? SOUL_X[k] : formCrowd ? CROWD_X[k] : FORM_X[k], 0, 1.5);
            p.moveTo(at.x, at.y, at.z, 180, 0);
            p.setYHeadRot(180);
            p.yBodyRot = p.yBodyRotO = 180;
            level.addEntity(p);
            FORMERS[k] = p;
        }
        int age = LookBench.age(), beat = LookBench.beat();
        var demon = FORMERS[1];
        boolean crouching = beat == 2 || beat == 3;
        demon.setPose(crouching ? net.minecraft.world.entity.Pose.CROUCHING : net.minecraft.world.entity.Pose.STANDING);
        demon.setShiftKeyDown(crouching);
        demon.yHeadRot = demon.yHeadRotO = 180 + (crouching ? 35 : 0);
        demon.setXRot(crouching ? 25 : 0);
        demon.xRotO = demon.getXRot();
        FORMERS[0].setMainArm(beat == 3 ? net.minecraft.world.entity.HumanoidArm.LEFT : net.minecraft.world.entity.HumanoidArm.RIGHT);
        if (age == formAge && beat == formBeat) return;
        formAge = age;
        formBeat = beat;
        int[] st;
        if (beat >= 0) {
            st = FORM_STAGE[beat];
            LedgerEffects.clear();
        } else if (age % 40 == 0) st = new int[] {-1, -1};
        else if (age % 40 == 10) st = new int[] {0, -1};
        else if (age % 40 == 22) st = new int[] {-1, 0};
        else return;
        poseStamp++;
        for (int k = 0; k < FORMERS.length; k++) {
            var c = FORMERS[k];
            if (c == null) continue;
            int id = c.getId();
            Vec3 eye = c.getEyePosition();
            var formDef = def(soulPage >= 0 ? soulMove(k) : forms312b ? FORMS_312B[k % 2] : formCrowd ? crowd[k] : FORM_MOVES[k % 2]);
            var scale = c.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
            if (scale != null) scale.setBaseValue(formDef == null ? 1.0 : formDef.behavior().num("scale", 1.0));
            LedgerEffects.benchReceive(fx(formDef, "form", id, eye, eye.add(0, 0, -1), 140, 1, poseStamp), 20);
            if (st[0] >= 0) CastFx.tell(id, def(FORM_POSES[k % 2]), st[0]);
            if (st[1] >= 0) CastFx.release(id, def(FORM_POSES[k % 2]), st[1]);
        }
        LookBench.redraw();
    }

    private static String soulMove(int k) {
        var slugs = com.arcaneguilds.magic.client.fx.SoulShapes.SLUGS;
        return "arcaneguilds:" + slugs[Math.min(slugs.length - 1, soulPage * SOULS_PER_PAGE + k)] + "_full";
    }

    /** Bench: the Holder item in the player's own hand, or null. */
    static String handItem;

    private static void handItem() {
        int beat = LookBench.beat();
        if (beat < 0) return;
        var player = net.minecraft.client.Minecraft.getInstance().player;
        benchHeld(player.getId(), handItem);
        player.swingingArm = net.minecraft.world.InteractionHand.MAIN_HAND;
        player.oAttackAnim = player.attackAnim = beat == 2 ? .4f : 0;
        if (formBeat != beat) LookBench.redrawAfter(4);
        formBeat = beat;
    }

    private static void benchHeld(int id, String item) {
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putInt("owner", id);
        tag.putString("held", item);
        HeldItems.receive(tag);
    }

    // The last two jobs run on the actual local player in the disposable AutoBench world.
    private static void handForm() {
        int beat = LookBench.beat();
        if (beat < 0) return;
        var player = net.minecraft.client.Minecraft.getInstance().player;
        var move = AutoBench.handForm;
        float swing = switch (beat) { case 1 -> .15f; case 2 -> .5f; case 3 -> .8f; default -> 0; };
        player.swingingArm = net.minecraft.world.InteractionHand.MAIN_HAND;
        player.oAttackAnim = player.attackAnim = swing;
        if (formBeat == beat && LedgerEffects.hasForm(player.getId(), move.id())) return;
        formBeat = beat;
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        // The final beat exercises the item grip instead of the empty-arm renderer.
        player.setItemInHand(hand, beat == 4
                ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK)
                : net.minecraft.world.item.ItemStack.EMPTY);
        LedgerEffects.clear();
        Vec3 eye = player.getEyePosition();
        LedgerEffects.benchReceive(fx(move, "form", player.getId(), eye, eye.add(player.getLookAngle()), 140, 1, ++poseStamp), 10);
        LookBench.redrawAfter(8);
    }

    private static final com.arcaneguilds.magic.kit.ArsenalEntry.Kind[] WEAPON_KINDS =
            com.arcaneguilds.magic.kit.ArsenalEntry.Kind.values();
    private static final com.arcaneguilds.magic.kit.ArsenalEntry.Rarity[] WEAPON_RARITIES =
            com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.values();
    private static long weaponNanos, weaponFrames;

    static void resetWeaponCost() { weaponNanos = weaponFrames = 0; }

    static String weaponCost() {
        return String.format(java.util.Locale.ROOT, "frames=%d avgWeaponMs=%.3f", weaponFrames,
                weaponNanos / 1e6 / Math.max(1, weaponFrames));
    }

    private static double weaponX(int index) { return ((WEAPON_KINDS.length - 1) / 2.0 - index) * 1.65; }

    private static void weaponStandIns(Vec3 origin) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        for (int i = 0; i < WEAPON_KINDS.length; i++) {
            if (FORMERS[i] != null && !FORMERS[i].isRemoved()) continue;
            String id = WEAPON_KINDS[i].id();
            var profile = new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(
                    ("fairycraft-bench-" + id).getBytes(java.nio.charset.StandardCharsets.UTF_8)), id);
            var player = new net.minecraft.client.player.RemotePlayer(level, profile);
            Vec3 at = origin.add(weaponX(i), 0, 1.6);
            player.moveTo(at.x, at.y, at.z, 180, 0);
            player.setYHeadRot(180);
            player.yBodyRot = player.yBodyRotO = 180;
            level.addEntity(player);
            FORMERS[i] = player;
        }
    }

    private static void drawWeapons(FxCanvas canvas, Vec3 origin, int age) {
        long start = System.nanoTime();
        // Aimed across the camera, not at it, so each swing shows its whole arc.
        var aim = new Vec3(-.72, .04, -.69).normalize();
        boolean low = LedgerEffects.low();
        double u = age / (double) (duration(Scene.WEAPONS) - 1);
        for (int i = 0; i < WEAPON_KINDS.length; i++) {
            var at = origin.add(weaponX(i), 1.47, 1.32);
            var kind = WEAPON_KINDS[i];
            int tint = WEAPON_RARITIES[Math.min(i, WEAPON_RARITIES.length - 1)].color & 0xFFFFFF;
            if (u < .24 || u > .8) {
                Step38bShapes.weapon(canvas, kind, at.add(-.25, -.34, 0), aim.add(0, -.15, 0), tint, 1, age);
            } else if (kind == com.arcaneguilds.magic.kit.ArsenalEntry.Kind.CARD) {
                double flight = (u - .24) / .56;
                Step38bShapes.cardRelease(canvas, at, aim, flight, tint);
                var from = at.add(aim.scale(.35 + flight * 1.5));
                Step38bShapes.cardTrace(canvas, from, from.add(aim.scale(.9)), flight, tint, age);
            } else if (kind.gun()) {
                Step38bShapes.muzzle(canvas, kind, at, aim, Math.min(.9, (u - .24) * 1.65), tint);
                Vec3 muzzle = at.add(aim.z * .25, -.25, -aim.x * .25).add(aim.scale(1.1));
                if (u >= .3) Step38bShapes.trace(canvas, muzzle, muzzle.add(aim.scale(1.6)), tint, i == 5, age);
            } else {
                // The Epic hammer shows its Art (Slam); the others their basic swing.
                boolean art = kind == com.arcaneguilds.magic.kit.ArsenalEntry.Kind.HAMMER;
                Step38bShapes.swing(canvas, kind, at, aim, (u - .24) / .58, tint, art ? 1.3 : 1);
                if (art && u > .5) Step38bShapes.shockwave(canvas, at.add(0, -1.47, 0), tint, (u - .5) / .3, low);
                if (kind == com.arcaneguilds.magic.kit.ArsenalEntry.Kind.SWORD && u > .4)
                    Step38bShapes.afterimages(canvas, at.subtract(aim.scale(2.2)), at, tint, (u - .4) / .4);
            }
        }
        var mark = origin.add(0, .77, .16);
        if (u >= .68) Step38bShapes.impact(canvas, mark, "none", 0xD49A1A, Math.min(1, (u - .68) * 2.9), true, low);
        else if (u >= .4) Step38bShapes.impact(canvas, mark.add(1.8, .3, 0), "none", 0x3A6FC4, (u - .4) / .28, false, low);
        else Step38bShapes.mark(canvas, WEAPON_KINDS[0], mark, aim, u, 0x3A6FC4);
        weaponNanos += System.nanoTime() - start;
        weaponFrames++;
    }

    /** Five evenly spaced beats across the scene. */
    static int sample(Scene scene, int beat) {
        if (scene == Scene.RAIDS) return switch (beat) {
            case 0 -> 1;
            case 1 -> 7;
            case 2 -> 12;
            case 3 -> 20;
            default -> 39;
        };
        return Math.round(beat * (duration(scene) - 1) / 4f);
    }

    /** {@code origin} is the bench caster's feet, relative to the camera. */
    static void draw(FxCanvas canvas, Scene scene, Vec3 origin, int age) {
        if (wardrobeBench.equals("lingers")) LingerFx.bench(canvas, origin, age);
        switch (scene) {
            case LANCE -> lances(canvas, origin, age);
            case SHAPES -> shapes(canvas, origin, age);
            case SEALS -> seals(canvas, origin, age);
            case CROWD -> crowd(canvas, origin, age);
            case WEAPONS -> drawWeapons(canvas, origin, age);
            case RAIDS -> { if (raid != null) UnisonFx.bench(canvas, raid, origin, age); }
            case IMPACT, POSES, HERO, FORMS, POWERUPS, RANKS, TRAVEL, TEACHERS, DRAGONS, REACTIONS, SPELLS -> {}
        }
    }

    private static final net.minecraft.client.player.RemotePlayer[] RANKERS = new net.minecraft.client.player.RemotePlayer[2];
    private static int rankBeat = -2;

    // ---- SPELLS ----

    /** The spells on the page (move ids). */
    static java.util.List<String> spells = java.util.List.of();
    private static int spellBeat = -2;
    private static final double[][] SPELL_AT = {{6.6, 1.5}, {-1.2, 1.5}, {7.6, 7.5}, {-1.2, 7.5}};

    /**
     * Casts every spell of the page the way the server announces it: the wind-up, then the strike, guard, aura or form
     * its behaviour sends. Mages look along -x, so each spell is seen from the side.
     */
    /** The player casts them, seen through their own eyes. */
    static boolean spellsByPlayer;

    private static void spells(Vec3 origin) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        int beat = LookBench.beat();
        if (level == null || beat < 0) return;
        for (int k = 0; k < 4 && !spellsByPlayer; k++) {
            if (k >= spells.size()) {
                if (FORMERS[k] != null) level.removeEntity(FORMERS[k].getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
                FORMERS[k] = null;
                continue;
            }
            var p = FORMERS[k];
            if (p == null || p.level() != level || p.isRemoved()) {
                var profile = new com.mojang.authlib.GameProfile(
                        java.util.UUID.nameUUIDFromBytes(("fairycraft-bench-spell-" + k).getBytes()), "Mage" + (k + 1));
                p = new net.minecraft.client.player.RemotePlayer(level, profile);
                FORMERS[k] = p;
                Vec3 at = origin.add(SPELL_AT[k][0], 0, SPELL_AT[k][1]);
                p.moveTo(at.x, at.y, at.z, 90, 0);
                p.setYHeadRot(90);
                p.yBodyRot = p.yBodyRotO = p.yHeadRotO = 90;
                level.addEntity(p);
            }
        }
        if (beat == spellBeat) return;
        spellBeat = beat;
        LedgerEffects.clear();
        poseStamp++;
        for (int k = 0; k < spells.size(); k++) {
            var mage = spellsByPlayer ? net.minecraft.client.Minecraft.getInstance().player : FORMERS[k];
            var item = com.arcaneguilds.magic.ItemKits.owner(com.arcaneguilds.magic.MagicKits.active(), def(spells.get(k)));
            benchHeld(mage.getId(), item == null ? "" : item.id());
            spell(mage, def(spells.get(k)), beat);
        }
        LookBench.redrawAfter(2);
    }

    private static void spell(net.minecraft.client.player.AbstractClientPlayer p, com.arcaneguilds.magic.kit.MoveDef m, int beat) {
        String kind = m.behavior().type().substring(m.behavior().type().indexOf(':') + 1);
        Vec3 eye = p.getEyePosition(), feet = p.position(), look = p.getLookAngle();
        int windup = Math.max(2, m.windupTicks());
        double reach = Math.min(5.5, m.range());
        Vec3 spot = feet.add(look.scale(Math.min(4, reach)));
        double radius = Math.max(1, m.radius());
        if (beat < 2) {
            LedgerEffects.benchReceive(fx(m, "tell", p.getId(), eye, FxPresets.get(m).aimTellAtB ? spot : eye.add(look.scale(reach)), windup + 4, 1,
                    poseStamp), beat == 0 ? Math.max(1, windup / 2) : windup - 1);
            return;
        }
        String phase = "strike";
        Vec3 a = eye, b = eye.add(look.scale(reach));
        double size = 1;
        int ticks = Math.max(8, FxPresets.get(m).duration());
        switch (kind) {
            case "wall", "shield" -> {
                phase = "guard";
                a = feet.add(look.scale(1.6)).add(0, kind.equals("wall") ? 1.2 : 1, 0);
                b = a.add(look);
                size = 1.4;
                ticks = 40;
            }
            case "aura" -> {
                phase = "aura";
                a = feet;
                b = feet.add(look);
                ticks = 60;
            }
            case "form", "finisher" -> {
                phase = "form";
                ticks = 60;
            }
            case "burst", "rain", "delayed_burst", "summon" -> {
                boolean aimed = m.behavior().flag("aimed_ground", false) || !kind.equals("burst");
                a = aimed ? spot : feet;
                b = aimed ? spot.add(0, 6, 0) : feet.add(look);
                size = radius;
            }
            case "strike", "bind" -> size = 1;
            case "lane", "cone" -> size = kind.equals("cone") ? 45 : 1;
            default -> { }
        }
        int aged = switch (beat) { case 2 -> 1; case 3 -> Math.max(2, ticks * 9 / 20); default -> Math.max(4, ticks * 16 / 20); };
        if (phase.equals("aura") || phase.equals("guard") || phase.equals("form")) aged = beat * 6 - 8;
        LedgerEffects.benchReceive(fx(m, "tell", p.getId(), eye, b, windup, 1, poseStamp), windup + aged - 1);
        LedgerEffects.benchReceive(fx(m, phase, p.getId(), a, b, ticks, size, poseStamp), aged);
    }

    // ---- TRAVEL (step 2.19) ----

    /**
     * Dec 11: which page of movement forms the travel scene shows. 0 = the first six held forms with the
     * Teleport blink and Lightning bolt, 1 = the seven held forms the other schools got, 2 = their seven taps.
     * One page at a time, so nothing hides behind another stand-in.
     */
    static int travelPage;
    private static final String[][] TRAVEL_KINDS = {
            {"run", "ice", "ride", "surf", "giant", "glide", "bolt"},
            {"earth_slide", "flight_armor", "card", "low_gravity", "meteor", "ecriture_wings", "dolls"},
            {}};
    private static final double[][] TRAVEL_X = {
            {4.0, 2.4, .8, -.8, -2.6, -4.4, 5.6},
            {4.5, 3.0, 1.5, 0, -1.5, -3.0, -4.5},
            {}};
    private static final double[] TRAVEL_Z = {3, 3.5, 0};
    // Page 2: Fire Thrust and the six other taps, four in front and three behind.
    private static final String[] TRAVEL_TAPS = {"thrust", "recoil", "star", "vault", "link", "script_dash", "leap", "demon_burst"};
    private static final double[] TAP_X = {4.2, 1.4, -1.4, -4.2, 3.0, 0, -3.0, -5.6};
    private static final double[] TAP_Z = {3, 3, 3, 3, 6.5, 6.5, 6.5, 6.5};
    private static final net.minecraft.client.player.RemotePlayer[] TRAVELERS =
            new net.minecraft.client.player.RemotePlayer[7];
    private static int travelBeat = -2;

    static void removeTravelers() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        for (int k = 0; k < TRAVELERS.length; k++) {
            if (TRAVELERS[k] != null && level != null) {
                LedgerEffects.travel(TRAVELERS[k].getId(), "");
                level.removeEntity(TRAVELERS[k].getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
            TRAVELERS[k] = null;
        }
        travelBeat = -2;
        TravelFx.benchMoving = false;
    }

    private static void travel(Vec3 origin) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        TravelFx.benchMoving = true;
        int page = Math.clamp(travelPage, 0, 2);
        String[] kinds = TRAVEL_KINDS[page];
        double[] xs = TRAVEL_X[page];
        for (int k = 0; k < kinds.length; k++) {
            if (TRAVELERS[k] != null && TRAVELERS[k].level() == level && !TRAVELERS[k].isRemoved()) continue;
            var profile = new com.mojang.authlib.GameProfile(
                    java.util.UUID.nameUUIDFromBytes(("fairycraft-bench-travel-" + k).getBytes()), "Travel" + (k + 1));
            var p = new net.minecraft.client.player.RemotePlayer(level, profile);
            // Step 2.20: hovering forms float above the ground like they do in game.
            Vec3 at = origin.add(xs[k], com.arcaneguilds.magic.TravelModes.hover(kinds[k]), TRAVEL_Z[page]);
            // Three-quarter turn so trails behind the body show from the camera.
            float yaw = 180 + (xs[k] > 0 ? -35 : 35);
            p.moveTo(at.x, at.y, at.z, yaw, 0);
            p.setYHeadRot(yaw);
            p.yBodyRot = p.yBodyRotO = yaw;
            level.addEntity(p);
            if (kinds[k].equals("giant")) {
                var scale = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
                if (scale != null) scale.setBaseValue(com.arcaneguilds.magic.TravelModes.GIANT_START);
            }
            TRAVELERS[k] = p;
            LedgerEffects.travel(p.getId(), kinds[k]);
        }
        int beat = LookBench.beat();
        if (beat < 0 || beat == travelBeat) return;
        travelBeat = beat;
        // Each beat catches the taps a little later (the bolt is gone after 8 ticks).
        long ageOffset = new long[] {0, 1, 2, 4, 5}[beat];
        if (page == 0) {
            TravelFx.tap("blink", origin.add(4.5, 0, 6.5), origin.add(1.0, 0, 6.5), ageOffset);
            TravelFx.tap("bolt", origin.add(-.5, 0, 5.5), origin.add(-6.0, 0, 7.5), ageOffset);
        }
        if (page == 2) {
            for (int i = 0; i < TRAVEL_TAPS.length; i++) {
                double x = TAP_X[i], z = TAP_Z[i];
                TravelFx.tap(TRAVEL_TAPS[i], origin.add(x + .7, 0, z), origin.add(x - .7, 0, z + 1.4), ageOffset);
            }
        }
        LookBench.redraw();
    }

    static void removeRankers() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        for (int k = 0; k < RANKERS.length; k++) {
            if (RANKERS[k] != null) {
                ClientPayloads.setBenchRank(RANKERS[k].getId(), 1, null, 0, 0);
                if (level != null)
                    level.removeEntity(RANKERS[k].getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
            RANKERS[k] = null;
        }
        rankBeat = -2;
    }

    private static void ranks(Vec3 origin) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        String[] names = {"Apprentice", "GuildAce"};
        double[] xs = {-1.5, 1.5};
        for (int k = 0; k < RANKERS.length; k++) {
            if (RANKERS[k] == null || RANKERS[k].level() != level || RANKERS[k].isRemoved()) {
                var profile = new com.mojang.authlib.GameProfile(
                        java.util.UUID.nameUUIDFromBytes(("fairycraft-bench-rank-" + k).getBytes()), names[k]);
                var p = new net.minecraft.client.player.RemotePlayer(level, profile);
                Vec3 at = origin.add(xs[k], 0, 4.8);
                p.moveTo(at.x, at.y, at.z, 180, 0);
                p.setYHeadRot(180);
                p.yBodyRot = p.yBodyRotO = 180;
                level.addEntity(p);
                RANKERS[k] = p;
            }
        }
        int beat = LookBench.beat();
        long popUntil = beat == 2 ? level.getGameTime() + 100L : 0L;
        ClientPayloads.setBenchRank(RANKERS[0].getId(), 18, com.arcaneguilds.magic.progress.MageRank.D, 0, 0);
        ClientPayloads.setBenchRank(RANKERS[1].getId(), 92, com.arcaneguilds.magic.progress.MageRank.S, 4, popUntil);
        if (beat != rankBeat) {
            rankBeat = beat;
            if (beat == 2) {
                CastFx.rankFlash(RANKERS[1].getId(), RANKERS[1].position(),
                        com.arcaneguilds.magic.progress.MageRank.S.color,
                        com.arcaneguilds.magic.progress.MageRank.S.letter, 12);
                LookBench.redraw();
            }
        }
    }

    // Hand of a caster facing +Z, and the chest of the 10-block dummy.
    private static final Vec3 HAND = new Vec3(-0.35, 1.35, 0.7), TARGET = new Vec3(0, 1.3, 10.5);
    private static final Vec3[] SPREAD = {new Vec3(0, .75, .25), new Vec3(0, .05, -.35), new Vec3(0, -.55, .5)};

    private static Vec3 lancePos(double u, int k) {
        double arc = Math.sin(Math.PI * Math.clamp(u, 0, 1));
        return HAND.lerp(TARGET, u).add(SPREAD[k].scale(arc));
    }

    private static void lances(FxCanvas canvas, Vec3 origin, int age) {
        var model = FxModels.get("ice_lance");
        for (int k = 0; k < 3; k++) {
            // Staggered launch, then flight to just short of the dummy.
            double u = Math.clamp((age - k * 1.5) / (LANCE_TICKS - 4.0), 0.05, 0.92);
            Vec3 a = lancePos(u, k), b = lancePos(u + 0.02, k), p = origin.add(a);
            POSE.origin(p.x, p.y, p.z).aim(b.x - a.x, b.y - a.y, b.z - a.z).scale(1).roll(0.4 * k);
            model.draw(POSE, canvas);
        }
    }

    private static final double[] N = new double[3], UP = {0, 1, 0};

    private static void seals(FxCanvas canvas, Vec3 origin, int age) {
        N[0] = 0;
        N[1] = 0;
        N[2] = -1;
        SchoolFx[] all = SchoolFx.values();
        for (int i = 0; i < all.length; i++) {
            // Both rows sit above the 3-block dummy as seen from the caster camera.
            Vec3 p = origin.add((i % 10 - 4.5) * 1.5, i < 10 ? 4.75 : 3.7, 15);
            Seals.draw(all[i], p.x, p.y, p.z, N, UP, LedgerEffects.HAND_SEAL, age + 20, Seals.Mode.CAST,
                    canvas.seal(), canvas.sealGlow());
        }
        // A cast spinning in and a failed one fizzling, closer up.
        Vec3 a = origin.add(-2.4, 1.1, 5), b = origin.add(2.4, 1.1, 5); // beside the dummy
        Seals.draw(SchoolFx.ICE_MAKE, a.x, a.y, a.z, N, UP, LedgerEffects.HAND_SEAL, age % 20, Seals.Mode.CAST,
                canvas.seal(), canvas.sealGlow());
        Seals.draw(SchoolFx.FIRE, b.x, b.y, b.z, N, UP, LedgerEffects.HAND_SEAL, age % 12, Seals.Mode.FIZZLE,
                canvas.seal(), canvas.sealGlow());
    }

    private static void crowd(FxCanvas canvas, Vec3 origin, int age) {
        for (int k = 0; k < 4; k++) {
            Vec3 hand = origin.add(crowdCaster(k)).add(0, 1.4, 0);
            Vec3 dir = new Vec3(0, 1.2, 10.5).subtract(crowdCaster(k).add(0, 1.4, 0)).normalize();
            Vec3 c = hand.add(dir.scale(.4));
            N[0] = dir.x;
            N[1] = dir.y;
            N[2] = dir.z;
            Seals.draw(CROWD_SCHOOLS[k], c.x, c.y, c.z, N, UP, LedgerEffects.HAND_SEAL, age + 20, Seals.Mode.CAST,
                    canvas.seal(), canvas.sealGlow());
        }
    }

    private static void shapes(FxCanvas canvas, Vec3 origin, int age) {
        FxMesh[] row = {
            Primitives.lance(1.2, .16, 6, .22),
            Primitives.crystal(.9, .22, 6),
            Primitives.blade(1.1, .22, .05),
            Primitives.sphere(.3, 1),
            Primitives.ring(.4, .05, 24, 4),
            Primitives.slab(.6, .6, .2),
            Primitives.wall(1.2, .7, .5, 4, 3),
            Primitives.petal(.9, .36, .07)
        };
        double spin = age * Math.PI * 2 / SHAPES_TICKS;
        for (int i = 0; i < row.length; i++) {
            var mat = Materials.ALL[i % Materials.ALL.length];
            Vec3 p = origin.add((i - 3.5) * 0.85, 2.2, 4);
            POSE.origin(p.x, p.y, p.z).aim(Math.sin(spin + i), 0.4, -Math.cos(spin + i)).scale(1);
            MeshFx.body(row[i], POSE, mat, canvas.light(), mat.translucent() ? canvas.translucent() : canvas.solid());
            MeshFx.outline(row[i], POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, canvas.ink());
        }
        String[] models = {"ice_lance", "purple_rain_bolt", "demon_orb", "steel_blade", "iron_rock_wall"};
        for (int i = 0; i < models.length; i++) {
            Vec3 p = origin.add((i - 2) * 1.6, i == 4 ? 0 : 0.9, 4.5);
            POSE.origin(p.x, p.y, p.z).aim(i == 4 ? 0 : Math.sin(spin), 0, i == 4 ? -1 : -Math.cos(spin)).scale(i == 4 ? 0.5 : 1);
            FxModels.get(models[i]).draw(POSE, canvas);
        }
        // A six-petal shield, facing the caster.
        var petal = FxModels.get("ice_shield_petal");
        Vec3 c = origin.add(3.6, 1.4, 4.5);
        for (int k = 0; k < 6; k++) {
            POSE.origin(c.x, c.y, c.z).aim(0, 0, -1).roll(k * Math.PI / 3 + Math.PI / 6).scale(0.7);
            petal.draw(POSE, canvas);
        }
    }

    // ---- TEACHERS (step 3.2) ----

    private static final java.util.List<com.arcaneguilds.magic.LostTeacher> TEACHERS = new java.util.ArrayList<>();
    private static Scene teacherScene;
    private static String teacherKey = "";
    /** Which dragon the DRAGONS scene shows, and asleep (0), awake (1) or duelling (2). */
    static String dragonElement = "fire";
    static int dragonState = 1;
    /** Evan (Dec 12): the TEACHERS scene shows the Mirror Demon's three looks instead (masked in your copied form, cracked, Devil Slayer). */
    static boolean mirrorPhases;

    static void removeTeachers() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        for (var t : TEACHERS)
            if (level != null) level.removeEntity(t.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        TEACHERS.clear();
        teacherScene = null;
    }

    private static com.arcaneguilds.magic.LostTeacher teacher(net.minecraft.client.multiplayer.ClientLevel level, String source, Vec3 at, float yaw, int state) {
        var type = switch (com.arcaneguilds.magic.LostSources.get(source).kind()) {
            case "shrine" -> com.arcaneguilds.core.registry.ModRegistry.SHRINE_KEEPER.get();
            case "mirror" -> com.arcaneguilds.core.registry.ModRegistry.MIRROR_DEMON.get();
            default -> com.arcaneguilds.core.registry.ModRegistry.DRAGON_TEACHER.get();
        };
        var t = new com.arcaneguilds.magic.LostTeacher(type, level);
        t.setSource("arcaneguilds:" + source);
        t.benchState(state);
        t.moveTo(at.x, at.y, at.z, yaw, 0);
        t.yBodyRot = t.yBodyRotO = yaw;
        t.setYHeadRot(yaw);
        level.addEntity(t);
        TEACHERS.add(t);
        return t;
    }

    private static void teachers(Scene scene, Vec3 origin) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        String key = scene + dragonElement + dragonState + mirrorPhases;
        if (teacherScene == scene && key.equals(teacherKey) && !TEACHERS.isEmpty() && TEACHERS.get(0).level() == level) return;
        removeTeachers();
        teacherScene = scene;
        teacherKey = key;
        if (scene == Scene.TEACHERS && mirrorPhases) {
            for (int phase = 0; phase < 3; phase++) {
                var t = teacher(level, "ice_devil_mirror", origin.add(1.5 - phase * 1.5, 0, 4.2), 180, 2);
                t.setMirrorPhase(phase);
                if (phase == 0) {
                    // The masked demon copying a student's full Satan Soul.
                    var tag = new net.minecraft.nbt.CompoundTag();
                    tag.putString("move", "arcaneguilds:satan_soul_full");
                    tag.putString("phase", "form");
                    tag.putInt("owner", t.getId());
                    tag.putLong("stamp", level.getGameTime());
                    tag.putInt("ticks", 24000);
                    tag.putDouble("size", 1);
                    tag.putDouble("x", t.getX());
                    tag.putDouble("y", t.getY());
                    tag.putDouble("z", t.getZ());
                    tag.putDouble("u", t.getX());
                    tag.putDouble("v", t.getY());
                    tag.putDouble("w", t.getZ() - 1);
                    LedgerEffects.benchReceive(tag, 30);
                }
            }
        } else if (scene == Scene.TEACHERS) {
            teacher(level, "sky_god_shrine", origin.add(-1.8, 0, 6), 160, 1);
            teacher(level, "ice_devil_mirror", origin.add(1.6, 0, 5.5), 200, 2);
        } else {
            teacher(level, dragonElement + "_dragon", origin.add(0, 0, 16), 160, dragonState);
        }
        LookBench.redraw();
    }

    // ---- REACTIONS (step 3.11) ----

    private static int reactionBeat = -2;
    private static final String[][] REACTION_GALLERY = {
            {"firestorm", "fire", "wind"},
            {"shock", "water", "lightning"},
            {"freeze", "ice", "water"},
            {"steam", "fire", "ice"},
            {"eclipse", "light", "dark"}
    };

    private static void reactions(Vec3 origin) {
        int beat = LookBench.beat();
        int step = beat >= 0 ? beat : Math.floorMod(LookBench.age() / 8, 5);
        if (step == reactionBeat) return;
        reactionBeat = step;
        ReactionFx.clear();
        CastFx.clear();
        int aged = new int[] {2, 5, 8, 12, 16}[Math.clamp(step, 0, 4)];
        for (int i = 0; i < REACTION_GALLERY.length; i++) {
            String[] rx = REACTION_GALLERY[i];
            Vec3 at = origin.add((2 - i) * 2.1, 1.0, 4.8);
            ReactionFx.start(rx[0], rx[1], rx[2], at, aged);
        }
        LookBench.redraw();
    }

    static int dodgePages() {
        int total = allDodgeIds().size();
        return Math.max(1, (total + DODGES_PER_PAGE - 1) / DODGES_PER_PAGE);
    }

    private static java.util.List<String> allDodgeIds() {
        var ids = new java.util.ArrayList<String>();
        var schools = new java.util.TreeMap<>(com.arcaneguilds.magic.MagicKits.active().schools());
        for (var s : schools.values()) ids.addAll(s.movementMoves());
        return ids;
    }

    private static void dodges(Vec3 origin) {
        int beat = LookBench.beat();
        int step = beat >= 0 ? beat : Math.floorMod(LookBench.age() / 8, 5);
        if (step == dodgeBeat) return;
        dodgeBeat = step;
        LedgerEffects.clear();
        CastFx.clear();
        var ids = allDodgeIds();
        int start = Math.clamp(dodgePage, 0, Math.max(0, dodgePages() - 1)) * DODGES_PER_PAGE;
        int end = Math.min(ids.size(), start + DODGES_PER_PAGE);
        int aged = new int[] {1, 3, 5, 8, 11}[Math.clamp(step, 0, 4)];
        for (int i = start; i < end; i++) {
            int col = i - start;
            var m = def(ids.get(i));
            if (m == null) continue;
            Vec3 from = origin.add((3.5 - col) * 1.1, 1.0, 2.0);
            boolean back = "back".equals(m.behavior().text("direction", "")) || "back".equals(m.behavior().text("kind", ""));
            double len = Math.min(4.5, Math.max(2.0, m.range()));
            Vec3 to = from.add(0, 0, back ? -len * .5 : len);
            LedgerEffects.benchReceive(fx(m, "strike", -2100 - col, from, to, 12, 1, ++poseStamp), aged);
        }
        LookBench.redraw();
    }

    static boolean exceedCarry;
    /** What every Exceed on the bench does (see ExceedMotion.show), or nothing in particular. */
    static String exceedShow = "";

    /** How far into it, in ticks, for the beat being captured. */
    static double exceedAge() {
        int beat = Math.max(0, LookBench.beat());
        var acts = com.arcaneguilds.magic.client.fx.ExceedMotion.Act.values();
        for (var act : acts) if (act.name().equalsIgnoreCase(exceedShow)) return act.ticks * (beat * .2 + .1);
        return exceedShow.equals("circle") ? 6 + beat * 12 : 40 + beat * 5;
    }

    /** 0: every Exceed as it came. Otherwise one of the sets of picks below (Evan, Dec 25). */
    static int exceedSet;
    private static final String[][] EXCEED_SETS = {
            {"", "", "", "", "", "", ""},
            {"tint_coat=8 pattern=stripes hat=straw neck=scarf", "tint_coat=2 pattern=mask hat=flowers wings=butterfly tint_wings=17",
                    "tint_coat=4 pattern=socks outfit=armour hat=horns wings=dragon", "tint_coat=1 pattern=patches tint_marking=8 hat=bow neck=bell outfit=none",
                    "tint_coat=12 pattern=spots hat=wizard outfit=none face=glasses", "tint_coat=15 pattern=star tint_marking=9 hat=top_hat neck=bow_tie face=monocle",
                    "tint_coat=5 pattern=half tint_marking=1 hat=crown outfit=mantle wings=grand tint_wings=20"},
            {"tint_coat=17 hat=halo outfit=none wings=dragonfly", "tint_coat=7 pattern=blaze tint_marking=1 hat=beanie face=shades outfit=none",
                    "hat=none outfit=sword face=eye_patch", "outfit=pack hat=goggles pattern=stripes",
                    "tint_coat=2 outfit=none hat=none pattern=patches neck=medal", "outfit=fish pattern=spots wings=butterfly tint_wings=13",
                    "outfit=frog tint_clothes=16 tint_coat=1 wings=dragon tint_wings=14"}};

    private static com.arcaneguilds.magic.cosmetic.ExceedLook exceedLook(int k) {
        var look = com.arcaneguilds.magic.cosmetic.ExceedLook.DEFAULT;
        for (String wish : EXCEED_SETS[exceedSet][k].split(" ")) if (!wish.isEmpty()) look = java.util.Objects.requireNonNull(look.wish(wish, 5), wish);
        return look;
    }

    private static final net.minecraft.client.player.RemotePlayer[] EXCEEDERS =
            new net.minecraft.client.player.RemotePlayer[com.arcaneguilds.magic.client.fx.ExceedShapes.SLUGS.length];

    static void removeExceeders() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        for (int k = 0; k < EXCEEDERS.length; k++) {
            if (EXCEEDERS[k] != null) {
                LedgerEffects.benchExceed(EXCEEDERS[k].getId(), "", false);
                if (level != null)
                    level.removeEntity(EXCEEDERS[k].getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
            EXCEEDERS[k] = null;
        }
        exceedCarry = false;
        exceedShow = "";
        exceedSet = 0;
    }

    private static void exceeds(Vec3 origin) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        String[] slugs = com.arcaneguilds.magic.client.fx.ExceedShapes.SLUGS;
        for (int k = 0; k < slugs.length; k++) {
            if (EXCEEDERS[k] == null || EXCEEDERS[k].level() != level || EXCEEDERS[k].isRemoved()) {
                var profile = new com.mojang.authlib.GameProfile(
                        java.util.UUID.nameUUIDFromBytes(("fairycraft-bench-exceed-" + slugs[k]).getBytes()),
                        "Exceed_" + slugs[k]);
                var p = new net.minecraft.client.player.RemotePlayer(level, profile) {
                    @Override
                    public boolean isFallFlying() {
                        return exceedCarry;
                    }
                };
                Vec3 at = origin.add((3 - k) * 1.35, exceedCarry ? 1.15 : 0.0, 0.0);
                p.moveTo(at.x, at.y, at.z, 180, 0);
                p.setYHeadRot(180);
                p.yBodyRot = p.yBodyRotO = 180;
                p.setNoGravity(true);
                level.addEntity(p);
                EXCEEDERS[k] = p;
            }
            var p = EXCEEDERS[k];
            p.setPose(exceedCarry ? net.minecraft.world.entity.Pose.FALL_FLYING : net.minecraft.world.entity.Pose.STANDING);
            LedgerEffects.benchExceed(p.getId(), slugs[k], exceedCarry);
            ExceedClient.put(p.getId(), exceedLook(k));
        }
        if (LookBench.beat() != travelBeat) {
            travelBeat = LookBench.beat();
            LookBench.redraw();
        }
    }
}
