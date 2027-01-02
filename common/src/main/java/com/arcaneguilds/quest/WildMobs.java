package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import dev.architectury.core.item.ArchitecturySpawnEggItem;
import dev.architectury.hooks.level.biome.BiomeProperties;
import dev.architectury.hooks.level.biome.SpawnProperties;
import dev.architectury.registry.level.biome.BiomeModifications;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.level.entity.SpawnPlacementsRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameRules;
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
    private static final int[][] EGG = {{0xEC96AC, 0x605280}, {0x4A7654, 0xCEC492}, {0xE6A24A, 0x54301E}, {0xBC8C5C, 0x746E70}, {0x967050, 0x607A54}, {0x608660, 0x322C42}, {0x8E908E, 0x8CEC96}, {0x3A3648, 0xECECF4}, {0x54924A, 0xF08E2C}, {0x3AA0B2, 0xFA9660},
            {0xB0C8E0, 0x546070}, {0xCEA05C, 0xB27C3E}, {0x62984A, 0xECDE9C}, {0xE4684E, 0xFFB0BE}, {0x96744E, 0xF074A0}, {0x7C563E, 0x9496A0}, {0x544278, 0xC47CF2}, {0x7A9456, 0x6E4830},
            {0xB4523A, 0x2E2A2E}, {0x6E7480, 0xC8A84A}, {0xE8DEC4, 0x8A3440}, {0x3E5240, 0xF2C85A}, {0x4A4468, 0xB8E4F0}, {0x7C8088, 0x6AC8F0}, {0x2C2628, 0xFF8A30}, {0xDCEEF8, 0x7AB4DC},
            {0xD2A868, 0x8A5A34}, {0x5E4A30, 0x8CB85A}, {0x44507C, 0x6ADCF0}, {0x544474, 0xC8BEE0}};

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
    private static final int DAY = 6, NIGHT = 10, NEAR = 56;
    /** After some have appeared, how long until others do within {@link #NEAR} blocks, in ticks, unless {@link WildSpawns} says sooner. */
    private static final int DAY_PACE = 1200;
    /** How often, in ticks, someone may turn up near a player, and never closer than this many blocks. */
    static final int EVERY = 40;
    private static final int CLOSE = 26;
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
        VanillaMobs.init();
        WildMoves.init();
        BiomeModifications.addProperties(c -> c.hasTag(BiomeTags.IS_OVERWORLD) && c.getKey().map(k -> k.getNamespace().equals("minecraft")).orElse(false), WildMobs::visit);
    }

    /** Some of them stray into Minecraft's own biomes, each into those that suit it. */
    private static void visit(BiomeModifications.BiomeContext c, BiomeProperties.Mutable biome) {
        String id = c.getKey().map(ResourceLocation::getPath).orElse("");
        var spawns = biome.getSpawnProperties();
        spawns.removeSpawns((category, entry) -> category == MobCategory.MONSTER && VanillaMobs.hostile(entry.type));
        if (c.hasTag(BiomeTags.IS_OCEAN) || c.hasTag(BiomeTags.IS_RIVER)) {
            add(spawns, beast(WildBeast.Kind.REEF_CRAB), 12, 1, 2);
            add(spawns, beast(WildBeast.Kind.SEA_SERPENT), 6, 1, 1);
            add(spawns, beast(WildBeast.Kind.HARPY), 10, 1, 3);
            add(spawns, beast(WildBeast.Kind.WYVERN), 5, 1, 1);
            return;
        }
        if (id.equals("mushroom_fields") || id.equals("deep_dark")) return;
        if (id.endsWith("_caves")) {
            add(spawns, beast(WildBeast.Kind.GOBLIN), 36, 1, 3);
            add(spawns, beast(WildBeast.Kind.CRYSTAL_BEETLE), 18, 1, 2);
            add(spawns, beast(WildBeast.Kind.GIANT_SCORPION), 12, 1, 2);
            add(spawns, DARK_MAGE.get(), 8, 1, 1);
            add(spawns, beast(WildBeast.Kind.MANA_LEECH), 24, 3, 6);
            add(spawns, beast(WildBeast.Kind.POWDER_IMP), 12, 1, 2);
            if (!id.equals("lush_caves")) add(spawns, beast(WildBeast.Kind.PRISM_SPINNER), 12, 1, 1);
            return;
        }
        boolean cold = biome.getClimateProperties().getTemperature() < .15f, dry = !biome.getClimateProperties().hasPrecipitation();
        boolean jungle = c.hasTag(BiomeTags.IS_JUNGLE), woods = c.hasTag(BiomeTags.IS_FOREST) || c.hasTag(BiomeTags.IS_TAIGA), high = c.hasTag(BiomeTags.IS_MOUNTAIN) || c.hasTag(BiomeTags.IS_HILL), wet = id.contains("swamp") || id.contains("beach");
        // Everywhere at least four kinds, from weak to strong.
        add(spawns, BANDIT.get(), 45, 1, 3);
        add(spawns, DARK_MAGE.get(), 12, 1, 2);
        if (!dry && !cold && !jungle) add(spawns, beast(WildBeast.Kind.GOBLIN), 32, 2, 5);
        if (jungle || wet || dry) add(spawns, beast(WildBeast.Kind.LIZARDMAN), 24, 1, 3);
        if (woods || cold) {
            add(spawns, beast(WildBeast.Kind.WERETIGER), 14, 1, 2);
            add(spawns, beast(WildBeast.Kind.DIRE_WOLF), 20, 2, 4);
            add(spawns, beast(WildBeast.Kind.OGRE), 5, 1, 1);
            add(spawns, VULCAN.get(), 14, 1, 1);
        }
        if (dry) add(spawns, beast(WildBeast.Kind.SAND_BEAST), 24, 1, 1);
        if (dry) add(spawns, beast(WildBeast.Kind.GIANT_SCORPION), 18, 1, 1);
        if (wet || jungle) add(spawns, beast(WildBeast.Kind.HORNED_TOAD), 18, 1, 2);
        if (id.contains("beach")) add(spawns, beast(WildBeast.Kind.REEF_CRAB), 20, 1, 1);
        if (!dry && !cold && !wet) add(spawns, beast(WildBeast.Kind.MANDRAGORA), 10, 1, 2);
        if (!dry && !jungle && !wet) add(spawns, beast(WildBeast.Kind.IRON_BOAR), 12, 1, 1);
        if (dry || jungle) add(spawns, beast(WildBeast.Kind.ROLLIDILLO), 20, 1, 2);
        if (jungle) add(spawns, beast(WildBeast.Kind.DOSCADON), 5, 1, 1);
        if (high || dry) add(spawns, beast(WildBeast.Kind.HARPY), 14, 1, 3);
        if (!dry && !jungle) add(spawns, beast(WildBeast.Kind.GOLEM), 8, 1, 1);
        if (!jungle) add(spawns, beast(WildBeast.Kind.WYVERN), 8, 1, 1);
        if (!cold && !jungle) add(spawns, beast(WildBeast.Kind.POWDER_IMP), 12, 1, 3);
        if (!wet) add(spawns, beast(WildBeast.Kind.BONE_PIPER), 6, 1, 1);
        if (wet) add(spawns, beast(WildBeast.Kind.LANTERN_LURKER), 14, 1, 1);
        if (cold) add(spawns, beast(WildBeast.Kind.FROST_MOTH), 20, 1, 3);
        if (dry) add(spawns, beast(WildBeast.Kind.DUST_DJINN), 10, 1, 1);
        if (woods && !cold) add(spawns, beast(WildBeast.Kind.BRAMBLE_STAG), 8, 1, 1);
        add(spawns, beast(WildBeast.Kind.VEIL_STRIDER), 8, 1, 1);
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
            SpawnPlacementsRegistry.register(BEASTS.get(k), k == WildBeast.Kind.SEA_SERPENT ? SpawnPlacementTypes.IN_WATER : SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildMobs::roams);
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

    /** Eggs, spawners and commands may put them anywhere; in the wild they come only by {@link #tick}, never because it is dark. */
    private static <T extends Monster> boolean roams(EntityType<T> type, ServerLevelAccessor level, MobSpawnType why, BlockPos at, RandomSource r) {
        return why != MobSpawnType.NATURAL && level.getDifficulty() != Difficulty.PEACEFUL;
    }

    /**
     * Brings them near the players in the wild who are after them, day and night. {@link WildSpawns} says who comes and
     * why; this finds them ground to stand on.
     */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % EVERY != 0) return;
        var level = server.overworld();
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (var p : level.players()) {
            if (p.isSpectator() || Trains.aboard(p) || TownLife.in(level, p.blockPosition(), 8)) continue;
            var r = level.getRandom();
            if (p.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()) - 24) {
                var call = wilds(level, p.blockPosition()) ? WildSpawns.call(p, r) : null;
                if (call != null) below(level, p, call, r);
                continue;
            }
            var call = WildSpawns.call(p, r);
            if (call == null) continue;
            double turn = r.nextDouble() * Math.PI * 2, far = CLOSE + 4 + r.nextDouble() * 52;
            come(level, p.blockPosition().offset((int) (Math.cos(turn) * far), 0, (int) (Math.sin(turn) * far)), call, r);
        }
    }

    /** In caves and old mines: a swarm of Mana Leeches, or Powder Imps, when they are asked for or nobody in particular is. */
    static int below(ServerLevel level, ServerPlayer p, WildSpawns.Call call, RandomSource r) {
        var kinds = new ArrayList<>(List.of(beast(WildBeast.Kind.MANA_LEECH), beast(WildBeast.Kind.POWDER_IMP)));
        if (!call.kinds().isEmpty()) kinds.removeIf(k -> !call.kinds().contains(k));
        if (kinds.isEmpty()) return 0;
        var type = kinds.get(r.nextInt(kinds.size()));
        if (!room(level, type, p.blockPosition(), call.reason().pace)) return 0;
        int came = 0;
        for (int i = type == beast(WildBeast.Kind.MANA_LEECH) ? 3 + r.nextInt(4) : 1 + r.nextInt(2); i > 0; i--)
            if (com.arcaneguilds.world.edolas.mobs.EdolasMobs.cave(level, p, type)) came++;
        return came;
    }

    /** Whether they roam at a spot: in the wilds and the outer provinces, never in the city or the country round it. */
    public static boolean wilds(ServerLevel level, BlockPos spot) {
        return !QuestWorld.starter(level, spot) && spot.distSqr(level.getSharedSpawnPos().atY(spot.getY())) >= TOWN * TOWN && (!QuestWorld.inFiore(level, spot, 24) || WildLands.province(level, spot, 24));
    }

    /** A group of those called for turns up at a spot, if there is room for them: of the kinds that live there, or for a quest any that can stand there. */
    private static void come(ServerLevel level, BlockPos spot, WildSpawns.Call call, RandomSource r) {
        if (!level.isPositionEntityTicking(spot)) return;
        spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot);
        if (!wilds(level, spot) || com.arcaneguilds.world.Ground.building(level, spot)) return;
        var here = level.getBiome(spot).value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream().filter(d -> ours(d.type) && (call.kinds().isEmpty() || call.kinds().contains(d.type))).toList();
        if (here.isEmpty() && call.reason() == WildSpawns.Reason.QUEST) {
            boolean sea = level.getFluidState(spot.below()).is(FluidTags.WATER);
            here = call.kinds().stream().filter(t -> water(t) == sea || flies(t)).map(t -> new MobSpawnSettings.SpawnerData(t, 10, 1, heavy(t) ? 1 : 3)).toList();
        }
        if (level.isDay() && call.reason() != WildSpawns.Reason.QUEST) here = here.stream().filter(d -> d.type != beast(WildBeast.Kind.VEIL_STRIDER)).toList();
        var pick = WeightedRandom.getRandomItem(r, here).orElse(null);
        if (pick == null || !room(level, pick.type, spot, call.reason().pace)) return;
        for (int i = Mth.nextInt(r, pick.minCount, pick.maxCount); i > 0; i--) {
            var at = i == 1 ? spot : level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot.offset(r.nextInt(9) - 4, 0, r.nextInt(9) - 4));
            if (water(pick.type)) at = at.below(3);
            boolean fits = water(pick.type) ? level.getFluidState(at).is(FluidTags.WATER) && level.getFluidState(at.below()).is(FluidTags.WATER)
                    : level.getFluidState(at.below()).isEmpty() ? level.getBlockState(at.below()).isValidSpawn(level, at.below(), pick.type) : flies(pick.type);
            if (!fits || Math.abs(at.getY() - spot.getY()) > 5 || com.arcaneguilds.world.Ground.building(level, at) || level.hasNearbyAlivePlayer(at.getX(), at.getY(), at.getZ(), CLOSE)
                    || !level.noCollision(pick.type.getSpawnAABB(at.getX() + .5, at.getY(), at.getZ() + .5))) continue;
            if (!(pick.type.create(level) instanceof Mob m)) return;
            m.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, r.nextInt(360), 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
            level.addFreshEntityWithPassengers(m);
        }
    }

    static boolean ours(EntityType<?> type) {
        return type == BANDIT.get() || type == DARK_MAGE.get() || type == VULCAN.get() || BEASTS.values().stream().anyMatch(b -> b.get() == type);
    }

    private static boolean flies(EntityType<?> type) {
        return BEASTS.entrySet().stream().anyMatch(e -> e.getValue().get() == type && e.getKey().flies());
    }

    /** Whether there is room for one more here: not too many about, none that came just before, and the big ones well apart. */
    public static boolean room(ServerLevel level, EntityType<?> type, BlockPos at) {
        return room(level, type, at, DAY_PACE);
    }

    /** The same with {@code pace} ticks between two groups by day, and half of that by night. */
    private static boolean room(ServerLevel level, EntityType<?> type, BlockPos at, int pace) {
        boolean day = level.isDay();
        long now = level.getGameTime();
        PACKS.removeIf(p -> p.when > now || now - p.when > DAY_PACE);
        for (var p : PACKS) if (p.at.closerThan(at, NEAR) && now - p.when < (day ? pace : pace / 2) && (p.when != now || p.type != type)) return false;
        if (level.getEntitiesOfClass(Monster.class, new AABB(at).inflate(NEAR), WildMobs::wild).size() >= (day ? DAY : NIGHT)) return false;
        return !heavy(type) || level.getEntitiesOfClass(Monster.class, new AABB(at).inflate(APART), e -> heavy(e.getType())).isEmpty();
    }

    /** One of them has appeared. */
    public static void arrived(Mob m, MobSpawnType why) {
        if (why == MobSpawnType.NATURAL) PACKS.add(new Pack(m.blockPosition(), m.level().getGameTime(), m.getType()));
    }
}
