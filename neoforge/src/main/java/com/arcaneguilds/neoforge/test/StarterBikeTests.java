package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.LandData;
import com.arcaneguilds.land.LandRules;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle;
import com.arcaneguilds.world.edolas.vehicle.StarterBike;
import com.arcaneguilds.world.edolas.vehicle.VehiclePart;
import com.arcaneguilds.world.edolas.vehicle.VehicleRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class StarterBikeTests {
    @GameTest(template = "empty", batch = "starter_bike")
    public static void newMageGetsCallableStorableBikeClearOfHub(GameTestHelper h) {
        var level = h.getLevel();
        var p = MagicTrainingTests.survivalPlayer(h);
        BlockPos clearSpot = h.absolutePos(new BlockPos(2, 1, 2));
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 45; dz++)
                level.setBlockAndUpdate(clearSpot.offset(dx, -1, dz), Blocks.STONE_BRICKS.defaultBlockState());
        p.moveTo(clearSpot.getX() + .5, clearSpot.getY(), clearSpot.getZ() + .5, 0, 0);

        // First school pick grants one ready-to-ride starter Magic Bike (no workshop needed).
        h.assertTrue(ModNetwork.bindSchool(p, School.FIRE, 0), "first school bind succeeds");
        h.assertTrue(PlayerStore.INSTANCE.extra(p).getBoolean(StarterBike.GRANTED_KEY), "starter bike granted flag set");
        h.assertFalse(StarterBike.grant(p), "never granted twice");
        int bikes = 0;
        for (var stack : p.getInventory().items)
            if (StarterBike.isStarterItem(stack)) bikes += stack.getCount();
        h.assertTrue(bikes == 1, "one starter bike item delivered: " + bikes);

        // Safe zone (spawn hub) blocks calling a bike.
        var land = LandData.get(level.getServer());
        String zoneName = "bike_hub_" + p.getStringUUID().substring(0, 6);
        var zone = new LandRules.Zone(zoneName, LandRules.ZoneType.SAFE,
                new LandRules.Box(level.dimension().location().toString(),
                        clearSpot.getX() - 4, clearSpot.getY() - 2, clearSpot.getZ() - 4,
                        clearSpot.getX() + 4, clearSpot.getY() + 4, clearSpot.getZ() + 4));
        land.putZone(zone);
        try {
            h.assertTrue(StarterBike.call(p) == 0, "cannot call starter bike inside safe hub zone");
        } finally {
            land.removeZone(zoneName);
        }

        // Calling outside the hub summons one mounted Magic Bike with Spark Engine + SE-Plug.
        h.assertTrue(StarterBike.call(p) == 1, "calls starter bike outside hub");
        h.assertTrue(p.getVehicle() instanceof LacrimaVehicle v && StarterBike.isStarter(v) && v.fitted(VehiclePart.SE_PLUG),
                "riding starter bike with SE-Plug");
        var first = (LacrimaVehicle) p.getVehicle();

        // Calling again recalls (discards old entity, never duplicates).
        h.assertTrue(StarterBike.call(p) == 1, "recalls starter bike");
        h.assertTrue(first.isRemoved(), "previous bike discarded");
        var second = (LacrimaVehicle) p.getVehicle();

        // Sneak-right-click stores cleanly without dropping a free Spark engine.
        p.stopRiding();
        p.setShiftKeyDown(true);
        p.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        second.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(second.isRemoved(), "sneak-right-click stores starter bike");
        h.assertTrue(p.getInventory().countItem(VehicleRegistry.engine(com.arcaneguilds.world.edolas.vehicle.EngineTier.SPARK).get()) == 0,
                "cannot strip free spark engine");

        // Break-apart puts it away without duplicating frame/engine items.
        p.setShiftKeyDown(false);
        h.assertTrue(StarterBike.call(p) == 1, "calls bike again");
        var third = (LacrimaVehicle) p.getVehicle();
        third.breakApart();
        h.assertTrue(third.isRemoved(), "breakApart stores starter bike");
        h.assertTrue(p.getInventory().countItem(VehicleRegistry.engine(com.arcaneguilds.world.edolas.vehicle.EngineTier.SPARK).get()) == 0,
                "no free engine dropped on break");

        // /bike store on an already-stored bike returns 0 cleanly.
        h.assertTrue(StarterBike.store(p) == 0, "store when none out returns 0");

        // Road speed > grass speed for a Magic Bike (clear air above both 45-block strips).
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 45; dz++)
                for (int dy = 0; dy <= 2; dy++)
                    level.setBlockAndUpdate(clearSpot.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
        p.moveTo(clearSpot.getX() + .5, clearSpot.getY(), clearSpot.getZ() + .5, 0, 0);
        h.assertTrue(StarterBike.call(p) == 1, "calls bike for road speed check");
        var roadBike = (LacrimaVehicle) p.getVehicle();
        roadBike.setYRot(0);
        roadBike.setOnGround(true);
        for (int i = 0; i < 60; i++) roadBike.simulate(1, 0, 0);
        double roadSpeed = roadBike.speed();
        var roadPos = roadBike.blockPosition();
        boolean roadHit = roadBike.horizontalCollision;

        BlockPos grassSpot = clearSpot.offset(20, 0, 0);
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 45; dz++) {
                level.setBlockAndUpdate(grassSpot.offset(dx, -1, dz), Blocks.GRASS_BLOCK.defaultBlockState());
                for (int dy = 0; dy <= 2; dy++)
                    level.setBlockAndUpdate(grassSpot.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
            }
        p.moveTo(grassSpot.getX() + .5, grassSpot.getY(), grassSpot.getZ() + .5, 0, 0);
        h.assertTrue(StarterBike.call(p) == 1, "calls fresh bike for grass speed check");
        var grassBike = (LacrimaVehicle) p.getVehicle();
        grassBike.setYRot(0);
        grassBike.setOnGround(true);
        for (int i = 0; i < 60; i++) grassBike.simulate(1, 0, 0);
        double grassSpeed = grassBike.speed();
        h.assertTrue(roadSpeed > grassSpeed + 0.05,
                "road faster than grass: road=" + roadSpeed + " (at " + roadPos + " hit=" + roadHit + ") grass=" + grassSpeed);
        h.assertTrue(StarterBike.store(p) == 1, "stores bike cleanly");
        h.assertTrue(p.getInventory().countItem(Items.AIR) == 0, "cleanup ok");
        h.succeed();
    }
}
