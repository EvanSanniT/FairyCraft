package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Parties;
import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.quest.QuestCatalog.Chapter;
import com.arcaneguilds.quest.QuestCatalog.Kind;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import com.arcaneguilds.quest.StoryArenas.ArenaDef;
import com.arcaneguilds.world.SlowBuild;
import com.mojang.logging.LogUtils;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.ExplosionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Part 1: private story battle copies in {@code arcaneguilds:story}.
 *
 * <p>Only story-chapter {@code defeat} steps whose {@code at} place has a {@code quest_arenas/<place>.json} file use
 * private copies. Places without an arena file, side quests, dailies, weeklies, events, and trials keep their existing
 * shared-world behaviour unchanged.
 *
 * <p>Each slot is {@value StoryBattleRules#SPACING} blocks apart along X ({@value StoryBattleRules#MAX_SLOTS} slots max). Slot builds are spread across
 * ticks with {@link SlowBuild#budget}, one at a time, so the server never stalls however many battles open at once.
 */
public final class StoryBattles {
    private StoryBattles() {}

    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ArcaneGuilds.id("story"));
    static final String HOME = "arcaneguilds.story_home";
    static final String FOE_SLOT = "arcaneguilds.story_battle";
    static final String FOE_TASK = "arcaneguilds.story_task";
    static final String FOE_REMATCH = "arcaneguilds.story_rematch";
    private static final String HALF_BUILT = "half_built";
    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("arcaneguilds_story", java.util.Comparator.comparingLong(ChunkPos::toLong));
    private static final String SLOT_DATA_FILE = "arcaneguilds_story_slots";

    /** Saved record of which arena build & version currently sits in each slot. */
    static final class SlotData extends SavedData {
        private static final Factory<SlotData> FACTORY = new Factory<>(SlotData::new, SlotData::load, null);
        final String[] arenaId = new String[StoryBattleRules.MAX_SLOTS];
        final int[] version = new int[StoryBattleRules.MAX_SLOTS];

        SlotData() {
            for (int i = 0; i < arenaId.length; i++) arenaId[i] = "";
        }

        static SlotData get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, SLOT_DATA_FILE);
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            var list = new ListTag();
            for (int i = 0; i < arenaId.length; i++) {
                var e = new CompoundTag();
                e.putString("id", arenaId[i]);
                e.putInt("v", version[i]);
                list.add(e);
            }
            tag.put("slots", list);
            return tag;
        }

        static SlotData load(CompoundTag tag, HolderLookup.Provider registries) {
            var d = new SlotData();
            var list = tag.getList("slots", Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(list.size(), d.arenaId.length); i++) {
                var e = list.getCompound(i);
                d.arenaId[i] = e.getString("id");
                d.version[i] = e.getInt("v");
            }
            return d;
        }
    }

    /** Parsed block list for spread-across-ticks placement (never stalls a tick past 50 ms). */
    record BlockEntry(int x, int y, int z, BlockState state) {}

    static final class PendingBuild {
        /** Blocks go down exactly as drawn; a lantern must not drop because its beam isn't placed yet. */
        private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        final int slot;
        final ArenaDef arena;
        final BlockPos origin;
        final boolean clearFirst;
        int clearX, clearY, clearZ;
        boolean clearingDone;
        final List<BlockEntry> blocks;
        int blockIdx, joinIdx;
        boolean done;

        PendingBuild(int slot, ArenaDef arena, BlockPos origin, boolean clearFirst, List<BlockEntry> blocks) {
            this.slot = slot;
            this.arena = arena;
            this.origin = origin;
            this.clearFirst = clearFirst;
            this.clearingDone = !clearFirst;
            this.blocks = blocks;
        }

        int percent() {
            int clearTotal = clearFirst ? StoryBattleRules.MAX_WIDTH * StoryBattleRules.MAX_HEIGHT * StoryBattleRules.MAX_LENGTH : 0;
            int placeTotal = Math.max(1, blocks.size());
            int total = clearTotal + placeTotal;
            int doneClear = clearFirst
                    ? (clearingDone ? clearTotal : ((clearX * StoryBattleRules.MAX_HEIGHT + clearY) * StoryBattleRules.MAX_LENGTH + clearZ))
                    : 0;
            return Math.min(100, (int) (((doneClear + blockIdx) * 100L) / Math.max(1, total)));
        }

        private long spent;
        private int ticks;

        boolean step(ServerLevel level, long budgetNanos) {
            long start = System.nanoTime();
            ticks++;
            boolean stands = work(level, start, budgetNanos);
            spent += System.nanoTime() - start;
            return stands;
        }

        private boolean work(ServerLevel level, long start, long budgetNanos) {
            while (!clearingDone) {
                BlockPos pos = origin.offset(clearX, clearY, clearZ);
                if (!level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
                }
                clearZ++;
                if (clearZ >= StoryBattleRules.MAX_LENGTH) {
                    clearZ = 0;
                    clearY++;
                    if (clearY >= StoryBattleRules.MAX_HEIGHT) {
                        clearY = 0;
                        clearX++;
                        if (clearX >= StoryBattleRules.MAX_WIDTH) {
                            clearingDone = true;
                        }
                    }
                }
                if (System.nanoTime() - start >= budgetNanos) return false;
            }
            while (blockIdx < blocks.size()) {
                BlockEntry b = blocks.get(blockIdx++);
                BlockPos pos = origin.offset(b.x, b.y, b.z);
                level.setBlock(pos, b.state, FLAGS);
                if (System.nanoTime() - start >= budgetNanos) return false;
            }
            // Fences, panes, walls and stairs join their neighbours once everything stands.
            while (joinIdx < blocks.size()) {
                BlockEntry b = blocks.get(joinIdx++);
                var block = b.state.getBlock();
                if (!(block instanceof CrossCollisionBlock || block instanceof WallBlock || block instanceof StairBlock)) continue;
                BlockPos pos = origin.offset(b.x, b.y, b.z);
                var joined = Block.updateFromNeighbourShapes(b.state, level, pos);
                if (joined != b.state) level.setBlock(pos, joined, FLAGS);
                if (System.nanoTime() - start >= budgetNanos) return false;
            }
            done = true;
            return true;
        }
    }

    /** A running private story battle (or rematch) in one slot. */
    public static final class Battle {
        public final int slot;
        public final UUID owner;
        public final String questId;
        public final int taskIndex;
        public final String placeId;
        public final ArenaDef arena;
        public final BlockPos origin;
        public final Set<UUID> members = new LinkedHashSet<>(); // everyone accepted/inside this battle
        public final Set<UUID> inside = new LinkedHashSet<>();  // currently inside arcaneguilds:story
        public final Set<UUID> queued = new LinkedHashSet<>();  // waiting for slot build to finish
        public final Map<UUID, Long> invited = new HashMap<>();
        public final List<UUID> foeIds = new ArrayList<>();
        /** A health bar for each boss and mini-boss. */
        final Map<UUID, ServerBossEvent> bars = new HashMap<>();
        /** When each foe was last close to somebody, and when it last saw them. */
        final Map<UUID, long[]> contact = new HashMap<>();
        public final int rematchLevel; // 0 = story battle; 1 = Normal, 2 = Hard, 3 = Nightmare (Part 2B)
        boolean ready;
        boolean started;
        boolean won;
        long startAtTick = -1;
        long winLeaveAtTick = -1;
        long emptySinceTick = -1;
        int killed;
        int needed;
        int scaledFor = 1;
        PendingBuild build;
        /** The arena's blocks, read from its file on a worker thread. */
        CompletableFuture<List<BlockEntry>> reading;

        Battle(int slot, UUID owner, Quest q, int taskIndex, ArenaDef arena, int rematchLevel) {
            this.slot = slot;
            this.owner = owner;
            this.questId = q.id();
            this.taskIndex = taskIndex;
            this.placeId = arena.id();
            this.arena = arena;
            this.origin = new BlockPos(StoryBattleRules.originX(slot), StoryBattleRules.BASE_Y, 0);
            this.members.add(owner);
            this.rematchLevel = rematchLevel;
            Task t = q.tasks().get(taskIndex);
            this.needed = t.need();
        }
    }

    private static final Map<Integer, Battle> BATTLES = new HashMap<>();
    private static final Map<String, UUID> WARP_IDS = new HashMap<>();

    // ------------------------------------------------------------------ lifecycle & events

    public static void init() {
        dev.architectury.registry.ReloadListenerRegistry.register(net.minecraft.server.packs.PackType.SERVER_DATA,
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) StoryArenas::reload);
        dev.architectury.registry.ReloadListenerRegistry.register(net.minecraft.server.packs.PackType.SERVER_DATA,
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) BossRematchRules::reload);
        dev.architectury.registry.ReloadListenerRegistry.register(net.minecraft.server.packs.PackType.SERVER_DATA,
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) StoryFights::reload);

        // Death interception (keep bag & XP, wake at saved home, battle continues for party)
        EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (interceptPlayerDeath(entity, source)) return EventResult.interruptFalse();
            return EventResult.pass();
        });
        // No PvP inside arcaneguilds:story
        EntityEvent.LIVING_HURT.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer && inside(entity.level())
                    && source != null && source.getEntity() instanceof ServerPlayer) {
                return EventResult.interruptFalse();
            }
            return EventResult.pass();
        });
        // No natural mob spawns inside arcaneguilds:story
        EntityEvent.LIVING_CHECK_SPAWN.register((entity, level, x, y, z, type, spawner) -> {
            if (level instanceof Level l && inside(l)
                    && type != MobSpawnType.EVENT && type != MobSpawnType.COMMAND) {
                return EventResult.interruptFalse();
            }
            return EventResult.pass();
        });
        // Block protection inside arcaneguilds:story
        BlockEvent.BREAK.register((world, pos, state, p, xp) ->
                protects(world, p) ? EventResult.interruptFalse() : EventResult.pass());
        BlockEvent.PLACE.register((world, pos, state, entity) ->
                entity != null && protects(world, entity) ? EventResult.interruptFalse() : EventResult.pass());
        ExplosionEvent.DETONATE.register((level, explosion, entities) -> {
            if (inside(level)) explosion.getToBlow().clear();
        });
        TickEvent.SERVER_POST.register(StoryBattles::tick);
        PlayerEvent.PLAYER_JOIN.register(StoryBattles::onJoin);
        PlayerEvent.PLAYER_QUIT.register(StoryBattles::onQuit);
        PlayerEvent.CHANGE_DIMENSION.register((p, from, to) -> {
            if (from.equals(LEVEL) && !to.equals(LEVEL)) onLeftDimension(p);
        });
        LifecycleEvent.SERVER_STOPPING.register(StoryBattles::stopping);
        LifecycleEvent.SERVER_STOPPED.register(s -> reset());
    }

    public static boolean inside(Level level) {
        return level != null && level.dimension() == LEVEL;
    }

    public static boolean contains(Entity e) {
        return e != null && inside(e.level());
    }

    public static boolean protects(Level level, Entity who) {
        return inside(level) && !(who instanceof ServerPlayer p && p.isCreative());
    }

    // ------------------------------------------------------------------ queries

    /** True when {@code q}'s step {@code t} should run in a private story battle copy. */
    public static boolean isInstanced(ServerPlayer p, Quest q, Task t) {
        if (p == null || q == null || t == null) return false;
        if (t.type() != TaskType.DEFEAT || t.at().isBlank()) return false;
        Chapter c = QuestCatalog.active().chapter(q.chapter());
        return StoryBattleRules.isInstanced(c, t, StoryArenas.active().has(t.at()));
    }

    public static boolean isInstanced(Quest q, Task t) {
        if (q == null || t == null || t.type() != TaskType.DEFEAT || t.at().isBlank()) return false;
        Chapter c = QuestCatalog.active().chapter(q.chapter());
        return StoryBattleRules.isInstanced(c, t, StoryArenas.active().has(t.at()));
    }

    public static Battle battleOf(UUID playerId) {
        if (playerId == null) return null;
        for (Battle b : BATTLES.values()) {
            if (b.members.contains(playerId)) return b;
        }
        return null;
    }

    public static Battle battleAtSlot(int slot) {
        return BATTLES.get(slot);
    }

    /** Whether an arena is still going up. */
    public static boolean preparing() {
        for (Battle b : BATTLES.values()) if (!b.ready) return true;
        return false;
    }

    public static int activeCount() {
        return BATTLES.size();
    }

    /** Per-player warp marks sent in {@code writeHud}: {@code 1} = live story battle, {@code 2} = rematch unlocked. */
    public static CompoundTag warpMarks(ServerPlayer p) {
        var out = new CompoundTag();
        var log = Quests.log(p);
        var catalog = QuestCatalog.active();
        var arenas = StoryArenas.active();
        // 1. Live story defeat steps take priority (bright portal)
        for (String qid : log.getCompound("active").getAllKeys()) {
            Quest q = catalog.quest(qid);
            if (q == null) continue;
            int at = Quests.current(q, log.getCompound("active").getIntArray(qid));
            if (at < 0) continue;
            Task t = q.tasks().get(at);
            if (isInstanced(q, t)) out.putInt(t.at(), 1);
        }
        // 2. Finished story boss/miniboss quests show dimmer rematch portal (Part 2B hooks into this!)
        for (String qid : log.getCompound("done").getAllKeys()) {
            Quest q = catalog.quest(qid);
            if (q == null) continue;
            Chapter c = catalog.chapter(q.chapter());
            if (c == null || c.kind() != Kind.STORY) continue;
            for (Task t : q.tasks()) {
                if (t.type() == TaskType.DEFEAT && (t.role() == Role.BOSS || t.role() == Role.MINIBOSS)
                        && arenas.has(t.at()) && !out.contains(t.at())) {
                    out.putInt(t.at(), 2);
                }
            }
        }
        for (var d : Dungeon.ALL) if (d.refusal(p) == null) out.putInt(d.place(), 2);
        return out;
    }

    // ------------------------------------------------------------------ starting & joining

    /** Called when {@code p} right-clicks a {@link StoryWarp} at {@code placeId}. */
    public static boolean onWarpClick(ServerPlayer p, String placeId) {
        if (p == null || placeId == null || placeId.isBlank()) return false;
        var dungeon = Dungeon.at(placeId);
        if (dungeon != null) return dungeon.open(p);
        // 1. Check live story defeat step at this place
        var live = findLiveStep(p, placeId);
        if (live != null) {
            return startOrRejoin(p, live.quest, live.taskIndex, placeId, 0) >= 0;
        }
        // 2. Check finished story boss/miniboss quest here (Part 2B rematch window)
        var rematch = findRematchQuest(p, placeId);
        if (rematch != null) {
            return BossRematches.openWindow(p, placeId);
        }
        return false;
    }

    record LiveStep(Quest quest, int taskIndex) {}

    static LiveStep findLiveStep(ServerPlayer p, String placeId) {
        var log = Quests.log(p);
        var catalog = QuestCatalog.active();
        for (String qid : log.getCompound("active").getAllKeys()) {
            Quest q = catalog.quest(qid);
            if (q == null) continue;
            int at = Quests.current(q, log.getCompound("active").getIntArray(qid));
            if (at < 0) continue;
            Task t = q.tasks().get(at);
            if (placeId.equals(t.at()) && isInstanced(q, t)) {
                return new LiveStep(q, at);
            }
        }
        return null;
    }

    static LiveStep findRematchQuest(ServerPlayer p, String placeId) {
        var log = Quests.log(p);
        var catalog = QuestCatalog.active();
        for (String qid : log.getCompound("done").getAllKeys()) {
            Quest q = catalog.quest(qid);
            if (q == null) continue;
            Chapter c = catalog.chapter(q.chapter());
            if (c == null || c.kind() != Kind.STORY) continue;
            for (int i = 0; i < q.tasks().size(); i++) {
                Task t = q.tasks().get(i);
                if (placeId.equals(t.at()) && t.type() == TaskType.DEFEAT
                        && (t.role() == Role.BOSS || t.role() == Role.MINIBOSS)) {
                    return new LiveStep(q, i);
                }
            }
        }
        return null;
    }

    /**
     * Claims a private slot (or rejoins the player's running battle), queues arena construction if needed, and invites
     * eligible {@code /party} mates anywhere in the world. Returns the slot index, or -1 if refused/full.
     */
    public static int startOrRejoin(ServerPlayer owner, Quest q, int taskIndex, String placeId, int rematchLevel) {
        ArenaDef arena = StoryArenas.active().get(placeId);
        if (arena == null) return -1;
        String refuse = Arena.storyRefusal(owner);
        if (refuse != null) {
            owner.sendSystemMessage(Component.literal("You cannot enter right now (" + refuse + ").").withStyle(ChatFormatting.RED));
            return -1;
        }
        Battle existing = battleOf(owner.getUUID());
        if (existing != null) {
            if (existing.questId.equals(q.id()) && existing.taskIndex == taskIndex && existing.rematchLevel == rematchLevel) {
                enterSlot(owner, existing);
                return existing.slot;
            }
            owner.sendSystemMessage(Component.literal("Finish or leave your current story battle first (/quests leave).")
                    .withStyle(ChatFormatting.RED));
            return -1;
        }
        ServerLevel storyLevel = owner.server.getLevel(LEVEL);
        if (storyLevel == null) {
            owner.sendSystemMessage(Component.literal("Story battle dimension is unavailable.").withStyle(ChatFormatting.RED));
            return -1;
        }
        int slot = freeSlot(storyLevel);
        if (slot < 0) {
            LINE.put(owner.getUUID(), new InLine(q, taskIndex, placeId, rematchLevel, owner.level().dimension(), owner.position()));
            owner.sendSystemMessage(Component.literal(StoryBattleRules.ALL_BUSY).withStyle(ChatFormatting.GOLD));
            return -1;
        }

        LINE.remove(owner.getUUID());
        Battle b = new Battle(slot, owner.getUUID(), q, taskIndex, arena, rematchLevel);
        BATTLES.put(slot, b);
        hold(storyLevel, slot, true);
        prepareAndQueue(storyLevel, b, owner);

        // Invite eligible /party mates anywhere in the world (never teleport without clicking!)
        long now = owner.server.overworld().getGameTime();
        int invitedCount = 0;
        for (ServerPlayer mate : Parties.mates(owner)) {
            if (invitedCount >= StoryBattleRules.MAX_PLAYERS - 1) break;
            if (mate == owner || Arena.storyRefusal(mate) != null) continue;
            if (battleOf(mate.getUUID()) != null) continue;
            boolean eligible = rematchLevel == 0
                    ? (isOnStep(mate, q.id(), taskIndex) || Quests.done(mate, q.id()))
                    : Dungeon.of(b) != null ? Dungeon.of(b).refusal(mate) == null : BossRematches.canJoin(mate, q.id(), rematchLevel);
            if (!eligible) continue;
            b.invited.put(mate.getUUID(), now + StoryBattleRules.INVITE_TICKS);
            String ownerName = owner.getGameProfile().getName();
            String cmd = "/quests join " + ownerName;
            mate.sendSystemMessage(Component.literal(ownerName + " is entering " + arena.title() + " for " + q.title() + ". ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("[Join battle]").withStyle(s -> s.withColor(ChatFormatting.AQUA).withBold(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(cmd))))));
            invitedCount++;
        }
        if (invitedCount > 0) {
            owner.sendSystemMessage(Component.literal("Invited " + invitedCount + " party "
                    + (invitedCount == 1 ? "mate" : "mates") + " (60 s to join).").withStyle(ChatFormatting.GRAY));
        }
        return slot;
    }

    private static int freeSlot(ServerLevel storyLevel) {
        boolean[] busy = new boolean[StoryBattleRules.MAX_SLOTS];
        for (int k : BATTLES.keySet()) if (k >= 0 && k < busy.length) busy[k] = true;
        for (ServerPlayer sp : storyLevel.players()) {
            int k = StoryBattleRules.slotAt(sp.getX());
            if (k >= 0 && k < busy.length) busy[k] = true;
        }
        return StoryBattleRules.freeSlot(busy);
    }

    /** Somebody who found every arena busy, in the order they came. */
    private record InLine(Quest quest, int taskIndex, String placeId, int rematchLevel,
                          net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> level, net.minecraft.world.phys.Vec3 at) {}

    private static final Map<UUID, InLine> LINE = new java.util.LinkedHashMap<>();
    /** How far somebody in line may walk off. */
    private static final double LINE_RANGE = 24;

    /** Once a second: lets the first in line in when an arena is free. */
    private static void line(MinecraftServer server) {
        for (var e : List.copyOf(LINE.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            InLine l = e.getValue();
            if (p == null || !p.isAlive() || p.level().dimension() != l.level || p.position().distanceTo(l.at) > LINE_RANGE) {
                LINE.remove(e.getKey());
                if (p != null) p.sendSystemMessage(Component.literal("You left the line for the story battle.").withStyle(ChatFormatting.GRAY));
                continue;
            }
            if (freeSlot(server.getLevel(LEVEL)) < 0) return;
            LINE.remove(e.getKey());
            startOrRejoin(p, l.quest, l.taskIndex, l.placeId, l.rematchLevel);
            return;
        }
    }

    /** {@code /quests join <owner>}: accepts a party mate's invitation to their running story battle. */
    public static boolean join(ServerPlayer p, ServerPlayer owner) {
        if (p == null || owner == null) return false;
        Battle b = battleOf(owner.getUUID());
        if (b == null || !b.owner.equals(owner.getUUID())) {
            p.sendSystemMessage(Component.literal(StoryBattleRules.NO_BATTLE).withStyle(ChatFormatting.RED));
            return false;
        }
        long now = p.server.overworld().getGameTime();
        String no = StoryBattleRules.joinRefusal(b.members.contains(p.getUUID()), b.invited.containsKey(p.getUUID()),
                now, b.invited.getOrDefault(p.getUUID(), 0L), b.members.size());
        if (no == null && Dungeon.of(b) != null) no = Dungeon.of(b).refusal(p);
        if (no == null && b.rematchLevel > 0) no = BossRematches.refusal(p, b.questId, b.rematchLevel);
        if (no == null && Arena.storyRefusal(p) != null) no = "You cannot join right now (" + Arena.storyRefusal(p) + ").";
        if (no == null && battleOf(p.getUUID()) != null && battleOf(p.getUUID()) != b)
            no = "Leave your current story battle first (/quests leave).";
        if (no != null) {
            p.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
            return false;
        }
        boolean wasMember = b.members.contains(p.getUUID());
        b.members.add(p.getUUID());
        b.invited.remove(p.getUUID());
        b.emptySinceTick = -1;
        if (!wasMember && b.started) rescaleBossForLateJoin(p.server.getLevel(LEVEL), b);
        enterSlot(p, b);
        return true;
    }

    private static void prepareAndQueue(ServerLevel storyLevel, Battle b, ServerPlayer owner) {
        SlotData data = SlotData.get(storyLevel.getServer());
        boolean matches = b.arena.id().equals(data.arenaId[b.slot]) && data.version[b.slot] >= b.arena.version();
        if (matches && !storyLevel.getBlockState(b.origin.offset(b.arena.playerSpawn()).below()).isAir()) {
            b.ready = true;
            enterSlot(owner, b);
            return;
        }
        b.reading = CompletableFuture.supplyAsync(() -> loadStructureBlocks(storyLevel, b.arena.structure()),
                net.minecraft.Util.backgroundExecutor());
        b.queued.add(owner.getUUID());
        owner.displayClientMessage(Component.literal("Preparing " + b.arena.title() + "... 0%"), true);
    }

    /** Keeps a slot's chunks loaded while a battle uses it, or lets them go. */
    private static void hold(ServerLevel level, int slot, boolean on) {
        for (ChunkPos c : chunks(slot)) {
            if (on) level.getChunkSource().addRegionTicket(TICKET, c, 2, c);
            else level.getChunkSource().removeRegionTicket(TICKET, c, 2, c);
        }
    }

    private static List<ChunkPos> chunks(int slot) {
        int x0 = StoryBattleRules.originX(slot) >> 4;
        var out = new ArrayList<ChunkPos>();
        for (int x = 0; x <= (StoryBattleRules.MAX_WIDTH - 1) >> 4; x++)
            for (int z = 0; z <= (StoryBattleRules.MAX_LENGTH - 1) >> 4; z++) out.add(new ChunkPos(x0 + x, z));
        return out;
    }

    /** Once the arena is read and its land is loaded, its building can start. */
    private static void startBuild(ServerLevel storyLevel, Battle b) {
        if (!b.reading.isDone()) return;
        for (ChunkPos c : chunks(b.slot)) if (!storyLevel.isPositionEntityTicking(c.getWorldPosition())) return;
        SlotData data = SlotData.get(storyLevel.getServer());
        List<BlockEntry> entries = b.reading.join();
        b.reading = null;
        if (entries.isEmpty()) {
            LOGGER.error("Story arena structure {} missing or empty; building fallback floor", b.arena.structure());
            // Ensure spawnable fallback platform so a missing template never strands/drops a player
            entries = new ArrayList<>();
            BlockPos ps = b.arena.playerSpawn();
            BlockPos bs = b.arena.bossSpawn();
            int minX = Math.min(ps.getX(), bs.getX()) - 6;
            int maxX = Math.max(ps.getX(), bs.getX()) + 6;
            int minZ = Math.min(ps.getZ(), bs.getZ()) - 6;
            int maxZ = Math.max(ps.getZ(), bs.getZ()) + 6;
            int fy = Math.max(0, ps.getY() - 1);
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    entries.add(new BlockEntry(x, fy, z, Blocks.STONE_BRICKS.defaultBlockState()));
                }
            }
        }
        boolean clearFirst = !data.arenaId[b.slot].isBlank();
        b.build = new PendingBuild(b.slot, b.arena, b.origin, clearFirst, entries);
        // Until it stands, the slot is noted as half built: if the server stops now, the next battle clears it first.
        data.arenaId[b.slot] = HALF_BUILT;
        data.version[b.slot] = 0;
        data.setDirty();
    }

    private static List<BlockEntry> loadStructureBlocks(ServerLevel level, ResourceLocation id) {
        ResourceLocation path = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "structure/" + id.getPath() + ".nbt");
        try {
            var res = level.getServer().getResourceManager().getResource(path);
            if (res.isEmpty()) return List.of();
            try (InputStream in = res.get().open()) {
                CompoundTag root = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
                var paletteTag = root.getList("palette", Tag.TAG_COMPOUND);
                var lookup = level.holderLookup(Registries.BLOCK);
                List<BlockState> palette = new ArrayList<>(paletteTag.size());
                for (int i = 0; i < paletteTag.size(); i++) {
                    palette.add(NbtUtils.readBlockState(lookup, paletteTag.getCompound(i)));
                }
                var blocksTag = root.getList("blocks", Tag.TAG_COMPOUND);
                List<BlockEntry> out = new ArrayList<>(blocksTag.size());
                for (int i = 0; i < blocksTag.size(); i++) {
                    CompoundTag bt = blocksTag.getCompound(i);
                    var posList = bt.getList("pos", Tag.TAG_INT);
                    int stateIdx = bt.getInt("state");
                    if (stateIdx >= 0 && stateIdx < palette.size()) {
                        BlockState st = palette.get(stateIdx);
                        if (!st.isAir()) {
                            out.add(new BlockEntry(posList.getInt(0), posList.getInt(1), posList.getInt(2), st));
                        }
                    }
                }
                return out;
            }
        } catch (Exception ex) {
            LOGGER.error("Failed to read story arena NBT {}: {}", path, ex.toString());
            return List.of();
        }
    }

    static void enterSlot(ServerPlayer p, Battle b) {
        if (!b.ready) {
            b.queued.add(p.getUUID());
            p.displayClientMessage(Component.literal("Preparing " + b.arena.title() + "... "
                    + (b.build == null ? 0 : b.build.percent()) + "%"), true);
            return;
        }
        ServerLevel storyLevel = p.server.getLevel(LEVEL);
        if (storyLevel == null) return;
        rememberHome(p);
        BlockPos sp = b.origin.offset(b.arena.playerSpawn());
        BlockPos bp = b.origin.offset(b.arena.bossSpawn());
        float yaw = (float) Math.toDegrees(Math.atan2(-(bp.getX() - sp.getX()), bp.getZ() - sp.getZ()));
        p.fallDistance = 0;
        p.teleportTo(storyLevel, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, yaw, 0);
        sendTime(p, b);
        if (!b.started) {                               // everybody starts a fight fresh; coming back to one doesn't heal
            p.setHealth(p.getMaxHealth());
            var magic = PlayerStore.INSTANCE.magic(p);
            magic.regen(magic.maxMana());
        }
        b.inside.add(p.getUUID());
        b.queued.remove(p.getUUID());
        b.emptySinceTick = -1;
        if (!b.started && b.startAtTick < 0) {
            b.startAtTick = storyLevel.getServer().getTickCount() + StoryBattleRules.START_DELAY_TICKS;
            p.displayClientMessage(Component.literal(b.arena.title() + " — battle begins in 3 s!"), true);
            storyLevel.playSound(null, sp, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1f, 1f);
        }
    }

    /** The arena's own hour, standing still. The server tells everyone the world's time once a second, so this follows each time. */
    private static void sendTime(ServerPlayer p, Battle b) {
        if (p.connection == null) return;
        p.connection.send(new ClientboundSetTimePacket(p.serverLevel().getGameTime(), Math.max(1, b.arena.timeOfDay()), false));
    }

    private static boolean isOnStep(ServerPlayer p, String questId, int taskIndex) {
        if (!Quests.active(p, questId)) return false;
        Quest q = QuestCatalog.active().quest(questId);
        return q != null && Quests.current(q, Quests.progress(p, questId)) == taskIndex;
    }

    // ------------------------------------------------------------------ ticking

    static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        ServerLevel storyLevel = server.getLevel(LEVEL);
        if (now % 20 == 0) ensureWarps(server);
        if (storyLevel != null && now % 20 == 0 && !LINE.isEmpty()) line(server);
        if (storyLevel == null || BATTLES.isEmpty()) return;

        long buildUntil = System.nanoTime() + SlowBuild.budget(server.getAverageTickTimeNanos());
        for (Battle b : new ArrayList<>(BATTLES.values())) {
            if (b.reading != null) startBuild(storyLevel, b);
            // 1. Spread-across-ticks arena construction: every battle shares one tick's budget
            if (!b.ready) {
                long left = buildUntil - System.nanoTime();
                boolean finished = b.build != null && left > 0 && b.build.step(storyLevel, left);
                if (finished) {
                    LOGGER.debug("Raised story arena {} in slot {}: {} blocks, {} ms of work over {} ticks", b.arena.id(),
                            b.slot, b.build.blocks.size(), b.build.spent / 1_000_000, b.build.ticks);
                    SlotData data = SlotData.get(server);
                    data.arenaId[b.slot] = b.arena.id();
                    data.version[b.slot] = b.arena.version();
                    data.setDirty();
                    b.build = null;
                    b.ready = true;
                    for (UUID id : new ArrayList<>(b.queued)) {
                        ServerPlayer sp = server.getPlayerList().getPlayer(id);
                        if (sp != null) enterSlot(sp, b);
                    }
                } else if (now % 10 == 0) {
                    int pct = b.build == null ? 0 : b.build.percent();
                    for (UUID id : new ArrayList<>(b.queued)) {
                        ServerPlayer sp = server.getPlayerList().getPlayer(id);
                        if (sp != null) sp.displayClientMessage(
                                Component.literal("Preparing " + b.arena.title() + "... " + pct + "%"), true);
                    }
                }
                continue;
            }

            // 2. Refresh inside set & catch players falling out of the build
            b.inside.removeIf(id -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                return sp == null || sp.isRemoved() || !sp.isAlive() || sp.serverLevel() != storyLevel
                        || StoryBattleRules.slotAt(sp.getX()) != b.slot;
            });
            for (UUID id : b.inside) {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp != null && now % 20 == 0) sendTime(sp, b);
                if (sp != null && sp.getY() < b.origin.getY() - 6) {
                    BlockPos ps = b.origin.offset(b.arena.playerSpawn());
                    sp.fallDistance = 0;
                    sp.teleportTo(storyLevel, ps.getX() + 0.5, ps.getY(), ps.getZ() + 0.5, sp.getYRot(), sp.getXRot());
                }
            }

            // 3. Countdown to foe spawn
            if (b.ready && !b.started && b.startAtTick >= 0 && now >= b.startAtTick) {
                b.started = true;
                spawnBattleFoes(storyLevel, b);
            }

            showBars(storyLevel, b);
            BossFights.tick(storyLevel, b);
            if (Dungeon.of(b) != null && b.started && !b.won) Dungeon.of(b).tick(storyLevel, b, now);
            if (now % 10 == 0 && b.started && !b.won) for (UUID id : b.foeIds)
                if (storyLevel.getEntity(id) instanceof Mob foe && foe.isAlive()) closeIn(storyLevel, b, foe, now);

            // 4. Win return timer (8 seconds)
            if (b.won && b.winLeaveAtTick >= 0 && now >= b.winLeaveAtTick) {
                end(server, b.slot);
                continue;
            }

            // 5. Empty grace timer (30 seconds)
            if (b.ready && !b.won) {
                if (b.inside.isEmpty()) {
                    if (b.emptySinceTick < 0) b.emptySinceTick = now;
                    else if (StoryBattleRules.emptyTimedOut(b.emptySinceTick, now)) {
                        end(server, b.slot);
                    }
                } else {
                    b.emptySinceTick = -1;
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void spawnBattleFoes(ServerLevel level, Battle b) {
        if (Dungeon.of(b) != null) {
            Dungeon.of(b).begin(level, b);
            return;
        }
        Quest q = QuestCatalog.active().quest(b.questId);
        if (q == null || b.taskIndex < 0 || b.taskIndex >= q.tasks().size()) return;
        b.scaledFor = Math.max(1, b.members.size());
        List<Integer> group = new ArrayList<>();
        group.add(b.taskIndex);
        Task firstTask = q.tasks().get(b.taskIndex);
        for (int nextIdx = b.taskIndex + 1; nextIdx < q.tasks().size(); nextIdx++) {
            Task nt = q.tasks().get(nextIdx);
            if (nt.together() && nt.type() == TaskType.DEFEAT && nt.at().equals(firstTask.at())) {
                group.add(nextIdx);
            } else {
                break;
            }
        }
        int totalNeeded = 0;
        int spawnOffset = 0;
        for (int taskIdx : group) {
            Task t = q.tasks().get(taskIdx);
            int count = t.need();
            totalNeeded += count;
            for (int i = 0; i < count; i++) {
                BlockPos local = (t.role() == Role.BOSS || t.role() == Role.MINIBOSS) && spawnOffset == 0
                        ? b.arena.bossSpawn()
                        : b.arena.minionSpawn(spawnOffset);
                spawnOffset++;
                BlockPos worldAt = b.origin.offset(local);
                Mob foe = Quests.spawnFoe(level, t, q, b.owner, worldAt);
                if (foe == null) continue;
                foe.moveTo(worldAt.getX() + 0.5, worldAt.getY(), worldAt.getZ() + 0.5, foe.getYRot(), 0);
                var body = (EntityType<? extends LivingEntity>) foe.getType();
                StoryFights.arm(foe, DefaultAttributes.getSupplier(body).getBaseValue(Attributes.MAX_HEALTH),
                        Quests.foeRating(level.getServer().getPlayerList().getPlayer(b.owner), q), t.role(), b.scaledFor);
                if (b.rematchLevel > 1) {
                    applyRematchStats(foe, b.rematchLevel);
                }
                var extra = PlayerStore.INSTANCE.extra(foe);
                extra.putInt(FOE_SLOT, b.slot);
                extra.putInt(FOE_TASK, taskIdx);
                if (b.rematchLevel > 0) extra.putInt(FOE_REMATCH, b.rematchLevel);
                b.foeIds.add(foe.getUUID());
                if (t.role() != Role.MINION) b.bars.put(foe.getUUID(), new OverheadBar(foe, foe.getName(),
                        t.role() == Role.BOSS ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW,
                        BossEvent.BossBarOverlay.NOTCHED_10));
            }
        }
        b.needed = Math.max(1, totalNeeded);
        BossFights.begin(level, b);
        level.playSound(null, b.origin.offset(b.arena.bossSpawn()), SoundEvents.RAID_HORN.value(),
                SoundSource.HOSTILE, 0.9f, 1.0f);
    }

    /** A foe is close within this many blocks, and comes closer after this many ticks out of sight, or out of reach. */
    private static final double CLOSE = 6;
    private static final int OUT_OF_SIGHT = 160, OUT_OF_REACH = 280;

    /**
     * Brings a foe that can't get to anybody (a wall, a ledge, a roof between them) to open ground near the closest mage,
     * so no fight stands still and nobody wins one from a spot their foe can't reach.
     */
    private static void closeIn(ServerLevel level, Battle b, Mob foe, long now) {
        ServerPlayer near = null;
        for (UUID id : b.inside) {
            var p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null && !p.isSpectator() && !p.isCreative()
                    && (near == null || foe.distanceToSqr(p) < foe.distanceToSqr(near))) near = p;
        }
        if (near == null) return;
        if (foe.getTarget() == null) foe.setTarget(near);
        long[] last = b.contact.computeIfAbsent(foe.getUUID(), k -> new long[]{now, now});
        if (foe.distanceTo(near) < CLOSE + foe.getBbWidth() / 2 && foe.hasLineOfSight(near)) last[0] = last[1] = now;
        else if (foe.hasLineOfSight(near)) last[1] = now;
        boolean fell = foe.getY() < b.origin.getY() - 3;
        if (!fell && now - last[1] < OUT_OF_SIGHT && now - last[0] < OUT_OF_REACH || QuestFoeAi.windingUp(foe) || !near.onGround()) return;
        var at = openGround(level, foe, near);
        if (at == null) return;
        last[0] = last[1] = now;
        for (Vec3 puff : List.of(foe.position(), at))
            level.sendParticles(ParticleTypes.CLOUD, puff.x, puff.y + foe.getBbHeight() / 2, puff.z, 24,
                    foe.getBbWidth() / 2, foe.getBbHeight() / 3, foe.getBbWidth() / 2, .05);
        foe.teleportTo(at.x, at.y, at.z);
        foe.setDeltaMovement(Vec3.ZERO);
        foe.resetFallDistance();
        foe.getNavigation().stop();
        level.playSound(null, BlockPos.containing(at), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, .8f, .8f);
    }

    /** A place a few blocks from {@code p} where {@code foe} has room to stand and sees them, or null. */
    private static Vec3 openGround(ServerLevel level, Mob foe, ServerPlayer p) {
        double turn = foe.getRandom().nextDouble() * Math.PI * 2;
        for (double far : new double[]{5, 7, 3.5}) for (int i = 0; i < 12; i++) {
            double a = turn + i * Math.PI / 6, r = far + foe.getBbWidth() / 2;
            for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3}) {
                var at = Vec3.atBottomCenterOf(BlockPos.containing(p.getX() + Math.cos(a) * r, p.getY() + dy, p.getZ() + Math.sin(a) * r));
                var under = BlockPos.containing(at.x, at.y - .5, at.z);
                if (!level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)
                        || !level.noCollision(foe, foe.getDimensions(foe.getPose()).makeBoundingBox(at))) continue;
                var clear = level.clip(new ClipContext(at.add(0, foe.getEyeHeight(), 0), p.getEyePosition(),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, foe));
                if (clear.getType() == HitResult.Type.MISS) return at;
            }
        }
        return null;
    }

    /** How many boss bars a player sees now (tests). */
    public static int barsFor(ServerPlayer p) {
        return (int) BATTLES.values().stream().flatMap(b -> b.bars.values().stream()).filter(b -> b.getPlayers().contains(p)).count();
    }

    /** Everyone inside sees how much of each boss is left. */
    private static void showBars(ServerLevel level, Battle b) {
        for (var it = b.bars.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            var bar = e.getValue();
            if (!(level.getEntity(e.getKey()) instanceof Mob foe) || !foe.isAlive()) {
                bar.removeAllPlayers();
                it.remove();
                continue;
            }
            bar.setProgress(Math.clamp(foe.getHealth() / foe.getMaxHealth(), 0, 1));
            for (var p : List.copyOf(bar.getPlayers())) if (!b.inside.contains(p.getUUID())) bar.removePlayer(p);
            for (UUID id : b.inside) {
                var p = level.getServer().getPlayerList().getPlayer(id);
                if (p != null) bar.addPlayer(p);
            }
        }
    }

    private static void applyRematchStats(Mob foe, int level) {
        var def = BossRematchRules.active().level(level);
        StoryFights.moreHealth(foe, def.hpMult());
        foe.setHealth(foe.getMaxHealth());
        var dmg = foe.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.setBaseValue(dmg.getBaseValue() * def.damageMult());
        }
    }

    private static void rescaleBossForLateJoin(ServerLevel level, Battle b) {
        if (level == null) return;
        int newCount = Math.min(StoryBattleRules.MAX_PLAYERS, b.members.size());
        if (newCount <= b.scaledFor) return;
        double mult = FairFights.partyHealthMult(newCount) / FairFights.partyHealthMult(b.scaledFor);
        b.scaledFor = newCount;
        for (UUID fid : b.foeIds) {
            if (level.getEntity(fid) instanceof Mob mob && mob.isAlive()) {
                String roleStr = PlayerStore.INSTANCE.extra(mob).getString(QuestFoeAi.FOE_ROLE);
                if ("BOSS".equals(roleStr) || "MINIBOSS".equals(roleStr)) StoryFights.moreHealth(mob, mult); // never heals!
            }
        }
    }

    // ------------------------------------------------------------------ combat & win

    /** Called by {@code Quests.onDeath} when a foe carrying {@value #FOE_SLOT} dies. */
    static void onFoeDeath(LivingEntity victim, DamageSource source) {
        if (victim == null || victim.getServer() == null) return;
        int slot = PlayerStore.INSTANCE.extra(victim).getInt(FOE_SLOT);
        Battle b = BATTLES.get(slot);
        if (b == null) return;
        b.foeIds.remove(victim.getUUID());
        if (b.won) return;
        if (Dungeon.of(b) != null) {
            Dungeon.of(b).fell(b, victim);
            return;
        }

        b.killed++;
        Quest q = QuestCatalog.active().quest(b.questId);
        // Credit goes ONLY to players currently inside THIS battle slot
        if (q != null && b.rematchLevel == 0) {
            int taskIdx = PlayerStore.INSTANCE.extra(victim).contains(FOE_TASK)
                    ? PlayerStore.INSTANCE.extra(victim).getInt(FOE_TASK)
                    : b.taskIndex;
            for (UUID pid : new ArrayList<>(b.inside)) {
                ServerPlayer sp = victim.getServer().getPlayerList().getPlayer(pid);
                if (sp == null) continue;
                if (Quests.active(sp, q.id())) {
                    Quests.advance(sp, q, taskIdx, 1);
                }
            }
        }
        if (b.killed >= b.needed || b.foeIds.isEmpty()) {
            b.won = true;
            b.winLeaveAtTick = victim.getServer().getTickCount() + StoryBattleRules.WIN_DELAY_TICKS;
            for (UUID pid : new ArrayList<>(b.inside)) {
                ServerPlayer sp = victim.getServer().getPlayerList().getPlayer(pid);
                if (sp == null) continue;
                if (q != null && b.rematchLevel > 0) {
                    BossRematches.onWin(sp, q, b.rematchLevel);
                    com.arcaneguilds.magic.cosmetic.SpellStyles.rematch(sp, b.rematchLevel, sp.getHealth() / sp.getMaxHealth());
                    BossFights.win(sp, b);
                }
                com.arcaneguilds.pet.MysteryEggs.beatBoss(sp);
                sp.sendSystemMessage(Component.literal("Victory! Returning home in 8 seconds (/quests leave to leave now).")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        SoundSource.PLAYERS, 0.9f, 1.0f);
            }
        }
    }

    /** A health bar for a dungeon's big monster. */
    static void bar(Battle b, Mob foe, boolean boss) {
        b.bars.put(foe.getUUID(), new OverheadBar(foe, foe.getDisplayName(), boss ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW,
                BossEvent.BossBarOverlay.NOTCHED_10));
    }

    /** A dungeon has paid; everyone goes home soon. */
    static void wonDungeon(MinecraftServer server, Battle b) {
        b.won = true;
        b.winLeaveAtTick = server.getTickCount() + StoryBattleRules.WIN_DELAY_TICKS;
        for (UUID id : b.inside) {
            var p = server.getPlayerList().getPlayer(id);
            if (p != null) p.sendSystemMessage(Component.literal("Returning home in 8 seconds (/quests leave to leave now).").withStyle(ChatFormatting.GOLD));
        }
    }

    // ------------------------------------------------------------------ leaving & cleanup

    /** {@code /quests leave}: exits the player's current story battle and returns them home. */
    public static boolean leave(ServerPlayer p) {
        if (p == null) return false;
        Battle b = battleOf(p.getUUID());
        boolean inDim = contains(p);
        if (b == null && !inDim) return false;
        if (b != null) {
            b.inside.remove(p.getUUID());
            b.queued.remove(p.getUUID());
            b.members.remove(p.getUUID());
        }
        restoreHome(p);
        if (b != null && b.inside.isEmpty() && b.queued.isEmpty()) {
            if (b.won) end(p.server, b.slot);
            else b.emptySinceTick = p.server.getTickCount();
        }
        return true;
    }

    /** Ends a battle slot immediately: sends everyone inside home, discards all foes, frees the slot. */
    public static void end(MinecraftServer server, int slot) {
        Battle b = BATTLES.remove(slot);
        ServerLevel storyLevel = server.getLevel(LEVEL);
        if (storyLevel == null) return;
        if (b != null) {
            hold(storyLevel, slot, false);
            BossFights.end(storyLevel, b);
            if (Dungeon.of(b) != null) Dungeon.of(b).end(storyLevel, b);
            b.bars.values().forEach(ServerBossEvent::removeAllPlayers);
            b.bars.clear();
        }
        BlockPos origin = b != null ? b.origin : new BlockPos(StoryBattleRules.originX(slot), StoryBattleRules.BASE_Y, 0);
        if (b != null) {
            for (UUID fid : new ArrayList<>(b.foeIds)) {
                Entity foe = storyLevel.getEntity(fid);
                if (foe != null && !foe.isRemoved()) foe.discard();
            }
        }
        // Defensive sweep: discard any foe tagged for this slot even if battle already ended or UUID drifted
        var slotBox = new AABB(origin).expandTowards(StoryBattleRules.MAX_WIDTH, StoryBattleRules.MAX_HEIGHT, StoryBattleRules.MAX_LENGTH).inflate(8);
        for (Mob stray : storyLevel.getEntitiesOfClass(Mob.class, slotBox,
                m -> PlayerStore.INSTANCE.extra(m).contains(FOE_SLOT)
                        && PlayerStore.INSTANCE.extra(m).getInt(FOE_SLOT) == slot)) {
            stray.discard();
        }
        for (ServerPlayer sp : new ArrayList<>(storyLevel.players())) {
            if (StoryBattleRules.slotAt(sp.getX()) == slot || (b != null && b.inside.contains(sp.getUUID()))) {
                restoreHome(sp);
            }
        }
        if (b != null) {
            b.foeIds.clear();
            b.inside.clear();
            b.queued.clear();
            b.members.clear();
        }
    }

    static boolean interceptPlayerDeath(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayer p) || !contains(p)) return false;
        Battle b = battleOf(p.getUUID());
        if (source != null && source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (b != null) {
                b.inside.remove(p.getUUID());
                b.members.remove(p.getUUID());
            }
            return false;
        }
        // Keep bag & XP, wake at saved home; warp stays so they can try again!
        p.setHealth(p.getMaxHealth());
        p.clearFire();
        p.removeAllEffects();
        if (b != null) {
            if (Dungeon.of(b) != null) Dungeon.of(b).down(p, b);
            b.inside.remove(p.getUUID());
            b.members.remove(p.getUUID());
            if (b.inside.isEmpty()) b.emptySinceTick = p.server.getTickCount();
        }
        restoreHome(p);
        p.sendSystemMessage(Component.literal("You fell in the story battle and woke safely outside. Your items and XP are safe — use the warp to try again.")
                .withStyle(ChatFormatting.YELLOW));
        return true;
    }

    private static void onJoin(ServerPlayer p) {
        if (contains(p) && battleOf(p.getUUID()) == null) {
            restoreHome(p);
            p.sendSystemMessage(Component.literal("Your story battle ended while you were away. Welcome back.")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    private static void onQuit(ServerPlayer p) {
        Battle b = battleOf(p.getUUID());
        if (b != null) {
            b.inside.remove(p.getUUID());
            b.queued.remove(p.getUUID());
            b.members.remove(p.getUUID());
            if (b.inside.isEmpty()) b.emptySinceTick = p.server.getTickCount();
        }
        if (contains(p)) {
            restoreHome(p);
        }
    }

    private static void onLeftDimension(ServerPlayer p) {
        Battle b = battleOf(p.getUUID());
        if (b != null) {
            b.inside.remove(p.getUUID());
            b.queued.remove(p.getUUID());
            b.members.remove(p.getUUID());
            if (b.inside.isEmpty()) b.emptySinceTick = p.server.getTickCount();
        }
        PlayerStore.INSTANCE.extra(p).remove(HOME);
    }

    private static void stopping(MinecraftServer server) {
        for (int slot : new ArrayList<>(BATTLES.keySet())) {
            end(server, slot);
        }
        ServerLevel storyLevel = server.getLevel(LEVEL);
        if (storyLevel != null) {
            for (ServerPlayer sp : new ArrayList<>(storyLevel.players())) {
                restoreHome(sp);
            }
        }
        reset();
    }

    public static void reset() {
        BATTLES.clear();
        BossFights.reset();
        Dungeon.ALL.forEach(Dungeon::reset);
        LINE.clear();
        WARP_IDS.clear();
    }

    static void rememberHome(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (extra.contains(HOME)) return;
        var t = new CompoundTag();
        t.putString("dim", p.level().dimension().location().toString());
        t.putDouble("x", p.getX());
        t.putDouble("y", p.getY());
        t.putDouble("z", p.getZ());
        t.putFloat("yaw", p.getYRot());
        t.putFloat("pitch", p.getXRot());
        extra.put(HOME, t);
    }

    static void restoreHome(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        ServerLevel target = p.server.overworld();
        double x, y, z;
        float yaw = p.getYRot(), pitch = p.getXRot();
        if (extra.contains(HOME)) {
            var t = extra.getCompound(HOME);
            var id = ResourceLocation.tryParse(t.getString("dim"));
            ServerLevel saved = id == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
            if (saved != null && saved.dimension() != LEVEL) {
                target = saved;
                x = t.getDouble("x");
                y = t.getDouble("y");
                z = t.getDouble("z");
                yaw = t.getFloat("yaw");
                pitch = t.getFloat("pitch");
            } else {
                BlockPos sp = target.getSharedSpawnPos();
                x = sp.getX() + 0.5;
                y = sp.getY();
                z = sp.getZ() + 0.5;
            }
            extra.remove(HOME);
        } else {
            BlockPos sp = target.getSharedSpawnPos();
            x = sp.getX() + 0.5;
            y = sp.getY();
            z = sp.getZ() + 0.5;
        }
        p.fallDistance = 0;
        p.teleportTo(target, x, y, z, yaw, pitch);
    }

    // ------------------------------------------------------------------ warps in shared world

    private static final double WARP_WAKE = 64, WARP_BESIDE = 16;

    /**
     * Opens the warp for {@code p}'s live fight where {@link #ensureWarps} doesn't keep one: at a landmark out in the
     * wild, or beside the player when no staff ever placed {@code placeId}, so a story never waits for a missing place.
     * Called while the fight is the player's next step; the warp closes by itself soon after that stops.
     */
    static void openWarp(ServerPlayer p, String placeId) {
        if (contains(p)) return;
        ServerLevel level = p.serverLevel();
        var place = QuestPlaces.near(p, placeId);
        if (place != null && (place.dimension() != level.dimension() || !place.pos().closerThan(p.blockPosition(), WARP_WAKE)
                || place.equals(QuestPlaces.of(p.server).get(placeId)))) return;
        BlockPos at = place != null ? place.pos() : p.blockPosition();
        for (var w : level.getEntitiesOfClass(StoryWarp.class, new AABB(at).inflate(place != null ? 4 : WARP_BESIDE),
                w -> placeId.equals(w.placeId()))) {
            w.keepOpen();
            return;
        }
        if (place == null) {
            BlockPos ahead = BlockPos.containing(p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3)));
            if (level.getBlockState(ahead).isAir() && level.getBlockState(ahead.above()).isAir()) at = ahead;
        }
        StoryWarp warp = com.arcaneguilds.core.registry.ModRegistry.STORY_WARP.get().create(level);
        if (warp == null) return;
        warp.setPlaceId(placeId);
        warp.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        warp.keepOpen();
        level.addFreshEntity(warp);
    }

    /** Ensures one {@link StoryWarp} entity stands at every configured {@link QuestPlaces} spot that has an arena file. */
    public static void ensureWarps(MinecraftServer server) {
        var places = QuestPlaces.of(server);
        var arenas = StoryArenas.active();
        for (var entry : places.all().entrySet()) {
            String placeId = entry.getKey();
            if (!arenas.has(placeId)) continue;
            var place = entry.getValue();
            ServerLevel level = server.getLevel(place.dimension());
            if (level == null || level.dimension() == LEVEL) continue;
            // Only where somebody is near: an entity put into land that isn't loaded can't be found again, so each
            // check would leave one more behind.
            if (!level.isPositionEntityTicking(place.pos())) continue;
            UUID existingId = WARP_IDS.get(placeId);
            if (existingId != null && level.getEntity(existingId) instanceof StoryWarp w && !w.isRemoved()) continue;
            var box = new AABB(place.pos()).inflate(4.0);
            var found = level.getEntitiesOfClass(StoryWarp.class, box, w -> placeId.equals(w.placeId()));
            if (!found.isEmpty()) {
                WARP_IDS.put(placeId, found.get(0).getUUID());
                continue;
            }
            StoryWarp warp = com.arcaneguilds.core.registry.ModRegistry.STORY_WARP.get().create(level);
            if (warp == null) continue;
            warp.setPlaceId(placeId);
            warp.moveTo(place.pos().getX() + 0.5, place.pos().getY(), place.pos().getZ() + 0.5, 0, 0);
            level.addFreshEntity(warp);
            WARP_IDS.put(placeId, warp.getUUID());
        }
    }
}
