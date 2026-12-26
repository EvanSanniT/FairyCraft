package com.arcaneguilds.quest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The steps of a Council mission ({@link CouncilMissions}) or a dark guild's job ({@link DarkJobs}) while it is put together. */
final class SceneWork {
    record Tale(String title, String client, String tale, String done, Steps steps) {}

    interface Steps {
        void add(SceneWork w);
    }

    final JsonArray tasks = new JsonArray();
    final Random r;
    final int band;

    SceneWork(Random r, int band) {
        this.r = r;
        this.band = band;
    }

    private JsonObject put(String type, String target, int count, String text, String name) {
        var t = QuestGen.task(type, target, count, text, name, "");
        tasks.add(t);
        return t;
    }

    /** Off to a province, or for the weakest just out of the city. */
    SceneWork travel(String land) {
        if (band == 0) put("find", "far:700", 1, "Go out past the farms, 700 blocks from the city", "");
        else for (var l : QuestGen.LANDS) if (l[0].equals(land)) put("find", "land:" + land, 1, "Travel to " + l[1], "");
        return this;
    }

    SceneWork find(String what, String text) {
        put("find", what, 1, text, "");
        return this;
    }

    SceneWork find(String what, int count, String text) {
        put("find", what, count, text, "");
        return this;
    }

    /** Beasts of one kind. */
    SceneWork pack(int beast, int count, String text) {
        put("defeat", QuestGen.BEASTS.get(beast).mob(), count + r.nextInt(3), text, QuestGen.one(QuestGen.BEASTS.get(beast)));
        return this;
    }

    /** Magic for the crowd. */
    SceneWork show(int spells, String text) {
        put("hit", "any", spells, text, "");
        return this;
    }

    SceneWork solve(String what) {
        put("scene", "clues", 3, "Look for clues about " + what, "");
        put("scene", "accuse", 1, "Find out which of the three did it", "");
        return this;
    }

    SceneWork escort(String who) {
        put("scene", "escort", 1, "Bring the prisoner to the prison wagon", who);
        return this;
    }

    SceneWork sneak(String text) {
        put("scene", "sneak", 3, text, "");
        return this;
    }

    SceneWork seal(String what, String item) {
        QuestGen.look(put("scene", "seal", 1, "Seal the " + what, what), "", item);
        return this;
    }

    SceneWork arrest(int count, String text) {
        put("scene", "arrest", count, text, "");
        return this;
    }

    /** Somebody strong who has to come along alive. */
    SceneWork alive(int rival, String name) {
        var v = QuestGen.RIVALS.get(rival);
        var t = put("scene", "arrest", 1, "Bring in the " + name + " alive", name);
        QuestGen.look(t, v.look(), v.extra());
        t.addProperty("style", v.style());
        t.addProperty("role", "miniboss");
        return this;
    }

    SceneWork crates(String text) {
        put("scene", "crates", 5, text, "");
        return this;
    }

    SceneWork crooks(int count, String text) {
        double middle = band / (double) (QuestGen.BANDS.length - 1) * (QuestGen.CROOKS.size() - 1);
        var f = QuestGen.CROOKS.get((int) Math.clamp(Math.round(middle) + r.nextInt(3) - 1, 0, QuestGen.CROOKS.size() - 1));
        QuestGen.look(put("defeat", f.mob(), count + r.nextInt(3), text, QuestGen.one(f)), f.look(), f.extra());
        return this;
    }

    SceneWork mage(int rival, String name, boolean last) {
        var v = QuestGen.RIVALS.get(rival);
        var t = QuestGen.task("defeat", "arcaneguilds:story_mage", 1, "Defeat the " + name, name, v.tint());
        QuestGen.look(t, v.look(), v.extra());
        t.addProperty("style", v.style());
        t.addProperty("role", last ? "boss" : "miniboss");
        if (last) t.addProperty("scale", 1.25);
        tasks.add(t);
        return this;
    }

    SceneWork giant(int beast, String name, String tint) {
        var f = QuestGen.BEASTS.get(beast);
        var t = QuestGen.task("defeat", f.mob(), 1, "Defeat the " + name, name, tint);
        t.addProperty("role", "boss");
        t.addProperty("scale", f.size());
        tasks.add(t);
        return this;
    }

    // ---- dark guild jobs ----

    /** Officers of the law in the way: {@link DarkJobs} fight the Council's own. */
    SceneWork knights(int count, String text) {
        var f = QuestScenes.KNIGHTS.get(r.nextInt(QuestScenes.KNIGHTS.size()));
        QuestGen.look(put("defeat", f.mob(), count + r.nextInt(3), text, "Rune Knight"), f.look(), f.extra());
        return this;
    }

    SceneWork captain(String name, boolean last) {
        var t = QuestGen.task("defeat", "arcaneguilds:story_mage", 1, "Defeat the " + name, name, "7AB8F0");
        QuestGen.look(t, "rune_knight_captain", "plumed_helm,shoulder,tabard,white_cape,glaive");
        t.addProperty("style", "holy");
        t.addProperty("role", last ? "boss" : "miniboss");
        if (last) t.addProperty("scale", 1.25);
        tasks.add(t);
        return this;
    }

    SceneWork vault(String text) {
        put("scene", "vault", 3, text, "");
        return this;
    }

    SceneWork smuggle(String what, String item) {
        QuestGen.look(put("scene", "smuggle", 1, "Bring the " + what + " past the patrols to the boat", what), "", item);
        return this;
    }

    SceneWork free(String who) {
        put("scene", "escort", 1, "Bring your friend to the hideout", who);
        return this;
    }

    SceneWork steal(String text) {
        put("scene", "sneak", 3, text, "");
        return this;
    }

    // ---- the whole of it ----

    /** Somebody's request with these steps, its pay worked out from how much work they are. {@link QuestGen} adds its id. */
    static JsonObject request(Tale tale, String mark, Random r, int band, int size, double extra, String satchel) {
        var work = new SceneWork(r, band);
        tale.steps.add(work);
        int rating = QuestGen.BANDS[band];
        var effort = new ArrayList<Double>();
        for (var e : work.tasks) {
            var t = e.getAsJsonObject();
            effort.add(QuestPay.effort(QuestCatalog.TaskType.of(t.get("type").getAsString()), QuestCatalog.Role.of(t.has("role") ? t.get("role").getAsString() : ""), t.get("count").getAsInt()));
        }
        var q = new JsonObject();
        q.addProperty("title", tale.client + "'s Request: " + tale.title);
        q.addProperty("rating", rating);
        q.addProperty("size", size);
        q.addProperty("summary", mark + tale.tale);
        q.addProperty("start", tale.tale);
        q.addProperty("done", tale.done);
        q.add("tasks", work.tasks);
        var rewards = new JsonObject();
        rewards.addProperty("jewel", (int) Math.min(QuestRating.PAY_MAX, Math.round(QuestPay.jewel(rating, QuestPay.effort(effort, 1)) * extra / 500) * 500));
        if (!satchel.isEmpty()) rewards.addProperty("item_satchel", satchel);
        q.add("rewards", rewards);
        return q;
    }

    /** An S-rank one of these stories: {@code at} is its place among the S-rank quests, with their ratings and rewards. */
    static JsonObject great(List<Tale> tales, String mark, Random r, int at, long count) {
        int rating = SRankQuests.rating(at);
        var q = request(tales.get(Math.floorMod(count, tales.size())), mark, r, CouncilMissions.bandFor(rating), 3, 1, "");
        q.addProperty("rating", rating);
        q.add("rewards", SRankQuests.rewards(at));
        return q;
    }
}
