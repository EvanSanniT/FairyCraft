package com.arcaneguilds.magic;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.event.events.common.LootEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Step 4.9: where the school magic items come from. Items arrive in sealed Magic Item Satchels (one per rarity),
 * like the armour caches. Opening one adds an item of that rarity from the opener's own magic to their Arsenal.
 * <ul>
 *     <li>Bosses always drop a satchel and mini-bosses sometimes do. Ordinary monsters rarely do. The rarity is
 *     rolled for the killer's rating (prestige x 100 + level), one band higher for bosses.</li>
 *     <li>Anti-farming: kills only count when the player hurt the mob in the last 5 seconds and it wasn't packed into
 *     a farm (three or more of its kind within a block and a half). The same mob type killed again and again in one
 *     area pays less and less (the count resets after 10 minutes).</li>
 *     <li>Each player earns each item once. A satchel whose items the player has all earned pays Jewel instead.</li>
 *     <li>Structure chests use the groups in {@code data/arcaneguilds/magic/item_finds.json}, so step 4.11 can add
 *     YUNG's and Dungeons and Taverns chests without code. A Lost Magic teacher leaves a Rare satchel when it
 *     teaches. Quests and the job board hand out satchels by rarity.</li>
 *     <li>The gold Zodiac keys come only out of satchels marked as a reward of a story, rare or S-rank quest (Evan,
 *     Dec 24 2026). Any other satchel gives a Celestial mage a silver key in their place.</li>
 * </ul>
 */
public final class ItemFinds {
    private ItemFinds() {}

    public static final String SAVE_KEY = "arcaneguilds.items_earned";
    public static final TagKey<EntityType<?>> BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, ArcaneGuilds.id("bosses"));
    public static final TagKey<EntityType<?>> MINI_BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, ArcaneGuilds.id("mini_bosses"));

    /** Chance of a satchel: boss, mini-boss, ordinary monster. */
    static final float BOSS_CHANCE = 1f, MINI_BOSS_CHANCE = .15f, MONSTER_CHANCE = .002f;
    /** Jewel paid by a satchel whose items the player has all earned, by rarity (same as armour caches). */
    static final int[] DUPLICATE_JEWEL = {1000, 2000, 4000, 8000, 16_000};
    /** How recently the killer must have hurt the mob. */
    static final int PLAYER_HIT_TICKS = 100;
    /** Repeat kills of one type in one area are forgotten after this long (10 minutes). */
    static final long REPEAT_WINDOW = 12_000;
    /** Areas are 64 x 64 blocks (4 x 4 chunks). */
    static final int AREA_SHIFT = 6;

    /**
     * Rarity weights (Common to Legendary) by rating band: D rank, C-A rank, S rank, Prestige I-II, Prestige III+.
     * Bosses roll one band higher.
     */
    static final int[][] WEIGHTS = {
            {70, 25, 5, 0, 0},
            {45, 35, 15, 5, 0},
            {25, 35, 25, 12, 3},
            {10, 30, 30, 22, 8},
            {5, 20, 30, 30, 15}};

    private static final Map<UUID, Map<String, ArrayDeque<Long>>> RECENT = new HashMap<>();

    // ---------------------------------------------------------------- chests

    public static void init() {
        var groups = groups();
        LootEvent.MODIFY_LOOT_TABLE.register((key, context, builtin) -> {
            if (!builtin) return;
            String id = String.valueOf(key);
            for (var e : groups.entrySet())
                if (LostHooks.matches(id, e.getValue())) {
                    var table = ResourceKey.create(Registries.LOOT_TABLE, ArcaneGuilds.id("item_finds/" + e.getKey()));
                    context.addPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                            .add(NestedLootTable.lootTableReference(table)));
                    return;
                }
        });
    }

    /** The chest groups from the bundled data table: group name to vanilla (or mod) loot table ids. */
    public static Map<String, List<String>> groups() {
        var out = new LinkedHashMap<String, List<String>>();
        try (var in = ItemFinds.class.getResourceAsStream("/data/arcaneguilds/magic/item_finds.json")) {
            if (in == null) return out;
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            var chests = root.getAsJsonObject("chests");
            for (var e : chests.entrySet()) {
                var tables = new ArrayList<String>();
                for (var t : e.getValue().getAsJsonArray()) tables.add(t.getAsString());
                out.put(e.getKey(), List.copyOf(tables));
            }
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().error("Bad item_finds.json", ex);
        }
        return out;
    }

    // ---------------------------------------------------------------- kills

    /** Death hook: maybe drops a satchel where the mob died. Returns the rarity dropped, or null. */
    public static Rarity onKill(ServerPlayer killer, LivingEntity mob) {
        return killer == null ? null : onKill(killer, mob, killer.getRandom().nextFloat());
    }

    /** {@link #onKill(ServerPlayer, LivingEntity)} with the chance roll given (0 to 1), for tests. */
    public static Rarity onKill(ServerPlayer killer, LivingEntity mob, float roll) {
        if (killer == null || mob == null || mob instanceof ServerPlayer
                || mob instanceof com.arcaneguilds.world.tartaros.GateDemon             // Tartaros pays a whole party alike (GateSpoils)
                || mob instanceof com.arcaneguilds.world.tartaros.CubeGuard) return null;
        boolean boss = mob.getType().is(BOSSES);
        boolean mini = !boss && mob.getType().is(MINI_BOSSES);
        if (!boss && !mini && !(mob instanceof Enemy)) return null;
        if (!countsAsHunt(killer, mob)) return null;
        float share = repeatShare(killer, mob);
        com.arcaneguilds.pet.MysteryEggs.hunted(killer, mob, boss, share);
        com.arcaneguilds.crate.Crates.hunted(killer, mob, boss ? com.arcaneguilds.crate.CrateRules.Foe.BOSS
                : mini ? com.arcaneguilds.crate.CrateRules.Foe.MINI_BOSS : com.arcaneguilds.crate.CrateRules.Foe.MONSTER, share);  // crate key fragments
        float chance = (boss ? BOSS_CHANCE : mini ? MINI_BOSS_CHANCE : MONSTER_CHANCE) * share;
        if (roll >= chance) return null;
        Rarity rarity = roll(rating(killer), boss ? 1 : 0, killer.getRandom());
        mob.spawnAtLocation(satchel(rarity));
        return rarity;
    }

    /** False for farm kills: the player didn't hurt it lately, or it was packed in with its kind. */
    public static boolean countsAsHunt(ServerPlayer killer, LivingEntity mob) {
        if (mob.getLastHurtByMob() != killer || mob.tickCount - mob.getLastHurtByMobTimestamp() > PLAYER_HIT_TICKS)
            return false;
        var box = mob.getBoundingBox().inflate(1.5);
        int packed = mob.level().getEntities(mob, box, e -> e.getType() == mob.getType()).size();
        return packed < 2;
    }

    /** 1, then less for each recent kill of this mob type in this area (1 / (1 + kills / 4)), and records the kill. */
    static float repeatShare(ServerPlayer killer, LivingEntity mob) {
        long now = killer.serverLevel().getGameTime();
        String key = EntityType.getKey(mob.getType()) + "@" + mob.level().dimension().location() + "@"
                + (mob.getBlockX() >> AREA_SHIFT) + "," + (mob.getBlockZ() >> AREA_SHIFT);
        var kills = RECENT.computeIfAbsent(killer.getUUID(), k -> new HashMap<>())
                .computeIfAbsent(key, k -> new ArrayDeque<>());
        while (!kills.isEmpty() && now - kills.peekFirst() > REPEAT_WINDOW) kills.pollFirst();
        float share = 1f / (1f + kills.size() / 4f);
        kills.addLast(now);
        return share;
    }

    /** Forgets a player's recent kills (log out, tests). */
    public static void forget(ServerPlayer p) {
        RECENT.remove(p.getUUID());
    }

    // ---------------------------------------------------------------- rewards

    /** A rarity for this rating; {@code bonus} moves the band up (bosses 1, Lost Magic lairs 2). */
    public static Rarity roll(int rating, int bonus, RandomSource random) {
        int band = rating < 50 ? 0 : rating < 85 ? 1 : rating < 100 ? 2 : rating < 300 ? 3 : 4;
        int[] w = WEIGHTS[Math.min(WEIGHTS.length - 1, band + Math.max(0, bonus))];
        int total = 0;
        for (int x : w) total += x;
        int r = random.nextInt(total);
        for (int i = 0; i < w.length; i++) {
            if (r < w[i]) return Rarity.values()[i];
            r -= w[i];
        }
        return Rarity.COMMON;
    }

    public static ItemStack satchel(Rarity rarity) {
        return new ItemStack(ModRegistry.ITEM_SATCHELS.get(rarity).get());
    }

    /** Gives a satchel of {@code rarity} (job board, events). */
    public static boolean grantReward(ServerPlayer player, Rarity rarity) {
        return grantReward(player, rarity, false);
    }

    /** Gives a satchel; {@code quest}: from a story, rare or S-rank quest, so it can hold a gold Zodiac key. */
    public static boolean grantReward(ServerPlayer player, Rarity rarity, boolean quest) {
        if (player == null || rarity == null) return false;
        var stack = satchel(rarity);
        if (quest) CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putBoolean(QUEST_MARK, true));
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        return true;
    }

    private static final String QUEST_MARK = "arcaneguilds.quest_reward";

    public static boolean fromQuest(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(QUEST_MARK);
    }

    /** The twelve gold Zodiac keys are Celestial's Epic and Legendary items. */
    static boolean goldKey(String school, ArsenalEntry e) {
        return e.id().startsWith(ArcaneGuilds.MODID + ":key_") && school.equals(ArcaneGuilds.MODID + ":celestial_spirit")
                && e.rarity().ordinal() >= Rarity.EPIC.ordinal();
    }

    /** What a satchel can still give this mage: items of its rarity they haven't earned. In place of gold keys, the best silver ones left. */
    static List<ArsenalEntry> choices(String school, List<ArsenalEntry> arsenal, Rarity rarity, java.util.function.Predicate<String> has, boolean quest) {
        boolean gold = false;
        for (int r = rarity.ordinal(); r >= 0; r--) {
            var out = new ArrayList<ArsenalEntry>();
            for (var e : arsenal) {
                if (e.rarity().ordinal() != r || !e.sourceMob().isEmpty()) continue;
                if (!quest && goldKey(school, e)) gold = true;
                else if (!has.test(e.id())) out.add(e);
            }
            if (!out.isEmpty() || !gold) return out;
        }
        return List.of();
    }

    /** A rated satchel for the player (boss rewards). */
    public static void grantRolled(ServerPlayer player, int bonus) {
        grantReward(player, roll(rating(player), bonus, player.getRandom()));
    }

    /** Request-board jobs: a 10% chance of a Common satchel and a 3% chance of an Uncommon one. */
    public static void boardJob(ServerPlayer p) {
        float roll = p.getRandom().nextFloat();
        if (roll < .03f) grantReward(p, Rarity.UNCOMMON);
        else if (roll < .13f) grantReward(p, Rarity.COMMON);
    }

    /** A Lost Magic teacher leaves a Rare (or better) satchel for its new student. */
    public static void lairGift(ServerPlayer p) {
        grantReward(p, roll(Math.max(rating(p), 100), 2, p.getRandom()));
    }

    /**
     * Opens a satchel: one not yet earned item of {@code rarity} from the opener's magic (not one only a certain mob
     * gives), added to their Arsenal. Pays Jewel when every such item is earned. Returns the item id, "jewel", or null
     * when the satchel stays sealed: no magic chosen yet, or no room on the shelf.
     */
    public static String open(ServerPlayer player, Rarity rarity, RandomSource random) {
        return open(player, rarity, random, false);
    }

    /** {@code quest}: the satchel is marked as a quest reward ({@link #fromQuest}). */
    public static String open(ServerPlayer player, Rarity rarity, RandomSource random, boolean quest) {
        var catalog = MagicKits.active();
        var magic = PlayerStore.INSTANCE.magic(player);
        if (!magic.hasChosen()) {
            player.displayClientMessage(Component.translatable("satchel.arcaneguilds.no_magic"), true);
            return null;
        }
        var school = catalog.schools().get(magic.schoolId());
        var earned = earned(player);
        List<ArsenalEntry> open = school == null ? List.of() : choices(magic.schoolId(), school.arsenal(), rarity,
                id -> earned.contains(id) || magic.collection().arsenal().contains(id), quest);
        if (!open.isEmpty()) {
            var pick = open.get(random.nextInt(open.size()));
            String why = ArsenalRules.problem(catalog, magic, pick.id());
            if (why == null && ArsenalRules.grant(catalog, magic, pick.id())) {
                PlayerStore.INSTANCE.setMagic(player, magic);
                earn(player, pick.id());
                com.arcaneguilds.magic.progress.Mastery.banner(player, "Found " + pick.title() + "!");
                player.displayClientMessage(Component.translatable("satchel.arcaneguilds.found", pick.title(),
                        Component.literal(pick.rarity().label).withColor(pick.rarity().color),
                        Component.keybind("key.arcaneguilds.swap_item")), false);
                ModNetwork.sync(player);
                return pick.id();
            }
            player.displayClientMessage(Component.literal("The satchel stays sealed. " + why), false);
            return null;
        }
        int jewel = DUPLICATE_JEWEL[rarity.ordinal()];
        Jewels.pay(player, jewel, "FairyCraft: item satchel");
        player.displayClientMessage(Component.translatable("satchel.arcaneguilds.jewel", Jewels.amount(jewel)), false);
        ModNetwork.sync(player);
        return "jewel";
    }

    /** Item ids this player has earned from satchels (kept even if later taken off the shelf). */
    public static List<String> earned(ServerPlayer p) {
        var out = new ArrayList<String>();
        for (var t : PlayerStore.INSTANCE.extra(p).getList(SAVE_KEY, 8)) out.add(t.getAsString());
        return out;
    }

    private static void earn(ServerPlayer p, String id) {
        CompoundTag extra = PlayerStore.INSTANCE.extra(p);
        ListTag list = extra.getList(SAVE_KEY, 8);
        list.add(StringTag.valueOf(id));
        extra.put(SAVE_KEY, list);
    }

    static int rating(ServerPlayer p) {
        var magic = PlayerStore.INSTANCE.magic(p);
        return magic.prestige() * 100 + magic.level();
    }
}
