package com.arcaneguilds.world.edolas;

import com.arcaneguilds.core.platform.PlayerStore;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * E1.4: the Anima Gate, a floating stone ring in the Overworld. Walking through its centre takes you to
 * the Edolas arrival point. You need the gate's mage level (or any prestige) and the Gate questline
 * (E1.6; until then staff unlock players with {@code /edolas gate unlock}). Staff always pass.
 * Staff place the ring where they want it with {@code /edolas gate set}, so no hub coordinates are hard-coded.
 */
public final class AnimaGate {
    /** Ring radius in blocks; you pass if you're inside the opening and within half a block of its plane. */
    public static final int RADIUS = 4;
    public static final String UNLOCKED = "arcaneguilds.edolas_gate", VISITED = "arcaneguilds.edolas_visited",
            RETURN = "arcaneguilds.edolas_return";
    public static final String NOT_UNLOCKED = "The ring is dark. Find out where the rifts lead first.";
    private static final int CHECK_EVERY = 5, RETRY_TICKS = 60;

    private static final Map<UUID, Long> nextTry = new HashMap<>();

    private AnimaGate() {}

    /** Whether a point is inside the ring's opening (the ring stands upright, facing north–south). */
    public static boolean inOpening(BlockPos centre, Vec3 at) {
        double dx = at.x - (centre.getX() + .5), dy = at.y + .9 - (centre.getY() + .5), dz = at.z - (centre.getZ() + .5);
        return Math.abs(dz) <= .6 && dx * dx + dy * dy <= (RADIUS - 1) * (RADIUS - 1);
    }

    /** Why this player can't pass, or null if they can. */
    public static String refusal(ServerPlayer p) {
        return refusal(p, p.hasPermissions(2));
    }

    /** As {@link #refusal(ServerPlayer)}, with staff (permission level 2) given separately. */
    public static String refusal(ServerPlayer p, boolean staff) {
        if (staff) return null;
        var d = PlayerStore.INSTANCE.magic(p);
        int need = EdolasData.get(p.server).gateLevel();
        if (d.prestige() == 0 && d.level() < need) return "The ring won't open for you yet. Reach mage level " + need + ".";
        if (!PlayerStore.INSTANCE.extra(p).getBoolean(UNLOCKED)) return NOT_UNLOCKED;
        return null;
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % CHECK_EVERY != 0) return;
        var centre = EdolasData.get(server).gate();
        if (centre == null) return;
        long now = server.overworld().getGameTime();
        // A copy: entering Edolas removes the player from the Overworld's list.
        for (ServerPlayer p : java.util.List.copyOf(server.overworld().players())) {
            if (p.isSpectator() || !p.isAlive() || !p.blockPosition().closerThan(centre, NEAR)) continue;
            boolean open = beyond(server);                   // the other side is loaded for whoever comes near
            if (!inOpening(centre, p.position())) continue;
            if (now < nextTry.getOrDefault(p.getUUID(), 0L)) continue;
            if (!open && refusal(p) == null) {
                p.displayClientMessage(Component.literal("The ring is opening. Stay in it a moment."), true);
                continue;
            }
            nextTry.put(p.getUUID(), now + RETRY_TICKS);
            GateQuest.turnIn(p);
            String no = refusal(p);
            if (no != null) p.displayClientMessage(Component.literal(no), true);
            else enter(p);
        }
    }

    /** How near somebody has to be for the ring to start loading the other side. */
    private static final int NEAR = 24;

    /** Whether the arrival point in Edolas is loaded; asks for it if it isn't. */
    public static boolean beyond(MinecraftServer server) {
        ServerLevel edolas = server.getLevel(Edolas.LEVEL);
        if (edolas == null) return true;
        var at = EdolasData.get(server).arrival(edolas);
        com.arcaneguilds.world.Ahead.load(edolas, at, 2);
        return com.arcaneguilds.world.Ahead.ready(edolas, at, 2);
    }

    public static boolean enter(ServerPlayer p) {
        ServerLevel edolas = p.server.getLevel(Edolas.LEVEL);
        if (edolas == null) {
            p.displayClientMessage(Component.literal("Edolas is unavailable on this server."), true);
            return false;
        }
        var extra = PlayerStore.INSTANCE.extra(p);
        var back = new CompoundTag();
        back.putString("dimension", p.level().dimension().location().toString());
        back.putDouble("x", p.getX());
        back.putDouble("y", p.getY());
        back.putDouble("z", p.getZ());
        extra.put(RETURN, back);
        boolean first = !extra.getBoolean(VISITED);
        extra.putBoolean(VISITED, true);

        var data = EdolasData.get(p.server);
        BlockPos at = data.landing(edolas);
        // A 2-second fade: brief blindness while the title fades in.
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, false));
        p.teleportTo(edolas, at.getX() + .5, at.getY(), at.getZ() + .5, data.facing(p.getYRot()), 0);
        p.resetFallDistance();
        p.connection.send(new ClientboundSetTitlesAnimationPacket(40, 50, 20));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("EDOLAS").withStyle(s -> s.withColor(0xB5E853))));
        if (first) {
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Your magic will not work on the other side.")));
            p.sendSystemMessage(Component.literal("Your magic will not work on the other side. An X-Ball lets it answer for a while, and /spawn takes you home. Next time, /warp edolas brings you straight back."));
        } else {
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.empty()));
        }
        return true;
    }

    /** Builds the ring of stone around the stored centre (a staff structure placement, not magic). */
    public static int build(ServerLevel level, BlockPos centre) {
        int placed = 0;
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState(), rune = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        for (int x = -RADIUS; x <= RADIUS; x++)
            for (int y = -RADIUS; y <= RADIUS; y++) {
                double r = Math.sqrt(x * x + y * y);
                if (r < RADIUS - .5 || r > RADIUS + .5) continue;
                boolean axis = x == 0 || y == 0;
                level.setBlockAndUpdate(centre.offset(x, y, 0), axis ? rune : stone);
                placed++;
            }
        return placed;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("gate")
                .executes(c -> {
                    var data = EdolasData.get(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal(data.gate() == null
                            ? "The Rift Gate isn't placed yet. Stand where its centre should be and run /edolas gate set."
                            : "Rift Gate at " + data.gate().toShortString() + ", mage level " + data.gateLevel() + "."), false);
                    return 1;
                })
                .then(Commands.literal("set").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    if (p.level().dimension() != Level.OVERWORLD) {
                        p.sendSystemMessage(Component.literal("Place the Rift Gate in the Overworld."));
                        return 0;
                    }
                    // The ring rests on the ground: its lowest stones replace the block under your feet.
                    var centre = BlockPos.containing(p.getX(), p.getY() + RADIUS - 1, p.getZ());
                    EdolasData.get(p.server).setGate(centre);
                    int n = build(p.serverLevel(), centre);
                    p.sendSystemMessage(Component.literal("Rift Gate placed at " + centre.toShortString() + " (" + n + " blocks)."));
                    return 1;
                }))
                .then(Commands.literal("clear").executes(c -> {
                    EdolasData.get(c.getSource().getServer()).setGate(null);
                    c.getSource().sendSuccess(() -> Component.literal("Rift Gate turned off (its blocks stay)."), true);
                    return 1;
                }))
                .then(Commands.literal("level").then(Commands.argument("level", IntegerArgumentType.integer(1, 100)).executes(c -> {
                    int lv = IntegerArgumentType.getInteger(c, "level");
                    EdolasData.get(c.getSource().getServer()).setGateLevel(lv);
                    c.getSource().sendSuccess(() -> Component.literal("The Rift Gate now needs mage level " + lv + "."), true);
                    return 1;
                })))
                .then(Commands.literal("unlock").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    var t = EntityArgument.getPlayer(c, "player");
                    PlayerStore.INSTANCE.extra(t).putBoolean(UNLOCKED, true);
                    c.getSource().sendSuccess(() -> Component.literal("Unlocked the Rift Gate for " + t.getGameProfile().getName() + "."), true);
                    return 1;
                })));
    }

    public static void quit(ServerPlayer p) {
        nextTry.remove(p.getUUID());
    }

    public static void reset() {
        nextTry.clear();
    }
}
