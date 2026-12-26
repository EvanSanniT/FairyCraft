package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.CrateBench.Step;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Bench pictures of the gem shop, the balance on screen and the Wayfarer's Lacrima; {@code FC_BENCH_GEMS=1}. */
final class GemBench {
    private GemBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_GEMS"));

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
            AutoBench.server(mc, "gamemode survival @a");
            AutoBench.server(mc, "time set 6000");
            AutoBench.server(mc, "gems give " + me + " 2750 bench1");
            mc.options.guiScale().set(2);
            mc.resizeDisplay();
        }, 14, "balance"));
        out.add(new Step(() -> mc.player.connection.sendCommand("shop"), 15, "shop"));
        // the first card of all: once to ask, twice to buy
        out.add(new Step(() -> press(mc, "cat"), 4, "sure"));
        out.add(new Step(() -> press(mc, "cat"), 15, "bought"));
        out.add(new Step(() -> press(mc, "lacrima"), 4, null));
        out.add(new Step(() -> press(mc, "lacrima"), 15, "bottom"));
        out.add(new Step(() -> {
            mc.setScreen(null);
            AutoBench.server(mc, "time set 18000");
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }, 40, "lacrima-front"));
        out.add(new Step(() -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK), 20, "lacrima-back"));
        out.add(new Step(() -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            AutoBench.server(mc, "gems take " + me + " 5000");
        }, 20, "in-hand-and-debt"));
        int[][] sizes = {{1280, 720, 3}, {1280, 720, 4}, {740, 480, 2}};
        for (int[] s : sizes) {
            out.add(new Step(() -> {
                mc.setScreen(null);
                mc.getWindow().setWindowed(s[0], s[1]);
                mc.options.guiScale().set(s[2]);
                mc.resizeDisplay();
            }, 20, "balance-" + s[0] + "-" + s[2]));
            out.add(new Step(() -> mc.player.connection.sendCommand("shop"), 15, "shop-" + s[0] + "-" + s[2]));
            out.add(new Step(() -> {
                for (int i = 0; i < 20; i++) mc.screen.mouseScrolled(0, 0, 0, -1);
            }, 4, "shop-end-" + s[0] + "-" + s[2]));
        }
        out.add(new Step(() -> {
            LookTab.section = LookTab.Section.PETS;
            mc.setScreen(PlayerMenuScreen.openLook(null));
        }, 12, "pets-page"));
        return out;
    }

    private static void press(Minecraft mc, String good) {
        if (mc.screen instanceof com.arcaneguilds.gem.client.GemShopScreen shop) shop.press(good);
    }
}
