package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.IceGuard;
import com.arcaneguilds.magic.SpellGeometry;
import com.arcaneguilds.magic.client.LedgerEffects.Mesh;
import com.arcaneguilds.magic.client.LedgerEffects.Track;
import com.arcaneguilds.magic.client.fx.Decals.Mark;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.HeroShapes;
import com.arcaneguilds.magic.client.fx.KitShapes;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.Poses.Pose;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.client.fx.Step14Shapes;
import com.arcaneguilds.magic.client.fx.Step21Shapes;
import com.arcaneguilds.magic.client.fx.Step215Shapes;
import com.arcaneguilds.magic.client.fx.Step312bShapes;
import com.arcaneguilds.magic.client.fx.Step33Shapes;
import com.arcaneguilds.magic.client.fx.Step36Shapes;
import com.arcaneguilds.magic.kit.MoveDef;

import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Registry of named client FX presets ({@code arcaneguilds:<name>}). Every preset accepts the
 * move's JSON {@code tint}, {@code ring_tint}, {@code seal} and {@code radius} so new moves can
 * reuse an existing visual cleanly.
 */
final class FxPresets {
    private FxPresets() {}

    @FunctionalInterface
    interface WorldDrawer {
        void draw(Mesh m, Track t, MoveDef def, double u, double len, boolean tell, boolean lowFx, double z,
                  Vec3 drawCamera, double[] p1, double[] p2, double[] hr, double[] hu, double[] hf);
    }

    @FunctionalInterface
    interface BenchDrawer {
        boolean draw(FxCanvas canvas, Vec3 camera, MoveDef def, Vec3 feet, Vec3 eye, int elapsed, int duration,
                     double[] p1, double[] p2);
    }

    static final class Preset {
        final String id;
        final Material material;
        final Mark mark;
        final Pose pose;
        boolean groundSeal;
        boolean projectileTrail;
        boolean strikeOriginZ;
        boolean aimTellAtB;
        boolean targetGroundSeal;
        boolean showLinger;
        double benchRange = -1;
        int benchDuration = 10;
        int benchImpactOffset = -1;
        WorldDrawer world = (m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {};
        BenchDrawer bench;

        Preset(String id, Material material, Mark mark, Pose pose) {
            this.id = id;
            this.material = material;
            this.mark = mark;
            this.pose = pose;
        }

        Preset groundSeal() { this.groundSeal = true; return this; }
        Preset projectileTrail() { this.projectileTrail = true; return this; }
        Preset strikeOriginZ() { this.strikeOriginZ = true; return this; }
        Preset aimTellAtB() { this.aimTellAtB = true; return this; }
        Preset targetGroundSeal() { this.targetGroundSeal = true; return this; }
        Preset benchRange(double r) { this.benchRange = r; return this; }
        Preset duration(int d) { this.benchDuration = d; return this; }
        Preset impactOffset(int o) { this.benchImpactOffset = o; return this; }
        Preset showLinger() { this.showLinger = true; return this; }
        Preset world(WorldDrawer w) { this.world = w; return this; }
        Preset bench(BenchDrawer b) { this.bench = b; return this; }

        Material material() { return material; }
        Mark mark() { return mark; }
        Pose pose() { return pose; }
        int duration() { return benchDuration; }
        int impactOffset() { return benchImpactOffset >= 0 ? benchImpactOffset : Math.max(1, benchDuration - 2); }
    }

    private static final Map<String, Preset> PRESETS = new HashMap<>();
    private static final Preset FALLBACK = new Preset("arcaneguilds:fallback", Materials.ICE, Mark.RUNE, Pose.PALM_THRUST)
            .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                if (!tell) {
                    int rgb = MagicFx.tint(d, Math.round(t.stamp() + u * t.duration()), t.owner());
                    m.rod(0, 0, Math.max(0, z - .8), 0, 0, z, .06, .14, 0xFF000000 | rgb);
                }
            });

    /** Ticks from cast to the gravity meteor landing; matches strength_kata.json delay_ticks. */
    static final int GRAVITY_METEOR_DELAY = 12;

    private static Preset reg(String id, Material mat, Mark mark, Pose pose) {
        Preset p = new Preset(id, mat, mark, pose);
        PRESETS.put(id, p);
        return p;
    }

    static {
        reg("arcaneguilds:ice_shield", Materials.ICE_GLASS, Mark.FROST, Pose.FIST_ON_PALM)
                .groundSeal().duration(45)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) LedgerEffects.drawGuard(m, t.size(), true);
                    else {
                        Vec3 o = m.origin();
                        LedgerEffects.set(hr, m.right());
                        LedgerEffects.set(hu, m.up());
                        LedgerEffects.set(hf, m.forward());
                        HeroShapes.iceWall(m.canvas(), o.x, o.y, o.z, hr, hu, hf, t.size(), IceGuard.HEIGHT,
                                u * t.duration(), LedgerEffects.guardHits().getOrDefault(t.owner(), 0), m.canvas().light());
                    }
                });

        reg("arcaneguilds:water_slicer", Materials.WATER, Mark.SPLASH, Pose.PALM_THRUST)
                .projectileTrail()
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.laneMarker(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), 1.45, .8,
                            d == null ? 24 : d.range(), -1.5, SchoolFx.WATER.primary, (float) (.3 + .5 * u));
                    else MoveShapes.waterSlicer(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(), m.canvas().light());
                });

        reg("arcaneguilds:purple_rain", Materials.PURPLE_FLAME, Mark.SCORCH, Pose.OVERHEAD)
                .groundSeal().projectileTrail().duration(SpellGeometry.RAIN_TICKS + 4).impactOffset(9).showLinger().benchRange(11)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                        com.arcaneguilds.magic.client.fx.Step41Shapes.purpleRain(
                                m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(4, len),
                                u, u * t.duration(), tint(d, t, u, 0xB04BFF), lowFx))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    double s = elapsed <= 2 ? .34 + elapsed * .06 : elapsed / (double) Math.max(1, duration);
                    com.arcaneguilds.magic.client.fx.Step41Shapes.purpleRain(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    eye.add(0, -.25, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            false, 10, Math.min(1, s), elapsed, 0xB04BFF, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:lightning_flame_brilliant", Step33Shapes.DRAGON_FIRE, Mark.SCORCH, Pose.TWO_HAND_CHARGE)
                .groundSeal().projectileTrail().duration(18).impactOffset(11).benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                        com.arcaneguilds.magic.client.fx.Step41Shapes.lightningFlameBrilliant(
                                m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(5, len),
                                u, u * t.duration(), lowFx))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    double s = elapsed <= 2 ? .32 + elapsed * .05 : elapsed / (double) Math.max(1, duration);
                    com.arcaneguilds.magic.client.fx.Step41Shapes.lightningFlameBrilliant(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    eye.add(0, -.2, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            false, 10, Math.min(1, s), elapsed, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:storm_shred", Materials.WIND, Mark.SLASH, Pose.TWO_HAND_CHARGE)
                .groundSeal().projectileTrail().duration(21)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.WIND, 0xE0FFAF,
                            u * t.duration(), m.canvas().light());
                    else MoveShapes.stormShred(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(), 1, m.canvas().light());
                });

        reg("arcaneguilds:fire_dragons_wing_attack", Materials.PURPLE_FLAME, Mark.SCORCH, Pose.TWO_HAND_CHARGE)
                .groundSeal().projectileTrail().duration(20).benchRange(8)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                        com.arcaneguilds.magic.client.fx.WingAttackShapes.draw(
                                m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(3, len),
                                u * t.duration(), t.duration(), tint(d, t, u, 0xFF8A2B), lowFx));

        // Poison Dragon's Scale Fangs (Dec 12): Storm Shred's flying scales in poison green, with a bench range the
        // close camera can follow to the hit.
        reg("arcaneguilds:poison_scale_fangs", Materials.WIND, Mark.SLASH, Pose.TWO_HAND_CHARGE)
                .groundSeal().projectileTrail().duration(21).benchRange(5)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.WIND, 0xC8F07A,
                            u * t.duration(), m.canvas().light());
                    else MoveShapes.stormShred(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(), 1,
                            com.arcaneguilds.magic.client.fx.MeshFx.FULL_BRIGHT);
                });

        reg("arcaneguilds:tornado_shot", Materials.WIND, Mark.SCORCH, Pose.PALM_THRUST)
                .projectileTrail().duration(SpellGeometry.TORNADO_TICKS + 3)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell)
                        for (int s : new int[] {-1, 1})
                            m.with(Materials.GUN).rod(s * .4, -.16, -.3, s * .15, 0, .22, .12, .035, 0xffb6c5c7);
                    else MoveShapes.tornadoShot(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(), m.canvas().light());
                });

        reg("arcaneguilds:lightning_bolt", Materials.LIGHTNING, Mark.STAR, Pose.PALM_THRUST)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    long step = t.stamp() * 31 + (long) (u * t.duration());
                    if (tell) MoveShapes.handSparks(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u * t.duration(), step, m.canvas().light());
                    else {
                        LedgerEffects.vec(m.at(.2, -.3, .4), p1);
                        LedgerEffects.vec(m.at(0, 0, len), p2);
                        MoveShapes.bolt(m.canvas(), p1, p2, .07, step, 0xFFE680, 0xBCA0FF, m.canvas().light());
                    }
                });

        reg("arcaneguilds:thunderbolts_fate", Materials.CARD, Mark.STAR, Pose.OVERHEAD)
                .groundSeal()
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.fateCards(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u, u * t.duration(), m.canvas().light());
                    else {
                        long step = t.stamp() * 17 + (long) (u * t.duration());
                        LedgerEffects.vec(m.at(0, 0, len), p2);
                        p1[0] = p2[0] + (MoveShapes.hash(t.stamp(), 3) - .5) * 1.5;
                        p1[1] = p2[1] + 7;
                        p1[2] = p2[2] + (MoveShapes.hash(t.stamp(), 4) - .5) * 1.5;
                        MoveShapes.bolt(m.canvas(), p1, p2, .1, step, 0xD8B5FF, 0xFFE680, m.canvas().light());
                    }
                });

        reg("arcaneguilds:iron_rock_spikes", Materials.EARTH, Mark.CRACK, Pose.OVERHEAD)
                .strikeOriginZ().aimTellAtB().targetGroundSeal().duration(SpellGeometry.SPIKES_TICKS)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.groundCracks(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u, t.stamp(), 0xFFC861);
                    else MoveShapes.rockSpikes(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u * t.duration(), t.duration(),
                            m.canvas().light());
                });

        reg("arcaneguilds:blumenblatt", Materials.STEEL, Mark.SLASH, Pose.SWORD_SLASH)
                .groundSeal()
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.swordWheel(m.canvas(), LedgerEffects.frame(m, 0, .1, -.5), u, u * t.duration(),
                            m.canvas().light());
                    else MoveShapes.swordFan(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, m.canvas().light());
                });

        reg("arcaneguilds:homing_shot", Materials.GUN, Mark.SCORCH, Pose.PALM_THRUST)
                .projectileTrail().duration(SpellGeometry.HOMING_TICKS + 3)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) {
                        Vec3 o = m.origin(), target = t.b().subtract(cam);
                        Vec3 dd = target.subtract(o);
                        double reach = dd.length();
                        var fr = LedgerEffects.frame(m, 0, 0, 0);
                        if (reach > .5) {
                            LedgerEffects.set(hf, dd.scale(1 / reach));
                            fr = LedgerEffects.frameRaw(o.x, o.y, o.z, hr, hu, hf);
                        }
                        MoveShapes.reticle(m.canvas(), fr, Math.max(.4, reach), u * t.duration() * 4, .45,
                                m.canvas().light());
                    } else MoveShapes.homingShot(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, m.canvas().light());
                });

        reg("arcaneguilds:beast_arm", Materials.IRON, Mark.CLAW, Pose.SWORD_SLASH)
                .groundSeal().duration(120)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> LedgerEffects.form(m, d, true));

        reg("arcaneguilds:beast_takeover", Materials.BEAST, Mark.CLAW, Pose.SWORD_SLASH)
                .groundSeal().duration(20)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    LedgerEffects.form(m, d, true);
                    if (LedgerEffects.takeOver(m.canvas(), d, LedgerEffects.frame(m, 0, 0, 0), u * t.duration(), t.duration(), lowFx)) return;
                    com.arcaneguilds.magic.client.fx.Step41Shapes.beastTakeover(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u * t.duration(), lowFx);
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    var at = LedgerEffects.frame(LedgerEffects.basis(canvas,
                            eye.add(0, -.35, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0);
                    if (LedgerEffects.takeOver(canvas, d, at, elapsed, 20, LedgerEffects.low())) return true;
                    com.arcaneguilds.magic.client.fx.Step41Shapes.beastTakeover(canvas, at, elapsed, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:animal_soul_takeover", Materials.ANIMAL, Mark.SPLASH, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(20)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    LedgerEffects.form(m, d, true);
                    if (LedgerEffects.takeOver(m.canvas(), d, LedgerEffects.frame(m, 0, 0, 0), u * t.duration(), t.duration(), lowFx)) return;
                    com.arcaneguilds.magic.client.fx.Step41Shapes.animalSoulTakeover(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u * t.duration(), lowFx);
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    var at = LedgerEffects.frame(LedgerEffects.basis(canvas,
                            eye.add(0, -.35, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0);
                    if (LedgerEffects.takeOver(canvas, d, at, elapsed, 20, LedgerEffects.low())) return true;
                    com.arcaneguilds.magic.client.fx.Step41Shapes.animalSoulTakeover(canvas, at, elapsed, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:demon_takeover", Materials.DEMON, Mark.RUNE, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(20)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    LedgerEffects.form(m, d, true);
                    if (LedgerEffects.takeOver(m.canvas(), d, LedgerEffects.frame(m, 0, 0, 0), u * t.duration(), t.duration(), lowFx)) return;
                    com.arcaneguilds.magic.client.fx.Step41Shapes.demonTakeover(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u * t.duration(), lowFx);
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    var at = LedgerEffects.frame(LedgerEffects.basis(canvas,
                            eye.add(0, -.35, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0);
                    if (LedgerEffects.takeOver(canvas, d, at, elapsed, 20, LedgerEffects.low())) return true;
                    com.arcaneguilds.magic.client.fx.Step41Shapes.demonTakeover(canvas, at, elapsed, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:bat_full_swarm", Materials.DEMON, Mark.CLAW, Pose.TWO_HAND_CHARGE)
                .groundSeal().projectileTrail().duration(20).impactOffset(12).showLinger().benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                        com.arcaneguilds.magic.client.fx.Step41Shapes.batSwarm(
                                m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(4, len),
                                u, u * t.duration(), lowFx))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    double s = elapsed <= 2 ? .34 + elapsed * .06 : elapsed / (double) Math.max(1, duration);
                    com.arcaneguilds.magic.client.fx.Step41Shapes.batSwarm(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    eye.add(0, -.25, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            false, 10, Math.min(1, s), elapsed, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:alegria_full_carnival", Materials.DEMON, Mark.RUNE, Pose.OVERHEAD)
                .targetGroundSeal().strikeOriginZ().aimTellAtB().duration(24).impactOffset(10).showLinger()
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                        com.arcaneguilds.magic.client.fx.Step41Shapes.alegriaCarnival(
                                m.canvas(), LedgerEffects.frame(m, 0, tell ? -.05 : 0, 0), Math.max(2.5, t.size()),
                                tell, u * t.duration(), t.duration(), lowFx))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    com.arcaneguilds.magic.client.fx.Step41Shapes.alegriaCarnival(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    feet.add(0, 0, 6.5).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            3.2, false, elapsed, duration, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:lizardman", Materials.LIZARD, Mark.CLAW, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(120)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> LedgerEffects.form(m, d, true));

        reg("arcaneguilds:satan_soul", Materials.DEMON, Mark.RUNE, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(140)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> LedgerEffects.form(m, d, true));

        reg("arcaneguilds:soul_extinctor", Materials.DEMON, Mark.RUNE, Pose.TWO_HAND_CHARGE)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    double age = u * t.duration();
                    Vec3 o = m.origin();
                    if (tell) HeroShapes.demonOrb(m.canvas(), o.x, o.y, o.z, .12 + u * .25, age, m.canvas().light());
                    else {
                        Vec3 end = m.at(0, 0, len);
                        HeroShapes.demonBeam(m.canvas(), o.x, o.y, o.z, end.x, end.y, end.z, age, t.duration(),
                                m.canvas().light());
                        HeroShapes.demonOrb(m.canvas(), o.x, o.y, o.z, .37 * Math.max(0, 1 - age / 4), age,
                                m.canvas().light());
                    }
                });

        reg("arcaneguilds:ice_lance", Materials.ICE, Mark.FROST, Pose.FIST_ON_PALM)
                .projectileTrail().duration(22).impactOffset(13).showLinger().benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) com.arcaneguilds.magic.client.fx.PilotIceShapes.lanceTell(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u, u * t.duration(), lowFx);
                    else com.arcaneguilds.magic.client.fx.PilotIceShapes.lances(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Math.max(4, len), u, u * t.duration(), lowFx);
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    double s = elapsed <= 2 ? .24 + elapsed * .05 : elapsed / (double) Math.max(1, duration);
                    com.arcaneguilds.magic.client.fx.PilotIceShapes.lances(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    eye.add(0, -.25, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            10, s, elapsed, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:water_lock", Materials.WATER, Mark.SPLASH, Pose.PALM_THRUST)
                .duration(Casting.WATER_LOCK_TICKS).impactOffset(24)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.WATER, 0xAAFCF0,
                            u * t.duration(), m.canvas().light());
                    else {
                        LedgerEffects.vec(m.origin(), p1);
                        LedgerEffects.vec(m.at(0, 0, len), p2);
                        double age = u * t.duration();
                        KitShapes.waterWhip(m.canvas(), p1, p2, age, m.canvas().light());
                        if (t.size() > 0)
                            KitShapes.waterSphere(m.canvas(), p2[0], p2[1], p2[2], Math.max(.6, t.size()), age, t.duration(),
                                    m.canvas().light());
                    }
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Vec3 hand = eye.add(0, -.18, .7).subtract(cam), foe = feet.add(0, .9, 3).subtract(cam);
                    LedgerEffects.vec(hand, p1);
                    LedgerEffects.vec(foe, p2);
                    int light = canvas.light();
                    KitShapes.waterWhip(canvas, p1, p2, elapsed, light);
                    KitShapes.waterSphere(canvas, p2[0], p2[1], p2[2], 1.0, elapsed, duration, light);
                    return true;
                });

        reg("arcaneguilds:purple_net", Materials.PURPLE_FLAME, Mark.SCORCH, Pose.OVERHEAD)
                .groundSeal().duration(Casting.NET_TICKS).impactOffset(16)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                            netMaterial(d).tinted(0xFF000000 | LedgerEffects.netFlameTint(d, 0)), netMaterial(d).glow(),
                            u * t.duration(), m.canvas().light());
                    else {
                        long tick = Math.round(t.stamp() + u * t.duration());
                        KitShapes.purpleNet(m.canvas(), LedgerEffects.frame(m, 0, -.3, 0), t.size(), u * t.duration(), t.duration(),
                                m.canvas().light(), LedgerEffects.netFlameTint(d, tick), netRing(d), violetNet(d));
                    }
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    KitShapes.purpleNet(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas, feet.subtract(cam),
                            new Vec3(0, 0, 1), d), 0, 0, 0), 4, elapsed, duration, canvas.light(),
                            LedgerEffects.netFlameTint(d, elapsed), netRing(d), violetNet(d));
                    return true;
                });

        // Step 3.3 look pass (Evan, Dec 11): each Roar is drawn in its own element (Step33Shapes).
        reg("arcaneguilds:dragon_roar", Step33Shapes.DRAGON_FIRE, Mark.SCORCH, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(16).impactOffset(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    var material = roarMaterial(d);
                    int tint = d.fx().resolvedTint(t.stamp(), material.lit());
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                            material, tint, u * t.duration(), m.canvas().light());
                    else {
                        var mode = LedgerEffects.powerUpAttachment(t.owner());
                        Step33Shapes.dualSecond = mode == null ? null
                                : com.arcaneguilds.magic.client.fx.Step38Shapes.dualSecond(mode.preset, d.element());
                        Step33Shapes.roar(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), d.element(), godSlayer(d),
                                len, t.size(), u, u * t.duration(), tint, m.canvas().light(), lowFx);
                        Step33Shapes.dualSecond = null;
                    }
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    var material = roarMaterial(d);
                    var fr = LedgerEffects.frame(LedgerEffects.basis(canvas, eye.subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0);
                    Step33Shapes.roar(canvas, fr, d.element(), godSlayer(d), d.range(), d.behavior().num("half_angle_deg", 24),
                            Math.clamp((double) elapsed / duration, 0, 1), elapsed,
                            d.fx().resolvedTint(elapsed, material.lit()), canvas.light(), LedgerEffects.low());
                    return true;
                });

        registerLostShape("crash", Mark.CRACK, Pose.PALM_THRUST, 12, 5, false);
        registerLostShape("crash_wave", Mark.CRACK, Pose.TWO_HAND_CHARGE, 16, 0, false);
        registerLostShape("crash_fist", Mark.CRACK, Pose.PALM_THRUST, 14, 6, false);
        registerLostShape("shatter_line", Mark.CRACK, Pose.TWO_HAND_CHARGE, 18, 7, false).projectileTrail();
        registerLostShape("memory_copy", Mark.RUNE, Pose.SWORD_SLASH, 12, 5, false).impactOffset(7);
        registerLostShape("night_of_falling_stars", Mark.STAR, Pose.OVERHEAD, 21, 7, true);
        registerLostShape("burning_earth_dance", Mark.SCORCH, Pose.OVERHEAD, 16, 0, false);
        registerLostShape("frozen_earth_rendition", Mark.FROST, Pose.PALM_THRUST, 18, 7, false).projectileTrail();
        registerLostShape("flash_forward", Mark.RUNE, Pose.TWO_HAND_CHARGE, 32, 7, true).impactOffset(22);
        registerLostShape("restore", Mark.RUNE, Pose.PALM_THRUST, 14, 5, false);
        registerLostShape("luminous_minutes", Mark.RUNE, Pose.PALM_THRUST, 60, 6, true);
        registerLostShape("second_origin_release", Mark.RUNE, Pose.TWO_HAND_CHARGE, 400, 0, false);
        registerLostShape("belcusas_the_golden_arm", Mark.CRACK, Pose.OVERHEAD, 14, 8, false);
        registerLostShape("tower_of_dingir", Mark.STAR, Pose.TWO_HAND_CHARGE, 60, 0, false);
        registerLostShape("embodied_beast", Mark.CRACK, Pose.OVERHEAD, 160, 6, true);
        registerLostShape("iron_maiden", Mark.RUNE, Pose.TWO_HAND_CHARGE, 40, 5, true);

        registerSlayerShape("ice_devil_sword", Pose.SWORD_SLASH, 12);
        registerSlayerShape("fire_god_jaws", Pose.PALM_THRUST, 20);
        registerSlayerShape("fire_god_scythe", Pose.SWORD_SLASH, 12);
        registerSlayerShape("god_slayer_lane", Pose.TWO_HAND_CHARGE, 12).projectileTrail();
        registerSlayerShape("god_slayer_ball", Pose.PALM_THRUST, 18).projectileTrail();
        registerSlayerShape("god_slayer_burst", Pose.TWO_HAND_CHARGE, 16).groundSeal();
        registerSlayerShape("god_slayer_armour", Pose.TWO_HAND_CHARGE, 60).groundSeal();

        reg("arcaneguilds:white_dragon_roar", Materials.SENSORY_RAY, Mark.STAR, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(12).impactOffset(7)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    var frame = LedgerEffects.frame(m, 0, 0, 0);
                    int rgb = tint(d, t, u, 0xFFF4C8);
                    if (tell) MoveShapes.handCrescent(m.canvas(), frame, Materials.SENSORY_RAY,
                            rgb, u * t.duration(), m.canvas().light());
                    else Step33Shapes.whiteRoar(m.canvas(), frame, z, u, rgb, m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    var frame = LedgerEffects.frame(LedgerEffects.basis(canvas, eye.subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0);
                    double phase = Math.clamp((double) elapsed / duration, 0, 1);
                    Step33Shapes.whiteRoar(canvas, frame, d.range() * Math.min(1, phase * 2), phase,
                            d.fx().resolvedTint(elapsed, 0xFFF4C8), canvas.light());
                    return true;
                });

        reg("arcaneguilds:dragon_claw_strike", Materials.SENSORY_RAY, Mark.STAR, Pose.PALM_THRUST)
                .duration(10).benchRange(4)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                        Step33Shapes.waveTwoStrike(m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                                d.element().equals("poison"), tell, len, u * t.duration(), u,
                                tint(d, t, u, 0xFFF4C8), m.canvas().light()));

        reg("arcaneguilds:dragon_fist", Step33Shapes.DRAGON_FIRE, Mark.SCORCH, Pose.OVERHEAD)
                .duration(12).benchRange(4.5)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step33Shapes.dragonFist(
                        m.canvas(), LedgerEffects.frame(m, 0, 0, 0), d.element(), tell, Math.max(1.5, len),
                        u * t.duration(), t.duration(),
                        d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0xFF8A2B), m.canvas().light(), lowFx));

        reg("arcaneguilds:iron_dragon_club", Materials.IRON, Mark.CRACK, Pose.OVERHEAD)
                .duration(12).benchRange(7)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step33Shapes.ironClub(
                        m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(2, len),
                        u * t.duration(), t.duration(),
                        d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0xA7A9B8), m.canvas().light()));

        reg("arcaneguilds:iron_dragon_scales", Materials.IRON, Mark.CRACK, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(60).impactOffset(8)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                            Materials.IRON, Materials.IRON.glow(), u * t.duration(), m.canvas().light());
                    else MoveShapes.ironDragonScales(m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                            u * t.duration(), t.duration(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    var fr = LedgerEffects.frame(LedgerEffects.basis(canvas, feet.subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0);
                    MoveShapes.ironDragonScales(canvas, fr, elapsed, duration, canvas.light());
                    return true;
                });

        reg("arcaneguilds:storm_mail", Materials.WIND, Mark.SLASH, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(Casting.MAIL_TICKS).impactOffset(20)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.WIND, 0xE0FFAF,
                            u * t.duration(), m.canvas().light());
                    else KitShapes.stormMail(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u * t.duration(), t.duration(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    KitShapes.stormMail(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas, feet.subtract(cam),
                            new Vec3(0, 0, 1), d), 0, 0, 0), elapsed, duration, canvas.light());
                    return true;
                });

        reg("arcaneguilds:thunder_palace", Materials.LIGHTNING, Mark.STAR, Pose.OVERHEAD)
                .groundSeal().strikeOriginZ().duration(Casting.PALACE_DELAY + 12).impactOffset(Casting.PALACE_DELAY + 1)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    long step = t.stamp() * 31 + (long) (u * t.duration());
                    if (tell) MoveShapes.handSparks(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u * t.duration(), step, m.canvas().light());
                    else KitShapes.thunderPalace(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), t.size(), u * t.duration(),
                            Casting.PALACE_DELAY, t.stamp(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    KitShapes.thunderPalace(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 0, 7).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            4, elapsed, Casting.PALACE_DELAY, 3, canvas.light());
                    return true;
                });

        reg("arcaneguilds:iron_rock_wall", Materials.EARTH, Mark.CRACK, Pose.OVERHEAD)
                .groundSeal().duration(Casting.ROCK_WALL_TICKS).impactOffset(48)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (!tell) KitShapes.rockWall(m.canvas(), LedgerEffects.frame(m, 0, -Casting.ROCK_HALF_HEIGHT, 0),
                            t.size(), 2 * Casting.ROCK_HALF_HEIGHT, u * t.duration(), t.duration(), t.stamp(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    KitShapes.rockWall(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 0, Casting.ROCK_REACH).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            LedgerEffects.rockHalfWidth(), 2 * Casting.ROCK_HALF_HEIGHT, elapsed, duration, 7, canvas.light());
                    return true;
                });

        reg("arcaneguilds:moon_flash", Materials.STEEL, Mark.SLASH, Pose.SWORD_SLASH)
                .duration(14).impactOffset(6)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.DEMON, 0xFF4A5A,
                            u * t.duration(), m.canvas().light());
                    else {
                        LedgerEffects.vec(m.origin(), p1);
                        LedgerEffects.vec(m.at(0, 0, len), p2);
                        KitShapes.moonFlash(m.canvas(), p1, p2, u * t.duration(), m.canvas().light());
                    }
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    LedgerEffects.vec(eye.add(0, -.45, 0).subtract(cam), p1);
                    LedgerEffects.vec(eye.add(0, -.45, 4).subtract(cam), p2);
                    KitShapes.moonFlash(canvas, p1, p2, elapsed, canvas.light());
                    return true;
                });

        reg("arcaneguilds:explosion_cards", Materials.CARD, Mark.SCORCH, Pose.PALM_THRUST)
                .projectileTrail().benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) KitShapes.cardFan(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u, u * t.duration(), m.canvas().light());
                    else KitShapes.cardBlast(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(), t.stamp(), m.canvas().light());
                });

        reg("arcaneguilds:open_gate_leo", Materials.CELESTIAL, Mark.STAR, Pose.OVERHEAD)
                .benchRange(10).duration(12)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) Step14Shapes.celestialGate(m.canvas(), LedgerEffects.frame(m, 0, -1.4, 0),
                            u, u * t.duration(), 0xF4D03F, m.canvas().light());
                    else {
                        LedgerEffects.vec(m.origin(), p1);
                        LedgerEffects.vec(m.at(0, 0, len), p2);
                        Step14Shapes.leoStrike(m.canvas(), p1, p2, u, u * t.duration(), m.canvas().light());
                    }
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    LedgerEffects.vec(eye.add(0, -.25, .6).subtract(cam), p1);
                    LedgerEffects.vec(feet.add(0, 1.0, 10).subtract(cam), p2);
                    int light = canvas.light();
                    Step14Shapes.celestialGate(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0), 1, elapsed, 0xF4D03F, light);
                    Step14Shapes.leoStrike(canvas, p1, p2, elapsed / (double) Math.max(1, duration), elapsed, light);
                    return true;
                });

        reg("arcaneguilds:open_gate_aquarius", Materials.WATER, Mark.SPLASH, Pose.OVERHEAD)
                .groundSeal().duration(22).impactOffset(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) Step14Shapes.celestialGate(m.canvas(), LedgerEffects.frame(m, 0, -1.4, 0),
                            u, u * t.duration(), 0x3FAAFF, m.canvas().light());
                    else Step14Shapes.aquariusWave(m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                            Math.max(2, t.size()), u * t.duration(), t.duration(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.aquariusWave(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 0, 1.8).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            4.5, elapsed, duration, canvas.light());
                    return true;
                });

        reg("arcaneguilds:open_gate_taurus", Materials.EARTH, Mark.CRACK, Pose.OVERHEAD)
                .groundSeal().duration(22).impactOffset(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) Step14Shapes.celestialGate(m.canvas(), LedgerEffects.frame(m, 0, -1.4, 0),
                            u, u * t.duration(), 0xC08A3A, m.canvas().light());
                    else Step14Shapes.taurusRampage(m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                            Math.max(6, len), u * t.duration(), t.duration(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.taurusRampage(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 0, 1.8).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            10, elapsed, duration, canvas.light());
                    return true;
                });

        // Evan (Dec 18): Evil Explosion used the Cards school's falling-card look. It is Satan Soul's own blast now:
        // the black orb charges in the hands, then a dark dome bursts on the aimed spot.
        reg("arcaneguilds:evil_explosion", Materials.DEMON, Mark.RUNE, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(HeroShapes.DOME_TICKS)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    double age = u * t.duration();
                    if (tell) {
                        Vec3 o = m.origin();
                        HeroShapes.demonOrb(m.canvas(), o.x, o.y, o.z, .12 + u * .3, age, m.canvas().light());
                    } else {
                        Vec3 at = m.at(0, 0, len);
                        HeroShapes.dome(m.canvas(), at.x, at.y, at.z, Math.max(2, t.size()), age, m.canvas().light());
                    }
                });

        reg("arcaneguilds:solid_script_fire", Materials.SCRIPT_BLUE, Mark.SCORCH, Pose.PALM_THRUST)
                .benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step14Shapes.scriptWord(
                        m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, z, u, u * t.duration(), m.canvas().light(),
                        scriptWord(d), d == null ? 0xFF8A2A : d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0xFF8A2A)));

        reg("arcaneguilds:solid_script_guard", Materials.SCRIPT_BLUE, Mark.RUNE, Pose.PALM_THRUST)
                .groundSeal().duration(Casting.SCRIPT_GUARD_TICKS).impactOffset(20)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (!tell) Step14Shapes.scriptGuard(m.canvas(), LedgerEffects.frame(m, 0, -IceGuard.HEIGHT, 0),
                            t.size(), 2 * IceGuard.HEIGHT, u * t.duration(), t.duration(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.scriptGuard(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 0, Casting.ROCK_REACH).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            LedgerEffects.rockHalfWidth(), 2 * IceGuard.HEIGHT, elapsed, duration, canvas.light());
                    return true;
                });

        reg("arcaneguilds:dark_ecriture_pain", Materials.RUNE, Mark.RUNE, Pose.SWORD_SLASH)
                .strikeOriginZ().duration(Casting.PAIN_TICKS).impactOffset(16)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step14Shapes.ecriturePain(
                        m.canvas(), LedgerEffects.frame(m, 0, tell ? 0 : -.8, 0), tell, u * t.duration(), t.duration(), m.canvas().light()))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.ecriturePain(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 0, 3).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            false, elapsed, duration, canvas.light());
                    return true;
                });

        reg("arcaneguilds:dark_ecriture_reflection", Materials.RUNE, Mark.RUNE, Pose.PALM_THRUST)
                .duration(Casting.REFLECT_TICKS).impactOffset(14)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.RUNE, 0xE8D7FF,
                            u * t.duration(), m.canvas().light());
                    else Step14Shapes.ecritureReflection(m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                            t.size(), u * t.duration(), t.duration(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.ecritureReflection(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, IceGuard.LIFT, IceGuard.REACH).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            IceGuard.WIDE, elapsed, duration, canvas.light());
                    return true;
                });

        reg("arcaneguilds:animal_soul_cat", Materials.ANIMAL, Mark.SLASH, Pose.SWORD_SLASH)
                .duration(12)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) LedgerEffects.form(m, d, true);
                    else {
                        LedgerEffects.vec(m.origin(), p1);
                        LedgerEffects.vec(m.at(0, 0, len), p2);
                        Step14Shapes.catSlash(m.canvas(), p1, p2, u * t.duration(), m.canvas().light());
                    }
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.catBody(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0), elapsed, canvas.light());
                    LedgerEffects.vec(eye.add(0, -.3, .5).subtract(cam), p1);
                    LedgerEffects.vec(feet.add(0, 1.0, 3).subtract(cam), p2);
                    Step14Shapes.catSlash(canvas, p1, p2, elapsed, canvas.light());
                    return true;
                });

        reg("arcaneguilds:animal_soul_penguin", Materials.PENGUIN, Mark.STAR, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(Casting.PENGUIN_DELAY + 12).impactOffset(Casting.PENGUIN_DELAY + 2)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.ANIMAL, 0xFFFFFF,
                            u * t.duration(), m.canvas().light());
                    else Step14Shapes.penguinSlam(m.canvas(), LedgerEffects.frame(m, 0, -.3, 0),
                            Math.max(2, t.size()), Casting.PENGUIN_DELAY, u * t.duration(), t.duration(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.penguinSlam(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            3.0, Casting.PENGUIN_DELAY, elapsed, duration, canvas.light());
                    return true;
                });

        reg("arcaneguilds:line_formation", Materials.SEITH, Mark.SLASH, Pose.OVERHEAD)
                .benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step14Shapes.lineFormation(
                        m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, z, u, u * t.duration(), m.canvas().light()));

        reg("arcaneguilds:x_formation", Materials.SEITH, Mark.SLASH, Pose.PALM_THRUST)
                .groundSeal().duration(Casting.X_FORMATION_TICKS).impactOffset(20)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.SEITH, 0xD4FFE9,
                            u * t.duration(), m.canvas().light());
                    else Step14Shapes.xFormation(m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                            t.size(), u * t.duration(), t.duration(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.xFormation(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, IceGuard.LIFT, IceGuard.REACH).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            IceGuard.WIDE, elapsed, duration, canvas.light());
                    return true;
                });

        reg("arcaneguilds:ground_shattering_wave", Materials.EDOLAS, Mark.RUNE, Pose.TWO_HAND_CHARGE)
                .groundSeal().strikeOriginZ().duration(14)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step14Shapes.groundWave(
                        m.canvas(), LedgerEffects.frame(m, 0, tell ? -1.4 : 0, 0), tell, u, u * t.duration(), t.duration(), m.canvas().light()))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.groundWave(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 0, 3).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            false, elapsed / (double) Math.max(1, duration), elapsed, duration, canvas.light());
                    return true;
                });

        reg("arcaneguilds:sacred_song", Materials.EDOLAS, Mark.STAR, Pose.TWO_HAND_CHARGE)
                .groundSeal().strikeOriginZ().aimTellAtB().duration(16)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step14Shapes.sacredSong(
                        m.canvas(), LedgerEffects.frame(m, 0, tell ? -1.4 : 0, 0), Math.max(2, t.size()), tell, u, u * t.duration(), m.canvas().light(),
                        d == null ? 0x9B59B6 : d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0x9B59B6)))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.sacredSong(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 0, 7).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            4.0, false, 1, elapsed, canvas.light(), d == null ? 0x9B59B6 : d.fx().resolvedTint(elapsed, 0x9B59B6));
                    return true;
                });

        reg("arcaneguilds:ice_eagle", Materials.LYON_ICE, Mark.FROST, Pose.PALM_THRUST)
                .benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    LedgerEffects.vec(m.origin(), p1);
                    LedgerEffects.vec(m.at(0, 0, tell ? 2 : len), p2);
                    Step14Shapes.iceEagles(m.canvas(), p1, p2, tell, u, u * t.duration(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    LedgerEffects.vec(eye.subtract(cam), p1);
                    LedgerEffects.vec(feet.add(0, 1.0, 10).subtract(cam), p2);
                    Step14Shapes.iceEagles(canvas, p1, p2, false, elapsed / (double) Math.max(1, duration), elapsed, canvas.light());
                    return true;
                });

        reg("arcaneguilds:snow_dragon", Materials.LYON_ICE, Mark.FROST, Pose.FIST_ON_PALM)
                .groundSeal().duration(24).impactOffset(15).showLinger().benchRange(12)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) com.arcaneguilds.magic.client.fx.PilotIceShapes.snowDragonTell(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                            d == null ? 18 : d.range(), u, u * t.duration(), lowFx);
                    else com.arcaneguilds.magic.client.fx.PilotIceShapes.snowDragon(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                            Math.max(1.5, z), Math.max(8, len), u * t.duration(), t.duration(), lowFx);
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    double s = elapsed / (double) Math.max(1, duration);
                    double headZ = elapsed <= 2 ? 5.5 + elapsed * .6 : 11 * Math.min(1, s * 1.65);
                    com.arcaneguilds.magic.client.fx.PilotIceShapes.snowDragon(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    eye.add(0, -.25, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            headZ, 11, elapsed, duration, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:slice_kata", Materials.GRAVITY, Mark.SLASH, Pose.SWORD_SLASH)
                .duration(14).impactOffset(5).benchRange(8)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    LedgerEffects.vec(m.origin(), p1);
                    LedgerEffects.vec(m.at(0, 0, Math.max(3, len)), p2);
                    com.arcaneguilds.magic.client.fx.Step41Shapes.sliceKata(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0), p1, p2, tell, u * t.duration(), lowFx);
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    LedgerEffects.vec(eye.add(0, -.3, 0).subtract(cam), p1);
                    LedgerEffects.vec(feet.add(0, 1.0, 5).subtract(cam), p2);
                    com.arcaneguilds.magic.client.fx.Step41Shapes.sliceKata(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    eye.add(0, -.3, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            p1, p2, false, elapsed, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:flight_kata", Materials.GRAVITY, Mark.SLASH, Pose.PALM_THRUST)
                .groundSeal().projectileTrail().duration(16).benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                        com.arcaneguilds.magic.client.fx.Step41Shapes.flightKata(
                                m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(4, len),
                                u, u * t.duration(), lowFx))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    double s = elapsed <= 2 ? .32 + elapsed * .06 : elapsed / (double) Math.max(1, duration);
                    com.arcaneguilds.magic.client.fx.Step41Shapes.flightKata(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    eye.add(0, -.25, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            false, 10, Math.min(1, s), elapsed, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:gravity_change", Materials.GRAVITY, Mark.CRACK, Pose.OVERHEAD)
                .groundSeal().duration(Casting.GRAVITY_TICKS).impactOffset(16).showLinger()
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.GRAVITY, 0xF5EEF8,
                            u * t.duration(), m.canvas().light());
                    else com.arcaneguilds.magic.client.fx.Step41Shapes.gravityChange(m.canvas(),
                            LedgerEffects.frame(m, 0, -.3, 0), Math.max(2, t.size()), u * t.duration(), t.duration(), lowFx);
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    com.arcaneguilds.magic.client.fx.Step41Shapes.gravityChange(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    feet.subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            4.5, elapsed, duration, LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:altairis", Materials.STAR, Mark.STAR, Pose.TWO_HAND_CHARGE)
                .benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step14Shapes.altairis(
                        m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, z, u * t.duration(), m.canvas().light()));

        reg("arcaneguilds:grand_chariot", Materials.STAR, Mark.STAR, Pose.OVERHEAD)
                .groundSeal().strikeOriginZ().aimTellAtB().duration(Casting.CHARIOT_DELAY + 14).impactOffset(Casting.CHARIOT_DELAY + 2)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step14Shapes.grandChariot(
                        m.canvas(), LedgerEffects.frame(m, 0, tell ? -1.4 : 0, 0), Math.max(2, t.size()),
                        tell ? u * 10 : u * t.duration(), Casting.CHARIOT_DELAY, m.canvas().light()))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.grandChariot(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 0, 7).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            4.5, elapsed, Casting.CHARIOT_DELAY, canvas.light());
                    return true;
                });

        // Step 2.1 Four Misc Magics
        reg("arcaneguilds:falcon_heavenward", Materials.HIGH_SPEED, Mark.SLASH, Pose.SWORD_SLASH)
                .duration(12).benchRange(6)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step21Shapes.falconHeavenward(
                        m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(2, len),
                        u * t.duration(), t.duration(), d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0x2ECC71),
                        m.canvas().light()));

        reg("arcaneguilds:high_speed_rush", Materials.HIGH_SPEED, Mark.SLASH, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(14).benchRange(12)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step21Shapes.highSpeedRush(
                        m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(4, len),
                        Math.max(.8, t.size()), u * t.duration(), t.duration(),
                        d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0x2ECC71), m.canvas().light()));

        reg("arcaneguilds:direct_line", Materials.TELEPORT, Mark.SLASH, Pose.SWORD_SLASH)
                .duration(12)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    LedgerEffects.vec(m.origin(), p1);
                    LedgerEffects.vec(t.b().subtract(cam), p2);
                    Step21Shapes.directLine(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), p1, p2, tell,
                            u * t.duration(), t.duration(),
                            d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0x3498DB), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    LedgerEffects.vec(eye.add(0, -.2, 0).subtract(cam), p1);
                    LedgerEffects.vec(feet.add(0, 1.0, 5).subtract(cam), p2);
                    Step21Shapes.directLine(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            eye.add(0, -.2, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            p1, p2, false, elapsed, duration, 0x3498DB, canvas.light());
                    return true;
                });

        reg("arcaneguilds:direct_line_rescue", Materials.TELEPORT, Mark.RUNE, Pose.PALM_THRUST)
                .groundSeal().duration(14)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    LedgerEffects.vec(m.origin(), p1);
                    LedgerEffects.vec(t.b().subtract(cam), p2);
                    Step21Shapes.directLineRescue(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), p1, p2, tell,
                            u * t.duration(), t.duration(),
                            d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0x3498DB), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    LedgerEffects.vec(feet.add(0, 1.0, 0).subtract(cam), p1);
                    LedgerEffects.vec(feet.add(0, 1.0, 6).subtract(cam), p2);
                    Step21Shapes.directLineRescue(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 1.0, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            p1, p2, false, elapsed, duration,
                            d == null ? 0x3498DB : d.fx().resolvedTint(elapsed, 0x3498DB), canvas.light());
                    return true;
                });

        reg("arcaneguilds:giant_fist", Materials.TITAN, Mark.CRACK, Pose.OVERHEAD)
                .duration(12).benchRange(5.5)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step21Shapes.giantFist(
                        m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(2, len),
                        u * t.duration(), t.duration(),
                        d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0xD35400), m.canvas().light()));

        // Evan (Dec 18): Stink Flame bursts from the ground at the aimed spot (it used Sacred Song's floating rings).
        reg("arcaneguilds:stink_flame", Materials.PURPLE_FLAME, Mark.SCORCH, Pose.TWO_HAND_CHARGE)
                .groundSeal().strikeOriginZ().aimTellAtB().duration(24).impactOffset(10).showLinger()
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                            Materials.PURPLE_FLAME.tinted(0xFFE8D23A), 0xFFF2A8, u * t.duration(), m.canvas().light());
                    else com.arcaneguilds.magic.client.fx.Step41Shapes.stinkFlame(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Math.max(2, t.size()),
                            u * t.duration(), t.duration(), lowFx);
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    com.arcaneguilds.magic.client.fx.Step41Shapes.stinkFlame(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    feet.add(0, 0, 7).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            3.4, elapsed, duration, LedgerEffects.low());
                    return true;
                });

        // Evan (Dec 18): Gravity's "Strength" Kata is a meteor that drops on the aimed spot, not a stomp.
        reg("arcaneguilds:gravity_meteor", Materials.GRAVITY, Mark.CRACK, Pose.OVERHEAD)
                .groundSeal().strikeOriginZ().aimTellAtB().duration(GRAVITY_METEOR_DELAY + 22).impactOffset(GRAVITY_METEOR_DELAY + 1)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.GRAVITY,
                            0xF5EEF8, u * t.duration(), m.canvas().light());
                    else Step14Shapes.gravityMeteor(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Math.max(2, t.size()),
                            u * t.duration(), GRAVITY_METEOR_DELAY, t.duration(), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step14Shapes.gravityMeteor(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 0, 7).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0), 3.0, elapsed,
                            GRAVITY_METEOR_DELAY, duration, canvas.light());
                    return true;
                });

        reg("arcaneguilds:giant_stomp", Materials.TITAN, Mark.CRACK, Pose.OVERHEAD)
                .groundSeal().duration(18).impactOffset(8).showLinger()
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                        com.arcaneguilds.magic.client.fx.Step41Shapes.giantStomp(
                                m.canvas(), LedgerEffects.frame(m, 0, -.25, 0), Math.max(2, t.size()), tell,
                                u * t.duration(), t.duration(),
                                d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0xD35400), lowFx))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    com.arcaneguilds.magic.client.fx.Step41Shapes.giantStomp(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    feet.subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            4.5, false, elapsed, duration, d == null ? 0xD35400 : d.fx().resolvedTint(elapsed, 0xD35400),
                            LedgerEffects.low());
                    return true;
                });

        reg("arcaneguilds:maguilty_sodom", Materials.SENSORY_TEAL, Mark.SLASH, Pose.PALM_THRUST)
                .projectileTrail().duration(12)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0x16A085);
                    if (tell) Step21Shapes.maguiltySodomTell(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u,
                            u * t.duration(), rgb, m.canvas().light());
                    else Step21Shapes.maguiltySodom(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), len, u,
                            u * t.duration(), rgb, m.canvas().light());
                });

        reg("arcaneguilds:maguilty_rays", Materials.SENSORY_RAY, Mark.STAR, Pose.OVERHEAD)
                .targetGroundSeal().strikeOriginZ().aimTellAtB().duration(20).impactOffset(4)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step21Shapes.maguiltyRays(
                        m.canvas(), LedgerEffects.frame(m, 0, tell ? -.05 : 0, 0), Math.max(2, t.size()), tell,
                        u * t.duration(), t.duration(),
                        d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), 0xFFF176), m.canvas().light()))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    Step21Shapes.maguiltyRays(canvas, LedgerEffects.frame(LedgerEffects.basis(canvas,
                            feet.add(0, 0, 5).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            4.0, false, elapsed, duration, d == null ? 0xFFF176 : d.fx().resolvedTint(elapsed, 0xFFF176), canvas.light());
                    return true;
                });
        registerStep215();
        registerStep39();
        Part8Looks.register(PRESETS);
        SpellLooks.register(PRESETS);
    }

    /** Step 3.9a: the Legendary items' signature looks (Step39Shapes). */
    private static void registerStep39() {
        lane("arcaneguilds:nakagami_starlight", Materials.SENSORY_RAY, Mark.SLASH, Pose.SWORD_SLASH, 0xE8E0FF, 2.4,
                (m, t, d, u, z, rgb) -> com.arcaneguilds.magic.client.fx.Step39Shapes.nakagamiStarlight(m.canvas(),
                        LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(), rgb, LedgerEffects.low()));
        lane("arcaneguilds:royal_judgement", Materials.GUN, Mark.SCORCH, Pose.PALM_THRUST, 0xFFE070, .6,
                (m, t, d, u, z, rgb) -> com.arcaneguilds.magic.client.fx.Step39Shapes.royalJudgement(m.canvas(),
                        LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(), rgb, LedgerEffects.low()));
        burst("arcaneguilds:world_deal", Materials.CARD, Mark.STAR, Pose.OVERHEAD, 0xFFF0C0,
                (m, t, d, u, tell, rgb) -> com.arcaneguilds.magic.client.fx.Step39Shapes.worldDeal(m.canvas(),
                        LedgerEffects.frame(m, 0, -.25, 0), Math.max(2, t.size()), tell, u * t.duration(), t.duration(),
                        rgb, LedgerEffects.low()));
        reg("arcaneguilds:armadura_fairy_blade_rain", Materials.STEEL, Mark.SLASH, Pose.OVERHEAD)
                .targetGroundSeal().strikeOriginZ().aimTellAtB().duration(30).impactOffset(8)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                        com.arcaneguilds.magic.client.fx.Step39Shapes.fairyBladeRain(m.canvas(),
                                LedgerEffects.frame(m, 0, 0, 0), Math.max(2, t.size()), tell ? 0 : u * t.duration(),
                                t.duration(), tint(d, t, u, 0xFFD0E8), lowFx))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    com.arcaneguilds.magic.client.fx.Step39Shapes.fairyBladeRain(canvas, LedgerEffects.frame(
                            LedgerEffects.basis(canvas, feet.add(0, 0, 5).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            4.0, elapsed, duration, d == null ? 0xFFD0E8 : d.fx().resolvedTint(elapsed, 0xFFD0E8),
                            LedgerEffects.low());
                    return true;
                });
    }

    /** The move's JSON tint at this moment of the effect (rainbow tints cycle). */
    private static int tint(MoveDef d, Track t, double u, int fallback) {
        return d == null ? fallback : d.fx().resolvedTint(Math.round(t.stamp() + u * t.duration()), fallback);
    }

    /**
     * Step 2.15 (Evan's pick 1 after step 2.13): own looks for the full-form and item spells. Each
     * keeps the flags and frame of the preset it used to borrow, so it lines up with the server hit.
     */
    private static boolean godSlayer(MoveDef move) {
        return move.school().endsWith("_god_slayer");
    }

    private static Preset registerSlayerShape(String id, Pose pose, int duration) {
        String key = "arcaneguilds:" + id;
        var mark = id.startsWith("ice_") ? Mark.FROST : Mark.RUNE;
        return reg(key, Materials.PURPLE_FLAME, mark, pose).duration(duration).impactOffset(6)
                .world((m, t, d, u, len, tell, low, z, cam, p1, p2, hr, hu, hf) ->
                        Step33Shapes.slayerShape(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), key, d.element(), tell, low,
                                id.endsWith("_ball") || id.endsWith("_lane") ? z : len, d.radius(), u * t.duration(), u,
                                tint(d, t, u, 0x211016), d.fx().resolvedRingTint(0xD92A51), m.canvas().light()))
                .bench((canvas, cam, d, feet, eye, elapsed, ticks, p1, p2) -> {
                    boolean centered = id.endsWith("_burst") || id.endsWith("_armour");
                    var frame = LedgerEffects.frame(LedgerEffects.basis(canvas,
                            (centered ? feet : eye).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0);
                    double u = Math.clamp((double) elapsed / ticks, 0, 1);
                    Step33Shapes.slayerShape(canvas, frame, key, d.element(), false, LedgerEffects.low(),
                            id.endsWith("_ball") || id.endsWith("_lane") ? d.range() * u : d.range(), d.radius(), elapsed, u,
                            d.fx().resolvedTint(elapsed, 0x211016), d.fx().resolvedRingTint(0xD92A51), canvas.light());
                    return true;
                });
    }

    private static Preset registerLostShape(String id, Mark mark, Pose pose, int duration, double reach,
                                            boolean targetOrigin) {
        boolean centered = reach == 0;
        boolean lane = id.equals("shatter_line") || id.equals("frozen_earth_rendition");
        Preset preset = reg("arcaneguilds:" + id, Materials.RUNE, mark, pose)
                .benchRange(reach).duration(duration).impactOffset(Math.min(duration - 1, 12))
                .world((m, t, d, u, len, tell, low, z, cam, p1, p2, hr, hu, hf) -> {
                    var basis = (targetOrigin || id.equals("tower_of_dingir")) && !tell
                            ? LedgerEffects.basis(m.canvas(), m.origin(), new Vec3(0, 0, 1), d) : m;
                    Step36Shapes.draw(m.canvas(), LedgerEffects.frame(basis, 0, 0, 0), id, tell, low,
                            lane ? z : len, id.equals("tower_of_dingir") && !tell ? t.size() : d.radius(), u * t.duration(), u,
                            tint(d, t, u, 0xB465E8), d.fx().resolvedRingTint(0xEDD7FF), m.canvas().light());
                })
                .bench((canvas, cam, d, feet, eye, elapsed, ticks, p1, p2) -> {
                    Vec3 origin = centered ? feet : targetOrigin ? feet.add(0, 0, reach) : eye;
                    if (id.equals("tower_of_dingir")) origin = origin.add(0, 1, 0);
                    var frame = LedgerEffects.frame(LedgerEffects.basis(canvas, origin.subtract(cam),
                            new Vec3(0, 0, 1), d), 0, 0, 0);
                    double u = Math.clamp((double) elapsed / ticks, 0, 1);
                    Step36Shapes.draw(canvas, frame, id, false, LedgerEffects.low(), lane ? reach * u : reach,
                            d.radius(), elapsed, u, d.fx().resolvedTint(elapsed, 0xB465E8),
                            d.fx().resolvedRingTint(0xEDD7FF), canvas.light());
                    return true;
                });
        return centered || targetOrigin ? preset.groundSeal() : preset;
    }

    private static Materials.Material roarMaterial(MoveDef move) {
        return switch (move.element()) {
            case "iron" -> Materials.IRON;
            case "ice" -> Materials.ICE;
            case "lightning" -> Materials.LIGHTNING;
            case "wind" -> Materials.WIND;
            default -> Materials.PURPLE_FLAME;
        };
    }

    private static void registerStep215() {
        // ---- dashes: start at the hand, end where the dash lands ----
        reg("arcaneguilds:trinity_sword", Materials.STEEL, Mark.SLASH, Pose.SWORD_SLASH)
                .duration(14).impactOffset(6)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xE6E9F0);
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.STEEL, rgb,
                            u * t.duration(), m.canvas().light());
                    else {
                        LedgerEffects.vec(m.origin(), p1);
                        LedgerEffects.vec(m.at(0, 0, len), p2);
                        Step215Shapes.trinitySword(m.canvas(), p1, p2, u * t.duration(), rgb, m.canvas().light());
                    }
                });
        reg("arcaneguilds:regulus_impact", Materials.CELESTIAL, Mark.STAR, Pose.PALM_THRUST)
                .benchRange(10).duration(12)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xFFD36A);
                    if (tell) Step14Shapes.celestialGate(m.canvas(), LedgerEffects.frame(m, 0, -1.4, 0),
                            u, u * t.duration(), rgb, m.canvas().light());
                    else {
                        LedgerEffects.vec(m.origin(), p1);
                        LedgerEffects.vec(m.at(0, 0, len), p2);
                        Step215Shapes.regulusImpact(m.canvas(), p1, p2, u, u * t.duration(), rgb, m.canvas().light());
                    }
                });
        reg("arcaneguilds:beast_soul_charge", Materials.BEAST_SOUL, Mark.CLAW, Pose.TWO_HAND_CHARGE)
                .groundSeal().duration(14).benchRange(12)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step215Shapes.charge(
                        m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(4, len), Math.max(.8, t.size()),
                        u * t.duration(), t.duration(), tint(d, t, u, 0x8A5A32), m.canvas().light()));

        // ---- shots that fly (projectiles): z is how far the shot has gone ----
        reg("arcaneguilds:heavens_wheel_sword_storm", Materials.STEEL, Mark.SLASH, Pose.SWORD_SLASH)
                .projectileTrail().benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xC9CFD9);
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.STEEL, rgb,
                            u * t.duration(), m.canvas().light());
                    else Step215Shapes.swordStorm(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(), rgb,
                            m.canvas().light());
                });
        reg("arcaneguilds:target_lock", Materials.GUN, Mark.SCORCH, Pose.PALM_THRUST)
                .projectileTrail().duration(SpellGeometry.HOMING_TICKS + 3)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xB8E0FF);
                    if (tell) {
                        Vec3 o = m.origin(), target = t.b().subtract(cam);
                        Vec3 dd = target.subtract(o);
                        double reach = dd.length();
                        var fr = LedgerEffects.frame(m, 0, 0, 0);
                        if (reach > .5) {
                            LedgerEffects.set(hf, dd.scale(1 / reach));
                            fr = LedgerEffects.frameRaw(o.x, o.y, o.z, hr, hu, hf);
                        }
                        MoveShapes.reticle(m.canvas(), fr, Math.max(.4, reach), u * t.duration() * 4, .45,
                                m.canvas().light());
                    } else Step215Shapes.targetLockShot(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(),
                            rgb, m.canvas().light());
                });
        reg("arcaneguilds:revolvers_quick_draw", Materials.GUN, Mark.SCORCH, Pose.PALM_THRUST)
                .projectileTrail().benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xF2C57A);
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.GUN, rgb,
                            u * t.duration(), m.canvas().light());
                    else Step215Shapes.quickDraw(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(), rgb,
                            m.canvas().light());
                });
        // Weapon Arts of the guns: a fan of three tracers, and one heavy charged round wrapped in rings.
        for (boolean fan : new boolean[] {true, false})
            reg(fan ? "arcaneguilds:weapon_fan_shot" : "arcaneguilds:weapon_charged_shot", Materials.GUN, Mark.SCORCH, Pose.PALM_THRUST)
                    .projectileTrail().benchRange(10)
                    .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                        int rgb = tint(d, t, u, fan ? 0xF2C57A : 0xFFB04A);
                        var fr = LedgerEffects.frame(m, 0, 0, 0);
                        if (tell) MoveShapes.handCrescent(m.canvas(), fr, Materials.GUN, rgb, u * t.duration(), m.canvas().light());
                        else if (fan) Step215Shapes.fanShot(m.canvas(), fr, z, rgb, m.canvas().light());
                        else Step215Shapes.chargedShot(m.canvas(), fr, z, u * t.duration(), rgb, m.canvas().light());
                    });
        reg("arcaneguilds:revolvers_ricochet", Materials.GUN, Mark.SCORCH, Pose.PALM_THRUST)
                .projectileTrail().benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xE0A85A);
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.GUN, rgb,
                            u * t.duration(), m.canvas().light());
                    else Step215Shapes.ricochet(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(), rgb,
                            m.canvas().light());
                });
        reg("arcaneguilds:card_storm", Materials.CARD, Mark.SCORCH, Pose.PALM_THRUST)
                .projectileTrail().benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) KitShapes.cardFan(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u, u * t.duration(), m.canvas().light());
                    else Step215Shapes.cardStorm(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z, u * t.duration(), t.stamp(),
                            tint(d, t, u, 0xF5D76E), m.canvas().light());
                });

        // ---- lanes: z is how far the front has travelled ----
        lane("arcaneguilds:photon_slicer", Materials.SENSORY_RAY, Mark.SLASH, Pose.SWORD_SLASH, 0xFFF2B0, 1.6,
                (m, t, d, u, z, rgb) -> Step215Shapes.photonSlicer(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z,
                        u * t.duration(), rgb, m.canvas().light()));
        lane("arcaneguilds:rifle_pierce_shot", Materials.GUN, Mark.SCORCH, Pose.PALM_THRUST, 0x9FC7E8, .35,
                (m, t, d, u, z, rgb) -> Step215Shapes.pierceShot(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z,
                        u * t.duration(), rgb, m.canvas().light()));
        lane("arcaneguilds:evil_spark", Materials.DEMON, Mark.STAR, Pose.PALM_THRUST, 0x7A2FD0, .6,
                (m, t, d, u, z, rgb) -> Step215Shapes.evilSpark(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z,
                        u * t.duration(), t.stamp(), rgb, m.canvas().light()));
        lane("arcaneguilds:darkness_wave", Materials.GRAVITY, Mark.SCORCH, Pose.TWO_HAND_CHARGE, 0x2E1240, 1.6,
                (m, t, d, u, z, rgb) -> Step215Shapes.darknessWave(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), z,
                        u * t.duration(), rgb, m.canvas().light()));

        // ---- binds: a tether from the hand to the held foe ----
        reg("arcaneguilds:card_lovers", Materials.CARD, Mark.STAR, Pose.PALM_THRUST)
                .duration(40).impactOffset(16)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xE86A9A);
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.ANIMAL, rgb,
                            u * t.duration(), m.canvas().light());
                    else {
                        LedgerEffects.vec(m.origin(), p1);
                        LedgerEffects.vec(m.at(0, 0, len), p2);
                        Step215Shapes.lovers(m.canvas(), p1, p2, t.size(), u * t.duration(), t.duration(), rgb,
                                m.canvas().light());
                    }
                });
        reg("arcaneguilds:demon_grip", Materials.DEMON, Mark.CLAW, Pose.PALM_THRUST)
                .duration(40).impactOffset(16)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0x6A2A8A);
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.DEMON, rgb,
                            u * t.duration(), m.canvas().light());
                    else {
                        LedgerEffects.vec(m.origin(), p1);
                        LedgerEffects.vec(m.at(0, 0, len), p2);
                        Step215Shapes.demonGrip(m.canvas(), p1, p2, t.size(), u * t.duration(), t.duration(), rgb,
                                m.canvas().light());
                    }
                });

        // ---- delayed bursts on an aimed spot ----
        reg("arcaneguilds:card_summon_lightning", Materials.LIGHTNING, Mark.STAR, Pose.OVERHEAD)
                .groundSeal().strikeOriginZ().duration(12 + 12).impactOffset(13)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xF2E65A);
                    if (tell) KitShapes.cardFan(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u, u * t.duration(), m.canvas().light());
                    else Step215Shapes.summonLightning(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), t.size(), u * t.duration(),
                            delay(d, 12), t.stamp(), rgb, m.canvas().light());
                });
        reg("arcaneguilds:wool_bomb", Materials.ANIMAL, Mark.SPLASH, Pose.OVERHEAD)
                .groundSeal().strikeOriginZ().duration(8 + 12).impactOffset(9)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xF6E2EC);
                    if (tell) Step14Shapes.celestialGate(m.canvas(), LedgerEffects.frame(m, 0, -1.4, 0),
                            u, u * t.duration(), 0xF4D03F, m.canvas().light());
                    else Step215Shapes.woolBomb(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), t.size(), u * t.duration(),
                            delay(d, 8), t.stamp(), rgb, m.canvas().light());
                });

        // ---- bursts round the caster (frame at the feet, size = radius) ----
        burst("arcaneguilds:morning_star_light_burst", Materials.SENSORY_RAY, Mark.STAR, Pose.OVERHEAD, 0xFFE680,
                (m, t, d, u, tell, rgb) -> Step215Shapes.lightBurst(m.canvas(), LedgerEffects.frame(m, 0, -.25, 0),
                        Math.max(2, t.size()), tell, u * t.duration(), t.duration(), rgb, m.canvas().light()));
        burst("arcaneguilds:lion_brilliance", Materials.CELESTIAL, Mark.STAR, Pose.OVERHEAD, 0xFFF0A0,
                (m, t, d, u, tell, rgb) -> Step215Shapes.lionBrilliance(m.canvas(), LedgerEffects.frame(m, 0, -.25, 0),
                        Math.max(2, t.size()), tell, u * t.duration(), t.duration(), rgb, m.canvas().light()));
        burst("arcaneguilds:demon_blast", Materials.DEMON, Mark.SCORCH, Pose.TWO_HAND_CHARGE, 0x4A1A6A,
                (m, t, d, u, tell, rgb) -> Step215Shapes.demonBlast(m.canvas(), LedgerEffects.frame(m, 0, -.25, 0),
                        Math.max(2, t.size()), tell, u * t.duration(), t.duration(), rgb, m.canvas().light()));
        burst("arcaneguilds:poison_mist", Materials.WIND, Mark.SCORCH, Pose.TWO_HAND_CHARGE, 0x99C84E,
                (m, t, d, u, tell, rgb) -> Step215Shapes.poisonMist(m.canvas(), LedgerEffects.frame(m, 0, -.25, 0),
                        Math.max(2, t.size()), tell, u * t.duration(), t.duration(), rgb, m.canvas().light()));
        burst("arcaneguilds:beast_soul_roar", Materials.BEAST_SOUL, Mark.CRACK, Pose.TWO_HAND_CHARGE, 0xC88A4A,
                (m, t, d, u, tell, rgb) -> Step215Shapes.roar(m.canvas(), LedgerEffects.frame(m, 0, -.25, 0),
                        Math.max(2, t.size()), tell, u * t.duration(), t.duration(), rgb, m.canvas().light()));
        reg("arcaneguilds:beast_soul_iron_hide", Materials.IRON, Mark.CRACK, Pose.FIST_ON_PALM)
                .groundSeal().duration(IceGuard.SIZELESS_LIFE_TICKS)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                        Step215Shapes.ironHide(m.canvas(), LedgerEffects.frame(m, 0, -.25, 0),
                                Math.max(1.5, t.size()), tell, u * t.duration(), t.duration(),
                                LedgerEffects.guardHits().getOrDefault(t.owner(), 0),
                                tint(d, t, u, 0x9AA0A8), m.canvas().light()));

        // ---- a strike and a wall ----
        reg("arcaneguilds:beast_soul_rampage", Materials.BEAST_SOUL, Mark.CLAW, Pose.SWORD_SLASH)
                .duration(12).benchRange(5.5)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step215Shapes.rampage(
                        m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(2, len), u * t.duration(),
                        t.duration(), tint(d, t, u, 0x6B4A2A), m.canvas().light()));
        reg("arcaneguilds:wool_wall", Materials.ANIMAL, Mark.SPLASH, Pose.OVERHEAD)
                .groundSeal().duration(Casting.ROCK_WALL_TICKS).impactOffset(48)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (!tell) Step215Shapes.woolWall(m.canvas(), LedgerEffects.frame(m, 0, -Casting.ROCK_HALF_HEIGHT, 0),
                            t.size(), 2 * Casting.ROCK_HALF_HEIGHT, u * t.duration(), t.duration(),
                            tint(d, t, u, 0xF8EEF2), m.canvas().light());
                });

        // ---- Step 3.12b: Dark Écriture: Darkness & Astral Body full forms + 8 spells + 5 dodge looks ----
        reg("arcaneguilds:dark_ecriture_darkness_full", Materials.DEMON, Mark.STAR, Pose.OVERHEAD)
                .groundSeal().duration(24)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.DEMON, 0xC85CFF,
                            u * t.duration(), m.canvas().light());
                    else LedgerEffects.form(m, d, true);
                });
        reg("arcaneguilds:dark_ecriture_death", Materials.DEMON, Mark.SLASH, Pose.SWORD_SLASH)
                .groundSeal().duration(14)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xC85CFF);
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.DEMON, rgb,
                            u * t.duration(), m.canvas().light());
                    else {
                        LedgerEffects.vec(m.origin(), p1);
                        LedgerEffects.vec(m.at(0, 0, Math.max(3, len)), p2);
                        Step215Shapes.demonGrip(m.canvas(), p1, p2, 1.0, u * t.duration(), t.duration(), rgb,
                                m.canvas().light());
                    }
                });
        burst("arcaneguilds:dark_ecriture_destruction", Materials.DEMON, Mark.SCORCH, Pose.OVERHEAD, 0x8E3CC8,
                (m, t, d, u, tell, rgb) -> Step215Shapes.demonBlast(m.canvas(), LedgerEffects.frame(m, 0, -.25, 0),
                        Math.max(2.5, t.size()), tell, u * t.duration(), t.duration(), rgb, m.canvas().light()));
        reg("arcaneguilds:dark_ecriture_absolute_shadow", Materials.DEMON, Mark.CRACK, Pose.FIST_ON_PALM)
                .groundSeal().duration(60)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> Step215Shapes.ironHide(
                        m.canvas(), LedgerEffects.frame(m, 0, -.25, 0), Math.max(1.5, t.size()), tell,
                        u * t.duration(), t.duration(), tint(d, t, u, 0x5B288A), m.canvas().light()));
        lane("arcaneguilds:dark_ecriture_doom", Materials.DEMON, Mark.SLASH, Pose.TWO_HAND_CHARGE, 0xA84DE0, .95,
                (m, t, d, u, z, rgb) -> {
                    double[] lp1 = new double[3], lp2 = new double[3];
                    LedgerEffects.vec(m.origin(), lp1);
                    LedgerEffects.vec(m.at(0, 0, z), lp2);
                    Step215Shapes.demonGrip(m.canvas(), lp1, lp2, .85, u * t.duration(), t.duration(), rgb, m.canvas().light());
                });

        reg("arcaneguilds:astral_body_full", Materials.CELESTIAL, Mark.STAR, Pose.OVERHEAD)
                .groundSeal().duration(24)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) Step14Shapes.celestialGate(m.canvas(), LedgerEffects.frame(m, 0, -1.4, 0),
                            u, u * t.duration(), 0xFFD452, m.canvas().light());
                    else LedgerEffects.form(m, d, true);
                });
        reg("arcaneguilds:heavenly_body_jiu_leixing", Materials.CELESTIAL, Mark.STAR, Pose.PALM_THRUST)
                .projectileTrail().benchRange(12).duration(18)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xFFD452);
                    if (tell) MoveShapes.handSparks(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), u * t.duration(), t.stamp(), m.canvas().light());
                    else {
                        LedgerEffects.vec(m.origin(), p1);
                        LedgerEffects.vec(m.at(0, 0, Math.max(2, len)), p2);
                        MoveShapes.bolt(m.canvas(), p1, p2, .09, t.stamp() * 19 + (long) (u * t.duration()),
                                rgb, 0x26346E, m.canvas().light());
                    }
                });
        reg("arcaneguilds:heavenly_body_sema", Materials.CELESTIAL, Mark.CRACK, Pose.OVERHEAD)
                .groundSeal().strikeOriginZ().duration(18 + 16).impactOffset(19)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xFFD452);
                    if (tell) Step14Shapes.celestialGate(m.canvas(), LedgerEffects.frame(m, 0, -1.4, 0),
                            u, u * t.duration(), rgb, m.canvas().light());
                    else Step312bShapes.sema(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Math.max(3, t.size()),
                            u * t.duration(), delay(d, 18), rgb, m.canvas().light());
                });
        lane("arcaneguilds:heavenly_body_abyss_break", Materials.CELESTIAL, Mark.STAR, Pose.TWO_HAND_CHARGE, 0x6A3CE0, 1.1,
                (m, t, d, u, z, rgb) -> Step215Shapes.photonSlicer(m.canvas(), LedgerEffects.frame(m, 0, 0, 0),
                        Math.max(4, z), u * t.duration(), rgb, m.canvas().light()));
        reg("arcaneguilds:heavenly_body_bind_snake", Materials.DEMON, Mark.STAR, Pose.PALM_THRUST)
                .groundSeal().duration(26)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int rgb = tint(d, t, u, 0xA870FF);
                    if (tell) MoveShapes.handCrescent(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), Materials.CELESTIAL, rgb,
                            u * t.duration(), m.canvas().light());
                    else Step312bShapes.bindSnake(m.canvas(), LedgerEffects.frame(m, 0, 0, Math.max(2, len)),
                            u * t.duration(), t.duration(), rgb, m.canvas().light());
                });

        dodge("arcaneguilds:dodge_dash", "dash");
        dodge("arcaneguilds:dodge_blink", "blink");
        dodge("arcaneguilds:dodge_slide", "slide");
        dodge("arcaneguilds:dodge_glide", "glide");
        dodge("arcaneguilds:dodge_back", "back");

        // Step 4.17: register every Celestial Spirit key move directly so none fall back to ItemLooks.BASE.
        for (var spec : com.arcaneguilds.magic.client.fx.CelestialKeyShapes.SPECS.values()) {
            Preset p = reg(spec.id(), spec.material(), Mark.STAR,
                    "guard".equals(spec.mode()) || "wall".equals(spec.mode()) ? Pose.FIST_ON_PALM
                            : "burst".equals(spec.mode()) || "rain".equals(spec.mode()) ? Pose.OVERHEAD
                            : "wave".equals(spec.mode()) || "lane".equals(spec.mode()) ? Pose.TWO_HAND_CHARGE
                            : Pose.PALM_THRUST)
                    .duration("guard".equals(spec.mode()) || "wall".equals(spec.mode()) ? 24 : 18)
                    .benchRange("guard".equals(spec.mode()) ? 0 : 8);
            if ("guard".equals(spec.mode()) || "burst".equals(spec.mode()) || "wall".equals(spec.mode())) p.groundSeal();
            else p.projectileTrail();
            p.world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                    com.arcaneguilds.magic.client.fx.CelestialKeyShapes.draw(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0), spec, tell,
                            Math.max(2, len), Math.max(1.4, t.size()), u * t.duration(), t.duration(),
                            tint(d, t, u, spec.defaultTint()), lowFx));
        }

        // Step 4.17: unique looks replacing the remaining shared non-dodge spell presets.
        for (var spec : com.arcaneguilds.magic.client.fx.Step417Shapes.SPECS.values()) {
            Preset p = reg(spec.id(), spec.material(), Mark.RUNE, Pose.TWO_HAND_CHARGE)
                    .groundSeal().projectileTrail().duration(18).benchRange(8);
            p.world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                    com.arcaneguilds.magic.client.fx.Step417Shapes.draw(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0), spec, tell,
                            Math.max(2, len), Math.max(1.5, t.size()), u * t.duration(), t.duration(),
                            tint(d, t, u, spec.defaultTint()), lowFx));
        }

        // Phase 4 Part 6: Slayer moves that work like the show (punch, wide wings, big Brilliant Flame...).
        for (var spec : com.arcaneguilds.magic.client.fx.SlayerShapes.SPECS.values()) {
            Preset p = reg(spec.id(), spec.material(), Mark.SCORCH,
                    "dragon_punch".equals(spec.kind()) || "horn_charge".equals(spec.kind()) ? Pose.OVERHEAD : Pose.TWO_HAND_CHARGE)
                    .groundSeal().projectileTrail().duration("brilliant_orb".equals(spec.kind()) ? 24 : 16).benchRange(8);
            p.world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                    com.arcaneguilds.magic.client.fx.SlayerShapes.draw(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0), spec, tell,
                            Math.max(2, len), Math.max(1.5, t.size()), u * t.duration(), t.duration(),
                            tint(d, t, u, spec.defaultTint()), lowFx));
        }

        // Phase 4 Part 7: Unique cel-shaded forged weapon & armour looks for every Requip (sword_magic) spell.
        for (var spec : com.arcaneguilds.magic.client.fx.RequipShapes.SPECS.values()) {
            Pose pose = switch (spec.pose()) {
                case SLASH -> Pose.SWORD_SLASH;
                case OVERHEAD -> Pose.OVERHEAD;
                case GUARD, CHARGE -> Pose.TWO_HAND_CHARGE;
                case THRUST, EVADE -> Pose.PALM_THRUST;
            };
            Preset p = reg(spec.id(), spec.material(), Mark.SLASH, pose)
                    .groundSeal().projectileTrail().duration(18).benchRange(8);
            p.world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                    com.arcaneguilds.magic.client.fx.RequipShapes.draw(
                            m.canvas(), LedgerEffects.frame(m, 0, 0, 0), spec, tell,
                            Math.max(2.5, len), Math.max(1.5, t.size()), u * t.duration(), t.duration(),
                            tint(d, t, u, spec.primary()), lowFx));
        }

        // Step 4.1 Fire overrides: heavy orange Fire Blast + Blue Fire keeping PR #143 flame puffs plus frost impact.
        reg("arcaneguilds:fire_blast", Step33Shapes.DRAGON_FIRE, Mark.SCORCH, Pose.TWO_HAND_CHARGE)
                .groundSeal().projectileTrail().duration(20).impactOffset(12).showLinger().benchRange(10)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) ->
                        com.arcaneguilds.magic.client.fx.Step41Shapes.fireBlast(
                                m.canvas(), LedgerEffects.frame(m, 0, 0, 0), tell, Math.max(4, len),
                                u, u * t.duration(), tint(d, t, u, 0xFF6B14), lowFx))
                .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                    double s = elapsed <= 2 ? .32 + elapsed * .06 : elapsed / (double) Math.max(1, duration);
                    com.arcaneguilds.magic.client.fx.Step41Shapes.fireBlast(canvas,
                            LedgerEffects.frame(LedgerEffects.basis(canvas,
                                    eye.add(0, -.25, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0),
                            false, 10, Math.min(1, s), elapsed, 0xFF6B14, LedgerEffects.low());
                    return true;
                });

        var blueSpec = com.arcaneguilds.magic.client.fx.Step417Shapes.SPECS.get("arcaneguilds:blue_fire");
        if (blueSpec != null) {
            reg("arcaneguilds:blue_fire", Step33Shapes.DRAGON_FIRE, Mark.FROST, Pose.TWO_HAND_CHARGE)
                    .groundSeal().projectileTrail().duration(20).impactOffset(12).showLinger().benchRange(10)
                    .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                        var fr = LedgerEffects.frame(m, 0, 0, 0);
                        com.arcaneguilds.magic.client.fx.Step417Shapes.draw(
                                m.canvas(), fr, blueSpec, tell, Math.max(4, len), Math.max(1.5, t.size()),
                                u * t.duration(), t.duration(), tint(d, t, u, 0x1F6BFF), lowFx);
                        if (!tell) com.arcaneguilds.magic.client.fx.Step41Shapes.blueFireFrost(
                                m.canvas(), fr, Math.max(4, len), u, u * t.duration(), lowFx);
                    })
                    .bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                        double s = elapsed <= 2 ? .3 + elapsed * .06 : elapsed / (double) Math.max(1, duration);
                        var fr = LedgerEffects.frame(LedgerEffects.basis(canvas,
                                eye.add(0, -.25, 0).subtract(cam), new Vec3(0, 0, 1), d), 0, 0, 0);
                        com.arcaneguilds.magic.client.fx.Step417Shapes.draw(
                                canvas, fr, blueSpec, false, 10, 1.8, Math.min(duration, elapsed * (elapsed <= 2 ? 4 : 1)),
                                duration, 0x1F6BFF, LedgerEffects.low());
                        com.arcaneguilds.magic.client.fx.Step41Shapes.blueFireFrost(
                                canvas, fr, 10, Math.min(1, s), elapsed, LedgerEffects.low());
                        return true;
                    });
        }
    }

    private static void dodge(String id, String style) {
        reg(id, Materials.WIND, Mark.SPLASH, Pose.PALM_THRUST)
                .duration(12).benchRange(5)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    if (tell) return;
                    var mc = net.minecraft.client.Minecraft.getInstance();
                    boolean first = mc.player != null && mc.player.getId() == t.owner() && mc.options.getCameraType().isFirstPerson();
                    com.arcaneguilds.magic.client.fx.DodgeShapes.draw(m.canvas(), LedgerEffects.frame(m, 0, -1, 0),
                            d == null ? "arcaneguilds:wind" : d.school(), style, tint(d, t, u, 0x99D8FF),
                            Math.max(1.5, len), u * t.duration(), t.duration(), t.stamp(), lowFx, first);
                });
    }

    private static int delay(MoveDef d, int fallback) {
        return d == null ? fallback : d.behavior().integer("delay_ticks", fallback);
    }

    @FunctionalInterface
    private interface LaneBody {
        void draw(Mesh m, Track t, MoveDef d, double u, double z, int rgb);
    }

    /** A lane look: a tinted lane marker while it winds up, then {@code body} at the travelled front. */
    private static void lane(String id, Material mat, Mark mark, Pose pose, int rgb, double halfWidth, LaneBody body) {
        reg(id, mat, mark, pose)
                .groundSeal().duration(16)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> {
                    int c = tint(d, t, u, rgb);
                    if (tell) MoveShapes.laneMarker(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), halfWidth, .8,
                            d == null ? 24 : d.range(), -1.5, c, (float) (.3 + .5 * u));
                    else body.draw(m, t, d, u, z, c);
                });
    }

    @FunctionalInterface
    private interface BurstBody {
        void draw(Mesh m, Track t, MoveDef d, double u, boolean tell, int rgb);
    }

    /** A burst round the caster's feet; {@code body} draws both the wind-up and the burst. */
    private static void burst(String id, Material mat, Mark mark, Pose pose, int rgb, BurstBody body) {
        reg(id, mat, mark, pose)
                .groundSeal().duration(16)
                .world((m, t, d, u, len, tell, lowFx, z, cam, p1, p2, hr, hu, hf) -> body.draw(m, t, d, u, tell,
                        tint(d, t, u, rgb)));
    }

    /** Step 2.7: the word a Solid Script move writes, from its title ("Solid Script: Iron" -> IRON). */
    static String scriptWord(MoveDef d) {
        if (d == null) return "FIRE";
        String t = d.title();
        int c = t.lastIndexOf(':');
        String w = (c >= 0 ? t.substring(c + 1) : t).trim().toUpperCase(java.util.Locale.ROOT);
        return w.isEmpty() || w.length() > 8 ? "FIRE" : w;
    }

    static Preset get(MoveDef def) {
        if (def != null && def.fx().hasPreset()) {
            Preset p = lookup(def.fx().preset());
            if (p != null) return p;
        }
        return FALLBACK;
    }

    static Preset byId(String presetId) {
        Preset p = presetId == null ? null : lookup(presetId);
        return p == null ? FALLBACK : p;
    }

    /** A registered preset, or for a Step 3.9a item spell the look it borrows (ItemLooks; recoloured by its fx tint). */
    private static Preset lookup(String id) {
        Preset p = PRESETS.get(id);
        if (p != null) return p;
        String base = com.arcaneguilds.magic.kit.ItemLooks.BASE.get(id);
        if (base == null) base = com.arcaneguilds.magic.kit.ItemLooks49.BASE.get(id);  // step 4.9 school items
        if (base == null) base = com.arcaneguilds.magic.kit.PoolLooks412.BASE.get(id);
        return base == null ? null : PRESETS.get(base);
    }

    static Map<String, Preset> all() {
        return Collections.unmodifiableMap(PRESETS);
    }

    static boolean violetNet(MoveDef d) {
        return "arcaneguilds:purple_net".equals(d.id());
    }

    static Materials.Material netMaterial(MoveDef d) {
        return violetNet(d) ? KitShapes.NET_FLAME : Materials.PURPLE_FLAME;
    }

    static int netRing(MoveDef d) {
        return d.fx().resolvedRingTint(violetNet(d) ? 0xDC91FF : 0xFF5522);
    }

    static String presetId(MoveDef def) {
        return def != null && def.fx().hasPreset() ? def.fx().preset() : "";
    }
}
