package com.arcaneguilds.magic;

import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.magic.progress.XpCurve;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MagicData {
    /**
     * 1 = 0.8.0–0.8.2. 2 = step 1.2 (per-move cd). 3 = step 2.2 (clashes_won).
     * 4 = step 2.3 (level/xp/prestige). 5 = step 2.4 (seven stats + manual mode flag).
     * 6 = step 2.5 (personal bests in a nested "records" block, equipped transformation in a nested "forms" block).
     * 7 = step 2.6 (move loadout, presets and learned moves in a nested "loadout" block).
     * 10 = step 3.7 (held power-ups use the equipped slot and shared cooldown in the existing "lost" block).
     */
    public static final int SCHEMA = 11;
    /** Ticks between any two casts, so the two slots cannot be fired on the same tick. */
    /** Shared minimum gap between any two spell casts (0.4 s = 8 ticks, Fair Fights v3). */
    public static final int CAST_GAP = com.arcaneguilds.magic.balance.FairFights.CAST_GAP_TICKS;

    /** Serialized stat allocation block (keeps {@link #CODEC} within DFU's 16-field group cap). */
    public record StatProfile(Map<String, Integer> points, boolean manual, int unspent, int lostManaOffset) {
        public StatProfile(Map<String, Integer> points, boolean manual, int unspent) {
            this(points, manual, unspent, 0);
        }
        public static final StatProfile EMPTY = new StatProfile(Map.of(), false, 0);
        public static final Codec<StatProfile> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("points", Map.of()).forGetter(StatProfile::points),
                Codec.BOOL.optionalFieldOf("manual", false).forGetter(StatProfile::manual),
                Codec.INT.optionalFieldOf("unspent", 0).forGetter(StatProfile::unspent),
                Codec.INT.optionalFieldOf("lost_mana_offset", 0).forGetter(StatProfile::lostManaOffset))
                .apply(b, StatProfile::new));
    }

    /**
     * Step 2.5 personal bests for the Records tab. Its own block, because the main codec already has
     * DFU's maximum of 16 fields.
     */
    public record RaidDiscovery(String partner, String date) {
        public static final Codec<RaidDiscovery> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.STRING.fieldOf("partner").forGetter(RaidDiscovery::partner),
                Codec.STRING.fieldOf("date").forGetter(RaidDiscovery::date)).apply(b, RaidDiscovery::new));
    }

    public record Records(float biggestHit, float strongestStruggle, int mostClashesMinute, int bossesDefeated,
                          int highestLevel, java.util.List<String> raids, Map<String, RaidDiscovery> raidDetails) {
        public Records(float hit, float struggle, int minute, int bosses, int level, java.util.List<String> raids) {
            this(hit, struggle, minute, bosses, level, raids, Map.of());
        }

        public Records(float hit, float struggle, int minute, int bosses, int level) {
            this(hit, struggle, minute, bosses, level, java.util.List.of());
        }
        public static final Records EMPTY = new Records(0f, 0f, 0, 0, 1);
        public static final Codec<Records> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.FLOAT.optionalFieldOf("biggest_hit", 0f).forGetter(Records::biggestHit),
                Codec.FLOAT.optionalFieldOf("strongest_struggle", 0f).forGetter(Records::strongestStruggle),
                Codec.INT.optionalFieldOf("most_clashes_minute", 0).forGetter(Records::mostClashesMinute),
                Codec.INT.optionalFieldOf("bosses_defeated", 0).forGetter(Records::bossesDefeated),
                Codec.INT.optionalFieldOf("highest_level", 1).forGetter(Records::highestLevel),
                Codec.STRING.listOf().optionalFieldOf("raids", java.util.List.of()).forGetter(Records::raids),
                Codec.unboundedMap(Codec.STRING, RaidDiscovery.CODEC).optionalFieldOf("raid_details", Map.of())
                        .forGetter(Records::raidDetails))
                .apply(b, Records::new));

        public Records {
            raids = java.util.List.copyOf(new java.util.LinkedHashSet<>(raids));
            raidDetails = Map.copyOf(raidDetails);
            biggestHit = Float.isFinite(biggestHit) ? Math.max(0f, biggestHit) : 0f;
            strongestStruggle = Float.isFinite(strongestStruggle) ? Math.max(0f, strongestStruggle) : 0f;
            mostClashesMinute = Math.max(0, mostClashesMinute);
            bossesDefeated = Math.max(0, bossesDefeated);
            highestLevel = Math.max(1, highestLevel);
        }

        public Records discoverRaid(String id, String partner, String date) {
            if (raidDetails.containsKey(id)) return this;
            var ids = new java.util.LinkedHashSet<>(raids);
            ids.add(id);
            var details = new java.util.HashMap<>(raidDetails);
            details.put(id, new RaidDiscovery(partner, date));
            return new Records(biggestHit, strongestStruggle, mostClashesMinute, bossesDefeated,
                    highestLevel, java.util.List.copyOf(ids), details);
        }
    }

    /**
     * Step 2.5: the one transformation a mage has equipped (Evan, Dec 9: "only one at a time") and the
     * forms unlocked beyond the starters (filled by step 2.11's unlock switch). Empty = the starter form.
     */
    public record Forms(String equipped, java.util.List<String> unlocked, String hold) {
        public static final Forms EMPTY = new Forms("", java.util.List.of());
        public static final Codec<Forms> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.STRING.optionalFieldOf("equipped", "").forGetter(Forms::equipped),
                Codec.STRING.listOf().optionalFieldOf("unlocked", java.util.List.of()).forGetter(Forms::unlocked),
                // Step 4.2: the partial form H takes ("" = the equipped full form).
                Codec.STRING.optionalFieldOf("hold", "").forGetter(Forms::hold))
                .apply(b, Forms::new));

        public Forms(String equipped, java.util.List<String> unlocked) {
            this(equipped, unlocked, "");
        }

        public Forms {
            equipped = equipped == null ? "" : equipped;
            hold = hold == null ? "" : hold;
            unlocked = unlocked == null ? java.util.List.of() : java.util.List.copyOf(new java.util.LinkedHashSet<>(unlocked));
        }
    }

    /**
     * Step 2.6: the moves a mage carries (in slot order), three saved presets and the moves learned beyond
     * the starters. An empty {@code slots} list means "the two starters", so older saves change nothing.
     */
    public record Loadout(java.util.List<String> slots, java.util.List<java.util.List<String>> presets,
                          java.util.List<String> learned, java.util.Map<String, java.util.List<String>> formSlots) {
        public static final int PRESETS = 3, MAX_SLOTS = 4;
        public static final Loadout EMPTY = new Loadout(java.util.List.of(), java.util.List.of(), java.util.List.of());
        public static final Codec<Loadout> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.STRING.listOf().optionalFieldOf("slots", java.util.List.of()).forGetter(Loadout::slots),
                Codec.STRING.listOf().listOf().optionalFieldOf("presets", java.util.List.of()).forGetter(Loadout::presets),
                Codec.STRING.listOf().optionalFieldOf("learned", java.util.List.of()).forGetter(Loadout::learned),
                // Step 2.9: one loadout per held form (form move id -> the moves it carries, the form itself not listed).
                Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf())
                        .optionalFieldOf("form_slots", java.util.Map.of()).forGetter(Loadout::formSlots))
                .apply(b, Loadout::new));

        public Loadout(java.util.List<String> slots, java.util.List<java.util.List<String>> presets,
                       java.util.List<String> learned) {
            this(slots, presets, learned, java.util.Map.of());
        }

        public Loadout {
            slots = slots == null ? java.util.List.of()
                    : java.util.List.copyOf(slots.subList(0, Math.min(MAX_SLOTS, slots.size())));
            var ps = new java.util.ArrayList<java.util.List<String>>();
            if (presets != null)
                for (int i = 0; i < Math.min(PRESETS, presets.size()); i++) {
                    var one = presets.get(i) == null ? java.util.List.<String>of() : presets.get(i);
                    ps.add(java.util.List.copyOf(one.subList(0, Math.min(MAX_SLOTS, one.size()))));
                }
            while (ps.size() < PRESETS) ps.add(java.util.List.of());
            presets = java.util.List.copyOf(ps);
            learned = learned == null ? java.util.List.of() : java.util.List.copyOf(new java.util.LinkedHashSet<>(learned));
            var fs = new java.util.LinkedHashMap<String, java.util.List<String>>();
            if (formSlots != null)
                for (var e : formSlots.entrySet())
                    if (e.getKey() != null && e.getValue() != null)
                        fs.put(e.getKey(), java.util.List.copyOf(e.getValue().subList(0, Math.min(MAX_SLOTS, e.getValue().size()))));
            formSlots = java.util.Collections.unmodifiableMap(fs);
        }

        public Loadout withSlots(java.util.List<String> next) {
            return new Loadout(next, presets, learned, formSlots);
        }

        public Loadout withPreset(int index, java.util.List<String> moves) {
            var ps = new java.util.ArrayList<>(presets);
            ps.set(index, moves == null ? java.util.List.of() : moves);
            return new Loadout(slots, ps, learned, formSlots);
        }

        public Loadout withLearned(java.util.List<String> next) {
            return new Loadout(slots, presets, next, formSlots);
        }

        /** Step 2.9: the saved loadout of one held form (empty when none was saved). */
        public java.util.List<String> formSlots(String formId) {
            return formSlots.getOrDefault(formId, java.util.List.of());
        }

        public Loadout withFormSlots(String formId, java.util.List<String> moves) {
            var fs = new java.util.LinkedHashMap<>(formSlots);
            if (moves == null || moves.isEmpty()) fs.remove(formId);
            else fs.put(formId, moves);
            return new Loadout(slots, presets, learned, fs);
        }
    }

    /**
     * Step 2.7: uses per move (a cast that hit a living target) for move levels (mastery), and the Arsenal
     * shelf (entry ids; rarity and owner magic come from data). Kept across an op rebind.
     */
    public record Collection(java.util.Map<String, Integer> uses, java.util.List<String> arsenal,
                             java.util.Map<String, Integer> weaponHits, java.util.List<String> carried,
                             java.util.List<String> linked) {
        public Collection(java.util.Map<String, Integer> uses, java.util.List<String> arsenal) {
            this(uses, arsenal, Map.of(), java.util.List.of(), java.util.List.of());
        }
        public static final Collection EMPTY = new Collection(java.util.Map.of(), java.util.List.of());
        public static final Codec<Collection> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("uses", java.util.Map.of()).forGetter(Collection::uses),
                Codec.STRING.listOf().optionalFieldOf("arsenal", java.util.List.of()).forGetter(Collection::arsenal),
                Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("weapon_hits", Map.of()).forGetter(Collection::weaponHits),
                Codec.STRING.listOf().optionalFieldOf("carried", java.util.List.of()).forGetter(Collection::carried),
                Codec.STRING.listOf().optionalFieldOf("linked", java.util.List.of()).forGetter(Collection::linked))
                .apply(b, Collection::new));

        public Collection {
            uses = uses == null ? java.util.Map.of() : java.util.Map.copyOf(uses);
            weaponHits = Map.copyOf(weaponHits);
            carried = java.util.List.copyOf(carried);
            linked = java.util.List.copyOf(linked);
            arsenal = arsenal == null ? java.util.List.of() : java.util.List.copyOf(new java.util.LinkedHashSet<>(arsenal));
        }

        public int uses(String moveId) {
            return uses.getOrDefault(moveId, 0);
        }

        public Collection withUse(String moveId, int count) {
            var next = new java.util.HashMap<>(uses);
            next.put(moveId, Math.max(0, count));
            return new Collection(next, arsenal, weaponHits, carried, linked);
        }

        public Collection withWeaponHit(String id) {
            var next = new java.util.HashMap<>(weaponHits);
            next.put(id, Math.clamp((long) next.getOrDefault(id, 0) + 1, 0, 2000));
            return new Collection(uses, arsenal, next, carried, linked);
        }

        public Collection withArsenal(java.util.List<String> next) {
            return new Collection(uses, next, weaponHits, carried, linked);
        }

        /** Holder items: the shelf items this mage carries, the first in hand first. */
        public Collection withCarried(java.util.List<String> next) {
            return new Collection(uses, arsenal, weaponHits, next, linked);
        }

        /** Holder items: schools whose first items (or the items of an older save) were handed over. */
        public Collection withLinked(String school) {
            var next = new java.util.ArrayList<>(linked);
            if (!next.contains(school)) next.add(school);
            return new Collection(uses, arsenal, weaponHits, carried, next);
        }
    }

    /** The pending generation is independent of an already-awakened Slayer's active generation. */
    public record Lost(String offer, long offerExpires, String source, int offerGeneration, int generation,
                       Map<String, Integer> trialProgress, java.util.List<String> declined, java.util.List<String> powerups,
                       String equippedPowerup, long powerupReady, long feastReady, boolean hideExceed) {
        public Lost(String offer, long offerExpires, String source, int offerGeneration, int generation,
                    Map<String, Integer> trialProgress, java.util.List<String> declined, java.util.List<String> powerups,
                    String equippedPowerup, long powerupReady, long feastReady) {
            this(offer, offerExpires, source, offerGeneration, generation, trialProgress, declined, powerups,
                    equippedPowerup, powerupReady, feastReady, false);
        }
        public static final Lost EMPTY = new Lost("", 0, "", 0, 0, Map.of(), java.util.List.of(),
                java.util.List.of(), "", 0, 0, false);
        public static final Codec<Lost> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.STRING.optionalFieldOf("offer", "").forGetter(Lost::offer),
                Codec.LONG.optionalFieldOf("offer_expires", 0L).forGetter(Lost::offerExpires),
                Codec.STRING.optionalFieldOf("source", "").forGetter(Lost::source),
                Codec.INT.optionalFieldOf("offer_generation", 0).forGetter(Lost::offerGeneration),
                Codec.INT.optionalFieldOf("generation", 0).forGetter(Lost::generation),
                Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("trial_progress", Map.of()).forGetter(Lost::trialProgress),
                Codec.STRING.listOf().optionalFieldOf("declined", java.util.List.of()).forGetter(Lost::declined),
                Codec.STRING.listOf().optionalFieldOf("powerups", java.util.List.of()).forGetter(Lost::powerups),
                Codec.STRING.optionalFieldOf("equipped_powerup", "").forGetter(Lost::equippedPowerup),
                Codec.LONG.optionalFieldOf("powerup_ready", 0L).forGetter(Lost::powerupReady),
                // Dec 13 (Evan's pick 4): when the once-a-day free power-up from eating at low health is back.
                Codec.LONG.optionalFieldOf("feast_ready", 0L).forGetter(Lost::feastReady),
                Codec.BOOL.optionalFieldOf("hide_exceed", false).forGetter(Lost::hideExceed))
                .apply(b, Lost::new));
        public Lost {
            trialProgress = Map.copyOf(trialProgress);
            declined = java.util.List.copyOf(new java.util.LinkedHashSet<>(declined));
            powerups = java.util.List.copyOf(new java.util.LinkedHashSet<>(powerups));
        }
        public boolean pending(long now) { return !offer.isEmpty() && now < offerExpires; }
        public Lost withOffer(String id, long expires, String from, int gen) {
            return new Lost(id, expires, from, gen, generation, trialProgress, declined, powerups, equippedPowerup, powerupReady,
                    feastReady, hideExceed);
        }
        public Lost dismiss(boolean permanently) {
            var sources = new java.util.ArrayList<>(declined);
            if (permanently && !source.isEmpty()) sources.add(source);
            return new Lost("", 0, "", 0, generation, trialProgress, sources, powerups, equippedPowerup, powerupReady,
                    feastReady, hideExceed);
        }
        public Lost withTrial(Map<String, Integer> progress) {
            return new Lost(offer, offerExpires, source, offerGeneration, generation, progress, declined, powerups, equippedPowerup, powerupReady,
                    feastReady, hideExceed);
        }
        public Lost withPowerUp(String id, long ready) {
            return new Lost(offer, offerExpires, source, offerGeneration, generation,
                    trialProgress, declined, powerups, id, ready, feastReady, hideExceed);
        }
        public Lost withFeast(long ready) {
            return new Lost(offer, offerExpires, source, offerGeneration, generation,
                    trialProgress, declined, powerups, equippedPowerup, powerupReady, ready, hideExceed);
        }
        public Lost withHideExceed(boolean hide) {
            return new Lost(offer, offerExpires, source, offerGeneration, generation,
                    trialProgress, declined, powerups, equippedPowerup, powerupReady, feastReady, hide);
        }
        public Lost learnPowerUp(String id) {
            var learned = new java.util.ArrayList<>(powerups);
            learned.add(id);
            return new Lost(offer, offerExpires, source, offerGeneration, generation,
                    trialProgress, declined, learned, equippedPowerup, powerupReady, feastReady, hideExceed);
        }
        public Lost awakened() {
            return new Lost("", 0, "", 0, offerGeneration, Map.of(), declined, java.util.List.of(), "", powerupReady,
                    feastReady, hideExceed);
        }
    }

    // Legacy fields are deliberately unread except for the wallet, defense flag, and schema < 4 training migration.
    private static final com.mojang.serialization.MapCodec<MagicData> MAIN_CODEC =
            RecordCodecBuilder.mapCodec(
                    b ->
                            b.group(
                                            Codec.INT
                                                    .optionalFieldOf("ledger_schema", 0)
                                                    .forGetter(d -> SCHEMA),
                                            Codec.STRING
                                                    .optionalFieldOf("school", "")
                                                    .forGetter(MagicData::schoolId),
                                            Codec.INT
                                                    .optionalFieldOf("revision", 0)
                                                    .forGetter(d -> d.revision),
                                            Codec.INT
                                                    .optionalFieldOf("pending_foci", 0)
                                                    .forGetter(d -> d.pending),
                                            Codec.FLOAT
                                                    .optionalFieldOf("ethernano", 100f)
                                                    .forGetter(d -> d.mana),
                                            Codec.INT
                                                    .optionalFieldOf("ledger_training", 0)
                                                    .forGetter(d -> 0),
                                            Codec.LONG
                                                    .optionalFieldOf("ledger_ready", 0L)
                                                    .forGetter(d -> d.ready),
                                            Codec.LONG
                                                    .optionalFieldOf("regen_after", 0L)
                                                    .forGetter(d -> d.regenAfter),
                                            Codec.INT
                                                    .optionalFieldOf("jewel", 0)
                                                    .forGetter(MagicData::jewel),
                                            Codec.BOOL
                                                    .optionalFieldOf("defense_completed", false)
                                                    .forGetter(MagicData::hasCompletedDefense),
                                            Codec.unboundedMap(Codec.STRING, Codec.LONG)
                                                    .optionalFieldOf("move_ready", Map.of())
                                                    .forGetter(d -> Map.copyOf(d.moveReady)),
                                            Codec.INT
                                                    .optionalFieldOf("clashes_won", 0)
                                                    .forGetter(MagicData::clashesWon),
                                            Codec.INT
                                                    .optionalFieldOf("level", 1)
                                                    .forGetter(MagicData::level),
                                            Codec.LONG
                                                    .optionalFieldOf("xp", 0L)
                                                    .forGetter(MagicData::xp),
                                            Codec.INT
                                                    .optionalFieldOf("prestige", 0)
                                                    .forGetter(MagicData::prestige),
                                            StatProfile.CODEC
                                                    .optionalFieldOf("stat_profile", StatProfile.EMPTY)
                                                    .forGetter(MagicData::statProfile))
                                    .apply(b, MagicData::new));

    private static final com.mojang.serialization.MapCodec<MagicData> PRE_LOST_CODEC =
            Codec.mapPair(Codec.mapPair(
                            Codec.mapPair(
                                    Codec.mapPair(MAIN_CODEC, Records.CODEC.optionalFieldOf("records", Records.EMPTY)),
                                    Forms.CODEC.optionalFieldOf("forms", Forms.EMPTY)),
                            Loadout.CODEC.optionalFieldOf("loadout", Loadout.EMPTY)),
                            Collection.CODEC.optionalFieldOf("collection", Collection.EMPTY))
                    .xmap(
                            all -> {
                                var top = all.getFirst();
                                var outer = top.getFirst();
                                var pair = outer.getFirst();
                                MagicData d = pair.getFirst();
                                d.forms = outer.getSecond();
                                d.loadout = top.getSecond();
                                d.collection = all.getSecond();
                                Records r = pair.getSecond();
                                // Saves from before schema 6 start their records at the level they already reached.
                                d.records = new Records(r.biggestHit(), r.strongestStruggle(), r.mostClashesMinute(),
                                        r.bossesDefeated(), Math.max(r.highestLevel(), d.level), r.raids(), r.raidDetails());
                                return d;
                            },
                            d -> com.mojang.datafixers.util.Pair.of(com.mojang.datafixers.util.Pair.of(
                                    com.mojang.datafixers.util.Pair.of(com.mojang.datafixers.util.Pair.of(d, d.records), d.forms),
                                    d.loadout), d.collection));
    private static final com.mojang.serialization.MapCodec<MagicData> LOST_CODEC =
            Codec.mapPair(PRE_LOST_CODEC, Lost.CODEC.optionalFieldOf("lost", Lost.EMPTY))
            .xmap(pair -> {
                var d = pair.getFirst();
                d.lost = pair.getSecond();
                return d;
            }, d -> com.mojang.datafixers.util.Pair.of(d, d.lost));
    public static final Codec<MagicData> CODEC = Codec.mapPair(LOST_CODEC, Codec.BOOL.optionalFieldOf("dev_mode", false))
            .xmap(pair -> {
                var d = pair.getFirst();
                d.devMode = pair.getSecond();
                return d;
            }, d -> com.mojang.datafixers.util.Pair.of(d, d.devMode)).codec();

    private boolean devMode;

    public boolean devMode() {
        return devMode;
    }

    public void setDevMode(boolean enabled) {
        devMode = enabled;
    }

    private Lost lost = Lost.EMPTY;
    public Lost lost() { return lost; }
    public void setLost(Lost next) { lost = java.util.Objects.requireNonNull(next); }
    private Records records = Records.EMPTY;
    private Forms forms = Forms.EMPTY;
    private Loadout loadout = Loadout.EMPTY;
    private Collection collection = Collection.EMPTY;
    private final java.util.Map<String, Long> moveReady = new java.util.HashMap<>();
    private final EnumMap<Stat, Integer> stats = Stats.emptyMap();
    private long lastCast = Long.MIN_VALUE / 2;
    /** Breath spent on attacks as of {@link #breathAt}; not saved. */
    private double breathUsed;
    private long breathAt;
    public School school;
    public int revision, pending;
    /** Step 2.10: the role of the full transformation the mage is in (not saved), or null for the magic's own. */
    public com.arcaneguilds.magic.kit.MagicRole formRole;
    public long ready, regenAfter;
    private float mana = 100;
    private int jewel, clashesWon;
    private int lostManaOffset;
    private int level = 1, prestige = 0, unspentPoints = 0;
    private long xp = 0L;
    private boolean defense, manualStats = false;

    public MagicData() {
        this.mana = MagicKits.power().maxMana();
    }

    private MagicData(
            int schema,
            String id,
            int rev,
            int pending,
            float mana,
            int legacyTraining,
            long ready,
            long regen,
            int jewel,
            boolean defense,
            java.util.Map<String, Long> moveReady,
            int clashesWon,
            int level,
            long xp,
            int prestige,
            StatProfile statProfile) {
        this.jewel = Math.max(0, jewel);
        this.defense = defense;
        this.clashesWon = schema >= 3 ? Math.max(0, clashesWon) : 0;
        var prog = MagicKits.progression();
        var statsCfg = MagicKits.stats();
        if (schema >= 1 && schema <= SCHEMA) {
            school = School.find(id);
            revision = Math.max(0, rev);
            if (schema >= 4) {
                this.prestige = Math.clamp(prestige, 0, prog.prestigeMax());
                int clampedLv = Math.clamp(level, 1, prog.maxLevel());
                long minXp = XpCurve.xpForLevel(clampedLv, this.prestige, prog);
                long maxXp = XpCurve.xpForLevel(prog.maxLevel(), this.prestige, prog);
                this.xp = Math.clamp(xp, minXp, maxXp);
                this.level = Math.max(clampedLv, XpCurve.levelForXp(this.xp, this.prestige, prog));
            } else if (school != null) {
                int oldLevel = 1 + Math.clamp(legacyTraining, 0, 72) / 8;
                this.level = Math.clamp(oldLevel * 5, 1, 49);
                this.prestige = 0;
                this.xp = XpCurve.xpForLevel(this.level, 0, prog);
            }
            if (schema >= 5 && statProfile != null) {
                this.lostManaOffset = statProfile.lostManaOffset();
                this.manualStats = statProfile.manual();
                this.unspentPoints = Math.max(0, statProfile.unspent());
                if (this.manualStats || !statProfile.points().isEmpty()) {
                    Stats.copyFromMap(statProfile.points(), this.stats);
                } else if (school != null) {
                    this.stats.putAll(Stats.allocateFor(this.level, school, statsCfg));
                }
            } else if (school != null) {
                // Schema <= 4 migration: compute allocated stats from saved level and school weights.
                this.stats.putAll(Stats.allocateFor(this.level, school, statsCfg));
            }
            if (school != null) {
                this.pending = pending & focusMask();
                this.mana = Float.isFinite(mana) ? Math.clamp(mana, 0, maxMana()) : maxMana();
                this.ready = ready;
                regenAfter = regen;
                if (schema >= 2) this.moveReady.putAll(moveReady);
            }
        }
    }

    public int focusMask() {
        return school == null || school.path != School.Path.HOLDER
                ? 0
                : (1 << school.foci().size()) - 1;
    }

    public String schoolId() {
        return school == null ? "" : school.id;
    }

    public boolean hasChosen() {
        return school != null;
    }

    /** What a mage gets on joining a school: its bound foci, or its first items when every spell sits on one. */
    private void startItems() {
        var catalog = MagicKits.active();
        pending = HolderItems.linked(catalog, this) ? 0 : focusMask();
        HolderItems.start(catalog, this);
    }

    public boolean bind(School choice, int expected) {
        if (school != null || choice == null || choice.lostMagic || revision != expected) return false;
        lostManaOffset = 0;
        school = choice;
        revision++;
        forms = new Forms("", forms.unlocked());
        loadout = Loadout.EMPTY;
        startItems();
        if (!manualStats) {
            setStats(Stats.allocateFor(this.level, choice, MagicKits.stats()), false, 0);
        }
        // Step 2.17: base Ethernano raises max Mana at Level 1, so a new mage starts with a full pool.
        mana = maxMana();
        return true;
    }

    public int stat(Stat stat) {
        return stat == null ? 0 : stats.getOrDefault(stat, 0);
    }

    public Map<Stat, Integer> statsView() {
        return Map.copyOf(stats);
    }

    public void setStat(Stat stat, int points) {
        if (stat != null) stats.put(stat, Math.max(0, points));
    }

    public void setStats(EnumMap<Stat, Integer> next, boolean manual, int unspent) {
        for (Stat s : Stat.values()) stats.put(s, next == null ? 0 : Math.max(0, next.getOrDefault(s, 0)));
        this.manualStats = manual;
        this.unspentPoints = Math.max(0, unspent);
    }

    void retainManaPoints(int previous) {
        if (!manualStats) lostManaOffset = previous - stat(Stat.ETHERNANO);
        setStat(Stat.ETHERNANO, previous);
    }

    public void recomputeAutoStats(com.arcaneguilds.magic.progress.StatsConfig config) {
        var allocation = Stats.allocateFor(level, school, config);
        if (school != null && school.lostMagic) allocation.merge(Stat.ETHERNANO, lostManaOffset, Integer::sum);
        setStats(allocation, false, 0);
    }

    public void clearStats() {
        for (Stat s : Stat.values()) stats.put(s, 0);
        this.unspentPoints = 0;
    }

    public boolean isManualStats() {
        return manualStats;
    }

    public void setManualStats(boolean manual, int unspent) {
        this.manualStats = manual;
        this.unspentPoints = Math.max(0, unspent);
    }

    public int unspentPoints() {
        return unspentPoints;
    }

    private StatProfile statProfile() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (Stat s : Stat.values()) map.put(s.id, stat(s));
        return new StatProfile(map, manualStats, unspentPoints, lostManaOffset);
    }

    public void clampMana() {
        mana = Math.clamp(mana, 0f, maxMana());
    }

    public int level() {
        return level;
    }

    public long xp() {
        return xp;
    }

    public int prestige() {
        return prestige;
    }

    public MageRank rank() {
        return MageRank.forLevel(level);
    }

    public void setProgress(int level, long xp, int prestige) {
        var prog = MagicKits.progression();
        this.prestige = Math.clamp(prestige, 0, prog.prestigeMax());
        this.level = Math.clamp(level, 1, prog.maxLevel());
        long minXp = XpCurve.xpForLevel(this.level, this.prestige, prog);
        long maxXp = XpCurve.xpForLevel(prog.maxLevel(), this.prestige, prog);
        this.xp = Math.clamp(xp, minXp, maxXp);
    }

    public float mana() {
        return mana;
    }

    public float maxMana() {
        return Stats.maxMana(this, MagicKits.power(), MagicKits.stats());
    }

    public int clashesWon() {
        return clashesWon;
    }

    public Loadout loadout() {
        return loadout;
    }

    public Collection collection() {
        return collection;
    }

    public void setCollection(Collection next) {
        collection = next == null ? Collection.EMPTY : next;
    }

    public void setLoadout(Loadout next) {
        loadout = next == null ? Loadout.EMPTY : next;
    }

    public Forms forms() {
        return forms;
    }

    public void setForms(Forms next) {
        forms = next == null ? Forms.EMPTY : next;
    }

    public Records records() {
        return records;
    }

    public void setRecords(Records next) {
        records = next == null ? Records.EMPTY : next;
    }

    public void recordClashWin() {
        clashesWon = (int) Math.min(Integer.MAX_VALUE, (long) clashesWon + 1);
    }

    /**
     * Op support only ({@code /fc magic set}): moves a mage to another school after the pick. Level,
     * XP, prestige and records stay; stats are recomputed for the new school unless they are manual.
     */
    public boolean rebind(School choice) {
        if (choice == null) return false;
        lostManaOffset = 0;
        school = choice;
        revision++;
        forms = new Forms("", forms.unlocked());
        loadout = Loadout.EMPTY;
        startItems();
        moveReady.clear();
        ready = 0;
        if (!manualStats) setStats(Stats.allocateFor(level, choice, MagicKits.stats()), false, 0);
        clampMana();
        return true;
    }

    public boolean unbind() {
        if (school == null) return false;
        lostManaOffset = 0;
        school = null;
        revision++;
        forms = new Forms("", forms.unlocked());
        loadout = Loadout.EMPTY;
        collection = Collection.EMPTY;
        pending = 0;
        moveReady.clear();
        ready = 0;
        manualStats = false;
        clearStats();
        clampMana();
        return true;
    }

    public void commit(com.arcaneguilds.magic.kit.MoveDef m, long now) {
        // Step 2.16: a rookie cooldown until the move reaches Level 3 (Mastery.cooldownTicks).
        int cd = (int) Math.round(com.arcaneguilds.magic.progress.Mastery.cooldownTicks(this, m)
                * com.arcaneguilds.core.config.ServerSettings.cooldownMultiplier());
        commit(m.id(), com.arcaneguilds.magic.progress.Mastery.cost(this, m), cd, now);
    }

    public void commit(String id, int cost, int cooldownTicks, long now) {
        mana -= cost;
        moveReady.put(id, now + cooldownTicks);
        ready = now + cooldownTicks;
        lastCast = now;
        regenAfter = now + 20;
    }

    /**
     * Keeps this move cooling down at least until {@code untilTick}. Evan (Dec 11): Water Lock can't be cast
     * again while its lock still holds someone.
     */
    public void holdReady(String id, long untilTick) {
        if (untilTick > readyAt(id)) moveReady.put(id, untilTick);
    }

    /** Makes a move ready at once: what it was spent on never happened. */
    public void release(String id) {
        moveReady.remove(id);
    }

    /** The game time this move is ready again (0 when it has never been cast). */
    public long readyAt(String id) {
        return moveReady.getOrDefault(id, 0L);
    }

    public long readyAt(com.arcaneguilds.magic.kit.MoveDef m) {
        return readyAt(m.id());
    }

    /** Test helper: clears spell cooldowns and shared cast gap between baseline and comparison casts. */
    public void clearCooldownsForTest() {
        moveReady.clear();
        ready = 0;
        lastCast = 0;
        breathUsed = 0;
    }

    /** Game time of the most recent committed cast (0 when none). */
    public long lastCast() {
        return lastCast;
    }

    /** False while this move cools down or within {@link #CAST_GAP} ticks of the last cast. */
    public boolean canCast(com.arcaneguilds.magic.kit.MoveDef m, long now) {
        return now >= readyAt(m.id()) && gapLeft(m, now) <= 0;
    }

    /** Ticks until {@code m} may follow the last casts: the shared cast gap, or longer when an attack is out of breath. */
    public long gapLeft(com.arcaneguilds.magic.kit.MoveDef m, long now) {
        return Math.max(Math.max(0, lastCast + CAST_GAP - now), breathLeft(m, now));
    }

    /** Ticks until the mage has the breath for {@code m} (FairFights {@code breath}), 0 for everything but attacks. */
    public long breathLeft(com.arcaneguilds.magic.kit.MoveDef m, long now) {
        double cost = com.arcaneguilds.magic.balance.FairFights.breathCost(m);
        if (cost <= 0) return 0;
        double over = breathUsed(now) + cost - com.arcaneguilds.magic.balance.FairFights.breathSpells();
        return over <= 1e-6 ? 0 : (long) Math.ceil(over * breathTicks() - 1e-6);
    }

    /** An attack went off. */
    public void breathe(com.arcaneguilds.magic.kit.MoveDef m, long now) {
        breathUsed = breathUsed(now) + com.arcaneguilds.magic.balance.FairFights.breathCost(m);
        breathAt = now;
    }

    /** One attack's worth of breath back, for a dodge at the last moment. False when the mage wasn't short of any. */
    public boolean catchBreath(long now) {
        double used = breathUsed(now);
        if (used <= 0) return false;
        breathUsed = Math.max(0, used - 1);
        breathAt = now;
        return true;
    }

    private double breathUsed(long now) {
        return now < breathAt ? 0 : Math.max(0, breathUsed - (now - breathAt) / breathTicks());
    }

    private double breathTicks() {
        return com.arcaneguilds.magic.balance.FairFights.breathTicks(prestige(), level());
    }

    /** Spends {@code amount} Ethernano and pauses recovery; false if insufficient. */
    public boolean spend(float amount, long now) {
        if (mana < amount) return false;
        mana -= amount;
        regenAfter = Math.max(regenAfter, now + 20);
        return true;
    }

    /**
     * Burns Ethernano held by a transformation and pauses recovery. False once it is empty, when
     * the form must drop.
     */
    public boolean drain(float amount, long now) {
        mana = Math.max(0, mana - amount);
        regenAfter = Math.max(regenAfter, now + 20);
        return mana > 0;
    }

    /** Step 4.8b: a steady cost (a spirit's open gate) that doesn't pause recovery, unlike {@link #drain}. */
    public void bleed(float amount) {
        mana = Math.max(0, mana - amount);
    }

    public void regen(float amount) {
        mana = Math.min(maxMana(), mana + amount);
    }

    /** Legacy guild-job compatibility stub; XP now routes through {@code Progression}. */
    @Deprecated
    public void study() {}

    public int jewel() {
        return jewel;
    }

    public void earnJewel(int amount) {
        if (amount > 0) jewel = (int) Math.min(Integer.MAX_VALUE, (long) jewel + amount);
    }

    /** Takes Jewel from the wallet if there is enough; false (and nothing taken) if not. */
    public boolean spendJewel(long amount) {
        if (amount < 0 || amount > jewel) return false;
        jewel -= (int) amount;
        return true;
    }

    public boolean hasCompletedDefense() {
        return defense;
    }

    public void completeDefense() {
        defense = true;
    }
}
