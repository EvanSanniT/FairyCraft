package com.arcaneguilds.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.util.Comparator;
import java.util.List;

/** Server-owned field notes. Presence of a species key means sighted, even with a kill count of zero. */
final class BestiaryRules {
    private BestiaryRules() {}

    record Species(String id, String name, String tactic, String drop, int perThousand) {
        String loot() {
            String chance = perThousand % 10 == 0 ? Integer.toString(perThousand / 10)
                    : perThousand / 10 + "." + perThousand % 10;
            return drop + " " + chance + "%";
        }
    }

    // One notable drop per species. Tests check the chance against the shipped player-kill loot table.
    static final List<Species> ALL = List.of(
            new Species("bandit", "Bandit", "Break bow sightlines with cover.", "Treasure Map", 3),
            new Species("bone_piper", "Bone Piper", "Hit it to break the tune.", "Disc Fragment", 20),
            new Species("bramble_stag", "Bramble Stag", "Lead its charge into a tree.", "Bramble Antler", 30),
            new Species("cinder_wraith", "Cinder Wraith", "Strike once its coals are gone.", "Blaze Rod", 200),
            new Species("crystal_beetle", "Crystal Beetle", "Sidestep the charge.", "Lacrima Shard", 150),
            new Species("dark_mage", "Dark Mage", "Move once the bolt is aimed.", "Emerald", 30),
            new Species("dire_wolf", "Dire Wolf", "Split the pack before it leaps.", "Lacrima Shard", 8),
            new Species("doscadon", "Doscadon", "Dodge across its charge.", "Emerald", 80),
            new Species("dust_djinn", "Dust Djinn", "Fight it on stone.", "Treasure Map", 10),
            new Species("frost_moth", "Frost Moth", "Step out of the falling snow.", "Blue Ice", 40),
            new Species("giant_scorpion", "Giant Scorpion", "Stay beyond the poison sting.", "Lacrima Shard", 30),
            new Species("goblin", "Goblin", "Draw the mob into a narrow gap.", "Lacrima Shard", 6),
            new Species("golem", "Golem", "Leave the slam area early.", "Diamond", 10),
            new Species("harpy", "Harpy", "Keep ledges behind the harpy.", "Wind Charge", 60),
            new Species("hollow_mail", "Hollow Mail", "Strike while its sword is stuck.", "Chainmail Helmet", 20),
            new Species("horned_toad", "Horned Toad", "Strafe as it leaps.", "Lily Pad", 100),
            new Species("iron_boar", "Iron Boar", "Dodge sideways, then turn.", "Iron Nugget", 200),
            new Species("lantern_lurker", "Lantern Lurker", "Shoot the lantern from afar.", "Glow Ink Sac", 250),
            new Species("lizardman", "Lizardman", "Keep range against its armour.", "Prismarine Shard", 50),
            new Species("mana_leech", "Mana Leech", "Dodge to shake it off.", "Glowstone Dust", 60),
            new Species("mandragora", "Mandragora", "Keep moving as roots appear.", "Golden Carrot", 20),
            new Species("ogre", "Ogre", "Back out before the slam.", "Treasure Map", 10),
            new Species("powder_imp", "Powder Imp", "Douse the fuse, or step back.", "Firework Rocket", 60),
            new Species("prism_spinner", "Prism Spinner", "Break its fan of glass.", "Amethyst Shard", 350),
            new Species("reef_crab", "Reef Crab", "Bait the slam and step back.", "Nautilus Shell", 20),
            new Species("rollidillo", "Rollidillo", "Move across its rolling path.", "Armadillo Scute", 500),
            new Species("rune_sentry", "Rune Sentry", "Hit it while the tablets are out.", "Lacrima Shard", 150),
            new Species("sand_beast", "Sand Beast", "Strafe once it starts to run.", "Goat Horn", 10),
            new Species("sea_serpent", "Sea Serpent", "Strike as it turns after a bite.", "Nautilus Shell", 30),
            new Species("veil_strider", "Veil Strider", "Use light, and watch your back.", "Ender Pearl", 420),
            new Species("vulcan", "Vulcan", "Fight away from cliff edges.", "Sweet Berries", 100),
            new Species("weretiger", "Weretiger", "Wait for the leap to dodge.", "String", 120),
            new Species("wyvern", "Wyvern", "Step aside as it dives.", "Lacrima Shard", 70));

    static final int MASTERY = 3;
    static final int PAGE = 4;
    static final int PAGES = Math.ceilDiv(ALL.size(), PAGE);

    static boolean record(CompoundTag log, String id, boolean killed, boolean lord) {
        if (ALL.stream().noneMatch(s -> s.id.equals(id))) return false;
        boolean discovery = !log.contains(id);
        if (discovery) log.putInt(id, 0);
        if (killed) {
            log.putInt(id, log.getInt(id) + 1);
            if (lord) log.putInt(id + "_lords", log.getInt(id + "_lords") + 1);
        }
        return discovery;
    }

    static CompoundTag book(CompoundTag log) {
        var result = new CompoundTag();
        var entries = new ListTag();
        int seen = 0, mastered = 0, bosses = 0;
        for (var species : ALL.stream().sorted(Comparator.comparing(s -> !log.contains(s.id))).toList()) {
            var row = new CompoundTag();
            boolean known = log.contains(species.id);
            int kills = log.getInt(species.id);
            int lords = log.getInt(species.id + "_lords");
            if (known) row.putString("id", species.id);
            row.putString("name", known ? species.name : "???");
            row.putBoolean("seen", known);
            row.putInt("kills", kills);
            row.putInt("bosses", lords);
            if (kills > 0) row.putString("hint", species.tactic);
            if (kills >= MASTERY) row.putString("drops", species.loot());
            entries.add(row);
            if (known) seen++;
            if (kills >= MASTERY) mastered++;
            bosses += lords;
        }
        result.put("entries", entries);
        result.putInt("seen", seen);
        result.putInt("mastered", mastered);
        result.putInt("bosses", bosses);
        return result;
    }
}
