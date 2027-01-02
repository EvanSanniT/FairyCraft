package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.port.Bellwake;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Isolated practice arena for "Try before you pick" (look-update.md section 5): an unbound mage
 * tests a school's two starter moves against a self-healing dummy without binding their school or
 * modifying persistent progression or real inventory.
 */
public final class PracticeArena {
    public static final String DUMMY_TAG = "arcaneguilds.practice_dummy";
    public static final String PRACTICE_ITEM_TAG = "practice";

    private static final int DECK_Z = -512;
    private static final int DECK_Y_SEA = 160;
    private static final int DECK_Y_OVERWORLD = 260;
    private static final int LANE_STEP = 256;

    private static final class Session {
        final UUID player;
        final ResourceKey<Level> backDim;
        final Vec3 backPos;
        final float yaw, pitch;
        final int lane;
        final ResourceKey<Level> arenaDim;
        final BlockPos base;
        final long enteredAt;
        School school;
        MagicData data;
        UUID dummyId;
        long lastDummyHurt = -100;
        boolean transferring;

        Session(UUID player, ResourceKey<Level> backDim, Vec3 backPos, float yaw, float pitch,
                int lane, ResourceKey<Level> arenaDim, BlockPos base, long enteredAt, School school, MagicData data) {
            this.player = player;
            this.backDim = backDim;
            this.backPos = backPos;
            this.yaw = yaw;
            this.pitch = pitch;
            this.lane = lane;
            this.arenaDim = arenaDim;
            this.base = base;
            this.enteredAt = enteredAt;
            this.school = school;
            this.data = data;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<String, DummyTracker> DUMMY_STATS = new HashMap<>();
    /** Mages whose deck is still being loaded, and what happens once it is there. */
    private static final Map<UUID, Waiting> WAITING = new HashMap<>();
    /** Decks in use. A deck is used again by the next mage, so the server only ever makes as many as practise at once. */
    private static final java.util.Set<Integer> LANES = new java.util.TreeSet<>();
    /** The first few decks stay loaded once somebody has used them, so the next try starts at once. */
    private static final int WARM = 4;
    /** Chunks around a deck's middle that must be there before anybody is sent. */
    private static final int REACH = 2;
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> TICKET =
            net.minecraft.server.level.TicketType.create("arcaneguilds_practice",
                    java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));

    private record Waiting(int lane, BlockPos base, ResourceKey<Level> arenaDim, ResourceKey<Level> from, Runnable then) {}

    private static final class DummyTracker {
        final java.util.ArrayDeque<double[]> samples = new java.util.ArrayDeque<>();
        float lastHit;
    }

    private PracticeArena() {}

    public static void resetStats() {
        DUMMY_STATS.clear();
    }

    /** Records hit damage against a practice dummy and sends rolling 5s DPS + last hit to owner. */
    public static void recordDummyHit(ServerPlayer attacker, Entity dummy, float damage) {
        if (attacker == null || dummy == null || damage <= 0f || attacker.server == null) return;
        long now = attacker.server.overworld().getGameTime();
        String key = attacker.getUUID() + ":" + dummy.getId();
        if (DUMMY_STATS.size() > 256) DUMMY_STATS.clear();
        DummyTracker tr = DUMMY_STATS.computeIfAbsent(key, k -> new DummyTracker());
        while (!tr.samples.isEmpty() && now - tr.samples.peekFirst()[0] >= 100L) tr.samples.pollFirst();
        tr.samples.addLast(new double[] {now, damage});
        tr.lastHit = damage;
        double total = 0;
        for (double[] s : tr.samples) total += s[1];
        ModNetwork.sendDummyDps(attacker, dummy.getId(), total / 5.0, damage);
    }

    public static double dummyDps(ServerPlayer attacker, Entity dummy) {
        if (attacker == null || dummy == null || attacker.server == null) return 0.0;
        DummyTracker tr = DUMMY_STATS.get(attacker.getUUID() + ":" + dummy.getId());
        if (tr == null) return 0.0;
        long now = attacker.server.overworld().getGameTime();
        while (!tr.samples.isEmpty() && now - tr.samples.peekFirst()[0] >= 100L) tr.samples.pollFirst();
        double total = 0;
        for (double[] s : tr.samples) total += s[1];
        return total / 5.0;
    }

    public static float dummyLastHit(ServerPlayer attacker, Entity dummy) {
        if (attacker == null || dummy == null) return 0f;
        DummyTracker tr = DUMMY_STATS.get(attacker.getUUID() + ":" + dummy.getId());
        return tr == null ? 0f : tr.lastHit;
    }

    public static boolean active(ServerPlayer p) {
        return SESSIONS.containsKey(p.getUUID());
    }

    /**
     * Step 2.13: what kind of practice this is, for the HUD: "school" (an unbound mage trying a school),
     * "loadout" (a bound mage trying a drafted loadout), or "" when not practising.
     */
    public static String kind(ServerPlayer p) {
        if (!active(p)) return "";
        return PlayerStore.INSTANCE.magic(p).hasChosen() ? "loadout" : "school";
    }

    public static MagicData magic(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        return s == null ? null : s.data;
    }

    public static boolean isDummy(Entity entity) {
        return entity != null && entity.getTags().contains(DUMMY_TAG);
    }

    public static Entity dummy(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        if (s == null || s.dummyId == null) return null;
        ServerLevel arena = p.server.getLevel(s.arenaDim);
        return arena == null ? null : arena.getEntity(s.dummyId);
    }

    public static String debug(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        if (s == null) return "no_session";
        ServerLevel arena = p.server.getLevel(s.arenaDim);
        BlockPos dpos = s.base.offset(0, 1, 10);
        return "dummyId=" + s.dummyId
                + " ticking=" + (arena != null && arena.isPositionEntityTicking(dpos))
                + " loaded=" + (arena != null && arena.isLoaded(dpos))
                + " tickCount=" + (arena == null ? -1 : arena.getGameTime());
    }

    public static boolean inArena(net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl) || SESSIONS.isEmpty()) return false;
        ResourceKey<Level> dim = sl.dimension();
        for (Session s : SESSIONS.values()) {
            if (!s.arenaDim.equals(dim)) continue;
            int dx = pos.getX() - s.base.getX(), dz = pos.getZ() - s.base.getZ();
            int dy = pos.getY() - s.base.getY();
            if (dx >= -8 && dx <= 8 && dz >= -5 && dz <= 30 && dy >= -1 && dy <= 16) return true;
        }
        return false;
    }

    /** Why this player can't practise right now, or null: practice is no way out of a fight. */
    public static String refusal(ServerPlayer p) {
        if (active(p)) return null;                          // another try on the same deck
        long left = com.arcaneguilds.world.edolas.EdolasSpawn.combatLeft(p);
        if (left > 0) return "You're in a fight. You can practise in " + (left + 19) / 20 + "s.";
        if (com.arcaneguilds.land.Duels.inDuel(p)) return "Finish your duel first.";
        if (!com.arcaneguilds.law.Hunters.after(p.getUUID()).isEmpty()) return "Rune Knights are after you. No practice until they are gone.";
        return null;
    }

    private static boolean refused(ServerPlayer p) {
        String no = refusal(p);
        if (no != null) p.displayClientMessage(Component.literal(no), true);
        return no != null;
    }

    public static void enter(ServerPlayer p, School school) {
        if (p.isSpectator() || !p.isAlive() || school == null) return;
        MagicData persistent = PlayerStore.INSTANCE.magic(p);
        if (persistent.hasChosen()) {
            p.sendSystemMessage(Component.translatable("message.arcaneguilds.practice.already_bound"));
            return;
        }
        if (refused(p)) return;
        MagicData trial = new MagicData();
        trial.school = school;
        trial.revision = persistent.revision;
        HolderItems.start(MagicKits.active(), trial);
        open(p, school, trial, () -> {});
    }

    /**
     * Step 2.6 "practice a loadout": a bound mage tries a drafted loadout on the dummy without saving it.
     * The trial is a copy of the mage (magic, level, stats, learned moves) carrying the drafted moves.
     */
    public static void enterLoadout(ServerPlayer p, java.util.List<String> moves) {
        enterLoadout(p, "", moves);
    }

    /** {@code item}: the Arsenal item whose bar this is, in a magic whose spells all sit on items; "" for the normal bar. */
    public static void enterLoadout(ServerPlayer p, String item, java.util.List<String> moves) {
        if (p.isSpectator() || !p.isAlive()) return;
        MagicData persistent = PlayerStore.INSTANCE.magic(p);
        if (!persistent.hasChosen() || refused(p)) return;
        var catalog = MagicKits.active();
        var held = HolderItems.linked(catalog, persistent) ? ItemKits.item(catalog, persistent, item) : null;
        String why = held != null ? ItemKits.problem(catalog, persistent, held, moves)
                : LoadoutRules.problem(catalog, persistent, moves);
        if (why != null) {
            p.displayClientMessage(Component.literal(why), true);
            return;
        }
        MagicData trial = new MagicData();
        trial.school = persistent.school;
        trial.revision = persistent.revision;
        trial.setProgress(persistent.level(), persistent.xp(), persistent.prestige());
        var stats = com.arcaneguilds.magic.progress.Stats.emptyMap();
        stats.putAll(persistent.statsView());
        trial.setStats(stats, persistent.isManualStats(), persistent.unspentPoints());
        trial.setForms(persistent.forms());
        trial.setLoadout(held != null ? persistent.loadout().withFormSlots(item, moves) : persistent.loadout().withSlots(moves));
        trial.setCollection(persistent.collection());
        trial.regen(trial.maxMana());
        open(p, persistent.school, trial, () -> {
            if (held == null) return;
            Casting.draw(p, item);
            ModNetwork.sync(p);
        });
    }

    /** Finds a free deck and loads it; the mage goes there as soon as it is ready (at once, if it already is). */
    private static void open(ServerPlayer p, School school, MagicData trial, Runnable then) {
        ServerLevel sea = p.server.getLevel(Bellwake.SEA);
        ServerLevel arena = sea != null ? sea : p.server.overworld();
        Session existing = SESSIONS.get(p.getUUID());
        if (existing != null) {
            begin(p, arena, existing.lane, existing.base, school, trial);
            then.run();
            return;
        }
        Waiting before = WAITING.remove(p.getUUID());
        int lane = before != null ? before.lane : 1;
        if (before == null) while (!LANES.add(lane)) lane++;
        BlockPos base = new BlockPos(lane * LANE_STEP, sea != null ? DECK_Y_SEA : DECK_Y_OVERWORLD, DECK_Z);
        int at = lane;
        Runnable go = () -> {
            begin(p, arena, at, base, school, trial);
            then.run();
        };
        hold(arena, base, true);
        if (ready(arena, base)) {
            go.run();
            return;
        }
        WAITING.put(p.getUUID(), new Waiting(lane, base, arena.dimension(), p.level().dimension(), go));
        p.displayClientMessage(Component.literal("Getting a practice deck ready..."), true);
    }

    private static boolean ready(ServerLevel arena, BlockPos base) {
        return com.arcaneguilds.world.Ahead.ready(arena, base.offset(0, 0, 11), REACH);
    }

    private static void waiting(MinecraftServer server) {
        for (var e : java.util.List.copyOf(WAITING.entrySet())) {
            Waiting w = e.getValue();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            ServerLevel arena = server.getLevel(w.arenaDim);
            String no = p == null || !p.isAlive() || arena == null || p.level().dimension() != w.from ? "" : refusal(p);
            if (no == null && !ready(arena, w.base)) continue;
            WAITING.remove(e.getKey());
            if (no == null) {
                w.then.run();
                continue;
            }
            free(arena, w.lane, w.base);
            if (!no.isEmpty()) p.displayClientMessage(Component.literal(no), true);
        }
    }

    private static void free(ServerLevel arena, int lane, BlockPos base) {
        LANES.remove(lane);
        if (arena != null && lane > WARM) hold(arena, base, false);
    }

    private static void begin(ServerPlayer p, ServerLevel arena, int lane, BlockPos base, School school, MagicData trial) {
        Session existing = SESSIONS.get(p.getUUID());
        ResourceKey<Level> backDim = existing != null ? existing.backDim : p.level().dimension();
        Vec3 backPos = existing != null ? existing.backPos : p.position();
        float yaw = existing != null ? existing.yaw : p.getYRot();
        float pitch = existing != null ? existing.pitch : p.getXRot();

        Session session = new Session(p.getUUID(), backDim, backPos, yaw, pitch, lane,
                arena.dimension(), base, p.server.overworld().getGameTime(), school, trial);
        if (existing != null) discardDummy(arena, existing);
        SESSIONS.put(p.getUUID(), session);

        Casting.clear(p);
        stripPracticeItems(p);
        buildDeck(arena, base);
        giveTrialFoci(p, school, trial.revision);

        session.transferring = true;
        try {
            p.teleportTo(arena, base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5, 0f, 0f);
        } finally {
            session.transferring = false;
        }
        p.fallDistance = 0;
        spawnDummy(arena, session);
        ModNetwork.sync(p);

        if (PlayerStore.INSTANCE.magic(p).hasChosen()) {
            // Step 2.13: a bound mage is practising a drafted loadout, not trying a school to bind.
            p.sendSystemMessage(Component.translatable("message.arcaneguilds.practice.enter_loadout", school.title(),
                    Component.keybind("key.arcaneguilds.ledger")));
            return;
        }
        var gear = school.startGear();
        if (!gear.isEmpty()) {
            p.sendSystemMessage(Component.translatable("message.arcaneguilds.practice.enter_items", school.title(), Component.keybind("key.arcaneguilds.swap_item"),
                    String.join(" or ", gear), Component.keybind("key.arcaneguilds.cast"), Component.keybind("key.arcaneguilds.ledger")));
            return;
        }
        var m1 = Casting.slotDef(trial, 1);
        var m2 = Casting.slotDef(trial, 2);
        p.sendSystemMessage(Component.translatable("message.arcaneguilds.practice.enter",
                school.title(),
                m1 == null ? Component.literal("-") : Component.translatableWithFallback(m1.translationKey(), m1.title()),
                m2 == null ? Component.literal("-") : Component.translatableWithFallback(m2.translationKey(), m2.title()),
                Component.keybind("key.arcaneguilds.ledger")));
    }

    public static void leave(ServerPlayer p) {
        Session s = SESSIONS.remove(p.getUUID());
        stripPracticeItems(p);
        if (s == null) return;
        Casting.clear(p);
        ServerLevel arena = p.server.getLevel(s.arenaDim);
        if (arena != null) {
            discardDummy(arena, s);
        }
        free(arena, s.lane, s.base);
        ServerLevel back = p.server.getLevel(s.backDim);
        if (back == null) back = p.server.overworld();
        s.transferring = true;
        try {
            p.teleportTo(back, s.backPos.x, s.backPos.y, s.backPos.z, s.yaw, s.pitch);
        } finally {
            s.transferring = false;
        }
        p.fallDistance = 0;
        if (p.connection != null) {
            ModNetwork.sync(p);
            p.sendSystemMessage(Component.translatable("message.arcaneguilds.practice.leave"));
        }
    }

    public static void cleanStale(ServerPlayer p) {
        if (!active(p)) stripPracticeItems(p);
    }

    public static void onDimensionChange(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        if (s != null && !s.transferring && !p.level().dimension().equals(s.arenaDim)) leave(p);
    }

    public static void clearAll() {
        SESSIONS.clear();
        WAITING.clear();
        LANES.clear();
    }

    public static void tick(MinecraftServer server) {
        if (!WAITING.isEmpty()) waiting(server);
        if (SESSIONS.isEmpty()) return;
        long gameTime = server.overworld().getGameTime();
        for (Session s : new ArrayList<>(SESSIONS.values())) {
            ServerPlayer p = server.getPlayerList().getPlayer(s.player);
            ServerLevel arena = server.getLevel(s.arenaDim);
            if (p == null || arena == null) {
                if (arena != null) discardDummy(arena, s);
                SESSIONS.remove(s.player);
                free(arena, s.lane, s.base);
                continue;
            }
            if (!p.level().dimension().equals(s.arenaDim)) {
                leave(p);
                continue;
            }
            double distSq = p.position().distanceToSqr(s.base.getX() + 0.5, s.base.getY() + 1.0, s.base.getZ() + 5.0);
            if (distSq > 36 * 36 || p.getY() < s.base.getY() - 6) {
                s.transferring = true;
                try {
                    p.teleportTo(arena, s.base.getX() + 0.5, s.base.getY() + 1.0, s.base.getZ() + 0.5, 0f, 0f);
                } finally {
                    s.transferring = false;
                }
                p.fallDistance = 0;
            }
            if (!arena.isPositionEntityTicking(s.base.offset(0, 1, 10))) continue;
            if (gameTime % 20 == 0)                          // a dummy an earlier mage (or a crash) left on this deck
                for (var old : arena.getEntitiesOfClass(IronGolem.class, new net.minecraft.world.phys.AABB(s.base).inflate(40, 20, 40),
                        g -> isDummy(g) && !g.getUUID().equals(s.dummyId))) old.discard();
            Entity dummy = s.dummyId == null ? null : arena.getEntity(s.dummyId);
            if (!(dummy instanceof IronGolem golem) || !golem.isAlive()) {
                discardDummy(arena, s);
                spawnDummy(arena, s);
            } else {
                if (golem.hurtTime > 0) s.lastDummyHurt = gameTime;
                if (golem.getHealth() < 200f || gameTime - s.lastDummyHurt >= 30 && golem.getHealth() < golem.getMaxHealth()) {
                    golem.setHealth(golem.getMaxHealth());
                    golem.clearFire();
                }
                double targetX = s.base.getX() + 0.5, targetY = s.base.getY() + 1.0, targetZ = s.base.getZ() + 10.5;
                if (gameTime - s.lastDummyHurt >= 30
                        && golem.position().distanceToSqr(targetX, targetY, targetZ) > 0.25) {
                    golem.teleportTo(targetX, targetY, targetZ);
                    golem.setDeltaMovement(Vec3.ZERO);
                }
                golem.fallDistance = 0;
            }
        }
    }

    /** Keeps a deck's chunks running, with full chunks {@link #REACH} around its middle, until it is let go. */
    private static void hold(ServerLevel arena, BlockPos base, boolean on) {
        var c = new net.minecraft.world.level.ChunkPos(base.offset(0, 0, 11));
        if (on) arena.getChunkSource().addRegionTicket(TICKET, c, REACH + 2, c);
        else arena.getChunkSource().removeRegionTicket(TICKET, c, REACH + 2, c);
    }

    private static void discardDummy(ServerLevel arena, Session s) {
        if (s.dummyId == null) return;
        Entity e = arena.getEntity(s.dummyId);
        if (e != null) e.discard();
        s.dummyId = null;
    }

    private static void spawnDummy(ServerLevel arena, Session s) {
        IronGolem dummy = EntityType.IRON_GOLEM.create(arena);
        if (dummy == null) return;
        double x = s.base.getX() + 0.5, y = s.base.getY() + 1.0, z = s.base.getZ() + 10.5;
        dummy.moveTo(x, y, z, 180f, 0f);
        dummy.setYHeadRot(180f);
        dummy.setYBodyRot(180f);
        dummy.setNoAi(true);
        dummy.setSilent(true);
        dummy.setPersistenceRequired();
        dummy.addTag(DUMMY_TAG);
        dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        dummy.setHealth(1000f);
        dummy.setCustomName(Component.literal("Practice Dummy · " + s.school.title().getString()));
        dummy.setCustomNameVisible(true);
        if (arena.addFreshEntity(dummy)) s.dummyId = dummy.getUUID();
    }

    private static void buildDeck(ServerLevel arena, BlockPos base) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -3; dz <= 27; dz++) {
                boolean curb = dx == -6 || dx == 6 || dz == -3 || dz == 27;
                boolean laneMark = dx == 0 && dz >= 1 && dz <= 10;
                var floor = curb
                        ? Blocks.STONE_BRICKS.defaultBlockState()
                        : laneMark
                                ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                                : Blocks.SMOOTH_STONE.defaultBlockState();
                arena.setBlockAndUpdate(base.offset(dx, 0, dz), floor);
                for (int dy = 1; dy <= 7; dy++) {
                    var fill = (curb && dy == 1)
                            ? Blocks.STONE_BRICK_SLAB.defaultBlockState()
                            : Blocks.AIR.defaultBlockState();
                    arena.setBlockAndUpdate(base.offset(dx, dy, dz), fill);
                }
            }
        }
    }

    private static void giveTrialFoci(ServerPlayer p, School school, int revision) {
        var kit = MagicKits.active().schools().get(school.id);
        if (school.foci().isEmpty() || kit != null && kit.itemsOnly()) return;
        var inv = p.getInventory();
        for (int i = 0; i < school.foci().size(); i++) {
            String focusId = school.foci().get(i);
            var reg = ModRegistry.FOCI.get(focusId);
            if (reg == null) continue;
            var stack = new ItemStack(reg.get());
            var tag = new CompoundTag();
            tag.putUUID("owner", p.getUUID());
            tag.putInt("revision", revision);
            tag.putBoolean(PRACTICE_ITEM_TAG, true);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            boolean placed = false;
            if (i == 0 && school != School.CELESTIAL_SPIRIT && inv.getSelected().isEmpty()) {
                inv.setItem(inv.selected, stack);
                placed = true;
            } else if (inv.getFreeSlot() >= 0) {
                placed = inv.add(stack);
            }
            if (!placed) {
                p.sendSystemMessage(Component.translatable("message.arcaneguilds.practice.full_inventory",
                        school.title()));
            }
        }
    }

    public static void stripPracticeItems(ServerPlayer p) {
        var inv = p.getInventory();
        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            ItemStack stack = inv.getItem(slot);
            if (!stack.isEmpty() && isPracticeItem(stack)) inv.setItem(slot, ItemStack.EMPTY);
        }
    }

    public static boolean isPracticeItem(ItemStack stack) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return !data.isEmpty() && data.copyTag().getBoolean(PRACTICE_ITEM_TAG);
    }
}
