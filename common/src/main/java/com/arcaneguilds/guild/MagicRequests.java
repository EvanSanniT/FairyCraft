package com.arcaneguilds.guild;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.MagicData;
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
        public int jewel() {
            return emeralds * Requests.JEWEL_PER_EMERALD;
        }

        public String completionKey() {
            return "magic_" + index;
        }

        public String description() {
            return switch (type) {
                case CAST_ELEMENT -> "Cast " + goal + (ANY.equals(target) ? "" : " " + target) + " spells";
                case BEAT_BOSS_SCHOOL -> ANY.equals(target) ? "Beat a quest boss with your magic"
                        : "Beat a quest boss with " + shortSchool(target);
                case MASTERY_STARS -> "Raise a spell's mastery level";
            };
        }

        private static String shortSchool(String id) {
            int colon = id.indexOf(':');
            String bare = colon >= 0 ? id.substring(colon + 1) : id;
            return bare.replace('_', ' ');
        }
    }

    /**
     * Claude's review (Dec 21): a random element or school made most jobs impossible for most mages (an Ice mage
     * can't cast fire), and counting mastery already on the profile let veterans claim for free. Jobs now ask for
     * spells and bosses with your own magic, and a mastery level gained today.
     */
    static final String ANY = "any";

    /** Pure Java per-player progress tracker for unit tests and live server tracking. */
    public static final class Progress {
        private final Map<UUID, DayProgress> byPlayer = new HashMap<>();

        private static final class DayProgress {
            long day;
            final Map<String, Integer> elementCasts = new HashMap<>();
            final Map<String, Integer> bossSchoolKills = new HashMap<>();
            int masteryLevelUps;

            DayProgress(long day) {
                this.day = day;
            }
        }

        public void clear() {
            byPlayer.clear();
        }

        private DayProgress state(UUID player, long day) {
            if (byPlayer.size() > 512) byPlayer.values().removeIf(dp -> dp.day != day);     // only what is out of date goes
            DayProgress dp = byPlayer.computeIfAbsent(player, ignored -> new DayProgress(day));
            if (dp.day != day) {
                dp.day = day;
                dp.elementCasts.clear();
                dp.bossSchoolKills.clear();
                dp.masteryLevelUps = 0;
            }
            return dp;
        }

        public net.minecraft.nbt.CompoundTag save() {
            var tag = new net.minecraft.nbt.CompoundTag();
            byPlayer.forEach((id, dp) -> {
                var t = new net.minecraft.nbt.CompoundTag();
                t.putLong("day", dp.day);
                t.put("casts", counts(dp.elementCasts));
                t.put("bosses", counts(dp.bossSchoolKills));
                t.putInt("mastery", dp.masteryLevelUps);
                tag.put(id.toString(), t);
            });
            return tag;
        }

        private static net.minecraft.nbt.CompoundTag counts(Map<String, Integer> from) {
            var t = new net.minecraft.nbt.CompoundTag();
            from.forEach(t::putInt);
            return t;
        }

        public void load(net.minecraft.nbt.CompoundTag tag) {
            byPlayer.clear();
            for (String id : tag.getAllKeys()) {
                var t = tag.getCompound(id);
                var dp = new DayProgress(t.getLong("day"));
                for (String k : t.getCompound("casts").getAllKeys()) dp.elementCasts.put(k, t.getCompound("casts").getInt(k));
                for (String k : t.getCompound("bosses").getAllKeys()) dp.bossSchoolKills.put(k, t.getCompound("bosses").getInt(k));
                dp.masteryLevelUps = t.getInt("mastery");
                byPlayer.put(UUID.fromString(id), dp);
            }
        }

        public void recordElementCast(UUID player, long day, String element) {
            if (player == null || element == null || element.isBlank()) return;
            String key = element.toLowerCase(Locale.ROOT);
            DayProgress dp = state(player, day);
            dp.elementCasts.merge(key, 1, Integer::sum);
            if (!ANY.equals(key)) dp.elementCasts.merge(ANY, 1, Integer::sum);
        }

        public void recordBossSchool(UUID player, long day, String schoolId) {
            if (player == null || schoolId == null || schoolId.isBlank()) return;
            DayProgress dp = state(player, day);
            dp.bossSchoolKills.merge(schoolId, 1, Integer::sum);
            if (!ANY.equals(schoolId)) dp.bossSchoolKills.merge(ANY, 1, Integer::sum);
        }

        public void recordMastery(UUID player, long day, int level) {
            if (player == null || level <= 0) return;
            DayProgress dp = state(player, day);
            dp.masteryLevelUps++;
        }

        public int current(UUID player, long day, MagicJob job) {
            if (player == null || job == null) return 0;
            DayProgress dp = state(player, day);
            return switch (job.type()) {
                case CAST_ELEMENT -> dp.elementCasts.getOrDefault(job.target().toLowerCase(Locale.ROOT), 0);
                case BEAT_BOSS_SCHOOL -> dp.bossSchoolKills.getOrDefault(job.target(), 0);
                case MASTERY_STARS -> dp.masteryLevelUps;
            };
        }

        public boolean complete(UUID player, long day, MagicJob job) {
            return current(player, day, job) >= job.goal();
        }
    }

    /** The saved progress, marked to be saved again: a restart in the middle of the day loses nothing. */
    private static Progress counting(ServerPlayer player) {
        var data = GuildData.get(player.server);
        data.setDirty();
        return data.jobs();
    }

    /** Deterministic daily rotation: one magic job of each task type. */
    public static List<MagicJob> jobsFor(long day) {
        Random rng = new Random(day * 104729L + 31L);
        int casts = 20 + 5 * rng.nextInt(3); // 20, 25 or 30 spells
        return List.of(
                new MagicJob(0, TaskType.CAST_ELEMENT, ANY, casts, 4, 40L),
                new MagicJob(1, TaskType.BEAT_BOSS_SCHOOL, ANY, 1, 6, 80L),
                new MagicJob(2, TaskType.MASTERY_STARS, ANY, 1, 5, 60L)
        );
    }

    /** Completion key slot encoded cleanly inside GuildData's existing day:index format (index >= 100). */
    public static int completionSlot(MagicJob job) {
        return 100 + job.index();
    }

    public static void onSpellCast(ServerPlayer player, String element) {
        if (player == null || element == null || element.isBlank() || player.server == null) return;
        counting(player).recordElementCast(player.getUUID(), Requests.today(player), element);
    }

    public static void onQuestBossDefeated(ServerPlayer player, String schoolId) {
        if (player == null || schoolId == null || schoolId.isBlank() || player.server == null) return;
        counting(player).recordBossSchool(player.getUUID(), Requests.today(player), schoolId);
    }

    public static void onMasteryLevel(ServerPlayer player, int level) {
        if (player == null || player.server == null) return;
        counting(player).recordMastery(player.getUUID(), Requests.today(player), level);
    }

    /** How far the player is with one of today's magic jobs. */
    public static int progress(ServerPlayer player, long day, MagicJob job) {
        return GuildData.get(player.server).jobs().current(player.getUUID(), day, job);
    }

    public static void showOffers(ServerPlayer player, GuildData data, long day) {
        for (MagicJob job : jobsFor(day)) {
            int cur = Math.min(job.goal(), progress(player, day, job));
            MutableComponent line = Component.literal(" • [Magic] ").withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(job.description() + " (" + cur + "/" + job.goal() + ") — "
                            + com.arcaneguilds.land.Jewels.amount(job.jewel()) + " + " + job.guildXp() + " Guild XP").withStyle(ChatFormatting.WHITE))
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
        int cur = progress(player, day, job);
        if (cur < job.goal()) {
            return Component.literal("Progress: " + cur + "/" + job.goal() + " — " + job.description());
        }
        data.markCompleted(player.getUUID(), day, completionSlot(job));
        data.addFame(guild, 1);
        GuildLevels.earn(player.server, guild, job.guildXp());
        int playerXp = Progression.awardGuildJob(player);
        MagicData magic = Requests.rewardMage(player, job.jewel(), Requests.MANA_REWARD);
        player.sendSystemMessage(Component.literal("Magic job complete! +" + job.guildXp() + " Guild XP for "
                + guild.name + ", +" + playerXp + " XP, " + com.arcaneguilds.land.Jewels.amount(job.jewel()) + " (Mana "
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
        if (progress(player, day, job) < job.goal()) return false;
        data.markCompleted(player.getUUID(), day, completionSlot(job));
        data.addFame(guild, 1);
        GuildLevels.earn(player.server, guild, job.guildXp());
        Progression.awardGuildJob(player);
        Requests.rewardMage(player, job.jewel(), Requests.MANA_REWARD);
        return true;
    }
}
