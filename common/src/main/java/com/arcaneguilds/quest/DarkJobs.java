package com.arcaneguilds.quest;

import com.arcaneguilds.quest.SceneWork.Tale;

import com.google.gson.JsonObject;

import java.util.List;
import java.util.Random;

/**
 * What a dark guild finds on its board (Evan, Dec 25 2026): safes to crack, goods to smuggle past patrols, friends to free,
 * raids on the Rune Knights. They work like the requests of other guilds, "you're just the bad guy": new ones at random times,
 * rare ones, and S-rank ones for S-Class mages. The more infamous the guild, the bigger the jobs. They are made of
 * {@link QuestScenes} and there in every strength. The way back to the law is for the Guild Master only.
 */
public final class DarkJobs {
    private DarkJobs() {}

    /** Small, serious and grand jobs; then the way back; then the S-rank ones. */
    public static final int REDEMPTION = 3, SRANK = 4;
    /** What hangs in each of the nine places of a board, and so how many of a size are up at a time in every strength. */
    private static final int[] SPOTS = {0, 0, 0, 1, 1, 1, 2, 2, REDEMPTION};
    /** The places of jobs in every strength, and with the S-rank ones after them. */
    static final int PLACES = 9 * QuestGen.BAND_COUNT, ALL = PLACES + SRankQuests.PLACES;

    static int tierOf(int place) {
        return place >= PLACES ? SRANK : SPOTS[CouncilMissions.spot(place)];
    }

    /** The first place of a size. */
    static int first(int tier) {
        if (tier == SRANK) return PLACES;
        int spot = 0;
        while (SPOTS[spot] != tier) spot++;
        return spot * QuestGen.BANDS.length;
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

    /**
     * Whether a dark guild's member is shown a job: up to what their guild is trusted with, in their own strength, one easier
     * and one harder. S-rank jobs only need an S-Class mage.
     */
    public static boolean offered(String id, int most, boolean master, int rating) {
        int place = QuestGen.dark(id);
        if (place < 0) return false;
        if (tierOf(place) == SRANK) return place - PLACES == SRankQuests.place(rating);
        int off = Math.abs(CouncilMissions.band(place) - CouncilMissions.bandFor(rating));
        return tierOf(place) == REDEMPTION ? master && off == 0 : tierOf(place) <= most && off <= 1;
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
                            w -> w.knights(3, "Beat the guards of the coach").vault("Open the strongbox")),
                    new Tale("Protection Money", "Debt Collector", "The market of Onibus hasn't paid us this month. The stallholders hired guards instead, which is the wrong answer.", "They pay for two months now. See how easy that was?",
                            w -> w.knights(3, "Beat the guards the market hired").crates("Grab what the stalls owe us")),
                    new Tale("The Wedding Crasher", "Masked Client", "A rich family marries tonight, and the presents are kept in a locked room. You are not on the guest list. Go anyway.", "Forty silver spoons! Who needs forty spoons?",
                            w -> w.steal("Take the seating plan unseen").vault("Open the room with the presents")),
                    new Tale("Fake Fire, Real Loot", "Retired Pickpocket", "Shout fire at the lacrima store and everybody runs out. You run in.", "Nobody was hurt, except the owner's feelings.",
                            w -> w.crates("Grab the lacrima while they look for the fire").knights(2, "Beat the guards who came back")),
                    new Tale("Teach the Hero a Lesson", "Sore Loser", "Some shining hero stopped my robbery and signed autographs afterwards. Ruin their day.", "They cried? In front of the fans? Oh, thank you.",
                            w -> w.travel("clover_hills").mage(5, "Local Hero", false))),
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
                            w -> w.travel("oshibana_woods").crooks(5, "Beat the rival guild's lookouts").vault("Open the vault they stole")),
                    new Tale("The Bribe That Didn't Work", "Voice Behind the Curtain", "One judge can't be bought. Fine. Then the witness statements will have to disappear, all of them, tonight.", "No statements, no trial. The judge is furious.",
                            w -> w.travel("crocus_fields").steal("Take the witness statements unseen").knights(3, "Beat the court guards")),
                    new Tale("Hijack the Night Train", "Railway Bandit", "The night train carries wages for the whole east, and its guards play cards in the last carriage. Deal yourself in.", "Full house. Get it? Because of the cards.",
                            w -> w.travel("oshibana_woods").knights(4, "Beat the train guards").vault("Open the wage safe")),
                    new Tale("Break the Honest Guild", "Masked Client", "A lawful guild took our territory with smiles and free soup. Send their best mage home on a stretcher, and take the soup.", "It is good soup. We may keep the cook.",
                            w -> w.travel("worth_woodsea").knights(4, "Beat the guild's lookouts").mage(10, "Pride of the Honest Guild", false).crates("Take everything they own")),
                    new Tale("Poison for the Watchtower", "Poison Alchemist", "The watchtower on the coast road sees every ship we send. I made something for their stew. Deliver it.", "They will sleep for three days. The ships need two.",
                            w -> w.smuggle("Sleeping Poison", "minecraft:fermented_spider_eye").steal("Take the signal codes unseen"))),
            List.of(        // Grand
                    new Tale("The Vault of the Magic Council", "Voice Behind the Curtain", "Nobody has ever robbed the Magic Council. The guard plans are in a camp, the vault is in the ashes, and its warden hasn't slept since the last war.", "They will never admit it happened. Which makes it even better.",
                            w -> w.travel("ashen_wastes").steal("Take the guard plans unseen").vault("Open the Council's vault").captain("Warden of the Vault", true)),
                    new Tale("The Crown, for One Night", "Black Market Broker", "A collector wants to wear the crown of Fiore. Just once, at home, in front of the mirror. They pay very well.", "It didn't fit. They cried. We keep the money.",
                            w -> w.travel("crocus_fields").knights(4, "Beat the palace guards").vault("Open the crown's case").smuggle("Crown of Fiore", "minecraft:golden_helmet").captain("Commander of the Palace Guard", true)),
                    new Tale("War on the Rune Knights", "Voice Behind the Curtain", "They have burned three of our camps. Tonight they learn what that costs. Leave nobody standing, and let them talk about it.", "They are talking about it. All of Fiore is.",
                            w -> w.travel("worth_woodsea").knights(5, "Break through the camp's outer ring").knights(4, "Beat the captain's own guard").captain("Captain of the Border Camp", true)),
                    new Tale("The Great Escape", "Masked Client", "The master of a fallen guild rots in the Black Cells and still has friends. You are the friends.", "A legend walks free. Remember who opened the door.",
                            w -> w.travel("moonlit_glade").knights(4, "Beat the guards at the gate").free("Master of a Fallen Guild").captain("Warden of the Black Cells", true)),
                    new Tale("Kidnap the Witness", "Voice Behind the Curtain", "One mage saw all our faces and will speak in court tomorrow, behind a wall of Rune Knights. Make it a short wall.", "The witness lives by the sea now, and has forgotten everything. Expensive, but clean.",
                            w -> w.travel("clover_canyonlands").knights(5, "Break the wall of Rune Knights").free("Terrified Witness").captain("Commander of the Court Guard", true)),
                    new Tale("Burn the Dark List", "Voice Behind the Curtain", "The Council keeps a list of every dark guild in Fiore. Without the list there are no dark guilds, only guilds.", "We are innocent, all of us! Until they write a new one.",
                            w -> w.travel("crocus_fields").steal("Take the archive keys unseen").vault("Open the archive").captain("Keeper of the Dark List", true)),
                    new Tale("Wake the Beast", "Black Market Broker", "The Rune Knights keep a chained monster under their fort. Break the chains, step aside, and finish what it leaves.", "The fort is mostly a hole now. A profitable hole.",
                            w -> w.travel("ashen_wastes").knights(5, "Beat the guards of the pit").crates("Break into the fort's stores").giant(6, "Chained Monster", "8A4AC0"))),
            List.of(        // The way back
                    new Tale("The Way Back", "Chair of the Magic Council", "You want your name back. Then help us: bring us the papers of your old friends, and then your old friends.", "Your guild's name is struck from the dark list. Don't make me write it again.",
                            w -> w.travel("oshibana_woods").sneak("Take the papers from the camp unseen").arrest(4, "Bring in your old friends alive").mage(7, "Envoy of the Dark Guilds", true)),
                    new Tale("The Last Debt", "Chair of the Magic Council", "Your partners sell a relic tonight that could burn a town. Save the proof, lock the relic away, and stand between them and the door.", "Paid in full. Welcome back to the light, all of you.",
                            w -> w.travel("crocus_fields").crates("Save the proof from the fire").seal("Relic of the Dark Guilds", "minecraft:echo_shard").mage(9, "Partner in Crime", true))));

    /** S-rank jobs: for S-Class mages, then for Prestige I to V. */
    private static final List<List<Tale>> GREAT = List.of(
            List.of(
                    new Tale("The Heist of the Century", "Black Market Broker", "The royal mint of Crocus moves its gold once in a hundred years. It is tonight, and half the army walks beside it.", "Count it again. I like the sound.",
                            w -> w.travel("crocus_fields").knights(6, "Beat the escort of the gold").vault("Open the royal strongbox").captain("Marshal of the Mint", true)),
                    new Tale("The Hero Must Fall", "Voice Behind the Curtain", "There is a hero whose face is on lunch boxes. While they stand, nobody fears us. Bring them down where everybody can see.", "The lunch boxes are half price now.",
                            w -> w.travel("clover_hills").knights(5, "Beat the knights who guard the hero").mage(11, "Hero on the Lunch Box", true)),
                    new Tale("Raid on the Prison Ship", "Captain of the Black Ship", "Thirty of our people sail to the island prison tonight. Ships sink. People swim. Knights in armour don't.", "Thirty towels, please. And soup.",
                            w -> w.travel("tenrou_jungle").knights(6, "Take the deck").free("First of the Thirty").captain("Captain of the Prison Ship", true))),
            List.of(
                    new Tale("Blackout in Crocus", "Voice Behind the Curtain", "One great lacrima lights the whole capital. Without it nobody sees a thing, and we have such long shopping lists.", "So quiet. So dark. So profitable.",
                            w -> w.travel("crocus_fields").steal("Take the plans of the light works unseen").crates("Pull the lacrima out").mage(8, "Keeper of the Great Light", true)),
                    new Tale("The Traitor's Last Dance", "Voice Behind the Curtain", "One of our own sold us to the Council and hides in the woods behind their best squad. Nobody sells us twice.", "And that is why the others are so polite.",
                            w -> w.travel("oshibana_woods").knights(7, "Beat the squad that guards the traitor").mage(6, "Traitor", true)),
                    new Tale("A Storm in a Bottle", "Black Market Broker", "The weather mages of the canyon bottle storms to keep them away from towns. I have a buyer who wants the opposite.", "Careful with the cork. CAREFUL WITH THE CORK.",
                            w -> w.travel("clover_canyonlands").vault("Open the storm cellar").smuggle("Bottled Storm", "minecraft:heart_of_the_sea").mage(2, "Master of the Storm Cellar", true))),
            List.of(
                    new Tale("The Sunken Treasury", "Captain of the Black Ship", "The Council drowned its darkest treasures on purpose. I have a map, a boat and very little shame.", "Cursed? All of it? Then it is worth double.",
                            w -> w.travel("tenrou_jungle").steal("Take the diving charts unseen").vault("Open the sunken treasury").giant(4, "Guardian of the Deep Vault", "3AA0D0")),
                    new Tale("Fall of the Holy Order", "Voice Behind the Curtain", "An order of white knights swore to end every dark guild by winter. It is autumn. Be early.", "Winter will be lovely this year.",
                            w -> w.travel("hakobe_snowfields").knights(8, "Storm the order's camp").captain("Sword of the Order", false).captain("Grand Master of the Holy Order", true)),
                    new Tale("Steal the Magic Cup", "Sore Loser", "They never let us enter the Magic Cup. So we take the cup, the prize money, and the champion's pride.", "It holds four litres. We checked.",
                            w -> w.travel("crocus_fields").knights(6, "Beat the stadium guard").vault("Open the trophy room").mage(5, "Champion of the Cup", true))),
            List.of(
                    new Tale("March on the Border Forts", "Voice Behind the Curtain", "Three forts hold the mountain road. Tonight they hold it against us, and tomorrow they don't hold it at all.", "Three flags. I shall have a coat made.",
                            w -> w.travel("hakobe_snowfields").knights(8, "Take the first fort").captain("Commander of the Second Fort", false).knights(8, "Take the last fort").captain("Lord of the Mountain Road", true)),
                    new Tale("The Forbidden Page", "Black Market Broker", "One page of a black book is locked away under the Council's oldest school. Even I don't want to read it. I only want to sell it.", "It whispered to me. I sold it at once.",
                            w -> w.travel("lacrima_vale").steal("Take the headmaster's keys unseen").vault("Open the forbidden shelf").mage(9, "Guardian of the Forbidden Shelf", true)),
                    new Tale("Free the Calamity", "Voice Behind the Curtain", "The Council sealed something long ago and is very proud of the seal. Break it. Then beat what comes out, so that it knows who is master.", "It kneels. Good. Give it a room.",
                            w -> w.travel("ashen_wastes").knights(7, "Beat the guards of the seal").crates("Break the seal stones").giant(7, "Sealed Calamity", "C02F2F"))),
            List.of(
                    new Tale("Siege of the White Keep", "Voice Behind the Curtain", "No dark guild has ever taken the White Keep. The last nine that tried are listed on its gate. Take the gate as well.", "Hang the gate over my fireplace.",
                            w -> w.travel("clover_canyonlands").knights(9, "Break the outer wall").captain("Shield of the Keep", false).captain("Spear of the Keep", false).captain("Lord of the White Keep", true)),
                    new Tale("The Crown of Shadows", "Black Market Broker", "Five rulers of the underworld share one crown, a week each. The Council caught it. We want it back, and it is our week.", "It fits you. Don't get used to it.",
                            w -> w.travel("moonlit_glade").steal("Take the guards' watch list unseen").vault("Open the black case").smuggle("Crown of Shadows", "minecraft:netherite_helmet").captain("Hunter of the Five", true)),
                    new Tale("Every Prison at Once", "Voice Behind the Curtain", "One prison is a crime. All of them in one night is a legend. Start here, and don't stop to sleep.", "The streets are full of old friends!",
                            w -> w.travel("worth_woodsea").knights(9, "Storm the great prison").free("Oldest Prisoner in Fiore").captain("Warden of Every Prison", true))),
            List.of(
                    new Tale("The Night the Law Fell", "Voice Behind the Curtain", "The ten best officers of the Council meet in one hall, once a year. The door has one key, and now you have it.", "Who makes the rules tomorrow? We do.",
                            w -> w.travel("crocus_fields").knights(10, "Beat the honour guard").captain("First of the Ten", false).captain("Second of the Ten", false).captain("Judge of the Ten", true)),
                    new Tale("The Heart of the Continent", "Black Market Broker", "Under the ash beats a lacrima as old as the land. Whoever holds it owns the magic of half a continent. Hold it. For me.", "It beats faster when you lie. How awkward.",
                            w -> w.travel("ashen_wastes").knights(9, "Beat the keepers of the heart").vault("Open the oldest vault").giant(8, "Guardian of the Heart", "E0B030")),
                    new Tale("End of the Shining Guild", "Voice Behind the Curtain", "One guild stands between us and all of Fiore, and children sing songs about it. Give them a sad song.", "I heard the song. It is very catchy.",
                            w -> w.travel("clover_hills").knights(9, "Break through the guild's defenders").mage(0, "First Star of the Guild", false).mage(1, "Second Star of the Guild", false).mage(11, "Master of the Shining Guild", true))));

    static int stories(int tier) {
        return TALES.get(tier).size();
    }

    /** What a job is called on its paper. */
    private static final List<String> MARKS = List.of("SMALL JOB. ", "SERIOUS JOB. ", "GRAND JOB. ", "THE WAY BACK. Finish this as Guild Master and your guild is lawful again. ");
    private static final List<String> SATCHELS = List.of("", "rare", "epic", "legendary");

    /** Fills in one job; {@link QuestGen} adds its id. A rare one pays better and hides a better satchel. */
    static JsonObject request(Random r, int place, long count, boolean rare) {
        int tier = tierOf(place);
        if (tier == SRANK) return great(r, place - PLACES, count);
        boolean back = tier == REDEMPTION;
        // one in four is a written story, the others are made up from scratch and never end
        if (!back && r.nextInt(4) > 0) return paper(DarkDeeds.make(r, tier), r, place, rare);
        // the strengths side by side on one board shouldn't tell the same story
        int spot = (place - first(tier)) / QuestGen.BANDS.length;
        return paper(story(tier, count + (back ? 0 : spot * 3L + CouncilMissions.band(place))), r, place, rare);
    }

    static Tale story(int tier, long count) {
        var tales = TALES.get(tier);
        return tales.get(Math.floorMod(count, tales.size()));
    }

    static JsonObject paper(Tale tale, Random r, int place, boolean rare) {
        int tier = tierOf(place);
        boolean back = tier == REDEMPTION;
        return SceneWork.request(tale, (rare ? "RARE JOB. " : "") + MARKS.get(tier), r, CouncilMissions.band(place),
                tier >= 2 ? 3 : 2, back ? 1 : rare ? 1.6 : 1.2 + .1 * tier, back ? "" : SATCHELS.get(tier + (rare ? 1 : 0)));
    }

    /** An S-rank job: {@code at} is its place among the S-rank quests, with their ratings and rewards. */
    private static JsonObject great(Random r, int at, long count) {
        var tales = GREAT.get(SRankQuests.tierOf(at));
        int rating = SRankQuests.rating(at);
        var q = SceneWork.request(tales.get(Math.floorMod(count, tales.size())), "S-RANK JOB. ", r, CouncilMissions.bandFor(rating), 3, 1, "");
        q.addProperty("rating", rating);
        q.add("rewards", SRankQuests.rewards(at));
        return q;
    }
}
