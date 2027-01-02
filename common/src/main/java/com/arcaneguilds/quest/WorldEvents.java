package com.arcaneguilds.quest;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Reward;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Step 4.11 (Evan, Dec 20 2026: "automated"): server-wide world events. Every few hours, and every 60 to 90 minutes while three or more are online, near a random player in the
 * Overworld, one of six events starts (more than one on a busy server) and is announced to everyone: three waves of foes scaled to the power rating of
 * the mages around it, the last with a leader. Anyone who hurts the event's foes, or heals and shields those who do, takes part; when it ends, each one
 * gets Jewel and XP by how much they helped ({@link Helpers}; at least half the full pay for anyone who did), and the top
 * helper also gets an Item Satchel. Events never change terrain: they only spawn foes, and every foe left when the time
 * runs out is removed. None starts in or near the city people join in ({@link QuestWorld#calm}) or on guild land, and players don't fight each other
 * there ({@link #shared}). They start by themselves only on a dedicated server; staff can start one anywhere with
 * {@code /fc event start [kind]}.
 */
public final class WorldEvents {
    private WorldEvents() {}

    /** One event at most every this many ticks (3 hours), with up to an hour of jitter; the first after 45-90 min. */
    static final int EVERY = 20 * 60 * 60 * 3, JITTER = 20 * 60 * 60, FIRST = 20 * 60 * 45;
    /** With this many players online one comes every 60 to 90 minutes instead (Evan, Jan 2 2027). */
    static final int BUSY = 3, BUSY_EVERY = 20 * 60 * 60, BUSY_JITTER = 20 * 60 * 30;
    static final int LENGTH = 20 * 60 * 12, WAVE_GAP = 20 * 60, WAVES = 3;
    static final double JOIN = Party.RANGE;
    /** An event keeps this many chunks away from guild land. */
    private static final int OFF_LAND = 2;
    static final String TAG = "arcaneguilds.world_event";

    /** A wave's foe: a mob type, a name, a role, a size, a tint (-1 none) and how many per helper. */
    record Foe(String type, String name, Role role, double scale, int tint, double count, String look, String extra, String style) {
        Foe(String type, String name, Role role, double scale, int tint, double count) {
            this(type, name, role, scale, tint, count, "", "", "");
        }

        static Foe mage(String look, String extra, String style, String name, Role role, double scale, int tint, double count) {
            return new Foe("arcaneguilds:story_mage", name, role, scale, tint, count, look, extra, style);
        }
    }

    public enum Kind {
        DRAGON_SIGHTING("Dragon Sighting", "A wild drake has landed", "Bring it down", 1.0,
                List.of(new Foe("arcaneguilds:horned_toad", "Ember Spawn", Role.MINION, .9, -1, 3)),
                new Foe("arcaneguilds:wyvern", "Wild Drake", Role.BOSS, 2, 0xD8452B, 1, "", "", "fire")),
        DARK_GUILD_RAID("Dark Guild Raid", "A dark guild is raiding", "Drive them off", 1.0,
                List.of(Foe.mage("dark_guild_brawler", "hood", "brawler", "Dark Guild Thug", Role.MINION, 1, -1, 2),
                        new Foe("arcaneguilds:dark_mage", "Dark Guild Mage", Role.MINION, 1, -1, 1.5)),
                Foe.mage("eisenwald_shadow_mage", "hood,cape,sword", "shades", "Dark Guild Captain", Role.BOSS, 1.35, 0x6A2C91, 1)),
        LACRIMA_METEOR("Lacrima Meteor", "A lacrima meteor has fallen", "Clear out what came with it", 1.5,
                List.of(new Foe("arcaneguilds:lacrima_mite", "Meteor Mite", Role.MINION, 1, -1, 4)),
                new Foe("arcaneguilds:golem", "Crystal Knight", Role.BOSS, 1.8, 0x7FE8F0, 1, "", "", "holy")),
        RUNE_KNIGHT_CALL("Rune Knight Call to Arms", "The Rune Knights call for help", "Beat back the monsters", 1.0,
                List.of(new Foe("arcaneguilds:goblin", "", Role.MINION, 1, -1, 2), new Foe("arcaneguilds:bandit", "", Role.MINION, 1, -1, 1.5),
                        new Foe("arcaneguilds:dire_wolf", "", Role.MINION, 1, -1, 1)),
                Foe.mage("prisoner_rags", "axe", "crash", "Escaped Convict", Role.MINIBOSS, 1.2, 0xC9922A, 1)),
        MONSTER_STAMPEDE("Monster Stampede", "A monster stampede is coming", "Stop it", 1.0,
                List.of(new Foe("arcaneguilds:rollidillo", "", Role.MINION, 1, -1, 3), new Foe("arcaneguilds:iron_boar", "", Role.MINION, 1, -1, 2),
                        new Foe("arcaneguilds:weretiger", "", Role.MINION, 1, -1, 2), new Foe("arcaneguilds:giant_scorpion", "", Role.MINION, 1, -1, 1.5)),
                new Foe("arcaneguilds:ogre", "Stampede Leader", Role.MINIBOSS, 1.5, 0xB08040, 1, "", "", "crash")),
        EDOLAS_RIFT("Edolas Rift", "A rift to Edolas has torn open", "Defeat what comes through", 1.2,
                List.of(new Foe("arcaneguilds:drained_husk", "Drained Husk", Role.MINION, 1, -1, 2),
                        Foe.mage("royal_army_soldier", "helm,glaive", "brawler", "Royal Army Soldier", Role.MINION, 1, -1, 1.5)),
                Foe.mage("royal_army_soldier", "plumed_helm,cape,shoulder,sword", "sword", "Rift Captain", Role.BOSS, 1.35, 0xE8C27A, 1));

        /** {@code goal}: what the announcement asks of players, before "within 12 minutes". */
        public final String title, news, goal;
        final double pay;
        final List<Foe> wave;
        final Foe leader;

        Kind(String title, String news, String goal, double pay, List<Foe> wave, Foe leader) {
            this.title = title;
            this.news = news;
            this.goal = goal;
            this.pay = pay;
            this.wave = wave;
            this.leader = leader;
        }
    }

    static final class Event {
        final Kind kind;
        final ServerLevel level;
        final BlockPos at;
        final int rating;
        final UUID owner;
        final long start;
        int waves;
        long lastWave;
        /** Foes that are still to be beaten. One whose land isn't loaded is still one of them. */
        final Map<UUID, Mob> foes = new LinkedHashMap<>();
        /** When a mage was last in reach. */
        long seen;
        final Helpers helped = new Helpers();

        Event(Kind kind, ServerLevel level, BlockPos at, int rating, UUID owner, long start) {
            this.kind = kind;
            this.level = level;
            this.at = at;
            this.rating = rating;
            this.owner = owner;
            this.start = seen = start;
        }
    }

    /** The events that are on: one for every {@value #MAGES_EACH} players online, rounded up. */
    static final List<Event> RUNNING = new ArrayList<>();
    static final int MAGES_EACH = 40;
    /** An event everybody has walked away from is lost after two minutes. */
    static final int ABANDONED = 20 * 120;
    /** Two events are never nearer to each other than this. */
    private static final double APART = 400;
    static long nextAt = -1;

    public static void init() {
        dev.architectury.event.events.common.TickEvent.SERVER_POST.register(WorldEvents::tick);
        dev.architectury.event.events.common.EntityEvent.LIVING_HURT.register((entity, source, amount) -> {
            hurt(entity, source, amount);
            return dev.architectury.event.EventResult.pass();
        });
        dev.architectury.event.events.common.EntityEvent.ADD.register((entity, level) -> {
            // A foe from an event that is no longer running (a restart) leaves instead of roaming forever.
            if (!level.isClientSide && entity instanceof Mob mob && PlayerStore.INSTANCE.extra(mob).contains(TAG)
                    && RUNNING.stream().noneMatch(e -> e.foes.containsKey(mob.getUUID())))
                return dev.architectury.event.EventResult.interruptFalse();
            return dev.architectury.event.EventResult.pass();
        });
        dev.architectury.event.events.common.LifecycleEvent.SERVER_STOPPING.register(s -> {
            stop(s, false);
            nextAt = -1;
        });
    }

    // ------------------------------------------------------------------ the clock

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        long now = server.getTickCount();
        for (var e : List.copyOf(RUNNING)) step(server, e, now);
        if (!RUNNING.isEmpty()) return;
        if (!server.isDedicatedServer()) return;   // automatic only on a real server (not single player, tests or benches)
        if (nextAt < 0) nextAt = now + FIRST + server.overworld().getRandom().nextInt(FIRST + 1);
        nextAt = sooner(nextAt, now, server.getPlayerCount(), server.overworld().getRandom());
        if (now < nextAt) return;
        boolean any = false;
        var kinds = Kind.values();
        for (int i = most(server.getPlayerCount()); i > 0; i--)
            any |= start(server, kinds[server.overworld().getRandom().nextInt(kinds.length)], null);
        if (!any) {                                          // everybody is in the city, on guild land or in another world: again in a minute
            nextAt = now + 20 * 60;
            return;
        }
        // Step 4.14: in World in Peril Week they come twice as often.
        nextAt = now + wait(server.getPlayerCount(), Seasons.theme() == SeasonRules.Theme.WORLD_IN_PERIL, server.overworld().getRandom());
    }

    /** Ticks until the next event. */
    static int wait(int online, boolean peril, net.minecraft.util.RandomSource rng) {
        boolean busy = online >= BUSY;
        return (busy ? BUSY_EVERY : EVERY) / (peril ? 2 : 1) + rng.nextInt((busy ? BUSY_JITTER : JITTER) + 1);
    }

    /** Friends came online during a long wait: the next event is never further off than it would be for a busy server. */
    static long sooner(long next, long now, int online, net.minecraft.util.RandomSource rng) {
        return online >= BUSY && next - now > BUSY_EVERY + BUSY_JITTER ? now + wait(online, false, rng) : next;
    }

    /** Whether {@code p} stands where everybody fights the same foes: in a world event, or a town under attack. */
    public static boolean shared(ServerPlayer p) {
        for (var e : RUNNING) if (e.level == p.level() && p.blockPosition().closerThan(e.at, JOIN + 32)) return true;
        return TownAttack.defends(p);
    }

    /** Whether a guild's land is so near that an event would spill onto it. */
    static boolean claimed(ServerLevel level, BlockPos at) {
        for (int x = -OFF_LAND; x <= OFF_LAND; x++)
            for (int z = -OFF_LAND; z <= OFF_LAND; z++)
                if (com.arcaneguilds.land.Land.claimOwner(level, at.offset(x * 16, 0, z * 16)) != null) return true;
        return false;
    }

    /** How many events may be on at once: one, and one more for every {@value #MAGES_EACH} players online. */
    static int most(int online) {
        return 1 + online / MAGES_EACH;
    }

    /** Starts {@code kind} near {@code near} (else a random survival player in the Overworld); false if nobody fits. */
    public static boolean start(MinecraftServer server, Kind kind, ServerPlayer near) {
        if (RUNNING.size() >= most(server.getPlayerCount())) return false;
        var level = server.overworld();
        if (near == null) {
            var options = new ArrayList<ServerPlayer>();
            for (var p : level.players()) if (!p.isSpectator() && !p.isCreative() && !QuestWorld.calm(level, p.blockPosition())
                    && RUNNING.stream().noneMatch(e -> e.at.closerThan(p.blockPosition(), APART))) options.add(p);
            if (options.isEmpty()) return false;
            near = options.get(level.getRandom().nextInt(options.size()));
        }
        if (near.level() != level) return false;
        var rng = level.getRandom();
        BlockPos spot = null;
        // 40-80 blocks out, somewhere the world is running (foes added to a chunk nobody has loaded never show up);
        // failing that, closer in.
        for (int tries = 0; tries < 12 && spot == null; tries++) {
            double angle = rng.nextDouble() * Math.PI * 2, dist = tries < 8 ? 40 + rng.nextInt(40) : 12 + rng.nextInt(16);
            BlockPos at = BlockPos.containing(near.getX() + Math.cos(angle) * dist, near.getY(), near.getZ() + Math.sin(angle) * dist);
            if (level.isPositionEntityTicking(at) && !QuestWorld.calm(level, at) && !claimed(level, at)) spot = com.arcaneguilds.world.Ground.open(level, at.getX(), at.getZ());
        }
        if (spot == null) spot = com.arcaneguilds.world.Ground.nearest(level, near.blockPosition(), 24, 48);
        if (spot == null) spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.blockPosition());      // out at sea
        if (QuestWorld.calm(level, spot) || claimed(level, spot)) return false;
        var event = new Event(kind, level, spot, ratingAround(level, spot, near), near.getUUID(), server.getTickCount());
        RUNNING.add(event);
        server.getPlayerList().broadcastSystemMessage(Component.literal("[World Event] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(kind.news + " near " + spot.getX() + ", " + spot.getZ()
                        + "! " + kind.goal + " within " + LENGTH / 1200 + " minutes.").withStyle(ChatFormatting.YELLOW)), false);
        spawnWave(event);
        for (var p : server.getPlayerList().getPlayers()) Quests.changed(p);
        return true;
    }

    static int ratingAround(ServerLevel level, BlockPos spot, ServerPlayer near) {
        int sum = 0, n = 0;
        for (var p : level.players())
            if (!p.isSpectator() && !p.isCreative() && (p == near || p.blockPosition().closerThan(spot, 128))) {
                sum += Quests.rating(p);
                n++;
            }
        return Math.max(1, n == 0 ? Quests.rating(near) : sum / n);
    }

    static void step(MinecraftServer server, Event e, long now) {
        e.foes.replaceAll((id, m) -> away(m) && e.level.getEntity(id) instanceof Mob back ? back : m);
        e.foes.values().removeIf(m -> !m.isAlive() && !away(m));
        boolean here = !helpersNear(e).isEmpty();
        if (here) e.seen = now;
        if (now - e.start >= LENGTH || !e.helped.isEmpty() && now - e.seen >= ABANDONED) {
            end(server, e, false);
            return;
        }
        if (now % 200 == 0)            // the HUD panel's countdown
            for (var p : server.getPlayerList().getPlayers()) com.arcaneguilds.core.network.ModNetwork.sync(p);
        if (!here) return;                                   // nothing is won, and nothing more comes, while nobody is there
        if (e.waves < WAVES && (e.foes.isEmpty() || now - e.lastWave >= WAVE_GAP)) spawnWave(e);
        else if (e.waves >= WAVES && e.foes.isEmpty()) end(server, e, true);
    }

    /** A foe that is gone only because the land it stands on isn't loaded. */
    static boolean away(Mob m) {
        return m.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK || m.getRemovalReason() == Entity.RemovalReason.UNLOADED_WITH_PLAYER;
    }

    static void spawnWave(Event e) {
        e.waves++;
        e.lastWave = e.level.getServer().getTickCount();
        int helpers = Math.max(1, helpersNear(e).size());
        var quest = foeQuest(e);
        var rng = e.level.getRandom();
        var round = com.arcaneguilds.world.Ground.round(e.level, e.at, 5);
        for (var foe : e.kind.wave) {
            int n = waveCount(foe.count(), helpers, e.waves);
            for (int i = 0; i < n; i++) spawn(e, quest, foe, round.get(rng.nextInt(round.size())));
        }
        if (e.waves == WAVES && e.kind.leader != null) spawn(e, quest, e.kind.leader, e.at);
    }

    /** How many of one foe a wave has: its count per helper, a quarter more each wave, half again per extra helper. */
    static int waveCount(double perHelper, int helpers, int wave) {
        return Math.max(1, (int) Math.round(perHelper * (1 + 0.5 * (helpers - 1)) * (1 + 0.25 * (wave - 1))));
    }

    static void spawn(Event e, Quest quest, Foe foe, BlockPos at) {
        var task = new Task(TaskType.DEFEAT, foe.type(), 1, "", foe.name(), foe.role(), "", foe.scale(), foe.tint(), "", foe.style(), false, foe.look(), foe.extra());
        var mob = Quests.spawnFoe(e.level, task, quest, e.owner, at);
        if (mob == null) return;
        PlayerStore.INSTANCE.extra(mob).putString(TAG, e.kind.name());
        e.foes.put(mob.getUUID(), mob);
    }

    /** A quest that is never in the catalog: it only carries the rating to {@link Quests#spawnFoe}. */
    static Quest foeQuest(Event e) {
        return new Quest("event:" + e.kind.name().toLowerCase(), "", e.kind.title, "", "", "", e.rating, 1, List.of(),
                List.of(), Reward.NONE, "", "", 0, 0);
    }

    static List<ServerPlayer> helpersNear(Event e) {
        var out = new ArrayList<ServerPlayer>();
        for (var p : e.level.players())
            if (!p.isSpectator() && !p.isCreative() && p.blockPosition().closerThan(e.at, JOIN + 32)) out.add(p);
        return out;
    }

    static void hurt(LivingEntity victim, DamageSource source, float amount) {
        if (RUNNING.isEmpty() || victim.level().isClientSide || !(source.getEntity() instanceof ServerPlayer p)) return;
        for (var e : RUNNING)
            if (e.foes.containsKey(victim.getUUID())) e.helped.hurt(p.getUUID(), Math.min(amount, victim.getHealth()));
    }

    static Helpers helpersAgainst(Entity foe) {
        for (var e : RUNNING) if (e.foes.containsKey(foe.getUUID())) return e.helped;
        return null;
    }

    static Helpers helpersAt(ServerPlayer p) {
        for (var e : RUNNING) if (e.level == p.level() && !e.foes.isEmpty() && p.blockPosition().closerThan(e.at, JOIN + 32)) return e.helped;
        return null;
    }

    // ------------------------------------------------------------------ the end

    /** Ends every running event now (staff command, tests); {@code won} pays in full. */
    public static void stop(MinecraftServer server, boolean won) {
        for (var e : List.copyOf(RUNNING)) end(server, e, won);
    }

    /** The running events' live foes (tests). */
    public static List<Mob> foes() {
        var out = new ArrayList<Mob>();
        for (var e : RUNNING) for (var m : e.foes.values()) if (m.isAlive()) out.add(m);
        return out;
    }

    /** How many foes are still to be beaten, loaded or not (tests). */
    public static int left() {
        return RUNNING.stream().mapToInt(e -> e.foes.size()).sum();
    }

    static void end(MinecraftServer server, Event e, boolean won) {
        RUNNING.remove(e);                                   // a foe on land that isn't loaded leaves when it is (see init)
        for (var foe : e.foes.values()) if (!foe.isRemoved()) foe.discard();
        var helpers = e.helped.paid(server, new Helpers.Kept(e.kind.title, Math.min(QuestRating.PAY_MAX, jewel(e.rating) * e.kind.pay) * (won ? 1 : .5), xp(e.rating) * (won ? 1 : .5)));
        ServerPlayer top = helpers.isEmpty() ? null : helpers.getFirst().player();
        for (var h : helpers) {
            var p = h.player();
            double share = h.share() * (won ? 1 : 0.5);
            int jewel = (int) Math.round(Math.min(QuestRating.PAY_MAX, jewel(e.rating) * e.kind.pay) * share);
            long xp = Math.round(xp(e.rating) * share);
            com.arcaneguilds.curse.Curses.earn(p, jewel, "FairyCraft: " + e.kind.title);
            Progression.addXp(p, xp);
            if (won) Seasons.add(p, SeasonRules.EVENT_MARKS);
            if (won) com.arcaneguilds.guild.GuildGoals.helped(p);
            if (won) com.arcaneguilds.law.Law.good(p, "Helped against the " + e.kind.title, 15);
            p.sendSystemMessage(Component.literal("[World Event] " + e.kind.title + (won ? " cleared" : " ended")
                    + ": +" + Jewels.amount(jewel) + ", +" + xp + " XP").withStyle(ChatFormatting.GOLD));
        }
        if (won && top != null) com.arcaneguilds.magic.ItemFinds.grantReward(top, satchel(e.rating));
        String result = won ? e.kind.title + " cleared" + (top != null ? "! Top helper: " + top.getGameProfile().getName() : "!")
                : e.kind.title + " ended before it was cleared.";
        server.getPlayerList().broadcastSystemMessage(Component.literal("[World Event] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(result).withStyle(ChatFormatting.YELLOW)), false);
        for (var p : server.getPlayerList().getPlayers()) Quests.changed(p);
    }

    /** A helper's share of the pay by damage alone. */
    static double share(double mine, double total, int helpers) {
        return Helpers.share(Helpers.points(mine, total, helpers, 0));
    }

    static int jewel(int rating) {
        return QuestRating.pay(rating);
    }

    /** Half a level's XP at the event's rating. */
    static long xp(int rating) {
        return Math.round(QuestRating.between(rating, Math.min(QuestRating.MAX, rating + 1)) * 0.5);
    }

    static Rarity satchel(int rating) {
        return rating >= 300 ? Rarity.LEGENDARY : rating >= 100 ? Rarity.EPIC : rating >= 60 ? Rarity.RARE : Rarity.UNCOMMON;
    }

    /** For the HUD: the name and place of the event nearest to this player. */
    public static void writeHud(ServerPlayer p, CompoundTag t) {
        var e = RUNNING.stream().min(java.util.Comparator.comparingDouble(o -> o.at.distSqr(p.blockPosition()))).orElse(null);
        if (e == null) return;
        var ev = new CompoundTag();
        ev.putString("title", e.kind.title);
        ev.putString("tdim", Level.OVERWORLD.location().toString());
        ev.putInt("tx", e.at.getX());
        ev.putInt("ty", e.at.getY());
        ev.putInt("tz", e.at.getZ());
        ev.putInt("left", (int) Math.max(0, (LENGTH - (e.level.getServer().getTickCount() - e.start)) / 20));
        ev.putInt("wave", e.waves);
        t.put("world_event", ev);
    }

    public static String status() {
        if (RUNNING.isEmpty()) return "No world event running.";
        return RUNNING.stream().map(WorldEvents::status).collect(java.util.stream.Collectors.joining("; "));
    }

    private static String status(Event e) {
        return e.kind.title + " at " + e.at.toShortString() + ", rating " + e.rating + ", wave " + e.waves + "/" + WAVES
                + ", " + e.foes.size() + " foes left, " + e.helped.size() + " helpers";
    }

    static Kind kind(String name, Random rng) {
        for (var k : Kind.values()) if (k.name().equalsIgnoreCase(name)) return k;
        return Kind.values()[rng.nextInt(Kind.values().length)];
    }
}
