package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.faction.Faction;
import com.arcaneguilds.world.edolas.faction.Factions;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.mobs.ExceedCitizen;
import com.arcaneguilds.world.edolas.mobs.MobsRegistry;
import com.arcaneguilds.world.edolas.sky.AirshipRules;
import com.arcaneguilds.world.edolas.sky.ExileRules;
import com.arcaneguilds.world.edolas.sky.RoyalAirship;
import com.arcaneguilds.world.edolas.sky.SkyData;
import com.arcaneguilds.world.edolas.sky.SkyIslands;
import com.arcaneguilds.world.edolas.vehicle.EngineTier;
import com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;
import com.arcaneguilds.world.edolas.vehicle.VehicleRegistry;
import com.arcaneguilds.world.edolas.wanted.WantedRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E3.5 Extalia and the sky: the sky templates, the exiles' questline through a real NPC, the Royal airship. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class SkyTests {
    static int count(ServerPlayer p, net.minecraft.world.item.Item item) {
        int n = 0;
        for (var s : p.getInventory().items) if (s.is(item)) n += s.getCount();
        return n;
    }

    @GameTest(template = "empty")
    public static void skyTemplatesAndDataLoad(GameTestHelper h) {
        var server = h.getLevel().getServer();
        for (String name : new String[]{"extalia_palace", "extalia_house_0", "extalia_house_1", "lacrima_crystal", "exile_farm"}) {
            var t = server.getStructureManager().get(ResourceLocation.fromNamespaceAndPath("arcaneguilds", "edolas/" + name));
            h.assertTrue(t.isPresent() && t.get().getSize().getY() > 5, "template " + name + " loads");
        }
        h.assertTrue(SkyIslands.defaultCentre(server, BlockPos.ZERO).getY() >= 150, "Extalia floats high by default");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "sky-quest")
    public static void theExilesQuestlineRunsThroughTheNpc(GameTestHelper h) {
        var level = h.getLevel();
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = SkyData.get(level.getServer());
        BlockPos crystal = data.crystal, archive = data.archive;
        data.crystal = h.absolutePos(new BlockPos(30, 1, 0));
        data.archive = h.absolutePos(new BlockPos(0, 1, 30));
        try {
            var exile = MobsRegistry.EXCEED_CITIZEN.get().create(level);
            var at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
            exile.moveTo(at.x, at.y, at.z, 0, 0);
            exile.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.STRUCTURE, null);
            exile.makeExile(ExileRules.FARMER, 1, BlockPos.containing(at));
            level.addFreshEntity(exile);
            h.assertTrue(exile.isExile() && exile.coat() == 1 && exile.hasCustomName(), "the exile wears a title and coat");

            exile.mobInteract(p, InteractionHand.MAIN_HAND);
            h.assertTrue(data.stage(p.getUUID()) == ExileRules.SEEK_CRYSTAL, "talking starts the questline");
            SkyIslands.check(p, data);
            h.assertTrue(data.stage(p.getUUID()) == ExileRules.SEEK_CRYSTAL, "far from the crystal, nothing happens");
            p.teleportTo(data.crystal.getX() + 5.5, data.crystal.getY(), data.crystal.getZ() + 0.5);
            SkyIslands.check(p, data);
            h.assertTrue(data.stage(p.getUUID()) == ExileRules.CRYSTAL_SEEN, "visiting the crystal counts");
            p.teleportTo(data.archive.getX() + 0.5, data.archive.getY(), data.archive.getZ() + 0.5);
            SkyIslands.check(p, data);
            h.assertTrue(data.stage(p.getUUID()) == ExileRules.CRYSTAL_SEEN, "the ledger waits until the exiles send you");
            exile.mobInteract(p, InteractionHand.MAIN_HAND);
            h.assertTrue(data.stage(p.getUUID()) == ExileRules.SEEK_LEDGER, "the exiles send you to the archive");
            SkyIslands.check(p, data);
            h.assertTrue(data.stage(p.getUUID()) == ExileRules.LEDGER_READ, "reading the ledger counts");
            int before = Factions.rep(p).get(Faction.EXCEEDS);
            exile.mobInteract(p, InteractionHand.MAIN_HAND);
            h.assertTrue(data.stage(p.getUUID()) == ExileRules.DONE, "the secret is told");
            h.assertTrue(Factions.rep(p).get(Faction.EXCEEDS) > before, "the Exceeds think better of you");
            h.assertTrue(count(p, EdolasRegistry.LACRIMA_SHARD.get()) == ExileRules.REWARD_SHARDS, "the shards are given");
            exile.mobInteract(p, InteractionHand.MAIN_HAND);
            h.assertTrue(count(p, EdolasRegistry.LACRIMA_SHARD.get()) == ExileRules.REWARD_SHARDS, "only once");
            exile.discard();
        } finally {
            data.crystal = crystal;
            data.archive = archive;
            data.setStage(p.getUUID(), ExileRules.NEW);
            // The mock player was walked to the far spots: take it out so it can't stand in a later test's way.
            level.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    static LacrimaVehicle airship(GameTestHelper h, Vec3 rel) {
        var ship = VehicleRegistry.type(VehicleFrame.ROYAL_AIRSHIP).get().create(h.getLevel());
        var at = h.absoluteVec(rel);
        ship.moveTo(at.x, at.y, at.z, 0, 0);
        ship.setEngine(new ItemStack(VehicleRegistry.engine(EngineTier.SKY).get()));
        ship.setFuel(VehicleFrame.ROYAL_AIRSHIP.tank);
        h.getLevel().addFreshEntity(ship);
        return ship;
    }

    @GameTest(template = "empty", batch = "sky-airship-fly", timeoutTicks = 100)
    public static void theAutopilotFliesTheShipTowardItsWaypoint(GameTestHelper h) {
        var route = VehicleTests.openRoute(h, 50);
        var ship = airship(h, new Vec3(2.5, 1, 1.5));
        // A waypoint out through the gap in the test's wall (turning and climbing are covered by SkyRulesTest).
        var target = h.absoluteVec(new Vec3(2.5, 1, 45));
        double start = ship.position().distanceTo(target);
        ship.autopilot = v -> {
            var c = AirshipRules.steer(v.getYRot(), v.speed(), v.position(), target);
            v.simulate(c.forward(), c.strafe(), c.pitch());
        };
        h.runAfterDelay(60, () -> {
            double now = ship.position().distanceTo(target);
            h.assertTrue(now < start - 4, "the ship closed on its waypoint (" + start + " -> " + now + ")");
            h.assertTrue(ship.speed() <= AirshipRules.CRUISE + 0.05, "it keeps to a catchable cruise (" + ship.speed() + ")");
            ship.discard();
            route.run();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "sky-airship")
    public static void clearingTheCrewHandsAPlayerTheHelm(GameTestHelper h) {
        var level = h.getLevel();
        var server = level.getServer();
        var p = MagicTrainingTests.survivalPlayer(h);
        var ship = airship(h, new Vec3(2.5, 2, 2.5));
        ship.addTag(RoyalAirship.SHIP_TAG);
        ship.addTag(LacrimaVehicle.EVENT_TAG);
        ship.autopilot = v -> v.simulate(0, 0, 0);
        var helmsman = WantedRegistry.ROYAL_SOLDIER.get().create(level);
        helmsman.moveTo(ship.getX(), ship.getY(), ship.getZ());
        level.addFreshEntity(helmsman);
        h.assertTrue(helmsman.startRiding(ship, true), "the helmsman boards");
        h.assertTrue(p.startRiding(ship, true), "the player boards behind the crew");
        h.assertTrue(ship.getControllingPassenger() == null, "with the crew aboard, nobody steers but the autopilot");
        h.assertTrue(ship.getPassengers().size() == 2, "both aboard");
        h.assertFalse(RoyalAirship.checkHelm(server, ship), "no hijack while the crew hold the helm");

        int royal = Factions.rep(p).get(Faction.ROYAL_ARMY);
        helmsman.discard();
        h.assertTrue(ship.getControllingPassenger() == p, "with the crew gone, the player is at the helm");
        h.assertTrue(RoyalAirship.checkHelm(server, ship), "the ship is seized");
        h.assertTrue(ship.autopilot == null, "the autopilot lets go");
        h.assertFalse(ship.getTags().contains(RoyalAirship.SHIP_TAG), "it's no longer a Royal flight");
        h.assertTrue(count(p, EdolasRegistry.LACRIMA_SHARD.get()) == AirshipRules.CARGO_SHARDS, "the hold's shards");
        h.assertTrue(count(p, EdolasRegistry.REFINED_CORE.get()) == AirshipRules.CARGO_CORES, "the hold's cores");
        h.assertTrue(Factions.rep(p).get(Faction.ROYAL_ARMY) < royal, "the Royal Army remembers");

        // A seized ship can't be packed into a frame item: breaking it leaves nothing behind.
        p.stopRiding();
        ship.breakApart();
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(ship.blockPosition()).inflate(4));
        h.assertTrue(drops.isEmpty(), "an event ship drops no frame (" + drops.size() + " drops)");
        h.succeed();
    }
}
