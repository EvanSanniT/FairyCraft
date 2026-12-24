package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.ShowPieceShapes;
import com.arcaneguilds.magic.client.fx.ShowPieceShapes.Mood;
import com.arcaneguilds.magic.cosmetic.ShowPieces;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Watches everyone who wears a show piece and plays its effect: footsteps, landings, standing still, the weather, and
 * a trick when they sneak twice quickly. Every game works it out from what it already sees of a player, so nothing is
 * sent and the server does no work. The trick's outcome comes from the player and the time, so everyone sees the same.
 */
final class ShowPieceFx {
    private ShowPieceFx() {}

    /** Blocks away an effect is still drawn, and from where it is drawn simply. */
    private static final double RANGE = 48, NEAR = 20;
    /** The second sneak has to come within this many ticks, and the next trick waits this long. */
    static final int TWICE = 8, WAIT = 100;

    private static final class Wearer {
        final double[] step = new double[ShowPieceShapes.STEPS * 4];
        final int[] stepId = new int[ShowPieceShapes.STEPS];
        int steps, next, walked, seed;
        double lastX, lastZ, top, drop, moving, wasMoving;
        long sneaked = -1000, trickAt = -1000, landedAt = -1000, stillSince, seen;
        boolean sneaking, grounded = true, cold, wet, raining;
        String trick = "";
    }

    private static final Map<Integer, Wearer> WEARERS = new HashMap<>();
    private static final Mood MOOD = new Mood();
    private static final MoveShapes.Frame FRAME = new MoveShapes.Frame();
    private static final double[] R = new double[3], U = {0, 1, 0}, F = new double[3];

    static boolean idle() {
        return WEARERS.isEmpty();
    }

    static void clear() {
        WEARERS.clear();
    }

    private static String[] pieces(AbstractClientPlayer p) {
        Wardrobe.Look look = WardrobeClient.look(p.getId());
        return new String[] {look.outfit(), look.cape(), look.accessory()};
    }

    private static boolean shown(AbstractClientPlayer p) {
        return !p.isInvisible() && !p.isSpectator() && GearLook.requip(p.getId()).isEmpty();
    }

    static void tick(Minecraft mc, long now) {
        if (mc.level == null) return;
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        for (var p : mc.level.players()) {
            String[] worn = pieces(p);
            boolean any = false;
            for (String id : worn) any |= ShowPieces.is(id);
            if (!any || !shown(p) || p.distanceToSqr(eye) > RANGE * RANGE) continue;
            tick(p, WEARERS.computeIfAbsent(p.getId(), id -> start(p, now)), worn, now);
        }
        WEARERS.values().removeIf(w -> w.seen != now);
    }

    private static Wearer start(AbstractClientPlayer p, long now) {
        var w = new Wearer();
        w.lastX = p.getX();
        w.lastZ = p.getZ();
        w.top = p.getY();
        w.stillSince = now;
        w.sneaking = p.isCrouching();
        return w;
    }

    private static void tick(AbstractClientPlayer p, Wearer w, String[] worn, long now) {
        w.seen = now;
        double speed = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
        w.wasMoving = w.moving;
        w.moving += (Math.min(1, speed / .2) - w.moving) * .25;
        if (speed > .01) w.stillSince = now;
        if ((now + p.getId()) % 10 == 0) {
            var at = p.blockPosition();
            var feet = p.level().getBlockState(at);
            var under = p.level().getBlockState(at.below());
            w.cold = feet.is(BlockTags.SNOW) || under.is(BlockTags.SNOW) || under.is(BlockTags.ICE);
            w.raining = p.level().isRainingAt(at.above(2));
            w.wet = p.isInWater();
        }
        // Landings: a hop counts, a step down a stair does not.
        boolean ground = p.onGround();
        if (!ground) w.top = w.grounded ? p.getY() : Math.max(w.top, p.getY());
        else if (!w.grounded && w.top - p.getY() > .9) {
            w.drop = w.top - p.getY();
            w.landedAt = now;
            w.trick = now - w.trickAt >= ShowPieceShapes.TRICK ? "" : w.trick;
            land(p, worn, w.drop);
        }
        w.grounded = ground;
        double dx = p.getX() - w.lastX, dz = p.getZ() - w.lastZ, gone = dx * dx + dz * dz;
        if (gone > 64) { // teleported
            w.lastX = p.getX();
            w.lastZ = p.getZ();
        } else if (ground && gone > .8) {
            double l = Math.sqrt(gone), side = w.walked % 2 == 0 ? .16 : -.16;
            int i = w.next;
            w.step[i * 4] = p.getX() - dz / l * side;
            w.step[i * 4 + 1] = p.getY();
            w.step[i * 4 + 2] = p.getZ() + dx / l * side;
            w.step[i * 4 + 3] = now;
            w.stepId[i] = w.walked++;
            w.next = (i + 1) % ShowPieceShapes.STEPS;
            w.steps = Math.min(w.steps + 1, ShowPieceShapes.STEPS);
            w.lastX = p.getX();
            w.lastZ = p.getZ();
        }
        boolean sneak = p.isCrouching();
        if (sneak && !w.sneaking) {
            if (now - w.sneaked <= TWICE && now - w.trickAt >= WAIT) trick(p, w, worn, now);
            w.sneaked = now;
        }
        w.sneaking = sneak;
        if (!w.trick.isEmpty()) sound(p, w, (int) (now - w.trickAt));
    }

    /** One of the pieces they wear, picked at random, does its trick. */
    private static void trick(AbstractClientPlayer p, Wearer w, String[] worn, long now) {
        var able = new java.util.ArrayList<String>(3);
        for (String id : worn) if (ShowPieces.is(id)) able.add(id);
        if (able.isEmpty()) return;
        w.trickAt = now;
        w.seed = Math.floorMod(p.getUUID().hashCode() * 31 + (int) (now / 40), 1 << 20);
        w.trick = able.get(Math.min(able.size() - 1, (int) (MoveShapes.hash(w.seed, 7) * able.size())));
    }

    /** Gray's necklace: the cape and outfit are simply gone for a moment. */
    static boolean undressed(int id) {
        var w = WEARERS.get(id);
        var mc = Minecraft.getInstance();
        if (w == null || mc.level == null || !w.trick.equals("acc_gray_necklace")) return false;
        long age = mc.level.getGameTime() - w.trickAt;
        return age > 5 && age < WAIT;
    }

    // ---- Sound: Minecraft's own, quiet, and only for people nearby ----

    private static void play(AbstractClientPlayer p, SoundEvent sound, double volume, double pitch) {
        p.level().playLocalSound(p.getX(), p.getY() + 1, p.getZ(), sound, SoundSource.PLAYERS, (float) volume, (float) pitch, false);
    }

    private static void land(AbstractClientPlayer p, String[] worn, double drop) {
        for (String id : worn)
            switch (id) {
                case "cape_laxus_coat" -> play(p, SoundEvents.TRIDENT_THUNDER.value(), Math.min(.35, .06 * drop), 1.7);
                case "cape_gildarts_cloak" -> play(p, SoundEvents.DEEPSLATE_BREAK, Math.min(.8, .3 * drop), .7);
                case "outfit_frosch_suit" -> play(p, SoundEvents.FROG_STEP, .7, 1);
                default -> {}
            }
    }

    /** Six short tunes of our own, one note every four ticks; 0 is a rest, else semitones above F sharp plus one. */
    static final int[][] TUNES = {
            {13, 0, 17, 20, 18, 17, 13, 0, 15, 18, 22, 20, 25, 0}, {8, 8, 11, 8, 13, 0, 11, 8, 6, 8, 11, 13, 15, 13},
            {20, 18, 15, 13, 15, 0, 13, 11, 8, 11, 13, 0, 8, 0}, {1, 13, 8, 13, 4, 16, 11, 16, 6, 18, 13, 18, 20, 0},
            {25, 23, 20, 23, 25, 0, 18, 20, 23, 20, 18, 16, 13, 0}, {13, 13, 0, 13, 0, 9, 13, 0, 16, 0, 4, 0, 11, 13}};

    private static void sound(AbstractClientPlayer p, Wearer w, int age) {
        double roll = MoveShapes.hash(w.seed, 1);
        int kind = Math.min(2, (int) (roll * 3));
        if (w.trick.equals("acc_sound_pod")) {
            int[] tune = TUNES[Math.min(TUNES.length - 1, (int) (roll * TUNES.length))];
            if (age % 4 == 0 && age / 4 < tune.length && tune[age / 4] > 0) {
                double pitch = Math.pow(2, (tune[age / 4] - 13) / 12.0);
                play(p, SoundEvents.NOTE_BLOCK_GUITAR.value(), .7, pitch);
                if (age % 16 == 0) play(p, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), .5, 1);
            }
            return;
        }
        if (w.trick.equals("acc_mato_head")) {
            if (age < 25 && age % 3 == 0) play(p, SoundEvents.NOTE_BLOCK_HAT.value(), .4, .8 + age * .03);
            if (age == 25) play(p, SoundEvents.FIREWORK_ROCKET_TWINKLE, .7, 1);
            return;
        }
        if (w.trick.equals("outfit_frosch_suit")) {
            if (age == 0 || age == 14 || age == 30) play(p, SoundEvents.FROG_AMBIENT, .9, 1.1 + age * .015);
            return;
        }
        if (age != 0) return;
        switch (w.trick) {
            case "cape_natsu_cloak" -> play(p, kind == 2 ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.FIRECHARGE_USE, .5, kind == 2 ? 1.4 : .8);
            case "cape_laxus_coat" -> play(p, SoundEvents.TRIDENT_THUNDER.value(), .4, 1.4);
            case "cape_gildarts_cloak" -> play(p, SoundEvents.DEEPSLATE_BREAK, 1, .5);
            case "cape_mystogan_cloak" -> play(p, kind == 0 ? SoundEvents.ILLUSIONER_CAST_SPELL : SoundEvents.ILLUSIONER_MIRROR_MOVE, .5, .8);
            case "outfit_zeref_robe" -> play(p, SoundEvents.SOUL_ESCAPE.value(), 1, .6);
            case "acc_gale_glasses" -> play(p, SoundEvents.BOOK_PAGE_TURN, 1, 1.3);
            case "acc_mavis_wings" -> play(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2);
            case "acc_happy_bundle" -> play(p, SoundEvents.FISHING_BOBBER_SPLASH, .4, 1.3);
            case "acc_rain_doll" -> play(p, kind == 2 ? SoundEvents.TRIDENT_THUNDER.value() : SoundEvents.AMETHYST_BLOCK_RESONATE, .3, 1.6);
            case "acc_loke_shades" -> play(p, SoundEvents.PLAYER_LEVELUP, .25, 1.6);
            case "acc_lucy_keys" -> play(p, SoundEvents.AMETHYST_CLUSTER_PLACE, 1, 1.4);
            case "acc_gray_necklace" -> play(p, SoundEvents.PLAYER_HURT_FREEZE, .4, 1.3);
            default -> {}
        }
    }

    // ---- Drawing ----

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || WEARERS.isEmpty()) return;
        long now = mc.level.getGameTime();
        double time = mc.level.getDayTime() % 24000;
        for (var entry : WEARERS.entrySet()) {
            if (!(mc.level.getEntity(entry.getKey()) instanceof AbstractClientPlayer p) || !shown(p)) continue;
            Wearer w = entry.getValue();
            Vec3 feet = p.getPosition(partial).subtract(camera);
            double yaw = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot));
            F[0] = -Math.sin(yaw);
            F[2] = Math.cos(yaw);
            R[0] = -F[2];
            R[2] = F[0];
            FRAME.set(feet.x, feet.y, feet.z, R, U, F);
            Mood m = MOOD;
            m.age = now + partial + p.getId() * 13;
            m.moving = Mth.lerp(partial, w.wasMoving, w.moving);
            m.still = now - w.stillSince;
            m.land = now - w.landedAt + partial;
            m.drop = w.drop;
            m.seed = w.seed;
            m.raining = w.raining;
            m.cold = w.cold;
            m.wet = w.wet;
            m.night = time > 13000 && time < 23000;
            m.first = p == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
            m.low = LedgerEffects.low() || feet.lengthSqr() > NEAR * NEAR
                    || MagicFx.level() == com.arcaneguilds.magic.client.fx.FxBudget.Level.MINIMAL;
            m.steps = w.steps;
            for (int i = 0; i < w.steps; i++) {
                m.step[i * 4] = w.step[i * 4] - camera.x;
                m.step[i * 4 + 1] = w.step[i * 4 + 1] - camera.y;
                m.step[i * 4 + 2] = w.step[i * 4 + 2] - camera.z;
                m.step[i * 4 + 3] = now + partial - w.step[i * 4 + 3];
                m.stepId[i] = w.stepId[i];
            }
            boolean bare = undressed(p.getId());
            String[] worn = pieces(p);
            for (int i = 0; i < worn.length; i++) {
                if (!ShowPieces.is(worn[i]) || bare && i < 2) continue;
                m.trick = worn[i].equals(w.trick) ? now - w.trickAt + partial : -1;
                ShowPieceShapes.draw(canvas, FRAME, worn[i], m);
            }
        }
    }

    /** Bench: entity {@code id} is walking, has just landed, or is this far into its piece's trick. */
    static void bench(AbstractClientPlayer p, String trick, int trickAge, int seed, long now) {
        var w = WEARERS.computeIfAbsent(p.getId(), k -> start(p, now));
        w.seen = now;
        w.trick = trick;
        w.trickAt = now - trickAge;
        w.seed = seed;
        w.landedAt = trick.isEmpty() ? now - 6 : -1000;
        w.drop = 3;
        w.stillSince = now - 100;
        w.steps = trick.isEmpty() ? 5 : 0;
        for (int i = 0; i < w.steps; i++) {
            w.step[i * 4] = p.getX() + (i % 2 == 0 ? .2 : -.2);
            w.step[i * 4 + 1] = p.getY();
            w.step[i * 4 + 2] = p.getZ() - .9 + i * .45;
            w.step[i * 4 + 3] = now - 6 - i * 8;
            w.stepId[i] = i;
        }
    }
}
