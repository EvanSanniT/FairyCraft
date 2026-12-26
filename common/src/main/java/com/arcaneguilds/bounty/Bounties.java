package com.arcaneguilds.bounty;

import com.arcaneguilds.guild.GuildData;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;

/**
 * Player bounties ({@link BountyRules}): {@code /bounty set|list|check}, and the payout when a wanted player dies.
 * They share {@code /bounty} with the weekly hunt, which plain {@code /bounty} still shows.
 *
 * <p>Server cost: nothing ticks. A death looks up one map entry; the board is saved with the world.
 */
public final class Bounties {
    private Bounties() {}

    private static final int RED = 0xE0503C;
    private static final int LIST = 10;

    /** The sub-commands, added to {@code /bounty} by {@link com.arcaneguilds.core.launch.WeeklyBounty#commands}. */
    public static LiteralArgumentBuilder<CommandSourceStack> add(LiteralArgumentBuilder<CommandSourceStack> bounty) {
        return bounty
                .then(Commands.literal("set").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", LongArgumentType.longArg(1)).executes(c ->
                                place(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player"),
                                        LongArgumentType.getLong(c, "amount")) ? 1 : 0))))
                .then(Commands.literal("list").executes(c -> list(c.getSource())))
                .then(Commands.literal("check").executes(c -> check(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player()).executes(c ->
                                check(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("clear").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                            ServerPlayer t = EntityArgument.getPlayer(c, "player");
                            long n = refund(c.getSource().getServer(), t.getUUID());
                            c.getSource().sendSuccess(() -> Component.literal("Cleared the bounty on "
                                    + t.getGameProfile().getName() + "; " + BountyRules.jewels(n) + " went back to who put it up."), true);
                            return 1;
                        })));
    }

    /** {@code /bounty set <player> <amount>}: takes the Jewel from the placer's bank and puts it on the target. */
    public static boolean place(ServerPlayer placer, ServerPlayer target, long amount) {
        MinecraftServer server = placer.server;
        String no = BountyRules.placeRefusal(JewelBank.available(), placer.getUUID().equals(target.getUUID()), amount,
                JewelBank.balance(server, placer.getUUID()));
        if (no == null && !JewelBank.take(server, placer.getUUID(), amount, "FairyCraft: bounty on " + target.getGameProfile().getName()))
            no = "Your bank couldn't pay that just now. Nothing was taken.";
        if (no != null) {
            placer.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
            return false;
        }
        BountyData data = BountyData.get(server);
        data.add(target.getUUID(), target.getGameProfile().getName(), placer.getUUID(), placer.getGameProfile().getName(), amount);
        long total = data.total(target.getUUID());
        server.getPlayerList().broadcastSystemMessage(Component.literal(placer.getGameProfile().getName() + " put "
                + BountyRules.jewels(amount) + " on " + target.getGameProfile().getName() + "'s head. The bounty is now "
                + BountyRules.jewels(total) + ".").withStyle(s -> s.withColor(RED)), false);
        target.sendSystemMessage(Component.literal("You are wanted. Whoever kills you takes " + BountyRules.jewels(total)
                + " (your own guild can't claim it).").withStyle(s -> s.withColor(RED).withBold(true)));
        return true;
    }

    private static int list(CommandSourceStack src) {
        var wanted = com.arcaneguilds.law.LawPage.mostWanted(src.getServer(), Integer.MAX_VALUE);
        if (wanted.isEmpty()) {
            src.sendSuccess(() -> Component.literal("Nobody is wanted right now. /bounty set <player> <amount> puts "
                    + "Jewel from your bank on someone's head."), false);
            return 0;
        }
        StringBuilder sb = new StringBuilder("Wanted:");
        for (int i = 0; i < Math.min(LIST, wanted.size()); i++)
            sb.append("\n ").append(i + 1).append(". ").append(wanted.get(i).name()).append(": ")
                    .append(BountyRules.jewels(wanted.get(i).law() + wanted.get(i).placed()));
        if (wanted.size() > LIST) sb.append("\n ...and ").append(wanted.size() - LIST).append(" more.");
        src.sendSuccess(() -> Component.literal(sb.toString()).withStyle(s -> s.withColor(RED)), false);
        return wanted.size();
    }

    private static int check(CommandSourceStack src, ServerPlayer target) {
        long total = BountyData.get(src.getServer()).total(target.getUUID());
        long law = com.arcaneguilds.law.Law.file(target).bounty;
        String name = target.getGameProfile().getName();
        src.sendSuccess(() -> Component.literal(total + law == 0 ? "There is no bounty on " + name + "."
                : "The bounty on " + name + " is " + BountyRules.jewels(total + law) + (law == 0 ? "" : total == 0 ? ", all of it from the Magic Council" : ", " + BountyRules.jewels(law) + " of it from the Magic Council") + ".").withStyle(s -> s.withColor(RED)), false);
        return total + law > 0 ? 1 : 0;
    }

    /** A line for plain {@code /bounty}, under the weekly hunt. */
    public static Component boardLine(ServerPlayer p) {
        BountyData data = BountyData.get(p.server);
        int n = data.wanted().size();
        long mine = data.total(p.getUUID());
        String s = (n == 0 ? "No players are wanted." : n + (n == 1 ? " player is" : " players are") + " wanted: /bounty list.")
                + (mine > 0 ? " There is " + BountyRules.jewels(mine) + " on your head." : "")
                + " /bounty set <player> <amount> to post one.";
        return Component.literal(s).withStyle(st -> st.withColor(RED));
    }

    /** Hooked to LIVING_DEATH: a wanted player's killer is paid, unless they share the target's guild. */
    public static void died(LivingEntity victim, DamageSource source) {
        if (!(victim instanceof ServerPlayer target)) return;
        MinecraftServer server = target.server;
        BountyData data = BountyData.get(server);
        long total = data.total(target.getUUID());
        if (total <= 0) return;
        ServerPlayer killer = source != null && source.getEntity() instanceof ServerPlayer p ? p
                : target.getKillCredit() instanceof ServerPlayer p ? p : null;
        boolean self = killer != null && killer.getUUID().equals(target.getUUID());
        boolean sameGuild = killer != null && GuildData.get(server).sameGuild(killer.getUUID(), target.getUUID());
        if (!BountyRules.claims(killer != null, self, sameGuild)) {
            if (killer != null && sameGuild)
                killer.sendSystemMessage(Component.literal(BountyRules.GUILDMATE_KILL).withStyle(ChatFormatting.RED));
            return;
        }
        ServerPlayer hunter = killer;
        var others = data.on(target.getUUID()).keySet().stream().filter(id -> !with(hunter, id)).toList();
        long due = due(killer, target);
        if (due <= 0) {
            killer.sendSystemMessage(Component.literal(BountyRules.OWN_MONEY).withStyle(ChatFormatting.RED));
            return;
        }
        if (!JewelBank.give(server, killer.getUUID(), due, "FairyCraft: bounty on " + target.getGameProfile().getName())) {
            killer.sendSystemMessage(Component.literal("The bank couldn't pay the bounty just now; it stays up.")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        data.remove(target.getUUID(), others);
        killer.serverLevel().playSound(null, killer.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1.2f);
        server.getPlayerList().broadcastSystemMessage(Component.literal(killer.getGameProfile().getName()
                + " claimed the " + BountyRules.jewels(due) + " bounty on " + target.getGameProfile().getName() + ".")
                .withStyle(s -> s.withColor(RED).withBold(true)), false);
        killer.sendSystemMessage(Component.literal(BountyRules.jewels(due) + " was paid into your bank.")
                .withStyle(ChatFormatting.GOLD));
    }

    /** Whether {@code id} is the hunter, or at their side. */
    private static boolean with(ServerPlayer hunter, UUID id) {
        if (id.equals(hunter.getUUID()) || GuildData.get(hunter.server).sameGuild(hunter.getUUID(), id)) return true;
        var party = com.arcaneguilds.land.Parties.of(hunter.getUUID());
        return party != null && party.members().contains(id);
    }

    /** What the bounties on {@code target} are worth to this hunter: only what others put up. */
    public static long due(ServerPlayer hunter, ServerPlayer target) {
        return BountyRules.due(BountyData.get(target.server).on(target.getUUID()), id -> with(hunter, id));
    }

    /** Takes every bounty off a player and gives each placer their Jewel back. Returns the total refunded. */
    public static long refund(MinecraftServer server, UUID target) {
        long sum = 0;
        for (Map.Entry<UUID, Long> e : BountyData.get(server).remove(target).entrySet()) {
            JewelBank.give(server, e.getKey(), e.getValue(), "FairyCraft: bounty refunded");
            sum += e.getValue();
        }
        return sum;
    }
}
