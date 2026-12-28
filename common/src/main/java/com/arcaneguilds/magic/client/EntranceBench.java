package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.CrateBench.Step;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Bench pictures of the eight grand entrances, four of each; {@code FC_BENCH_ENTRANCES=1}. */
final class EntranceBench {
    private EntranceBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_ENTRANCES"));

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

    private static List<Step> plan(Minecraft mc) {
        var out = new ArrayList<Step>();
        String me = mc.player.getGameProfile().getName();
        out.add(new Step(() -> {
            AutoBench.server(mc, "kill @e[type=armor_stand]");
            AutoBench.server(mc, "gamemode survival @a");
            AutoBench.server(mc, "time set 6000");
            mc.options.guiScale().set(2);
            mc.resizeDisplay();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            AutoBench.aim(0, -8);
        }, 20, null));
        out.add(new Step(() -> {
            AutoBench.server(mc, "clear " + me);
            mc.options.hideGui = true;
        }, 60, null));
        for (var s : SpellStyles.all()) if (s.category() == Wardrobe.Category.STYLE_ENTRANCE) {
            out.add(new Step(() -> EntranceFx.play(mc.player.getId(), s.id(), mc.player.position(), mc.player.getYRot()), 8, s.shape() + "-1"));
            out.add(new Step(() -> {}, 5, s.shape() + "-2"));
            out.add(new Step(() -> {}, 12, s.shape() + "-3"));
            out.add(new Step(() -> {}, 12, s.shape() + "-4"));
            out.add(new Step(() -> {}, 40, null));
        }
        out.add(new Step(() -> mc.options.hideGui = false, 5, null));
        return out;
    }
}
