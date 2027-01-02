package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasMagic;
import com.arcaneguilds.world.edolas.faction.Faction;
import com.arcaneguilds.world.edolas.faction.FactionWorld;
import com.arcaneguilds.world.edolas.faction.Factions;
import com.arcaneguilds.world.edolas.lacrima.BlackMarket;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.vehicle.EngineTier;
import com.arcaneguilds.world.edolas.vehicle.LacrimaEngineItem;
import com.arcaneguilds.world.edolas.vehicle.VehicleRegistry;
import com.arcaneguilds.world.edolas.wanted.ConfiscationData;
import com.arcaneguilds.world.edolas.wanted.RoyalSoldier;
import com.arcaneguilds.world.edolas.wanted.Wanted;
import com.arcaneguilds.world.edolas.wanted.WantedRegistry;
import com.arcaneguilds.world.edolas.wanted.WantedRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E3.2 Wanted: who soldiers chase, offences, fading, patrols, arrests and confiscation, fines and buy-backs. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class WantedTests {
    static RoyalSoldier soldier(GameTestHelper h, boolean hunter, int x, int z) {
        var type = hunter ? WantedRegistry.FAIRY_HUNTER.get() : WantedRegistry.ROYAL_SOLDIER.get();
        var s = type.create(h.getLevel());
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(x + 0.5, 1, z + 0.5));
        s.moveTo(at.x, at.y, at.z, 0, 0);
        s.finalizeSpawn(h.getLevel(), h.getLevel().getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null);
        h.getLevel().addFreshEntity(s);
        return s;
    }

    @GameTest(template = "empty", batch = "wanted", timeoutTicks = 180)
    public static void soldiersIgnoreTheInnocentAndChaseTheWanted(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        // Everything inside the test area's barrier walls (at 5).
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1, 3.5));
        p.teleportTo(at.x, at.y, at.z);
        var s = soldier(h, false, 0, 0);
        h.assertTrue(s.getMainHandItem().is(Items.IRON_SWORD), "a soldier carries a sword");
        var hunter = soldier(h, true, 0, 4);
        h.assertTrue(hunter.getMaxHealth() == 50, "a Fairy Hunter is tougher");
        hunter.discard();                                // or they may kill the player before the soldier looks
        h.runAfterDelay(30, () -> {
            h.assertTrue(s.getTarget() == null, "nobody Wanted: no target, had " + s.getTarget());
            Wanted.setStars(p, 2);
            // Target goals look only now and then (and less often on a busy server): wait up to 40 more ticks.
            TestWait.until(h, 40, 40, () -> s.getTarget() == p, () -> {
                h.assertTrue(s.getTarget() == p, "Wanted: the soldier goes after them, target " + s.getTarget());
                Wanted.setStars(p, 0);
                h.runAfterDelay(25, () -> {
                    h.assertTrue(s.getTarget() == null || s.getTarget() == p && s.getLastHurtByMob() == p, "stands down once no longer Wanted");
                    h.getLevel().getEntitiesOfClass(RoyalSoldier.class, s.getBoundingBox().inflate(16)).forEach(e -> e.discard());
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "wanted-edolas", timeoutTicks = 60)
    public static void offencesInTheRoyalCity(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var edolas = p.server.getLevel(Edolas.LEVEL);
        var w = FactionWorld.get(p.server);
        BlockPos cMin = w.cityMin, cMax = w.cityMax;
        try {
            p.teleportTo(edolas, 6000.5, 310, 6000.5, 0, 0);
            p.setNoGravity(true);
            w.cityMin = w.cityMax = null;
            p.addEffect(new MobEffectInstance(EdolasMagic.xBallEffect(), 200));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistry.X_BALL.get()));
            Wanted.check(p);
            h.assertTrue(Wanted.stars(p) == 0, "outside the city with no soldier about: unseen, so nothing");
            w.setCity(new BlockPos(5990, 300, 5990), new BlockPos(6010, 319, 6010));
            h.assertTrue(Wanted.seen(p), "the city watch sees everyone in the city");
            Wanted.check(p);
            h.assertTrue(Wanted.stars(p) == 2, "in the city: an active X-Ball and an illegal item in hand, " + Wanted.stars(p));
            Wanted.check(p);
            h.assertTrue(Wanted.stars(p) == 2, "the same offences don't count again within a minute");
        } finally {
            w.cityMin = cMin;
            w.cityMax = cMax;
            w.setDirty();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wanted")
    public static void aSoldierWhoCanSeeYouCountsTheIllegalItem(GameTestHelper h) {
        var s = soldier(h, false, 0, 0);
        var q = MagicTrainingTests.survivalPlayer(h);
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1, 3.5));
        q.teleportTo(at.x, at.y, at.z);
        Wanted.check(q);
        h.assertTrue(Wanted.stars(q) == 0, "empty hands: nothing to see");
        q.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModRegistry.X_BALL.get()));
        h.assertTrue(Wanted.seen(q), "the soldier sees them");
        Wanted.check(q);
        h.assertTrue(Wanted.stars(q) == 1, "seen with an illegal item: " + Wanted.stars(q));
        // Behind a wall the soldier can't see them.
        var r = MagicTrainingTests.survivalPlayer(h);
        for (int y = 1; y <= 3; y++) for (int x = 0; x <= 4; x++) h.setBlock(new BlockPos(x, y, 2), net.minecraft.world.level.block.Blocks.STONE);
        var behind = h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 4.5));
        r.teleportTo(behind.x, behind.y, behind.z);
        r.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistry.X_BALL.get()));
        Wanted.check(r);
        h.assertTrue(Wanted.stars(r) == 0, "out of sight behind a wall: nothing");
        s.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wanted")
    public static void starsFadeOutOfSight(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        Wanted.setStars(p, 3);
        long now = Wanted.now(p.server);
        Wanted.setLastSeen(p, now - WantedRules.DECAY_TICKS - 100);
        Wanted.decay(p);
        h.assertTrue(Wanted.stars(p) == 2, "ten minutes unseen: one star fades, " + Wanted.stars(p));
        h.assertTrue(Wanted.lastSeen(p) == now - 100, "and the next star's timer is already running");
        Wanted.decay(p);
        h.assertTrue(Wanted.stars(p) == 2, "not again straight away");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wanted", timeoutTicks = 80)
    public static void patrolsGrowWithStars(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1, 4.5));
        p.teleportTo(at.x, at.y, at.z);
        int min = Wanted.patrolMin, max = Wanted.patrolMax;
        try {
            Wanted.patrolMin = 3;
            Wanted.patrolMax = 6;
            Wanted.setStars(p, 1);
            h.assertTrue(Wanted.patrol(p) == 1, "one star: one soldier");
            Wanted.setStars(p, 4);
            int came = Wanted.patrol(p);
            var patrol = Wanted.patrolOf(p);
            h.assertTrue(came == 3 && patrol.size() == 4, "four stars: three soldiers and a Fairy Hunter, came " + came + ", have " + patrol.size());
            h.assertTrue(patrol.stream().filter(s -> s.rank() == RoyalSoldier.Rank.HUNTER).count() == 1, "one Fairy Hunter");
            h.assertTrue(Wanted.patrol(p) == 0, "a full patrol gets no more");
            h.assertTrue(patrol.stream().allMatch(s -> p.getUUID().equals(s.hunting())), "each one hunts this player");
            patrol.forEach(s -> s.discard());
        } finally {
            Wanted.patrolMin = min;
            Wanted.patrolMax = max;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wanted")
    public static void arrestConfiscatesOnlyIllegalItemsAndTheDealerSellsThemBack(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var s = soldier(h, false, 2, 2);
        var data = ConfiscationData.get(p.server);
        long before = data.total;
        p.getInventory().add(new ItemStack(ModRegistry.X_BALL.get(), 2));
        p.getInventory().add(new ItemStack(Items.DIAMOND, 5));
        p.getInventory().add(LacrimaEngineItem.overclock(new ItemStack(VehicleRegistry.engine(EngineTier.FLAME).get())));
        p.getInventory().add(new ItemStack(VehicleRegistry.engine(EngineTier.SPARK).get()));
        Wanted.setStars(p, 3);
        Wanted.died(p, p.damageSources().mobAttack(s));
        h.assertTrue(p.getInventory().countItem(ModRegistry.X_BALL.get()) == 0, "X-Balls taken");
        h.assertTrue(p.getInventory().countItem(VehicleRegistry.engine(EngineTier.FLAME).get()) == 0, "the overclocked engine taken");
        h.assertTrue(p.getInventory().countItem(VehicleRegistry.engine(EngineTier.SPARK).get()) == 1, "a legal engine kept");
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 5, "diamonds kept");
        h.assertTrue(Wanted.stars(p) == 0, "arrested: stars cleared");
        h.assertTrue(data.total == before + 2 && data.of(p.getUUID()).size() == 2, "two lots on record");

        FactionTests.finishedParkour(p);
        var dealer = BlackMarket.spawnDealer(h.getLevel(), h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1, 4.5)), 0);
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), WantedRules.BUY_BACK + 1));
        p.setShiftKeyDown(true);
        h.assertFalse(FactionTests.passes(Factions.interact(p, dealer, InteractionHand.MAIN_HAND)), "sneak-use: business, not trading");
        h.assertTrue(LacrimaEngineItem.overclocked(findEngine(p)), "the latest lot (the engine) is back");
        h.assertTrue(p.getInventory().countItem(EdolasRegistry.LACRIMA_SHARD.get()) == 1, "for " + WantedRules.BUY_BACK + " shards");
        h.assertTrue(data.of(p.getUUID()).size() == 1, "one lot still in the storeroom");
        p.setShiftKeyDown(false);
        h.assertTrue(FactionTests.passes(Factions.interact(p, dealer, InteractionHand.MAIN_HAND)), "a plain click still trades");
        data.held.remove(p.getUUID());
        dealer.discard();
        s.discard();
        h.succeed();
    }

    static ItemStack findEngine(net.minecraft.server.level.ServerPlayer p) {
        for (ItemStack st : p.getInventory().items) if (st.is(VehicleRegistry.engine(EngineTier.FLAME).get())) return st;
        return ItemStack.EMPTY;
    }

    @GameTest(template = "empty", batch = "wanted")
    public static void aFineAtTheBlackMarketTakesAStar(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        FactionTests.finishedParkour(p);
        var dealer = BlackMarket.spawnDealer(h.getLevel(), h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1, 4.5)), 0);
        Wanted.setStars(p, 2);
        p.setShiftKeyDown(true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), WantedRules.fine(2) - 1));
        Factions.interact(p, dealer, InteractionHand.MAIN_HAND);
        h.assertTrue(Wanted.stars(p) == 2, "not enough shards: no deal");
        h.assertTrue(p.getMainHandItem().getCount() == WantedRules.fine(2) - 1, "and nothing taken");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), WantedRules.fine(2) + 3));
        Factions.interact(p, dealer, InteractionHand.MAIN_HAND);
        h.assertTrue(Wanted.stars(p) == 1, "fine paid: one star gone");
        h.assertTrue(p.getMainHandItem().getCount() == 3, "for the fine");
        dealer.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wanted")
    public static void killingASoldierMakesYouWantedAndCostsStanding(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var s = soldier(h, false, 2, 2);
        s.hurt(p.damageSources().playerAttack(p), 1000);
        h.assertTrue(!s.isAlive(), "the soldier fell");
        h.assertTrue(Wanted.stars(p) == 1, "assault: one star (once, not twice for the hit and the kill), " + Wanted.stars(p));
        var rep = Factions.rep(p);
        h.assertTrue(rep.get(Faction.ROYAL_ARMY) == Wanted.KILL_ROYAL, "royal " + rep.get(Faction.ROYAL_ARMY));
        h.assertTrue(rep.get(Faction.FAIRY_TAIL) == Wanted.KILL_GUILD, "guild " + rep.get(Faction.FAIRY_TAIL));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wanted")
    public static void hittingOneOfEdolasPeopleMakesYouWanted(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5));
        var trader = Factions.spawnNpc(h.getLevel(), at, 0, Faction.ROYAL_ARMY);
        try {
            h.assertFalse(Wanted.provoked(p), "an innocent player");
            p.attack(trader);
            h.assertTrue(Wanted.stars(p) == 1, "a trader can't be hurt, but the blow is an offence: " + Wanted.stars(p));
            h.assertTrue(Wanted.provoked(p) && Wanted.fairGame(p), "and now the Army comes for them");
            p.attack(trader);
            h.assertTrue(Wanted.stars(p) == 1, "not one star a blow");
        } finally {
            trader.discard();
            Wanted.setStars(p, 0);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wanted")
    public static void aDarkGuildsMemberIsNeverLeftAlone(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var guilds = com.arcaneguilds.guild.GuildData.get(p.server);
        var g = guilds.create("Calm" + p.getStringUUID().substring(0, 8), p.getUUID());
        try {
            h.assertFalse(Wanted.provoked(p), "a lawful guild: left alone");
            g.dark = true;
            h.assertTrue(Wanted.stars(p) == 0 && Wanted.provoked(p), "a dark guild: fair game with no stars at all");
        } finally {
            guilds.disband(g);
        }
        h.assertFalse(Wanted.provoked(p), "and not once they have left it");
        h.succeed();
    }

    // ---- E3 exit gate: the exploit pass ----

    @GameTest(template = "empty", batch = "wanted-exploits")
    public static void loggingOutDoesNotLetTheTrailGoCold(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            Wanted.setStars(p, 2);
            long now = Wanted.now(p.server);
            // Seen just before logging out, then away for 25 minutes (more than two stars' worth of decay).
            Wanted.setLastSeen(p, now - 30_100);
            com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(p).getCompound(Wanted.KEY).putLong("logout", now - 30_000);
            Wanted.login(p);
            Wanted.decay(p);
            h.assertTrue(Wanted.stars(p) == 2, "time offline doesn't count toward decay (" + Wanted.stars(p) + " stars)");
            Wanted.logout(p);
            h.assertTrue(com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(p).getCompound(Wanted.KEY).contains("logout"),
                    "a Wanted player's logout time is kept");
        } finally {
            Wanted.setStars(p, 0);
            p.server.getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wanted-exploits")
    public static void contrabandCantBeHiddenOrThrownAway(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var s = soldier(h, false, 2, 2);
        var data = ConfiscationData.get(p.server);
        try {
            p.getInventory().clearContent();
            // A shulker box with an X-Ball and diamonds in it.
            var box = new ItemStack(Items.SHULKER_BOX);
            box.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(
                    java.util.List.of(new ItemStack(ModRegistry.X_BALL.get()), new ItemStack(Items.DIAMOND, 3))));
            p.getInventory().add(box);
            // A bundle holding an X-Ball.
            var bundle = new ItemStack(Items.BUNDLE);
            var b = new net.minecraft.world.item.component.BundleContents.Mutable(net.minecraft.world.item.component.BundleContents.EMPTY);
            b.tryInsert(new ItemStack(ModRegistry.X_BALL.get()));
            bundle.set(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS, b.toImmutable());
            p.getInventory().add(bundle);
            // One on the cursor, and one thrown down just before the end.
            p.containerMenu.setCarried(new ItemStack(ModRegistry.X_BALL.get()));
            var thrown = p.drop(new ItemStack(ModRegistry.X_BALL.get()), false, true);
            h.assertTrue(thrown != null, "the player throws one down");
            var stranger = h.spawnItem(ModRegistry.X_BALL.get(), 3, 2, 3);  // not theirs: left alone

            Wanted.setStars(p, 2);
            Wanted.died(p, p.damageSources().mobAttack(s));

            var inBox = new java.util.ArrayList<ItemStack>();
            p.getInventory().items.stream().filter(st -> st.is(Items.SHULKER_BOX)).findFirst().orElseThrow()
                    .get(net.minecraft.core.component.DataComponents.CONTAINER).nonEmptyItemsCopy().forEach(inBox::add);
            h.assertTrue(inBox.stream().noneMatch(st -> st.is(ModRegistry.X_BALL.get())), "taken out of the shulker box");
            h.assertTrue(inBox.stream().anyMatch(st -> st.is(Items.DIAMOND) && st.getCount() == 3), "the diamonds stay in the box");
            var inBundle = p.getInventory().items.stream().filter(st -> st.is(Items.BUNDLE)).findFirst().orElseThrow()
                    .get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS);
            h.assertTrue(inBundle.isEmpty(), "taken out of the bundle");
            h.assertTrue(p.containerMenu.getCarried().isEmpty(), "taken off the cursor");
            h.assertTrue(thrown.isRemoved(), "the thrown one is taken too");
            h.assertTrue(stranger.isAlive(), "someone else's dropped item is left alone");
            h.assertTrue(data.of(p.getUUID()).size() == 4, "four lots on record (" + data.of(p.getUUID()).size() + ")");
            stranger.discard();
        } finally {
            data.held.remove(p.getUUID());
            s.discard();
            p.server.getPlayerList().remove(p);
        }
        h.succeed();
    }
}
