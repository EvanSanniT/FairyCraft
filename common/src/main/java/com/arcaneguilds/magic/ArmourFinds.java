package com.arcaneguilds.magic;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LootEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.List;
import java.util.Map;

/**
 * Step 4.7 fix round (Evan, Dec 19): "they shouldn't only get it from the story, they should be able to get armour from
 * quests too, as rewards or finding them". Sealed armour caches ({@link ArmourCache}) turn up in three places:
 * <ul><li>vanilla chests: richer structures hold rarer caches;</li>
 * <li>monsters a player kills: a small chance, bosses always drop one;</li>
 * <li>quests: the request board, guild defence and the weekly bounty call {@link #questReward}.</li></ul>
 * <p>Claude's numbers. Chance per chest roll, per kill.
 */
public final class ArmourFinds {
    private ArmourFinds() {}

    /** Chest tables (vanilla ids) and the chance of one cache of each rarity per chest. */
    static final Map<Rarity, Float> COMMON_CHESTS = Map.of(Rarity.COMMON, .10f, Rarity.UNCOMMON, .04f);
    static final Map<Rarity, Float> TEMPLE_CHESTS = Map.of(Rarity.UNCOMMON, .08f, Rarity.RARE, .03f);
    static final Map<Rarity, Float> DEEP_CHESTS = Map.of(Rarity.RARE, .08f, Rarity.EPIC, .03f, Rarity.LEGENDARY, .006f);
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

    /** Per-kill chance of a cache from an ordinary monster, by rarity. */
    static final float MOB_COMMON = .006f, MOB_UNCOMMON = .002f, MOB_RARE = .0005f;

    public static void init() {
        LootEvent.MODIFY_LOOT_TABLE.register((key, context, builtin) -> {
            if (!builtin) return;
            String id = String.valueOf(key);
            if (LostHooks.matches(id, COMMON_TABLES)) COMMON_CHESTS.forEach((r, c) -> context.addPool(pool(r, c)));
            if (LostHooks.matches(id, TEMPLE_TABLES)) TEMPLE_CHESTS.forEach((r, c) -> context.addPool(pool(r, c)));
            if (LostHooks.matches(id, DEEP_TABLES)) DEEP_CHESTS.forEach((r, c) -> context.addPool(pool(r, c)));
        });
        EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (source != null && source.getEntity() instanceof ServerPlayer p && entity != p) onKill(p, entity);
            return EventResult.pass();
        });
    }

    private static LootPool.Builder pool(Rarity rarity, float chance) {
        return LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(chance))
                .add(LootItem.lootTableItem(ModRegistry.ARMOUR_CACHES.get(rarity).get()));
    }

    /** Vanilla bosses always drop a cache; other monsters rarely do. Practice dummies and the arena give nothing. */
    static void onKill(ServerPlayer p, LivingEntity victim) {
        if (!(victim instanceof Enemy) || PracticeArena.active(p)) return;
        Rarity drop = boss(victim);
        if (drop == null) {
            float roll = p.getRandom().nextFloat();
            drop = roll < MOB_RARE ? Rarity.RARE : roll < MOB_RARE + MOB_UNCOMMON ? Rarity.UNCOMMON
                    : roll < MOB_RARE + MOB_UNCOMMON + MOB_COMMON ? Rarity.COMMON : null;
        }
        if (drop != null) victim.spawnAtLocation(cache(drop));
    }

    static Rarity boss(LivingEntity victim) {
        if (victim instanceof EnderDragon) return Rarity.LEGENDARY;
        if (victim instanceof WitherBoss || victim instanceof Warden) return Rarity.EPIC;
        return null;
    }

    public static ItemStack cache(Rarity rarity) {
        return new ItemStack(ModRegistry.ARMOUR_CACHES.get(rarity).get());
    }

    /**
     * Quest hook: hands a cache to {@code p} (into the inventory, or dropped at their feet when full). The request
     * board, guild defence and the weekly bounty use it; step 4.3's quests call it with their own rarity.
     */
    public static void questReward(ServerPlayer p, Rarity rarity) {
        if (p == null || rarity == null) return;
        var stack = cache(rarity);
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    /** Request-board jobs: a 1 in 4 chance of a Common cache, 1 in 20 of an Uncommon one. */
    public static void boardJob(ServerPlayer p) {
        float roll = p.getRandom().nextFloat();
        if (roll < .05f) questReward(p, Rarity.UNCOMMON);
        else if (roll < .30f) questReward(p, Rarity.COMMON);
    }
}
