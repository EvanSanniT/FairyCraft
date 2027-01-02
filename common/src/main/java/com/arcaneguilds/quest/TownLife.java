package com.arcaneguilds.quest;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.registry.ModRegistry;
import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.mojang.logging.LogUtils;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Life in Fiore's towns ({@code data/arcaneguilds/town_life/towns.json}): people in the streets, and every 35 to 55
 * minutes something the whole server can join, in turn a festival ({@link Festival}) and an attack by a dark guild
 * ({@link TownAttack}). {@code /town} takes players there.
 *
 * <p>The city everybody joins in is no such town, and stays free of all this (Evan, Dec 24 2026: "keep the spawn hub
 * virtually clear"). The Quest Village, where new mages go first, has people and festivals but is never attacked.</p>
 */
public final class TownLife {
    private TownLife() {}

    private static final Logger LOG = LogUtils.getLogger();
    static final int FIRST = 20 * 60 * 15, LEAST = 20 * 60 * 35, MORE = 20 * 60 * 20;
    /** People are out while a player is this near, and go in again beyond {@link #GONE}. */
    static final int NEAR = 72, GONE = 110;
    /** At most this many people in the streets of all towns together. */
    static final int MOST = 110;
    private static final int STREETS = 7000, STREETS_LEAST = 60, EDGE = 5;

    // ---- the data ----

    record Town(String name, String title, int folk, String raid, String festival, List<String> looks, List<String> lines) {}

    record Raid(String guild, String colour, List<List<String>> grunts, List<Object> captain) {}

    static final class Towns {
        Map<String, Raid> raids = Map.of();
        Map<String, Town> towns = Map.of();
        Map<String, String> titles = Map.of();
        List<String> lines = List.of(), thanks = List.of();
        List<List<String>> chats = List.of();
        @SerializedName("festival_lines")
        List<String> festivalLines = List.of();
    }

    private static final Towns DATA = read();

    private static Towns read() {
        try (var in = TownLife.class.getResourceAsStream("/data/arcaneguilds/town_life/towns.json")) {
            var t = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Towns.class);
            var kept = new LinkedHashMap<>(t.towns);
            t.towns = kept;
            return t;
        } catch (Exception e) {
            LOG.error("Can't read the towns", e);
            return new Towns();
        }
    }

    static Towns data() {
        return DATA;
    }

    // ---- the state ----

    /** Where a town's people can walk: every spot under the sky that the middle of the town leads to on foot. */
    record Streets(BlockPos middle, List<BlockPos> all, java.util.Set<BlockPos> set, List<BlockPos> heart) {}

    /** How far from the middle of a town its market reaches, where most people spend their day. */
    private static final int HEART = 20;

    private static final Map<String, Streets> STREETS_OF = new HashMap<>();
    private static final Map<String, List<Townsperson>> PEOPLE = new HashMap<>();
    private static final Map<String, Integer> TRY_AGAIN = new HashMap<>();
    private static long nextAt = -1;
    private static boolean raidNext;

    private record Chat(Townsperson a, Townsperson b, List<String> words, long start) {}

    private static final List<Chat> CHATS = new ArrayList<>();

    static void init() {
        TickEvent.SERVER_POST.register(TownLife::tick);
        EntityEvent.LIVING_CHECK_SPAWN.register((e, level, x, y, z, type, spawner) -> type == net.minecraft.world.entity.MobSpawnType.NATURAL
                && e instanceof net.minecraft.world.entity.monster.Enemy && level instanceof ServerLevel l && in(l, BlockPos.containing(x, y, z), 8)
                ? EventResult.interruptFalse() : EventResult.pass());
        EntityEvent.LIVING_HURT.register((victim, source, amount) -> {
            TownAttack.hurt(victim, source, amount);
            return Festival.hit(victim, source) ? EventResult.interruptFalse() : EventResult.pass();
        });
        // What a festival or an attack left behind when the server stopped goes as its chunk loads.
        EntityEvent.ADD.register((e, level) -> !level.isClientSide && (e.getTags().contains(Festival.TAG) && !Festival.owns(e)
                || e.getTags().contains(TownAttack.TAG) && !TownAttack.owns(e)) ? EventResult.interruptFalse() : EventResult.pass());
        LifecycleEvent.SERVER_STOPPING.register(s -> {
            stop(s);
            STREETS_OF.clear();
            TRY_AGAIN.clear();
            CHATS.clear();
            PEOPLE.values().forEach(l -> l.forEach(Entity::discard));
            PEOPLE.clear();
            nextAt = -1;
        });
    }

    /** Ends whatever is going on. */
    public static void stop(MinecraftServer server) {
        Festival.end(server, false);
        TownAttack.end(server, false);
    }

    static boolean busy() {
        return Festival.town() != null || TownAttack.town() != null;
    }

    private static void tick(MinecraftServer server) {
        Festival.tick(server);
        TownAttack.tick(server);
        if (server.getTickCount() % 20 != 0) return;
        var level = server.overworld();
        for (var id : DATA.towns.keySet()) people(level, id);
        chats(level);
        if (!server.isDedicatedServer() || busy()) return;
        long now = server.getTickCount();
        if (nextAt < 0) nextAt = now + FIRST;
        if (now < nextAt) return;
        nextAt = now + 20 * 60;                                              // nobody here, or nowhere to hold it: again in a minute
        if (level.players().stream().noneMatch(p -> !p.isSpectator() && !p.isCreative())) return;
        var r = level.getRandom();
        boolean raid = raidNext && level.getDifficulty() != Difficulty.PEACEFUL;
        var fit = DATA.towns.keySet().stream().filter(t -> stand(server, t) != null && (!raid || !DATA.towns.get(t).raid.isEmpty())).toList();
        if (fit.isEmpty()) return;
        String town = fit.get(r.nextInt(fit.size()));
        if (raid ? TownAttack.start(server, town) : Festival.start(server, town)) {
            raidNext = !raidNext;
            nextAt = now + LEAST + r.nextInt(MORE);
        }
    }

    // ---- where the towns are ----

    static @Nullable QuestWorld.Stand stand(MinecraftServer server, String town) {
        return QuestWorld.Data.get(server).stands.get(town);
    }

    /** Whether a spot is in a town or within {@code margin} blocks of one: no wild monsters turn up there. */
    static boolean in(ServerLevel level, BlockPos p, int margin) {
        if (level.dimension() != Level.OVERWORLD) return false;
        for (String town : towns()) {
            var s = stand(level.getServer(), town);
            if (s != null && s.near(p.getX(), p.getZ(), p.getX(), p.getZ(), margin)) return true;
        }
        return false;
    }

    private static final TicketType<ChunkPos> TICKET = TicketType.create("arcaneguilds_town", Comparator.comparingLong(ChunkPos::toLong));

    /** Keeps a town loaded while something goes on there, or lets it go again. */
    static void hold(ServerLevel level, String town, boolean on) {
        var stand = stand(level.getServer(), town);
        if (stand == null) return;
        int[] b = stand.box();
        for (int cx = b[0] >> 4; cx <= b[3] >> 4; cx++)
            for (int cz = b[2] >> 4; cz <= b[5] >> 4; cz++) {
                var c = new ChunkPos(cx, cz);
                if (on) level.getChunkSource().addRegionTicket(TICKET, c, 2, c);
                else level.getChunkSource().removeRegionTicket(TICKET, c, 2, c);
            }
    }

    static boolean loaded(ServerLevel level, String town) {
        var stand = stand(level.getServer(), town);
        if (stand == null) return false;
        int[] b = stand.box();
        for (int cx = b[0] >> 4; cx <= b[3] >> 4; cx++)
            for (int cz = b[2] >> 4; cz <= b[5] >> 4; cz++) if (level.getChunkSource().getChunkNow(cx, cz) == null) return false;
        return true;
    }

    /** The streets of a town, once all of it is loaded; null before that, or when it has none to speak of. */
    static @Nullable Streets streets(ServerLevel level, String town) {
        var known = STREETS_OF.get(town);
        if (known != null) return known;
        int now = level.getServer().getTickCount();
        if (TRY_AGAIN.getOrDefault(town, 0) > now || !loaded(level, town)) return null;
        TRY_AGAIN.put(town, now + 20 * 60);
        var stand = stand(level.getServer(), town);
        var found = walk(level, stand.at(), stand.box());
        if (found != null) STREETS_OF.put(town, found);
        return found;
    }

    /** Follows the ground on foot from spots round the middle and keeps the widest stretch it finds. */
    static @Nullable Streets walk(ServerLevel level, BlockPos middle, int[] box) {
        var onGround = walk(level, middle, box, true);
        return onGround != null ? onGround : walk(level, middle, box, false);          // a town on piers has no other streets
    }

    private static @Nullable Streets walk(ServerLevel level, BlockPos middle, int[] box, boolean onGround) {
        var seen = new java.util.HashSet<BlockPos>();
        List<BlockPos> best = List.of();
        for (int ring = 0; ring <= 40 && best.size() < STREETS / 3; ring += 4)
            for (int i = 0; i < (ring == 0 ? 1 : 12); i++) {
                double a = i * Math.PI / 6;
                int x = middle.getX() + (int) Math.round(Math.cos(a) * ring), z = middle.getZ() + (int) Math.round(Math.sin(a) * ring);
                var from = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (seen.contains(from) || !street(level, from, box) || onGround && com.arcaneguilds.world.Ground.building(level, from)) continue;
                var part = new ArrayList<BlockPos>();
                var todo = new ArrayDeque<BlockPos>(List.of(from));
                seen.add(from);
                while (!todo.isEmpty() && part.size() < STREETS) {
                    var p = todo.poll();
                    part.add(p);
                    for (var d : Direction.Plane.HORIZONTAL)
                        for (int dy : new int[]{0, 1, -1}) {
                            var n = p.relative(d).above(dy);
                            if (!street(level, n, box)) continue;
                            if (seen.add(n)) todo.add(n);
                            break;
                        }
                }
                if (part.size() > best.size()) best = part;
            }
        var low = best.stream().filter(p -> !com.arcaneguilds.world.Ground.building(level, p)).toList();             // stairs may lead up to a terrace, a wall or a roof
        if (low.size() >= STREETS_LEAST) best = low;
        if (best.size() < STREETS_LEAST) return null;
        double sx = 0, sz = 0;                                               // the square: the open spot nearest the middle of it all
        for (var p : best) {
            sx += p.getX();
            sz += p.getZ();
        }
        double mx = sx / best.size(), mz = sz / best.size();
        var set = new LinkedHashSet<>(best);
        var square = best.stream().max(Comparator.comparingDouble(p -> room(set, p, 3) * 40 - Math.hypot(p.getX() - mx, p.getZ() - mz))).orElseThrow();
        var heart = best.stream().filter(p -> p.closerThan(middle.atY(p.getY()), HEART)).toList();
        if (heart.size() < 80) heart = best.stream().filter(p -> p.closerThan(square, HEART)).toList();
        return new Streets(square, List.copyOf(best), set, heart);
    }

    private static boolean street(ServerLevel level, BlockPos p, int[] box) {
        return p.getX() > box[0] + EDGE && p.getX() < box[3] - EDGE && p.getZ() > box[2] + EDGE && p.getZ() < box[5] - EDGE
                && QuestWorld.standable(level, p) && level.canSeeSky(p);
    }

    /** How much of a square of {@code r} blocks round a spot is flat street, from 0 to 1. */
    static double room(java.util.Set<BlockPos> streets, BlockPos p, int r) {
        int n = 0;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (streets.contains(p.offset(dx, 0, dz))) n++;
        return n / (double) ((2 * r + 1) * (2 * r + 1));
    }

    // ---- the people ----

    private static void people(ServerLevel level, String id) {
        var out = PEOPLE.computeIfAbsent(id, k -> new ArrayList<>());
        out.removeIf(Entity::isRemoved);
        var stand = stand(level.getServer(), id);
        if (stand == null) {
            out.forEach(Entity::discard);
            return;
        }
        double least = Double.MAX_VALUE;
        int[] b = stand.box();
        for (var p : level.players()) if (!p.isSpectator())
            least = Math.min(least, Math.hypot(Math.max(0, Math.max(b[0] - p.getX(), p.getX() - b[3])), Math.max(0, Math.max(b[2] - p.getZ(), p.getZ() - b[5]))));
        if (least > GONE - 50) {
            out.stream().filter(f -> f.job.isEmpty()).forEach(Entity::discard);   // a festival keeps its dancers and cooks
            return;
        }
        if (least > NEAR - 40) return;
        var streets = streets(level, id);
        if (streets == null) return;
        var town = DATA.towns.get(id);
        boolean raid = id.equals(TownAttack.town()) && TownAttack.fighting(), party = id.equals(Festival.town());
        if (raid) {
            for (var f : out) {
                f.setMood(Townsperson.Mood.FLEE);
                if (f.tickCount % 3 == 0 && f.getRandom().nextInt(6) == 0) f.discard();   // home, and the door shut
            }
            return;
        }
        boolean night = level.isNight();
        int want = party ? town.folk + 5 : level.isRaining() ? town.folk / 3 : night ? Math.max(2, town.folk / 3) : town.folk;
        var strollers = out.stream().filter(f -> f.job.isEmpty()).toList();
        if (strollers.size() > want && level.getRandom().nextInt(4) == 0) strollers.getLast().discard();
        boolean needsWatch = strollers.stream().noneMatch(f -> LivingTowns.GUARD.equals(f.look()));
        boolean needsSeller = strollers.stream().noneMatch(f -> f.look().equals("town_merchant"));
        for (int n = strollers.size(); n < want && PEOPLE.values().stream().mapToInt(List::size).sum() < MOST; n++) {
            var at = pick(level.getRandom(), level.getRandom().nextInt(5) < 3 ? streets.heart : streets.all);   // most of them at the market
            if (level.getNearestPlayer(at.getX(), at.getY(), at.getZ(), 9, false) != null) continue;
            if (needsWatch) needsWatch = bringOut(level, id, at, LivingTowns.GUARD, "") == null;
            else if (needsSeller) needsSeller = bringOut(level, id, at, "town_merchant", "") == null;
            else bringOut(level, id, at, look(level.getRandom(), town, party), "");
        }
        for (var f : strollers) {
            if (f.mood() == Townsperson.Mood.FLEE) f.setMood(Townsperson.Mood.CALM);
            if (!streets.set.contains(f.blockPosition()) && f.tickCount % 200 < 20 && !f.blockPosition().closerThan(streets.middle, 70)) f.discard();
        }
    }

    private static String look(RandomSource r, Town town, boolean party) {
        if (party && r.nextInt(3) > 0) return List.of("festival_red", "festival_blue", "festival_green", "festival_plum").get(r.nextInt(4));
        return town.looks.get(r.nextInt(town.looks.size()));
    }

    /** Puts one person of a town on a spot; null when the world won't have them. */
    static @Nullable Townsperson bringOut(ServerLevel level, String town, BlockPos at, String look, String job) {
        var f = ModRegistry.TOWNSPERSON.get().create(level);
        if (f == null) return null;
        f.town = town;
        f.job = job;
        f.setLook(look);
        // One in seven is a child, and nobody is quite as tall as the next.
        boolean child = job.isEmpty() && !LivingTowns.GUARD.equals(look) && !look.equals("town_merchant") && f.getRandom().nextInt(7) == 0 && !look.equals("town_grandmother") && !look.equals("village_elder");
        var size = f.getAttribute(Attributes.SCALE);
        if (size != null) size.setBaseValue(child ? .62 : .93 + f.getRandom().nextFloat() * .1);
        f.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, f.getRandom().nextFloat() * 360, 0);
        if (!level.addFreshEntity(f)) return null;
        PEOPLE.computeIfAbsent(town, k -> new ArrayList<>()).add(f);
        return f;
    }

    static List<Townsperson> peopleOf(String town) {
        return PEOPLE.getOrDefault(town, List.of()).stream().filter(f -> !f.isRemoved()).toList();
    }

    /** Where a stroller goes next. */
    static @Nullable BlockPos somewhere(Townsperson f, boolean flee) {
        var streets = STREETS_OF.get(f.town);
        if (streets == null) return null;
        BlockPos best = null;
        if (!flee && f.getRandom().nextInt(100) < LivingTowns.marketChance(
                f.level().getDayTime(), f.look(), f.town.equals(Festival.town()))) {                         // back to the market, or as far that way as one walk goes
            var to = pick(f.getRandom(), streets.heart);
            for (int i = 0; i < 40 && !to.closerThan(f.blockPosition(), 22); i++) {
                var p = pick(f.getRandom(), streets.all);
                if (p.closerThan(f.blockPosition(), 22) && (best == null || p.distSqr(to) < best.distSqr(to))) best = p;
            }
            return best == null ? to : best;
        }
        for (int i = 0; i < 12; i++) {
            var p = streets.all.get(f.getRandom().nextInt(streets.all.size()));
            if (flee) {
                if (best == null || p.distSqr(streets.middle) > best.distSqr(streets.middle)) best = p;
            } else if (p.closerThan(f.blockPosition(), 22)) return p;
        }
        return best;
    }

    // ---- what they say ----

    private static void chats(ServerLevel level) {
        long now = level.getGameTime();
        CHATS.removeIf(c -> {
            long t = now - c.start;
            boolean over = t >= 20L * 4 * c.words.size() || c.a.isRemoved() || c.b.isRemoved()
                    || c.a.mood() != Townsperson.Mood.TALK || c.b.mood() != Townsperson.Mood.TALK;
            if (over) {
                for (var f : List.of(c.a, c.b)) if (f.mood() == Townsperson.Mood.TALK) f.setMood(Townsperson.Mood.CALM);
            } else if (t % 80 < 20) (t / 80 % 2 == 0 ? c.a : c.b).say(c.words.get((int) (t / 80)), 75);
            return over;
        });
        var r = level.getRandom();
        for (var e : PEOPLE.entrySet()) {
            var free = e.getValue().stream().filter(f -> !f.isRemoved() && f.job.isEmpty() && !LivingTowns.GUARD.equals(f.look()) && f.mood() == Townsperson.Mood.CALM).toList();
            if (free.size() < 2 || r.nextInt(5) > 0 || DATA.chats.isEmpty()) continue;
            var a = free.get(r.nextInt(free.size()));
            if (e.getKey().equals(Festival.town()) && !DATA.festivalLines.isEmpty()) {
                a.say(pick(r, DATA.festivalLines), 80);
                continue;
            }
            for (var b : free) if (b != a && b.distanceToSqr(a) < 36) {
                a.talkTo(b);
                b.talkTo(a);
                CHATS.add(new Chat(a, b, pick(r, DATA.chats), now));
                break;
            }
        }
    }

    static <T> T pick(RandomSource r, List<T> of) {
        return of.get(r.nextInt(of.size()));
    }

    /** What somebody answers a player who talks to them: news first, then the talk of their town. */
    static void answer(Townsperson f, ServerPlayer p) {
        var r = f.getRandom();
        var town = DATA.towns.get(f.town);
        if (f.job.isEmpty() && f.look().equals("town_merchant") && !f.town.equals(TownAttack.town())) {
            LivingTowns.market(f, p);
            return;
        }
        var record = com.arcaneguilds.law.Law.file(p);
        boolean guard = LivingTowns.GUARD.equals(f.look());
        String greeting = LivingTowns.greeting(record.reputation, record.stars(), guard);
        String line = greeting.isEmpty() ? null : LivingTowns.line(greeting);
        if (!guard && record.stars() == 0 && r.nextInt(3) == 0) line = news(p, f.town);
        if (line == null) {
            var from = town == null || r.nextInt(5) < 2 ? DATA.lines : town.lines;
            if (f.town.equals(Festival.town())) from = DATA.festivalLines;
            line = from.isEmpty() ? "..." : pick(r, from);
        }
        f.say(line, 100);
        p.sendSystemMessage(Component.literal((guard ? LivingTowns.line("guard") : DATA.titles.getOrDefault(f.look(), "Townsperson")) + ": ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(line).withStyle(ChatFormatting.WHITE)));
    }

    private static @Nullable String news(ServerPlayer p, String here) {
        String raid = TownAttack.town(), party = Festival.town();
        if (raid != null && !raid.equals(here)) return DATA.raids.get(DATA.towns.get(raid).raid).guild + " is attacking " + DATA.towns.get(raid).name + "! Somebody has to help them.";
        if (party != null && !party.equals(here)) return "There is a festival in " + DATA.towns.get(party).name + " right now. Why are you still here?";
        var lord = WildLords.foe();
        if (lord != null) return lord.getName().getString() + " walks near " + lord.getBlockX() + ", " + lord.getBlockZ() + ". Take friends if you go.";
        var theme = Seasons.theme();
        return "It is " + theme.title + ": " + theme.news + ".";
    }

    // ---- telling everybody, and getting there ----

    static MutableComponent button() {
        return Welcome.button(Component.literal("Go there"), "/town").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
    }

    static void tell(MinecraftServer server, String text, ChatFormatting colour, boolean button) {
        var line = Component.literal("[Brightmarch] ").withStyle(ChatFormatting.GOLD).append(Component.literal(text).withStyle(colour));
        if (button) line.append(" ").append(button());
        server.getPlayerList().broadcastSystemMessage(line, false);
    }

    private static @Nullable String goingOn() {
        return TownAttack.town() != null ? TownAttack.town() : Festival.town();
    }

    /** Why {@code /town} has nowhere to take this player, or null. */
    public static @Nullable String refusal(ServerPlayer p) {
        String town = goingOn();
        if (town == null) return "No town has a festival or needs help right now. Chat says when one does.";
        if (p.level().dimension() != Level.OVERWORLD) return "/town works from the main world. Use /spawn first.";
        if (com.arcaneguilds.magic.PracticeArena.active(p)) return "Finish your practice first.";
        if (streets(p.serverLevel(), town) == null) return "Give them a moment and try again.";
        var stand = stand(p.server, town);
        return stand != null && stand.contains(p.blockPosition()) ? "You are already in " + DATA.towns.get(town).name + "." : null;
    }

    /** Puts a player in the street, a little way off from the square and looking at it. */
    public static void arrive(ServerPlayer p) {
        String town = goingOn();
        var streets = town == null ? null : STREETS_OF.get(town);
        if (streets == null) return;
        var r = p.getRandom();
        var fit = streets.all.stream().filter(c -> Math.abs(Math.sqrt(c.distSqr(streets.middle)) - 18) < 5).toList();
        var at = pick(r, fit.isEmpty() ? streets.all : fit);
        float yaw = (float) Math.toDegrees(Math.atan2(at.getX() - streets.middle.getX(), streets.middle.getZ() - at.getZ()));
        p.teleportTo(p.server.overworld(), at.getX() + .5, at.getY(), at.getZ() + .5, yaw, 0);
        p.resetFallDistance();
        Quests.changed(p);
        p.serverLevel().playSound(null, at, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .4f, 1.4f);
        p.sendSystemMessage(Component.literal("Welcome to " + DATA.towns.get(town).name + ". ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(town.equals(TownAttack.town()) ? "Drive the raiders out before they reach the square! "
                        : "Look for the food stalls, the wish lanterns and the straw ogres. ").withStyle(ChatFormatting.YELLOW))
                .append(Welcome.button(Component.literal("Back to spawn"), "/spawn")));
    }

    /** The panel with the arrow, when a world event isn't using it: an attack for everybody, a festival only for those who are there. */
    static void writeHud(ServerPlayer p, CompoundTag t) {
        String town = goingOn();
        var streets = town == null || t.contains("world_event") ? null : STREETS_OF.get(town);
        if (streets == null) return;
        var ev = new CompoundTag();
        boolean raid = town.equals(TownAttack.town());
        if (!raid && !(p.level().dimension() == Level.OVERWORLD && p.blockPosition().closerThan(streets.middle, GONE))) return;
        ev.putString("title", raid ? "Attack on " + DATA.towns.get(town).title : DATA.towns.get(town).festival);
        ev.putString("text", !raid ? Festival.score(p) : TownAttack.fighting() ? "Wave " + TownAttack.wave() + "/" + TownAttack.WAVES : "Waiting for mages");
        ev.putString("tdim", Level.OVERWORLD.location().toString());
        ev.putInt("tx", streets.middle.getX());
        ev.putInt("ty", streets.middle.getY());
        ev.putInt("tz", streets.middle.getZ());
        ev.putInt("left", raid ? TownAttack.left() : Festival.left());
        t.put("world_event", ev);
    }

    // ---- for staff and tests ----

    public static List<String> towns() {
        return List.copyOf(DATA.towns.keySet());
    }

    public static boolean start(MinecraftServer server, String town, boolean raid) {
        return DATA.towns.containsKey(town) && !busy() && (raid ? TownAttack.start(server, town) : Festival.start(server, town));
    }

    /** The towns that could hold a festival now: none while something is going on in one. */
    public static List<String> festivalTowns(MinecraftServer server) {
        return busy() ? List.of() : DATA.towns.keySet().stream().filter(t -> stand(server, t) != null).toList();
    }

    /** A festival somebody paid for, in one of those towns. It pays no prizes. */
    public static boolean buyFestival(MinecraftServer server, String host) {
        var towns = festivalTowns(server);
        return !towns.isEmpty() && Festival.start(server, pick(server.overworld().getRandom(), towns), host);
    }

    /** For tests: a town's streets as found round a spot. */
    public static int streetsAt(ServerLevel level, String town, BlockPos middle, int[] box) {
        var found = walk(level, middle, box);
        if (found == null) return 0;
        STREETS_OF.put(town, found);
        QuestWorld.Data.get(level.getServer()).stands.put(town, new QuestWorld.Stand(middle, box, 0));
        return found.all.size();
    }

    public static void forget(MinecraftServer server, String town) {
        stop(server);
        STREETS_OF.remove(town);
        QuestWorld.Data.get(server).stands.remove(town);
        PEOPLE.getOrDefault(town, List.of()).forEach(Entity::discard);
        PEOPLE.remove(town);
    }

    public static int peopleIn(String town) {
        return peopleOf(town).size();
    }
}
