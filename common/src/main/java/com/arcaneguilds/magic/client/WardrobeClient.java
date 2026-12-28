package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.cosmetic.Wardrobe;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Client cache of Wardrobe unlocks (self) and equipped looks (self + nearby mages via rank_sync). */
public final class WardrobeClient {
    private WardrobeClient() {}

    private static final Map<Integer, Wardrobe.Look> LOOKS = new HashMap<>();
    private static final Map<Integer, Wardrobe.Look> BENCH_LOOKS = new HashMap<>();
    private static final Set<String> UNLOCKED = new LinkedHashSet<>();
    private static Wardrobe.Look localLook = Wardrobe.Look.UNKNOWN;
    private static Wardrobe.Look benchOverride;
    private static Wardrobe.Look picks = Wardrobe.Look.DEFAULT;
    private static int hidden;
    private static boolean armourShowing, leader, markBlocked;
    private static String guild = "";
    private static CompoundTag told = new CompoundTag();

    public static void receiveState(CompoundTag state) {
        if (state == null || !state.contains("wardrobe", Tag.TAG_COMPOUND)) return;
        CompoundTag wt = state.getCompound("wardrobe");
        told = wt;
        UNLOCKED.clear();
        for (Wardrobe.Entry e : Wardrobe.all()) {
            if (e.defaultUnlocked()) UNLOCKED.add(e.id());
        }
        var list = wt.getList("unlocked", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            UNLOCKED.add(list.getString(i));
        }
        picks = Wardrobe.Look.fromTag(wt.getCompound("picks"));
        hidden = wt.getInt("hidden");
        armourShowing = wt.getBoolean("armour_showing");
        guild = wt.getString("guild");
        leader = wt.getBoolean("leader");
        markBlocked = wt.getBoolean("mark_blocked");
        if (wt.contains("equipped", Tag.TAG_COMPOUND)) {
            localLook = Wardrobe.Look.fromTag(wt.getCompound("equipped"));
            var mc = Minecraft.getInstance();
            if (mc.player != null) LOOKS.put(mc.player.getId(), localLook);
        }
    }

    public static void receiveRank(int ownerId, CompoundTag rankTag) {
        if (rankTag == null || !rankTag.contains("wardrobe", Tag.TAG_COMPOUND)) return;
        Wardrobe.Look look = Wardrobe.Look.fromTag(rankTag.getCompound("wardrobe"));
        LOOKS.put(ownerId, look);
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == ownerId) {
            localLook = look;
        }
    }

    public static Wardrobe.Look look(int entityId) {
        Wardrobe.Look perEntity = BENCH_LOOKS.get(entityId);
        if (perEntity != null) return perEntity;
        if (benchOverride != null) return benchOverride;
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == entityId) return localLook;
        return LOOKS.getOrDefault(entityId, Wardrobe.Look.UNKNOWN);
    }

    public static Wardrobe.Look localLook() {
        return benchOverride != null ? benchOverride : localLook;
    }

    /** Runs {@code draw} with entity {@code id} wearing {@code look}. */
    static void previewing(int id, Wardrobe.Look look, Runnable draw) {
        Wardrobe.Look before = BENCH_LOOKS.put(id, look);
        try {
            draw.run();
        } finally {
            if (before == null) BENCH_LOOKS.remove(id);
            else BENCH_LOOKS.put(id, before);
        }
    }

    /** What the player picked, hidden parts too. */
    static Wardrobe.Look picks() {
        return benchOverride != null ? benchOverride : picks;
    }

    static boolean hides(Wardrobe.Part part) {
        return (hidden & part.bit()) != 0;
    }

    static boolean allHidden() {
        return hidden == Wardrobe.ALL_HIDDEN;
    }

    static boolean armourShowing() {
        return armourShowing;
    }

    /** The player's guild, or "". */
    static String guild() {
        return guild;
    }

    /** How far the player is with the feat that earns this spell style. */
    static int progress(com.arcaneguilds.magic.cosmetic.SpellStyles.Style style) {
        return com.arcaneguilds.magic.cosmetic.SpellStyles.progress(told, style);
    }

    static int grown(com.arcaneguilds.magic.cosmetic.GrowingLooks.Kind kind) {
        return com.arcaneguilds.magic.cosmetic.GrowingLooks.progress(told, kind);
    }

    /** The picture of a look: a growing one is shown as it is now. */
    static String icon(com.arcaneguilds.magic.cosmetic.Wardrobe.Entry e) {
        return "textures/gui/wardrobe/" + com.arcaneguilds.magic.cosmetic.GrowingLooks.shown(told, e.id()) + ".png";
    }

    static boolean leader() {
        return leader;
    }

    static boolean markBlocked() {
        return markBlocked;
    }

    public static boolean hasUnlocked(String id) {
        if (benchOverride != null) return true;
        return UNLOCKED.contains(id);
    }

    public static void setBenchOverride(Wardrobe.Look look) {
        benchOverride = look;
    }

    public static void setBenchLook(int entityId, Wardrobe.Look look) {
        BENCH_LOOKS.put(entityId, look);
    }

    public static void clearBenchLooks() {
        BENCH_LOOKS.clear();
    }

    public static void equip(String id) {
        ClientPayloads.intent("wardrobe_equip", id);
    }

    public static int auraTint(int ownerEntityId, int schoolPrimary) {
        return Wardrobe.resolveAuraColour(schoolPrimary, look(ownerEntityId).auraColour()) & 0xFFFFFF;
    }

    public static int auraOverride(int ownerEntityId, int schoolPrimary) {
        String id = look(ownerEntityId).auraColour();
        if (id == null || id.isBlank() || "aura_default".equals(id)) return -1;
        return Wardrobe.resolveAuraColour(schoolPrimary, id) & 0xFFFFFF;
    }

    public static int spellTint(int ownerEntityId, int baseRgb) {
        return Wardrobe.blendSpellTint(baseRgb, look(ownerEntityId).spellTint()) & 0xFFFFFF;
    }

    public static int spellParticleOverride(int ownerEntityId, int baseRgb) {
        String id = look(ownerEntityId).spellTint();
        if (id == null || id.isBlank() || "tint_natural".equals(id)) return -1;
        return Wardrobe.blendSpellTint(baseRgb, id) & 0xFFFFFF;
    }
}
