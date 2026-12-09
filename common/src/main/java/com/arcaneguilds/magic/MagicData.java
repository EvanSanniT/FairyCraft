package com.arcaneguilds.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public final class MagicData {
    /** 1 = 0.8.0 to 0.8.2 (shared cd). 2 = step 1.2 (per-move cd). 3 = step 2.2 (clashes_won). */
    public static final int SCHEMA = 3;
    /** Ticks between any two casts, so the two slots cannot be fired on the same tick. */
    public static final int CAST_GAP = 6;
    // Legacy fields are deliberately unread except for the wallet and defense flag.
    public static final Codec<MagicData> CODEC =
            RecordCodecBuilder.create(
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
                                                    .forGetter(d -> d.training),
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
                                                    .optionalFieldOf("move_ready", java.util.Map.of())
                                                    .forGetter(d -> java.util.Map.copyOf(d.moveReady)),
                                            Codec.INT
                                                    .optionalFieldOf("clashes_won", 0)
                                                    .forGetter(MagicData::clashesWon))
                                    .apply(b, MagicData::new));
    private final java.util.Map<String, Long> moveReady = new java.util.HashMap<>();
    private long lastCast = Long.MIN_VALUE / 2;
    public School school;
    public int revision, pending, training;
    public long ready, regenAfter;
    private float mana = 100;
    private int jewel, clashesWon;
    private boolean defense;

    public MagicData() {
        this.mana = MagicKits.power().maxMana();
    }

    private MagicData(
            int schema,
            String id,
            int rev,
            int pending,
            float mana,
            int training,
            long ready,
            long regen,
            int jewel,
            boolean defense,
            java.util.Map<String, Long> moveReady,
            int clashesWon) {
        this.jewel = Math.max(0, jewel);
        this.defense = defense;
        this.clashesWon = schema >= 3 ? Math.max(0, clashesWon) : 0;
        // Keep existing schema check intact; no change needed for inventory focus mask since
        // Celestial Spirit already uses focusMask() for both keys.
        // cooldowns start at 0 because schema 1 only had one shared cooldown.
        if (schema >= 1 && schema <= SCHEMA) {
            school = School.find(id);
            revision = Math.max(0, rev);
            if (school != null) {
                this.pending = pending & focusMask();
                this.training = Math.clamp(training, 0, 72);
                this.mana = Float.isFinite(mana) ? Math.clamp(mana, 0, maxMana()) : MagicKits.power().maxMana();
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

    public boolean bind(School choice, int expected) {
        if (school != null || choice == null || revision != expected) return false;
        school = choice;
        revision++;
        pending = focusMask();
        return true;
    }

    public MageLevel mageLevel() {
        return new MageLevel(training);
    }

    public float mana() {
        return mana;
    }

    public float maxMana() {
        return MagicKits.power().maxMana() + mageLevel().manaBonus();
    }

    public int clashesWon() {
        return clashesWon;
    }

    public void recordClashWin() {
        clashesWon = (int) Math.min(Integer.MAX_VALUE, (long) clashesWon + 1);
    }

    public boolean unbind() {
        if (school == null) return false;
        school = null;
        revision++;
        pending = 0;
        moveReady.clear();
        ready = 0;
        mana = Math.min(mana, maxMana());
        return true;
    }

    public void commit(com.arcaneguilds.magic.kit.MoveDef m, long now) {
        int cd = (int) Math.round(m.cooldownTicks() * com.arcaneguilds.core.config.ServerSettings.cooldownMultiplier());
        commit(m.id(), m.cost(), cd, now);
    }

    public void commit(String id, int cost, int cooldownTicks, long now) {
        mana -= cost;
        moveReady.put(id, now + cooldownTicks);
        ready = now + cooldownTicks;
        lastCast = now;
        regenAfter = now + 20;
    }

    /** The game time this move is ready again (0 when it has never been cast). */
    public long readyAt(String id) {
        return moveReady.getOrDefault(id, 0L);
    }

    public long readyAt(com.arcaneguilds.magic.kit.MoveDef m) {
        return readyAt(m.id());
    }

    /** False while this move cools down or within {@link #CAST_GAP} ticks of the last cast. */
    public boolean canCast(com.arcaneguilds.magic.kit.MoveDef m, long now) {
        return now >= readyAt(m.id()) && now >= lastCast + CAST_GAP;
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

    public void regen(float amount) {
        mana = Math.min(maxMana(), mana + amount);
    }

    public void study() {
        if (hasChosen()) training = Math.min(72, training + 1);
    }

    public int jewel() {
        return jewel;
    }

    public void earnJewel(int amount) {
        if (amount > 0) jewel = (int) Math.min(Integer.MAX_VALUE, (long) jewel + amount);
    }

    public boolean hasCompletedDefense() {
        return defense;
    }

    public void completeDefense() {
        defense = true;
    }
}
