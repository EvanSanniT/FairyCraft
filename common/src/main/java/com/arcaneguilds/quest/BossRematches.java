package com.arcaneguilds.quest;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.ItemFinds;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.QuestCatalog.Chapter;
import com.arcaneguilds.quest.QuestCatalog.Kind;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestCatalog.Role;
import com.arcaneguilds.quest.QuestCatalog.Task;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Part 2B: boss rematches (Normal, Hard, Nightmare).
 *
 * <p>Saved per player under {@code arcaneguilds.rematch} in {@link PlayerStore}. Never alters story progress.
 */
public final class BossRematches {
    private BossRematches() {}

    static final String SAVE = "arcaneguilds.rematch";

    static CompoundTag data(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (!extra.contains(SAVE)) extra.put(SAVE, new CompoundTag());
        return extra.getCompound(SAVE);
    }

    public static int best(ServerPlayer p, String questId) {
        return data(p).getCompound("best").getInt(questId);
    }

    public static int runs(ServerPlayer p, String questId) {
        return data(p).getCompound("runs").getInt(questId);
    }

    public static long lastDailyDay(ServerPlayer p, String questId) {
        return data(p).getCompound("daily").getLong(questId);
    }

    public static boolean dailyReady(ServerPlayer p, String questId) {
        return dailyReady(p, questId, todayUtc());
    }

    public static boolean dailyReady(ServerPlayer p, String questId, long today) {
        return lastDailyDay(p, questId) < today;
    }

    public static boolean firstRewardClaimed(ServerPlayer p, String questId, int level) {
        int mask = data(p).getCompound("first").getInt(questId);
        return (mask & (1 << level)) != 0;
    }

    static long todayUtc() {
        return LocalDate.now(ZoneOffset.UTC).toEpochDay();
    }

    /** Copies the player's best rematch tiers into a {@link CompoundTag} for Quest Book tooltips. */
    static CompoundTag bestMap(ServerPlayer p) {
        return data(p).getCompound("best").copy();
    }

    /** Base reward rarity for a boss rematch (uses quest cache/satchel when present, else rating band). */
    public static Rarity baseRarity(Quest q) {
        if (q.reward().satchel() != null) return q.reward().satchel();
        if (q.reward().cache() != null) return q.reward().cache();
        return BossRematchRules.rarityForRating(q.rating());
    }

    /** Checks whether {@code p} may enter/join a rematch of {@code questId} at {@code level}. */
    public static String refusal(ServerPlayer p, String questId, int level) {
        if (p == null) return "Player unavailable.";
        if (level < BossRematchRules.NORMAL || level > BossRematchRules.NIGHTMARE) return "Invalid rematch difficulty.";
        Quest q = QuestCatalog.active().quest(questId);
        if (q == null) return "Unknown boss quest.";
        if (!Quests.everDone(Quests.log(p), questId)) return "Finish this story quest first to unlock rematches.";
        if (!BossRematchRules.unlocked(best(p, questId), level)) {
            return BossRematchRules.label(level) + " is locked — beat "
                    + BossRematchRules.label(level - 1) + " first.";
        }
        return null;
    }

    public static boolean canJoin(ServerPlayer p, String questId, int level) {
        return refusal(p, questId, level) == null;
    }

    /** Finds all finished story boss/miniboss quests hosted at {@code placeId}. */
    static List<QuestTask> rematchableAt(ServerPlayer p, String placeId) {
        var out = new ArrayList<QuestTask>();
        var log = Quests.log(p);
        var catalog = QuestCatalog.active();
        for (String qid : log.getCompound("done").getAllKeys()) {
            Quest q = catalog.quest(qid);
            if (q == null) continue;
            Chapter c = catalog.chapter(q.chapter());
            if (c == null || c.kind() != Kind.STORY) continue;
            int i = bossTask(q, placeId);
            if (i >= 0) out.add(new QuestTask(q, i, q.tasks().get(i)));
        }
        return out;
    }

    /** The step a rematch repeats: the quest's boss, or its mini-boss if it has no boss; -1 if it has neither (at {@code placeId}, when given). */
    static int bossTask(Quest q, String placeId) {
        int found = -1;
        for (int i = 0; i < q.tasks().size(); i++) {
            Task t = q.tasks().get(i);
            if (t.type() != TaskType.DEFEAT || placeId != null && !placeId.equals(t.at()) || !StoryArenas.active().has(t.at())) continue;
            if (t.role() == Role.BOSS) return i;
            if (t.role() == Role.MINIBOSS && found < 0) found = i;
        }
        return found;
    }

    record QuestTask(Quest quest, int taskIndex, Task task) {}

    /** Builds and sends the {@code rematch_window} payload when right-clicking a dimmer mode-2 warp. */
    public static boolean openWindow(ServerPlayer p, String placeId) {
        var list = rematchableAt(p, placeId);
        if (list.isEmpty()) return false;
        var arena = StoryArenas.active().get(placeId);
        var rules = BossRematchRules.active();
        var tag = new CompoundTag();
        tag.putString("phase", "rematch_window");
        tag.putString("place", placeId);
        tag.putString("title", arena == null ? placeId : arena.title());
        var bosses = new ListTag();
        for (var qt : list) {
            Quest q = qt.quest();
            var bt = new CompoundTag();
            bt.putString("id", q.id());
            bt.putString("title", qt.task().name().isBlank() ? q.title() : qt.task().name());
            bt.putString("quest_title", q.title());
            bt.putInt("rating", q.rating());
            int best = best(p, q.id());
            bt.putInt("best", best);
            var parts = BossParts.of(q.id());
            var twists = parts == null ? List.<BossTwists>of() : BossFights.next(p, q.id());
            var tw = new ListTag();
            for (var t : twists) {
                var one = new CompoundTag();
                one.putString("title", t.title);
                one.putString("tells", t.tells);
                tw.add(one);
            }
            bt.put("twists", tw);
            if (parts != null) {
                bt.putString("basic", parts.family().basic().getDescriptionId());
                bt.putString("core", parts.family().core().getDescriptionId());
                bt.putString("parts", String.join(" and ", parts.parts().stream().map(BossParts.Part::title).toList()));
            }
            bt.putBoolean("daily_ready", dailyReady(p, q.id()));
            var levels = new ListTag();
            for (var ld : rules.levels()) {
                var lt = new CompoundTag();
                lt.putInt("id", ld.id());
                lt.putString("name", ld.name());
                lt.putDouble("hp_mult", ld.hpMult());
                lt.putDouble("dmg_mult", ld.damageMult());
                lt.putInt("extra_patterns", ld.extraPatterns());
                lt.putBoolean("unlocked", BossRematchRules.unlocked(best, ld.id()));
                String rewardLabel = "";
                if (ld.id() >= BossRematchRules.HARD && !firstRewardClaimed(p, q.id(), ld.id())) {
                    Rarity rr = BossRematchRules.rewardRarity(baseRarity(q), ld.id());
                    boolean useSatchel = q.reward().satchel() != null || ld.id() == BossRematchRules.NIGHTMARE;
                    rewardLabel = "1st win: " + rr.label + (useSatchel ? " Item Satchel" : " Armour Cache");
                }
                lt.putString("first_reward", rewardLabel);
                if (parts != null) {
                    lt.putInt("pay", BossTwists.pay(ld.id(), twists));
                    lt.putInt("core", (int) Math.round(BossTwists.coreChance(ld.id(), twists) * 100));
                }
                levels.add(lt);
            }
            bt.put("levels", levels);
            bosses.add(bt);
        }
        tag.put("bosses", bosses);
        ModNetwork.sendEffect(p, tag);
        return true;
    }

    /** Handles {@code ClientPayloads.intent("rematch_start", questId + "|" + level)}. */
    public static void handleIntent(ServerPlayer p, String payload) {
        if (p == null || payload == null) return;
        int sep = payload.lastIndexOf('|');
        if (sep <= 0 || sep >= payload.length() - 1) return;
        String questId = payload.substring(0, sep);
        int level;
        try {
            level = Integer.parseInt(payload.substring(sep + 1));
        } catch (NumberFormatException ex) {
            return;
        }
        start(p, questId, level);
    }

    /** Starts a private rematch battle if unlocked for the caster (party members are also checked on invite/join). */
    public static int start(ServerPlayer owner, String questId, int level) {
        String no = refusal(owner, questId, level);
        if (no != null) {
            owner.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
            return -1;
        }
        Quest q = QuestCatalog.active().quest(questId);
        int taskIndex = bossTask(q, null);
        if (taskIndex < 0) {
            owner.sendSystemMessage(Component.literal("No arena is configured for this boss rematch.")
                    .withStyle(ChatFormatting.RED));
            return -1;
        }
        return StoryBattles.startOrRejoin(owner, q, taskIndex, q.tasks().get(taskIndex).at(), level);
    }

    /** Awards rematch completion rewards without touching story progress. */
    public static void onWin(ServerPlayer p, Quest q, int level) {
        onWin(p, q, level, todayUtc());
    }

    /** Overload taking an explicit UTC day (used by GameTests to verify daily full rewards). */
    public static void onWin(ServerPlayer p, Quest q, int level, long today) {
        if (p == null || q == null) return;
        String no = refusal(p, q.id(), level);
        if (no != null) {
            p.sendSystemMessage(Component.literal("No rematch reward: " + no).withStyle(ChatFormatting.RED));
            return;
        }
        var d = data(p);
        var bestTag = d.getCompound("best");
        var runsTag = d.getCompound("runs");
        var dailyTag = d.getCompound("daily");
        var firstTag = d.getCompound("first");

        int prevBest = bestTag.getInt(q.id());
        int prevRuns = runsTag.getInt(q.id());
        boolean dailyFirst = dailyTag.getLong(q.id()) < today;

        double xpShare = BossRematchRules.xpShare(prevRuns, dailyFirst);
        long baseXp = Math.max(50L, QuestRating.xp(QuestCatalog.active(), q));
        long xp = Math.max(1L, Math.round(baseXp * xpShare));
        int jewel = BossRematchRules.jewelPay(Math.max(0, q.reward().jewel()), dailyFirst);

        int gained = Progression.addXp(p, xp);
        if (jewel > 0) com.arcaneguilds.curse.Curses.earn(p, jewel, "FairyCraft: rematch " + q.title() + " (" + BossRematchRules.label(level) + ")");

        // First-win Hard & Nightmare bonus cache/satchel
        int mask = firstTag.getInt(q.id());
        String bonus = "";
        if (level >= BossRematchRules.HARD && (mask & (1 << level)) == 0) {
            Rarity rr = BossRematchRules.rewardRarity(baseRarity(q), level);
            boolean useSatchel = q.reward().satchel() != null || level == BossRematchRules.NIGHTMARE;
            if (useSatchel) {
                ItemFinds.grantReward(p, rr);
                bonus = " · " + rr.label + " Item Satchel";
            } else {
                Armour.grantReward(p, rr);
                bonus = " · " + rr.label + " Armour Cache";
            }
            mask |= (1 << level);
            firstTag.putInt(q.id(), mask);
        }

        if (level > prevBest) bestTag.putInt(q.id(), level);
        runsTag.putInt(q.id(), prevRuns + 1);
        if (dailyFirst) dailyTag.putLong(q.id(), today);

        d.put("best", bestTag);
        d.put("runs", runsTag);
        d.put("daily", dailyTag);
        d.put("first", firstTag);
        PlayerStore.INSTANCE.extra(p).put(SAVE, d);

        if (level == BossRematchRules.NIGHTMARE) LegendaryHunt.nightmareWin(p, q, today);

        String line = "Rematch cleared (" + BossRematchRules.label(level) + "): " + q.title()
                + " +" + gained + " XP"
                + (jewel > 0 ? " +" + Jewels.amount(jewel) : "")
                + (dailyFirst ? " (daily full reward)" : " (" + Math.round(xpShare * 100) + "% XP)")
                + bonus;
        p.sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.LIGHT_PURPLE));
        ModNetwork.sync(p);
    }

    /** Clears a player's rematch state (tests). */
    public static void reset(ServerPlayer p) {
        PlayerStore.INSTANCE.extra(p).remove(SAVE);
    }
}
