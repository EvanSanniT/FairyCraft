package com.arcaneguilds.quest;

import com.arcaneguilds.quest.SceneWork.Tale;

import com.google.gson.JsonObject;

import java.util.List;
import java.util.Random;

/**
 * What members of the Magic Council do instead of the requests on the boards (Evan, Dec 25 2026: "creative too"): cases to
 * solve, prisoners to deliver, dark guilds to walk into in disguise, relics to seal, people to bring in alive. Every rank of
 * the Council has missions of its own; members also see those of the ranks below. They never run out ({@link CouncilDeeds}),
 * and some are rare or S-rank, as on the guilds' boards. {@link QuestGen} decides when they go up, {@link QuestScenes} plays
 * the special steps.
 */
public final class CouncilMissions {
    private CouncilMissions() {}

    /** Recruit, Rune Knight, Captain, Council Member; then the S-rank missions, for S-Class mages of any rank. */
    public static final int TIERS = 4, SRANK = TIERS;
    /** How many missions of a rank are up at the same time. */
    static final int EACH = 2;
    /** How often a place gets a new one, in minutes. */
    static final int PERIOD = 90;
    /** The places of missions in every strength, and with the S-rank ones after them. */
    static final int PLACES = TIERS * EACH * QuestGen.BAND_COUNT, ALL = PLACES + SRankQuests.PLACES;

    static int tierOf(int place) {
        return place >= PLACES ? SRANK : place / QuestGen.BANDS.length / EACH;
    }

    /** Which of the missions of all ranks, whatever its strength. */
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

    /** Whether a member of this rank and rating is shown a mission: in their own strength, one easier and one harder. S-rank missions only need an S-Class mage. */
    static boolean shown(String id, int rank, int rating) {
        int place = QuestGen.council(id);
        if (place < 0) return false;
        if (tierOf(place) == SRANK) return place - PLACES == SRankQuests.place(rating);
        return tierOf(place) <= rank && Math.abs(band(place) - bandFor(rating)) <= 1;
    }

    /** Whether chat tells an officer about a new mission: special ones, and the others in their own strength. */
    static boolean news(String id, int rank, int rating) {
        return shown(id, rank, rating) && (tier(id) == SRANK || QuestGen.rare(id) || band(QuestGen.council(id)) == bandFor(rating));
    }

    private static final List<List<Tale>> MORE = List.of(CouncilTales.RECRUIT, CouncilTales.KNIGHT, CouncilTales.CAPTAIN, CouncilTales.MEMBER);
    private static final List<List<Tale>> TALES = List.of(
            List.of(        // Recruit
                    new Tale("The Missing Medal", "Mayor of Rosehaven", "The medal of the harvest festival is gone, and three people had a key. Find out who it was, and don't arrest the wrong one.", "Case closed. The festival has its medal back.",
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
                    new Tale("The Poisoned Banquet", "Kingsbloom Castle", "The whole banquet fell asleep in the soup, and a crown is missing. Three guests stayed awake. One of them mixed the soup.", "The guests are awake, and very embarrassed.",
                            w -> w.solve("the poisoned soup").alive(13, "Master Poisoner")),
                    new Tale("Black Market Night", "Council Prosecutor", "Tonight the black market sells things that should not exist. Break it up, save the goods from the fire, and bring in the seller.", "The market is closed for good. Until next month, I fear.",
                            w -> w.travel("crocus_fields").crooks(4, "Beat the market's guards").crates("Save the banned goods from the fire").alive(8, "Black Market Dealer")),
                    new Tale("The Flute Nobody May Play", "Archive of Kingsbloom", "A flute lies in a ruin, and everybody who hears it falls down. It has begun to play by itself. Seal it.", "Silence. Lovely, lovely silence.",
                            w -> w.find("ruin", "Search a ruin in the wilds for the way to the flute").seal("Cursed Flute", "minecraft:bone")),
                    new Tale("The Long Road to the Cells", "Prison Warden", "This prisoner knows the names of forty dark mages, and forty dark mages know that. Expect company.", "They sing like a bird. We have ordered forty beds.",
                            w -> w.travel("clover_canyonlands").escort("Dark Guild Bookkeeper").mage(7, "Hired Shadow", false))),
            List.of(        // Captain
                    new Tale("Break Out at the Black Cells", "Magic Council", "The strongest prison of Brightmarch has a hole in the wall, and the worst of the worst went through it. Take your squad.", "Every bed is taken again. Well led, Captain.",
                            w -> w.travel("ashen_wastes").arrest(5, "Bring back the convicts of the Black Cells").mage(12, "Architect of the Escape", true)),
                    new Tale("Two Faces", "Council Spymaster", "A dark guild knows our plans before we do. Get their letters, then find out who writes them.", "One of our own. It always hurts. Thank you.",
                            w -> w.sneak("Take the letters from the camp unseen").solve("the traitor").alive(9, "Two-Faced Clerk")),
                    new Tale("The Book of the Demon", "Archive of Kingsbloom", "Somebody opened a book that was chained shut for a reason. What is on page one is already outside.", "Chained again. With more chains.",
                            w -> w.travel("moonlit_glade").seal("Demon's Book", "minecraft:enchanted_book").giant(5, "Demon of Page One", "C02F2F")),
                    new Tale("The Siege of the Masked Guild", "Magic Council", "They wear masks, they have walls, and they have hostages. You have a squad. Go.", "The masks are off, and the hostages are home.",
                            w -> w.travel("worth_woodsea").crooks(5, "Break the outer guard").crooks(4, "Break the inner guard").mage(11, "Master of the Masked Guild", true))),
            List.of(        // Council Member
                    new Tale("The Trial of the Dark Master", "Chair of the Magic Council", "A dark guild's master wants a trial, because no judge has dared to hold one. Bring them in, and bring them all the way.", "Guilty of everything. The judge held your gaze, not theirs.",
                            w -> w.travel("ashen_wastes").alive(7, "Dark Master").escort("Dark Master in Chains").crooks(5, "Beat back the last rescue")),
                    new Tale("The Weapon Under the Sand", "Chair of the Magic Council", "Four hundred years ago the Council buried a weapon and burned the map. Someone drew a new one.", "Buried deeper. This time nobody drew anything. Right?",
                            w -> w.travel("desierto").find("deep", "Go down into the Abandoned Lacrima Mine, or below height -20 in the wilds").seal("Weapon of the Old War", "minecraft:netherite_scrap").giant(7, "Guardian of the Old War", "E0B030")),
                    new Tale("A Traitor at the Table", "Chair of the Magic Council", "Nine chairs, eight friends. Someone at our own table sells us, and only you were away when it happened.", "Eight chairs, eight friends. Sit down, please.",
                            w -> w.solve("the traitor at the table").mage(9, "Traitor's Bodyguard", false).alive(12, "Traitor of the Council")),
                    new Tale("One Night, Three Guilds", "Chair of the Magic Council", "Three dark guilds meet to become one. They must not wake up tomorrow as an army.", "Three guilds, one night. The history books will not believe it.",
                            w -> w.travel("moonlit_glade").sneak("Take the treaty of the three guilds").crooks(5, "Beat the guards of the meeting").crates("Save the member lists from the fire").mage(13, "Voice of the Three Guilds", true))));

    static int stories(int tier) {
        return TALES.get(tier).size() + MORE.get(tier).size();
    }

    /** S-rank missions: for S-Class mages, then for Prestige I to V. */
    private static final List<List<Tale>> GREAT = List.of(
            List.of(
                    new Tale("The Night of the Long Chains", "Prison Warden", "Every prison in Brightmarch was opened at the same minute, by the same hand. Bring back the worst of them, and then the hand.", "Every cell is full, and every key is new.",
                            w -> w.travel("ashen_wastes").arrest(6, "Bring back the worst of the worst").alive(12, "Hand That Opened the Doors").mage(7, "Voice Behind the Escape", true)),
                    new Tale("The King Who Wasn't", "Kingsbloom Castle", "The king has given three strange orders today, and his dog growls at him. One of three people at court knows why.", "The real king was in the pantry the whole time. He is fine. The pantry isn't.",
                            w -> w.travel("crocus_fields").solve("the king's strange orders").arrest(2, "Arrest the helpers at court").mage(12, "Face of the King", true)),
                    new Tale("Lullaby for a Demon", "Archive of Kingsbloom", "Under the glade sleeps something that has never been awake for more than an hour. The last time cost us a city.", "Sleep well. Sleep very, very well.",
                            w -> w.travel("moonlit_glade").crooks(6, "Beat those who came to wake it").seal("Cradle of the Demon", "minecraft:sculk_catalyst").giant(6, "Sleeper under the Glade", "C02F2F"))),
            List.of(
                    new Tale("The Guild That Never Was", "Council Spymaster", "A dark guild is on no list, has no name and sits in every town. We have found one door. Go through it.", "Forty names, forty warrants. You have no idea what you have done. Well done.",
                            w -> w.travel("oshibana_woods").sneak("Take the book of names unseen").crooks(6, "Fight your way out").mage(7, "Guild Master Without a Name", true)),
                    new Tale("The Trial That Burned", "Judge of the High Court", "Somebody set fire to the court in the middle of the verdict. Save the files, find the one who did it, and finish the trial.", "Guilty. I have waited a week to say that.",
                            w -> w.travel("clover_hills").crates("Save the court files from the fire").solve("the fire in the courtroom").alive(0, "Fire Mage in the Gallery").crooks(6, "Beat the friends of the accused")),
                    new Tale("Storm over the Black Fleet", "Harbour Watch of Saltmere", "Twelve ships under black sails, and one captain who has sworn to burn the harbour. Meet them on the beach.", "Twelve ships less. The fish are very interested.",
                            w -> w.travel("tenrou_jungle").crooks(7, "Beat the first landing").crooks(6, "Beat the second landing").mage(3, "Admiral of the Black Fleet", true))),
            List.of(
                    new Tale("The Weapon That Chose a Master", "Chair of the Magic Council", "A weapon of the old war has woken and picked somebody to carry it. They were a baker. They aren't any more.", "The baker is a baker again. The bread is still a little threatening.",
                            w -> w.travel("desierto").crooks(6, "Beat those who follow the weapon").mage(5, "Bearer of the Old Weapon", true).seal("Weapon That Chooses", "minecraft:netherite_sword")),
                    new Tale("Nine Empty Chairs", "Night Clerk of the Council", "All nine members of the Council vanished on the same evening. I only came to water the plants. Please find them.", "All nine are back. Nobody has thanked me for the plants.",
                            w -> w.travel("lacrima_vale").solve("the nine empty chairs").crooks(7, "Storm the hideout").escort("Oldest of the Nine").mage(9, "Collector of Judges", true)),
                    new Tale("The Beast Under the Rails", "Railway Police", "Three trains went into the tunnel and none came out. The tunnel has grown teeth.", "All trains on time. All passengers a little pale.",
                            w -> w.travel("clover_canyonlands").find("deep", "Go down into the Abandoned Lacrima Mine, or below height -20 in the wilds").crooks(6, "Beat the ones who feed it").giant(4, "Tunnel with Teeth", "8A4AC0"))),
            List.of(
                    new Tale("The Alliance Breaks Tonight", "Chair of the Magic Council", "The great dark guilds have signed a treaty for the first time in history. Take the treaty, then take the ones who signed.", "The first alliance in history, and the shortest.",
                            w -> w.travel("moonlit_glade").sneak("Take the treaty unseen").alive(1, "First Who Signed").alive(0, "Second Who Signed").mage(11, "Third Who Signed", true)),
                    new Tale("The Prisoner in the Glass", "Archive of Kingsbloom", "Four hundred years ago the Council locked a mage into a mirror. Today the mirror was found empty.", "Back in the glass, and very rude about it.",
                            w -> w.travel("hakobe_snowfields").crooks(7, "Beat those who broke the glass").mage(1, "Mage out of the Mirror", true).seal("Empty Mirror", "minecraft:glass")),
                    new Tale("A City Held for Ransom", "Mayor of Rosehaven", "Somebody has buried five lacrimas under a city and asks for a crown. You have less than a minute for each, I'm afraid.", "Not one window broken! I had already written the speech.",
                            w -> w.travel("crocus_fields").crooks(6, "Break through to the lacrimas").crates("Pull the lacrimas out before they blow").alive(8, "One with the Fuse").mage(2, "One Who Wanted a Crown", true))),
            List.of(
                    new Tale("The Emperor of Thieves", "Council Prosecutor", "Every thief in Brightmarch pays a tenth to one person, and today that person moves house. It takes sixty carts. Stop them all.", "Sixty carts of proof. We shall be reading until spring.",
                            w -> w.travel("worth_woodsea").crooks(8, "Stop the carts").crates("Save the account books from the fire").alive(5, "Right Hand of the Emperor").mage(12, "Emperor of Thieves", true)),
                    new Tale("The Day Magic Stopped", "Archive of Kingsbloom", "All over the vale spells go out like candles. Something is drinking them, and it is still thirsty.", "I have just lit my pipe with a finger. You did it!",
                            w -> w.travel("lacrima_vale").seal("Well of Lost Spells", "minecraft:echo_shard").crooks(7, "Beat the priests of the well").giant(6, "Drinker of Magic", "3AA0D0")),
                    new Tale("Two Hundred Years of Lies", "Retired Inspector", "The one case I never solved. The culprit should be long dead. This morning they sent me a birthday card.", "Two hundred years! And I had their name on the first page.",
                            w -> w.travel("oshibana_woods").solve("the oldest case in the archive").crooks(7, "Beat the culprit's great-grandchildren").mage(12, "One Who Doesn't Age", true))),
            List.of(
                    new Tale("The Last Stand of the Law", "Chair of the Magic Council", "Every dark guild in Brightmarch marches on the same hill tonight, and the only one on that hill is you. We are on our way. We are very far away.", "We came as fast as we could. Is that all of them? By yourself?",
                            w -> w.travel("clover_hills").crooks(9, "Hold the hill").crooks(9, "Hold the hill again").alive(10, "Herald of the Dark Guilds").mage(11, "Warlord of the Dark Guilds", true)),
                    new Tale("The Door at the End of the World", "Archive of Kingsbloom", "In the ash stands a door with no house round it. It has been opened from the other side, about the width of a hand.", "Closed. Bolted. We have put a wardrobe in front of it.",
                            w -> w.travel("ashen_wastes").crooks(8, "Beat those who came through").seal("Door at the End of the World", "minecraft:crying_obsidian").giant(8, "Guardian of the Door", "E0B030")),
                    new Tale("The Judge of Judges", "Judge of the High Court", "Somebody passes sentence on us, one judge a night, and is always right about what we did. It has to stop. After that, we have to talk.", "They were right about me as well. I have resigned. You should apply.",
                            w -> w.travel("crocus_fields").solve("the sentences on the judges").sneak("Take the list of the next names unseen").alive(5, "Sword of the Judge").mage(9, "Judge of Judges", true))));

    /** What a rank's missions come with besides Jewel, and a rare one. */
    private static final List<String> SATCHELS = List.of("", "", "rare", "epic"), RARE = List.of("rare", "rare", "epic", "legendary");

    /** Fills in one mission; {@link QuestGen} adds its id. A rare one pays better and comes with a better satchel. */
    static JsonObject request(Random r, int place, long count, boolean rare) {
        int tier = tierOf(place);
        if (tier == SRANK) return SceneWork.great(GREAT.get(SRankQuests.tierOf(place - PLACES)), "S-RANK MISSION. ", r, place - PLACES, count);
        // one in three is a written story, the others are made up from scratch and never end
        if (r.nextInt(3) > 0) return paper(CouncilDeeds.make(r, tier), r, place, rare);
        // the two of a rank and the strengths side by side shouldn't tell the same story
        return paper(story(tier, count + spot(place) % EACH * (stories(tier) / 2L) + band(place)), r, place, rare);
    }

    static Tale story(int tier, long count) {
        var tales = TALES.get(tier);
        int i = Math.floorMod(count, stories(tier));
        return i < tales.size() ? tales.get(i) : MORE.get(tier).get(i - tales.size());
    }

    static JsonObject paper(Tale tale, Random r, int place, boolean rare) {
        int tier = tierOf(place);
        return SceneWork.request(tale, (rare ? "RARE MISSION. " : "") + "COUNCIL MISSION. ", r, band(place), tier >= 2 ? 3 : 2, rare ? 1.6 : 1.1 + .1 * tier, (rare ? RARE : SATCHELS).get(tier));
    }
}
