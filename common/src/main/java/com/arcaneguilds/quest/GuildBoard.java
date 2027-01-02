package com.arcaneguilds.quest;

import com.arcaneguilds.core.launch.WeeklyBounty;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.guild.DefenseRequests;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.MagicRequests;
import com.arcaneguilds.guild.Requests;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.law.Council;
import com.arcaneguilds.law.CouncilRules;
import com.arcaneguilds.law.Dark;
import com.arcaneguilds.law.DarkRules;
import com.arcaneguilds.law.Law;
import com.arcaneguilds.quest.QuestCatalog.Kind;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The requests pinned on a Guild Quest Board (Evan, Dec 24 2026: "so quests (non story) can appear there just like the
 * show"): fresh requests at any hour, the job board, dailies and weeklies, the side quests of people round Fiore, the guild's
 * own daily requests and what other players ask for. Never the story or the tutorial.
 *
 * <p>Every board also takes finished work back, whoever asked for it (Evan, Jan 1 2027), and so do the job board clerks in
 * the towns. Mages without a guild can hand in too. The story and the tutorial still end with their people.</p>
 */
public final class GuildBoard {
    private GuildBoard() {}

    public static final String PHASE = "guild_board";
    /** What a note's paper shows: free to take, taken, ready to hand in, done until it comes back. */
    static final int FREE = 1, TAKEN = 2, READY = 3, DONE = 4;

    // ---- opening it ----

    /** A right-click on a board. */
    public static void open(ServerPlayer p, BlockPos pos) {
        boolean handed = (QuestWorld.atCouncil(p.serverLevel(), pos) || GuildData.get(p.server).of(p.getUUID()) == null) && handIn(p);
        if (QuestWorld.atCouncil(p.serverLevel(), pos)) {                       // the boards in the Council's own hall
            p.serverLevel().playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, .8f, .9f);
            if (Council.member(p)) openCouncil(p);
            else if (!handed) Council.clerk(p);
            return;
        }
        if (GuildData.get(p.server).of(p.getUUID()) == null) {
            if (handed) return;
            p.displayClientMessage(Component.translatable("message.arcaneguilds.board.no_guild"), true);
            return;
        }
        Requests.stand(p, pos);
        p.serverLevel().playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, .8f, .9f);
        send(p, true);
    }

    /** Whether every request board takes this quest back once its work is done. Orders of the Council and of dark guilds are their own business. */
    static boolean takesBack(QuestCatalog catalog, Quest q) {
        return q != null && onBoard(catalog.chapter(q.chapter())) && CouncilMissions.tier(q.id()) < 0 && DarkJobs.tier(q.id()) < 0;
    }

    /** Hands in everything that is finished, for those who can't read the board's page. True when something was. */
    public static boolean handIn(ServerPlayer p) {
        var catalog = QuestCatalog.active();
        boolean any = false;
        for (String id : List.copyOf(Quests.log(p).getCompound("active").getAllKeys())) {
            var q = catalog.quest(id);
            if (takesBack(catalog, q) && Quests.active(p, id) && ready(p, catalog.chapter(q.chapter()), q, Quests.progress(p, id))) any |= finish(p, q);
        }
        return any;
    }

    private static boolean finish(ServerPlayer p, Quest q) {
        int at = Quests.current(q, Quests.progress(p, q.id()));
        if (at >= 0 && report(q.tasks().get(at))) Quests.advance(p, q, at, 1);
        return !Quests.active(p, q.id()) || Quests.complete(p, q);
    }

    private static void send(ServerPlayer p, boolean open) {
        var t = page(p);
        t.putString("phase", PHASE);
        t.putBoolean("open", open);
        ModNetwork.sendEffect(p, t);
    }

    /** Everything on the board as this player sees it. */
    static CompoundTag page(ServerPlayer p) {
        var out = new CompoundTag();
        var guilds = GuildData.get(p.server);
        var guild = guilds.of(p.getUUID());
        out.putString("guild", guild == null ? "" : guild.name);
        out.putInt("rating", Quests.rating(p));
        out.putBoolean("dark", guild != null && guild.dark);
        var notes = new ListTag();
        quests(p, notes);
        if (guild != null && guild.dark) defend(p, notes, "Rivals of the underworld are on their way to rob this very board. Gather up to four guildmates and make them regret it.");
        else if (guild != null) requests(p, guilds, notes);
        PlayerRequests.notes(p, notes);
        out.put("notes", notes);
        return out;
    }

    /** A quest as a paper on a board. */
    private static CompoundTag pinned(QuestCatalog catalog, CompoundTag log, QuestCatalog.Chapter c, Quest q, QuestCatalog.Npc giver, int state) {
        var n = note("quest|" + q.id(), c.id().equals(QuestGen.CHAPTER) ? "contract" : c.repeats() ? "job" : "side", q.title(), q.summary(), state);
        n.putString("client", giver == null ? "" : giver.title());
        int by = q.title().indexOf("'s Request: ");
        if (c.id().equals(QuestGen.CHAPTER) && by > 0) {                 // the card has little room: what it is about first
            n.putString("title", q.title().substring(by + 12));
            n.putString("client", q.title().substring(0, by));
        }
        if (QuestGen.sRank(q.id()) >= 0) {
            n.putBoolean("s_rank", true);
            if (state == FREE) n.putString("text", q.summary() + " It comes down in " + QuestGen.left(QuestGen.now()) + " min.");
        }
        n.putBoolean("cursed", QuestGen.cursed(q.id()));
        n.putInt("rating", q.rating());
        n.putBoolean("boss", q.boss());
        n.putString("reward", Quests.rewardText(catalog, q, Quests.runs(log, q.id()) > 0));
        n.putInt("jewel", q.reward().jewel());
        n.put("tasks", Quests.node(catalog, log, q).getList("tasks", CompoundTag.TAG_COMPOUND));
        return n;
    }

    // ---- the Magic Council's missions ----

    /** An officer looks at the missions of the Magic Council, on the lacrima they carry. */
    public static void openCouncil(ServerPlayer p) {
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .8f, 1.2f);
        sendCouncil(p, true);
    }

    private static void sendCouncil(ServerPlayer p, boolean open) {
        var t = council(p);
        t.putString("phase", PHASE);
        t.putBoolean("open", open);
        ModNetwork.sendEffect(p, t);
    }

    static CompoundTag council(ServerPlayer p) {
        var out = new CompoundTag();
        var rank = Council.rank(p);
        out.putBoolean("council", true);
        out.putString("guild", "Magic Council");
        out.putInt("rating", Quests.rating(p));
        out.putString("rank", Council.standing(p));
        var notes = new ListTag();
        var catalog = QuestCatalog.active();
        var log = Quests.log(p);
        var c = catalog.chapter(QuestGen.CHAPTER);
        var told = new java.util.HashSet<String>();                             // the same story isn't up in two strengths
        if (rank != null && c != null) for (var q : catalog.quests(c, log)) {
            int tier = CouncilMissions.tier(q.id());
            if (tier < 0) continue;
            boolean active = log.getCompound("active").contains(q.id()), done = Quests.isDone(log, catalog, q);
            if (!active && (!CouncilMissions.shown(q.id(), rank.ordinal(), Quests.rating(p)) || !done && !Quests.available(log, catalog, q))) continue;
            if (!told.add(q.title()) && !active) continue;
            var n = pinned(catalog, log, c, q, null, done ? DONE : active ? TAKEN : FREE);
            n.putString("rank", tier == CouncilMissions.SRANK ? "S-Class officer" : CouncilRules.Rank.values()[tier].title);
            n.putString("reward", n.getString("reward") + ", Trust " + CouncilRules.mission(tier, false) + " to " + CouncilRules.mission(tier, true));
            notes.add(n);
        }
        out.put("notes", notes);
        return out;
    }

    /** An officer pressed a mission's button. */
    public static void actCouncil(ServerPlayer p, String key) {
        var rank = Council.rank(p);
        int bar = key.indexOf('|');
        if (rank == null || bar < 0) return;
        String id = key.substring(bar + 1);
        if (key.startsWith("drop|")) Quests.drop(p, id);
        else if (key.startsWith("quest|")) {
            var catalog = QuestCatalog.active();
            var q = catalog.quest(id);
            if (Quests.active(p, id)) Quests.track(p, id);
            else if (q != null && CouncilMissions.shown(id, rank.ordinal(), Quests.rating(p)) && Quests.available(Quests.log(p), catalog, q) && Quests.start(p, q)) Quests.track(p, id);
        }
        sendCouncil(p, false);
    }

    /** Whoever leaves the Council leaves its missions too. */
    public static void dropMissions(ServerPlayer p) {
        for (String id : List.copyOf(Quests.log(p).getCompound("active").getAllKeys())) if (CouncilMissions.tier(id) >= 0) Quests.drop(p, id);
    }

    /** Whoever is no longer in a dark guild leaves its jobs. */
    public static void dropDark(ServerPlayer p) {
        for (String id : List.copyOf(Quests.log(p).getCompound("active").getAllKeys())) if (DarkJobs.tier(id) >= 0) Quests.drop(p, id);
    }

    static boolean onBoard(QuestCatalog.Chapter c) {
        return c != null && c.kind() != Kind.STORY && c.kind() != Kind.TUTORIAL;
    }

    private static void quests(ServerPlayer p, ListTag notes) {
        var catalog = QuestCatalog.active();
        var log = Quests.log(p);
        int rating = Quests.rating(p);
        var friends = friends(p, rating);
        boolean dark = Dark.member(p);
        var told = new java.util.HashSet<String>();                             // the same story isn't up twice, not even in two strengths
        var free = new java.util.ArrayList<Quest>();
        for (var c : catalog.ordered()) {
            if (!onBoard(c) || !Quests.chapterOpen(log, catalog, c)) continue;
            for (var q : catalog.quests(c, log)) {
                var giver = catalog.npcs().get(q.giver());
                boolean active = log.getCompound("active").contains(q.id());
                if (!active && giver != null && giver.hidden()) continue;       // found only by exploring
                if (CouncilMissions.tier(q.id()) >= 0) continue;
                int job = DarkJobs.tier(q.id());
                if (job >= 0 ? !active && !Dark.offered(p, q.id()) : !active && (dark || !QuestGen.shown(q.id(), rating) && !friends.contains(q.id()))) continue;   // nobody asks villains for help
                boolean done = Quests.isDone(log, catalog, q);
                if (done ? !c.repeats() : !active && !Quests.available(log, catalog, q)) continue;
                if (job >= 0 && !told.add(q.title()) && !active) continue;
                if (!done && !active && QuestGen.sRank(q.id()) < 0) free.add(q);
                int state = done ? DONE : !active ? FREE : ready(p, c, q, log.getCompound("active").getIntArray(q.id())) ? READY : TAKEN;
                var n = pinned(catalog, log, c, q, giver, state);
                if (active && !c.repeats() && state != READY) {
                    var to = catalog.npcs().get(q.turnIn());
                    if (to != null) n.putString("to", to.title() + (takesBack(catalog, q) ? ", or any request board" : ""));
                }
                if (job >= 0) {
                    n.putString("kind", "dark");
                    if (job != DarkJobs.REDEMPTION) n.putString("reward", n.getString("reward") + ", Infamy " + DarkRules.infamy(job, false) + " to " + DarkRules.infamy(job, true));
                }
                notes.add(n);
            }
        }
        var few = pick(free, rating);
        for (var q : free) if (!few.contains(q) && !QuestGen.rare(q.id())) notes.removeIf(n -> ((CompoundTag) n).getString("key").equals("quest|" + q.id()));
    }

    /** The papers a mage finds on the board, out of all they could take. */
    static java.util.Set<Quest> pick(List<Quest> free, int rating) {
        var few = new java.util.HashSet<>(Quests.few(free, rating, papers(rating)));
        // on some days the dailies suit a newcomer so well that they would take every place: the closest request always hangs too
        var asked = free.stream().filter(q -> q.chapter().equals(QuestGen.CHAPTER)).toList();
        if (asked.stream().noneMatch(few::contains)) few.addAll(Quests.few(asked, rating, 1));
        return few;
    }

    /** How many papers a mage finds on the board that nobody took yet: few at first, more as they grow. */
    static int papers(int rating) {
        return rating < 10 ? 5 : rating < 30 ? 8 : rating < 60 ? 12 : 16;
    }

    /** S-rank quests of another tier that somebody in the party nearby is on, so a mixed party can take the same one. */
    private static java.util.Set<String> friends(ServerPlayer p, int rating) {
        var out = new java.util.HashSet<String>();
        for (var m : Party.nearby(p)) if (m != p)
            for (String id : Quests.log(m).getCompound("active").getAllKeys())
                if (QuestGen.sRank(id) >= 0 && QuestGen.allowed(id, rating)) out.add(id);
        return out;
    }

    private static CompoundTag note(String key, String kind, String title, String text, int state) {
        var n = new CompoundTag();
        n.putString("key", key);
        n.putString("kind", kind);
        n.putString("title", title);
        n.putString("text", text);
        n.putInt("state", state);
        return n;
    }

    private static void task(CompoundTag note, String text, int have, int need) {
        var t = new CompoundTag();
        t.putString("text", text);
        t.putInt("have", Math.min(have, need));
        t.putInt("need", need);
        var l = new ListTag();
        l.add(t);
        note.put("tasks", l);
    }

    private static void requests(ServerPlayer p, GuildData guilds, ListTag notes) {
        long day = Requests.today(p);
        var id = p.getUUID();
        var jobs = Requests.jobsFor(day);
        for (int i = 0; i < jobs.size(); i++) {
            var job = jobs.get(i);
            String what = job.item().getDescription().getString();
            int have = p.getInventory().countItem(job.item());
            var n = note("request|" + i, "guild", "Supplies: " + what, "The guild's kitchen and workshop are running low. Bring " + job.count() + " " + what + " to the board.",
                    guilds.hasCompleted(id, day, i) ? DONE : have >= job.count() ? READY : TAKEN);
            n.putString("reward", job.emeralds() + " emeralds, " + Jewels.amount(job.jewel()));
            n.putInt("jewel", job.jewel());
            task(n, "Bring " + job.count() + " " + what, have, job.count());
            notes.add(n);
        }
        for (var job : MagicRequests.jobsFor(day)) {
            int have = MagicRequests.progress(p, day, job);
            var n = note("magic|" + job.index(), "guild", job.description(), "Show Brightmarch what your guild's magic can do. This one counts by itself while you fight and train.",
                    guilds.hasCompleted(id, day, MagicRequests.completionSlot(job)) ? DONE : have >= job.goal() ? READY : TAKEN);
            n.putString("reward", Jewels.amount(job.jewel()) + ", " + job.guildXp() + " Guild XP");
            n.putInt("jewel", job.jewel());
            task(n, job.description(), have, job.goal());
            notes.add(n);
        }
        var guild = guilds.of(id);
        if (guild != null) for (var goal : com.arcaneguilds.guild.GuildGoals.lines(guild, id)) {
            var n = note("", "guild", "Weekly goal: " + goal.text(), "The whole guild works on this until Sunday, and it counts by itself. It is set for the " + goal.members() + (goal.members() == 1 ? " member" : " members") + " you had on Monday. Whoever does their part is paid when it is reached. "
                    + com.arcaneguilds.guild.GuildLevels.line(guild) + ".", goal.done() ? DONE : TAKEN);
            n.putString("reward", "Jewel for everyone who helped, " + com.arcaneguilds.guild.GuildGoals.XP + " Guild XP");
            task(n, goal.text(), goal.have(), goal.need());
            notes.add(n);
        }
        defend(p, notes, "Raiders are on their way to this very board. Gather up to four guildmates and hold them off.");
        var n = note("", "guild", "Weekly Bounty", WeeklyBounty.line(p).getString(), WeeklyBounty.isDoneThisWeek(p) ? DONE : TAKEN);
        notes.add(n);
    }

    private static void defend(ServerPlayer p, ListTag notes, String text) {
        if (QuestWorld.calm(p.serverLevel(), p.blockPosition())) return;
        var n = note("defend", "guild", "Defend the Guild Hall", text, DefenseRequests.done(p) ? DONE : FREE);
        n.putString("reward", Jewels.amount(DefenseRequests.REWARD));
        n.putInt("jewel", DefenseRequests.REWARD);
        notes.add(n);
    }

    /** Whether a board would take this quest back right now. */
    private static boolean ready(ServerPlayer p, QuestCatalog.Chapter c, Quest q, int[] progress) {
        if (!c.repeats() && !takesBack(QuestCatalog.active(), q)) return false;
        for (int i = 0; i < q.tasks().size(); i++) {
            var t = q.tasks().get(i);
            if (t.type() == TaskType.COLLECT ? Quests.count(p, t.target()) < t.need()
                    : (i >= progress.length || progress[i] < t.need()) && !(report(t) && i == Quests.current(q, progress))) return false;
        }
        return true;
    }

    /** A step that only asks to come back to the job board. */
    private static boolean report(QuestCatalog.Task t) {
        return t.type() == TaskType.TALK && t.target().equals(QuestGen.CLERK);
    }

    // ---- using it ----

    /** The player pressed a note's button: {@code key} is the note's. */
    public static void act(ServerPlayer p, String key) {
        if (Requests.openBoard(p) == null) {
            p.displayClientMessage(Component.translatable("message.arcaneguilds.board.too_far").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (GuildData.get(p.server).of(p.getUUID()) == null) return;
        int bar = key.indexOf('|');
        String what = bar < 0 ? key : key.substring(0, bar), rest = bar < 0 ? "" : key.substring(bar + 1);
        Component no = null;
        boolean close = false;
        switch (what) {
            case "drop" -> Quests.drop(p, rest);
            case "quest" -> close = quest(p, rest);
            case "request" -> no = Requests.turnIn(p, number(rest));
            case "magic" -> no = MagicRequests.turnIn(p, number(rest));
            case "player" -> {
                String why = PlayerRequests.fill(p, number(rest));
                no = why == null ? null : Component.literal(why);
            }
            case "defend" -> {
                no = DefenseRequests.join(p);
                close = no == null;
            }
            default -> {
                return;
            }
        }
        if (no != null) p.displayClientMessage(no.copy().withStyle(ChatFormatting.RED), true);
        if (!close) send(p, false);
    }

    private static int number(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Takes a quest, follows it, or hands it in. True when the window should make way for the work. */
    private static boolean quest(ServerPlayer p, String id) {
        var catalog = QuestCatalog.active();
        var q = catalog.quest(id);
        var c = q == null ? null : catalog.chapter(q.chapter());
        if (!onBoard(c)) return false;
        var log = Quests.log(p);
        if (log.getCompound("active").contains(id)) {
            int[] progress = log.getCompound("active").getIntArray(id);
            if (ready(p, c, q, progress)) {
                finish(p, q);
            } else Quests.track(p, id);
            return false;
        }
        take(p, q);
        return false;
    }

    /** Takes a request, wherever it was picked. The board or the Quest Book: it leads out to where it happens. */
    static void take(ServerPlayer p, Quest q) {
        String id = q.id();
        var catalog = QuestCatalog.active();
        var giver = catalog.npcs().get(q.giver());
        if (giver != null && giver.hidden() || CouncilMissions.tier(id) >= 0 || !Quests.available(Quests.log(p), catalog, q)) return;
        if (DarkJobs.tier(id) >= 0) {
            var no = Dark.refusal(p, id);
            if (no != null) {
                p.displayClientMessage(Component.literal(no).withStyle(ChatFormatting.RED), true);
                return;
            }
        }
        if (!QuestGen.allowed(id, Quests.rating(p))) {
            p.displayClientMessage(Component.literal("Only S-Class mages can take this quest."), true);
            return;
        }
        if (Quests.start(p, q)) Quests.track(p, id);
    }

    // ---- a guild's own board ----

    /** Hands a guild's leader the board that comes with the guild, once. Waits for a free slot. True if it was given now. */
    public static boolean gift(ServerPlayer p) {
        var guilds = GuildData.get(p.server);
        var guild = guilds.of(p.getUUID());
        if (guild == null || guild.boardGiven || !guild.leader.equals(p.getUUID())) return false;
        if (p.getInventory().getFreeSlot() < 0 || !p.getInventory().add(new ItemStack(ModRegistry.QUEST_BOARD_ITEM.get()))) {
            p.sendSystemMessage(Component.translatable("message.arcaneguilds.board.gift_full").withStyle(ChatFormatting.GOLD));
            return false;
        }
        guild.boardGiven = true;
        guilds.changed();
        p.sendSystemMessage(Component.translatable("message.arcaneguilds.board.gift").withStyle(ChatFormatting.GOLD));
        return true;
    }

    /** {@code /guild board}: null when the board was handed over, else why not. */
    public static Component ask(ServerPlayer p) {
        var guild = GuildData.get(p.server).of(p.getUUID());
        if (guild == null) return Component.translatable("message.arcaneguilds.guild.not_in");
        if (!guild.leader.equals(p.getUUID())) return Component.translatable("message.arcaneguilds.board.leader");
        if (guild.boardGiven) return Component.translatable("message.arcaneguilds.board.had");
        return gift(p) ? null : Component.translatable("message.arcaneguilds.board.gift_full");
    }

    // ---- for tests ----

    /** The notes on the board as "state key". */
    public static List<String> notes(ServerPlayer p) {
        var out = new ArrayList<String>();
        for (var t : page(p).getList("notes", CompoundTag.TAG_COMPOUND)) out.add(((CompoundTag) t).getInt("state") + " " + ((CompoundTag) t).getString("key"));
        return out;
    }
}
