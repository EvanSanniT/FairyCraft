package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.LoadTestMeter;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.function.Consumer;
import java.util.function.IntSupplier;

/** Brackets the server tick including Architectury's post-tick spell work. */
final class ServerLoadClock {
    private final MinecraftServer server;
    private final LoadTestMeter meter;
    private final IntSupplier liveEntities;
    private final Consumer<ServerTickEvent.Pre> pre = this::pre;
    private final Consumer<ServerTickEvent.Post> post = this::post;
    private long start;
    private boolean started;

    ServerLoadClock(MinecraftServer server, LoadTestMeter meter, IntSupplier liveEntities) {
        this.server = server;
        this.meter = meter;
        this.liveEntities = liveEntities;
    }

    void start() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ServerTickEvent.Pre.class, pre);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ServerTickEvent.Post.class, post);
    }

    void stop() {
        NeoForge.EVENT_BUS.unregister(pre);
        NeoForge.EVENT_BUS.unregister(post);
    }

    private void pre(ServerTickEvent.Pre event) {
        if (event.getServer() != server) return;
        if (!started) {
            meter.start();
            started = true;
        }
        start = System.nanoTime();
    }

    private void post(ServerTickEvent.Post event) {
        if (event.getServer() == server && start != 0) {
            long elapsed = System.nanoTime() - start;
            start = 0;
            meter.sample(elapsed, liveEntities.getAsInt());
        }
    }
}
