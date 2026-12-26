package com.arcaneguilds.crate;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import dev.architectury.platform.Platform;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** The server's vote sites, from {@code config/arcaneguilds-votes.json}. Voting is closed while the list is empty. */
public final class VoteSites {
    private VoteSites() {}

    public static final String FILE = "arcaneguilds-votes.json";

    /** {@code service}: what the site calls itself in the votes it sends, for listeners that pass it on. May be empty. */
    public record Site(String name, String url, String service) {
        boolean is(String said) {
            return said.equalsIgnoreCase(name) || !service.isEmpty() && said.equalsIgnoreCase(service);
        }
    }

    private static volatile List<Site> sites = List.of();
    private static volatile List<String> problems = List.of();

    public static List<Site> all() {
        return sites;
    }

    /** What is wrong with the file, for {@code /crate reload}. */
    public static List<String> problems() {
        return problems;
    }

    /** The site a listener named, or null. */
    public static Site find(String said) {
        for (var s : sites) if (s.is(said.trim())) return s;
        return null;
    }

    /** Swaps the list in place (GameTests, and when the server stops). */
    public static void use(List<Site> list) {
        sites = List.copyOf(list);
        problems = List.of();
    }

    static List<Site> read(JsonObject json, List<String> wrong) {
        var out = new ArrayList<Site>();
        if (!json.has("sites") || !json.get("sites").isJsonArray()) {
            wrong.add("it has no \"sites\" list");
            return out;
        }
        int n = 0;
        for (var e : json.getAsJsonArray("sites")) {
            n++;
            try {
                var o = e.getAsJsonObject();
                String name = o.get("name").getAsString().trim(), url = o.get("url").getAsString().trim();
                String service = o.has("service") ? o.get("service").getAsString().trim() : "";
                var link = URI.create(url);
                if (name.isEmpty()) wrong.add("site " + n + " needs a \"name\"");
                else if (link.getHost() == null || !"https".equals(link.getScheme()) && !"http".equals(link.getScheme()))
                    wrong.add("site " + n + ": the \"url\" must be a full web address, starting with https://");
                else if (out.stream().anyMatch(s -> s.is(name) || !service.isEmpty() && s.is(service))) wrong.add("site " + n + " is in the list twice");
                else out.add(new Site(name, url, service));
            } catch (RuntimeException bad) {
                wrong.add("site " + n + " needs a \"name\" and a \"url\"");
            }
        }
        return out;
    }

    public static void load() {
        var path = Platform.getConfigFolder().resolve(FILE);
        var wrong = new ArrayList<String>();
        List<Site> list = List.of();
        try {
            if (Files.exists(path)) list = read(JsonParser.parseString(Files.readString(path)).getAsJsonObject(), wrong);
            else {
                var json = new JsonObject();
                json.addProperty("help", "One entry for each site: {\"name\": \"Shown in /vote\", \"url\": \"https://your voting page\", \"service\": \"the site's own service name, or leave it out\"}. Then /crate reload. See docs/crates/VOTING.md.");
                json.add("sites", new JsonArray());
                Files.createDirectories(path.getParent());
                Files.writeString(path, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json) + "\n");
            }
        } catch (IOException | RuntimeException e) {
            wrong.add("it can't be read: " + e.getMessage());
        }
        for (String w : wrong) LogUtils.getLogger().error("FairyCraft {}: {}", FILE, w);
        sites = List.copyOf(list);
        problems = List.copyOf(wrong);
    }
}
