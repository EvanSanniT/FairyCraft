package com.arcaneguilds.auction;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Typing a search, a price or a bid: an anvil with a sheet of paper whose name is the text. Clicking the result takes
 * it. Nothing in the window is real, and no click moves an item, so nothing can be put in, renamed or taken out.
 */
final class AuctionInput extends AnvilMenu {
    private final ServerPlayer viewer;
    private final Function<String, String> check;
    private final Consumer<String> then;
    private String text;

    /** {@code check} says what is wrong with a text, or null. */
    AuctionInput(int id, Inventory inv, ServerPlayer viewer, String start, Function<String, String> check, Consumer<String> then) {
        super(id, inv, ContainerLevelAccess.NULL);
        this.viewer = viewer;
        this.check = check;
        this.then = then;
        this.text = start;
        inputSlots.setItem(INPUT_SLOT, named(Items.PAPER.getDefaultInstance(), start.isEmpty() ? " " : start));
        show();
    }

    private static ItemStack named(ItemStack s, String name) {
        s.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(t -> t.withItalic(false)));
        return s;
    }

    private void show() {
        String wrong = check.apply(text.trim());
        var s = named(new ItemStack(wrong == null ? Items.LIME_DYE : Items.BARRIER), text.isBlank() ? "..." : text.trim());
        s.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(wrong == null ? "Click to confirm" : wrong)
                .withStyle(t -> t.withColor(wrong == null ? ChatFormatting.YELLOW : ChatFormatting.RED).withItalic(false)))));
        resultSlots.setItem(0, s);
    }

    /** What the player typed so far; the game sends it with every key. */
    @Override
    public boolean setItemName(String typed) {
        String clean = StringUtil.filterText(typed == null ? "" : typed);
        text = clean.length() > 40 ? clean.substring(0, 40) : clean;
        show();
        broadcastChanges();
        // the client works out an experience cost of its own; there is none
        viewer.connection.send(new ClientboundContainerSetDataPacket(containerId, 0, 0));
        return true;
    }

    @Override
    public void createResult() {}

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (type == ClickType.SWAP && button == Inventory.SLOT_OFFHAND) viewer.inventoryMenu.sendAllDataToRemote();
        if (slot != RESULT_SLOT || type != ClickType.PICKUP) return;
        String typed = text.trim();
        if (check.apply(typed) != null) {
            viewer.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, .6f, 1);
            return;
        }
        viewer.playNotifySound(SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.MASTER, .3f, 1);
        then.accept(typed);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }
}
