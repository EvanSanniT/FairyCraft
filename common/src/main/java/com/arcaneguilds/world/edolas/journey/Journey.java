package com.arcaneguilds.world.edolas.journey;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasMagic;
import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import com.arcaneguilds.world.edolas.arms.ArmsRegistry;
import com.arcaneguilds.world.edolas.counterpart.CounterpartData;
import com.arcaneguilds.world.edolas.faction.FactionWorld;
import com.arcaneguilds.world.edolas.hall.GuildHall;
import com.arcaneguilds.world.edolas.journey.JourneyRules.Step;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.mobs.Legion;
import com.arcaneguilds.world.edolas.parkour.ParkourData;
import com.arcaneguilds.world.edolas.sky.SkyData;
import com.arcaneguilds.world.edolas.wanted.Wanted;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * E3.8: tracks each player's first-visit journey ({@link JourneyRules}) and points the way.
 * <ul>
 *   <li>Progress lives on the player ({@link PlayerStore#extra}), so it survives death and relogging.</li>
 *   <li>Every second, for players in Edolas, the state-based steps are checked (in the hall, Wanted, near Extalia
 *   and so on). Talking to the barkeep or the dealer and taming a Legion are reported by their own code.</li>
 *   <li>The client shows the current step at the top right, with a compass arrow and distance, and a gold pillar
 *   at the target ({@code JourneyHud}, {@code JourneyMarkerFx}). Updates are sent when something changes, or
 *   every 5 seconds while the target moves (the hall, the barkeep).</li>
 *   <li>Landmarks not yet built (Louen, the black market's tunnels, a Legion roost) are set by staff with
 *   {@code /edolas journey landmark <name>}; until then those steps show their hint without a marker.</li>
 * </ul>
 */
public final class Journey {
    public static final String KEY = "arcaneguilds.edolas_journey", FX_PHASE = "edolas_journey";
    static final String DONE = "done", STARTER_GIVEN = "starter", HIDDEN = "hidden";

    private Journey() {}

    private record Sent(int done, @Nullable BlockPos target, long at) {}

    private static final Map<UUID, Sent> SENT = new HashMap<>();

    // ---- progress ----

    static CompoundTag tag(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (!extra.contains(KEY)) extra.put(KEY, new CompoundTag());
        return extra.getCompound(KEY);
    }

    public static int done(ServerPlayer p) {
        return tag(p).getInt(DONE);
    }

    public static boolean isDone(ServerPlayer p, Step s) {
        return (done(p) & s.bit()) != 0;
    }

    /** Marks {@code s} done (once): a chat line, a chime and the step's shards; the last one finishes the journey. */
    public static void complete(ServerPlayer p, Step s) {
        int before = done(p);
        if ((before & s.bit()) != 0) return;
        int now = before | s.bit();
        tag(p).putInt(DONE, now);
        give(p, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), JourneyRules.STEP_SHARDS));
        p.sendSystemMessage(Component.literal("Journey: " + s.title + " ✔ (" + JourneyRules.count(now) + "/"
                + Step.values().length + ")").withStyle(ChatFormatting.GOLD));
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.4f);
        if (JourneyRules.finished(now)) {
            give(p, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), JourneyRules.FINISH_SHARDS));
            p.sendSystemMessage(Component.literal("You've seen Edolas: the guild, the kingdom, the Exstallians and your other self. "
                    + JourneyRules.FINISH_SHARDS + " Lacrima Shards from the guild.").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        sync(p, true);
    }

    private static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) p.drop(s, false);
    }

    // ---- what the game reports ----

    /**
     * A faction NPC was right-clicked. The barkeep hands a first-timer the starter weapon (a part-charged Sealed
     * Flame Blade: the guild's are all contraband, so carry it carefully); the dealer counts as meeting the
     * black market.
     */
    public static void talked(ServerPlayer p, Entity npc, boolean dealer) {
        if (dealer) {
            complete(p, Step.BLACK_MARKET);
            return;
        }
        var w = FactionWorld.get(p.server);
        if (w.barkeep == null || !w.barkeep.equals(npc.getUUID())) return;
        var t = tag(p);
        if (!t.getBoolean(STARTER_GIVEN)) {
            var blade = new ItemStack(ArmsRegistry.item(Kind.SEALED_FLAME_BLADE).get());
            Charges.set(blade, JourneyRules.STARTER_CHARGES, Kind.SEALED_FLAME_BLADE.maxCharges);
            give(p, blade);
            t.putBoolean(STARTER_GIVEN, true);
            p.sendSystemMessage(Component.literal("Guild Barkeep: ").withStyle(ChatFormatting.GOLD).append(Component.literal(
                    "New face? Take this, it's got a few charges left. Keep it out of sight of the Royal Army: everything "
                            + "the guild owns is contraband.").withStyle(ChatFormatting.WHITE)));
        }
        complete(p, Step.STARTER);
    }

    /** A Legion was tamed. */
    public static void tamed(ServerPlayer p) {
        complete(p, Step.LEGION);
    }

    // ---- checking and pointing ----

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!Edolas.contains(p)) {
                if (SENT.remove(p.getUUID()) != null) clear(p);
                continue;
            }
            check(p);
            sync(p, false);
        }
    }

    /** Checks the steps that are a state of the world (public for tests). */
    public static void check(ServerPlayer p) {
        var server = p.server;
        int d = done(p);
        if ((d & Step.ARRIVE.bit()) == 0) complete(p, Step.ARRIVE);
        BlockPos at = p.blockPosition();
        var site = GuildHall.currentSite(server);
        if (site != null && (d & Step.GUILD_HALL.bit()) == 0 && GuildHall.box(server, site).inflate(2).contains(p.position()))
            complete(p, Step.GUILD_HALL);
        if ((d & Step.MINE.bit()) == 0 && p.getStats().getValue(Stats.BLOCK_MINED.get(EdolasRegistry.LACRIMA_ORE.get())) > 0)
            complete(p, Step.MINE);
        if ((d & Step.X_BALL.bit()) == 0 && p.hasEffect(EdolasMagic.xBallEffect())) complete(p, Step.X_BALL);
        var w = FactionWorld.get(server);
        if ((d & Step.PLAZA.bit()) == 0 && w.inCity(at)) complete(p, Step.PLAZA);
        if ((d & Step.CHASED.bit()) == 0 && Wanted.stars(p) > 0) complete(p, Step.CHASED);
        if ((d & Step.PARKOUR.bit()) == 0 && ParkourData.get(server).cleared.contains(p.getUUID())) complete(p, Step.PARKOUR);
        if ((d & Step.LEGION.bit()) == 0 && p.getVehicle() instanceof Legion l && p.getUUID().equals(l.owner()))
            complete(p, Step.LEGION);
        if ((d & Step.EXTALIA.bit()) == 0 && w.nearExtalia(at)) complete(p, Step.EXTALIA);
        if ((d & Step.COUNTERPART.bit()) == 0) {
            var r = CounterpartData.get(server).record(p.getUUID());
            if (r != null && r.finished()) complete(p, Step.COUNTERPART);
        }
    }

    /** Where the marker for {@code s} points, or null for no marker. */
    public static @Nullable BlockPos target(ServerPlayer p, Step s) {
        if (s.landmark == null) return null;
        var server = p.server;
        var set = JourneyData.get(server).landmarks.get(s.landmark);
        if (set != null) return set;
        return switch (s.landmark) {
            case "hall" -> hallCentre(server);
            case "barkeep" -> {
                var w = FactionWorld.get(server);
                var hall = GuildHall.level(server);
                Entity b = w.barkeep == null || hall == null ? null : hall.getEntity(w.barkeep);
                yield b != null ? b.blockPosition() : hallCentre(server);
            }
            case "plaza" -> {
                var built = com.arcaneguilds.world.edolas.city.RoyalCity.spot(server, "plaza");  // E2.1 Phase C
                if (built != null) yield built;
                var w = FactionWorld.get(server);
                yield w.cityMin == null || w.cityMax == null ? null
                        : new BlockPos((w.cityMin.getX() + w.cityMax.getX()) / 2, w.cityMin.getY(), (w.cityMin.getZ() + w.cityMax.getZ()) / 2);
            }
            case "parkour" -> {
                var board = ParkourData.get(server).board;
                yield board != null && board.dimension() == Edolas.LEVEL ? board.pos() : null;
            }
            case "extalia" -> SkyData.get(server).extalia;
            default -> null;
        };
    }

    private static @Nullable BlockPos hallCentre(MinecraftServer server) {
        var site = GuildHall.currentSite(server);
        return site == null ? null : BlockPos.containing(GuildHall.box(server, site).getCenter());
    }

    /** Sends the HUD what to show, if it changed (or always with {@code force}). */
    static void sync(ServerPlayer p, boolean force) {
        int d = done(p);
        Step s = JourneyRules.current(d);
        BlockPos target = s == null ? null : target(p, s);
        long now = p.server.getTickCount();
        var last = SENT.get(p.getUUID());
        boolean moved = last != null && target != null && (last.target == null || last.target.distSqr(target) > 16);
        if (!force && last != null && last.done == d && !moved && (target == null || now - last.at < 100)) return;
        SENT.put(p.getUUID(), new Sent(d, target, now));
        var t = new CompoundTag();
        t.putString("phase", FX_PHASE);
        boolean show = s != null && !tag(p).getBoolean(HIDDEN);
        t.putBoolean("show", show);
        if (show) {
            t.putInt("count", JourneyRules.count(d));
            t.putInt("total", Step.values().length);
            t.putString("title", s.title);
            t.putString("hint", s.hint);
            t.putBoolean("optional", s.optional);
            if (target != null) {
                t.putBoolean("target", true);
                t.putInt("x", target.getX());
                t.putInt("y", target.getY());
                t.putInt("z", target.getZ());
            }
        }
        ModNetwork.sendEffect(p, t);
    }

    private static void clear(ServerPlayer p) {
        var t = new CompoundTag();
        t.putString("phase", FX_PHASE);
        t.putBoolean("show", false);
        ModNetwork.sendEffect(p, t);
    }

    public static void reset() {
        SENT.clear();
    }

    // ---- commands ----

    public static void playerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("journey")
                .executes(c -> list(c.getSource().getPlayerOrException()))
                .then(Commands.literal("skip").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    if (!JourneyRules.maySkip(done(p))) {
                        p.displayClientMessage(Component.literal("Only an optional step can be skipped."), true);
                        return 0;
                    }
                    Step s = JourneyRules.current(done(p));
                    tag(p).putInt(DONE, done(p) | JourneyRules.skipped(s));  // skipped: no shards
                    p.sendSystemMessage(Component.literal("Journey: skipped " + s.title + (s == Step.PARKOUR ? " and the black market. Its dealer waits until you finish the course." : ".")).withStyle(ChatFormatting.GRAY));
                    sync(p, true);
                    return 1;
                }))
                .then(Commands.literal("hide").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    boolean hidden = !tag(p).getBoolean(HIDDEN);
                    tag(p).putBoolean(HIDDEN, hidden);
                    p.displayClientMessage(Component.literal(hidden ? "Journey marker hidden (/journey hide to show it)." : "Journey marker shown."), true);
                    sync(p, true);
                    return 1;
                })));
    }

    private static int list(ServerPlayer p) {
        int d = done(p);
        Step current = JourneyRules.current(d);
        p.sendSystemMessage(Component.literal("Edolas journey (" + JourneyRules.count(d) + "/" + Step.values().length + "):")
                .withStyle(ChatFormatting.GOLD));
        for (Step s : JourneyRules.ORDER) {
            boolean ok = (d & s.bit()) != 0;
            var line = Component.literal((ok ? " ✔ " : s == current ? " ➜ " : " · ") + s.title)
                    .withStyle(ok ? ChatFormatting.GREEN : s == current ? ChatFormatting.YELLOW : ChatFormatting.GRAY);
            if (s == current) line.append(Component.literal(" — " + s.hint).withStyle(ChatFormatting.WHITE));
            p.sendSystemMessage(line);
        }
        return 1;
    }

    /** Staff: {@code /edolas journey landmark <name> [clear] | set <player> <step> | reset <player>}. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        var landmarks = Arrays.stream(Step.values()).map(s -> s.landmark).filter(java.util.Objects::nonNull).distinct().toList();
        var steps = Arrays.stream(Step.values()).map(s -> s.name().toLowerCase()).toList();
        return Commands.literal("journey")
                .then(Commands.literal("landmark").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((c, sb) -> SharedSuggestionProvider.suggest(landmarks, sb))
                        .executes(c -> {
                            String name = StringArgumentType.getString(c, "name");
                            var pos = c.getSource().getPlayerOrException().blockPosition();
                            var data = JourneyData.get(c.getSource().getServer());
                            data.landmarks.put(name, pos);
                            data.setDirty();
                            c.getSource().sendSuccess(() -> Component.literal("Journey landmark " + name + " set at " + pos.toShortString()), true);
                            return 1;
                        })
                        .then(Commands.literal("clear").executes(c -> {
                            String name = StringArgumentType.getString(c, "name");
                            var data = JourneyData.get(c.getSource().getServer());
                            data.landmarks.remove(name);
                            data.setDirty();
                            c.getSource().sendSuccess(() -> Component.literal("Journey landmark " + name + " cleared"), true);
                            return 1;
                        }))))
                .then(Commands.literal("set").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("step", StringArgumentType.word())
                                .suggests((c, sb) -> SharedSuggestionProvider.suggest(steps, sb))
                                .executes(c -> {
                                    var p = EntityArgument.getPlayer(c, "player");
                                    Step s;
                                    try {
                                        s = Step.valueOf(StringArgumentType.getString(c, "step").toUpperCase());
                                    } catch (IllegalArgumentException e) {
                                        c.getSource().sendFailure(Component.literal("No such step."));
                                        return 0;
                                    }
                                    // Everything before the step is done; it is the current one.
                                    tag(p).putInt(DONE, JourneyRules.before(s));
                                    sync(p, true);
                                    c.getSource().sendSuccess(() -> Component.literal(p.getGameProfile().getName() + "'s journey is at " + s.title), true);
                                    return 1;
                                }))))
                .then(Commands.literal("reset").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    var p = EntityArgument.getPlayer(c, "player");
                    PlayerStore.INSTANCE.extra(p).remove(KEY);
                    sync(p, true);
                    c.getSource().sendSuccess(() -> Component.literal(p.getGameProfile().getName() + "'s journey is reset"), true);
                    return 1;
                })));
    }
}
