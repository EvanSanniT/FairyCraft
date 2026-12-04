package com.arcaneguilds.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public final class MagicData {
    public static final float START_MAX_MANA = 100;
    public static final float MANA_CAP = 200;
    public static final int ADEPT_XP = 12;
    public static final int MASTER_XP = 36;
    private static final int PRACTICE_INTERVAL = 100;

    public static final Codec<MagicData> CODEC = RecordCodecBuilder.create(builder -> builder.group(
        Codec.STRING.optionalFieldOf("type", "NONE").forGetter(data -> data.type.name()),
        Codec.STRING.optionalFieldOf("element", "NONE").forGetter(data -> data.element.name()),
        Codec.FLOAT.optionalFieldOf("mana", START_MAX_MANA).forGetter(MagicData::mana),
        Codec.FLOAT.optionalFieldOf("max_mana", START_MAX_MANA).forGetter(data -> data.baseMaxMana),
        Codec.INT.optionalFieldOf("primary_xp", 0).forGetter(data -> data.experience(0)),
        Codec.INT.optionalFieldOf("secondary_xp", 0).forGetter(data -> data.experience(1)),
        Codec.LONG.optionalFieldOf("primary_cooldown", 0L).forGetter(data -> data.cooldownUntil[0]),
        Codec.LONG.optionalFieldOf("secondary_cooldown", 0L).forGetter(data -> data.cooldownUntil[1]),
        Codec.LONG.optionalFieldOf("primary_practice_after", 0L).forGetter(data -> data.practiceAfter[0]),
        Codec.LONG.optionalFieldOf("secondary_practice_after", 0L).forGetter(data -> data.practiceAfter[1]),
        Codec.INT.optionalFieldOf("jewel", 0).forGetter(MagicData::jewel),
        Codec.BOOL.optionalFieldOf("defense_completed", false).forGetter(MagicData::hasCompletedDefense),
        Codec.BOOL.optionalFieldOf("silver_contract", false).forGetter(MagicData::hasSilverContract),
        Codec.LONG.optionalFieldOf("silver_cooldown", 0L).forGetter(data -> data.silverCooldown)
    ).apply(builder, (type, element, mana, maximum, primary, secondary, firstCooldown, secondCooldown,
                     firstPractice, secondPractice, jewel, defenseCompleted, silverContract, silverCooldown) -> {
        MagicData data = new MagicData(MagicType.byName(type), Element.byName(element), mana, maximum);
        data.experience[0] = Math.clamp(primary, 0, MASTER_XP);
        data.experience[1] = Math.clamp(secondary, 0, MASTER_XP);
        data.cooldownUntil[0] = firstCooldown;
        data.cooldownUntil[1] = secondCooldown;
        data.practiceAfter[0] = firstPractice;
        data.practiceAfter[1] = secondPractice;
        data.mana = Math.clamp(mana, 0f, data.maxMana());
        data.jewel = Math.max(0, jewel);
        data.defenseCompleted = defenseCompleted;
        data.silverContract = silverContract;
        data.silverCooldown = Math.max(0L, silverCooldown);
        return data;
    }));

    private MagicType type;
    private Element element;
    private float mana;
    private float baseMaxMana;
    private int jewel;
    private boolean defenseCompleted;
    private boolean silverContract;
    private long silverCooldown;
    private final int[] experience = new int[2];
    private final long[] cooldownUntil = new long[2];
    private final long[] practiceAfter = new long[2];

    public MagicData() {
        this(MagicType.NONE, Element.NONE, START_MAX_MANA, START_MAX_MANA);
    }

    public MagicData(MagicType type, Element element, float mana, float maxMana) {
        this.type = type;
        this.element = element;
        this.baseMaxMana = Math.clamp(maxMana, START_MAX_MANA, MANA_CAP);
        this.mana = Math.clamp(mana, 0, this.baseMaxMana);
    }

    public MagicType type() { return type; }
    public Element element() { return element; }
    public float mana() { return mana; }
    public float maxMana() { return baseMaxMana + mageLevel().manaBonus(); }
    public MageLevel mageLevel() { return new MageLevel(experience[0] + experience[1]); }
    public int jewel() { return jewel; }

    public boolean trySpendJewel(int amount) {
        if (amount < 0 || jewel < amount) {
            return false;
        }
        jewel -= amount;
        return true;
    }

    public boolean hasCompletedDefense() { return defenseCompleted; }
    public void completeDefense() { defenseCompleted = true; }
    public boolean hasSilverContract() { return silverContract; }
    public void signSilverContract() { silverContract = true; }
    public long silverCooldownLeft(long time) { return Math.max(0, silverCooldown - time); }
    public void startSilverCooldown(long time, int ticks) { silverCooldown = time + ticks; }

    public void earnJewel(int amount) {
        if (amount > 0) {
            jewel = (int) Math.min(Integer.MAX_VALUE, (long) jewel + amount);
        }
    }
    public int experience(int slot) { return experience[slot]; }

    public boolean hasChosen() {
        return type != MagicType.NONE && element != Element.NONE;
    }

    public void choose(MagicType type, Element element) {
        this.type = type;
        this.element = element;
        mana = maxMana();
    }

    public void reset() {
        choose(MagicType.NONE, Element.NONE);
        baseMaxMana = START_MAX_MANA;
        mana = START_MAX_MANA;
        for (int slot = 0; slot < 2; slot++) {
            experience[slot] = 0;
            cooldownUntil[slot] = 0;
            practiceAfter[slot] = 0;
        }
    }

    public void regen(float amount) {
        mana = Math.min(maxMana(), mana + amount);
    }

    public boolean trySpend(float amount) {
        if (mana < amount) {
            return false;
        }
        mana -= amount;
        return true;
    }

    public void growMaxMana(float amount) {
        baseMaxMana = Math.min(MANA_CAP, baseMaxMana + amount);
    }

    public boolean onCooldown(int slot, long time) {
        return cooldownLeft(slot, time) > 0;
    }

    public long cooldownLeft(int slot, long time) {
        return Math.max(0, cooldownUntil[slot] - time);
    }

    public void startCooldown(int slot, long time, int ticks) {
        cooldownUntil[slot] = time + ticks;
    }

    public int tier(int slot) {
        int points = experience(slot);
        if (points >= MASTER_XP) {
            return 2;
        }
        return points >= ADEPT_XP ? 1 : 0;
    }

    boolean practice(int slot, long time) {
        if (time < practiceAfter[slot] || experience[slot] >= MASTER_XP) {
            return false;
        }
        practiceAfter[slot] = time + PRACTICE_INTERVAL;
        return study(slot);
    }

    public boolean study(int slot) {
        if (experience[slot] >= MASTER_XP) {
            return false;
        }
        experience[slot]++;
        return true;
    }
}
