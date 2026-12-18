package com.arcaneguilds.core.event;

import com.arcaneguilds.core.command.ModCommands;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.PracticeArena;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class CommonEvents {

    private CommonEvents() {}

    public static void login(ServerPlayer p) {
        PracticeArena.cleanStale(p);
        ModNetwork.sendCatalog(p);
        // Step 2.17: auto stats follow the current curve, so mages saved before 2.17 get their base points.
        com.arcaneguilds.magic.progress.Stats.recompute(p);
        com.arcaneguilds.magic.LoadoutRules.keepCarriedMoves(com.arcaneguilds.magic.MagicKits.active(),
                PlayerStore.INSTANCE.magic(p));
        Power.syncAttributes(p);
        ModNetwork.sync(p);
        ModNetwork.broadcastRank(p, false);
        for (ServerPlayer other : p.serverLevel().players()) {
            if (other != p) ModNetwork.sendRankTo(p, other);
        }
        if (!PlayerStore.INSTANCE.magic(p).hasChosen()) {
            ModNetwork.openChoiceScreen(p);
        }

        PlayerStore.INSTANCE.refreshName(p);
    }

    public static void tick(ServerPlayer p) {
        if (p.tickCount % 20 != 0) return;
        com.arcaneguilds.magic.ManaCharge.tick(p);
        MagicData d = Casting.state(p);
        boolean charging = com.arcaneguilds.magic.ManaCharge.charging(p);
        if (d.hasChosen()
                && d.mana() < d.maxMana()
                && (charging || p.server.overworld().getGameTime() >= d.regenAfter)) {
            float baseRegen = PracticeArena.active(p) ? 16f : 6f;
            // Step 4.2: holding the charge key draws Mana in 4x faster.
            float charge = charging ? com.arcaneguilds.magic.ManaCharge.MULTIPLIER : 1f;
            d.regen(baseRegen * charge * com.arcaneguilds.magic.progress.Stats.regenMultiplier(d) * Casting.manaRegenMultiplier(p));
            ModNetwork.sync(p);
        }
    }

    public static Component displayName(ServerPlayer p, Component original) {
        var guild = GuildData.get(p.server).of(p.getUUID());
        return guild == null
                ? original
                : ModCommands.tag(guild)
                        .append(" ")
                        .append(
                                original == null
                                        ? Component.literal(p.getGameProfile().getName())
                                        : original);
    }

    public static boolean friendlyFire(
            net.minecraft.world.entity.Entity victim, net.minecraft.world.entity.Entity source) {
        return victim instanceof ServerPlayer p
                && source instanceof ServerPlayer ally
                && p != ally
                && GuildData.get(p.server).sameGuild(p.getUUID(), ally.getUUID());
    }
}
