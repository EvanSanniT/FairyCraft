package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import dev.architectury.core.item.ArchitecturySpawnEggItem;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.level.entity.SpawnPlacementsRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.Supplier;

/** Who lives in the wild biomes ({@link WildLands}): bandits, dark mages and Vulcans. Unlike Minecraft's monsters they are about by day too. */
public final class WildMobs {
    private WildMobs() {}

    public static final RegistrySupplier<EntityType<WildBandit>> BANDIT = type("bandit", WildBandit::new, .6f, 1.95f, 1.74f);
    public static final RegistrySupplier<EntityType<WildMage>> DARK_MAGE = type("dark_mage", WildMage::new, .6f, 1.95f, 1.74f);
    public static final RegistrySupplier<EntityType<WildVulcan>> VULCAN = type("vulcan", WildVulcan::new, 1.5f, 2.7f, 2.2f);

    private static final Supplier<Item> BANDIT_EGG = egg("bandit", BANDIT, 0x68422A, 0xA62C28);
    private static final Supplier<Item> MAGE_EGG = egg("dark_mage", DARK_MAGE, 0x2C2242, 0xD63CBE);
    private static final Supplier<Item> VULCAN_EGG = egg("vulcan", VULCAN, 0x40804C, 0xC4D696);

    /** At most this many of them within {@link #NEAR} blocks of where one would appear. */
    private static final int CROWD = 7, NEAR = 56;
    /** None within this many blocks of the world spawn: the city is safe from them. */
    private static final int TOWN = 420;

    private static <T extends Mob> RegistrySupplier<EntityType<T>> type(String id, EntityType.EntityFactory<T> factory, float width, float height, float eye) {
        return ModRegistry.ENTITIES.register(id, () -> EntityType.Builder.of(factory, MobCategory.MONSTER).sized(width, height).eyeHeight(eye).clientTrackingRange(8).build(id));
    }

    private static <T extends Mob> Supplier<Item> egg(String id, RegistrySupplier<EntityType<T>> type, int back, int spots) {
        return ModRegistry.ITEMS.register(id + "_spawn_egg", () -> new ArchitecturySpawnEggItem(type, back, spots, new Item.Properties()));
    }

    public static void init() {}

    /** After the entity types are registered (Fabric reads them straight away). */
    public static void attributes() {
        EntityAttributeRegistry.register(BANDIT, WildBandit::attributes);
        EntityAttributeRegistry.register(DARK_MAGE, WildMage::attributes);
        EntityAttributeRegistry.register(VULCAN, WildVulcan::attributes);
        SpawnPlacementsRegistry.register(BANDIT, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildMobs::roams);
        SpawnPlacementsRegistry.register(DARK_MAGE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildMobs::roams);
        SpawnPlacementsRegistry.register(VULCAN, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildMobs::roams);
    }

    public static List<Supplier<Item>> tabItems() {
        return List.of(BANDIT_EGG, MAGE_EGG, VULCAN_EGG);
    }

    /** They roam the surface in any light, fewer by day, and never in crowds. */
    private static <T extends Monster> boolean roams(EntityType<T> type, ServerLevelAccessor level, MobSpawnType why, BlockPos at, RandomSource r) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !Mob.checkMobSpawnRules(type, level, why, at, r)) return false;
        if (why != MobSpawnType.NATURAL) return true;
        if (at.distSqr(level.getLevel().getSharedSpawnPos().atY(at.getY())) < TOWN * TOWN) return false;
        if (at.getY() < level.getSeaLevel() - 2 || !level.canSeeSky(at) && at.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 1) return false;
        if (level.getLevel().isDay() && r.nextInt(3) > 0) return false;
        return level.getEntitiesOfClass(Monster.class, new AABB(at).inflate(NEAR), e -> e instanceof WildBandit || e instanceof WildMage || e instanceof WildVulcan).size() < CROWD;
    }
}
