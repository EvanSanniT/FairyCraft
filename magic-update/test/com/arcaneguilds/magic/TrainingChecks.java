package com.arcaneguilds.magic;

import net.minecraft.nbt.*;

import java.util.HashSet;

public final class TrainingChecks {
    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        var legacy = new CompoundTag();
        legacy.putString("element", "FIRE");
        legacy.putString("type", "HOLDER");
        legacy.putInt("primary_xp", 36);
        legacy.putInt("jewel", 319);
        legacy.putBoolean("defense_completed", true);
        var d = MagicData.CODEC.parse(NbtOps.INSTANCE, legacy).getOrThrow();
        check(
                !d.hasChosen() && d.jewel() == 319 && d.hasCompletedDefense() && d.training == 0,
                "Legacy migration");
        check(
                d.bind(School.GUNS_MAGIC, 0) && d.pending == 3 && !d.bind(School.FIRE, 0),
                "Atomic enrollment");
        d.pending = 2;
        d.commit(Move.TORNADO_SHOT, 1000);
        d.study();
        var copy =
                MagicData.CODEC
                        .parse(
                                NbtOps.INSTANCE,
                                MagicData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow())
                        .getOrThrow();
        check(
                copy.school == d.school
                        && copy.pending == 2
                        && copy.mana() == 81
                        && copy.ready == 1072
                        && copy.jewel() == 319,
                "Restart and migration retry");
        var ids = new HashSet<String>();
        for (var s : School.values())
            for (var m : s.moves)
                check(
                        ids.add(m.id)
                                && m.cost > 0
                                && (s.scene.startsWith("E") || s == School.LIGHTNING),
                        "Catalog metadata");
        check(
                School.values().length == 11
                        && ids.size() == 13
                        && ids.size() == Move.values().length,
                "Closed roster");
        System.out.println(
                "Ledger roster, migration, focus grants, cooldown and progression checks passed.");
    }
}
