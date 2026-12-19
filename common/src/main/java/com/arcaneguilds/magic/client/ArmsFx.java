package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;
import com.arcaneguilds.magic.client.fx.FxParticles.Style;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

/**
 * E3.3: the Edolas arms' looks, all through the shared toolkit (particles with the budget, hit flash, ground
 * ring, shake). Each arm has its own palette; none of them is magic, so they borrow no school's colours:
 * <ul>
 *   <li>Sealed Flame Blade: real orange flame in an arc, with embers.</li>
 *   <li>Air Shatter Cannon: a pale-cyan cone of streaks and puffs.</li>
 *   <li>Ten-Form Spear: a thrust line in the form's colour (fire orange, ice blue, anti-magic slate, ultimate gold).</li>
 *   <li>Shifting Greatsword: brass glints that grow with the combo.</li>
 *   <li>Conductor's Baton: teal notes (rings) drawn in or flung out.</li>
 *   <li>Rose Sword: rose petals on the struck mob, more for each stack.</li>
 * </ul>
 */
final class ArmsFx {
    private ArmsFx() {}

    static final int FLAME = 0xFF7A2E, FLAME_CORE = 0xFFD27A, AIR = 0xBFF4FF, ICE = 0x9BE8FF, ANTI = 0x5A5F73,
            GOLD = 0xFFD94A, BRASS = 0xD9B76A, TEAL = 0x8FE3C2, ROSE = 0xE8507A, ROSE_LIGHT = 0xFFB3C7;

    private static Style style(double speed, double spread, double up, float gravity, float size, int life, Sprite sprite, int rgb) {
        return new Style(SchoolFx.FIRE, speed, spread, up, gravity, .88f, size, life, life + 6, sprite, rgb);
    }

    private static final Style FLAME_ARC = style(.28, .55, .05, -.002f, .22f, 8, Sprite.FLAME, FLAME),
            EMBERS = style(.12, .9, .25, -.004f, .1f, 12, Sprite.EMBER, FLAME_CORE),
            AIR_STREAK = style(.9, .25, 0, 0, .18f, 6, Sprite.STREAK, AIR),
            AIR_PUFF = style(.35, .45, .05, 0, .3f, 10, Sprite.PUFF, 0xE8FBFF),
            BRASS_GLINT = style(.18, .8, .2, .002f, .16f, 10, Sprite.GLINT, BRASS),
            BATON_RING = style(.25, .6, .1, 0, .2f, 12, Sprite.RING, TEAL),
            PETAL = style(.1, .9, .3, .006f, .14f, 18, Sprite.CHIP, ROSE),
            COUNTER_RING = style(.45, .3, .05, 0, .24f, 14, Sprite.RING, ANTI),
            PETAL_LIGHT = style(.08, .9, .4, .005f, .1f, 18, Sprite.GLINT, ROSE_LIGHT);

    private static int spearRgb(String form) {
        return switch (form) {
            case "ice" -> ICE;
            case "anti_magic" -> ANTI;
            case "ultimate" -> GOLD;
            default -> FLAME;
        };
    }

    static void receive(CompoundTag t) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        String kind = t.getString("kind");
        int owner = t.getInt("owner"), hits = t.getInt("hits");
        boolean mine = mc.player != null && mc.player.getId() == owner;
        Vec3 at = new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
        Vec3 dir = new Vec3(t.getDouble("dx"), t.getDouble("dy"), t.getDouble("dz"));
        long cast = mc.level.getGameTime();
        switch (kind) {
            case "flame_sweep" -> {
                // An arc: bursts fanned left to right in front of the user.
                Vec3 side = dir.cross(new Vec3(0, 1, 0)).normalize();
                for (int i = -3; i <= 3; i++) {
                    Vec3 p = at.add(dir.scale(2.2)).add(side.scale(i * .55)).add(0, -.3 - Math.abs(i) * .05, 0);
                    burst(FLAME_ARC, 4, p, dir.add(side.scale(i * .15)), owner, cast, mine, false);
                }
                burst(EMBERS, 10, at.add(dir.scale(2.5)), new Vec3(0, 1, 0), owner, cast, mine, false);
                if (hits > 0) ImpactFx.armHit(at.add(dir.scale(2.5)), SchoolFx.FIRE, FLAME, true);
            }
            case "air_blast" -> {
                for (int i = 1; i <= 6; i++)
                    burst(AIR_STREAK, 4, at.add(dir.scale(i * 1.3)), dir, owner, cast, mine, false);
                burst(AIR_PUFF, 10, at.add(dir.scale(1.2)), dir, owner, cast, mine, true);
                ImpactFx.armHit(at.add(dir.scale(4)), SchoolFx.WIND, AIR, true);
            }
            case "mounted_cannon" -> {
                Vec3 heading = dir.normalize();
                burst(AIR_PUFF, 5, at, heading, owner, cast, mine, false);
                for (int i = 1; i <= 12; i++)
                    burst(AIR_STREAK, 2, at.add(dir.scale(i / 12.0)), heading, owner, cast, mine, false);
                if (hits > 0) ImpactFx.armHit(at.add(dir), SchoolFx.WIND, AIR, false);
            }
            case "greatsword_grow" -> {
                burst(BRASS_GLINT, 4 + hits * 3, at, dir, owner, cast, mine, false);
                ImpactFx.armHit(at, SchoolFx.SWORD_MAGIC, BRASS, hits >= 4);
            }
            case "baton_pull", "baton_push" -> {
                boolean pull = kind.equals("baton_pull");
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                    Vec3 p = pull ? at.add(out.scale(6)) : at.add(out.scale(1));
                    burst(BATON_RING, 3, p, pull ? out.reverse() : out, owner, cast, mine, false);
                }
                ImpactFx.armHit(at, SchoolFx.WIND, TEAL, true);
            }
            case "countermand" -> {
                // E3.7: the Chief of Staff's order: slate rings run out to the edge of its reach.
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8;
                    Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                    burst(COUNTER_RING, 2, at.add(out.scale(Math.max(2, hits * .5))), out, owner, cast, mine, false);
                }
                ImpactFx.armHit(at, SchoolFx.CARD_MAGIC, ANTI, true);
            }
            case "rose_petals" -> {
                burst(PETAL, 6 + hits * 4, at, new Vec3(0, 1, 0), owner, cast, mine, false);
                burst(PETAL_LIGHT, 4 + hits * 2, at, new Vec3(0, 1, 0), owner, cast, mine, false);
                ImpactFx.armHit(at, SchoolFx.CARD_MAGIC, ROSE, hits >= 3);
            }
            default -> {
                if (kind.startsWith("spear_form_")) {
                    int rgb = spearRgb(kind.substring("spear_form_".length()));
                    burst(style(.15, 1, .3, 0, .14f, 10, Sprite.GLINT, rgb), 12, at.add(0, 1, 0), new Vec3(0, 1, 0), owner, cast, mine, false);
                } else if (kind.startsWith("spear_")) {
                    String form = kind.substring("spear_".length());
                    int rgb = spearRgb(form);
                    Sprite sprite = switch (form) {
                        case "ice" -> Sprite.FLAKE;
                        case "anti_magic" -> Sprite.WISP;
                        case "ultimate" -> Sprite.STAR;
                        default -> Sprite.FLAME;
                    };
                    var line = style(.05, .15, 0, 0, form.equals("ultimate") ? .26f : .18f, 8, sprite, rgb);
                    for (int i = 1; i <= 10; i++) burst(line, 3, at.add(dir.scale(i)), dir, owner, cast, mine, false);
                    if (hits > 0) ImpactFx.armHit(at.add(dir.scale(4)), form.equals("ice") ? SchoolFx.ICE_MAKE : SchoolFx.FIRE,
                            rgb, form.equals("ultimate"));
                }
            }
        }
    }

    private static void burst(Style s, int n, Vec3 at, Vec3 dir, int owner, long cast, boolean mine, boolean heavy) {
        var cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        MagicFx.PARTICLES.burst(s, n, at.x, at.y, at.z, dir.x, dir.y, dir.z, cam.distanceTo(at), owner, cast, mine, heavy);
    }
}
