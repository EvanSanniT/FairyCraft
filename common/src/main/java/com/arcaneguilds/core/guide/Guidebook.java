package com.arcaneguilds.core.guide;

import com.arcaneguilds.core.KeyText;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The player guidebook's text. One bundled file feeds the in-game Guide tab and the wiki ({@code tools/wiki}), so the
 * two never disagree. Numbers are written as {@code {fact:x}} and {@code GuidebookTest} checks each fact against the
 * code; keys are written as {@code {key:x}} ({@link KeyText}) and commands between backticks.
 */
public record Guidebook(Map<String, String> facts, List<Chapter> chapters) {
    private static final String FILE = "/assets/arcaneguilds/guidebook/en_us.json";
    private static final Pattern FACT = Pattern.compile("\\{fact:([a-z_]+)}");

    /** A button that types a command for the reader. */
    public record Command(String label, String command) {}

    /** {@code head} names the columns; every row has as many cells. */
    public record Table(List<String> head, List<List<String>> rows) {
        public Table {
            head = head == null ? List.of() : List.copyOf(head);
            rows = rows == null ? List.of() : List.copyOf(rows);
        }
    }

    /** One page: lines (bullets start with "- "), then rows of keys, a table and command buttons, each optional. */
    public record Page(String title, List<String> lines, List<List<String>> keys, Table table, List<Command> commands) {
        public Page {
            lines = lines == null ? List.of() : List.copyOf(lines);
            keys = keys == null ? List.of() : List.copyOf(keys);
            commands = commands == null ? List.of() : List.copyOf(commands);
        }
    }

    /** {@code icon} is an item id; {@code generated} names pages the game adds from its own data ("schools"). */
    public record Chapter(String id, String title, String icon, String summary, String generated, List<Page> pages) {
        public Chapter {
            generated = generated == null ? "" : generated;
            pages = pages == null ? List.of() : List.copyOf(pages);
        }
    }

    private static Guidebook loaded;

    public static synchronized Guidebook get() {
        if (loaded == null) loaded = read();
        return loaded;
    }

    private static Guidebook read() {
        try (var in = Guidebook.class.getResourceAsStream(FILE)) {
            if (in == null) throw new IllegalStateException("Missing " + FILE);
            var book = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
            var facts = new java.util.LinkedHashMap<String, String>();
            book.getAsJsonObject("facts").entrySet().forEach(e -> facts.put(e.getKey(), e.getValue().getAsString()));
            var chapters = new ArrayList<Chapter>();
            for (var c : book.getAsJsonArray("chapters")) chapters.add(new Gson().fromJson(c, Chapter.class));
            return new Guidebook(Map.copyOf(facts), List.copyOf(chapters));
        } catch (java.io.IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Chapter chapter(String id) {
        return chapters.stream().filter(c -> c.id().equals(id)).findFirst().orElse(null);
    }

    /** {@code text} with its facts filled in. An unknown fact stays as written, and the tests refuse it. */
    public String fill(String text) {
        return FACT.matcher(text).replaceAll(m ->
                java.util.regex.Matcher.quoteReplacement(facts.getOrDefault(m.group(1), m.group())));
    }

    /** Ready to show: facts filled in, live keys, and commands in {@code commandColour}. */
    public MutableComponent rich(String text, int commandColour) {
        var out = Component.empty();
        String[] parts = fill(text).split("`", -1);
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) continue;
            if (i % 2 == 1) out.append(Component.literal(parts[i]).withStyle(s -> s.withColor(commandColour)));
            else out.append(KeyText.of(parts[i]));
        }
        return out;
    }

    /** The line that hands a new mage their book. */
    static Component received() {
        return Component.translatable("guide.arcaneguilds.book.received", Component.keybind("key.use"))
                .withStyle(ChatFormatting.AQUA);
    }
}
