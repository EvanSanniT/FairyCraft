package com.arcaneguilds.quest;

import com.arcaneguilds.quest.SceneWork.Tale;

import com.google.gson.JsonObject;

import java.util.List;
import java.util.Random;

/**
 * What members of the Magic Council do instead of the requests on the boards (Evan, Dec 25 2026: "creative too"): cases to
 * solve, prisoners to deliver, dark guilds to walk into in disguise, relics to seal, people to bring in alive. Every rank of
 * the Council has missions of its own; members also see those of the ranks below. {@link QuestGen} decides when they go up,
 * {@link QuestScenes} plays the special steps. Each mission is there in every strength, and a member is shown their own.
 */
public final class CouncilMissions {
    private CouncilMissions() {}

    /** Recruit, Rune Knight, Captain, Council Member. */
    public static final int TIERS = 4;
    /** How many missions of a rank are up at the same time. */
    static final int EACH = 2;
    /** How often a place gets a new one, in minutes. */
    static final int PERIOD = 90;
    static final int PLACES = TIERS * EACH * QuestGen.BANDS.length;

    static int tierOf(int place) {
        return place / QuestGen.BANDS.length / EACH;
    }

    /** Which of a rank's missions: those of every strength go up together. */
    static int spot(int place) {
        return place / QuestGen.BANDS.length;
    }

    static int band(int place) {
        return place % QuestGen.BANDS.length;
    }

    /** The strength that suits a power rating: the highest that isn't far above it. */
    static int bandFor(int rating) {
        int b = 0;
        while (b + 1 < QuestGen.BANDS.length && QuestGen.BANDS[b + 1] <= rating * 1.1) b++;
        return b;
    }

    /** The rank a mission is for by its full id, or -1 for every other quest. */
    public static int tier(String id) {
        int place = QuestGen.council(id);
        return place < 0 ? -1 : tierOf(place);
    }

    /** Whether a member of this rank and rating is shown a mission. */
    static boolean shown(String id, int rank, int rating) {
        int place = QuestGen.council(id);
        return place >= 0 && tierOf(place) <= rank && band(place) == bandFor(rating);
    }

    private static final List<List<Tale>> TALES = List.of(
            List.of(        // Recruit
                    new Tale("The Missing Medal", "Mayor of Magnolia", "The medal of the harvest festival is gone, and three people had a key. Find out who it was, and don't arrest the wrong one.", "Case closed. The festival has its medal back.",
                            w -> w.solve("the missing medal").arrest(1, "Catch the thief")),
                    new Tale("Riot Duty", "Rune Knight Captain", "Two guilds disagree about who won the Magic Cup, and the losers are throwing barrels. Calm them down. Alive, please.", "Quiet again. The barrels are being repaired.",
                            w -> w.arrest(4, "Bring in the rioters alive")),
                    new Tale("The Talkative Prisoner", "Prison Warden", "One prisoner, one wagon, one road. How hard can it be? Don't believe a word of what you hear on the way.", "One prisoner, delivered. That is more than the last recruit managed.",
                            w -> w.escort("Talkative Swindler")),
                    new Tale("Burning Evidence", "Council Prosecutor", "Smugglers know that we are coming, and somebody has already bought lamp oil. Get there first.", "Enough paper to keep the judges awake for a month.",
                            w -> w.crooks(3, "Beat the smugglers at the door").crates("Save the evidence from the fire")),
                    new Tale("Somebody Left the Door Open", "Prison Warden", "Three convicts walked out through the front door of the prison. In broad daylight. Bring them back before the newspaper hears of it.", "All three? The door has a lock now. It was cheap.",
                            w -> w.travel("clover_hills").arrest(3, "Bring back the escaped convicts"))),
            List.of(        // Rune Knight
                    new Tale("The Hooded Guest", "Council Spymaster", "A dark guild is hiring. Put on a hood, walk into the camp and take what they are planning. Nobody may see who you are.", "Three plans, and they still don't know. Excellent.",
                            w -> w.travel("oshibana_woods").sneak("Take the plans from the camp unseen")),
                    new Tale("The Poisoned Banquet", "Crocus Castle", "The whole banquet fell asleep in the soup, and a crown is missing. Three guests stayed awake. One of them mixed the soup.", "The guests are awake, and very embarrassed.",
                            w -> w.solve("the poisoned soup").alive(13, "Master Poisoner")),
                    new Tale("Black Market Night", "Council Prosecutor", "Tonight the black market sells things that should not exist. Break it up, save the goods from the fire, and bring in the seller.", "The market is closed for good. Until next month, I fear.",
                            w -> w.travel("crocus_fields").crooks(4, "Beat the market's guards").crates("Save the banned goods from the fire").alive(8, "Black Market Dealer")),
                    new Tale("The Flute Nobody May Play", "Archive of Crocus", "A flute lies in a ruin, and everybody who hears it falls down. It has begun to play by itself. Seal it.", "Silence. Lovely, lovely silence.",
                            w -> w.find("ruin", "Search a ruin in the wilds for the way to the flute").seal("Cursed Flute", "minecraft:bone")),
                    new Tale("The Long Road to the Cells", "Prison Warden", "This prisoner knows the names of forty dark mages, and forty dark mages know that. Expect company.", "They sing like a bird. We have ordered forty beds.",
                            w -> w.travel("clover_canyonlands").escort("Dark Guild Bookkeeper").mage(7, "Hired Shadow", false))),
            List.of(        // Captain
                    new Tale("Break Out at the Black Cells", "Magic Council", "The strongest prison of Fiore has a hole in the wall, and the worst of the worst went through it. Take your squad.", "Every bed is taken again. Well led, Captain.",
                            w -> w.travel("ashen_wastes").arrest(5, "Bring back the convicts of the Black Cells").mage(12, "Architect of the Escape", true)),
                    new Tale("Two Faces", "Council Spymaster", "A dark guild knows our plans before we do. Get their letters, then find out who writes them.", "One of our own. It always hurts. Thank you.",
                            w -> w.sneak("Take the letters from the camp unseen").solve("the traitor").alive(9, "Two-Faced Clerk")),
                    new Tale("The Book of the Demon", "Archive of Crocus", "Somebody opened a book that was chained shut for a reason. What is on page one is already outside.", "Chained again. With more chains.",
                            w -> w.travel("moonlit_glade").seal("Demon's Book", "minecraft:enchanted_book").giant(5, "Demon of Page One", "C02F2F")),
                    new Tale("The Siege of the Masked Guild", "Magic Council", "They wear masks, they have walls, and they have hostages. You have a squad. Go.", "The masks are off, and the hostages are home.",
                            w -> w.travel("worth_woodsea").crooks(5, "Break the outer guard").crooks(4, "Break the inner guard").mage(11, "Master of the Masked Guild", true))),
            List.of(        // Council Member
                    new Tale("The Trial of the Dark Master", "Chair of the Magic Council", "A dark guild's master wants a trial, because no judge has dared to hold one. Bring them in, and bring them all the way.", "Guilty of everything. The judge held your gaze, not theirs.",
                            w -> w.travel("ashen_wastes").alive(7, "Dark Master").escort("Dark Master in Chains").crooks(5, "Beat back the last rescue")),
                    new Tale("The Weapon Under the Sand", "Chair of the Magic Council", "Four hundred years ago the Council buried a weapon and burned the map. Someone drew a new one.", "Buried deeper. This time nobody drew anything. Right?",
                            w -> w.travel("desierto").find("deep", "Go deep underground, below height -20").seal("Weapon of the Old War", "minecraft:netherite_scrap").giant(7, "Guardian of the Old War", "E0B030")),
                    new Tale("A Traitor at the Table", "Chair of the Magic Council", "Nine chairs, eight friends. Someone at our own table sells us, and only you were away when it happened.", "Eight chairs, eight friends. Sit down, please.",
                            w -> w.solve("the traitor at the table").mage(9, "Traitor's Bodyguard", false).alive(12, "Traitor of the Council")),
                    new Tale("One Night, Three Guilds", "Chair of the Magic Council", "Three dark guilds meet to become one. They must not wake up tomorrow as an army.", "Three guilds, one night. The history books will not believe it.",
                            w -> w.travel("moonlit_glade").sneak("Take the treaty of the three guilds").crooks(5, "Beat the guards of the meeting").crates("Save the member lists from the fire").mage(13, "Voice of the Three Guilds", true))));

    static int stories(int tier) {
        return TALES.get(tier).size();
    }

    /** Fills in one mission; {@link QuestGen} adds its id. */
    static JsonObject request(Random r, int place, long count) {
        int tier = tierOf(place), band = band(place);
        var tales = TALES.get(tier);
        // The two of a rank take turns through the list, half a list apart, so they are never the same.
        var tale = tales.get(Math.floorMod(count + spot(place) % EACH * (tales.size() / 2), tales.size()));
        double extra = 1.1 + .1 * tier;
        return SceneWork.request(tale, "COUNCIL MISSION. ", r, band, tier >= 2 ? 3 : 2, extra, tier < 2 ? "" : tier == 2 ? "rare" : "epic");
    }
}
