package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.Decals.Mark;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.Poses.Pose;
import com.arcaneguilds.magic.client.fx.SpellMotions;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SlayerLookTable;
import com.arcaneguilds.magic.kit.SpellLookTables;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/** Phase 4 Part 7: registers every spell look listed in {@link SpellLookTables}. */
final class SpellLooks {
    private SpellLooks() {}

    private static final Vec3 NORTH = new Vec3(0, 0, 1), UP = new Vec3(0, 1, 0);

    static void register(Map<String, FxPresets.Preset> presets) {
        for (var look : SpellLookTables.ALL.values()) {
            boolean ground = SpellMotions.GROUND.contains(look.kind());
            var preset = new FxPresets.Preset(look.id(), SpellMotions.material(look.style(), 0xC8B8A0), mark(look), pose(look.kind()))
                    .groundSeal().duration(ground ? 24 : 18).benchRange(7);
            if (!ground) preset.projectileTrail();
            preset.world((m, t, d, u, len, tell, low, z, cam, p1, p2, hr, hu, hf) ->
                    SpellMotions.draw(m.canvas(), LedgerEffects.frame(m, 0, 0, 0), look, tell, len, t.size(),
                            u * t.duration(), t.duration(), rgb(d, Math.round(t.stamp() + u * t.duration())), low, onTarget(d)));
            // The bench draws every strike from the eye: spells that stand on the floor or on a target need their
            // own frame there, the same one the server sends.
            preset.bench((canvas, cam, d, feet, eye, elapsed, duration, p1, p2) -> {
                if (d == null) return false;
                String type = type(d);
                boolean spot = type.equals("rain") || type.equals("delayed_burst");
                boolean self = type.equals("burst") || type.equals("aura");
                boolean held = type.equals("bind") && d.behavior().flag("anchor_target", false);
                double range = self ? 1 : Math.clamp(d.range(), 2.5, 7);
                Vec3 at = spot ? feet.add(0, .02, range) : self ? feet.add(0, .3, 0)
                        : held ? feet.add(0, 1, range) : type.equals("shield") ? feet.add(0, 1.25, 1.8) : eye.add(0, -.2, 0);
                MoveShapes.Frame frame = LedgerEffects.frame(
                        LedgerEffects.basis(canvas, at.subtract(cam), spot || held ? UP : NORTH, d), 0, 0, 0);
                SpellMotions.draw(canvas, frame, look, false, range, d.radius() > 0 ? d.radius() : 2, elapsed, duration,
                        rgb(d, elapsed), LedgerEffects.low(), onTarget(d));
                return true;
            });
            presets.put(look.id(), preset);
        }
    }

    private static int rgb(MoveDef d, long time) {
        return d == null ? 0xFFFFFF : d.fx().resolvedTint(time, MagicFx.school(d).primary);
    }

    private static String type(MoveDef d) {
        String type = d.behavior().type();
        return type.substring(type.indexOf(':') + 1);
    }

    /** Floor motions of a move that hits a foe stand on the foe, not round the caster. */
    private static boolean onTarget(MoveDef d) {
        return d != null && switch (type(d)) {
            case "burst", "aura", "rain", "delayed_burst", "shield" -> false;
            default -> true;
        };
    }

    private static Pose pose(String kind) {
        return switch (kind) {
            case "sword", "wave", "rake", "cross", "tail", "flail", "whirl", "wheel", "fan", "paw" -> Pose.SWORD_SLASH;
            case "slam", "drop", "rain", "dive", "pillar", "spikes", "ring", "bloom", "palm", "maw" -> Pose.OVERHEAD;
            case "orbit", "wall", "mantle", "shell", "crown", "heal", "sash", "kite", "shield", "tesla", "statue", "foam", "mirage", "gaze", "deck", "hand", "sign", "runes", "totems" -> Pose.FIST_ON_PALM;
            case "fist", "spear", "comet", "upper", "chain", "grip", "needles", "flask", "drill", "toss", "flock", "swift", "shot", "cards", "star", "word", "dolls" -> Pose.PALM_THRUST;
            default -> Pose.TWO_HAND_CHARGE;
        };
    }

    private static Mark mark(SlayerLookTable.Look look) {
        return switch (look.kind()) {
            case "rake", "jaws", "upper", "grip", "paw", "horns" -> Mark.CLAW;
            case "sword", "wave", "cross" -> Mark.SLASH;
            default -> switch (look.style()) {
                case "ice", "black_ice" -> Mark.FROST;
                case "iron", "iron_shadow" -> Mark.CRACK;
                case "poison", "water" -> Mark.SPLASH;
                case "white", "white_dark", "prism" -> Mark.STAR;
                case "wind", "god_wind" -> Mark.SLASH;
                case "stone", "shell", "bone" -> Mark.CRACK;
                case "fur", "scale" -> Mark.CLAW;
                case "feather" -> Mark.SLASH;
                case "dark", "gloom", "spirit" -> Mark.RUNE;
                default -> Mark.SCORCH;
            };
        };
    }
}
