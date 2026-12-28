package com.arcaneguilds.quest;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.arcaneguilds.quest.PandemoniumRules.Rank;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.arcaneguilds.quest.Dungeon.inside;
import static com.arcaneguilds.quest.Dungeon.title;

/**
 * Pandemonium (Evan, Dec 27: dungeons to do again and again, "entertaining but also engaging"): the castle of a hundred
 * monsters from the Grand Magic Games, as a private battle in {@code arcaneguilds:story}. Each round the mages say how many
 * come out. A cleared round puts its bonus in the pot; walk out and it is yours, fall and only the plain worth of what you
 * beat is left. The numbers are in {@link PandemoniumRules}.
 */
public final class Pandemonium {
    private Pandemonium() {}

    public static final String PLACE = "pandemonium", PHASE = "pandemonium";
    private static final int NUMBER = -1;
    private static final String SAVE = "arcaneguilds.pandemonium", RANK = "arcaneguilds.pandemonium_rank", GOLDEN = "golden";
    /** Ticks between two monsters coming through the gates, from the pick to the first one, and until idle mages are shown out. */
    private static final int EVERY = 6, COUNTDOWN = 50, IDLE = 20 * 180;

    static final Dungeon DUNGEON = new Dungeon() {
        @Override public String place() { return PLACE; }
        @Override public int number() { return NUMBER; }
        @Override public String refusal(ServerPlayer p) { return Pandemonium.refusal(p); }
        @Override public boolean open(ServerPlayer p) { return Pandemonium.open(p); }
        @Override public void begin(ServerLevel level, StoryBattles.Battle b) { Pandemonium.begin(level, b); }
        @Override public void tick(ServerLevel level, StoryBattles.Battle b, long now) { Pandemonium.tick(level, b, now); }
        @Override public void fell(StoryBattles.Battle b, LivingEntity foe) { Pandemonium.fell(b, foe); }
        @Override public void down(ServerPlayer p, StoryBattles.Battle b) { Pandemonium.down(p, b); }
        @Override public void end(ServerLevel level, StoryBattles.Battle b) { RUNS.remove(b); }
        @Override public void reset() { RUNS.clear(); }
    };

    /** One visit. */
    static final class Run {
        final int[] castle = PandemoniumRules.full();
        final ArrayDeque<Rank> waiting = new ArrayDeque<>();
        final Set<UUID> golden = new HashSet<>();
        /** Set while a round is on. */
        int round, size;
        /** What the monsters beaten so far are worth, the bonus of the cleared rounds, and what this round brought. */
        int points, bonus, here;
        long next, choosing;
        boolean over, gold;
        /** How often in a row a monster wasn't to be found. */
        private final Map<UUID, Integer> lost = new HashMap<>();

        int beaten() {
            return PandemoniumRules.TOTAL - PandemoniumRules.left(castle) - waiting.size();
        }

        boolean missing(UUID id) {
            return lost.merge(id, 1, Integer::sum) > 100;
        }

        int pot() {
            return points + bonus;
        }
    }

    private static final Map<StoryBattles.Battle, Run> RUNS = new HashMap<>();

    // ------------------------------------------------------------------ getting in

    /** Why {@code p} can't go in, or null. */
    static String refusal(ServerPlayer p) {
        var m = PlayerStore.INSTANCE.magic(p);
        return !m.hasChosen() || m.level() < PandemoniumRules.LEVEL && m.prestige() == 0
                ? "Pandemonium opens at Level " + PandemoniumRules.LEVEL + "." : null;
    }

    public static Quest quest(int rating) {
        return Dungeon.quest(PLACE, "Pandemonium", rating);
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("pandemonium").executes(c -> open(c.getSource().getPlayerOrException()) ? 1 : 0));
    }

    /** From the page: {@code enter}, {@code pick|<how many>} or {@code leave}. */
    public static void act(ServerPlayer p, String what) {
        if (p == null || what == null) return;
        if (what.equals("enter")) enter(p);
        else if (what.equals("leave")) walkOut(p);
        else if (what.startsWith("pick|")) try {
            pick(p, Integer.parseInt(what.substring(5)));
        } catch (NumberFormatException ignored) {
            // not from our page
        }
    }

    public static int enter(ServerPlayer p) {
        String no = refusal(p);
        if (no != null) {
            p.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
            return -1;
        }
        return StoryBattles.startOrRejoin(p, quest(Quests.rating(p)), 0, PLACE, NUMBER);
    }

    /** The page: at the castle's gate what it is, and inside how many to take on next. */
    public static boolean open(ServerPlayer p) {
        String no = refusal(p);
        if (no != null) {
            p.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
            return false;
        }
        var b = StoryBattles.battleOf(p.getUUID());
        var run = b == null ? null : RUNS.get(b);
        if (run != null && (run.size > 0 || run.over)) {
            p.displayClientMessage(Component.literal("Beat this round first."), true);
            return false;
        }
        var t = new CompoundTag();
        t.putString("phase", PHASE);
        t.putBoolean("inside", run != null);
        t.putIntArray("castle", run == null ? PandemoniumRules.full() : run.castle);
        if (run != null) {
            t.putInt("round", run.round + 1);
            t.putInt("points", run.points);
            t.putInt("bonus", run.bonus);
        }
        int rating = Quests.rating(p);
        boolean fresh = fresh(p);
        t.putBoolean("fresh", fresh);
        t.putDouble("jewel", PandemoniumRules.jewel(10_000, rating, fresh) / 10_000.);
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

    // ------------------------------------------------------------------ one visit

    /** The mages have arrived. */
    static void begin(ServerLevel level, StoryBattles.Battle b) {
        var run = new Run();
        run.choosing = level.getServer().getTickCount();
        RUNS.put(b, run);
        for (var p : inside(level.getServer(), b)) {
            p.sendSystemMessage(Component.literal("A hundred monsters live in this castle. ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("Say how many come out each round. The more at once, the more each is worth, but if you fall you lose the bonus.").withStyle(ChatFormatting.GRAY)));
            open(p);
        }
    }

    /** {@code n} monsters come out. The first of the party to say a number decides. */
    public static boolean pick(ServerPlayer p, int n) {
        var b = StoryBattles.battleOf(p.getUUID());
        var run = b == null ? null : RUNS.get(b);
        if (run == null || run.over || run.size > 0 || !b.inside.contains(p.getUUID())) return false;
        n = Math.clamp(n, 1, PandemoniumRules.left(run.castle));
        var level = p.serverLevel();
        run.round++;
        run.size = n;
        run.here = 0;
        run.waiting.addAll(PandemoniumRules.draw(run.castle, n, level.getRandom()));
        run.gold = n >= 5 && level.getRandom().nextDouble() < PandemoniumRules.GOLDEN_CHANCE;
        run.next = level.getServer().getTickCount() + COUNTDOWN;
        for (var m : inside(p.server, b)) {
            title(m, n == 1 ? "One monster" : n + " monsters", n == PandemoniumRules.TOTAL ? "All of them. Good luck!" : "Each is worth " + times(n));
            m.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 24, n >= 30 ? .7f : 1);
            if (m != p) m.sendSystemMessage(Component.literal(p.getGameProfile().getName() + " picked " + n + ".").withStyle(ChatFormatting.GRAY));
        }
        if (n == PandemoniumRules.TOTAL) p.server.getPlayerList().broadcastSystemMessage(Component.literal(p.getGameProfile().getName()
                + " takes on all hundred monsters of Pandemonium at once!").withStyle(ChatFormatting.GOLD), false);
        return true;
    }

    private static String times(int n) {
        return String.format(java.util.Locale.ROOT, "%.1f times as much", PandemoniumRules.times(n));
    }

    static void tick(ServerLevel level, StoryBattles.Battle b, long now) {
        var run = RUNS.get(b);
        if (run == null || run.over) return;
        var here = inside(level.getServer(), b);
        if (run.size == 0) {
            if (now - run.choosing >= IDLE && !here.isEmpty()) walkOut(here.getFirst());
            else if ((now - run.choosing) % 600 == 599) here.forEach(Pandemonium::remind);
            return;
        }
        b.foeIds.removeIf(id -> level.getEntity(id) == null && gone(run, id));
        if (now >= run.next && !run.waiting.isEmpty() && b.foeIds.size() < PandemoniumRules.crowd(b.members.size())) {
            run.next = now + EVERY;
            spawn(level, b, run.waiting.poll(), false);
            if (run.gold) {
                run.gold = false;
                var gold = spawn(level, b, Rank.D, true);
                if (gold != null) {
                    run.golden.add(gold.getUUID());
                    for (var p : here) p.sendSystemMessage(Component.literal("A golden monster! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                            .append(Component.literal("Catch it before it slips away.").withStyle(s -> s.withBold(false).withColor(ChatFormatting.YELLOW))));
                    level.playSound(null, gold.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.HOSTILE, 3, 1.6f);
                }
            }
        }
        for (UUID id : List.copyOf(run.golden)) if (level.getEntity(id) instanceof Mob gold && gold.tickCount > PandemoniumRules.GOLDEN_TICKS) {
            run.golden.remove(id);
            b.foeIds.remove(id);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, gold.getX(), gold.getY() + 1, gold.getZ(), 20, .4, .6, .4, .02);
            gold.discard();
            for (var p : here) p.sendSystemMessage(Component.literal("The golden monster got away.").withStyle(ChatFormatting.GRAY));
        }
        if (run.waiting.isEmpty() && b.foeIds.isEmpty()) cleared(level, b, run, here, now);
        else if (now % 10 == 0) for (var p : here) p.displayClientMessage(Component.literal("Round " + run.round + "  ·  " + (run.waiting.size() + b.foeIds.size() - run.golden.size())
                + " left  ·  " + Jewels.amount(jewel(p, run.pot()))).withStyle(ChatFormatting.GOLD), true);
    }

    /** A monster that vanished without falling (its land wasn't there for a moment) is only given up once it is surely gone. */
    private static boolean gone(Run run, UUID id) {
        return !run.golden.contains(id) && run.missing(id);
    }

    private static void remind(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("The castle waits. ").withStyle(ChatFormatting.GOLD).append(Component.literal("[Choose]").withStyle(s ->
                s.withColor(ChatFormatting.AQUA).withBold(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/pandemonium")))));
    }

    private static Mob spawn(ServerLevel level, StoryBattles.Battle b, Rank rank, boolean golden) {
        var random = level.getRandom();
        boolean lord = rank == Rank.S;
        double health = rank.health * (rank.role == Role.MINION ? PandemoniumRules.partyHealth(b.members.size()) : 1) * (golden ? 2 : 1);
        var foe = Dungeon.spawn(level, b, new Dungeon.Foe(rank.bodies.get(random.nextInt(rank.bodies.size())), golden ? "Golden Monster" : lord ? "The S-Class Monster" : "",
                rank.role, golden ? .9 : lord ? 1.8 : 1, golden ? 0xFFDD33 : rank.tint, lord ? "pandemonium_keeper" : "", lord ? "horns,cape" : "", lord ? "dark_demon" : "",
                health, rank == Rank.D ? .35 : rank == Rank.C ? .45 : .6), PLACE, b.origin.offset(lord ? b.arena.bossSpawn() : b.arena.minionSpawn(random.nextInt(64))));
        if (foe == null) return null;
        if (golden) foe.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.42);
        PlayerStore.INSTANCE.extra(foe).putString(RANK, golden ? GOLDEN : rank.name());
        if (lord) {
            level.playSound(null, foe.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 3, .7f);
            for (var p : inside(level.getServer(), b)) title(p, "Class S", "The strongest of the hundred is here");
        }
        return foe;
    }

    /** One of them fell. */
    static void fell(StoryBattles.Battle b, LivingEntity foe) {
        var run = RUNS.get(b);
        if (run == null || run.over) return;
        String rank = PlayerStore.INSTANCE.extra(foe).getString(RANK);
        if (rank.isEmpty()) return;     // left over from a story battle that stood here before
        boolean gold = rank.equals(GOLDEN);
        int points = gold ? PandemoniumRules.GOLDEN : Rank.valueOf(rank).points;
        run.points += points;
        if (gold) {
            run.golden.remove(foe.getUUID());
            for (var p : inside(foe.getServer(), b)) {
                p.sendSystemMessage(Component.literal("You caught the golden monster! +" + Jewels.amount(jewel(p, points))).withStyle(ChatFormatting.GOLD));
                p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1, 1.4f);
            }
        } else run.here += points;
    }

    private static void cleared(ServerLevel level, StoryBattles.Battle b, Run run, List<ServerPlayer> here, long now) {
        int n = run.size, more = (int) Math.round(run.here * (PandemoniumRules.times(n) - 1));
        run.bonus += more;
        run.size = 0;
        run.choosing = now;
        boolean all = PandemoniumRules.left(run.castle) == 0;
        for (var p : here) {
            p.heal(p.getMaxHealth() / 4);
            title(p, all ? "All one hundred!" : "Round clear", all ? "Pandemonium stands empty" : "+" + Jewels.amount(jewel(p, run.here + more)));
            p.playNotifySound(all ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1, 1);
        }
        if (!all) {
            here.forEach(Pandemonium::open);
            return;
        }
        for (var p : here) {
            SpellStyles.did(p, SpellStyles.Feat.PANDEMONIUM);
            if (n == PandemoniumRules.TOTAL) SpellStyles.did(p, SpellStyles.Feat.HUNDRED);
        }
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(String.join(", ", here.stream().map(p -> p.getGameProfile().getName()).toList())
                + (n == PandemoniumRules.TOTAL ? " beat all hundred monsters of Pandemonium in a single round!" : " emptied Pandemonium: all hundred monsters are beaten!")).withStyle(ChatFormatting.GOLD), false);
        finish(level.getServer(), b, run, here);
    }

    /** Takes what is in the pot home; the whole party goes. */
    public static boolean walkOut(ServerPlayer p) {
        var b = StoryBattles.battleOf(p.getUUID());
        var run = b == null ? null : RUNS.get(b);
        if (run == null || run.over || run.size > 0 || !b.inside.contains(p.getUUID())) return false;
        finish(p.server, b, run, inside(p.server, b));
        return true;
    }

    /** What {@code p}'s visit has brought: what is safe, and the bonus. */
    public static int[] pot(ServerPlayer p) {
        var run = RUNS.get(StoryBattles.battleOf(p.getUUID()));
        return run == null ? new int[2] : new int[] {run.points, run.bonus};
    }

    /** Whether {@code p} is inside with no round on. */
    public static boolean between(ServerPlayer p) {
        var run = RUNS.get(StoryBattles.battleOf(p.getUUID()));
        return run != null && run.size == 0;
    }

    private static void finish(MinecraftServer server, StoryBattles.Battle b, Run run, List<ServerPlayer> here) {
        run.over = true;
        for (var p : here) {
            pay(p, run, run.pot(), true);
            if (run.beaten() >= PandemoniumRules.EGG) com.arcaneguilds.pet.MysteryEggs.finishedDungeon(p);
            if (run.beaten() == PandemoniumRules.TOTAL) com.arcaneguilds.relic.Relics.search(p, com.arcaneguilds.relic.Relic.CROWN, 1);
        }
        StoryBattles.wonDungeon(server, b);
    }

    /** {@code p} fell: they keep the plain worth of what was beaten. The others fight on. */
    static void down(ServerPlayer p, StoryBattles.Battle b) {
        var run = RUNS.get(b);
        if (run != null && !run.over) pay(p, run, run.points, false);
    }

    private static int jewel(ServerPlayer p, int points) {
        return PandemoniumRules.jewel(points, Quests.rating(p), fresh(p));
    }

    private static void pay(ServerPlayer p, Run run, int points, boolean whole) {
        int jewel = jewel(p, points), basic = PandemoniumRules.materials(points), core = PandemoniumRules.cores(points);
        if (points <= 0) {
            p.sendSystemMessage(Component.literal("You leave Pandemonium with empty hands.").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (jewel > 0) com.arcaneguilds.curse.Curses.earn(p, jewel, "FairyCraft: Pandemonium");
        Dungeon.materials(p, basic, core);
        p.sendSystemMessage(Component.literal("Pandemonium: " + run.beaten() + " monsters, " + points + " points, +" + Jewels.amount(jewel)
                + (whole || run.bonus == 0 ? "" : ". You fell, so the bonus of " + Jewels.amount(jewel(p, run.bonus)) + " is gone")).withStyle(ChatFormatting.LIGHT_PURPLE));
        var d = data(p);
        d.putLong("day", BossRematches.todayUtc());
        if (whole && points > d.getInt("best")) {
            d.putInt("best", points);
            p.sendSystemMessage(Component.literal("Your best run so far!").withStyle(ChatFormatting.AQUA));
        }
        PlayerStore.INSTANCE.extra(p).put(SAVE, d);
        if (whole) Dungeon.Records.of(p.server, PLACE).offer(p, points, "Pandemonium");
        ModNetwork.sync(p);
    }
}
