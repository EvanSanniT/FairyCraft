package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.launch.WeeklyBounty;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.vehicle.EngineTier;
import com.arcaneguilds.world.edolas.vehicle.EngineeringBench;
import com.arcaneguilds.world.edolas.vehicle.LacrimaEngineItem;
import com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrameItem;
import com.arcaneguilds.world.edolas.vehicle.VehiclePart;
import com.arcaneguilds.world.edolas.vehicle.VehicleRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class EngineeringTests {
    private static void useBench(ServerPlayer p, BlockPos bench) {
        p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(bench), Direction.UP, bench, false));
    }

    @GameTest(template = "empty", batch = "engineering_assembly")
    public static void benchRequiresAReusableBlueprintAndEveryPart(GameTestHelper h) {
        var player = MagicTrainingTests.survivalPlayer(h);
        var relative = new BlockPos(2, 1, 2);
        var bench = h.absolutePos(relative);
        h.setBlock(relative, EngineeringBench.BLOCK.get());
        var at = Vec3.atBottomCenterOf(bench).add(1, 0, 0);
        player.teleportTo(h.getLevel(), at.x, at.y, at.z, 0, 0);
        try {
            var inventory = player.getInventory();
            inventory.selected = 8;
            var frame = VehicleFrame.RIVER_BOAT;
            var packedItem = VehicleRegistry.frameItem(frame).get();
            var blueprint = VehicleRegistry.blueprint(frame).get();
            h.assertFalse(EngineeringBench.grantReward(player, "guild_airship"), "Airship remains reserved for later");
            h.assertTrue(EngineeringBench.grantReward(player, "arcaneguilds:river_boat"), "A quest can award the boat blueprint");
            h.assertTrue(EngineeringBench.grantReward(player, "flame_engine"), "It can also award an existing engine blueprint");
            h.assertTrue(inventory.countItem(blueprint) == 1, "The reward is a physical blueprint");

            var engineBlueprint = VehicleRegistry.blueprint(EngineTier.FLAME).get();
            var engine = VehicleRegistry.engine(EngineTier.FLAME).get();
            var offTier = VehicleRegistry.engine(EngineTier.SPARK).get();
            inventory.add(new ItemStack(Items.AMETHYST_BLOCK, EngineTier.FLAME.cores));
            inventory.add(new ItemStack(Items.IRON_BLOCK, EngineTier.FLAME.ironBlocks));
            var plan = inventory.items.stream().filter(s -> s.is(engineBlueprint)).findFirst().orElseThrow();
            player.setItemInHand(InteractionHand.MAIN_HAND, plan.copy());
            plan.shrink(1);
            useBench(player, bench);
            h.assertTrue(inventory.countItem(engine) == 1 && player.getMainHandItem().is(engineBlueprint),
                    "The Earth Land bench builds the existing Flame Engine and keeps its blueprint");

            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            inventory.add(new ItemStack(engineBlueprint));
            var boatPlan = inventory.items.stream().filter(s -> s.is(blueprint)).findFirst().orElseThrow();
            player.setItemInHand(InteractionHand.MAIN_HAND, boatPlan.copy());
            boatPlan.shrink(1);
            inventory.add(new ItemStack(VehiclePart.CHASSIS.item()));
            inventory.add(new ItemStack(VehiclePart.WHEEL.item(), 4));
            inventory.add(new ItemStack(VehiclePart.SEAT.item(), 2));
            inventory.add(new ItemStack(VehiclePart.SE_PLUG.item()));
            inventory.add(new ItemStack(offTier));

            useBench(player, bench);
            h.assertTrue(inventory.countItem(packedItem) == 0 && inventory.countItem(engine) == 1
                            && inventory.countItem(VehiclePart.CHASSIS.item()) == 1,
                    "Wheels cannot replace a hull and the bench consumes nothing on failure");
            inventory.add(new ItemStack(VehiclePart.HULL.item()));
            useBench(player, bench);
            h.assertTrue(inventory.countItem(VehiclePart.WHEEL.item()) == 4 && inventory.countItem(offTier) == 1,
                    "The boat uses its hull and a compatible engine");
            h.assertTrue(inventory.countItem(VehiclePart.HULL.item()) == 0 && inventory.countItem(engine) == 0
                            && inventory.countItem(VehiclePart.SEAT.item()) == 0
                            && inventory.countItem(VehiclePart.SE_PLUG.item()) == 0 && player.getMainHandItem().is(blueprint),
                    "Only the required parts were spent and the blueprint stayed in hand");
            var packed = inventory.items.stream().filter(s -> s.is(packedItem)).findFirst().orElseThrow();
            var boat = VehicleRegistry.type(frame).get().create(h.getLevel());
            ((VehicleFrameItem) packedItem).unpack(boat, packed);
            h.assertTrue(boat.engineTier() == EngineTier.FLAME && boat.manaDrive(), "The packed boat unpacks with its engine and SE-Plug");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "engineering_drive", timeoutTicks = 200)
    public static void thePlugDrawsTheDriversManaAndNeverBurnsShardsInEarthLand(GameTestHelper h) {
        var route = VehicleTests.openRoute(h, 32);
        var mobile = VehicleTests.spawn(h, VehicleFrame.MAGIC_MOBILE, new Vec3(2.5, 1, 1.5));
        var p = MagicTrainingTests.survivalPlayer(h);
        var mana = Casting.state(p);
        mana.bind(School.FIRE, 0);
        mana.regen(mana.maxMana());
        mobile.setEquipment(VehiclePart.SE_PLUG.bit);
        mobile.setEngine(VehicleTests.engine(EngineTier.SPARK));
        mobile.setFuel(4);
        h.assertTrue(p.startRiding(mobile, true), "The mage mounts the Magic Mobile");
        var start = mobile.position();
        float initialMana = mana.mana();
        double beginnerSpeed = mobile.topSpeed();
        h.assertTrue(beginnerSpeed > 0 && mobile.powered(), "The mounted mage powers the plug");

        boolean[] throttle = {false};
        h.onEachTick(() -> { if (throttle[0] && !mobile.isRemoved()) mobile.simulate(1, 0, 0); });
        h.runAfterDelay(12, () -> {
            h.assertTrue(mana.mana() == initialMana, "The SE-Plug draws nothing when stationary");
            throttle[0] = true;
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(mobile.position().distanceTo(start) > 3 && mana.mana() < initialMana,
                    "Real driving spends the controlling mage's Mana");
            h.assertTrue(mobile.fuel() == 4, "The shard tank is untouched");
            mana.setProgress(100, 0, 5);
            mana.regen(mana.maxMana());
            h.assertTrue(mobile.topSpeed() > beginnerSpeed, "A stronger mage has a higher top speed");
            mana.drain(mana.maxMana(), h.getLevel().getGameTime());
            h.assertFalse(mobile.powered(), "An empty mage cannot power the vehicle even with Shards on board");
            throttle[0] = false;
            p.stopRiding();
            mobile.discard();
            route.run();
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "engineering_bounty")
    public static void weeklyBountyGrantsBlueprintsOnlyOnce(GameTestHelper h) {
        var player = MagicTrainingTests.survivalPlayer(h);
        try {
            var hunt = WeeklyBounty.current();
            var type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(hunt.mob()));
            var victim = (LivingEntity) type.create(h.getLevel());
            var source = h.getLevel().damageSources().playerAttack(player);
            var boat = VehicleRegistry.blueprint(VehicleFrame.RIVER_BOAT).get();
            var engine = VehicleRegistry.blueprint(EngineTier.FLAME).get();
            var cache = ModRegistry.ARMOUR_CACHES.get(Rarity.RARE).get();
            var inventory = player.getInventory();

            for (int i = 0; i < hunt.count(); i++) WeeklyBounty.died(victim, source);
            h.assertTrue(inventory.countItem(boat) == 1 && inventory.countItem(engine) == 1
                            && inventory.countItem(cache) == 1,
                    "The first bounty completion pays both blueprints and a Rare cache");

            // Simulate a week change without depending on the real UTC clock rolling over during the test.
            PlayerStore.INSTANCE.extra(player).putLong("arcaneguilds.bounty_week", WeeklyBounty.thisWeek() - 1);
            for (int i = 0; i < hunt.count(); i++) WeeklyBounty.died(victim, source);
            h.assertTrue(inventory.countItem(boat) == 1 && inventory.countItem(engine) == 1
                            && inventory.countItem(cache) == 2,
                    "The next bounty completion adds a Rare cache without repeating either blueprint");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "engineering_edolas")
    public static void theSameFittedVehicleCanRefuelInEdolas(GameTestHelper h) {
        var player = MagicTrainingTests.survivalPlayer(h);
        try {
            var edolas = h.getLevel().getServer().getLevel(Edolas.LEVEL);
            h.assertTrue(edolas != null, "The shared vehicle can load into Edolas");
            var vehicle = VehicleRegistry.type(VehicleFrame.MAGIC_BIKE).get().create(edolas);
            vehicle.setEquipment(VehiclePart.SE_PLUG.bit);
            vehicle.setEngine(VehicleTests.engine(EngineTier.SPARK));
            h.assertFalse(vehicle.manaDrive() || vehicle.powered(), "Edolas ignores the SE-Plug and starts with an empty tank");
            var shards = new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), 4);
            h.assertTrue(vehicle.refuel(player, shards) && vehicle.powered() && vehicle.fuel() == 4 * com.arcaneguilds.world.edolas.vehicle.FuelMath.SHARD_FUEL && shards.isEmpty(),
                    "The same vehicle refuels from Lacrima Shards with no Mana source");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "engineering_upgrades")
    public static void upgradesPersistAndCannonCannotShootThroughWalls(GameTestHelper h) {
        var vehicle = VehicleTests.spawn(h, VehicleFrame.MAGIC_BIKE, new Vec3(2.5, 1, 1.5));
        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            var magic = Casting.state(p);
            magic.bind(School.FIRE, 0);
            magic.regen(magic.maxMana());
            vehicle.setEquipment(VehiclePart.SE_PLUG.bit);
            vehicle.setEngine(VehicleTests.engine(EngineTier.SPARK));
            Vec3 seat = vehicle.position().add(0, .9, 0);
            p.teleportTo(h.getLevel(), seat.x, seat.y, seat.z, 0, 0);
            h.assertTrue(p.startRiding(vehicle, true), "The driver can use the cannon and boost");

            for (var part : new VehiclePart[]{VehiclePart.ARMOUR, VehiclePart.CANNON, VehiclePart.BOOST}) {
                var held = new ItemStack(part.item(), 2);
                h.assertTrue(vehicle.fitUpgrade(p, held, part) && held.getCount() == 1, "Fit and spend one " + part);
                h.assertFalse(vehicle.fitUpgrade(p, held, part), "A duplicate upgrade is rejected");
            }
            var save = vehicle.saveWithoutId(new CompoundTag());
            var reloaded = VehicleRegistry.type(vehicle.frame).get().create(h.getLevel());
            reloaded.load(save);
            h.assertTrue(reloaded.fitted(VehiclePart.ARMOUR) && reloaded.fitted(VehiclePart.CANNON)
                            && reloaded.fitted(VehiclePart.BOOST) && reloaded.engineTier() == EngineTier.SPARK,
                    "The save keeps all upgrades and the engine");

            double normal = vehicle.topSpeed();
            float before = magic.mana();
            h.assertTrue(vehicle.boost(p) && vehicle.topSpeed() > normal && magic.mana() < before, "Boost buys more speed with Mana");
            h.assertFalse(vehicle.boost(p), "Boost has a server cooldown");
            p.setYRot(0);
            p.setXRot(0);
            var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 5));
            p.setXRot((float) (-Math.toDegrees(Math.atan2(zombie.getY() + 1.4 - p.getEyeY(), 3.5))));
            var wall = new BlockPos(2, 2, 3);
            h.setBlock(wall, Blocks.STONE);
            h.setBlock(wall.above(), Blocks.STONE);
            float health = zombie.getHealth();
            h.assertTrue(vehicle.fireCannon(p), "The driver's cannon fires");
            h.assertFalse(vehicle.fireCannon(p), "The cannon has a server cooldown");
            h.assertTrue(zombie.getHealth() == health && h.getLevel().getBlockState(h.absolutePos(wall)).is(Blocks.STONE),
                    "The shot cannot hit a mob behind the wall or change terrain");

            magic.setProgress(100, 0, 5);
            magic.regen(magic.maxMana());
            vehicle.setEngine(LacrimaEngineItem.overclock(VehicleTests.engine(EngineTier.SKY)));
            h.assertTrue(vehicle.manaDrive() && vehicle.overclocked() && vehicle.boosting(),
                    "The Mana drive runs with boost and overclock active");
            h.assertTrue(Math.abs(vehicle.topSpeed() - 0.9) < 1e-6,
                    "A maxed mage's boosted overclocked Mana drive caps at 0.9 blocks per tick");
        } finally {
            p.stopRiding();
            vehicle.discard();
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }
}
