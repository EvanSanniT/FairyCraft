package com.arcaneguilds.guild;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.progress.Mastery;
import com.arcaneguilds.magic.progress.Progression;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Step 4.18 (Phase 4 Part 9a): Magic guild job hooks added alongside Brad's {@link Requests}
 * without altering existing item or defense requests.
 *
 * <p>Three new task types:
 * <ul>
 *   <li>{@link TaskType#CAST_ELEMENT} — cast N spells of element X</li>
 *   <li>{@link TaskType#BEAT_BOSS_SCHOOL} — beat a quest boss with school Y</li>
 *   <li>{@link TaskType#MASTERY_STARS} — reach mastery level N on any spell</li>
 * </ul>
 * Completing a magic job pays guild XP ({@link GuildData#addGuildXp}), guild fame, and player XP
 * ({@link Progression#awardGuildJob}).
 */
public final class MagicRequests {
    private MagicRequests() {}

    public enum TaskType {
        CAST_ELEMENT,
        BEAT_BOSS_SCHOOL,
        MASTERY_STARS
    }

    public record MagicJob(int index, TaskType type, String target, int goal, int emeralds, long guildXp) {
        public String completionKey() {
            return "magic_" + index;
        }

        public String description() {
            return switch (type) {
                case CAST_ELEMENT -> "Cast " + goal + " " + target + " spells";
                case BEAT_BOSS_SCHOOL -> "Beat a quest boss with " + shortSchool(target);
                case MASTERY_STARS -> "Reach mastery Lv " + goal + " on a spell";
            };
        }

        private static String shortSchool(String id) {
            int colon = id.indexOf(':');
            String bare = colon >= 0 ? id.substring(colon + 1) : id;
            return bare.replace('_', ' ');
        }
    }

    private static final List<String> ELEMENTS = List.of(
            "fire", "ice", "water", "lightning", "wind", "earth", "light", "dark"
    );
    private static final List<String> SCHOOLS = List.of(
            "arcaneguilds:fire", "arcaneguilds:ice_make", "arcaneguilds:water",
            "arcaneguilds:lightning", "arcaneguilds:wind", "arcaneguilds:earth",
            "arcaneguilds:sword_magic", "arcaneguilds:celestial_spirit"
    );

    /** Pure Java per-player progress tracker for unit tests and live server tracking. */
    public static final class Progress {
        private final Map<UUID, DayProgress> byPlayer = new HashMap<>();

        private static final class DayProgress {
            long day;
            final Map<String, Integer> elementCasts = new HashMap<>();
            final Map<String, Integer> bossSchoolKills = new HashMap<>();
            int highestMastery = 1;

            DayProgress(long day) {
                this.day = day;
            }
        }

        public void clear() {
            byPlayer.clear();
        }

        private DayProgress state(UUID player, long day) {
            if (byPlayer.size() > 512) byPlayer.clear();
            DayProgress dp = byPlayer.computeIfAbsent(player, ignored -> new DayProgress(day));
            if (dp.day != day) {
                dp.day = day;
                dp.elementCasts.clear();
                dp.bossSchoolKills.clear();
                dp.highestMastery = 1;
            }
            return dp;
        }

        public void recordElementCast(UUID player, long day, String element) {
            if (player == null || element == null || element.isBlank()) return;
            String key = element.toLowerCase(Locale.ROOT);
            DayProgress dp = state(player, day);
            dp.elementCasts.put(key, dp.elementCasts.getOrDefault(key, 0) + 1);
        }

        public void recordBossSchool(UUID player, long day, String schoolId) {
            if (player == null || schoolId == null || schoolId.isBlank()) return;
            DayProgress dp = state(player, day);
            dp.bossSchoolKills.put(schoolId, dp.bossSchoolKills.getOrDefault(schoolId, 0) + 1);
        }

        public void recordMastery(UUID player, long day, int level) {
            if (player == null || level <= 0) return;
            DayProgress dp = state(player, day);
            if (level > dp.highestMastery) dp.highestMastery = level;
        }

        public int current(UUID player, long day, MagicJob job) {
            if (player == null || job == null) return 0;
            DayProgress dp = state(player, day);
            return switch (job.type()) {
                case CAST_ELEMENT -> dp.elementCasts.getOrDefault(job.target().toLowerCase(Locale.ROOT), 0);
                case BEAT_BOSS_SCHOOL -> dp.bossSchoolKills.getOrDefault(job.target(), 0);
                case MASTERY_STARS -> dp.highestMastery;
            };
        }

        public boolean complete(UUID player, long day, MagicJob job) {
            return current(player, day, job) >= job.goal();
        }
    }

    private static final Progress PROGRESS = new Progress();

    public static void reset() {
        PROGRESS.clear();
    }

    /** Deterministic daily rotation: one magic job of each task type. */
    public static List<MagicJob> jobsFor(long day) {
        Random rng = new Random(day * 104729L + 31L);
        String el = ELEMENTS.get(rng.nextInt(ELEMENTS.size()));
        String school = SCHOOLS.get(rng.nextInt(SCHOOLS.size()));
        int masteryGoal = 2 + rng.nextInt(2); // Lv 2 or Lv 3
        return List.of(
                new MagicJob(0, TaskType.CAST_ELEMENT, el, 8, 4, 40L),
                new MagicJob(1, TaskType.BEAT_BOSS_SCHOOL, school, 1, 6, 80L),
                new MagicJob(2, TaskType.MASTERY_STARS, "any", masteryGoal, 5, 60L)
        );
    }

    /** Completion key slot encoded cleanly inside GuildData's existing day:index format (index >= 100). */
    public static int completionSlot(MagicJob job) {
        return 100 + job.index();
    }

    public static void onSpellCast(ServerPlayer player, String element) {
        if (player == null || element == null || element.isBlank() || player.server == null) return;
        PROGRESS.recordElementCast(player.getUUID(), Requests.today(player), element);
    }

    public static void onQuestBossDefeated(ServerPlayer player, String schoolId) {
        if (player == null || schoolId == null || schoolId.isBlank() || player.server == null) return;
        PROGRESS.recordBossSchool(player.getUUID(), Requests.today(player), schoolId);
    }

    public static void onMasteryLevel(ServerPlayer player, int level) {
        if (player == null || player.server == null) return;
        PROGRESS.recordMastery(player.getUUID(), Requests.today(player), level);
    }

    /** Also count any spell mastery level the player already holds on their profile. */
    private static int effectiveProgress(ServerPlayer player, long day, MagicJob job) {
        int live = PROGRESS.current(player.getUUID(), day, job);
        if (job.type() != TaskType.MASTERY_STARS) return live;
        MagicData d = PlayerStore.INSTANCE.magic(player);
        int best = live;
        var col = d.collection();
        for (var m : MagicKits.active().moves().values()) {
            int uses = col.uses(m.id());
            if (uses > 0) best = Math.max(best, Mastery.level(uses));
        }
        return best;
    }

    public static void showOffers(ServerPlayer player, GuildData data, long day) {
        for (MagicJob job : jobsFor(day)) {
            int cur = Math.min(job.goal(), effectiveProgress(player, day, job));
            MutableComponent line = Component.literal(" • [Magic] ").withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(job.description() + " (" + cur + "/" + job.goal() + ") — "
                            + job.emeralds() + "e + " + job.guildXp() + " Guild XP").withStyle(ChatFormatting.WHITE))
                    .append(" ");
            if (data.hasCompleted(player.getUUID(), day, completionSlot(job))) {
                line.append(Component.translatable("message.arcaneguilds.board.done").withStyle(ChatFormatting.DARK_GRAY));
            } else if (cur >= job.goal()) {
                line.append(Component.literal("[Claim]").withStyle(style -> style
                        .withColor(ChatFormatting.GREEN).withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/guild magic " + job.index()))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                Component.literal("Claim magic job reward")))));
            } else {
                line.append(Component.literal("[In Progress]").withStyle(ChatFormatting.GRAY));
            }
            player.sendSystemMessage(line);
        }
    }

    public static Component turnIn(ServerPlayer player, int index) {
        GuildData data = GuildData.get(player.server);
        GuildData.Guild guild = data.of(player.getUUID());
        if (guild == null) return Component.translatable("message.arcaneguilds.board.no_guild");
        if (Requests.openBoard(player) == null) return Component.translatable("message.arcaneguilds.board.too_far");
        long day = Requests.today(player);
        var jobs = jobsFor(day);
        if (index < 0 || index >= jobs.size()) return Component.literal("Unknown magic job index.");
        MagicJob job = jobs.get(index);
        if (data.hasCompleted(player.getUUID(), day, completionSlot(job))) {
            return Component.translatable("message.arcaneguilds.board.already");
        }
        int cur = effectiveProgress(player, day, job);
        if (cur < job.goal()) {
            return Component.literal("Progress: " + cur + "/" + job.goal() + " — " + job.description());
        }
        data.markCompleted(player.getUUID(), day, completionSlot(job));
        data.addFame(guild, 1);
        data.addGuildXp(guild, job.guildXp());
        int playerXp = Progression.awardGuildJob(player);
        MagicData magic = Requests.rewardMage(player, job.emeralds(), Requests.MANA_REWARD);
        player.sendSystemMessage(Component.literal("Magic job complete! +" + job.guildXp() + " Guild XP for "
                + guild.name + ", +" + playerXp + " XP, " + job.emeralds() + " Jewels (Mana "
                + (int) magic.maxMana() + ").").withStyle(ChatFormatting.GREEN));
        return null;
    }

    /** Direct claim helper for tests that already verified player state. */
    public static boolean claimForTest(ServerPlayer player, MagicJob job) {
        GuildData data = GuildData.get(player.server);
        GuildData.Guild guild = data.of(player.getUUID());
        if (guild == null) return false;
        long day = Requests.today(player);
        if (data.hasCompleted(player.getUUID(), day, completionSlot(job))) return false;
        if (effectiveProgress(player, day, job) < job.goal()) return false;
        data.markCompleted(player.getUUID(), day, completionSlot(job));
        data.addFame(guild, 1);
        data.addGuildXp(guild, job.guildXp());
        Progression.awardGuildJob(player);
        Requests.rewardMage(player, job.emeralds(), Requests.MANA_REWARD);
        return true;
    }
}
