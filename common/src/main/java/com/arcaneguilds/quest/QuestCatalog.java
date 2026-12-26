package com.arcaneguilds.quest;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Step 4.3: every quest is data. A chapter is one file in {@code data/arcaneguilds/quests/} holding its quests; the
 * people who give and take them are files in {@code data/arcaneguilds/quest_npcs/}. New quests need no code (Evan,
 * Dec 18: "quests are data files"). Gemini writes the story chapters and the other quests in this format.
 *
 * <p>Ids: a chapter's id is its file name ({@code hakobe}); a quest's id is {@code <chapter>/<quest>}
 * ({@code hakobe/blizzard_rescue}). A quest's {@code requires} may name a quest of its own chapter by its short id.
 */
public record QuestCatalog(Map<String, Chapter> chapters, Map<String, Quest> quests, Map<String, Npc> npcs,
                           List<String> errors) {

    /** What an {@code action} task can ask for; {@link Quests#onAction} is called with one of these. */
    public static final java.util.Set<String> ACTIONS =
            java.util.Set.of("dodge", "charge_mana", "pick_spell", "cast_spell", "quest_book", "guide", "wear_armour");

    /** Story chapters follow each other; the others stand beside them. */
    public enum Kind {
        STORY, SIDE, TUTORIAL, DAILY, WEEKLY;

        public boolean repeats() {
            return this == DAILY || this == WEEKLY;
        }

        static Kind of(String s) {
            return s == null || s.isBlank() ? SIDE : valueOf(s.toUpperCase(Locale.ROOT));
        }
    }

    /** Ordinary foes, a mini-boss (10% over the quest's rating) or a boss (15% over): Evan, Dec 24 2026. */
    public enum Role {
        MINION(1.0, 0), MINIBOSS(1.10, 50), BOSS(1.15, 100);

        public final double over;
        /** What a foe in this role starts with before its rating, so a boss on a small mob's body isn't over in one hit. */
        public final double leastHealth;

        Role(double over, double leastHealth) {
            this.over = over;
            this.leastHealth = leastHealth;
        }

        static Role of(String s) {
            return s == null || s.isBlank() ? MINION : valueOf(s.toUpperCase(Locale.ROOT));
        }
    }

    /**
     * What a task asks. talk: speak to an NPC. kill: kill {@code count} of a mob type (or any monster with
     * {@code "any"}). defeat: beat foes the quest raises for you, scaled to its rating. collect: carry items (taken
     * on turn-in). craft: craft items in a crafting grid or assemble at the Engineering Bench. reach: go to a named
     * place. hit: land spells (a {@code target} mob type raises a practice target in tutorial quests). rating: reach a
     * power rating. bounty: finish this week's server-wide hunt. action: do something once per count (target: one of
     * {@link #ACTIONS}, see {@link Quests#onAction}), for the magic tutorial. gate: beat a keeper of the Cube (target:
     * {@code any} for any of the nine, or {@code king}). face: silence a Face during a {@link FaceCountdown}.
     */
    public enum TaskType {
        TALK, KILL, DEFEAT, COLLECT, CRAFT, REACH, HIT, RATING, BOUNTY, ACTION, GATE, FACE, FIND, SCENE;

        static TaskType of(String s) {
            return valueOf(s.toUpperCase(Locale.ROOT));
        }

        /** Done by giving something on turn-in rather than by a counter. */
        public boolean counted() {
            return this != COLLECT && this != RATING;
        }
    }

    /**
     * One task. {@code scale} sizes a raised foe via {@code Attributes.SCALE} (1.0 default), {@code tint} is a hex RGB
     * colour (-1 for none) used for the foe's glow outline and nameplate, {@code fx} adds a visual-only boss aura
     * such as {@code "lightning"}, and {@code style} picks a themed special attack in {@link QuestFoeAi}.
     */
    public record Task(TaskType type, String target, int count, String text, String name, Role role, String at,
                       double scale, int tint, String fx, String style, boolean together, String look, String extra) {
        public Task(TaskType type, String target, int count, String text, String name, Role role, String at,
                    double scale, int tint, String fx) {
            this(type, target, count, text, name, role, at, scale, tint, fx, "", false, "", "");
        }

        public Task(TaskType type, String target, int count, String text, String name, Role role, String at,
                    double scale, int tint, String fx, String style) {
            this(type, target, count, text, name, role, at, scale, tint, fx, style, false, "", "");
        }

        public Task(TaskType type, String target, int count, String text, String name, Role role, String at,
                    double scale, int tint, String fx, String style, boolean together) {
            this(type, target, count, text, name, role, at, scale, tint, fx, style, together, "", "");
        }

        public int need() {
            return type == TaskType.RATING || type == TaskType.BOUNTY ? 1 : Math.max(1, count);
        }
    }

    public record Reward(long xp, int jewel, Rarity cache, List<Item> items, List<String> flags, String title,
                         List<String> scrolls, List<String> blueprints, Rarity satchel, List<String> cosmetics) {
        static final Reward NONE = new Reward(-1, 0, null, List.of(), List.of(), "", List.of(), List.of(), null, List.of());

        public Reward(long xp, int jewel, Rarity cache, List<Item> items, List<String> flags, String title,
                      List<String> scrolls, List<String> blueprints, Rarity satchel) {
            this(xp, jewel, cache, items, flags, title, scrolls, blueprints, satchel, List.of());
        }
    }

    public record Item(String id, int count) {}

    /**
     * One quest. {@code size} is what a season's marks count; pay and XP follow {@link QuestPay}. {@code x, y} place its
     * node on the chapter's map in the Quest Book.
     */
    public record Quest(String id, String chapter, String title, String summary, String giver, String turnIn,
                        int rating, int size, List<String> requires, List<Task> tasks, Reward reward,
                        String startText, String doneText, int x, int y) {
        public boolean boss() {
            return tasks.stream().anyMatch(t -> t.role() == Role.BOSS);
        }
    }

    /**
     * {@code budgetTo}: the rating this chapter's XP budget runs to. 0 means "the next story chapter's rating"; set
     * it while the chapters after this one aren't written yet (plan section 3 lists every arc's rating).
     * {@code repeatable}: lets a {@code side} chapter refresh daily like the job board.
     */
    public record Chapter(String id, String title, Kind kind, int order, int rating, int budgetTo, String summary,
                          List<String> requires, List<String> questIds, boolean repeatable) {
        public boolean repeats() {
            return kind.repeats() || repeatable;
        }
    }

    /** A quest giver: a descriptive title (never a character's name), a look, and what they say with nothing to give. */
    /** {@code hidden}: a giver found only by exploring (step 4.11); never marked or pointed at until found. */
    public record Npc(String id, String title, String look, int colour, List<String> idle, boolean hidden, String arc) {}

    public Chapter chapter(String id) {
        return chapters.get(id);
    }

    public Quest quest(String id) {
        var q = quests.get(id);
        return q != null || id == null || !id.startsWith(QuestGen.CHAPTER + "/") ? q : takenDown(id);
    }

    /** A request whose note has come down, for those who took it in time ({@link QuestGen#byId}). */
    private static Quest takenDown(String id) {
        if (TAKEN_DOWN.size() > 500) TAKEN_DOWN.clear();
        return TAKEN_DOWN.computeIfAbsent(id, k -> {
            var j = QuestGen.byId(k);
            return j == null ? null : quest(QuestGen.CHAPTER, 1, j);
        });
    }

    private static final Map<String, Quest> TAKEN_DOWN = new java.util.concurrent.ConcurrentHashMap<>();

    /** A chapter's quests, and with the fresh requests also those this mage still works on after their note came down. */
    List<Quest> quests(Chapter c, net.minecraft.nbt.CompoundTag log) {
        var out = new ArrayList<>(quests(c));
        if (c.id().equals(QuestGen.CHAPTER))
            for (String id : log.getCompound("active").getAllKeys())
                if (id.startsWith(QuestGen.CHAPTER + "/") && !quests.containsKey(id) && quest(id) != null) out.add(quest(id));
        return out;
    }

    /** Story chapters in story order. */
    public List<Chapter> story() {
        return chapters.values().stream().filter(c -> c.kind() == Kind.STORY)
                .sorted(Comparator.comparingInt(Chapter::order)).toList();
    }

    /** All chapters: the story first, then tutorial, side and repeatable ones by rating. */
    public List<Chapter> ordered() {
        return chapters.values().stream().sorted(Comparator.comparingInt((Chapter c) -> c.kind().ordinal())
                .thenComparingInt(Chapter::order).thenComparingInt(Chapter::rating).thenComparing(Chapter::id)).toList();
    }

    public List<Quest> quests(Chapter c) {
        return c.questIds().stream().map(quests::get).toList();
    }

    // ------------------------------------------------------------------ loading

    private static volatile QuestCatalog active;
    private static volatile QuestCatalog bundled;

    /** The server's catalog after a data reload, else the one bundled in the jar (JUnit, before the first reload). */
    public static QuestCatalog active() {
        var a = active;
        return a != null ? a : bundled();
    }

    public static QuestCatalog bundled() {
        var b = bundled;
        if (b == null) {
            var errors = new ArrayList<String>();
            var chapters = new TreeMap<String, JsonObject>();
            var npcs = new TreeMap<String, JsonObject>();
            MagicKits.readClasspath("data/arcaneguilds/quests", errors, chapters::put);
            MagicKits.readClasspath("data/arcaneguilds/quest_npcs", errors, npcs::put);
            chapters.put(QuestGen.CHAPTER, QuestGen.chapter(QuestGen.now()));
            b = bundled = build(chapters, npcs, errors);
        }
        return b;
    }

    public static void reload(ResourceManager manager) {
        var errors = new ArrayList<String>();
        var chapters = new TreeMap<String, JsonObject>();
        var npcs = new TreeMap<String, JsonObject>();
        MagicKits.read(manager, "quests", errors, chapters::put);
        MagicKits.read(manager, "quest_npcs", errors, npcs::put);
        lastChapters = new TreeMap<>(chapters);
        lastNpcs = new TreeMap<>(npcs);
        long now = QuestGen.now();
        builtState = QuestGen.state(now);
        chapters.put(QuestGen.CHAPTER, QuestGen.chapter(now));
        active = build(chapters, npcs, errors, QuestCatalog::registryHasItem);
        var log = LogUtils.getLogger();
        log.info("FairyCraft quests: {} chapters, {} quests, {} people", active.chapters().size(),
                active.quests().size(), active.npcs().size());
        active.errors().forEach(e -> log.warn("FairyCraft quests: {}", e));
    }

    private static boolean registryHasItem(String rawId) {
        var rl = net.minecraft.resources.ResourceLocation.tryParse(rawId);
        return rl != null && net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(rl);
    }

    private static volatile Map<String, JsonObject> lastChapters, lastNpcs;
    private static volatile long builtState;

    /** Puts up the requests that are due at a minute ({@link QuestGen}); the rest of the catalog stays as loaded. The new ones. */
    static List<Quest> refresh(long minute) {
        long state = QuestGen.state(minute);
        if (lastChapters == null || state == builtState) return List.of();
        var before = active;
        var chapters = new TreeMap<>(lastChapters);
        chapters.put(QuestGen.CHAPTER, QuestGen.chapter(minute));
        builtState = state;
        active = build(chapters, new TreeMap<>(lastNpcs), new ArrayList<>(), QuestCatalog::registryHasItem);
        return active.quests(active.chapter(QuestGen.CHAPTER)).stream().filter(q -> before == null || !before.quests.containsKey(q.id())).toList();
    }

    static QuestCatalog build(Map<String, JsonObject> chapterJson, Map<String, JsonObject> npcJson, List<String> errors) {
        return build(chapterJson, npcJson, errors, null);
    }

    static QuestCatalog build(Map<String, JsonObject> chapterJson, Map<String, JsonObject> npcJson, List<String> errors,
                              java.util.function.Predicate<String> knownItem) {
        var chapters = new LinkedHashMap<String, Chapter>();
        var quests = new LinkedHashMap<String, Quest>();
        var npcs = new LinkedHashMap<String, Npc>();
        npcJson.forEach((id, j) -> {
            try {
                npcs.put(bare(id), new Npc(bare(id), str(j, "title", id), str(j, "look", "guild_mage"),
                        (int) Long.parseLong(str(j, "colour", "E8C27A"), 16), strings(j, "idle"),
                        j.has("hidden") && j.get("hidden").getAsBoolean(), str(j, "arc", "")));
            } catch (Exception ex) {
                errors.add("person " + id + ": " + ex.getMessage());
            }
        });
        chapterJson.forEach((file, j) -> {
            String id = bare(file);
            try {
                int rating = j.has("rating") ? j.get("rating").getAsInt() : 1;
                var ids = new ArrayList<String>();
                for (JsonElement e : arr(j, "quests")) {
                    var q = quest(id, rating, e.getAsJsonObject());
                    if (quests.containsKey(q.id())) throw new IllegalArgumentException("quest listed twice: " + q.id());
                    quests.put(q.id(), q);
                    ids.add(q.id());
                }
                chapters.put(id, new Chapter(id, str(j, "title", id), Kind.of(str(j, "kind", "side")),
                        j.has("order") ? j.get("order").getAsInt() : 0, rating,
                        j.has("budget_to") ? j.get("budget_to").getAsInt() : 0, str(j, "summary", ""),
                        strings(j, "requires"), List.copyOf(ids),
                        j.has("repeatable") && j.get("repeatable").getAsBoolean()));
            } catch (Exception ex) {
                errors.add("chapter " + id + ": " + ex.getMessage());
            }
        });
        var catalog = new QuestCatalog(Map.copyOf(chapters), Map.copyOf(quests), Map.copyOf(npcs), errors);
        errors.addAll(catalog.check(knownItem));
        return new QuestCatalog(catalog.chapters(), catalog.quests(), catalog.npcs(), List.copyOf(errors));
    }

    private static Quest quest(String chapter, int chapterRating, JsonObject j) {
        String id = chapter + "/" + str(j, "id", null);
        var tasks = new ArrayList<Task>();
        for (JsonElement e : arr(j, "tasks")) {
            var t = e.getAsJsonObject();
            double scale = t.has("scale") ? t.get("scale").getAsDouble() : 1.0;
            String tintStr = str(t, "tint", "");
            int tint = tintStr.isBlank() ? -1 : (int) Long.parseLong(tintStr.startsWith("#") ? tintStr.substring(1) : tintStr, 16);
            tasks.add(new Task(TaskType.of(str(t, "type", "talk")), str(t, "target", ""),
                    t.has("count") ? t.get("count").getAsInt() : 1, str(t, "text", ""), str(t, "name", ""),
                    Role.of(str(t, "role", "")), str(t, "at", ""), scale, tint, str(t, "fx", ""), str(t, "style", ""),
                    t.has("together") && t.get("together").getAsBoolean(),
                    str(t, "look", ""), str(t, "extra", "")));
        }
        Reward reward = Reward.NONE;
        if (j.has("rewards")) {
            var r = j.getAsJsonObject("rewards");
            var items = new ArrayList<Item>();
            for (JsonElement e : arr(r, "items")) {
                var it = e.getAsJsonObject();
                items.add(new Item(str(it, "id", ""), it.has("count") ? it.get("count").getAsInt() : 1));
            }
            String cache = str(r, "cache", "");
            String satchel = str(r, "item_satchel", "");  // step 4.9: a Magic Item Satchel of this rarity
            reward = new Reward(r.has("xp") ? r.get("xp").getAsLong() : -1, r.has("jewel") ? r.get("jewel").getAsInt() : 0,
                    cache.isBlank() ? null : Rarity.valueOf(cache.toUpperCase(Locale.ROOT)), List.copyOf(items),
                    strings(r, "flags"), str(r, "title", ""), strings(r, "scrolls"), strings(r, "blueprints"),
                    satchel.isBlank() ? null : Rarity.valueOf(satchel.toUpperCase(Locale.ROOT)),
                    strings(r, "cosmetics"));
        }
        String giver = str(j, "giver", "");
        var requires = new ArrayList<String>();
        for (String req : strings(j, "requires")) requires.add(req.contains("/") ? req : chapter + "/" + req);
        return new Quest(id, chapter, str(j, "title", id), str(j, "summary", ""), giver, str(j, "turn_in", giver),
                j.has("rating") ? j.get("rating").getAsInt() : chapterRating, j.has("size") ? j.get("size").getAsInt() : 1,
                List.copyOf(requires), List.copyOf(tasks), reward, str(j, "start", ""), str(j, "done", ""),
                j.has("x") ? j.get("x").getAsInt() : 0, j.has("y") ? j.get("y").getAsInt() : 0);
    }

    /** Broken links a writer should hear about: unknown people, requirements, actions and crafted items. */
    List<String> check() {
        return check(null);
    }

    List<String> check(java.util.function.Predicate<String> knownItem) {
        var out = new ArrayList<String>();
        for (var q : quests.values()) {
            if (!q.giver().isBlank() && !npcs.containsKey(q.giver())) out.add(q.id() + ": unknown giver " + q.giver());
            if (!q.turnIn().isBlank() && !npcs.containsKey(q.turnIn())) out.add(q.id() + ": unknown turn_in " + q.turnIn());
            for (String r : q.requires()) if (!quests.containsKey(r)) out.add(q.id() + ": requires unknown " + r);
            for (var t : q.tasks()) {
                if (t.type() == TaskType.TALK && !npcs.containsKey(t.target())) out.add(q.id() + ": talk to unknown " + t.target());
                if (t.type() == TaskType.ACTION && !ACTIONS.contains(t.target()))
                    out.add(q.id() + ": unknown action " + t.target());
                if (t.type() == TaskType.GATE && !java.util.Set.of("any", "king").contains(t.target()))
                    out.add(q.id() + ": unknown gate " + t.target());
                if (t.type() == TaskType.SCENE && !QuestScenes.KINDS.contains(t.target())) out.add(q.id() + ": unknown scene " + t.target());
                if (t.type() == TaskType.CRAFT) {
                    var rl = t.target().isBlank() ? null : net.minecraft.resources.ResourceLocation.tryParse(t.target());
                    if (rl == null) out.add(q.id() + ": invalid craft item " + t.target());
                    else if (knownItem != null && !knownItem.test(t.target()))
                        out.add(q.id() + ": unknown craft item " + t.target());
                }
            }
            if (q.tasks().isEmpty()) out.add(q.id() + ": no tasks");
        }
        for (var c : chapters.values())
            for (String r : c.requires()) if (!chapters.containsKey(r)) out.add(c.id() + ": requires unknown chapter " + r);
        return out;
    }

    // ------------------------------------------------------------------ json helpers

    static String bare(String id) {
        return id.startsWith("arcaneguilds:") ? id.substring("arcaneguilds:".length()) : id;
    }

    private static String str(JsonObject j, String key, String fallback) {
        if (!j.has(key) || j.get(key).isJsonNull()) {
            if (fallback == null) throw new IllegalArgumentException("missing \"" + key + "\"");
            return fallback;
        }
        return j.get(key).getAsString();
    }

    private static JsonArray arr(JsonObject j, String key) {
        return j.has(key) ? j.getAsJsonArray(key) : new JsonArray();
    }

    private static List<String> strings(JsonObject j, String key) {
        var out = new ArrayList<String>();
        for (JsonElement e : arr(j, key)) out.add(e.getAsString());
        return List.copyOf(out);
    }
}
