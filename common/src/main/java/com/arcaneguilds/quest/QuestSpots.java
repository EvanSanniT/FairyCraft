package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Kind;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Where a quest step happens that names no place of its own (Evan, Dec 26 2026: a quest never happens where it is taken,
 * it leads somewhere else). A request goes to a landmark or to the fields outside a town, the same for everybody who has
 * it, so a party meets there. The arrow points at it and {@code /drive} goes there; its foes and scenes wait there.
 * Only where the quest world stands: elsewhere such a step happens round the player.
 */
public final class QuestSpots {
    private QuestSpots() {}

    /** A spot and what the mage is told it is called. */
    public record Spot(QuestPlaces.Place place, String title) {}

    /** Foes and scenes wait until the mage is this near. */
    static final int NEAR = 56;

    /** Open ground at landmarks where a request can happen. */
    static final List<String> FIELDS = List.of("hakobe_trail", "worth_woodsea", "spirit_grave_hill", "wizards_crater", "old_guild_hall_ruins", "dragon_grave",
            "moonlit_shrine", "first_face_canyon", "cube_shadow", "fallen_rune_tower", "dark_guild_hideout", "clover_valley", "clover_canyon", "eclipse_gate_plaza");

    /** Where one can get far below without digging. */
    static final String DEEP = "abandoned_lacrima_mine";
    /** Quests below this rating stay in the {@link #CLOSE_BY} ones. */
    private static final int EASY = 15;
    private static final List<String> CLOSE_BY = List.of("hakobe_trail", "worth_woodsea", "old_guild_hall_ruins", "clover_valley", "clover_canyon", "moonlit_shrine");

    /** Where a chapter's steps without a place happen: a spot, or {@code out:} and a town for the fields outside it. */
    private static final Map<String, String> HOMES = Map.ofEntries(Map.entry("battle_of_fairy_tail", "magnolia_windmill_hall"), Map.entry("oracion_seis", "worth_woodsea"),
            Map.entry("side_acalypha", "out:acalypha"), Map.entry("side_balsam", "out:balsam"), Map.entry("side_clover", "out:clover"), Map.entry("side_crocus", "out:crocus"),
            Map.entry("side_freesia", "out:freesia"), Map.entry("side_hosenka", "out:hosenka"), Map.entry("side_malba", "out:malba"), Map.entry("side_margaret", "out:margaret"),
            Map.entry("side_oak", "out:oak"), Map.entry("side_onibus", "out:onibus"), Map.entry("side_onibus_play", "out:onibus"), Map.entry("side_shirotsume", "out:shirotsume"),
            Map.entry("side_carnival", "clover_valley"), Map.entry("side_falling_stars", "wizards_crater"), Map.entry("side_ink_library", "fallen_rune_tower"),
            Map.entry("side_lacrima_road", "dark_guild_hideout"), Map.entry("side_lighthouse", "lighthouse_point"), Map.entry("side_rival_guild", "old_guild_hall_ruins"),
            Map.entry("side_wyvern_egg", "clover_canyon"));

    private static final Set<TaskType> FIGHTS = EnumSet.of(TaskType.DEFEAT, TaskType.KILL, TaskType.HIT, TaskType.SCENE);

    /** Whether quests lead to places in this world. */
    static boolean on(MinecraftServer server) {
        return QuestWorld.hub() || QuestVillage.stands(server);
    }

    /** Requests from a board, which the mage takes in town. */
    static boolean request(Quest q) {
        var c = QuestCatalog.active().chapter(q.chapter());
        return q.chapter().equals(QuestGen.CHAPTER) || q.giver().equals(QuestGen.CLERK) || c != null && c.repeats();
    }

    /** Where step {@code at} of a quest happens, or null when it names a place itself or can happen anywhere. */
    static @Nullable Spot of(ServerPlayer p, @Nullable Quest q, int at) {
        if (q == null || at < 0 || at >= q.tasks().size() || Lessons.is(q) || !on(p.server)) return null;
        var t = q.tasks().get(at);
        if (t.at() != null && !t.at().isBlank()) return null;
        boolean request = request(q);
        if (t.type() == TaskType.FIND) return wild(p, q, at);
        if (!FIGHTS.contains(t.type()) && !(request && t.type() == TaskType.COLLECT)) return null;
        String named = null;
        for (int i = 0; i < q.tasks().size(); i++) {
            var o = q.tasks().get(i);
            if (i < at && o.type() == TaskType.FIND) return null;                  // the mage is out there already
            String place = o.type() == TaskType.REACH ? o.target() : o.at();
            if (place != null && !place.isBlank() && (named == null || i < at)) named = place;
        }
        if (named == null) named = HOMES.get(q.chapter());
        if (named != null) {
            var spot = named.startsWith("out:") ? outside(p.server, named.substring(4), q.id().hashCode()) : at(p, named);
            if (spot != null) return spot;
        }
        var c = QuestCatalog.active().chapter(q.chapter());
        if (c != null && c.kind() == Kind.STORY) return null;                      // told by the story, not sent off at random
        return field(p, q);
    }

    private static @Nullable Spot at(ServerPlayer p, String id) {
        var place = QuestPlaces.near(p, id);
        return place == null ? null : new Spot(place, Rides.name(p.server, id));
    }

    /** One of the landmarks and towns that stand, picked by the quest's id: easy quests stay near the city, in friendlier places. */
    private static @Nullable Spot field(ServerPlayer p, Quest q) {
        var places = QuestPlaces.of(p.server);
        var all = new ArrayList<String>();
        boolean easy = q.rating() < EASY;
        for (String f : easy ? CLOSE_BY : FIELDS) {
            var at = places.get(f);
            if (at != null && at.dimension() == Level.OVERWORLD && !QuestWorld.calm(p.server.overworld(), at.pos())) all.add(f);
        }
        if (!easy) for (String town : QuestWorld.TOWNS) if (QuestWorld.Data.get(p.server).stands.containsKey(town)) all.add("out:" + town);
        int seed = mix(q.id().hashCode());
        if (all.isEmpty()) return province(p.server, Math.floorMod(seed, QuestGen.LANDS.length));
        String pick = all.get(Math.floorMod(seed, all.size()));
        if (pick.startsWith("out:")) return outside(p.server, pick.substring(4), seed);
        return new Spot(places.get(pick), Rides.name(p.server, pick));
    }

    private static int mix(int s) {
        s = (s ^ s >>> 16) * 0x45d9f3b;
        return s ^ s >>> 16;
    }

    /** The fields outside a town, on one of its four corners. */
    private static @Nullable Spot outside(MinecraftServer server, String town, int seed) {
        var s = QuestWorld.Data.get(server).stands.get(town);
        if (s == null) return null;
        int[] b = s.box();
        int mx = (b[0] + b[3]) / 2, mz = (b[2] + b[5]) / 2, corner = Math.floorMod(seed >> 4, 4);
        int x = mx + (corner % 2 == 0 ? 1 : -1) * ((b[3] - b[0]) / 2 + 26), z = mz + (corner < 2 ? 1 : -1) * ((b[5] - b[2]) / 2 + 26);
        String name = Rides.site(server, town);
        int cut = name.indexOf(',');
        return new Spot(new QuestPlaces.Place(Level.OVERWORLD, ground(server.overworld(), new BlockPos(x, s.at().getY() + 2, z)), 20),
                "the fields outside " + (cut < 0 ? name : name.substring(0, cut)));
    }

    /** A step that has to be looked for in the wilds is pointed to one of the outer provinces. */
    private static @Nullable Spot wild(ServerPlayer p, Quest q, int at) {
        if (q.tasks().get(at).target().startsWith("land:")) return null;
        if (q.tasks().get(at).target().equals("treasure")) return null;             // the map knows the way
        if (q.tasks().get(at).target().equals("deep")) {
            var mine = at(p, DEEP);
            if (mine != null) return mine;
        }
        for (int i = 0; i < at; i++) if (q.tasks().get(i).type() == TaskType.FIND) return null;
        return province(p.server, Math.floorMod(mix(q.id().hashCode()), QuestGen.LANDS.length));
    }

    private static @Nullable Spot province(MinecraftServer server, int i) {
        var land = QuestGen.LANDS[i];
        var place = Provinces.middle(server.overworld(), land[0]);
        return place == null ? null : new Spot(new QuestPlaces.Place(place.dimension(), ground(server.overworld(), place.pos()), 40), land[1]);
    }

    /** The surface at a spot, once its land is loaded. */
    private static BlockPos ground(ServerLevel level, BlockPos at) {
        return level.hasChunk(at.getX() >> 4, at.getZ() >> 4) ? level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at) : at;
    }

    /** Whether a mage still has to go there before the step begins. Looking for something in the wilds counts wherever it is found. */
    static boolean away(ServerPlayer p, Quest q, int at) {
        if (at < 0 || at >= q.tasks().size() || q.tasks().get(at).type() == TaskType.FIND) return false;
        var spot = of(p, q, at);
        return spot != null && !there(p, spot) && !(q.tasks().get(at).type() == TaskType.SCENE && QuestScenes.running(p, q, at));
    }

    static boolean there(ServerPlayer p, Spot spot) {
        var at = spot.place().pos();
        return p.level().dimension() == spot.place().dimension() && Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ()) < NEAR;
    }

    /** Foes for a step that only counts what is beaten or hit, so there is something to fight at the spot. */
    static Task foes(Quest q, Task t) {
        String kind = t.target();
        if (t.type() == TaskType.HIT || kind.isBlank() || "any".equals(kind))
            kind = List.of("arcaneguilds:goblin", "arcaneguilds:bandit", "arcaneguilds:dark_mage", "arcaneguilds:dire_wolf", "arcaneguilds:lizardman").get(Math.floorMod(q.id().hashCode(), 5));
        return new Task(TaskType.DEFEAT, kind, Math.min(5, t.need()), "", "", QuestCatalog.Role.MINION, "", 1, -1, "");
    }
}
