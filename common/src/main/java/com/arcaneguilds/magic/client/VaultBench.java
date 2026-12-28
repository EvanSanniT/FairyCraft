package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.CrateBench.Step;
import com.arcaneguilds.quest.HiddenVault;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Bench pictures of the Pandemonium dungeon and its page; {@code FC_BENCH_VAULT=1}. */
final class VaultBench {
    private VaultBench() {}

    static final boolean ONLY = "1".equals(System.getenv("FC_BENCH_VAULT"));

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

    private static void server(Minecraft mc, Consumer<ServerPlayer> what) {
        var s = mc.getSingleplayerServer();
        s.execute(() -> what.accept(s.getPlayerList().getPlayers().getFirst()));
    }

    private static void look(Minecraft mc, double dx, double dy, double dz, float yaw, float pitch) {
        server(mc, p -> {
            p.setGameMode(GameType.SPECTATOR);
            double x = Math.floor(p.getX() / 1024 + .5) * 1024;
            p.teleportTo(p.serverLevel(), x + dx, 64 + dy, dz, yaw, pitch);
        });
    }

    private static List<Step> plan(Minecraft mc) {
        var out = new ArrayList<Step>();
        out.add(new Step(() -> {
            AutoBench.server(mc, "difficulty normal");
            AutoBench.server(mc, "gamemode survival @a");
            AutoBench.server(mc, "effect give @a night_vision infinite 0 true");
            AutoBench.server(mc, "effect give @a resistance infinite 4 true");
            AutoBench.server(mc, "fc magic set @p fire");
            AutoBench.server(mc, "clear @a");
            server(mc, p -> {
                var magic = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p);
                magic.setProgress(60, 0, 1);
                com.arcaneguilds.core.platform.PlayerStore.INSTANCE.setMagic(p, magic);
            });
            mc.options.guiScale().set(3);
            mc.options.fov().set(80);
            mc.resizeDisplay();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }, 60, null));
        out.add(new Step(() -> server(mc, p -> {
            var map = new net.minecraft.world.item.ItemStack(com.arcaneguilds.core.registry.ModRegistry.VAULT_MAP.get());
            com.arcaneguilds.quest.TreasureMap.mark(map, p.blockPosition());
            p.getInventory().setItem(0, map);
            for (int k = 0; k < 5; k++) p.getInventory().setItem(k + 1, new net.minecraft.world.item.ItemStack(com.arcaneguilds.quest.MapPiece.Part.values()[k].item()));
        }), 30, "map"));
        out.add(new Step(() -> server(mc, HiddenVault::enter), 400, "arrived"));
        out.add(new Step(() -> {
            mc.options.hideGui = true;
            look(mc, 24, 9, 40, 180, 14);
        }, 40, "vault"));
        out.add(new Step(() -> look(mc, 24, 5, 20, 180, 4), 20, "chests"));
        out.add(new Step(() -> look(mc, 24, 6, 14, 0, 2), 20, "door"));
        out.add(new Step(() -> look(mc, 24, 4, 26, 30, -50), 20, "dome"));
        out.add(new Step(() -> {
            mc.options.hideGui = false;
            server(mc, p -> {
                p.setGameMode(GameType.SURVIVAL);
                HiddenVault.step(p);
            });
        }, 14, "chest-open"));
        out.add(new Step(() -> look(mc, 24, 9, 36, 180, 20), 30, "guards"));
        return out;
    }
}
