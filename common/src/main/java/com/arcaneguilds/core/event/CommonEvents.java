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
        com.arcaneguilds.magic.HolderItems.login(p);
        com.arcaneguilds.magic.gear.GearSlots.load(p);
        com.arcaneguilds.magic.Armour.migrate(p);
        com.arcaneguilds.magic.SecondOrigin.login(p);  // step 4.8: older Prestige I+ saves get their release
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
        com.arcaneguilds.magic.RestHealing.tick(p);
        MagicData d = Casting.state(p);
        // Step 4.2: while the charge key is held, ManaCharge (run from Casting.tick) fills Mana instead.
        if (com.arcaneguilds.magic.ManaCharge.charging(p)) return;
        if (d.hasChosen()
                && d.mana() < d.maxMana()
                && p.server.overworld().getGameTime() >= d.regenAfter) {
            d.regen(baseRegen(p) * com.arcaneguilds.magic.progress.Stats.regenMultiplier(d) * Casting.manaRegenMultiplier(p) * com.arcaneguilds.gem.Wayfarer.mana(p));
            ModNetwork.syncMana(p);
        }
    }

    /** Mana per second before stats: 16 in the practice arena, else 6. */
    public static float baseRegen(ServerPlayer p) {
        return PracticeArena.active(p) ? 16f : 6f;
    }

    public static Component displayName(ServerPlayer p, Component original) {
        var guild = GuildData.get(p.server).of(p.getUUID());
        int stars = com.arcaneguilds.law.Law.stars(p);
        int council = com.arcaneguilds.law.CouncilSeats.sign(p);
        boolean champion = com.arcaneguilds.land.DuelChampions.is(p);
        if (guild == null && stars == 0 && council < 0 && !champion) return original;
        var name = com.arcaneguilds.law.Law.dress(
                original == null ? Component.literal(p.getGameProfile().getName()) : original,
                com.arcaneguilds.law.Law.master(p), council, stars, champion);
        return guild == null ? name : ModCommands.tag(guild).append(" ").append(name);
    }

    public static boolean friendlyFire(
            net.minecraft.world.entity.Entity victim, net.minecraft.world.entity.Entity source) {
        return victim instanceof ServerPlayer p
                && source instanceof ServerPlayer ally
                && p != ally
                && GuildData.get(p.server).sameGuild(p.getUUID(), ally.getUUID());
    }
}
