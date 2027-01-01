package com.arcaneguilds.quest;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.entity.Entity;

import java.util.UUID;

/**
 * A boss's health bar that shows above the boss instead of across the top of the screen. To the server it is an
 * ordinary boss bar. Its id names the boss, and the client draws it there ({@code OverheadBars}).
 */
public final class OverheadBar extends ServerBossEvent {
    private final UUID id;

    public OverheadBar(Entity boss, Component name, BossBarColor color, BossBarOverlay overlay) {
        super(name, color, overlay);
        id = OverheadBarRules.id(boss.getId());
    }

    @Override
    public UUID getId() {
        return id;
    }
}
