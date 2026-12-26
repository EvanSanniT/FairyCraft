package com.arcaneguilds.quest;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.progress.Mastery;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import com.arcaneguilds.quest.QuestPlaces.Place;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The park where new mages walk from lesson to lesson (landmark {@code training_grounds}, or places staff set by hand).
 * There each lesson has its own stop: the arrow leads to it, and its steps begin once the player is there. Everywhere
 * else, and on a server without it, the lessons happen where the player stands, as {@link Lessons} runs them.
 */
public final class TrainingGrounds {
    private TrainingGrounds() {}

    static final String GROUNDS = "training_grounds", LANDING = "training_landing", RANGE = "training_range", TARGET = "training_target";

    private record Stop(String place, String title) {}

    private static final Map<String, Stop> STOPS = Map.of(
            "how_it_works/first_spells", new Stop(RANGE, "Spell Range"),
            "how_it_works/mage_basics", new Stop("training_footwork", "Hammer Lane"),
            "how_it_works/real_fight", new Stop("training_ring", "Sparring Ring"),
            "how_it_works/dress_for_the_job", new Stop("training_armoury", "Great Helmet"),
            "how_it_works/the_quest_book", new Stop("training_library", "Library"));

    /** The lesson whose stop a player has reached. It stays reached: a dodge may carry them out of it again. */
    private static final Map<UUID, String> REACHED = new HashMap<>();
    /** What {@link #tick} last saw of a player on a lesson. */
    private static final Map<UUID, Seen> SEEN = new HashMap<>();

    private record Seen(String quest, boolean here, boolean walking) {}

    public static boolean stands(MinecraftServer server) {
        return QuestPlaces.of(server).get(GROUNDS) != null && QuestPlaces.of(server).get(LANDING) != null;
    }

    public static boolean on(ServerPlayer p) {
        return stands(p.server) && QuestPlaces.inside(QuestPlaces.of(p.server).get(GROUNDS), p);
    }

    /** Where this lesson happens for a player on the grounds. Null: right where they stand. */
    static Place stop(ServerPlayer p, Quest q) {
        var stop = STOPS.get(q.id());
        return stop == null || !on(p) ? null : QuestPlaces.of(p.server).get(stop.place);
    }

    /** True while a player on the grounds still has to walk to their lesson. */
    static boolean away(ServerPlayer p, Quest q) {
        var stop = stop(p, q);
        if (stop == null || q.id().equals(REACHED.get(p.getUUID()))) return false;
        int at = Quests.current(q, Quests.progress(p, q.id()));
        if (at < 0 || q.tasks().get(at).type() == TaskType.TALK) return false;
        if (!QuestPlaces.inside(stop, p)) return true;
        REACHED.put(p.getUUID(), q.id());
        return false;
    }

    static String walk(Quest q) {
        return "Walk to the " + STOPS.get(q.id()).title;
    }

    // ------------------------------------------------------------------ getting there

    public static MutableComponent button() {
        return Welcome.button(Component.literal("Go to the Training Grounds"), "/warp training")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    /** True for a mage on a lesson who isn't on the grounds yet. */
    public static boolean wanted(ServerPlayer p) {
        return stands(p.server) && !on(p) && lesson(p) != null;
    }

    static void offer(ServerPlayer p) {
        if (wanted(p)) p.sendSystemMessage(Component.literal("You can learn this right here, or walk through it with the Guild Trainer: ")
                .append(button()));
    }

    /** Where {@code /warp} sets people down, or null while the place doesn't stand. */
    public static BlockPos landing(net.minecraft.server.MinecraftServer server) {
        var at = QuestPlaces.of(server).get(LANDING);
        return at == null ? null : at.pos();
    }

    /** Puts a player on the landing, looking at the crystal, with a lesson to walk to. */
    public static void arrive(ServerPlayer p) {
        var at = QuestPlaces.of(p.server).get(LANDING);
        var level = at == null ? null : p.server.getLevel(at.dimension());
        if (level == null) return;
        p.teleportTo(level, at.pos().getX() + .5, at.pos().getY(), at.pos().getZ() + .5, 180, 0);
        p.resetFallDistance();
        REACHED.remove(p.getUUID());
        p.sendSystemMessage(Component.literal("Welcome to the Training Grounds. ").withStyle(ChatFormatting.GOLD)
                .append(Welcome.button(Component.literal("Back to spawn"), "/spawn")));
        if (!PlayerStore.INSTANCE.magic(p).hasChosen()) p.sendSystemMessage(Welcome.next(p).line());
        else if (!Lessons.remind(p)) Quests.startLesson(p);
        SEEN.remove(p.getUUID());
        Quests.changed(p);
    }

    private static Quest lesson(ServerPlayer p) {
        if (!Quests.hasActive(p)) return null;
        for (String id : STOPS.keySet()) if (Quests.active(p, id)) return QuestCatalog.active().quest(id);
        return null;
    }

    // ------------------------------------------------------------------ the range

    /** Where practice targets stand on the range, and the way they face. */
    record Range(List<BlockPos> lanes, float yaw) {}

    static Range range(ServerPlayer p, Quest q) {
        var line = stop(p, q);
        var target = QuestPlaces.of(p.server).get(TARGET);
        if (line == null || target == null || !RANGE.equals(STOPS.get(q.id()).place)) return null;
        double dx = line.pos().getX() - target.pos().getX(), dz = line.pos().getZ() - target.pos().getZ();
        double far = Math.max(1, Math.hypot(dx, dz));
        var lanes = new ArrayList<BlockPos>();
        for (int side : new int[]{0, 3, -3, 6, -6}) lanes.add(target.pos().offset((int) Math.round(-dz / far * side), 0, (int) Math.round(dx / far * side)));
        return new Range(lanes, (float) Math.toDegrees(Math.atan2(-dx, dz)));
    }

    // ------------------------------------------------------------------ keeping up with the player

    /** Once a second: greets a player at their stop, and offers the way back to one who left (or died). */
    static void tick(MinecraftServer server) {
        SEEN.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        REACHED.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        if (!stands(server)) return;
        for (var p : server.getPlayerList().getPlayers()) {
            var q = lesson(p);
            if (q == null) {
                SEEN.remove(p.getUUID());
                continue;
            }
            boolean here = on(p);
            if (!here) REACHED.remove(p.getUUID());
            var now = new Seen(q.id(), here, away(p, q));
            var was = SEEN.put(p.getUUID(), now);
            if (was == null || was.equals(now) || !p.isAlive()) continue;
            if (was.quest.equals(now.quest) && was.walking && here && !now.walking) {
                Mastery.banner(p, STOPS.get(q.id()).title);
                p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, .8f, 1.2f);
                Lessons.prompt(p, q, false);
            }
            if (was.here && !here) offer(p);
            Quests.changed(p);
        }
    }
}
