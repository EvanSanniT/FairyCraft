package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PoolLadder;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.QuestCatalog.Kind;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.phys.AABB;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Step 4.3: the quest engine. A player's quests are saved with them under {@link #SAVE}: the quests they are on (one
 * counter per task), the ones they finished, and story flags. Tasks run in order: only the first unfinished one is
 * live. Talking to a {@link QuestNpc} turns quests in, moves talk tasks on and offers new quests; kills, spell hits and
 * a once-a-second check (places, items, rating, quest foes) move the rest.
 */
public final class Quests {
    private Quests() {}

    public static final String SAVE = "arcaneguilds.quests";
    /** Saved on quest foes: the quest they belong to, whose they are, and optional visual tint/fx. */
    static final String FOE_QUEST = "arcaneguilds.quest", FOE_OWNER = "arcaneguilds.quest_owner",
            FOE_TINT = "arcaneguilds.quest_tint", FOE_FX = "arcaneguilds.quest_fx";
    static final String TINT_PREFIX = "fc_qtint_";
    private record TintedFoe(java.lang.ref.WeakReference<Mob> mob, String uuid, String team) {}
    private static final List<java.lang.ref.WeakReference<Mob>> FX_FOES = new ArrayList<>();
    private static final List<TintedFoe> TINTED_FOES = new ArrayList<>();
    /** Quest foes are looked for this far from their owner before new ones are raised. */
    static final double FOE_RANGE = 96;
    /** A place's foes rise only once the player is this close to it. */
    static final double PLACE_WAKE = 64;

    /** A warned player who talks again within this many ticks starts the quest anyway. */
    static final int CONFIRM_TICKS = 20 * 15;
    private static final Map<UUID, String> confirming = new HashMap<>();
    private static final Map<UUID, Long> confirmTime = new HashMap<>();

    public static void init() {
        dev.architectury.event.events.common.PlayerEvent.PLAYER_JOIN.register(QuestRewards::remind);
        QuestFoes.init();
        dev.architectury.registry.ReloadListenerRegistry.register(PackType.SERVER_DATA,
                (ResourceManagerReloadListener) QuestCatalog::reload);
        EntityEvent.LIVING_DEATH.register((victim, source) -> {
            onDeath(victim, source);
            return EventResult.pass();
        });
        EntityEvent.ADD.register((entity, level) -> {
            if (!level.isClientSide && entity instanceof Mob mob && mob.isAlive()) {
                var extra = PlayerStore.INSTANCE.extra(mob);
                if (extra.contains(FOE_TINT)) applyTint((ServerLevel) level, mob, extra.getInt(FOE_TINT));
            }
            return EventResult.pass();
        });
        dev.architectury.event.events.common.PlayerEvent.CRAFT_ITEM.register((player, constructed, inventory) -> {
            if (!(player instanceof ServerPlayer sp)) return;
            ItemStack crafted = resolveCrafted(sp, constructed, inventory);
            if (!crafted.isEmpty()) onCraft(sp, crafted);
        });
        TickEvent.SERVER_POST.register(Quests::tick);
        WorldEvents.init();
        Trips.init();
        FindChests.init();
        Discoveries.init();
        Waysides.init();
        WildLords.init();
        TownLife.init();
        Arena.init();
        QuestWorld.init();
        Trains.init();
        WildLands.init();
        MagicCup.init();
        PlayerRequests.init();
        FaceCountdown.init();                                          // step 4.15
        Saints.init();
        for (TickEvent.Server t : List.<TickEvent.Server>of(Arena::tick, MagicCup::tick, PlayerRequests::tick,
                FaceCountdown::tick, Saints::tick)) TickEvent.SERVER_POST.register(t);
        Lessons.init();
        TickEvent.SERVER_POST.register(QuestBridge::tick);
    }

    // ------------------------------------------------------------------ the saved log

    static CompoundTag log(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getCompound(SAVE).copy();
    }

    static void store(ServerPlayer p, CompoundTag log) {
        PlayerStore.INSTANCE.extra(p).put(SAVE, log);
    }

    public static boolean active(ServerPlayer p, String quest) {
        return log(p).getCompound("active").contains(quest);
    }

    public static boolean done(ServerPlayer p, String quest) {
        var q = QuestCatalog.active().quest(quest);
        return q != null && isDone(log(p), QuestCatalog.active(), q);
    }

    public static boolean flag(ServerPlayer p, String flag) {
        return log(p).getCompound("flags").contains(flag);
    }

    /** A title earned outside a quest (step 4.14), kept with the ones quests give. */
    public static void grantTitle(ServerPlayer p, String title) {
        if (flag(p, "title:" + title)) return;
        var log = log(p);
        var flags = log.getCompound("flags");
        flags.putBoolean("title:" + title, true);
        log.put("flags", flags);
        store(p, log);
        p.sendSystemMessage(Component.literal("New title: " + title).withStyle(ChatFormatting.GOLD));
    }

    public static void revokeTitle(ServerPlayer p, String title) {
        if (!flag(p, "title:" + title)) return;
        var log = log(p);
        var flags = log.getCompound("flags");
        flags.remove("title:" + title);
        log.put("flags", flags);
        store(p, log);
    }

    /** Every title a player has earned, in ABC order. */
    public static List<String> titles(ServerPlayer p) {
        return log(p).getCompound("flags").getAllKeys().stream().filter(k -> k.startsWith("title:"))
                .map(k -> k.substring("title:".length())).sorted().toList();
    }

    /** The task counters of an active quest (empty when it isn't active). */
    public static int[] progress(ServerPlayer p, String quest) {
        var active = log(p).getCompound("active");
        return active.contains(quest) ? active.getIntArray(quest) : new int[0];
    }

    static long today() {
        return LocalDate.now(ZoneOffset.UTC).toEpochDay();
    }

    public static long stamp(QuestCatalog.Chapter c) {
        if (c == null) return 1;
        return switch (c.kind()) {
            case DAILY -> today();
            case WEEKLY -> com.arcaneguilds.core.launch.WeeklyBounty.thisWeek();
            default -> c.repeatable() ? today() : 1;
        };
    }

    static boolean isDone(CompoundTag log, QuestCatalog catalog, Quest q) {
        var done = log.getCompound("done");
        if (!done.contains(q.id())) return false;
        var c = catalog.chapter(q.chapter());
        return c == null || !c.repeats() || c.id().equals(QuestGen.CHAPTER) || done.getLong(q.id()) == stamp(c);
    }

    /** The rating of the player's next unfinished story chapter, or 0 once all written story chapters are done. */
    static int storyTarget(CompoundTag log, QuestCatalog catalog) {
        for (var c : catalog.story())
            for (String qid : c.questIds())
                if (!everDone(log, qid)) return c.rating();
        return 0;
    }

    /** Finished at least once (repeatable quests count too): enough for a later quest that requires it. */
    static boolean everDone(CompoundTag log, String quest) {
        return log.getCompound("done").contains(quest);
    }

    static boolean chapterOpen(CompoundTag log, QuestCatalog catalog, QuestCatalog.Chapter c) {
        for (String need : c.requires()) {
            var req = catalog.chapter(need);
            if (req == null) continue;
            for (String q : req.questIds()) if (!everDone(log, q)) return false;
        }
        return true;
    }

    static boolean available(CompoundTag log, QuestCatalog catalog, Quest q) {
        if (log.getCompound("active").contains(q.id()) || isDone(log, catalog, q)) return false;
        var c = catalog.chapter(q.chapter());
        if (c == null || !chapterOpen(log, catalog, c)) return false;
        if (c.id().equals(QuestGen.CHAPTER) && !c.questIds().contains(q.id())) return false;       // its note came down
        for (String r : q.requires()) if (!everDone(log, r)) return false;
        return true;
    }

    public static int rating(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        return QuestRating.of(d.prestige(), d.level());
    }

    /** How many quests a mage has finished so far, of every kind. */
    public static int finished(ServerPlayer p) {
        return finished(log(p));
    }

    /** Logs from before the count start with the runs they still know. */
    private static int finished(CompoundTag log) {
        if (log.contains("finished")) return log.getInt("finished");
        var runs = log.getCompound("runs");
        return runs.getAllKeys().stream().mapToInt(runs::getInt).sum();
    }

    /** The first unfinished task, or -1 when every task is done. */
    static int current(Quest q, int[] prog) {
        for (int i = 0; i < q.tasks().size(); i++) if (i >= prog.length || prog[i] < q.tasks().get(i).need()) return i;
        return -1;
    }

    // ------------------------------------------------------------------ talking

    /** A right-click on a quest giver. */
    public static void talk(ServerPlayer p, String person) {
        var catalog = QuestCatalog.active();
        var npc = catalog.npcs().get(person);
        if (npc == null) return;
        if (!npc.arc().isBlank()) {
            guide(p, npc);
            return;
        }
        var log = log(p);
        boolean acted = false;
        // 1. talk tasks and turn-ins
        for (String id : new ArrayList<>(log.getCompound("active").getAllKeys())) {
            var q = catalog.quest(id);
            if (q == null) continue;
            int[] prog = log.getCompound("active").getIntArray(id);
            int at = current(q, prog);
            if (at >= 0 && q.tasks().get(at).type() == TaskType.TALK && q.tasks().get(at).target().equals(person)) {
                advance(p, q, at, 1);
                acted = true;
                if (!q.tasks().get(at).text().isBlank() || !q.doneText().isBlank()) say(p, npc, lineFor(q, at));
                log = log(p);
                prog = log.getCompound("active").contains(id) ? log.getCompound("active").getIntArray(id) : null;
                if (prog == null) continue;
                at = current(q, prog);
            }
            if (at < 0 && (q.turnIn().equals(person) || person.equals(QuestGen.CLERK) && GuildBoard.takesBack(catalog, q))) {
                acted |= complete(p, q);
                log = log(p);
            }
        }
        if (acted) return;
        // 2. a new quest: the one the mage came for first
        var lead = lead(log, catalog);
        Quest offer = lead != null && lead.giver().equals(person) ? lead : null;
        if (offer == null) for (var c : catalog.ordered()) {
            for (var q : catalog.quests(c))
                if (q.giver().equals(person) && available(log, catalog, q) && QuestGen.shown(q.id(), rating(p))) { offer = q; break; }
            if (offer != null) break;
        }
        if (offer != null) {
            int r = rating(p);
            long now = p.serverLevel().getGameTime();
            boolean confirmed = offer.id().equals(confirming.get(p.getUUID()))
                    && now - confirmTime.getOrDefault(p.getUUID(), 0L) <= CONFIRM_TICKS;
            if (QuestRating.underRated(r, offer.rating()) && !confirmed) {
                confirmTime.values().removeIf(at -> now - at > CONFIRM_TICKS);
                confirming.keySet().retainAll(confirmTime.keySet());
                confirming.put(p.getUUID(), offer.id());
                confirmTime.put(p.getUUID(), now);
                say(p, npc, "This one is beyond you for now: power rating " + offer.rating() + ", yours is " + r
                        + ". Talk to me again if you want it anyway.");
                return;
            }
            confirming.remove(p.getUUID());
            start(p, offer);
            track(p, offer.id());
            return;
        }
        // 3. a reminder, or small talk
        for (String id : log.getCompound("active").getAllKeys()) {
            var q = catalog.quest(id);
            if (q == null || !(q.giver().equals(person) || q.turnIn().equals(person))) continue;
            int at = current(q, log.getCompound("active").getIntArray(id));
            if (at >= 0) {
                say(p, npc, taskLine(catalog, q.tasks().get(at)) + ".");
                return;
            }
        }
        if (!npc.idle().isEmpty()) say(p, npc, npc.idle().get(p.getRandom().nextInt(npc.idle().size())));
    }

    /** Somebody in the Story Quarters: tells what a story is about and shows the way to its next quest (Evan, Dec 26 2026). */
    private static void guide(ServerPlayer p, QuestCatalog.Npc npc) {
        var catalog = QuestCatalog.active();
        var c = catalog.chapter(npc.arc());
        if (c == null) return;
        var log = log(p);
        for (var line : npc.idle()) say(p, npc, line);
        for (var q : catalog.quests(c)) if (log.getCompound("active").contains(q.id())) {
            track(p, q.id());
            int at = current(q, progress(p, q.id()));
            p.sendSystemMessage(Component.literal(q.title() + ": ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal((at < 0 ? "go back to the " + title(catalog, q.turnIn()) : taskText(catalog, q.tasks().get(at))) + ". ").withStyle(ChatFormatting.WHITE))
                    .append(Rides.button()));
            return;
        }
        for (var q : catalog.quests(c)) if (available(log, catalog, q)) {
            take(p, q.id());
            if (QuestRating.underRated(rating(p), q.rating())) say(p, npc, "Its power rating is " + q.rating() + " and yours is " + rating(p) + ". You can go now, but it will be a hard fight.");
            return;
        }
        if (finishedChapter(p, c.id())) {
            say(p, npc, "You lived through all of it. Bosses you beat can be fought again: ask at the board.");
            return;
        }
        Quest first = null;
        for (var o : catalog.ordered()) for (var q : catalog.quests(o))
            if (first == null && o.kind() == Kind.STORY && (available(log, catalog, q) || log.getCompound("active").contains(q.id()))) first = q;
        say(p, npc, "That story hasn't begun for you yet." + (first == null ? "" : " First comes " + catalog.chapter(first.chapter()).title() + ": " + first.title() + "."));
        if (first != null) take(p, first.id());
    }

    private static String title(QuestCatalog catalog, String person) {
        var npc = catalog.npcs().get(person);
        return npc == null ? person : npc.title();
    }

    private static String lineFor(Quest q, int task) {
        String t = q.tasks().get(task).text();
        return t.isBlank() ? q.doneText() : t;
    }

    static void say(ServerPlayer p, QuestCatalog.Npc npc, String line) {
        if (line == null || line.isBlank()) return;
        p.sendSystemMessage(Component.literal(npc.title() + ": ").withStyle(s -> s.withColor(npc.colour()))
                .append(com.arcaneguilds.core.KeyText.of(line).withStyle(ChatFormatting.WHITE)));
    }

    // ------------------------------------------------------------------ starting, moving on, finishing

    public static boolean start(ServerPlayer p, Quest q) {
        var log = log(p);
        if (log.getCompound("active").contains(q.id())) return false;
        var active = log.getCompound("active");
        active.putIntArray(q.id(), new int[q.tasks().size()]);
        log.put("active", active);
        if (log.getString("track").isBlank()) log.putString("track", q.id());
        if (log.getString(LEAD).equals(q.id())) log.remove(LEAD);
        store(p, log);
        var catalog = QuestCatalog.active();
        var giver = catalog.npcs().get(q.giver());
        if (giver != null && !reportingInField) call(p, giver, q.startText());
        else if (reportingInField && q.startText() != null && !q.startText().isBlank())
            p.sendSystemMessage(com.arcaneguilds.core.KeyText.of(q.summary()).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        p.sendSystemMessage(Component.literal("New quest: ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(q.title()).withStyle(ChatFormatting.YELLOW)));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1f);
        check(p, q);
        changed(p);
        if (Lessons.is(q)) {
            // A first step the world already shows as done has just announced the second one.
            if (active(p, q.id()) && current(q, progress(p, q.id())) > 0) TrainingGrounds.offer(p);
            else Lessons.prompt(p, q, false);
        } else if (active(p, q.id())) Trips.tell(p, q);
        return true;
    }

    /** Saved in the log: the quest a mage picked in the Quest Book and hasn't fetched from its giver yet. */
    private static final String LEAD = "lead";
    /** The step of a quest that hasn't begun: going to whoever gives it. */
    static final int TO_GIVER = -2;

    private static Quest lead(CompoundTag log, QuestCatalog catalog) {
        var q = catalog.quest(log.getString(LEAD));
        return q != null && available(log, catalog, q) ? q : null;
    }

    /**
     * A mage picked a quest in the Quest Book: the arrow leads to whoever gives it, and it begins there (Evan, Dec 26 2026:
     * a quest never starts out of a menu's thin air). Where its giver doesn't stand in the world, it begins at once.
     */
    public static void take(ServerPlayer p, String quest) {
        var catalog = QuestCatalog.active();
        var log = log(p);
        var q = catalog.quest(quest);
        if (q == null) return;
        if (log.getCompound("active").contains(quest)) {
            track(p, quest);
            return;
        }
        var giver = catalog.npcs().get(q.giver());
        if (!available(log, catalog, q) || giver != null && giver.hidden()) return;
        if (GuildBoard.onBoard(catalog.chapter(q.chapter())) && QuestSpots.request(q)) {
            GuildBoard.take(p, q);
            return;
        }
        if (giver == null || unplaced(p, q.giver())) {
            if (start(p, q)) track(p, quest);
            return;
        }
        log.putString(LEAD, quest);
        store(p, log);
        p.sendSystemMessage(Component.literal(q.title() + ": ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal("the " + giver.title() + " has this quest" + whereabouts(p, q.giver()) + ". ").withStyle(ChatFormatting.WHITE))
                .append(Rides.button()));
        changed(p);
    }

    /** " at Mt. Hakobe": where a person stands, as far as the place has a name. */
    private static String whereabouts(ServerPlayer p, String person) {
        String title = Rides.name(p.server, QuestPlaces.NPC + person);
        return title.isEmpty() ? "" : " at " + title;
    }

    // ------------------------------------------------------------------ the tutorial, with or without its people

    /** The tutorial's first quest. A mage who signs their very first school starts on it by themselves. */
    public static final String FIRST_SPELLS = "how_it_works/first_spells";
    /** The lesson that ends the tutorial. */
    public static final String LAST_LESSON = "how_it_works/the_quest_book";
    /** Saved in the log once the tutorial has started by itself, so that never happens twice. */
    static final String WELCOMED = "welcomed";

    /**
     * Starts and tracks {@link #FIRST_SPELLS} for a mage who just signed their first school. Only ever once. Where the
     * Training Grounds stand, chat offers the way there instead: nobody gets a quest in the city they joined in.
     */
    public static boolean welcome(ServerPlayer p) {
        var log = log(p);
        var q = QuestCatalog.active().quest(FIRST_SPELLS);
        if (q == null || log.getBoolean(WELCOMED) || !available(log, QuestCatalog.active(), q)) return false;
        log.putBoolean(WELCOMED, true);
        store(p, log);
        if (!TrainingGrounds.stands(p.server)) {
            start(p, q);
            track(p, q.id());
        }
        com.arcaneguilds.core.guide.GuidebookItem.welcome(p);
        if (TrainingGrounds.on(p)) startLesson(p);
        else if (TrainingGrounds.stands(p.server)) p.sendSystemMessage(net.minecraft.network.chat.Component.literal("Learn to cast and fight when you're ready: ")
                .append(TrainingGrounds.button()));
        return true;
    }

    /** True when no staff member has placed this quest giver in the world (or they were removed). */
    public static boolean unplaced(ServerPlayer p, String person) {
        return QuestPlaces.of(p.server).nearest(person, p) == null;
    }

    /** A tutorial step that needs a person nobody has placed does without them, so a new mage never gets stuck. */
    static boolean selfServed(ServerPlayer p, Quest q, String person) {
        return Lessons.is(q) && unplaced(p, person);
    }

    /** The tutorial quest this mage can take now, or null (finished, already on one, or no tutorial loaded). */
    public static Quest nextLesson(ServerPlayer p) {
        var catalog = QuestCatalog.active();
        var log = log(p);
        if (everDone(log, LAST_LESSON)) return null;       // a lesson added later is not homework for a finished mage
        for (var c : catalog.ordered()) {
            if (c.kind() != Kind.TUTORIAL) continue;
            for (var q : catalog.quests(c)) if (available(log, catalog, q)) return q;
        }
        return null;
    }

    /** How far over a mage's own rating {@code /guide} still sends them to a story quest. */
    static final int STORY_REACH = 10;

    /** The story quest to send this mage to: open, near their rating, from someone who stands in the world. Or null. */
    public static Quest nextStory(ServerPlayer p) {
        var catalog = QuestCatalog.active();
        var log = log(p);
        for (var c : catalog.ordered()) {
            if (c.kind() != Kind.STORY) continue;
            for (var q : catalog.quests(c))
                if (available(log, catalog, q) && q.rating() <= rating(p) + STORY_REACH && !unplaced(p, q.giver())) return q;
        }
        return null;
    }

    /** True once any story quest is behind them. */
    public static boolean startedStory(ServerPlayer p) {
        var catalog = QuestCatalog.active();
        var log = log(p);
        return catalog.ordered().stream().filter(c -> c.kind() == Kind.STORY)
                .anyMatch(c -> c.questIds().stream().anyMatch(q -> everDone(log, q)));
    }

    public static boolean finishedChapter(ServerPlayer p, String chapter) {
        var c = QuestCatalog.active().chapter(chapter);
        var log = log(p);
        return c != null && c.questIds().stream().allMatch(q -> everDone(log, q));
    }

    /** Starts and tracks the next tutorial quest when its giver isn't in the world, or on the training grounds. */
    public static boolean startLesson(ServerPlayer p) {
        var q = nextLesson(p);
        if (q == null || !unplaced(p, q.giver()) && !TrainingGrounds.on(p) || !start(p, q)) return false;
        track(p, q.id());
        return true;
    }

    /** The player opened the Quest Book (a tutorial step). */
    public static void openBook(ServerPlayer p) {
        onAction(p, "quest_book");
        sendBook(p);
    }

    /** Adds {@code amount} to task {@code index} of an active quest; finishes it when it needs no turn-in. */
    static void advance(ServerPlayer p, Quest q, int index, int amount) {
        var log = log(p);
        var active = log.getCompound("active");
        if (!active.contains(q.id())) return;
        int[] prog = active.getIntArray(q.id());
        if (prog.length < q.tasks().size()) prog = java.util.Arrays.copyOf(prog, q.tasks().size());
        Task t = q.tasks().get(index);
        int before = prog[index];
        prog[index] = Math.min(t.need(), prog[index] + amount);
        if (prog[index] == before) return;
        active.putIntArray(q.id(), prog);
        log.put("active", active);
        store(p, log);
        var catalog = QuestCatalog.active();
        Lessons.moved(p);
        if (prog[index] >= t.need()) {
            FriendHelp.step(p, q, t.type());
            int next = current(q, prog);
            if (next < 0) {
                var turnIn = catalog.npcs().get(q.turnIn());
                if (q.turnIn().isBlank() || turnIn == null || selfServed(p, q, q.turnIn()) || endsHere(p, q)) complete(p, q);
                else if (QuestFlow.allowsFieldReport(q)) {
                    if (!log.getBoolean(NO_HINTS))
                        p.displayClientMessage(Component.translatable("quest.arcaneguilds.flow.stage_ready", q.title()), true);
                } else if (QuestFlow.endsInField(catalog, q)) p.displayClientMessage(Component.translatable("quest.arcaneguilds.ends_outside"), true);
                else p.displayClientMessage(Component.literal(q.title() + ": return to the " + turnIn.title() + orBoard(catalog, q)), true);
            } else {
                if (!Lessons.is(q))
                    p.displayClientMessage(com.arcaneguilds.core.KeyText.of(q.title() + ": " + taskText(catalog, q.tasks().get(next))), true);
                check(p, q);
                // The world may already have finished the next step too: then that step has spoken for itself.
                if (Lessons.is(q) && active(p, q.id()) && current(q, progress(p, q.id())) == next) Lessons.prompt(p, q, true);
            }
        } else if (t.need() > 1) {
            p.displayClientMessage(com.arcaneguilds.core.KeyText.of(taskText(catalog, t) + " " + prog[index] + "/" + t.need()), true);
        }
        changed(p);
    }

    /** Returns the saved route for {@code questId} (Milestone C), defaulting to {@code horde} for old saves. */
    public static String route(ServerPlayer p, String questId) {
        return route(log(p), questId);
    }

    static String route(CompoundTag log, String questId) {
        if (log == null || questId == null || !log.contains("routes", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            return QuestFlow.ROUTE_HORDE;
        }
        String r = log.getCompound("routes").getString(questId);
        return QuestFlow.isValidRoute(r) ? r : QuestFlow.ROUTE_HORDE;
    }

    /** True while {@link #reportField} runs on the server thread so distant completion reads as a journal entry. */
    private static boolean reportingInField;

    /**
     * Server-thread action for {@code quest_report}: validates explicit eligibility (plus mandatory server period
     * stamp for daily remote reports), commits once, and refreshes the book.
     */
    public static boolean reportField(ServerPlayer p, String payload) {
        if (p == null || !p.isAlive() || p.isSpectator() || payload == null || payload.isBlank()) return false;
        String questId = payload;
        Long period = null;
        int sep = payload.indexOf('@');
        if (sep >= 0) {
            questId = payload.substring(0, sep);
            try {
                period = Long.parseLong(payload.substring(sep + 1));
            } catch (NumberFormatException e) {
                changed(p);
                return false;
            }
        }
        var catalog = QuestCatalog.active();
        var q = catalog.quest(questId);
        if (q == null || !QuestFlow.canReportNow(catalog, log(p), q)) {
            changed(p);
            return false;
        }
        if (QuestFlow.isDailyReportable(q)) {
            var c = catalog.chapter(q.chapter());
            if (c == null || period == null || period.longValue() != stamp(c)) {
                changed(p);
                return false;
            }
        }
        boolean done;
        reportingInField = true;
        try {
            done = complete(p, q);
        } finally {
            reportingInField = false;
        }
        if (!done) changed(p);
        return done;
    }

    /**
     * Server-thread action for {@code quest_continue}: validates explicit successor link, optional Milestone C
     * route choice ({@code id@horde} or {@code id@seal}), starts & tracks it.
     */
    public static boolean continueField(ServerPlayer p, String payload) {
        if (p == null || !p.isAlive() || p.isSpectator() || payload == null || payload.isBlank()) return false;
        String nextId = payload;
        String chosenRoute = null;
        int sep = payload.indexOf('@');
        if (sep >= 0) {
            nextId = payload.substring(0, sep);
            chosenRoute = payload.substring(sep + 1);
            if (!QuestFlow.isValidRoute(chosenRoute)) {
                changed(p);
                return false;
            }
        }
        var catalog = QuestCatalog.active();
        var q = catalog.quest(nextId);
        if (q == null || !QuestFlow.canStartNow(catalog, log(p), q)) {
            changed(p);
            return false;
        }
        var log = log(p);
        if (QuestFlow.allowsRouteChoice(q)) {
            var routes = log.getCompound("routes");
            routes.putString(nextId, chosenRoute == null ? QuestFlow.ROUTE_HORDE : chosenRoute);
            log.put("routes", routes);
        } else if (chosenRoute != null) {
            changed(p);
            return false;
        }
        log.putString("track", nextId);
        log.remove(LEAD);
        store(p, log);
        boolean started;
        reportingInField = true;
        try {
            started = start(p, q);
        } finally {
            reportingInField = false;
        }
        if (!started) changed(p);
        return started;
    }

    /** Sets the Milestone C route only before scene credit starts (returns false once active progress > 0). */
    public static boolean chooseRoute(ServerPlayer p, String questId, String chosenRoute) {
        if (p == null || !p.isAlive() || p.isSpectator() || !QuestFlow.STAGE_3.equals(questId) || !QuestFlow.isValidRoute(chosenRoute)) {
            return false;
        }
        var log = log(p);
        if (log.getCompound("active").contains(questId)) {
            int[] prog = log.getCompound("active").getIntArray(questId);
            if (prog.length > 1 && prog[1] > 0) return false;
        }
        var routes = log.getCompound("routes");
        routes.putString(questId, chosenRoute);
        log.put("routes", routes);
        store(p, log);
        changed(p);
        return true;
    }

    /** Whether a quest ends right here: out in the world, and once a private battle is left behind. */
    private static boolean endsHere(ServerPlayer p, Quest q) {
        return !StoryBattles.contains(p) && QuestFlow.endsInField(QuestCatalog.active(), q);
    }

    /** What a person has to say about a quest: to your face, or by Lacrima call where they stand somewhere else. */
    private static void call(ServerPlayer p, QuestCatalog.Npc npc, String line) {
        var at = QuestPlaces.near(p, QuestPlaces.NPC + npc.id());
        boolean away = at != null && (at.dimension() != p.level().dimension() || !at.pos().closerThan(p.blockPosition(), 24));
        if (away && line != null && !line.isBlank())
            p.sendSystemMessage(Component.translatable("quest.arcaneguilds.call", npc.title()).withStyle(ChatFormatting.AQUA));
        say(p, npc, line);
    }

    /** The story goes on at once: the same person's next quest begins, and a new person's or a much harder one shows the way. */
    private static void goOn(ServerPlayer p, Quest q, boolean tracked) {
        var catalog = QuestCatalog.active();
        var n = QuestFlow.next(catalog, log(p), q);
        if (n == null) return;
        if (n.giver().equals(q.turnIn()) && !QuestRating.underRated(rating(p), n.rating())) {
            if (start(p, n) && tracked) track(p, n.id());
        } else if (tracked) take(p, n.id());
    }

    /** Turns a finished quest in: takes collected items, pays the rewards. False when an item went missing. */
    public static boolean complete(ServerPlayer p, Quest q) {
        return complete(p, q, false);
    }

    /** Op and test helper: finishes an active quest now, whatever its tasks say, without taking items. */
    public static boolean forceComplete(ServerPlayer p, Quest q) {
        return complete(p, q, true);
    }

    /** Earlier clears of {@code quest}: saves from before the count was kept count a finished quest as one. */
    static int runs(CompoundTag log, String quest) {
        return Math.max(log.getCompound("runs").getInt(quest), everDone(log, quest) ? 1 : 0);
    }

    static boolean complete(ServerPlayer p, Quest q, boolean force) {
        String ownerRoute = route(p, q.id());
        if (!complete(p, q, force, false)) return false;
        // Staff actions and physical deliveries belong to the individual. Never spend a mate's inventory.
        if (force || q.tasks().stream().anyMatch(t -> t.type() == TaskType.COLLECT)) return true;
        for (var m : Party.nearby(p)) {
            if (m == p || m.isSpectator() || !active(m, q.id())) continue;
            if (QuestFlow.STAGE_3.equals(q.id()) && !route(m, q.id()).equals(ownerRoute)) continue;
            // Validate each player's own progress. Do not fan out again or pay bystanders for old clears.
            complete(m, q, false, true);
        }
        return true;
    }

    static boolean complete(ServerPlayer p, Quest q, boolean force, boolean shared) {
        var catalog = QuestCatalog.active();
        var log = log(p);
        var active = log.getCompound("active");
        if (!active.contains(q.id())) return false;
        var required = new java.util.HashMap<String, Integer>();
        int[] prog = active.getIntArray(q.id());
        for (int i = 0; i < q.tasks().size(); i++) {
            Task t = q.tasks().get(i);
            if (force) continue;
            if (t.type() != TaskType.COLLECT) {
                if (i >= prog.length || prog[i] < t.need()) return false;
            } else if (count(p, t.target()) < required.merge(t.target(), t.need(), Integer::sum)) {
                if (i < prog.length) prog[i] = 0;
                active.putIntArray(q.id(), prog);
                log.put("active", active);
                store(p, log);
                p.displayClientMessage(com.arcaneguilds.core.KeyText.of(q.title() + ": " + taskText(catalog, t)), true);
                changed(p);
                return false;
            }
        }
        if (!force) for (Task t : q.tasks()) if (t.type() == TaskType.COLLECT) take(p, t.target(), t.need());
        int runs = runs(log, q.id());
        boolean first = runs == 0;
        log.putInt("finished", finished(log) + 1);
        var counts = log.getCompound("runs");
        counts.putInt(q.id(), runs + 1);
        log.put("runs", counts);
        String chosenRoute = route(log, q.id());
        if (log.contains("routes", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var routes = log.getCompound("routes");
            routes.remove(q.id());
            if (routes.isEmpty()) log.remove("routes");
            else log.put("routes", routes);
        }
        active.remove(q.id());
        log.put("active", active);
        var helpers = FriendHelp.take(log, q.id());
        var c = catalog.chapter(q.chapter());
        Kind kind = c == null ? Kind.SIDE : c.kind();
        boolean repeats = c != null && c.repeats();
        var done = log.getCompound("done");
        done.putLong(q.id(), stamp(c));
        for (var records : List.of(done, counts, log.getCompound("flags")))
            for (String id : List.copyOf(records.getAllKeys())) if (QuestGen.old(id)) records.remove(id);
        log.put("done", done);
        var flags = log.getCompound("flags");
        for (String f : q.reward().flags()) flags.putBoolean(f, true);
        if (!q.reward().title().isBlank()) flags.putBoolean("title:" + q.reward().title(), true);
        log.put("flags", flags);
        boolean tracked = log.getString("track").equals(q.id()) && log.getString(LEAD).isEmpty();
        if (log.getString("track").equals(q.id())) {
            log.putString("track", Trips.nearest(p, log));                     // on to whatever is nearest
        }
        store(p, log);
        var turnIn = catalog.npcs().get(q.turnIn());
        if (reportingInField && !shared) {
            if (q.doneText() != null && !q.doneText().isBlank())
                p.sendSystemMessage(com.arcaneguilds.core.KeyText.of(q.doneText()).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
            if (QuestFlow.STAGE_3.equals(q.id()) && QuestFlow.ROUTE_SEAL.equals(chosenRoute))
                p.sendSystemMessage(Component.translatable("quest.arcaneguilds.flow.drum_seal_done").withStyle(ChatFormatting.ITALIC, ChatFormatting.AQUA));
            var link = QuestFlow.after(q.id());
            if (link != null)
                p.sendSystemMessage(Component.translatable(link.leadKey()).withStyle(ChatFormatting.GOLD));
        } else if (turnIn != null && !shared) {
            call(p, turnIn, q.doneText());
            if (QuestFlow.STAGE_3.equals(q.id()) && QuestFlow.ROUTE_SEAL.equals(chosenRoute))
                p.sendSystemMessage(Component.translatable("quest.arcaneguilds.flow.drum_seal_done").withStyle(ChatFormatting.ITALIC, ChatFormatting.AQUA));
        }
        CursedRequests.lift(p, q.id());
        com.arcaneguilds.pet.MysteryEggs.did(p, com.arcaneguilds.pet.EggRules.Deed.QUEST);
        if (!force) com.arcaneguilds.relic.Relics.search(p, com.arcaneguilds.relic.Relic.STAMP, 1);
        if (!force) MapPiece.search(p, MapPiece.Part.QUEST, 1);
        double catchUp = kind != Kind.STORY && kind != Kind.TUTORIAL
                ? QuestRating.catchUp(rating(p), storyTarget(log, catalog)) : 1;
        // Evan (PR 159): repeatable chapters (job board, dailies, weeklies) pay full XP and Jewel on every new reset
        // stamp (falloff + catch-up still apply); story and side quests keep the halving repeat rule.
        double repeatMult = repeats ? 1.0 : QuestRating.repeatShare(runs);
        double falloff = repeats ? QuestRating.falloff(rating(p), q.rating()) : 1;
        boolean themed = repeats && Seasons.theme().covers(q);        // step 4.14: this week's theme pays more
        long xp = Math.round(QuestRating.xp(catalog, q) * repeatMult * falloff * catchUp
                * (themed ? SeasonRules.THEME_XP : 1) * (kind == Kind.STORY || kind == Kind.TUTORIAL ? 1 : guildXp(p)));
        int jewel = repeats ? (int) (Math.round(q.reward().jewel() * QuestRating.payShare(rating(p), q.rating()) / 500) * 500) : q.reward().jewel();
        if (themed) jewel = Math.max(jewel, (int) Math.min(QuestRating.PAY_MAX, Math.round(jewel * SeasonRules.THEME_JEWEL)));
        int gained = Progression.addXp(p, xp);
        var r = q.reward();
        if (!force && (first || repeats)) FriendHelp.pay(p, q, helpers);
        if (!force && kind != Kind.TUTORIAL && (first || repeats)) com.arcaneguilds.guild.GuildGoals.quest(p);
        if ((first || repeats) && r.jewel() > 0) {
            com.arcaneguilds.curse.Curses.earn(p, jewel, "FairyCraft: quest " + q.title());
        }
        if (first) {
            QuestRewards.award(p, q, kind == Kind.STORY || QuestGen.rare(q.id()) || QuestGen.sRank(q.id()) >= 0);
            for (var it : r.items()) {
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(it.id()));
                give(p, new ItemStack(item, Math.max(1, it.count())));
            }
            for (String s : r.scrolls()) scroll(p, s);
            var magic = PlayerStore.INSTANCE.magic(p);
            var school = MagicKits.active().schools().get(magic.schoolId());
            for (String id : PoolLadder.laddered(school)) {
                if (q.id().equals(MagicKits.def(id).behavior().text("scroll_quest", ""))) scroll(p, id);
            }
            // A magic whose spells sit on items has no fixed scrolls: its quest scroll opens one on an item they own.
            if (school != null && school.itemsOnly() && school.poolMoves().stream().map(MagicKits::def)
                    .anyMatch(m -> m != null && q.id().equals(m.behavior().text("scroll_quest", "")))) scroll(p, "pool");
            for (String bp : r.blueprints())
                com.arcaneguilds.world.edolas.vehicle.EngineeringBench.grantReward(p, bp);
            for (String cos : r.cosmetics())
                com.arcaneguilds.magic.cosmetic.Wardrobe.grant(p, cos);
        }
        var line = Component.literal("Quest complete: ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(q.title()).withStyle(ChatFormatting.YELLOW));
        var paid = new StringBuilder();
        if (gained > 0) paid.append(" +").append(gained).append(" XP");
        if ((first || repeats) && r.jewel() > 0) paid.append(" +").append(com.arcaneguilds.land.Jewels.amount(jewel));
        if (themed) paid.append(" (").append(Seasons.theme().title).append(")");
        if (!first && !repeats) paid.append(" (repeat ").append(runs + 1).append(": ")
                .append(Math.round(QuestRating.repeatShare(runs) * 100)).append("% XP, rewards only come once)");
        else if (catchUp > 1.01) paid.append(" (catch-up ").append(Math.round(catchUp * 100)).append("% XP)");
        if (shared) paid.append(" · with your party");
        if (first && !r.title().isBlank()) paid.append(" · title: ").append(r.title());
        if (!paid.isEmpty()) line.append(Component.literal(paid.toString()).withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(line);
        if (kind != Kind.TUTORIAL) Seasons.add(p, SeasonRules.marksFor(repeats, first, q.size(), falloff, themed));
        int job = DarkJobs.tier(q.id());
        if ((first || repeats) && job < 0) com.arcaneguilds.law.Law.good(p, kind == Kind.STORY ? "Took part in the story of Brightmarch" : "Finished quests", fame(kind, q.id(), q.boss()));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .8f, 1f);
        ModNetwork.sync(p);
        changed(p);
        if (kind == Kind.TUTORIAL) Lessons.finished(p, q, first);
        int mission = CouncilMissions.tier(q.id());
        if (mission >= 0) com.arcaneguilds.law.Council.done(p, mission, !QuestScenes.sloppy(p, q.id()));
        if (job >= 0) com.arcaneguilds.law.Dark.done(p, job, !QuestScenes.sloppy(p, q.id()), first || repeats ? jewel : 0);
        if (!force) goOn(p, q, tracked);
        return true;
    }

    /** Members of a guild with a name learn more from quests. */
    private static double guildXp(ServerPlayer p) {
        var g = com.arcaneguilds.guild.GuildData.get(p.server).of(p.getUUID());
        return g == null ? 1 : 1 + (com.arcaneguilds.law.LawRules.guildRank(g.standing()).xpPercent() + com.arcaneguilds.guild.GuildLevels.xpPercent(g.guildXp)) / 100.0;
    }

    /** What a finished quest does for a mage's name. */
    private static int fame(Kind kind, String id, boolean boss) {
        if (kind == Kind.TUTORIAL) return 0;
        return (QuestGen.sRank(id) >= 0 ? 20 : kind == Kind.STORY ? 10 : QuestGen.rare(id) ? 8 : 4) + (boss ? 3 : 0);
    }

    /** Whether somebody is busy with a fight of their own: quest foes, a town attack, a festival or a world event nearby. */
    public static boolean occupied(ServerPlayer p) {
        if (StoryBattles.contains(p)) return true;
        var level = p.serverLevel();
        for (var town : java.util.Arrays.asList(TownAttack.town(), Festival.town())) if (town != null) {
            var s = TownLife.stand(p.server, town);
            if (s != null && s.near(p.getBlockX(), p.getBlockZ(), p.getBlockX(), p.getBlockZ(), 48)) return true;
        }
        return !level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48), m -> m.isAlive()
                && !PlayerStore.INSTANCE.extra(m).getString(FOE_QUEST).isEmpty() && QuestFoes.mayFight(p, m)).isEmpty();
    }

    /** False if there is no such spell, or no scroll left to roll. "pool" rolls an older school scroll. Fixed-source moves are granted only at their assigned quest or chest. */
    static boolean scroll(ServerPlayer p, String spec) {
        String id = spec;
        if ("pool".equals(spec)) {
            var d = PlayerStore.INSTANCE.magic(p);
            var school = MagicKits.active().schools().get(d.schoolId());
            if (school != null && school.itemsOnly()) {
                var closed = com.arcaneguilds.magic.HolderItems.closed(MagicKits.active(), d).stream()
                        .filter(m -> !p.getInventory().contains(s -> m.id().equals(com.arcaneguilds.magic.item.SpellScrollItem.moveId(s)))).toList();
                if (closed.isEmpty()) {
                    com.arcaneguilds.land.Jewels.pay(p, com.arcaneguilds.magic.HolderItems.SCROLL_WORTH, "Quest reward");
                    p.sendSystemMessage(Component.literal("Every spell on your items is open, so your Spell Scroll was paid out: +"
                            + com.arcaneguilds.land.Jewels.amount(com.arcaneguilds.magic.HolderItems.SCROLL_WORTH)).withStyle(ChatFormatting.GRAY));
                    return true;
                }
                return scroll(p, closed.getFirst().id());
            }
            var legacy = PoolLadder.laddered(school).stream()
                    .filter(move -> !MagicKits.def(move).behavior().flag("step412", false)).toList();
            if (legacy.isEmpty()) return false;
            id = legacy.get(p.getRandom().nextInt(legacy.size()));
        } else if (!spec.contains(":")) id = ArcaneGuilds.MODID + ":" + spec;
        if (MagicKits.def(id) == null) return false;
        give(p, com.arcaneguilds.magic.item.SpellScrollItem.of(
                com.arcaneguilds.core.registry.ModRegistry.SPELL_SCROLL.get(), id, 1));
        return true;
    }

    public static void give(ServerPlayer p, ItemStack stack) {
        com.arcaneguilds.crate.Crates.deliver(p, stack);
    }

    public static int count(ServerPlayer p, String item) {
        Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
        int n = 0;
        for (var s : p.getInventory().items) if (s.is(it)) n += s.getCount();
        return n + com.arcaneguilds.magic.gear.BackpackItem.stored(p, it);
    }

    static void take(ServerPlayer p, String item, int amount) {
        Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
        for (var s : p.getInventory().items) {
            if (amount <= 0) break;
            if (!s.is(it)) continue;
            int n = Math.min(amount, s.getCount());
            s.shrink(n);
            amount -= n;
        }
        if (amount > 0) com.arcaneguilds.magic.gear.BackpackItem.takeStored(p, it, amount);
    }

    // ------------------------------------------------------------------ hooks

    static void onDeath(LivingEntity victim, DamageSource source) {
        if (victim.level().isClientSide) return;
        clearTintTeam(victim);
        var catalog = QuestCatalog.active();
        var tag = PlayerStore.INSTANCE.extra(victim);
        if (tag.contains(StoryBattles.FOE_SLOT)) {
            StoryBattles.onFoeDeath(victim, source);
            return;
        }
        if (tag.contains(FOE_QUEST) && victim.getServer() != null) {
            var owner = victim.getServer().getPlayerList().getPlayer(tag.getUUID(FOE_OWNER));
            var q = catalog.quest(tag.getString(FOE_QUEST));
            if (owner != null && q != null) QuestBridge.onFoeDeath(owner, q, victim);
            if (owner != null && q != null) for (var m : Party.nearby(owner)) {
                if (!active(m, q.id())) continue;
                int at = current(q, progress(m, q.id()));
                if (at < 0) continue;
                var t = q.tasks().get(at);
                if (t.type() == TaskType.DEFEAT || t.type() == TaskType.KILL && ("any".equals(t.target())
                        || t.target().equals(BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString()))) advance(m, q, at, 1);
            }
            return;
        }
        if (!(source.getEntity() instanceof ServerPlayer killer)) return;
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        for (var m : Party.nearby(killer)) forCurrent(m, TaskType.KILL, (q, at, t) -> {
            boolean any = "any".equals(t.target()) && victim instanceof Enemy;
            if (any || t.target().equals(type)) advance(m, q, at, 1);
        });
    }

    /** True when the player has an active quest in {@code chapter} (step 4.11: Edolas story magic). */
    public static boolean activeIn(ServerPlayer p, String chapter) {
        if (!hasActive(p)) return false;
        String prefix = chapter + "/";
        for (String id : log(p).getCompound("active").getAllKeys()) if (id.startsWith(prefix)) return true;
        return false;
    }

    /** A spell of {@code caster} hit something (from {@link Progression#awardSpellHit}). */
    public static void onSpellHit(ServerPlayer caster) {
        if (caster != null) QuestBridge.onSpellHit(caster);           // step 4.11: FTB Quests task
        if (caster == null || !hasActive(caster)) return;
        forCurrent(caster, TaskType.HIT, (q, at, t) -> advance(caster, q, at, 1));
    }

    /**
     * Part 10 magic tutorial: {@code player} used a control or opened a page: one of
     * {@link QuestCatalog#ACTIONS}. Advances a live {@code action} task with that target.
     */
    public static void onAction(ServerPlayer player, String action) {
        if (player == null || action == null || !hasActive(player)) return;
        forCurrent(player, TaskType.ACTION, (q, at, t) -> {
            if (action.equals(t.target()) && !TrainingGrounds.away(player, q)) advance(player, q, at, 1);
        });
    }

    /** Step 4.15: {@code player} was there when a keeper of the Cube fell ({@code king}: the Underworld King). */
    public static void onGateBroken(ServerPlayer player, boolean king) {
        if (!hasActive(player)) return;
        forCurrent(player, TaskType.GATE, (q, at, t) -> {
            if ("king".equals(t.target()) == king) advance(player, q, at, 1);
        });
    }

    /** Step 4.15: {@code player} helped silence a Face. */
    static void onFaceSilenced(ServerPlayer player) {
        if (hasActive(player)) forCurrent(player, TaskType.FACE, (q, at, t) -> advance(player, q, at, 1));
    }

    /** {@code player} completed this UTC week's server-wide hunt (from {@link com.arcaneguilds.core.launch.WeeklyBounty}). */
    public static void onWeeklyBountyDone(ServerPlayer player) {
        if (player == null || !hasActive(player)) return;
        forCurrent(player, TaskType.BOUNTY, (q, at, t) -> advance(player, q, at, t.need()));
    }

    /**
     * Resolves the real crafted output stack on {@code PlayerEvent.CRAFT_ITEM}. Shift-clicks can arrive after
     * {@code moveItemStackTo} drains {@code constructed}; because {@code checkTakeAchievements} runs before the grid
     * consumes ingredients, looking up the matching crafting recipe recovers the exact output count without doubling.
     */
    static ItemStack resolveCrafted(ServerPlayer sp, ItemStack constructed, net.minecraft.world.Container inventory) {
        if (inventory instanceof net.minecraft.world.inventory.CraftingContainer cc) {
            var input = cc.asCraftInput();
            var match = sp.serverLevel().getRecipeManager()
                    .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, sp.serverLevel());
            if (match.isPresent()) {
                ItemStack out = match.get().value().assemble(input, sp.registryAccess());
                if (!out.isEmpty() && (constructed.isEmpty() || constructed.getCount() < out.getCount())) {
                    return out;
                }
            }
        }
        return constructed;
    }

    /** {@code player} crafted {@code stack} in a crafting grid or assembled it at an Engineering Bench / Refinery. */
    public static void onCraft(ServerPlayer player, ItemStack stack) {
        if (player == null || stack == null || stack.isEmpty() || !hasActive(player)) return;
        String craftedId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        int amount = Math.max(1, stack.getCount());
        forCurrent(player, TaskType.CRAFT, (q, at, t) -> {
            var targetRl = ResourceLocation.tryParse(t.target());
            if (targetRl != null && targetRl.toString().equals(craftedId)) advance(player, q, at, amount);
        });
    }

    interface Each {
        void accept(Quest q, int at, Task t);
    }

    static void forCurrent(ServerPlayer p, TaskType type, Each each) {
        var catalog = QuestCatalog.active();
        var active = log(p).getCompound("active");
        for (String id : new ArrayList<>(active.getAllKeys())) {
            var q = catalog.quest(id);
            if (q == null) continue;
            int at = current(q, active.getIntArray(id));
            if (at >= 0 && q.tasks().get(at).type() == type) each.accept(q, at, q.tasks().get(at));
        }
    }

    static boolean hasActive(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        return extra.contains(SAVE) && !extra.getCompound(SAVE).getCompound("active").isEmpty();
    }

    static void tick(MinecraftServer server) {
        tickTintedFoes(server);
        QuestFoeAi.tick(server);
        QuestScenes.tick(server);
        if (server.getTickCount() % 20 != 0) return;
        Lessons.tick(server);
        Rides.tick(server);
        pruneTintTeams(server);
        if (server.getTickCount() % 400 == 0) posted(server, QuestCatalog.refresh(QuestGen.now()));
        if (server.getTickCount() % 80 == 0) tickBossFx(server);
        CursedRequests.forget(server.getPlayerList().getPlayers().stream().map(ServerPlayer::getUUID).collect(java.util.stream.Collectors.toSet()));
        for (var p : server.getPlayerList().getPlayers()) {
            CursedRequests.tick(p, hasActive(p) ? log(p).getCompound("active").getAllKeys() : java.util.Set.of());
            if (!hasActive(p)) continue;
            var catalog = QuestCatalog.active();
            for (String id : new ArrayList<>(log(p).getCompound("active").getAllKeys())) {
                var q = catalog.quest(id);
                if (q != null) check(p, q);
            }
        }
    }

    /** New requests went up: open books and boards show them, and everyone hears of a rare one, guild members from their guild. S-Class mages also hear of their S-rank quest. */
    private static void posted(MinecraftServer server, List<Quest> fresh) {
        if (fresh.isEmpty()) return;
        var guilds = com.arcaneguilds.guild.GuildData.get(server);
        for (var p : server.getPlayerList().getPlayers()) {
            changed(p);
            var guild = guilds.of(p.getUUID());
            var officer = com.arcaneguilds.law.Council.rank(p);
            if (officer != null) for (var q : fresh) if (CouncilMissions.news(q.id(), officer.ordinal(), rating(p))) {
                boolean s = QuestGen.sRank(q.id()) >= 0;
                p.sendSystemMessage(com.arcaneguilds.law.Council.blue("[Magic Council] " + (s ? "An S-rank mission" : QuestGen.rare(q.id()) ? "A rare mission" : "New mission") + ": " + q.title().substring(q.title().indexOf(": ") + 2)
                        + (s ? ". It comes down in " + QuestGen.S_UP + " minutes. /council" : ". /council")));
            }
            for (var q : fresh) if ((QuestGen.rare(q.id()) || QuestGen.sRank(q.id()) >= 0)
                    && (guild != null && guild.dark ? com.arcaneguilds.law.Dark.offered(p, q.id()) : QuestGen.shown(q.id(), rating(p))))
                p.sendSystemMessage(rareNews(q, guild == null ? null : guild.name));
        }
    }

    /** What chat says about a rare request, for a member of {@code guild} or, with null, for somebody without one. */
    static Component rareNews(Quest q, @org.jetbrains.annotations.Nullable String guild) {
        boolean s = QuestGen.sRank(q.id()) >= 0, dark = DarkJobs.tier(q.id()) >= 0;
        return Component.literal("[" + (guild == null ? "Quest Board" : guild) + "] ").withStyle(ChatFormatting.GOLD).append(Component.literal((s ? dark ? "An S-rank dark job" : "An S-rank quest" : dark ? "A rare dark job" : "A rare request") + " just went up"
                + (guild == null ? "" : " on our board") + " (rating " + q.rating() + "): " + q.title() + (s ? ". It comes down in " + QuestGen.S_UP + " minutes." : ". It won't stay for long."))
                .withStyle(s ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.YELLOW));
    }

    /** Gives a request from the board back. Nothing is lost but the progress. */
    public static boolean drop(ServerPlayer p, String quest) {
        var log = log(p);
        var active = log.getCompound("active");
        if (!quest.startsWith(QuestGen.CHAPTER + "/") || !active.contains(quest)) return false;
        active.remove(quest);
        log.put("active", active);
        if (log.contains("routes", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var routes = log.getCompound("routes");
            routes.remove(quest);
            if (routes.isEmpty()) log.remove("routes");
            else log.put("routes", routes);
        }
        if (log.getString("track").equals(quest)) log.putString("track", active.isEmpty() ? "" : active.getAllKeys().iterator().next());
        store(p, log);
        CursedRequests.lift(p, quest);
        changed(p);
        return true;
    }

    /** Whether a mage is right now where a {@code find} step sends them; chests report themselves ({@link #found}). */
    private static boolean at(ServerPlayer p, String what) {
        var level = p.serverLevel();
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD || p.isSpectator()) return false;
        var at = p.blockPosition();
        int colon = what.indexOf(':');
        String rest = what.substring(colon + 1);
        return switch (colon < 0 ? what : what.substring(0, colon)) {
            case "land" -> level.getBiome(at).is(com.arcaneguilds.core.ArcaneGuilds.id(rest));
            case "far" -> Math.sqrt(at.distSqr(level.getSharedSpawnPos().atY(at.getY()))) >= Integer.parseInt(rest);
            case "deep" -> {                                                      // nobody can dig in Fiore, but there is a mine
                var mine = QuestPlaces.near(p, QuestSpots.DEEP);
                yield at.getY() < -20 || mine != null && QuestPlaces.inside(mine, p);
            }
            case "peak" -> at.getY() > 90 && p.onGround() && level.canSeeSky(at);
            case "night" -> level.isNight() && level.canSeeSky(at) && WildMobs.wilds(level, at);
            default -> false;
        };
    }

    /** A mage opened a find of the wilds for the first time: {@code ruin}, {@code dungeon} or {@code treasure}. */
    static void found(ServerPlayer p, String what) {
        forCurrent(p, TaskType.FIND, (q, at, t) -> {
            if (t.target().equals(what)) advance(p, q, at, 1);
        });
    }

    /** Whoever digs for treasure on a request gets the client's map, once. */
    private static void lendMap(ServerPlayer p, Quest q) {
        var log = log(p);
        var flags = log.getCompound("flags");
        if (flags.contains(q.id())) return;
        flags.putBoolean(q.id(), true);
        log.put("flags", flags);
        store(p, log);
        var map = TreasureMap.stack();
        var spot = TreasureMap.pick(p.serverLevel(), p.blockPosition());
        if (spot != null) TreasureMap.mark(map, spot);
        give(p, map);
        p.sendSystemMessage(Component.literal("You get the client's treasure map. Hold it to see the way to the golden light. No digging: the treasure comes up by itself.").withStyle(ChatFormatting.GOLD));
    }

    /** Moves the live task when the world already says it is done, and raises quest foes when they are due. */
    public static void check(ServerPlayer p, Quest q) {
        int[] prog = progress(p, q.id());
        int at = current(q, prog);
        if (at < 0) {
            if (active(p, q.id()) && (q.turnIn().isBlank() || !QuestCatalog.active().npcs().containsKey(q.turnIn())
                    || selfServed(p, q, q.turnIn()) || endsHere(p, q))) complete(p, q);
            return;
        }
        Task t = q.tasks().get(at);
        if (TrainingGrounds.away(p, q) || QuestSpots.away(p, q, at)) return;
        switch (t.type()) {
            case COLLECT -> {
                if (count(p, t.target()) >= t.need()) advance(p, q, at, t.need());
            }
            case RATING -> {
                if (rating(p) >= t.count()) advance(p, q, at, 1);
            }
            case BOUNTY -> {
                if (com.arcaneguilds.core.launch.WeeklyBounty.isDoneThisWeek(p)) advance(p, q, at, t.need());
            }
            case REACH -> {
                var place = QuestPlaces.near(p, t.target());
                if (place == null || QuestPlaces.inside(place, p)) advance(p, q, at, t.need());
            }
            // The tutorial does without people nobody has placed, and its practice target rises here.
            case TALK -> {
                if (selfServed(p, q, t.target())) advance(p, q, at, t.need());
            }
            case HIT -> {
                if (QuestSpots.of(p, q, at) != null) raise(p, q, QuestSpots.foes(q, t), 3);
                else Lessons.target(p, q, t);
            }
            case KILL -> {
                if (QuestSpots.of(p, q, at) != null) raise(p, q, QuestSpots.foes(q, t), Math.min(5, t.need() - (at < prog.length ? prog[at] : 0)));
            }
            case FIND -> {
                if (t.target().equals("treasure")) lendMap(p, q);
                else if (at(p, t.target())) advance(p, q, at, 1);
            }
            case ACTION -> {
                if (Lessons.alreadyDone(p, t)) advance(p, q, at, t.need());
            }
            case SCENE -> QuestScenes.check(p, q, at, t, at < prog.length ? prog[at] : 0);
            case DEFEAT -> raise(p, q, t, t.need() - (at < prog.length ? prog[at] : 0));
            default -> {}
        }
    }

    /** "Your foes are outside" is said once, and again after a minute, not all the time a player is in town. */
    private static final long TELL_OUTSIDE = 1200;
    private static final Map<UUID, Long> toldOutside = new HashMap<>();
    private static final Map<UUID, String> toldAbout = new HashMap<>();

    /** Raises {@code missing} foes for a defeat task unless enough of them are still about. */
    static void raise(ServerPlayer p, Quest q, Task t, int missing) {
        if (missing <= 0) return;
        if (StoryBattles.isInstanced(p, q, t)) {       // Part 1: a warp to a private copy instead of foes out here
            StoryBattles.openWarp(p, t.at());
            return;
        }
        ServerLevel level = p.serverLevel();
        var box = new AABB(p.blockPosition()).inflate(FOE_RANGE);
        var aliveMobs = level.getEntitiesOfClass(Mob.class, box, m -> m.isAlive()
                && q.id().equals(PlayerStore.INSTANCE.extra(m).getString(FOE_QUEST))
                && PlayerStore.INSTANCE.extra(m).hasUUID(FOE_OWNER)
                && p.getUUID().equals(PlayerStore.INSTANCE.extra(m).getUUID(FOE_OWNER)));
        if (!aliveMobs.isEmpty()) {
            for (var m : aliveMobs) {
                String fx = PlayerStore.INSTANCE.extra(m).getString(FOE_FX);
                if (!fx.isBlank()) trackFx(m);
            }
            return;
        }
        BlockPos at = p.blockPosition();
        var ring = TrainingGrounds.stop(p, q);
        var place = ring != null ? ring : QuestPlaces.near(p, t.at());
        if (place == null) {
            var spot = QuestSpots.of(p, q, current(q, progress(p, q.id())));
            if (spot != null) place = spot.place();
        }
        if (place != null) {
            if (place.dimension() != level.dimension() || !place.pos().closerThan(p.blockPosition(), PLACE_WAKE)) return;
            at = place.pos();
        } else if (QuestWorld.calm(level, at) || com.arcaneguilds.land.Land.claimOwner(level, at) != null) {
            // a request taken off a guild's board, or in town: its foes wait until the player is out of there
            long now = level.getGameTime();
            if (now >= toldOutside.getOrDefault(p.getUUID(), 0L) || !q.id().equals(toldAbout.put(p.getUUID(), q.id()))) {
                toldOutside.put(p.getUUID(), now + TELL_OUTSIDE);
                p.displayClientMessage(Component.literal(q.title() + ": your foes are outside. Head out to find them."), true);
            }
            return;
        }
        if (place == null && com.arcaneguilds.world.Ground.building(level, at)) {               // a player on a roof: their foes come to the street below
            var street = com.arcaneguilds.world.Ground.nearest(level, at, 24, 48);
            if (street != null) at = street;
        }
        for (int i = 0; i < missing; i++) {
            var foe = spawnFoe(level, t, q, p.getUUID(), com.arcaneguilds.world.Ground.beside(level, at, 3, p.getRandom()));
            if (foe == null) return;
            var c = QuestCatalog.active().chapter(q.chapter());
            if (c == null || c.kind() != Kind.TUTORIAL) StoryFights.armQuest(foe, foeRating(p, q), t.role(), Party.nearby(p).size());
        }
    }

    /** {@link QuestRating#foes} for the mage a quest's foes are for. */
    static int foeRating(@org.jetbrains.annotations.Nullable ServerPlayer owner, Quest q) {
        return owner == null || q.chapter().isBlank() ? q.rating() : QuestRating.foes(rating(owner), q.rating());
    }

    /** One quest foe: its mob type, scaled to the quest's rating and role, saved as the owner's. */
    public static Mob spawnFoe(ServerLevel level, Task t, Quest q, UUID owner, BlockPos at) {
        var type = EntityType.byString(t.target()).orElse(null);
        if (type == null || !(type.create(level) instanceof Mob mob)) return null;
        BlockPos ground = com.arcaneguilds.world.Ground.settle(level, at);
        mob.moveTo(ground.getX() + .5, ground.getY(), ground.getZ() + .5, level.getRandom().nextFloat() * 360, 0);
        // Never a baby or a chicken rider: a boss must have its full size.
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(ground), MobSpawnType.EVENT,
                mob instanceof Zombie ? new Zombie.ZombieGroupData(false, false) : null);
        if (mob.isBaby()) mob.setBaby(false);
        // Piglins and hoglins would turn into zombies outside the Nether, and lose the quest with them.
        if (mob instanceof AbstractPiglin piglin) piglin.setImmuneToZombification(true);
        if (mob instanceof Hoglin hoglin) hoglin.setImmuneToZombification(true);
        int partySize = 1;
        if (t.role() == QuestCatalog.Role.BOSS) {
            var sp = level.getServer().getPlayerList().getPlayer(owner);
            if (sp != null) partySize = Math.max(1, Party.nearby(sp).size());
        }
        if (mob instanceof StoryMage sm) sm.setLook(t.look(), t.extra());
        if (mob instanceof StoryBeast sb) sb.setLook(t.look());
        scale(mob, foeRating(level.getServer().getPlayerList().getPlayer(owner), q), t.role(), partySize);
        if (t.scale() > 0 && t.scale() != 1.0) {
            var size = mob.getAttribute(Attributes.SCALE);
            if (size != null) size.setBaseValue(Math.clamp(t.scale(), 0.25, 4.0));
        }
        if (t.tint() >= 0) applyTint(level, mob, t.tint());
        if (!t.name().isBlank()) {
            mob.setCustomName(Component.literal(t.name()).withStyle(s -> t.tint() >= 0 ? s.withColor(t.tint())
                    : s.withColor(t.role() == QuestCatalog.Role.BOSS
                    ? ChatFormatting.RED : t.role() == QuestCatalog.Role.MINIBOSS ? ChatFormatting.GOLD : ChatFormatting.WHITE)));
            mob.setCustomNameVisible(true);
        }
        mob.setPersistenceRequired();
        var extra = PlayerStore.INSTANCE.extra(mob);
        extra.putString(FOE_QUEST, q.id());
        extra.putUUID(FOE_OWNER, owner);
        if (t.tint() >= 0) extra.putInt(FOE_TINT, t.tint());
        if (!t.fx().isBlank()) {
            extra.putString(FOE_FX, t.fx());
            trackFx(mob);
        }
        level.addFreshEntity(mob);
        // A neutral mob (zombified piglin, spider by day) comes for the quest's owner instead of standing about.
        var foeOf = level.getServer().getPlayerList().getPlayer(owner);
        if (foeOf != null && foeOf.level() == level && !foeOf.isCreative() && !foeOf.isSpectator()) {
            if (mob instanceof NeutralMob neutral) {
                neutral.setPersistentAngerTarget(owner);
                neutral.startPersistentAngerTimer();
            }
            mob.setTarget(foeOf);
        }
        QuestFoeAi.track(mob, t.role(), t.style());  // Part 5 + Part 2A: side-steps, keeps distance, themed specials
        return mob;
    }

    static void applyTint(ServerLevel level, Mob mob, int rgb) {
        mob.setGlowingTag(true);
        var fmt = nearestColor(rgb);
        String teamName = TINT_PREFIX + fmt.getName();
        var board = level.getServer().getScoreboard();
        var team = board.getPlayerTeam(teamName);
        if (team == null) {
            team = board.addPlayerTeam(teamName);
            team.setColor(fmt);
        }
        String entry = mob.getStringUUID();
        if (board.getPlayersTeam(entry) != team) board.addPlayerToTeam(entry, team);
        trackTint(mob, entry, teamName);
    }

    private static void trackTint(Mob mob, String uuid, String team) {
        for (var ref : TINTED_FOES) if (ref.mob().get() == mob) return;
        TINTED_FOES.add(new TintedFoe(new java.lang.ref.WeakReference<>(mob), uuid, team));
    }

    static void clearTintTeam(LivingEntity entity) {
        var server = entity.getServer();
        if (server == null) return;
        var board = server.getScoreboard();
        String entry = entity.getStringUUID();
        var team = board.getPlayersTeam(entry);
        if (team != null) removeFromTintTeam(board, entry, team);
        TINTED_FOES.removeIf(t -> t.uuid().equals(entry));
    }

    private static void removeFromTintTeam(ServerScoreboard board, String entry, PlayerTeam team) {
        if (board == null || entry == null || team == null || !team.getName().startsWith(TINT_PREFIX)) return;
        if (board.getPlayersTeam(entry) == team) board.removePlayerFromTeam(entry, team);
        if (team.getPlayers().isEmpty()) board.removePlayerTeam(team);
    }

    private static void tickTintedFoes(MinecraftServer server) {
        if (TINTED_FOES.isEmpty()) return;
        var board = server.getScoreboard();
        var it = TINTED_FOES.iterator();
        while (it.hasNext()) {
            var ref = it.next();
            var mob = ref.mob().get();
            if (mob == null || !mob.isAlive() || mob.isRemoved()) {
                removeFromTintTeam(board, ref.uuid(), board.getPlayerTeam(ref.team()));
                it.remove();
            }
        }
    }

    private static void pruneTintTeams(MinecraftServer server) {
        var board = server.getScoreboard();
        for (var team : new ArrayList<>(board.getPlayerTeams())) {
            if (!team.getName().startsWith(TINT_PREFIX)) continue;
            for (String member : new ArrayList<>(team.getPlayers())) {
                if (!isEntityAliveAnywhere(server, member)) removeFromTintTeam(board, member, team);
            }
            if (team.getPlayers().isEmpty()) board.removePlayerTeam(team);
        }
    }

    private static boolean isEntityAliveAnywhere(MinecraftServer server, String member) {
        UUID uuid;
        try {
            uuid = UUID.fromString(member);
        } catch (IllegalArgumentException ignored) {
            return false;
        }
        for (ServerLevel lvl : server.getAllLevels()) {
            var entity = lvl.getEntity(uuid);
            if (entity != null && entity.isAlive() && !entity.isRemoved()) return true;
        }
        return false;
    }

    static ChatFormatting nearestColor(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        ChatFormatting best = ChatFormatting.WHITE;
        int bestDist = Integer.MAX_VALUE;
        for (ChatFormatting cf : ChatFormatting.values()) {
            Integer c = cf.getColor();
            if (c == null) continue;
            int dr = r - ((c >> 16) & 0xFF), dg = g - ((c >> 8) & 0xFF), db = b - (c & 0xFF);
            int dist = dr * dr + dg * dg + db * db;
            if (dist < bestDist) {
                bestDist = dist;
                best = cf;
            }
        }
        return best;
    }

    static void trackFx(Mob mob) {
        for (var ref : FX_FOES) if (ref.get() == mob) return;
        FX_FOES.add(new java.lang.ref.WeakReference<>(mob));
    }

    /** Visual-only boss effects (never changes terrain or deals lightning/fire damage). */
    static void tickBossFx(MinecraftServer server) {
        var it = FX_FOES.iterator();
        while (it.hasNext()) {
            var mob = it.next().get();
            if (mob == null || !mob.isAlive() || mob.isRemoved()) {
                it.remove();
                continue;
            }
            if (!(mob.level() instanceof ServerLevel level)) continue;
            if ("lightning".equals(PlayerStore.INSTANCE.extra(mob).getString(FOE_FX))) {
                var bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.setVisualOnly(true);
                    double ox = (level.getRandom().nextDouble() - 0.5) * 4.0;
                    double oz = (level.getRandom().nextDouble() - 0.5) * 4.0;
                    bolt.moveTo(mob.getX() + ox, mob.getY(), mob.getZ() + oz);
                    level.addFreshEntity(bolt);
                }
            }
        }
    }

    /** Scales a foe's health and melee damage to a mage of {@code rating} (plus 10% for mini-bosses, 15% for bosses). */
    public static void scale(Mob mob, int rating, QuestCatalog.Role role) {
        scale(mob, rating, role, 1);
    }

    /** Scales a quest foe; bosses also scale health with party size (1x, 1.7x, 2.3x, 2.8x for 1 to 4 players). */
    public static void scale(Mob mob, int rating, QuestCatalog.Role role, int partySize) {
        var hp = mob.getAttribute(Attributes.MAX_HEALTH);
        double partyMult = role == QuestCatalog.Role.BOSS
                ? com.arcaneguilds.magic.balance.FairFights.partyHealthMult(partySize) : 1.0;
        if (hp != null) hp.setBaseValue(Math.max(role.leastHealth, hp.getBaseValue()) * QuestRating.health(rating, role) * partyMult);
        var dmg = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) dmg.setBaseValue(dmg.getBaseValue() * QuestRating.damage(rating, role));
        mob.setHealth(mob.getMaxHealth());
    }

    // ------------------------------------------------------------------ text and the client

    /** A gathering task also says where the item comes from (launch audit A-12). */
    static String taskLine(QuestCatalog catalog, Task t) {
        String text = taskText(catalog, t);
        if (t.type() != TaskType.COLLECT) return text;
        String key = "quest.arcaneguilds.where." + ResourceLocation.parse(t.target()).getPath();
        return net.minecraft.locale.Language.getInstance().has(key) ? text + " (" + Component.translatable(key).getString() + ")" : text;
    }

    public static String taskText(QuestCatalog catalog, Task t) {
        if (!t.text().isBlank()) return t.text();
        return switch (t.type()) {
            case TALK -> {
                var npc = catalog.npcs().get(t.target());
                yield "Talk to the " + (npc == null ? t.target() : npc.title());
            }
            case KILL -> "any".equals(t.target()) ? "Defeat " + t.need() + " monsters"
                    : "Defeat " + t.need() + " " + entityName(t.target());
            case DEFEAT -> "Defeat " + (t.name().isBlank() ? (t.need() > 1 ? t.need() + " " : "") + entityName(t.target()) : t.name());
            case COLLECT -> "Bring " + t.need() + " " + BuiltInRegistries.ITEM.get(ResourceLocation.parse(t.target()))
                    .getDescription().getString();
            case CRAFT -> "Craft " + t.need() + " " + BuiltInRegistries.ITEM.get(ResourceLocation.parse(t.target()))
                    .getDescription().getString();
            case FIND, SCENE -> "Find " + t.target();
            case REACH -> "Go to " + t.target().replace('_', ' ');
            case HIT -> "Land " + t.need() + " spells";
            case ACTION -> switch (t.target()) {
                case "dodge" -> "Dodge " + t.need() + (t.need() == 1 ? " time" : " times");
                case "charge_mana" -> "Charge your Mana (hold {key:charge_mana_hold})";
                case "pick_spell" -> "Pick another spell (hold {key:sneak} and scroll)";
                case "cast_spell" -> "Cast a spell ({key:cast})";
                case "quest_book" -> "Open the Quest Book ({key:ledger}, Quests tab)";
                case "guide" -> "Open the Guidebook ({key:ledger}, Guide tab)";
                case "wear_armour" -> "Put on a piece of armour ({key:ledger}, Armour tab)";
                default -> t.target().replace('_', ' ');
            };
            case RATING -> "Reach power rating " + t.count();
            case GATE -> "king".equals(t.target()) ? "Defeat the Underworld King in the Cube"
                    : t.need() == 1 ? "Break a gate of the Cube" : "Break " + t.need() + " gates of the Cube";
            case FACE -> t.need() == 1 ? "Silence a Face" : "Silence " + t.need() + " Faces";
            case BOUNTY -> {
                var hunt = com.arcaneguilds.core.launch.WeeklyBounty.current();
                yield "Finish this week's bounty (" + hunt.count() + " " + hunt.name() + ")";
            }
        };
    }

    static String entityName(String id) {
        return EntityType.byString(id).map(e -> e.getDescription().getString()).orElse(id);
    }

    /** Something changed: refresh the HUD line and, if the book is open, the book. */
    static void changed(ServerPlayer p) {
        ModNetwork.sync(p);
        sendBook(p);
    }

    /** The HUD's tracked quest line, in the state sync. */
    public static void writeHud(ServerPlayer p, CompoundTag t) {
        var log = log(p);
        String id = log.getString("track");
        var catalog = QuestCatalog.active();
        t.putBoolean("quest_hidden", log.getBoolean(NO_HINTS));
        t.putBoolean("quest_arrow_hidden", log.getBoolean(NO_ARROW));
        if (!log.getBoolean(NO_HINTS)) t.put("quest_marks", marks(catalog, log));
        else t.remove("quest_marks");
        t.put("story_warps", StoryBattles.warpMarks(p));               // Part 1: private story battle & rematch warps
        WorldEvents.writeHud(p, t);                                       // step 4.11: world event panel
        TownLife.writeHud(p, t);
        FaceCountdown.writeHud(p, t);                                  // step 4.15: takes its place while a Face stands
        var q = catalog.quest(id);
        if (lead(log, catalog) != null || q == null || !log.getCompound("active").contains(id)) {
            writeNext(p, log, t);
            return;
        }
        int[] prog = log.getCompound("active").getIntArray(id);
        int at = current(q, prog);
        var hud = new CompoundTag();
        hud.putString("title", (QuestGen.cursed(id) ? "Cursed: " : "") + q.title());
        if (q.tasks().size() > 1 && at >= 0) {
            hud.putInt("step", at + 1);
            hud.putInt("steps", q.tasks().size());
        }
        var where = StoryBattles.contains(p) ? null : where(p, q, at);    // inside a battle the foes come by themselves
        boolean walk = TrainingGrounds.away(p, q);
        if (where != null) {           // step 4.11: the HUD arrow and the map pin point here
            hud.putString("tdim", where.dimension().location().toString());
            hud.putInt("tx", where.pos().getX());
            hud.putInt("ty", where.pos().getY());
            hud.putInt("tz", where.pos().getZ());
        }
        if (at < 0) {
            if (QuestFlow.allowsFieldReport(q)) {
                hud.putString("task", Component.translatable("quest.arcaneguilds.flow.hud_ready").getString());
                hud.remove("tdim");
                hud.remove("tx");
                hud.remove("ty");
                hud.remove("tz");
            } else if (QuestFlow.endsInField(catalog, q)) {                  // only inside a private battle: it ends outside
                hud.putString("task", Component.translatable("quest.arcaneguilds.ends_outside").getString());
            } else {
                var turnIn = catalog.npcs().get(q.turnIn());
                hud.putString("task", "Return to the " + (turnIn == null ? q.turnIn() : turnIn.title()) + orBoard(catalog, q));
            }
        } else if (walk) {
            hud.putString("task", TrainingGrounds.walk(q));
        } else {
            Task task = q.tasks().get(at);
            var spot = QuestSpots.of(p, q, at);
            boolean far = QuestSpots.away(p, q, at) && !StoryBattles.contains(p);
            hud.putString("task", (far ? "Go to " + spot.title() + ": " : "") + taskLine(catalog, task) + (StoryBattles.isInstanced(p, q, task) && !StoryBattles.contains(p)
                    ? " (right-click the portal)" : ""));
            if (task.type() == TaskType.ACTION) hud.putString("action", task.target());
            if (task.need() > 1) {
                hud.putInt("have", at < prog.length ? prog[at] : 0);
                hud.putInt("need", task.need());
            }
        }
        t.put("quest", hud);
    }

    /** Saved in the log of a mage who doesn't want to be told what comes next ({@code /guide hints}). */
    private static final String NO_HINTS = "no_hints";
    private static final String NO_ARROW = "no_arrow";

    public static boolean switchArrows(ServerPlayer p) {
        return toggleHint(p, NO_ARROW);
    }

    /** Turns the "what comes next" panel off or on again. True: it is on now. */
    public static boolean switchHints(ServerPlayer p) {
        return toggleHint(p, NO_HINTS);
    }

    private static boolean toggleHint(ServerPlayer p, String key) {
        var log = log(p);
        boolean on = log.getBoolean(key);
        log.putBoolean(key, !on);
        store(p, log);
        changed(p);
        return on;
    }

    /**
     * With no quest on the go, the same panel says where the next one waits: the Training Grounds first, then whoever
     * gives the next story quest, with the arrow to them. Chat lines fade; a new mage has to be able to look it up.
     */
    private static void writeNext(ServerPlayer p, CompoundTag log, CompoundTag t) {
        var d = PlayerStore.INSTANCE.magic(p);
        var lead = lead(log, QuestCatalog.active());
        if (!d.hasChosen() || lead == null && (log.getBoolean(NO_HINTS) || !log.getCompound("active").isEmpty())) return;
        var next = new CompoundTag();
        if (lead == null && d.prestige() == 0 && d.level() < com.arcaneguilds.core.launch.Welcome.TUTORIAL_LEVEL && nextLesson(p) != null) {
            if (!TrainingGrounds.stands(p.server) || TrainingGrounds.on(p)) return;
            next.putString("title", "Learn your magic");
            next.putString("task", "Type /warp training");
            next.putBoolean("training", true);
        } else {
            var q = lead != null ? lead : nextStory(p);
            if (q == null) return;
            String giver = QuestCatalog.active().npcs().get(q.giver()).title();
            next.putString("title", q.title());
            next.putString("task", "Talk to the " + giver + whereabouts(p, q.giver()));
            var at = QuestPlaces.near(p, QuestPlaces.NPC + q.giver());
            if (at != null) {
                next.putString("tdim", at.dimension().location().toString());
                next.putInt("tx", at.pos().getX());
                next.putInt("ty", at.pos().getY());
                next.putInt("tz", at.pos().getZ());
            }
        }
        t.put("quest_next", next);
    }

    public static boolean isQuestFoe(LivingEntity e) {
        return e != null && PlayerStore.INSTANCE.extra(e).contains(FOE_QUEST);
    }

    /** The tracked quest's live step as "quest#step" ("quest#-1": hand it in, "quest#-2": fetch it from its giver), or null when none is tracked. */
    static String trackedStep(ServerPlayer p) {
        var log = log(p);
        var lead = lead(log, QuestCatalog.active());
        if (lead == null && log.getCompound("active").isEmpty()) lead = nextStory(p);
        if (lead != null) return lead.id() + "#" + TO_GIVER;
        String id = log.getString("track");
        var q = QuestCatalog.active().quest(id);
        return q == null || !log.getCompound("active").contains(id) ? null : id + "#" + current(q, log.getCompound("active").getIntArray(id));
    }

    /** The name of the spot that step happens at ("npc:" and a person, or a place), or null. */
    static String trackedSpot(ServerPlayer p) {
        String step = trackedStep(p);
        if (step == null) return null;
        int cut = step.lastIndexOf('#');
        var q = QuestCatalog.active().quest(step.substring(0, cut));
        int at = Integer.parseInt(step.substring(cut + 1));
        return at == -1 ? handIn(p, q) : targetPlace(q, at);
    }

    /** Who finished work goes to: the person who asked for it, or a request board's clerk where one stands closer. */
    private static String handIn(ServerPlayer p, Quest q) {
        String person = targetPlace(q, -1);
        if (person.isEmpty() || !GuildBoard.takesBack(QuestCatalog.active(), q)) return person;
        var to = QuestPlaces.near(p, person);
        var clerk = QuestPlaces.near(p, QuestPlaces.NPC + QuestGen.CLERK);
        var here = p.level().dimension();
        if (clerk == null || clerk.dimension() != here) return person;
        boolean closer = to == null || to.dimension() != here || clerk.pos().distSqr(p.blockPosition()) < to.pos().distSqr(p.blockPosition());
        return closer ? QuestPlaces.NPC + QuestGen.CLERK : person;
    }

    private static String orBoard(QuestCatalog catalog, Quest q) {
        return GuildBoard.takesBack(catalog, q) && !q.turnIn().equals(QuestGen.CLERK) ? " or any request board" : "";
    }

    /** What the spot is called that a step without a place of its own leads to, or "". */
    static String trackedField(ServerPlayer p) {
        String step = trackedStep(p);
        if (step == null) return "";
        int cut = step.lastIndexOf('#');
        var spot = QuestSpots.of(p, QuestCatalog.active().quest(step.substring(0, cut)), Integer.parseInt(step.substring(cut + 1)));
        return spot == null ? "" : spot.title();
    }

    /**
     * Where the tracked quest's live step happens, in whatever world that is, or null. For a step in the Spirit World this
     * is the spot inside, so {@code /drive} can open the gate at once; the arrow leads to the Gate of Keys ({@link #where}).
     */
    static QuestPlaces.Place trackedPlace(ServerPlayer p) {
        String step = trackedStep(p);
        if (step == null) return null;
        int cut = step.lastIndexOf('#');
        return spotOf(p, QuestCatalog.active().quest(step.substring(0, cut)), Integer.parseInt(step.substring(cut + 1)));
    }

    /** Tracked quest destination in the player's current dimension, or null. */
    public static BlockPos trackedTargetPos(ServerPlayer p) {
        var log = log(p);
        String id = log.getString("track");
        var catalog = QuestCatalog.active();
        var q = catalog.quest(id);
        if (q == null || !log.getCompound("active").contains(id)) return null;
        int at = current(q, log.getCompound("active").getIntArray(id));
        var where = where(p, q, at);
        if (where == null || !p.level().dimension().equals(where.dimension())) return null;
        return where.pos();
    }

    /** Where the next step happens, null when that is anywhere: a lesson's stop, the nearest of a person, or a place. */
    static QuestPlaces.Place where(ServerPlayer p, Quest q, int at) {
        var place = spotOf(p, q, at);                                                // a step in the Spirit World: first to the gate that leads there
        var gate = place == null ? null : com.arcaneguilds.world.spirit.SpiritEntrance.towards(p, place.dimension());
        return gate == null ? place : new QuestPlaces.Place(net.minecraft.world.level.Level.OVERWORLD, gate, 3);
    }

    private static QuestPlaces.Place spotOf(ServerPlayer p, Quest q, int at) {
        if (at < 0 && QuestFlow.allowsFieldReport(q)) return null;
        var stop = at >= 0 && q.tasks().get(at).type() != TaskType.TALK ? TrainingGrounds.stop(p, q) : null;
        if (stop != null) return stop;
        if (at >= 0 && q.tasks().get(at).type() == TaskType.SCENE) {
            var goal = QuestScenes.goal(p, q, at);
            var spot = goal != null ? null : QuestSpots.of(p, q, at);
            return spot == null || goal != null || QuestSpots.there(p, spot) ? goal : spot.place();
        }
        var place = QuestPlaces.near(p, at == -1 ? handIn(p, q) : targetPlace(q, at));
        var spot = place != null ? null : QuestSpots.of(p, q, at);
        return spot != null ? spot.place() : place;
    }

    /** Step 4.11: the place the tracked quest's next step happens at ("" when it can happen anywhere). */
    static String targetPlace(Quest q, int at) {
        if (at == TO_GIVER) return QuestPlaces.NPC + q.giver();
        if (at < 0) return QuestFlow.allowsFieldReport(q) ? "" : QuestPlaces.NPC + q.turnIn();
        Task t = q.tasks().get(at);
        return switch (t.type()) {
            case TALK -> QuestPlaces.NPC + t.target();
            case REACH -> t.target();
            case FIND -> t.target().startsWith("land:") ? t.target() : "";
            case DEFEAT, KILL -> t.at() == null ? "" : t.at();
            default -> "";
        };
    }

    /**
     * Step 4.11: the marks over quest givers for this player: 2 ("?") where a step or a turn-in waits, 1 ("!") where
     * a new quest is offered. Hidden givers are never marked.
     */
    static CompoundTag marks(QuestCatalog catalog, CompoundTag log) {
        var out = new CompoundTag();
        for (String id : log.getCompound("active").getAllKeys()) {
            var q = catalog.quest(id);
            if (q == null) continue;
            int at = current(q, log.getCompound("active").getIntArray(id));
            if (at < 0) {
                out.putInt(q.turnIn(), 2);
                if (GuildBoard.takesBack(catalog, q)) out.putInt(QuestGen.CLERK, 2);
            }
            else if (q.tasks().get(at).type() == TaskType.TALK) out.putInt(q.tasks().get(at).target(), 2);
        }
        for (var c : catalog.ordered()) {
            if (!chapterOpen(log, catalog, c)) continue;
            for (var q : catalog.quests(c)) {
                if (out.contains(q.giver()) || !available(log, catalog, q)) continue;
                var npc = catalog.npcs().get(q.giver());
                if (npc != null && !npc.hidden()) out.putInt(q.giver(), 1);
            }
        }
        for (var npc : catalog.npcs().values()) {                               // the guides, while their story has something to do
            var c = catalog.chapter(npc.arc());
            if (c != null && catalog.quests(c).stream().anyMatch(q -> available(log, catalog, q))) out.putInt(npc.id(), 1);
        }
        return out;
    }

    /** Picks the quest the HUD follows. */
    public static void track(ServerPlayer p, String quest) {
        var log = log(p);
        if (!log.getCompound("active").contains(quest)) return;
        log.putString("track", quest);
        log.remove(LEAD);
        store(p, log);
        changed(p);
    }

    /**
     * The Quest Book: every chapter the player can see, with its quests as nodes. Locked story chapters show only
     * their title, so the road ahead is visible without spoiling it.
     */
    public static CompoundTag book(ServerPlayer p) {
        var out = plainBook(p);
        Trips.add(p, log(p), out);
        return out;
    }

    /** What a step's place is called, or "". */
    static String placeName(ServerPlayer p, Quest q, int at) {
        String name = Rides.name(p.server, at == -1 ? handIn(p, q) : targetPlace(q, at));
        var spot = name.isEmpty() ? QuestSpots.of(p, q, at) : null;
        return spot == null ? name : spot.title();
    }

    /** The book without its trips. */
    static CompoundTag plainBook(ServerPlayer p) {
        int rating = rating(p);
        boolean dark = com.arcaneguilds.law.Dark.member(p);                     // villains see their own jobs, not other people's requests
        return book(QuestCatalog.active(), log(p), rating, BossRematches.bestMap(p),
                id -> dark && id.startsWith(QuestGen.CHAPTER + "/") ? com.arcaneguilds.law.Dark.offered(p, id) : QuestGen.shown(id, rating));
    }

    /** The book for a saved log; the look bench builds one from a sample log. */
    public static CompoundTag book(QuestCatalog catalog, CompoundTag log, int rating) {
        return book(catalog, log, rating, new CompoundTag());
    }

    public static CompoundTag book(QuestCatalog catalog, CompoundTag log, int rating, CompoundTag rematchBest) {
        return book(catalog, log, rating, rematchBest, id -> QuestGen.shown(id, rating));
    }

    /** How many requests somebody's Quest Book holds at once. */
    private static final int REQUESTS = 5;

    /** The requests that suit a mage best, so nobody has to choose out of forty (Evan, Dec 26 2026). */
    static java.util.Set<Quest> few(List<Quest> all, int rating, int most) {
        return all.stream().sorted(java.util.Comparator.comparingInt(q -> q.rating() > rating ? 2 * (q.rating() - rating) : rating - q.rating()))
                .limit(most).collect(java.util.stream.Collectors.toSet());
    }

    /** The side stories a mage is told of: those they began, and a few new ones they are strong enough for, more as they grow. */
    static java.util.Set<String> sides(QuestCatalog catalog, CompoundTag log, int rating) {
        var out = new java.util.HashSet<String>();
        int fresh = rating < 10 ? 1 : 2 + rating / 25;
        for (var c : catalog.ordered().stream().filter(c -> c.kind() == Kind.SIDE).sorted(java.util.Comparator.comparingInt(QuestCatalog.Chapter::rating)).toList()) {
            boolean known = c.questIds().stream().anyMatch(q -> everDone(log, q) || log.getCompound("active").contains(q) || log.getString(LEAD).equals(q));
            if (known || c.id().equals("job_board")) out.add(c.id());
            else if (chapterOpen(log, catalog, c) && c.rating() <= rating + 10 && fresh-- > 0 && c.questIds().stream().map(catalog::quest).noneMatch(q -> q == null
                    || catalog.npcs().containsKey(q.giver()) && catalog.npcs().get(q.giver()).hidden())) out.add(c.id());
        }
        return out;
    }

    /** {@code shown}: which quests of the open chapters this mage gets to see. */
    private static CompoundTag book(QuestCatalog catalog, CompoundTag log, int rating, CompoundTag rematchBest, java.util.function.Predicate<String> shown) {
        var out = new CompoundTag();
        out.putString("phase", "quest_book");
        out.putInt("rating", rating);
        out.putString("track", log.getString("track"));
        var chapters = new ListTag();
        boolean teaser = false;
        var sides = sides(catalog, log, rating);
        for (var c : catalog.ordered()) {
            boolean open = chapterOpen(log, catalog, c);
            if (!open && (c.kind() != Kind.STORY || teaser) || c.kind() == Kind.SIDE && !sides.contains(c.id())) continue;
            var ct = new CompoundTag();
            ct.putString("id", c.id());
            ct.putString("title", c.title());
            ct.putString("kind", c.kind().name().toLowerCase(java.util.Locale.ROOT));
            ct.putInt("rating", c.rating());
            ct.putBoolean("open", open);
            if (!open) {
                teaser = true;
                chapters.add(ct);
                continue;
            }
            ct.putString("summary", c.summary());
            var nodes = new ListTag();
            var few = few(catalog.quests(c, log).stream().filter(q -> shown.test(q.id()) && available(log, catalog, q) && (c.repeats() || c.id().equals("job_board"))).toList(), rating, REQUESTS);
            int ahead = 0;
            for (var q : catalog.quests(c, log)) {
                boolean active = log.getCompound("active").contains(q.id());
                if (!active && !shown.test(q.id())) continue;
                boolean free = available(log, catalog, q), done = isDone(log, catalog, q);
                if (free && (c.repeats() || c.id().equals("job_board")) && !few.contains(q)) continue;
                if (!active && !free && !done && ahead++ > 0) continue;        // the next one is hinted at, not the whole road
                nodes.add(node(catalog, log, q, rematchBest));
            }
            if (nodes.isEmpty()) continue;
            ct.put("nodes", nodes);
            chapters.add(ct);
        }
        out.put("chapters", chapters);
        return out;
    }

    static CompoundTag node(QuestCatalog catalog, CompoundTag log, Quest q) {
        return node(catalog, log, q, new CompoundTag());
    }

    static CompoundTag node(QuestCatalog catalog, CompoundTag log, Quest q, CompoundTag rematchBest) {
        var n = new CompoundTag();
        n.putString("id", q.id());
        n.putString("title", q.title());
        n.putString("summary", q.summary());
        n.putInt("x", q.x());
        n.putInt("y", q.y());
        n.putInt("rating", q.rating());
        n.putBoolean("boss", q.boss());
        boolean active = log.getCompound("active").contains(q.id());
        int state = isDone(log, catalog, q) ? 3 : active ? 2 : available(log, catalog, q) ? 1 : 0;
        n.putInt("state", state);
        var giver = catalog.npcs().get(q.giver());
        n.putString("giver", giver == null ? "" : giver.title());
        var req = new ListTag();
        for (String r : q.requires()) req.add(StringTag.valueOf(r));
        n.put("requires", req);
        var tasks = new ListTag();
        int[] prog = active ? log.getCompound("active").getIntArray(q.id()) : new int[0];
        String activeRoute = route(log, q.id());
        for (int i = 0; i < q.tasks().size(); i++) {
            var t = q.tasks().get(i);
            var tt = new CompoundTag();
            String taskLabel = (QuestFlow.STAGE_3.equals(q.id()) && i == 1 && QuestFlow.ROUTE_SEAL.equals(activeRoute))
                    ? Component.translatable("quest.arcaneguilds.flow.drum_seal_task").getString()
                    : taskLine(catalog, t);
            tt.putString("text", taskLabel);
            tt.putInt("have", state == 3 ? t.need() : i < prog.length ? prog[i] : 0);
            tt.putInt("need", t.need());
            tasks.add(tt);
        }
        n.put("tasks", tasks);
        if (rematchBest != null && rematchBest.contains(q.id())) {
            n.putInt("rematch_best", rematchBest.getInt(q.id()));
        }
        boolean fieldReport = QuestFlow.canReportNow(catalog, log, q);
        boolean fieldStart = QuestFlow.canStartNow(catalog, log, q);
        n.putBoolean("fieldReport", fieldReport);
        n.putBoolean("fieldStart", fieldStart);
        if (fieldReport && QuestFlow.isDailyReportable(q)) {
            var dc = catalog.chapter(q.chapter());
            if (dc != null) n.putLong("reportPeriod", stamp(dc));
        }
        if (fieldStart && QuestFlow.allowsRouteChoice(q)) {
            n.putBoolean("routeChoice", true);
        }
        if (active && QuestFlow.STAGE_3.equals(q.id())) {
            n.putString("route", activeRoute);
        }
        String actionKey = QuestFlow.actionKey(catalog, log, q);
        if (!actionKey.isEmpty()) n.putString("actionKey", actionKey);
        String leadKey = QuestFlow.leadKey(catalog, log, q);
        if (!leadKey.isEmpty()) n.putString("leadKey", leadKey);
        n.putString("reward", rewardText(catalog, q, runs(log, q.id()) > 0));
        return n;
    }

    static String rewardText(QuestCatalog catalog, Quest q) {
        return rewardText(catalog, q, false);
    }

    static String rewardText(QuestCatalog catalog, Quest q, boolean cleared) {
        var r = q.reward();
        var parts = new ArrayList<String>();
        long xp = QuestRating.xp(catalog, q);
        if (xp > 0) parts.add(String.format(java.util.Locale.ROOT, "%,d XP", xp));
        if (r.jewel() > 0) parts.add(com.arcaneguilds.land.Jewels.amount(r.jewel()));
        String base = String.join(", ", parts);
        parts.clear();
        if (r.cache() != null && r.satchel() != null)
            parts.add(Component.translatableWithFallback("quest.arcaneguilds.box.either", "Choose one of %s Armour Cache or %s Magic Item Satchel", r.cache().label, r.satchel().label).getString());
        else if (r.cache() != null) parts.add(r.cache().label + " Armour Cache");
        else if (r.satchel() != null) parts.add(r.satchel().label + " Magic Item Satchel (an item of your magic)");
        for (var it : r.items())
            parts.add(it.count() + " " + BuiltInRegistries.ITEM.get(ResourceLocation.parse(it.id())).getDescription().getString());
        if (!r.scrolls().isEmpty()) parts.add(r.scrolls().size() + (r.scrolls().size() == 1 ? " Spell Scroll" : " Spell Scrolls"));
        for (String bp : r.blueprints()) parts.add(blueprintLabel(bp));
        if (!r.title().isBlank()) parts.add("title " + r.title());
        if (parts.isEmpty()) return base;
        String loot = Component.translatableWithFallback(cleared ? "quest.arcaneguilds.box.earned" : "quest.arcaneguilds.box.first",
                cleared ? "Already earned · %s" : "First clear only · %s",
                String.join(", ", parts)).getString();
        return base.isEmpty() ? loot : base + " · " + loot;
    }

    static String blueprintLabel(String id) {
        String bare = id.startsWith(ArcaneGuilds.MODID + ":") ? id.substring(ArcaneGuilds.MODID.length() + 1) : id;
        var out = new StringBuilder();
        for (String word : bare.split("_")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out + " Blueprint";
    }

    public static void sendBook(ServerPlayer p) {
        ModNetwork.sendEffect(p, book(p));
    }

    /** Op and test helper: forgets one quest, or every quest when {@code quest} is null. */
    public static void reset(ServerPlayer p, String quest) {
        if (quest == null) {
            store(p, new CompoundTag());
        } else {
            var log = log(p);
            for (String part : List.of("active", "done", "runs", "routes")) {
                var c = log.getCompound(part);
                c.remove(quest);
                log.put(part, c);
            }
            if (log.getString("track").equals(quest)) log.putString("track", "");
            store(p, log);
        }
        changed(p);
    }
}
