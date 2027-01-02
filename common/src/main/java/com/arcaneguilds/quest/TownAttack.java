package com.arcaneguilds.quest;

import com.arcaneguilds.magic.ItemFinds;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import com.arcaneguilds.land.Jewels;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A dark guild attacks one of Fiore's towns. The whole server hears of it; it begins when the first mage arrives and
 * comes in four waves from the edge of the town, the last with the raiders' captain. Raiders nobody fights march on
 * the square, and while they stand there the town's hope runs out: at zero the raiders win. Everyone who helps is paid
 * by how much they helped ({@link Helpers}), in full when the town is saved and by half when it isn't. No block ever changes.
 */
public final class TownAttack {
    private TownAttack() {}

    static final String TAG = "arcaneguilds.town_raider";
    static final int WAVES = 4, LENGTH = 20 * 60 * 12, WAIT = 20 * 60 * 6, GAP = 20 * 75, MOST = 26;
    /** Hope lost each second for every raider on the square whom nobody fights, five of them at most. A town has 100, so it holds for at least 80 seconds. */
    static final double DESPAIR = .25;
    private static final double SQUARE = 9, HELP = 90;

    private static final class Fight {
        final String town;
        final ServerLevel level;
        final TownLife.Raid raid;
        final ServerBossEvent bar;
        final Helpers helped = new Helpers();
        final List<Mob> foes = new ArrayList<>();
        TownLife.Streets streets;
        long start, lastWave;
        int wave, rating;
        double hope = 100;
        boolean begun;

        Fight(String town, ServerLevel level, long now) {
            this.town = town;
            this.level = level;
            raid = TownLife.data().raids.get(TownLife.data().towns.get(town).raid());
            start = now;
            bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        }
    }

    private static @Nullable Fight current;

    static @Nullable String town() {
        return current == null ? null : current.town;
    }

    static boolean fighting() {
        return current != null && current.begun;
    }

    static int wave() {
        return current == null ? 0 : current.wave;
    }

    static int left() {
        var f = current;
        return f == null ? 0 : (int) Math.max(0, ((f.begun ? LENGTH : WAIT) - (f.level.getServer().getTickCount() - f.start)) / 20);
    }

    public static boolean owns(Entity e) {
        return current != null && e instanceof Mob m && current.foes.contains(m);
    }

    static boolean start(MinecraftServer server, String town) {
        var t = TownLife.data().towns.get(town);
        if (TownLife.busy() || t == null || !TownLife.data().raids.containsKey(t.raid()) || TownLife.stand(server, town) == null) return false;
        current = new Fight(town, server.overworld(), server.getTickCount());
        TownLife.hold(current.level, town, true);
        return true;
    }

    static void tick(MinecraftServer server) {
        var f = current;
        if (f == null || server.getTickCount() % 10 != 0) return;
        long now = server.getTickCount();
        var town = TownLife.data().towns.get(f.town);
        if (f.streets == null) {
            f.streets = TownLife.streets(f.level, f.town);
            if (f.streets == null) {
                if (now - f.start > 20 * 90) end(server, false);              // the town won't load, or has no streets
                return;
            }
            f.start = now;
            TownLife.tell(server, f.raid.guild() + " is attacking " + town.name() + "! Everyone who helps to defend it is paid.", ChatFormatting.RED, true);
            changed(server);
        }
        var here = helpers(f);
        if (!f.begun) {
            if (now - f.start > WAIT) {
                TownLife.tell(server, "The Rune Knights drove " + f.raid.guild() + " out of " + town.name() + ".", ChatFormatting.GRAY, false);
                close(f);
            } else if (!here.isEmpty()) {
                f.begun = true;
                f.start = now;
                int sum = 0;
                for (var p : here) sum += Quests.rating(p);
                f.rating = Math.max(1, sum / here.size());
                wave(f, here, now);
                changed(server);
            }
            return;
        }
        f.foes.removeIf(m -> m.isRemoved() || !m.isAlive());
        if (now % 20 == 0) march(f);
        if (f.foes.size() <= 3) f.foes.forEach(m -> m.setGlowingTag(true));   // so nobody has to search for the last ones
        show(f);
        if (now % 200 == 0) changed(server);
        if (f.hope <= 0 || now - f.start > LENGTH) end(server, false);
        else if (f.wave >= WAVES && f.foes.isEmpty()) end(server, true);
        else if (f.wave < WAVES && (f.foes.isEmpty() || now - f.lastWave > GAP)) wave(f, here, now);
    }

    /** Whether {@code p} is in a town that is under attack right now. */
    static boolean defends(ServerPlayer p) {
        var f = current;
        return f != null && f.begun && f.streets != null && f.level == p.level() && p.blockPosition().closerThan(f.streets.middle(), HELP);
    }

    private static List<ServerPlayer> helpers(Fight f) {
        var out = new ArrayList<ServerPlayer>();
        for (var p : f.level.players())
            if (!p.isSpectator() && !p.isCreative() && p.isAlive() && p.blockPosition().closerThan(f.streets.middle(), HELP)) out.add(p);
        return out;
    }

    private static void wave(Fight f, List<ServerPlayer> here, long now) {
        f.wave++;
        f.lastWave = now;
        var r = f.level.getRandom();
        int n = Math.min(MOST - f.foes.size(), WorldEvents.waveCount(4, Math.max(1, here.size()), f.wave));
        // All from one side, so there is a front to hold.
        double side = r.nextDouble() * Math.PI * 2;
        var edge = f.streets.all().stream().sorted(Comparator.comparingDouble(p -> -((p.getX() - f.streets.middle().getX()) * Math.cos(side)
                + (p.getZ() - f.streets.middle().getZ()) * Math.sin(side)))).limit(Math.max(12, f.streets.all().size() / 14)).toList();
        for (int i = 0; i < n; i++) {
            var g = TownLife.pick(r, f.raid.grunts());
            raider(f, new Task(TaskType.DEFEAT, "arcaneguilds:story_mage", 1, "", g.get(2), Role.MINION, "", 1, -1, "", "", false, g.get(0), g.get(1)),
                    TownLife.pick(r, edge), here);
        }
        if (f.wave == WAVES) {
            var c = f.raid.captain();
            int colour = Integer.parseInt(f.raid.colour(), 16);
            var boss = raider(f, new Task(TaskType.DEFEAT, "arcaneguilds:story_mage", 1, "", (String) c.get(2), Role.BOSS, "", ((Number) c.get(3)).doubleValue(),
                    colour, "", "", false, (String) c.get(0), (String) c.get(1)), TownLife.pick(r, edge), here);
            if (boss != null) StoryFights.armWorldBoss(boss, 24, f.rating, Math.max(1, here.size()));
        }
        String side4 = List.of("east", "south", "west", "north").get(Math.floorMod((int) Math.round(side / (Math.PI / 2)), 4));
        for (var p : here) {
            p.sendSystemMessage(Component.literal(f.wave == WAVES ? "The captain of " + f.raid.guild() + " comes from the " + side4 + "!" : "Wave " + f.wave + " of " + WAVES + ": raiders from the " + side4 + "!")
                    .withStyle(ChatFormatting.RED));
            p.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 24, f.wave == WAVES ? .8f : 1);
        }
    }

    private static @Nullable Mob raider(Fight f, Task task, BlockPos at, List<ServerPlayer> here) {
        var owner = here.isEmpty() ? new UUID(0, 0) : here.get(f.level.getRandom().nextInt(here.size())).getUUID();
        var quest = new QuestCatalog.Quest("event:town_attack", "", f.raid.guild(), "", "", "", f.rating, 1, List.of(), List.of(), QuestCatalog.Reward.NONE, "", "", 0, 0);
        var mob = Quests.spawnFoe(f.level, task, quest, owner, at);
        if (mob == null || mob.isRemoved()) return null;
        mob.addTag(TAG);                                                     // after it is in the world: the tag keeps leftovers out
        if (task.role() == Role.MINION) mob.setCustomNameVisible(false);
        f.foes.add(mob);
        return mob;
    }

    /** Raiders without somebody to fight go for the square, and those who stand there take the town's hope. */
    private static void march(Fight f) {
        int there = 0;
        var middle = f.streets.middle();
        for (var m : f.foes) {
            if (!m.blockPosition().closerThan(middle, HELP)) {              // lured or thrown out of the town's loaded land: back into the streets, not beaten
                var back = TownLife.pick(f.level.getRandom(), f.streets.all());
                m.teleportTo(back.getX() + .5, back.getY(), back.getZ() + .5);
            }
            var t = m.getTarget();
            if (t != null && t.isAlive() && t.distanceToSqr(m) < 24 * 24) continue;
            if (m.blockPosition().closerThan(middle, SQUARE)) there++;
            else if (m.getNavigation().isDone() || m.tickCount % 100 < 20) {
                m.setTarget(null);
                m.getNavigation().moveTo(middle.getX() + .5, middle.getY(), middle.getZ() + .5, 1);
            }
        }
        f.hope = Math.max(0, f.hope - Math.min(5, there) * DESPAIR);
    }

    private static void show(Fight f) {
        var town = TownLife.data().towns.get(f.town);
        f.bar.setName(Component.literal(town.title() + " holds out: wave " + f.wave + " of " + WAVES + ", " + f.foes.size() + (f.foes.size() == 1 ? " raider" : " raiders") + " left"));
        f.bar.setProgress((float) (f.hope / 100));
        var near = new ArrayList<ServerPlayer>();
        for (var p : f.level.players()) if (p.blockPosition().closerThan(f.streets.middle(), HELP)) near.add(p);
        for (var p : List.copyOf(f.bar.getPlayers())) if (!near.contains(p)) f.bar.removePlayer(p);
        near.forEach(f.bar::addPlayer);
    }

    static void hurt(LivingEntity victim, DamageSource source, float amount) {
        if (current != null && source.getEntity() instanceof ServerPlayer p && owns(victim))
            current.helped.hurt(p.getUUID(), Math.min(amount, victim.getHealth()));
    }

    static Helpers helpersAgainst(net.minecraft.world.entity.Entity foe) {
        return current != null && foe instanceof LivingEntity l && owns(l) ? current.helped : null;
    }

    static Helpers helpersAt(ServerPlayer p) {
        return defends(p) && !current.foes.isEmpty() ? current.helped : null;
    }

    /** Ends the attack that is on, if any, and pays those who fought. */
    static void end(MinecraftServer server, boolean won) {
        var f = current;
        if (f == null) return;
        close(f);
        if (f.streets == null || !f.begun) return;
        var town = TownLife.data().towns.get(f.town);
        var fought = f.helped.paid(server, new Helpers.Kept("defending " + town.title(), WorldEvents.jewel(f.rating) * (won ? 1 : .5), WorldEvents.xp(f.rating) * 1.2 * (won ? 1 : .5)));
        ServerPlayer top = fought.isEmpty() ? null : fought.getFirst().player();
        for (var e : fought) {
            var p = e.player();
            double share = e.share() * (won ? 1 : .5);
            int jewel = (int) Math.round(WorldEvents.jewel(f.rating) * share);
            long xp = Math.round(WorldEvents.xp(f.rating) * 1.2 * share);
            com.arcaneguilds.curse.Curses.earn(p, jewel, "FairyCraft: defending " + town.title());
            Progression.addXp(p, xp);
            p.sendSystemMessage(Component.literal((won ? "You helped to save " : "You stood up for ") + town.name() + ": +" + Jewels.amount(jewel) + ", +" + xp + " XP").withStyle(ChatFormatting.GOLD));
            if (!won) continue;
            Seasons.add(p, SeasonRules.EVENT_MARKS);
            com.arcaneguilds.guild.GuildGoals.helped(p);
            com.arcaneguilds.law.Law.good(p, "Saved " + town.name(), 25);
            Quests.grantTitle(p, "Defender of " + town.title());
            if (p == top) ItemFinds.grantReward(p, WorldEvents.satchel(f.rating));
        }
        TownLife.tell(server, won ? town.title() + " is saved" + (top == null ? "!" : "! Top helper: " + top.getGameProfile().getName() + ".")
                : f.raid.guild() + " got away with what it came for in " + town.name() + ".", won ? ChatFormatting.GREEN : ChatFormatting.GRAY, false);
        if (won) Festival.cheer(f.level, f.town, f.streets);
    }

    private static void close(Fight f) {
        current = null;
        f.bar.removeAllPlayers();
        f.foes.forEach(m -> {
            if (!m.isRemoved()) m.discard();
        });
        TownLife.hold(f.level, f.town, false);
        changed(f.level.getServer());
    }

    private static void changed(MinecraftServer server) {
        for (var p : server.getPlayerList().getPlayers()) if (p.level().dimension() == Level.OVERWORLD) Quests.changed(p);
    }

    // ---- for tests ----

    public static List<Mob> raiders() {
        return current == null ? List.of() : List.copyOf(current.foes);
    }

    public static double hope() {
        return current == null ? 0 : current.hope;
    }
}
