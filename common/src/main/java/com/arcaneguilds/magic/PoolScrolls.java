package com.arcaneguilds.magic;

import com.arcaneguilds.core.ArcaneGuilds;
import dev.architectury.event.events.common.LootEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

/** Fixed Wave B scroll sources in the same structure chest groups as the Step 4.9 world finds. */
public final class PoolScrolls {
    private PoolScrolls() {}

    public static void init() {
        var groups = ItemFinds.groups();
        LootEvent.MODIFY_LOOT_TABLE.register((key, context, builtin) -> {
            if (!builtin) return;
            for (var group : groups.entrySet()) {
                if (!LostHooks.matches(String.valueOf(key), group.getValue())) continue;
                var table = ResourceKey.create(Registries.LOOT_TABLE, ArcaneGuilds.id("pool_scrolls/" + group.getKey()));
                context.addPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                        .add(NestedLootTable.lootTableReference(table)));
                return;
            }
        });
    }
}
