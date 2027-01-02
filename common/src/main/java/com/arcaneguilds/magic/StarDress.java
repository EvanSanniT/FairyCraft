package com.arcaneguilds.magic;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.world.spirit.ZodiacIsles;
import com.arcaneguilds.world.spirit.ZodiacRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Evan (Dec 24): Star Dress, the Celestial Spirit mage's own transformation. From Prestige III a mage who holds a
 * sign's gold key and has its keeper's star mark puts on that spirit's power with V: its outfit on the body, its own
 * spells on the bar, and its strengths. The key they last drew picks the sign. It is a held power-up ({@link PowerUps}),
 * one per sign, {@code powerups/star_dress_<sign>.json}.
 */
public final class StarDress {
    private StarDress() {}

    private static final String PREFIX = ArcaneGuilds.MODID + ":star_dress_";

    /** The spells a mage casts as the spirit, besides that key's own (their Star Dress names in the show). */
    private static final Map<String, List<String>> OWN = Map.of(
            "taurus", List.of("arcaneguilds:earth_wave"),
            "aquarius", List.of("arcaneguilds:pool_b_aqua_metria"),
            "virgo", List.of("arcaneguilds:pool_b_spica_hole"),
            "leo", List.of("arcaneguilds:pool_b_lion_maiden"));

    public static boolean is(String powerUp) {
        return powerUp != null && powerUp.startsWith(PREFIX);
    }

    /** "leo" from "arcaneguilds:star_dress_leo"; "" for anything else. */
    public static String sign(String powerUp) {
        return is(powerUp) ? powerUp.substring(PREFIX.length()) : "";
    }

    public static String id(String sign) {
        return PREFIX + sign;
    }

    public static String key(String sign) {
        return ArcaneGuilds.MODID + ":key_" + sign;
    }

    /** The signs whose key and star mark this mage has. */
    public static List<String> signs(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        var out = new ArrayList<String>();
        if (d == null || d.school != School.CELESTIAL_SPIRIT) return out;
        for (int i = 0; i < ZodiacRules.IDS.size(); i++) {
            String sign = ZodiacRules.IDS.get(i);
            if (d.collection().arsenal().contains(key(sign)) && ZodiacIsles.hasMark(p, i)) out.add(sign);
        }
        return out;
    }

    /** What is still missing for this sign, in the K menu's words, or null. */
    public static Component missing(String powerUp, List<String> signs) {
        String sign = sign(powerUp);
        if (sign.isEmpty() || signs.contains(sign)) return null;
        return Component.translatable("powerup.arcaneguilds.star_dress.locked",
                Character.toUpperCase(sign.charAt(0)) + sign.substring(1));
    }

    static Component missing(ServerPlayer p, String powerUp) {
        return is(powerUp) ? missing(powerUp, signs(p)) : null;
    }

    /** V: the sign of the key in hand if its dress is ready, else the one picked in the Forms tab, else the first ready. */
    static String choose(ServerPlayer p, String equipped) {
        var signs = signs(p);
        String drawn = Casting.drawnItem(p);
        for (String s : signs) if (key(s).equals(drawn)) return id(s);
        if (signs.contains(sign(equipped))) return equipped;
        return signs.isEmpty() ? equipped : id(signs.getFirst());
    }

    /** The spirit's own spells in the order its key has them, so the first slot is the one the key opens with. */
    static List<MoveDef> spells(String sign) {
        var out = new ArrayList<>(SpiritCompanions.moves(key(sign)));
        out.sort(java.util.Comparator.comparingInt((MoveDef m) -> m.behavior().integer("item_order", m.slot())).thenComparing(MoveDef::id));
        return out;
    }

    /** The bar while dressed: the spirit's own spells first, then the mage's loadout. */
    static List<MoveDef> bar(ServerPlayer p, MagicData d, String sign) {
        var out = new ArrayList<MoveDef>();
        int room = LoadoutRules.slots(d);
        for (MoveDef m : spells(sign)) if (out.size() < room - 1) out.add(m);
        var known = LoadoutRules.known(MagicKits.active(), d);
        for (String id : OWN.getOrDefault(sign, List.of())) {
            MoveDef m = MagicKits.def(id);
            if (m != null && known.contains(m) && out.size() < room && !out.contains(m)) out.add(m);
        }
        for (MoveDef m : LoadoutRules.active(MagicKits.active(), d)) if (out.size() < room && !out.contains(m)) out.add(m);
        return out;
    }

    /** True while the mage wears the dress this spell belongs to: they cast it themselves, no gate needed. */
    public static boolean wearing(ServerPlayer p, MoveDef m) {
        String sign = sign(PowerUps.activeId(p));
        return !sign.isEmpty() && (key(sign).equals(m.form()) || OWN.getOrDefault(sign, List.of()).contains(m.id()));
    }

    /** A spirit's own spells hit harder from inside its dress. */
    static float damage(ServerPlayer p, MoveDef m) {
        return wearing(p, m) ? 1.15f : 1;
    }

    static void writeState(ServerPlayer p, CompoundTag tag) {
        var list = new ListTag();
        for (String s : signs(p)) list.add(StringTag.valueOf(s));
        tag.put("star_signs", list);
    }
}
