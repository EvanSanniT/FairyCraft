package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.ArmourUpgrades.Family;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.arcaneguilds.quest.PandemoniumRules.Rank;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Reward;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Pandemonium (Evan, Dec 27: dungeons to do again and again, "entertaining but also engaging"): the castle of a hundred
 * monsters from the Grand Magic Games, as a private battle in {@code arcaneguilds:story}. Each round the mages say how many
 * come out. A cleared round puts its bonus in the pot; walk out and it is yours, fall and only the plain worth of what you
 * beat is left. The numbers are in {@link PandemoniumRules}.
 */
public final class Pandemonium {
    private Pandemonium() {}

    public static final String PLACE = "pandemonium", PHASE = "pandemonium";
    /** {@code Battle.rematchLevel} of a dungeon: no story progress, no rematch pay. */
    static final int LEVEL = -1;
    private static final String SAVE = "arcaneguilds.pandemonium", RANK = "arcaneguilds.pandemonium_rank", GOLDEN = "golden";
    /** Ticks between two monsters coming through the gates, from the pick to the first one, and until idle mages are shown out. */
    private static final int EVERY = 6, COUNTDOWN = 50, IDLE = 20 * 180;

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
        return new Quest("dungeon:" + PLACE, "", "Pandemonium", "", "", "", rating, 1, List.of(),
                List.of(new Task(TaskType.DEFEAT, "arcaneguilds:story_mage", 1, "", "", Role.MINION, PLACE, 1, -1, "")), Reward.NONE, "", "", 0, 0);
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
        return StoryBattles.startOrRejoin(p, quest(Quests.rating(p)), 0, PLACE, LEVEL);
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
        var top = Records.of(p.server);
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

    static boolean is(StoryBattles.Battle b) {
        return b.rematchLevel == LEVEL;
    }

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

    private static List<ServerPlayer> inside(MinecraftServer server, StoryBattles.Battle b) {
        var out = new ArrayList<ServerPlayer>();
        for (UUID id : b.inside) {
            var p = server.getPlayerList().getPlayer(id);
            if (p != null && p.isAlive()) out.add(p);
        }
        return out;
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

    private static void title(ServerPlayer p, String big, String small) {
        if (p.connection == null) return;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(5, 35, 12));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(small).withStyle(ChatFormatting.GRAY)));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(big).withStyle(ChatFormatting.GOLD)));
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

    @SuppressWarnings("unchecked")
    private static Mob spawn(ServerLevel level, StoryBattles.Battle b, Rank rank, boolean golden) {
        var owner = level.getServer().getPlayerList().getPlayer(b.owner);
        var here = inside(level.getServer(), b);
        if (owner == null || !here.contains(owner)) owner = here.isEmpty() ? owner : here.getFirst();
        int rating = owner == null ? 1 : Quests.rating(owner);
        var random = level.getRandom();
        String body = rank.bodies.get(random.nextInt(rank.bodies.size()));
        boolean lord = rank == Rank.S;
        var at = b.origin.offset(lord ? b.arena.bossSpawn() : b.arena.minionSpawn(random.nextInt(64)));
        var task = new Task(TaskType.DEFEAT, ArcaneGuilds.MODID + ":" + body, 1, "", golden ? "Golden Monster" : lord ? "The S-Class Monster" : "", rank.role, "",
                golden ? .9 : lord ? 1.8 : 1, golden ? 0xFFDD33 : rank.tint, "", lord ? "dark_demon" : "", false, lord ? "pandemonium_keeper" : "", lord ? "horns,cape" : "");
        var foe = Quests.spawnFoe(level, task, quest(rating), owner == null ? b.owner : owner.getUUID(), at);
        if (foe == null) return null;
        foe.moveTo(at.getX() + .3 + random.nextDouble() * .4, at.getY(), at.getZ() + .3 + random.nextDouble() * .4, foe.getYRot(), 0);
        int party = Math.max(1, b.members.size());
        StoryFights.arm(foe, 0, rating, rank.role, party);
        StoryFights.moreHealth(foe, rank.health * (rank.role == Role.MINION ? PandemoniumRules.partyHealth(party) : 1) * (golden ? 2 : 1));
        foe.setHealth(foe.getMaxHealth());
        // A goblin and a toad of the same class hit as hard.
        var hit = foe.getAttribute(Attributes.ATTACK_DAMAGE);
        if (hit != null) hit.setBaseValue(hit.getBaseValue() * blow(EntityType.byString(ArcaneGuilds.MODID + ":story_mage").orElseThrow()) / blow(foe.getType()) * (rank == Rank.D ? .35 : rank == Rank.C ? .45 : .6));
        if (golden) foe.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.42);
        var extra = PlayerStore.INSTANCE.extra(foe);
        extra.putInt(StoryBattles.FOE_SLOT, b.slot);
        extra.putString(RANK, golden ? GOLDEN : rank.name());
        b.foeIds.add(foe.getUUID());
        if (rank.role != Role.MINION) StoryBattles.bar(b, foe, lord);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 8, .3, .6, .3, .02);
        if (lord) {
            level.playSound(null, at, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 3, .7f);
            for (var p : here) title(p, "Class S", "The strongest of the hundred is here");
        }
        return foe;
    }

    @SuppressWarnings("unchecked")
    private static double blow(EntityType<?> type) {
        var base = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
        return base.hasAttribute(Attributes.ATTACK_DAMAGE) ? Math.max(1, base.getBaseValue(Attributes.ATTACK_DAMAGE)) : 1;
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
        for (var p : here) pay(p, run, run.pot(), true);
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
        if (jewel > 0) Jewels.pay(p, jewel, "FairyCraft: Pandemonium");
        var random = p.getRandom();
        var kinds = Family.values();
        int[] basics = new int[kinds.length], cores = new int[kinds.length];
        for (int i = 0; i < basic; i++) basics[random.nextInt(kinds.length)]++;
        for (int i = 0; i < core; i++) cores[random.nextInt(kinds.length)]++;
        for (var f : kinds) BossFights.give(p, f, basics[f.ordinal()], cores[f.ordinal()]);
        p.sendSystemMessage(Component.literal("Pandemonium: " + run.beaten() + " monsters, " + points + " points, +" + Jewels.amount(jewel)
                + (whole || run.bonus == 0 ? "" : ". You fell, so the bonus of " + Jewels.amount(jewel(p, run.bonus)) + " is gone")).withStyle(ChatFormatting.LIGHT_PURPLE));
        var d = data(p);
        d.putLong("day", BossRematches.todayUtc());
        if (whole && points > d.getInt("best")) {
            d.putInt("best", points);
            p.sendSystemMessage(Component.literal("Your best run so far!").withStyle(ChatFormatting.AQUA));
        }
        PlayerStore.INSTANCE.extra(p).put(SAVE, d);
        if (whole && Records.of(p.server).beat(p.getGameProfile().getName(), points))
            p.server.getPlayerList().broadcastSystemMessage(Component.literal(p.getGameProfile().getName() + " has the best Pandemonium run of the week: "
                    + points + " points!").withStyle(ChatFormatting.GOLD), false);
        ModNetwork.sync(p);
    }

    static void end(StoryBattles.Battle b) {
        RUNS.remove(b);
    }

    static void reset() {
        RUNS.clear();
    }

    /** The best run of the week on this server. */
    static final class Records extends SavedData {
        private static final Factory<Records> FACTORY = new Factory<>(Records::new, Records::load, null);
        private long week;
        private int points;
        private String name = "";

        static Records of(MinecraftServer server) {
            var r = server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_pandemonium");
            long now = Math.floorDiv(BossRematches.todayUtc() + 3, 7);  // weeks start on Mondays
            if (r.week != now) {
                r.week = now;
                r.points = 0;
                r.name = "";
                r.setDirty();
            }
            return r;
        }

        private static Records load(CompoundTag t, HolderLookup.Provider lookup) {
            var r = new Records();
            r.week = t.getLong("week");
            r.points = t.getInt("points");
            r.name = t.getString("name");
            return r;
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider lookup) {
            t.putLong("week", week);
            t.putInt("points", points);
            t.putString("name", name);
            return t;
        }

        int points() {
            return points;
        }

        String name() {
            return name;
        }

        boolean beat(String who, int with) {
            if (with <= points) return false;
            points = with;
            name = who;
            setDirty();
            return true;
        }
    }
}
