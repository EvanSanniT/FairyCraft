package com.arcaneguilds.world.edolas.parkour;

import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.architectury.event.CompoundEventResult;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * E2.5 Capital Parkour (PLAN.md). Step on the start pad and the clock runs; checkpoints (in stage order, none
 * skipped) save your place. Landing anywhere but on the course ({@link ParkourCourse}), a fall of more than
 * {@link ParkourRules#FALL_RESET} blocks, water or lava puts you back on the last one, unhurt, and the finish pad stops the clock once every stage is done. While a run is on, the
 * course is on foot: movement forms, vehicles, elytra, flying, ender pearls, chorus fruit and wind charges don't
 * work. Times go on a weekly and an all-time board (top 10) shown at the start; a first clear gives 32 Lacrima
 * Shards and the "Wall Runner" advancement, and this week's fastest runner leaves a lacrima trail.
 *
 * <p>E3 hook: Royal Army patrols should treat the course as off limits (so it doubles as an escape route); they can
 * ask {@link #onCourse} once patrols exist.
 */
public final class Parkour {
    private Parkour() {}

    public static final String TITLE = "Capital Parkour";
    public static final ResourceLocation WALL_RUNNER = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "edolas/wall_runner");
    static final String BOARD_TAG = "arcaneguilds_parkour_board";
    private static final DustParticleOptions TRAIL = new DustParticleOptions(new Vector3f(0.34F, 0.9F, 0.82F), 1.0F);

    static final class Run {
        /** The start pad, where leaving takes you back to. */
        final BlockPos startPad;
        long begun, lastStartTouch;
        int stage, falls;
        BlockPos checkpoint;
        float yaw;
        final ResourceKey<Level> dimension;
        /** Where the course may be stood on, if it is one we know, and where its file's 0, 0, 0 is. */
        @Nullable ParkourCourse course;
        BlockPos zero = BlockPos.ZERO;
        /** Jumps into this section, and the height last stood at. */
        int step;
        double stood;
        /** A line that takes the clock's place above the hotbar for a moment. */
        @Nullable Component notice;
        long noticeUntil;

        Run(long now, BlockPos pad, float yaw, ResourceKey<Level> dimension) {
            this.startPad = pad;
            this.begun = now;
            this.lastStartTouch = now;
            this.checkpoint = pad;
            this.yaw = yaw;
            this.dimension = dimension;
            this.stood = pad.getY();
        }

        /** The section being run: from this stage's checkpoint to the next. */
        int section() {
            return stage + 1;
        }

        /** A checkpoint (or the start) is reached, or returned to. */
        void from(BlockPos pad, float yaw) {
            checkpoint = pad;
            float way = course == null ? Float.NaN : course.facing(section());
            this.yaw = Float.isNaN(way) ? yaw : way;
            step = 0;
            stood = pad.getY();
        }
    }

    private static final Map<UUID, Run> runs = new HashMap<>();
    private static final Map<UUID, Vec3> trailLast = new HashMap<>();
    private static boolean boardPending;
    /** Real-time clock for the leaderboard week; tests can set it. */
    public static LongSupplier clock = System::currentTimeMillis;

    /** Whether {@code p} has ever finished the course. Clearing the boards doesn't take it back. */
    public static boolean finished(ServerPlayer p) {
        return ParkourData.get(p.server).cleared.contains(p.getUUID());
    }

    public static boolean running(ServerPlayer p) {
        return runs.containsKey(p.getUUID());
    }

    /** The stage reached in the player's current run, or -1 with no run. */
    public static int stage(ServerPlayer p) {
        Run r = runs.get(p.getUUID());
        return r == null ? -1 : r.stage;
    }

    /** Ticks since the run started (the clock), or -1 with no run. */
    public static int elapsed(ServerPlayer p) {
        Run r = runs.get(p.getUUID());
        return r == null ? -1 : (int) (p.server.getTickCount() - r.begun);
    }

    public static @Nullable BlockPos checkpoint(ServerPlayer p) {
        Run r = runs.get(p.getUUID());
        return r == null ? null : r.checkpoint;
    }

    /** E3: is this spot part of the course? For now, its pads; patrols will want the course's whole area. */
    public static boolean onCourse(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof ParkourPadBlock;
    }

    /**
     * Says something about the run on the one line above the hotbar. Each message replaces the one before, and then the
     * clock comes back. Never in chat: a run passes a pad every few seconds.
     */
    private static void say(ServerPlayer p, @Nullable Run run, String text, ChatFormatting colour) {
        var line = Component.literal(text).withStyle(colour);
        if (run != null) {
            run.notice = line;
            run.noticeUntil = p.server.getTickCount() + ParkourRules.NOTICE_TICKS;
        }
        p.displayClientMessage(line, true);
    }

    // ---- the course under the pads ----

    /** A course we have drawn, its start pad and its first checkpoint (in its file's coordinates). */
    private record Known(ParkourCourse course, BlockPos start, BlockPos first) {}

    private static java.util.List<Known> known;

    private static java.util.List<Known> known(MinecraftServer server) {
        if (known != null) return known;
        var out = new java.util.ArrayList<Known>();
        try {
            var city = json(server, "royal_city");
            if (city != null && city.has("course")) {
                var spots = city.getAsJsonObject("spots");
                out.add(new Known(new ParkourCourse(city.getAsJsonArray("course")), vec(spots, "spire_start"), vec(spots, "spire_cp1")));
            }
            var meta = meta(server);
            if (meta != null && meta.has("course"))
                out.add(new Known(new ParkourCourse(meta.getAsJsonArray("course")), vec(meta, "start"), vec(meta.getAsJsonObject("checkpoints"), "1")));
        } catch (RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().warn("The parkour's course list can't be read; falls are told by height only", e);
        }
        return known = out;
    }

    /** Which course starts at this pad: one whose first checkpoint stands where it should. Null for a hand-built one. */
    private static void find(Run run, ServerLevel level) {
        for (var k : known(level.getServer())) {
            var state = level.getBlockState(run.startPad.offset(k.first.subtract(k.start)));
            if (state.getBlock() instanceof ParkourPadBlock pad && pad.kind == ParkourPadBlock.Kind.CHECKPOINT && state.getValue(ParkourPadBlock.STAGE) == 1) {
                run.course = k.course;
                run.zero = run.startPad.subtract(k.start);
                return;
            }
        }
    }

    /** For tests: the player's run is on this course, whose 0, 0, 0 stands at {@code zero}. */
    public static void course(ServerPlayer p, ParkourCourse course, BlockPos zero) {
        Run run = runs.get(p.getUUID());
        if (run == null) return;
        run.course = course;
        run.zero = zero;
        run.from(run.checkpoint, run.yaw);
    }

    /** What the line above the hotbar says about this run instead of the clock, or "" (tests). */
    public static String notice(ServerPlayer p) {
        Run run = runs.get(p.getUUID());
        return run == null || run.notice == null ? "" : run.notice.getString();
    }

    private enum Where { ON, FELL, GONE }

    /**
     * Whether the runner fell: they stand on something that isn't the course (or far back along it), or are below all of
     * it. On a course nobody drew for us, landing {@link ParkourRules#DROP} lower than they last stood is a fall.
     */
    private static Where where(ServerPlayer p, Run run) {
        double x = p.getX() - run.zero.getX(), y = p.getY() - run.zero.getY(), z = p.getZ() - run.zero.getZ();
        boolean known = run.course != null && run.course.knows(run.section());
        // Strolling off before the first jump isn't a fall: they walked over the start pad on their way somewhere.
        boolean waiting = known && run.stage == 0 && run.step == 0;
        if (p.isInWater() || p.isInLava()) return waiting ? Where.GONE : Where.FELL;
        if (!known) {
            if (Math.hypot(p.getX() - run.checkpoint.getX(), p.getZ() - run.checkpoint.getZ()) > ParkourRules.GONE) return Where.GONE;
            if (!p.onGround()) return Where.ON;
            if (ParkourRules.dropped(run.stood, p.getY()) && !onCourse(p.level(), p.blockPosition())) return Where.FELL;
            run.stood = p.getY();
            return Where.ON;
        }
        int section = run.section();
        if (run.course.away(section, x, z) > ParkourCourse.GONE) return Where.GONE;
        if (waiting && p.onGround() && Math.hypot(p.getX() - run.startPad.getX(), p.getZ() - run.startPad.getZ()) > ParkourRules.STROLL) return Where.GONE;
        if (run.course.under(section, y)) return waiting ? Where.GONE : Where.FELL;
        if (!p.onGround()) return Where.ON;
        int step = run.course.step(section, x, y, z);
        if (ParkourCourse.fell(run.step, step, run.stood - p.getY())) return waiting ? Where.ON : Where.FELL;
        run.step = step;
        run.stood = p.getY();
        return Where.ON;
    }

    /** Falls on the course never hurt: you are on your way back to the checkpoint. */
    public static boolean spares(net.minecraft.world.entity.Entity e, net.minecraft.world.damagesource.DamageSource source) {
        return source.is(net.minecraft.tags.DamageTypeTags.IS_FALL) && e instanceof ServerPlayer p && running(p);
    }

    // ---- pads ----

    static void onPad(ServerPlayer p, ParkourPadBlock.Kind kind, int padStage, BlockPos pos) {
        long now = p.server.getTickCount();
        Run run = runs.get(p.getUUID());
        switch (kind) {
            case START -> {
                if (p.isPassenger() || p.getAbilities().flying || p.isFallFlying()) {
                    p.displayClientMessage(Component.literal("The course is run on foot."), true);
                    return;
                }
                // Back on the start pad with no checkpoint yet (after a fall, say): the same run, its clock from now.
                boolean again = run != null && run.stage == 0 && pos.equals(run.startPad);
                boolean fresh = !again && (run == null || run.lastStartTouch < now - 1);
                Run r = fresh ? new Run(now, pos, p.getYRot(), p.level().dimension()) : run;
                r.lastStartTouch = now;
                r.begun = now;  // the clock starts as you step off
                r.stage = 0;
                runs.put(p.getUUID(), r);
                if (fresh) {
                    find(r, p.serverLevel());
                    r.from(pos, p.getYRot());
                    if (TravelModes.activeMode(p) != null) TravelModes.end(p, false);
                    int stages = ParkourData.get(p.server).stages;
                    say(p, r, TITLE + " · " + stages + " checkpoints, go! /parkour leave to stop", ChatFormatting.AQUA);
                    p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.4F);
                }
            }
            case CHECKPOINT -> {
                if (run == null) {
                    p.displayClientMessage(Component.literal("Start at the start pad to run the course."), true);
                    return;
                }
                switch (ParkourRules.checkpoint(run.stage, padStage)) {
                    case NEW -> {
                        run.stage = padStage;
                        run.from(pos, p.getYRot());
                        int stages = ParkourData.get(p.server).stages;
                        say(p, run, "Checkpoint " + padStage + "/" + stages + " · " + ParkourRules.time((int) (now - run.begun)), ChatFormatting.AQUA);
                        p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8F, 1.0F + padStage * 0.1F);
                    }
                    case SAME -> {
                        if (padStage == run.stage && !pos.equals(run.checkpoint)) {
                            run.checkpoint = pos;  // a second pad for the same stage: save the nearer place
                            run.yaw = p.getYRot();
                        }
                    }
                    case SKIPPED -> say(p, run, "You missed checkpoint " + (run.stage + 1) + ".", ChatFormatting.YELLOW);
                }
            }
            case FINISH -> {
                if (run == null) return;
                int stages = ParkourData.get(p.server).stages;
                if (!ParkourRules.canFinish(run.stage, stages)) {
                    say(p, run, "Reach all " + stages + " checkpoints first (" + run.stage + " so far).", ChatFormatting.YELLOW);
                    return;
                }
                finish(p, run, (int) (now - run.begun));
            }
        }
    }

    static void finish(ServerPlayer p, Run run, int ticks) {
        runs.remove(p.getUUID());
        var server = p.server;
        var data = ParkourData.get(server);
        data.rollWeek(ParkourRules.week(clock.getAsLong()));
        var entry = new ParkourRules.Entry(p.getUUID(), p.getGameProfile().getName(), ticks);
        UUID leaderBefore = leader(data);
        boolean bestAll = data.allTime.submit(entry);
        boolean bestWeek = data.weekly.submit(entry);
        data.setDirty();
        MutableComponent msg = Component.literal("Finished the " + TITLE + " in " + ParkourRules.time(ticks)).withStyle(ChatFormatting.GOLD);
        if (run.falls > 0) msg.append(Component.literal(" (" + run.falls + (run.falls == 1 ? " fall)" : " falls)")).withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(msg.append(Component.literal((bestAll ? ". New personal best! " : ". Best " + ParkourRules.time(data.allTime.best(p.getUUID()).ticks()) + ". ")
                + "#" + data.weekly.rank(p.getUUID()) + " this week, #" + data.allTime.rank(p.getUUID()) + " all time.")
                .withStyle(ChatFormatting.YELLOW)));
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.0F);
        com.arcaneguilds.world.edolas.faction.Factions.parkourCleared(p);  // E3.1
        if (data.cleared.add(p.getUUID())) {
            data.setDirty();
            var shards = new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), ParkourRules.FIRST_CLEAR_SHARDS);
            if (!p.getInventory().add(shards)) p.drop(shards, false);
            var adv = server.getAdvancements().get(WALL_RUNNER);
            if (adv != null) p.getAdvancements().award(adv, "cleared");
            p.sendSystemMessage(Component.literal("First clear: " + ParkourRules.FIRST_CLEAR_SHARDS + " Lacrima Shards, and you're a Wall Runner.")
                    .withStyle(ChatFormatting.AQUA));
        }
        if (bestWeek && p.getUUID().equals(leader(data)) && !p.getUUID().equals(leaderBefore))
            server.getPlayerList().broadcastSystemMessage(Component.literal(p.getGameProfile().getName()
                    + " is this week's fastest on the " + TITLE + " (" + ParkourRules.time(ticks) + ")!").withStyle(ChatFormatting.GOLD), false);
        if (bestAll || bestWeek) refreshBoard(server);
    }

    private static @Nullable UUID leader(ParkourData data) {
        var top = data.weekly.top(1);
        return top.isEmpty() ? null : top.get(0).id();
    }

    public static void cancel(ServerPlayer p, String why) {
        if (runs.remove(p.getUUID()) != null && why != null) say(p, null, TITLE + ": " + why, ChatFormatting.GRAY);
    }

    /**
     * The player leaves their run: it ends with no time, and they stand beside the start pad again (they may be 40
     * blocks up a course, so stopping where they are would be a fatal fall). False with no run.
     */
    public static boolean leave(ServerPlayer p) {
        Run run = runs.get(p.getUUID());
        if (run == null) return false;
        cancel(p, "you left the course. No time recorded.");
        var level = p.server.getLevel(run.dimension);
        if (level == null || p.level() != level || !p.isAlive()) return true;
        if (p.isPassenger()) p.stopRiding();
        BlockPos to = beside(level, run.startPad);
        p.teleportTo(level, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, p.getYRot(), 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.resetFallDistance();
        return true;
    }

    /** The nearest standing room two or three blocks from a pad, off the pad itself so the run doesn't start again. */
    static BlockPos beside(Level level, BlockPos pad) {
        for (int r = 2; r <= 3; r++)
            for (int dy = 0; dy >= -2; dy--)
                for (int dx = -r; dx <= r; dx++)
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        BlockPos at = pad.offset(dx, dy, dz);
                        if (level.getBlockState(at).isAir() && level.getBlockState(at.above()).isAir()
                                && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) return at;
                    }
        return pad;
    }

    // ---- each tick ----

    public static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        var it = runs.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Run run = e.getValue();
            if (p == null) { it.remove(); continue; }  // logged out
            String stop = !p.isAlive() ? "run ended (you died)."
                    : p.level().dimension() != run.dimension ? "run ended (you left)."
                    : p.isSpectator() ? "run ended."
                    : p.isPassenger() ? "run ended: the course is run on foot."
                    : p.getAbilities().flying ? "run ended: no flying on the course."
                    : now - run.begun > ParkourRules.MAX_RUN_TICKS ? "run timed out." : null;
            if (stop != null) {
                it.remove();
                say(p, null, TITLE + ": " + stop, ChatFormatting.GRAY);
                continue;
            }
            if (p.isFallFlying()) {
                p.stopFallFlying();
                say(p, run, "Elytra are grounded on the course.", ChatFormatting.YELLOW);
            }
            if (TravelModes.activeMode(p) != null) TravelModes.end(p, false);
            var where = where(p, run);
            if (where == Where.GONE) {
                it.remove();
                say(p, null, TITLE + ": run ended (you left the course).", ChatFormatting.GRAY);
                continue;
            }
            if (where == Where.FELL || p.fallDistance > ParkourRules.FALL_RESET) {
                backToCheckpoint(p, run);
                continue;
            }
            if (now % 2 == 0) {
                int stages = ParkourData.get(server).stages;
                if (run.notice != null && now < run.noticeUntil) p.displayClientMessage(run.notice, true);
                else p.displayClientMessage(Component.literal(TITLE + " · stage " + Math.min(run.stage + 1, stages) + "/" + stages
                        + " · " + ParkourRules.time((int) (now - run.begun))), true);
            }
        }
        if (now % 2 == 0) trail(server);
        if (boardPending && now % 100 == 0) refreshBoard(server);
    }

    static void backToCheckpoint(ServerPlayer p, Run run) {
        var level = p.server.getLevel(run.dimension);
        if (level == null) return;
        var c = run.checkpoint;
        p.teleportTo(level, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, run.yaw, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.resetFallDistance();
        p.clearFire();
        run.from(c, run.yaw);
        run.falls++;
        p.playNotifySound(SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.4F);
        say(p, run, "Back to " + (run.stage == 0 ? "the start" : "checkpoint " + run.stage) + ".", ChatFormatting.YELLOW);
    }

    /** This week's fastest runner leaves a faint lacrima trail as they move. */
    private static void trail(MinecraftServer server) {
        var data = ParkourData.get(server);
        UUID id = leader(data);
        if (id == null || !data.week.equals(ParkourRules.week(clock.getAsLong()))) return;
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p == null || p.isSpectator() || p.isInvisible()) return;
        Vec3 last = trailLast.put(id, p.position());
        if (last == null || last.distanceToSqr(p.position()) < 0.01) return;
        ((ServerLevel) p.level()).sendParticles(TRAIL, p.getX(), p.getY() + 0.1, p.getZ(), 2, 0.15, 0.03, 0.15, 0);
    }

    /** Movement forms are off during a run. True when this blocked one (TravelModes then does nothing). */
    public static boolean blocksTravel(ServerPlayer p) {
        if (!running(p)) return false;
        say(p, runs.get(p.getUUID()), "Movement forms are off on the course.", ChatFormatting.YELLOW);
        return true;
    }

    /** Ender pearls, chorus fruit and wind charges are off during a run. */
    public static CompoundEventResult<ItemStack> useItem(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p && (running(p) || com.arcaneguilds.world.spirit.StarClimb.running(p))) {
            var stack = p.getItemInHand(hand);
            if (stack.is(Items.ENDER_PEARL) || stack.is(Items.CHORUS_FRUIT) || stack.is(Items.WIND_CHARGE)) {
                say(p, runs.get(p.getUUID()), "Not on the course.", ChatFormatting.YELLOW);
                return CompoundEventResult.interruptFalse(stack);
            }
        }
        return CompoundEventResult.pass();
    }

    // ---- the board ----

    static Component boardText(ParkourData data) {
        MutableComponent t = Component.literal(TITLE + "\n").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        section(t, "This week", data.weekly);
        t.append(Component.literal("\n"));
        section(t, "All time", data.allTime);
        return t;
    }

    private static void section(MutableComponent t, String title, ParkourRules.Board board) {
        t.append(Component.literal(title + "\n").withStyle(ChatFormatting.AQUA));
        var top = board.top(ParkourRules.TOP);
        if (top.isEmpty()) t.append(Component.literal("no times yet\n").withStyle(ChatFormatting.GRAY));
        for (int i = 0; i < top.size(); i++) {
            var e = top.get(i);
            t.append(Component.literal((i + 1) + ". " + e.name() + "  " + ParkourRules.time(e.ticks()) + "\n")
                    .withStyle(i == 0 ? ChatFormatting.YELLOW : ChatFormatting.WHITE));
        }
    }

    /** Redraws the board (a text display) where it stands; waits until its chunk is loaded. */
    public static void refreshBoard(MinecraftServer server) {
        var data = ParkourData.get(server);
        data.rollWeek(ParkourRules.week(clock.getAsLong()));
        boardPending = false;
        if (data.board == null) return;
        ServerLevel level = server.getLevel(data.board.dimension());
        BlockPos pos = data.board.pos();
        if (level == null) return;
        if (!level.isLoaded(pos)) {
            boardPending = true;
            return;
        }
        for (var old : level.getEntitiesOfClass(Display.TextDisplay.class, new AABB(pos).inflate(3), e -> e.getTags().contains(BOARD_TAG)))
            old.discard();
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("id", "minecraft:text_display");
        tag.putString("text", Component.Serializer.toJson(boardText(data), server.registryAccess()));
        tag.putString("billboard", "center");
        tag.putString("alignment", "center");
        tag.putInt("line_width", 200);
        tag.putInt("background", 0xC0121A24);
        var entity = EntityType.create(tag, level).orElse(null);
        if (entity == null) return;
        entity.moveTo(pos.getX() + 0.5, pos.getY() + 1.6, pos.getZ() + 0.5, 0, 0);
        entity.addTag(BOARD_TAG);
        level.addFreshEntity(entity);
    }

    // ---- placing the placeholder course ----

    static JsonObject meta(MinecraftServer server) {
        return json(server, "parkour");
    }

    private static JsonObject json(MinecraftServer server, String name) {
        var id = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "edolas/" + name + ".json");
        try (var in = server.getResourceManager().open(id); var reader = new InputStreamReader(in)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    static BlockPos vec(JsonObject o, String key) {
        var a = o.getAsJsonArray(key);
        return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
    }

    /** For the bench: the placeholder's pads in running order (start, checkpoints, finish), relative to its start. */
    public static java.util.List<BlockPos> metaForBench(MinecraftServer server) {
        var meta = meta(server);
        var out = new java.util.ArrayList<BlockPos>();
        BlockPos start = vec(meta, "start");
        out.add(BlockPos.ZERO);
        var cps = meta.getAsJsonObject("checkpoints");
        for (int s = 1; s <= meta.get("stages").getAsInt(); s++) out.add(vec(cps, String.valueOf(s)).subtract(start));
        out.add(vec(meta, "finish").subtract(start));
        return out;
    }

    /** Places the placeholder course with its start pad at {@code start}; returns the start pad, or null. */
    public static @Nullable BlockPos build(ServerLevel level, BlockPos start) {
        var server = level.getServer();
        var meta = meta(server);
        if (meta == null) return null;
        var template = server.getStructureManager().get(ResourceLocation.parse(meta.get("template").getAsString())).orElse(null);
        if (template == null) return null;
        BlockPos origin = start.subtract(vec(meta, "start"));
        template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, 2);
        var data = ParkourData.get(server);
        data.stages = meta.get("stages").getAsInt();
        data.board = GlobalPos.of(level.dimension(), origin.offset(vec(meta, "board")));
        data.setDirty();
        refreshBoard(server);
        return origin.offset(vec(meta, "start"));
    }

    /**
     * E2.1 Phase C: the built Royal City's Spire Climb becomes the course (its pads are part of the city): the stage
     * count and the leaderboard move to it. Boards and first clears are kept.
     */
    public static void adopt(MinecraftServer server, GlobalPos board, int stages) {
        var data = ParkourData.get(server);
        data.stages = stages;
        data.board = board;
        data.setDirty();
        refreshBoard(server);
    }

    // ---- commands ----

    /** Staff: /edolas parkour build|board|stages n|top|reset week|reset all. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("parkour")
                .then(Commands.literal("build").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    BlockPos start = build(p.serverLevel(), p.blockPosition());
                    if (start == null) {
                        c.getSource().sendFailure(Component.literal("The course template is missing."));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> Component.literal("The " + TITLE + " stands here; its start pad is at "
                            + start.toShortString() + " and its board beside it."), true);
                    return 1;
                }))
                .then(Commands.literal("board").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    var data = ParkourData.get(c.getSource().getServer());
                    data.board = GlobalPos.of(p.level().dimension(), p.blockPosition());
                    data.setDirty();
                    refreshBoard(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("The leaderboard stands here now."), true);
                    return 1;
                }))
                .then(Commands.literal("stages").then(Commands.argument("n", IntegerArgumentType.integer(1, 9)).executes(c -> {
                    var data = ParkourData.get(c.getSource().getServer());
                    data.stages = IntegerArgumentType.getInteger(c, "n");
                    data.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("The course has " + data.stages + " stages."), true);
                    return 1;
                })))
                .then(Commands.literal("reset")
                        .then(Commands.literal("week").executes(c -> {
                            var data = ParkourData.get(c.getSource().getServer());
                            data.weekly.clear();
                            data.setDirty();
                            refreshBoard(c.getSource().getServer());
                            c.getSource().sendSuccess(() -> Component.literal("This week's board is cleared."), true);
                            return 1;
                        }))
                        .then(Commands.literal("all").executes(c -> {
                            var data = ParkourData.get(c.getSource().getServer());
                            data.weekly.clear();
                            data.allTime.clear();
                            data.setDirty();
                            refreshBoard(c.getSource().getServer());
                            c.getSource().sendSuccess(() -> Component.literal("Both boards are cleared (first clears are kept)."), true);
                            return 1;
                        })));
    }

    /** Everyone: /parkour leave|top ({@code quit} is the old name for leave). */
    public static void playerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("parkour")
                .then(Commands.literal("leave").executes(c -> leaveCommand(c.getSource())))
                .then(Commands.literal("top").executes(c -> top(c.getSource()))));
    }

    private static int leaveCommand(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (leave(src.getPlayerOrException())) return 1;
        src.sendFailure(Component.literal("You're not on a run."));
        return 0;
    }

    private static int top(CommandSourceStack src) {
        var data = ParkourData.get(src.getServer());
        data.rollWeek(ParkourRules.week(clock.getAsLong()));
        src.sendSuccess(() -> boardText(data), false);
        return 1;
    }

    /** Forgets runs in progress (server stop, tests). */
    public static void reset() {
        runs.clear();
        trailLast.clear();
        boardPending = false;
        known = null;
    }
}
