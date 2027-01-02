package com.arcaneguilds.land;

import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * The traders' own names (Brad, Dec 27 2026, and the three cats on Dec 29). The hub map saved its shopkeepers under the names they had before, so each
 * one is given the new name as it loads, and saved with it. The look, the trades and the entity's id stay the same.
 * {@code tools/art/fiore_traders/rename_traders.py} puts the same names into the Fiore Character Traders jar.
 */
public final class TraderNames {
    private TraderNames() {}

    private static final Map<String, String> NEW = read();

    private static Map<String, String> read() {
        var out = new HashMap<String, String>();
        try (var in = new InputStreamReader(TraderNames.class.getResourceAsStream("/data/arcaneguilds/trader_names/fiore_traders.json"), StandardCharsets.UTF_8)) {
            for (var e : JsonParser.parseReader(in).getAsJsonObject().entrySet()) {
                var one = e.getValue().getAsJsonObject();
                out.put(one.get("was").getAsString(), one.get("name").getAsString());
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return Map.copyOf(out);
    }

    /** New names by the old ones. */
    public static Map<String, String> all() {
        return NEW;
    }

    /** Only the hub's shopkeepers and the trader mod's people: a villager a player named keeps that name. */
    static boolean rename(Entity entity) {
        if (!(entity instanceof AbstractVillager) || !entity.hasCustomName()
                || !entity.getTags().contains(WeaponsMarket.HUB_SHOP) && !entity.getType().getDescriptionId().startsWith("entity.fiorecast.")) return false;
        var was = entity.getCustomName();
        String name = NEW.get(was.getString().trim());
        if (name == null) return false;
        // a name can carry its colour on itself or on its parts
        var style = was.getStyle();
        for (var part : was.getSiblings()) if (!part.getString().isBlank()) {
            style = part.getStyle().applyTo(style);
            break;
        }
        entity.setCustomName(Component.literal(name).withStyle(style));
        return true;
    }
}
