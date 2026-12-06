package com.arcaneguilds.magic;

/** Mage level is derived from completed Ledger-era jobs. */
public record MageLevel(int training) {
    public static final int POINTS_PER_LEVEL = 8;
    public static final int MAX_TRAINING = 72;

    public MageLevel {
        training = Math.clamp(training, 0, MAX_TRAINING);
    }

    public int level() {
        return 1 + training / POINTS_PER_LEVEL;
    }

    public int manaBonus() {
        return 5 * (level() - 1);
    }

    public int power() {
        return 100 + 8 * (level() - 1);
    }

    public float spellDamage(float rankedBaseDamage) {
        return rankedBaseDamage * power() / 100f;
    }
}
