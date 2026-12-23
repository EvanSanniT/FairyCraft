package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.quest.QuestCatalog.Chapter;
import com.arcaneguilds.quest.QuestCatalog.Kind;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Quest shortcuts for the staff menu ({@code /staff}): finish one step, teleport to a step, and spots nobody placed. */
public final class QuestStaff {
    private QuestStaff() {}

    /** 0 locked, 1 can be taken, 2 on it, 3 done; as in the Quest Book. */
    public static int state(ServerPlayer p, Quest q) {
        var log = Quests.log(p);
        var catalog = QuestCatalog.active();
        return Quests.isDone(log, catalog, q) ? 3 : log.getCompound("active").contains(q.id()) ? 2
                : Quests.available(log, catalog, q) ? 1 : 0;
    }

    /** The quest a player follows on the screen, else any they are on, else null. */
    public static Quest tracked(ServerPlayer p) {
        var log = Quests.log(p);
        var active = log.getCompound("active");
        String id = log.getString("track");
        if (!active.contains(id)) id = active.getAllKeys().stream().sorted().findFirst().orElse("");
        return QuestCatalog.active().quest(id);
    }

    /** The live step: its number from 0, -1 when only the turn-in is left. */
    public static int step(ServerPlayer p, Quest q) {
        return Quests.current(q, Quests.progress(p, q.id()));
    }

    /** What the live step asks for, in the words the player sees. */
    public static String stepText(ServerPlayer p, Quest q) {
        int at = step(p, q);
        return at < 0 ? "Hand it in" : Quests.taskText(QuestCatalog.active(), q.tasks().get(at));
    }

    public static List<String> taskTexts(Quest q) {
        return q.tasks().stream().map(t -> Quests.taskText(QuestCatalog.active(), t)).toList();
    }

    public static String reward(Quest q) {
        return Quests.rewardText(QuestCatalog.active(), q);
    }

    /** Finishes only the live step, as if the player had done it (items to bring are put in their bag). */
    public static boolean finishStep(ServerPlayer p, Quest q) {
        if (!Quests.active(p, q.id())) return false;
        int at = step(p, q);
        if (at < 0) return finish(p, q);
        Task t = q.tasks().get(at);
        int[] prog = Quests.progress(p, q.id());
        int missing = t.need() - (at < prog.length ? prog[at] : 0);
        if (t.type() == TaskType.COLLECT) {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(t.target()));
            int left = t.need() - Quests.count(p, t.target()), max = Math.max(1, new ItemStack(item).getMaxStackSize());
            for (; left > 0; left -= max) Quests.give(p, new ItemStack(item, Math.min(left, max)));
        }
        clearFoes(p, q);
        Quests.advance(p, q, at, missing);
        return true;
    }

    /** Finishes the whole quest and pays it, starting it first if need be. */
    public static boolean finish(ServerPlayer p, Quest q) {
        if (!Quests.active(p, q.id())) Quests.start(p, q);
        clearFoes(p, q);
        return Quests.forceComplete(p, q);
    }

    /** Foes the quest raised for this player go, so a skipped fight doesn't keep chasing them. */
    public static void clearFoes(ServerPlayer p, Quest q) {
        for (var m : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(128))) {
            var extra = PlayerStore.INSTANCE.extra(m);
            if (q.id().equals(extra.getString(Quests.FOE_QUEST)) && extra.hasUUID(Quests.FOE_OWNER)
                    && p.getUUID().equals(extra.getUUID(Quests.FOE_OWNER))) m.discard();
        }
    }

    /** Marks chapters finished without paying anything, so the next one opens. Returns how many quests that were. */
    public static int markDone(ServerPlayer p, java.util.function.Predicate<Chapter> which) {
        var catalog = QuestCatalog.active();
        var log = Quests.log(p);
        CompoundTag done = log.getCompound("done"), runs = log.getCompound("runs"), active = log.getCompound("active"),
                flags = log.getCompound("flags");
        int n = 0;
        for (var c : catalog.ordered()) {
            if (!which.test(c)) continue;
            for (var q : catalog.quests(c)) {
                active.remove(q.id());
                for (String f : q.reward().flags()) flags.putBoolean(f, true);
                if (done.contains(q.id())) continue;
                done.putLong(q.id(), Quests.stamp(c));
                runs.putInt(q.id(), Math.max(1, runs.getInt(q.id())));
                n++;
            }
        }
        log.put("done", done);
        log.put("runs", runs);
        log.put("active", active);
        log.put("flags", flags);
        if (!active.contains(log.getString("track"))) log.putString("track", "");
        Quests.store(p, log);
        Quests.changed(p);
        return n;
    }

    /** Opens a chapter: everything it needs (and what those need) counts as finished. */
    public static int openChapter(ServerPlayer p, Chapter chapter) {
        var catalog = QuestCatalog.active();
        Set<String> need = new LinkedHashSet<>(chapter.requires());
        for (var queue = new java.util.ArrayDeque<>(need); !queue.isEmpty(); ) {
            var c = catalog.chapter(queue.poll());
            if (c != null) for (String r : c.requires()) if (need.add(r)) queue.add(r);
        }
        return markDone(p, c -> need.contains(c.id()));
    }

    /** The story up to a power rating, and the tutorial. */
    public static int storyUpTo(ServerPlayer p, int rating) {
        return markDone(p, c -> c.kind() == Kind.TUTORIAL || c.kind() == Kind.STORY && c.rating() < rating);
    }

    // ------------------------------------------------------------------ spots

    /** Where to go for a quest: the live step's spot when on it, else who gives it. "" when it can happen anywhere. */
    public static String spot(ServerPlayer p, Quest q) {
        if (!Quests.active(p, q.id())) return QuestPlaces.NPC + q.giver();
        return Quests.targetPlace(q, step(p, q));
    }

    /** Every spot a quest uses: {@code npc:<person>} for people, else a place id. */
    static Set<String> spots(Quest q) {
        var out = new LinkedHashSet<String>();
        for (String person : List.of(q.giver(), q.turnIn())) if (!person.isBlank()) out.add(QuestPlaces.NPC + person);
        for (int i = 0; i < q.tasks().size(); i++) {
            String s = Quests.targetPlace(q, i);
            if (!s.isBlank()) out.add(s);
        }
        return out;
    }

    public static List<String> missing(MinecraftServer server, Quest q) {
        var places = QuestPlaces.of(server);
        return spots(q).stream().filter(s -> places.get(s) == null).toList();
    }

    /** Every spot the quests, the Cup and the trials use, with the chapters that use it. */
    public static Map<String, List<String>> allSpots() {
        var catalog = QuestCatalog.active();
        var out = new TreeMap<String, List<String>>();
        for (var c : catalog.ordered())
            for (var q : catalog.quests(c))
                for (String s : spots(q)) {
                    var used = out.computeIfAbsent(s, k -> new ArrayList<>());
                    if (!used.contains(c.title())) used.add(c.title());
                }
        out.computeIfAbsent(Arena.PLACE, k -> new ArrayList<>()).add("Magic Cup and Wizard Saint fights");
        out.computeIfAbsent(QuestPlaces.NPC + Trials.NPC_ID, k -> new ArrayList<>()).add("Mastery trials");
        return out;
    }

    /** "Village Elder" for a person, "Hakobe cave" for a place. */
    public static String spotName(String spot) {
        if (spot.startsWith(QuestPlaces.NPC)) {
            var npc = QuestCatalog.active().npcs().get(QuestPlaces.person(spot.substring(QuestPlaces.NPC.length())));
            if (npc != null) return npc.title();
            spot = spot.substring(QuestPlaces.NPC.length());
        }
        String s = spot.replace('_', ' ');
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Puts a person or a place where the staff member stands. False when there is no such person. */
    public static boolean placeHere(ServerPlayer by, String spot, int radius) {
        if (!spot.startsWith(QuestPlaces.NPC)) {
            QuestPlaces.of(by.server).set(spot, by, radius);
            return true;
        }
        String person = spot.substring(QuestPlaces.NPC.length());
        var npc = QuestCatalog.active().npcs().get(person);
        var level = by.serverLevel();
        var e = npc == null ? null : ModRegistry.QUEST_NPC.get().create(level);
        if (e == null) return false;
        e.moveTo(by.getX(), by.getY(), by.getZ(), by.getYRot(), 0);
        e.setYHeadRot(by.getYRot());
        e.setYBodyRot(by.getYRot());
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(e.blockPosition()), MobSpawnType.COMMAND, null);
        e.setPerson(npc);
        level.addFreshEntity(e);
        QuestPlaces.of(by.server).noteNpc(person, level, e.blockPosition());
        return true;
    }

    /** Forgets a place, or removes a person who stands there. */
    public static boolean remove(MinecraftServer server, String spot) {
        var place = QuestPlaces.of(server).get(spot);
        if (place == null) return false;
        if (spot.startsWith(QuestPlaces.NPC)) {
            var level = server.getLevel(place.dimension());
            String person = spot.substring(QuestPlaces.NPC.length());
            if (level != null) {
                level.getChunkAt(place.pos());
                for (var e : level.getEntitiesOfClass(QuestNpc.class, new net.minecraft.world.phys.AABB(place.pos()).inflate(5)))
                    if (person.equals(e.spot())) e.discard();
            }
        }
        QuestPlaces.of(server).remove(spot);
        return true;
    }
}
