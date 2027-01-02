package com.arcaneguilds.core.network;

/**
 * Decides whether a joining client's FairyCraft build matches the server's, and words the
 * disconnect message when it does not. Plain Java so JUnit can test it without the game.
 */
public final class BuildCheck {
    private BuildCheck() {}

    /** Bump whenever a payload changes shape or meaning. 9 = adds the hello payload (0.8.3); 10 = Phase 2 steps 2.0-2.3 payloads: shots, clashes, power/progression catalog, rank sync (0.8.6); 11 = steps 2.4-2.12: stats, player menu, loadouts, Arsenal, form loadouts, full forms, move levels (0.8.7); 12 = steps 2.13-2.18: item loadouts ("item" intent), travel/xp state, travel effect (0.8.8, Phase 2 complete); 13 = step 2.19: travel_tap effect and movement-form looks (0.8.9); 16 = "travel" intent (B key), 13 new movement forms, Satan Soul rework, Dragon Slayers wave 2 (0.8.9.Beta); 19 = Edolas, the Celestial Spirit World and Tartaros (their payloads, FX phases and synced entity data). 20 = hidden armour intents and the new Card weapon kind. 21 = Engineering Bench vehicles, synced equipment and driver Mana, boost and cannon intents. 23 = the staff menu. 24 = the Guidebook item and its goals page. 25 = the bandits, dark mages, Vulcans and biomes of the wilds. 27 = private story battles, their warps, own story foes and boss rematches. 29 = the shopkeepers' trade window. 30 = Mana travels by itself ("mana" effect). 31 = the crates' page and openings. */
    public static final int PROTOCOL = 33;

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
