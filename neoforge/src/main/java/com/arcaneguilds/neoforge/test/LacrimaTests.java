package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.world.edolas.lacrima.BlackMarket;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.lacrima.LacrimaMachineBlock;
import com.arcaneguilds.world.edolas.lacrima.LacrimaMachineBlock.Kind;
import com.arcaneguilds.world.edolas.lacrima.MagicReserves;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E2.3: the lacrima economy. Tests that touch the Magic Reserves (shared server data) each get their own batch. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class LacrimaTests {
    @GameTest(template = "empty", batch = "lacrima-ore", timeoutTicks = 40)
    public static void miningOreRaisesReserves(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var reserves = MagicReserves.get(server);
        reserves.set(server, 50);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        BlockPos rel = new BlockPos(2, 1, 2);
        h.setBlock(rel, EdolasRegistry.LACRIMA_ORE.get());
        BlockPos at = h.absolutePos(rel);
        h.assertTrue(p.gameMode.destroyBlock(at), "the ore breaks");
        h.assertTrue(Math.abs(reserves.percent() - (50 + MagicReserves.rates().oreMined())) < 1e-9,
                "mining Lacrima Ore restores the reserves (now " + reserves.percent() + ")");
        h.runAfterDelay(2, () -> {
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2),
                    i -> i.getItem().is(EdolasRegistry.RAW_LACRIMA.get()));
            h.assertFalse(drops.isEmpty(), "the ore drops Raw Lacrima");
            drops.forEach(ItemEntity::discard);
            reserves.set(server, 100);
            h.succeed();
        });
    }

    /** One ore, picked up with Silk Touch and placed again, must not fill the reserves over and over. */
    @GameTest(template = "empty", batch = "lacrima-ore-silk", timeoutTicks = 40)
    public static void silkTouchedOreDoesNotCount(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var reserves = MagicReserves.get(server);
        reserves.set(server, 50);
        var p = MagicTrainingTests.survivalPlayer(h);
        var pick = new ItemStack(Items.IRON_PICKAXE);
        pick.enchant(h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, pick);
        BlockPos rel = new BlockPos(2, 1, 2);
        h.setBlock(rel, EdolasRegistry.LACRIMA_ORE.get());
        h.assertTrue(p.gameMode.destroyBlock(h.absolutePos(rel)), "the ore breaks");
        h.assertTrue(Math.abs(reserves.percent() - 50) < 1e-9, "the ore itself was taken, so nothing is given back yet: " + reserves.percent());
        h.runAfterDelay(2, () -> {
            h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(2)).forEach(ItemEntity::discard);
            reserves.set(server, 100);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "lacrima-charge", timeoutTicks = 20)
    public static void spendingAChargeLowersReserves(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var reserves = MagicReserves.get(server);
        reserves.set(server, 50);
        var engine = new ItemStack(Items.STICK);
        Charges.set(engine, 12, 20);
        h.assertTrue(Charges.label(engine).equals("Charge 12/20"), "the label reads " + Charges.label(engine));
        h.assertTrue(Charges.spend(engine, 3, server), "three charges are spent");
        h.assertTrue(Charges.get(engine) == 9, "nine charges are left");
        h.assertTrue(Math.abs(reserves.percent() - (50 - 3 * MagicReserves.rates().chargeSpent())) < 1e-9,
                "spending charges drains the reserves (now " + reserves.percent() + ")");
        h.assertFalse(Charges.spend(engine, 10, server), "can't spend more charges than are left");
        h.assertFalse(Charges.spend(new ItemStack(Items.STICK), 1, server), "an uncharged item has no charges");
        reserves.set(server, 0);
        reserves.change(server, -5);
        h.assertTrue(reserves.percent() == 0, "the reserves never go below 0%");
        reserves.set(server, 100);
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void crusherRefineryAndChargingStation(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var inv = p.getInventory();
        inv.clearContent();
        var raw = new ItemStack(EdolasRegistry.RAW_LACRIMA.get(), 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, raw);
        h.assertTrue(LacrimaMachineBlock.use(Kind.CRUSHER, p, raw), "the crusher takes raw lacrima");
        h.assertTrue(raw.getCount() == 2, "one raw lacrima is used");
        h.assertTrue(inv.countItem(EdolasRegistry.LACRIMA_SHARD.get()) == LacrimaMachineBlock.SHARDS_PER_RAW,
                "and becomes four shards");
        h.assertFalse(LacrimaMachineBlock.use(Kind.CRUSHER, p, new ItemStack(Items.DIRT)), "dirt isn't crushed");

        inv.clearContent();
        var shards = new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), 10);
        p.setItemInHand(InteractionHand.MAIN_HAND, shards);
        h.assertTrue(LacrimaMachineBlock.use(Kind.REFINERY, p, shards), "nine shards refine");
        h.assertTrue(shards.getCount() == 1 && inv.countItem(EdolasRegistry.REFINED_CORE.get()) == 1,
                "into one Refined Lacrima Core");
        h.assertFalse(LacrimaMachineBlock.use(Kind.REFINERY, p, shards), "one shard isn't enough");

        inv.clearContent();
        var engine = new ItemStack(Items.STICK);
        Charges.set(engine, 2, 20);
        p.setItemInHand(InteractionHand.MAIN_HAND, engine);
        inv.add(new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), 10));
        h.assertTrue(LacrimaMachineBlock.use(Kind.CHARGING, p, engine), "the station charges a lacrima item");
        h.assertTrue(Charges.get(engine) == 20, "up to full (" + Charges.label(engine) + ")");
        h.assertTrue(inv.countItem(EdolasRegistry.LACRIMA_SHARD.get()) == 10 - 5, "using five shards (18 charges, rounded up)");
        h.assertFalse(LacrimaMachineBlock.use(Kind.CHARGING, p, engine), "a full item isn't charged again");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void dealerSellsXBallsForShards(GameTestHelper h) {
        var dealer = BlackMarket.spawnDealer(h.getLevel(), h.absoluteVec(new Vec3(2.5, 1, 2.5)), 0);
        h.assertTrue(dealer.isInvulnerable() && dealer.getTags().contains(BlackMarket.DEALER), "the dealer stays put");
        var xBall = dealer.getOffers().stream().filter(o -> o.getResult().is(ModRegistry.X_BALL.get())).findFirst();
        h.assertTrue(xBall.isPresent(), "the dealer sells X-Balls");
        h.assertTrue(xBall.get().getCostA().is(EdolasRegistry.LACRIMA_SHARD.get()), "for Lacrima Shards");
        dealer.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lacrima-sign", timeoutTicks = 20)
    public static void gateSignShowsReserves(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var reserves = MagicReserves.get(server);
        reserves.set(server, 73.25);
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        reserves.placeSign(server, h.getLevel(), at, 0);
        var be = h.getLevel().getBlockEntity(at);
        h.assertTrue(be instanceof net.minecraft.world.level.block.entity.SignBlockEntity, "a sign is placed");
        var sign = (net.minecraft.world.level.block.entity.SignBlockEntity) be;
        h.assertTrue(sign.getFrontText().getMessage(2, false).getString().equals("73.25%"),
                "it shows the reserves: " + sign.getFrontText().getMessage(2, false).getString());
        h.assertTrue(sign.isWaxed(), "players can't edit it");
        h.getLevel().removeBlock(at, false);
        h.assertFalse(reserves.refreshSign(server), "a broken sign is forgotten");
        h.assertTrue(reserves.sign() == null, "and not looked for again");
        reserves.set(server, 100);
        h.succeed();
    }
}
