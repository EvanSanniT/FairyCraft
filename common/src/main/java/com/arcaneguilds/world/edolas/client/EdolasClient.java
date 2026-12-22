package com.arcaneguilds.world.edolas.client;

import com.arcaneguilds.world.edolas.lacrima.Charges;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.event.events.client.ClientTooltipEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Client hooks for Edolas. */
public final class EdolasClient {
    private EdolasClient() {}

    public static void init() {
        ClientTickEvent.CLIENT_POST.register(EdolasMist::tick);
        ClientTickEvent.CLIENT_POST.register(LacrimaGlow::tick);  // E2.1 Phase D: the Royal City's lacrima glows
        // E2.3: every item that runs on lacrima shows its charge ("Charge 12/20").
        ClientTooltipEvent.ITEM.register((stack, lines, context, flag) -> {
            if (Charges.charged(stack))
                lines.add(Math.min(1, lines.size()), Component.literal(Charges.label(stack)).withStyle(ChatFormatting.AQUA));
        });
    }
}
