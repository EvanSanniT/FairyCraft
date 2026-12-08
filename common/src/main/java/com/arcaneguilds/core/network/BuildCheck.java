package com.arcaneguilds.core.network;

/**
 * Decides whether a joining client's FairyCraft build matches the server's, and words the
 * disconnect message when it does not. Plain Java so JUnit can test it without the game.
 */
public final class BuildCheck {
    private BuildCheck() {}

    /** Bump whenever a payload changes shape or meaning. 9 = adds the hello payload (0.8.3). */
    public static final int PROTOCOL = 9;

    public record Build(int protocol, String version, String loader) {
        String label() {
            return "FairyCraft " + version + " for " + loader;
        }
    }

    /** {@code null} when the client may stay, otherwise the reason shown on its disconnect screen. */
    public static String verdict(Build server, Build client) {
        if (client == null)
            return "This server runs " + server.label() + ". Install that version (with Architectury API) to join.";
        if (client.protocol == server.protocol && client.version.equals(server.version)
                && client.loader.equalsIgnoreCase(server.loader))
            return null;
        return "This server runs " + server.label() + ", but you have " + client.label()
                + ". Install " + server.label() + " to join.";
    }
}
