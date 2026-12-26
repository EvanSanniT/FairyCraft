package com.arcaneguilds.magic;

import com.arcaneguilds.core.registry.ModRegistry;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LootEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.List;
import java.util.Map;

/** Step 3.2 wiring: sources, teacher attributes, spawn task, trial hooks, the 1v1 rule and the rare loot. */
public final class LostHooks {
    private LostHooks() {}

    /**
     * Loot tables (vanilla ids) and the chance of one Lost item per chest. Evan (Dec 18): Lost Magic must be extremely
     * rare, so lacrima 0.1% and tomes 0.2% (were 0.2% and 0.5%). A chest rolls its loot once and the item is used up,
     * so each find is one and done.
     */
    public static final float LACRIMA_CHANCE = 0.001f, TOME_CHANCE = 0.002f;
    public static final List<String> LACRIMA_TABLES =
            List.of("minecraft:chests/ancient_city", "minecraft:chests/ancient_city_ice_box");
    public static final List<String> TOME_TABLES =
            List.of("minecraft:chests/stronghold_library", "betterstrongholds:*library", "minecraft:chests/ancient_city");

    public static void init() {
        LostSources.init();
        EntityAttributeRegistry.register(ModRegistry.DRAGON_TEACHER, LostTeacher::attributes);
        EntityAttributeRegistry.register(ModRegistry.SHRINE_KEEPER, LostTeacher::attributes);
        EntityAttributeRegistry.register(ModRegistry.MIRROR_DEMON, LostTeacher::attributes);
        EntityAttributeRegistry.register(ModRegistry.ZODIAC_HOST, com.arcaneguilds.world.spirit.ZodiacHost::attributes);
        EntityAttributeRegistry.register(ModRegistry.TOWNSPERSON, com.arcaneguilds.quest.Townsperson::attributes);
        EntityAttributeRegistry.register(ModRegistry.WAYFARER, com.arcaneguilds.quest.Townsperson::attributes);
        EntityAttributeRegistry.register(ModRegistry.QUEST_NPC, com.arcaneguilds.quest.QuestNpc::attributes);
        EntityAttributeRegistry.register(ModRegistry.STORY_MAGE, com.arcaneguilds.quest.StoryMage::attributes);
        EntityAttributeRegistry.register(ModRegistry.RUNE_KNIGHT, com.arcaneguilds.quest.StoryMage::attributes);
        EntityAttributeRegistry.register(ModRegistry.SCENE_MAGE, com.arcaneguilds.quest.StoryMage::attributes);
        EntityAttributeRegistry.register(ModRegistry.STORY_BEAST, com.arcaneguilds.quest.StoryBeast::attributes);
        EntityAttributeRegistry.register(ModRegistry.CUBE_GUARD, com.arcaneguilds.quest.StoryMage::attributes);
        EntityAttributeRegistry.register(ModRegistry.GATE_DEMON, com.arcaneguilds.world.tartaros.GateDemon::attributes);
        EntityAttributeRegistry.register(ModRegistry.SPIRIT_COMPANION, SpiritCompanion::attributes);  // step 4.8b
        TickEvent.SERVER_POST.register(TeacherSpawns::tick);
        TickEvent.SERVER_POST.register(LostFinder::tick);
        dev.architectury.event.events.common.LifecycleEvent.SERVER_STOPPING.register(s -> LostFinder.stop());
        TickEvent.SERVER_POST.register(IcedShell::tick);
        TickEvent.PLAYER_POST.register(p -> {
            if (p instanceof ServerPlayer sp && sp.tickCount % 20 == 0) LostSources.tickPlayer(sp);
        });
        EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (source != null && source.getEntity() instanceof ServerPlayer p && entity != p) LostSources.onKill(p, entity);
            return EventResult.pass();
        });
        EntityEvent.LIVING_HURT.register((entity, source, amount) -> {
            if (LostTeacher.arenaBlocks(entity, source)) return EventResult.interruptFalse();
            if (IcedShell.blocks(entity, source)) return EventResult.interruptFalse();
            if (entity instanceof ServerPlayer p && amount > 0) Casting.observeDamage(p);
            return EventResult.pass();
        });
        LootEvent.MODIFY_LOOT_TABLE.register((key, context, builtin) -> {
            if (!builtin) return;
            String id = String.valueOf(key);
            if (matches(id, LACRIMA_TABLES)) context.addPool(pool(LACRIMA_CHANCE, "dragon_lacrima_"));
            if (matches(id, TOME_TABLES)) context.addPool(pool(TOME_CHANCE, "lost_tome_"));
        });
    }

    /** Works whether the event hands over a ResourceKey ("ResourceKey[... / id]") or a ResourceLocation. */
    /**
     * {@code key} is a loot table id or a ResourceKey's text. A table entry ending in {@code *} matches every chest
     * table of that prefix (step 4.11: {@code betterdungeons:*} covers all of YUNG's dungeon chests, whose paths can
     * change between versions); "chest" must appear in the path.
     */
    static boolean matches(String key, List<String> tables) {
        int slash = key.lastIndexOf(" / ");
        String id = slash >= 0 && key.endsWith("]") ? key.substring(slash + 3, key.length() - 1) : key;
        for (String t : tables) {
            if (id.equals(t)) return true;
            int star = t.indexOf('*');                                       // "mod:*library": that mod's chests with "library" in the name
            if (star >= 0 && star < t.length() - 1 && id.startsWith(t.substring(0, star)) && id.contains("chest") && id.contains(t.substring(star + 1))) return true;
            if (t.endsWith("*") && id.startsWith(t.substring(0, t.length() - 1)) && id.contains("chest")) return true;
        }
        return false;
    }

    private static LootPool.Builder pool(float chance, String prefix) {
        var b = LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(chance));
        for (Map.Entry<String, java.util.function.Supplier<net.minecraft.world.item.Item>> e : ModRegistry.LOST_ITEMS.entrySet())
            if (e.getKey().startsWith(prefix)) b.add(LootItem.lootTableItem(e.getValue().get()));
        return b;
    }
}
