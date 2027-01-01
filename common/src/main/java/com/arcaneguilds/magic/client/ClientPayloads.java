package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Stat;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

public final class ClientPayloads {
    record TrackedRank(boolean chosen, int level, MageRank rank, int prestige, long popUntil, boolean lost,
                       String school, boolean hideExceed) {
        TrackedRank(boolean chosen, int level, MageRank rank, int prestige, long popUntil) {
            this(chosen, level, rank, prestige, popUntil, false, "", false);
        }

        TrackedRank(boolean chosen, int level, MageRank rank, int prestige, long popUntil, boolean lost, String school) {
            this(chosen, level, rank, prestige, popUntil, lost, school, false);
        }
    }
    record DummyDps(int entityId, double dps, float lastHit, long expiresAt) {}

    static CompoundTag state = new CompoundTag();

    /** Whether this Arsenal item is on the player's shelf. */
    public static boolean ownsItem(String entryId) {
        return state.getCompound("arsenal").getList("entries", net.minecraft.nbt.Tag.TAG_STRING)
                .contains(net.minecraft.nbt.StringTag.valueOf(entryId));
    }

    /** Step 4.11: 1 when this quest giver offers you a quest, 2 when it waits for you, else 0. */
    public static int questMark(String person) {
        return person == null ? 0 : state.getCompound("quest_marks").getInt(person);
    }

    /** Part 1/2B: 1 when a live story battle warp stands here, 2 when a boss/miniboss rematch is unlocked, else 0. */
    public static int storyWarpMode(String placeId) {
        return placeId == null ? 0 : state.getCompound("story_warps").getInt(placeId);
    }
    static boolean hintsVisible() {
        return !state.getBoolean("quest_hidden");
    }

    static boolean arrowsVisible() {
        return hintsVisible() && !state.getBoolean("quest_arrow_hidden");
    }

    static long syncedAt;
    static boolean open;
    private static long sequence;
    private static final Map<Integer, TrackedRank> RANKS = new HashMap<>();
    private static DummyDps dummyDps;
    private static long ownRankPopUntil;
    private static MageRank ownRankPopRank = MageRank.D;

    public static void intent(String action, String school) {
        dev.architectury.networking.NetworkManager.sendToServer(
                new ModNetwork.Intent(action, school, state.getInt("revision"), ++sequence));
    }

    public static void sync(CompoundTag t) {
        var mc = Minecraft.getInstance();
        state = t;
        WardrobeClient.receiveState(t);
        ExceedClient.receiveState(t);
        syncedAt = mc.level == null ? 0 : mc.level.getGameTime();
        if (mc.player != null) LedgerEffects.reconcileLocalForm(mc.player.getId(), t.getString("in_form"));
        if (t.getBoolean("open")) open = true;
        if (mc.screen instanceof MagicChoiceScreen screen)
            screen.ack(t.getBoolean("enrollment_reply"));
    }

    /** Step 3.2 (3.1 rec 4): while the local Slayer is Full, the HUD shows a countdown icon. */
    static long fullUntil;
    static String fullElement = "";

    public static void effect(CompoundTag t) {
        String phase = t.getString("phase");
        if (phase.equals("hits")) {
            // Step 3.14 follow-up: several hits from one caster in one tick arrive as one packet.
            var list = t.getList("hits", net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) effect(list.getCompound(i));
            return;
        }
        if (phase.equals(com.arcaneguilds.crate.Crates.PAGE)) {
            com.arcaneguilds.crate.client.CrateScreen.receive(t);
            return;
        }
        if (phase.equals(com.arcaneguilds.crate.Crates.OPENING)) {
            CrateFx.receive(t);
            return;
        }
        if (phase.equals(com.arcaneguilds.gem.Gems.PAGE)) {
            com.arcaneguilds.gem.client.GemShopScreen.receive(t);
            return;
        }
        if (phase.equals(com.arcaneguilds.pet.Pets.TRICK)) {
            PetFx.trick(t.getInt("owner"));
            return;
        }
        if (phase.equals(com.arcaneguilds.relic.Relics.SHOWING)) {
            RelicFx.receive(t);
            return;
        }
        if (phase.equals(com.arcaneguilds.magic.cosmetic.Entrances.PHASE)) {
            EntranceFx.receive(t);
            return;
        }
        if (phase.equals(com.arcaneguilds.curse.Curses.WORN)) {
            CurseFx.receive(t);
            return;
        }
        if (phase.equals(com.arcaneguilds.relic.Relics.PAGE)) {
            com.arcaneguilds.relic.client.RelicScreen.open(t);
            return;
        }
        if (phase.equals(com.arcaneguilds.pet.MysteryEggs.HATCHING)) {
            PetFx.hatch(t.getInt("owner"));
            return;
        }
        if (phase.equals("mana")) {
            state.putFloat("mana", t.getFloat("mana"));
            state.putFloat("max", t.getFloat("max"));
            return;
        }
        if (phase.equals("unison")) {
            UnisonFx.receive(t);
            return;
        }
        if (phase.equals("rank_sync")) {
            receiveRankSync(t);
            return;
        }
        if (phase.equals("guide_goals")) {
            GuideTab.receive(t);
            return;
        }
        if (phase.equals("guide_open")) {
            GuideTab.open();
            return;
        }
        if (phase.equals("bright_atlas")) {
            com.arcaneguilds.quest.client.AtlasScreen.receive(t);
            return;
        }
        if (phase.equals("quest_book")) {
            QuestBook.receive(t);
            return;
        }
        if (phase.equals("staff_panel")) {
            StaffScreen.receive(t);
            return;
        }
        if (phase.equals("boss_fight") || phase.equals("boss_star") || phase.equals("boss_spark") || phase.equals("boss_cannon")) {
            BossFightFx.receive(t);
            return;
        }
        if (phase.equals("rematch_window")) {
            com.arcaneguilds.quest.client.RematchScreen.open(t);
            return;
        }
        if (phase.equals(com.arcaneguilds.quest.SkyLabyrinth.PHASE)) {
            com.arcaneguilds.quest.client.SkyLabyrinthScreen.open(t);
            return;
        }
        if (phase.equals(com.arcaneguilds.quest.Pandemonium.PHASE)) {
            com.arcaneguilds.quest.client.PandemoniumScreen.open(t);
            return;
        }
        if (phase.equals(com.arcaneguilds.quest.GuildBoard.PHASE)) {
            com.arcaneguilds.quest.client.GuildBoardScreen.receive(t);
            return;
        }
        if (phase.equals(com.arcaneguilds.law.LawPage.PHASE)) {
            com.arcaneguilds.law.client.ReputationScreen.receive(t);
            return;
        }
        if (phase.equals("spirit_companion")) {                    // step 4.8b
            var mc = Minecraft.getInstance();
            CompanionFx.receive(t, mc.level == null ? 0 : mc.level.getGameTime());
            return;
        }
        if (phase.equals("second_origin")) {
            var mc = Minecraft.getInstance();
            SecondOriginFx.receive(t, mc.level == null ? 0 : mc.level.getGameTime());
            return;
        }
        if (phase.equals("mana_charge")) {
            var mc = Minecraft.getInstance();
            ManaChargeFx.receive(t.getInt("owner"), t.getBoolean("on"), mc.level == null ? 0 : mc.level.getGameTime());
            return;
        }
        if (phase.equals("travel")) {
            LedgerEffects.travel(t.getInt("owner"), t.getString("kind"));
            return;
        }
        if (phase.equals("requip_swap")) {
            RequipFx.receive(t);
            return;
        }
        if (phase.equals("travel_tap")) {
            // Step 2.19: Teleport: Blink and Lightning Travel draw their own look from where to where.
            TravelFx.tap(t.getString("kind"),
                    new net.minecraft.world.phys.Vec3(t.getDouble("fx"), t.getDouble("fy"), t.getDouble("fz")),
                    new net.minecraft.world.phys.Vec3(t.getDouble("tx"), t.getDouble("ty"), t.getDouble("tz")), 0,
                    t.getInt("owner"));
            if (t.getString("kind").startsWith("exceed_")) ExceedClient.tapped(t.getInt("owner"),
                    new net.minecraft.world.phys.Vec3(t.getDouble("fx"), t.getDouble("fy"), t.getDouble("fz")),
                    new net.minecraft.world.phys.Vec3(t.getDouble("tx"), t.getDouble("ty"), t.getDouble("tz")));
            return;
        }
        if (phase.equals("slayer_meal")) {
            var mc = Minecraft.getInstance();
            var who = mc.level == null ? null : mc.level.getEntity(t.getInt("owner"));
            if (who != null)
                CastFx.rankFlash(who.getId(), who.position().add(0, who.getBbHeight() * 0.8, 0),
                        PlayerMenuScreen.elementColour(t.getString("element")), "✦");
            return;
        }
        if (phase.equals(com.arcaneguilds.world.edolas.arms.Arms.FX_PHASE)) {
            ArmsFx.receive(t);  // E3.3
            return;
        }
        if (phase.equals(com.arcaneguilds.world.edolas.rift.AnimaRift.FX_PHASE)) {
            com.arcaneguilds.world.edolas.client.RiftSky.receive(t);  // E4.3
            return;
        }
        if (phase.equals(com.arcaneguilds.world.edolas.journey.Journey.FX_PHASE)) {
            JourneyHud.receive(t);  // E3.8
            return;
        }
        if (phase.equals("powerup_eaten")) {
            EatFx.start(t.getInt("owner"), t.getString("element"),
                    new net.minecraft.world.phys.Vec3(t.getDouble("ax"), t.getDouble("ay"), t.getDouble("az")));
            return;
        }
        if (phase.equals("teacher_leave")) {
            TeacherFx.leave(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getString("element"), t.getString("kind"));
            return;
        }
        if (phase.equals("slayer_full")) {
            fullUntil = t.getLong("until");
            fullElement = t.getString("element");
            return;
        }
        if (phase.equals("dummy_dps")) {
            receiveDummyDps(t);
            return;
        }
        if (phase.equals("new_best")) {
            receiveNewBest(t);
            return;
        }
        if (phase.equals("banner")) {
            // Step 2.7: a move reached a mastery star, grew into a new move, or a scroll was read; step 3.11: chain callout.
            var mc = Minecraft.getInstance();
            if (mc.level != null && mc.player != null && mc.player.getId() == t.getInt("owner")) {
                long now = mc.level.getGameTime();
                markNewBest(now + NEW_BEST_TICKS, t.getString("text"));
                if (t.getBoolean("chain")) {
                    markChainCallout(now + com.arcaneguilds.magic.ChainTracker.CALLOUT_TICKS, t.getString("text"));
                    // Part 5: a stronger third-hit effect: a heavy impact (ring, debris, pause, shake) on the target.
                    var chainMove = com.arcaneguilds.magic.MagicKits.def(t.getString("move"));
                    if (chainMove != null && t.contains("x"))
                        ImpactFx.hit(chainMove, new net.minecraft.world.phys.Vec3(t.getDouble("x"), t.getDouble("y"),
                                t.getDouble("z")), true, 0, 24f);
                }
                CastFx.rankFlash(mc.player.getId(), mc.player.position(), NEW_BEST_GOLD, "★");
            }
            return;
        }
        if (phase.equals("reaction")) {
            ReactionFx.start(t.getString("reaction"), t.getString("first"), t.getString("second"),
                    new net.minecraft.world.phys.Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")));
            return;
        }
        LedgerEffects.receive(t);
    }

    private static void receiveRankSync(CompoundTag t) {
        GearLook.receive(t);
        com.arcaneguilds.law.client.LawClient.receive(t);
        WardrobeClient.receiveRank(t.getInt("owner"), t);
        ExceedClient.receive(t.getInt("owner"), t);
        PetFx.receive(t.getInt("owner"), t.getCompound("pet"));
        WayfarerFx.receive(t.getInt("owner"), t.getBoolean("wayfarer"));
        var mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        int id = t.getInt("owner");
        boolean chosen = t.getBoolean("chosen");
        if (!chosen) {
            RANKS.remove(id);
            return;
        }
        int lv = Math.max(1, t.getInt("level"));
        MageRank[] vals = MageRank.values();
        int ord = Math.clamp(t.getInt("rank"), 0, vals.length - 1);
        MageRank rank = vals[ord];
        int prestige = Math.max(0, t.getInt("prestige"));
        boolean pop = t.getBoolean("pop");
        long popUntil = pop ? now + 100L : 0L;
        TrackedRank prev = RANKS.get(id);
        if (!pop && prev != null && prev.popUntil > now) popUntil = prev.popUntil;
        RANKS.put(id, new TrackedRank(true, lv, rank, prestige, popUntil, t.getBoolean("lost"),
                t.getString("school"), t.getBoolean("hide_exceed")));
        if (pop && mc.player != null && mc.player.getId() == id) markOwnRankPop(now + 100L, rank);
    }

    /** Step 2.5: a personal best beaten (only ever sent to its owner). Gold banner + gold seal flash. */
    private static void receiveNewBest(CompoundTag t) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.player.getId() != t.getInt("owner")) return;
        float value = t.getFloat("value");
        markNewBest(mc.level.getGameTime() + NEW_BEST_TICKS,
                "NEW BEST · " + t.getString("label") + " " + ("BIGGEST_HIT".equals(t.getString("kind"))
                        ? com.arcaneguilds.magic.Power.shown(value)
                        : com.arcaneguilds.magic.progress.PersonalBests.format(value)));
        // Keep an open menu current without waiting for the next state sync.
        String key = switch (t.getString("kind")) {
            case "BIGGEST_HIT" -> "biggest_hit";
            case "STRONGEST_STRUGGLE" -> "strongest_struggle";
            case "CLASHES_MINUTE" -> "most_clashes_minute";
            default -> "";
        };
        if (!key.isEmpty()) {
            CompoundTag r = state.getCompound("records");
            if (key.equals("most_clashes_minute")) r.putInt(key, Math.round(value));
            else r.putFloat(key, value);
            state.put("records", r);
        }
        CastFx.rankFlash(mc.player.getId(), mc.player.position(), NEW_BEST_GOLD, "★");
    }

    static final int NEW_BEST_GOLD = 0xffd24a;
    static final long NEW_BEST_TICKS = 70L;
    private static long newBestUntil;
    private static String newBestText = "";
    private static long chainCalloutUntil;
    private static String chainCalloutText = "";

    static void markChainCallout(long until, String text) {
        chainCalloutUntil = until;
        chainCalloutText = text == null ? "" : text;
    }

    static long chainCalloutUntil() {
        return chainCalloutUntil;
    }

    static String chainCalloutText() {
        return chainCalloutText;
    }

    static void markNewBest(long until, String text) {
        newBestUntil = until;
        newBestText = text;
    }

    static long newBestUntil() {
        return newBestUntil;
    }

    static String newBestText() {
        return newBestText;
    }

    private static void receiveDummyDps(CompoundTag t) {
        var mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        dummyDps = new DummyDps(t.getInt("owner"), t.getDouble("dps"), t.getFloat("last_hit"), now + 120L);
        bestDummyDps = Math.max(bestDummyDps, dummyDps.dps());
    }

    static void markOwnRankPop(long until, MageRank rank) {
        ownRankPopUntil = until;
        ownRankPopRank = rank;
    }

    static long ownRankPopUntil() {
        return ownRankPopUntil;
    }

    static MageRank ownRankPopRank() {
        return ownRankPopRank;
    }

    static TrackedRank trackedRank(int entityId) {
        return RANKS.get(entityId);
    }

    /** Step 2.14 (Evan's pick 2): the best 5-second DPS on the practice dummy this practice session. */
    private static double bestDummyDps;

    static double bestDummyDps() {
        return bestDummyDps;
    }

    static void resetBestDummyDps() {
        bestDummyDps = 0;
    }

    static DummyDps dummyDps(long now) {
        return dummyDps != null && now <= dummyDps.expiresAt ? dummyDps : null;
    }

    /** Step 2.13 bench: a dummy readout for the try-out HUD shot (entity id -1: no world callout). */
    static void setBenchDummyDps(double dps, float lastHit, long until) {
        dummyDps = until <= 0 ? null : new DummyDps(-1, dps, lastHit, until);
        bestDummyDps = until <= 0 ? 0 : dps * 1.4;
    }

    static void setBenchRank(int entityId, int level, MageRank rank, int prestige, long popUntil) {
        if (rank == null) RANKS.remove(entityId);
        else RANKS.put(entityId, new TrackedRank(true, level, rank, prestige, popUntil));
    }

    /** Bench: a stand-in with a school, prestige and Lost flag, so the prestige motes draw on it. */
    static void setBenchPrestige(int entityId, String school, int prestige, boolean lost) {
        RANKS.put(entityId, new TrackedRank(true, 90, MageRank.S, prestige, 0, lost, school));
    }

    static java.util.Map<Integer, TrackedRank> ranks() {
        return RANKS;
    }

    static void clearBenchRanks() {
        RANKS.clear();
        com.arcaneguilds.law.client.LawClient.clear();
        dummyDps = null;
        ownRankPopUntil = 0;
        newBestUntil = 0;
        chainCalloutUntil = 0;
        chainCalloutText = "";
    }

    public static boolean isLocalPlayer(Player player) {
        return player != null && Minecraft.getInstance().player == player;
    }

    public static int syncedStat(Stat stat) {
        if (stat == null || state == null) return 0;
        if (!state.contains("stats", CompoundTag.TAG_COMPOUND)) return 0;
        return Math.max(0, state.getCompound("stats").getInt(stat.id));
    }

    /** Health as players read it: past Minecraft's own cap each point stands for more ({@code Stats.healthScale}). */
    public static double shownHealth(double raw) {
        return raw * (state != null && state.contains("health_scale") ? Math.max(1, state.getDouble("health_scale")) : 1);
    }

    public static void catalog(CompoundTag t) {
        UnisonRecords.sync(t);
        com.arcaneguilds.magic.MagicKits.setClientCatalog(com.arcaneguilds.magic.kit.KitCatalogNbt.read(t));
        com.arcaneguilds.magic.MagicKits.setClientPower(com.arcaneguilds.magic.kit.KitCatalogNbt.readPower(t));
        com.arcaneguilds.magic.MagicKits.setClientProgression(com.arcaneguilds.magic.kit.KitCatalogNbt.readProgression(t));
        com.arcaneguilds.magic.MagicKits.setClientStats(com.arcaneguilds.magic.kit.KitCatalogNbt.readStats(t));
    }

    static void clear() {
        state = new CompoundTag();
        open = false;
        sequence = 0;
        clearBenchRanks();
        LedgerEffects.clear();
        UnisonFx.clear();
        UnisonRecords.clear();
        com.arcaneguilds.magic.MagicKits.setClientCatalog(null);
        com.arcaneguilds.magic.MagicKits.setClientPower(null);
        com.arcaneguilds.magic.MagicKits.setClientProgression(null);
        com.arcaneguilds.magic.MagicKits.setClientStats(null);
    }
}
