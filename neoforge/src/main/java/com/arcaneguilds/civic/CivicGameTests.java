package com.arcaneguilds.civic;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.neoforge.test.MagicTrainingTests;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class CivicGameTests {
    private static void run(ServerPlayer p, String action) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(0), "civic " + action);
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
}
