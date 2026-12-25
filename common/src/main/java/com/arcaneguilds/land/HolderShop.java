package com.arcaneguilds.land;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.HolderItems;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.SchoolDef;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.AbstractVillager;

import java.util.ArrayList;
import java.util.List;

/**
 * Kagura sells Holder mages the items of their own magic (Evan, Dec 24): every Common and Uncommon one, and one Rare
 * that changes each day. Epic and Legendary items are never for sale; they are found by exploring or in rare quests.
 * The K menu shows the stock anywhere, but buying works only beside her. Prices, stock and school are checked here.
 */
public final class HolderShop {
    private HolderShop() {}

    /** Blocks around Kagura where she sells. */
    public static final int RANGE = 8;

    /** What an item costs, or 0 when it is never sold. */
    public static int price(ArsenalEntry.Rarity rarity) {
        return switch (rarity) {
            case COMMON -> 20_000;
            case UNCOMMON -> 60_000;
            case RARE -> 200_000;
            case EPIC, LEGENDARY -> 0;
        };
    }

    /** What the shop holds for a school on a day (UTC): its Commons and Uncommons, then the Rare of the day. */
    public static List<ArsenalEntry> stock(SchoolDef school, long day) {
        var out = new ArrayList<ArsenalEntry>();
        if (school == null || !school.itemsOnly()) return out;
        for (var rarity : List.of(ArsenalEntry.Rarity.COMMON, ArsenalEntry.Rarity.UNCOMMON))
            for (var e : school.arsenal()) if (e.rarity() == rarity) out.add(e);
        var rares = school.arsenal().stream().filter(e -> e.rarity() == ArsenalEntry.Rarity.RARE).toList();
        if (!rares.isEmpty()) out.add(rares.get((int) Math.floorMod(day, (long) rares.size())));
        return out;
    }

    public static long today() {
        return System.currentTimeMillis() / 86_400_000L;
    }

    /** True beside a shopkeeper who sells this player's Holder items: Kagura for every school, Yukino for Celestial keys. */
    public static boolean open(ServerPlayer p) {
        String school = PlayerStore.INSTANCE.magic(p).schoolId();
        return !p.level().getEntitiesOfClass(AbstractVillager.class, p.getBoundingBox().inflate(RANGE), v ->
                v.isAlive() && (v.getTags().contains(WeaponsMarket.SHOP_TAG) || v.getTags().contains(WeaponsMarket.HUB_SHOP)
                        && v.hasCustomName() && WeaponsMarket.KEEPER.equals(v.getCustomName().getString())
                        || TradeShops.sellsMagic(v, school))).isEmpty();
    }

    /** Buys {@code entryId} for the shelf; tells the player why not when it can't. */
    public static boolean buy(ServerPlayer p, String entryId) {
        var catalog = MagicKits.active();
        var d = PlayerStore.INSTANCE.magic(p);
        String why = !HolderItems.linked(catalog, d) ? "Your magic doesn't use items from this shop."
                : Casting.state(p) != d ? "Finish your practice first."
                : !open(p) ? "Buy it from Kagura at the weapons market." : null;
        var item = why != null ? null : stock(catalog.schools().get(d.schoolId()), today()).stream()
                .filter(e -> e.id().equals(entryId)).findFirst().orElse(null);
        if (why == null) why = item == null ? "That isn't for sale today." : ArsenalRules.problem(catalog, d, entryId);
        if (why == null && !Jewels.charge(p, price(item.rarity()), "Weapons market: " + item.title()))
            why = "You need " + Jewels.amount(price(item.rarity())) + ".";
        if (why != null) {
            p.displayClientMessage(Component.literal(why), true);
            return false;
        }
        ArsenalRules.grant(catalog, PlayerStore.INSTANCE.magic(p), entryId);
        p.displayClientMessage(Component.literal("Bought " + item.title() + "!"), true);
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.SMITHING_TABLE_USE,
                net.minecraft.sounds.SoundSource.PLAYERS, .8f, 1.2f);
        ModNetwork.sync(p);
        return true;
    }

    /** The K menu's shop page. */
    public static void writeState(ServerPlayer p, SchoolDef school, CompoundTag arsenal) {
        var ids = new ListTag();
        for (var e : stock(school, today())) ids.add(StringTag.valueOf(e.id()));
        arsenal.put("stock", ids);
        arsenal.putBoolean("shop_open", open(p));
    }
}
