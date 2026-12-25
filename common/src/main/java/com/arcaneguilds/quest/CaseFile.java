package com.arcaneguilds.quest;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** A case for a Council investigator: three suspects, the one who did it, and three clues that fit nobody else. The same for everybody on the same mission. */
record CaseFile(List<Suspect> suspects, int culprit) {
    /** One of the people of Fiore: what they say, and what they leave behind. */
    record Suspect(String title, String look, boolean heavy, String trace, String note, String words) {}

    static final List<Suspect> PEOPLE = List.of(
            new Suspect("Baker", "town_baker", false, "fine white dust on the window sill. It tastes sweet.", "\"After the last loaf is out.\"", "Me? I was at my ovens all night. Smell my apron."),
            new Suspect("Fisher", "town_fisher", true, "a small silver scale, still wet.", "\"When the tide has turned.\"", "I was out on the water. The sea doesn't write alibis."),
            new Suspect("Florist", "town_florist", false, "yellow pollen on the lock.", "\"Before the petals open.\"", "I was watering the lilies. Lilies are very jealous, you know."),
            new Suspect("Blacksmith", "town_smith", true, "the black print of a big, sooty hand.", "\"Once the coals are cold.\"", "I went to bed when the fire was out, like every honest man and woman."),
            new Suspect("Student", "town_student", false, "a trail of little blue ink drops.", "\"Right after the last lecture.\"", "I had an exam! Well, I have one next week. It's nearly the same."),
            new Suspect("Travelling Merchant", "town_merchant", false, "a smell of very dear perfume, and a price tag.", "\"When the stall is packed up.\"", "I only sell things, my friend. I never ask where they come from."),
            new Suspect("Lacrima Miner", "town_miner", true, "grey stone dust, and a splinter that glows.", "\"At the end of my shift.\"", "Down there it is always night. How would I know when it happened?"),
            new Suspect("Grandmother", "town_grandmother", false, "a very long end of red wool.", "\"As soon as the grandchildren sleep.\"", "At my age? Oh, you are sweet. Have a biscuit."),
            new Suspect("Farmer", "town_farmer", true, "a straw, and a leaf of clover.", "\"After the evening milking.\"", "The cows were restless. I was with the cows. The cows will tell you."));

    static CaseFile of(String quest) {
        var r = new Random(quest.hashCode() * 31L + 7);
        var left = new ArrayList<>(PEOPLE);
        var three = new ArrayList<Suspect>();
        while (three.size() < 3) three.add(left.remove(r.nextInt(left.size())));
        return new CaseFile(List.copyOf(three), r.nextInt(3));
    }

    /** The boots, the trace, the note. */
    String clue(int i) {
        var who = suspects.get(culprit);
        return switch (Math.floorMod(i, 3)) {
            case 0 -> who.heavy ? "deep prints of heavy work boots." : "faint prints of light shoes.";
            case 1 -> who.trace;
            default -> "a torn note. " + who.note;
        };
    }
}
