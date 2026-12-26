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
import java.util.HashMap;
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
 * Step 4.11 (Evan, Dec 20 2026: "automated"): server-wide world events. Every few hours, near a random player in the
 * Overworld, one of six events starts and is announced to everyone: three waves of foes scaled to the power rating of
 * the mages around it, the last with a leader. Anyone who hurts the event's foes takes part; when it ends, each one
 * gets Jewel and XP by their share of the damage (at least half the full pay for anyone who helped), and the top
 * helper also gets an Item Satchel. Events never change terrain: they only spawn foes, and every foe left when the time
 * runs out is removed. None starts in or near the city people join in ({@link QuestWorld#calm}). They start by themselves only on a dedicated server; staff can start one anywhere with
 * {@code /fc event start [kind]}.
 */
public final class WorldEvents {
    private WorldEvents() {}

    /** One event at most every this many ticks (3 hours), with up to an hour of jitter; the first after 45-90 min. */
    static final int EVERY = 20 * 60 * 60 * 3, JITTER = 20 * 60 * 60, FIRST = 20 * 60 * 45;
    static final int LENGTH = 20 * 60 * 12, WAVE_GAP = 20 * 60, WAVES = 3;
    static final double JOIN = Party.RANGE;
    static final String TAG = "arcaneguilds.world_event";

    /** A wave's foe: a mob type, a name, a role, a size, a tint (-1 none) and how many per helper. */
    record Foe(String type, String name, Role role, double scale, int tint, double count) {}

    public enum Kind {
        DRAGON_SIGHTING("Dragon Sighting", "A wild drake has landed", 1.0,
                List.of(new Foe("minecraft:magma_cube", "Ember Spawn", Role.MINION, 1, -1, 3)),
                new Foe("minecraft:zoglin", "Wild Drake", Role.BOSS, 2.4, 0xD8452B, 1)),
        DARK_GUILD_RAID("Dark Guild Raid", "A dark guild is raiding", 1.0,
                List.of(new Foe("minecraft:vindicator", "Dark Guild Thug", Role.MINION, 1, -1, 2),
                        new Foe("minecraft:pillager", "Dark Guild Archer", Role.MINION, 1, -1, 1.5)),
                new Foe("minecraft:evoker", "Dark Guild Captain", Role.BOSS, 1.3, 0x6A2C91, 1)),
        LACRIMA_METEOR("Lacrima Meteor", "A lacrima meteor has fallen", 1.5,
                List.of(new Foe("arcaneguilds:lacrima_mite", "Meteor Mite", Role.MINION, 1, -1, 4)),
                new Foe("minecraft:wither_skeleton", "Crystal Knight", Role.BOSS, 1.5, 0x7FE8F0, 1)),
        RUNE_KNIGHT_CALL("Rune Knight Call to Arms", "The Rune Knights call for help", 1.0,
                List.of(new Foe("minecraft:zombie", "", Role.MINION, 1, -1, 2), new Foe("minecraft:skeleton", "", Role.MINION, 1, -1, 1.5),
                        new Foe("minecraft:spider", "", Role.MINION, 1, -1, 1)),
                new Foe("minecraft:vindicator", "Escaped Convict", Role.MINIBOSS, 1.15, 0xC9922A, 1)),
        MONSTER_STAMPEDE("Monster Stampede", "A monster stampede is coming", 1.0,
                List.of(new Foe("minecraft:zombie", "", Role.MINION, 1, -1, 3), new Foe("minecraft:husk", "", Role.MINION, 1, -1, 2),
                        new Foe("minecraft:skeleton", "", Role.MINION, 1, -1, 2), new Foe("minecraft:spider", "", Role.MINION, 1, -1, 2)),
                null),
        EDOLAS_RIFT("Edolas Rift", "A rift to Edolas has torn open", 1.2,
                List.of(new Foe("arcaneguilds:drained_husk", "Drained Husk", Role.MINION, 1, -1, 2),
                        new Foe("minecraft:stray", "Royal Army Soldier", Role.MINION, 1, -1, 1.5)),
                new Foe("minecraft:vindicator", "Rift Captain", Role.BOSS, 1.3, 0xE8C27A, 1));

        public final String title, news;
        final double pay;
        final List<Foe> wave;
        final Foe leader;

        Kind(String title, String news, double pay, List<Foe> wave, Foe leader) {
            this.title = title;
            this.news = news;
            this.pay = pay;
            this.wave = wave;
            this.leader = leader;
        }
    }

    /** The running event, or null. */
    static final class Event {
        final Kind kind;
        final ServerLevel level;
        final BlockPos at;
        final int rating;
        final UUID owner;
        final long start;
        int waves;
        long lastWave;
        final List<UUID> foes = new ArrayList<>();
        final Map<UUID, Float> damage = new LinkedHashMap<>();

        Event(Kind kind, ServerLevel level, BlockPos at, int rating, UUID owner, long start) {
            this.kind = kind;
            this.level = level;
            this.at = at;
            this.rating = rating;
            this.owner = owner;
            this.start = start;
        }
    }

    static Event current;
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
                    && (current == null || !current.foes.contains(mob.getUUID())))
                return dev.architectury.event.EventResult.interruptFalse();
            return dev.architectury.event.EventResult.pass();
        });
        dev.architectury.event.events.common.LifecycleEvent.SERVER_STOPPING.register(s -> {
            if (current != null) end(s, false);
            nextAt = -1;
        });
    }

    // ------------------------------------------------------------------ the clock

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        long now = server.getTickCount();
        if (current != null) {
            step(server, now);
            return;
        }
        if (!server.isDedicatedServer()) return;   // automatic only on a real server (not single player, tests or benches)
        if (nextAt < 0) nextAt = now + FIRST + server.overworld().getRandom().nextInt(FIRST + 1);
        if (now < nextAt) return;
        // Step 4.14: in World in Peril Week they come twice as often.
        nextAt = now + EVERY / (Seasons.theme() == SeasonRules.Theme.WORLD_IN_PERIL ? 2 : 1) + server.overworld().getRandom().nextInt(JITTER + 1);
        var kinds = Kind.values();
        start(server, kinds[server.overworld().getRandom().nextInt(kinds.length)], null);
    }

    /** Starts {@code kind} near {@code near} (else a random survival player in the Overworld); false if nobody fits. */
    public static boolean start(MinecraftServer server, Kind kind, ServerPlayer near) {
        if (current != null) return false;
        var level = server.overworld();
        if (near == null) {
            var options = new ArrayList<ServerPlayer>();
            for (var p : level.players()) if (!p.isSpectator() && !p.isCreative() && !QuestWorld.calm(level, p.blockPosition())) options.add(p);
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
            if (level.isPositionEntityTicking(at) && !QuestWorld.calm(level, at)) spot = at;
        }
        if (spot == null) spot = near.blockPosition();
        if (QuestWorld.calm(level, spot)) return false;
        spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot);
        current = new Event(kind, level, spot, ratingAround(level, spot, near), near.getUUID(), server.getTickCount());
        server.getPlayerList().broadcastSystemMessage(Component.literal("[World Event] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(kind.news + " near " + spot.getX() + ", " + spot.getZ()
                        + "! Defeat them within " + LENGTH / 1200 + " minutes.").withStyle(ChatFormatting.YELLOW)), false);
        spawnWave(current);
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

    static void step(MinecraftServer server, long now) {
        var e = current;
        e.foes.removeIf(id -> !(e.level.getEntity(id) instanceof LivingEntity l) || !l.isAlive());
        if (now - e.start >= LENGTH) {
            end(server, false);
            return;
        }
        if (now % 200 == 0)            // the HUD panel's countdown
            for (var p : server.getPlayerList().getPlayers()) com.arcaneguilds.core.network.ModNetwork.sync(p);
        if (e.waves < WAVES && (e.foes.isEmpty() || now - e.lastWave >= WAVE_GAP)) spawnWave(e);
        else if (e.waves >= WAVES && e.foes.isEmpty()) end(server, true);
    }

    static void spawnWave(Event e) {
        e.waves++;
        e.lastWave = e.level.getServer().getTickCount();
        int helpers = Math.max(1, helpersNear(e).size());
        var quest = foeQuest(e);
        var rng = e.level.getRandom();
        for (var foe : e.kind.wave) {
            int n = waveCount(foe.count(), helpers, e.waves);
            for (int i = 0; i < n; i++) spawn(e, quest, foe, e.at.offset(rng.nextInt(11) - 5, 0, rng.nextInt(11) - 5));
        }
        if (e.waves == WAVES && e.kind.leader != null) spawn(e, quest, e.kind.leader, e.at);
    }

    /** How many of one foe a wave has: its count per helper, a quarter more each wave, half again per extra helper. */
    static int waveCount(double perHelper, int helpers, int wave) {
        return Math.max(1, (int) Math.round(perHelper * (1 + 0.5 * (helpers - 1)) * (1 + 0.25 * (wave - 1))));
    }

    static void spawn(Event e, Quest quest, Foe foe, BlockPos at) {
        var task = new Task(TaskType.DEFEAT, foe.type(), 1, "", foe.name(), foe.role(), "", foe.scale(), foe.tint(), "");
        var mob = Quests.spawnFoe(e.level, task, quest, e.owner, at);
        if (mob == null) return;
        PlayerStore.INSTANCE.extra(mob).putString(TAG, e.kind.name());
        e.foes.add(mob.getUUID());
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
        var e = current;
        if (e == null || victim.level().isClientSide || !(source.getEntity() instanceof ServerPlayer p)) return;
        if (!e.foes.contains(victim.getUUID())) return;
        e.damage.merge(p.getUUID(), Math.min(amount, victim.getHealth()), Float::sum);
    }

    // ------------------------------------------------------------------ the end

    /** Ends the running event now (staff command, tests); {@code won} pays in full. */
    public static void stop(MinecraftServer server, boolean won) {
        if (current != null) end(server, won);
    }

    /** The running event's live foes (tests). */
    public static List<Mob> foes() {
        var out = new ArrayList<Mob>();
        if (current != null) for (UUID id : current.foes)
            if (current.level.getEntity(id) instanceof Mob m && m.isAlive()) out.add(m);
        return out;
    }

    static void end(MinecraftServer server, boolean won) {
        var e = current;
        current = null;
        for (UUID id : e.foes) {
            Entity foe = e.level.getEntity(id);
            if (foe != null) foe.remove(Entity.RemovalReason.DISCARDED);
        }
        var helpers = new HashMap<ServerPlayer, Float>();
        e.damage.forEach((id, dmg) -> {
            var p = server.getPlayerList().getPlayer(id);
            if (p != null && dmg > 0) helpers.put(p, dmg);
        });
        float total = 0;
        for (float d : helpers.values()) total += d;
        ServerPlayer top = null;
        for (var h : helpers.entrySet()) if (top == null || h.getValue() > helpers.get(top)) top = h.getKey();
        for (var h : helpers.entrySet()) {
            var p = h.getKey();
            double share = share(h.getValue(), total, helpers.size()) * (won ? 1 : 0.5);
            int jewel = (int) Math.round(Math.min(QuestRating.PAY_MAX, jewel(e.rating) * e.kind.pay) * share);
            long xp = Math.round(xp(e.rating) * share);
            Jewels.pay(p, jewel, "FairyCraft: " + e.kind.title);
            Progression.addXp(p, xp);
            if (won) Seasons.add(p, SeasonRules.EVENT_MARKS);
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

    /** A helper's share of the pay: half for showing up and hitting, the other half by their part of the damage. */
    static double share(double mine, double total, int helpers) {
        if (mine <= 0 || total <= 0) return 0;
        double fair = total / Math.max(1, helpers);
        return 0.5 + 0.5 * Math.min(1, mine / fair);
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

    /** For the HUD: the running event's name and where it is. */
    public static void writeHud(CompoundTag t) {
        var e = current;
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
        var e = current;
        if (e == null) return "No world event running.";
        return e.kind.title + " at " + e.at.toShortString() + ", rating " + e.rating + ", wave " + e.waves + "/" + WAVES
                + ", " + e.foes.size() + " foes left, " + e.damage.size() + " helpers";
    }

    static Kind kind(String name, Random rng) {
        for (var k : Kind.values()) if (k.name().equalsIgnoreCase(name)) return k;
        return Kind.values()[rng.nextInt(Kind.values().length)];
    }
}
