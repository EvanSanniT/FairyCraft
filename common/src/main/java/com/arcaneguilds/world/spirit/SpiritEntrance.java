package com.arcaneguilds.world.spirit;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.quest.QuestWorld;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.SpiritQuests;
import com.arcaneguilds.world.BuildLayout;
import com.arcaneguilds.world.SlowBuild;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Gate of Keys: the Spirit World's entrance in the Overworld, a golden ring with a veil of starlight on an islet
 * off the cliff behind the Spirit's Grave ({@code tools/art/spirit/entrance.py}). Walk through it and you are there.
 *
 * <p>It lets through Celestial Spirit mages, and anyone whose quests lead to the Spirit World ({@link #LINES}): from the
 * moment they take one on, and ever after. Everybody else is set down in front of it again.
 *
 * <p>It is raised by itself once the grave's landmark stands, and put back if the landmark is built anew. On a map without
 * it, or to have it somewhere else, staff stand where its ring should be: {@code /spiritworld entrance set}.
 */
public final class SpiritEntrance {
    private SpiritEntrance() {}

    public static final BuildLayout BUILD = new BuildLayout(ArcaneGuilds.id("spirit/entrance.json"));
    /** The quests that lead into the Spirit World. Taking one on opens the veil, and it stays open once it is done. */
    public static final List<String> LINES = List.of("loke/crossing_the_gate", "x791/three_months_in_one_day");

    /** From the middle of the grave's landmark to the middle of the ring's floor. */
    private static final BlockPos FROM_GRAVE = new BlockPos(0, 28, -44);
    private static final String GRAVE = "spirit_grave";
    /** The middle of the opening above its floor, and how wide the opening is. */
    public static final double OPENING_Y = 5, OPENING = 5.5;
    private static final int CHECK_EVERY = 2, NEAR = 24, RETRY_TICKS = 40, LOOK_EVERY = 100;
    private static final int GOLD = 0xF4C84A;

    private static final Map<UUID, Long> NEXT_TRY = new HashMap<>();

    // ---- who may pass ----

    public static boolean questLine(ServerPlayer p) {
        for (String q : LINES) if (Quests.active(p, q) || Quests.done(p, q)) return true;
        return SpiritQuests.leads(p);           // the same rule /drive goes by
    }

    /** Why the veil holds this player back, or null. */
    public static String refusal(ServerPlayer p, boolean staff) {
        return SpiritRules.entranceRefusal(staff, SpiritWorld.celestialMage(p), questLine(p),
                SpiritWorld.Data.get(p.server).open(), SpiritWorld.contains(p));
    }

    /** Whether somebody whose feet are at {@code at} touches the veil of a gate at {@code ring}. */
    public static boolean inOpening(BlockPos ring, Vec3 at) {
        double dx = at.x - (ring.getX() + .5), dy = at.y + .9 - (ring.getY() + OPENING_Y), dz = at.z - (ring.getZ() + .5);
        return Math.abs(dz) <= .55 && dx * dx + dy * dy <= OPENING * OPENING;
    }

    /** Before the gate, on the side somebody came from, two and a half steps from the veil. */
    static Vec3 before(BlockPos ring, Vec3 at) {
        double side = at.z < ring.getZ() + .5 ? -1 : 1;
        double x = Math.max(-2.5, Math.min(2.5, at.x - (ring.getX() + .5)));
        return new Vec3(ring.getX() + .5 + x, ring.getY(), ring.getZ() + .5 + side * 2.5);
    }

    /** Where the gate stands in the Overworld (the middle of its ring's floor), or null. */
    public static BlockPos at(MinecraftServer server) {
        return SpiritWorld.Data.get(server).entrance;
    }

    /** The gate, when somebody in the Overworld wants to get to something in the Spirit World; else null. */
    public static BlockPos towards(ServerPlayer p, ResourceKey<Level> goal) {
        return goal == SpiritWorld.LEVEL && p.level().dimension() == Level.OVERWORLD ? at(p.server) : null;
    }

    static String where(MinecraftServer server) {
        var at = at(server);
        return at == null ? "" : "The Gate of Keys at " + at.getX() + ", " + at.getY() + ", " + at.getZ()
                + " opens to Celestial Spirit mages and to those whose quests lead there.";
    }

    // ---- the tick ----

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % CHECK_EVERY != 0) return;
        if (SlowBuild.BEFOREHAND && server.getTickCount() % LOOK_EVERY == 0) look(server);
        BlockPos ring = at(server);
        if (ring == null) return;
        ServerLevel level = server.overworld();
        long now = level.getGameTime();
        for (ServerPlayer p : List.copyOf(level.players())) {                       // a copy: going in takes them off the list
            if (p.isSpectator() || !p.isAlive() || !p.blockPosition().closerThan(ring, NEAR)) continue;
            if (!inOpening(ring, p.position()) || now < NEXT_TRY.getOrDefault(p.getUUID(), 0L)) continue;
            pass(p, ring, p.hasPermissions(2));
        }
    }

    /** Somebody touches the veil: they go through, or are set down before it. */
    public static boolean pass(ServerPlayer p, BlockPos ring, boolean staff) {
        ServerLevel level = p.serverLevel();
        NEXT_TRY.put(p.getUUID(), level.getGameTime() + RETRY_TICKS);
        Vec3 before = before(ring, p.position());
        String no = refusal(p, staff);
        if (no == null) {
            level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, ring.getZ() + .5, 30, .5, .9, .1, .06);
            level.playSound(null, ring, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1f, 1.3f);
            return SpiritWorld.enter(p, before);
        }
        p.stopRiding();
        p.teleportTo(level, before.x, before.y, before.z, p.getYRot(), p.getXRot());
        p.setDeltaMovement(0, .1, before.z < ring.getZ() + .5 ? -.25 : .25);
        p.connection.send(new ClientboundSetEntityMotionPacket(p));
        p.displayClientMessage(Component.literal(no).withStyle(s -> s.withColor(0xE07A5F)), true);
        level.playSound(null, ring, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1f, .6f);
        return false;
    }

    // ---- raising it ----

    /** Raises the gate behind the grave once the landmark stands, where it isn't yet, or isn't any more. */
    private static void look(MinecraftServer server) {
        var data = SpiritWorld.Data.get(server);
        if (data.entranceOff || data.entrance != null && !data.entranceOurs) return;
        BlockPos grave = QuestWorld.standing(server, GRAVE);
        BlockPos want = grave == null ? null : grave.offset(FROM_GRAVE);
        ServerLevel level = server.overworld();
        if (want == null) {
            if (data.entrance == null) return;
            data.entrance = null;                                                   // its landmark was taken away
            data.setDirty();
            return;
        }
        boolean stands = want.equals(data.entrance) && data.entranceVersion >= BUILD.layout(server).version();
        // the landmark built anew takes the gate's ground with it: somebody near by sees it put back
        if (stands && level.isLoaded(want) && level.getBlockState(want.below()).isAir()) stands = false;
        if (stands || BUILD.layout(server).pieces().isEmpty()) return;
        SlowBuild.queue(level, BUILD, want, () -> stands(server, want, true));
    }

    private static void stands(MinecraftServer server, BlockPos ring, boolean ours) {
        var data = SpiritWorld.Data.get(server);
        data.entrance = ring.immutable();
        data.entranceVersion = BUILD.layout(server).version();
        data.entranceOurs = ours;
        data.entranceOff = false;
        data.setDirty();
    }

    /** Staff raise the gate at once, its ring round {@code ring}. */
    public static boolean set(ServerLevel level, BlockPos ring) {
        if (BUILD.placeAll(level, ring) == 0) return false;
        stands(level.getServer(), ring, false);
        return true;
    }

    /** Turns the gate off. Its blocks stay, and it isn't raised again by itself. */
    public static void clear(MinecraftServer server) {
        var data = SpiritWorld.Data.get(server);
        data.entrance = null;
        data.entranceOff = true;
        data.setDirty();
    }

    // ---- it can't be taken apart ----

    /** Whether a block is part of the gate: its islet and ring, and the walk to it. */
    public static boolean inside(Level level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD || !(level instanceof ServerLevel s)) return false;
        BlockPos ring = at(s.getServer());
        if (ring == null) return false;
        int dx = Math.abs(pos.getX() - ring.getX()), dy = pos.getY() - ring.getY(), dz = pos.getZ() - ring.getZ();
        return dx <= 13 && dy >= -16 && dy <= 22 && dz >= -12 && dz <= 14;
    }

    public static boolean protects(Level level, BlockPos pos, Entity who) {
        return inside(level, pos) && !(who instanceof ServerPlayer p && p.isCreative());
    }

    // ---- commands ----

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("entrance").requires(s -> s.hasPermission(2))
                .executes(c -> {
                    String at = where(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal(at.isEmpty()
                            ? "The Gate of Keys doesn't stand yet. It raises itself behind the Spirit's Grave once /fc quest setup has built that, or stand where its ring should be and run /spiritworld entrance set."
                            : at), false);
                    return at.isEmpty() ? 0 : 1;
                })
                .then(Commands.literal("set").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    if (p.level().dimension() != Level.OVERWORLD) {
                        p.sendSystemMessage(Component.literal("The Gate of Keys stands in the Overworld. Go there first."));
                        return 0;
                    }
                    BlockPos ring = p.blockPosition().above();                       // the ring stands on a step
                    NEXT_TRY.put(p.getUUID(), p.level().getGameTime() + 200);        // whoever sets it stands in the veil
                    if (!set(p.serverLevel(), ring)) return 0;
                    p.sendSystemMessage(Component.literal("The Gate of Keys stands at " + ring.toShortString()
                            + ", facing south. Its walk reaches 14 blocks that way.").withStyle(s -> s.withColor(GOLD)));
                    return 1;
                }))
                .then(Commands.literal("clear").executes(c -> {
                    clear(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("The Gate of Keys is turned off (its blocks stay). /spiritworld entrance set raises it where you stand."), true);
                    return 1;
                }));
    }

    public static void reset() {
        NEXT_TRY.clear();
        BUILD.reset();
    }
}
