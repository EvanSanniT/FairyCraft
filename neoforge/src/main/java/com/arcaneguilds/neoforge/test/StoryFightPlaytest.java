package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.HolderItems;
import com.arcaneguilds.magic.ItemKits;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import com.arcaneguilds.magic.progress.ProgressionConfig;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.magic.progress.XpCurve;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import com.arcaneguilds.quest.QuestFoeAi;
import com.arcaneguilds.quest.QuestRating;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.StoryBattles;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Plays every private story fight with bots and writes how each went: won or lost, how long it took, the health left.
 * Run with {@code :neoforge:runFightPlaytestServer}; the table lands in {@code neoforge/build/fight-playtest/fights.tsv}.
 *
 * <p>A bot is a plain mage at the quest's own rating: real stat points, Mana and cooldowns, four spells of its school,
 * bare hands, and no armour, items, transformation or power-up. It walks at a player's speed, keeps its distance, aims a
 * little off, needs a moment between spells and gets out of the way of half the big attacks it sees coming. Narrow it
 * down with {@code -Pfights=hakobe,loke}, {@code -PfightSchools=fire,titan} and {@code -PfightParty=3}. {@code -PfightAhead=15} sends mages 15% over the recommended rating.
 */
@GameTestHolder("arcaneguilds_fights")
@PrefixGameTestTemplate(false)
public final class StoryFightPlaytest {
    private static final int LANES = 16, LIMIT = 20 * 240;
    private static final double DODGES = .5, AIM_OFF = 3.5;

    private record Fight(Quest quest, int task, School school) {
        String place() {
            return quest.tasks().get(task).at();
        }
    }

    private static final class Bot {
        final ServerPlayer player;
        final List<MoveDef> deck;
        final double range;
        final Random random;
        Vec3 push = Vec3.ZERO;
        long nextCast, nextPunch, release = -1, away = -1;
        int side = 1, slot;
        float last;
        double taken;
        int hits, casts, punches;
        /** Each spell: how often it was cast, and the health foes lost until the next one. */
        final Map<String, double[]> spells = new java.util.TreeMap<>();
        String spell = "";
        boolean fell, sawSpecial;

        Bot(ServerPlayer player, List<MoveDef> deck, long seed) {
            this.player = player;
            this.deck = deck;
            random = new Random(seed);
            range = Math.clamp(deck.stream().filter(m -> m.damage() > 0).mapToDouble(StoryFightPlaytest::reach)
                    .average().orElse(3) * .6, 2.5, 9);
        }
    }

    private static final class Lane {
        Fight fight;
        final List<Bot> bots = new ArrayList<>();
        int slot;
        long began, met, quiet, longestQuiet;
        String stuck = "";
        double foeHealth, foeLast, foeHit;
        int foes;
        boolean foeFell;
    }

    private static double reach(MoveDef m) {
        return Math.max(m.range(), m.radius());
    }

    @GameTest(template = "empty", batch = "fight-playtest", timeoutTicks = 2_000_000)
    public static void everyStoryFight(GameTestHelper h) {
        h.assertTrue(Boolean.getBoolean("fairycraft.fightPlaytest"), "Run via :neoforge:runFightPlaytestServer");
        var server = h.getLevel().getServer();
        if (!System.getProperty("fairycraft.fightSizes", "").isBlank() || !System.getProperty("fairycraft.fightRooms", "").isBlank()) {
            h.succeed();
            return;
        }
        int party = Integer.getInteger("fairycraft.fightParty", 1);
        Deque<Fight> todo = plan();
        int all = todo.size();
        int[] done = {0};
        String[] last = {""};
        List<Lane> lanes = new ArrayList<>();
        List<String> rows = new ArrayList<>();
        rows.add("chapter\tquest\trating\tplace\tfoes\trole\tschool\tparty\tresult\tseconds\thealth_left\ttaken_share\thits\tbiggest_hit_share\tfoe_health\tquiet_s\tnote");
        h.onEachTick(() -> {
            long now = h.getTick();
            while (lanes.size() < LANES && !todo.isEmpty()) {
                // With every other slot taken, the one that just came free is used again: a fight in the same arena
                // starts at once instead of waiting for a new one to be built.
                var next = todo.stream().filter(f -> f.place().equals(last[0])).findFirst()
                        .or(() -> todo.stream().filter(f -> lanes.stream().noneMatch(l -> l.fight.place().equals(f.place()))).findFirst())
                        .orElse(todo.peek());
                var lane = open(h, next, party, now);
                if (lane == null) break;
                todo.remove(next);
                lanes.add(lane);
                last[0] = "";
            }
            for (var it = lanes.iterator(); it.hasNext(); ) {
                var lane = it.next();
                String row = play(h, lane, now);
                if (row == null) continue;
                rows.add(row);
                it.remove();
                last[0] = lane.fight.place();
                StoryBattles.end(server, lane.slot);
                for (var bot : lane.bots) {
                    Casting.clear(bot.player);
                    server.getPlayerList().remove(bot.player);
                }
                if (++done[0] % 20 == 0) LogUtils.getLogger().info("[Story fights] {} of {}", done[0], all);
                break;
            }
            if (!lanes.isEmpty() || !todo.isEmpty()) return;
            try {
                Files.writeString(Path.of("fights.tsv"), String.join("\n", rows) + "\n");
            } catch (IOException e) {
                throw new UncheckedIOException("Could not write the fights", e);
            }
            h.succeed();
        });
    }

    /** One round of {@code size} monsters in Pandemonium, or with a {@code room} one of the Sky Labyrinth's with that danger. */
    private record Visit(int rating, int size, School school, com.arcaneguilds.quest.SkyLabyrinthRules.Room room) {
        boolean vault() {
            return room == null && size == 0;
        }
    }

    /**
     * One round of Pandemonium for each of several sizes, ratings and schools, alone; {@code -PfightSizes=10,25,50,100}
     * turns it on instead of the story fights. {@code -PfightRooms=guards,beast,keeper} plays those rooms of the Sky Labyrinth
     * at each danger instead, and size 0 empties a whole hidden vault. The table lands in {@code dungeons.tsv}.
     */
    @GameTest(template = "empty", batch = "fight-playtest", timeoutTicks = 2_000_000)
    public static void roundsInTheDungeons(GameTestHelper h) {
        String sizes = System.getProperty("fairycraft.fightSizes", "");
        String rooms = System.getProperty("fairycraft.fightRooms", "");
        if (sizes.isBlank() && rooms.isBlank()) {
            h.succeed();
            return;
        }
        var server = h.getLevel().getServer();
        Deque<Visit> todo = new ArrayDeque<>();
        for (int rating : new int[] {rooms.isBlank() ? 25 : 45, 60, 110, 180}) for (String s : System.getProperty("fairycraft.fightSchools", "fire,water,sword_magic,titan,wind").split(",")) {
            var school = School.find("arcaneguilds:" + s);
            if (!sizes.isBlank()) for (String size : sizes.split(",")) todo.add(new Visit(rating, Integer.parseInt(size), school, null));
            if (!rooms.isBlank()) for (String room : rooms.split(",")) for (int danger = 1; danger <= (room.equals("keeper") ? 1 : 3); danger++)
                todo.add(new Visit(rating, danger, school, com.arcaneguilds.quest.SkyLabyrinthRules.Room.valueOf(room.toUpperCase(Locale.ROOT))));
        }
        var visits = new java.util.HashMap<Lane, Visit>();
        var rows = new ArrayList<>(List.of("rating\troom\tsize\tschool\tresult\tseconds\thealth_left\tbeaten_points\ttaken_share"));
        h.onEachTick(() -> {
            long now = h.getTick();
            while (visits.size() < LANES && !todo.isEmpty()) {
                var v = todo.poll();
                var lane = new Lane();
                lane.fight = new Fight(com.arcaneguilds.quest.Pandemonium.quest(v.rating), 0, v.school);
                lane.bots.add(bot(h, lane.fight, v.size));
                if (v.vault()) {
                    var map = new net.minecraft.world.item.ItemStack(com.arcaneguilds.core.registry.ModRegistry.VAULT_MAP.get());
                    com.arcaneguilds.quest.TreasureMap.mark(map, lane.bots.getFirst().player.blockPosition());
                    lane.bots.getFirst().player.getInventory().setItem(20, map);
                }
                lane.slot = v.vault() ? com.arcaneguilds.quest.HiddenVault.enter(lane.bots.getFirst().player) : v.room == null ? com.arcaneguilds.quest.Pandemonium.enter(lane.bots.getFirst().player) : com.arcaneguilds.quest.SkyLabyrinth.enter(lane.bots.getFirst().player);
                h.assertTrue(lane.slot >= 0, "Let in at " + v.rating);
                lane.began = now;
                visits.put(lane, v);
            }
            for (var lane : List.copyOf(visits.keySet())) {
                var v = visits.get(lane);
                var bot = lane.bots.getFirst();
                var p = bot.player;
                p.connection.chunkSender.onChunkBatchReceivedByClient(9);
                if (p.isChangingDimension()) p.hasChangedDimension();
                p.doTick();
                int[] pot = v.vault() ? new int[] {com.arcaneguilds.quest.HiddenVault.opened(p)} : v.room == null ? com.arcaneguilds.quest.Pandemonium.pot(p) : com.arcaneguilds.quest.SkyLabyrinth.pot(p);
                String result = "";
                if (lane.met == 0) {
                    if (v.vault() ? com.arcaneguilds.quest.HiddenVault.opened(p) == 0 : v.room == null ? com.arcaneguilds.quest.Pandemonium.pick(p, v.size) : com.arcaneguilds.quest.SkyLabyrinth.test(p, v.room, v.size)) lane.met = now;
                    bot.last = p.getHealth();
                    continue;
                }
                var story = server.getLevel(StoryBattles.LEVEL);
                List<Mob> foes = new ArrayList<>();
                var battle = StoryBattles.battleAtSlot(lane.slot);
                if (battle != null) for (var id : battle.foeIds) if (story.getEntity(id) instanceof Mob m && m.isAlive()) foes.add(m);
                if (!StoryBattles.contains(p)) result = "LOST";
                else if (v.vault() && com.arcaneguilds.magic.cosmetic.Wardrobe.unlockedIds(p).contains(com.arcaneguilds.quest.HiddenVault.KEY) || v.room != null && pot.length > 1 && pot[1] == 1 || com.arcaneguilds.quest.Pandemonium.between(p) || v.room == null && battle != null && foes.isEmpty() && now - lane.met > 100 && v.size == 100) result = "won";
                else if (now - lane.met > 20 * 900) result = "TOO_LONG";
                else {
                    bot.taken += Math.max(0, bot.last - p.getHealth());
                    bot.last = p.getHealth();
                    lane.foes = pot.length == 0 ? 0 : pot[0];
                    if (!foes.isEmpty()) drive(bot, foes, now);
                    else if (v.vault()) com.arcaneguilds.quest.HiddenVault.step(p);
                    continue;
                }
                rows.add(String.format(Locale.ROOT, "%d\t%s\t%d\t%s\t%s\t%.0f\t%.2f\t%d\t%.2f", v.rating, v.vault() ? "vault" : v.room == null ? "pandemonium" : v.room.name().toLowerCase(Locale.ROOT), v.size, v.school.name().toLowerCase(Locale.ROOT), result,
                        (now - lane.met) / 20., result.equals("won") ? p.getHealth() / p.getMaxHealth() : 0, lane.foes, bot.taken / p.getMaxHealth()));
                com.mojang.logging.LogUtils.getLogger().info("ROUND {}", rows.getLast());
                visits.remove(lane);
                StoryBattles.end(server, lane.slot);
                Casting.clear(p);
                server.getPlayerList().remove(p);
            }
            if (!visits.isEmpty() || !todo.isEmpty()) return;
            try {
                Files.writeString(Path.of("dungeons.tsv"), String.join("\n", rows) + "\n");
            } catch (IOException e) {
                throw new UncheckedIOException("Could not write the rounds", e);
            }
            h.succeed();
        });
    }

    private static Deque<Fight> plan() {
        var chapters = List.of(System.getProperty("fairycraft.fights", "").split(","));
        var schools = List.of(System.getProperty("fairycraft.fightSchools", "fire,water,sword_magic,titan,wind").split(","));
        var catalog = QuestCatalog.active();
        Deque<Fight> out = new ArrayDeque<>();
        // One school after another, so the first fights are all in different arenas and each arena is built once.
        for (String s : schools) if (new MagicData().bind(School.find("arcaneguilds:" + s), 0)) for (var c : catalog.story()) for (var q : catalog.quests(c)) {
            if (!chapters.getFirst().isBlank() && !chapters.contains(q.id().split("/")[0])) continue;
            for (int i = 0; i < q.tasks().size(); i++) {
                Task t = q.tasks().get(i);
                if (t.type() != TaskType.DEFEAT || t.together() || !StoryBattles.isInstanced(q, t)) continue;
                out.add(new Fight(q, i, School.find("arcaneguilds:" + s)));
            }
        }
        return out;
    }

    private static Lane open(GameTestHelper h, Fight f, int party, long now) {
        var lane = new Lane();
        lane.fight = f;
        for (int i = 0; i < party; i++) lane.bots.add(bot(h, f, i));
        var leader = lane.bots.getFirst().player;
        if (party > 1) {
            var cmd = leader.server.getCommands();
            for (var b : lane.bots.subList(1, party)) {                    // they did it before and help now
                Quests.start(b.player, f.quest);
                Quests.forceComplete(b.player, f.quest);
            }
            Quests.start(leader, f.quest);
            for (var b : lane.bots.subList(1, party)) {
                cmd.performPrefixedCommand(leader.createCommandSourceStack(), "party invite " + b.player.getGameProfile().getName());
                cmd.performPrefixedCommand(b.player.createCommandSourceStack(), "party join " + leader.getGameProfile().getName());
            }
        }
        lane.slot = StoryBattles.startOrRejoin(leader, f.quest, f.task, f.place(), 0);
        if (lane.slot < 0) {
            for (var b : lane.bots) leader.server.getPlayerList().remove(b.player);
            return null;
        }
        for (var b : lane.bots.subList(1, party)) h.assertTrue(StoryBattles.join(b.player, leader), "A mate joins " + f.quest.id()
                + ", in the party: " + com.arcaneguilds.land.Parties.mates(leader).size() + ", quest done: " + Quests.done(b.player, f.quest.id()));
        lane.began = now;
        return lane;
    }

    private static Bot bot(GameTestHelper h, Fight f, int index) {
        var p = MagicTrainingTests.survivalPlayer(h);
        Stats.overrideBasePointsForTests(-1);
        FairFights.dialsOffForTests(false);
        int rating = f.quest.rating() + (int) Math.round(f.quest.rating() * Integer.getInteger("fairycraft.fightAhead", 0) / 100.), level = QuestRating.level(rating), prestige = QuestRating.prestige(rating);
        var d = Casting.state(p);
        h.assertTrue(d.bind(f.school, 0), "Bind " + f.school);
        com.arcaneguilds.core.network.ModNetwork.recover(p);              // the blade, cards or keys a Holder mage gets
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, ProgressionConfig.DEFAULT), prestige);
        d.setStats(Stats.allocateFor(level, f.school, Stats.config()), true, 0);
        List<MoveDef> deck;
        if (HolderItems.linked(MagicKits.active(), d)) {
            deck = itemDeck(p, d);
        } else {
            deck = deck(f.school, LoadoutRules.slots(d));
            d.setLoadout(d.loadout().withLearned(deck.stream().map(MoveDef::id).toList()));
            h.assertTrue(LoadoutRules.set(MagicKits.active(), d, deck.stream().map(MoveDef::id).toList()),
                    "A deck for " + f.school + ": " + LoadoutRules.problem(MagicKits.active(), d, deck.stream().map(MoveDef::id).toList()));
        }
        Power.syncAttributes(p);
        p.setHealth(p.getMaxHealth());
        d.regen(d.maxMana());
        Quests.reset(p, null);
        var bot = new Bot(p, deck, 31L * f.quest.id().hashCode() + 7 * f.school.ordinal() + index);
        bot.last = p.getHealth();
        return bot;
    }

    /** A mage whose spells sit on items draws the shop item that hits hardest and fights with its bar. */
    private static List<MoveDef> itemDeck(ServerPlayer p, MagicData d) {
        var catalog = MagicKits.active();
        var kit = catalog.schools().get(d.schoolId());
        var item = kit.arsenal().stream().filter(e -> com.arcaneguilds.land.HolderShop.price(e.rarity()) > 0)
                .max(java.util.Comparator.comparingDouble(e -> ItemKits.spells(catalog, e).stream().mapToDouble(MoveDef::damage).sum())).orElseThrow();
        d.setCollection(d.collection().withArsenal(List.of(item.id())));
        d.setLoadout(d.loadout().withLearned(ItemKits.spells(catalog, item).stream().map(MoveDef::id).toList()));
        Casting.draw(p, item.id());
        return ItemKits.active(catalog, d, item);
    }

    /** What a sensible player carries: the starters, then the next attacks the magic teaches, and one guard if it has one. */
    private static List<MoveDef> deck(School school, int slots) {
        var catalog = MagicKits.active();
        var kit = catalog.schools().get(school.id);
        List<MoveDef> starters = kit.starterMoves().stream().map(catalog::move).toList();
        var out = new ArrayList<>(starters);
        kit.poolMoves().stream().map(catalog::move).filter(m -> m != null && m.role() != MoveRole.DEFENSIVE && m.damage() > 0
                        && !m.signature() && school.foci().containsAll(m.requiresItems().stream().map(i -> i.substring(i.indexOf(':') + 1)).toList()) && m.form() == null && !LoadoutRules.isFormOnly(m)
                        && !LoadoutRules.slotless(m) && !out.contains(m)).forEach(out::add);
        return List.copyOf(out.subList(0, Math.min(slots, out.size())));
    }

    /** One tick of a fight, and its row once it is over. */
    private static String play(GameTestHelper h, Lane lane, long now) {
        var battle = StoryBattles.battleAtSlot(lane.slot);
        ServerLevel story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
        for (var bot : lane.bots) {
            var p = bot.player;
            p.connection.chunkSender.onChunkBatchReceivedByClient(9);
            if (p.isChangingDimension()) p.hasChangedDimension();
            p.doTick();
        }
        List<Mob> foes = new ArrayList<>();
        if (battle != null) for (var id : battle.foeIds) if (story.getEntity(id) instanceof Mob m && m.isAlive()) foes.add(m);
        if (lane.met == 0) {
            if (foes.isEmpty()) return now - lane.began > 20 * 300 ? row(lane, "NEVER_STARTED", now) : null;
            lane.met = lane.quiet = now;
            lane.foes = foes.size();
            for (var m : foes) lane.foeHealth += m.getMaxHealth();
            lane.foeLast = lane.foeHealth;
        }
        double health = 0;
        for (var m : foes) {
            health += m.getHealth();
            if (m.getY() < battle.origin.getY() - 3) lane.foeFell = true;
        }
        boolean moved = Math.abs(health - lane.foeLast) > .01;
        if (lane.bots.size() == 1 && health < lane.foeLast && !lane.bots.getFirst().spell.isEmpty())
            lane.bots.getFirst().spells.get(lane.bots.getFirst().spell)[1] += lane.foeLast - health;
        lane.foeLast = health;
        boolean anyIn = false;
        for (var bot : lane.bots) {
            var p = bot.player;
            if (bot.fell) continue;
            if (!StoryBattles.contains(p)) {
                if (foes.isEmpty()) continue;
                bot.fell = true;
                bot.taken += bot.last;
                moved = true;
                continue;
            }
            anyIn = true;
            float lost = bot.last - p.getHealth();
            if (lost > .01) {
                bot.taken += lost;
                bot.hits++;
                lane.foeHit = Math.max(lane.foeHit, lost / p.getMaxHealth());
                moved = true;
            }
            bot.last = p.getHealth();
        }
        if (moved) lane.quiet = now;
        if (now - lane.quiet == 400 && !foes.isEmpty()) lane.stuck = "quiet with the mage at "
                + lane.bots.getFirst().player.blockPosition().subtract(battle.origin).toShortString() + ", foes at "
                + foes.stream().map(m -> m.blockPosition().subtract(battle.origin).toShortString()).toList();
        lane.longestQuiet = Math.max(lane.longestQuiet, now - lane.quiet);
        if (foes.isEmpty()) return row(lane, "won", now);
        if (!anyIn) return row(lane, "LOST", now);
        if (now - lane.met > LIMIT) return row(lane, "TOO_LONG", now);
        for (var bot : lane.bots) if (!bot.fell) drive(bot, foes, now);
        return null;
    }

    private static void drive(Bot bot, List<Mob> foes, long now) {
        var p = bot.player;
        Mob foe = foes.stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElseThrow();
        Vec3 to = foe.position().subtract(p.position()).multiply(1, 0, 1);
        double gap = to.length() - foe.getBbWidth() / 2;
        Vec3 ahead = to.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : to.normalize(), across = new Vec3(-ahead.z, 0, ahead.x);

        boolean special = foes.stream().anyMatch(m -> QuestFoeAi.windingUp(m) && m.distanceTo(p) < 14);
        if (special && !bot.sawSpecial && bot.random.nextDouble() < DODGES) bot.away = now + 6;
        if (special != bot.sawSpecial && special) bot.side = bot.random.nextBoolean() ? 1 : -1;
        bot.sawSpecial = special;
        boolean fleeing = bot.away >= 0 && now >= bot.away && now < bot.away + 20;

        boolean sees = p.hasLineOfSight(foe);
        Vec3 want = fleeing ? across.scale(bot.side).subtract(ahead.scale(.7))
                : !sees || gap > bot.range + 1 ? ahead.add(across.scale(sees ? 0 : .5 * bot.side))
                : gap < bot.range - 2 ? across.scale(bot.side).subtract(ahead) : across.scale(.5 * bot.side);
        walk(p, bot, want);
        if (now % 40 == 0 && bot.random.nextInt(3) == 0) bot.side = -bot.side;

        Vec3 aim = foe.getBoundingBox().getCenter();
        p.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
        p.setYRot(p.getYRot() + (float) (bot.random.nextGaussian() * AIM_OFF));
        p.setXRot(p.getXRot() + (float) (bot.random.nextGaussian() * AIM_OFF * .5));
        p.setYHeadRot(p.getYRot());

        if (gap < 2.6 && sees && now >= bot.nextPunch) {
            p.attack(foe);
            p.swing(InteractionHand.MAIN_HAND);
            bot.punches++;
            bot.nextPunch = now + 13 + bot.random.nextInt(5);
        }
        if (bot.release >= 0) {
            if (now >= bot.release) {
                Casting.input(p, "release" + bot.slot);
                bot.release = -1;
            }
            return;
        }
        if (now < bot.nextCast || !sees) return;
        var d = Casting.state(p);
        for (int k = 0; k < bot.deck.size(); k++) {
            int slot = (bot.slot + k) % bot.deck.size() + 1;
            var m = Casting.slotDef(p, d, slot);
            if (m == null || !d.canCast(m, p.level().getGameTime())) continue;
            boolean attack = m.role() != MoveRole.DEFENSIVE;
            if (attack && gap > Math.max(2.5, reach(m)) || !attack && !special) continue;
            Casting.input(p, "start" + slot);
            bot.casts++;
            bot.spell = m.id().substring(m.id().indexOf(':') + 1);
            bot.spells.computeIfAbsent(bot.spell, n -> new double[2])[0]++;
            bot.slot = slot;
            if (m.charge()) bot.release = now + 14;
            bot.nextCast = now + m.windupTicks() + 8 + bot.random.nextInt(9);
            return;
        }
    }

    /** Moves the bot as a client would: walking, jumping over what is in the way, falling, and being thrown. */
    private static void walk(ServerPlayer p, Bot bot, Vec3 want) {
        var thrown = p.getDeltaMovement();
        p.setDeltaMovement(Vec3.ZERO);
        bot.push = bot.push.add(thrown.x, 0, thrown.z);
        double up = p.onGround() ? Math.max(0, thrown.y) : (bot.push.y - .08) * .98 + Math.max(0, thrown.y);
        double pace = .27 * p.getAttributeValue(Attributes.MOVEMENT_SPEED) / .1;
        Vec3 step = want.lengthSqr() < 1e-4 ? Vec3.ZERO : want.normalize().scale(pace);
        if (p.horizontalCollision && p.onGround()) up = .42;
        bot.push = new Vec3(bot.push.x, up, bot.push.z);
        p.move(MoverType.SELF, step.add(bot.push).add(0, p.onGround() && up == 0 ? -.08 : 0, 0));
        double drag = p.onGround() ? .55 : .91;
        bot.push = new Vec3(bot.push.x * drag, bot.push.y, bot.push.z * drag);
    }

    private static String row(Lane lane, String result, long now) {
        var q = lane.fight.quest;
        Task t = q.tasks().get(lane.fight.task);
        double left = 0, taken = 0;
        int hits = 0;
        for (var b : lane.bots) {
            double max = b.player.getMaxHealth();
            left += b.fell ? 0 : b.last / max;
            taken += b.taken / max;
            hits += b.hits;
        }
        int n = lane.bots.size();
        return String.format(Locale.ROOT, "%s\t%s\t%d\t%s\t%d %s\t%s\t%s\t%d\t%s\t%.0f\t%.2f\t%.2f\t%d\t%.2f\t%.0f\t%.0f\t%s",
                q.chapter(), q.id().substring(q.id().indexOf('/') + 1) + "#" + lane.fight.task, q.rating(), t.at(), lane.foes, t.name(),
                t.role() == null ? Role.MINION : t.role(), lane.fight.school.name().toLowerCase(Locale.ROOT), n, result,
                lane.met == 0 ? 0 : (now - lane.met) / 20.0, left / n, taken / n, hits, lane.foeHit, lane.foeHealth,
                lane.longestQuiet / 20.0, lane.bots.stream().mapToInt(b -> b.casts).sum() + " casts, " + lane.bots.stream().mapToInt(b -> b.punches).sum() + " punches. "
                + (lane.bots.size() > 1 ? "" : lane.bots.getFirst().spells.entrySet().stream().map(e -> String.format(Locale.ROOT, "%s %.0fx %.1f%%",
                        e.getKey(), e.getValue()[0], e.getValue()[1] / lane.foeHealth * 100)).toList() + " ")
                + (lane.foeFell ? "a foe fell out. " : "") + lane.stuck);
    }
}
