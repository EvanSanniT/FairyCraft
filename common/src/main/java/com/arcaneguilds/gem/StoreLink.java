package com.arcaneguilds.gem;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import dev.architectury.platform.Platform;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;

/** The web store's address, from {@code config/arcaneguilds-store.json}. Without one, the shop has no "Get gems" button. */
public final class StoreLink {
    private StoreLink() {}

    public static final String FILE = "arcaneguilds-store.json";
    private static volatile String url = "";

    public static String url() {
        return url;
    }

    /** Only a full https address, so nobody is sent to an unprotected page to pay. */
    public static String clean(String raw) {
        try {
            var link = URI.create(raw.trim());
            return "https".equals(link.getScheme()) && link.getHost() != null ? link.toString() : "";
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    /** False when the file has an address that can't be used. */
    public static boolean load() {
        var path = Platform.getConfigFolder().resolve(FILE);
        url = "";
        try {
            if (Files.exists(path)) {
                String said = JsonParser.parseString(Files.readString(path)).getAsJsonObject().get("url").getAsString();
                url = clean(said);
                if (!said.isBlank() && url.isEmpty()) throw new IOException("the \"url\" must be a full address starting with https://");
            } else {
                var json = new JsonObject();
                json.addProperty("help", "The address of your web store, starting with https://. Players see it in /shop as \"Get gems\". Leave it empty until the store is open. Then /gems reload. See docs/crates/STORE.md.");
                json.addProperty("url", "");
                Files.createDirectories(path.getParent());
                Files.writeString(path, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json) + "\n");
            }
            return true;
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().error("FairyCraft {}: {}", FILE, e.getMessage());
            return false;
        }
    }
}
