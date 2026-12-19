package com.arcaneguilds.magic.kit;

import com.arcaneguilds.magic.progress.MageRank;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/** A sustained, separately equipped transformation. This codec is shared by data packs and kit sync. */
public record PowerUpDef(String title, String family, List<String> magics, Unlock unlock, String locked,
                         float drainPerSec, int startCost, Mods mods, Look fx, List<String> spells) {
    /** {@code prestige} above 0 is the whole gate: from that prestige on, level and rank no longer matter. */
    public record Unlock(String rank, String rankGen3, int level, List<String> eatMagic, int prestige) {
        static final Codec<Unlock> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.STRING.fieldOf("rank").forGetter(Unlock::rank),
                Codec.STRING.optionalFieldOf("rank_gen3", "").forGetter(Unlock::rankGen3),
                Codec.intRange(0, 100).optionalFieldOf("level", 0).forGetter(Unlock::level),
                Codec.STRING.listOf().optionalFieldOf("eat_magic", List.of()).forGetter(Unlock::eatMagic),
                Codec.intRange(0, 5).optionalFieldOf("prestige", 0).forGetter(Unlock::prestige)
        ).apply(b, Unlock::new));

        public Unlock {
            eatMagic = List.copyOf(eatMagic);
            MageRank.valueOf(rank);
            if (!rankGen3.isEmpty()) MageRank.valueOf(rankGen3);
        }
    }

    public record Mods(float damage, float speed, float roarRange, float demonDamage, float iceSlow,
                       float defensePierce, float damageTaken, boolean chainLightning, boolean pierce,
                       boolean shadowDive, String extraElement) {
        public static final Mods NONE = new Mods(0, 0, 0, 0, 0, 0, 0, false, false, false, "");
        static final Codec<Mods> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.floatRange(0, 4).optionalFieldOf("damage", 0f).forGetter(Mods::damage),
                Codec.floatRange(0, 2).optionalFieldOf("speed", 0f).forGetter(Mods::speed),
                Codec.floatRange(0, 2).optionalFieldOf("cone_range", 0f).forGetter(Mods::roarRange),
                Codec.floatRange(0, 4).optionalFieldOf("demon_damage", 0f).forGetter(Mods::demonDamage),
                Codec.floatRange(0, 4).optionalFieldOf("ice_slow", 0f).forGetter(Mods::iceSlow),
                Codec.floatRange(0, 1).optionalFieldOf("defense_pierce", 0f).forGetter(Mods::defensePierce),
                Codec.floatRange(-.9f, 4).optionalFieldOf("damage_taken", 0f).forGetter(Mods::damageTaken),
                Codec.BOOL.optionalFieldOf("chain_lightning", false).forGetter(Mods::chainLightning),
                Codec.BOOL.optionalFieldOf("pierce", false).forGetter(Mods::pierce),
                Codec.BOOL.optionalFieldOf("shadow_dive", false).forGetter(Mods::shadowDive),
                Codec.STRING.optionalFieldOf("extra_element", "").forGetter(Mods::extraElement)
        ).apply(b, Mods::new));
    }

    public record Look(String preset, String tint) {
        static final Codec<Look> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.STRING.fieldOf("preset").forGetter(Look::preset),
                Codec.STRING.optionalFieldOf("tint", "").forGetter(Look::tint)
        ).apply(b, Look::new));

        public Look {
            if (!tint.isEmpty() && !tint.matches("#[0-9A-Fa-f]{6}"))
                throw new IllegalArgumentException("Expected a #RRGGBB power-up tint");
        }

        public int tintOr(int fallback) {
            return tint.isEmpty() ? fallback : Integer.parseInt(tint.substring(1), 16);
        }
    }

    public static final Codec<PowerUpDef> CODEC = RecordCodecBuilder.create(b -> b.group(
            Codec.STRING.fieldOf("title").forGetter(PowerUpDef::title),
            Codec.STRING.fieldOf("family").forGetter(PowerUpDef::family),
            Codec.STRING.listOf().fieldOf("magics").forGetter(PowerUpDef::magics),
            Unlock.CODEC.fieldOf("unlock").forGetter(PowerUpDef::unlock),
            Codec.STRING.optionalFieldOf("locked", "").forGetter(PowerUpDef::locked),
            Codec.floatRange(.01f, 400).fieldOf("drain_per_sec").forGetter(PowerUpDef::drainPerSec),
            Codec.intRange(0, 400).fieldOf("start_cost").forGetter(PowerUpDef::startCost),
            Mods.CODEC.optionalFieldOf("mods", Mods.NONE).forGetter(PowerUpDef::mods),
            Look.CODEC.fieldOf("fx").forGetter(PowerUpDef::fx),
            // Step 4.2 (Evan, Dec 18): dual-element modes put their own spells on the bar while active.
            Codec.STRING.listOf().optionalFieldOf("spells", List.of()).forGetter(PowerUpDef::spells)
    ).apply(b, PowerUpDef::new));

    public PowerUpDef {
        magics = List.copyOf(magics);
        spells = spells == null ? List.of() : List.copyOf(spells);
        if (title.isBlank() || magics.isEmpty()) throw new IllegalArgumentException("Power-up requires a title and magic");
    }

    public boolean matches(String schoolId) {
        return !schoolId.isEmpty() && magics.stream().anyMatch(pattern ->
                pattern.startsWith("*") ? schoolId.endsWith(pattern.substring(1)) : schoolId.equals(pattern));
    }

    public int minimumLevel(int generation) {
        return unlock.level() == 0 ? minimumRank(generation).minLevel : unlock.level();
    }

    public MageRank minimumRank(int generation) {
        return MageRank.valueOf(generation == 3 && !unlock.rankGen3().isEmpty() ? unlock.rankGen3() : unlock.rank());
    }
}
