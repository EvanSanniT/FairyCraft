package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.client.CrateBench.Step;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Bench pictures of the spell styles, from the side, and of their page; {@code FC_BENCH_STYLES=1}. */
final class StyleBench {
    private StyleBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_STYLES"));

    /** Move, colour, circle, trail, burst, and how hurt the mage is. */
    private static final String[][] SHOWS = {
            {"purple_rain", "", "", "", ""},
            {"purple_rain", "sakura", "rose_window", "petals", "petal_storm"},
            {"purple_rain", "sea_glass", "crystal", "bubbles", "ice_bloom"},
            {"ice_make_lance", "gold_leaf", "clockwork", "coins", "jackpot"},
            {"ice_make_lance", "sunset", "score", "notes", "confetti"},
            {"purple_rain", "seven_lacrima", "star_map", "stardust", "fireworks"},
            {"ice_make_lance", "royal_violet", "dragon_eye", "hearts", "jupiter"},
            {"purple_rain", "", "moons", "butterflies", "feathers"},
            {"ice_make_lance", "blood_moon", "", "moonlets", "thunderclap"},
            {"purple_rain", "last_stand", "star_map", "snow", "night_moths"},
            {"purple_rain", "last_stand", "star_map", "snow", "night_moths", "hurt"},
            {"ice_make_lance", "starlight", "moons", "stardust", "fireworks", "night"}};

    private static List<Step> steps;
    private static int at = -1, wait;

    static boolean tick(Minecraft mc, Path dir) {
        if (steps == null) steps = plan(mc);
        if (at >= 0 && --wait > 0) return false;
        if (at >= 0 && steps.get(at).name() != null) CrateBench.shoot(mc, dir, steps.get(at).name());
        if (++at >= steps.size()) return true;
        steps.get(at).act().run();
        wait = steps.get(at).ticks();
        return false;
    }

    private static Entity mage(Minecraft mc) {
        for (var e : mc.level.entitiesForRendering()) if (e instanceof ArmorStand s && s.getTags().isEmpty() && s.isAlive()) return s;
        return mc.player;
    }

    private static void send(Minecraft mc, String[] show, String phase, int ticks, boolean finish) {
        var mage = mage(mc);
        Vec3 eye = mage.position().add(0, 1.5, 0), end = eye.add(3.4, -.3, 4.8), from = phase.equals("hit") ? end : eye;
        var move = MagicKits.def("arcaneguilds:" + show[0]);
        var t = new CompoundTag();
        t.putString("move", move.id());
        t.putString("phase", phase);
        t.putInt("owner", mage.getId());
        t.putLong("stamp", mc.level.getGameTime());
        t.putDouble("x", from.x);
        t.putDouble("y", from.y);
        t.putDouble("z", from.z);
        t.putDouble("u", end.x);
        t.putDouble("v", end.y);
        t.putDouble("w", end.z);
        t.putInt("ticks", ticks);
        t.putDouble("size", 1);
        t.putFloat("dmg", 14);
        if (finish) t.putBoolean("finish", true);
        LedgerEffects.receive(t);
    }

    private static List<Step> plan(Minecraft mc) {
        var out = new ArrayList<Step>();
        out.add(new Step(() -> {
            AutoBench.server(mc, "kill @e[type=armor_stand]");
            AutoBench.server(mc, "gamemode creative @a");
            AutoBench.server(mc, "effect give @a night_vision infinite 0 true");
            AutoBench.server(mc, "time set 6000");
            AutoBench.server(mc, "fc magic set @p fire");
            AutoBench.server(mc, "execute at @p run summon armor_stand ~-7 ~ ~-2.8 {NoGravity:1b,ShowArms:1b,Rotation:[-40f,0f]}");
            mc.options.guiScale().set(2);
            mc.options.fov().set(60);
            mc.resizeDisplay();
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            AutoBench.aim(90, 6);
        }, 60, null));
        for (int i = 0; i < SHOWS.length; i++) {
            var show = SHOWS[i];
            String name = String.format("%02d-", i), mood = show.length > 5 ? show[5] : "";
            out.add(new Step(() -> {
                AutoBench.server(mc, "time set " + (mood.equals("night") ? 18000 : 6000));
                AutoBench.server(mc, "data merge entity @e[type=armor_stand,limit=1] {Health:" + (mood.equals("hurt") ? "3" : "20") + "f}");
            }, 30, null));
            out.add(new Step(() -> {
                WardrobeClient.setBenchLook(mage(mc).getId(), Wardrobe.Look.UNKNOWN.withStyle(new SpellStyles.Picks(
                        id("colour", show[1]), id("circle", show[2]), id("trail", show[3]), id("burst", show[4]))));
                send(mc, show, "tell", 14, false);
            }, 12, name + "circle"));
            out.add(new Step(() -> send(mc, show, "strike", 12, false), 8, name + "flight"));
            out.add(new Step(() -> {}, 4, null));
            out.add(new Step(() -> send(mc, show, "hit", 1, true), 8, name + "burst-1"));
            out.add(new Step(() -> {}, 9, name + "burst-2"));
            out.add(new Step(() -> {}, 40, null));
        }
        for (int[] s : new int[][] {{1280, 720, 2}, {1280, 720, 3}, {740, 480, 2}}) {
            out.add(new Step(() -> {
                mc.setScreen(null);
                mc.options.hideGui = false;
                AutoBench.server(mc, "fc cosmetic give @p style_colour_sunset");
                for (String id : new String[] {"style_circle_rose_window", "style_trail_petals", "style_burst_fireworks"}) AutoBench.server(mc, "fc cosmetic give @p " + id);
                mc.getWindow().setWindowed(s[0], s[1]);
                mc.options.guiScale().set(s[2]);
                mc.resizeDisplay();
            }, 20, null));
            out.add(new Step(() -> {
                LookTab.section = LookTab.Section.SPELLS;
                LookTab.scroll = 0;
                mc.setScreen(PlayerMenuScreen.openLook(null));
                if (s[0] == 1280 && s[2] == 2) for (String id : new String[] {"style_colour_sunset", "style_circle_rose_window", "style_trail_petals", "style_burst_fireworks"})
                    WardrobeClient.equip(id);
            }, 33, "page-" + s[0] + "-" + s[2] + "-a"));
            out.add(new Step(() -> {}, 14, "page-" + s[0] + "-" + s[2] + "-b"));
            out.add(new Step(() -> LookTab.scroll = 150, 14, "page-" + s[0] + "-" + s[2] + "-c"));
        }
        return out;
    }

    private static String id(String kind, String shape) {
        return shape.isEmpty() ? "" : "style_" + kind + "_" + shape;
    }
}
