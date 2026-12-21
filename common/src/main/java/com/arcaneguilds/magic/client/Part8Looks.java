package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.Decals.Mark;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.Poses.Pose;
import com.arcaneguilds.magic.kit.Part8Presets;
import java.util.Map;

/** Small school silhouettes built in the same local frame for live casts and the bench. */
final class Part8Looks {
    private Part8Looks() {}

    static void register(Map<String, FxPresets.Preset> presets) {
        for (var entry : Part8Presets.LOOKS.entrySet()) {
            String id = entry.getKey();
            var look = entry.getValue();
            // Prefer finished school-specific art over this interim preset.
            if (presets.containsKey(id)) continue;
            // The catalog isn't loaded yet when FxPresets builds (and the bundled reader misses mod jars), so
            // the generator writes what the look needs into Part8Presets.
            String school = look.school();
            var material = switch (school) {
                case "ice_make" -> Materials.ICE_GLASS;
                case "card_magic" -> Materials.CARD;
                case "sword_magic" -> Materials.STEEL;
                case "guns_magic" -> Materials.GUN;
                case "celestial_spirit" -> Materials.CELESTIAL;
                case "water" -> Materials.WATER;
                case "earth" -> Materials.EARTH;
                case "lightning" -> Materials.LIGHTNING;
                case "wind" -> Materials.WIND;
                case "fire" -> Materials.PURPLE_FLAME;
                case "animal_soul" -> Materials.ANIMAL;
                case "beast" -> Materials.BEAST;
                case "demon" -> Materials.DEMON;
                case "gravity_sword" -> Materials.GRAVITY;
                case "script_magic", "solid_script" -> Materials.SCRIPT_BLUE;
                case "heavenly_body" -> Materials.STAR;
                case "high_speed" -> Materials.HIGH_SPEED;
                case "seith_magic" -> Materials.SEITH;
                case "teleport" -> Materials.TELEPORT;
                case "sensory_link" -> Materials.SENSORY_TEAL;
                case "edolas_staves" -> Materials.EDOLAS;
                case "titan" -> Materials.TITAN;
                default -> Materials.RUNE;
            };
            Mark mark = switch (school) {
                case "ice_make" -> Mark.FROST;
                case "sword_magic" -> Mark.SLASH;
                case "celestial_spirit" -> Mark.STAR;
                case "guns_magic" -> Mark.CRACK;
                default -> Mark.RUNE;
            };
            Pose pose = switch (school) {
                case "ice_make" -> Pose.FIST_ON_PALM;
                case "sword_magic" -> Pose.SWORD_SLASH;
                case "celestial_spirit" -> Pose.OVERHEAD;
                default -> Pose.PALM_THRUST;
            };
            var preset = new FxPresets.Preset(id, material, mark, pose).duration(14);
            if (look.shape().equals("bolt")) preset.projectileTrail();
            String technique = look.technique();
            int spin = switch (technique) {
                case "vortex", "turn", "sweep", "split" -> 5;
                case "pull", "reel", "recoil", "echo" -> -3;
                case "mark", "pierce", "tip", "ground" -> 0;
                default -> 2;
            };
            int points = look.count();
            preset.world((m, t, d, u, len, tell, low, z, cam, p1, p2, hr, hu, hf) -> {
                if (tell || d == null) return;
                int rgb = MagicFx.tint(d, t.stamp(), t.owner());
                double size = Math.max(.32, Math.min(3, d.radius()));
                int count = low ? 3 : Math.min(8, 2 + points + (spin == 5 ? 2 : 0));
                for (int i = 0; i < count; i++) {
                    double a = Math.PI * 2 * i / count + u * spin;
                    double x = Math.cos(a), y = Math.sin(a);
                    double reach = size * (.45 + .55 * Math.sin(Math.PI * u));
                    if (spin < 0) reach *= 1.4 - u;
                    if (school.equals("celestial_spirit")) {
                        double r = reach * (i % 2 == 0 ? .9 : .5);
                        m.glowRod(x * r, y * r, z, x * r, y * r + .24, z, .09, .008, 0xffffea98);
                    }
                    switch (d.shape()) {
                        case ARMOR, BURST -> m.rod(x * reach, .1, y * reach, x * reach * 1.1,
                                .8 + u, y * reach * 1.1, .1, .015, 0xff000000 | rgb);
                        case WALL, SHIELD -> {
                            double col = (2.0 * i / (count - 1) - 1) * size;
                            m.rod(col, -1, 0, col, 1, 0, .22, .16, 0xcc000000 | rgb);
                        }
                        case RAIN -> m.rod(x * size, y * size, len * (1 - u), x * size,
                                y * size, len * (1 - u) + 1, .02, .12, 0xff000000 | rgb);
                        default -> {
                            double r = d.shape() == com.arcaneguilds.magic.kit.MoveShape.CONE ? u * 2 : reach * .45;
                            double back = switch (school) {
                                case "guns_magic" -> 1.8;
                                case "sword_magic" -> 1.25;
                                case "card_magic" -> .32;
                                default -> .75;
                            };
                            m.rod(x * r, y * r, z - back, x * r * .35, y * r * .35, z,
                                    school.equals("card_magic") ? .16 : .08, .01, 0xff000000 | rgb);
                        }
                    }
                }
                m.glowRod(0, 0, z - .35, 0, 0, z, .08, .025, 0xfffaffff);
            });
            presets.put(id, preset);
        }
    }
}
