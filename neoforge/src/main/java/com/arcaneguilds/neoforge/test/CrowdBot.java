package com.arcaneguilds.neoforge.test;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.Deflater;

/**
 * One simulated player: joins through the player list, answers the server the way a client does, and walks with real
 * movement packets. Everything sent to it is encoded and compressed on other threads, as Netty does, and then dropped.
 */
final class CrowdBot {
    enum Role { TOWN, FIGHT, EXPLORE, DUEL }

    static final AtomicLong PACKETS = new AtomicLong(), BYTES = new AtomicLong(), BACKLOG = new AtomicLong(), FAILED = new AtomicLong();
    private static final int COMPRESS_FROM = 256;
    private static final double WALK = 0.2, SPRINT = 0.28;
    private static final ExecutorService[] WIRES = new ExecutorService[4];

    static {
        for (int i = 0; i < WIRES.length; i++) {
            WIRES[i] = Executors.newSingleThreadExecutor(r -> {
                var thread = new Thread(r, "Crowd wire");
                thread.setDaemon(true);
                return thread;
            });
        }
    }

    final ServerPlayer player;
    final Role role;
    private Vec3 home;
    private final Random random;
    private final LoadTest.Mage mage;
    private final Queue<Packet<?>> replies = new ConcurrentLinkedQueue<>();
    private CrowdBot foe;
    private List<? extends LivingEntity> targets = List.of();
    private double heading;
    private long turnAt;
    private boolean landed;
    private LivingEntity aim;
    private long stuckUntil;

    CrowdBot(MinecraftServer server, int index, Role role, Vec3 home) {
        this.role = role;
        this.home = home;
        random = new Random(271_828L + index);
        heading = random.nextDouble() * Math.PI * 2;
        String name = "Crowd" + index;
        var profile = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name);
        var client = new ClientInformation("en_us", 12, ChatVisiblity.FULL, true, 127, HumanoidArm.RIGHT, false, true);
        var cookie = new CommonListenerCookie(profile, 0, client, false, ConnectionType.NEOFORGE);
        player = new ServerPlayer(server, server.overworld(), profile, client);
        var wire = new Wire(GameProtocols.CLIENTBOUND_TEMPLATE.bind(
                RegistryFriendlyByteBuf.decorator(server.registryAccess(), ConnectionType.NEOFORGE)), WIRES[index % WIRES.length]);
        new EmbeddedChannel(wire);
        server.getPlayerList().placeNewPlayer(wire, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        LoadTest.arm(player, LoadTest.SCHOOLS.get(index % LoadTest.SCHOOLS.size()));
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
        player.teleportTo(server.overworld(), home.x, home.y, home.z, 0, 0);
        mage = LoadTest.ready(player, home, server.getTickCount(), index);
    }

    void fights(CrowdBot other) {
        foe = other;
        other.foe = this;
    }

    /** What a client and its connection do in one tick. */
    void tick(long now) {
        for (Packet<?> packet; (packet = replies.poll()) != null; ) {
            if (packet instanceof ClientboundPlayerPositionPacket p)
                player.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(p.getId()));
            else if (packet instanceof ClientboundKeepAlivePacket p)
                player.connection.handleKeepAlive(new ServerboundKeepAlivePacket(p.getId()));
            else player.connection.handleChunkBatchReceived(new ServerboundChunkBatchReceivedPacket(9));
        }
        player.connection.tick();
        player.setHealth(player.getMaxHealth());   // it can be hunted and hit, but the test needs it alive
        player.getFoodData().setFoodLevel(20);
        player.clearFire();
        if (player.level() != player.server.overworld() || !player.position().closerThan(home, 260)) {
            player.teleportTo(player.server.overworld(), home.x, home.y, home.z, 0, 0);
            return;
        }
        if (!landed) {   // dryLand only guessed the height
            if (!player.serverLevel().hasChunk(Mth.floor(home.x) >> 4, Mth.floor(home.z) >> 4)) return;
            home = new Vec3(home.x, top(player.serverLevel(), Mth.floor(home.x), Mth.floor(home.z)), home.z);
            player.teleportTo(home.x, home.y, home.z);
            landed = true;
            return;
        }
        switch (role) {
            case TOWN -> { if (now / 100 % 3 != player.getId() % 3) walk(now, WALK, 140); }   // stands still a third of the time
            case EXPLORE -> walk(now, SPRINT, 200);
            case FIGHT -> {
                if ((now + player.getId()) % 10 == 0) targets = player.serverLevel().getEntitiesOfClass(Monster.class,
                        player.getBoundingBox().inflate(24, 8, 24), e -> e.isAlive() && player.hasLineOfSight(e));
                chase(now);
                walk(now, SPRINT, 40);
                fight(now);
            }
            case DUEL -> {
                targets = foe == null ? List.of() : List.of(foe.player);
                chase(now);
                walk(now, SPRINT, 10);
                fight(now);
            }
        }
    }

    /** Heads for the nearest target twice a second until it is a few blocks away. */
    private void chase(long now) {
        if ((now + player.getId()) % 10 != 0) return;
        aim = targets.stream().filter(LivingEntity::isAlive).min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (aim == null || aim.closerThan(player, 4) || now < stuckUntil) return;
        heading = Math.atan2(aim.getZ() - player.getZ(), aim.getX() - player.getX());
        turnAt = now + 20;
    }

    private void fight(long now) {
        mage.magic.regen(mage.magic.maxMana());
        if (aim != null && aim.closerThan(player, 12)) LoadTest.cast(mage, List.of(aim), now);
    }

    private void walk(long now, double speed, double range) {
        if (now >= turnAt) turn(now, range);
        ServerLevel level = player.serverLevel();
        double x = player.getX() + Math.cos(heading) * speed, z = player.getZ() + Math.sin(heading) * speed;
        if (!level.hasChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4)) return;
        double y = top(level, Mth.floor(x), Mth.floor(z)), dy = y - player.getY();
        if (dy > 1.3 || dy < -3.5) {
            turn(now, range);
            // stands on something the height map does not know, such as a floor inside a house
            if (Math.abs(player.getY() - top(level, player.getBlockX(), player.getBlockZ())) > 3.5) player.teleportTo(home.x, home.y, home.z);
            return;
        }
        if (dy > 0.1) {   // jumps first, then steps on
            x = player.getX();
            z = player.getZ();
        }
        float yaw = (float) Math.toDegrees(heading) - 90, pitch = 0;
        if (aim != null && aim.isAlive()) {   // keeps its eyes on the target, since many spells go off a moment after the key
            var to = aim.getBoundingBox().getCenter().subtract(player.getEyePosition());
            yaw = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
            pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        }
        var before = player.position();
        player.connection.handleMovePlayer(new ServerboundMovePlayerPacket.PosRot(x, y, z, yaw, pitch, true));
        if (player.position().distanceToSqr(before) < 1e-4) {   // ran into something, as a person would notice
            stuckUntil = now + 40;
            turn(now, range);
        }
    }

    private void turn(long now, double range) {
        turnAt = now + 60 + random.nextInt(140);
        heading = player.position().closerThan(home, range) ? random.nextDouble() * Math.PI * 2
                : Math.atan2(home.z - player.getZ(), home.x - player.getX());
    }

    private static int top(ServerLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** Whether the land it can see is loaded. */
    boolean settled() {
        int view = player.server.getPlayerList().getViewDistance(), x = player.getBlockX() >> 4, z = player.getBlockZ() >> 4;
        for (int dx = -view; dx <= view; dx += view) {
            for (int dz = -view; dz <= view; dz += view) if (!player.serverLevel().hasChunk(x + dx, z + dz)) return false;
        }
        return true;
    }

    /** Dry land near a point, worked out from the terrain's shape without loading it. */
    static Vec3 dryLand(ServerLevel level, double angle, double radius) {
        var source = level.getChunkSource();
        int x = 0, z = 0, y = 0;
        for (int i = 0; i < 40; i++) {
            x = (int) (Math.cos(angle) * (radius + i * 48));
            z = (int) (Math.sin(angle) * (radius + i * 48));
            y = source.getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, source.randomState());
            if (y > level.getSeaLevel() + 1) break;
        }
        return Vec3.atBottomCenterOf(new BlockPos(x, y, z));
    }

    private final class Wire extends Connection {
        private final ProtocolInfo<ClientGamePacketListener> protocol;
        private final ExecutorService thread;

        Wire(ProtocolInfo<ClientGamePacketListener> protocol, ExecutorService thread) {
            super(PacketFlow.SERVERBOUND);
            this.protocol = protocol;
            this.thread = thread;
        }

        @Override
        public void send(Packet<?> packet, PacketSendListener listener, boolean flush) {
            if (packet instanceof ClientboundPlayerPositionPacket || packet instanceof ClientboundKeepAlivePacket
                    || packet instanceof ClientboundChunkBatchFinishedPacket) replies.add(packet);
            BACKLOG.incrementAndGet();
            thread.execute(() -> {
                encode(packet);
                BACKLOG.decrementAndGet();
            });
        }

        @SuppressWarnings("unchecked")
        private void encode(Packet<?> packet) {
            if (packet instanceof ClientboundBundlePacket bundle) {
                bundle.subPackets().forEach(this::encode);
                return;
            }
            var out = Unpooled.buffer();
            try {
                protocol.codec().encode(out, (Packet<? super ClientGamePacketListener>) packet);
                int size = out.readableBytes();
                BYTES.addAndGet(size < COMPRESS_FROM ? size + 2 : compressed(out.array(), size) + 5);
                PACKETS.incrementAndGet();
            } catch (RuntimeException e) {
                if (FAILED.getAndIncrement() == 0) LogUtils.getLogger().warn("Crowd test can't encode {}", packet.type(), e);
            } finally {
                out.release();
            }
        }

        private static int compressed(byte[] bytes, int size) {
            var deflater = new Deflater();
            deflater.setInput(bytes, 0, size);
            deflater.finish();
            var buffer = new byte[8192];
            int total = 0;
            while (!deflater.finished()) total += deflater.deflate(buffer);
            deflater.end();
            return total;
        }
    }
}
