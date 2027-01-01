package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;

/**
 * Step 4.3 staff commands, under {@code /fc quest} (op level 2):
 * <ul><li>{@code npc <person>}: puts a quest giver where you stand, facing the way you face;</li>
 * <li>{@code place <id> [radius]} / {@code unplace <id>}: names the spot a quest points at;</li>
 * <li>{@code start|complete|reset <player> <quest>}, {@code reset <player>}: for testing and fixing saves;</li>
 * <li>{@code setup}: puts every quest person and place into the world at once ({@link QuestWorld});</li>
 * <li>{@code info}: what the data holds and any broken links in it.</li></ul>
 * Players read their quests in the Quest Book (K menu); {@code /quests} prints the tracked one.
 */
public final class QuestCommands {
    private QuestCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        BrightAtlas.register(d);
        Pandemonium.register(d);
        com.arcaneguilds.relic.Relics.register(d);
        SkyLabyrinth.register(d);
        QuestBridge.register(d);                                       // step 4.11: FTB Quests rewards
        Seasons.commands(d);                                           // step 4.14
        MagicCup.commands(d);
        PlayerRequests.commands(d);
        Saints.commands(d);                                            // step 4.15
        FaceCountdown.commands(d);
        d.register(Commands.literal("titles").executes(c -> {
            var titles = Quests.titles(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> Component.literal(titles.isEmpty() ? "No titles yet. Boss quests, seasons and the Magic Cup give them."
                    : "Your titles: " + String.join(", ", titles)), false);
            return titles.size();
        }));
        d.register(Commands.literal("fc").then(Commands.literal("quest").requires(s -> s.hasPermission(2))
                .then(Commands.literal("npc").then(Commands.argument("person", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(QuestCatalog.active().npcs().keySet(), b))
                        .executes(QuestCommands::npc)))
                .then(Commands.literal("place").then(Commands.argument("id", StringArgumentType.word())
                        .executes(c -> place(c, 6))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(2, 128))
                                .executes(c -> place(c, IntegerArgumentType.getInteger(c, "radius"))))))
                .then(Commands.literal("unplace").then(Commands.argument("id", StringArgumentType.word())
                        .executes(c -> {
                            boolean had = QuestPlaces.of(c.getSource().getServer()).remove(StringArgumentType.getString(c, "id"));
                            c.getSource().sendSuccess(() -> Component.literal(had ? "Place removed" : "No such place"), true);
                            return had ? 1 : 0;
                        })))
                .then(Commands.literal("start").then(Commands.argument("player", EntityArgument.player())
                        .then(quest().executes(c -> act(c, "start")))))
                .then(Commands.literal("complete").then(Commands.argument("player", EntityArgument.player())
                        .then(quest().executes(c -> act(c, "complete")))))
                .then(Commands.literal("reset").then(Commands.argument("player", EntityArgument.player())
                        .executes(c -> {
                            Quests.reset(EntityArgument.getPlayer(c, "player"), null);
                            c.getSource().sendSuccess(() -> Component.literal("Every quest forgotten"), true);
                            return 1;
                        })
                        .then(quest().executes(c -> act(c, "reset")))))
                .then(Commands.literal("srank").then(Commands.argument("prestige", IntegerArgumentType.integer(0, SRankQuests.TIERS - 1))
                        .executes(c -> sRank(c, 0))
                        .then(Commands.argument("hours_ago", IntegerArgumentType.integer(0, 1000)).executes(c -> sRank(c, IntegerArgumentType.getInteger(c, "hours_ago"))))))
                .then(QuestWorld.command())
                .then(Commands.literal("info").executes(QuestCommands::info))));
        d.register(Commands.literal("fc").then(Commands.literal("event").requires(s -> s.hasPermission(2))
                .then(Commands.literal("status").executes(c -> {
                    c.getSource().sendSuccess(() -> Component.literal(WorldEvents.status()), false);
                    return 1;
                }))
                .then(Commands.literal("stop").executes(c -> {
                    WorldEvents.stop(c.getSource().getServer(), false);
                    c.getSource().sendSuccess(() -> Component.literal("World event stopped"), true);
                    return 1;
                }))
                .then(Commands.literal("start").executes(c -> startEvent(c, ""))
                        .then(Commands.argument("kind", StringArgumentType.word())
                                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(WorldEvents.Kind.values()).map(k -> k.name().toLowerCase()), b))
                                .executes(c -> startEvent(c, StringArgumentType.getString(c, "kind")))))));
        d.register(Commands.literal("fc").then(Commands.literal("town").requires(s -> s.hasPermission(2))
                .then(Commands.literal("festival").then(townArgument(false)))
                .then(Commands.literal("attack").then(townArgument(true)))
                .then(Commands.literal("stop").executes(c -> {
                    TownLife.stop(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("All quiet in the towns"), true);
                    return 1;
                }))));
        d.register(Commands.literal("fc").then(Commands.literal("lights").requires(s -> s.hasPermission(2))
                .then(Commands.argument("radius", IntegerArgumentType.integer(4, 200)).executes(c -> lights(c, false)))
                .then(Commands.literal("clear").then(Commands.argument("radius", IntegerArgumentType.integer(4, 200)).executes(c -> lights(c, true))))));
        d.register(Commands.literal("fc").then(Commands.literal("wild").requires(s -> s.hasPermission(2))
                .then(VanillaMobs.command())
                .then(WildSpawns.command())
                .then(Commands.literal("lord").executes(c -> {
                    boolean ok = WildLords.start(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> Component.literal(ok ? "A lord of the wild has come" : "None came: one is out already, or there is no room for it here, or this is the country round the city"), true);
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("stop").executes(c -> {
                    WildLords.stop();
                    c.getSource().sendSuccess(() -> Component.literal("No lord of the wild is about"), true);
                    return 1;
                }))
                .then(Commands.literal("build").then(Commands.argument("kind", StringArgumentType.word())
                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(java.util.Arrays.stream(WildFinds.Kind.values()).map(k -> k.name().toLowerCase()),
                                java.util.Arrays.stream(Waysides.Kind.values()).map(k -> "way_" + k.name().toLowerCase())), b))
                        .executes(c -> {
                            var p = c.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(c, "kind");
                            var kind = java.util.Arrays.stream(WildFinds.Kind.values()).filter(k -> k.name().equalsIgnoreCase(name)).findFirst().orElse(null);
                            var at = p.serverLevel().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, p.blockPosition());
                            var way = java.util.Arrays.stream(Waysides.Kind.values()).filter(k -> ("way_" + k.name()).equalsIgnoreCase(name)).findFirst().orElse(null);
                            String biome = WildLords.of(p.serverLevel(), at).biome();
                            boolean ok = way != null ? Waysides.build(p.serverLevel(), at, way, biome, p.serverLevel().getBlockState(at.below()), p.getRandom().nextInt(4), p.getRandom())
                                    : kind != null && WildFinds.build(p.serverLevel(), at, kind, biome, p.getRandom());
                            c.getSource().sendSuccess(() -> Component.literal(ok ? "Built. There is no undo" : "Not built: no such kind, or the ground is too uneven or wet"), true);
                            return ok ? 1 : 0;
                        })))));
        d.register(Commands.literal("quests")
                .executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    var t = new net.minecraft.nbt.CompoundTag();
                    Quests.writeHud(p, t);
                    var hud = t.getCompound(t.contains("quest") ? "quest" : "quest_next");
                    c.getSource().sendSuccess(() -> com.arcaneguilds.core.KeyText.of(hud.isEmpty()
                            ? "No quest on the go. Open your Quest Book ({key:ledger}, Quests tab) and click a gold quest: the arrow leads you to it."
                            : hud.getString("title") + ": " + hud.getString("task")
                            + (hud.contains("need") ? " " + hud.getInt("have") + "/" + hud.getInt("need") : "")), false);
                    return 1;
                })
                .then(Commands.literal("target")
                        .executes(c -> LegendaryHunt.list(c.getSource().getPlayerOrException()))
                        .then(Commands.argument("set", StringArgumentType.word())
                                .then(Commands.argument("slot", StringArgumentType.word())
                                        .executes(c -> LegendaryHunt.choose(c.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(c, "set"), StringArgumentType.getString(c, "slot"))))))
                .then(Commands.literal("rewards")
                        .executes(c -> QuestRewards.list(c.getSource().getPlayerOrException()))
                        .then(Commands.literal("cache").then(Commands.argument("quest", StringArgumentType.greedyString())
                                .executes(c -> QuestRewards.claim(c.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(c, "quest").trim(), true))))
                        .then(Commands.literal("satchel").then(Commands.argument("quest", StringArgumentType.greedyString())
                                .executes(c -> QuestRewards.claim(c.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(c, "quest").trim(), false)))))
                .then(Commands.literal("toggle")
                .then(Commands.literal("arrow").executes(c -> {
                    boolean shown = Quests.switchArrows(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> Component.translatable(shown
                            ? "quest.arcaneguilds.arrow.on" : "quest.arcaneguilds.arrow.off"), false);
                    return 1;
                })).executes(c -> {
                    boolean shown = Quests.switchHints(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> Component.literal(shown
                            ? "Quest tracker shown."
                            : "Quest tracker hidden. Progress continues. Use /quests toggle to show it again."), false);
                    return 1;
                }))
                .then(Commands.literal("leave").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    if (!StoryBattles.leave(p)) {
                        c.getSource().sendFailure(Component.literal("You are not in a story battle."));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> Component.literal("Returned from story battle."), false);
                    return 1;
                }))
                .then(Commands.literal("join").then(Commands.argument("owner", EntityArgument.player())
                        .executes(c -> StoryBattles.join(c.getSource().getPlayerOrException(),
                                EntityArgument.getPlayer(c, "owner")) ? 1 : 0))));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> quest() {
        return Commands.argument("quest", StringArgumentType.greedyString())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(QuestCatalog.active().quests().keySet(), b));
    }

    private static int npc(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var src = c.getSource();
        var npc = QuestCatalog.active().npcs().get(StringArgumentType.getString(c, "person"));
        if (npc == null) {
            src.sendFailure(Component.literal("No such person in quest_npcs"));
            return 0;
        }
        var level = src.getLevel();
        var e = ModRegistry.QUEST_NPC.get().create(level);
        if (e == null) return 0;
        var at = src.getPosition();
        float yaw = src.getRotation().y;
        e.moveTo(at.x, at.y, at.z, yaw, 0);
        e.setYHeadRot(yaw);
        e.setYBodyRot(yaw);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(e.blockPosition()), MobSpawnType.COMMAND, null);
        e.setPerson(npc);
        level.addFreshEntity(e);
        src.sendSuccess(() -> Component.literal("Placed the " + npc.title()), true);
        return 1;
    }

    /** Gives a player this hour's S-rank quest of a tier (0 for S-Class, 1 to 5 for the prestiges), or an earlier one. */
    private static int sRank(CommandContext<CommandSourceStack> c, int hoursAgo) throws CommandSyntaxException {
        var p = c.getSource().getPlayerOrException();
        int prestige = IntegerArgumentType.getInteger(c, "prestige"), mine = Quests.rating(p);
        int level = prestige == 0 || QuestRating.prestige(mine) != prestige ? 100 : QuestRating.level(mine);
        int slot = QuestGen.SLOTS + SRankQuests.place(QuestRating.of(prestige, level));
        var q = QuestCatalog.active().quest(QuestGen.CHAPTER + "/" + QuestGen.id(slot, QuestGen.current(slot, QuestGen.now()) - hoursAgo));
        if (q == null || !Quests.start(p, q)) {
            c.getSource().sendFailure(Component.literal("Already on that one. Add a number for an earlier hour's quest."));
            return 0;
        }
        Quests.track(p, q.id());
        return 1;
    }

    private static int place(CommandContext<CommandSourceStack> c, int radius) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(c, "id");
        QuestPlaces.of(p.server).set(id, p, radius);
        c.getSource().sendSuccess(() -> Component.literal("Place " + id + " set here, radius " + radius), true);
        return 1;
    }

    private static int act(CommandContext<CommandSourceStack> c, String what) throws CommandSyntaxException {
        var p = EntityArgument.getPlayer(c, "player");
        var q = QuestCatalog.active().quest(StringArgumentType.getString(c, "quest").trim());
        if (q == null) {
            c.getSource().sendFailure(Component.literal("No such quest"));
            return 0;
        }
        boolean ok = switch (what) {
            case "start" -> Quests.start(p, q);
            case "complete" -> {
                if (!Quests.active(p, q.id())) Quests.start(p, q);
                yield Quests.forceComplete(p, q);
            }
            default -> {
                Quests.reset(p, q.id());
                yield true;
            }
        };
        c.getSource().sendSuccess(() -> Component.literal((ok ? "Done: " : "Nothing to do: ") + what + " " + q.id()), true);
        return ok ? 1 : 0;
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> townArgument(boolean attack) {
        return Commands.argument("town", StringArgumentType.word())
                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(TownLife.towns(), b))
                .executes(c -> {
                    String town = StringArgumentType.getString(c, "town");
                    boolean ok = TownLife.start(c.getSource().getServer(), town, attack);
                    if (ok) c.getSource().sendSuccess(() -> Component.literal((attack ? "An attack on " : "A festival in ") + town + " begins as soon as the town is loaded"), true);
                    else c.getSource().sendFailure(Component.literal("Can't start: something is on already, the town isn't built (/fc quest setup), or nobody attacks it"));
                    return ok ? 1 : 0;
                });
    }

    private static int startEvent(CommandContext<CommandSourceStack> c, String kind) {
        var src = c.getSource();
        var kindOf = WorldEvents.kind(kind, new java.util.Random());
        boolean ok = WorldEvents.start(src.getServer(), kindOf, src.getPlayer());
        if (ok) src.sendSuccess(() -> Component.literal("Started " + kindOf.title), true);
        else src.sendFailure(Component.literal("Can't start: an event is running, no survival player is in the Overworld, or they are all in or near the city"));
        return ok ? 1 : 0;
    }

    private static int info(CommandContext<CommandSourceStack> c) {
        var cat = QuestCatalog.active();
        var src = c.getSource();
        src.sendSuccess(() -> Component.literal(cat.chapters().size() + " chapters, " + cat.quests().size()
                + " quests, " + cat.npcs().size() + " people, "
                + QuestPlaces.of(src.getServer()).all().size() + " places set"), false);
        for (String e : cat.errors()) src.sendSuccess(() -> Component.literal("! " + e), false);
        return 1;
    }

    private static int lights(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, boolean clear) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String no = QuestWorld.lights(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "radius"), clear);
        if (no != null) c.getSource().sendFailure(Component.literal(no));
        return no == null ? 1 : 0;
    }
}
