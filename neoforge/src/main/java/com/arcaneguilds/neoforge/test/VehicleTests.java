package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.world.edolas.lacrima.BlackMarket;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.lacrima.LacrimaMachineBlock;
import com.arcaneguilds.world.edolas.lacrima.MagicReserves;
import com.arcaneguilds.world.edolas.vehicle.EngineTier;
import com.arcaneguilds.world.edolas.vehicle.FuelMath;
import com.arcaneguilds.world.edolas.vehicle.LacrimaEngineItem;
import com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrameItem;
import com.arcaneguilds.world.edolas.vehicle.VehicleRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E2.4: lacrima engines and vehicles. Driving tests get their own batch: vehicles roll out of the template. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class VehicleTests {
    static LacrimaVehicle spawn(GameTestHelper h, VehicleFrame frame, Vec3 rel) {
        var v = VehicleRegistry.type(frame).get().create(h.getLevel());
        var at = h.absoluteVec(rel);
        v.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(v);
        return v;
    }

    /**
     * Driving tests leave the test area: open a gap in the barrier wall GameTest builds at its edge (z = 8 here),
     * and force-load the chunks along the route so the vehicle (and its fuel accounting) keeps ticking out there.
     * Run the returned action to put everything back.
     */
    static Runnable openRoute(GameTestHelper h, int length) {
        var level = h.getLevel();
        var saved = new java.util.HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 4; y++) {
                var at = h.absolutePos(new BlockPos(x, y, 8));
                saved.put(at, level.getBlockState(at));
                level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
            }
        var forced = new java.util.HashSet<net.minecraft.world.level.ChunkPos>();
        var a = h.absolutePos(new BlockPos(-8, 0, -8));
        var b = h.absolutePos(new BlockPos(12, 0, 8 + length));
        for (int cx = Math.min(a.getX(), b.getX()) >> 4; cx <= Math.max(a.getX(), b.getX()) >> 4; cx++)
            for (int cz = Math.min(a.getZ(), b.getZ()) >> 4; cz <= Math.max(a.getZ(), b.getZ()) >> 4; cz++)
                if (!level.getForcedChunks().contains(net.minecraft.world.level.ChunkPos.asLong(cx, cz))) {
                    level.setChunkForced(cx, cz, true);
                    forced.add(new net.minecraft.world.level.ChunkPos(cx, cz));
                }
        return () -> {
            saved.forEach(level::setBlockAndUpdate);
            forced.forEach(c -> level.setChunkForced(c.x, c.z, false));
        };
    }

    static ItemStack engine(EngineTier tier) {
        return new ItemStack(VehicleRegistry.engine(tier).get());
    }

    @GameTest(template = "empty", batch = "vehicle-drive", timeoutTicks = 220)
    public static void vehicleStopsAtZeroFuel(GameTestHelper h) {
        var route = openRoute(h, 40);
        var cart = spawn(h, VehicleFrame.CART, new Vec3(2.5, 1, 1.5));
        cart.setEngine(engine(EngineTier.SPARK));
        cart.setFuel(0);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.startRiding(cart, true);
        h.assertTrue(cart.getControllingPassenger() == p, "the rider drives");
        Vec3 start = cart.position();
        boolean[] throttle = {true};
        h.onEachTick(() -> { if (throttle[0] && !cart.isRemoved()) cart.simulate(1, 0, 0); });
        h.runAfterDelay(20, () -> {
            h.assertTrue(horizontal(cart.position(), start) < 0.01, "with no fuel the cart doesn't move");
            h.assertFalse(cart.powered(), "and isn't powered");
            cart.setFuel(0.05);  // 5 blocks' worth on a Spark engine
        });
        h.runAfterDelay(60, () -> h.assertTrue(horizontal(cart.position(), start) > 3,
                "with fuel it drives (" + horizontal(cart.position(), start) + " blocks)"));
        h.runAfterDelay(150, () -> {
            h.assertTrue(cart.fuel() == 0, "the tank runs dry (" + cart.fuel() + ")");
            h.assertTrue(cart.speed() == 0, "then the cart coasts to a stop (speed " + cart.speed() + ")");
            Vec3 stopped = cart.position();
            h.runAfterDelay(20, () -> {
                h.assertTrue(horizontal(cart.position(), stopped) < 0.01, "and stays stopped with the throttle held");
                throttle[0] = false;
                p.stopRiding();
                cart.discard();
                route.run();
                h.succeed();
            });
        });
    }

    /** Flat out, the Magic Four-Wheel's exhaust sets hostile mobs behind it alight, and only them. */
    @GameTest(template = "empty", batch = "vehicle-exhaust", timeoutTicks = 160)
    public static void fourWheelExhaustBurnsMobsBehindIt(GameTestHelper h) {
        var route = openRoute(h, 60);
        // Far enough in that the spot behind the exhausts is inside the test area, not in its barrier wall.
        var car = spawn(h, VehicleFrame.FOUR_WHEEL, new Vec3(2.5, 1, 4.5));
        car.setEngine(engine(EngineTier.FLAME));
        car.setFuel(car.frame.tank);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.startRiding(car, true);
        var level = h.getLevel();
        var husk = net.minecraft.world.entity.EntityType.HUSK.create(level);
        var cow = net.minecraft.world.entity.EntityType.COW.create(level);
        for (var m : new net.minecraft.world.entity.Mob[] {husk, cow}) {
            m.setNoAi(true);
            m.moveTo(car.local(0, 24, 42));  // on the ground just behind the exhausts
            level.addFreshEntity(m);
        }
        float huskStart = husk.getHealth(), cowStart = cow.getHealth();
        int[] ticks = {0};
        boolean[] slowBurn = {false};
        var cowHurt = new java.util.ArrayList<String>();
        h.onEachTick(() -> {
            var src = cow.getLastDamageSource();
            if (src != null && cow.hurtTime == cow.hurtDuration - 1) cowHurt.add(ticks[0] + ":" + src.getMsgId());
            if (car.isRemoved()) return;
            car.simulate(1, 0, 0);
            ticks[0]++;
            if (ticks[0] == 8) slowBurn[0] = husk.isOnFire();  // not yet at speed
            for (var m : new net.minecraft.world.entity.Mob[] {husk, cow}) {
                m.moveTo(car.local(0, 24, 42));
                m.resetFallDistance();
            }
        });
        h.runAfterDelay(60, () -> {
            h.assertFalse(slowBurn[0], "below speed the exhaust doesn't burn");
            h.assertTrue(husk.isOnFire() || husk.getHealth() < huskStart, "flat out, the husk behind it burns");
            h.assertTrue(!cow.isOnFire() && cow.getHealth() == cowStart, "the cow behind it doesn't (only hostile mobs burn): fire "
                    + cow.getRemainingFireTicks() + ", health " + cow.getHealth() + "/" + cowStart + ", last hurt by "
                    + cowHurt);
            p.stopRiding();
            car.discard();
            husk.discard();
            cow.discard();
            route.run();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "vehicle-reserves", timeoutTicks = 460)
    public static void burningFuelDrainsTheReserves(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var reserves = MagicReserves.get(server);
        reserves.set(server, 50);
        var route = openRoute(h, 80);
        var cart = spawn(h, VehicleFrame.CART, new Vec3(2.5, 1, 1.5));
        cart.setEngine(engine(EngineTier.SKY));  // 4 fuel per 100 blocks
        // Most of a Shard is burned already, so a short drive finishes it.
        var tag = cart.saveWithoutId(new CompoundTag());
        tag.putDouble("shards_burned", 0.7);
        cart.load(tag);
        cart.setFuel(8);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.startRiding(cart, true);
        // Count the cart's own ticks: on a busy CI server its chunk is sometimes not entity-ticking for a while,
        // and a cart that doesn't tick doesn't move (seen: 0.32 Shards burned in 110 test ticks).
        // Drive only on ticks the cart itself had: pushed along while it isn't ticking, it would cover the whole
        // stretch in one jump, and a jump over FuelMath.MAX_TICK_DISTANCE is a teleport that burns nothing.
        Vec3 start = cart.position();
        int[] driven = {-1};
        h.onEachTick(() -> {
            if (cart.isRemoved() || cart.tickCount == driven[0]) return;
            driven[0] = cart.tickCount;
            cart.simulate(cart.tickCount < 75 ? 1 : 0, 0, 0);
        });
        TestWait.until(h, 110, 300, () -> cart.tickCount >= 110, () -> {
            double used = 8 - cart.fuel();
            h.assertTrue(used >= 1, "driving burned at least one fuel (" + used + " over " + horizontal(cart.position(), start) + " blocks)");
            int whole = (int) Math.floor(0.7 + used / FuelMath.SHARD_FUEL + 1e-9);
            double expected = 50 - whole * MagicReserves.rates().engineShard();
            h.assertTrue(Math.abs(reserves.percent() - expected) < 1e-9,
                    "each whole Shard burned drains the reserves (" + reserves.percent() + ", expected " + expected + ")");
            p.stopRiding();
            cart.discard();
            route.run();
            reserves.set(server, 100);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "vehicle-sick", timeoutTicks = 140)
    public static void dragonSlayerRiderGetsNausea(GameTestHelper h) {
        var cart = spawn(h, VehicleFrame.CART, new Vec3(2.5, 1, 2.5));
        cart.setNoGravity(true);
        ServerPlayer p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        var d = PlayerStore.INSTANCE.magic(p);
        d.bind(School.FIRE, 0);
        LostMagic.switchSchool(d, School.IRON_DRAGON_SLAYER);
        ModNetwork.claim(p);
        p.startRiding(cart, true);
        h.onEachTick(p::doTick);
        h.runAfterDelay(100, () -> {
            h.assertTrue(p.hasEffect(MobEffects.CONFUSION), "a Dragon Slayer riding a lacrima vehicle gets Nausea");
            p.stopRiding();
            cart.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void framesTakeEnginesOfTheirTierAndShardsAsFuel(GameTestHelper h) {
        var car = spawn(h, VehicleFrame.FOUR_WHEEL, new Vec3(2.5, 1, 4));
        var p = MagicTrainingTests.survivalPlayer(h);
        var spark = engine(EngineTier.SPARK);
        h.assertFalse(car.fitEngine(p, spark, EngineTier.SPARK), "a Magic Four-Wheel refuses a Spark engine");
        h.assertTrue(spark.getCount() == 1 && car.engine().isEmpty(), "and the engine stays in hand");
        var flame = engine(EngineTier.FLAME);
        h.assertTrue(car.fitEngine(p, flame, EngineTier.FLAME), "it takes a Flame engine");
        h.assertTrue(flame.isEmpty() && car.engineTier() == EngineTier.FLAME, "which leaves the hand");
        h.assertFalse(car.fitEngine(p, engine(EngineTier.SKY), EngineTier.SKY), "only one engine at a time");
        h.assertFalse(car.powered(), "an empty tank isn't powered");
        var shards = new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), 64);
        h.assertTrue(car.refuel(p, shards), "Shards refuel it");
        h.assertTrue(car.fuel() == VehicleFrame.FOUR_WHEEL.tank && shards.getCount() == 64 - VehicleFrame.FOUR_WHEEL.tank / FuelMath.SHARD_FUEL,
                "filling the tank (" + car.fuel() + ") and taking only what fits (" + shards.getCount() + " left)");
        h.assertFalse(car.refuel(p, shards), "a full tank takes no more");
        h.assertTrue(car.powered(), "engine plus fuel: powered");
        car.discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void breakingAVehicleKeepsItsFuelAndEngine(GameTestHelper h) {
        var skiff = spawn(h, VehicleFrame.RIVER_SKIFF, new Vec3(2.5, 1, 4));
        skiff.setEngine(LacrimaEngineItem.overclock(engine(EngineTier.FLAME)));
        skiff.setFuel(7.5);
        var at = skiff.position();
        skiff.breakApart();
        h.assertTrue(skiff.isRemoved(), "the vehicle is gone");
        var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(BlockPos.containing(at)).inflate(2));
        var frame = drops.stream().map(ItemEntity::getItem).filter(s -> s.is(VehicleRegistry.frameItem(VehicleFrame.RIVER_SKIFF).get())).findFirst();
        var eng = drops.stream().map(ItemEntity::getItem).filter(s -> s.getItem() instanceof LacrimaEngineItem).findFirst();
        h.assertTrue(frame.isPresent() && VehicleFrameItem.fuel(frame.get()) == 7.5, "the frame drops with its fuel");
        h.assertTrue(eng.isPresent() && LacrimaEngineItem.overclocked(eng.get()), "and the engine, still overclocked");
        drops.forEach(ItemEntity::discard);
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void vehiclesSaveTheirEngineAndFuel(GameTestHelper h) {
        var sky = spawn(h, VehicleFrame.SKY_SKIFF, new Vec3(2.5, 1, 4));
        sky.setEngine(LacrimaEngineItem.overclock(engine(EngineTier.SKY)));
        sky.setFuel(12.25);
        var tag = new CompoundTag();
        sky.saveWithoutId(tag);
        var copy = VehicleRegistry.type(VehicleFrame.SKY_SKIFF).get().create(h.getLevel());
        copy.load(tag);
        h.assertTrue(copy.fuel() == 12.25, "fuel survives a save (" + copy.fuel() + ")");
        h.assertTrue(copy.engineTier() == EngineTier.SKY && copy.overclocked(), "and so does the engine");
        sky.discard();
        h.succeed();
    }

    /** Full speed after a second or two of driving on the spot. */
    private static double pace(LacrimaVehicle v) {
        var at = v.position();
        for (int i = 0; i < 80; i++) {
            v.simulate(1, 0, 0);
            v.setPos(at.x, v.getY(), at.z);
        }
        return v.speed();
    }

    @GameTest(template = "empty", batch = "vehicle_glider", timeoutTicks = 20)
    public static void theDuneGliderIsMadeForSandAndSnow(GameTestHelper h) {
        var paces = new java.util.HashMap<Block, Double>();
        for (var ground : new Block[]{Blocks.GRASS_BLOCK, Blocks.SAND,
                Blocks.SNOW_BLOCK, Blocks.PACKED_ICE}) {
            for (int x = 0; x < 5; x++) for (int z = 1; z < 8; z++) h.setBlock(new BlockPos(x, 1, z), ground);
            var glider = spawn(h, VehicleFrame.DUNE_GLIDER, new Vec3(2.5, 2, 4));
            glider.setEngine(engine(EngineTier.SPARK));
            glider.setFuel(16);
            paces.put(ground, pace(glider));
            glider.discard();
        }
        for (int x = 0; x < 5; x++) for (int z = 1; z < 8; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
        double grass = paces.remove(Blocks.GRASS_BLOCK);
        paces.forEach((ground, pace) -> h.assertTrue(pace > 2 * grass && grass > .2, ground + ": " + pace + " against " + grass + " on grass"));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "vehicle_submarine", timeoutTicks = 60)
    public static void theSubmarineDivesAndItsRidersBreathe(GameTestHelper h) {
        var level = h.getLevel();
        for (int x = -1; x < 6; x++) for (int y = 1; y < 10; y++) for (int z = 0; z < 9; z++)
            level.setBlock(h.absolutePos(new BlockPos(x, y, z)), Blocks.WATER.defaultBlockState(), 2);
        var p = MagicTrainingTests.survivalPlayer(h);
        var sub = spawn(h, VehicleFrame.SUBMARINE, new Vec3(2.5, 8, 4));
        sub.setEngine(engine(EngineTier.FLAME));
        sub.setFuel(24);
        p.startRiding(sub, true);
        var at = sub.position();
        for (int i = 0; i < 30; i++) {
            sub.baseTick();
            sub.simulate(1, 0, 60);
            sub.setPos(at.x, sub.getY(), at.z);
        }
        double deep = sub.getY();
        h.assertTrue(deep < at.y - 3, "it dives where the driver looks: " + (at.y - deep));
        for (int i = 0; i < 20; i++) sub.tick();
        h.assertTrue(p.hasEffect(MobEffects.CONDUIT_POWER), "whoever is aboard can breathe");
        p.stopRiding();
        p.moveTo(at.x + 40, at.y, at.z);                                     // whoever swims right above would hold it down
        for (int i = 0; i < 120; i++) {
            sub.baseTick();
            sub.simulate(0, 0, 0);
            sub.setPos(at.x, sub.getY(), at.z);
        }
        h.assertTrue(sub.getY() > deep + 3, "an empty one comes up again: " + (sub.getY() - deep));
        sub.discard();
        p.discard();
        for (int x = -1; x < 6; x++) for (int y = 1; y < 10; y++) for (int z = 0; z < 9; z++)
            level.setBlock(h.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), 2);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "vehicle_party", timeoutTicks = 60)
    public static void thePartyAirshipCarriesSixAndSetsThemDownSoftly(GameTestHelper h) {
        var ship = spawn(h, VehicleFrame.PARTY_AIRSHIP, new Vec3(2.5, 6, 4));
        ship.setEngine(engine(EngineTier.SKY));
        ship.setFuel(48);
        var party = new java.util.ArrayList<net.minecraft.server.level.ServerPlayer>();
        for (int i = 0; i < 7; i++) party.add(MagicTrainingTests.survivalPlayer(h));
        int aboard = 0;
        for (var p : party) if (p.startRiding(ship)) aboard++;
        h.assertTrue(aboard == 6, "six fit, a seventh doesn't: " + aboard);
        double from = ship.getY();
        for (int i = 0; i < 40; i++) ship.simulate(1, 0, -45);
        h.assertTrue(ship.getY() > from + 3, "it climbs: " + (ship.getY() - from));
        party.get(3).stopRiding();
        h.assertTrue(party.get(3).hasEffect(MobEffects.SLOW_FALLING), "whoever steps off floats down");
        ship.discard();
        party.forEach(net.minecraft.world.entity.Entity::discard);
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void refineryBuildsEnginesFromBlueprints(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var inv = p.getInventory();
        inv.clearContent();
        var blueprint = new ItemStack(VehicleRegistry.blueprint(EngineTier.FLAME).get());
        p.setItemInHand(InteractionHand.MAIN_HAND, blueprint);
        inv.add(new ItemStack(EdolasRegistry.REFINED_CORE.get(), 1));
        inv.add(new ItemStack(Items.IRON_BLOCK, 4));
        h.assertFalse(LacrimaMachineBlock.use(LacrimaMachineBlock.Kind.REFINERY, p, blueprint), "one core isn't enough for a Flame engine");
        inv.add(new ItemStack(EdolasRegistry.REFINED_CORE.get(), 1));
        h.assertTrue(LacrimaMachineBlock.use(LacrimaMachineBlock.Kind.REFINERY, p, blueprint), "two cores and four iron blocks are");
        h.assertTrue(inv.countItem(VehicleRegistry.engine(EngineTier.FLAME).get()) == 1, "a Flame Engine is built");
        h.assertTrue(inv.countItem(EdolasRegistry.REFINED_CORE.get()) == 0 && inv.countItem(Items.IRON_BLOCK) == 0, "the parts are used");
        h.assertTrue(p.getMainHandItem() == blueprint && blueprint.getCount() == 1, "the blueprint is kept");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void dealerSellsBlueprintsAndTheOverclock(GameTestHelper h) {
        var dealer = BlackMarket.spawnDealer(h.getLevel(), h.absoluteVec(new Vec3(2.5, 1, 2.5)), 0);
        for (var tier : EngineTier.values())
            h.assertTrue(dealer.getOffers().stream().anyMatch(o -> o.getResult().is(VehicleRegistry.blueprint(tier).get())),
                    "the dealer sells the " + tier.title + " blueprint");
        h.assertTrue(dealer.getOffers().stream().anyMatch(o -> LacrimaEngineItem.overclocked(o.getResult())),
                "and an overclocked engine");
        dealer.discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void frameItemSetsTheVehicleDown(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var at = h.absoluteVec(new Vec3(2.5, 2, 4));
        p.moveTo(at.x, at.y, at.z, 0, 90);  // looking straight down at the floor
        var item = VehicleFrameItem.withFuel(new ItemStack(VehicleRegistry.frameItem(VehicleFrame.CART).get()), 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, item);
        item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        var placed = h.getLevel().getEntitiesOfClass(LacrimaVehicle.class, new AABB(BlockPos.containing(at)).inflate(3));
        h.assertTrue(placed.size() == 1, "the cart is set down (" + placed.size() + ")");
        h.assertTrue(placed.get(0).fuel() == 3, "with the fuel it was packed with");
        h.assertTrue(p.getMainHandItem().isEmpty(), "and the item is used");
        placed.forEach(LacrimaVehicle::discard);
        h.succeed();
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        return Math.sqrt((a.x - b.x) * (a.x - b.x) + (a.z - b.z) * (a.z - b.z));
    }
}
