package com.arcaneguilds.quest;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.UUID;

/**
 * Helping a friend with a quest one has already done (Evan, Jan 2 2027): party mates who were beside them when a step
 * was done get half the quest's Jewel and a quarter of its XP when it is finished, wherever they are by then. Talking to
 * somebody isn't help, and it pays for so many quests a day.
 */
final class FriendHelp {
    private FriendHelp() {}

    static final double JEWEL = .5, XP = .25;
    static final int A_DAY = 10;
    /** In the quest log of the one who is helped: quest id to the helpers' ids. In the helper's: the day, and how many that day. */
    private static final String HELPERS = "helped_by", DAY = "helped_day", TODAY = "helped_today";

    /** {@code p} got a step of {@code q} done: whoever in the party is here and has done this quest before gets noted. */
    static void step(ServerPlayer p, Quest q, TaskType type) {
        if (type == TaskType.TALK || Lessons.is(q)) return;
        var c = QuestCatalog.active().chapter(q.chapter());
        if ((c == null || !c.repeats()) && Quests.everDone(Quests.log(p), q.id())) return;          // done again just for the XP
        for (var mate : Party.nearby(p)) {
            if (mate == p || mate.isSpectator() || Quests.active(mate, q.id()) || !Quests.everDone(Quests.log(mate), q.id())) continue;
            var log = Quests.log(p);
            var all = log.getCompound(HELPERS);
            var ids = all.getList(q.id(), Tag.TAG_INT_ARRAY);
            var id = NbtUtils.createUUID(mate.getUUID());
            if (ids.contains(id)) continue;
            ids.add(id);
            all.put(q.id(), ids);
            log.put(HELPERS, all);
            Quests.store(p, log);
            mate.sendSystemMessage(Component.literal("You are helping " + p.getGameProfile().getName() + " with " + q.title()
                    + ". You get a share when it is finished.").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Takes the helpers of a quest out of its owner's log. */
    static java.util.List<UUID> take(CompoundTag log, String quest) {
        var all = log.getCompound(HELPERS);
        ListTag ids = all.getList(quest, Tag.TAG_INT_ARRAY);
        all.remove(quest);
        if (all.isEmpty()) log.remove(HELPERS);
        else log.put(HELPERS, all);
        var out = new ArrayList<UUID>();
        for (var t : ids) out.add(NbtUtils.loadUUID(t));
        return out;
    }

    static void pay(ServerPlayer p, Quest q, java.util.List<UUID> helpers) {
        long today = LocalDate.now(ZoneOffset.UTC).toEpochDay();
        for (var id : helpers) {
            var mate = p.server.getPlayerList().getPlayer(id);
            if (mate == null || mate == p) continue;
            var log = Quests.log(mate);
            int done = log.getLong(DAY) == today ? log.getInt(TODAY) : 0;
            if (done >= A_DAY) continue;
            log.putLong(DAY, today);
            log.putInt(TODAY, done + 1);
            Quests.store(mate, log);
            int jewel = (int) Math.round(q.reward().jewel() * JEWEL);
            int xp = Progression.addXp(mate, Math.round(QuestRating.xp(QuestCatalog.active(), q) * XP));
            if (jewel > 0) com.arcaneguilds.curse.Curses.earn(mate, jewel, "FairyCraft: helping with " + q.title());
            com.arcaneguilds.law.Law.good(mate, "Helped a friend with a quest", 2);
            mate.sendSystemMessage(Component.literal("You helped " + p.getGameProfile().getName() + " with " + q.title() + ":").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal((xp > 0 ? " +" + xp + " XP" : "") + (jewel > 0 ? " +" + Jewels.amount(jewel) : "")).withStyle(ChatFormatting.GRAY)));
            com.arcaneguilds.core.network.ModNetwork.sync(mate);
        }
    }
}
