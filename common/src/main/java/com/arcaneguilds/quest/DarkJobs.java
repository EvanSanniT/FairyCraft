package com.arcaneguilds.quest;

import com.arcaneguilds.quest.SceneWork.Tale;

import com.google.gson.JsonObject;

import java.util.List;
import java.util.Random;

/**
 * What a dark guild finds on its board (Evan, Dec 25 2026): safes to crack, goods to smuggle past patrols, friends to free,
 * raids on the Rune Knights. The more infamous the guild, the bigger the jobs. Like {@link CouncilMissions} they are made of
 * {@link QuestScenes} and there in every strength. The last kind is the way back to the law, for the Guild Master only.
 */
public final class DarkJobs {
    private DarkJobs() {}

    /** Small, serious and grand jobs; then the way back. */
    public static final int REDEMPTION = 3, TIERS = 4;
    static final int EACH = 2;
    static final int PLACES = TIERS * EACH * QuestGen.BANDS.length;

    static int tierOf(int place) {
        return CouncilMissions.spot(place) / EACH;
    }

    /** How big a job is by its full id, or -1 for every other quest. */
    public static int tier(String id) {
        int place = QuestGen.dark(id);
        return place < 0 ? -1 : tierOf(place);
    }

    /** Whether a scene of this quest is one on the wrong side of the law. */
    static boolean crooked(String id) {
        int t = tier(id);
        return t >= 0 && t != REDEMPTION;
    }

    /** Whether a dark guild's member is shown a job: up to what their guild is trusted with, in their own strength. */
    public static boolean offered(String id, int most, boolean master, int rating) {
        int place = QuestGen.dark(id);
        if (place < 0 || CouncilMissions.band(place) != CouncilMissions.bandFor(rating)) return false;
        return tierOf(place) == REDEMPTION ? master : tierOf(place) <= most;
    }

    private static final List<List<Tale>> TALES = List.of(
            List.of(        // Small
                    new Tale("The Mayor's Safe", "Masked Client", "The mayor of Magnolia saves up for a second statue of the mayor. Nobody wants a second statue. Do the town a favour.", "One statue less in the world. Here is your share.",
                            w -> w.vault("Crack the mayor's safe")),
                    new Tale("One Crate, One Boat, No Questions", "Captain of the Black Ship", "There is a crate. There is a boat. Between them there are Rune Knights with nothing better to do.", "It was cheese. Very, very illegal cheese.",
                            w -> w.smuggle("Unmarked Crate", "minecraft:barrel")),
                    new Tale("Old Fingers Wants Out", "Retired Pickpocket", "Old Fingers could steal the socks off a running man. Now they sit in a cell over a stolen pie. Bring them home.", "They already have my watch. How I missed them.",
                            w -> w.free("Old Fingers")),
                    new Tale("Bad Portraits", "Masked Client", "The Rune Knights have drawn new wanted posters of us, and the noses are an insult. Take the drawings from their camp.", "Look at that nose. Burn it. Burn them all.",
                            w -> w.steal("Take the drawings from the knights' camp unseen")),
                    new Tale("The Coach with Three Locks", "Fence of Oak Town", "A coach full of tax money left Crocus this morning. It has guards, and a strongbox with three locks. Coaches are slow.", "Taxes, paid back at last. To us, but still.",
                            w -> w.knights(3, "Beat the guards of the coach").vault("Open the strongbox"))),
            List.of(        // Serious
                    new Tale("The Great Lacrima Robbery", "Black Market Broker", "A wagon of lacrima rolls through the Crocus fields, and its owner has no idea how to park. Help arrives fast, so be faster.", "It hums! Do you hear it? That is the sound of money.",
                            w -> w.travel("crocus_fields").knights(4, "Beat the guards of the wagon").crates("Grab the lacrima before help comes")),
                    new Tale("The Auction of the Very Rich", "Voice Behind the Curtain", "The richest people of Fiore are bidding on things they stole from other people. Get the list of guests, then the vault under the stage.", "They can't even tell the Rune Knights what is missing. Beautiful.",
                            w -> w.steal("Take the guest list unseen").vault("Open the vault under the stage")),
                    new Tale("Jailbreak at Noon", "Masked Client", "Everybody breaks out at midnight, so that is when they watch. We go at noon, when they have soup.", "The soup was still warm. A perfect job.",
                            w -> w.travel("clover_canyonlands").knights(4, "Beat the guards at their soup").free("Forger of Oak Town")),
                    new Tale("Black Ship, Black Night", "Captain of the Black Ship", "My ship has waited three nights for this cargo. The coast guard has a new captain, and that one doesn't take bribes.", "All aboard. You were never here, and neither was I.",
                            w -> w.smuggle("Black Lacrima", "minecraft:crying_obsidian").captain("Captain of the Coast Guard", false)),
                    new Tale("No Honour Among Thieves", "Fence of Oak Town", "Another dark guild robbed a vault that WE were going to rob. That is simply rude. Rob them back.", "Now they know how it feels. Do it again next week.",
                            w -> w.travel("oshibana_woods").crooks(5, "Beat the rival guild's lookouts").vault("Open the vault they stole"))),
            List.of(        // Grand
                    new Tale("The Vault of the Magic Council", "Voice Behind the Curtain", "Nobody has ever robbed the Magic Council. The guard plans are in a camp, the vault is in the ashes, and its warden hasn't slept since the last war.", "They will never admit it happened. Which makes it even better.",
                            w -> w.travel("ashen_wastes").steal("Take the guard plans unseen").vault("Open the Council's vault").captain("Warden of the Vault", true)),
                    new Tale("The Crown, for One Night", "Black Market Broker", "A collector wants to wear the crown of Fiore. Just once, at home, in front of the mirror. They pay very well.", "It didn't fit. They cried. We keep the money.",
                            w -> w.travel("crocus_fields").knights(4, "Beat the palace guards").vault("Open the crown's case").smuggle("Crown of Fiore", "minecraft:golden_helmet").captain("Commander of the Palace Guard", true)),
                    new Tale("War on the Rune Knights", "Voice Behind the Curtain", "They have burned three of our camps. Tonight they learn what that costs. Leave nobody standing, and let them talk about it.", "They are talking about it. All of Fiore is.",
                            w -> w.travel("worth_woodsea").knights(5, "Break through the camp's outer ring").knights(4, "Beat the captain's own guard").captain("Captain of the Border Camp", true)),
                    new Tale("The Great Escape", "Masked Client", "The master of a fallen guild rots in the Black Cells and still has friends. You are the friends.", "A legend walks free. Remember who opened the door.",
                            w -> w.travel("moonlit_glade").knights(4, "Beat the guards at the gate").free("Master of a Fallen Guild").captain("Warden of the Black Cells", true))),
            List.of(        // The way back
                    new Tale("The Way Back", "Chair of the Magic Council", "You want your name back. Then help us: bring us the papers of your old friends, and then your old friends.", "Your guild's name is struck from the dark list. Don't make me write it again.",
                            w -> w.travel("oshibana_woods").sneak("Take the papers from the camp unseen").arrest(4, "Bring in your old friends alive").mage(7, "Envoy of the Dark Guilds", true)),
                    new Tale("The Last Debt", "Chair of the Magic Council", "Your partners sell a relic tonight that could burn a town. Save the proof, lock the relic away, and stand between them and the door.", "Paid in full. Welcome back to the light, all of you.",
                            w -> w.travel("crocus_fields").crates("Save the proof from the fire").seal("Relic of the Dark Guilds", "minecraft:echo_shard").mage(9, "Partner in Crime", true))));

    static int stories(int tier) {
        return TALES.get(tier).size();
    }

    /** Fills in one job; {@link QuestGen} adds its id. */
    static JsonObject request(Random r, int place, long count) {
        int tier = tierOf(place);
        var tales = TALES.get(tier);
        var tale = tales.get(Math.floorMod(count + CouncilMissions.spot(place) % EACH * (tales.size() / 2), tales.size()));
        boolean back = tier == REDEMPTION;
        return SceneWork.request(tale, back ? "THE WAY BACK. Finish this as Guild Master and your guild is lawful again. " : "DARK JOB. ", r, CouncilMissions.band(place),
                tier >= 2 ? 3 : 2, back ? 1 : 1.2 + .1 * tier, back || tier == 0 ? "" : tier == 1 ? "rare" : "epic");
    }
}
