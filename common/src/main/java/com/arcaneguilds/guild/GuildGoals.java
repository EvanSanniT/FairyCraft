package com.arcaneguilds.guild;

import com.arcaneguilds.core.launch.WeeklyBounty;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.quest.QuestFoes;
import com.arcaneguilds.quest.QuestRating;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * What a guild does together in a week, Monday to Sunday UTC (Evan, Jan 2 2027: "200 monsters or 20 quests in a week for a
 * guild reward"). All three count by themselves. Whoever did their part of one is paid when it is reached, online or
 * not, and the guild earns Guild XP and a better name. Bigger guilds have more to do.
 */
public final class GuildGoals {
    private GuildGoals() {}

    public enum Goal {
        MONSTERS(200, "Defeat %d monsters"), QUESTS(20, "Finish %d quests"), EVENTS(5, "Help %d times at world events, town attacks and wild bosses");

        final int need;
        private final String text;

        Goal(int need, String text) {
            this.need = need;
            this.text = text;
        }

        /** What a guild of so many members needs: the numbers above are for three to five, and grow with every five more. One or two do less. */
        public int need(int members) {
            if (members <= 2) return Math.max(1, need * 2 / 5);
            return need * Math.clamp((members + 4) / 5, 1, 6);
        }

        public String text(int members) {
            return String.format(java.util.Locale.ROOT, text, need(members));
        }

        /** What one member has to do for a share: a twentieth, at least one. */
        int part(int members) {
            return Math.max(1, need(members) / 20);
        }
    }

    /** Guild XP and reputation for a goal reached. */
    public static final long XP = 200;
    public static final int NAME = 40;

    /** One guild's week, saved with the guild. */
    public static final class Week {
        long week = Long.MIN_VALUE;
        /** How many members it had when the week began, so nobody changes the goal by leaving or joining. */
        int members = 1;
        int done;
        final Map<UUID, int[]> by = new HashMap<>();
        /** What each was worth when they last helped: their pay goes by it. */
        final Map<UUID, Integer> ratings = new HashMap<>();

        int total(Goal g) {
            int n = 0;
            for (var c : by.values()) n += c[g.ordinal()];
            return n;
        }

        boolean reached(Goal g) {
            return (done & 1 << g.ordinal()) != 0;
        }

        CompoundTag save() {
            var t = new CompoundTag();
            t.putLong("week", week);
            t.putInt("members", members);
            t.putInt("done", done);
            var all = new CompoundTag();
            by.forEach((id, c) -> {
                var one = new CompoundTag();
                one.putIntArray("counts", c);
                one.putInt("rating", ratings.getOrDefault(id, 1));
                all.put(id.toString(), one);
            });
            t.put("by", all);
            return t;
        }

        void load(CompoundTag t) {
            if (!t.contains("week")) return;
            week = t.getLong("week");
            members = Math.max(1, t.getInt("members"));
            done = t.getInt("done");
            for (String id : t.getCompound("by").getAllKeys()) {
                var one = t.getCompound("by").getCompound(id);
                by.put(UUID.fromString(id), java.util.Arrays.copyOf(one.getIntArray("counts"), Goal.values().length));
                ratings.put(UUID.fromString(id), one.getInt("rating"));
            }
        }
    }

    private static LongSupplier weeks = WeeklyBounty::thisWeek;

    /** Another calendar for tests, or the real one again with null. */
    public static void useTestWeek(LongSupplier test) {
        weeks = test == null ? WeeklyBounty::thisWeek : test;
    }

    public static void init() {
        EntityEvent.LIVING_DEATH.register((victim, source) -> {
            if (source != null && monster(victim)) {
                var p = QuestFoes.player(source.getEntity());
                if (p != null && !p.isCreative() && !p.isSpectator()) add(p, Goal.MONSTERS);
            }
            return EventResult.pass();
        });
    }

    private static boolean monster(LivingEntity e) {
        return e instanceof Mob && (e instanceof Enemy || QuestFoes.owner(e) != null);
    }

    /** A member finished a quest. */
    public static void quest(ServerPlayer p) {
        add(p, Goal.QUESTS);
        GuildLevels.earn(p.server, GuildData.get(p.server).of(p.getUUID()), GuildLevels.QUEST);
    }

    /** A member helped to win a fight that is everybody's. */
    public static void helped(ServerPlayer p) {
        add(p, Goal.EVENTS);
    }

    /** This week's sheet, a fresh one if the last is from another week. */
    static Week week(GuildData.Guild g) {
        long now = weeks.getAsLong();
        if (g.goals.week != now) {
            g.goals = new Week();
            g.goals.week = now;
            g.goals.members = g.members.size();
        }
        return g.goals;
    }

    static void add(ServerPlayer p, Goal goal) {
        var data = GuildData.get(p.server);
        var g = data.of(p.getUUID());
        if (g == null) return;
        var w = week(g);
        if (w.reached(goal)) return;
        w.by.computeIfAbsent(p.getUUID(), id -> new int[Goal.values().length])[goal.ordinal()]++;
        w.ratings.put(p.getUUID(), com.arcaneguilds.quest.Quests.rating(p));
        data.setDirty();
        if (w.total(goal) < goal.need(w.members)) return;
        w.done |= 1 << goal.ordinal();
        pay(p, g, w, goal);
    }

    private static void pay(ServerPlayer p, GuildData.Guild g, Week w, Goal goal) {
        var server = p.server;
        int more = GuildLevels.goalPercent(g.guildXp);
        w.by.forEach((id, counts) -> {
            if (!g.members.contains(id) || counts[goal.ordinal()] < goal.part(w.members)) return;
            long jewel = Math.round(QuestRating.pay(w.ratings.getOrDefault(id, 1)) * (100 + more) / 100.0);
            Jewels.pay(server, id, jewel, "FairyCraft: weekly guild goal");
            var m = server.getPlayerList().getPlayer(id);
            if (m == null) return;
            m.sendSystemMessage(Component.literal("Your part in it: +" + Jewels.amount(jewel)).withStyle(ChatFormatting.GOLD));
            m.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .8f, 1);
        });
        for (var id : g.members) {
            var m = server.getPlayerList().getPlayer(id);
            if (m != null) m.sendSystemMessage(Component.literal("Weekly guild goal reached: " + goal.text(w.members) + "! +" + XP + " Guild XP for " + g.name + ".")
                    .withStyle(ChatFormatting.GREEN));
        }
        GuildData.get(server).addReputation(g, NAME);
        GuildLevels.earn(server, g, XP);
    }

    // ---- showing it ----

    /** One goal as a member sees it. */
    public record Line(String text, int have, int need, boolean done, int mine, int members) {}

    public static java.util.List<Line> lines(GuildData.Guild g, UUID member) {
        var w = week(g);
        var out = new java.util.ArrayList<Line>();
        for (var goal : Goal.values()) {
            int need = goal.need(w.members);
            var mine = w.by.get(member);
            out.add(new Line(goal.text(w.members), w.reached(goal) ? need : Math.min(need, w.total(goal)), need, w.reached(goal), mine == null ? 0 : mine[goal.ordinal()], w.members));
        }
        return out;
    }

    /** {@code /guild goals}. */
    public static int show(ServerPlayer p) {
        var g = GuildData.get(p.server).of(p.getUUID());
        if (g == null) {
            p.sendSystemMessage(Component.translatable("message.arcaneguilds.guild.not_in").withStyle(ChatFormatting.RED));
            return 0;
        }
        p.sendSystemMessage(Component.literal(GuildLevels.line(g)).withStyle(ChatFormatting.GOLD));
        p.sendSystemMessage(Component.literal("This week, until Sunday midnight UTC:").withStyle(ChatFormatting.YELLOW));
        for (var l : lines(g, p.getUUID())) p.sendSystemMessage(Component.literal((l.done ? "\u2714 " : "\u2022 ") + l.text + ": " + l.have + "/" + l.need + " (you: " + l.mine + ")")
                .withStyle(l.done ? ChatFormatting.GREEN : ChatFormatting.WHITE));
        return 1;
    }
}
