package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Progression;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import java.util.Collection;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Step 4.11 (Evan, Dec 20 2026: FTB Quests "and lets us write our own"): the bridge between FairyCraft and FTB Quests,
 * with no compile-time link to FTB at all, so either mod can update on its own.
 * <ul>
 *   <li><b>Tasks</b>: hidden advancements under {@code arcaneguilds:quests/} that FairyCraft grants: {@code cast/<school>}
 *       (land a spell of that school), {@code quest_boss} (defeat a FairyCraft quest boss), {@code rank_d} ...
 *       {@code rank_s} and {@code prestige_1} ... {@code prestige_5}. In FTB Quests use an Advancement task.</li>
 *   <li><b>Rewards</b>: {@code /fc reward <player> xp|jewel <n>}, {@code scroll <move|pool>}, {@code cache <rarity>},
 *       {@code satchel <rarity>}. In FTB Quests use a Command reward with {@code {p}} as the player.</li>
 * </ul>
 * See docs/magic/ftb-quests.md.
 */
public final class QuestBridge {
    private QuestBridge() {}

    static final String ROOT = "quests/";

    /** Grants FairyCraft's hidden advancement {@code arcaneguilds:quests/<path>} (does nothing if it's done or missing). */
    public static void award(ServerPlayer p, String path) {
        var holder = p.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(ArcaneGuilds.MODID, ROOT + path));
        if (holder == null) return;
        var progress = p.getAdvancements().getOrStartProgress(holder);
        if (progress.isDone()) return;
        for (String c : progress.getRemainingCriteria()) p.getAdvancements().award(holder, c);
    }

    public static void onSpellHit(ServerPlayer p) {
        String school = PlayerStore.INSTANCE.magic(p).schoolId();
        if (school != null && !school.isBlank()) award(p, "cast/" + QuestCatalog.bare(school));
    }

    /** A quest foe died: if it was one of its quest's bosses, everyone sharing that quest beat a quest boss. */
    static void onFoeDeath(ServerPlayer owner, QuestCatalog.Quest q, LivingEntity victim) {
        String type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        String name = victim.hasCustomName() ? victim.getCustomName().getString() : "";
        boolean boss = q.tasks().stream().anyMatch(t -> t.role() == QuestCatalog.Role.BOSS && t.target().equals(type)
                && (t.name().isBlank() || t.name().equals(name)));
        if (boss) for (var m : Party.nearby(owner)) {
            award(m, "quest_boss");
            com.arcaneguilds.guild.MagicRequests.onQuestBossDefeated(m, PlayerStore.INSTANCE.magic(m).schoolId());
        }
    }

    /** Every few seconds: ranks and prestiges reached. A prestige means every rank was passed. */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 100 != 0) return;
        for (var p : server.getPlayerList().getPlayers()) {
            var d = PlayerStore.INSTANCE.magic(p);
            if (!d.hasChosen()) continue;
            var rank = d.prestige() > 0 ? MageRank.S : MageRank.forLevel(d.level());
            for (var r : MageRank.values()) if (r.ordinal() <= rank.ordinal()) award(p, "rank_" + r.letter.toLowerCase());
            for (int i = 1; i <= Math.min(5, d.prestige()); i++) award(p, "prestige_" + i);
        }
    }

    // ------------------------------------------------------------------ rewards

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("fc").then(Commands.literal("reward").requires(s -> s.hasPermission(2))
                .then(Commands.argument("players", EntityArgument.players())
                        .then(amount("xp", (p, n) -> Progression.addXp(p, n)))
                        .then(amount("jewel", (p, n) -> com.arcaneguilds.land.Jewels.pay(p, n, "FairyCraft: reward")))
                        .then(word("scroll", Quests::scroll, id -> "pool".equals(id) || MagicKits.def(id.contains(":") ? id
                                : ArcaneGuilds.MODID + ":" + id) != null ? null : "There is no spell called " + id + ". Use a spell's id, or pool."))
                        .then(word("cache", (p, r) -> com.arcaneguilds.magic.Armour.grantReward(p, Rarity.parse(r)), QuestBridge::rarity))
                        .then(word("satchel", (p, r) -> com.arcaneguilds.magic.ItemFinds.grantReward(p, Rarity.parse(r)), QuestBridge::rarity)))));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> amount(String what, BiConsumer<ServerPlayer, Integer> give) {
        return Commands.literal(what).then(Commands.argument("amount", IntegerArgumentType.integer(1, 10_000_000))
                .executes(c -> each(c.getSource(), EntityArgument.getPlayers(c, "players"),
                        p -> {
                            give.accept(p, IntegerArgumentType.getInteger(c, "amount"));
                            return true;
                        }, what)));
    }

    /** Why this isn't a rarity, or null if it is. */
    private static String rarity(String typed) {
        for (var r : Rarity.values()) if (r.name().equalsIgnoreCase(typed.trim())) return null;
        return "There is no rarity called " + typed + ". Pick one of: "
                + String.join(", ", java.util.Arrays.stream(Rarity.values()).map(r -> r.name().toLowerCase(java.util.Locale.ROOT)).toList()) + ".";
    }

    /** {@code wrong} says why an id can't be given, or null. */
    private static ArgumentBuilder<CommandSourceStack, ?> word(String what, BiPredicate<ServerPlayer, String> give, UnaryOperator<String> wrong) {
        return Commands.literal(what).then(Commands.argument("id", StringArgumentType.string())
                .executes(c -> {
                    String id = StringArgumentType.getString(c, "id"), no = wrong.apply(id);
                    if (no != null) {
                        c.getSource().sendFailure(Component.literal(no));
                        return 0;
                    }
                    return each(c.getSource(), EntityArgument.getPlayers(c, "players"), p -> give.test(p, id), what);
                }));
    }

    private static int each(CommandSourceStack src, Collection<ServerPlayer> players, Predicate<ServerPlayer> give,
                            String what) {
        int[] given = {0};
        Runnable all = () -> {
            for (var p : players) if (give.test(p)) given[0]++;
        };
        // FTB Quests runs its rewards as the player who earned them; from the console or a staff member it is a hand-out
        if (src.getPlayer() == null || src.getPlayer().hasPermissions(2)) com.arcaneguilds.core.launch.Firsts.quietly(all);
        else all.run();
        if (given[0] == 0) src.sendFailure(Component.literal("There was no " + what + " to give."));
        else src.sendSuccess(() -> Component.literal("FairyCraft reward (" + what + ") given to " + given[0]), false);
        return given[0];
    }
}
