package com.arcaneguilds.law;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.ItemFinds;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * The black market in the smugglers' hideout (Evan, Dec 25 2026). Its Broker trades with members of dark guilds and with
 * mages of a bad name: papers that make half a bounty go away, a false trail for the Rune Knights, and a stock of stolen
 * goods that changes four times a day.
 */
public final class Broker {
    private Broker() {}

    public static final String NPC = "black_market_broker";

    /** Something in the stock: each mage can buy it once while it is there. */
    public record Ware(String id, String name, long price, Supplier<ItemStack> stack) {}

    static final List<Ware> WARES = List.of(
            new Ware("satchel_rare", "Somebody's Rare Satchel", 90_000, () -> ItemFinds.satchel(Rarity.RARE)),
            new Ware("satchel_epic", "Somebody's Epic Satchel", 260_000, () -> ItemFinds.satchel(Rarity.EPIC)),
            new Ware("satchel_legendary", "Somebody's Legendary Satchel", 750_000, () -> ItemFinds.satchel(Rarity.LEGENDARY)),
            new Ware("apple", "Apple from the King's Garden", 80_000, () -> new ItemStack(Items.ENCHANTED_GOLDEN_APPLE)),
            new Ware("totem", "Second Chance", 70_000, () -> new ItemStack(Items.TOTEM_OF_UNDYING)),
            new Ware("netherite", "Bar from the Royal Mint", 140_000, () -> new ItemStack(Items.NETHERITE_INGOT)),
            new Ware("pearls", "Getaway Pearls", 15_000, () -> new ItemStack(Items.ENDER_PEARL, 16)),
            new Ware("bottles", "Bottled Lessons", 30_000, () -> new ItemStack(Items.EXPERIENCE_BOTTLE, 32)),
            new Ware("diamonds", "Unregistered Diamonds", 45_000, () -> new ItemStack(Items.DIAMOND, 8)),
            new Ware("star", "A Star that Fell", 320_000, () -> new ItemStack(Items.NETHER_STAR)));
    /** How many of them are there at a time. */
    static final int STOCK = 5;

    public static List<Ware> stock(long part) {
        var all = new ArrayList<>(WARES);
        Collections.shuffle(all, new Random(part * 0x9E3779B97F4A7C15L ^ 0x5DEECE66DL));
        return List.copyOf(all.subList(0, STOCK));
    }

    /** Who the Broker does business with. */
    static boolean trades(ServerPlayer p) {
        return !Council.member(p) && (Dark.member(p) || Law.file(p).reputation <= LawRules.Name.OUTLAW.from);
    }

    static @Nullable String where(ServerPlayer p) {
        String at = Dark.place(p, NPC);
        return at == null ? null : "in the smugglers' hideout, " + at;
    }

    /** Somebody clicked the Broker. */
    public static void open(ServerPlayer p) {
        if (!trades(p)) {
            p.sendSystemMessage(Dark.purple("Black Market Broker: ").append(Component.literal(Council.member(p) ? "\"An officer! I sell, ah, flowers. Only flowers.\""
                    : "\"I sell nothing to honest people. Come back with a dark guild, or a really bad name.\"").withStyle(ChatFormatting.WHITE)));
            return;
        }
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, .6f, .7f);
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> new Menu(id, inv, new SimpleContainer(27), p), Component.literal("Black Market")));
    }

    /** Buys what a slot of the window stands for: "papers", "trail" or something from the stock. Null when it is done, else what is wrong. */
    public static @Nullable String buy(ServerPlayer p, String what, long now) {
        if (!trades(p)) return "The Broker doesn't know you any more.";
        var f = Law.file(p);
        if (f.debt > 0) return "The Council takes everything you have until your debt is paid. No credit here.";
        long part = now / DarkRules.STOCK;
        if (f.stock != part) {
            f.stock = part;
            f.bought.clear();
        }
        switch (what) {
            case "papers" -> {
                if (f.bounty <= 0) return "There is no bounty on you.";
                if (now - f.papers < DarkRules.PAPERS_AGAIN) return "The forger needs a day for new papers.";
                String no = pay(p, DarkRules.papersPrice(f.bounty), "FairyCraft: papers");
                if (no != null) return no;
                f.papers = now;
                f.bounty -= DarkRules.papersOff(f.bounty);
                p.sendSystemMessage(Dark.purple("Black Market Broker: ").append(Component.literal("\"Half of that was your cousin, says this paper.\" Your bounty is " + Jewels.amount(f.bounty) + " now.").withStyle(ChatFormatting.WHITE)));
                if (f.stars() == 0) Hunters.callOff(p.getUUID());
            }
            case "trail" -> {
                if (f.stars() == 0) return "Nobody is after you.";
                String no = pay(p, DarkRules.misleadPrice(f.stars()), "FairyCraft: a favour");
                if (no != null) return no;
                Hunters.mislead(p, DarkRules.MISLED);
                p.sendSystemMessage(Dark.purple("Black Market Broker: ").append(Component.literal("\"The Knights heard that you took a ship. They get seasick, too.\" You have " + DarkRules.MISLED / 1200 + " minutes of peace.").withStyle(ChatFormatting.WHITE)));
            }
            default -> {
                var ware = stock(part).stream().filter(w -> w.id.equals(what)).findFirst().orElse(null);
                if (ware == null) return "That is gone. The stock has changed.";
                if (f.bought.contains(ware.id)) return "One each. The next stock comes in a few hours.";
                if (p.getInventory().getFreeSlot() < 0) return "You have no room to carry it.";
                String no = pay(p, ware.price, "FairyCraft: goods");
                if (no != null) return no;
                f.bought.add(ware.id);
                if (!p.getInventory().add(ware.stack.get())) p.drop(ware.stack.get(), false);
            }
        }
        LawData.get(p.server).setDirty();
        Law.changed(p);
        p.playNotifySound(SoundEvents.VILLAGER_TRADE, SoundSource.PLAYERS, .8f, .7f);
        return null;
    }

    private static @Nullable String pay(ServerPlayer p, long price, String why) {
        if (Jewels.balance(p) < price || !Jewels.charge(p, price, why)) return "That costs " + Jewels.amount(price) + "; you have " + Jewels.amount(Math.max(0, Jewels.balance(p))) + ".";
        com.arcaneguilds.core.network.ModNetwork.sync(p);
        return null;
    }

    /** The window: a chest whose slots are buttons. Everything shown is a copy, and {@link #clicked} never moves an item. */
    private static final class Menu extends ChestMenu {
        private static final int PAPERS = 2, TRAIL = 6, FIRST = 11, MONEY = 22;
        private final SimpleContainer box;
        private final ServerPlayer viewer;
        private long part;

        Menu(int id, Inventory inv, SimpleContainer box, ServerPlayer viewer) {
            super(MenuType.GENERIC_9x3, id, inv, box, 3);
            this.box = box;
            this.viewer = viewer;
            draw();
        }

        private static ItemStack show(ItemStack icon, String name, ChatFormatting colour, String... lore) {
            icon.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(s -> s.withColor(colour).withItalic(false)));
            icon.set(DataComponents.LORE, new ItemLore(java.util.Arrays.stream(lore).map(l -> (Component) Component.literal(l).withStyle(s -> s.withColor(ChatFormatting.GRAY).withItalic(false))).toList()));
            return icon;
        }

        private void draw() {
            var f = Law.file(viewer);
            long now = System.currentTimeMillis();
            part = now / DarkRules.STOCK;
            for (int i = 0; i < 27; i++) box.setItem(i, show(new ItemStack(i % 2 == 0 ? Items.BLACK_STAINED_GLASS_PANE : Items.PURPLE_STAINED_GLASS_PANE), " ", ChatFormatting.GRAY));
            boolean ready = now - f.papers >= DarkRules.PAPERS_AGAIN;
            box.setItem(PAPERS, show(new ItemStack(Items.PAPER), "Forged Papers", ChatFormatting.LIGHT_PURPLE, "Half of your bounty goes to somebody", "who doesn't exist. Once a day.",
                    f.bounty <= 0 ? "You have no bounty." : !ready ? "The forger is still at work." : Jewels.amount(DarkRules.papersPrice(f.bounty)) + " for " + Jewels.amount(DarkRules.papersOff(f.bounty)) + " off"));
            box.setItem(TRAIL, show(new ItemStack(Items.COMPASS), "False Trail", ChatFormatting.LIGHT_PURPLE, "The Rune Knights look elsewhere", "for " + DarkRules.MISLED / 1200 + " minutes.",
                    f.stars() == 0 ? "Nobody is after you." : Jewels.amount(DarkRules.misleadPrice(f.stars()))));
            var stock = stock(part);
            for (int i = 0; i < stock.size(); i++) {
                var w = stock.get(i);
                boolean sold = f.stock == part && f.bought.contains(w.id);
                var icon = w.stack.get();
                String what = (icon.getCount() > 1 ? icon.getCount() + " " : "") + icon.getHoverName().getString();
                box.setItem(FIRST + i, sold ? show(new ItemStack(Items.BARRIER), "Sold", ChatFormatting.DARK_GRAY, "One each.") : show(icon, w.name, ChatFormatting.GOLD, what, Jewels.amount(w.price)));
            }
            long left = ((part + 1) * DarkRules.STOCK - now) / 60_000;
            box.setItem(MONEY, show(new ItemStack(Items.GOLD_NUGGET), "You have " + Jewels.amount(Math.max(0, Jewels.balance(viewer))), ChatFormatting.YELLOW, "New goods in " + (left >= 60 ? left / 60 + " h " : "") + left % 60 + " min"));
        }

        @Override
        public void clicked(int slot, int button, ClickType type, Player player) {
            if (type == ClickType.SWAP && button == Inventory.SLOT_OFFHAND) viewer.inventoryMenu.sendAllDataToRemote();
            if (type != ClickType.PICKUP || slot < 0 || slot >= 27) return;
            String what = "";
            if (part != System.currentTimeMillis() / DarkRules.STOCK) what = "";      // the shelves changed under the cursor
            else if (slot == PAPERS) what = "papers";
            else if (slot == TRAIL) what = "trail";
            else if (slot >= FIRST && slot < FIRST + STOCK) what = stock(part).get(slot - FIRST).id;
            if (!what.isEmpty()) {
                String no = buy(viewer, what, System.currentTimeMillis());
                if (no != null) {
                    viewer.sendSystemMessage(Dark.purple("Black Market Broker: ").append(Component.literal("\"" + no + "\"").withStyle(ChatFormatting.WHITE)));
                    viewer.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, .7f, .7f);
                }
            }
            draw();
        }

        @Override
        public ItemStack quickMoveStack(Player player, int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
            return false;
        }

        @Override
        public boolean stillValid(Player player) {
            return player.isAlive();
        }
    }
}
