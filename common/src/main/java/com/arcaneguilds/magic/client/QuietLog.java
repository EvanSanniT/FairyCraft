package com.arcaneguilds.magic.client;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.regex.Pattern;

/** What {@link QuietChat} remembers of the last messages, and which one a new message repeats. No game classes: unit-tested. */
final class QuietLog {
    /** How long a message can be repeated into (ticks), how many are remembered, and how long a command's answer may take. */
    static final int FOR = 600, KEEP = 40, ANSWER = 40;
    private static final Pattern PROGRESS = Pattern.compile("\\d+ ?(?:/|of) ?\\d+"), NUMBER = Pattern.compile("\\d+");

    /** One message: what it said, the line that stands in the chat for it, how often it came and when last. */
    record Said(String text, Object shown, int count, int tick) {}

    private final Deque<Said> said = new ArrayDeque<>();
    private int asked = -ANSWER;

    void asked(int tick) {
        asked = tick;
    }

    void add(String text, Object shown, int count, int tick) {
        said.addFirst(new Said(text, shown, count, tick));
        while (said.size() > KEEP) said.removeLast();
    }

    /** The earlier message this one repeats (it is forgotten then), or null. Lines of one and the same answer never do. */
    Said repeated(String text, int tick) {
        if (text.isBlank() || tick - asked >= 0 && tick - asked < ANSWER) return null;
        String moved = progress(text);
        for (var it = said.iterator(); it.hasNext(); ) {
            var old = it.next();
            int age = tick - old.tick;
            if (age < 0 || age > FOR) {
                it.remove();      // the game was left and joined again, or it is long ago
                continue;
            }
            if (age == 0 || !old.text.equals(text) && (moved == null || !moved.equals(progress(old.text)))) continue;
            it.remove();
            return old;
        }
        return null;
    }

    /** The text with its numbers left out, if it counts something up ("2/5", "2 of 5"); else null. */
    private static String progress(String text) {
        return PROGRESS.matcher(text).find() ? NUMBER.matcher(text).replaceAll("#") : null;
    }
}
