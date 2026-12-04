package com.arcaneguilds.magic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

public final class TrainingChecks {
    public static void main(String[] args) {
        CompoundTag legacy = new CompoundTag();
        legacy.putString("type", "HOLDER");
        legacy.putString("element", "ICE");
        legacy.putFloat("mana", 74);
        legacy.putFloat("max_mana", 120);
        MagicData data = MagicData.CODEC.parse(NbtOps.INSTANCE, legacy).getOrThrow();
        require(data.type() == MagicType.HOLDER && data.element() == Element.ICE, "Legacy choice");
        require(data.mana() == 74 && data.maxMana() == 120, "Legacy mana");
        require(data.tier(0) == 0 && data.tier(1) == 0, "New spell ranks");
        require(data.practice(0, 100) && !data.practice(0, 199), "Timed practice gate");
        require(data.practice(1, 100), "Independent spell training");
        data.startCooldown(0, 100, 240);
        var encoded = MagicData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        MagicData loaded = MagicData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        require(!loaded.practice(0, 199) && loaded.practice(0, 200), "Practice gate survives reload");
        require(loaded.cooldownLeft(0, 201) == 139, "Cooldown survives reload");
        for (int i = 2; i < MagicData.ADEPT_XP; i++) {
            require(loaded.study(0), "Progress toward Adept");
        }
        require(loaded.tier(0) == 1 && loaded.tier(1) == 0, "Adept threshold and independent slots");
        for (int i = MagicData.ADEPT_XP; i < MagicData.MASTER_XP; i++) {
            require(loaded.study(0), "Progress toward Master");
        }
        require(loaded.tier(0) == 2 && !loaded.study(0), "Master threshold and cap");
        loaded.reset();
        require(!loaded.hasChosen() && loaded.experience(0) == 0 && loaded.cooldownLeft(0, 0) == 0, "Reset");
        checkLevelAndWallet(legacy);
        System.out.println("Passed training, rank, cooldown, mage level, wallet, and save migration checks.");
    }

    private static void checkLevelAndWallet(CompoundTag legacy) {
        legacy.putInt("primary_xp", 4);
        legacy.putInt("secondary_xp", 3);
        MagicData data = MagicData.CODEC.parse(NbtOps.INSTANCE, legacy).getOrThrow();
        require(data.jewel() == 0 && data.mageLevel().level() == 1, "Existing character starts with an empty wallet");
        data.study(1);
        require(data.mageLevel().level() == 2 && data.maxMana() == 125, "First level combines both spells");
        require(data.mageLevel().damageBonusPercent() == 2, "First spell damage bonus");
        data.earnJewel(19);
        data.regen(200);
        var saved = MagicData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        var restored = MagicData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        require(restored.mana() == 125 && restored.maxMana() == 125, "Reload preserves bonus mana exactly once");
        require(restored.jewel() == 19, "Wallet survives reload");
        for (int i = 0; i < MagicData.MASTER_XP; i++) {
            restored.study(0);
            restored.study(1);
        }
        require(restored.mageLevel().level() == 10 && restored.maxMana() == 165
            && restored.mageLevel().damageBonusPercent() == 18, "Maximum level bonuses");
        restored.reset();
        require(restored.jewel() == 19 && restored.mageLevel().level() == 1 && restored.maxMana() == 100,
            "Magic reset preserves the wallet and clears training bonuses");
    }

    private static void require(boolean condition, String check) {
        if (!condition) {
            throw new AssertionError(check);
        }
    }
}
