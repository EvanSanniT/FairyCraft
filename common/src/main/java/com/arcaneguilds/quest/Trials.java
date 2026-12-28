package com.arcaneguilds.quest;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.TrialRules.Payout;
import com.arcaneguilds.quest.TrialRules.Rank;
import com.arcaneguilds.quest.TrialRules.Trial;
import com.arcaneguilds.world.edolas.raid.Raid;
import com.arcaneguilds.world.spirit.SpiritWorld;
import com.arcaneguilds.world.tartaros.Tartaros;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Step 4.14 Part C: solo timed Mastery Trials started by talking to the Trial Master ({@value #NPC_ID}) or via
 * {@code /trial start <trial>}.
 *
 * <p>Trials never place or break blocks and never teleport the player. Every spawned entity carries
 * {@value #TAG} and is rejected on {@code EntityEvent.ADD} if it is not owned by a live session (so crashes/restarts
 * leave zero orphan mobs behind). Trial foes drop no loot or XP orbs, and only their owner can hurt or be hurt by
 * them. A killing blow inside a trial leaves the player at half health and ends the run cleanly.
 */
public final class Trials {
    private Trials() {}

    public static final String TAG = "arcaneguilds.trial";
    public static final String OWNER_KEY = "arcaneguilds.trial_owner";
    public static final String PLACE_ID = "trial_ground";
    public static final String NPC_ID = "trial_master";
    public static final String SAVE_KEY = "arcaneguilds.trials";
    static final double MAX_DISTANCE = 64.0;
    /** How long after a hit from someone else a mage is still in a fight. */
    private static final int COMBAT_TICKS = 200;
    private static final int RINGS_SHOWN = 3, RING_PIECES = 14;
    private static final double RING_RADIUS = 2.0;

    static final class Session {
        final UUID owner;
        final Trial trial;
        final ServerLevel level;
        final Vec3 centre;
        final Vec3 forward;
        final Vec3 right;
        final int rating;
        final String schoolId;
        int ticks; // counts up from 0; countdown is ticks < COUNTDOWN_TICKS
        boolean started;
        final List<UUID> entities = new ArrayList<>();
        final List<List<UUID>> rings = new ArrayList<>();
        Vec3 last;      // The Long Dash: where the mage was a tick ago
        final List<Vec3> ringPos = new ArrayList<>();
        final Map<UUID, Integer> targetIndex = new HashMap<>();
        int progress; // targets hit (MOVING_TARGETS), rings cleared (LONG_DASH), chains completed (COMBO_CHAIN)
        int wavesSpawned;
        double damageDealt;
        double damageGoal;

        Session(ServerPlayer p, Trial trial, Vec3 centre, Vec3 forward) {
            this.owner = p.getUUID();
            this.trial = trial;
            this.level = p.serverLevel();
            this.centre = centre;
            Vec3 flat = new Vec3(forward.x, 0, forward.z);
            this.forward = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
            this.right = new Vec3(-this.forward.z, 0, this.forward.x);
            this.rating = Quests.rating(p);
            var magic = PlayerStore.INSTANCE.magic(p);
            this.schoolId = magic != null && magic.schoolId() != null && !magic.schoolId().isBlank()
                    ? magic.schoolId() : "none";
        }

        int activeTicks() {
            return Math.max(0, ticks - TrialRules.COUNTDOWN_TICKS);
        }

        double activeSeconds() {
            return activeTicks() / 20.0;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Set<UUID> LIVE_ENTITIES = new HashSet<>();

    /** Registers trial lifecycle, death interception, isolation, and orphan cleanup hooks. */
    public static void init() {
        EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (interceptDeath(entity, source)) return EventResult.interruptFalse();
            if (handleTrialEntityDeath(entity)) return EventResult.interruptFalse();
            return EventResult.pass();
        });
        EntityEvent.LIVING_HURT.register((entity, source, amount) -> {
            if (filterHurt(entity, source, amount)) return EventResult.interruptFalse();
            return EventResult.pass();
        });
        EntityEvent.ADD.register((entity, level) -> {
            if (!level.isClientSide) {
                if (entity.getTags().contains(TAG) && !LIVE_ENTITIES.contains(entity.getUUID())) {
                    return EventResult.interruptFalse();
                }
                if (entity instanceof net.minecraft.world.entity.projectile.Projectile proj
                        && proj.getOwner() != null && isTrialEntity(proj.getOwner())) {
                    var extra = PlayerStore.INSTANCE.extra(proj.getOwner());
                    if (extra.hasUUID(OWNER_KEY)) {
                        proj.addTag(TAG);
                        PlayerStore.INSTANCE.extra(proj).putUUID(OWNER_KEY, extra.getUUID(OWNER_KEY));
                        Session s = SESSIONS.get(extra.getUUID(OWNER_KEY));
                        if (s != null) {
                            s.entities.add(proj.getUUID());
                            LIVE_ENTITIES.add(proj.getUUID());
                        }
                    }
                }
            }
            return EventResult.pass();
        });
        TickEvent.SERVER_POST.register(Trials::tick);
        PlayerEvent.PLAYER_QUIT.register(Trials::leaveSilent);
        PlayerEvent.CHANGE_DIMENSION.register((player, from, to) -> leaveSilent(player));
        LifecycleEvent.SERVER_STOPPING.register(Trials::cleanupAll);
        LifecycleEvent.SERVER_STOPPED.register(server -> reset());
    }

    public static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("trial")
                .executes(c -> {
                    showList(c.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("start")
                        .then(Commands.argument("trial", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(Trial.values()).map(t -> t.id), b))
                                .executes(c -> {
                                    var p = c.getSource().getPlayerOrException();
                                    var t = Trial.byId(StringArgumentType.getString(c, "trial"));
                                    if (t == null) {
                                        c.getSource().sendFailure(Component.literal("Unknown trial. Run /trial to see the list."));
                                        return 0;
                                    }
                                    return start(p, t) ? 1 : 0;
                                })))
                .then(Commands.literal("leave")
                        .executes(c -> {
                            var p = c.getSource().getPlayerOrException();
                            if (!isRunning(p)) {
                                c.getSource().sendFailure(Component.literal("You are not in a mastery trial."));
                                return 0;
                            }
                            leave(p);
                            return 1;
                        })));
    }

    // ------------------------------------------------------------------ public queries

    public static boolean isRunning(ServerPlayer p) {
        return p != null && SESSIONS.containsKey(p.getUUID());
    }

    public static Trial currentTrial(ServerPlayer p) {
        Session s = p == null ? null : SESSIONS.get(p.getUUID());
        return s == null ? null : s.trial;
    }

    public static List<Entity> currentEntities(ServerPlayer p) {
        Session s = p == null ? null : SESSIONS.get(p.getUUID());
        if (s == null) return List.of();
        var out = new ArrayList<Entity>();
        for (UUID id : s.entities) {
            Entity e = s.level.getEntity(id);
            if (e != null && !e.isRemoved()) out.add(e);
        }
        return out;
    }

    public static boolean isTrialEntity(Entity e) {
        return e != null && e.getTags().contains(TAG);
    }

    public static int clearCount(ServerPlayer p) {
        return saved(p).getInt("clears");
    }

    public static Rank bestRank(ServerPlayer p, Trial trial) {
        if (p == null || trial == null) return Rank.NONE;
        var all = saved(p).getCompound("overall");
        return Rank.fromOrdinal(all.getCompound(trial.id).getInt("rank"));
    }

    public static Rank bestRank(ServerPlayer p, String schoolId, Trial trial) {
        if (p == null || trial == null || schoolId == null) return Rank.NONE;
        return Rank.fromOrdinal(saved(p).getCompound("bests").getCompound(schoolId).getCompound(trial.id).getInt("rank"));
    }

    /** Shows the trial list, personal bests, and clear progress toward Breeze Jade. */
    public static void showList(ServerPlayer p) {
        var data = saved(p);
        int clears = data.getInt("clears");
        p.sendSystemMessage(Component.literal("Mastery Trials ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("(" + clears + "/" + TrialRules.AURA_UNLOCK_CLEARS + " clears for Breeze Jade)")
                        .withStyle(ChatFormatting.GRAY)));
        var overall = data.getCompound("overall");
        for (Trial t : Trial.values()) {
            var entry = overall.getCompound(t.id);
            Rank rank = Rank.fromOrdinal(entry.getInt("rank"));
            double best = entry.getDouble("best");
            String rankText = rank == Rank.NONE ? "Unranked" : rank.label + " (" + TrialRules.formatResult(t, best) + ")";
            ChatFormatting colour = switch (rank) {
                case PLATINUM -> ChatFormatting.AQUA;
                case GOLD -> ChatFormatting.GOLD;
                case SILVER -> ChatFormatting.GRAY;
                case BRONZE -> ChatFormatting.YELLOW;
                case NONE -> ChatFormatting.DARK_GRAY;
            };
            p.sendSystemMessage(Component.literal("  • " + t.title + " [" + t.id + "] — ").withStyle(ChatFormatting.WHITE)
                    .append(Component.literal(rankText).withStyle(colour))
                    .append(Component.literal(" · " + t.summary + " ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.literal("[Start]").withStyle(st -> st.withColor(ChatFormatting.GREEN)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/trial start " + t.id)))));
        }
        p.sendSystemMessage(Component.literal("Click [Start] to begin. /trial leave quits early.")
                .withStyle(ChatFormatting.YELLOW));
    }

    // ------------------------------------------------------------------ starting & ending

    /** Returns null when allowed, or a short refusal reason. */
    static String refusal(ServerPlayer p) {
        if (p == null) return "No player.";
        if (isRunning(p)) return "You are already in a mastery trial.";
        if (p.isCreative() || p.isSpectator()) return "Trials are for survival mode.";
        if (Duels.inDuel(p)) return "Finish your duel first.";
        if (p.getLastHurtByMob() != null && p.getLastHurtByMob().isAlive() && !isTrialEntity(p.getLastHurtByMob())
                && p.tickCount - p.getLastHurtByMobTimestamp() < COMBAT_TICKS) return "You can't start a trial in the middle of a fight.";
        if (PracticeArena.active(p) || PracticeArena.inArena(p.level(), p.blockPosition()))
            return "Leave the practice arena first.";
        if (Tartaros.contains(p)) return "You cannot start a trial inside the Dark Cube.";
        if (SpiritWorld.contains(p)) return "You cannot start a trial inside the Celestial Spirit World.";
        if (Raid.raiders().contains(p.getUUID())) return "Finish the raid first.";
        return null;
    }

    public static boolean start(ServerPlayer p, Trial trial) {
        if (p == null || trial == null) return false;
        String why = refusal(p);
        if (why != null) {
            p.sendSystemMessage(Component.literal(why).withStyle(ChatFormatting.RED));
            return false;
        }
        Vec3 centre = p.position();
        var place = QuestPlaces.of(p.server).get(PLACE_ID);
        if (place != null && place.dimension() == p.level().dimension()
                && p.position().distanceTo(Vec3.atCenterOf(place.pos())) <= MAX_DISTANCE) {
            centre = Vec3.atBottomCenterOf(place.pos());
        }
        Session s = new Session(p, trial, centre, p.getLookAngle());
        SESSIONS.put(p.getUUID(), s);
        p.sendSystemMessage(Component.literal("Starting trial: " + trial.title + " — " + trial.summary)
                .withStyle(ChatFormatting.GOLD));
        p.displayClientMessage(Component.literal(trial.title + ": 3..."), true);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1f, 1f);
        return true;
    }

    public static void leave(ServerPlayer p) {
        if (p == null) return;
        Session s = SESSIONS.remove(p.getUUID());
        if (s == null) return;
        discardEntities(s);
        p.sendSystemMessage(Component.literal("Left trial: " + s.trial.title + ".").withStyle(ChatFormatting.GRAY));
        p.displayClientMessage(Component.literal("Trial cancelled"), true);
    }

    static void leaveSilent(ServerPlayer p) {
        if (p == null) return;
        Session s = SESSIONS.remove(p.getUUID());
        if (s != null) discardEntities(s);
    }

    public static void cleanupAll(MinecraftServer server) {
        for (Session s : new ArrayList<>(SESSIONS.values())) {
            discardEntities(s);
        }
        SESSIONS.clear();
        LIVE_ENTITIES.clear();
    }

    public static void reset() {
        SESSIONS.clear();
        LIVE_ENTITIES.clear();
    }

    static void finish(ServerPlayer p, Session s, double result, boolean completed) {
        if (SESSIONS.get(p.getUUID()) != s) return;
        SESSIONS.remove(p.getUUID());
        discardEntities(s);

        Rank rank = completed ? TrialRules.rankFor(s.trial, result) : Rank.NONE;
        if (rank == Rank.NONE) {
            p.sendSystemMessage(Component.literal(s.trial.title + " ended without a rank.").withStyle(ChatFormatting.GRAY));
            p.displayClientMessage(Component.literal(s.trial.title + ": failed"), true);
            return;
        }

        CompoundTag data = saved(p);
        long today = LocalDate.now(ZoneOffset.UTC).toEpochDay();
        if (data.getLong("daily_day") != today) {
            data.putLong("daily_day", today);
            data.putInt("daily_repeats", 0);
        }
        int repeatsUsed = data.getInt("daily_repeats");

        CompoundTag claimedTag = data.getCompound("claimed").copy();
        int oldMask = claimedTag.getInt(s.trial.id);
        int baseJewel = (int) Math.round(WorldEvents.jewel(s.rating) / TrialRules.ALL_RANKS);    // all four ranks pay one quest
        long baseXp = WorldEvents.xp(s.rating);
        Payout pay = TrialRules.payout(baseJewel, baseXp, rank, oldMask, repeatsUsed);
        claimedTag.putInt(s.trial.id, pay.newClaimedMask());
        data.put("claimed", claimedTag);
        if (pay.repeatPaid()) data.putInt("daily_repeats", repeatsUsed + 1);

        // Save overall best
        CompoundTag overall = data.getCompound("overall").copy();
        CompoundTag ov = overall.getCompound(s.trial.id).copy();
        if (rank.ordinal() > ov.getInt("rank")) ov.putInt("rank", rank.ordinal());
        if (TrialRules.isBetter(s.trial, result, ov.getDouble("best"))) ov.putDouble("best", result);
        overall.put(s.trial.id, ov);
        data.put("overall", overall);

        // Save per-school best
        CompoundTag bests = data.getCompound("bests").copy();
        CompoundTag schoolBest = bests.getCompound(s.schoolId).copy();
        CompoundTag sb = schoolBest.getCompound(s.trial.id).copy();
        if (rank.ordinal() > sb.getInt("rank")) sb.putInt("rank", rank.ordinal());
        if (TrialRules.isBetter(s.trial, result, sb.getDouble("best"))) sb.putDouble("best", result);
        schoolBest.put(s.trial.id, sb);
        bests.put(s.schoolId, schoolBest);
        data.put("bests", bests);

        int clears = data.getInt("clears") + 1;
        data.putInt("clears", clears);
        store(p, data);

        // Pay Jewel & XP
        if (pay.jewel() > 0) {
            com.arcaneguilds.curse.Curses.earn(p, pay.jewel(), "FairyCraft: trial " + s.trial.title);
        }
        int xpGained = pay.xp() > 0 ? Progression.addXp(p, pay.xp()) : 0;

        String summary = s.trial.title + ": " + rank.label + " (" + TrialRules.formatResult(s.trial, result) + ")";
        StringBuilder reward = new StringBuilder();
        if (xpGained > 0) reward.append(" +").append(xpGained).append(" XP");
        if (pay.jewel() > 0) reward.append(" +").append(com.arcaneguilds.land.Jewels.amount(pay.jewel()));
        if (pay.repeatPaid()) reward.append(" (repeat)");
        p.sendSystemMessage(Component.literal(summary).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(reward.toString()).withStyle(ChatFormatting.GRAY)));
        p.displayClientMessage(Component.literal(summary), true);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 0.8f, 1.0f);

        // Unlock Breeze Jade at 10 total clears
        if (clears >= TrialRules.AURA_UNLOCK_CLEARS) {
            Wardrobe.grant(p, TrialRules.AURA_COSMETIC_ID);
        }

        // Grant "Trial Virtuoso" title when all five trials are Platinum
        if (TrialRules.allPlatinum(t -> Rank.fromOrdinal(overall.getCompound(t.id).getInt("rank")))) {
            Quests.grantTitle(p, TrialRules.ALL_PLATINUM_TITLE);
        }

        ModNetwork.sync(p);
    }

    // ------------------------------------------------------------------ ticking

    static void tick(MinecraftServer server) {
        for (Session s : new ArrayList<>(SESSIONS.values())) {
            ServerPlayer p = server.getPlayerList().getPlayer(s.owner);
            if (p == null || p.isRemoved() || !p.isAlive() || p.serverLevel() != s.level
                    || p.position().distanceTo(s.centre) > MAX_DISTANCE) {
                if (p != null) p.sendSystemMessage(Component.literal("Trial ended: left the trial area.")
                        .withStyle(ChatFormatting.GRAY));
                SESSIONS.remove(s.owner);
                discardEntities(s);
                continue;
            }
            s.ticks++;
            if (!s.started) {
                if (s.ticks < TrialRules.COUNTDOWN_TICKS) {
                    if (s.ticks % 20 == 0) {
                        int left = TrialRules.COUNTDOWN_SECONDS - (s.ticks / 20);
                        p.displayClientMessage(Component.literal(s.trial.title + ": " + left + "..."), true);
                        s.level.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(),
                                SoundSource.PLAYERS, 1f, 1f);
                    }
                    continue;
                }
                s.started = true;
                spawnStart(p, s);
                p.displayClientMessage(Component.literal(s.trial.title + ": GO!"), true);
                s.level.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(),
                        SoundSource.PLAYERS, 1f, 1.5f);
            }

            switch (s.trial) {
                case MOVING_TARGETS -> tickMovingTargets(p, s);
                case HOLD_THE_LINE -> tickHoldTheLine(p, s);
                case LONG_DASH -> tickLongDash(p, s);
                case COMBO_CHAIN -> tickComboChain(p, s);
                case AGAINST_THE_CLOCK -> tickAgainstTheClock(p, s);
            }
        }
    }

    private static void spawnStart(ServerPlayer p, Session s) {
        switch (s.trial) {
            case MOVING_TARGETS -> {
                for (int i = 0; i < Trial.MOVING_TARGETS.goal; i++) {
                    Vec3 pos = movingTargetPos(s, i, 0);
                    Husk t = EntityType.HUSK.create(s.level);          // husks don't burn by day
                    if (t == null) continue;
                    prepDummy(t, pos, s.owner, "Training Target");
                    var sc = t.getAttribute(Attributes.SCALE);
                    if (sc != null) sc.setBaseValue(0.9);
                    t.setNoGravity(true);
                    registerEntity(s, t);
                    s.targetIndex.put(t.getUUID(), i);
                }
            }
            case HOLD_THE_LINE -> spawnHoldWave(p, s, 1);
            case LONG_DASH -> {
                for (int i = 0; i < Trial.LONG_DASH.goal; i++) {
                    Vec3 rough = s.centre.add(s.forward.scale(5.0 + i * 4.8)).add(s.right.scale(Math.sin(i * 0.9) * 6.0));
                    BlockPos ground = s.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(rough));
                    double y = Math.abs(ground.getY() - s.centre.y) <= 6 ? ground.getY() : s.centre.y;
                    s.ringPos.add(new Vec3(rough.x, y + RING_RADIUS + .2, rough.z));
                    s.rings.add(new ArrayList<>());
                }
                s.last = p.position();
                for (int i = 0; i < RINGS_SHOWN; i++) showRing(s, i);
            }
            case COMBO_CHAIN -> {
                Vec3 at = s.centre.add(s.forward.scale(6.0));
                Husk h = EntityType.HUSK.create(s.level);
                if (h != null) {
                    prepDummy(h, at, s.owner, "Training Target");
                    Quests.scale(h, s.rating, QuestCatalog.Role.BOSS);
                    var hp = h.getAttribute(Attributes.MAX_HEALTH);
                    if (hp != null) hp.setBaseValue(Math.max(200.0, hp.getBaseValue() * 5.0));
                    h.setHealth(h.getMaxHealth());
                    registerEntity(s, h);
                }
            }
            case AGAINST_THE_CLOCK -> {
                Vec3 at = s.centre.add(s.forward.scale(6.0));
                Husk h = EntityType.HUSK.create(s.level);
                if (h != null) {
                    prepDummy(h, at, s.owner, "Training Target");
                    Quests.scale(h, s.rating, QuestCatalog.Role.MINIBOSS);
                    s.damageGoal = h.getMaxHealth();
                    registerEntity(s, h);
                }
            }
        }
    }

    /** Draws ring {@code i} as a circle of lit cubes facing along the course: gold for the next one, violet for those after. */
    private static void showRing(Session s, int i) {
        if (i >= s.ringPos.size()) return;
        hideRing(s, i);
        boolean next = i == s.progress;
        Vec3 at = s.ringPos.get(i);
        float size = next ? .42f : .28f;
        for (int k = 0; k < RING_PIECES; k++) {
            double a = Math.PI * 2 * k / RING_PIECES;
            Vec3 c = at.add(s.right.scale(Math.cos(a) * RING_RADIUS)).add(0, Math.sin(a) * RING_RADIUS, 0);
            var part = new FaceStatue.Part(-size / 2, -size / 2, -size / 2, size, size, size,
                    next ? "gold_block" : "amethyst_block", true);
            var e = EntityType.create(part.tag(BlockPos.containing(c)), s.level).orElse(null);
            if (e == null) continue;
            e.moveTo(c.x, c.y, c.z, 0, 0);
            e.addTag(TAG);
            PlayerStore.INSTANCE.extra(e).putUUID(OWNER_KEY, s.owner);
            s.rings.get(i).add(e.getUUID());
            s.entities.add(e.getUUID());
            LIVE_ENTITIES.add(e.getUUID());
            s.level.addFreshEntity(e);
        }
    }

    private static void hideRing(Session s, int i) {
        for (UUID id : s.rings.get(i)) {
            LIVE_ENTITIES.remove(id);
            s.entities.remove(id);
            Entity e = s.level.getEntity(id);
            if (e != null) e.discard();
        }
        s.rings.get(i).clear();
    }

    /** The middle of the next ring, or null (tests). */
    public static Vec3 nextRing(ServerPlayer p) {
        Session s = p == null ? null : SESSIONS.get(p.getUUID());
        return s == null || s.progress >= s.ringPos.size() ? null : s.ringPos.get(s.progress);
    }

    /** True when the line from {@code from} to {@code to} goes through the ring: a dash can cross it within one tick. */
    static boolean through(Vec3 ring, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double len = way.lengthSqr(), t = len < 1e-9 ? 0 : Math.clamp(ring.subtract(from).dot(way) / len, 0, 1);
        Vec3 near = from.add(way.scale(t));
        return Math.hypot(near.x - ring.x, near.z - ring.z) <= RING_RADIUS + .4 && Math.abs(near.y - ring.y) <= RING_RADIUS + .8;
    }

    private static Vec3 movingTargetPos(Session s, int idx, int activeTicks) {
        double phase = (idx / (double) Trial.MOVING_TARGETS.goal) * Math.PI * 2.0;
        double speed = 0.045 + (idx % 3) * 0.015;
        double angle = phase + activeTicks * speed * ((idx % 2 == 0) ? 1.0 : -1.0);
        double radius = 9.0 + (idx % 3) * 2.5;
        double yOff = 1.8 + Math.sin(activeTicks * 0.08 + idx) * 1.4;
        return new Vec3(s.centre.x + Math.cos(angle) * radius, s.centre.y + yOff, s.centre.z + Math.sin(angle) * radius);
    }

    private static void tickMovingTargets(ServerPlayer p, Session s) {
        if (s.progress >= Trial.MOVING_TARGETS.goal) {
            finish(p, s, s.activeSeconds(), true);
            return;
        }
        if (s.activeTicks() >= s.trial.limitTicks()) {
            finish(p, s, s.trial.limitSeconds + 1.0, false);
            return;
        }
        for (UUID id : new ArrayList<>(s.entities)) {
            Entity e = s.level.getEntity(id);
            if (e == null || e.isRemoved()) continue;
            Integer idx = s.targetIndex.get(id);
            if (idx != null) {
                Vec3 pos = movingTargetPos(s, idx, s.activeTicks());
                e.moveTo(pos.x, pos.y, pos.z, e.getYRot(), 0);
                e.setDeltaMovement(Vec3.ZERO);
            }
        }
        if (s.activeTicks() % 5 == 0) {
            actionClock(p, s, s.progress + "/" + Trial.MOVING_TARGETS.goal + " targets");
        }
    }

    private static void tickHoldTheLine(ServerPlayer p, Session s) {
        int elapsedSec = s.activeTicks() / 20;
        if (s.activeTicks() >= s.trial.limitTicks()) {
            double hpRatio = p.getMaxHealth() > 0 ? p.getHealth() / p.getMaxHealth() : 0.0;
            finish(p, s, TrialRules.holdScore(Trial.HOLD_THE_LINE.limitSeconds, hpRatio), true);
            return;
        }
        int wantWave = TrialRules.waveForElapsedSeconds(elapsedSec);
        if (wantWave > s.wavesSpawned) {
            spawnHoldWave(p, s, wantWave);
        }
        if (s.activeTicks() % 5 == 0) {
            actionClock(p, s, "Wave " + s.wavesSpawned + " · " + elapsedSec + "/" + s.trial.limitSeconds + " s");
        }
    }

    private static void spawnHoldWave(ServerPlayer p, Session s, int wave) {
        s.wavesSpawned = wave;
        int count = 1 + wave;
        for (int i = 0; i < count; i++) {
            double angle = (i / (double) count) * Math.PI * 2.0 + wave * 0.5;
            Vec3 rough = s.centre.add(Math.cos(angle) * 10.0, 0, Math.sin(angle) * 10.0);
            BlockPos ground = s.level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(rough));
            Vec3 at = new Vec3(ground.getX() + 0.5, Math.abs(ground.getY() - s.centre.y) <= 6 ? ground.getY() : s.centre.y, ground.getZ() + 0.5);
            Mob foe = switch ((wave + i) % 3) {
                case 1 -> EntityType.VINDICATOR.create(s.level);
                case 2 -> EntityType.PILLAGER.create(s.level);
                default -> EntityType.HUSK.create(s.level);          // nothing here burns by day
            };
            if (foe == null) continue;
            foe.moveTo(at.x, at.y, at.z, s.level.getRandom().nextFloat() * 360, 0);
            grown(foe, ground);
            Quests.scale(foe, Math.max(1, s.rating - 10 + wave * 4), QuestCatalog.Role.MINION);
            foe.setCustomName(Component.literal("Trial Challenger"));
            foe.skipDropExperience();
            foe.setTarget(p);
            registerEntity(s, foe);
        }
    }

    private static void tickLongDash(ServerPlayer p, Session s) {
        if (s.activeTicks() >= s.trial.limitTicks()) {
            finish(p, s, s.trial.limitSeconds + 1.0, false);
            return;
        }
        Vec3 now = p.position().add(0, p.getBbHeight() * .5, 0), from = s.last;
        s.last = now;
        while (s.progress < s.ringPos.size() && through(s.ringPos.get(s.progress), from, now)) {
            hideRing(s, s.progress);
            s.progress++;
            s.level.playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.3f);
            if (s.progress < s.ringPos.size()) showRing(s, s.progress);
            if (s.progress + RINGS_SHOWN - 1 < s.ringPos.size()) showRing(s, s.progress + RINGS_SHOWN - 1);
        }
        if (s.progress >= Trial.LONG_DASH.goal) {
            finish(p, s, s.activeSeconds(), true);
            return;
        }
        if (s.activeTicks() % 5 == 0) {
            actionClock(p, s, s.progress + "/" + Trial.LONG_DASH.goal + " rings");
        }
    }

    private static void tickComboChain(ServerPlayer p, Session s) {
        if (s.activeTicks() >= s.trial.limitTicks()) {
            finish(p, s, s.progress, s.progress >= 1);
            return;
        }
        for (UUID id : s.entities) {
            if (s.level.getEntity(id) instanceof LivingEntity le && le.getHealth() < le.getMaxHealth() * 0.5f) {
                le.setHealth(le.getMaxHealth());
            }
        }
        if (s.activeTicks() % 5 == 0) {
            actionClock(p, s, s.progress + (s.progress == 1 ? " chain" : " chains"));
        }
    }

    private static void tickAgainstTheClock(ServerPlayer p, Session s) {
        if (s.damageGoal > 0 && s.damageDealt >= s.damageGoal) {
            finish(p, s, s.activeSeconds(), true);
            return;
        }
        if (s.activeTicks() >= s.trial.limitTicks()) {
            finish(p, s, s.trial.limitSeconds + 1.0, false);
            return;
        }
        if (s.activeTicks() % 5 == 0) {
            int pct = s.damageGoal > 0 ? Math.min(100, (int) Math.round((s.damageDealt / s.damageGoal) * 100.0)) : 0;
            actionClock(p, s, pct + "% target broken");
        }
    }

    private static void actionClock(ServerPlayer p, Session s, String status) {
        int left = Math.max(0, (s.trial.limitTicks() - s.activeTicks() + 19) / 20);
        p.displayClientMessage(Component.literal(s.trial.title + " · " + status + " · " + left + " s left"), true);
    }

    // ------------------------------------------------------------------ hooks

    /** Called by the single hook in {@code Casting.afterChainAndReactionHit} when a 3-move chain finishes. */
    public static void onChainCompleted(ServerPlayer p) {
        Session s = p == null ? null : SESSIONS.get(p.getUUID());
        if (s == null || !s.started || s.trial != Trial.COMBO_CHAIN) return;
        s.progress++;
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.4f);
        actionClock(p, s, s.progress + (s.progress == 1 ? " chain" : " chains"));
    }

    /** Marks a Moving Target hit (used by LIVING_HURT). */
    static void hitMovingTarget(ServerPlayer p, Session s, Entity target) {
        if (target.isRemoved() || !s.entities.contains(target.getUUID())) return;
        target.discard();
        s.entities.remove(target.getUUID());
        s.targetIndex.remove(target.getUUID());
        LIVE_ENTITIES.remove(target.getUUID());
        s.progress++;
        s.level.playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.25f);
        if (s.progress >= Trial.MOVING_TARGETS.goal) {
            finish(p, s, s.activeSeconds(), true);
        }
    }

    static boolean filterHurt(LivingEntity victim, DamageSource source, float amount) {
        // 1. If victim is a trial entity: only its owner (or owner's effects) may hurt it.
        if (isTrialEntity(victim)) {
            var extra = PlayerStore.INSTANCE.extra(victim);
            if (!extra.hasUUID(OWNER_KEY)) return true;
            UUID ownerId = extra.getUUID(OWNER_KEY);
            Session s = SESSIONS.get(ownerId);
            if (s == null) return true;
            Entity attacker = source == null ? null : source.getEntity();
            if (attacker == null || !ownerId.equals(attacker.getUUID())) return true;
            if (s.started && attacker instanceof ServerPlayer sp && ownerId.equals(sp.getUUID())) {
                if (s.trial == Trial.MOVING_TARGETS) {
                    hitMovingTarget(sp, s, victim);
                    return true;
                }
                if (s.trial == Trial.AGAINST_THE_CLOCK) {
                    s.damageDealt += Math.max(0.0f, amount);
                    if (s.damageDealt >= s.damageGoal) {
                        finish(sp, s, s.activeSeconds(), true);
                        return true;
                    }
                }
                if (s.trial == Trial.COMBO_CHAIN && victim.getHealth() - amount <= 1.0f) {
                    victim.setHealth(victim.getMaxHealth());
                    return true;
                }
            }
            return false;
        }
        // 2. A trial is no second life: a hit from anyone outside it ends the trial first, and then it is a real fight.
        if (victim instanceof ServerPlayer sp && source != null && source.getEntity() != null && source.getEntity() != sp
                && !isTrialEntity(source.getEntity()) && isRunning(sp)) {
            leave(sp);
            sp.sendSystemMessage(Component.literal("Something outside the trial attacked you.").withStyle(ChatFormatting.RED));
            return false;
        }
        // 3. If victim is a player and attacker (or direct projectile) is someone else's trial foe: cancel it.
        if (victim instanceof ServerPlayer sp && source != null) {
            Entity src = isTrialEntity(source.getEntity()) ? source.getEntity()
                    : isTrialEntity(source.getDirectEntity()) ? source.getDirectEntity() : null;
            if (src != null) {
                var extra = PlayerStore.INSTANCE.extra(src);
                return !extra.hasUUID(OWNER_KEY) || !sp.getUUID().equals(extra.getUUID(OWNER_KEY));
            }
        }
        return false;
    }

    static boolean interceptDeath(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayer p)) return false;
        Session s = SESSIONS.get(p.getUUID());
        if (s == null) return false;
        if (source != null && source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            leaveSilent(p);
            return false;
        }
        p.setHealth(Math.max(1.0f, p.getMaxHealth() * 0.5f));
        p.clearFire();
        p.removeAllEffects();
        if (s.trial == Trial.HOLD_THE_LINE && s.started) {
            int survived = s.activeTicks() / 20;
            finish(p, s, TrialRules.holdScore(survived, 0.0), survived >= 20);
        } else {
            finish(p, s, 0.0, false);
        }
        return true;
    }

    static boolean handleTrialEntityDeath(LivingEntity victim) {
        if (!isTrialEntity(victim)) return false;
        var extra = PlayerStore.INSTANCE.extra(victim);
        if (extra.hasUUID(OWNER_KEY)) {
            UUID ownerId = extra.getUUID(OWNER_KEY);
            Session s = SESSIONS.get(ownerId);
            if (s != null) {
                s.entities.remove(victim.getUUID());
                s.targetIndex.remove(victim.getUUID());
                if (s.started && s.trial == Trial.AGAINST_THE_CLOCK) {
                    ServerPlayer owner = s.level.getServer().getPlayerList().getPlayer(ownerId);
                    if (owner != null) {
                        s.damageDealt = s.damageGoal;
                        finish(owner, s, s.activeSeconds(), true);
                    }
                }
            }
        }
        LIVE_ENTITIES.remove(victim.getUUID());
        victim.discard();
        return true;
    }

    // ------------------------------------------------------------------ helpers

    /** Spawns it grown: no babies or chicken riders, no broken doors, and no help called in that the trial doesn't own. */
    private static void grown(Mob mob, BlockPos at) {
        mob.finalizeSpawn((ServerLevel) mob.level(), mob.level().getCurrentDifficultyAt(at), MobSpawnType.EVENT,
                mob instanceof Zombie ? new Zombie.ZombieGroupData(false, false) : null);
        if (mob.isBaby()) mob.setBaby(false);
        if (mob instanceof Zombie z) z.setCanBreakDoors(false);
        var calls = mob.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
        if (calls != null) calls.setBaseValue(0);
    }

    private static void prepDummy(Mob mob, Vec3 at, UUID owner, String name) {
        mob.moveTo(at.x, at.y, at.z, 0, 0);
        grown(mob, BlockPos.containing(at));
        mob.setNoAi(true);
        mob.setSilent(true);
        mob.setGlowingTag(true);
        mob.skipDropExperience();
        mob.setCustomName(Component.literal(name).withStyle(ChatFormatting.AQUA));
        mob.setCustomNameVisible(true);
        mob.addTag(TAG);
        PlayerStore.INSTANCE.extra(mob).putUUID(OWNER_KEY, owner);
    }

    private static void registerEntity(Session s, Mob mob) {
        mob.addTag(TAG);
        PlayerStore.INSTANCE.extra(mob).putUUID(OWNER_KEY, s.owner);
        s.entities.add(mob.getUUID());
        LIVE_ENTITIES.add(mob.getUUID());
        s.level.addFreshEntity(mob);
    }

    private static void discardEntities(Session s) {
        for (UUID id : s.entities) {
            LIVE_ENTITIES.remove(id);
            Entity e = s.level.getEntity(id);
            if (e != null && !e.isRemoved()) e.discard();
        }
        s.entities.clear();
        s.targetIndex.clear();
        s.rings.clear();
        s.ringPos.clear();
    }

    static CompoundTag saved(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getCompound(SAVE_KEY).copy();
    }

    static void store(ServerPlayer p, CompoundTag tag) {
        PlayerStore.INSTANCE.extra(p).put(SAVE_KEY, tag);
    }
}
