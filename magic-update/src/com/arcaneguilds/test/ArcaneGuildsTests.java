package com.arcaneguilds.test;

import com.arcaneguilds.ArcaneGuilds;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.magic.Element;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicType;
import com.arcaneguilds.magic.Spells;
import com.arcaneguilds.registry.ModRegistry;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class ArcaneGuildsTests {
   @GameTest(template = "empty")
   public static void flameLanceHurtsZombie(GameTestHelper helper) {
      ServerPlayer player = helper.makeMockServerPlayerInLevel();
      MagicData data = (MagicData)player.getData(ModRegistry.MAGIC);
      data.choose(MagicType.CASTER, Element.FIRE);
      player.setData(ModRegistry.MAGIC, data);
      Vec3 from = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 1, 0)));
      player.moveTo(from.x, from.y, from.z, 0.0F, 0.0F);
      Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 1, 4));
      player.lookAt(Anchor.EYES, zombie.getEyePosition().subtract(0.0, 0.3, 0.0));
      float before = zombie.getHealth();
      Spells.cast(player, 0);
      float after = zombie.getHealth();
      helper.assertTrue(after < before, "Flame Lance should damage the zombie (before " + before + ", after " + after + ")");
      helper.succeed();
   }

   @GameTest(template = "empty")
   public static void holderNeedsStaff(GameTestHelper helper) {
      ServerPlayer player = helper.makeMockServerPlayerInLevel();
      MagicData data = (MagicData)player.getData(ModRegistry.MAGIC);
      data.choose(MagicType.HOLDER, Element.EARTH);
      player.setData(ModRegistry.MAGIC, data);
      player.getInventory().clearContent();
      Spells.cast(player, 1);
      helper.assertFalse(player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Holder cast Stone Skin without a staff");
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistry.TERRA_STAFF.get()));
      Spells.cast(player, 1);
      helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Holder with Terra Staff should get Stone Skin");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 300)
   public static void iceWallAppearsAndMelts(GameTestHelper helper) {
      ServerPlayer player = helper.makeMockServerPlayerInLevel();
      MagicData data = (MagicData)player.getData(ModRegistry.MAGIC);
      data.choose(MagicType.CASTER, Element.ICE);
      player.setData(ModRegistry.MAGIC, data);
      Vec3 from = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 1, 1)));
      player.moveTo(from.x, from.y, from.z, 0.0F, 0.0F);
      BlockPos wallCenter = helper.absolutePos(new BlockPos(2, 1, 1)).relative(player.getDirection(), 3);
      Spells.cast(player, 1);
      com.arcaneguilds.magic.IceWallCharge.release(player, false);
      helper.assertTrue(
         helper.getLevel().getBlockState(wallCenter).is(ModRegistry.SHAPED_ICE.get()),
         "Ice wall should appear 3 blocks in front (facing " + player.getDirection() + ")"
      );
      helper.runAfterDelay(170L, () -> {
         helper.assertTrue(helper.getLevel().getBlockState(wallCenter).isAir(), "Ice wall should have melted");
         helper.succeed();
      });
   }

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

      for (String r : new String[]{"ember_staff", "tide_staff", "gale_staff", "terra_staff", "storm_staff", "frost_staff", "request_board"}) {
         helper.assertTrue(server.getRecipeManager().byKey(ArcaneGuilds.id(r)).isPresent(), "missing recipe " + r);
      }

      LootTable table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ArcaneGuilds.id("blocks/request_board")));
      helper.assertTrue(table != LootTable.EMPTY, "missing request board loot table");
      helper.succeed();
   }
}
