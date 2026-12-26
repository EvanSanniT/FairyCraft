package com.arcaneguilds.core.command;

import com.arcaneguilds.core.platform.PlayerStore;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.Requests;
import com.arcaneguilds.guild.DefenseRequests;


import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.balance.BalanceReport;
import com.google.gson.GsonBuilder;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.PracticeArena;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ColorArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ModCommands {
   private ModCommands() {
   }

   private static int balanceCommand(CommandSourceStack source, boolean calibrate) {
      var settings = MagicKits.balanceBands();
      var rows = BalanceReport.rows(MagicKits.active(), settings);
      var output = source.getServer().getServerDirectory().resolve(calibrate ? "balance.json" : "balance-report.csv");
      try {
         if (calibrate) {
            var calibrated = BalanceReport.calibrate(rows, settings);
            var gson = new GsonBuilder().setPrettyPrinting().create();
            Files.writeString(output, gson.toJson(calibrated.json()) + "\n");
            source.sendSuccess(() -> Component.literal("Wrote " + calibrated.medians().size()
                    + " balance bands to " + output.toAbsolutePath()), false);
         } else {
            Files.writeString(output, BalanceReport.csv(rows));
            source.sendSuccess(() -> Component.literal("Wrote " + rows.size() + " rows to "
                    + output.toAbsolutePath() + " · furthest from band midpoint"), false);
            for (var row : BalanceReport.furthest(rows)) {
               source.sendSuccess(() -> Component.literal(row.move() + " [" + row.key() + "] · " + row.tooltip()), false);
            }
         }
         return 1;
      } catch (IOException | IllegalArgumentException e) {
         source.sendFailure(Component.literal("Could not write " + output + " · " + e.getMessage()));
         return 0;
      }
   }

   /** Move ids (without the namespace) of the target's own magic, for /fc move suggestions. */
   private static java.util.List<String> moveSuggestions(CommandContext<CommandSourceStack> c) {
      try {
         var target = EntityArgument.getPlayer(c, "player");
         var d = PlayerStore.INSTANCE.magic(target);
         var def = d.school == null ? null : com.arcaneguilds.magic.MagicKits.active().schools().get(d.school.id);
         if (def == null) return java.util.List.of();
         var out = new java.util.ArrayList<String>();
         for (String id : def.poolMoves()) out.add(id.substring(id.indexOf(':') + 1));
         return out;
      } catch (CommandSyntaxException e) {
         return java.util.List.of();
      }
   }

   private static int moveCommand(CommandContext<CommandSourceStack> c, boolean grant) throws CommandSyntaxException {
      var target = EntityArgument.getPlayer(c, "player");
      String raw = StringArgumentType.getString(c, "move").trim();
      String id = raw.contains(":") ? raw : "arcaneguilds:" + raw;
      var d = PlayerStore.INSTANCE.magic(target);
      var catalog = com.arcaneguilds.magic.MagicKits.active();
      boolean ok = grant ? com.arcaneguilds.magic.LoadoutRules.learn(catalog, d, id)
            : com.arcaneguilds.magic.LoadoutRules.forget(d, id);
      if (ok && grant) com.arcaneguilds.magic.cosmetic.Wardrobe.onLearnMove(target, d);
      if (!ok) {
         c.getSource().sendFailure(Component.literal(grant
               ? "Not a move of " + target.getGameProfile().getName() + "'s magic: " + raw
               : target.getGameProfile().getName() + " hasn't learned " + raw));
         return 0;
      }
      ModNetwork.sync(target);
      var m = catalog.move(id);
      String name = m == null ? raw : Component.translatableWithFallback(m.translationKey(), m.title()).getString();
      c.getSource().sendSuccess(() -> Component.literal((grant ? "Taught " : "Took back ") + name
            + (grant ? " to " : " from ") + target.getGameProfile().getName()), true);
      return 1;
   }

   /** Every pool move id (without the namespace), for /fc scroll give suggestions. */
   private static java.util.List<String> poolSuggestions() {
      var out = new java.util.ArrayList<String>();
      for (var s : com.arcaneguilds.magic.MagicKits.active().schools().values())
         for (String id : s.poolMoves()) out.add(id.substring(id.indexOf(':') + 1));
      return out;
   }

   private static String fullId(String raw) {
      raw = raw.trim();
      return raw.contains(":") ? raw : "arcaneguilds:" + raw;
   }

   private static int scrollGive(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      var target = EntityArgument.getPlayer(c, "player");
      String id = fullId(StringArgumentType.getString(c, "move"));
      var m = com.arcaneguilds.magic.MagicKits.def(id);
      if (m == null) {
         c.getSource().sendFailure(Component.literal("No such move: " + id));
         return 0;
      }
      var stack = com.arcaneguilds.magic.item.SpellScrollItem.of(
            com.arcaneguilds.core.registry.ModRegistry.SPELL_SCROLL.get(), id, 1);
      if (!target.getInventory().add(stack)) target.drop(stack, false);
      String name = Component.translatableWithFallback(m.translationKey(), m.title()).getString();
      c.getSource().sendSuccess(() -> Component.literal("Gave a Spell Scroll: " + name + " to "
            + target.getGameProfile().getName()), true);
      return 1;
   }

   private static int masteryAdd(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      var target = EntityArgument.getPlayer(c, "player");
      String id = fullId(StringArgumentType.getString(c, "move"));
      int uses = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "uses");
      var d = PlayerStore.INSTANCE.magic(target);
      var m = com.arcaneguilds.magic.MagicKits.def(id);
      if (m == null || !m.school().equals(d.schoolId())) {
         c.getSource().sendFailure(Component.literal("Not a move of " + target.getGameProfile().getName() + "'s magic: " + id));
         return 0;
      }
      com.arcaneguilds.magic.progress.Mastery.addUses(target, d, m, uses);
      ModNetwork.sync(target);
      int total = d.collection().uses(id);
      c.getSource().sendSuccess(() -> Component.literal(m.title() + ": " + total + " uses ("
            + com.arcaneguilds.magic.progress.Mastery.label(com.arcaneguilds.magic.progress.Mastery.level(total)) + ")"), true);
      return 1;
   }

   private static java.util.List<String> arsenalSuggestions(CommandContext<CommandSourceStack> c) {
      try {
         var d = PlayerStore.INSTANCE.magic(EntityArgument.getPlayer(c, "player"));
         var def = d.school == null ? null : com.arcaneguilds.magic.MagicKits.active().schools().get(d.school.id);
         if (def == null) return java.util.List.of();
         return def.arsenal().stream().map(e -> e.id().substring(e.id().indexOf(':') + 1)).toList();
      } catch (CommandSyntaxException e) {
         return java.util.List.of();
      }
   }

   private static int arsenalGive(CommandContext<CommandSourceStack> c, boolean give) throws CommandSyntaxException {
      var target = EntityArgument.getPlayer(c, "player");
      String id = fullId(StringArgumentType.getString(c, "entry"));
      var d = PlayerStore.INSTANCE.magic(target);
      var catalog = com.arcaneguilds.magic.MagicKits.active();
      if (give) {
         String why = com.arcaneguilds.magic.ArsenalRules.problem(catalog, d, id);
         if (why != null) {
            c.getSource().sendFailure(Component.literal(why));
            return 0;
         }
         com.arcaneguilds.magic.ArsenalRules.grant(catalog, d, id);
      } else if (!com.arcaneguilds.magic.ArsenalRules.remove(d, id)) {
         c.getSource().sendFailure(Component.literal(target.getGameProfile().getName() + " doesn't have " + id));
         return 0;
      }
      if (!give && Casting.drawnItem(target).equals(id)) Casting.setDrawnItem(target, "");
      ModNetwork.sync(target);
      c.getSource().sendSuccess(() -> Component.literal((give ? "Added " : "Removed ") + id
            + (give ? " to " : " from ") + target.getGameProfile().getName() + "'s Arsenal"), true);
      return 1;
   }

   public static void register(CommandDispatcher<CommandSourceStack> d) {
      // Step 4.18: leaderboards and player stats for everyone (the /fc copies stay for staff).
      d.register(Commands.literal("top")
            .then(Commands.argument("board", StringArgumentType.word())
               .suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("level", "prestige", "mastery", "bosses", "duels"), b))
               .executes(ModCommands::topCommand)));
      d.register(Commands.literal("stats")
            .executes(c -> playerSummary(c, c.getSource().getPlayerOrException()))
            .then(Commands.argument("player", EntityArgument.player()).executes(ModCommands::playerSummary)));
      d.register(
         Commands.literal("guild")
            .then(Commands.literal("create").then(Commands.argument("name", StringArgumentType.word()).executes(ModCommands::create)))
            .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(ModCommands::invite)))
            .then(
               Commands.literal("join")
                  .then(
                     Commands.argument("name", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(GuildData.get(c.getSource().getServer()).all().stream().map(g -> g.name), b))
                        .executes(ModCommands::join)
                  )
            )
            .then(Commands.literal("leave").executes(ModCommands::leave))
            .then(Commands.literal("kick").then(Commands.argument("player", StringArgumentType.word())
                  .suggests((c, b) -> {
                     var g = c.getSource().getPlayer() == null ? null : GuildData.get(c.getSource().getServer()).of(c.getSource().getPlayer().getUUID());
                     return SharedSuggestionProvider.suggest(g == null ? List.<String>of() : g.members.stream().map(m -> memberName(c.getSource().getServer(), m)).toList(), b);
                  })
                  .executes(ModCommands::kick)))
            .then(Commands.literal("master").then(Commands.argument("player", EntityArgument.player()).executes(ModCommands::master)))
            .then(Commands.literal("disband").executes(ModCommands::askDisband)
                  .then(Commands.literal("confirm").executes(ModCommands::disband)))
            .then(Commands.literal("color").then(Commands.argument("color", ColorArgument.color()).executes(ModCommands::color)))
            .then(
               Commands.literal("info")
                  .executes(c -> info(c, null))
                  .then(Commands.argument("name", StringArgumentType.word()).executes(c -> info(c, StringArgumentType.getString(c, "name"))))
            )
            .then(Commands.literal("list").executes(ModCommands::list))
            .then(Commands.literal("request").then(Commands.argument("index", IntegerArgumentType.integer(0, 2)).executes(ModCommands::request)))
            .then(Commands.literal("magic").then(Commands.argument("index", IntegerArgumentType.integer(0, 2)).executes(c ->
               requestResult(c, com.arcaneguilds.guild.MagicRequests.turnIn(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "index"))))))
            .then(Commands.literal("board").executes(c ->
               requestResult(c, com.arcaneguilds.quest.GuildBoard.ask(c.getSource().getPlayerOrException()))))
            .then(Commands.literal("defend").executes(c ->
               requestResult(c, DefenseRequests.join(c.getSource().getPlayerOrException()))))
      );
      // The short ones (Evan, Dec 25 2026): a light guild, a dark guild or the Magic Council, and only one of them.
      d.register(Commands.literal("create")
            .then(Commands.literal("dark").then(Commands.argument("name", StringArgumentType.word()).executes(c -> {
               var missing = com.arcaneguilds.law.Dark.missing(c.getSource().getPlayerOrException());
               if (missing != null) {
                  c.getSource().sendFailure(missing);
                  return 0;
               }
               if (create(c) == 0) return 0;
               var no = com.arcaneguilds.law.Dark.turn(c.getSource().getPlayerOrException());
               if (no != null) c.getSource().sendFailure(no);
               return no == null ? 1 : 0;
            })))
            .then(Commands.argument("name", StringArgumentType.word()).executes(ModCommands::create)));
      d.register(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(ModCommands::invite)));
      d.register(Commands.literal("join")
            .executes(c -> {
               var no = com.arcaneguilds.law.Council.join(c.getSource().getPlayerOrException());
               if (no != null) c.getSource().sendFailure(no);
               return no == null ? 1 : 0;
            })
            .then(Commands.argument("name", StringArgumentType.word())
                  .suggests((c, b) -> SharedSuggestionProvider.suggest(GuildData.get(c.getSource().getServer()).all().stream().filter(g -> c.getSource().getPlayer() == null || g.invited(c.getSource().getPlayer().getUUID())).map(g -> g.name), b))
                  .executes(ModCommands::join)));
      d.register(Commands.literal("leave").executes(c -> {
         var p = c.getSource().getPlayerOrException();
         if (!com.arcaneguilds.law.Council.member(p)) return leave(c);
         return com.arcaneguilds.law.Council.resign(p) == null ? 1 : 0;
      }));
      com.arcaneguilds.guild.Wars.commands(d);
      d.register(
         Commands.literal("ledger")
            .executes(c -> { ModNetwork.openChoiceScreen(c.getSource().getPlayerOrException()); return 1; })
            .then(Commands.literal("claim").executes(c -> {
                ModNetwork.claim(c.getSource().getPlayerOrException()); return 1;
            }))
            .then(Commands.literal("leave").executes(c -> {
                PracticeArena.leave(c.getSource().getPlayerOrException()); return 1;
            }))
            .then(Commands.literal("recover").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.LEDGER_RECOVER))
                .then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    var player = EntityArgument.getPlayer(c,"player");
                    ModNetwork.recover(player);
                    c.getSource().sendSuccess(() -> Component.literal("Reissued the bound focus set for "+player.getScoreboardName()),true);
                    return 1;
                })))
            .then(Commands.literal("reset").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.LEDGER_RESET))
                .then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    var player = EntityArgument.getPlayer(c, "player");
                    PracticeArena.leave(player);
                    Casting.clear(player);
                    PlayerStore.INSTANCE.magic(player).unbind();
                    Power.syncAttributes(player);
                    ModNetwork.sync(player);
                    ModNetwork.broadcastRank(player, false);
                    c.getSource().sendSuccess(() -> Component.literal("Reset magic binding for " + player.getScoreboardName()), true);
                    return 1;
                })))
      );
      d.register(
         Commands.literal("fc")
            .requires(com.arcaneguilds.core.platform.Permissions.requireAny(
                    com.arcaneguilds.core.platform.Permissions.FC.stream().map(com.arcaneguilds.core.platform.Permissions::fc).toList()))
            .then(Commands.literal("top").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("top")))
               .then(Commands.argument("board", StringArgumentType.word())
                  .suggests((c, b) -> SharedSuggestionProvider.suggest(
                     List.of("level", "prestige", "mastery", "bosses", "duels"), b))
                  .executes(ModCommands::topCommand)))
            .then(Commands.literal("rank").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("rank")))
                .then(Commands.literal("get")
                    .then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                        var target = EntityArgument.getPlayer(c, "player");
                        var data = PlayerStore.INSTANCE.magic(target);
                        c.getSource().sendSuccess(() -> Component.literal(
                                target.getGameProfile().getName() + ": "
                                        + com.arcaneguilds.magic.progress.MageRank.formatLabel(data.level(), data.prestige())
                                        + " (" + data.xp() + " XP)"), false);
                        return 1;
                    })))
                .then(Commands.literal("set")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> {
                            var target = EntityArgument.getPlayer(c, "player");
                            int lv = IntegerArgumentType.getInteger(c, "level");
                            com.arcaneguilds.core.launch.Firsts.quietly(() -> com.arcaneguilds.magic.progress.Progression.setLevel(target, lv));
                            var data = PlayerStore.INSTANCE.magic(target);
                            c.getSource().sendSuccess(() -> Component.literal(
                                    "Set " + target.getGameProfile().getName() + " to "
                                            + com.arcaneguilds.magic.progress.MageRank.formatLabel(data.level(), data.prestige())), true);
                            return 1;
                        })))))
            .then(Commands.literal("xp").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("xp")))
                .then(Commands.literal("add")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000000)).executes(c -> {
                            var target = EntityArgument.getPlayer(c, "player");
                            int amt = IntegerArgumentType.getInteger(c, "amount");
                            int[] got = {0};
                            com.arcaneguilds.core.launch.Firsts.quietly(() -> got[0] = com.arcaneguilds.magic.progress.Progression.addXp(target, amt));
                            int granted = got[0];
                            var data = PlayerStore.INSTANCE.magic(target);
                            c.getSource().sendSuccess(() -> Component.literal(
                                    "Added " + granted + " XP to " + target.getGameProfile().getName() + " ("
                                            + com.arcaneguilds.magic.progress.MageRank.formatLabel(data.level(), data.prestige())
                                            + ", " + data.xp() + " XP)"), true);
                            return 1;
                        })))))
            .then(Commands.literal("prestige").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("prestige")))
                .then(Commands.literal("set")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("prestige", IntegerArgumentType.integer(0, 5)).executes(c -> {
                            var target = EntityArgument.getPlayer(c, "player");
                            int pVal = IntegerArgumentType.getInteger(c, "prestige");
                            com.arcaneguilds.core.launch.Firsts.quietly(() -> com.arcaneguilds.magic.progress.Progression.setPrestige(target, pVal));
                            var data = PlayerStore.INSTANCE.magic(target);
                            c.getSource().sendSuccess(() -> Component.literal(
                                    "Set " + target.getGameProfile().getName() + " prestige to " + data.prestige()
                                            + " (" + com.arcaneguilds.magic.progress.MageRank.formatLabel(data.level(), data.prestige()) + ")"), true);
                            return 1;
                        })))))
            // Step 2.6: grant or take back moves for loadout testing (learning arrives in 2.7).
            .then(Commands.literal("move").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("move")))
                .then(Commands.literal("grant")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("move", StringArgumentType.greedyString())
                            .suggests((c, b) -> SharedSuggestionProvider.suggest(moveSuggestions(c), b))
                            .executes(c -> moveCommand(c, true)))))
                .then(Commands.literal("revoke")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("move", StringArgumentType.greedyString())
                            .suggests((c, b) -> SharedSuggestionProvider.suggest(moveSuggestions(c), b))
                            .executes(c -> moveCommand(c, false))))))
            // Step 2.7: Spell Scrolls (ops give them until drops exist) and mastery for testing.
            .then(Commands.literal("scroll").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("scroll")))
                .then(Commands.literal("give")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("move", StringArgumentType.greedyString())
                            .suggests((c, b) -> SharedSuggestionProvider.suggest(poolSuggestions(), b))
                            .executes(ModCommands::scrollGive)))))
            .then(Commands.literal("arsenal").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("arsenal")))
                .then(Commands.literal("give")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("entry", StringArgumentType.greedyString())
                            .suggests((c, b) -> SharedSuggestionProvider.suggest(arsenalSuggestions(c), b))
                            .executes(c -> arsenalGive(c, true)))))
                .then(Commands.literal("remove")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("entry", StringArgumentType.greedyString())
                            .executes(c -> arsenalGive(c, false))))))
            .then(Commands.literal("mastery").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("mastery")))
                .then(Commands.literal("add")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("uses", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 1000))
                            .then(Commands.argument("move", StringArgumentType.greedyString())
                                .executes(ModCommands::masteryAdd))))))
            .then(Commands.literal("loadout").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("loadout")))
                .then(Commands.literal("bypass").executes(c -> {
                    var self = c.getSource().getPlayerOrException();
                    boolean on = com.arcaneguilds.magic.LoadoutRules.toggleBypass(self);
                    ModNetwork.sync(self);
                    c.getSource().sendSuccess(() -> Component.literal(on
                            ? "You can change your loadout anywhere (op bypass on)."
                            : "Loadout changes need a Loadout Lacrima again."), false);
                    return 1;
                })))
            .then(Commands.literal("powerup").requires(source -> source.hasPermission(2))
                .then(Commands.literal("unlock").then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("id", net.minecraft.commands.arguments.ResourceLocationArgument.id())
                        .executes(c -> {
                            var target = EntityArgument.getPlayer(c, "player");
                            var id = net.minecraft.commands.arguments.ResourceLocationArgument.getId(c, "id");
                            String key = id.getNamespace().equals("minecraft") ? "arcaneguilds:" + id.getPath() : id.toString();
                            if (!com.arcaneguilds.magic.PowerUps.unlock(target, key)) {
                                c.getSource().sendFailure(Component.translatable("powerup.arcaneguilds.unlock_failed"));
                                return 0;
                            }
                            c.getSource().sendSuccess(() -> Component.translatable("powerup.arcaneguilds.unlock_success",
                                    target.getDisplayName()), true);
                            return 1;
                        })))))
            .then(Commands.literal("lost").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("lost")))
                .then(Commands.literal("offer").then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("magic", net.minecraft.commands.arguments.ResourceLocationArgument.id())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(
                                com.arcaneguilds.magic.School.values()).filter(sc -> sc.lostMagic).map(sc -> sc.id), b))
                        .then(Commands.argument("gen", IntegerArgumentType.integer(0, 3)).executes(c -> {
                            var target = EntityArgument.getPlayer(c, "player");
                            var id = net.minecraft.commands.arguments.ResourceLocationArgument.getId(c, "magic");
                            var school = com.arcaneguilds.magic.School.find(id.getNamespace().equals("minecraft")
                                    ? "arcaneguilds:" + id.getPath() : id.toString());
                            int gen = IntegerArgumentType.getInteger(c, "gen");
                            if (school == null || !com.arcaneguilds.magic.LostMagic.offer(target, school, "operator:" + school.id, gen)) {
                                c.getSource().sendFailure(Component.translatable("lost.arcaneguilds.unavailable"));
                                return 0;
                            }
                            c.getSource().sendSuccess(() -> Component.translatable("lost.arcaneguilds.sent", target.getDisplayName()), false);
                            return 1;
                        })))))
                .then(Commands.literal("undo").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    var target = EntityArgument.getPlayer(c, "player");
                    if (!com.arcaneguilds.magic.LostMagic.undo(target)) {
                        c.getSource().sendFailure(Component.translatable("lost.arcaneguilds.no_undo"));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> Component.translatable("lost.arcaneguilds.undone", target.getDisplayName()), true);
                    return 1;
                })))
                .then(Commands.literal("clear").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    boolean cleared = com.arcaneguilds.magic.LostMagic.clearOffer(EntityArgument.getPlayer(c, "player"));
                    c.getSource().sendSuccess(() -> Component.translatable(cleared ? "lost.arcaneguilds.cleared" : "lost.arcaneguilds.no_offer"), false);
                    return cleared ? 1 : 0;
                })))
                .then(Commands.literal("list").executes(c -> {
                    com.arcaneguilds.magic.LostFinder.list(c.getSource().getPlayerOrException()).forEach(line -> c.getSource().sendSuccess(() -> line, false));
                    return 1;
                }))
                .then(Commands.literal("find").then(Commands.argument("what", StringArgumentType.word())
                    .suggests((c, b) -> SharedSuggestionProvider.suggest(com.arcaneguilds.magic.LostFinder.names(), b))
                    .executes(c -> {
                        var said = com.arcaneguilds.magic.LostFinder.find(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "what"));
                        if (said == null) {
                            c.getSource().sendFailure(Component.translatable("lost.arcaneguilds.teacher.unknown"));
                            return 0;
                        }
                        c.getSource().sendSuccess(() -> said, true);
                        return 1;
                    })))
                .then(Commands.literal("skip").then(Commands.argument("what", StringArgumentType.word())
                    .suggests((c, b) -> SharedSuggestionProvider.suggest(com.arcaneguilds.magic.LostSources.all().values().stream()
                            .map(com.arcaneguilds.magic.LostSources.Source::key), b))
                    .executes(c -> {
                        int step = com.arcaneguilds.magic.LostSources.skipStep(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "what"));
                        if (step == 0) c.getSource().sendFailure(Component.translatable("lost.arcaneguilds.teacher.unknown"));
                        else c.getSource().sendSuccess(() -> Component.literal("Step " + step + " of the trial is done."), true);
                        return step;
                    })))
                // Step 3.2: testing hook for the Phase 4 story flag that opens the Ice Devil Slayer's mirror duel.
                .then(Commands.literal("tartaros").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    var target = EntityArgument.getPlayer(c, "player");
                    com.arcaneguilds.magic.LostSources.setFlag(target, "tartaros_reached");
                    c.getSource().sendSuccess(() -> Component.translatable("lost.arcaneguilds.tartaros", target.getDisplayName()), true);
                    return 1;
                }))))
            .then(Commands.literal("teacher").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("teacher")))
                .then(Commands.literal("spawn").then(Commands.argument("source", StringArgumentType.word())
                    .suggests((c, b) -> SharedSuggestionProvider.suggest(com.arcaneguilds.magic.LostSources.all().values().stream()
                            .filter(com.arcaneguilds.magic.LostSources.Source::teacher).map(com.arcaneguilds.magic.LostSources.Source::key), b))
                    .executes(c -> {
                        var self = c.getSource().getPlayerOrException();
                        var src = com.arcaneguilds.magic.LostSources.get(StringArgumentType.getString(c, "source"));
                        if (src == null || !src.teacher()) {
                            c.getSource().sendFailure(Component.translatable("lost.arcaneguilds.teacher.unknown"));
                            return 0;
                        }
                        var pos = net.minecraft.core.BlockPos.containing(self.position().add(self.getLookAngle().multiply(4, 0, 4)));
                        var t = com.arcaneguilds.magic.TeacherSpawns.spawn(self.serverLevel(), pos, src);
                        if (t == null) return 0;
                        c.getSource().sendSuccess(() -> Component.translatable("lost.arcaneguilds.teacher.spawned", t.getDisplayName()), true);
                        return 1;
                    })))
                .then(Commands.literal("where").executes(c -> {
                    var at = com.arcaneguilds.magic.TeacherSpawns.where(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> at == null ? Component.translatable("lost.arcaneguilds.teacher.none")
                            : Component.literal(at), false);
                    return at == null ? 0 : 1;
                }))
                .then(Commands.literal("rumour").executes(c -> {
                    var line = com.arcaneguilds.magic.LostSources.rumourFor(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> line == null ? Component.translatable("lost.arcaneguilds.teacher.none") : line, false);
                    return line == null ? 0 : 1;
                })))
            .then(Commands.literal("magic").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("magic")))
                .then(Commands.literal("set")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("school", StringArgumentType.greedyString())
                            .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                    java.util.Arrays.stream(com.arcaneguilds.magic.School.values())
                                            .map(sc -> sc.id.substring(sc.id.indexOf(':') + 1)), b))
                            .executes(c -> {
                                // Support only: a mage's magic is fixed after the first pick (Evan, Dec 8).
                                var target = EntityArgument.getPlayer(c, "player");
                                String raw = StringArgumentType.getString(c, "school").trim();
                                var school = com.arcaneguilds.magic.School.find(raw.contains(":") ? raw : "arcaneguilds:" + raw);
                                if (school == null) {
                                    c.getSource().sendFailure(Component.literal("Unknown magic: " + raw));
                                    return 0;
                                }
                                PracticeArena.leave(target);
                                com.arcaneguilds.magic.Casting.clear(target);
                                var data = PlayerStore.INSTANCE.magic(target);
                                data.rebind(school);
                                com.arcaneguilds.magic.Power.syncAttributes(target);
                                ModNetwork.claim(target);
                                ModNetwork.sync(target);
                                ModNetwork.broadcastRank(target, false);
                                c.getSource().sendSuccess(() -> Component.literal(
                                        target.getGameProfile().getName() + " now uses " + school.title().getString()
                                                + " (level and records kept)"), true);
                                return 1;
                            })))))
            .then(Commands.literal("devmode").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("devmode"))).executes(c -> {
                var player = c.getSource().getPlayerOrException();
                var data = PlayerStore.INSTANCE.magic(player);
                boolean enabled = !data.devMode();
                data.setDevMode(enabled);
                ModNetwork.sync(player);
                c.getSource().sendSuccess(() -> Component.literal("Dev mode " + (enabled ? "on" : "off")), false);
                return 1;
            }))
            .then(Commands.literal("balance").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("balance")))
                .then(Commands.literal("report").executes(c -> balanceCommand(c.getSource(), false)))
                .then(Commands.literal("calibrate").executes(c -> balanceCommand(c.getSource(), true))))
            .then(Commands.literal("cosmetic").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("cosmetic")))
                .then(Commands.literal("give")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("cosmetic", StringArgumentType.word())
                            .suggests((c, b) -> {
                                var ids = new java.util.ArrayList<String>();
                                ids.add("all");
                                for (var e : com.arcaneguilds.magic.cosmetic.Wardrobe.all()) ids.add(e.id());
                                return SharedSuggestionProvider.suggest(ids, b);
                            })
                            .executes(ModCommands::cosmeticGive))))
                .then(Commands.literal("list")
                    .executes(c -> cosmeticList(c.getSource(), c.getSource().getPlayerOrException()))
                    .then(Commands.argument("player", EntityArgument.player())
                        .executes(c -> cosmeticList(c.getSource(), EntityArgument.getPlayer(c, "player"))))))
            .then(Commands.literal("stats").requires(com.arcaneguilds.core.platform.Permissions.require(com.arcaneguilds.core.platform.Permissions.fc("stats")))
                .then(Commands.argument("player", EntityArgument.player()).executes(ModCommands::playerSummary))
                .then(Commands.literal("get")
                    .then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                        var target = EntityArgument.getPlayer(c, "player");
                        var data = PlayerStore.INSTANCE.magic(target);
                        StringBuilder sb = new StringBuilder();
                        sb.append(target.getGameProfile().getName())
                                .append(" (").append(com.arcaneguilds.magic.progress.MageRank.formatLabel(data.level(), data.prestige())).append("): ");
                        var allStats = com.arcaneguilds.magic.progress.Stat.values();
                        for (int i = 0; i < allStats.length; i++) {
                            if (i > 0) sb.append(", ");
                            sb.append(allStats[i].shortName).append("=").append(data.stat(allStats[i]));
                        }
                        c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                        return 1;
                    })))
                .then(Commands.literal("auto")
                    .then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                        // Undo "/fc stats set": back to automatic growth from level and school weights.
                        var target = EntityArgument.getPlayer(c, "player");
                        PlayerStore.INSTANCE.magic(target).setManualStats(false, 0);
                        com.arcaneguilds.magic.progress.Stats.recompute(target);
                        com.arcaneguilds.magic.Power.syncAttributes(target);
                        ModNetwork.sync(target);
                        c.getSource().sendSuccess(() -> Component.literal(
                                target.getGameProfile().getName() + " · stats back to automatic growth"), true);
                        return 1;
                    })))
                .then(Commands.literal("set")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("stat", StringArgumentType.word())
                            .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                    java.util.Arrays.stream(com.arcaneguilds.magic.progress.Stat.values()).map(s -> s.id), b))
                            .then(Commands.argument("points", IntegerArgumentType.integer(0, 10000)).executes(c -> {
                                var target = EntityArgument.getPlayer(c, "player");
                                String statRaw = StringArgumentType.getString(c, "stat");
                                var stat = com.arcaneguilds.magic.progress.Stat.byName(statRaw);
                                if (stat == null) {
                                    c.getSource().sendFailure(Component.literal("Unknown stat: " + statRaw));
                                    return 0;
                                }
                                int pts = IntegerArgumentType.getInteger(c, "points");
                                com.arcaneguilds.magic.progress.Stats.setStat(target, stat, pts);
                                c.getSource().sendSuccess(() -> Component.literal(
                                        target.getGameProfile().getName() + " · "
                                                + com.arcaneguilds.magic.progress.Stats.describe(stat, pts,
                                                        PlayerStore.INSTANCE.magic(target).prestige(),
                                                        PlayerStore.INSTANCE.magic(target).schoolId())), true);
                                return 1;
                            }))))))
      );
   }

   private static int cosmeticGive(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      var target = EntityArgument.getPlayer(c, "player");
      String id = StringArgumentType.getString(c, "cosmetic").trim();
      boolean ok = com.arcaneguilds.magic.cosmetic.Wardrobe.grantFromCommand(target, id);
      if (!ok) {
         if ("all".equalsIgnoreCase(id)) {
            c.getSource().sendSuccess(() -> Component.literal(target.getGameProfile().getName() + " already unlocked every cosmetic."), false);
            return 1;
         }
         if (com.arcaneguilds.magic.cosmetic.Wardrobe.get(id) == null) {
            c.getSource().sendFailure(Component.literal("Unknown cosmetic: " + id));
            return 0;
         }
         c.getSource().sendSuccess(() -> Component.literal(target.getGameProfile().getName() + " already unlocked " + id), false);
         return 1;
      }
      c.getSource().sendSuccess(() -> Component.literal("Granted cosmetic " + id + " to " + target.getGameProfile().getName()), true);
      return 1;
   }

   private static int cosmeticList(CommandSourceStack source, ServerPlayer target) {
      var unlocked = com.arcaneguilds.magic.cosmetic.Wardrobe.unlockedIds(target);
      var all = com.arcaneguilds.magic.cosmetic.Wardrobe.all();
      source.sendSuccess(() -> Component.literal(target.getGameProfile().getName() + " cosmetics ("
            + unlocked.size() + "/" + all.size() + "): " + String.join(", ", unlocked)), false);
      return unlocked.size();
   }

   private static int create(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      String name = StringArgumentType.getString(c, "name");
      GuildData data = GuildData.get(p.server);
      if (!name.matches("[A-Za-z0-9_]{3,16}")) {
         return fail(c, "message.arcaneguilds.guild.bad_name");
      } else if (data.of(p.getUUID()) != null) {
         return fail(c, "message.arcaneguilds.guild.already_in");
      } else if (data.byName(name) != null) {
         return fail(c, "message.arcaneguilds.guild.taken");
      } else if (com.arcaneguilds.law.Council.noGuild(p) != null) {
         c.getSource().sendFailure(com.arcaneguilds.law.Council.noGuild(p));
         return 0;
      } else if (com.arcaneguilds.guild.GuildNames.refusal(name) != null) {
         c.getSource().sendFailure(Component.literal(com.arcaneguilds.guild.GuildNames.refusal(name)));
         return 0;
      } else if (data.foundWait(p.getUUID()) > 0 && !p.hasPermissions(2)) {
         c.getSource().sendFailure(Component.literal("You founded a guild less than a day ago. You can found another in "
               + com.arcaneguilds.moderation.ModerationRules.describe(data.foundWait(p.getUUID())) + "."));
         return 0;
      } else {
         GuildData.Guild g = data.create(name, p.getUUID());
         data.markFounded(p.getUUID());
         com.arcaneguilds.magic.cosmetic.Wardrobe.onGuildJoin(p);
         refresh(p);
         broadcast(p.server, Component.translatable("message.arcaneguilds.guild.founded", p.getDisplayName(), tag(g)).withStyle(ChatFormatting.GOLD));
         com.arcaneguilds.core.launch.Firsts.guildFounded(p.server, g.name);
         com.arcaneguilds.quest.GuildBoard.gift(p);
         com.arcaneguilds.law.Law.crowned(p);
         return 1;
      }
   }

   private static int invite(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      ServerPlayer target = EntityArgument.getPlayer(c, "player");
      GuildData data = GuildData.get(p.server);
      GuildData.Guild g = data.of(p.getUUID());
      if (g == null) {
         return fail(c, "message.arcaneguilds.guild.not_in");
      } else if (!g.leader.equals(p.getUUID())) {
         return fail(c, "message.arcaneguilds.guild.not_leader");
      } else if (data.of(target.getUUID()) != null) {
         return fail(c, "message.arcaneguilds.guild.target_in_guild");
      } else if (com.arcaneguilds.land.GuildClaims.memberCapRefusal(g) != null) {
         c.getSource().sendFailure(Component.literal(com.arcaneguilds.land.GuildClaims.memberCapRefusal(g)));
         return 0;
      } else {
         g.invite(target.getUUID());
         MutableComponent join = Component.translatable("message.arcaneguilds.guild.click_join")
            .withStyle(
               s -> s.withColor(ChatFormatting.GREEN)
                  .withUnderlined(true)
                  .withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/join " + g.name))
                  .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("/join " + g.name)))
            );
         target.sendSystemMessage(Component.translatable("message.arcaneguilds.guild.invited", p.getDisplayName(), tag(g)).append(" ").append(join));
         c.getSource().sendSuccess(() -> Component.translatable("message.arcaneguilds.guild.invite_sent", target.getDisplayName()), false);
         return 1;
      }
   }

   private static int join(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      GuildData data = GuildData.get(p.server);
      GuildData.Guild g = data.byName(StringArgumentType.getString(c, "name"));
      if (g == null) {
         return fail(c, "message.arcaneguilds.guild.no_such");
      } else if (data.of(p.getUUID()) != null) {
         return fail(c, "message.arcaneguilds.guild.already_in");
      } else if (!g.invited(p.getUUID())) {
         return fail(c, "message.arcaneguilds.guild.not_invited");
      } else if (com.arcaneguilds.land.GuildClaims.memberCapRefusal(g) != null) {
         c.getSource().sendFailure(Component.literal(com.arcaneguilds.land.GuildClaims.memberCapRefusal(g)));
         return 0;
      } else if (com.arcaneguilds.law.Council.noGuild(p) != null) {
         c.getSource().sendFailure(com.arcaneguilds.law.Council.noGuild(p));
         return 0;
      } else {
         data.addMember(g, p.getUUID());
         if (g.dark) p.sendSystemMessage(com.arcaneguilds.law.Dark.purple("You are in a dark guild now. Its jobs are on the guild's quest board, and officers of the Magic Council may attack you."));
         com.arcaneguilds.magic.cosmetic.Wardrobe.onGuildJoin(p);
         refresh(p);
         tellGuild(p.server, g, Component.translatable("message.arcaneguilds.guild.joined", p.getDisplayName(), tag(g)).withStyle(ChatFormatting.GREEN));
         return 1;
      }
   }

   private static int leave(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      GuildData data = GuildData.get(p.server);
      GuildData.Guild g = data.of(p.getUUID());
      if (g == null) {
         return fail(c, "message.arcaneguilds.guild.not_in");
      } else {
         tellGuild(p.server, g, Component.translatable("message.arcaneguilds.guild.left", p.getDisplayName(), tag(g)).withStyle(ChatFormatting.YELLOW));
         boolean led = g.leader.equals(p.getUUID());
         data.removeMember(g, p.getUUID());
         if (data.byName(g.name) != g) com.arcaneguilds.land.GuildClaims.guildGone(p.server, g.name.toLowerCase(java.util.Locale.ROOT));
         refresh(p);
         ServerPlayer next = led && !g.members.isEmpty() ? p.server.getPlayerList().getPlayer(g.leader) : null;
         if (next != null) {
            refresh(next);
            com.arcaneguilds.law.Law.crowned(next);
         }
         return 1;
      }
   }

   private static int kick(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      String name = StringArgumentType.getString(c, "player");
      GuildData data = GuildData.get(p.server);
      GuildData.Guild g = data.of(p.getUUID());
      if (g == null) {
         return fail(c, "message.arcaneguilds.guild.not_in");
      } else if (!g.leader.equals(p.getUUID())) {
         return fail(c, "message.arcaneguilds.guild.not_leader");
      }
      // by name, so somebody who left the server for good can be removed too
      UUID target = g.members.stream().filter(m -> memberName(p.server, m).equalsIgnoreCase(name)).findFirst().orElse(null);
      if (target != null && !target.equals(p.getUUID())) {
         tellGuild(p.server, g, Component.translatable("message.arcaneguilds.guild.kicked", memberName(p.server, target), tag(g)).withStyle(ChatFormatting.RED));
         data.removeMember(g, target);
         ServerPlayer online = p.server.getPlayerList().getPlayer(target);
         if (online != null) refresh(online);
         return 1;
      } else {
         return fail(c, "message.arcaneguilds.guild.not_member");
      }
   }

   /** The Guild Master hands the guild to another member (Evan, Dec 25 2026). */
   private static int master(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      ServerPlayer target = EntityArgument.getPlayer(c, "player");
      GuildData data = GuildData.get(p.server);
      GuildData.Guild g = data.of(p.getUUID());
      if (g == null) {
         return fail(c, "message.arcaneguilds.guild.not_in");
      } else if (!g.leader.equals(p.getUUID())) {
         return fail(c, "message.arcaneguilds.guild.not_leader");
      } else if (target == p || data.of(target.getUUID()) != g) {
         return fail(c, "message.arcaneguilds.guild.not_member");
      }
      g.leader = target.getUUID();
      data.changed();
      refresh(p);
      refresh(target);
      broadcast(p.server, Component.translatable("message.arcaneguilds.guild.new_master", target.getDisplayName(), tag(g)).withStyle(ChatFormatting.GOLD));
      com.arcaneguilds.law.Law.crowned(target);
      return 1;
   }

   /** A member's name, on the server or not. Never asks Mojang. */
   public static String memberName(MinecraftServer server, UUID id) {
      ServerPlayer online = server.getPlayerList().getPlayer(id);
      if (online != null) return online.getGameProfile().getName();
      String known = com.arcaneguilds.moderation.Moderation.nameOf(server, id);
      return known != null ? known : id.toString().substring(0, 8);
   }

   private static int askDisband(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      GuildData.Guild g = GuildData.get(p.server).of(p.getUUID());
      if (g == null) return fail(c, "message.arcaneguilds.guild.not_in");
      if (!g.leader.equals(p.getUUID())) return fail(c, "message.arcaneguilds.guild.not_leader");
      p.sendSystemMessage(Component.literal("This ends " + g.name + " for good: its " + g.members.size() + (g.members.size() == 1 ? " member" : " members")
            + ", its name, rank and land. To hand it on instead, use /guild master <player>. ").withStyle(ChatFormatting.RED)
            .append(com.arcaneguilds.law.Council.click("/guild disband confirm")));
      return 1;
   }

   private static int disband(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      GuildData data = GuildData.get(p.server);
      GuildData.Guild g = data.of(p.getUUID());
      if (g == null) {
         return fail(c, "message.arcaneguilds.guild.not_in");
      } else if (!g.leader.equals(p.getUUID())) {
         return fail(c, "message.arcaneguilds.guild.not_leader");
      } else {
         end(p.server, g);
         return 1;
      }
   }

   private static void end(MinecraftServer server, GuildData.Guild g) {
      broadcast(server, Component.translatable("message.arcaneguilds.guild.disbanded", tag(g)).withStyle(ChatFormatting.GRAY));
      Collection<UUID> members = List.copyOf(g.members);
      GuildData.get(server).disband(g);
      com.arcaneguilds.core.launch.Firsts.guildEnded(server, g.name);
      com.arcaneguilds.land.GuildClaims.guildGone(server, g.name.toLowerCase(java.util.Locale.ROOT));
      for (UUID m : members) {
         ServerPlayer mp = server.getPlayerList().getPlayer(m);
         if (mp != null) refresh(mp);
      }
   }

   /** {@code /staff guild rename|remove}: for names and guilds that shouldn't be there. */
   public static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> staffGuild() {
      com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> names = (c, b) ->
            SharedSuggestionProvider.suggest(GuildData.get(c.getSource().getServer()).all().stream().map(g -> g.name), b);
      return Commands.literal("guild")
            .then(Commands.literal("rename").then(Commands.argument("guild", StringArgumentType.word()).suggests(names)
                  .then(Commands.argument("name", StringArgumentType.word()).executes(ModCommands::staffRename))))
            .then(Commands.literal("remove").then(Commands.argument("guild", StringArgumentType.word()).suggests(names).executes(c -> {
               GuildData.Guild g = GuildData.get(c.getSource().getServer()).byName(StringArgumentType.getString(c, "guild"));
               if (g == null) return fail(c, "message.arcaneguilds.guild.no_such");
               end(c.getSource().getServer(), g);
               c.getSource().sendSuccess(() -> Component.literal("Removed the guild " + g.name + ". Its land is held for review: /guild admin review."), true);
               return 1;
            })));
   }

   private static int staffRename(CommandContext<CommandSourceStack> c) {
      MinecraftServer server = c.getSource().getServer();
      GuildData data = GuildData.get(server);
      GuildData.Guild g = data.byName(StringArgumentType.getString(c, "guild"));
      String name = StringArgumentType.getString(c, "name"), was = g == null ? "" : g.name;
      if (g == null) return fail(c, "message.arcaneguilds.guild.no_such");
      if (!name.matches("[A-Za-z0-9_]{3,16}")) return fail(c, "message.arcaneguilds.guild.bad_name");
      if (data.byName(name) != null && data.byName(name) != g) return fail(c, "message.arcaneguilds.guild.taken");
      String from = com.arcaneguilds.land.Land.guildKey(g);
      data.rename(g, name);
      String to = com.arcaneguilds.land.Land.guildKey(g);
      com.arcaneguilds.land.LandData.get(server).rename(from, to, name);
      com.arcaneguilds.guild.Wars.get(server).rename(from, to);
      com.arcaneguilds.core.launch.Firsts.guildRenamed(server, was, name);
      for (UUID m : g.members) {
         ServerPlayer mp = server.getPlayerList().getPlayer(m);
         if (mp != null) refresh(mp);
      }
      tellGuild(server, g, Component.literal("Staff renamed your guild from " + was + " to " + name + ".").withStyle(ChatFormatting.YELLOW));
      c.getSource().sendSuccess(() -> Component.literal(was + " is now called " + name + "."), true);
      return 1;
   }

   /** "1 member", "4 members". */
   private static String people(GuildData.Guild g) {
      return g.members.size() + (g.members.size() == 1 ? " member" : " members");
   }

   private static int color(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      GuildData data = GuildData.get(p.server);
      GuildData.Guild g = data.of(p.getUUID());
      if (g == null) {
         return fail(c, "message.arcaneguilds.guild.not_in");
      } else if (!g.leader.equals(p.getUUID())) {
         return fail(c, "message.arcaneguilds.guild.not_leader");
      } else {
         ChatFormatting color = ColorArgument.getColor(c, "color");
         if (!color.isColor()) {
            return fail(c, "message.arcaneguilds.guild.bad_color");
         } else {
            g.color = color;
            data.changed();

            for (UUID m : g.members) {
               ServerPlayer mp = p.server.getPlayerList().getPlayer(m);
               if (mp != null) {
                  refresh(mp);
               }
            }

            c.getSource().sendSuccess(() -> Component.translatable("message.arcaneguilds.guild.color_set", tag(g)), false);
            return 1;
         }
      }
   }

   private static int info(CommandContext<CommandSourceStack> c, String name) throws CommandSyntaxException {
      MinecraftServer server = c.getSource().getServer();
      GuildData data = GuildData.get(server);
      GuildData.Guild g = name != null ? data.byName(name) : data.of(c.getSource().getPlayerOrException().getUUID());
      if (g == null) {
         return fail(c, name != null ? "message.arcaneguilds.guild.no_such" : "message.arcaneguilds.guild.not_in");
      } else {
         MutableComponent members = Component.empty();
         boolean first = true;

         for (UUID m : g.members) {
            if (!first) {
               members.append(", ");
            }

            first = false;
            String n = memberName(server, m);
            members.append(Component.literal(m.equals(g.leader) ? "★" + n : n));
         }

         c.getSource()
            .sendSuccess(() -> Component.translatable("message.arcaneguilds.guild.info", tag(g), people(g), g.fame).append("\n").append(members), false);
         return 1;
      }
   }

   private static int list(CommandContext<CommandSourceStack> c) {
      GuildData data = GuildData.get(c.getSource().getServer());
      if (data.all().isEmpty()) {
         return fail(c, "message.arcaneguilds.guild.none");
      } else {
         c.getSource().sendSuccess(() -> Component.translatable("message.arcaneguilds.guild.list_header").withStyle(ChatFormatting.GOLD), false);

         for (GuildData.Guild g : data.all()) {
            c.getSource()
               .sendSuccess(
                  () -> Component.literal(" • ")
                     .append(tag(g))
                     .append(Component.translatable("message.arcaneguilds.guild.list_entry", people(g), g.fame).withStyle(ChatFormatting.GRAY)),
                  false
               );
         }

         return data.all().size();
      }
   }

   private static int request(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      return requestResult(c, Requests.turnIn(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "index")));
   }

   private static int requestResult(CommandContext<CommandSourceStack> c, Component error) {
      if (error != null) {
         c.getSource().sendFailure(error);
         return 0;
      }
      return 1;
   }

   public static MutableComponent tag(GuildData.Guild g) {
      return Component.literal(g.dark ? "[☠ " + g.name + "]" : "[" + g.name + "]").withStyle(g.color);
   }

   private static int playerSummary(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      return playerSummary(c, EntityArgument.getPlayer(c, "player"));
   }

   private static int playerSummary(CommandContext<CommandSourceStack> c, ServerPlayer target) {
      var snap = com.arcaneguilds.magic.progress.Leaderboards.get(c.getSource().getServer()).capture(target);
      var magic = com.arcaneguilds.magic.School.find(snap.school());
      String school = magic != null ? magic.title().getString() : snap.school();
      String spells = snap.topSpells().isEmpty() ? "none yet" : String.join(", ", snap.topSpells());
      c.getSource().sendSuccess(() -> Component.literal(snap.name() + " — " + school
              + " | " + com.arcaneguilds.magic.progress.MageRank.formatLabel(snap.level(), snap.prestige())
              + " | Second Origin: " + (snap.secondOrigin() ? "Released" : "Locked")
              + " | Mastery stars: " + snap.masteryStars()
              + " | Duels: " + snap.duelWins() + "W/" + snap.duelLosses() + "L/" + snap.duelDraws() + "D"
              + "\nTop spells: " + spells), false);
      return 1;
   }

   private static int topCommand(CommandContext<CommandSourceStack> c) {
      String raw = StringArgumentType.getString(c, "board");
      var cat = com.arcaneguilds.magic.progress.Leaderboards.Category.parse(raw);
      if (cat == null) {
         c.getSource().sendFailure(Component.literal("Usage: /fc top level|prestige|mastery|bosses|duels"));
         return 0;
      }
      var rows = com.arcaneguilds.magic.progress.Leaderboards.get(c.getSource().getServer()).top(c.getSource().getServer(), cat);
      c.getSource().sendSuccess(() -> Component.literal("=== Top 10: " + cat.label + " ===").withStyle(ChatFormatting.GOLD), false);
      if (rows.isEmpty()) {
         c.getSource().sendSuccess(() -> Component.literal("No players recorded yet.").withStyle(ChatFormatting.GRAY), false);
         return 1;
      }
      for (int i = 0; i < rows.size(); i++) {
         var r = rows.get(i);
         int rank = i + 1;
         c.getSource().sendSuccess(() -> Component.literal(
                 "#" + rank + " " + r.name() + " — " + r.score(cat)), false);
      }
      return rows.size();
   }

   private static int fail(CommandContext<CommandSourceStack> c, String key) {
      c.getSource().sendFailure(Component.translatable(key));
      return 0;
   }

   private static void refresh(ServerPlayer p) {
      com.arcaneguilds.law.Dark.check(p);
      PlayerStore.INSTANCE.refreshName(p);
      ModNetwork.sync(p);
      ModNetwork.broadcastRank(p, false);   // the guild mark follows the guild
   }

   private static void broadcast(MinecraftServer server, Component msg) {
      server.getPlayerList().broadcastSystemMessage(msg, false);
   }

   private static void tellGuild(MinecraftServer server, GuildData.Guild g, Component msg) {
      for (UUID m : g.members) {
         ServerPlayer mp = server.getPlayerList().getPlayer(m);
         if (mp != null) {
            mp.sendSystemMessage(msg);
         }
      }
   }
}
