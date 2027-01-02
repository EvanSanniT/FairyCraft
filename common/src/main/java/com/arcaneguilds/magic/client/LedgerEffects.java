package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.IceGuard;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.HeroShapes;
import com.arcaneguilds.magic.client.fx.Impacts;
import com.arcaneguilds.magic.client.fx.KitShapes;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Swell;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.client.fx.Seals;
import com.arcaneguilds.magic.client.fx.Trails;
import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Client-side spell VFX scheduler and renderer driven entirely by {@link MoveDef},
 * {@link MagicKits}, and {@link FxPresets}.
 */
public final class LedgerEffects {
    record Track(
            MoveDef move,
            String phase,
            int owner,
            long stamp,
            Vec3 a,
            Vec3 b,
            int duration,
            double size,
            long start,
            PlayerFormLayer.Attachment attachment) {
        Track(MoveDef move, String phase, int owner, long stamp, Vec3 a, Vec3 b, int duration, double size, long start) {
            this(move, phase, owner, stamp, a, b, duration, size, start,
                    phase.equals("form") ? new PlayerFormLayer.Attachment(move) : null);
        }
    }

    /** Step 2.18: Animal Soul: Bird's look id, drawn by {@link com.arcaneguilds.magic.client.fx.Step218Shapes}. */
    static final String BIRD = "arcaneguilds:animal_soul_bird";

    record ExceedDisplay(String slug, boolean carry) {}
    private static final Map<Integer, String> EXCEED_CARRIES = new HashMap<>();
    private static final Map<Integer, ExceedDisplay> BENCH_EXCEEDS = new HashMap<>();

    static void benchExceed(int owner, String slug, boolean carry) {
        if (slug == null || slug.isEmpty()) BENCH_EXCEEDS.remove(owner);
        else BENCH_EXCEEDS.put(owner, new ExceedDisplay(slug, carry));
    }

    static boolean hasExceedFlight(int owner) {
        if (EXCEED_CARRIES.containsKey(owner)) return true;
        var bench = BENCH_EXCEEDS.get(owner);
        return bench != null && bench.carry();
    }

    static ExceedDisplay exceedDisplay(net.minecraft.world.entity.player.Player player) {
        int id = player.getId();
        var bench = BENCH_EXCEEDS.get(id);
        if (bench != null) return bench;
        String carried = EXCEED_CARRIES.get(id);
        if (carried != null) return new ExceedDisplay(carried, true);
        var mc = Minecraft.getInstance();
        if (player == mc.player && ClientPayloads.state.getBoolean("exceed_carrying")) {
            String slug = ClientPayloads.state.getString("exceed");
            if (!slug.isEmpty()) return new ExceedDisplay(slug, true);
        }
        String school = "";
        int prestige = 0;
        boolean hidden = false;
        var rank = ClientPayloads.trackedRank(id);
        if (rank != null) {
            school = rank.school();
            prestige = rank.prestige();
            hidden = rank.hideExceed();
        } else if (player == mc.player) {
            school = ClientPayloads.state.getString("school");
            prestige = ClientPayloads.state.getInt("prestige");
            hidden = ClientPayloads.state.getBoolean("exceed_hidden");
        }
        if (hidden || prestige < com.arcaneguilds.magic.TravelModes.UNLOCK_PRESTIGE) return null;
        var def = com.arcaneguilds.magic.Exceeds.forSchool(school);
        return def == null ? null : new ExceedDisplay(def.slug(), false);
    }

    /** Step 2.18: shows or drops a player's feathered bird wings or Exceed carry as their movement form starts or ends. */
    static void travel(int owner, String kind) {
        // Step 2.19: every other held movement form draws its own look around the mage.
        TravelFx.set(owner, kind);
        if (kind != null && kind.startsWith(com.arcaneguilds.magic.client.fx.ExceedShapes.PREFIX)) {
            EXCEED_CARRIES.put(owner, kind.substring(com.arcaneguilds.magic.client.fx.ExceedShapes.PREFIX.length()));
        } else {
            EXCEED_CARRIES.remove(owner);
        }
        tracks.removeIf(t -> t.owner == owner && t.attachment != null && BIRD.equals(t.attachment.preset));
        var level = Minecraft.getInstance().level;
        // The carrier only fills the track: the attachment draws by its own look id. It is a move that is never a
        // form, so form checks (hasForm) and a form's "end" never touch the wings.
        MoveDef carrier = MagicKits.def("arcaneguilds:falcon_heavenward");
        if (!"glide".equals(kind) || level == null || carrier == null) return;
        if (tracks.size() >= 256) tracks.remove(0);
        tracks.add(new Track(carrier, "form", owner, 0, Vec3.ZERO, Vec3.ZERO, 24000, 1, level.getGameTime(),
                new PlayerFormLayer.Attachment(carrier, BIRD)));
    }

    /** The spell Memory Copy holds for {@code owner} right now (for the HUD), or null. */
    static MoveDef memory(int owner) {
        for (Track t : tracks) if (t.owner == owner && t.phase.equals("memory")) return t.move;
        return null;
    }

    static boolean hasBird(int owner) {
        for (Track t : tracks) if (t.owner == owner && t.attachment != null && BIRD.equals(t.attachment.preset)) return true;
        return false;
    }

    static PlayerFormLayer.Attachment attachment(int owner) {
        for (int i = tracks.size() - 1; i >= 0; i--) {
            Track track = tracks.get(i);
            if (track.owner == owner && track.attachment != null && !track.attachment.powerUp) return track.attachment;
        }
        return null;
    }

    /** Every power-up held in view: its attachment and its owner's entity id (PowerUpAura draws one round each). */
    /** Partial forms change an arm and the head only, so they carry less of the creature with them. */
    private static boolean partialForm(String look) {
        return com.arcaneguilds.magic.client.fx.SoulShapes.is(look) && com.arcaneguilds.magic.client.fx.SoulShapes.partial(look)
                || look.startsWith("arcaneguilds:beast_arm") || look.equals("arcaneguilds:beast_takeover");
    }

    /** Dec 22: a Take Over bursts as its own creature. Returns false for moves with no creature behind them. */
    static boolean takeOver(FxCanvas canvas, MoveDef move, MoveShapes.Frame at, double age, double duration, boolean low) {
        if (move == null) return false;
        String look = move.behavior().text("look", "");
        return com.arcaneguilds.magic.client.fx.FormAura.burst(canvas, at,
                look.isEmpty() ? FxPresets.presetId(move) : "arcaneguilds:" + look, age, duration, low);
    }

    static void eachPowerUp(java.util.function.ObjIntConsumer<PlayerFormLayer.Attachment> each) {
        for (var track : tracks) {
            if (track.phase.equals("powerup_form") && track.attachment != null) each.accept(track.attachment, track.owner);
        }
    }

    static PlayerFormLayer.Attachment powerUpAttachment(int owner) {
        for (var track : tracks) {
            if (track.owner == owner && track.phase.equals("powerup_form")) return track.attachment;
        }
        return null;
    }

    private static void powerUpEffect(CompoundTag tag, long now) {
        int owner = tag.getInt("owner");
        String phase = tag.getString("phase"), id = tag.getString("powerup");
        var level = Minecraft.getInstance().level;
        Entity entity = level == null ? null : level.getEntity(owner);
        var previous = powerUpAttachment(owner);
        if (phase.equals("powerup_end")) {
            tracks.removeIf(t -> t.owner == owner && t.phase.equals("powerup_form"));
            if (entity != null && previous != null)
                SoundStacks.play(previous.move, SoundStacks.Beat.END, entity.position());
            return;
        }
        var def = MagicKits.active().powerUps().get(id);
        if (def == null) return;
        var move = PowerUpVisuals.carrier(id, tag.getString("school"), def);
        if (phase.equals("powerup_chain") || phase.equals("powerup_dive")) {
            Vec3 a = new Vec3(tag.getDouble("ax"), tag.getDouble("ay"), tag.getDouble("az"));
            Vec3 b = new Vec3(tag.getDouble("bx"), tag.getDouble("by"), tag.getDouble("bz"));
            int duration = phase.equals("powerup_chain") ? 8 : 14;
            if (tracks.size() >= 256) tracks.remove(0);
            tracks.add(new Track(move, phase, owner, now, a, b, duration, 1, now));
            SoundStacks.play(move, SoundStacks.Beat.IMPACT, a);
            return;
        }
        if (phase.equals("powerup_finisher")) {
            // Evan's pick 5 (Dec 13): the first spell that lands in a power-up bursts: a heavy hit with its pause,
            // debris and shake, the dome blast and a wide ring in the power-up's colour, and a shower of sprites.
            Vec3 at = new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
            ImpactFx.hit(move, at, true);
            ImpactFx.dome(move, at, 0);
            ImpactFx.rankRing(at, PowerUpVisuals.tint(def, tag.getString("school")));
            MagicFx.impact(move, owner, now, at, true, false);
            MagicFx.release(move, owner, now + 1, at, new Vec3(0, 1, 0));
            return;
        }
        long start = now;
        var attachment = new PlayerFormLayer.Attachment(move, def.fx().preset(), true);
        for (int i = 0; i < tracks.size(); i++) {
            var old = tracks.get(i);
            if (old.owner != owner || !old.phase.equals("powerup_form")) continue;
            if (old.move.equals(move)) {
                start = old.start;
                attachment = old.attachment;
            }
            tracks.remove(i);
            break;
        }
        if (phase.equals("powerup_start")) attachment.eruptAt = now;
        if (entity != null) PowerUpSound.ensure(entity, def, tag.getString("school"));
        if (entity != null && phase.equals("powerup_start")) {
            SoundStacks.play(move, SoundStacks.Beat.RELEASE, entity.position());
            MagicFx.release(move, owner, now, entity.position().add(0, .6, 0), new Vec3(0, 1, 0));
            // A heavy burst at the feet as the power floods out (Evan, Dec 13: power-ups need far more weight).
            MagicFx.impact(move, owner, now, entity.position().add(0, .2, 0), true, false);
        }
        if (tracks.size() >= 256) tracks.remove(0);
        tracks.add(new Track(move, "powerup_form", owner, start, Vec3.ZERO, Vec3.ZERO,
                (int) (now - start + 45), 1, start, attachment));
    }

    private static final List<Track> tracks = new ArrayList<>();
    private static Object world;

    private static Path settings() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/fairycraft-reduced-motion");
    }

    private static Boolean low;

    public static boolean low() {
        if (low == null) low = Files.isRegularFile(settings());
        return low;
    }

    static void setLow(boolean value) {
        low = value;
        try {
            if (value) {
                Files.createDirectories(settings().getParent());
                Files.writeString(settings(), "reduced");
            } else Files.deleteIfExists(settings());
        } catch (java.io.IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Unable to save FairyCraft motion preference", e);
        }
    }

    static void clear() {
        tracks.clear();
        world = null;
        MagicFx.clear();
        CastFx.clear();
        guardHits.clear();
        EatFx.clear();
        ReactionFx.clear();
        EXCEED_CARRIES.clear();
        BENCH_EXCEEDS.clear();
        PlayerFormLayer.clearExceedPoses();
        TakeOverWorn.clear();
        CastWorn.clear();
        TravelFx.clear();
    }

    static void tick() {
        var level = Minecraft.getInstance().level;
        if (level != world) {
            tracks.clear();
            MagicFx.clear();
            CastFx.clear();
            TravelFx.clear();
            WeaponFx.clear();
            RequipFx.clear();
            CrateFx.clear();
            ShowPieceFx.clear();
            BossFightFx.clear();
            EatFx.clear();
            ReactionFx.clear();
            world = level;
        }
        if (level == null) return;
        TravelFx.tick();
        long now = level.getGameTime();
        tracks.removeIf(t -> {
            boolean done = now - t.start >= t.duration;
            if (done && t.phase.equals("strike") && !hitSince(t.owner, t.move, t.start)) {
                if (projectile(t.move)) MagicFx.impact(t.move, t.owner, t.stamp, t.b, false, true);
                if (missed.size() > 256) missed.clear();
                Long before = missed.put(key(t.owner, t.move), t.stamp);
                if (before == null || before != t.stamp) ImpactFx.miss(t.move, t.b);
            }
            return done;
        });
    }

    private static final Map<String, Long> lastHit = new HashMap<>(), missed = new HashMap<>();

    private static String key(int owner, MoveDef m) {
        return owner + ":" + m.id();
    }

    private static boolean hitSince(int owner, MoveDef m, long start) {
        Long at = lastHit.get(key(owner, m));
        return at != null && at >= start;
    }

    private static final double[] RAIN_POS = new double[3], RAIN_DIR = new double[3];

    static long rainSeed(Track t) {
        return Double.hashCode(t.b.x * 7 + t.b.z);
    }

    static double rainLag(long seed) {
        return Math.floorMod(seed, 4) * .06;
    }

    static double rainVary(long seed) {
        return Math.floorMod(seed >> 3, 7) / 7.0;
    }

    static double rainSide(long seed) {
        return Math.floorMod(seed * 0x9E3779B97F4A7C15L >>> 40, 1000) / 1000.0;
    }

    private static boolean projectile(MoveDef m) {
        return FxPresets.get(m).projectileTrail;
    }

    static void tickParticles(Minecraft mc) {
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        for (var t : tracks) {
            if (t.phase.equals("tell") && "arcaneguilds:soul_extinctor".equals(FxPresets.presetId(t.move))) {
                Entity owner = mc.level.getEntity(t.owner);
                if (owner != null)
                    MagicFx.inward(owner.position().add(0, owner.getEyeHeight() - .18, 0)
                            .add(owner.getLookAngle().scale(.7)), t.owner, t.stamp);
                continue;
            }
            if (t.phase.equals("powerup_form")) {
                String preset = t.attachment.preset;
                Entity owner = mc.level.getEntity(t.owner);
                if (owner == null) continue;
                PowerUpSound.accent(owner, preset, t.move.school(), now);
                if ((preset.equals("arcaneguilds:white_drive") || preset.equals("arcaneguilds:shadow_drive"))
                        && now % (low() ? 8 : 4) == 0 && owner.getDeltaMovement().horizontalDistanceSqr() > .002)
                    MagicFx.travel(t.move, t.owner, t.stamp, owner.position().add(0, .8, 0),
                            owner.getDeltaMovement());
                // Evan (Dec 13): power-ups must look like a real transformation. Every power-up also sheds its
                // element's sprites up off the body while it's held, standing still or not.
                // Round 3: twice as many, from the feet to the crown, so the body sheds its element all over.
                if (now % (low() ? 6 : 2) == 0) {
                    double a = (now * 2.39996) % (Math.PI * 2);
                    MagicFx.travel(t.move, t.owner, t.stamp + now,
                            owner.position().add(Math.cos(a) * .38, .15 + (now * .618 % 1) * 1.75, Math.sin(a) * .38),
                            new Vec3(0, -.18, 0));
                }
                continue;
            }
            if (t.phase.equals("tell") && mc.level.getEntity(t.owner) instanceof net.minecraft.world.entity.LivingEntity mage) StyleFx.embers(mage, now);
            if (t.phase.equals("strike") && now - t.start < 14)
                StyleFx.trail(t.owner, t.stamp, t.a, t.b, Math.min(1, (now - t.start + 1) / (double) t.duration), now);
            if (!t.phase.equals("strike") || !projectile(t.move)) continue;
            double u = Math.min(1, (now - t.start + 1) / (double) t.duration);
            Vec3 dir = t.b.subtract(t.a);
            if ("arcaneguilds:purple_rain".equals(FxPresets.presetId(t.move))) {
                long seed = rainSeed(t);
                double s = HeroShapes.rainProgress(u, rainLag(seed));
                if (s <= 0) continue;
                HeroShapes.rainArc(t.a.x, t.a.y, t.a.z, t.b.x, t.b.y, t.b.z,
                        HeroShapes.rainLift(dir.length(), rainVary(seed)),
                        HeroShapes.rainSplay(dir.length(), rainSide(seed)), s, RAIN_POS, RAIN_DIR);
                MagicFx.travel(t.move, t.owner, t.stamp, new Vec3(RAIN_POS[0], RAIN_POS[1], RAIN_POS[2]),
                        new Vec3(RAIN_DIR[0], RAIN_DIR[1], RAIN_DIR[2]));
                continue;
            }
            MagicFx.travel(t.move, t.owner, t.stamp, t.a.add(dir.scale(u)), dir);
        }
        PrestigeMotes.tick(mc, now);
        ShowPieceFx.tick(mc, now);
        BossFightFx.tick(mc);
        ArmourTrim.tick(mc, now);
        SecondOriginFx.tick(mc, now);  // step 4.8
        ManaChargeFx.tick(mc, now);
        CrateFx.tick(mc);
        PetFx.tick(mc);
        RelicFx.tick(mc);
        CurseFx.tick(mc);
        EntranceFx.tick(mc);
        GrownFx.tick(mc);
        WayfarerFx.tick(mc);
        StyleFx.tick(mc);
        MagicFx.tick(mc);
        CastFx.tick();
    }

    static void reconcileLocalForm(int owner, String activeFullFormId) {
        String active = activeFullFormId == null ? "" : activeFullFormId;
        tracks.removeIf(t -> t.owner == owner && t.phase.equals("form")
                && com.arcaneguilds.magic.FormSlots.isFullForm(t.move)
                && !t.move.id().equals(active));
    }

    /** The aura this mage holds up right now, or null. */
    static MoveDef aura(int owner) {
        for (var t : tracks) if (t.owner == owner && t.phase.equals("aura")) return t.move;
        return null;
    }

    static boolean hasForm(int owner, String moveId) {
        return tracks.stream()
                .anyMatch(t -> t.owner == owner && t.phase.equals("form") && moveId.equals(t.move.id()));
    }

    /**
     * Whether the player wears a form with wings (the move's "wings" flag): Satan Soul, partial or full body. Evan
     * (Dec 11): the full Demon transformation flies too; the client used to check only the partial move's id.
     */
    static boolean hasWings(int owner) {
        return tracks.stream().anyMatch(t -> t.owner == owner && t.phase.equals("form")
                && (t.move.behavior().flag("wings", false) || t.move.behavior().flag("fly", false)));
    }

    /**
     * Whether the player's form truly flies (the move's "fly" flag): wing beats and climbing. Evan (Dec 11): partial
     * forms glide, full transformations (full Satan Soul, Animal Soul: Harpy) fly.
     */
    static boolean hasFlight(int owner) {
        return tracks.stream().anyMatch(t -> t.owner == owner && t.phase.equals("form")
                && t.move.behavior().flag("fly", false));
    }

    private static int aged;

    static void benchReceive(CompoundTag n, int ticksAgo) {
        aged = ticksAgo;
        try {
            receive(n);
        } finally {
            aged = 0;
        }
    }

    static void receive(CompoundTag n) {
        MagicFx.arriving = n.contains("owner") ? StyleFx.paint(n.getInt("owner")) : null;
        try {
            arrive(n);
        } finally {
            MagicFx.arriving = null;
        }
    }

    private static void arrive(CompoundTag n) {
        tick();
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        if (n.getString("phase").startsWith("weapon_")) {
            WeaponFx.receive(n, level.getGameTime() - aged);
            return;
        }
        if (n.getString("phase").startsWith("powerup_")) {
            powerUpEffect(n, level.getGameTime() - aged);
            return;
        }
        MoveDef learned = MagicKits.def(n.getString("move"));
        if (learned == null) return;
        // Attacks reach further as their mage grows; what is drawn goes as far as what hits.
        MoveDef m = n.getDouble("reach") > 0 ? learned.withRange(n.getDouble("reach")) : learned;
        String preset = FxPresets.presetId(m);
        String phase = n.getString("phase");
        int owner = n.getInt("owner");
        long stamp = n.getLong("stamp");
        Vec3 at = new Vec3(n.getDouble("x"), n.getDouble("y"), n.getDouble("z"));
        if (phase.equals("hit")) {
            boolean dmgOnly = n.getBoolean("dmg_only");
            if (!dmgOnly) {
                boolean heavy = n.getDouble("size") > 0;
                float dmg = n.contains("dmg") ? n.getFloat("dmg") : (float) m.damage();
                MagicFx.impact(m, owner, stamp, at, heavy, false);
                ImpactFx.hit(m, at, heavy, 0, dmg);
                if (lastHit.size() > 256) lastHit.clear();
                lastHit.put(key(owner, m), level.getGameTime());
            }
            if (n.getBoolean("finish")) StyleFx.finish(owner, at);
            if (n.contains("dmg") && Minecraft.getInstance().player != null
                    && Minecraft.getInstance().player.getId() == owner) {
                CastFx.damageNumber(m, at, n.getFloat("dmg"), n.getBoolean("bonus"));
            }
            return;
        }
        if (phase.equals("clash_won")) {
            if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == owner) {
                CastFx.clashWon(m, at);
            }
            return;
        }
        if (phase.equals("shatter")) {
            Vec3 b = new Vec3(n.getDouble("u"), n.getDouble("v"), n.getDouble("w"));
            ImpactFx.magicShatter(m, at, b.subtract(at), n.getDouble("size"));
            return;
        }
        if (phase.startsWith("linger_")) {
            // The decoy, the dagger and the stars are one of a kind; the star lines come several at a time.
            if (!phase.equals("linger_line"))
                tracks.removeIf(t -> t.owner == owner && t.move.id().equals(m.id()) && t.phase.startsWith("linger_"));
            if (phase.equals("linger_end")) return;
            if (tracks.size() >= 256) tracks.remove(0);
            tracks.add(new Track(m, phase, owner, stamp, at,
                    new Vec3(n.getDouble("u"), n.getDouble("v"), n.getDouble("w")),
                    Math.clamp(n.getInt("ticks"), 1, 150), n.getDouble("size"), level.getGameTime() - aged));
            return;
        }
        if (phase.equals("memory_end")) {
            tracks.removeIf(t -> t.owner == owner && t.phase.equals("memory"));
            return;
        }
        if (phase.equals("memory")) {
            tracks.removeIf(t -> t.owner == owner && t.phase.equals("memory"));
            if (tracks.size() >= 256) tracks.remove(0);
            tracks.add(new Track(m, "memory", owner, stamp, at, at, Math.clamp(n.getInt("ticks"), 1, 400), 1,
                    level.getGameTime() - aged));
            return;
        }
        if (phase.equals("hold_free")) {
            ImpactFx.holdFreeShimmer(at);
            return;
        }
        if (phase.equals("breakfree_crack")) {
            ImpactFx.breakFreeCrack(m, at);
            return;
        }
        if (phase.equals("rank_up")) {
            int rankColor = n.getInt("rank_color");
            ImpactFx.rankRing(at, rankColor);
            CastFx.rankFlash(owner, at, rankColor, n.getString("rank_letter"));
            MagicFx.benchBurst(MagicFx.school(m), 2, low() ? 8 : 20, at.add(0, 1.0, 0),
                    new Vec3(0, 1, 0), owner, stamp, true);
            return;
        }
        if (phase.equals("breakfree")) {
            ImpactFx.breakFree(m, at);
            MagicFx.breakFree(m, owner, stamp, at);
            return;
        }
        if (phase.equals("clash")) {
            ImpactFx.clash(m, at);
            if ("arcaneguilds:ice_shield".equals(preset) || "arcaneguilds:beast_soul_iron_hide".equals(preset))
                guardHits.merge(owner, 1, Integer::sum);
            return;
        }
        if (phase.equals("nomana")) {
            tracks.removeIf(t -> t.owner == owner && t.phase.equals("fizzle"));
            tracks.add(new Track(m, "fizzle", owner, stamp, Vec3.ZERO, Vec3.ZERO, Seals.FIZZLE, 1, level.getGameTime() - aged));
            Vec3 look = new Vec3(n.getDouble("u"), n.getDouble("v"), n.getDouble("w")).subtract(at);
            CastFx.noMana(owner, m, at.add(look.scale(.6)).add(0, -.3, 0));
            if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == owner) SpellHud.fail();
            return;
        }
        if (phase.equals("end")
                && tracks.stream().anyMatch(t -> t.owner == owner && t.move.id().equals(m.id()) && t.phase.equals("tell"))) {
            tracks.add(new Track(m, "fizzle", owner, stamp, Vec3.ZERO, Vec3.ZERO, Seals.FIZZLE, 1, level.getGameTime()));
            SoundStacks.play(SoundStacks.FIZZLE, at);
            CastFx.cancel(owner);
        } else if (phase.equals("end")
                && tracks.stream().anyMatch(t -> t.owner == owner && t.move.id().equals(m.id())
                        && (t.phase.equals("guard") || t.phase.equals("form") || t.phase.equals("aura")))) {
            SoundStacks.play(m, SoundStacks.Beat.END, at);
            for (var g : tracks) {
                String gp = FxPresets.presetId(g.move);
                if (g.owner == owner && "arcaneguilds:ice_shield".equals(gp) && g.phase.equals("guard"))
                    ImpactFx.shatter(g.a, g.b.subtract(g.a), g.size);
                else if (g.owner == owner && ("arcaneguilds:iron_rock_wall".equals(gp) || "arcaneguilds:wool_wall".equals(gp))
                        && g.phase.equals("guard"))
                    ImpactFx.hit(g.move, g.a, true);
            }
            guardHits.remove(owner);
        } else if (phase.equals("end")
                && tracks.stream().anyMatch(t -> t.owner == owner && t.move.id().equals(m.id()) && t.phase.equals("aura")))
            SoundStacks.play(m, SoundStacks.Beat.END, at);
        if (phase.equals("end") || phase.equals("form") || phase.equals("guard") || phase.equals("aura"))
            tracks.removeIf(t -> t.owner == owner && t.move.id().equals(m.id()) && !t.phase.equals("fizzle"));
        if (phase.equals("end")) return;

        Vec3 a = new Vec3(n.getDouble("x"), n.getDouble("y"), n.getDouble("z"));
        Vec3 b = new Vec3(n.getDouble("u"), n.getDouble("v"), n.getDouble("w"));
        a = CompanionFx.cameo(m, phase, owner, a, b, n.getInt("ticks"), level.getGameTime() - aged);
        var t = new Track(
                m,
                phase,
                owner,
                n.getLong("stamp"),
                a,
                b,
                Math.clamp(n.getInt("ticks"), 1, phase.equals("form") || phase.equals("guard") || m.id().equals("arcaneguilds:second_origin_release")
                        || m.id().equals("arcaneguilds:embodied_beast") ? 24000 : 150),
                n.getDouble("size"),
                level.getGameTime() - aged);
        if (!phase.equals("struggle") && tracks.stream().anyMatch(
                v -> v.owner == owner && v.stamp == t.stamp && v.phase.equals(phase)
                        && v.move.id().equals(m.id()) && v.b.equals(b))) return;
        if (phase.equals("struggle")) {
            tracks.removeIf(v -> v.owner == owner && v.phase.equals("struggle"));
            SoundStacks.play(SoundStacks.CLASH, a);
        }
        if (phase.equals("strike") && tracks.stream().noneMatch(
                v -> v.owner == owner && v.stamp == t.stamp && v.move.id().equals(m.id()) && v.phase.equals("strike"))) {
            MagicFx.release(m, owner, t.stamp, a, b.subtract(a));
            SoundStacks.play(m, SoundStacks.Beat.RELEASE, a);
            CastFx.release(owner, m, aged);
            ExceedClient.cast(owner);
            TakeOverWorn.cast(owner, m, level.getGameTime());
            CastWorn.cast(owner, m, level.getGameTime() - aged);
        }
        if (phase.equals("tell")) {
            SoundStacks.play(m, SoundStacks.Beat.WINDUP, a);
            CastFx.tell(owner, m, aged);
        }
        if (phase.equals("guard") || phase.equals("form") || phase.equals("aura")) {
            SoundStacks.play(m, SoundStacks.Beat.RELEASE, a);
            CastFx.release(owner, m, aged);
            if (phase.equals("guard") || phase.equals("aura")) {
                guardHits.remove(owner);
                TakeOverWorn.cast(owner, m, level.getGameTime());
                CastWorn.cast(owner, m, level.getGameTime() - aged);
            }
        }
        if (phase.equals("strike") && "arcaneguilds:soul_extinctor".equals(preset)) ImpactFx.dome(m, b, aged);
        if (tracks.size() >= 256) tracks.remove(0);
        tracks.add(t);
    }

    static final class Mesh {
        final FxCanvas canvas;
        final Vec3 origin, right, up, forward;
        final Material material;
        private static final FxPose POSE = new FxPose();
        private static final FxMesh.Plate PLATE = new FxMesh.Plate();
        private static final double[] R = new double[3], U = new double[3], F = new double[3];
        private static final double[] TRAIL = new double[Trails.TRAIL_POINTS * 3];

        Mesh(FxCanvas canvas, Vec3 origin, Vec3 right, Vec3 up, Vec3 forward, Material material) {
            this.canvas = canvas;
            this.origin = origin;
            this.right = right;
            this.up = up;
            this.forward = forward;
            this.material = material;
        }

        FxCanvas canvas() { return canvas; }
        Vec3 origin() { return origin; }
        Vec3 right() { return right; }
        Vec3 up() { return up; }
        Vec3 forward() { return forward; }
        Material material() { return material; }

        Mesh with(Material m) {
            return new Mesh(canvas, origin, right, up, forward, m);
        }

        Vec3 at(double x, double y, double z) {
            return origin.add(right.scale(x)).add(up.scale(y)).add(forward.scale(z));
        }

        private static int shade(int color) {
            return (color & 0xff000000) | Materials.darken(color & 0xffffff, 0.58f);
        }

        private void draw(FxMesh shape, int color, boolean glow) {
            if (glow) {
                MeshFx.glow(shape, POSE, color, canvas.glow());
                return;
            }
            boolean clear = (color >>> 24) < 0xff || material.translucent();
            int lit = clear ? Materials.argb(Math.min(material.alpha(), (color >>> 24) / 255f), color) : color;
            MeshFx.body(shape, POSE, material.tile(), lit, shade(lit), canvas.light(),
                    clear ? canvas.translucent() : canvas.solid());
            MeshFx.outline(shape, POSE, MeshFx.outlineWidth(material.outline() * 0.8f, POSE),
                    Materials.INK, canvas.ink());
        }

        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
            POSE.origin(0, 0, 0).axes(new double[] {1, 0, 0}, new double[] {0, 1, 0}, new double[] {0, 0, 1}).scale(1);
            draw(PLATE.set(xyz(a), xyz(b), xyz(c), xyz(d), 0.03), color, false);
        }

        private static double[] xyz(Vec3 v) {
            return new double[] {v.x, v.y, v.z};
        }

        void rod(double x, double y, double z, double u, double v, double w, double radius, double tip, int color) {
            rod(x, y, z, u, v, w, radius, tip, color, false);
        }

        void glowRod(double x, double y, double z, double u, double v, double w, double radius, double tip, int color) {
            rod(x, y, z, u, v, w, radius, tip, color, true);
        }

        private void rod(double x, double y, double z, double u, double v, double w, double radius, double tip, int color, boolean glow) {
            Vec3 a = at(x, y, z), b = at(u, v, w), delta = b.subtract(a);
            double length = delta.length();
            if (length < 1e-4) return;
            Vec3 axis = delta.scale(1 / length);
            Vec3 side = axis.cross(Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
            Vec3 other = axis.cross(side);
            double r = Math.max(radius, 0.004);
            LedgerEffects.set(R, side);
            LedgerEffects.set(U, other);
            LedgerEffects.set(F, axis);
            POSE.origin(a.x, a.y, a.z).axes(R, U, F).scale(r, r, length);
            draw(Primitives.prism(4, Math.max(tip, 0.002) / r), color, glow);
        }

        void trail(double z, double back, double width, int rgb) {
            if (back <= 0.05) return;
            int n = Trails.TRAIL_POINTS;
            for (int i = 0; i < n; i++) {
                Vec3 p = at(0, 0, z - back * i / (n - 1));
                TRAIL[i * 3] = p.x;
                TRAIL[i * 3 + 1] = p.y;
                TRAIL[i * 3 + 2] = p.z;
            }
            Trails.ribbon(TRAIL, n, width, rgb, .85f, canvas.glow());
        }

        void beam(double z0, double z1, double width, int core, int glow, boolean jagged, long step) {
            Vec3 a = at(0, 0, z0), b = at(0, 0, z1);
            Trails.layeredBeam(a.x, a.y, a.z, b.x, b.y, b.z, width, core, glow, jagged, step,
                    Math.max(2, (int) Math.min(16, (z1 - z0) * 2)), canvas.glow());
        }
    }

    static Material material(MoveDef m) {
        Material own = ownMaterial(m);
        return MagicFx.arriving == null ? own : own.tinted(0xFF000000 | MagicFx.painted(own.lit()));
    }

    private static Material ownMaterial(MoveDef m) {
        Material base = FxPresets.get(m).material();
        if (m == null) return base;
        var fx = m.fx();
        if (!fx.hasTint()) return base;
        var level = Minecraft.getInstance().level;
        long tick = level == null ? 0 : level.getGameTime();
        int schoolPrimary = MagicFx.school(m).primary;
        int tint = fx.resolvedTint(tick, schoolPrimary);
        if (!fx.rainbow() && tint == schoolPrimary) return base;
        return base.tinted(0xFF000000 | tint);
    }

    static int netFlameTint(MoveDef move, long tick) {
        int schoolPrimary = MagicFx.school(move).primary;
        if (move == null) return Materials.PURPLE_FLAME.lit();
        var fx = move.fx();
        if (!fx.hasTint()) return Materials.PURPLE_FLAME.lit();
        int tint = fx.resolvedTint(tick, Materials.PURPLE_FLAME.lit());
        return !fx.rainbow() && Objects.equals(fx.tint(), schoolPrimary) ? Materials.PURPLE_FLAME.lit() : tint;
    }

    static Mesh basis(FxCanvas canvas, Vec3 a, Vec3 dir, MoveDef move) {
        Vec3 f = dir.normalize();
        if (f.lengthSqr() < 0.5) f = new Vec3(0, 0, 1);
        Vec3 right = f.cross(new Vec3(0, 1, 0)).normalize();
        if (right.lengthSqr() < 0.1) right = new Vec3(1, 0, 0);
        return new Mesh(canvas, a, right, right.cross(f).normalize(), f, material(move));
    }

    private static int light(net.minecraft.world.level.Level level, Vec3 world) {
        return FxCanvas.magicLight(net.minecraft.client.renderer.LevelRenderer.getLightColor(
                level, net.minecraft.core.BlockPos.containing(world)));
    }

    private static long costFrames, worldNanos, worldMax, formNanos, formMax, formDraws, frameForm;
    static long layerNanos;

    static void resetFormCost() {
        costFrames = worldNanos = worldMax = formNanos = formMax = formDraws = layerNanos = 0;
    }

    static String formCostReport() {
        double n = Math.max(1, costFrames);
        return String.format(Locale.ROOT,
                "frames=%d formDrawsPerFrame=%.1f avgFormMs=%.3f maxFormMs=%.3f avgLayerMs=%.3f avgMagicWorldMs=%.3f maxMagicWorldMs=%.3f",
                costFrames, formDraws / n, formNanos / n / 1e6, formMax / 1e6, layerNanos / n / 1e6,
                worldNanos / n / 1e6, worldMax / 1e6);
    }

    public static void world(PoseStack pose, Vec3 camera, float partial) {
        com.arcaneguilds.world.spirit.client.SpiritSigns.render(pose, partial);
        if (!LookBench.active()) {
            drawWorld(pose, camera, partial);
            return;
        }
        long t0 = System.nanoTime();
        frameForm = 0;
        drawWorld(pose, camera, partial);
        long spent = System.nanoTime() - t0;
        costFrames++;
        worldNanos += spent;
        worldMax = Math.max(worldMax, spent);
        formNanos += frameForm;
        formMax = Math.max(formMax, frameForm);
    }

    private static final FxPose STRUGGLE_POSE = new FxPose();
    private static final FxMesh STRUGGLE_SPHERE = Primitives.sphere(1, 1);

    private static void drawWorld(PoseStack pose, Vec3 camera, float partial) {
        CastFx.renderOverhead(pose, camera, partial);
        BossFightFx.labels(pose, camera, partial);
        OverheadBars.draw(pose, camera, partial);
        if (tracks.isEmpty() && EXCEED_CARRIES.isEmpty() && BENCH_EXCEEDS.isEmpty()
                && PlayerFormLayer.visibleExceedPoses().isEmpty()
                && !LookBench.active() && MagicFx.PARTICLES.live() == 0 && ImpactFx.idle() && CastFx.idle()
                && TravelFx.idle() && WeaponFx.idle() && RequipFx.idle() && GearLook.requips().isEmpty() && UnisonFx.idle() && BossFx.idle() && JourneyHud.idle()
                && !com.arcaneguilds.world.spirit.ZodiacHost.anyOnClient()
                && !com.arcaneguilds.magic.SpiritCompanion.anyOnClient()
                && CompanionFx.idle() && TeacherFx.idle() && ShowPieceFx.idle() && BossFightFx.idle() && PetFx.idle() && RelicFx.idle() && CurseFx.idle() && EntranceFx.idle() && WayfarerFx.idle()
                && !com.arcaneguilds.world.tartaros.GateDemon.anyOnClient()) {
            if (LookScenes.crowd20 != null) LookScenes.crowd20.rendered(0, 0, 0, 0);
            return;
        }
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        var canvas = FxCanvas.begin(pose.last());
        WeaponFx.draw(canvas, camera, partial);
        RequipFx.draw(canvas, camera, partial);
        UnisonFx.world(canvas, camera, partial);
        drawCamera = camera;
        int shapes = 0, crowdShapesDrawn = 0;
        var crowd = LookScenes.crowd20;
        long crowdStart = crowd == null ? 0 : System.nanoTime();
        for (var t : tracks) {
            Entity owner = level.getEntity(t.owner);
            Vec3 a = t.a, dir = t.b.subtract(a);
            boolean seal = t.phase.equals("tell") || t.phase.equals("fizzle");
            if (t.phase.equals("aura")) {
                if (owner == null) continue;
                a = owner.getPosition(partial);
                Vec3 look = owner.getLookAngle();
                dir = new Vec3(look.x, 0, look.z).lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : new Vec3(look.x, 0, look.z);
            }
            if (t.phase.equals("linger_orbit") || t.phase.equals("linger_dagger")) {
                Entity foe = level.getEntity((int) t.size);
                if (foe != null) a = foe.getPosition(partial).add(0, foe.getBbHeight() / 2, 0);
                else if (t.phase.equals("linger_dagger")) continue;
            }
            boolean attachedForm = t.phase.equals("form") || t.phase.equals("powerup_form");
            if (attachedForm || seal) {
                if (owner == null) continue;
                Vec3 feet = owner.getPosition(partial);
                if (attachedForm) {
                    if (owner == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
                    a = feet;
                    if (!t.attachment.visibleThisFrame()) continue;
                } else {
                    a = feet.add(0, owner.getEyeHeight() - 0.18, 0).add(owner.getLookAngle().scale(0.7));
                    dir = owner.getLookAngle();
                }
            }
            double distance = a.distanceTo(camera);
            boolean mine = mc.player != null && t.owner == mc.player.getId();
            if (!FxBudget.inRange(distance) || (++shapes > FxBudget.SHAPES && !mine)) continue;
            if (crowd != null) crowdShapesDrawn++;
            canvas.light(light(level, a)).paint(t.attachment == null ? StyleFx.paint(t.owner) : null);
            double age = Math.max(0, level.getGameTime() - t.start + partial),
                    progress = Math.min(1, age / t.duration);
            if (t.attachment != null) {
                long f0 = System.nanoTime();
                t.attachment.draw(canvas, age);
                frameForm += System.nanoTime() - f0;
                formDraws++;
                canvas.pose(pose.last());
                continue;
            }
            if (t.phase.equals("powerup_chain") || t.phase.equals("powerup_dive")) {
                if (t.phase.equals("powerup_chain"))
                    com.arcaneguilds.magic.client.fx.Step38Shapes.arc(canvas, a, t.b, camera, age, low());
                else com.arcaneguilds.magic.client.fx.Step38Shapes.dive(canvas, a, t.b, camera, age, low());
                continue;
            }
            if (t.phase.equals("memory")) {
                // Evan (Dec 13): the spell Memory Copy holds floats over the hand, its school's seal on a glowing
                // orb. In your own first person the HUD names it instead (SpellHud).
                if (owner == null || ownFirstPerson(owner)) continue;
                Vec3 look = owner.getLookAngle();
                Vec3 flat = new Vec3(look.x, 0, look.z).lengthSqr() < 1e-4 ? new Vec3(0, 0, 1)
                        : new Vec3(look.x, 0, look.z).normalize();
                Vec3 right = flat.cross(new Vec3(0, 1, 0));
                Vec3 hand = owner.getPosition(partial).add(0, owner.getBbHeight() * .62 + .45 + .05 * Math.sin(age * .2), 0)
                        .add(flat.scale(.35)).add(right.scale(.4)).subtract(camera);
                int rgb = MagicFx.tint(t.move, (long) age, t.owner);
                STRUGGLE_POSE.origin(hand.x, hand.y, hand.z).scale(.11 + .015 * Math.sin(age * .3));
                MeshFx.glow(STRUGGLE_SPHERE, STRUGGLE_POSE, Materials.argb(.8f, rgb), canvas.glow());
                set(N, flat);
                set(UPV, new Vec3(0, 1, 0));
                StyleFx.seal(canvas, t.owner, t.move, hand.x, hand.y, hand.z, N, UPV, HAND_SEAL * .45, age, 0, Seals.Mode.CAST);
                continue;
            }
            if (t.phase.equals("tether")) {
                // Evan (Dec 12): God Slayer Heal's wind-up links the healer to the ally it will heal.
                Entity patient = level.getEntity((int) t.size);
                if (owner == null || patient == null) continue;
                Vec3 from = owner.getPosition(partial).add(0, owner.getBbHeight() * .62, 0).subtract(camera);
                Vec3 to = patient.getPosition(partial).add(0, patient.getBbHeight() * .55, 0).subtract(camera);
                Integer ring = t.move.fx().ringTint();
                int glow = ring == null ? MagicFx.tint(t.move, (long) age, t.owner) : ring;
                double grow = Math.min(1, age / 6), w = (.05 + .015 * Math.sin(age * .6)) * grow;
                Trails.layeredBeam(from.x, from.y, from.z, to.x, to.y, to.z, w, Materials.lighten(glow, .55f), glow,
                        true, (long) (age / 4), 8, canvas.glow());
                continue;
            }
            if (t.phase.startsWith("linger_")) {
                LingerFx.draw(canvas, t.phase, t.move, a.subtract(camera), dir, age, t.duration - age,
                        level.getGameTime() + partial, t.size);
                continue;
            }
            if (t.phase.equals("struggle")) {
                Vec3 mid = a.subtract(camera);
                double r = 0.25 + 0.04 * Math.sin(age * 1.4);
                STRUGGLE_POSE.origin(mid.x, mid.y, mid.z).scale(r);
                int rgb = MagicFx.tint(t.move, (long) (t.start + age), t.owner);
                MeshFx.glow(STRUGGLE_SPHERE, STRUGGLE_POSE, Materials.argb(0.75f, rgb), canvas.glow());
                Impacts.ring(mid.x, mid.y, mid.z, 0.55 + 0.1 * Math.sin(age), 0.18, rgb, 0.8f, canvas.glow());
                if (owner != null && !ownFirstPerson(owner)) {
                    Vec3 aim = owner.getLookAngle();
                    Vec3 hPos = owner.getPosition(partial).add(0, owner.getEyeHeight() - 0.18, 0)
                            .add(aim.scale(0.65)).subtract(camera);
                    set(N, aim);
                    set(UPV, new Vec3(0, 1, 0));
                    StyleFx.seal(canvas, t.owner, t.move, hPos.x, hPos.y, hPos.z, N, UPV, HAND_SEAL * 1.15, age + 5, 0, Seals.Mode.CAST);
                }
                continue;
            }
            if (seal) {
                drawSeals(canvas, t, owner, a, dir, camera, age);
                if (t.phase.equals("fizzle")) continue;
            }
            var preset = FxPresets.get(t.move);
            boolean ownFp = ownFirstPerson(owner);
            if (ownFp && t.phase.equals("strike") && a.distanceToSqr(camera) < 1.0) {
                // Your own spell leaves from your hand, not from inside your eye, so its first frames don't
                // fill the screen (Evan, Dec 10). Other players see it leave the eye as before.
                Vec3 look = owner.getLookAngle();
                Vec3 right = look.cross(new Vec3(0, 1, 0));
                right = right.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : right.normalize();
                if (owner instanceof net.minecraft.world.entity.player.Player pl
                        && pl.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT) right = right.scale(-1);
                Vec3 end = a.add(dir);
                a = a.add(look.scale(0.55)).add(right.scale(0.22)).add(0, -0.22, 0);
                dir = end.subtract(a);
            }
            var mesh = basis(
                    canvas,
                    a.subtract(camera),
                    preset.strikeOriginZ && t.phase.equals("strike") ? new Vec3(0, 0, 1) : dir,
                    t.move);
            if (t.phase.equals("tell") && "arcaneguilds:ice_shield".equals(preset.id)
                    && owner instanceof net.minecraft.world.entity.player.Player player) {
                var surface = IceGuard.aim(player, IceGuard.size(age));
                if (surface == null) continue;
                mesh = basis(canvas, surface.center().subtract(camera), surface.normal(), t.move);
                drawGuard(mesh, surface.radius(), true);
                continue;
            }
            // Reflection and X Formation: the same wall outline as the ice (narrow, then wide when
            // held), drawn under the hand crescent tell.
            if (t.phase.equals("tell")
                    && ("arcaneguilds:dark_ecriture_reflection".equals(preset.id) || "arcaneguilds:x_formation".equals(preset.id))
                    && owner instanceof net.minecraft.world.entity.player.Player player) {
                var surface = IceGuard.aim(player, IceGuard.size(age));
                if (surface != null)
                    drawGuard(basis(canvas, surface.center().subtract(camera), surface.normal(), t.move),
                            surface.radius(), true);
            }
            if (t.phase.equals("tell")
                    && groundWall(preset.id)
                    && owner instanceof net.minecraft.world.entity.player.Player player) {
                var surface = IceGuard.aim(player, IceGuard.size(age), true);
                if (surface == null) continue;
                Vec3 base = surface.center().add(0, -IceGuard.HEIGHT, 0);
                mesh = basis(canvas, base.subtract(camera), surface.normal(), t.move);
                KitShapes.wallFootprint(canvas, frame(mesh, 0, 0, 0),
                        surface.radius(), Math.min(1, age / Math.max(1, t.duration)),
                        groundWallTint(preset.id));
                continue;
            }
            if (t.phase.equals("tell") && preset.aimTellAtB) {
                mesh = basis(canvas, t.b.subtract(camera), new Vec3(0, 0, 1), t.move);
            } else if (ownFp && t.phase.equals("tell")) {
                // The hand tell shape sits a block in front of the eye; in your own first person the small hand
                // seal stands in for it. Aim previews (walls, shields, target tells) above still draw.
                continue;
            }
            draw(mesh, t, progress, dir.length());
        }
        canvas.paint(null);
        long crowdShapesDone = crowd == null ? 0 : System.nanoTime();
        // Evan (Dec 13-14): every Slayer power-up's flames are the Roars' pixel puffs, drawn in the world round the mage.
        double puffAge = level.getGameTime() + partial;
        eachPowerUp((attachment, owner) -> {
            var entity = level.getEntity(owner);
            if (entity == null || entity.isInvisible()) return;
            Vec3 feet = entity.getPosition(partial).subtract(camera);
            if (com.arcaneguilds.magic.client.fx.DragonForms.is(attachment.preset)) {
                double since = puffAge - attachment.eruptAt;
                if (ownFirstPerson(entity))
                    com.arcaneguilds.magic.client.fx.DragonForms.ownView(canvas, feet.x, feet.y, feet.z, entity.getViewYRot(partial),
                            attachment.preset, attachment.move.school(), puffAge, since, low());
                else if (attachment.visibleThisFrame() && FxBudget.inRange(feet.length()))
                    com.arcaneguilds.magic.client.fx.DragonForms.draw(canvas, attachment.root.pose(), attachment.limbs, attachment.preset,
                            attachment.move.school(), puffAge, since, attachment.windX, attachment.windZ, low());
                return;
            }
            int tint = attachment.move.fx().resolvedTint(level.getGameTime(), MagicFx.school(attachment.move).primary);
            com.arcaneguilds.magic.client.fx.Step38Shapes.puffs(canvas, attachment.preset, attachment.move.school(),
                    tint, feet.x, feet.y, feet.z, puffAge, low());
        });
        // Evan (Dec 22): a transformation brings its creature's element with it, drawn in the world round the body.
        for (var t : tracks) {
            if (!t.phase.equals("form") || t.attachment == null || !t.attachment.visibleThisFrame()) continue;
            Entity owner = level.getEntity(t.owner);
            if (owner == null || owner.isInvisible() || ownFirstPerson(owner)) continue;
            Vec3 feet = owner.getPosition(partial);
            if (!FxBudget.inRange(feet.distanceTo(camera))) continue;
            float yaw = owner instanceof net.minecraft.world.entity.LivingEntity living
                    ? net.minecraft.util.Mth.lerp(partial, living.yBodyRotO, living.yBodyRot) : owner.getYRot();
            double moving = Math.min(1, Math.hypot(owner.getX() - owner.xo, owner.getZ() - owner.zo) / .22);
            String look = t.attachment.preset;
            canvas.light(light(level, feet.add(0, .5, 0)));
            com.arcaneguilds.magic.client.fx.FormAura.draw(canvas,
                    frame(basis(canvas, feet.subtract(camera), Vec3.directionFromRotation(0, yaw), t.move), 0, 0, 0), look,
                    level.getGameTime() - t.start + partial, moving, partialForm(look), low());
        }
        SlayerLimbs.render(canvas, partial, low());
        EatFx.render(canvas, camera, partial, low());
        ReactionFx.render(canvas, camera, partial, low());
        TravelFx.render(canvas, camera, partial);
        CrateFx.render(canvas, camera, partial);
        PetFx.render(canvas, camera, partial);
        RelicFx.render(canvas, camera, partial);
        CurseFx.render(canvas, camera, partial);
        EntranceFx.render(canvas, camera, partial);
        ShowPieceFx.render(canvas, camera, partial);
        BossFightFx.render(canvas, camera, partial);
        for (var entry : PlayerFormLayer.visibleExceedPoses()) {
            Entity owner = level.getEntity(entry.getKey());
            if (owner == null || owner.isInvisible() || ownFirstPerson(owner)) continue;
            Vec3 feet = owner.getPosition(partial);
            if (!FxBudget.inRange(feet.distanceTo(camera))) continue;
            canvas.light(light(level, feet.add(0, 1.2, 0)));
            entry.getValue().draw(canvas, level.getGameTime() + partial, canvas.light());
            ExceedClient.shown(owner, entry.getValue());
            canvas.pose(pose.last());
        }
        TeacherFx.render(canvas, camera, partial);
        BossFx.render(canvas, camera, partial);  // E3.7
        JourneyHud.render(canvas, camera, partial);  // E3.8
        ImpactFx.render(canvas, camera, partial);
        CastFx.render(canvas, camera, partial);
        MagicFx.render(canvas, camera, partial);
        if (LookBench.active()) {
            canvas.light(light(level, LookBench.origin().add(0, 1, 0)));
            if (LookBench.scene() != null) LookScenes.draw(canvas, LookBench.scene(), LookBench.origin().subtract(camera), LookBench.age());
            else preview(canvas, camera);
            LookBench.rendered();
        }
        long crowdBuilt = crowd == null ? 0 : System.nanoTime();
        SpiritFx.flush();
        canvas.end();
        PowerUpAura.render(pose, camera, partial);
        StarlightAura.render(pose);  // the Keepers' Starlight auras, queued by HostFx
        ExceedClient.renderNames(pose, camera, partial);
        PetFx.names(pose, camera, partial);
        RelicFx.names(pose, camera, partial);
        WayfarerFx.render(pose, camera, partial);
        CastFx.renderCallouts(pose, camera, partial);
        if (crowd != null) crowd.rendered(crowdShapesDrawn, crowdShapesDone - crowdStart, crowdBuilt - crowdShapesDone,
                System.nanoTime() - crowdBuilt);
    }

    static final double HAND_SEAL = .6, GROUND_SEAL = 1.3;
    private static final double[] N = new double[3], UPV = new double[3];

    /** Bench width of the grounded walls: the held (wide) Ice-Make: Shield size. */
    static double rockHalfWidth() {
        return IceGuard.WIDE;
    }

    static void set(double[] out, Vec3 v) {
        out[0] = v.x;
        out[1] = v.y;
        out[2] = v.z;
    }

    /**
     * Evan (Dec 10): "the casting circles cover too much of the screen". The world hand seal sits 0.85 blocks in
     * front of the eye, so in your own first person it filled most of the view. There the small seal by your hand
     * ({@link #hands}) is all you see; everyone else still sees the full circle in front of you.
     */
    static boolean ownFirstPerson(Entity owner) {
        var mc = Minecraft.getInstance();
        return owner != null && owner == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    private static void drawSeals(FxCanvas canvas, Track t, Entity owner, Vec3 hand, Vec3 dir, Vec3 camera, double age) {
        Seals.Mode mode = t.phase.equals("fizzle") ? Seals.Mode.FIZZLE : Seals.Mode.CAST;
        Vec3 aim = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
        if (!ownFirstPerson(owner)) {
            Vec3 c = hand.add(aim.scale(0.15)).subtract(camera);
            set(N, aim);
            set(UPV, new Vec3(0, 1, 0));
            StyleFx.seal(canvas, t.owner, t.move, c.x, c.y, c.z, N, UPV, HAND_SEAL, age, t.phase.equals("tell") ? t.duration : 0, mode);
        }
        var preset = FxPresets.get(t.move);
        if (mode == Seals.Mode.FIZZLE || (!preset.groundSeal && !preset.targetGroundSeal)) return;
        Vec3 ground = preset.targetGroundSeal ? t.b : owner.position();
        Vec3 g = ground.add(0, .04, 0).subtract(camera);
        set(N, new Vec3(0, 1, 0));
        set(UPV, new Vec3(aim.x, 0, aim.z).lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : new Vec3(aim.x, 0, aim.z).normalize());
        StyleFx.seal(canvas, t.owner, t.move, g.x, g.y, g.z, N, UPV, GROUND_SEAL, age, t.phase.equals("tell") ? t.duration : 0, mode);
    }

    private static void preview(FxCanvas canvas, Vec3 camera) {
        MoveDef move = LookBench.move();
        if (move == null) return;
        var preset = FxPresets.get(move);
        int age = LookBench.age();
        Vec3 forward = new Vec3(0, 0, 1);
        Vec3 feet = LookBench.origin();
        Vec3 eye = feet.add(0, 1.62, 0);
        int tellTicks = move.windupTicks();
        boolean tell = age < tellTicks;
        String phase = tell ? "tell" : "strike";
        int elapsed = tell ? age : age - tellTicks;
        int duration = tell ? tellTicks : BenchTimeline.duration(move);
        if (elapsed > duration || (elapsed == duration && !preset.showLinger)) return;
        Vec3 origin = tell ? eye.add(0, -.18, .7) : eye;
        if (tell) {
            SchoolFx school = MagicFx.school(move);
            set(N, new Vec3(0, 0, 1));
            set(UPV, new Vec3(0, 1, 0));
            Vec3 c = eye.add(0, -.18, .85).subtract(camera);
            Seals.draw(MagicFx.seal(move), c.x, c.y, c.z, N, UPV, HAND_SEAL, elapsed, 0, Seals.Mode.CAST, canvas.seal(), canvas.sealGlow());
            if (preset.groundSeal || preset.targetGroundSeal) {
                Vec3 g = (preset.targetGroundSeal ? feet.add(0, 0, 3) : feet).add(0, .04, 0).subtract(camera);
                set(N, new Vec3(0, 1, 0));
                set(UPV, new Vec3(0, 0, 1));
                Seals.draw(MagicFx.seal(move), g.x, g.y, g.z, N, UPV, GROUND_SEAL, elapsed, 0, Seals.Mode.CAST, canvas.seal(), canvas.sealGlow());
            }
        }
        double range = preset.benchRange > 0 ? preset.benchRange : move.range();
        if ("arcaneguilds:ice_shield".equals(preset.id)) {
            var mesh = basis(canvas, feet.add(0, IceGuard.LIFT, IceGuard.REACH).subtract(camera), forward, move);
            if (tell) drawGuard(mesh, IceGuard.halfWidth(IceGuard.size(age)), true);
            else {
                Vec3 o = mesh.origin();
                set(HR, mesh.right());
                set(HU, mesh.up());
                set(HF, mesh.forward());
                HeroShapes.iceWall(canvas, o.x, o.y, o.z, HR, HU, HF, IceGuard.WIDE, IceGuard.HEIGHT, elapsed,
                        elapsed > duration / 2 ? 1 : 0, canvas.light());
            }
            return;
        }
        if (tell && groundWall(preset.id)) {
            var mesh = basis(canvas, feet.add(0, 0, com.arcaneguilds.magic.Casting.ROCK_REACH).subtract(camera), forward, move);
            KitShapes.wallFootprint(canvas, frame(mesh, 0, 0, 0), IceGuard.halfWidth(IceGuard.size(age)),
                    Math.min(1, (elapsed + 1.0) / Math.max(1, duration)),
                    groundWallTint(preset.id));
            return;
        }
        if (tell && "arcaneguilds:sacred_song".equals(preset.id)) {
            com.arcaneguilds.magic.client.fx.Step14Shapes.sacredSong(canvas,
                    frame(basis(canvas, feet.add(0, 0, 7).subtract(camera), forward, move), 0, 0, 0),
                    4.0, true, elapsed / (double) Math.max(1, duration), elapsed, canvas.light());
            return;
        }
        if (tell && "arcaneguilds:grand_chariot".equals(preset.id)) {
            com.arcaneguilds.magic.client.fx.Step14Shapes.grandChariot(canvas,
                    frame(basis(canvas, feet.add(0, 0, 7).subtract(camera), forward, move), 0, 0, 0),
                    4.5, elapsed, 99, canvas.light());
            return;
        }
        if (tell && "arcaneguilds:ground_shattering_wave".equals(preset.id)) {
            com.arcaneguilds.magic.client.fx.Step14Shapes.groundWave(canvas,
                    frame(basis(canvas, feet.add(0, 0, 3).subtract(camera), forward, move), 0, 0, 0),
                    true, elapsed / (double) Math.max(1, duration), elapsed, duration, canvas.light());
            return;
        }
        if (!tell && "arcaneguilds:soul_extinctor".equals(preset.id)) {
            Vec3 end = eye.add(0, 0, range).subtract(camera);
            HeroShapes.dome(canvas, end.x, end.y, end.z, 2.6, elapsed, canvas.light());
        }
        if (!tell && ("arcaneguilds:satan_soul".equals(preset.id)
                || "arcaneguilds:beast_arm".equals(preset.id)
                || "arcaneguilds:beast_takeover".equals(preset.id)
                || "arcaneguilds:beast_arm_iron_bull".equals(preset.id)
                || "arcaneguilds:animal_soul_takeover".equals(preset.id)
                || "arcaneguilds:demon_takeover".equals(preset.id)
                || "arcaneguilds:lizardman".equals(preset.id)
                || "arcaneguilds:beast_soul_lizardman".equals(preset.id))) {
            form(basis(canvas, feet.subtract(camera), forward, move), move, false);
            if (preset.bench == null) return;
        }
        if (!tell && preset.bench != null) {
            boolean big = swell(basis(canvas, (area(move) ? feet.add(0, 0, Math.min(7, move.range())) : eye).subtract(camera), forward, move), move, elapsed / (double) Math.max(1, duration), false);
            boolean drawn = preset.bench.draw(canvas, camera, move, feet, eye, elapsed, duration, P1, P2);
            if (drawn) blaze(basis(canvas, (area(move) ? feet.add(0, .3, move.behavior().type().endsWith(":rain") ? Math.min(7, move.range()) : 0) : eye.add(0, -.2, 0)).subtract(camera), forward, move),
                    move, Math.clamp(move.range(), 2.5, 7), Math.max(2, move.radius()), elapsed / (double) Math.max(1, duration), elapsed, false);
            if (big) Swell.end();
            if (drawn) return;
        }
        if (preset.targetGroundSeal) origin = feet.add(0, .04, 3);
        if (!tell && "arcaneguilds:blumenblatt".equals(preset.id)) {
            origin = eye.add(0, -.45, 3);
            range = 2.2;
        }
        if ("arcaneguilds:storm_shred".equals(preset.id) && !tell) {
            if (elapsed == 10) return;
            if (elapsed >= 11) elapsed -= 11;
            duration = 10;
        }
        if (!tell && ("arcaneguilds:tornado_shot".equals(preset.id) || "arcaneguilds:homing_shot".equals(preset.id))) {
            boolean tornado = "arcaneguilds:tornado_shot".equals(preset.id);
            int flight = tornado ? com.arcaneguilds.magic.SpellGeometry.TORNADO_TICKS
                    : com.arcaneguilds.magic.SpellGeometry.HOMING_TICKS;
            for (int step = Math.max(1, elapsed - 2); step <= Math.min(flight, elapsed + 1); step++) {
                double a = (step - 1.0) / flight, b = step / (double) flight;
                Vec3 start = eye.add(0, 0, range * a), end = eye.add(0, 0, range * b);
                if (!tornado) {
                    start = eye.add(-.9 * Math.sin(a * Math.PI), -.6 * a, 10 * a);
                    end = eye.add(-.9 * Math.sin(b * Math.PI), -.6 * b, 10 * b);
                }
                Vec3 delta = end.subtract(start);
                var track = new Track(move, phase, 0, 0, start, end, 4, 1, 0);
                draw(basis(canvas, start.subtract(camera), delta, move), track, (elapsed - step + 1) / 4.0, delta.length());
            }
            return;
        }
        int spread = !tell && "arcaneguilds:purple_rain".equals(preset.id) ? 2 : 0;
        for (int i = -spread; i <= spread; i++) {
            Vec3 direction = forward.yRot(i * .105f);
            var track = new Track(move, phase, 0, 0, origin, origin.add(direction), duration, 1, 0);
            draw(basis(canvas, origin.subtract(camera), direction, move), track, elapsed / (double) duration, range);
        }
    }

    public static void hands(InteractionHand hand, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffer) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || hand != InteractionHand.MAIN_HAND) return;
        FxCanvas canvas = null;
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(true);
        for (var t : tracks)
            if (t.owner == mc.player.getId() && (t.phase.equals("tell") || t.phase.equals("fizzle"))) {
                if (canvas == null)
                    canvas = FxCanvas.begin(pose.last()).light(light(mc.player.level(), mc.player.getEyePosition()));
                // Small and low by the casting hand, so the spell itself stays in view (Evan, Dec 10).
                double side = mc.player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? FP_SEAL_SIDE : -FP_SEAL_SIDE;
                FP_N[0] = 0;
                FP_N[1] = 0;
                FP_N[2] = 1;
                double smoothAge = Math.max(0, now - t.start + partial);
                int wu = t.phase.equals("tell") ? t.duration : 0;
                StyleFx.seal(canvas, t.owner, t.move, side, FP_SEAL_Y, -.62, FP_N, FP_UP, FP_SEAL, smoothAge, wu,
                        t.phase.equals("fizzle") ? Seals.Mode.FIZZLE : Seals.Mode.CAST);
            }
        if (canvas != null) canvas.end();
    }

    /** First-person hand seal: radius and screen position (was .16 at .26/-.2, which crowded the crosshair). */
    static final double FP_SEAL = .09, FP_SEAL_SIDE = .3, FP_SEAL_Y = -.25;
    private static final double[] FP_N = new double[3], FP_UP = {0, 1, 0};
    private static final double[] HR = new double[3], HU = new double[3], HF = new double[3];
    private static final Map<Integer, Integer> guardHits = new HashMap<>();

    static Map<Integer, Integer> guardHits() {
        return guardHits;
    }

    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    private static Vec3 drawCamera = Vec3.ZERO;

    /** Walls that stand on the floor and show a footprint while they wind up (step 2.15: Wool Wall too). */
    static boolean groundWall(String presetId) {
        return "arcaneguilds:iron_rock_wall".equals(presetId) || "arcaneguilds:solid_script_guard".equals(presetId)
                || "arcaneguilds:wool_wall".equals(presetId);
    }

    static int groundWallTint(String presetId) {
        return switch (presetId) {
            case "arcaneguilds:iron_rock_wall" -> 0xFFC861;
            case "arcaneguilds:wool_wall" -> 0xF8B6CF;
            default -> 0x5DADE2;
        };
    }

    static void vec(Vec3 v, double[] out) {
        out[0] = v.x;
        out[1] = v.y;
        out[2] = v.z;
    }

    private static final double[] P1 = new double[3], P2 = new double[3], P3 = new double[3];

    static MoveShapes.Frame frame(Mesh m, double x, double y, double z) {
        Vec3 o = m.at(x, y, z);
        set(HR, m.right());
        set(HU, m.up());
        set(HF, m.forward());
        return FR.set(o.x, o.y, o.z, HR, HU, HF);
    }

    static MoveShapes.Frame frameRaw(double ox, double oy, double oz, double[] r, double[] u, double[] f) {
        return FR.set(ox, oy, oz, r, u, f);
    }

    private static double formAge() {
        var mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime() % 100000;
    }

    static void form(Mesh m, MoveDef move, boolean first) {
        var out = m.canvas();
        int light = out.light();
        double age = formAge();
        String preset = FxPresets.presetId(move);
        // Full transformations with their own whole-body look (Evan, Dec 11), where no player model was captured.
        String look = move.behavior().text("look", "");
        // Step 3.9c: every soul's own body (Evan, Dec 14); a partial form wears the head and arm only.
        if (look.startsWith("soul_")) {
            String soul = "arcaneguilds:" + look;
            var fr = frame(m, 0, 0, 0);
            if (first) {
                fr.at(0, -.08, -.28, P1);
                fr.at(0, 0, .1, P2);
                set(P3, m.up());
            } else {
                com.arcaneguilds.magic.client.fx.SoulShapes.head(out, fr, null, soul, age, light);
                if (!com.arcaneguilds.magic.client.fx.SoulShapes.partial(soul))
                    com.arcaneguilds.magic.client.fx.SoulShapes.body(out, fr, soul, age, false, light);
                fr = frame(m, 0, 0, 0);
                fr.at(.38, 1.22, .02, P1);
                fr.at(.41, .8, .14, P2);
                set(P3, m.forward());
            }
            com.arcaneguilds.magic.client.fx.SoulShapes.arm(out, P1, P2, P3, soul, age, light);
            return;
        }
        if (look.equals("satan_soul_full") || look.equals("harpy")
                || look.equals("dark_ecriture_darkness") || look.equals("astral_body")) {
            var fr = frame(m, 0, 0, 0);
            boolean harpy = look.equals("harpy");
            if (first) {
                fr.at(0, -.08, -.28, P1);
                fr.at(0, 0, .1, P2);
                set(P3, m.up());
            } else {
                if (harpy) com.arcaneguilds.magic.client.fx.FullFormShapes.harpy(out, fr, null, age, false, light);
                else if (look.equals("dark_ecriture_darkness"))
                    com.arcaneguilds.magic.client.fx.FullFormShapes.darkness(out, fr, null, age, false, light);
                else if (look.equals("astral_body"))
                    com.arcaneguilds.magic.client.fx.FullFormShapes.astralBody(out, fr, null, age, false, light);
                else com.arcaneguilds.magic.client.fx.FullFormShapes.satanSoulFull(out, fr, null, age, false, light);
                fr = frame(m, 0, 0, 0);
                fr.at(.38, 1.22, .02, P1);
                fr.at(.41, .8, .14, P2);
                set(P3, m.forward());
            }
            if (harpy) com.arcaneguilds.magic.client.fx.FullFormShapes.harpyArm(out, P1, P2, P3, age, light);
            else if (look.equals("dark_ecriture_darkness"))
                com.arcaneguilds.magic.client.fx.FullFormShapes.darknessArm(out, P1, P2, P3, age, light);
            else if (look.equals("astral_body"))
                com.arcaneguilds.magic.client.fx.FullFormShapes.astralBodyArm(out, P1, P2, P3, age, light);
            else if (first) MoveShapes.demonClaw(out, fr, age, light);
            return;
        }
        if ("arcaneguilds:animal_soul_cat".equals(preset)) {
            var fr = frame(m, 0, 0, 0);
            if (first) {
                fr.at(0, -.08, -.28, P1);
                fr.at(0, 0, .1, P2);
                set(P3, m.up());
                com.arcaneguilds.magic.client.fx.Step14Shapes.catArm(out, P1, P2, P3, age, light);
            } else {
                com.arcaneguilds.magic.client.fx.Step14Shapes.catBody(out, fr, age, light);
                fr.at(.38, 1.22, .02, P1);
                fr.at(.41, .8, .14, P2);
                set(P3, m.forward());
                com.arcaneguilds.magic.client.fx.Step14Shapes.catArm(out, P1, P2, P3, age, light);
            }
            return;
        }
        if ("arcaneguilds:animal_soul_penguin".equals(preset)) {
            if (!first) com.arcaneguilds.magic.client.fx.Step14Shapes.penguinBody(out, frame(m, 0, 0, 0), age, light);
            return;
        }
        if ("arcaneguilds:lizardman".equals(preset) || "arcaneguilds:beast_soul_lizardman".equals(preset)) {
            var fr = frame(m, 0, 0, 0);
            if (first) {
                fr.at(0, -.08, -.28, P1);
                fr.at(0, 0, .1, P2);
                set(P3, m.up());
                KitShapes.lizardArm(out, P1, P2, P3, age, light);
            } else {
                KitShapes.lizardBody(out, fr, age, light);
                fr.at(.38, 1.22, .02, P1);
                fr.at(.41, .8, .14, P2);
                set(P3, m.forward());
                KitShapes.lizardArm(out, P1, P2, P3, age, light);
            }
            return;
        }
        if ("arcaneguilds:beast_arm".equals(preset)
                || "arcaneguilds:beast_takeover".equals(preset)
                || "arcaneguilds:beast_arm_iron_bull".equals(preset)
                || "arcaneguilds:animal_soul_takeover".equals(preset)
                || "arcaneguilds:demon_takeover".equals(preset)) {
            var fr = frame(m, 0, 0, 0);
            if (first) {
                fr.at(0, -.08, -.28, P1);
                fr.at(0, 0, .1, P2);
                set(P3, m.up());
            } else {
                fr.at(.38, 1.22, .02, P1);
                fr.at(.41, .8, .14, P2);
                set(P3, m.forward());
            }
            MoveShapes.ironGauntlet(out, P1, P2, P3, age, light);
            return;
        }
        if (first) {
            MoveShapes.demonClaw(out, frame(m, 0, 0, 0), age, light);
            return;
        }
        MoveShapes.satanSoul(out, frame(m, 0, 0, 0), age, light);
    }

    static void drawGuard(Mesh m, double r, boolean tell) {
        double h = IceGuard.HEIGHT;
        m.quad(m.at(-r, -h, 0), m.at(r, -h, 0), m.at(r, h, 0), m.at(-r, h, 0), tell ? 0x5076bedb : 0xcc9ae8f7);
        int edge = 0xb0bff1ff;
        double e = .05;
        m.quad(m.at(-r, h - e, .01), m.at(r, h - e, .01), m.at(r, h, .01), m.at(-r, h, .01), edge);
        m.quad(m.at(-r, -h, .01), m.at(r, -h, .01), m.at(r, -h + e, .01), m.at(-r, -h + e, .01), edge);
        m.quad(m.at(-r, -h, .01), m.at(-r + e, -h, .01), m.at(-r + e, h, .01), m.at(-r, h, .01), edge);
        m.quad(m.at(r - e, -h, .01), m.at(r, -h, .01), m.at(r, h, .01), m.at(r - e, h, .01), edge);
    }

    /** Slayer attacks are drawn big (see {@link Swell}); their guards, heals and dodges keep their size. */
    private static boolean swell(Mesh m, MoveDef move, double u, boolean own) {
        if (!SlayerLimbs.slayer(move) || move.fx().preset().contains("dodge_")) return false;
        String type = move.behavior().type();
        type = type.substring(type.indexOf(':') + 1);
        if (type.equals("aura") || type.equals("shield") || type.equals("blink")) return false;
        boolean area = area(move);
        Vec3 o = m.origin(), f = m.forward();
        double grow = area ? Swell.AREA : type.equals("cone") ? Swell.CONE : Swell.LINE;
        Swell.begin(o.x, o.y, o.z, f.x, f.y, f.z, area, grow, u, own);
        return true;
    }

    /** What goes round every attack of a Fire Dragon Slayer: see {@link com.arcaneguilds.magic.client.fx.DragonBlaze}. */
    private static void blaze(Mesh m, MoveDef move, double len, double size, double u, double age, boolean own) {
        if (!move.school().equals("arcaneguilds:fire_dragon_slayer") || move.damage() <= 0 || move.fx().preset().contains("dodge_")) return;
        com.arcaneguilds.magic.client.fx.DragonBlaze.draw(m.canvas(), frame(m, 0, 0, 0), move.id(), len, area(move) ? Math.max(2, size) : 0, u, age, low(), own);
    }

    private static boolean own(Track t) {
        var level = Minecraft.getInstance().level;
        return level != null && ownFirstPerson(level.getEntity(t.owner));
    }

    private static boolean area(MoveDef move) {
        String type = move.behavior().type();
        return type.endsWith("burst") || type.endsWith(":rain") || type.equals("rain");
    }

    private static void draw(Mesh m, Track t, double u, double len) {
        boolean tell = t.phase.equals("tell");
        double z = tell ? 0 : len * u;
        if (t.phase.equals("aura") && CastWorn.dresses(t.move.id())) return;    // worn on the body instead
        if (ConjureFx.draw(m, t, u, len, tell, drawCamera, u * t.duration) && !ConjureFx.also(t.move.id())) return;
        boolean big = !tell && swell(m, t.move, u, own(t));
        FxPresets.get(t.move).world.draw(m, t, t.move, u, len, tell, low(), z, drawCamera, P1, P2, HR, HU, HF);
        if (!tell) blaze(m, t.move, len, t.size(), u, u * t.duration, own(t));
        if (big) Swell.end();
    }
}
