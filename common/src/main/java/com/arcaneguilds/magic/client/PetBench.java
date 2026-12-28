package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.CrateBench.Step;
import com.arcaneguilds.pet.PetKind;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Bench pictures of the pets: following, standing still, their tricks, names, hiding and their page; {@code FC_BENCH_PETS=1}, or {@code egg} for those of the Mystery Egg. */
final class PetBench {
    private PetBench() {}

    private static final boolean EGG = "egg".equals(System.getenv("FC_BENCH_PETS"));
    static final boolean ONLY = EGG || "1".equals(System.getenv("FC_BENCH_PETS"));

    private static List<Step> steps;
    private static int at = -1, wait;
    private static BlockPos home;

    static boolean tick(Minecraft mc, Path dir) {
        if (steps == null) {
            home = BlockPos.containing(LookBench.origin());
            steps = plan(mc);
        }
        if (at >= 0 && --wait > 0) return false;
        if (at >= 0 && steps.get(at).name() != null) CrateBench.shoot(mc, dir, steps.get(at).name());
        if (++at >= steps.size()) return true;
        steps.get(at).act().run();
        wait = steps.get(at).ticks();
        return false;
    }

    private static void server(Minecraft mc, String cmd) {
        AutoBench.server(mc, cmd);
    }

    private static List<Step> plan(Minecraft mc) {
        var out = new ArrayList<Step>();
        String me = mc.player.getGameProfile().getName();
        out.add(new Step(() -> {
            server(mc, "kill @e[type=armor_stand]");
            server(mc, "gamemode creative @a");
            server(mc, "time set 6000");
            server(mc, "pet give " + me + " all");
            mc.options.guiScale().set(2);
            mc.resizeDisplay();
        }, 20, null));
        if (EGG) {
            out.add(new Step(() -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server(mc, "pet take " + me + " bat");
                look(mc, 0, 0, 0, 0, 24);
                server(mc, "give " + me + " arcaneguilds:mystery_egg[custom_data={warmth:{night:1000}}]");
            }, 1, null));
            for (int i = 0; i < 24; i++) {
                int shot = i;
                out.add(new Step(() -> {}, 5, String.format(Locale.ROOT, "egg-%02d", shot)));
            }
        }
        for (var kind : PetKind.values()) {
            if (EGG && !kind.hatches()) continue;
            boolean night = kind.ordinal() % 2 == 1;
            out.add(new Step(() -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                server(mc, "time set " + (night ? 18000 : 6000));
                look(mc, 0, 0, 0, 0, 28);
                ClientPayloads.intent("pet", "out|" + kind.id());
            }, 12, null));
            // walk away and turn round, so it follows and comes to stand in front of the camera
            out.add(new Step(() -> look(mc, 0, 0, 5, 0, 24), 8, kind.id() + "-0-come"));
            out.add(new Step(() -> look(mc, 0, 0, 5, 180, 24), 14, kind.id() + "-1-walk"));
            out.add(new Step(() -> aim(mc, 24), 105, kind.id() + "-2-idle"));
            out.add(new Step(() -> ClientPayloads.intent("pet", "trick|" + mc.player.getId()), 14, kind.id() + "-3-trick"));
            out.add(new Step(() -> {}, 18, kind.id() + "-4-trick"));
            out.add(new Step(() -> {}, 40, null));
        }
        if (EGG) return page(mc, out);
        // from behind, with a name; then the PvP zone takes it away and gives it back
        out.add(new Step(() -> {
            server(mc, "time set 6000");
            ClientPayloads.intent("pet", "out|cat");
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }, 10, null));
        out.add(new Step(() -> ClientPayloads.intent("pet", "name|Biscuit"), 30, "named"));
        out.add(new Step(() -> server(mc, String.format(Locale.ROOT, "execute in %s run zone create pet_bench pvp %d %d %d %d %d %d",
                mc.level.dimension().location(), home.getX() - 6, home.getY() - 3, home.getZ() - 6, home.getX() + 6, home.getY() + 9, home.getZ() + 12)), 30, "zone-hidden"));
        out.add(new Step(() -> server(mc, "zone remove pet_bench"), 40, "zone-still-hidden"));
        out.add(new Step(() -> {}, 45, "zone-back"));
        out.add(new Step(() -> LedgerEffects.setLow(true), 90, "reduced-motion"));
        out.add(new Step(() -> LedgerEffects.setLow(false), 5, null));
        return page(mc, out);
    }

    private static List<Step> page(Minecraft mc, List<Step> out) {
        int[][] sizes = {{1280, 720, 2}, {1280, 720, 3}, {1280, 720, 4}, {740, 480, 2}};
        for (int[] s : sizes) {
            out.add(new Step(() -> {
                mc.setScreen(null);
                mc.getWindow().setWindowed(s[0], s[1]);
                mc.options.guiScale().set(s[2]);
                mc.resizeDisplay();
            }, 20, null));
            out.add(new Step(() -> {
                LookTab.section = LookTab.Section.PETS;
                LookTab.scroll = 0;
                mc.setScreen(PlayerMenuScreen.openLook(null));
            }, 12, "page-" + s[0] + "-" + s[2]));
        }
        return out;
    }

    private static void look(Minecraft mc, double dx, double dy, double dz, float yaw, float pitch) {
        server(mc, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.0f %.0f", home.getX() + .5 + dx, home.getY() + dy, home.getZ() + dz, yaw, pitch));
        AutoBench.aim(yaw, pitch);
    }

    /** Turns to the pet. */
    private static void aim(Minecraft mc, float pitch) {
        var at = PetFx.where(mc.player.getId());
        if (at == null) return;
        var d = at.subtract(mc.player.position());
        AutoBench.aim((float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch);
    }
}
