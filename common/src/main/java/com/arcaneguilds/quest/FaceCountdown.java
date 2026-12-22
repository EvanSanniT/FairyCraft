package com.arcaneguilds.quest;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Reward;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import com.mojang.brigadier.CommandDispatcher;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Step 4.15: the Face countdown. Several Faces rise in the Overworld, each with a Face Warden, and everyone sees one
 * clock. Beating a Warden silences its Face and pays whoever fought it; silencing them all pays a bonus. If the clock
 * runs out, Mana comes back at half speed in the Overworld for ten minutes. A Face is made of display entities, so no
 * block is ever placed or broken, and nothing of it is left behind when it ends or the server restarts.
 *
 * <p>It starts by itself while someone's Tartaros quest asks for Faces, and on a dedicated server every few hours once a
 * mage of Tartaros' rating is on. Staff: {@code /fc faces start|stop}.
 */
public final class FaceCountdown {
    private FaceCountdown() {}

    static final int LENGTH = 20 * 60 * 12, PULSE = 20 * 60 * 10, EVERY = 20 * 60 * 60 * 5, REST = 20 * 60 * 5;
    static final float PULSE_REGEN = .5f;
    static final String TAG = "arcaneguilds_face";
    /** Where a Warden stands from its Face. */
    private static final BlockPos WARDEN = new BlockPos(0, 0, 3);
    private static final int GREY = 0x9A8FB0, FALLBACK_RATING = 529;

    static final class Face {
        final BlockPos at;
        UUID warden;
        final List<Entity> parts = new ArrayList<>();
        final Set<UUID> helpers = new HashSet<>();
        boolean silent;

        Face(BlockPos at) {
            this.at = at;
        }
    }

    private static final List<Face> FACES = new ArrayList<>();
    private static ServerLevel level;
    private static int rating;
    private static long endsAt, nextAt = -1, restUntil, pulseUntil;
    /** The entity being added right now, let through before its Face knows it. */
    private static boolean adding;

    static void init() {
        EntityEvent.LIVING_HURT.register((victim, source, amount) -> {
            if (!FACES.isEmpty() && source.getEntity() instanceof ServerPlayer p) {
                var f = of(victim.getUUID());
                if (f != null) f.helpers.add(p.getUUID());
            }
            return EventResult.pass();
        });
        EntityEvent.LIVING_DEATH.register((victim, source) -> {
            var f = FACES.isEmpty() ? null : of(victim.getUUID());
            if (f != null) silence(f);
            return EventResult.pass();
        });
        EntityEvent.ADD.register((entity, world) -> {
            // Pieces of a Face that is over (saved in a chunk nobody had loaded, or a restart) don't come back.
            if (world.isClientSide || adding || !entity.getTags().contains(TAG)) return EventResult.pass();
            for (var f : FACES)
                if (!f.silent && (entity.getUUID().equals(f.warden) || f.parts.stream().anyMatch(e -> e.getUUID().equals(entity.getUUID()))))
                    return EventResult.pass();
            return EventResult.interruptFalse();
        });
        LifecycleEvent.SERVER_STOPPING.register(s -> {
            clear();
            nextAt = -1;
            restUntil = pulseUntil = 0;
        });
    }

    public static boolean running() {
        return !FACES.isEmpty();
    }

    /** The Mana recovery share while a pulse lasts: half in the Overworld, else all of it. */
    public static float regenShare(ServerPlayer p) {
        return pulseUntil > 0 && p.server.getTickCount() < pulseUntil && p.level().dimension() == Level.OVERWORLD ? PULSE_REGEN : 1;
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        long now = server.getTickCount();
        if (running()) {
            if (now >= endsAt) end(server, false);
            else if (now % 200 == 0)
                for (var p : server.getPlayerList().getPlayers()) com.arcaneguilds.core.network.ModNetwork.sync(p);
            return;
        }
        if (now < restUntil) return;
        for (var p : server.overworld().players())
            if (fits(p) && asksForFaces(p)) {
                start(server, p);
                return;
            }
        if (!server.isDedicatedServer()) return;
        if (nextAt < 0) nextAt = now + EVERY / 2;
        if (now < nextAt) return;
        for (var p : server.overworld().players())
            if (fits(p) && Quests.rating(p) >= FALLBACK_RATING) {
                nextAt = now + EVERY;
                start(server, p);
                return;
            }
    }

    private static boolean fits(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.isCreative();
    }

    private static boolean asksForFaces(ServerPlayer p) {
        if (!Quests.hasActive(p)) return false;
        boolean[] asks = {false};
        Quests.forCurrent(p, TaskType.FACE, (q, at, t) -> asks[0] = true);
        return asks[0];
    }

    /** How many Faces rise for this many mages in the Overworld. */
    static int count(int mages) {
        return Math.clamp(mages + 2, 3, 6);
    }

    /** Starts a countdown round {@code first} and the other mages in the Overworld; false if one is on or nobody is there. */
    public static boolean start(MinecraftServer server, ServerPlayer first) {
        level = server.overworld();
        if (running() || first == null || first.level() != level) return false;
        var mages = new ArrayList<ServerPlayer>();
        mages.add(first);
        // Not round a mage whose surroundings are still loading: that Warden would stand where nobody can reach it.
        for (var p : level.players()) if (p != first && fits(p) && level.isPositionEntityTicking(p.blockPosition())) mages.add(p);
        int sum = 0;
        for (var p : mages) sum += Quests.rating(p);
        rating = Math.max(1, sum / mages.size());
        for (int i = 0; i < count(mages.size()); i++) {
            var f = new Face(spot(mages.get(i % mages.size())));
            FACES.add(f);
            raise(f, first);
        }
        endsAt = server.getTickCount() + LENGTH;
        say(server, "A Face has risen. " + FACES.size() + " stand in the Overworld. Beat every Face Warden within "
                + LENGTH / 1200 + " minutes, or Mana will return at half speed.", ChatFormatting.RED);
        for (var p : server.getPlayerList().getPlayers()) {
            p.playNotifySound(SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, .6f, .6f);
            Quests.changed(p);
        }
        return true;
    }

    /** Somewhere near a mage where the world is running, away from the Faces already up. */
    private static BlockPos spot(ServerPlayer near) {
        var rng = level.getRandom();
        for (int tries = 0; tries < 24; tries++) {
            double angle = rng.nextDouble() * Math.PI * 2, dist = tries < 16 ? 45 + rng.nextInt(45) : 14 + rng.nextInt(20);
            BlockPos at = BlockPos.containing(near.getX() + Math.cos(angle) * dist, near.getY(), near.getZ() + Math.sin(angle) * dist);
            if (!level.isPositionEntityTicking(at) || !level.isPositionEntityTicking(at.offset(WARDEN))) continue;
            BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
            if (FACES.stream().anyMatch(f -> f.at.closerThan(ground, 24)) && tries < 23) continue;
            return ground;
        }
        return near.blockPosition();
    }

    private static void raise(Face f, ServerPlayer owner) {
        adding = true;
        try {
            for (var part : FaceStatue.PARTS) {
                var tag = part.tag(f.at);
                var e = EntityType.loadEntityRecursive(tag, level, x -> x);
                if (e == null) continue;
                e.addTag(TAG);
                f.parts.add(e);
                level.addFreshEntity(e);
            }
            var quest = new Quest("face:warden", "", "Face Countdown", "", "", "", rating, 1, List.of(), List.of(), Reward.NONE, "", "", 0, 0);
            var task = new Task(TaskType.DEFEAT, "minecraft:wither_skeleton", 1, "", "Face Warden", Role.MINIBOSS, "", 1.4, GREY, "");
            Mob w = Quests.spawnFoe(level, task, quest, owner.getUUID(), f.at.offset(WARDEN));
            if (w != null) {
                w.addTag(TAG);
                f.warden = w.getUUID();
            }
        } finally {
            adding = false;
        }
    }

    private static Face of(UUID warden) {
        for (var f : FACES) if (!f.silent && warden.equals(f.warden)) return f;
        return null;
    }

    private static void silence(Face f) {
        f.silent = true;
        f.parts.forEach(Entity::discard);
        var server = level.getServer();
        // Everyone who hit the Warden, and their party beside them.
        var paid = new HashSet<ServerPlayer>();
        for (UUID id : f.helpers) {
            var p = server.getPlayerList().getPlayer(id);
            if (p != null) paid.addAll(Party.nearby(p));
        }
        for (var p : paid) {
            f.helpers.add(p.getUUID());
            pay(p, 1);
            Quests.onFaceSilenced(p);
        }
        level.playSound(null, f.at, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 3f, .6f);
        int left = left();
        if (left > 0) say(server, "Face silenced. " + left + (left == 1 ? " still stands." : " still stand."), ChatFormatting.YELLOW);
        else end(server, true);
    }

    private static void pay(ServerPlayer p, double share) {
        long jewel = Math.round(WorldEvents.jewel(rating) * share), xp = Math.round(WorldEvents.xp(rating) * share);
        Jewels.pay(p.server, p.getUUID(), jewel, "FairyCraft: Face silenced");
        Progression.addXp(p, xp);
        p.sendSystemMessage(Component.literal("+" + Jewels.amount(jewel) + ", +" + xp + " XP").withStyle(ChatFormatting.GOLD));
    }

    /** Faces not silenced yet (tests). */
    public static int standing() {
        return left();
    }

    static int left() {
        return (int) FACES.stream().filter(f -> !f.silent).count();
    }

    static void end(MinecraftServer server, boolean won) {
        if (!running()) return;
        if (won) {
            var helpers = new HashSet<UUID>();
            for (var f : FACES) helpers.addAll(f.helpers);
            for (UUID id : helpers) {
                var p = server.getPlayerList().getPlayer(id);
                if (p == null) continue;
                pay(p, .5);
                Seasons.add(p, SeasonRules.EVENT_MARKS);
            }
            say(server, "Every Face is silent.", ChatFormatting.GREEN);
        } else {
            pulseUntil = server.getTickCount() + PULSE;
            say(server, "The pulse went off. Mana returns at half speed in the Overworld for " + PULSE / 1200 + " minutes.", ChatFormatting.RED);
        }
        clear();
        restUntil = server.getTickCount() + REST;
        for (var p : server.getPlayerList().getPlayers()) Quests.changed(p);
    }

    private static void clear() {
        for (var f : FACES) {
            f.parts.forEach(Entity::discard);
            if (level != null && f.warden != null && level.getEntity(f.warden) instanceof LivingEntity w && w.isAlive()) w.discard();
        }
        FACES.clear();
    }

    /** The living Wardens (tests). */
    public static List<Mob> wardens() {
        var out = new ArrayList<Mob>();
        for (var f : FACES) if (!f.silent && f.warden != null && level.getEntity(f.warden) instanceof Mob m && m.isAlive()) out.add(m);
        return out;
    }

    /** Stops the countdown now with no pay and no pulse (staff, tests). */
    public static void stop(MinecraftServer server) {
        clear();
        pulseUntil = 0;
        restUntil = server.getTickCount() + REST;
        for (var p : server.getPlayerList().getPlayers()) Quests.changed(p);
    }

    /** Lets the clock run out now (tests). */
    public static void runOut(MinecraftServer server) {
        end(server, false);
    }

    /** The HUD points at the nearest standing Face. */
    static void writeHud(ServerPlayer p, CompoundTag t) {
        if (!running()) return;
        Face near = null;
        for (var f : FACES)
            if (!f.silent && (near == null || f.at.distSqr(p.blockPosition()) < near.at.distSqr(p.blockPosition()))) near = f;
        if (near == null) return;
        var ev = new CompoundTag();
        ev.putString("title", "Face Countdown");
        ev.putString("tdim", Level.OVERWORLD.location().toString());
        ev.putInt("tx", near.at.getX());
        ev.putInt("ty", near.at.getY());
        ev.putInt("tz", near.at.getZ());
        ev.putInt("left", (int) Math.max(0, (endsAt - p.server.getTickCount()) / 20));
        ev.putInt("faces", left());
        t.put("world_event", ev);
    }

    private static void say(MinecraftServer server, String line, ChatFormatting colour) {
        server.getPlayerList().broadcastSystemMessage(Component.literal("[Face] ").withStyle(ChatFormatting.DARK_PURPLE)
                .append(Component.literal(line).withStyle(colour)), false);
    }

    static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("fc").then(Commands.literal("faces").requires(s -> s.hasPermission(2))
                .then(Commands.literal("start").executes(c -> {
                    boolean ok = start(c.getSource().getServer(), c.getSource().getPlayerOrException());
                    if (!ok) c.getSource().sendFailure(Component.literal("Can't start: a countdown is on, or you aren't in the Overworld"));
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("stop").executes(c -> {
                    stop(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("The Face countdown is stopped"), true);
                    return 1;
                }))));
    }
}
