package com.arcaneguilds.core;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.regex.Pattern;

/**
 * Text that names keys. Data files and code write {@code {key:cast}} (a FairyCraft key: cast, ledger, dodge_key,
 * charge_mana_hold, exit_form, swap_item, movement_form) or {@code {key:sneak}} (a Minecraft one), and every player
 * reads the key they have bound. {@link #of} works in chat and titles; {@link #local} is for text drawn on the client.
 */
public final class KeyText {
    private KeyText() {}

    private static final Pattern KEY = Pattern.compile("\\{key:([a-z_]+)}");
    /** Tokens that mean one of Minecraft's own keys. */
    private static final java.util.Set<String> VANILLA = java.util.Set.of("sneak", "inventory", "chat", "jump", "use", "attack");

    public static MutableComponent of(String text) {
        var out = Component.empty();
        var m = KEY.matcher(text);
        int at = 0;
        while (m.find()) {
            if (m.start() > at) out.append(text.substring(at, m.start()));
            String id = m.group(1);
            out.append(Component.keybind((VANILLA.contains(id) ? "key." : "key.arcaneguilds.") + id));
            at = m.end();
        }
        if (at < text.length()) out.append(text.substring(at));
        return out;
    }

    /** The finished text with this client's own keys. Only meaningful on the client. */
    public static String local(String text) {
        return text.contains("{key:") ? of(text).getString() : text;
    }
}
