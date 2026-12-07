package com.arcaneguilds.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public final class MagicData {
    // Legacy fields are deliberately unread except for the wallet and defense flag.
    public static final Codec<MagicData> CODEC =
            RecordCodecBuilder.create(
                    b ->
                            b.group(
                                            Codec.INT
                                                    .optionalFieldOf("ledger_schema", 0)
                                                    .forGetter(d -> 1),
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
                                                    .forGetter(MagicData::hasCompletedDefense))
                                    .apply(b, MagicData::new));
    public School school;
    public int revision, pending, training;
    public long ready, regenAfter;
    private float mana = 100;
    private int jewel;
    private boolean defense;

    public MagicData() {}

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
            boolean defense) {
        this.jewel = Math.max(0, jewel);
        this.defense = defense;
        if (schema == 1) {
            school = School.find(id);
            revision = Math.max(0, rev);
            if (school != null) {
                this.pending = pending & focusMask();
                this.training = Math.clamp(training, 0, 72);
                this.mana = Float.isFinite(mana) ? Math.clamp(mana, 0, maxMana()) : 100;
                this.ready = ready;
                regenAfter = regen;
            }
        }
    }

    public int focusMask() {
        return school == null || school.path != School.Path.HOLDER
                ? 0
                : (1 << school.moves.size()) - 1;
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
        return 100 + mageLevel().manaBonus();
    }

    public void commit(Move m, long now) {
        mana -= m.cost;
        ready = Math.max(ready, now + m.cooldown);
        regenAfter = now + 20;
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
