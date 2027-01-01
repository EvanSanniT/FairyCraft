package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.HolderShop;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.TradeMenu;
import com.arcaneguilds.land.TradeShops;
import com.arcaneguilds.land.WeaponsMarket;
import com.arcaneguilds.magic.School;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The city's shopkeepers: villager-style trades in Jewels, paid from the bank. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class TradeShopTests {
    private static ServerPlayer shopper(GameTestHelper h, long jewels) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.getInventory().clearContent();
        long has = Jewels.balance(p);
        if (has > jewels) Jewels.charge(p, has - jewels, "test");
        else Jewels.pay(p, jewels - has, "test");
        return p;
    }

    /** A hub shopkeeper beside the player. */
    private static Villager keeper(GameTestHelper h, ServerPlayer p, String name, MerchantOffer... trades) {
        var v = EntityType.VILLAGER.create(h.getLevel());
        v.moveTo(p.getX() + 1, p.getY(), p.getZ(), 0, 0);
        v.setNoAi(true);
        v.setNoGravity(true);
        v.addTag(WeaponsMarket.HUB_SHOP);
        v.setCustomName(Component.literal(name));
        var offers = new MerchantOffers();
        offers.addAll(java.util.List.of(trades));
        v.setOffers(offers);
        h.getLevel().addFreshEntity(v);
        return v;
    }

    /** The server's side of the window. A test player's connection can't be sent one, so it is put in their hands. */
    private static TradeMenu open(GameTestHelper h, ServerPlayer p, Villager v) {
        var offers = TradeShops.offers(p, v);
        h.assertTrue(offers != null, "this shopkeeper has trades");
        var menu = new TradeMenu(1, p.getInventory(), offers, v);
        p.containerMenu = menu;
        return menu;
    }

    private static void take(ServerPlayer p, ClickType how) {
        p.containerMenu.clicked(TradeMenu.RESULT, 0, how, p);
    }

    private static int place(TradeMenu menu, java.util.function.Predicate<TradeShops.Offer> want) {
        for (int i = 0; i < menu.offers().size(); i++) if (want.test(menu.offers().get(i))) return i;
        return -1;
    }

    @GameTest(template = "empty", batch = "trade_shop_1", timeoutTicks = 100)
    public static void aTradeIsPaidFromTheBankWhenTheItemIsTaken(GameTestHelper h) {
        var p = shopper(h, 3_000);
        // 4 gold nuggets for cobblestone and an ingot with 5 nuggets for a pickaxe, as the hub map stores them
        var v = keeper(h, p, "Jura Neekis",
                new MerchantOffer(new ItemCost(Items.GOLD_NUGGET, 4), new ItemStack(Items.COBBLESTONE, 32), 9999, 0, 0),
                new MerchantOffer(new ItemCost(Items.GOLD_INGOT, 1), java.util.Optional.of(new ItemCost(Items.GOLD_NUGGET, 5)),
                        new ItemStack(Items.IRON_PICKAXE), 9999, 0, 0),
                new MerchantOffer(new ItemCost(Items.DIAMOND, 1), new ItemStack(Items.DIRT), 9999, 0, 0));
        var menu = open(h, p, v);
        h.assertTrue(menu.offers().size() == 2 && menu.offers().get(0).price() == 400 && menu.offers().get(1).price() == 1_500,
                "gold becomes Jewels, and a price that isn't gold is left out");
        take(p, ClickType.PICKUP);
        h.assertTrue(menu.getCarried().isEmpty() && Jewels.balance(p) == 3_000, "nothing happens before a trade is picked");
        menu.clickMenuButton(p, 0);
        h.assertTrue(menu.getSlot(TradeMenu.RESULT).getItem().is(Items.COBBLESTONE) && Jewels.balance(p) == 3_000, "picking one is free");
        take(p, ClickType.PICKUP);
        take(p, ClickType.PICKUP);
        h.assertTrue(menu.getCarried().getCount() == 64 && Jewels.balance(p) == 2_200, "each take is one trade: " + Jewels.balance(p));
        take(p, ClickType.PICKUP);
        h.assertTrue(menu.getCarried().getCount() == 64 && Jewels.balance(p) == 2_200, "a full hand takes and pays nothing");
        take(p, ClickType.QUICK_MOVE);
        h.assertTrue(p.getInventory().countItem(Items.COBBLESTONE) == 32 && Jewels.balance(p) == 1_800, "shift-click goes to the bag");
        for (var type : new ClickType[] {ClickType.SWAP, ClickType.THROW, ClickType.CLONE, ClickType.QUICK_CRAFT, ClickType.PICKUP_ALL}) take(p, type);
        h.assertTrue(p.getInventory().countItem(Items.COBBLESTONE) == 32 && Jewels.balance(p) == 1_800, "and no other click gets anything");
        menu.setCarried(ItemStack.EMPTY);
        menu.clickMenuButton(p, 1);
        take(p, ClickType.PICKUP);
        h.assertTrue(menu.getCarried().is(Items.IRON_PICKAXE) && Jewels.balance(p) == 300, "both halves of a price count");
        menu.setCarried(ItemStack.EMPTY);
        take(p, ClickType.PICKUP);
        h.assertTrue(menu.getCarried().isEmpty() && Jewels.balance(p) == 300, "not without the Jewels");
        h.assertFalse(menu.clickMenuButton(p, 2) || menu.clickMenuButton(p, -1), "only trades on the list");
        menu.clickMenuButton(p, 0);
        v.discard();
        h.assertFalse(menu.stillValid(p), "the window closes when the shopkeeper is gone");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "trade_shop_2", timeoutTicks = 100)
    public static void aFullBagIsNeverCharged(GameTestHelper h) {
        var p = shopper(h, 3_000);
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        var v = keeper(h, p, "Jura Neekis", new MerchantOffer(new ItemCost(Items.GOLD_NUGGET, 4), new ItemStack(Items.COBBLESTONE, 64), 9999, 0, 0));
        var menu = open(h, p, v);
        menu.clickMenuButton(p, 0);
        take(p, ClickType.QUICK_MOVE);
        h.assertTrue(Jewels.balance(p) == 3_000 && p.getInventory().countItem(Items.COBBLESTONE) == 0, "no room, no sale");
        v.discard();
        h.succeed();
    }

    /** Ingrid and Iris sell the real items of a mage's magic at the prices already set, not stand-ins. */
    @GameTest(template = "empty", batch = "trade_shop_3", timeoutTicks = 100)
    public static void holderMagesBuyTheirOwnItems(GameTestHelper h) {
        var p = shopper(h, 25_000);
        h.assertTrue(ModNetwork.bindSchool(p, School.CELESTIAL_SPIRIT, PlayerStore.INSTANCE.magic(p).revision), "a Celestial mage");
        var yukino = keeper(h, p, "Yukino Agria", new MerchantOffer(new ItemCost(Items.GOLD_INGOT, 3), new ItemStack(Items.TRIPWIRE_HOOK), 9999, 0, 0));
        h.assertTrue(yukino.getCustomName().getString().equals("Iris Opaline"), "the map's old name is replaced: " + yukino.getCustomName().getString());
        var menu = open(h, p, yukino);
        h.assertTrue(place(menu, o -> o.stack().is(Items.TRIPWIRE_HOOK) || o.stack().is(Items.POTION)) < 0, "no stand-in key or tonic");
        h.assertTrue(place(menu, o -> o.stack().is(Items.ENCHANTED_BOOK) && o.price() == 12_000) >= 0, "her books are still there");
        int key = place(menu, o -> o.entry().startsWith("arcaneguilds:key_") && o.price() == 20_000);
        h.assertTrue(key >= 0, "and real silver keys");
        String id = menu.offers().get(key).entry();
        menu.clickMenuButton(p, key);
        take(p, ClickType.PICKUP);
        h.assertTrue(PlayerStore.INSTANCE.magic(p).collection().arsenal().contains(id) && Jewels.balance(p) == 5_000, "the key joins the Arsenal");
        h.assertTrue(menu.getCarried().isEmpty(), "and is not a loose item");
        take(p, ClickType.PICKUP);
        h.assertTrue(Jewels.balance(p) == 5_000, "it can't be bought twice");
        yukino.discard();
        h.assertFalse(HolderShop.open(p), "not away from her");

        var other = shopper(h, 0);
        h.assertTrue(ModNetwork.bindSchool(other, School.FIRE, PlayerStore.INSTANCE.magic(other).revision), "a Fire mage");
        var kagura = keeper(h, other, "Kagura Mikazuchi");
        h.assertTrue(kagura.getCustomName().getString().equals(WeaponsMarket.KEEPER), "she keeps her counter under her new name");
        var market = open(h, other, kagura);
        h.assertTrue(market.offers().size() == 147 && place(market, o -> !o.entry().isEmpty()) < 0, "Ingrid: 32 unearned pieces hidden, no items for other magic, plus Magic Bike");
        h.assertTrue(place(market, o -> com.arcaneguilds.world.edolas.vehicle.StarterBike.isStarterItem(o.stack())
                && o.price() == com.arcaneguilds.world.edolas.vehicle.StarterBike.PRICE) == 0, "Magic Bike sold at top of Ingrid's counter for 20,000 J");
        kagura.discard();
        h.succeed();
    }

    /** The character merchants (Fiore Character Traders) are pointed at their shop file by a tag. */
    @GameTest(template = "empty", batch = "trade_shop_4", timeoutTicks = 100)
    public static void characterMerchantsSellTheirOwnMagic(GameTestHelper h) {
        var shops = java.util.Map.of("erza_scarlet", School.SWORD_MAGIC, "lucy_heartfilia", School.CELESTIAL_SPIRIT,
                "loke", School.CELESTIAL_SPIRIT, "cana_alberona", School.CARD_MAGIC, "alzack_connell", School.GUNS_MAGIC,
                "bisca_connell", School.GUNS_MAGIC, "bickslow", School.SEITH_MAGIC, "mystogan", School.EDOLAS_STAVES);
        shops.forEach((name, school) -> {
            var p = shopper(h, 1_000_000);
            h.assertTrue(ModNetwork.bindSchool(p, school, PlayerStore.INSTANCE.magic(p).revision), "a mage for " + name);
            var v = keeper(h, p, name);
            v.removeTag(WeaponsMarket.HUB_SHOP);
            v.addTag("jewelshop.arcaneguilds." + name);
            var menu = open(h, p, v);
            var owned = PlayerStore.INSTANCE.magic(p).collection().arsenal();
            int at = place(menu, o -> !o.entry().isEmpty() && !owned.contains(o.entry()));
            h.assertTrue(at >= 0, name + " has something new for their own mage");
            var offer = menu.offers().get(at);
            menu.clickMenuButton(p, at);
            take(p, ClickType.PICKUP);
            h.assertTrue(PlayerStore.INSTANCE.magic(p).collection().arsenal().contains(offer.entry())
                    && Jewels.balance(p) == 1_000_000 - offer.price(), name + " sells " + offer.entry());
            var other = shopper(h, 0);
            h.assertTrue(ModNetwork.bindSchool(other, School.FIRE, PlayerStore.INSTANCE.magic(other).revision), "a Fire mage");
            h.assertTrue(TradeShops.offers(other, v).isEmpty(), name + " has nothing for other magic");
            v.discard();
        });
        h.succeed();
    }
}
