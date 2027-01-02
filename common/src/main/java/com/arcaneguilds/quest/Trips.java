package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Several quests in one trip (Evan, Jan 2 2027, after "I'm moving back and forth too much to do these quests"): the Quest
 * Book puts quests that lead to the same part of the world together, those a mage has and those they could fetch, and
 * when one is finished the arrow goes on to whichever of the others is nearest.
 */
final class Trips {
    private Trips() {}

    /** Places this near to each other, in blocks along the ground, are one trip. */
    static final double NEAR = 450;
    static final int MOST = 4, QUESTS = 8;
    static final String CHAPTER = "trip:";

    /** Where a quest leads a mage next, or for one they don't have yet, where its work is. */
    record Stop(String quest, String name, double x, double z) {}

    record Trip(String name, List<Stop> stops) {}

    /** Quests whose places lie together, the trips with the most in them first. Each quest is in one trip. */
    static List<Trip> group(List<Stop> stops) {
        var left = new ArrayList<>(stops);
        var out = new ArrayList<Trip>();
        while (out.size() < MOST) {
            List<Stop> best = List.of();
            for (var middle : left) {
                var near = left.stream().filter(s -> Math.hypot(s.x - middle.x, s.z - middle.z) <= NEAR)
                        .sorted(Comparator.comparingDouble(s -> Math.hypot(s.x - middle.x, s.z - middle.z))).limit(QUESTS).toList();
                if (near.size() > best.size()) best = near;
            }
            if (best.size() < 2) break;
            left.removeAll(best);
            out.add(new Trip(best.stream().map(Stop::name).filter(n -> !n.isBlank()).findFirst().orElse(""), best));
        }
        return out;
    }

    private record Known(QuestPlaces.Place place, String name, long until) {}

    /** The book is sent after every step, so places are remembered for a while. */
    private static final Map<UUID, Map<String, Known>> KNOWN = new HashMap<>();
    private static final int REMEMBER = 20 * 30;

    static void init() {
        dev.architectury.event.events.common.PlayerEvent.PLAYER_QUIT.register(p -> KNOWN.remove(p.getUUID()));
        dev.architectury.event.events.common.LifecycleEvent.SERVER_STOPPED.register(s -> KNOWN.clear());
    }

    private static Stop stop(ServerPlayer p, CompoundTag log, Quest q) {
        boolean active = log.getCompound("active").contains(q.id());
        int at = active ? Quests.current(q, log.getCompound("active").getIntArray(q.id())) : work(q);
        long now = p.server.getTickCount();
        var known = KNOWN.computeIfAbsent(p.getUUID(), id -> new HashMap<>());
        String key = q.id() + "#" + at;
        var k = known.get(key);
        if (k == null || now >= k.until) {
            if (known.size() > 200) known.clear();
            var place = Quests.where(p, q, at);
            k = new Known(place, place == null ? "" : Quests.placeName(p, q, at), now + REMEMBER);
            known.put(key, k);
        }
        return k.place == null || k.place.dimension() != Level.OVERWORLD ? null : new Stop(q.id(), k.name, k.place.pos().getX(), k.place.pos().getZ());
    }

    /** The step a quest is about: the first that isn't just talk, or whoever gives it. */
    private static int work(Quest q) {
        for (int i = 0; i < q.tasks().size(); i++) {
            var type = q.tasks().get(i).type();
            if (type != TaskType.TALK && type != TaskType.ACTION && type != TaskType.RATING) return i;
        }
        return Quests.TO_GIVER;
    }

    private static List<Trip> of(ServerPlayer p, CompoundTag log, ListTag chapters) {
        var catalog = QuestCatalog.active();
        var stops = new ArrayList<Stop>();
        for (var c : chapters) for (var n : ((CompoundTag) c).getList("nodes", Tag.TAG_COMPOUND)) {
            var node = (CompoundTag) n;
            int state = node.getInt("state");
            var q = state == 1 || state == 2 ? catalog.quest(node.getString("id")) : null;
            var s = q == null || Lessons.is(q) ? null : stop(p, log, q);
            if (s != null) stops.add(s);
        }
        return group(stops);
    }

    /** Puts the trips in front of a finished Quest Book. */
    static void add(ServerPlayer p, CompoundTag log, CompoundTag book) {
        var chapters = book.getList("chapters", Tag.TAG_COMPOUND);
        var nodes = new HashMap<String, CompoundTag>();
        for (var c : chapters) for (var n : ((CompoundTag) c).getList("nodes", Tag.TAG_COMPOUND)) nodes.put(((CompoundTag) n).getString("id"), (CompoundTag) n);
        int i = 0;
        for (var trip : of(p, log, chapters)) {
            var c = new CompoundTag();
            c.putString("id", CHAPTER + i);
            c.putString("title", trip.name.isEmpty() ? "Trip " + (i + 1) : Character.toUpperCase(trip.name.charAt(0)) + trip.name.substring(1));
            c.putString("kind", "trip");
            c.putBoolean("open", true);
            c.putString("summary", trip.stops.size() + " quests lead to this part of the world. Fetch them first, then do them all in one trip.");
            var list = new ListTag();
            int rating = 0;
            for (var s : trip.stops) {
                var n = nodes.get(s.quest).copy();
                for (String key : List.of("requires", "fieldReport", "fieldStart", "routeChoice")) n.remove(key);
                n.putString("place", s.name);
                n.putInt("x", list.size() % 4);  // places of their own: in its own chapter another quest may stand in the same spot
                n.putInt("y", list.size() / 4);
                rating = Math.max(rating, n.getInt("rating"));
                list.add(n);
            }
            c.putInt("rating", rating);
            c.put("nodes", list);
            chapters.add(i++, c);
        }
        book.put("chapters", chapters);
    }

    /** A mage took a quest: names what else waits on the same trip. */
    static void tell(ServerPlayer p, Quest q) {
        for (var trip : of(p, Quests.log(p), Quests.plainBook(p).getList("chapters", Tag.TAG_COMPOUND))) {
            if (trip.stops.stream().noneMatch(s -> s.quest.equals(q.id()))) continue;
            var others = trip.stops.stream().filter(s -> !s.quest.equals(q.id())).map(s -> QuestCatalog.active().quest(s.quest).title()).limit(3).toList();
            p.sendSystemMessage(Component.literal("On the same trip: ").withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(String.join(", ", others) + ". Your Quest Book lists them together.").withStyle(ChatFormatting.GRAY)));
            return;
        }
    }

    /** The quest of those on the go whose next place is nearest, or "". */
    static String nearest(ServerPlayer p, CompoundTag log) {
        String best = "";
        double far = Double.POSITIVE_INFINITY;
        for (String id : log.getCompound("active").getAllKeys()) {
            var q = QuestCatalog.active().quest(id);
            var s = q == null || p.level().dimension() != Level.OVERWORLD ? null : stop(p, log, q);
            double d = s == null ? Double.MAX_VALUE : Math.hypot(s.x - p.getX(), s.z - p.getZ());
            if (d < far) {
                far = d;
                best = id;
            }
        }
        return best;
    }
}
