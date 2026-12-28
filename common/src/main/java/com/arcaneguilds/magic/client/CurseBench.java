package com.arcaneguilds.magic.client;

import com.arcaneguilds.curse.Curse;
import com.arcaneguilds.magic.client.CrateBench.Step;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Bench pictures of the six cursed treasures by their owner's shoulder; {@code FC_BENCH_CURSES=1}. */
final class CurseBench {
    private CurseBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_CURSES"));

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
        for (var c : Curse.values()) {
            out.add(new Step(() -> AutoBench.server(mc, "clear " + me), 3, null));
            out.add(new Step(() -> AutoBench.server(mc, "item replace entity " + me + " weapon.mainhand with arcaneguilds:curse_" + c.id()), 10, null));
            out.add(new Step(() -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND), 60, c.id()));
        }
        return out;
    }
}
