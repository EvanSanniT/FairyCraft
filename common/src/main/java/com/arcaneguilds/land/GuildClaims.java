package com.arcaneguilds.land;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.LandRules.ClaimCheck;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * {@code /guild claim}: guilds buy Overworld chunks with Jewels, following the land plan's allowances. A claim is
 * shown first (price, allowance and an outline of the chunk) and bought with {@code /guild claim confirm}, which
 * checks everything again. Only the leader claims or gives land up; money comes from their own Jewels.
 */
public final class GuildClaims {
    private GuildClaims() {}

    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    private record Pending(long chunk, long until) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    /** The whole of Fiore is locked on the hub map, so a guild has to go past it. */
    private static final String WHERE_FREE = "Brightmarch itself is protected. Land you can claim starts past its edge, about "
            + String.format(java.util.Locale.ROOT, "%,d", com.arcaneguilds.quest.QuestWorld.FIORE_EDGE) + " blocks from the middle.";

    // ---- checks ----

    static boolean protectedChunk(ServerLevel level, ChunkPos c) {
        String dim = Land.dim(level);
        for (var z : LandData.get(level.getServer()).zones()) if (z.box().touchesChunk(dim, c.x, c.z, 0)) return true;
        MinecraftServer server = level.getServer();
        int r = server.getSpawnProtectionRadius();
        if (r > 0 && level.dimension() == Level.OVERWORLD) {
            BlockPos s = level.getSharedSpawnPos();
            var box = LandRules.Box.of(dim, s.getX() - r, 0, s.getZ() - r, s.getX() + r, 0, s.getZ() + r);
            if (box.touchesChunk(dim, c.x, c.z, 0)) return true;
        }
        for (var test : Land.PROTECTED_CHUNKS) if (test.test(level, c)) return true;
        return false;
    }

    static boolean nearOther(LandData d, String us, int cx, int cz) {
        int b = d.buffer;
        for (int dx = -b; dx <= b; dx++)
            for (int dz = -b; dz <= b; dz++) {
                String o = d.owner(LandRules.key(cx + dx, cz + dz));
                if (o != null && !o.equals(us)) return true;
            }
        return false;
    }

    static boolean mostlyWater(ServerLevel level, ChunkPos c) {
        int wet = 0;
        for (int i = 0; i < 4; i++)
            for (int j = 0; j < 4; j++) {
                int x = c.getMinBlockX() + 2 + i * 4, z = c.getMinBlockZ() + 2 + j * 4;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                if (level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.WATER)) wet++;
            }
        return wet >= 9;
    }

    /** The chunks a guild may hold for its reputation and its level. */
    private static int bonus(GuildData.Guild g) {
        return g == null ? 0 : com.arcaneguilds.law.LawRules.guildRank(g.standing()).land() + com.arcaneguilds.guild.GuildLevels.land(g.guildXp);
    }

    static ClaimCheck check(ServerPlayer p, ChunkPos c) {
        GuildData.Guild g = GuildData.get(p.server).of(p.getUUID());
        String key = Land.guildKey(g);
        LandData d = LandData.get(p.server);
        ServerLevel level = p.serverLevel();
        long k = LandRules.key(c.x, c.z);
        String owner = d.owner(k);
        Set<Long> own = key == null ? Set.of() : d.estate(key);
        BlockPos spawn = level.getSharedSpawnPos();
        boolean overworld = level.dimension() == Level.OVERWORLD;
        long price = LandRules.price(own.size() + 1);
        return new ClaimCheck(
                g != null,
                g != null && g.leader.equals(p.getUUID()),
                overworld,
                owner == null || owner.equals(key) ? null : d.displayName(owner),
                owner != null && owner.equals(key),
                overworld && protectedChunk(level, c),
                overworld && key != null && nearOther(d, key, c.x, c.z),
                overworld && mostlyWater(level, c),
                overworld && !LandRules.inWild(c.getMiddleBlockX(), c.getMiddleBlockZ(), spawn.getX(), spawn.getZ(), d.wildMin, d.wildMax),
                own.size(),
                g == null ? 0 : g.members.size(),
                bonus(g),
                LandRules.touches(own, c.x, c.z),
                price,
                Jewels.balance(p.server, p.getUUID()));
    }

    // ---- player commands ----

    static int preview(ServerPlayer p) {
        ChunkPos c = p.chunkPosition();
        ClaimCheck ck = check(p, c);
        String no = LandRules.claimRefusal(ck);
        if (no != null) {
            p.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
            if (ck.protectedLand() && ck.leader() && com.arcaneguilds.quest.QuestWorld.inFiore(p.serverLevel(), p.blockPosition()))
                p.sendSystemMessage(Component.literal(WHERE_FREE).withStyle(ChatFormatting.GRAY));
            return 0;
        }
        PENDING.put(p.getUUID(), new Pending(LandRules.key(c.x, c.z), p.server.getTickCount() + LandRules.CONFIRM_SECONDS * 20L));
        outline(p, c);
        int allow = ck.allowance();
        p.sendSystemMessage(Component.literal("Chunk " + c.x + ", " + c.z + " (blocks " + c.getMinBlockX() + " " + c.getMinBlockZ()
                        + " to " + c.getMaxBlockX() + " " + c.getMaxBlockZ() + ") costs " + LandRules.jewels(ck.price())
                        + ". It would be chunk " + (ck.held() + 1) + " of " + allow + ". ")
                .withStyle(ChatFormatting.GOLD)
                .append(button("[Buy it]", "/guild claim confirm", ChatFormatting.GREEN)));
        return 1;
    }

    static int confirm(ServerPlayer p) {
        Pending pend = PENDING.remove(p.getUUID());
        if (pend == null || pend.until() < p.server.getTickCount()) {
            p.sendSystemMessage(Component.literal("Nothing to confirm. Stand in the chunk and use /guild claim first.").withStyle(ChatFormatting.RED));
            return 0;
        }
        ChunkPos c = new ChunkPos(LandRules.cx(pend.chunk()), LandRules.cz(pend.chunk()));
        if (!p.chunkPosition().equals(c)) {
            p.sendSystemMessage(Component.literal("Stay in the chunk you're claiming, then use /guild claim again.").withStyle(ChatFormatting.RED));
            return 0;
        }
        ClaimCheck ck = check(p, c);                 // everything again, so two claims can't take one chunk
        String no = LandRules.claimRefusal(ck);
        if (no != null) {
            p.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
            return 0;
        }
        if (!Jewels.charge(p.server, p.getUUID(), ck.price(), "FairyCraft: guild land chunk " + c.x + "," + c.z)) {
            p.sendSystemMessage(Component.literal("The payment didn't go through.").withStyle(ChatFormatting.RED));
            return 0;
        }
        GuildData.Guild g = GuildData.get(p.server).of(p.getUUID());
        LandData.get(p.server).claim(pend.chunk(), Land.guildKey(g), g.name);
        tellGuild(p.server, g, p.getGameProfile().getName() + " claimed chunk " + c.x + ", " + c.z + " for "
                + LandRules.jewels(ck.price()) + ". Your guild holds " + (ck.held() + 1) + " of "
                + ck.allowance() + " chunks.");
        outline(p, c);
        return 1;
    }

    static int unclaim(ServerPlayer p) {
        GuildData.Guild g = GuildData.get(p.server).of(p.getUUID());
        String key = Land.guildKey(g);
        LandData d = LandData.get(p.server);
        ChunkPos c = p.chunkPosition();
        long k = LandRules.key(c.x, c.z);
        boolean ours = key != null && p.serverLevel().dimension() == Level.OVERWORLD && key.equals(d.owner(k));
        Set<Long> own = key == null ? Set.of() : d.estate(key);
        String no = LandRules.unclaimRefusal(g != null, g != null && g.leader.equals(p.getUUID()), ours,
                LandRules.staysConnected(own, k));
        if (no != null) {
            p.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
            return 0;
        }
        long back = LandRules.refund(own.size());
        d.unclaim(k);
        Jewels.pay(p.server, p.getUUID(), back, "FairyCraft: guild land given up");
        tellGuild(p.server, g, p.getGameProfile().getName() + " gave up chunk " + c.x + ", " + c.z + " (" + LandRules.jewels(back)
                + " back). Your guild holds " + (own.size() - 1) + " chunks.");
        return 1;
    }

    static int summary(ServerPlayer p) {
        GuildData.Guild g = GuildData.get(p.server).of(p.getUUID());
        if (g == null) {
            p.sendSystemMessage(Component.literal("You're not in a guild."));
            return 0;
        }
        LandData d = LandData.get(p.server);
        Set<Long> own = d.estate(Land.guildKey(g));
        int allow = LandRules.allowance(g.members.size()) + bonus(g);
        p.sendSystemMessage(Component.literal(g.name + " holds " + own.size() + " of " + allow + " chunks ("
                + g.members.size() + (g.members.size() == 1 ? " member" : " members") + ")."
                + (own.size() < allow ? " The next costs " + LandRules.jewels(LandRules.price(own.size() + 1)) + "." : "")
                + (own.size() > allow ? " That's over your allowance, so the guild can't grow until it recruits." : ""))
                .withStyle(ChatFormatting.GOLD));
        List<String> spots = new ArrayList<>();
        for (long k : own) spots.add((LandRules.cx(k) << 4) + " " + (LandRules.cz(k) << 4));
        if (!spots.isEmpty()) p.sendSystemMessage(Component.literal("Chunks (corner x z): " + String.join(", ", spots)));
        for (String line : LandRules.allowanceTable()) p.sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.GRAY));
        return own.size();
    }

    /** A 15 x 9 chunk map around the player: you, your land, other guilds, zones, wilderness. */
    static int map(ServerPlayer p) {
        LandData d = LandData.get(p.server);
        String us = Land.guildKey(GuildData.get(p.server).of(p.getUUID()));
        ChunkPos at = p.chunkPosition();
        ServerLevel level = p.serverLevel();
        boolean overworld = level.dimension() == Level.OVERWORLD;
        String dim = Land.dim(level);
        p.sendSystemMessage(Component.literal("Land around you (north is up):").withStyle(ChatFormatting.GOLD));
        for (int dz = -4; dz <= 4; dz++) {
            MutableComponent row = Component.empty();
            for (int dx = -7; dx <= 7; dx++) {
                int cx = at.x + dx, cz = at.z + dz;
                String o = overworld ? d.owner(LandRules.key(cx, cz)) : null;
                boolean zone = false;
                if (overworld) zone = protectedChunk(level, new ChunkPos(cx, cz));
                else for (var z : d.zones()) if (z.box().touchesChunk(dim, cx, cz, 0)) zone = true;
                ChatFormatting col = dx == 0 && dz == 0 ? ChatFormatting.WHITE
                        : o != null ? (o.equals(us) ? ChatFormatting.GREEN : ChatFormatting.RED)
                        : zone ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY;
                String ch = dx == 0 && dz == 0 ? "+" : o != null || zone ? "\u25A0" : "\u00B7";
                row.append(Component.literal(ch + " ").withStyle(col));
            }
            p.sendSystemMessage(row);
        }
        p.sendSystemMessage(Component.literal("+ you  ").withStyle(ChatFormatting.WHITE)
                .append(Component.literal("\u25A0 your guild  ").withStyle(ChatFormatting.GREEN))
                .append(Component.literal("\u25A0 another guild  ").withStyle(ChatFormatting.RED))
                .append(Component.literal("\u25A0 protected").withStyle(ChatFormatting.AQUA)));
        if (com.arcaneguilds.quest.QuestWorld.inFiore(level, p.blockPosition()))
            p.sendSystemMessage(Component.literal(WHERE_FREE).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    static void outline(ServerPlayer p, ChunkPos c) {
        ServerLevel level = p.serverLevel();
        double y = p.getY() + 0.5;
        for (int i = 0; i <= 16; i += 2) {
            for (double[] xz : new double[][] {{c.getMinBlockX() + i, c.getMinBlockZ()}, {c.getMinBlockX() + i, c.getMinBlockZ() + 16},
                    {c.getMinBlockX(), c.getMinBlockZ() + i}, {c.getMinBlockX() + 16, c.getMinBlockZ() + i}})
                level.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, xz[0], y, xz[1], 2, 0, 0.4, 0, 0);
        }
    }

    static MutableComponent button(String text, String cmd, ChatFormatting colour) {
        return Component.literal(text).withStyle(s -> s.withColor(colour).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(cmd))));
    }

    static void tellGuild(MinecraftServer server, GuildData.Guild g, String msg) {
        for (UUID m : g.members) {
            ServerPlayer mp = server.getPlayerList().getPlayer(m);
            if (mp != null) mp.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.GOLD));
        }
    }

    // ---- guild changes ----

    /** A guild disbanded or lost its last member: its land is held, still protected, for staff review. */
    public static void guildGone(MinecraftServer server, String guildKey) {
        LandData.get(server).abandon(guildKey, System.currentTimeMillis());
    }

    /** Join or invite refusal for the land plan's 15-member cap, or null. */
    public static String memberCapRefusal(GuildData.Guild g) {
        return g.members.size() >= LandRules.MAX_MEMBERS
                ? g.name + " has " + LandRules.MAX_MEMBERS + " members, the most a guild can have." : null;
    }

    // ---- commands ----

    public static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("guild")
                .then(Commands.literal("claim")
                        .executes(c -> preview(c.getSource().getPlayerOrException()))
                        .then(Commands.literal("confirm").executes(c -> confirm(c.getSource().getPlayerOrException()))))
                .then(Commands.literal("unclaim").executes(c -> unclaim(c.getSource().getPlayerOrException())))
                .then(Commands.literal("claims")
                        .executes(c -> summary(c.getSource().getPlayerOrException()))
                        .then(Commands.literal("map").executes(c -> map(c.getSource().getPlayerOrException()))))
                .then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("unclaim").executes(c -> adminUnclaim(c.getSource())))
                        .then(Commands.literal("release")
                                .then(Commands.argument("guild", StringArgumentType.greedyString())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(LandData.get(c.getSource().getServer()).holders(), b))
                                        .executes(c -> adminRelease(c.getSource(), StringArgumentType.getString(c, "guild")))))
                        .then(Commands.literal("review").executes(c -> review(c.getSource())))
                        .then(Commands.literal("range")
                                .executes(c -> range(c.getSource()))
                                .then(Commands.argument("min", IntegerArgumentType.integer(0))
                                        .then(Commands.argument("max", IntegerArgumentType.integer(0))
                                                .executes(c -> setRange(c.getSource(), IntegerArgumentType.getInteger(c, "min"),
                                                        IntegerArgumentType.getInteger(c, "max"))))))
                        .then(Commands.literal("buffer")
                                .then(Commands.argument("chunks", IntegerArgumentType.integer(0, 8))
                                        .executes(c -> setBuffer(c.getSource(), IntegerArgumentType.getInteger(c, "chunks")))))));
    }

    private static int adminUnclaim(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        LandData d = LandData.get(src.getServer());
        long k = LandRules.key(p.chunkPosition().x, p.chunkPosition().z);
        String o = p.serverLevel().dimension() == Level.OVERWORLD ? d.owner(k) : null;
        if (o == null) {
            src.sendFailure(Component.literal("Nobody holds this chunk."));
            return 0;
        }
        String name = d.displayName(o);
        d.unclaim(k);
        src.sendSuccess(() -> Component.literal("Released this chunk from " + name + " (no refund)."), true);
        return 1;
    }

    /** {@code /staff names mark}. */
    public static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> staffNames() {
        return Commands.literal("mark").then(Commands.argument("guild", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                        GuildData.get(c.getSource().getServer()).all().stream().map(g -> g.name), b))
                .then(Commands.literal("clear").executes(c -> adminMark(c, "clear")))
                .then(Commands.literal("block").executes(c -> adminMark(c, "block")))
                .then(Commands.literal("allow").executes(c -> adminMark(c, "allow"))));
    }

    /** Staff take a guild's drawing away, for good or until the leader draws a better one. The server log keeps who did it. */
    private static int adminMark(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, String how) {
        CommandSourceStack src = c.getSource();
        String name = StringArgumentType.getString(c, "guild");
        GuildData.Guild g = GuildData.get(src.getServer()).byName(name);
        if (g == null) {
            src.sendFailure(Component.literal("No guild named " + name + "."));
            return 0;
        }
        com.arcaneguilds.magic.cosmetic.GuildMark.moderate(src.getServer(), g, how);
        LOG.info("Guild mark {} for {} by {}", how, g.name, src.getTextName());
        src.sendSuccess(() -> Component.literal(switch (how) {
            case "allow" -> g.name + " may draw its own guild mark again.";
            case "block" -> "Removed the guild mark " + g.name + " drew, and its leader can't save a new one.";
            default -> "Removed the guild mark " + g.name + " drew. Its leader can draw a new one.";
        }), true);
        return 1;
    }

    private static int adminRelease(CommandSourceStack src, String guild) {
        LandData d = LandData.get(src.getServer());
        String key = d.holders().contains(guild) ? guild : guild.toLowerCase(java.util.Locale.ROOT);
        if (!d.holders().contains(key)) {
            src.sendFailure(Component.literal("No guild land under " + guild + ". /guild admin review lists it."));
            return 0;
        }
        String name = d.displayName(key);
        int n = d.release(key);
        src.sendSuccess(() -> Component.literal("Released " + n + " chunk(s) held by " + name + " (no refund). Back the area up first if in doubt."), true);
        return n;
    }

    /** Land held by disbanded guilds, and landholding guilds with nobody online for 90 days (the plan's review). */
    private static int review(CommandSourceStack src) {
        MinecraftServer server = src.getServer();
        LandData d = LandData.get(server);
        long now = System.currentTimeMillis(), day = 86_400_000L;
        int n = 0;
        for (var e : d.abandoned().entrySet()) {
            String key = e.getKey();
            int chunks = d.estate(key).size();
            long days = (now - e.getValue()) / day;
            src.sendSuccess(() -> Component.literal("Disbanded: " + d.displayName(key) + " (" + key + "), " + chunks
                    + " chunk(s), " + days + " day(s) ago.").withStyle(ChatFormatting.YELLOW), false);
            n++;
        }
        for (String key : d.holders()) {
            if (d.isAbandoned(key)) continue;
            GuildData.Guild g = GuildData.get(server).byName(key);
            if (g == null) continue;
            long latest = 0;
            for (UUID m : g.members) latest = Math.max(latest, d.lastSeen(m));
            if (latest == 0 || now - latest < LandRules.INACTIVE_DAYS * day) continue;
            long days = (now - latest) / day;
            src.sendSuccess(() -> Component.literal("Inactive: " + g.name + ", nobody on for " + days + " days, "
                    + d.estate(key).size() + " chunk(s). Tell the leader, wait 30 days for an appeal, back up, then release.")
                    .withStyle(ChatFormatting.YELLOW), false);
            n++;
        }
        if (n == 0) src.sendSuccess(() -> Component.literal("No guild land needs review."), false);
        return n;
    }

    private static int range(CommandSourceStack src) {
        LandData d = LandData.get(src.getServer());
        src.sendSuccess(() -> Component.literal("Guild land may be claimed " + d.wildMin + " to "
                + (d.wildMax <= 0 ? "any number of" : String.valueOf(d.wildMax)) + " blocks from spawn, with "
                + d.buffer + " chunk(s) between estates."), false);
        return 1;
    }

    private static int setRange(CommandSourceStack src, int min, int max) {
        if (max > 0 && max < min) {
            src.sendFailure(Component.literal("The far edge must be past the near edge (or 0 for no limit)."));
            return 0;
        }
        LandData.get(src.getServer()).setWild(min, max);
        return range(src);
    }

    private static int setBuffer(CommandSourceStack src, int chunks) {
        LandData.get(src.getServer()).setBuffer(chunks);
        return range(src);
    }

    public static void quit(ServerPlayer p) {
        PENDING.remove(p.getUUID());
    }

    public static void reset() {
        PENDING.clear();
    }
}
