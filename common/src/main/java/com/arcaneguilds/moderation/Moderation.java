package com.arcaneguilds.moderation;

import com.arcaneguilds.core.platform.Permissions;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.UserBanListEntry;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Moderation for a public server (Evan, Dec 24 2026: 200 players): {@code /report} for everyone, and for staff
 * {@code /staff reports}, {@code /staff mute|unmute} and {@code /staff tempban|unban}. A muted player can't chat,
 * whisper or use party chat until the mute runs out. A temporary ban is Minecraft's own ban with an end date, so it
 * lifts itself and shows in {@code banned-players.json}.
 */
public final class Moderation {
    private Moderation() {}

    /** Commands a muted player can't use: whispers and the like (FairyCraft's party chat included). */
    static final Set<String> CHAT_COMMANDS = Set.of("msg", "tell", "w", "me", "teammsg", "tm", "say");

    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static final Map<UUID, Long> LAST_REPORT = new HashMap<>();

    public record Report(int id, long time, String reporter, String target, String reason, String where) {}

    public record Mute(long until, String reason, String by) {}

    // ---- hooks ----

    /** ChatEvent.RECEIVED: true if this player's chat must be stopped. */
    public static boolean blocksChat(ServerPlayer p) {
        Mute m = mute(p.server, p.getUUID());
        if (m == null) return false;
        p.sendSystemMessage(Component.literal("You are muted for " + ModerationRules.describe(m.until() - System.currentTimeMillis())
                + (m.reason().isEmpty() ? "" : " (" + m.reason() + ")") + ".").withStyle(ChatFormatting.RED));
        return true;
    }

    /** A command typed by a muted player that would talk to others: true to stop it. */
    public static boolean blocksCommand(ServerPlayer p, String input) {
        if (p == null) return false;
        String s = input.startsWith("/") ? input.substring(1) : input;
        String[] words = s.trim().split("\\s+");
        if (words.length == 0) return false;
        String root = words[0].toLowerCase(Locale.ROOT);
        int colon = root.indexOf(':');
        if (colon >= 0) root = root.substring(colon + 1);
        boolean talks = CHAT_COMMANDS.contains(root) || root.equals("party") && words.length > 1 && words[1].equalsIgnoreCase("chat")
                || root.equals("ftbteams") && words.length > 1 && words[1].equalsIgnoreCase("msg");
        return talks && blocksChat(p);
    }

    /** The player's mute, or null if they aren't muted (an expired mute is cleared). */
    public static Mute mute(MinecraftServer server, UUID id) {
        Data d = Data.get(server);
        Mute m = d.mutes.get(id);
        if (m == null) return null;
        if (m.until() <= System.currentTimeMillis()) {
            d.mutes.remove(id);
            d.setDirty();
            return null;
        }
        return m;
    }

    /** Remembers who has been here, so commands find them by name when they are offline. */
    public static void joined(ServerPlayer p) {
        Data d = Data.get(p.server);
        String name = p.getGameProfile().getName().toLowerCase(Locale.ROOT);
        if (p.getUUID().equals(d.names.get(name))) return;
        d.names.values().remove(p.getUUID());                 // they had another name before
        d.names.put(name, p.getUUID());
        d.setDirty();
    }

    /** The name somebody who has been here goes by, or null. */
    public static String nameOf(MinecraftServer server, UUID id) {
        var cache = server.getProfileCache();
        var profile = cache == null ? null : cache.get(id).orElse(null);
        if (profile != null) return profile.getName();
        for (var e : Data.get(server).names.entrySet()) if (e.getValue().equals(id)) return e.getKey();
        return null;
    }

    /** Somebody who has been here, by name, or null. Never asks Mojang, so it can't hold up the server. */
    public static GameProfile known(MinecraftServer server, String name) {
        ServerPlayer online = server.getPlayerList().getPlayerByName(name);
        if (online != null) return online.getGameProfile();
        var id = Data.get(server).names.get(name.toLowerCase(Locale.ROOT));
        return id == null ? null : new GameProfile(id, name);
    }

    /** At startup, once: the players who were here before this list was kept, from the server's own name file. */
    static void started(MinecraftServer server) {
        Data d = Data.get(server);
        var file = server.getServerDirectory().resolve("usercache.json");
        if (!d.names.isEmpty() || !java.nio.file.Files.isRegularFile(file)) return;
        try (var in = java.nio.file.Files.newBufferedReader(file)) {
            for (var e : com.google.gson.JsonParser.parseReader(in).getAsJsonArray()) {
                var o = e.getAsJsonObject();
                d.names.put(o.get("name").getAsString().toLowerCase(Locale.ROOT), UUID.fromString(o.get("uuid").getAsString()));
            }
            d.setDirty();
        } catch (java.io.IOException | RuntimeException e) {
            LOG.warn("FairyCraft: couldn't read {}", file, e);
        }
    }

    public static void reset() {
        LAST_REPORT.clear();
    }

    // ---- commands ----

    public static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("report")
                .executes(c -> {
                    c.getSource().sendSuccess(() -> Component.literal("Report a player to staff: /report <player> <what happened>")
                            .withStyle(ChatFormatting.GOLD), false);
                    return 1;
                })
                .then(playerArg()
                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                                .executes(Moderation::report))));
    }

    /** The staff commands, added under {@code /staff} by StaffCommands. */
    public static LiteralArgumentBuilder<CommandSourceStack> staffCommands(LiteralArgumentBuilder<CommandSourceStack> staff) {
        return staff.then(Commands.literal("reports")
                        .executes(c -> listReports(c.getSource()))
                        .then(Commands.literal("done").then(Commands.argument("id", IntegerArgumentType.integer(1))
                                .executes(c -> closeReport(c.getSource(), IntegerArgumentType.getInteger(c, "id")))))
                        .then(Commands.literal("clear").executes(c -> {
                            Data d = Data.get(c.getSource().getServer());
                            int n = d.reports.size();
                            d.reports.clear();
                            d.setDirty();
                            c.getSource().sendSuccess(() -> Component.literal("Closed " + n + " reports."), true);
                            return n;
                        })))
                .then(Commands.literal("mute").then(playerArg()
                        .then(Commands.argument("time", StringArgumentType.word())
                                .executes(c -> muteCmd(c, ""))
                                .then(Commands.argument("reason", StringArgumentType.greedyString())
                                        .executes(c -> muteCmd(c, StringArgumentType.getString(c, "reason")))))))
                .then(Commands.literal("unmute").then(playerArg()
                        .executes(c -> {
                            int n = 0;
                            Data d = Data.get(c.getSource().getServer());
                            for (GameProfile g : profiles(c)) {
                                if (d.mutes.remove(g.getId()) != null) n++;
                                ServerPlayer p = c.getSource().getServer().getPlayerList().getPlayer(g.getId());
                                if (p != null) p.sendSystemMessage(Component.literal("You can chat again.").withStyle(ChatFormatting.GREEN));
                            }
                            d.setDirty();
                            int done = n;
                            c.getSource().sendSuccess(() -> Component.literal(done == 0 ? "Nobody there was muted." : "Unmuted."), true);
                            return n;
                        })))
                .then(Commands.literal("tempban").then(playerArg()
                        .then(Commands.argument("time", StringArgumentType.word())
                                .then(Commands.argument("reason", StringArgumentType.greedyString())
                                        .executes(Moderation::tempban)))))
                .then(Commands.literal("unban").then(playerArg()
                        .executes(c -> {
                            var bans = c.getSource().getServer().getPlayerList().getBans();
                            int n = 0;
                            for (GameProfile g : profiles(c)) {
                                if (bans.isBanned(g)) {
                                    bans.remove(g);
                                    n++;
                                }
                            }
                            int done = n;
                            c.getSource().sendSuccess(() -> Component.literal(done == 0 ? "Nobody there was banned." : "Unbanned."), true);
                            return n;
                        })));
    }

    private static Collection<GameProfile> profiles(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return players(c);
    }

    private static final com.mojang.brigadier.exceptions.SimpleCommandExceptionType UNKNOWN =
            new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(Component.literal("No player by that name has played here."));

    /** A player name, suggested from who is online; offline players are found in the server's name cache. */
    public static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> playerArg() {
        return Commands.argument("player", StringArgumentType.word())
                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(c.getSource().getOnlinePlayerNames(), b));
    }

    /** The player named in {@link #playerArg()}: online first, then the name cache (a test server has none). */
    public static Collection<GameProfile> players(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        String name = StringArgumentType.getString(c, "player");
        MinecraftServer server = c.getSource().getServer();
        // Whoever has joined before. The name cache asks Mojang about everybody else and holds up the server until it
        // answers, so only staff may make it do that.
        var known = known(server, name);
        if (known != null) return List.of(known);
        var cache = server.getProfileCache();
        if (cache != null && Permissions.require(Permissions.STAFF).test(c.getSource())) {
            var found = cache.get(name);
            if (found.isPresent()) return List.of(found.get());
        }
        throw UNKNOWN.create();
    }

    private static int report(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer from = c.getSource().getPlayerOrException();
        long now = System.currentTimeMillis();
        Long last = LAST_REPORT.get(from.getUUID());
        if (last != null && now - last < ModerationRules.REPORT_COOLDOWN) {
            c.getSource().sendFailure(Component.literal("You just sent a report. Wait a minute before the next one."));
            return 0;
        }
        LAST_REPORT.put(from.getUUID(), now);                // every try counts, or a player could keep the server busy with made-up names
        GameProfile target = players(c).iterator().next();
        if (target.getId().equals(from.getUUID())) {
            c.getSource().sendFailure(Component.literal("You can't report yourself."));
            return 0;
        }
        String reason = StringArgumentType.getString(c, "reason");
        if (reason.length() > 200) reason = reason.substring(0, 200);
        Data d = Data.get(from.server);
        var pos = from.blockPosition();
        String where = from.level().dimension().location().getPath() + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
        Report r = new Report(d.nextId++, now, from.getGameProfile().getName(), target.getName(), reason, where);
        d.reports.add(r);
        while (d.reports.size() > ModerationRules.MAX_REPORTS) d.reports.remove(0);
        d.setDirty();
        c.getSource().sendSuccess(() -> Component.literal("Thanks. Staff have your report about " + target.getName() + ".")
                .withStyle(ChatFormatting.GREEN), false);
        int told = tellStaff(from.server, Component.literal("[Report #" + r.id() + "] ").withStyle(ChatFormatting.RED)
                .append(Component.literal(r.reporter() + " reported " + r.target() + ": " + r.reason()).withStyle(ChatFormatting.WHITE))
                .append(button(" [list]", "/staff reports")));
        if (told == 0) LOG.info("[FairyCraft report #{}] {} reported {} at {}: {}",
                r.id(), r.reporter(), r.target(), r.where(), r.reason());
        return 1;
    }

    /** Sends a line to every online staff member. Returns how many saw it. */
    static int tellStaff(MinecraftServer server, Component line) {
        int n = 0;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (Permissions.get().check(p, Permissions.STAFF, Permissions.DEFAULT_LEVEL)) {
                p.sendSystemMessage(line);
                n++;
            }
        }
        return n;
    }

    private static MutableComponent button(String text, String command) {
        return Component.literal(text).withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
    }

    private static int listReports(CommandSourceStack s) {
        Data d = Data.get(s.getServer());
        if (d.reports.isEmpty()) {
            s.sendSuccess(() -> Component.literal("No open reports."), false);
            return 0;
        }
        s.sendSuccess(() -> Component.literal("Open reports (" + d.reports.size() + "), newest first:").withStyle(ChatFormatting.GOLD), false);
        long now = System.currentTimeMillis();
        List<Report> list = new ArrayList<>(d.reports);
        for (int i = list.size() - 1, shown = 0; i >= 0 && shown < 10; i--, shown++) {
            Report r = list.get(i);
            s.sendSuccess(() -> Component.literal("#" + r.id() + " " + ModerationRules.describe(now - r.time()) + " ago, "
                            + r.reporter() + " on " + r.target() + " at " + r.where() + ": " + r.reason())
                    .append(button(" [lookup]", "/staff lookup " + r.target() + " 24"))
                    .append(button(" [mute]", "/staff mute " + r.target() + " 1h "))
                    .append(button(" [done]", "/staff reports done " + r.id())), false);
        }
        return d.reports.size();
    }

    private static int closeReport(CommandSourceStack s, int id) {
        Data d = Data.get(s.getServer());
        boolean gone = d.reports.removeIf(r -> r.id() == id);
        d.setDirty();
        if (gone) s.sendSuccess(() -> Component.literal("Report #" + id + " closed."), true);
        else s.sendFailure(Component.literal("There is no open report #" + id + "."));
        return gone ? 1 : 0;
    }

    private static int muteCmd(CommandContext<CommandSourceStack> c, String reason) throws CommandSyntaxException {
        long ms = ModerationRules.parseDuration(StringArgumentType.getString(c, "time"));
        if (ms < 0) {
            c.getSource().sendFailure(Component.literal("Give a time like 30m, 2h, 1d or 1w (one minute to a year)."));
            return 0;
        }
        Data d = Data.get(c.getSource().getServer());
        long until = System.currentTimeMillis() + ms;
        int n = 0;
        for (GameProfile g : profiles(c)) {
            d.mutes.put(g.getId(), new Mute(until, reason, c.getSource().getTextName()));
            n++;
            ServerPlayer p = c.getSource().getServer().getPlayerList().getPlayer(g.getId());
            if (p != null) p.sendSystemMessage(Component.literal("You are muted for " + ModerationRules.describe(ms)
                    + (reason.isEmpty() ? "" : " (" + reason + ")") + ".").withStyle(ChatFormatting.RED));
        }
        d.setDirty();
        int done = n;
        c.getSource().sendSuccess(() -> Component.literal("Muted " + done + (done == 1 ? " player" : " players") + " for " + ModerationRules.describe(ms) + "."), true);
        return n;
    }

    private static int tempban(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        long ms = ModerationRules.parseDuration(StringArgumentType.getString(c, "time"));
        if (ms < 0) {
            c.getSource().sendFailure(Component.literal("Give a time like 30m, 2h, 1d or 1w (one minute to a year)."));
            return 0;
        }
        String reason = StringArgumentType.getString(c, "reason");
        MinecraftServer server = c.getSource().getServer();
        var bans = server.getPlayerList().getBans();
        Date now = new Date(), until = new Date(now.getTime() + ms);
        int n = 0;
        for (GameProfile g : profiles(c)) {
            if (server.getPlayerList().isOp(g)) {
                c.getSource().sendFailure(Component.literal(g.getName() + " is an operator: take that away first (/deop)."));
                continue;
            }
            bans.add(new UserBanListEntry(g, now, c.getSource().getTextName(), until, reason));
            n++;
            ServerPlayer p = server.getPlayerList().getPlayer(g.getId());
            if (p != null) p.connection.disconnect(Component.literal("You are banned for " + ModerationRules.describe(ms) + ": " + reason));
        }
        int done = n;
        if (n > 0) c.getSource().sendSuccess(() -> Component.literal("Banned " + done + (done == 1 ? " player" : " players")
                + " for " + ModerationRules.describe(ms) + ". It lifts itself; /staff unban ends it early."), true);
        return n;
    }

    // ---- saved data ----

    public static final class Data extends SavedData {
        final List<Report> reports = new ArrayList<>();
        final Map<UUID, Mute> mutes = new HashMap<>();
        /** Everybody who has joined, by name in small letters. */
        final Map<String, UUID> names = new HashMap<>();
        int nextId = 1;

        static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_moderation");
        }

        public List<Report> reports() {
            return List.copyOf(reports);
        }

        static Data load(CompoundTag tag, HolderLookup.Provider lookup) {
            var d = new Data();
            d.nextId = Math.max(1, tag.getInt("next"));
            for (Tag t : tag.getList("reports", Tag.TAG_COMPOUND)) {
                CompoundTag r = (CompoundTag) t;
                d.reports.add(new Report(r.getInt("id"), r.getLong("time"), r.getString("from"), r.getString("on"),
                        r.getString("reason"), r.getString("where")));
            }
            CompoundTag m = tag.getCompound("mutes");
            for (String key : m.getAllKeys()) {
                CompoundTag e = m.getCompound(key);
                try {
                    d.mutes.put(UUID.fromString(key), new Mute(e.getLong("until"), e.getString("reason"), e.getString("by")));
                } catch (IllegalArgumentException ignored) {
                }
            }
            CompoundTag n = tag.getCompound("names");
            for (String key : n.getAllKeys()) if (n.hasUUID(key)) d.names.put(key, n.getUUID(key));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putInt("next", nextId);
            ListTag list = new ListTag();
            for (Report r : reports) {
                CompoundTag t = new CompoundTag();
                t.putInt("id", r.id());
                t.putLong("time", r.time());
                t.putString("from", r.reporter());
                t.putString("on", r.target());
                t.putString("reason", r.reason());
                t.putString("where", r.where());
                list.add(t);
            }
            tag.put("reports", list);
            CompoundTag m = new CompoundTag();
            mutes.forEach((id, mute) -> {
                CompoundTag t = new CompoundTag();
                t.putLong("until", mute.until());
                t.putString("reason", mute.reason());
                t.putString("by", mute.by());
                m.put(id.toString(), t);
            });
            tag.put("mutes", m);
            CompoundTag n = new CompoundTag();
            names.forEach(n::putUUID);
            tag.put("names", n);
            return tag;
        }
    }
}
