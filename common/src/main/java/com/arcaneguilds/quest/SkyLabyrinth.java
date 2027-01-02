package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.SkyLabyrinthRules.Door;
import com.arcaneguilds.quest.SkyLabyrinthRules.Prize;
import com.arcaneguilds.quest.SkyLabyrinthRules.Room;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.arcaneguilds.quest.Dungeon.inside;
import static com.arcaneguilds.quest.Dungeon.title;

/**
 * The Sky Labyrinth (Evan, Dec 27: "engaging", not "just repetitive"): the maze over Kingsbloom from the Grand Magic Games, as a
 * {@link Dungeon}. In a hall in the sky three doors say what waits behind them, how dangerous it is and what it brings. After
 * every room the labyrinth turns and there are three new ones; the eighth room is the Keeper's. The pot can be taken home from
 * the hall at any time. The numbers are in {@link SkyLabyrinthRules}, the islands in {@code tools/art/sky_labyrinth_arena.py}.
 */
public final class SkyLabyrinth {
    private SkyLabyrinth() {}

    public static final String PLACE = "labyrinth", PHASE = "sky_labyrinth";
    private static final int NUMBER = -2;
    private static final String SAVE = "arcaneguilds.sky_labyrinth";
    private static final ResourceLocation LIGHT = ArcaneGuilds.id("sky_labyrinth");

    /** Where a mage's feet are on an island; the middles of the islands are 32 apart. */
    private static final int FLOOR = 21, REACH = 17;
    private static final BlockPos HALL = new BlockPos(48, FLOOR, 48);
    /** The feet of the three doors and of the way home, beside the middle of the hall. */
    private static final BlockPos[] DOORS = {new BlockPos(-8, 0, -8), new BlockPos(0, 0, -10), new BlockPos(8, 0, -8)};
    private static final BlockPos HOME = new BlockPos(0, 0, 10), FLAG = new BlockPos(0, 8, 4);
    /** Ticks before a room begins and after it ends, on the way home's step, and until idle mages are shown out. */
    private static final int READY = 40, AFTER = 45, STAY = 30, IDLE = 20 * 300;
    /** Ticks each rune shines, and how often a mage may step on a wrong one. */
    private static final int SHINE = 14, MISTAKES = 3;
    /** The sheet of the falling floor: half its width, and where feet are on it. */
    private static final int SHEET = 9, HIGH = FLOOR + 10;
    private static final int TOWER = FLOOR + 34;

    private static BlockPos middle(Room room) {
        return switch (room) {
            case GUARDS -> new BlockPos(16, FLOOR, 16);
            case RUNES -> new BlockPos(48, FLOOR, 16);
            case RACE -> new BlockPos(80, FLOOR, 16);
            case FALLING -> new BlockPos(16, HIGH, 48);
            case CLIMB -> new BlockPos(80, FLOOR, 48);
            case BEAST -> new BlockPos(16, FLOOR, 80);
            case SECRET -> new BlockPos(48, FLOOR, 80);
            case KEEPER -> new BlockPos(80, FLOOR, 80);
        };
    }

    /** Where mages arrive, beside the room's middle. */
    private static BlockPos entry(Room room) {
        return switch (room) {
            case RACE -> new BlockPos(-12, 0, 12);
            case FALLING -> new BlockPos(0, 0, 3);
            case SECRET -> new BlockPos(0, 0, 7);
            default -> new BlockPos(0, 0, 9);
        };
    }

    static final Dungeon DUNGEON = new Dungeon() {
        @Override public String place() { return PLACE; }
        @Override public int number() { return NUMBER; }
        @Override public String refusal(ServerPlayer p) { return SkyLabyrinth.refusal(p); }
        @Override public boolean open(ServerPlayer p) { return SkyLabyrinth.open(p); }
        @Override public void begin(ServerLevel level, StoryBattles.Battle b) { SkyLabyrinth.begin(level, b); }
        @Override public void tick(ServerLevel level, StoryBattles.Battle b, long now) { SkyLabyrinth.tick(level, b, now); }
        @Override public void fell(StoryBattles.Battle b, LivingEntity foe) {}
        @Override public void down(ServerPlayer p, StoryBattles.Battle b) { SkyLabyrinth.down(p, b); }
        @Override public void end(ServerLevel level, StoryBattles.Battle b) { SkyLabyrinth.end(level, b); }
        @Override public void reset() { RUNS.clear(); }
    };

    /** One visit. */
    private static final class Run {
        List<Door> doors = List.of();
        /** The room the mages are in, or null in the hall. */
        Door door;
        Room last;
        /** Rooms behind them, the ones they beat, and the pot. */
        int done, beaten, points, parts;
        /** When this room or this stay in the hall began, and when it is over (0 while it isn't). */
        long since, leave;
        boolean started, over;
        final List<Display> signs = new ArrayList<>();
        final Map<UUID, Integer> step = new HashMap<>(), lost = new HashMap<>();
        // the runes
        final List<Integer> order = new ArrayList<>();
        int next, mistakes;
        long shown;
        // the falling floor: pieces that are about to go
        final Map<BlockPos, Long> loose = new HashMap<>();
        final Set<UUID> fallen = new HashSet<>();
        /** Who has been told that magic sleeps in the rooms without a fight. */
        final Set<UUID> toldAsleep = new HashSet<>();
    }

    private static final Map<StoryBattles.Battle, Run> RUNS = new HashMap<>();

    // ------------------------------------------------------------------ getting in

    private static String refusal(ServerPlayer p) {
        var m = PlayerStore.INSTANCE.magic(p);
        return !m.hasChosen() || m.level() < SkyLabyrinthRules.LEVEL && m.prestige() == 0
                ? "The Sky Labyrinth opens at Level " + SkyLabyrinthRules.LEVEL + "." : null;
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("labyrinth").executes(c -> open(c.getSource().getPlayerOrException()) ? 1 : 0));
    }

    /** From the page. */
    public static void act(ServerPlayer p, String what) {
        if (p != null && "enter".equals(what)) enter(p);
    }

    public static int enter(ServerPlayer p) {
        if (refused(p)) return -1;
        return StoryBattles.startOrRejoin(p, Dungeon.quest(PLACE, "Sky Labyrinth", Quests.rating(p)), 0, PLACE, NUMBER);
    }

    private static boolean refused(ServerPlayer p) {
        String no = refusal(p);
        if (no != null) p.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
        return no != null;
    }

    public static boolean open(ServerPlayer p) {
        if (refused(p)) return false;
        if (run(p) != null) {
            p.displayClientMessage(Component.literal("You are in the labyrinth. The way home is the door behind you in the hall."), true);
            return false;
        }
        var t = new CompoundTag();
        t.putString("phase", PHASE);
        t.putBoolean("fresh", fresh(p));
        t.putInt("best", data(p).getInt("best"));
        var top = Dungeon.Records.of(p.server, PLACE);
        t.putInt("top", top.points());
        t.putString("top_name", top.name());
        ModNetwork.sendEffect(p, t);
        return true;
    }

    private static CompoundTag data(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getCompound(SAVE);
    }

    private static boolean fresh(ServerPlayer p) {
        return data(p).getLong("day") < BossRematches.todayUtc();
    }

    private static Run run(ServerPlayer p) {
        var b = StoryBattles.battleOf(p.getUUID());
        return b == null ? null : RUNS.get(b);
    }

    // ------------------------------------------------------------------ the hall

    private static void begin(ServerLevel level, StoryBattles.Battle b) {
        var run = new Run();
        RUNS.put(b, run);
        for (var p : inside(level.getServer(), b))
            p.sendSystemMessage(Component.literal("Every door leads to another room. ").withStyle(ChatFormatting.GOLD).append(Component.literal(
                    "Walk into the one you want, or go home with your pot through the door behind you. A fall costs half of it.").withStyle(ChatFormatting.GRAY)));
        hall(level, b, run, false);
    }

    /** Back to the hall, where the labyrinth has turned. */
    private static void hall(ServerLevel level, StoryBattles.Battle b, Run run, boolean turned) {
        run.door = null;
        run.started = false;
        run.leave = 0;
        run.since = level.getServer().getTickCount();
        run.step.clear();
        run.doors = SkyLabyrinthRules.doors(run.done, run.last, level.getRandom());
        signs(level, b, run);
        for (var p : inside(level.getServer(), b)) {
            lighten(p, false);
            send(p, level, b.origin.offset(HALL).offset(0, 0, 4), 180);
            boolean keeper = run.doors.size() == 1;
            title(p, keeper ? "The last door" : "Room " + (run.done + 1) + " of " + SkyLabyrinthRules.ROOMS, keeper ? "The Keeper waits behind it" : turned ? "The labyrinth has turned. Pick a door" : "Pick a door");
            p.playNotifySound(SoundEvents.BEACON_POWER_SELECT, SoundSource.AMBIENT, 1, turned ? .6f : 1);
        }
    }

    private static void signs(ServerLevel level, StoryBattles.Battle b, Run run) {
        run.signs.forEach(Display::discard);
        run.signs.clear();
        var middle = b.origin.offset(HALL);
        for (int i = 0; i < DOORS.length; i++) {
            var door = door(run, i);
            var foot = middle.offset(DOORS[i]).north();
            BlockState back = door == null ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : switch (door.room()) {
                case SECRET -> Blocks.PURPLE_CONCRETE.defaultBlockState();
                case KEEPER -> Blocks.BLUE_CONCRETE.defaultBlockState();
                default -> (door.danger() == 1 ? Blocks.LIME_CONCRETE : door.danger() == 2 ? Blocks.YELLOW_CONCRETE : Blocks.RED_CONCRETE).defaultBlockState();
            };
            for (int x = -1; x <= 1; x++) for (int y = 0; y < 5; y++) level.setBlock(foot.offset(x, y, 0), back, Block.UPDATE_CLIENTS);
            if (door != null) sign(level, run, text(door), Vec3.atBottomCenterOf(foot).add(0, 6.3, 1));
        }
        sign(level, run, Component.literal("The way home").withStyle(ChatFormatting.AQUA), Vec3.atBottomCenterOf(middle.offset(HOME)).add(0, 6.3, 0));
    }

    private static Door door(Run run, int spot) {
        return run.doors.size() == 1 ? spot == 1 ? run.doors.getFirst() : null : spot < run.doors.size() ? run.doors.get(spot) : null;
    }

    private static MutableComponent text(Door d) {
        if (d.room() == Room.SECRET) return Component.literal("???").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
        var colour = d.danger() == 1 ? ChatFormatting.GREEN : d.danger() == 2 ? ChatFormatting.YELLOW : ChatFormatting.RED;
        var t = Component.literal(d.room().title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        if (d.room() != Room.KEEPER) t.append(Component.literal("\n" + "★".repeat(d.danger()) + "☆".repeat(3 - d.danger())).withStyle(s -> s.withColor(colour).withBold(false)));
        return t.append(Component.literal("\n+" + d.points() + " points\n").withStyle(s -> s.withColor(ChatFormatting.WHITE).withBold(false)))
                .append(Component.literal(d.prize().text).withStyle(s -> s.withColor(ChatFormatting.AQUA).withBold(false)));
    }

    private static void sign(ServerLevel level, Run run, Component text, Vec3 at) {
        var sign = EntityType.TEXT_DISPLAY.create(level);
        if (sign == null) return;
        var t = new CompoundTag();
        t.putString("text", Component.Serializer.toJson(text, level.registryAccess()));
        t.putString("billboard", "vertical");
        t.putInt("line_width", 120);
        t.putInt("background", 0xD0101018);           // dark, so gold and yellow read against the sky
        var shape = new CompoundTag();
        shape.put("translation", floats(0, 0, 0));
        shape.put("scale", floats(2, 2, 2));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        t.put("transformation", shape);
        var light = new CompoundTag();
        light.putInt("sky", 15);
        light.putInt("block", 15);
        t.put("brightness", light);
        sign.load(t);
        sign.setPos(at);
        level.addFreshEntity(sign);
        run.signs.add(sign);
    }

    private static ListTag floats(float... of) {
        var l = new ListTag();
        for (float v : of) l.add(FloatTag.valueOf(v));
        return l;
    }

    private static void inHall(ServerLevel level, StoryBattles.Battle b, Run run, List<ServerPlayer> here, long now) {
        var middle = b.origin.offset(HALL);
        if (now - run.since > IDLE) {
            finish(b, run, here);
            return;
        }
        for (var p : here) {
            for (int i = 0; i < DOORS.length; i++) if (door(run, i) != null && at(p, middle.offset(DOORS[i]), 1.4)) {
                go(level, b, run, door(run, i), here, p);
                return;
            }
            // the way home takes a moment, so nobody backs into it
            int stood = at(p, middle.offset(HOME), 1.4) ? run.step.merge(p.getUUID(), 1, Integer::sum) : 0;
            if (stood == 0) run.step.remove(p.getUUID());
            else if (stood >= STAY) {
                finish(b, run, here);
                return;
            } else p.displayClientMessage(Component.literal(run.points == 0 ? "Stay here to go home." : "Stay here to go home with " + Jewels.amount(jewel(p, run.points)) + ".").withStyle(ChatFormatting.AQUA), true);
        }
        if (now % 10 == 0) for (var p : here) if (!run.step.containsKey(p.getUUID())) p.displayClientMessage(Component.literal("Room " + (run.done + 1) + " of "
                + SkyLabyrinthRules.ROOMS + "  ·  " + Jewels.amount(jewel(p, run.points)) + " in the pot").withStyle(ChatFormatting.GOLD), true);
    }

    private static boolean at(ServerPlayer p, BlockPos feet, double near) {
        return Math.abs(p.getX() - feet.getX() - .5) < near && Math.abs(p.getZ() - feet.getZ() - .5) < near * .7 && Math.abs(p.getY() - feet.getY()) < 2.5;
    }

    // ------------------------------------------------------------------ the rooms

    private static void go(ServerLevel level, StoryBattles.Battle b, Run run, Door door, List<ServerPlayer> here, ServerPlayer first) {
        run.door = door;
        run.started = false;
        run.leave = 0;
        run.since = level.getServer().getTickCount();
        run.step.clear();
        run.lost.clear();
        run.fallen.clear();
        run.loose.clear();
        run.next = run.mistakes = 0;
        for (UUID id : b.foeIds) if (level.getEntity(id) != null) level.getEntity(id).discard();
        b.foeIds.clear();
        if (door.room() == Room.FALLING) sheet(level, b);
        if (door.room() == Room.RUNES) for (int i = 0; i < 9; i++) rune(level, b, i, Blocks.GRAY_CONCRETE);
        for (var p : here) {
            send(p, level, start(b, door.room()), 180);
            title(p, door.room().title, door.room().task);
            p.playNotifySound(SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .6f, 1.4f);
            if (p != first) p.sendSystemMessage(Component.literal(first.getGameProfile().getName() + " picked this door.").withStyle(ChatFormatting.GRAY));
            // The chat says it once a run; casting in such a room still tells why nothing happens.
            if (sleeps(door.room()) && run.toldAsleep.add(p.getUUID())) p.sendSystemMessage(Component.literal("Your magic sleeps in this room, and in every other room without a fight.").withStyle(ChatFormatting.GRAY));
            if (door.room() == Room.CLIMB) lighten(p, true);
        }
    }

    private static BlockPos start(StoryBattles.Battle b, Room room) {
        return b.origin.offset(middle(room)).offset(entry(room));
    }

    private static boolean sleeps(Room room) {
        return room == Room.RACE || room == Room.RUNES || room == Room.FALLING || room == Room.CLIMB;
    }

    /** Whether {@code p} is in a room where neither spells nor movement forms answer. */
    public static boolean magicSleeps(ServerPlayer p) {
        if (RUNS.isEmpty()) return false;
        var run = run(p);
        return run != null && run.door != null && sleeps(run.door.room()) && StoryBattles.contains(p);
    }

    private static void tick(ServerLevel level, StoryBattles.Battle b, long now) {
        var run = RUNS.get(b);
        if (run == null || run.over) return;
        var here = inside(level.getServer(), b);
        if (here.isEmpty()) return;
        keepIn(level, b, run, here);
        if (run.door == null) {
            inHall(level, b, run, here, now);
            return;
        }
        if (run.leave > 0) {
            if (now < run.leave) return;
            if (run.door.room() == Room.KEEPER) finish(b, run, here);
            else hall(level, b, run, true);
            return;
        }
        long t = now - run.since - READY;
        if (t < 0) return;
        var room = run.door.room();
        int left = SkyLabyrinthRules.seconds(room, run.door.danger()) - (int) (t / 20);
        if (left < SkyLabyrinthRules.seconds(room, run.door.danger()) + 1 && SkyLabyrinthRules.seconds(room, 1) > 0 && t % 10 == 0)
            for (var p : here) p.displayClientMessage(Component.literal(left + (left == 1 ? " second" : " seconds")).withStyle(left > 5 ? ChatFormatting.GOLD : ChatFormatting.RED), true);
        switch (room) {
            case GUARDS, BEAST, KEEPER -> fight(level, b, run);
            case RACE, CLIMB -> {
                var goal = b.origin.offset(middle(room)).offset(room == Room.RACE ? FLAG : new BlockPos(0, TOWER - FLOOR, 0));
                if (here.stream().anyMatch(p -> p.onGround() && p.getY() > goal.getY() - .2 && Vec3.atBottomCenterOf(goal).subtract(p.position()).horizontalDistance() < (room == Room.RACE ? 2.4 : 5))) beaten(level, b, run, here);
                else if (left <= 0) failed(b, run, here, "The time is up");
            }
            case RUNES -> runes(level, b, run, here, t);
            case FALLING -> falling(level, b, run, here, t, left);
            case SECRET -> {
                var gold = Vec3.atBottomCenterOf(b.origin.offset(middle(room)));
                if (here.stream().anyMatch(p -> p.position().distanceTo(gold) < 2.6)) {
                    level.sendParticles(ParticleTypes.WAX_ON, gold.x, gold.y + 1, gold.z, 40, 1, .8, 1, .1);
                    beaten(level, b, run, here);
                }
            }
        }
    }

    /** Nobody leaves the room they are in: a fall or a leap out of it ends at its start. */
    private static void keepIn(ServerLevel level, StoryBattles.Battle b, Run run, List<ServerPlayer> here) {
        var room = run.door == null ? null : run.door.room();
        var middle = b.origin.offset(room == null ? HALL : middle(room));
        for (var p : here) {
            if (p.isCreative() || p.isSpectator()) continue;
            if (room != null && sleeps(room)) {
                if (TravelModes.activeMode(p) != null) TravelModes.end(p, false);
                if (p.isFallFlying()) p.stopFallFlying();
                p.stopRiding();
            }
            if (room == Room.FALLING && run.fallen.contains(p.getUUID())) continue;
            p.resetFallDistance();
            boolean out = Math.abs(p.getX() - middle.getX()) > REACH || Math.abs(p.getZ() - middle.getZ()) > REACH || p.getY() < middle.getY() - 6;
            if (!out) continue;
            if (room == Room.FALLING) {
                run.fallen.add(p.getUUID());
                send(p, level, middle.offset(0, FLOOR - 4 - HIGH, 0), p.getYRot());
                p.displayClientMessage(Component.literal("You fell off.").withStyle(ChatFormatting.RED), true);
            } else send(p, level, room == null ? middle.offset(0, 0, 4) : start(b, room), 180);
        }
    }

    private static void fight(ServerLevel level, StoryBattles.Battle b, Run run) {
        var room = run.door.room();
        int danger = run.door.danger();
        var middle = b.origin.offset(middle(room));
        if (!run.started) {
            run.started = true;
            double strong = SkyLabyrinthRules.strength(run.done, danger);
            if (room == Room.GUARDS) {
                int waves = SkyLabyrinthRules.waves(danger);
                run.next++;
                for (var p : inside(level.getServer(), b)) p.sendSystemMessage(Component.literal(run.next == waves ? "The last of the guards!" : "Guards, wave " + run.next + " of " + waves + ".").withStyle(ChatFormatting.GOLD));
                level.playSound(null, middle, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 8, 1.2f);
                int n = SkyLabyrinthRules.guards(danger, b.members.size());
                String[] kinds = {"lizardman", "goblin", "dire_wolf", "weretiger"};
                for (int i = 0; i < n; i++) {
                    double a = Math.TAU * i / n;
                    Dungeon.spawn(level, b, new Dungeon.Foe(kinds[level.getRandom().nextInt(kinds.length)], "", Role.MINION, 1, 0x9FD0FF, "", "", "", 2.2 * strong, .75 * strong),
                            PLACE, middle.offset((int) Math.round(Math.cos(a) * 6), 0, (int) Math.round(Math.sin(a) * 6) - 2));
                }
            } else if (room == Room.BEAST) {
                String[] kinds = {"ogre", "golem", "doscadon"};
                Dungeon.spawn(level, b, new Dungeon.Foe(kinds[level.getRandom().nextInt(kinds.length)], "Beast of the Labyrinth", Role.MINIBOSS, 1.2, 0xFFAA00, "", "", "",
                        .9 * strong, .6 * strong), PLACE, middle.offset(0, 0, -5));
            } else Dungeon.spawn(level, b, new Dungeon.Foe("story_mage", "Keeper of the Labyrinth", Role.BOSS, 1.6, 0x7DB4FF, "pandemonium_keeper", "horns,cape", "dark_demon",
                    .75, .7), PLACE, middle.offset(0, 0, -7));
            return;
        }
        // A foe that isn't there for a moment only counts as gone once it surely is.
        b.foeIds.removeIf(id -> level.getEntity(id) == null && run.lost.merge(id, 1, Integer::sum) > 100);
        if (!b.foeIds.isEmpty()) return;
        if (room == Room.GUARDS && run.next < SkyLabyrinthRules.waves(danger)) run.started = false;
        else beaten(level, b, run, inside(level.getServer(), b));
    }

    // ---- the runes

    private static final Block[] SHINING = {Blocks.RED_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE, Blocks.CYAN_CONCRETE,
            Blocks.BLUE_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.PINK_CONCRETE};

    private static BlockPos pad(int i) {
        return new BlockPos((i % 3 - 1) * 6, 0, (i / 3 - 1) * 6);
    }

    private static void rune(ServerLevel level, StoryBattles.Battle b, int i, Block kind) {
        var at = b.origin.offset(middle(Room.RUNES)).offset(pad(i)).below();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (x != 0 || z != 0) level.setBlock(at.offset(x, 0, z), kind.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void sing(List<ServerPlayer> here, int i) {
        for (var p : here) p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1, (float) Math.pow(2, (i * 2 - 8) / 12.));
    }

    private static void runes(ServerLevel level, StoryBattles.Battle b, Run run, List<ServerPlayer> here, long t) {
        if (!run.started) {
            run.started = true;
            run.order.clear();
            while (run.order.size() < SkyLabyrinthRules.runes(run.door.danger())) {
                int i = level.getRandom().nextInt(9);
                if (run.order.isEmpty() || run.order.getLast() != i) run.order.add(i);
            }
            run.shown = t;
            run.next = 0;
        }
        long show = t - run.shown;
        int at = (int) (show / SHINE), size = run.order.size();
        if (at < size) {
            if (show % SHINE == 0) {
                rune(level, b, run.order.get(at), SHINING[run.order.get(at)]);
                sing(here, run.order.get(at));
                // a column of light, so the far ones are easy to see too
                var over = Vec3.atBottomCenterOf(b.origin.offset(middle(Room.RUNES)).offset(pad(run.order.get(at))));
                for (int y = 0; y < 12; y++) level.sendParticles(ParticleTypes.END_ROD, over.x, over.y + y * .5, over.z, 1, .1, .1, .1, 0);
            } else if (show % SHINE == SHINE - 3) rune(level, b, run.order.get(at), Blocks.GRAY_CONCRETE);
            if (show == 0) here.forEach(p -> p.displayClientMessage(Component.literal("Watch the runes.").withStyle(ChatFormatting.GOLD), true));
            for (var p : here) run.step.put(p.getUUID(), under(b, p));
            return;
        }
        if (show == (long) size * SHINE) here.forEach(p -> p.displayClientMessage(Component.literal("Now step on them in the same order.").withStyle(ChatFormatting.GREEN), true));
        for (var p : here) {
            int now = under(b, p), before = run.step.getOrDefault(p.getUUID(), -1);
            run.step.put(p.getUUID(), now);
            if (now < 0 || now == before) continue;
            if (now == run.order.get(run.next)) {
                for (int i = 0; i < 9; i++) rune(level, b, i, i == now ? SHINING[i] : Blocks.GRAY_CONCRETE);
                sing(here, now);
                if (++run.next == size) {
                    beaten(level, b, run, here);
                    return;
                }
                here.forEach(m -> m.displayClientMessage(Component.literal(run.next + " of " + size).withStyle(ChatFormatting.GREEN), true));
                continue;
            }
            run.mistakes++;
            for (int i = 0; i < 9; i++) rune(level, b, i, Blocks.GRAY_CONCRETE);
            for (var m : here) m.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1, .5f);
            sting(p, .12f);
            if (run.mistakes >= MISTAKES) failed(b, run, here, "Three wrong runes");
            else {
                here.forEach(m -> m.displayClientMessage(Component.literal("Wrong rune. Watch again.").withStyle(ChatFormatting.RED), true));
                run.next = 0;
                run.shown = t + 25;
            }
            return;
        }
    }

    /** The rune {@code p} stands on, or -1. */
    private static int under(StoryBattles.Battle b, ServerPlayer p) {
        if (!p.onGround()) return -1;
        var middle = Vec3.atBottomCenterOf(b.origin.offset(middle(Room.RUNES)));
        for (int i = 0; i < 9; i++) {
            var pad = pad(i);
            if (Math.abs(p.getX() - middle.x - pad.getX()) < 1.5 && Math.abs(p.getZ() - middle.z - pad.getZ()) < 1.5) return i;
        }
        return -1;
    }

    /** A trap takes a share of a mage's health, but never the last of it. */
    private static void sting(ServerPlayer p, float share) {
        p.setHealth(Math.max(Math.min(p.getHealth(), 1), p.getHealth() - p.getMaxHealth() * share));
        p.playNotifySound(SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1, 1);
    }

    // ---- the falling floor

    private static void sheet(ServerLevel level, StoryBattles.Battle b) {
        var middle = b.origin.offset(middle(Room.FALLING)).below();
        for (int x = -SHEET; x <= SHEET; x++) for (int z = -SHEET; z <= SHEET; z++)
            level.setBlock(middle.offset(x, 0, z), (Math.floorDiv(x, 3) + Math.floorDiv(z, 3)) % 2 == 0 ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void falling(ServerLevel level, StoryBattles.Battle b, Run run, List<ServerPlayer> here, long t, int left) {
        var middle = b.origin.offset(middle(Room.FALLING)).below();
        if (here.stream().allMatch(p -> run.fallen.contains(p.getUUID()))) {
            here.forEach(p -> sting(p, .15f));
            failed(b, run, here, here.size() == 1 ? "You fell off" : "Everyone fell off");
            return;
        }
        if (left <= 0) {
            beaten(level, b, run, here);
            return;
        }
        // Whatever a mage stands on goes, and more and more of the rest.
        int every = Math.max(1, 5 - run.door.danger() - (int) (t / 200));
        if (t % 4 == 0) for (var p : here) if (p.onGround()) loosen(level, run, BlockPos.containing(p.getX(), p.getY() - .5, p.getZ()), middle, t);
        if (t % every == 0) loosen(level, run, middle.offset(level.getRandom().nextInt(2 * SHEET + 1) - SHEET, 0, level.getRandom().nextInt(2 * SHEET + 1) - SHEET), middle, t);
        for (var it = run.loose.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (t < e.getValue()) continue;
            it.remove();
            level.setBlock(e.getKey(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.sendParticles(ParticleTypes.CLOUD, e.getKey().getX() + .5, e.getKey().getY() + .2, e.getKey().getZ() + .5, 3, .3, .1, .3, .01);
        }
    }

    private static void loosen(ServerLevel level, Run run, BlockPos at, BlockPos middle, long t) {
        if (at.getY() != middle.getY() || Math.abs(at.getX() - middle.getX()) > SHEET || Math.abs(at.getZ() - middle.getZ()) > SHEET
                || run.loose.containsKey(at) || level.getBlockState(at).isAir()) return;
        run.loose.put(at, t + 18);
        level.setBlock(at, Blocks.ORANGE_CONCRETE.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    // ---- the climb

    private static void lighten(ServerPlayer p, boolean on) {
        for (var a : List.of(Attributes.GRAVITY, Attributes.JUMP_STRENGTH)) {
            var at = p.getAttribute(a);
            if (at == null) continue;
            at.removeModifier(LIGHT);
            if (on) at.addTransientModifier(new AttributeModifier(LIGHT, a == Attributes.GRAVITY ? -.6 : .5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    // ------------------------------------------------------------------ after a room

    private static void beaten(ServerLevel level, StoryBattles.Battle b, Run run, List<ServerPlayer> here) {
        var door = run.door;
        run.points += door.points();
        run.parts += door.parts();
        run.beaten++;
        for (var p : here) {
            if (door.prize() == Prize.REST) p.heal(p.getMaxHealth() / 2);
            title(p, door.room() == Room.KEEPER ? "The labyrinth is beaten!" : door.room() == Room.SECRET ? "Treasure!" : "Room clear", "+" + Jewels.amount(jewel(p, door.points()))
                    + (door.parts() > 0 ? " and " + door.parts() + " materials" : door.prize() == Prize.REST ? " and a rest" : ""));
            p.playNotifySound(door.room() == Room.KEEPER ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1, 1);
        }
        after(level.getServer().getTickCount(), run);
    }

    private static void failed(StoryBattles.Battle b, Run run, List<ServerPlayer> here, String why) {
        for (var p : here) {
            title(p, why, "This room brings nothing");
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1, .6f);
        }
        if (!here.isEmpty()) after(here.getFirst().server.getTickCount(), run);
    }

    private static void after(long now, Run run) {
        run.leave = now + AFTER;
        run.last = run.door.room();
        run.done++;
    }

    private static int jewel(ServerPlayer p, int points) {
        return SkyLabyrinthRules.jewel(points, Quests.rating(p), fresh(p));
    }

    private static void finish(StoryBattles.Battle b, Run run, List<ServerPlayer> here) {
        run.over = true;
        boolean whole = run.done == SkyLabyrinthRules.ROOMS;
        for (var p : here) {
            lighten(p, false);
            pay(p, run, run.points, run.parts, true);
            if (whole) {
                SpellStyles.did(p, SpellStyles.Feat.LABYRINTH);
                com.arcaneguilds.pet.MysteryEggs.finishedDungeon(p);
                com.arcaneguilds.relic.Relics.search(p, com.arcaneguilds.relic.Relic.COMPASS, 1);
            }
            if (whole && run.beaten == run.done) SpellStyles.did(p, SpellStyles.Feat.FLAWLESS);
        }
        if (!here.isEmpty()) StoryBattles.wonDungeon(here.getFirst().server, b);
    }

    private static void down(ServerPlayer p, StoryBattles.Battle b) {
        var run = RUNS.get(b);
        lighten(p, false);
        if (run != null && !run.over) pay(p, run, SkyLabyrinthRules.afterFall(run.points), SkyLabyrinthRules.afterFall(run.parts), false);
    }

    private static void pay(ServerPlayer p, Run run, int points, int parts, boolean whole) {
        if (points <= 0) {
            p.sendSystemMessage(Component.literal("You leave the Sky Labyrinth with empty hands.").withStyle(ChatFormatting.GRAY));
            return;
        }
        int jewel = jewel(p, points);
        if (jewel > 0) com.arcaneguilds.curse.Curses.earn(p, jewel, "FairyCraft: Sky Labyrinth");
        Dungeon.materials(p, parts + SkyLabyrinthRules.materials(points), SkyLabyrinthRules.cores(points));
        p.sendSystemMessage(Component.literal("Sky Labyrinth: " + run.beaten + (run.beaten == 1 ? " room" : " rooms") + ", " + points + " points, +" + Jewels.amount(jewel)
                + (whole ? "" : ". You fell, so half of the pot is gone")).withStyle(ChatFormatting.LIGHT_PURPLE));
        var d = data(p);
        d.putLong("day", BossRematches.todayUtc());
        if (whole && points > d.getInt("best")) {
            d.putInt("best", points);
            p.sendSystemMessage(Component.literal("Your best run so far!").withStyle(ChatFormatting.AQUA));
        }
        PlayerStore.INSTANCE.extra(p).put(SAVE, d);
        if (whole) Dungeon.Records.of(p.server, PLACE).offer(p, points, "Sky Labyrinth");
        ModNetwork.sync(p);
    }

    private static void end(ServerLevel level, StoryBattles.Battle b) {
        var run = RUNS.remove(b);
        if (run != null) run.signs.forEach(Display::discard);
        for (var p : inside(level.getServer(), b)) lighten(p, false);
    }

    private static void send(ServerPlayer p, ServerLevel level, BlockPos to, float yaw) {
        p.stopRiding();
        p.teleportTo(level, to.getX() + .5, to.getY(), to.getZ() + .5, yaw, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.resetFallDistance();
    }

    // ------------------------------------------------------------------ for tests and pictures

    /** Sends {@code p}'s party into {@code room}, whatever the doors say. */
    public static boolean test(ServerPlayer p, Room room, int danger) {
        var b = StoryBattles.battleOf(p.getUUID());
        var run = run(p);
        if (run == null || run.over) return false;
        go(p.serverLevel(), b, run, new Door(room, danger, Prize.PARTS), inside(p.server, b), p);
        return true;
    }

    /** Rooms behind {@code p}, rooms beaten, points and materials in the pot; empty when they aren't in there. */
    public static int[] pot(ServerPlayer p) {
        var run = run(p);
        return run == null ? new int[0] : new int[] {run.done, run.beaten, run.points, run.parts};
    }

    /** The room {@code p} is in, or null in the hall. */
    public static Room room(ServerPlayer p) {
        var run = run(p);
        return run == null || run.door == null ? null : run.door.room();
    }

    /** The order the runes want, from the next one on. */
    public static List<Integer> runesLeft(ServerPlayer p) {
        var run = run(p);
        return run == null || run.order.isEmpty() ? List.of() : List.copyOf(run.order.subList(run.next, run.order.size()));
    }
}
