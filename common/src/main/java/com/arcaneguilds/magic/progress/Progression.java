package com.arcaneguilds.magic.progress;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.PracticeArena;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server-authoritative XP awards, rate limits, level-ups, rank transitions (D–S), and op
 * testing helpers for Step 2.3.
 */
public final class Progression {
    private Progression() {}

    /** Pure Java rate-limit state so limits and daily caps are unit-tested without Minecraft. */
    public static final class Tracker {
        private final Map<String, Set<UUID>> castMobHits = new HashMap<>();
        private final Map<String, Set<String>> dailyBossKills = new HashMap<>();
        private final Map<String, Long> pvpLastHit = new HashMap<>();
        private final Map<UUID, Deque<Long>> clashWins = new HashMap<>();
        private final Map<UUID, long[]> dummyDaily = new HashMap<>();

        public void clear() {
            castMobHits.clear();
            dailyBossKills.clear();
            pvpLastHit.clear();
            clashWins.clear();
            dummyDaily.clear();
        }

        public boolean recordMobHit(UUID player, long castStamp, UUID target, int maxTargets) {
            String key = player + ":" + castStamp;
            if (castMobHits.size() > 512) castMobHits.clear();
            Set<UUID> hit = castMobHits.computeIfAbsent(key, k -> new HashSet<>());
            if (hit.size() >= maxTargets) return false;
            return hit.add(target);
        }

        public boolean recordBossKill(UUID player, long day, String bossTypeId) {
            String key = player + ":" + day;
            if (dailyBossKills.size() > 512) dailyBossKills.clear();
            return dailyBossKills.computeIfAbsent(key, k -> new HashSet<>()).add(bossTypeId);
        }

        public boolean recordPvpHit(UUID attacker, UUID target, long now, int cooldownTicks) {
            String key = attacker + ":" + target;
            if (pvpLastHit.size() > 512) pvpLastHit.clear();
            Long prev = pvpLastHit.get(key);
            if (prev != null && now - prev < cooldownTicks) return false;
            pvpLastHit.put(key, now);
            return true;
        }

        public boolean recordClashWin(UUID winner, long now, int maxPerWindow, int windowTicks) {
            if (maxPerWindow <= 0) return false;
            Deque<Long> q = clashWins.computeIfAbsent(winner, k -> new ArrayDeque<>());
            while (!q.isEmpty() && now - q.peekFirst() >= windowTicks) q.pollFirst();
            if (q.size() >= maxPerWindow) return false;
            q.addLast(now);
            return true;
        }

        public int consumeDummyXp(UUID player, long day, int requested, int dailyCap) {
            if (requested <= 0 || dailyCap <= 0) return 0;
            long[] state = dummyDaily.computeIfAbsent(player, k -> new long[] {day, 0L});
            if (state[0] != day) {
                state[0] = day;
                state[1] = 0L;
            }
            long room = Math.max(0L, dailyCap - state[1]);
            int grant = (int) Math.min(requested, room);
            state[1] += grant;
            return grant;
        }
    }

    private static final Tracker TRACKER = new Tracker();
    private static volatile Component lastRankBroadcast;

    public static void reset() {
        TRACKER.clear();
        lastRankBroadcast = null;
    }

    public static Component lastRankBroadcast() {
        return lastRankBroadcast;
    }

    public static ProgressionConfig config() {
        return MagicKits.progression();
    }

    /** Cast hit against a living entity (mob, dummy, or enemy player). */
    public static void awardSpellHit(ServerPlayer attacker, long castStamp, LivingEntity target) {
        if (attacker == null || target == null || !attacker.isAlive()) return;
        MagicData d = PlayerStore.INSTANCE.magic(attacker);
        if (!d.hasChosen()) return;
        com.arcaneguilds.quest.Quests.onSpellHit(attacker);
        ProgressionConfig cfg = config();
        long now = attacker.server.overworld().getGameTime();
        if (PracticeArena.isDummy(target)) {
            int xp = TRACKER.consumeDummyXp(attacker.getUUID(), now / 24000L, cfg.dummyHitXp(), cfg.dummyDailyCap());
            if (xp > 0) addXp(attacker, xp);
            return;
        }
        if (target instanceof ServerPlayer victim) {
            // Step B5: hitting someone far weaker teaches nothing, unless a fair duel has evened the two out.
            if (victim != attacker
                    && (com.arcaneguilds.land.Duels.fairTerms(attacker, victim) != null
                            || !com.arcaneguilds.magic.FairDuel.farAbove(attacker, victim))
                    && TRACKER.recordPvpHit(attacker.getUUID(), victim.getUUID(), now, cfg.pvpHitCooldownTicks())) {
                addXp(attacker, cfg.pvpHitXp());
            }
            return;
        }
        if (target instanceof Mob) {
            if (TRACKER.recordMobHit(attacker.getUUID(), castStamp, target.getUUID(), cfg.mobHitMaxTargets())) {
                double mult = 1.0;
                if (!target.getType().is(Power.BOSSES)) {
                    String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
                    mult = AntiFarm.recordHit(attacker.getUUID(), now / 24000L, typeId);
                }
                addXp(attacker, AntiFarm.scaleXp(cfg.mobHitXp(), mult));
            }
        }
    }

    /** Kill award when a mage's magic kills a mob (including bosses with daily per-type limit). */
    public static void awardMobKill(ServerPlayer killer, LivingEntity victim) {
        if (killer == null || !(victim instanceof Mob) || PracticeArena.isDummy(victim)) return;
        MagicData d = PlayerStore.INSTANCE.magic(killer);
        if (!d.hasChosen()) return;
        SpellStyles.did(killer, SpellStyles.Feat.FINISHED);
        if (killer.serverLevel().isNight()) SpellStyles.did(killer, SpellStyles.Feat.NIGHT);
        ProgressionConfig cfg = config();
        if (victim.getType().is(Power.BOSSES)) {
            PersonalBests.onBossKill(killer);
            com.arcaneguilds.magic.cosmetic.Wardrobe.onBossKill(killer,
                    PlayerStore.INSTANCE.magic(killer).records().bossesDefeated());
            long day = killer.server.overworld().getGameTime() / 24000L;
            String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
            if (TRACKER.recordBossKill(killer.getUUID(), day, typeId)) addXp(killer, cfg.bossKillXp());
            return;
        }
        long day = killer.server.overworld().getGameTime() / 24000L;
        String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        double mult = AntiFarm.recordKill(killer.getUUID(), day, typeId);
        addXp(killer, AntiFarm.scaleXp(XpCurve.mobKillXp(victim.getMaxHealth(), cfg), mult));
    }

    public static void awardClashWin(ServerPlayer winner) {
        if (winner == null || !winner.isAlive()) return;
        MagicData d = PlayerStore.INSTANCE.magic(winner);
        if (!d.hasChosen()) return;
        ProgressionConfig cfg = config();
        long now = winner.server.overworld().getGameTime();
        if (TRACKER.recordClashWin(winner.getUUID(), now, cfg.clashWinMaxPerMin(), cfg.clashWinWindowTicks())) {
            addXp(winner, cfg.clashWinXp());
        }
    }

    public static void awardBreakFree(ServerPlayer player) {
        if (player == null || !player.isAlive()) return;
        MagicData d = PlayerStore.INSTANCE.magic(player);
        if (!d.hasChosen()) return;
        addXp(player, config().breakFreeXp());
    }

    /** Guild job completion hook for Brad's guild-job system. */
    public static int awardGuildJob(ServerPlayer player) {
        if (player == null) return 0;
        MagicData d = PlayerStore.INSTANCE.magic(player);
        if (!d.hasChosen()) return 0;
        return addXp(player, config().guildJobXp());
    }

    /** Adds XP respecting the level-100 cap; returns XP actually granted. */
    /** Multiplies XP a player earns (1 = none): the Spirit World's feast sets it (step S1.5). */
    public static java.util.function.ToDoubleFunction<ServerPlayer> xpBoost = p -> 1.0;

    public static int addXp(ServerPlayer player, long amount) {
        if (player == null || amount <= 0) return 0;
        if (com.arcaneguilds.magic.EvenLevel.bank(player, amount)) return (int) Math.min(Integer.MAX_VALUE, amount);
        double boost = xpBoost.applyAsDouble(player);
        if (boost != 1.0) amount = Math.round(amount * boost);
        ProgressionConfig cfg = config();
        MagicData d = PlayerStore.INSTANCE.magic(player);
        int oldLevel = d.level();
        if (oldLevel >= cfg.maxLevel()) return 0;
        long maxXp = XpCurve.xpForLevel(cfg.maxLevel(), d.prestige(), cfg);
        long oldXp = Math.min(d.xp(), maxXp);
        long nextXp = Math.min(maxXp, oldXp + amount);
        long granted = Math.max(0L, nextXp - oldXp);
        if (granted <= 0) return 0;
        int nextLevel = XpCurve.levelForXp(nextXp, d.prestige(), cfg);
        applyProgress(player, d, nextLevel, nextXp, d.prestige());
        return (int) Math.min(Integer.MAX_VALUE, granted);
    }

    /** Op / test helper: sets exact level (1..100) and snaps cumulative XP to that level. */
    public static void setLevel(ServerPlayer player, int level) {
        if (player == null) return;
        ProgressionConfig cfg = config();
        MagicData d = PlayerStore.INSTANCE.magic(player);
        int clamped = Math.clamp(level, 1, cfg.maxLevel());
        long xp = XpCurve.xpForLevel(clamped, d.prestige(), cfg);
        if (d.prestige() < Stats.config().manualPrestige()) d.setManualStats(false, 0);
        applyProgress(player, d, clamped, xp, d.prestige());
    }

    /**
     * Evan (Dec 18): a player at level 100 prestiges from the K menu (until the Phase 4 S-Class trial quests take this
     * over). Level goes back to 1 and XP to 0 in the next prestige. From Prestige III ({@code manual_prestige}) you
     * place your own stat points: the run starts from the level 1 spread and each level-up adds points to spend.
     */
    public static boolean prestigeUp(ServerPlayer player) {
        if (player == null || com.arcaneguilds.magic.EvenLevel.lent(player)) return false;
        ProgressionConfig cfg = config();
        MagicData d = PlayerStore.INSTANCE.magic(player);
        if (!d.hasChosen() || d.level() < cfg.maxLevel() || d.prestige() >= cfg.prestigeMax()) return false;
        int next = d.prestige() + 1;
        d.setProgress(1, 0L, next);
        d.recomputeAutoStats(Stats.config());
        if (next >= Stats.config().manualPrestige()) d.setManualStats(true, 0);
        d.clampMana();
        Power.syncAttributes(player);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal("Prestige "
                + MageRank.prestigeRoman(next) + ": back to level 1, and your spells hit harder."
                + (next == Stats.config().manualPrestige() ? " You now place your own stat points, and every stat helps you hit harder or last longer." : "")), false);
        ModNetwork.sync(player);
        ModNetwork.broadcastRank(player, true);
        com.arcaneguilds.magic.SecondOrigin.prestiged(player, next);  // step 4.8: release / title card
        com.arcaneguilds.magic.cosmetic.Wardrobe.onPrestige(player, next);
        if (next == com.arcaneguilds.world.tartaros.TartarosRules.MIN_PRESTIGE) com.arcaneguilds.world.tartaros.Tartaros.opened(player);
        return true;
    }

    /** Op / test helper: sets prestige (0..5) and keeps level clamped, snapping XP threshold cleanly. */
    public static void setPrestige(ServerPlayer player, int prestige) {
        if (player == null) return;
        ProgressionConfig cfg = config();
        MagicData d = PlayerStore.INSTANCE.magic(player);
        int clampedPrestige = Math.clamp(prestige, 0, cfg.prestigeMax());
        int lv = Math.clamp(d.level(), 1, cfg.maxLevel());
        long xp = XpCurve.xpForLevel(lv, clampedPrestige, cfg);
        d.setProgress(lv, xp, clampedPrestige);
        if (clampedPrestige < Stats.config().manualPrestige()) d.setManualStats(false, 0);
        Stats.recompute(player);
        Power.syncAttributes(player);
        ModNetwork.sync(player);
        ModNetwork.broadcastRank(player, false);
        com.arcaneguilds.magic.cosmetic.Wardrobe.onPrestige(player, clampedPrestige);
    }

    /**
     * Step 2.17 (Evan's pick 1): a level-up names what it gave. A small banner ("Level 12 · +4 stat points") and one
     * chat line with each stat that grew and what it does now, e.g. "Speed +2, now run speed +8.4 %".
     */
    static void levelUpPopup(ServerPlayer player, MagicData d, int level, int gained,
                             java.util.Map<Stat, Integer> before) {
        StringBuilder line = new StringBuilder("Level ").append(level).append(": +").append(gained).append(" stat points");
        if (d.isManualStats()) {
            line.append(" to spend in your mage menu ({key:ledger})");
        } else {
            for (Stat st : Stat.values()) {
                int up = d.stat(st) - before.getOrDefault(st, 0);
                if (up <= 0) continue;
                String now = Stats.describe(st, d.stat(st), d.prestige(), d.schoolId());
                int colon = now.indexOf(": ");
                line.append(" · ").append(st.title).append(" +").append(up);
                if (colon >= 0) line.append(", now ").append(now.substring(colon + 2));
            }
        }
        // A small gold banner at the top (the new-best look), not a full-screen title (Evan: the HUD must not
        // take up the screen); the details go to chat.
        Mastery.banner(player, "Level " + level + " · +" + gained + " stat points");
        player.sendSystemMessage(com.arcaneguilds.core.KeyText.of(line.toString()).withStyle(net.minecraft.ChatFormatting.GOLD));
    }

    private static void applyProgress(ServerPlayer player, MagicData d, int nextLevel, long nextXp, int prestige) {
        int oldLevel = d.level();
        MageRank oldRank = MageRank.forLevel(oldLevel);
        MageRank newRank = MageRank.forLevel(nextLevel);
        boolean rankedUp = newRank.ordinal() > oldRank.ordinal();
        var before = new java.util.EnumMap<Stat, Integer>(Stat.class);
        for (Stat st : Stat.values()) before.put(st, d.stat(st));
        d.setProgress(nextLevel, nextXp, prestige);
        PersonalBests.onLevel(player, nextLevel);
        int gained = Stats.pointsBetween(oldLevel, nextLevel, Stats.config());
        if (d.isManualStats()) {
            // Step 2.17: more points per level at higher ranks (D 4 ... S 12).
            if (gained > 0) d.setManualStats(true, d.unspentPoints() + gained);
        } else {
            Stats.recompute(player);
        }
        if (nextLevel > oldLevel) levelUpPopup(player, d, nextLevel, gained, before);
        Power.syncAttributes(player);
        ModNetwork.sync(player);
        ModNetwork.broadcastRank(player, rankedUp);
        if (rankedUp) {
            com.arcaneguilds.magic.cosmetic.Wardrobe.onRank(player, newRank);
            Casting.rankUpFx(player, newRank);
            var msg = Component.translatable(
                    "message.arcaneguilds.rank_up", player.getGameProfile().getName(), newRank.aTitle());
            lastRankBroadcast = msg;
            if (player.server != null) {
                player.server.getPlayerList().broadcastSystemMessage(msg, false);
            } else {
                player.sendSystemMessage(msg);
            }
            if (newRank == MageRank.S)
                com.arcaneguilds.core.launch.Firsts.claim(player, "rank_s", "mage to reach rank S");
        }
    }
}
