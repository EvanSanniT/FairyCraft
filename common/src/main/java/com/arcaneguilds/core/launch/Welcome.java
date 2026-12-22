package com.arcaneguilds.core.launch;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * The join line and {@code /guide}, the one-page starter guide in chat (Evan, Dec 18 2026). The join line also
 * carries Xaero's fair-play code ({@link LaunchRules#XAERO_FAIR_PLAY}), so the map's entity radar stays off.
 */
public final class Welcome {
    private Welcome() {}

    static final String[] GUIDE = {
            "Welcome to FairyCraft: you are a mage of Fiore.",
            "",
            "Grow: every spell hit and kill gives XP. Ranks go D (Lv 1), C (50), B (60), A (70), S (85); at Lv 100 you can prestige.",
            "Guilds: /guild create <name> founds one (the first 4 are Founding Guilds). Request boards give daily jobs.",
            "Trade: /ah opens the auction house. Hold an item and type /ah sell <price> to sell it.",
            "Every week: /bounty shows the hunt everyone can finish for Jewel and XP.",
            "Lost Magic (Dragon, God and Devil Slayers and more) is found in the world, very rarely, and only once per place.",
            "Realms: the Anima Gate to Edolas (Lv 20), the Celestial Spirit World (Celestial mages with a gold key), "
                    + "Tartaros (Lv 40, bring a party): /tartaros enter.",
            "Firsts: /firsts shows the Hall of Firsts. Be the first, and the whole server hears it."};

    private static Component controls() {
        return Component.translatable("guide.arcaneguilds.controls",
                key("cast"), key("ledger"), key("swap_item"), key("exit_form"), key("charge_mana_hold"),
                key("movement_form"), key("dodge_key"), key("unison_raid"));
    }

    private static Component key(String id) {
        return Component.keybind("key.arcaneguilds." + id);
    }

    public static void login(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("Welcome to FairyCraft! Type /guide to get started.")
                .withStyle(ChatFormatting.GOLD)
                .append(Component.literal(LaunchRules.XAERO_FAIR_PLAY)));
    }

    public static void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("guide").executes(c -> {
            var src = c.getSource();
            for (int i = 0; i < GUIDE.length; i++) {
                var line = i == 1 ? controls().copy() : Component.literal(GUIDE[i]);
                boolean head = i == 0;
                src.sendSuccess(() -> line.withStyle(head ? ChatFormatting.GOLD : ChatFormatting.WHITE), false);
            }
            return 1;
        }));
    }
}
