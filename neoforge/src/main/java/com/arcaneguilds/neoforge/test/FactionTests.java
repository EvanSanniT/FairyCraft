package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.world.edolas.AnimaGate;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.faction.Faction;
import com.arcaneguilds.world.edolas.faction.FactionRequest;
import com.arcaneguilds.world.edolas.faction.FactionWorld;
import com.arcaneguilds.world.edolas.faction.Factions;
import com.arcaneguilds.world.edolas.faction.Standing;
import com.arcaneguilds.world.edolas.lacrima.BlackMarket;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.parkour.ParkourData;
import dev.architectury.event.EventResult;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E3.1 factions: traders by standing, contraband, deliveries, requests, penalties, the wing buff, and saves. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class FactionTests {
    static WanderingTrader npc(GameTestHelper h, Faction f) {
        var t = Factions.spawnNpc(h.getLevel(), h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)), 0, f);
        h.assertTrue(t != null, "trader spawned");
        return t;
    }

    static boolean passes(EventResult r) {
        return !r.interruptsFurtherEvaluation();
    }

    static int cost(MerchantOffer o) {
        return o.getBaseCostA().getCount();
    }

    static boolean sells(WanderingTrader t, net.minecraft.world.item.Item item) {
        for (var o : t.getOffers()) if (o.getResult().is(item)) return true;
        return false;
    }

    @GameTest(template = "empty", batch = "factions")
    public static void quartermasterStockFollowsStanding(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var t = npc(h, Faction.ROYAL_ARMY);
        h.assertTrue(passes(Factions.interact(p, t, InteractionHand.MAIN_HAND)), "a neutral player may trade");
        h.assertTrue(t.getOffers().size() == 2, "neutral: bread and the spark blueprint, got " + t.getOffers().size());
        h.assertTrue(cost(t.getOffers().get(1)) == 8, "full price at neutral");

        Factions.set(p, Faction.ROYAL_ARMY, 4500);
        Factions.interact(p, t, InteractionHand.MAIN_HAND);
        h.assertTrue(t.getOffers().size() == 6, "honoured: six offers, got " + t.getOffers().size());
        h.assertTrue(cost(t.getOffers().get(1)) == 7, "honoured: 10% off the blueprint, got " + cost(t.getOffers().get(1)));
        h.assertTrue(sells(t, Items.IRON_CHESTPLATE), "honoured stock");

        Factions.set(p, Faction.ROYAL_ARMY, -4000);
        h.assertFalse(passes(Factions.interact(p, t, InteractionHand.MAIN_HAND)), "hostile: refused");
        h.assertFalse(passes(Factions.interact(p, t, InteractionHand.OFF_HAND)), "the off hand never opens trading twice");
        t.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "factions")
    public static void contrabandTurnedInToTheQuartermaster(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var t = npc(h, Faction.ROYAL_ARMY);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistry.X_BALL.get(), 2));
        p.setShiftKeyDown(true);
        h.assertFalse(passes(Factions.interact(p, t, InteractionHand.MAIN_HAND)), "no trade screen");
        h.assertTrue(p.getInventory().countItem(ModRegistry.X_BALL.get()) == 0, "the X-Balls were taken");
        var rep = Factions.rep(p);
        h.assertTrue(rep.get(Faction.ROYAL_ARMY) == 2 * Factions.CONTRABAND_ROYAL, "royal +" + rep.get(Faction.ROYAL_ARMY));
        h.assertTrue(rep.get(Faction.FAIRY_TAIL) == 2 * Factions.CONTRABAND_FAIRY_TAIL, "guild " + rep.get(Faction.FAIRY_TAIL));
        h.assertTrue(p.getInventory().countItem(EdolasRegistry.LACRIMA_SHARD.get()) == 2, "bounty paid");
        t.discard();
        h.succeed();
    }

    /** As if they had run the Capital Parkour: the black market dealer asks for it. */
    static void finishedParkour(net.minecraft.server.level.ServerPlayer p) {
        ParkourData.get(p.server).cleared.add(p.getUUID());
    }

    @GameTest(template = "empty", batch = "factions")
    public static void theBlackMarketIsOnlyForThoseWhoFinishedTheParkour(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var d = BlackMarket.spawnDealer(h.getLevel(), h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)), 0);
        var shards = new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), 64);
        p.setItemInHand(InteractionHand.MAIN_HAND, shards);
        h.assertFalse(passes(Factions.interact(p, d, InteractionHand.MAIN_HAND)), "no trades before the parkour");
        com.arcaneguilds.world.edolas.wanted.Wanted.setStars(p, 2);
        p.setShiftKeyDown(true);
        h.assertFalse(passes(Factions.interact(p, d, InteractionHand.MAIN_HAND)), "nor sneaking");
        h.assertTrue(com.arcaneguilds.world.edolas.wanted.Wanted.stars(p) == 2 && shards.getCount() == 64, "no star goes away and nothing is paid");
        finishedParkour(p);
        Factions.interact(p, d, InteractionHand.MAIN_HAND);
        h.assertTrue(com.arcaneguilds.world.edolas.wanted.Wanted.stars(p) == 1, "after it, the fine is taken");
        p.setShiftKeyDown(false);
        h.assertTrue(passes(Factions.interact(p, d, InteractionHand.MAIN_HAND)), "and he trades");
        com.arcaneguilds.world.edolas.wanted.Wanted.setStars(p, 0);
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "factions")
    public static void blackMarketPricesFollowFairyTail(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var d = BlackMarket.spawnDealer(h.getLevel(), h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)), 0);
        finishedParkour(p);
        h.assertTrue(passes(Factions.interact(p, d, InteractionHand.MAIN_HAND)), "neutral may trade");
        h.assertTrue(cost(d.getOffers().get(0)) == BlackMarket.X_BALL_PRICE, "full price");
        Factions.set(p, Faction.FAIRY_TAIL, 11000);
        Factions.interact(p, d, InteractionHand.MAIN_HAND);
        h.assertTrue(cost(d.getOffers().get(0)) == 3, "exalted: 30% off the X-Ball, got " + cost(d.getOffers().get(0)));
        h.assertTrue(cost(d.getOffers().get(1)) == 8, "exalted: 30% off the core, got " + cost(d.getOffers().get(1)));
        Factions.set(p, Faction.FAIRY_TAIL, -5000);
        h.assertFalse(passes(Factions.interact(p, d, InteractionHand.MAIN_HAND)), "hostile: the dealer refuses");
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "factions")
    public static void barkeepRequestsTakeProgressAndPay(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var t = npc(h, Faction.FAIRY_TAIL);
        h.assertFalse(passes(Factions.interact(p, t, InteractionHand.MAIN_HAND)), "the barkeep talks, no trades");
        var r = Factions.active(p, Faction.FAIRY_TAIL);
        h.assertTrue(r != null && r.goal() == FactionRequest.Goal.MINE_ORE, "first job: mining, got " + r);
        Factions.progress(p, FactionRequest.Goal.MINE_ORE, r.count() - 1);
        Factions.progress(p, FactionRequest.Goal.CRUSH_RAW, 50);
        h.assertFalse(Factions.ready(p, r), "one ore short; crushing doesn't count");
        Factions.progress(p, FactionRequest.Goal.MINE_ORE, 5);
        h.assertTrue(Factions.progressOf(p, Faction.FAIRY_TAIL) == r.count(), "progress stops at the count");
        Factions.interact(p, t, InteractionHand.MAIN_HAND);
        h.assertTrue(Factions.active(p, Faction.FAIRY_TAIL) == null, "turned in");
        h.assertTrue(Factions.rep(p).get(Faction.FAIRY_TAIL) == r.rep(), "rep paid");
        h.assertTrue(p.getInventory().countItem(EdolasRegistry.LACRIMA_SHARD.get()) == r.shards(), "shards paid");
        Factions.interact(p, t, InteractionHand.MAIN_HAND);
        var next = Factions.active(p, Faction.FAIRY_TAIL);
        h.assertTrue(next != null && !next.id().equals(r.id()), "the next job is a different one: " + next);
        t.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "factions")
    public static void deliveriesAndShardOfferings(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var army = npc(h, Faction.ROYAL_ARMY);
        h.assertFalse(Factions.hunting(p), "nobody has sent them after monsters yet");
        p.setShiftKeyDown(true);
        Factions.interact(p, army, InteractionHand.MAIN_HAND);           // patrol bounty first
        h.assertTrue(Factions.hunting(p), "sent after monsters, so Edolas's husks come to them");
        Factions.progress(p, FactionRequest.Goal.DEFEAT_MOBS, 100);
        h.assertFalse(Factions.hunting(p), "enough of them beaten");
        p.setShiftKeyDown(false);
        Factions.interact(p, army, InteractionHand.MAIN_HAND);           // turned in on a plain click
        p.setShiftKeyDown(true);
        Factions.interact(p, army, InteractionHand.MAIN_HAND);           // next: supply shards
        var r = Factions.active(p, Faction.ROYAL_ARMY);
        h.assertTrue(r != null && r.goal() == FactionRequest.Goal.DELIVER, "a delivery: " + r);
        p.getInventory().add(new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), r.count() + 5));
        int repBefore = Factions.rep(p).get(Faction.ROYAL_ARMY);
        Factions.interact(p, army, InteractionHand.MAIN_HAND);
        h.assertTrue(Factions.active(p, Faction.ROYAL_ARMY) == null, "delivered");
        h.assertTrue(p.getInventory().countItem(EdolasRegistry.LACRIMA_SHARD.get()) == 6 + 5, "only the asked count was taken (6 bounty + 5 spare), got "
                + p.getInventory().countItem(EdolasRegistry.LACRIMA_SHARD.get()));
        h.assertTrue(Factions.rep(p).get(Faction.ROYAL_ARMY) == repBefore + r.rep(), "rep paid");

        var envoy = npc(h, Faction.EXCEEDS);
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), 10));
        Factions.interact(p, envoy, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().countItem(EdolasRegistry.LACRIMA_SHARD.get()) == 0, "shards given");
        h.assertTrue(Factions.rep(p).get(Faction.EXCEEDS) == 10 * Factions.SHARD_DELIVERY, "exceeds +" + Factions.rep(p).get(Faction.EXCEEDS));
        army.discard();
        envoy.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "factions-edolas", timeoutTicks = 60)
    public static void xBallOnRoyalLandAndMiningNearExtaliaCostRep(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var edolas = p.server.getLevel(Edolas.LEVEL);
        h.assertTrue(edolas != null, "Edolas must be loaded");
        var w = FactionWorld.get(p.server);
        BlockPos cMin = w.cityMin, cMax = w.cityMax, ext = w.extalia;
        int radius = w.extaliaRadius;
        try {
            p.teleportTo(edolas, 4000.5, 320, 4000.5, 0, 0);
            p.setNoGravity(true);
            w.cityMin = null;
            w.cityMax = null;
            w.extalia = null;
            Factions.xBallUsed(p);
            int outside = Factions.rep(p).get(Faction.ROYAL_ARMY);
            w.setCity(new BlockPos(3990, 300, 3990), new BlockPos(4010, 340, 4010));
            Factions.xBallUsed(p);
            h.assertTrue(Factions.rep(p).get(Faction.ROYAL_ARMY) == outside + Factions.X_BALL_ROYAL,
                    "an X-Ball in the city: " + Factions.rep(p).get(Faction.ROYAL_ARMY));

            p.setShiftKeyDown(true);
            Factions.set(p, Faction.FAIRY_TAIL, 0);
            Factions.oreMined(p, p.blockPosition());
            h.assertTrue(Factions.rep(p).get(Faction.EXCEEDS) == 0, "no Extalia set: no loss");
            w.extalia = new BlockPos(4050, 300, 4000);
            w.extaliaRadius = 80;
            Factions.oreMined(p, p.blockPosition());
            h.assertTrue(Factions.rep(p).get(Faction.EXCEEDS) == Factions.EXTALIA_ORE, "mining near Extalia: " + Factions.rep(p).get(Faction.EXCEEDS));
        } finally {
            w.cityMin = cMin;
            w.cityMax = cMax;
            w.extalia = ext;
            w.extaliaRadius = radius;
            w.setDirty();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "factions-edolas", timeoutTicks = 60)
    public static void honouredExceedsGlideWhileSneaking(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var edolas = p.server.getLevel(Edolas.LEVEL);
        p.teleportTo(edolas, -4000.5, 330, -4000.5, 0, 0);
        p.setShiftKeyDown(true);
        p.setDeltaMovement(0, -0.6, 0);
        p.setOnGround(false);
        h.assertFalse(Factions.glide(p), "neutral: no glide");
        Factions.set(p, Faction.EXCEEDS, 4500);
        h.assertTrue(Factions.glide(p), "honoured: glides");
        h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "slow falling given");
        p.setShiftKeyDown(false);
        p.removeEffect(MobEffects.SLOW_FALLING);
        h.assertFalse(Factions.glide(p), "only while sneaking");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "factions")
    public static void aBarkeepLeftBehindIsTurnedAway(GameTestHelper h) {
        var w = FactionWorld.get(h.getLevel().getServer());
        var keep = w.barkeep;
        var t = npc(h, Faction.FAIRY_TAIL);
        try {
            w.barkeep = null;
            h.assertFalse(Factions.keepOut(t), "an ordinary barkeep is never turned away");
            t.addTag(Factions.HALL_NPC);
            w.barkeep = t.getUUID();
            h.assertFalse(Factions.keepOut(t), "the hall's current barkeep stays");
            w.barkeep = java.util.UUID.randomUUID();
            h.assertTrue(Factions.keepOut(t), "an older hall barkeep goes");
            Factions.tick(h.getLevel().getServer());  // harmless outside the hall's level
        } finally {
            w.barkeep = keep;
            t.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "factions")
    public static void standingAndGateSurviveRespawn(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        Factions.set(p, Faction.EXCEEDS, 4321);
        PlayerStore.INSTANCE.extra(p).putBoolean(AnimaGate.UNLOCKED, true);
        ServerPlayer fresh = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
        h.assertTrue(fresh != p, "a new player object");
        h.assertTrue(Factions.rep(fresh).get(Faction.EXCEEDS) == 4321, "reputation kept, got " + Factions.rep(fresh).get(Faction.EXCEEDS));
        h.assertTrue(Factions.standing(fresh, Faction.EXCEEDS) == Standing.HONOURED, "standing kept");
        h.assertTrue(PlayerStore.INSTANCE.extra(fresh).getBoolean(AnimaGate.UNLOCKED), "the Anima Gate stays unlocked");
        h.succeed();
    }
}
