package com.arcaneguilds.civic;

import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.neoforge.test.MagicTrainingTests;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class CivicGameTests {
    private static void run(ServerPlayer p, String action) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(0), "civic " + action);
    }

    private static void placeBed(GameTestHelper h, BlockPos foot) {
        var level = h.getLevel();
        for (int dy = 1; dy <= 4; dy++) {
            level.setBlockAndUpdate(foot.above(dy), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(foot.relative(Direction.NORTH).above(dy), Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(foot.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(foot.relative(Direction.NORTH).below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(foot, Blocks.WHITE_BED.defaultBlockState()
                .setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        level.setBlockAndUpdate(foot.relative(Direction.NORTH), Blocks.WHITE_BED.defaultBlockState()
                .setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
    }

    @GameTest(template = "empty", batch = "civic")
    public static void publicMarketAndGuildTreasury(GameTestHelper h) {
        var seller = MagicTrainingTests.survivalPlayer(h);
        var buyer = MagicTrainingTests.survivalPlayer(h);
        var guilds = GuildData.get(seller.server);
        var guild = guilds.create("C" + seller.getStringUUID().substring(0, 8), seller.getUUID());
        var ledger = new HashMap<UUID, Long>();
        ledger.put(seller.getUUID(), 1000L);
        var data = CivicData.get(seller.server);
        Jewels.useTestBank(ledger);
        try {
            run(seller, "donate 500");
            run(seller, "donate 600");
            h.assertTrue(Patronage.balance(guild.port) == 500 && ledger.get(seller.getUUID()) == 500,
                    "Only funded donations reach the treasury");
            h.assertTrue(data.list(seller.getUUID(), "Seller", "bread", 4, 100), "Escrow a lot");
            var lot = data.offer(seller.getUUID());
            String buy = "buy " + lot.id();
            run(seller, buy);
            run(buyer, buy);
            h.assertTrue(data.quote(lot.id()) != null, "Neither self-purchase nor an empty wallet can remove stock");
            int bread = buyer.getInventory().countItem(Items.BREAD);
            ledger.put(buyer.getUUID(), 300L);
            run(buyer, buy);
            run(buyer, buy);
            run(seller, "cancel");
            h.assertTrue(data.quote(lot.id()) == null && ledger.get(buyer.getUUID()) == 200
                    && ledger.get(seller.getUUID()) == 600, "Settle once even on replay");
            h.assertTrue(buyer.getInventory().countItem(Items.BREAD) == bread + 4, "Deliver only one stack");
        } finally {
            Jewels.useTestBank(null);
            guilds.disband(guild);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "civic")
    public static void homesteadOverflowRelistAndPatronage(GameTestHelper h) {
        var a = MagicTrainingTests.survivalPlayer(h);
        var b = MagicTrainingTests.survivalPlayer(h);
        var c = MagicTrainingTests.survivalPlayer(h);
        var guilds = GuildData.get(a.server);
        var guild = guilds.create("P" + a.getStringUUID().substring(0, 8), a.getUUID());
        guilds.addMember(guild, b.getUUID());
        var ledger = new HashMap<UUID, Long>();
        ledger.put(a.getUUID(), 60_000L);
        ledger.put(b.getUUID(), 30_000L);
        ledger.put(c.getUUID(), 30_000L);
        var data = CivicData.get(a.server);
        BlockPos bed1 = h.absolutePos(new BlockPos(2, 2, 2));
        BlockPos bed2 = h.absolutePos(new BlockPos(4, 2, 2));
        placeBed(h, bed1);
        placeBed(h, bed2);
        Jewels.useTestBank(ledger);
        try {
            // Homestead deed: single 45k debit and single kit; repeat and move give no extra kit.
            a.moveTo(bed1.getX() + .5, bed1.getY() + 1.0, bed1.getZ() + .5, 0, 90);
            run(a, "house");
            run(a, "house");
            var dbgHit = a.pick(5, 1, false);
            var dbgAt = dbgHit instanceof net.minecraft.world.phys.BlockHitResult br ? br.getBlockPos() : null;
            h.assertTrue(ledger.get(a.getUUID()) == 15_000L, "Charged 45,000 J once for deed: " + ledger.get(a.getUUID())
                    + " hit=" + dbgHit.getType() + " at=" + dbgAt
                    + " hitState=" + (dbgAt == null ? null : h.getLevel().getBlockState(dbgAt))
                    + " bed=" + bed1 + " state=" + h.getLevel().getBlockState(bed1)
                    + " closed=" + com.arcaneguilds.land.Land.closedTo(a, bed1)
                    + " owner=" + com.arcaneguilds.land.Land.claimOwner(h.getLevel(), bed1));
            h.assertTrue(a.getInventory().countItem(Items.SPRUCE_PLANKS) == 64
                    && a.getInventory().countItem(Items.SPRUCE_STAIRS) == 32
                    && a.getInventory().countItem(Items.GLASS_PANE) == 16
                    && a.getInventory().countItem(Items.SPRUCE_DOOR) == 1, "Single homestead kit delivered");
            a.moveTo(bed2.getX() + .5, bed2.getY() + 1.5, bed2.getZ() + .5, 0, 90);
            run(a, "move");
            h.assertTrue(bed2.equals(data.home(a.getUUID())) && ledger.get(a.getUUID()) == 15_000L
                    && a.getInventory().countItem(Items.SPRUCE_PLANKS) == 64, "Relocate is free with no extra kit");

            // Modified goods refused.
            var namedBread = new ItemStack(Items.BREAD, 4);
            namedBread.set(DataComponents.CUSTOM_NAME, Component.literal("Special Bread"));
            a.setItemInHand(InteractionHand.MAIN_HAND, namedBread);
            run(a, "sell 1200");
            h.assertTrue(data.offer(a.getUUID()) == null && a.getMainHandItem().getCount() == 4, "Modified bread refused");

            // Plain 16 bread sold near registered bed; persisted snapshot retains lot.
            a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 16));
            run(a, "sell 1200");
            var lot = data.offer(a.getUUID());
            h.assertTrue(lot != null && lot.count() == 16 && lot.price() == 1200 && a.getMainHandItem().isEmpty(), "Escrowed 16 bread");
            var restored = CivicData.load(data.save(new CompoundTag(), a.server.registryAccess()), a.server.registryAccess());
            h.assertTrue(lot.equals(restored.quote(lot.id())), "Listing survives save/load");

            // Full inventory overflow -> /crate claim twice yields 16 bread once.
            for (int i = 0; i < b.getInventory().items.size(); i++) b.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
            run(b, "buy " + lot.id());
            run(c, "buy " + lot.id());
            h.assertTrue(ledger.get(b.getUUID()) == 28_800L && ledger.get(c.getUUID()) == 30_000L,
                    "Exactly one buyer pays 1,200 J");
            h.assertTrue(ledger.get(a.getUUID()) == 16_200L, "Seller credited once");
            b.getInventory().setItem(0, ItemStack.EMPTY);
            int claimed1 = Crates.claim(b);
            int claimed2 = Crates.claim(b);
            h.assertTrue(claimed1 == 16 && claimed2 == 0 && b.getInventory().countItem(Items.BREAD) == 16,
                    "Overflow delivered once via /crate claim");

            // Relist and retry old lot number -> old number rejected, new listing preserved.
            a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 2));
            run(a, "sell 500");
            var lot2 = data.offer(a.getUUID());
            h.assertTrue(lot2 != null && lot2.id() != lot.id(), "New lot gets a fresh permanent id");
            run(c, "buy " + lot.id());
            h.assertTrue(data.quote(lot2.id()) != null && ledger.get(c.getUUID()) == 30_000L, "Old lot retry cannot touch new lot");
            run(a, "cancel");

            // Broken bed blocks opening a new stall.
            h.getLevel().setBlockAndUpdate(bed2, Blocks.AIR.defaultBlockState());
            a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 2));
            run(a, "sell 500");
            h.assertTrue(data.offer(a.getUUID()) == null && a.getMainHandItem().getCount() == 2, "Broken bed blocks new listing");

            // Patronage: member donates 25k, member cannot sponsor.
            run(b, "donate 25000");
            h.assertTrue(Patronage.balance(guild.port) == 25_000L && ledger.get(b.getUUID()) == 3_800L, "Member donation credited");
            run(b, "sponsor");
            h.assertTrue(Patronage.balance(guild.port) == 25_000L, "Member cannot sponsor");
        } finally {
            Jewels.useTestBank(null);
            guilds.disband(guild);
        }
        h.succeed();
    }
}
