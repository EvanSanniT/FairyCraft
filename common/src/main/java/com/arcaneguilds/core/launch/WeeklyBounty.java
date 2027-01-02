package com.arcaneguilds.core.launch;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.world.edolas.vehicle.EngineeringBench;
import com.mojang.brigadier.CommandDispatcher;
import java.time.LocalDate;
import java.time.ZoneOffset;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * The always-on weekly bounty (Evan, Dec 18 2026: "have that up anyways"): every real-time week (Monday to Sunday,
 * UTC) the server posts one hunt, the same for everyone. Each player who finishes it gets Jewel and XP once that week.
 * No guild or staff needed; {@code /bounty} and the guild request board show it. Progress is saved on the player.
 */
public final class WeeklyBounty {
    private WeeklyBounty() {}

    static final String WEEK = "arcaneguilds.bounty_week", KILLS = "arcaneguilds.bounty_kills",
            DONE = "arcaneguilds.bounty_done";
    private static final String BLUEPRINT_REWARD = "arcaneguilds.bounty_blueprint_reward";

    public static long thisWeek() {
        return LaunchRules.week(LocalDate.now(ZoneOffset.UTC).toEpochDay());
    }

    public static LaunchRules.Hunt current() {
        return LaunchRules.huntFor(thisWeek());
    }

    /** True when the player has completed this UTC week's server-wide hunt. */
    public static boolean isDoneThisWeek(ServerPlayer p) {
        var tag = PlayerStore.INSTANCE.extra(p);
        return tag.getLong(WEEK) == thisWeek() && tag.getBoolean(DONE);
    }

    /** The player's progress line for this week. */
    public static Component line(ServerPlayer p) {
        var tag = PlayerStore.INSTANCE.extra(p);
        long week = thisWeek();
        boolean same = tag.getLong(WEEK) == week;
        return Component.literal(LaunchRules.progress(LaunchRules.huntFor(week), same ? tag.getInt(KILLS) : 0,
                same && tag.getBoolean(DONE))).withStyle(ChatFormatting.GOLD);
    }

    /** Hooked to LIVING_DEATH: counts a kill toward this week's hunt and pays out when it is done. */
    public static void died(LivingEntity victim, DamageSource source) {
        if (source == null || !(source.getEntity() instanceof ServerPlayer p) || p.isCreative() || p.isSpectator()) return;
        long week = thisWeek();
        var hunt = LaunchRules.huntFor(week);
        if (!hunt.mob().equals(BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString())) return;
        var tag = PlayerStore.INSTANCE.extra(p);
        if (tag.getLong(WEEK) != week) {
            tag.putLong(WEEK, week);
            tag.putInt(KILLS, 0);
            tag.putBoolean(DONE, false);
        }
        if (tag.getBoolean(DONE)) return;
        int kills = tag.getInt(KILLS) + 1;
        tag.putInt(KILLS, kills);
        if (kills < hunt.count()) {
            p.displayClientMessage(Component.literal("Bounty: " + kills + "/" + hunt.count() + " " + hunt.name())
                    .withStyle(ChatFormatting.GOLD), true);
            return;
        }
        tag.putBoolean(DONE, true);
        com.arcaneguilds.curse.Curses.earn(p, hunt.jewel(), "FairyCraft: weekly bounty");
        Progression.addXp(p, hunt.xp());
        // Step 4.7 (Evan, Dec 19): quests give armour too; the weekly bounty always gives a Rare cache.
        com.arcaneguilds.magic.Armour.grantReward(p, com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.RARE);
        if (!tag.getBoolean(BLUEPRINT_REWARD)) {
            tag.putBoolean(BLUEPRINT_REWARD, true);
            EngineeringBench.grantReward(p, "river_boat");
            EngineeringBench.grantReward(p, "flame_engine");
        }
        com.arcaneguilds.crate.Crates.reward(p, com.arcaneguilds.crate.CrateKind.RARE, 6);
        ModNetwork.sync(p);
        com.arcaneguilds.quest.Quests.onWeeklyBountyDone(p);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .9f, 1f);
        p.sendSystemMessage(Component.literal("Weekly bounty complete! " + hunt.count() + " " + hunt.name() + ": +"
                + Jewels.amount(hunt.jewel()) + ", +" + hunt.xp() + " XP.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    public static void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(com.arcaneguilds.bounty.Bounties.add(Commands.literal("bounty").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            p.sendSystemMessage(line(p));
            p.sendSystemMessage(com.arcaneguilds.bounty.Bounties.boardLine(p));   // player bounties share /bounty
            return 1;
        })));
    }
}
