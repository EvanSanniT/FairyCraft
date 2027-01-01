package com.arcaneguilds.world.spirit;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.progress.Progression;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.List;

/**
 * The daily star tasks (see {@link StarTaskRules}): a reason to come and train every day. The trials, climbs, garden and
 * training stay report here through {@link #did}. Saved per player in the extra data; {@code /spiritworld tasks} lists
 * them, and the first visit of a day shows them once.
 */
public final class StarTasks {
    private StarTasks() {}

    static final String TAG = "arcaneguilds.star_tasks";
    private static final int GOLD = 0xFFD27A, PALE = 0xEDE7FF, DONE = 0x9BE8B4;

    private static long day() {
        return GardenRules.day(SpiritTraining.clock.getAsLong());
    }

    private static long seed(ServerPlayer p) {
        return p.getUUID().getMostSignificantBits() ^ p.getUUID().getLeastSignificantBits();
    }

    public static List<StarTaskRules.Task> today(ServerPlayer p) {
        return StarTaskRules.today(day(), seed(p));
    }

    /** The day's saved state; starts afresh when the day has turned (the streak stays). */
    private static CompoundTag state(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        CompoundTag tag = extra.getCompound(TAG);
        if (!tag.contains("day") || tag.getLong("day") != day()) {
            tag.putLong("day", day());
            tag.putIntArray("got", new int[StarTaskRules.TASKS]);
            tag.putInt("isles", 0);
            tag.putBoolean("told", false);
        }
        extra.put(TAG, tag);
        return tag;
    }

    /** How far along today's task {@code i} is, and whether it is done. */
    public static int got(ServerPlayer p, int i) {
        return state(p).getIntArray("got")[i];
    }

    public static boolean done(ServerPlayer p, int i) {
        return got(p, i) >= today(p).get(i).type().goal;
    }

    /** The player did something: {@code isle} is the sign it was on, or -1. */
    public static void did(ServerPlayer p, StarTaskRules.Type type, int isle) {
        CompoundTag tag = state(p);
        if (type == StarTaskRules.Type.VISIT) {
            int isles = tag.getInt("isles");
            if ((isles & 1 << isle) != 0) return;
            tag.putInt("isles", isles | 1 << isle);
        }
        var tasks = today(p);
        int[] got = tag.getIntArray("got").clone();
        boolean all = true;
        StarTaskRules.Task finished = null;
        for (int i = 0; i < StarTaskRules.TASKS; i++) {
            var task = tasks.get(i);
            if (got[i] < task.type().goal && task.takes(type, isle) && ++got[i] >= task.type().goal) finished = task;
            all &= got[i] >= task.type().goal;
        }
        tag.putIntArray("got", got);
        if (finished == null) return;
        Progression.addXp(p, StarTaskRules.TASK_XP);
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.4f);
        if (!all) {
            p.displayClientMessage(Component.literal("★ Star task done: " + finished.text()).withStyle(s -> s.withColor(GOLD)), true);
            return;
        }
        int streak = StarTaskRules.streak(tag.getInt("streak"), tag.contains("last") ? tag.getLong("last") : Long.MIN_VALUE, day());
        tag.putInt("streak", streak);
        tag.putLong("last", day());
        long bonus = StarTaskRules.bonus(streak);
        Progression.addXp(p, bonus);
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .8f, 1.2f);
        p.sendSystemMessage(Component.literal("★ All of today's star tasks are done: " + bonus + " XP more"
                + (streak > 1 ? ", " + streak + " days in a row" : "") + ". New ones come tomorrow.").withStyle(s -> s.withColor(GOLD)));
    }

    /** On arriving: today's tasks, once a day. */
    static void greet(ServerPlayer p) {
        CompoundTag tag = state(p);
        if (tag.getBoolean("told")) return;
        tag.putBoolean("told", true);
        p.sendSystemMessage(list(p));
    }

    static Component list(ServerPlayer p) {
        MutableComponent out = Component.literal("Today's star tasks (/spiritworld tasks)").withStyle(s -> s.withColor(GOLD));
        var tasks = today(p);
        for (int i = 0; i < tasks.size(); i++) {
            boolean done = done(p, i);
            int goal = tasks.get(i).type().goal;
            out.append(Component.literal("\n" + (done ? "★ " : "☆ ") + tasks.get(i).text() + (goal > 1 && !done ? " (" + got(p, i) + "/" + goal + ")" : ""))
                    .withStyle(s -> s.withColor(done ? DONE : PALE)));
        }
        return out;
    }

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("tasks").executes(c -> {
            var p = c.getSource().getPlayerOrException();
            p.sendSystemMessage(list(p));
            return 1;
        });
    }
}
