package com.arcaneguilds.magic;

import com.arcaneguilds.core.platform.PlayerStore;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Step 3.2: where Lost Magic comes from. Loads {@code magic/lost_sources/*.json} (dragons, sky shrines, the
 * Tartaros mirror demon and the lost tomes), runs their trial steps, keeps progress in
 * {@link MagicData.Lost#trialProgress()} and ends every finished trial with {@link LostMagic#offer}.
 * Step types stay few on purpose (Phase 4 quests reuse them): train, kill_tag, kill_strong, bring_item, survive_element,
 * receive_lacrima, duel, mirror_duel, read_tome. Every trial climbs (Evan, Dec 26 2026): each duel is harder than the one
 * before it, with bosses as strong as the mage in between.
 */
public final class LostSources {
    private LostSources() {}

    /** Scoreboard tag prefix for story flags (Phase 4 sets {@code tartaros_reached}). Saved with the player. */
    public static final String FLAG = "arcaneguilds.flag.";
    /** Lets GameTests run 20 training days in one tick. */
    public static boolean skipCooldowns = false;

    public record Step(String type, String tag, String item, String element, int count, int affinityCount,
                       int cooldownTicks, double power) {}
    public record Route(String id, int generation, List<Step> steps) {}
    public record Spawn(String where, int minY, int maxY, double chunkChance) {}
    public record Source(String id, String magic, String kind, String element, Spawn spawn, List<String> affinity,
                         Map<String, Route> routes, String memento, String locked, long leavesFor) {
        public School school() { return School.find(magic); }
        public boolean teacher() { return !kind.equals("tome"); }
        public String key() { return id.substring(id.indexOf(':') + 1); }
        Route route(int index) { return index < 1 || index > routes.size() ? null : new ArrayList<>(routes.values()).get(index - 1); }
    }

    private static volatile Map<String, Source> server = Map.of();
    private static volatile Map<String, Source> bundled;

    public static void init() {
        dev.architectury.registry.ReloadListenerRegistry.register(PackType.SERVER_DATA,
                (ResourceManagerReloadListener) manager -> {
                    var errors = new ArrayList<String>();
                    var found = new TreeMap<String, Source>();
                    MagicKits.read(manager, "magic/lost_sources", errors, (id, json) -> found.put(id, parse(id, json)));
                    errors.forEach(e -> LogUtils.getLogger().error("FairyCraft lost source: {}", e));
                    server = Map.copyOf(found);
                    LogUtils.getLogger().info("FairyCraft magic: {} Lost Magic sources", found.size());
                });
    }

    public static Map<String, Source> all() {
        if (!server.isEmpty()) return server;
        if (bundled == null) {
            var found = new TreeMap<String, Source>();
            MagicKits.readClasspath("data/arcaneguilds/magic/lost_sources", new ArrayList<>(),
                    (id, json) -> found.put(id, parse(id, json)));
            bundled = Map.copyOf(found);
        }
        return bundled;
    }

    public static Source get(String id) {
        if (id == null) return null;
        return all().get(id.contains(":") ? id : "arcaneguilds:" + id);
    }

    static Source parse(String id, JsonObject j) {
        Spawn spawn = null;
        if (j.has("spawn")) {
            var s = j.getAsJsonObject("spawn");
            spawn = new Spawn(s.get("where").getAsString(), s.has("min_y") ? s.get("min_y").getAsInt() : Integer.MIN_VALUE,
                    s.has("max_y") ? s.get("max_y").getAsInt() : Integer.MAX_VALUE, s.get("chunk_chance").getAsDouble());
        }
        var affinity = new ArrayList<String>();
        if (j.has("affinity")) j.getAsJsonArray("affinity").forEach(e -> affinity.add(e.getAsString()));
        var routes = new LinkedHashMap<String, Route>();
        for (var e : j.getAsJsonObject("paths").entrySet()) {
            var r = e.getValue().getAsJsonObject();
            var steps = new ArrayList<Step>();
            for (var se : r.getAsJsonArray("steps")) {
                var s = se.getAsJsonObject();
                steps.add(new Step(s.get("type").getAsString(), str(s, "tag"), str(s, "item"), str(s, "element"),
                        s.has("count") ? s.get("count").getAsInt() : s.has("sessions") ? s.get("sessions").getAsInt()
                                : s.has("seconds") ? s.get("seconds").getAsInt() : 1,
                        s.has("affinity_sessions") ? s.get("affinity_sessions").getAsInt() : 0,
                        s.has("cooldown_ticks") ? s.get("cooldown_ticks").getAsInt() : 0,
                        s.has("power") ? s.get("power").getAsDouble() : 0.5));
            }
            routes.put(e.getKey(), new Route(e.getKey(), r.has("generation") ? r.get("generation").getAsInt() : 0, List.copyOf(steps)));
        }
        return new Source(id, j.get("magic").getAsString(), j.get("kind").getAsString(), j.get("element").getAsString(),
                spawn, List.copyOf(affinity), routes, str(j, "memento"), str(j, "locked"),
                j.has("leaves_for_ticks") ? j.get("leaves_for_ticks").getAsLong() : 5184000L);
    }

    private static String str(JsonObject j, String k) {
        return j.has(k) ? j.get(k).getAsString() : null;
    }

    public static boolean hasFlag(ServerPlayer p, String flag) {
        return flag == null || p.getTags().contains(FLAG + flag) || com.arcaneguilds.quest.Quests.flag(p, flag);
    }

    public static void setFlag(ServerPlayer p, String flag) {
        p.addTag(FLAG + flag);
    }

    // ---- progress ----------------------------------------------------------------------------------

    private static String k(Source s, String field) { return s.id() + "|" + field; }

    private static final class Progress {
        final ServerPlayer p;
        final MagicData d;
        final Map<String, Integer> map;
        Progress(ServerPlayer p) {
            this.p = p;
            this.d = PlayerStore.INSTANCE.magic(p);
            this.map = new HashMap<>(d.lost().trialProgress());
        }
        int get(Source s, String f) { return map.getOrDefault(k(s, f), 0); }
        void put(Source s, String f, int v) { map.put(k(s, f), v); }
        void save() { d.setLost(d.lost().withTrial(map)); }
    }

    /** Which set of steps a trial was begun with: 2 since the trials climb. */
    private static final int STEPS = 2;

    /** Finds the place in today's steps for a mage who began a dragon's trial before it was made longer. */
    private static void renew(Progress pr, Source s) {
        if (pr.get(s, "path") == 0 || pr.get(s, "steps") == STEPS) return;
        pr.put(s, "steps", STEPS);
        if (!s.kind().equals("dragon")) return;
        var route = s.route(pr.get(s, "path"));
        int at = pr.get(s, "step"), count = pr.get(s, "count");
        int[] now = place(route, at, count);
        pr.put(s, "step", now[0]);
        pr.put(s, "count", now[1]);
        pr.save();
    }

    /** The step and count that stand for the old ones: twenty lessons in a row, or hunt, gift, element, lacrima and duel. */
    static int[] place(Route route, int step, int count) {
        var steps = route.steps();
        if (steps.getFirst().type().equals("train"))
            return step > 0 ? new int[] {steps.size(), 0} : new int[] {Math.min(count / steps.getFirst().count() * 2, steps.size() - 2), count % steps.getFirst().count()};
        int lacrima = 0, first = 0;
        while (!steps.get(lacrima).type().equals("receive_lacrima")) lacrima++;
        while (!steps.get(first).type().equals("duel")) first++;           // the steps before the first duel are the old ones
        return step < first ? new int[] {step, count} : new int[] {Math.min(lacrima + step - first, steps.size()), 0};
    }

    private static int minutes(ServerPlayer p) {
        return (int) (p.server.overworld().getGameTime() / 20);
    }

    /** Sessions needed: fewer for a mage whose own magic matches the teacher's element (Evan picked). */
    public static int needed(ServerPlayer p, Source s, Step step) {
        if (!step.type().equals("train") || step.affinityCount() <= 0) return step.count();
        var school = PlayerStore.INSTANCE.magic(p).school;
        return school != null && s.affinity().contains(school.id) ? step.affinityCount() : step.count();
    }

    private static void say(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("lost.arcaneguilds.trial." + key, args), false);
    }

    /** Right-click on a teacher: pick a path (sneak = the second one), then work on the current step. */
    public static void talk(ServerPlayer p, LostTeacher t) {
        var s = get(t.sourceId());
        if (s == null || s.school() == null) return;
        if (!hasFlag(p, s.locked())) {
            say(p, "locked");
            return;
        }
        var d = PlayerStore.INSTANCE.magic(p);
        // Evan's pick 3 after step 3.8 (Dec 14): a Slayer who can earn a dual mode from this teacher's element can
        // ask it for a lesson instead of its trial: the teacher's easy duel, where its own Slayer spells hit them
        // (LostTeacher's elemental lesson), so they can eat the element without finding another player.
        if (d.school != s.school() && PowerUps.canLearnFrom(p, s.school()) && !t.kind().equals("mirror")) {
            if (t.startDuel(p, 0.5)) say(p, "lesson", t.getDisplayName());
            return;
        }
        if (d.school == s.school() || d.lost().declined().contains(s.id())) {
            say(p, "nothing_more", t.getDisplayName());
            return;
        }
        if (d.lost().pending(p.server.overworld().getGameTime())) {
            say(p, "offer_waiting");
            return;
        }
        var pr = new Progress(p);
        renew(pr, s);
        int routeIndex = pr.get(s, "path");
        if (routeIndex == 0) {
            routeIndex = s.routes().size() > 1 && p.isShiftKeyDown() ? 2 : 1;
            pr.put(s, "path", routeIndex);
            pr.put(s, "steps", STEPS);
            say(p, "path." + s.route(routeIndex).id(), t.getDisplayName());
        }
        var route = s.route(routeIndex);
        int stepIndex = pr.get(s, "step");
        if (stepIndex >= route.steps().size()) {
            pr.save();
            finish(p, s, route);
            return;
        }
        var step = route.steps().get(stepIndex);
        int count = pr.get(s, "count");
        int now = minutes(p);
        switch (step.type()) {
            case "train" -> {
                if (!skipCooldowns && now < pr.get(s, "ready")) {
                    say(p, "resting", t.getDisplayName());
                    break;
                }
                count++;
                pr.put(s, "ready", now + step.cooldownTicks() / 20);
                int need = needed(p, s, step);
                say(p, "trained", count, need);
                t.trainFx(p);
                if (count >= need) advance(pr, s, route);
                else pr.put(s, "count", count);
            }
            case "bring_item" -> {
                var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(step.item()));
                var inv = p.getInventory();
                for (int i = 0; i < inv.getContainerSize() && count < step.count(); i++) {
                    ItemStack stack = inv.getItem(i);
                    if (!stack.is(item)) continue;
                    int take = Math.min(stack.getCount(), step.count() - count);
                    stack.shrink(take);
                    count += take;
                }
                say(p, "brought", count, step.count(), Component.translatable(item.getDescriptionId()));
                if (count >= step.count()) advance(pr, s, route);
                else pr.put(s, "count", count);
            }
            case "kill_tag" -> say(p, "hunt", count, step.count(),
                    Component.translatableWithFallback("lost.arcaneguilds.prey." + step.tag().substring(step.tag().indexOf(':') + 1), step.tag()));
            case "kill_strong" -> say(p, "strong", count, step.count());
            case "survive_element" -> say(p, "survive." + step.element(), count, step.count());
            case "receive_lacrima" -> {
                say(p, "lacrima", t.getDisplayName());
                advance(pr, s, route);
            }
            case "duel", "mirror_duel" -> {
                if (!skipCooldowns && now < pr.get(s, "duel_ready")) say(p, "duel_rest");
                else if (t.startDuel(p, step.power())) say(p, step.type(), t.getDisplayName());
            }
            case "read_tome" -> say(p, "need_tome");
            default -> {}
        }
        pr.save();
    }

    /** Next step; a finished route turns into the offer. */
    private static void advance(Progress pr, Source s, Route route) {
        int next = pr.get(s, "step") + 1;
        pr.put(s, "step", next);
        pr.put(s, "count", 0);
        if (next >= route.steps().size()) {
            pr.save();
            finish(pr.p, s, route);
        } else {
            say(pr.p, "step_done", next, route.steps().size());
        }
    }

    private static void finish(ServerPlayer p, Source s, Route route) {
        if (LostMagic.offer(p, s.school(), s.id(), route.generation())) say(p, "finished");
    }

    /** Kill hook (LIVING_DEATH): counts kills for every kill_tag step the player is on. */
    public static void onKill(ServerPlayer p, LivingEntity dead) {
        var pr = new Progress(p);
        boolean changed = false;
        for (var s : all().values()) {
            renew(pr, s);
            var route = s.route(pr.get(s, "path"));
            if (route == null) continue;
            int i = pr.get(s, "step");
            if (i >= route.steps().size()) continue;
            var step = route.steps().get(i);
            boolean strong = step.type().equals("kill_strong");
            if (strong ? !com.arcaneguilds.quest.StoryFights.worthy(p, dead) : !step.type().equals("kill_tag")
                    || !dead.getType().is(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(step.tag())))) continue;
            int count = pr.get(s, "count") + 1;
            changed = true;
            if (count >= step.count()) advance(pr, s, route);
            else {
                pr.put(s, "count", count);
                if (strong) say(p, "strong", count, step.count());
                else if (count % 5 == 0) p.displayClientMessage(Component.translatable("lost.arcaneguilds.trial.hunt",
                        count, step.count(), step.tag()), true);
            }
        }
        if (changed) pr.save();
    }

    /** What the mage's trials send them after now: {@code tag} gets each step's kinds, {@code item} each item still to be brought. */
    public static void hunts(ServerPlayer p, java.util.function.Consumer<TagKey<net.minecraft.world.entity.EntityType<?>>> tag, java.util.function.Consumer<String> item) {
        if (PlayerStore.INSTANCE.magic(p).lost().trialProgress().isEmpty()) return;
        var pr = new Progress(p);
        for (var s : all().values()) {
            renew(pr, s);
            var route = s.route(pr.get(s, "path"));
            int i = pr.get(s, "step");
            if (route == null || i >= route.steps().size()) continue;
            var step = route.steps().get(i);
            if (step.type().equals("kill_tag")) tag.accept(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(step.tag())));
            else if (step.type().equals("bring_item")
                    && com.arcaneguilds.quest.Quests.count(p, step.item()) < step.count() - pr.get(s, "count")) item.accept(step.item());
        }
    }

    /** Once a second: survive_element steps count while the player stands in the element. */
    public static void tickPlayer(ServerPlayer p) {
        var lost = PlayerStore.INSTANCE.magic(p).lost();
        if (lost.trialProgress().isEmpty()) return;
        var pr = new Progress(p);
        boolean changed = false;
        for (var s : all().values()) {
            renew(pr, s);
            var route = s.route(pr.get(s, "path"));
            if (route == null) continue;
            int i = pr.get(s, "step");
            if (i >= route.steps().size()) {
                if (!lost.pending(p.server.overworld().getGameTime()) && !s.teacher() && PlayerStore.INSTANCE.magic(p).school != s.school()
                        && !lost.declined().contains(s.id())) finish(p, s, route);
                continue;
            }
            var step = route.steps().get(i);
            if (!step.type().equals("survive_element") || !inElement(p, step.element())) continue;
            int count = pr.get(s, "count") + 1;
            changed = true;
            if (count >= step.count()) advance(pr, s, route);
            else {
                pr.put(s, "count", count);
                p.displayClientMessage(Component.translatable("lost.arcaneguilds.trial.survive." + step.element(), count, step.count()), true);
            }
        }
        if (changed) pr.save();
    }

    /** GameTests: count seconds without waiting for the weather. */
    public static void addSurvive(ServerPlayer p, String sourceId, int seconds) {
        var s = get(sourceId);
        var pr = new Progress(p);
        var route = s.route(pr.get(s, "path"));
        if (route == null) return;
        var step = route.steps().get(pr.get(s, "step"));
        if (!step.type().equals("survive_element")) return;
        int count = pr.get(s, "count") + seconds;
        if (count >= step.count()) advance(pr, s, route);
        else pr.put(s, "count", count);
        pr.save();
    }

    public static boolean inElement(ServerPlayer p, String element) {
        var level = p.serverLevel();
        var at = p.blockPosition();
        return switch (element) {
            case "fire" -> p.isOnFire() || p.isInLava();
            case "sky" -> p.getY() >= 180 && level.canSeeSky(at);
            case "lightning" -> level.isThundering() && level.canSeeSky(at);
            case "dark" -> level.getMaxLocalRawBrightness(at) <= 3;
            case "poison" -> p.hasEffect(MobEffects.POISON);
            case "ice" -> p.isInPowderSnow || p.getTicksFrozen() > 0;
            default -> false;
        };
    }

    public static void duelWon(ServerPlayer p, LostTeacher t) {
        var s = get(t.sourceId());
        if (s == null) return;
        var pr = new Progress(p);
        var route = s.route(pr.get(s, "path"));
        if (route == null) return;
        int i = pr.get(s, "step");
        if (i < route.steps().size() && route.steps().get(i).type().endsWith("duel")) {
            say(p, "duel_won", t.getDisplayName());
            advance(pr, s, route);
            pr.save();
        }
    }

    public static void duelLost(ServerPlayer p, LostTeacher t) {
        var s = get(t.sourceId());
        if (s == null) return;
        var pr = new Progress(p);
        pr.put(s, "duel_ready", minutes(p) + 60);
        pr.save();
        say(p, "duel_lost", t.getDisplayName());
    }

    /** {@code /fc lost skip}: finishes the step a mage is on, with the first path if they had not picked one. The step's number, or 0. */
    public static int skipStep(ServerPlayer p, String sourceId) {
        var s = get(sourceId);
        if (s == null || s.school() == null) return 0;
        var pr = new Progress(p);
        if (pr.get(s, "path") == 0) {
            pr.put(s, "path", 1);
            pr.put(s, "steps", STEPS);
        }
        renew(pr, s);
        var route = s.route(pr.get(s, "path"));
        int at = pr.get(s, "step");
        if (at >= route.steps().size()) finish(p, s, route);
        else advance(pr, s, route);
        pr.save();
        return Math.min(at, route.steps().size() - 1) + 1;
    }

    /** A lost tome: starts its trial (read_tome is the first step). Returns true if the tome was used up. */
    public static boolean useTome(ServerPlayer p, String sourceId) {
        var s = get(sourceId);
        if (s == null || s.school() == null) return false;
        var d = PlayerStore.INSTANCE.magic(p);
        if (d.school == s.school() || d.lost().declined().contains(s.id())) {
            say(p, "tome_known");
            return false;
        }
        var pr = new Progress(p);
        if (pr.get(s, "path") == 0) {
            pr.put(s, "path", 1);
            pr.put(s, "steps", STEPS);
        }
        var route = s.route(pr.get(s, "path"));
        int i = pr.get(s, "step");
        if (i >= route.steps().size() || !route.steps().get(i).type().equals("read_tome")) {
            say(p, "tome_read");
            return false;
        }
        say(p, "tome", s.school().title());
        advance(pr, s, route);
        pr.save();
        return true;
    }

    /** A Dragon Lacrima: the 2nd generation path. Each element's lacrima counts as one source. */
    public static boolean useLacrima(ServerPlayer p, String element) {
        for (var s : all().values()) {
            if (!s.kind().equals("dragon") || !s.key().equals(element + "_dragon")) continue;
            return LostMagic.offer(p, s.school(), "arcaneguilds:lacrima_" + element, 2);
        }
        return false;
    }

    /** Called when an offer is accepted: memento, server moment fly-off, and the teacher goes away. */
    public static void onAccepted(ServerPlayer p, MagicData.Lost offer) {
        var s = get(offer.source());
        if (s == null || !s.teacher()) return;
        if (s.memento() != null) {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(s.memento()));
            var stack = new ItemStack(item);
            if (!p.getInventory().add(stack)) p.drop(stack, false);
            p.displayClientMessage(Component.translatable("lost.arcaneguilds.memento", stack.getHoverName()), false);
        }
        ItemFinds.lairGift(p);  // step 4.9: rare items wait in the teacher's lair
        TeacherSpawns.leave(p.server, s);
    }

    /** Hook for Brad's request board: a vague hint about the nearest awake teacher, or null. */
    public static Component rumourFor(ServerPlayer p) {
        return TeacherSpawns.rumour(p);
    }

    /** Read-only view for GameTests and the menu. */
    public static int progress(ServerPlayer p, String sourceId, String field) {
        var s = get(sourceId);
        return s == null ? 0 : new Progress(p).get(s, field);
    }

    public static List<String> ids() {
        return new ArrayList<>(all().keySet());
    }
}
