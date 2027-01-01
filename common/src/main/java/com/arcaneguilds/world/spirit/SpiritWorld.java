package com.arcaneguilds.world.spirit;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.quest.SpiritQuests;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.arcaneguilds.world.SlowBuild;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The Celestial Spirit World (docs/spirit-world/PLAN.md, step S1.1): a starlit void dimension where nothing
 * can be hurt and nothing can be built or broken except by staff. Its type, dimension and biome are data under
 * {@code data/arcaneguilds/}. The first time anyone arrives, the Gate Plaza and the Hall of the King
 * are placed ({@link SpiritBuilds}, S1.2).
 *
 * <p>Who may enter: staff, Celestial Spirit mages, and anyone whose story leads here ({@link SpiritQuests}, and on foot
 * through the Gate of Keys, {@link SpiritEntrance}). Inside, {@code /spiritworld leave} takes you back
 * where you came from and tells you how much "human-world time" slipped by (one Spirit Day = three months).
 */
public final class SpiritWorld {
    private SpiritWorld() {}

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ArcaneGuilds.id("spirit_world"));
    /** The arrival point: the top of the Gate Plaza. */
    public static final BlockPos ARRIVAL = new BlockPos(0, 101, 0);
    public static final int PLAZA_RADIUS = 11;
    static final String RETURN = "arcaneguilds.spirit_return";
    public static final String ENTERED_AT = "arcaneguilds.spirit_entered",
            VISITED = "arcaneguilds.spirit_visited";
    private static final int GOLD = 0xE3B964;

    /** Whether an entity is in the Spirit World. */
    public static boolean contains(Entity e) {
        return e.level().dimension() == LEVEL;
    }

    public static boolean inside(Level level) {
        return level.dimension() == LEVEL;
    }

    public static boolean celestialMage(ServerPlayer p) {
        return PlayerStore.INSTANCE.magic(p).school == School.CELESTIAL_SPIRIT;
    }

    // ---- the peace rule (hooked from ArcaneGuilds.blocksDamage) ----

    /**
     * True if this damage must not happen because the target is in the Spirit World. A player falling off the
     * world is caught and brought back to the plaza instead of dying.
     */
    public static boolean blocksDamage(LivingEntity target, DamageSource source) {
        if (target.level().isClientSide || !contains(target)) return false;
        boolean kill = source.is(DamageTypes.GENERIC_KILL);
        if (!SpiritRules.blocksDamage(true, kill)) return false;
        if (target instanceof ServerPlayer p && source.is(DamageTypes.FELL_OUT_OF_WORLD)) rescue(p);
        return true;
    }

    /** Build protection: only creative players change blocks in the Spirit World. */
    public static boolean protects(Level level, Entity who) {
        return inside(level) && !(who instanceof ServerPlayer p && p.isCreative());
    }

    /** Once the server has settled after starting, the builds are raised before anyone visits. */
    private static final int PREPARE_AT = 200;

    /** Players who fall below the islands are caught before the void can reach them. */
    public static void tick(MinecraftServer server) {
        SpiritEntrance.tick(server);
        if (server.getTickCount() % 10 != 0) return;
        ServerLevel level = server.getLevel(LEVEL);
        if (level == null) return;
        if (SlowBuild.BEFOREHAND && server.getTickCount() == PREPARE_AT) prepare(level);
        for (ServerPlayer p : java.util.List.copyOf(level.players())) {
            if (p.isSpectator()) continue;
            if (p.getY() < SpiritRules.RESCUE_Y && !p.isCreative()) rescue(p);
            SpiritTraining.tick(p, 10);
        }
    }

    static void rescue(ServerPlayer p) {
        ServerLevel level = p.server.getLevel(LEVEL);
        if (level == null) return;
        p.fallDistance = 0;
        BlockPos isle = ZodiacIsles.rescueSpot(p);
        if (isle != null) {
            p.teleportTo(level, isle.getX() + .5, isle.getY(), isle.getZ() + .5, p.getYRot(), 0);
            p.displayClientMessage(Component.literal("The stars catch you and set you back on the isle."), true);
            return;
        }
        p.teleportTo(level, ARRIVAL.getX() + .5, ARRIVAL.getY(), ARRIVAL.getZ() + .5, p.getYRot(), 0);
        p.displayClientMessage(Component.literal("The stars catch you and set you back at the gate."), true);
    }

    // ---- travel ----

    /** Why this player can't go in, or null. */
    public static String refusal(ServerPlayer p) {
        return SpiritRules.entryRefusal(p.hasPermissions(2), celestialMage(p), SpiritQuests.leads(p), Data.get(p.server).open, contains(p));
    }

    /** Takes a player in, remembering where they came from. Checks nothing: callers check {@link #refusal}. */
    public static boolean enter(ServerPlayer p) {
        return enter(p, p.position());
    }

    /** As {@link #enter(ServerPlayer)}, but they will come home to {@code home} (before the gate, not inside its ring). */
    public static boolean enter(ServerPlayer p, net.minecraft.world.phys.Vec3 home) {
        ServerLevel level = p.server.getLevel(LEVEL);
        if (level == null) {
            p.displayClientMessage(Component.literal("The Spirit World is unavailable on this server."), true);
            return false;
        }
        ensurePlaza(level);
        var extra = PlayerStore.INSTANCE.extra(p);
        var back = new CompoundTag();
        back.putString("dimension", p.level().dimension().location().toString());
        back.putDouble("x", home.x);
        back.putDouble("y", home.y);
        back.putDouble("z", home.z);
        extra.put(RETURN, back);
        extra.putLong(ENTERED_AT, p.server.overworld().getGameTime());
        boolean first = !extra.getBoolean(VISITED);
        extra.putBoolean(VISITED, true);

        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false, false));
        p.teleportTo(level, ARRIVAL.getX() + .5, ARRIVAL.getY(), ARRIVAL.getZ() + .5, p.getYRot(), 0);
        title(p, "THE SPIRIT WORLD", first ? "Time runs differently here." : "");
        if (first)
            p.sendSystemMessage(Component.literal(
                    "Welcome to the Celestial Spirit World. Nothing can be hurt here. Remember: one day here is three months back home. /spiritworld leave takes you back."));
        StarTasks.greet(p);
        return true;
    }

    /** Sends a player back where they came from (the Overworld spawn if that place is gone). */
    public static boolean leave(ServerPlayer p) {
        ZodiacIsles.abandon(p, "You left the Spirit World.");
        var extra = PlayerStore.INSTANCE.extra(p);
        long since = p.server.overworld().getGameTime() - extra.getLong(ENTERED_AT);
        ServerLevel to = p.server.overworld();
        double x, y, z;
        var back = extra.getCompound(RETURN);
        var id = ResourceLocation.tryParse(back.getString("dimension"));
        ServerLevel saved = id == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (saved != null && saved.dimension() != LEVEL) {
            to = saved;
            x = back.getDouble("x");
            y = back.getDouble("y");
            z = back.getDouble("z");
        } else {
            var spawn = to.getSharedSpawnPos();
            x = spawn.getX() + .5;
            y = spawn.getY();
            z = spawn.getZ() + .5;
        }
        extra.remove(RETURN);
        extra.remove(ENTERED_AT);
        p.teleportTo(to, x, y, z, p.getYRot(), p.getXRot());
        GateRitual.left(p);                                  // S1.7: guests go home with their host
        title(p, "HOME", SpiritRules.timePassed(since));
        p.sendSystemMessage(Component.literal(SpiritRules.timePassed(since)));
        return true;
    }

    private static void title(ServerPlayer p, String title, String sub) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(20, 50, 20));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title).withStyle(s -> s.withColor(GOLD))));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
    }

    // ---- the builds ----

    /**
     * Places the Gate Plaza and the Hall of the King if they aren't there yet, or if the layout's version is newer
     * than the one this server last placed. Returns the number of templates placed (0 if all was in place).
     */
    public static int ensurePlaza(ServerLevel level) {
        var data = Data.get(level.getServer());
        int want = SpiritBuilds.layout(level.getServer()).version();
        if (data.buildsVersion >= want && !level.getBlockState(ARRIVAL.below()).isAir()) {
            placeGate(level, data);
            return 0;
        }
        if (SlowBuild.finishNow(level, SpiritBuilds.BUILDS, BlockPos.ZERO)) return SpiritBuilds.layout(level.getServer()).pieces().size();
        int n = SpiritBuilds.placeAll(level);
        if (n == 0) buildPlaza(level); // templates missing: at least give arrivals somewhere to stand
        standing(level);
        return n;
    }

    /** The builds are up: remember their version and give the plaza its gate back. */
    private static void standing(ServerLevel level) {
        var data = Data.get(level.getServer());
        data.plazaBuilt = true;
        data.buildsVersion = SpiritBuilds.layout(level.getServer()).version();
        data.gatePlaced = false;
        placeGate(level, data);
        data.setDirty();
    }

    /** Raises missing or out-of-date builds a little each tick, so the first visitor doesn't stop the server. */
    static void prepare(ServerLevel level) {
        var layout = SpiritBuilds.layout(level.getServer());
        if (layout.pieces().isEmpty() || Data.get(level.getServer()).buildsVersion >= layout.version() || !level.players().isEmpty()) return;
        SlowBuild.queue(level, SpiritBuilds.BUILDS, BlockPos.ZERO, () -> standing(level));
    }

    /**
     * S1.8: a Celestial Gate block before the plaza's golden ring, facing the arrival point, so the way home is a thing
     * you can walk up to. Placed once (staff may move or remove it afterwards), and never over a build block.
     */
    static void placeGate(ServerLevel level, Data data) {
        if (data.gatePlaced) return;
        BlockPos at = gateBlock(level.getServer());
        BlockState there = at == null ? null : level.getBlockState(at);
        // air, or something a player could replace, or the lamp an older plaza kept there (templates don't clear air)
        boolean free = there != null && (there.isAir() || there.canBeReplaced() || there.is(Blocks.END_ROD));
        if (free && !level.getBlockState(at.below()).isAir())
            level.setBlock(at, com.arcaneguilds.core.registry.ModRegistry.CELESTIAL_GATE.get().defaultBlockState()
                    .setValue(com.arcaneguilds.block.CelestialGateBlock.FACING, net.minecraft.core.Direction.SOUTH), 3);
        data.gatePlaced = true;
        data.setDirty();
    }

    /** Where the plaza's gate block stands: on the floor three steps in front of the golden ring (null without a layout). */
    public static BlockPos gateBlock(MinecraftServer server) {
        BlockPos ring = SpiritBuilds.layout(server).spot("gate");
        return ring == null ? null : ring.south(3);
    }

    /** The named spot from the layout (arrival, gate, door, altar, throne), or the arrival point. */
    public static BlockPos spot(MinecraftServer server, String name) {
        var at = SpiritBuilds.layout(server).spot(name);
        return at == null ? ARRIVAL : at;
    }

    /** Fallback only: a disc of pale stone with a gold rim and lantern spokes, the arrival point at its centre. */
    static int buildPlaza(ServerLevel level) {
        int placed = 0;
        BlockPos floor = ARRIVAL.below();
        BlockState stone = Blocks.SMOOTH_QUARTZ.defaultBlockState(), rim = Blocks.GOLD_BLOCK.defaultBlockState(),
                lamp = Blocks.SEA_LANTERN.defaultBlockState(), heart = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(),
                under = Blocks.QUARTZ_BRICKS.defaultBlockState();
        int r = PLAZA_RADIUS;
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > r + .5) continue;
                BlockState top = d < 1.5 ? heart
                        : d > r - .5 ? rim
                        : (x == 0 || z == 0 || Math.abs(x) == Math.abs(z)) && Math.round(d) % 4 == 0 ? lamp
                        : stone;
                level.setBlockAndUpdate(floor.offset(x, 0, z), top);
                placed++;
                // A shallow underside so the plaza reads as a floating island from below.
                int depth = (int) Math.round((r - d) / 3.0);
                for (int y = 1; y <= depth; y++) {
                    level.setBlockAndUpdate(floor.offset(x, -y, z), under);
                    placed++;
                }
            }
        return placed;
    }

    // ---- commands ----

    public static void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("spiritworld")
                .executes(SpiritWorld::status)
                .then(Commands.literal("enter").executes(c -> GateRitual.begin(c.getSource().getPlayerOrException())))
                .then(Commands.literal("leave").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    if (!contains(p)) {
                        p.sendSystemMessage(Component.literal(SpiritRules.NOT_THERE));
                        return 0;
                    }
                    return leave(p) ? 1 : 0;
                }))
                .then(Commands.literal("send").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                            var t = EntityArgument.getPlayer(c, "player");
                            if (contains(t)) return 0;
                            return enter(t) ? 1 : 0;
                        })))
                .then(Commands.literal("open").requires(s -> s.hasPermission(2)).executes(c -> setOpen(c, true)))
                .then(Commands.literal("close").requires(s -> s.hasPermission(2)).executes(c -> setOpen(c, false)))
                .then(Commands.literal("rebuild").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerLevel level = c.getSource().getServer().getLevel(LEVEL);
                    if (level == null) return 0;
                    int n = SpiritBuilds.placeAll(level);
                    var data = Data.get(level.getServer());
                    data.gatePlaced = false;                   // the template cleared the arch: set the gate back
                    placeGate(level, data);
                    c.getSource().sendSuccess(() -> Component.literal("Spirit World builds re-placed (" + n + " pieces)."), true);
                    return 1;
                }))
                .then(SpiritEntrance.command())
                .then(ZodiacIsles.isleCommand())
                .then(ZodiacIsles.marksCommand())
                .then(ZodiacIsles.hostsCommand())
                .then(ZodiacIsles.trialCommand())
                .then(StarTasks.command()));
    }

    private static int status(CommandContext<CommandSourceStack> c) {
        var data = Data.get(c.getSource().getServer());
        String training = c.getSource().getPlayer() == null ? "" : " " + SpiritTraining.status(c.getSource().getPlayer());
        c.getSource().sendSuccess(() -> Component.literal("The Spirit World is " + (data.open ? "open" : "closed")
                + ". " + SpiritEntrance.where(c.getSource().getServer())
                + " A Celestial Spirit mage with a gold key can also open a gate anywhere with /spiritworld enter (stand still 5 s; "
                + "up to " + GateRitualRules.MAX_GUESTS + " others in the circle come too), and /spiritworld leave brings you home."
                + training), false);
        return 1;
    }

    private static int setOpen(CommandContext<CommandSourceStack> c, boolean open) {
        var data = Data.get(c.getSource().getServer());
        data.open = open;
        data.setDirty();
        c.getSource().sendSuccess(() -> Component.literal("The Spirit World is now " + (open ? "open." : "closed.")), true);
        return 1;
    }

    // ---- saved state ----

    /** Server-wide Spirit World state, saved with the Overworld. */
    public static final class Data extends SavedData {
        boolean open = true, plazaBuilt, gatePlaced;
        int buildsVersion;
        /** The Gate of Keys: the middle of its ring's floor (null: none), the drawing that stands, whether we chose the spot, and whether staff turned it off. */
        BlockPos entrance;
        int entranceVersion;
        boolean entranceOurs, entranceOff;

        static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_spirit_world");
        }

        public boolean open() {
            return open;
        }

        static Data load(CompoundTag tag, HolderLookup.Provider lookup) {
            var d = new Data();
            d.open = !tag.contains("open") || tag.getBoolean("open");
            d.plazaBuilt = tag.getBoolean("plaza_built");
            d.buildsVersion = tag.getInt("builds_version");
            d.gatePlaced = tag.getBoolean("gate_placed");
            if (tag.contains("entrance")) d.entrance = BlockPos.of(tag.getLong("entrance"));
            d.entranceVersion = tag.getInt("entrance_version");
            d.entranceOurs = tag.getBoolean("entrance_ours");
            d.entranceOff = tag.getBoolean("entrance_off");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putBoolean("open", open);
            tag.putBoolean("plaza_built", plazaBuilt);
            tag.putInt("builds_version", buildsVersion);
            tag.putBoolean("gate_placed", gatePlaced);
            if (entrance != null) tag.putLong("entrance", entrance.asLong());
            tag.putInt("entrance_version", entranceVersion);
            tag.putBoolean("entrance_ours", entranceOurs);
            tag.putBoolean("entrance_off", entranceOff);
            return tag;
        }
    }
}
