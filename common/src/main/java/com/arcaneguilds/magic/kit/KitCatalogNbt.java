package com.arcaneguilds.magic.kit;

import com.arcaneguilds.magic.progress.ProgressionConfig;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.StatWeights;
import com.arcaneguilds.magic.progress.StatsConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** NBT serialization for syncing {@link KitCatalog} from server to client on login and /reload. */
public final class KitCatalogNbt {
    private KitCatalogNbt() {}

    public static CompoundTag write(KitCatalog catalog) {
        return write(catalog, PowerConfig.DEFAULT);
    }

    public static CompoundTag write(KitCatalog catalog, PowerConfig power) {
        return write(catalog, power, ProgressionConfig.DEFAULT);
    }

    public static CompoundTag write(KitCatalog catalog, PowerConfig power, ProgressionConfig prog) {
        return write(catalog, power, prog, StatsConfig.DEFAULT);
    }

    public static CompoundTag write(KitCatalog catalog, PowerConfig power, ProgressionConfig prog, StatsConfig stats) {
        CompoundTag out = new CompoundTag();
        PowerConfig p = power == null ? PowerConfig.DEFAULT : power;
        CompoundTag pt = new CompoundTag();
        pt.putDouble("mage_max_health", p.mageMaxHealth());
        pt.putDouble("monster_bonus", p.monsterBonus());
        pt.putDouble("mob_damage_taken", p.mobDamageTaken());
        pt.putDouble("fist_bonus_vs_players", p.fistBonusVsPlayers());
        pt.putDouble("fist_monster_bonus", p.fistMonsterBonus());
        pt.putInt("max_mana", p.maxMana());
        pt.putInt("display_scale", p.displayScale());
        out.put("power", pt);
        ProgressionConfig pc = prog == null ? ProgressionConfig.DEFAULT : prog;
        CompoundTag prt = new CompoundTag();
        prt.putInt("max_level", pc.maxLevel());
        prt.putInt("prestige_max", pc.prestigeMax());
        prt.putDouble("prestige_step", pc.prestigeStep());
        prt.putDouble("xp_divisor", pc.xpDivisor());
        prt.putInt("mob_hit_xp", pc.mobHitXp());
        prt.putInt("mob_hit_max_targets", pc.mobHitMaxTargets());
        prt.putInt("mob_kill_per_20hp", pc.mobKillPer20Hp());
        prt.putInt("mob_kill_min", pc.mobKillMin());
        prt.putInt("mob_kill_max", pc.mobKillMax());
        prt.putInt("boss_kill_xp", pc.bossKillXp());
        prt.putInt("pvp_hit_xp", pc.pvpHitXp());
        prt.putInt("pvp_hit_cooldown_ticks", pc.pvpHitCooldownTicks());
        prt.putInt("clash_win_xp", pc.clashWinXp());
        prt.putInt("clash_win_max_per_min", pc.clashWinMaxPerMin());
        prt.putInt("clash_win_window_ticks", pc.clashWinWindowTicks());
        prt.putInt("break_free_xp", pc.breakFreeXp());
        prt.putInt("guild_job_xp", pc.guildJobXp());
        prt.putInt("dummy_hit_xp", pc.dummyHitXp());
        prt.putInt("dummy_daily_cap", pc.dummyDailyCap());
        out.put("progression", prt);
        StatsConfig sc = stats == null ? StatsConfig.DEFAULT : stats;
        CompoundTag stc = new CompoundTag();
        stc.putInt("points_per_level", sc.pointsPerLevel());
        stc.putInt("manual_prestige", sc.manualPrestige());
        stc.putDouble("strength_per_point", sc.strengthPerPoint());
        stc.putDouble("health_per_point", sc.healthPerPoint());
        stc.putDouble("health_total_cap", sc.healthTotalCap());
        stc.putDouble("defense_per_point", sc.defensePerPoint());
        stc.putInt("defense_soft_cap_points", sc.defenseSoftCapPoints());
        stc.putDouble("defense_max_reduction", sc.defenseMaxReduction());
        stc.putInt("ethernano_per_point", sc.ethernanoPerPoint());
        stc.putInt("ethernano_total_cap", sc.ethernanoTotalCap());
        stc.putDouble("magic_power_per_point", sc.magicPowerPerPoint());
        stc.putDouble("focus_regen_per_point", sc.focusRegenPerPoint());
        stc.putDouble("focus_windup_per_point", sc.focusWindupPerPoint());
        stc.putDouble("focus_windup_max_reduction", sc.focusWindupMaxReduction());
        stc.putDouble("speed_per_point", sc.speedPerPoint());
        stc.putDouble("speed_max_bonus", sc.speedMaxBonus());
        stc.putDouble("focus_spell_per_point", sc.focusSpellPerPoint());
        stc.putDouble("strength_spell_per_point", sc.strengthSpellPerPoint());
        stc.putDouble("ethernano_health_per_point", sc.ethernanoHealthPerPoint());
        stc.putDouble("speed_health_per_point", sc.speedHealthPerPoint());
        out.put("stats", stc);
        CompoundTag powerUps = new CompoundTag();
        catalog.powerUps().forEach((id, def) ->
                PowerUpDef.CODEC.encodeStart(NbtOps.INSTANCE, def).result()
                        .ifPresent(tag -> powerUps.put(id, tag)));
        out.put("powerups", powerUps);
        ListTag schools = new ListTag();
        for (SchoolDef s : catalog.schools().values()) {
            CompoundTag st = new CompoundTag();
            st.putString("id", s.id());
            if (s.path() != null) st.putString("path", s.path().name());
            st.putBoolean("lost", s.lostMagic());
            st.putBoolean("wip", s.wip());
            st.putBoolean("legacy", s.legacyKit());
            st.put("starters", writeStrings(s.starterMoves()));
            st.put("pool", writeStrings(s.poolMoves()));
            CompoundTag gr = new CompoundTag();
            for (var en : s.grows().entrySet()) gr.putString(en.getKey(), en.getValue());
            st.put("grows", gr);
            ListTag ars = new ListTag();
            for (var a : s.arsenal()) {
                CompoundTag at = new CompoundTag();
                at.putString("id", a.id());
                at.putString("title", a.title());
                at.putString("rarity", a.rarity().name());
                at.putString("source", a.source());
                at.putString("form", a.form());
                at.put("moves", writeStrings(a.moves()));
                at.putString("full_form", a.fullForm());
                at.put("full_moves", writeStrings(a.fullMoves()));
                at.putString("source_mob", a.sourceMob());
                at.putString("icon", a.icon());
                at.putString("kind", a.kind());
                if (a.weapon() != null) {
                    var weapon = new CompoundTag();
                    weapon.putString("kind", a.weapon().kind().id());
                    weapon.putString("art", a.weapon().art());
                    weapon.putString("signature", a.weapon().signature());
                    at.put("weapon", weapon);
                }
                ars.add(at);
            }
            st.put("arsenal", ars);
            if (!s.arsenalTarget().isEmpty()) {
                CompoundTag target = new CompoundTag();
                for (var en : s.arsenalTarget().entrySet()) target.putInt(en.getKey().name(), en.getValue());
                st.put("arsenal_target", target);
            }
            st.putString("role", s.role().id());
            st.putString("chain_name", s.chainName());
            st.put("full_forms", writeStrings(s.fullForms()));
            st.put("movement_moves", writeStrings(s.movementMoves()));
            st.put("start_items", writeStrings(s.startItems()));
            CompoundTag wt = new CompoundTag();
            for (Stat stat : Stat.values()) wt.putDouble(stat.id, s.statWeights().get(stat));
            st.put("stat_weights", wt);
            schools.add(st);
        }
        out.put("schools", schools);

        ListTag moves = new ListTag();
        for (MoveDef m : catalog.moves().values()) {
            CompoundTag mt = new CompoundTag();
            mt.putString("id", m.id());
            mt.putString("school", m.school() == null ? "" : m.school());
            mt.putInt("slot", m.slot());
            mt.putString("role", m.role().name());
            mt.putString("shape", m.shape().name());
            mt.putBoolean("charge", m.charge());
            mt.putInt("windup", m.windupTicks());
            mt.putInt("cost", m.cost());
            mt.putInt("cooldown", m.cooldownTicks());
            mt.putDouble("damage", m.damage());
            mt.putDouble("range", m.range());
            mt.putDouble("radius", m.radius());
            mt.putInt("max_targets", m.maxTargets());
            mt.put("items", writeStrings(m.requiresItems()));
            mt.putBoolean("inv_focus", m.inventoryFocus());
            if (m.form() != null) mt.putString("form", m.form());
            mt.putString("title", m.title());
            mt.putString("beh_type", m.behavior().type());
            CompoundTag bp = new CompoundTag();
            for (var e : m.behavior().params().entrySet()) {
                Object v = e.getValue();
                if (v instanceof Boolean b) bp.putBoolean(e.getKey(), b);
                else if (v instanceof Number n) bp.putDouble(e.getKey(), n.doubleValue());
                else if (v instanceof String str) bp.putString(e.getKey(), str);
            }
            mt.put("beh_params", bp);
            if (m.fx().preset() != null) mt.putString("fx_preset", m.fx().preset());
            if (m.fx().seal() != null) mt.putString("fx_seal", m.fx().seal());
            if (m.fx().tint() != null) mt.putInt("fx_tint", m.fx().tint());
            if (m.fx().ringTint() != null) mt.putInt("fx_ring", m.fx().ringTint());
            mt.putBoolean("fx_rainbow", m.fx().rainbow());
            if (m.fx().pose() != null) mt.putString("fx_pose", m.fx().pose());
            mt.putString("element", m.element());
            mt.putString("dmg_type", m.damageType());
            mt.putBoolean("sig", m.signature());
            moves.add(mt);
        }
        out.put("moves", moves);
        return out;
    }

    public static KitCatalog read(CompoundTag in) {
        Map<String, SchoolDef> schools = new LinkedHashMap<>();
        Map<String, MoveDef> moves = new LinkedHashMap<>();
        ListTag mList = in.getList("moves", Tag.TAG_COMPOUND);
        for (int i = 0; i < mList.size(); i++) {
            CompoundTag mt = mList.getCompound(i);
            String id = mt.getString("id");
            Map<String, Object> params = new LinkedHashMap<>();
            CompoundTag bp = mt.getCompound("beh_params");
            for (String k : bp.getAllKeys()) {
                byte t = bp.getTagType(k);
                if (t == Tag.TAG_BYTE) params.put(k, bp.getBoolean(k));
                else if (t == Tag.TAG_DOUBLE || t == Tag.TAG_FLOAT || t == Tag.TAG_INT || t == Tag.TAG_LONG)
                    params.put(k, bp.getDouble(k));
                else params.put(k, bp.getString(k));
            }
            BehaviorDef beh = new BehaviorDef(mt.getString("beh_type"), params);
            MoveDef.Fx fx = new MoveDef.Fx(
                    mt.contains("fx_preset") ? mt.getString("fx_preset") : null,
                    mt.contains("fx_seal") ? mt.getString("fx_seal") : null,
                    mt.contains("fx_tint") ? mt.getInt("fx_tint") : null,
                    mt.contains("fx_ring") ? mt.getInt("fx_ring") : null,
                    mt.getBoolean("fx_rainbow"),
                    mt.contains("fx_pose") ? mt.getString("fx_pose") : null);
            moves.put(id, new MoveDef(
                    id,
                    mt.getString("school"),
                    mt.getInt("slot"),
                    MoveRole.valueOf(mt.getString("role")),
                    MoveShape.valueOf(mt.getString("shape")),
                    mt.getBoolean("charge"),
                    mt.getInt("windup"),
                    mt.getInt("cost"),
                    mt.getInt("cooldown"),
                    mt.getDouble("damage"),
                    mt.getDouble("range"),
                    mt.getDouble("radius"),
                    mt.getInt("max_targets"),
                    readStrings(mt.getList("items", Tag.TAG_STRING)),
                    mt.getBoolean("inv_focus"),
                    mt.contains("form") ? mt.getString("form") : null,
                    mt.getString("title"),
                    beh,
                    fx,
                    mt.getString("element"),
                    mt.getString("dmg_type"),
                    mt.getBoolean("sig")));
        }
        ListTag sList = in.getList("schools", Tag.TAG_COMPOUND);
        for (int i = 0; i < sList.size(); i++) {
            CompoundTag st = sList.getCompound(i);
            String id = st.getString("id");
            SchoolDef.Path path = st.contains("path") ? SchoolDef.Path.valueOf(st.getString("path")) : null;
            StatWeights weights = StatWeights.BALANCED;
            if (st.contains("stat_weights", Tag.TAG_COMPOUND)) {
                CompoundTag wt = st.getCompound("stat_weights");
                Stat[] allStats = Stat.values();
                double[] raw = new double[allStats.length];
                for (int k = 0; k < allStats.length; k++) raw[k] = Math.max(0.0, wt.getDouble(allStats[k].id));
                weights = new StatWeights(raw);
            }
            schools.put(id, new SchoolDef(
                    id,
                    path,
                    st.getBoolean("lost"),
                    readStrings(st.getList("starters", Tag.TAG_STRING)),
                    st.getBoolean("legacy"),
                    readStrings(st.getList("pool", Tag.TAG_STRING)),
                    weights,
                    readGrows(st.getCompound("grows")),
                    readArsenal(st.getList("arsenal", Tag.TAG_COMPOUND)),
                    st.contains("role") ? MagicRole.of(st.getString("role")) : MagicRole.NONE,
                    readStrings(st.getList("full_forms", Tag.TAG_STRING)), st.getBoolean("wip"), null,
                    readArsenalTarget(st.getCompound("arsenal_target")),
                    st.contains("chain_name") ? st.getString("chain_name") : "Chain!",
                    readStrings(st.getList("movement_moves", Tag.TAG_STRING)),
                    readStrings(st.getList("start_items", Tag.TAG_STRING))));
        }
        Map<String, PowerUpDef> powerUps = new LinkedHashMap<>();
        var definitions = in.getCompound("powerups");
        for (var id : definitions.getAllKeys()) {
            PowerUpDef.CODEC.parse(NbtOps.INSTANCE, definitions.get(id)).result()
                    .ifPresent(def -> powerUps.put(id, def));
        }
        return new KitCatalog(moves, schools, powerUps, List.of());
    }

    private static List<ArsenalEntry> readArsenal(ListTag list) {
        var out = new java.util.ArrayList<ArsenalEntry>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag at = list.getCompound(i);
            ArsenalEntry.Rarity r;
            try {
                r = ArsenalEntry.Rarity.valueOf(at.getString("rarity"));
            } catch (IllegalArgumentException e) {
                r = ArsenalEntry.Rarity.COMMON;
            }
            var w = at.getCompound("weapon");
            ArsenalEntry.Weapon weapon = null;
            if (w.contains("kind")) {
                try {
                    weapon = new ArsenalEntry.Weapon(ArsenalEntry.Kind.parse(w.getString("kind")),
                            w.getString("art"), w.getString("signature"));
                } catch (IllegalArgumentException ignored) {
                    // An unknown kind cannot be drawn as a weapon by this client.
                }
            }
            out.add(new ArsenalEntry(at.getString("id"), at.getString("title"), r, at.getString("source"),
                    at.getString("form"), readStrings(at.getList("moves", Tag.TAG_STRING)), at.getString("full_form"),
                    readStrings(at.getList("full_moves", Tag.TAG_STRING)), at.getString("source_mob"),
                    at.getString("icon"), weapon, at.getString("kind")));
        }
        return out;
    }

    private static java.util.Map<ArsenalEntry.Rarity, Integer> readArsenalTarget(CompoundTag t) {
        if (t == null || t.isEmpty()) return java.util.Map.of();
        var out = new java.util.EnumMap<ArsenalEntry.Rarity, Integer>(ArsenalEntry.Rarity.class);
        for (String k : t.getAllKeys()) {
            try {
                out.put(ArsenalEntry.Rarity.valueOf(k), t.getInt(k));
            } catch (IllegalArgumentException ignored) {
                // Ignore unknown rarities from newer data.
            }
        }
        return out;
    }

    private static java.util.Map<String, String> readGrows(CompoundTag gr) {
        var out = new java.util.LinkedHashMap<String, String>();
        for (String k : gr.getAllKeys()) out.put(k, gr.getString(k));
        return out;
    }

    public static PowerConfig readPower(CompoundTag in) {
        if (in == null || !in.contains("power", Tag.TAG_COMPOUND)) return PowerConfig.DEFAULT;
        CompoundTag pt = in.getCompound("power");
        return new PowerConfig(
                pt.contains("mage_max_health") ? pt.getDouble("mage_max_health") : PowerConfig.DEFAULT.mageMaxHealth(),
                pt.contains("monster_bonus") ? pt.getDouble("monster_bonus") : PowerConfig.DEFAULT.monsterBonus(),
                pt.contains("mob_damage_taken") ? pt.getDouble("mob_damage_taken") : PowerConfig.DEFAULT.mobDamageTaken(),
                pt.contains("fist_bonus_vs_players") ? pt.getDouble("fist_bonus_vs_players") : PowerConfig.DEFAULT.fistBonusVsPlayers(),
                pt.contains("fist_monster_bonus") ? pt.getDouble("fist_monster_bonus") : PowerConfig.DEFAULT.fistMonsterBonus(),
                pt.contains("max_mana") ? pt.getInt("max_mana") : PowerConfig.DEFAULT.maxMana(),
                pt.contains("display_scale") ? pt.getInt("display_scale") : PowerConfig.DEFAULT.displayScale());
    }

    public static ProgressionConfig readProgression(CompoundTag in) {
        if (in == null || !in.contains("progression", Tag.TAG_COMPOUND)) return ProgressionConfig.DEFAULT;
        CompoundTag pr = in.getCompound("progression");
        ProgressionConfig d = ProgressionConfig.DEFAULT;
        return new ProgressionConfig(
                pr.contains("max_level") ? pr.getInt("max_level") : d.maxLevel(),
                pr.contains("prestige_max") ? pr.getInt("prestige_max") : d.prestigeMax(),
                pr.contains("prestige_step") ? pr.getDouble("prestige_step") : d.prestigeStep(),
                pr.contains("xp_divisor") ? pr.getDouble("xp_divisor") : d.xpDivisor(),
                pr.contains("mob_hit_xp") ? pr.getInt("mob_hit_xp") : d.mobHitXp(),
                pr.contains("mob_hit_max_targets") ? pr.getInt("mob_hit_max_targets") : d.mobHitMaxTargets(),
                pr.contains("mob_kill_per_20hp") ? pr.getInt("mob_kill_per_20hp") : d.mobKillPer20Hp(),
                pr.contains("mob_kill_min") ? pr.getInt("mob_kill_min") : d.mobKillMin(),
                pr.contains("mob_kill_max") ? pr.getInt("mob_kill_max") : d.mobKillMax(),
                pr.contains("boss_kill_xp") ? pr.getInt("boss_kill_xp") : d.bossKillXp(),
                pr.contains("pvp_hit_xp") ? pr.getInt("pvp_hit_xp") : d.pvpHitXp(),
                pr.contains("pvp_hit_cooldown_ticks") ? pr.getInt("pvp_hit_cooldown_ticks") : d.pvpHitCooldownTicks(),
                pr.contains("clash_win_xp") ? pr.getInt("clash_win_xp") : d.clashWinXp(),
                pr.contains("clash_win_max_per_min") ? pr.getInt("clash_win_max_per_min") : d.clashWinMaxPerMin(),
                pr.contains("clash_win_window_ticks") ? pr.getInt("clash_win_window_ticks") : d.clashWinWindowTicks(),
                pr.contains("break_free_xp") ? pr.getInt("break_free_xp") : d.breakFreeXp(),
                pr.contains("guild_job_xp") ? pr.getInt("guild_job_xp") : d.guildJobXp(),
                pr.contains("dummy_hit_xp") ? pr.getInt("dummy_hit_xp") : d.dummyHitXp(),
                pr.contains("dummy_daily_cap") ? pr.getInt("dummy_daily_cap") : d.dummyDailyCap());
    }

    public static StatsConfig readStats(CompoundTag in) {
        if (in == null || !in.contains("stats", Tag.TAG_COMPOUND)) return StatsConfig.DEFAULT;
        CompoundTag st = in.getCompound("stats");
        StatsConfig d = StatsConfig.DEFAULT;
        return new StatsConfig(
                st.contains("points_per_level") ? st.getInt("points_per_level") : d.pointsPerLevel(),
                st.contains("manual_prestige") ? st.getInt("manual_prestige") : d.manualPrestige(),
                st.contains("strength_per_point") ? st.getDouble("strength_per_point") : d.strengthPerPoint(),
                st.contains("health_per_point") ? st.getDouble("health_per_point") : d.healthPerPoint(),
                st.contains("health_total_cap") ? st.getDouble("health_total_cap") : d.healthTotalCap(),
                st.contains("defense_per_point") ? st.getDouble("defense_per_point") : d.defensePerPoint(),
                st.contains("defense_soft_cap_points") ? st.getInt("defense_soft_cap_points") : d.defenseSoftCapPoints(),
                st.contains("defense_max_reduction") ? st.getDouble("defense_max_reduction") : d.defenseMaxReduction(),
                st.contains("ethernano_per_point") ? st.getInt("ethernano_per_point") : d.ethernanoPerPoint(),
                st.contains("ethernano_total_cap") ? st.getInt("ethernano_total_cap") : d.ethernanoTotalCap(),
                st.contains("magic_power_per_point") ? st.getDouble("magic_power_per_point") : d.magicPowerPerPoint(),
                st.contains("focus_regen_per_point") ? st.getDouble("focus_regen_per_point") : d.focusRegenPerPoint(),
                st.contains("focus_windup_per_point") ? st.getDouble("focus_windup_per_point") : d.focusWindupPerPoint(),
                st.contains("focus_windup_max_reduction") ? st.getDouble("focus_windup_max_reduction") : d.focusWindupMaxReduction(),
                st.contains("speed_per_point") ? st.getDouble("speed_per_point") : d.speedPerPoint(),
                st.contains("speed_max_bonus") ? st.getDouble("speed_max_bonus") : d.speedMaxBonus(),
                st.contains("focus_spell_per_point") ? st.getDouble("focus_spell_per_point") : d.focusSpellPerPoint(),
                st.contains("strength_spell_per_point") ? st.getDouble("strength_spell_per_point") : d.strengthSpellPerPoint(),
                st.contains("ethernano_health_per_point") ? st.getDouble("ethernano_health_per_point") : d.ethernanoHealthPerPoint(),
                st.contains("speed_health_per_point") ? st.getDouble("speed_health_per_point") : d.speedHealthPerPoint());
    }

    private static ListTag writeStrings(List<String> values) {
        ListTag list = new ListTag();
        for (String v : values) list.add(StringTag.valueOf(v));
        return list;
    }

    private static List<String> readStrings(ListTag list) {
        List<String> out = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
        return out;
    }
}
