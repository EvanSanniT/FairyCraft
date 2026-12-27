package com.arcaneguilds.magic;

import com.arcaneguilds.bounty.JewelBank;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.arcaneguilds.magic.gear.FairyArmourItem;
import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.magic.kit.ArmourCatalog.TownSet;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Armour from +1 to +10 (Evan, Dec 27: "a grindy aspect, for example grinding to upgrade armour pieces"). A level costs
 * the materials of bosses, Lacrima Shards and Jewel, and never fails. From +5 a piece looks stronger and carries one of
 * three powers; at +10 it has an aura and twice the power. The level is on the piece itself, so it can be traded.
 *
 * <p>It is for fighting monsters. Against another mage a full +10 set takes about 3% off a hit, and in a fair duel nothing.
 */
public final class ArmourUpgrades {
    private ArmourUpgrades() {}

    public static final int MAX = 10, POWER_AT = 5;
    static final String LEVEL = "up", POWER = "power";
    /** What one level of one piece takes off a monster's hit, and off another mage's. */
    static final double PER_LEVEL = .01, PVP_LEVEL = .0008;
    /** Fury: damage per point after a dodge, and for how many ticks. */
    static final double FURY = .03;
    static final int FURY_TICKS = 80;
    /** Flow: the share of all Mana per point a hit gives back, at most once in so many ticks. */
    static final double FLOW = .004;
    static final int FLOW_EVERY = 5;
    /** Guard: below this share of health, what a point takes off every hit, for how long, and how long until the next. */
    static final double GUARD_BELOW = .3, GUARD = .06;
    static final int GUARD_TICKS = 100, GUARD_EVERY = 1200;

    /** Which bosses' materials a set needs. */
    public enum Family {
        HIDE, THREAD, STEEL;

        public Item basic() {
            return ModRegistry.BOSS_MATERIALS.get(this).get(0).get();
        }

        public Item core() {
            return ModRegistry.BOSS_MATERIALS.get(this).get(1).get();
        }

        /** The names of its two items. */
        public String[] ids() {
            return switch (this) {
                case HIDE -> new String[] {"beast_hide", "beast_heart"};
                case THREAD -> new String[] {"spell_thread", "spell_core"};
                case STEEL -> new String[] {"magic_steel", "steel_core"};
            };
        }
    }

    public enum Power {
        FURY(0xFF6A2B, "Fury", "After a dodge your magic hits monsters %d%% harder for 4 seconds."),
        FLOW(0x46B4FF, "Flow", "Hitting monsters gives back %s%% of your Mana."),
        GUARD(0xFFC83C, "Guard", "Below 30%% health a barrier takes %d%% off every monster's hit for 5 seconds, once a minute.");

        public final int color;
        public final String title;
        private final String tells;

        Power(int color, String title, String tells) {
            this.color = color;
            this.title = title;
            this.tells = tells;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Power parse(String id) {
            for (var p : values()) if (p.id().equals(id)) return p;
            return null;
        }

        public String tells(int points) {
            return switch (this) {
                case FURY -> String.format(Locale.ROOT, tells, Math.round(ArmourUpgrades.FURY * points * 100));
                case FLOW -> String.format(Locale.ROOT, tells, String.format(Locale.ROOT, "%.1f", ArmourUpgrades.FLOW * points * 100));
                case GUARD -> String.format(Locale.ROOT, tells, Math.round(ArmourUpgrades.GUARD * points * 100));
            };
        }
    }

    // Leather sets come from beasts, plate from fortresses and machines, robes and coats from mages.
    static final Set<String> LEATHER = Set.of(
            "twilight_ogre_leathers", "sun_village_giant_furs", "hargeon_port_leathers", "quatro_cerberus_vest",
            "crocus_watch_leathers", "bosco_mercenary_gear", "caracole_isle_divers_suit", "etherious_hide_armour",
            "worth_woodsea_ranger_garb");
    static final Set<String> CLOTH = Set.of(
            "guild_uniform", "phantom_lord_gear", "council_robes", "allied_forces_gear", "grimoire_heart_robes",
            "sabertooth_uniform", "onibus_travellers_coat", "clover_town_mage_garb", "lamia_scale_coat",
            "blue_pegasus_suit", "fiore_wanderers_cloak", "mermaid_heel_kimono", "raven_tail_cloak", "ethernano_woven_robe",
            "sun_palace_regalia", "crime_sorciere_mantle", "tenrou_pilgrims_robe", "seven_kin_battle_garb",
            "bellwake_dockhand_coat");

    public static Family family(String setId) {
        String s = setId.substring(setId.indexOf(':') + 1);
        return LEATHER.contains(s) ? Family.HIDE : CLOTH.contains(s) ? Family.THREAD : Family.STEEL;
    }

    /** Golden sparks as the Guard barrier goes up, for everybody near. */
    private static void sparks(ServerPlayer p) {
        var t = new CompoundTag();
        t.putString("phase", "boss_spark");
        t.putDouble("x", p.getX());
        t.putDouble("y", p.getY() + 1);
        t.putDouble("z", p.getZ());
        for (var viewer : p.serverLevel().players()) if (viewer.distanceToSqr(p) <= 48 * 48) ModNetwork.sendEffect(viewer, t.copy());
    }

    /** What the next level of a piece costs. */
    public record Cost(int basic, int core, int shards, int jewel) {}

    /** The cost of going from {@code level} to the next one; {@code rarity} is 0 (town armour, common) to 4 (legendary). */
    public static Cost cost(int level, int rarity) {
        return new Cost(level + 2, level < POWER_AT ? 0 : 1 + (level - POWER_AT) / 2, 2 + level * 2, 1000 * (level + 1) * (1 + rarity));
    }

    private static int rarity(TownSet set) {
        return set == null || set.rarity() == null ? 0 : set.rarity().ordinal();
    }

    public static Cost cost(ItemStack piece) {
        return cost(level(piece), rarity(MagicKits.armour().town().get(FairyArmourItem.setOf(piece))));
    }

    // ------------------------------------------------------------------ on a piece

    private static CompoundTag data(ItemStack piece) {
        var data = piece.isEmpty() ? null : piece.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    public static int level(ItemStack piece) {
        return FairyArmourItem.setOf(piece).isEmpty() ? 0 : Math.clamp(data(piece).getInt(LEVEL), 0, MAX);
    }

    /** The power a piece shows and carries, or null below +5 or before one was picked. */
    public static Power power(ItemStack piece) {
        return level(piece) < POWER_AT ? null : Power.parse(data(piece).getString(POWER));
    }

    /** 1 from +5, 2 at +10. */
    public static int points(int level) {
        return level >= MAX ? 2 : level >= POWER_AT ? 1 : 0;
    }

    public static ItemStack set(ItemStack piece, int level, Power power) {
        var t = data(piece);
        t.putInt(LEVEL, level);
        if (power == null) t.remove(POWER);
        else t.putString(POWER, power.id());
        piece.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return piece;
    }

    // ------------------------------------------------------------------ what it does

    /** All levels a mage wears (0 to 40). A piece they aren't strong enough for doesn't count, like its defence. */
    static int levels(ServerPlayer p) {
        int all = 0;
        for (Slot slot : Slot.values()) all += level(worn(p, slot));
        return all;
    }

    static int points(ServerPlayer p, Power power) {
        int all = 0;
        for (Slot slot : Slot.values()) {
            var piece = worn(p, slot);
            if (power(piece) == power) all += points(level(piece));
        }
        return all;
    }

    private static ItemStack worn(ServerPlayer p, Slot slot) {
        var piece = GearSlots.armour(p, slot);
        if (piece.isEmpty()) return piece;
        var set = MagicKits.armour().town().get(FairyArmourItem.setOf(piece));
        var magic = PlayerStore.INSTANCE.magic(p);
        return set != null && magic.prestige() * 100 + magic.level() >= set.rating() ? piece : ItemStack.EMPTY;
    }

    private static boolean off(ServerPlayer p) {
        return PracticeArena.active(p) || p.isSpectator() || com.arcaneguilds.land.Duels.fairTerms(p) != null;
    }

    private static final Map<ServerPlayer, Long> FURIOUS = new WeakHashMap<>(), FLOWED = new WeakHashMap<>(), GUARDED = new WeakHashMap<>();

    /** A share of a hit that still lands. */
    static float taken(ServerPlayer p, DamageSource source, float amount) {
        var from = source.getEntity();
        if (from == null || from == p || off(p)) return 1;
        int levels = levels(p);
        if (levels == 0) return 1;
        if (from instanceof ServerPlayer) return (float) taken(levels, true);
        double left = taken(levels, false);
        int guard = points(p, Power.GUARD);
        if (guard > 0 && amount > 0) {
            long now = p.serverLevel().getGameTime();
            long since = now - GUARDED.getOrDefault(p, -(long) GUARD_EVERY);
            if (since >= GUARD_EVERY && p.getHealth() - amount * left < p.getMaxHealth() * GUARD_BELOW) {
                GUARDED.put(p, now);
                since = 0;
                p.level().playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1, 1.4f);
                sparks(p);
            }
            if (since < GUARD_TICKS) left *= 1 - GUARD * guard;
        }
        return (float) left;
    }

    static double taken(int levels, boolean player) {
        return 1 / (1 + levels * (player ? PVP_LEVEL : PER_LEVEL));
    }

    /** {@code p} cast {@code m}; a dodge wakes Fury. */
    static void cast(ServerPlayer p, MoveDef m, boolean dodgeKey, long now) {
        if (dodgeKey || FairFights.opens(m) == FairFights.Opening.MOVEMENT) FURIOUS.put(p, now + FURY_TICKS);
    }

    /** How much harder a spell hits. */
    static float damage(ServerPlayer p, LivingEntity target) {
        if (target instanceof ServerPlayer || FURIOUS.getOrDefault(p, 0L) < p.serverLevel().getGameTime() || off(p)) return 1;
        return (float) (1 + FURY * points(p, Power.FURY));
    }

    /** A spell of {@code p} hit {@code target}. */
    static void landed(ServerPlayer p, LivingEntity target, long now) {
        if (target instanceof ServerPlayer || PracticeArena.isDummy(target) || now - FLOWED.getOrDefault(p, -100L) < FLOW_EVERY || off(p)) return;
        int flow = points(p, Power.FLOW);
        if (flow == 0) return;
        FLOWED.put(p, now);
        var magic = Casting.state(p);
        magic.regen((float) (magic.maxMana() * FLOW * flow));
        ModNetwork.syncMana(p);
    }

    // ------------------------------------------------------------------ the K menu

    private static Slot slot(String id) {
        for (Slot s : Slot.values()) if (s.id().equals(id)) return s;
        return null;
    }

    /** {@code "chest"}: pays for the next level of the piece worn there. */
    public static boolean upgrade(ServerPlayer p, String slotId) {
        var slot = slot(slotId);
        if (slot == null || !p.isAlive() || p.isSpectator() || PracticeArena.active(p)) return false;
        var piece = GearSlots.ready(p).getItem(slot.ordinal());
        int level = level(piece);
        String set = FairyArmourItem.setOf(piece);
        if (set.isEmpty() || level >= MAX) return false;
        var cost = cost(piece);
        var family = family(set);
        if (!p.getAbilities().instabuild) {
            var shard = EdolasRegistry.LACRIMA_SHARD.get();
            for (var need : Map.of(family.basic(), cost.basic(), family.core(), cost.core(), shard, cost.shards()).entrySet())
                if (p.getInventory().countItem(need.getKey()) < need.getValue())
                    return fail(p, Component.literal("You need " + need.getValue() + " ").append(need.getKey().getDescription()).append(" for the next level."));
            if (JewelBank.available() && !JewelBank.take(p.server, p.getUUID(), cost.jewel(), "Armour upgrade"))
                return fail(p, Component.literal("You need " + com.arcaneguilds.land.Jewels.amount(cost.jewel()) + " for the next level."));
            for (var need : Map.of(family.basic(), cost.basic(), family.core(), cost.core(), shard, cost.shards()).entrySet())
                if (need.getValue() > 0)
                    p.getInventory().clearOrCountMatchingItems(s -> s.is(need.getKey()), need.getValue(), p.inventoryMenu.getCraftSlots());
            p.containerMenu.broadcastChanges();
        }
        var better = set(piece.copy(), level + 1, power(piece));
        GearSlots.ready(p).setItem(slot.ordinal(), better);
        p.level().playSound(null, p.blockPosition(), level + 1 == MAX ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.SMITHING_TABLE_USE,
                SoundSource.PLAYERS, .8f, level + 1 == POWER_AT ? .8f : 1.1f);
        p.displayClientMessage(better.getHoverName().copy().append(level + 1 == POWER_AT ? ": pick its power!" : "!"), true);
        if (level + 1 == POWER_AT) SpellStyles.did(p, SpellStyles.Feat.FIVES);
        if (level + 1 == MAX) SpellStyles.did(p, SpellStyles.Feat.TENS);
        ModNetwork.sync(p);
        return true;
    }

    /** {@code "chest|fury"}: picks the power of the piece worn there. It can be changed at any time. */
    public static boolean pick(ServerPlayer p, String payload) {
        int bar = payload.indexOf('|');
        var slot = bar < 0 ? null : slot(payload.substring(0, bar));
        var power = bar < 0 ? null : Power.parse(payload.substring(bar + 1));
        if (slot == null || power == null || !p.isAlive()) return false;
        var piece = GearSlots.ready(p).getItem(slot.ordinal());
        if (level(piece) < POWER_AT) return false;
        GearSlots.ready(p).setItem(slot.ordinal(), set(piece.copy(), level(piece), power));
        ModNetwork.sync(p);
        return true;
    }

    private static boolean fail(ServerPlayer p, Component why) {
        p.displayClientMessage(why, true);
        return false;
    }

    /** What the Armour page shows about upgrades. */
    static void writeState(ServerPlayer p, CompoundTag armour) {
        var have = new CompoundTag();
        for (var f : Family.values()) {
            have.putInt(f.ids()[0], p.getInventory().countItem(f.basic()));
            have.putInt(f.ids()[1], p.getInventory().countItem(f.core()));
        }
        armour.put("materials", have);
        for (Slot slot : Slot.values()) {
            var piece = GearSlots.armour(p, slot);
            var row = armour.getCompound(slot.id());
            row.putInt("up", level(piece));
            var power = power(piece);
            row.putString("power", power == null ? "" : power.id());
            if (!piece.isEmpty() && level(piece) < MAX) {
                var cost = cost(piece);
                row.putIntArray("cost", new int[] {cost.basic(), cost.core(), cost.shards(), JewelBank.available() ? cost.jewel() : 0});
            }
        }
        int levels = levels(p);
        armour.putInt("levels", levels);
    }

    /** What all levels together take off a monster's hit, in whole percent. */
    public static int percent(int levels) {
        return (int) Math.round((1 - taken(levels, false)) * 100);
    }
}
