package com.arcaneguilds.magic;

import com.arcaneguilds.bounty.JewelBank;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Evan (Dec 24): the one sword, gun, card or key a mage relies on can always be made better. Every item on the
 * Arsenal shelf has an upgrade level with no end, and leans one way: faster, stronger or tougher. The way can be
 * changed at any time and keeps its levels.
 *
 * <p>Against monsters a level counts in full. Against other mages it counts for as much as a point of a stat does
 * from Prestige III, so a well-kept item helps in a duel but never decides it, and a fair duel leaves it out.
 */
public final class ItemUpgrades {
    private ItemUpgrades() {}

    static final String SAVE_KEY = "arcaneguilds.item_upgrades";

    /** The three ways an item can lean. */
    public enum Path {
        FASTER, STRONGER, TOUGHER;

        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

        public static Path parse(String id) {
            for (var p : values()) if (p.id().equals(id)) return p;
            return STRONGER;
        }
    }

    /** What one item has: its level (0 = never upgraded) and its way. */
    public record Upgrade(int level, Path path) {
        public static final Upgrade NONE = new Upgrade(0, Path.STRONGER);

        /** Damage of the item's swings, shots, spells and spirit, as a multiplier. */
        public double damage(boolean player) {
            double pace = pace();
            return switch (path) {
                case STRONGER -> 1 + (player ? PVP_LEVEL : .03) * level;
                // More hits in the same time: against a player each one is lighter, so the total grows like the others.
                case FASTER -> player ? (1 + PVP_LEVEL * level) / pace : 1 + .01 * level;
                case TOUGHER -> player ? 1 : 1 + .01 * level;
            };
        }

        /** How much more often the item swings, shoots, casts and strikes. */
        public double pace() {
            return path == Path.FASTER ? 1 + .012 * level : 1;
        }

        /** The share of a hit that still lands on whoever holds the item. */
        public double taken(boolean player) {
            return path == Path.TOUGHER ? 1 / (1 + (player ? PVP_LEVEL : .015) * level) : 1;
        }

        /** A key's spirit: how much more health it has. */
        public double spiritHealth() {
            return path == Path.TOUGHER ? 1 + .03 * level : 1 + .01 * level;
        }

        public int ticks(int ticks) {
            return path != Path.FASTER || level == 0 ? ticks : Math.max(Math.min(4, ticks), (int) Math.round(ticks / pace()));
        }
    }

    /** One level against another player: the same as a stat point from Prestige III. */
    static final double PVP_LEVEL = .003;

    /** Lacrima Shards for the next level: a few at first, never more than a stack. */
    public static int shards(int level) {
        return Math.min(64, 4 + level);
    }

    /** Jewel for the next level. */
    public static long jewel(int level) {
        return 100L * (level + 1);
    }

    public static Upgrade of(ServerPlayer p, String item) {
        if (p == null || item == null || item.isEmpty()) return Upgrade.NONE;
        var all = PlayerStore.INSTANCE.extra(p).getCompound(SAVE_KEY);
        if (!all.contains(item)) return Upgrade.NONE;
        var t = all.getCompound(item);
        return new Upgrade(t.getInt("level"), Path.parse(t.getString("path")));
    }

    private static void store(ServerPlayer p, String item, Upgrade up) {
        var extra = PlayerStore.INSTANCE.extra(p);
        var all = extra.getCompound(SAVE_KEY);
        var t = new CompoundTag();
        t.putInt("level", up.level());
        t.putString("path", up.path().id());
        all.put(item, t);
        extra.put(SAVE_KEY, all);
    }

    /** The item a hit came from: the item spell's own, or the weapon in hand for its shots. */
    private static Upgrade source(ServerPlayer p, MoveDef m) {
        if ("arcaneguilds:weapon_round".equals(m.id()) || m.behavior().flag("weapon_art", false))
            return of(p, Casting.drawnItem(p));
        return m.form() == null || !m.behavior().flag("item", false) ? Upgrade.NONE : of(p, m.form());
    }

    private static boolean fair(ServerPlayer p) {
        return com.arcaneguilds.land.Duels.fairTerms(p) != null;
    }

    static float damage(ServerPlayer p, MoveDef m, LivingEntity target) {
        var up = source(p, m);
        return up.level() == 0 || fair(p) ? 1 : (float) up.damage(target instanceof ServerPlayer);
    }

    /** The left-click weapon in hand. */
    static float weapon(ServerPlayer p, String item, LivingEntity target) {
        var up = of(p, item);
        return up.level() == 0 || fair(p) ? 1 : (float) up.damage(target instanceof ServerPlayer);
    }

    static int cooldown(ServerPlayer p, MoveDef m, int ticks) {
        return fair(p) ? ticks : source(p, m).ticks(ticks);
    }

    static int swing(ServerPlayer p, String item, int ticks) {
        return fair(p) ? ticks : of(p, item).ticks(ticks);
    }

    /** What still lands on a mage holding (or wearing) a tougher item. */
    static float taken(ServerPlayer p, boolean fromPlayer) {
        String item = Armour.held(p);
        if (item.isEmpty() || fair(p)) return 1;
        return (float) of(p, item).taken(fromPlayer);
    }

    // ---------------------------------------------------------------- the K menu

    /** {@code "arcaneguilds:key_leo"}: pays for the item's next level. */
    public static boolean upgrade(ServerPlayer p, String item) {
        if (!owns(p, item)) return false;
        var now = of(p, item);
        var shard = EdolasRegistry.LACRIMA_SHARD.get();
        int shards = shards(now.level());
        long jewel = JewelBank.available() ? jewel(now.level()) : 0;
        if (!p.getAbilities().instabuild) {
            if (p.getInventory().countItem(shard) < shards)
                return fail(p, "You need " + shards + " Lacrima Shards for the next level.");
            if (jewel > 0 && !JewelBank.take(p.server, p.getUUID(), jewel, "Item upgrade"))
                return fail(p, "You need " + jewel + " Jewel for the next level.");
            p.getInventory().clearOrCountMatchingItems(s -> s.is(shard), shards, p.inventoryMenu.getCraftSlots());
            p.containerMenu.broadcastChanges();
        }
        store(p, item, new Upgrade(now.level() + 1, now.path()));
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.SMITHING_TABLE_USE,
                net.minecraft.sounds.SoundSource.PLAYERS, .8f, 1.2f);
        p.displayClientMessage(Component.literal(title(p, item) + " is now +" + (now.level() + 1) + "."), true);
        ModNetwork.sync(p);
        return true;
    }

    /** {@code "arcaneguilds:key_leo|faster"}: changes the way an item leans; its levels stay. */
    public static boolean lean(ServerPlayer p, String payload) {
        int bar = payload.indexOf('|');
        if (bar < 0) return false;
        String item = payload.substring(0, bar);
        if (!owns(p, item)) return false;
        store(p, item, new Upgrade(of(p, item).level(), Path.parse(payload.substring(bar + 1))));
        ModNetwork.sync(p);
        return true;
    }

    private static boolean owns(ServerPlayer p, String item) {
        return ItemKits.item(MagicKits.active(), Casting.state(p), item) != null;
    }

    private static String title(ServerPlayer p, String item) {
        var e = ItemKits.item(MagicKits.active(), Casting.state(p), item);
        return e == null ? item : e.title();
    }

    private static boolean fail(ServerPlayer p, String why) {
        p.displayClientMessage(Component.literal(why), true);
        return false;
    }

    public static void writeState(ServerPlayer p, CompoundTag state) {
        var t = new CompoundTag();
        t.put("items", PlayerStore.INSTANCE.extra(p).getCompound(SAVE_KEY).copy());
        t.putInt("shards", p.getInventory().countItem(EdolasRegistry.LACRIMA_SHARD.get()));
        t.putBoolean("bank", JewelBank.available());
        if (JewelBank.available()) t.putLong("jewel", JewelBank.balance(p.server, p.getUUID()));
        state.put("upgrades", t);
    }

    /** Client side: one item's upgrade as the server last sent it. */
    public static Upgrade read(CompoundTag state, String item) {
        var t = state.getCompound("upgrades").getCompound("items").getCompound(item);
        return new Upgrade(t.getInt("level"), Path.parse(t.getString("path")));
    }
}
