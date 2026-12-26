package com.arcaneguilds.magic;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import dev.architectury.event.events.common.LootEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.List;

/** Connects the armour loot tables to vanilla structures and mobs on both loaders. */
public final class ArmourFinds {
    private ArmourFinds() {}

    static final List<String> COMMON_TABLES = List.of("minecraft:chests/simple_dungeon",
            "minecraft:chests/abandoned_mineshaft", "minecraft:chests/village/village_weaponsmith",
            "minecraft:chests/village/village_armorer", "minecraft:chests/shipwreck_supply",
            "minecraft:chests/ruined_portal", "minecraft:chests/igloo_chest");
    static final List<String> TEMPLE_TABLES = List.of("minecraft:chests/desert_pyramid",
            "minecraft:chests/jungle_temple", "minecraft:chests/shipwreck_treasure", "minecraft:chests/pillager_outpost",
            "minecraft:chests/buried_treasure", "minecraft:chests/underwater_ruin_big", "minecraft:chests/trial_chambers/reward");
    static final List<String> DEEP_TABLES = List.of("minecraft:chests/stronghold_corridor",
            "minecraft:chests/woodland_mansion", "minecraft:chests/bastion_treasure", "minecraft:chests/end_city_treasure",
            "minecraft:chests/ancient_city", "minecraft:chests/nether_bridge");

    static final List<String> MONSTER_TABLES = List.of("minecraft:entities/zombie", "minecraft:entities/husk",
            "minecraft:entities/drowned", "minecraft:entities/skeleton", "minecraft:entities/stray",
            "minecraft:entities/bogged", "minecraft:entities/creeper", "minecraft:entities/spider",
            "minecraft:entities/cave_spider", "minecraft:entities/pillager", "minecraft:entities/vindicator",
            "minecraft:entities/evoker", "minecraft:entities/blaze", "minecraft:entities/wither_skeleton",
            "minecraft:entities/guardian", "minecraft:entities/shulker", "minecraft:entities/breeze",
            // Ravagers come with every raid wave, so raid farms would make a boss chance farmable: monster odds only.
            "minecraft:entities/ravager");
    static final List<String> BOSS_TABLES = List.of("minecraft:entities/wither", "minecraft:entities/warden",
            "minecraft:entities/elder_guardian");
    static final List<String> DRAGON_TABLE = List.of("minecraft:entities/ender_dragon");

    public static void init() {
        LootEvent.MODIFY_LOOT_TABLE.register((key, context, builtin) -> {
            if (!builtin) return;
            String id = String.valueOf(key);
            if (LostHooks.matches(id, COMMON_TABLES)) context.addPool(pool("common_chest"));
            else if (LostHooks.matches(id, TEMPLE_TABLES)) context.addPool(pool("temple_chest"));
            else if (LostHooks.matches(id, DEEP_TABLES)) context.addPool(pool("deep_chest"));
            else if (LostHooks.matches(id, MONSTER_TABLES)) context.addPool(pool("monster"));
            else if (LostHooks.matches(id, BOSS_TABLES)) context.addPool(pool("boss"));
            else if (LostHooks.matches(id, DRAGON_TABLE)) context.addPool(pool("dragon"));
        });
    }

    private static LootPool.Builder pool(String table) {
        var key = ResourceKey.create(Registries.LOOT_TABLE, ArcaneGuilds.id("armour/" + table));
        return LootPool.lootPool().setRolls(ConstantValue.exactly(1)).add(NestedLootTable.lootTableReference(key));
    }

    public static ItemStack cache(Rarity rarity) {
        return new ItemStack(ModRegistry.ARMOUR_CACHES.get(rarity).get());
    }

    /** Request-board jobs have a 25% chance of a Common cache and a 5% chance of an Uncommon one. */
    public static void boardJob(ServerPlayer p) {
        float roll = p.getRandom().nextFloat();
        if (roll < .05f) Armour.grantReward(p, Rarity.UNCOMMON);
        else if (roll < .30f) Armour.grantReward(p, Rarity.COMMON);
    }
}
