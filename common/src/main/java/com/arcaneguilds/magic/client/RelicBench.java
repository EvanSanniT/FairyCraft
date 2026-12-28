package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.CrateBench.Step;
import com.arcaneguilds.relic.Relic;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Bench pictures of the numbered relics being shown off, and of their page; {@code FC_BENCH_RELICS=1}. */
final class RelicBench {
    private RelicBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_RELICS"));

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
        for (var r : Relic.values()) {
            if (r == Relic.MOON) out.add(new Step(() -> AutoBench.server(mc, "time set 18000"), 5, null));
            if (r == Relic.STAMP) out.add(new Step(() -> AutoBench.server(mc, "time set 6000"), 5, null));
            if (r != Relic.BELL && r != Relic.STAR) out.add(new Step(() -> {
                AutoBench.server(mc, "clear " + me);
                AutoBench.server(mc, "relics give " + me + " " + r.id());
            }, 10, null));
            else out.add(new Step(() -> AutoBench.server(mc, "item replace entity " + me + " weapon.mainhand with arcaneguilds:relic_" + r.id()), 10, null));
            out.add(new Step(() -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND), 45, r.id()));
            out.add(new Step(() -> {}, 85, null));
        }
        out.add(new Step(() -> mc.player.connection.sendCommand("relics"), 15, "page"));
        out.add(new Step(() -> mc.screen.mouseMoved(mc.screen.width / 2.0 - 60, mc.screen.height / 2.0 + 0), 8, "page-unseen"));
        return out;
    }
}
