package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.auction.AuctionData;
import com.arcaneguilds.auction.AuctionHouse;
import com.arcaneguilds.auction.AuctionItems;
import com.arcaneguilds.auction.AuctionMenu;
import com.arcaneguilds.auction.AuctionRules;
import com.arcaneguilds.auction.AuctionRules.Category;
import com.arcaneguilds.auction.AuctionRules.Sort;
import com.arcaneguilds.land.Jewels;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/** The auction house: selling, buying, sorting, taking back, and never losing or copying an item or a Jewel. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class AuctionTests {
    private static final int SORT = 8, FIRST = 9, MINE = 49, YES = 46, ITEM = 22;

    private static void run(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), cmd);
    }

    private static ServerPlayer seller(GameTestHelper h, Item item, int count) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, count));
        return p;
    }

    private static ServerPlayer buyer(GameTestHelper h, long jewels) {
        var p = seller(h, Items.AIR, 1);
        long has = Jewels.balance(p.server, p.getUUID());
        if (has > jewels) Jewels.charge(p.server, p.getUUID(), has - jewels, "test");
        else Jewels.pay(p.server, p.getUUID(), jewels - has, "test");
        return p;
    }

    private static long money(ServerPlayer p) {
        return Jewels.balance(p.server, p.getUUID());
    }

    private static AuctionMenu menu(GameTestHelper h, ServerPlayer p, String cmd) {
        run(p, cmd);
        h.assertTrue(p.containerMenu instanceof AuctionMenu, cmd + " opens the auction house");
        return (AuctionMenu) p.containerMenu;
    }

    private static void click(ServerPlayer p, int slot) {
        p.containerMenu.clicked(slot, 0, ClickType.PICKUP, p);
    }

    /** Where a listing with this item sits on the open page, or -1. */
    private static int find(ServerPlayer p, Item item) {
        for (int i = FIRST; i < FIRST + AuctionRules.PAGE; i++)
            if (p.containerMenu.getSlot(i).getItem().is(item)) return i;
        return -1;
    }

    private static void clear(AuctionData data, ServerPlayer... sellers) {
        for (var p : sellers) for (var l : data.of(p.getUUID())) data.remove(l.id());
    }

    @GameTest(template = "empty", batch = "auction_1", timeoutTicks = 100)
    public static void sellThenBuyFromTheMenu(GameTestHelper h) {
        var data = AuctionData.get(h.getLevel().getServer());
        var s = seller(h, Items.DIAMOND, 10);
        var b = buyer(h, 1_000);
        long before = money(s);
        run(s, "/ah sell 0.6k 4");
        h.assertTrue(s.getMainHandItem().getCount() == 6, "four of the ten were listed");
        h.assertTrue(data.of(s.getUUID()).size() == 1 && data.of(s.getUUID()).get(0).price() == 600, "for 600 J");

        menu(h, b, "/ah search diamond " + s.getGameProfile().getName());
        int at = find(b, Items.DIAMOND);
        h.assertTrue(at == FIRST, "the search finds it");
        click(b, at);
        h.assertTrue(b.containerMenu.getSlot(ITEM).getItem().is(Items.DIAMOND) && money(b) == 1_000, "one click only asks");
        click(b, YES);
        h.assertTrue(money(b) == 400, "the buyer paid 600 J: " + money(b));
        h.assertTrue(money(s) == before + 600, "the seller got it");
        h.assertTrue(b.getInventory().countItem(Items.DIAMOND) == 4, "and the buyer has the diamonds");
        h.assertTrue(b.getInventory().items.stream().noneMatch(i -> i.has(DataComponents.LORE) && !i.get(DataComponents.LORE).lines().isEmpty()),
                "without the price tag");
        h.assertTrue(data.of(s.getUUID()).isEmpty(), "the listing is gone");
        h.assertFalse(AuctionHouse.buy(b, 1 << 30), "a listing that isn't there can't be bought");
        h.succeed();
    }

    /** The leaving player's bag is saved at once, so the listings have to be too: a crash must not split the two. */
    @GameTest(template = "empty", batch = "auction_quit", timeoutTicks = 100)
    public static void leavingSavesTheListingsWithTheBags(GameTestHelper h) {
        var data = AuctionData.get(h.getLevel().getServer());
        var s = seller(h, Items.DIAMOND, 10);
        run(s, "/ah sell 100 10");
        h.assertTrue(data.isDirty(), "a new listing isn't saved yet");
        AuctionHouse.quit(s);
        h.assertFalse(data.isDirty(), "leaving saves it");
        clear(data, s);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "auction_2", timeoutTicks = 100)
    public static void aRefusedPurchaseChangesNothing(GameTestHelper h) {
        var data = AuctionData.get(h.getLevel().getServer());
        var s = seller(h, Items.EMERALD, 5);
        var poor = buyer(h, 99);
        var full = buyer(h, 5_000);
        for (int i = 0; i < 36; i++) full.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        h.assertTrue(AuctionHouse.sell(s, "100", 0), "listed");
        int id = data.of(s.getUUID()).get(0).id();
        long was = money(s);
        h.assertFalse(AuctionHouse.buy(poor, id), "not without the money");
        h.assertFalse(AuctionHouse.buy(full, id), "nor without room");
        h.assertFalse(AuctionHouse.buy(s, id), "nor from yourself");
        h.assertFalse(AuctionHouse.takeBack(poor, id), "nor can someone else take it back");
        h.assertTrue(money(poor) == 99 && money(full) == 5_000 && money(s) == was && data.get(id) != null, "nothing moved");
        clear(data, s);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "auction_3", timeoutTicks = 100)
    public static void tabsAndSortOrderTheListings(GameTestHelper h) {
        var data = AuctionData.get(h.getLevel().getServer());
        var s = seller(h, Items.DIAMOND_SWORD, 1);
        h.assertTrue(AuctionHouse.sell(s, "300", 0), "a sword");
        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 64));
        h.assertTrue(AuctionHouse.sell(s, "100", 0), "stone");
        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        h.assertTrue(AuctionHouse.sell(s, "200", 0), "a bow");
        String who = s.getGameProfile().getName();
        long now = System.currentTimeMillis();
        h.assertTrue(data.browse(Category.ALL, Sort.PRICE_LOW, who, now).stream().map(AuctionData.Listing::price).toList()
                .equals(List.of(100L, 200L, 300L)), "cheapest first");
        h.assertTrue(data.browse(Category.WEAPONS, Sort.PRICE_HIGH, who, now).stream().map(AuctionData.Listing::price).toList()
                .equals(List.of(300L, 200L)), "weapons, dearest first");

        var b = buyer(h, 0);
        menu(h, b, "/ah search " + who);
        h.assertTrue(b.containerMenu.getSlot(FIRST).getItem().is(Items.BOW), "newest first to begin with");
        click(b, SORT);
        h.assertTrue(b.containerMenu.getSlot(FIRST).getItem().is(Items.STONE), "one click sorts by price");
        click(b, Category.WEAPONS.ordinal());
        h.assertTrue(find(b, Items.STONE) < 0 && b.containerMenu.getSlot(FIRST).getItem().is(Items.BOW), "the weapons tab hides the stone");
        clear(data, s);
        b.containerMenu.broadcastChanges();
        h.assertTrue(find(b, Items.BOW) < 0, "an open window follows what others do");

        h.assertTrue(AuctionItems.category(new ItemStack(Items.IRON_PICKAXE)) == Category.TOOLS
                && AuctionItems.category(new ItemStack(Items.FISHING_ROD)) == Category.TOOLS
                && AuctionItems.category(new ItemStack(Items.IRON_HELMET)) == Category.ARMOUR
                && AuctionItems.category(new ItemStack(Items.CARROT)) == Category.FOOD
                && AuctionItems.category(new ItemStack(Items.POTION)) == Category.FOOD
                && AuctionItems.category(new ItemStack(Items.DIAMOND)) == Category.OTHER
                && AuctionItems.category(new ItemStack(com.arcaneguilds.core.registry.ModRegistry.X_BALL.get())) == Category.MAGIC,
                "items land in the right tab");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "auction_4", timeoutTicks = 100)
    public static void nothingCanBeTakenOutOfTheWindow(GameTestHelper h) {
        var data = AuctionData.get(h.getLevel().getServer());
        var s = seller(h, Items.NETHERITE_INGOT, 3);
        h.assertTrue(AuctionHouse.sell(s, "50", 0), "listed");
        var b = buyer(h, 0);
        b.getInventory().setItem(5, new ItemStack(Items.STICK, 2));
        menu(h, b, "/ah");
        for (var type : ClickType.values())
            for (int slot = -999; slot < b.containerMenu.slots.size(); slot = slot < 0 ? 0 : slot + 1)
                if (type != ClickType.PICKUP || slot >= 54 || slot < 0) b.containerMenu.clicked(slot, 0, type, b);
        for (int slot = 0; slot < 54; slot++) b.containerMenu.quickMoveStack(b, slot);
        h.assertTrue(b.containerMenu.getCarried().isEmpty(), "nothing on the cursor");
        for (int i = 0; i < b.getInventory().getContainerSize(); i++) {
            var in = b.getInventory().getItem(i);
            h.assertTrue(i == 5 ? in.is(Items.STICK) && in.getCount() == 2 : in.isEmpty(), "inventory slot " + i + " is untouched");
        }
        b.closeContainer();
        h.assertTrue(data.of(s.getUUID()).size() == 1, "and it is still for sale");
        clear(data, s);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "auction_5", timeoutTicks = 100)
    public static void sellersTakeBackEndedAndLiveListings(GameTestHelper h) {
        var data = AuctionData.get(h.getLevel().getServer());
        var s = seller(h, Items.GOLD_INGOT, 7);
        var b = buyer(h, 1_000);
        h.assertTrue(AuctionHouse.sell(s, "10", 0), "listed");
        int id = data.of(s.getUUID()).get(0).id();
        var staff = s.server.createCommandSourceStack();
        s.server.getCommands().performPrefixedCommand(staff, "/ah remove " + id);
        long now = System.currentTimeMillis();
        h.assertTrue(data.get(id).expired(now), "staff ended it");
        h.assertFalse(AuctionHouse.buy(b, id), "so nobody can buy it");
        h.assertTrue(data.browse(Category.ALL, Sort.NEWEST, s.getGameProfile().getName(), now).isEmpty(), "or see it");
        menu(h, s, "/ah");
        click(s, MINE);
        h.assertTrue(find(s, Items.GOLD_INGOT) == FIRST, "but the seller still does");
        click(s, FIRST);
        h.assertTrue(s.getInventory().countItem(Items.GOLD_INGOT) == 7 && data.get(id) == null, "and gets it all back, once");
        h.assertFalse(AuctionHouse.takeBack(s, id), "only once");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "auction_6", timeoutTicks = 100)
    public static void boundItemsBadPricesAndTooManyAreRefused(GameTestHelper h) {
        var data = AuctionData.get(h.getLevel().getServer());
        var s = seller(h, Items.AIR, 1);
        h.assertFalse(AuctionHouse.sell(s, "10", 0), "an empty hand sells nothing");
        var focus = new ItemStack(Items.STICK);
        var tag = new CompoundTag();
        tag.putUUID("owner", s.getUUID());
        focus.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        s.setItemInHand(InteractionHand.MAIN_HAND, focus);
        h.assertFalse(AuctionHouse.sell(s, "10", 0), "a bound focus stays with its mage");
        var shulker = new ItemStack(Items.SHULKER_BOX);
        shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(focus.copy())));
        s.setItemInHand(InteractionHand.MAIN_HAND, shulker);
        h.assertFalse(AuctionHouse.sell(s, "10", 0), "even inside a shulker box");
        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 64));
        h.assertFalse(AuctionHouse.sell(s, "0", 0), "no free listings");
        h.assertFalse(AuctionHouse.sell(s, "5", 65), "not more than you hold");
        s.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        h.assertFalse(AuctionHouse.sell(s, "5", 1), "not from creative");
        s.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        for (int i = 0; i < AuctionRules.MAX_LISTINGS; i++) h.assertTrue(AuctionHouse.sell(s, "5", 1), "listing " + i);
        h.assertFalse(AuctionHouse.sell(s, "5", 1), "one too many");
        h.assertTrue(s.getMainHandItem().getCount() == 64 - AuctionRules.MAX_LISTINGS, "a refusal keeps the item in hand");
        clear(data, s);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "auction_7", timeoutTicks = 100)
    public static void listingsSurviveARestartAndOfflineSellersArePaid(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var data = AuctionData.get(server);
        var s = seller(h, Items.DIAMOND_AXE, 1);
        s.getMainHandItem().setDamageValue(12);
        h.assertTrue(AuctionHouse.sell(s, "250", 0), "listed");
        var was = data.of(s.getUUID()).get(0);
        var lost = data.save(new CompoundTag(), server.registryAccess());
        var gone = new CompoundTag();
        gone.putInt("id", 900_000);
        gone.putUUID("seller", UUID.randomUUID());
        var item = new CompoundTag();
        item.putString("id", "removedmod:thing");
        item.putInt("count", 1);
        gone.put("item", item);
        lost.getList("listings", 10).add(gone);
        var loaded = AuctionData.load(lost, server.registryAccess());
        var l = loaded.get(was.id());
        h.assertTrue(l != null && ItemStack.matches(l.stack(), was.stack()) && l.price() == 250 && l.expiresAt() == was.expiresAt()
                && l.seller().equals(s.getUUID()), "the listing comes back as it was");
        h.assertTrue(loaded.save(new CompoundTag(), server.registryAccess()).toString().contains("removedmod:thing"),
                "an item from a missing mod is kept, not deleted");
        h.assertTrue(loaded.add(s.getUUID(), "x", new ItemStack(Items.DIRT), 1, 0).id() > 900_000, "numbers are never reused");

        var b = buyer(h, 250);
        UUID offline = s.getUUID();
        long before = money(s);
        server.getPlayerList().remove(s);
        h.assertTrue(AuctionHouse.buy(b, was.id()), "bought while the seller is away");
        h.assertTrue(money(b) == 0 && b.getInventory().countItem(Items.DIAMOND_AXE) == 1, "paid and delivered");
        // the seller logs back in: the join hooks pay what is owed and tell them about the sale
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(s.getGameProfile(), false);
        var back = new ServerPlayer(server, h.getLevel(), s.getGameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, back, cookie);
        h.assertTrue(money(back) == before + 250, "the money was waiting for the seller: " + money(back) + ", had " + before);
        h.assertTrue(data.takeSales(offline) == null, "and they were told, once");
        h.succeed();
    }

    /** Brad (Dec 25): the twelfth listing used to sit where "Buy" appears, so a double click bought it. */
    @GameTest(template = "empty", batch = "auction_9", timeoutTicks = 100)
    public static void aDoubleClickNeverBuys(GameTestHelper h) {
        var data = AuctionData.get(h.getLevel().getServer());
        var one = seller(h, Items.DIRT, 64);
        var two = seller(h, Items.DIRT, 64);
        for (var s : List.of(one, two)) for (int i = 0; i < 10; i++) AuctionHouse.sell(s, "50", 1);
        var b = buyer(h, 100_000);
        for (int slot = FIRST; slot < FIRST + 20; slot++) {
            menu(h, b, "/ah search dirt");
            click(b, slot);
            click(b, slot);
        }
        h.assertTrue(money(b) == 100_000 && b.getInventory().countItem(Items.DIRT) == 0, "no double click bought anything");
        clear(data, one, two);
        h.succeed();
    }

    /** Goods can't be hidden in the auction house in the middle of a fight, nor traded by a staff test character. */
    @GameTest(template = "empty", batch = "auction_10", timeoutTicks = 100)
    public static void closedInAFightAndToTestCharacters(GameTestHelper h) {
        var data = AuctionData.get(h.getLevel().getServer());
        var p = seller(h, Items.NETHERITE_INGOT, 5);
        var foe = seller(h, Items.DIAMOND, 1);
        h.assertTrue(AuctionHouse.sell(p, "500", 1), "open while it is quiet");
        int id = data.of(p.getUUID()).get(0).id();
        // a player who just joined can't be hurt for three seconds, so report the hit itself
        com.arcaneguilds.world.edolas.EdolasSpawn.hurt(p, h.getLevel().damageSources().playerAttack(foe));
        h.assertFalse(AuctionHouse.sell(p, "500", 1), "nothing goes in during a fight");
        h.assertFalse(AuctionHouse.takeBack(p, id), "or comes out");
        h.assertFalse(AuctionHouse.sell(foe, "500", 0), "for the attacker too");
        h.assertTrue(p.getMainHandItem().getCount() == 4 && data.get(id) != null, "and nothing moved");

        var staff = seller(h, Items.EMERALD, 2);
        com.arcaneguilds.staff.StaffSetups.apply(staff, com.arcaneguilds.staff.StaffSetups.Setup.MAX);
        staff.getInventory().clearContent();
        staff.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 2));
        h.assertFalse(AuctionHouse.sell(staff, "500", 0), "a test character sells nothing");
        com.arcaneguilds.staff.StaffSetups.restore(staff);
        h.assertTrue(AuctionHouse.sell(staff, "500", 0), "the real one does");
        clear(data, p, staff);
        h.succeed();
    }
}
