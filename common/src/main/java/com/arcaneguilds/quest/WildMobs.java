package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import dev.architectury.core.item.ArchitecturySpawnEggItem;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.level.entity.SpawnPlacementsRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import dev.architectury.registry.level.biome.BiomeModifications;
import dev.architectury.hooks.level.biome.BiomeProperties;
import dev.architectury.hooks.level.biome.SpawnProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Who lives in the wilds ({@link WildLands}): bandits, dark mages, Vulcans and the {@link WildBeast beasts}. Unlike
 * Minecraft's monsters they are about by day too. How many of each there are in our own biomes is in make_wild.py; in
 * Minecraft's biomes there are fewer ({@link #visit}).
 */
public final class WildMobs {
    private WildMobs() {}

    public static final RegistrySupplier<EntityType<WildBandit>> BANDIT = type("bandit", WildBandit::new, .6f, 1.95f, 1.74f);
    public static final RegistrySupplier<EntityType<WildMage>> DARK_MAGE = type("dark_mage", WildMage::new, .6f, 1.95f, 1.74f);
    public static final RegistrySupplier<EntityType<WildVulcan>> VULCAN = type("vulcan", WildVulcan::new, 1.5f, 2.7f, 2.2f);

    /** The beasts, by kind. */
    public static final Map<WildBeast.Kind, RegistrySupplier<EntityType<WildBeast>>> BEASTS = new EnumMap<>(WildBeast.Kind.class);
    private static final Map<WildBeast.Kind, Supplier<Item>> BEAST_EGGS = new EnumMap<>(WildBeast.Kind.class);
    private static final int[][] EGG = {{0xEC96AC, 0x605280}, {0x4A7654, 0xCEC492}, {0xE6A24A, 0x54301E}, {0xBC8C5C, 0x746E70}, {0x967050, 0x607A54}, {0x608660, 0x322C42}, {0x8E908E, 0x8CEC96}, {0x3A3648, 0xECECF4}, {0x54924A, 0xF08E2C}, {0x3AA0B2, 0xFA9660}};

    static {
        for (var k : WildBeast.Kind.values()) {
            BEASTS.put(k, type(k.id(), (t, l) -> new WildBeast(t, l, k), k.width, k.height, k.eye));
            BEAST_EGGS.put(k, egg(k.id(), BEASTS.get(k), EGG[k.ordinal()][0], EGG[k.ordinal()][1]));
        }
    }

    private static final Supplier<Item> BANDIT_EGG = egg("bandit", BANDIT, 0x68422A, 0xA62C28);
    private static final Supplier<Item> MAGE_EGG = egg("dark_mage", DARK_MAGE, 0x2C2242, 0xD63CBE);
    private static final Supplier<Item> VULCAN_EGG = egg("vulcan", VULCAN, 0x40804C, 0xC4D696);

    /** At most this many of them within {@link #NEAR} blocks of where one would appear, by day and by night. */
    private static final int DAY = 4, NIGHT = 7, NEAR = 56;
    /** After some have appeared, how long until others do within {@link #NEAR} blocks, in ticks: a minute and a half by day, 45 seconds by night. */
    private static final int DAY_PACE = 1800, NIGHT_PACE = 900;
    /** The big dangerous ones keep this far from each other. */
    private static final int APART = 96;
    private static final List<Pack> PACKS = new ArrayList<>();

    /** Some that appeared together. */
    private record Pack(BlockPos at, long when, EntityType<?> type) {}

    /** None within this many blocks of the world spawn: the city is safe from them. */
    private static final int TOWN = 420;

    private static <T extends Mob> RegistrySupplier<EntityType<T>> type(String id, EntityType.EntityFactory<T> factory, float width, float height, float eye) {
        return ModRegistry.ENTITIES.register(id, () -> EntityType.Builder.of(factory, MobCategory.MONSTER).sized(width, height).eyeHeight(eye).clientTrackingRange(8).build(id));
    }

    private static <T extends Mob> Supplier<Item> egg(String id, RegistrySupplier<EntityType<T>> type, int back, int spots) {
        return ModRegistry.ITEMS.register(id + "_spawn_egg", () -> new ArchitecturySpawnEggItem(type, back, spots, new Item.Properties()));
    }

    public static void init() {
        BiomeModifications.addProperties(c -> c.hasTag(BiomeTags.IS_OVERWORLD) && c.getKey().map(k -> k.getNamespace().equals("minecraft")).orElse(false), WildMobs::visit);
    }

    /** Some of them stray into Minecraft's own biomes, each into those that suit it. */
    private static void visit(BiomeModifications.BiomeContext c, BiomeProperties.Mutable biome) {
        String id = c.getKey().map(ResourceLocation::getPath).orElse("");
        var spawns = biome.getSpawnProperties();
        if (c.hasTag(BiomeTags.IS_OCEAN)) {                                 // with Minecraft's drowned, four
            add(spawns, beast(WildBeast.Kind.SEA_SERPENT), 6, 1, 1);
            add(spawns, beast(WildBeast.Kind.HARPY), 10, 1, 3);
            add(spawns, beast(WildBeast.Kind.WYVERN), 5, 1, 1);
            return;
        }
        if (c.hasTag(BiomeTags.IS_RIVER) || id.equals("mushroom_fields") || id.equals("deep_dark") || id.endsWith("_caves")) return;
        boolean cold = biome.getClimateProperties().getTemperature() < .15f, dry = !biome.getClimateProperties().hasPrecipitation();
        boolean jungle = c.hasTag(BiomeTags.IS_JUNGLE), woods = c.hasTag(BiomeTags.IS_FOREST) || c.hasTag(BiomeTags.IS_TAIGA), high = c.hasTag(BiomeTags.IS_MOUNTAIN) || c.hasTag(BiomeTags.IS_HILL), wet = id.contains("swamp") || id.contains("beach");
        // Everywhere at least four kinds, from weak to strong.
        add(spawns, BANDIT.get(), 45, 1, 3);
        add(spawns, DARK_MAGE.get(), 12, 1, 2);
        if (!dry && !cold && !jungle) add(spawns, beast(WildBeast.Kind.GOBLIN), 32, 2, 5);
        if (jungle || wet || dry) add(spawns, beast(WildBeast.Kind.LIZARDMAN), 24, 1, 3);
        if (woods || cold) {
            add(spawns, beast(WildBeast.Kind.WERETIGER), 14, 1, 2);
            add(spawns, VULCAN.get(), 14, 1, 1);
        }
        if (dry) add(spawns, beast(WildBeast.Kind.SAND_BEAST), 24, 1, 1);
        if (dry || jungle) add(spawns, beast(WildBeast.Kind.ROLLIDILLO), 20, 1, 2);
        if (jungle) add(spawns, beast(WildBeast.Kind.DOSCADON), 5, 1, 1);
        if (high || dry) add(spawns, beast(WildBeast.Kind.HARPY), 14, 1, 3);
        if (!dry && !jungle) add(spawns, beast(WildBeast.Kind.GOLEM), 8, 1, 1);
        if (!jungle) add(spawns, beast(WildBeast.Kind.WYVERN), 8, 1, 1);
    }

    private static void add(SpawnProperties.Mutable spawns, EntityType<?> type, int weight, int least, int most) {
        spawns.addSpawn(MobCategory.MONSTER, new MobSpawnSettings.SpawnerData(type, weight, least, most));
    }

    public static EntityType<WildBeast> beast(WildBeast.Kind kind) {
        return BEASTS.get(kind).get();
    }

    /** One of ours. */
    static boolean wild(Entity e) {
        return e instanceof WildBandit || e instanceof WildMage || e instanceof WildVulcan || e instanceof WildBeast;
    }

    private static boolean water(EntityType<?> type) {
        return type == beast(WildBeast.Kind.SEA_SERPENT);
    }

    private static boolean heavy(EntityType<?> type) {
        if (type == VULCAN.get()) return true;
        for (var e : BEASTS.entrySet()) if (e.getValue().get() == type) return e.getKey().heavy;
        return false;
    }

    /** After the entity types are registered (Fabric reads them straight away). */
    public static void attributes() {
        EntityAttributeRegistry.register(BANDIT, WildBandit::attributes);
        EntityAttributeRegistry.register(DARK_MAGE, WildMage::attributes);
        EntityAttributeRegistry.register(VULCAN, WildVulcan::attributes);
        for (var k : WildBeast.Kind.values()) {
            EntityAttributeRegistry.register(BEASTS.get(k), k::attributes);
            // Fliers come over water too.
            SpawnPlacementsRegistry.register(BEASTS.get(k), k == WildBeast.Kind.SEA_SERPENT ? SpawnPlacementTypes.IN_WATER : k.flies() ? SpawnPlacementTypes.NO_RESTRICTIONS : SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildMobs::roams);
        }
        SpawnPlacementsRegistry.register(BANDIT, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildMobs::roams);
        SpawnPlacementsRegistry.register(DARK_MAGE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildMobs::roams);
        SpawnPlacementsRegistry.register(VULCAN, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildMobs::roams);
    }

    public static List<Supplier<Item>> tabItems() {
        var all = new ArrayList<>(List.of(BANDIT_EGG, MAGE_EGG, VULCAN_EGG));
        all.addAll(BEAST_EGGS.values());
        return all;
    }

    /** They roam the surface in any light, in small groups with room between them, and never in Fiore. */
    private static <T extends Monster> boolean roams(EntityType<T> type, ServerLevelAccessor level, MobSpawnType why, BlockPos at, RandomSource r) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || why != MobSpawnType.SPAWNER && !water(type) && !level.getBlockState(at).getCollisionShape(level, at).isEmpty()) return false;
        if (why != MobSpawnType.NATURAL) return true;
        var world = level.getLevel();
        if (world.dimension() != Level.OVERWORLD || at.distSqr(world.getSharedSpawnPos().atY(at.getY())) < TOWN * TOWN) return false;
        if (water(type) ? at.getY() < level.getSeaLevel() - 24 || !level.getFluidState(at.above()).is(FluidTags.WATER) || !level.getFluidState(at.above(2)).is(FluidTags.WATER)
                : at.getY() < level.getSeaLevel() - 2 || !level.canSeeSky(at) && at.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 1) return false;
        return room(world, type, at) && !QuestWorld.inFiore(world, at, 24);
    }

    /** Whether there is room for one more here: not too many about, none that came just before, and the big ones well apart. */
    public static boolean room(ServerLevel level, EntityType<?> type, BlockPos at) {
        boolean day = level.isDay();
        long now = level.getGameTime();
        PACKS.removeIf(p -> p.when > now || now - p.when > DAY_PACE);
        for (var p : PACKS) if (p.at.closerThan(at, NEAR) && now - p.when < (day ? DAY_PACE : NIGHT_PACE) && (p.when != now || p.type != type)) return false;
        if (level.getEntitiesOfClass(Monster.class, new AABB(at).inflate(NEAR), WildMobs::wild).size() >= (day ? DAY : NIGHT)) return false;
        return !heavy(type) || level.getEntitiesOfClass(Monster.class, new AABB(at).inflate(APART), e -> heavy(e.getType())).isEmpty();
    }

    /** One of them has appeared. */
    public static void arrived(Mob m, MobSpawnType why) {
        if (why == MobSpawnType.NATURAL) PACKS.add(new Pack(m.blockPosition(), m.level().getGameTime(), m.getType()));
    }
}
