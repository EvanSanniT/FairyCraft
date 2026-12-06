package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.guild.GuildData;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class ArcaneGuildsTests {
   @GameTest(template = "empty")
   public static void guildsWork(GameTestHelper helper) {
      ServerPlayer a = helper.makeMockServerPlayerInLevel();
      ServerPlayer b = helper.makeMockServerPlayerInLevel();
      GuildData data = GuildData.get(helper.getLevel().getServer());
      String name = "Test" + System.nanoTime() % 100000L;
      GuildData.Guild g = data.create(name, a.getUUID());
      data.addMember(g, b.getUUID());
      helper.assertTrue(data.sameGuild(a.getUUID(), b.getUUID()), "a and b should share a guild");
      CompoundTag tag = data.save(new CompoundTag(), helper.getLevel().registryAccess());
      GuildData loaded = GuildData.load(tag, helper.getLevel().registryAccess());
      helper.assertTrue(loaded.sameGuild(a.getUUID(), b.getUUID()), "guild should survive save/load");
      data.disband(g);
      helper.assertFalse(data.sameGuild(a.getUUID(), b.getUUID()), "disbanded guild should be gone");
      helper.succeed();
   }

   @GameTest(template = "empty")
   public static void dataLoaded(GameTestHelper helper) {
      MinecraftServer server = helper.getLevel().getServer();

      for (String r : new String[]{"request_board"}) {
         helper.assertTrue(server.getRecipeManager().byKey(ArcaneGuilds.id(r)).isPresent(), "missing recipe " + r);
      }

      LootTable table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ArcaneGuilds.id("blocks/request_board")));
      helper.assertTrue(table != LootTable.EMPTY, "missing request board loot table");
      helper.succeed();
   }
}
