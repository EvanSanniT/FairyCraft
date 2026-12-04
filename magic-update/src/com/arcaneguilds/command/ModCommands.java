package com.arcaneguilds.command;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.Requests;
import com.arcaneguilds.guild.DefenseRequests;
import com.arcaneguilds.guild.SilverContracts;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.Spells;
import com.arcaneguilds.network.ModNetwork;
import com.arcaneguilds.registry.ModRegistry;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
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

   public static void register(CommandDispatcher<CommandSourceStack> d) {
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
            .then(Commands.literal("kick").then(Commands.argument("player", EntityArgument.player()).executes(ModCommands::kick)))
            .then(Commands.literal("disband").executes(ModCommands::disband))
            .then(Commands.literal("color").then(Commands.argument("color", ColorArgument.color()).executes(ModCommands::color)))
            .then(
               Commands.literal("info")
                  .executes(c -> info(c, null))
                  .then(Commands.argument("name", StringArgumentType.word()).executes(c -> info(c, StringArgumentType.getString(c, "name"))))
            )
            .then(Commands.literal("list").executes(ModCommands::list))
            .then(Commands.literal("request").then(Commands.argument("index", IntegerArgumentType.integer(0, 2)).executes(ModCommands::request)))
            .then(Commands.literal("defend").executes(c ->
               requestResult(c, DefenseRequests.join(c.getSource().getPlayerOrException()))))
            .then(Commands.literal("silverkey").executes(c ->
               requestResult(c, SilverContracts.buy(c.getSource().getPlayerOrException()))))
      );
      d.register(
         Commands.literal("magic")
            .executes(ModCommands::magicInfo)
            .then(Commands.literal("info").executes(ModCommands::magicInfo))
            .then(Commands.literal("choose").executes(ModCommands::magicChoose))
            .then(
               Commands.literal("reset")
                  .requires(s -> s.hasPermission(2))
                  .then(Commands.argument("players", EntityArgument.players()).executes(ModCommands::magicReset))
            )
      );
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
      } else {
         GuildData.Guild g = data.create(name, p.getUUID());
         refresh(p);
         broadcast(p.server, Component.translatable("message.arcaneguilds.guild.founded", p.getDisplayName(), tag(g)).withStyle(ChatFormatting.GOLD));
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
      } else if (data.of(target.getUUID()) != null) {
         return fail(c, "message.arcaneguilds.guild.target_in_guild");
      } else {
         g.invites.add(target.getUUID());
         MutableComponent join = Component.translatable("message.arcaneguilds.guild.click_join")
            .withStyle(
               s -> s.withColor(ChatFormatting.GREEN)
                  .withUnderlined(true)
                  .withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/guild join " + g.name))
                  .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("/guild join " + g.name)))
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
      } else if (!g.invites.contains(p.getUUID())) {
         return fail(c, "message.arcaneguilds.guild.not_invited");
      } else {
         data.addMember(g, p.getUUID());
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
         data.removeMember(g, p.getUUID());
         refresh(p);
         return 1;
      }
   }

   private static int kick(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      ServerPlayer target = EntityArgument.getPlayer(c, "player");
      GuildData data = GuildData.get(p.server);
      GuildData.Guild g = data.of(p.getUUID());
      if (g == null) {
         return fail(c, "message.arcaneguilds.guild.not_in");
      } else if (!g.leader.equals(p.getUUID())) {
         return fail(c, "message.arcaneguilds.guild.not_leader");
      } else if (target != p && data.of(target.getUUID()) == g) {
         tellGuild(p.server, g, Component.translatable("message.arcaneguilds.guild.kicked", target.getDisplayName(), tag(g)).withStyle(ChatFormatting.RED));
         data.removeMember(g, target.getUUID());
         refresh(target);
         return 1;
      } else {
         return fail(c, "message.arcaneguilds.guild.not_member");
      }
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
         broadcast(p.server, Component.translatable("message.arcaneguilds.guild.disbanded", tag(g)).withStyle(ChatFormatting.GRAY));
         Collection<UUID> members = List.copyOf(g.members);
         data.disband(g);

         for (UUID m : members) {
            ServerPlayer mp = p.server.getPlayerList().getPlayer(m);
            if (mp != null) {
               refresh(mp);
            }
         }

         return 1;
      }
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
            String n = server.getProfileCache() != null
               ? server.getProfileCache().get(m).map(GameProfile::getName).orElse(m.toString().substring(0, 8))
               : m.toString().substring(0, 8);
            members.append(Component.literal(m.equals(g.leader) ? "★" + n : n));
         }

         c.getSource()
            .sendSuccess(() -> Component.translatable("message.arcaneguilds.guild.info", tag(g), g.members.size(), g.fame).append("\n").append(members), false);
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
                     .append(Component.translatable("message.arcaneguilds.guild.list_entry", g.members.size(), g.fame).withStyle(ChatFormatting.GRAY)),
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

   private static int magicInfo(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      MagicData d = (MagicData)p.getData(ModRegistry.MAGIC);
      if (!d.hasChosen()) {
         ModNetwork.openChoiceScreen(p);
         return fail(c, "message.arcaneguilds.magic.not_chosen");
      } else {
         c.getSource()
            .sendSuccess(
               () -> Component.translatable(
                  "message.arcaneguilds.magic.info",
                  Component.translatable(d.element().translationKey()).withStyle(d.element().chatColor),
                  Component.translatable(d.type().translationKey()),
                  (int)d.mana(),
                  (int)d.maxMana(),
                  Component.translatable(Spells.spellKey(d.element(), 0)),
                  Component.translatable(Spells.spellKey(d.element(), 1))
               ),
               false
            );
         return 1;
      }
   }

   private static int magicChoose(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = c.getSource().getPlayerOrException();
      if (((MagicData)p.getData(ModRegistry.MAGIC)).hasChosen()) {
         return fail(c, "message.arcaneguilds.magic.already_chosen");
      } else {
         ModNetwork.openChoiceScreen(p);
         return 1;
      }
   }

   private static int magicReset(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "players");

      for (ServerPlayer p : players) {
         MagicData d = (MagicData)p.getData(ModRegistry.MAGIC);
         d.reset();
         p.setData(ModRegistry.MAGIC, d);
         ModNetwork.sync(p);
         ModNetwork.openChoiceScreen(p);
      }

      c.getSource().sendSuccess(() -> Component.translatable("message.arcaneguilds.magic.reset", players.size()), true);
      return players.size();
   }

   public static MutableComponent tag(GuildData.Guild g) {
      return Component.literal("[" + g.name + "]").withStyle(g.color);
   }

   private static int fail(CommandContext<CommandSourceStack> c, String key) {
      c.getSource().sendFailure(Component.translatable(key));
      return 0;
   }

   private static void refresh(ServerPlayer p) {
      p.refreshDisplayName();
      p.refreshTabListName();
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
