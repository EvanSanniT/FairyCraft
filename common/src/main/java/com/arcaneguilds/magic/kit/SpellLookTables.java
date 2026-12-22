package com.arcaneguilds.magic.kit;

import com.arcaneguilds.magic.kit.SlayerLookTable.Look;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every table of spell looks drawn by {@code client/fx/SpellMotions}, by preset id (= move id). */
public final class SpellLookTables {
    private SpellLookTables() {}

    public static final Map<String, Look> ALL = all();

    private static Map<String, Look> all() {
        var looks = new LinkedHashMap<String, Look>();
        for (var table : List.of(SlayerLookTable.LOOKS, SoulLookTable.LOOKS, BeastLookTable.LOOKS, HolderLookTable.LOOKS, CasterLookTable.LOOKS)) looks.putAll(table);
        return Collections.unmodifiableMap(looks);
    }
}
