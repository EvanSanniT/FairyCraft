package com.arcaneguilds.crate;

import net.minecraft.util.StringRepresentable;

import java.util.List;
import java.util.Locale;

/** The six crates (docs/crates/DESIGN.md). Ids are saved with the world and named in datapacks: never rename one. */
public enum CrateKind implements StringRepresentable {
    VOTE("Vote Crate", "Vote key", 0x1F8F86, 0xF0C040, false, List.of("Voting for the server isn't open yet. It will give one key a vote.")),
    HARVEST("Harvest Festival Crate", "Harvest Festival key", 0xE2712E, 0xF4E4BA, false,
            List.of("Win a game at a town festival, once a week.")),
    RARE("Galuna Moon Chest", "Galuna Moon key", 0x3A6FC4, 0xCFE0F8, true,
            List.of("Any monster can drop a fragment.", "The weekly /bounty gives 6.", "Each treasure map you dig up gives 1.")),
    EPIC("Grand Magic Games Chest", "Grand Magic Games key", 0x8A3FC0, 0xE8BD45, true,
            List.of("Mini-bosses and bosses can drop a fragment.", "Fighting in the Magnolia Magic Cup gives 6, once a week.")),
    LEGENDARY("Dragon's Hoard", "Dragon's Hoard key", 0xD49A1A, 0x3A1F1A, true,
            List.of("Bosses can drop a fragment.", "Beating the Underworld King gives 3, once a week.", "Winning the Magnolia Magic Cup gives a whole key.")),
    COSMETIC("Cosmetic Trunk", "Cosmetic key", 0xE86EA0, 0xFFFDF4, true,
            List.of("Any monster can drop a fragment, bosses more often.", "Your party's first finished Tartaros run each week gives 6."));

    public final String title, keyTitle;
    /** The crate's main and second colour. */
    public final int colour, second;
    /** Whether its key can be joined from {@link CrateRules#FRAGMENTS} fragments. */
    public final boolean fragments;
    /** How its key is earned, a line each. */
    public final List<String> earn;

    CrateKind(String title, String keyTitle, int colour, int second, boolean fragments, List<String> earn) {
        this.title = title;
        this.keyTitle = keyTitle;
        this.colour = colour;
        this.second = second;
        this.fragments = fragments;
        this.earn = earn;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    /** The crate with this id, or null. */
    public static CrateKind of(String id) {
        for (var k : values()) if (k.id().equals(id)) return k;
        return null;
    }
}
