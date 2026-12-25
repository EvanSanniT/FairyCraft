package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.LedgerEffects.Mesh;
import com.arcaneguilds.magic.client.LedgerEffects.Track;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Evan (Dec 24): every magic should look like it does in the show. Spells that make a thing (a hammer of ice, a stone
 * fist, a snow tiger) show that thing, as a {@link VoxelModel} from {@code tools/art/voxel/conjure.py}, instead of a
 * bundle of loose shapes. The table says which model a spell calls up and how it moves:
 *
 * <pre>
 * fly      leaves the hand and flies to the target; creatures beat their wings
 * spin     flies while turning like a thrown disc
 * run      gallops along the ground to the target
 * thrust   shoots out of the hand, stops at the target and draws back
 * chop     swung over the head and brought down in front of the mage
 * sweep    swung flat from right to left
 * slam     comes down on the target from above, with nobody holding it
 * rise     bursts out of the ground at the target (several: over the whole area)
 * drop     falls out of the sky onto the target (several: over the whole area)
 * stand    a wall in front of the mage
 * around   a ring of them turning round the mage or the spot
 * enclose  closes round the target
 * shoot    held at the shoulder, fires what its last column names
 * </pre>
 *
 * A wind-up builds the thing up in the hand. Impacts, sounds, seals and numbers stay as they were.
 */
final class ConjureFx {
    private ConjureFx() {}

    record Line(String model, String motion, double scale, int count, String shot) {}

    private static final Map<String, Line> TABLE = new HashMap<>();

    // spell                               model            motion   scale  n  shot
    private static final String LINES = """
            ice_make_battle_axe                 ice_axe          sweep    1.6    1
            ice_make_cold_excalibur             ice_sword        chop     1.7    1
            ice_make_eagle                      ice_eagle        fly      1.0    5
            ice_make_hammer                     ice_hammer       slam     1.7    1
            ice_make_ice_geyser                 ice_spikes       rise     1.5    3
            ice_make_ice_impact                 ice_hammer       slam     2.6    1
            ice_make_prison                     ice_cage         enclose  1.25   1
            ice_make_super_freeze_arrow         ice_bow          shoot    1.0    1  ice_arrow
            iced_shell                          ice_coffin       enclose  1.25   1
            pool_b_ice_make_arrows              ice_arrow        fly      1.0    7
            pool_b_ice_make_cocoon              ice_cocoon       stand    1.25   1
            pool_b_ice_make_cold_slicer         ice_crescent     fly      1.3    4
            pool_b_ice_make_crescent_blades     ice_crescent     spin     1.4    2
            pool_b_ice_make_death_scythe        ice_scythe       sweep    1.7    1
            pool_b_ice_make_floor               ice_floor        rise     1.3    1
            pool_b_ice_make_gungnir             ice_gungnir      rise     2.2    1
            pool_b_ice_make_heavy_knights       ice_knight       run      1.0    3
            pool_c_permafrost_stomp             ice_spikes       rise     1.0    7
            pool_p8_ice_make_cannon             ice_cannon       shoot    1.1    1  ice_ball
            pool_p8_ice_make_diamond_cage       ice_diamond      enclose  1.3    1
            pool_p8_ice_make_fishnet            ice_net          rise     1.4    1
            pool_p8_ice_make_knuckle            ice_knuckle      rise     1.0    5
            pool_p8_ice_make_mouse              ice_mouse        run      1.5    3
            pool_p8_ice_make_rampart            ice_rampart      stand    1.15   1
            pool_p8_ice_make_saucer             ice_saucer       spin     2.0    1
            pool_p8_ice_make_snow_tiger         ice_tiger        run      1.1    1
            pool_p8_ice_make_titan_feet         ice_foot         drop     1.3    2
            pool_p8_ice_make_wall               ice_wall         stand    1.0    1

            boulder_throw                       earth_boulder    fly      1.3    1
            iron_rock_fist                      earth_fist       thrust   1.6    1
            iron_rock_powder_explosion          earth_boulder    fly      .6     6
            iron_rock_spikes                    earth_spikes     rise     1.4    1
            iron_rock_wall                      earth_wall       stand    1.05   1
            iron_rock_wall_continuous_formation earth_wall       around   .85    5
            item_earth_basalt_litany            earth_pillar     fly      .7     1
            item_earth_bead_circle              earth_beads      around   2.0    1
            item_earth_earthen_sanctuary        earth_dome       rise     1.2    1
            item_earth_granite_flick            earth_boulder    fly      .45    1
            item_earth_iron_bead_barrage        earth_bead       drop     1.3    9
            item_earth_last_bead                earth_bead       slam     5.0    1
            item_earth_masons_tap               earth_slab       fly      .55    1
            item_earth_pillar_litany            earth_pillar     rise     1.0    3
            item_earth_quarry_shock             earth_spikes     rise     .8     5
            item_earth_slate_shards             earth_spikes     rise     .9     3
            item_earth_stonefall_verse          earth_slab       drop     .8     3
            item_earth_tablet_bulwark           earth_tablet     stand    1.25   3
            pool_b_basalt_enclosure             earth_pillar     stand    .95    5
            pool_b_basalt_half_dome             earth_dome       rise     1.3    1
            pool_b_bedrock_stamp                earth_slab       drop     1.6    1
            pool_b_boulder_coil                 earth_boulder    fly      .7     3
            pool_b_falling_slabs                earth_slab       drop     1.1    6
            pool_b_gravel_bolt                  earth_boulder    fly      .35    5
            pool_b_shale_screen                 earth_tablet     around   .9     5
            pool_b_stone_rib                    earth_spikes     rise     1.0    6
            rock_avalanche                      earth_boulder    drop     .9     9
            rock_mountain                       earth_spikes     rise     2.4    1
            rumbling_mt_fuji                    earth_fuji       rise     1.3    1
            supreme_king_rock_crush             earth_boulder    drop     3.4    1
            talus                               earth_knuckle    rise     1.3    1

            item_wind_cyclone_reap              wind_scythe      sweep    1.9    1
            item_wind_eye_of_the_scythe         wind_scythe      sweep    1.9    1
            item_wind_rising_harvest            wind_scythe      chop     1.7    1
            item_wind_scythe_draft              wind_scythe      spin     1.2    1

            bolt_spear                          bolt_spear       fly      1.4    1
            thunder_palace                      thunder_lacrima  around   1.3    8
            pool_c_thunder_drum                 thunder_drum     around   1.2    4
            """;

    static {
        for (String line : LINES.split("\n")) {
            if (line.isBlank()) continue;
            String[] c = line.trim().split("\\s+");
            TABLE.put("arcaneguilds:" + c[0], new Line(c[1], c[2], Double.parseDouble(c[3]), Integer.parseInt(c[4]), c.length > 5 ? c[5] : ""));
        }
    }

    /** For tests: every spell that calls something up. */
    static Map<String, Line> table() { return TABLE; }

    static Line of(String move) { return TABLE.get(move); }

    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final PoseStack STACK = new PoseStack();
    private static Mesh mesh;
    private static double age;
    private static float alpha;

    /** Draws the spell's thing. False when the spell has none, so that its usual look is drawn. */
    static boolean draw(Mesh m, Track t, double u, double len, boolean tell, Vec3 camera, double partialAge) {
        var line = TABLE.get(t.move().id());
        if (line == null) return false;
        var model = VoxelModel.get("conjure", line.model);
        if (model == null) return false;
        mesh = m;
        age = partialAge;
        var level = Minecraft.getInstance().level;
        Entity owner = level == null ? null : level.getEntity(t.owner());
        boolean vertical = Math.abs(m.forward().y) > .85;
        Vec3 fwd = m.forward();
        if (vertical && owner != null) fwd = Vec3.directionFromRotation(0, owner.getYRot());
        float base = line.model.startsWith("ice_") ? .93f : 1;
        if (tell) return windup(line, model, m.origin(), fwd, u, base);
        // Shrinks away over the last fifth, instead of vanishing.
        double out = Math.clamp((1 - u) * 5, 0, 1);
        alpha = (float) (base * Math.min(1, out + .25));
        double k = line.scale * (.4 + .6 * out);
        double floor = owner != null ? owner.getY() - camera.y : m.origin().y - 1.62;
        Vec3 flat = new Vec3(fwd.x, 0, fwd.z);
        flat = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 side = flat.cross(UP);
        Vec3 end = m.origin().add(m.forward().scale(len));
        // The middle of the area: the spot itself, or what a strike that starts at the eye reached.
        boolean reached = !vertical && len > 1.6;
        Vec3 spot = vertical ? m.origin() : reached ? new Vec3(end.x, Math.max(floor, end.y - 1.1), end.z) : m.origin();
        if (reached && Math.abs(spot.y - floor) < 1.2) spot = new Vec3(spot.x, floor, spot.z);
        double spread = Math.max(1.2, vertical || !reached ? t.size() : 1.6);
        switch (line.motion) {
            case "fly", "spin" -> {
                double go = Math.min(1, u * 1.12);
                for (int i = 0; i < line.count; i++) {
                    double off = i - (line.count - 1) / 2.0, late = Math.abs(off) * .9;
                    double fan = Math.sin(Math.PI * Math.min(1, go * .95 + .05)) * .75 + .12;
                    Vec3 at = m.origin().add(m.forward().scale(Math.max(0, len * go - late)))
                            .add(m.right().scale(off * fan)).add(0, (i % 2 == 0 ? .18 : -.14) * fan * line.count, 0);
                    double grow = Math.min(1, .35 + age * .25);
                    begin(at, m.forward(), k * grow);
                    if (line.motion.equals("spin")) STACK.mulPose(Axis.YP.rotationDegrees((float) (age * 46 + i * 90)));
                    if (model.flags.contains("up")) STACK.mulPose(Axis.XP.rotationDegrees(90));
                    else if (line.model.equals("earth_boulder")) STACK.mulPose(Axis.XP.rotationDegrees((float) (-age * 24 + i * 50)));
                    put(model, i);
                }
            }
            case "run" -> {
                for (int i = 0; i < line.count; i++) {
                    double off = i - (line.count - 1) / 2.0;
                    double go = Math.clamp(u * 1.2 - Math.abs(off) * .08, 0, 1);
                    Vec3 at = new Vec3(m.origin().x, floor, m.origin().z).add(flat.scale(.6 + Math.max(.6, len - .6) * go - Math.abs(off) * .5))
                            .add(side.scale(off * 1.35));
                    begin(at, flat, k * Math.min(1, .4 + age * .3));
                    put(model, i);
                }
            }
            case "thrust" -> {
                double go = u < .35 ? ease(u / .35) : 1 - .25 * ease((u - .35) / .65);
                begin(m.origin().add(m.forward().scale(Math.max(.4, (len - .6) * go))), m.forward(), k);
                put(model, 0);
            }
            case "chop" -> {
                double swing = ease(Math.min(1, u / .42));
                begin(m.origin().add(flat.scale(.35)).add(0, -.25, 0), flat, k);
                STACK.mulPose(Axis.XP.rotationDegrees((float) (-55 + 160 * swing)));
                put(model, 0);
            }
            case "sweep" -> {
                double swing = ease(Math.min(1, u / .5));
                boolean whirl = t.move().shape().equals("burst");    // all the way round the mage, not just across
                Vec3 mage = owner == null ? m.origin() : owner.position().subtract(camera).add(0, 1.05, 0);
                begin(whirl ? mage : m.origin().add(flat.scale(.25)).add(0, -.35, 0), flat, k);
                STACK.mulPose(Axis.YP.rotationDegrees((float) (-115 + (whirl ? 480 : 230) * swing)));
                STACK.mulPose(Axis.XP.rotationDegrees(88));
                put(model, 0);
            }
            case "slam" -> {
                double down = u < .38 ? Math.pow(u / .38, 2.2) : 1;
                Vec3 to = new Vec3(spot.x, floor(spot, floor, vertical), spot.z);
                if (model.flags.contains("up")) {
                    double arm = 25 / 16.0 * line.scale;
                    begin(to.subtract(flat.scale(arm)).add(0, .3 * line.scale, 0), flat, k);
                    STACK.mulPose(Axis.XP.rotationDegrees((float) (-28 + 116 * down)));
                } else begin(to.add(0, .25 * line.scale + 7 * (1 - down), 0), flat, k);
                put(model, 0);
            }
            case "rise" -> {
                for (int i = 0; i < line.count; i++) {
                    Vec3 at = scatter(spot, flat, side, spread, i, line.count);
                    double born = line.count == 1 ? 0 : i * .32 / line.count;
                    double up = Math.clamp((u - born) / .2, 0, 1);
                    if (up <= 0) continue;
                    double pop = up < 1 ? 1.12 * ease(up) : 1 + .12 * Math.max(0, 1 - (u - born - .2) * 8);
                    double fit = line.count == 1 && spread > 2.4 ? line.scale * spread / 3.2 : line.scale;
                    begin(new Vec3(at.x, floor(at, floor, vertical), at.z), turned(flat, i * 70), fit * (.4 + .6 * out) * (line.count == 1 ? 1 : .8 + .1 * (i * 7 % 5)));
                    STACK.scale(1, (float) Math.max(.02, pop), 1);
                    put(model, i);
                }
            }
            case "drop" -> {
                for (int i = 0; i < line.count; i++) {
                    Vec3 at = scatter(spot, flat, side, spread, i, line.count);
                    double born = line.count == 1 ? 0 : i * .45 / line.count, fall = Math.clamp((u - born) / .3, 0, 1);
                    if (u < born) continue;
                    double high = 9 * (1 - fall * fall), rest = model.flags.contains("feet") ? 0 : .35 * line.scale;
                    begin(new Vec3(at.x, floor(at, floor, vertical) + high + rest, at.z), turned(flat, model.flags.contains("feet") ? 0 : i * 67), k);
                    if (fall < 1 && !model.flags.contains("feet")) STACK.mulPose(Axis.XP.rotationDegrees((float) (age * 17 + i * 40)));
                    put(model, i);
                }
            }
            case "stand" -> {
                double up = ease(Math.min(1, age / 4));
                double wide = line.scale * Math.max(.7, t.size() / 1.6);
                Vec3 foot = m.origin().add(0, -com.arcaneguilds.magic.IceGuard.HEIGHT, 0);
                foot = new Vec3(foot.x, Math.min(foot.y, floor + .02), foot.z);
                for (int i = 0; i < line.count; i++) {
                    double off = i - (line.count - 1) / 2.0, gap = 2.0 * Math.max(1, t.size()) / line.count;
                    begin(foot.add(side.scale(off * gap)), flat, wide * (line.count > 1 ? .75 : 1) * (.4 + .6 * out));
                    STACK.scale(1, (float) Math.max(.02, up), 1);
                    put(model, i);
                }
            }
            case "around" -> {
                boolean ring = line.count == 1, wall = model.flags.contains("feet");
                double r = ring ? 0 : Math.max(1.8, spread * .8), in = ease(Math.min(1, age / 5));
                Vec3 mid = vertical || !reached ? m.origin() : spot;
                for (int i = 0; i < line.count; i++) {
                    double a = Math.PI * 2 * i / line.count + (wall ? 0 : age * .05);
                    Vec3 dir = new Vec3(Math.sin(a), 0, Math.cos(a));
                    double lift = wall ? 0 : 1.1 + (line.model.equals("thunder_lacrima") ? 2.2 : 0) + .12 * Math.sin(age * .2 + i);
                    begin(mid.add(dir.scale(r * in)).add(0, lift, 0), dir, k * (ring ? Math.max(1, spread / 2.6) * in : 1));
                    if (wall) STACK.scale(1, (float) Math.max(.02, in), 1);
                    if (ring) STACK.mulPose(Axis.YP.rotationDegrees((float) (age * 9)));
                    put(model, i);
                }
            }
            case "enclose" -> {
                double shut = ease(Math.min(1, age / 4));
                Vec3 at = vertical ? m.origin() : end;
                begin(new Vec3(at.x, floor(at.add(0, -1.1, 0), floor, vertical), at.z), flat, k);
                STACK.scale((float) (1.7 - .7 * shut), (float) Math.max(.05, shut), (float) (1.7 - .7 * shut));
                put(model, 0);
            }
            case "shoot" -> {
                double kick = Math.max(0, 1 - age / 5);
                Vec3 hold = m.origin().add(side.scale(.28)).add(0, -.12, 0).add(flat.scale(.55 - .35 * kick));
                begin(hold, m.forward(), k);
                if (line.model.equals("ice_cannon")) STACK.mulPose(Axis.XP.rotationDegrees((float) (-14 * kick)));
                var arrow = model.bones.get("arrow");
                model.reset();
                if (arrow != null) arrow.visible = false;
                SpiritFx.draw(model, STACK, m.canvas().light(), 0xFFFFFF, alpha, true);
                var shot = VoxelModel.get("conjure", line.shot);
                if (shot != null) {
                    begin(m.origin().add(m.forward().scale(.8 + (len - .8) * Math.min(1, u * 1.15))), m.forward(), k * 1.25);
                    if (shot.flags.contains("up")) STACK.mulPose(Axis.XP.rotationDegrees(90));
                    put(shot, 0);
                }
            }
            default -> { return false; }
        }
        return true;
    }

    /** The ground under an area: its own height when the spell gave one, the mage's floor otherwise. */
    private static double floor(Vec3 at, double floor, boolean given) {
        return given || Math.abs(at.y - floor) > 1.3 ? at.y : floor;
    }

    private static Vec3 scatter(Vec3 spot, Vec3 flat, Vec3 side, double r, int i, int n) {
        if (n == 1 || i == 0) return spot;
        double a = i * 2.39996, q = r * Math.sqrt((double) i / n) * .95;
        return spot.add(flat.scale(Math.cos(a) * q)).add(side.scale(Math.sin(a) * q));
    }

    private static Vec3 turned(Vec3 v, double degrees) {
        return v.yRot((float) Math.toRadians(degrees));
    }

    private static double ease(double x) {
        x = Math.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** The thing takes shape in the mage's hands. Things that come out of the ground or sky keep the usual wind-up. */
    private static boolean windup(Line line, VoxelModel model, Vec3 hand, Vec3 fwd, double u, float base) {
        if (switch (line.motion) { case "rise", "drop", "stand", "around", "enclose", "slam" -> true; default -> false; }) return false;
        double size = Math.min(1, line.scale) * (model.flags.contains("up") ? .45 : .4) * (.25 + .75 * ease(u));
        if (line.motion.equals("shoot")) size *= 2;
        alpha = (float) (base * (.35 + .6 * u));
        begin(hand.add(fwd.scale(.2)), fwd, size);
        if (model.flags.contains("up")) STACK.mulPose(Axis.ZP.rotationDegrees((float) (24 * Math.sin(age * .5))));
        else if (!line.motion.equals("shoot")) STACK.mulPose(Axis.YP.rotationDegrees((float) (age * 18)));
        if (model.flags.contains("feet")) STACK.translate(0, -.6, 0);
        put(model, 0);
        return true;
    }

    /** Stands the stack at a point, facing {@code fwd}, in the model's own space (16 units to a block, y down, front -z). */
    private static void begin(Vec3 at, Vec3 fwd, double scale) {
        while (!STACK.clear()) STACK.popPose();
        mesh.canvas().copyPose(STACK);
        STACK.pushPose();
        STACK.translate(at.x, at.y, at.z);
        double flat = Math.hypot(fwd.x, fwd.z);
        STACK.mulPose(Axis.YP.rotation((float) (Math.atan2(fwd.x, fwd.z) + Math.PI)));
        STACK.mulPose(Axis.XP.rotation((float) Math.atan2(fwd.y, flat)));
        float s = (float) scale;
        STACK.scale(-s, -s, s);
    }

    /** Poses and draws the model at the stack: creatures and buildings by their feet, everything else by its middle or grip. */
    private static void put(VoxelModel model, int i) {
        STACK.pushPose();
        STACK.scale(model.scale, model.scale, model.scale);
        if (model.flags.contains("feet")) STACK.translate(0, -24 / 16.0, 0);
        move(model, age + i * 3.7);
        SpiritFx.draw(model, STACK, mesh.canvas().light(), 0xFFFFFF, alpha, true);
        STACK.popPose();
    }

    /** Wings beat, legs gallop, tails stream. */
    private static void move(VoxelModel m, double t) {
        m.reset();
        double beat = .75 * Math.sin(t * .85);
        m.turn("wing_r", 0, 0, beat);
        m.turn("wing_l", 0, 0, -beat);
        for (int i = 0; i < 4; i++) m.turn("leg" + i, .95 * Math.sin(t * 1.15 + (i < 2 ? 0 : 2.4) + (i % 2) * .35), 0, 0);
        if (m.bones.containsKey("leg0") && m.bones.containsKey("body") && !m.bones.containsKey("wing_r")) {
            m.turn("body", .1 * Math.sin(t * 1.15), 0, 0);
            m.move("body", 0, -1.2 * Math.abs(Math.sin(t * .6)), 0);
        }
        m.turn("right_leg", .8 * Math.sin(t * .8), 0, 0);
        m.turn("left_leg", -.8 * Math.sin(t * .8), 0, 0);
        for (int i = 0; i < 6; i++) {
            m.turn("tail" + i, .1 * Math.sin(t * .5 - i * .7), .1 * Math.sin(t * .4 - i * .8), 0);
            m.turn("tl" + i, .12 * Math.sin(t * .6 - i * .7), .1 * Math.sin(t * .4 - i), 0);
        }
        m.turn("jaw", .25 + .2 * Math.sin(t * .4), 0, 0);
    }
}
