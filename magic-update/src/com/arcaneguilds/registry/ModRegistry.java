package com.arcaneguilds.registry;

import com.arcaneguilds.block.RequestBoardBlock;
import com.arcaneguilds.block.ShapedIceBlock;
import com.arcaneguilds.magic.MagicData;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

public final class ModRegistry {
   public static final Blocks BLOCKS = DeferredRegister.createBlocks("arcaneguilds");
   public static final Items ITEMS = DeferredRegister.createItems("arcaneguilds");
   public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "arcaneguilds");
   public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, "arcaneguilds");
   public static final Supplier<AttachmentType<MagicData>> MAGIC = ATTACHMENTS.register(
      "magic", () -> AttachmentType.<MagicData>builder(() -> new MagicData()).serialize(MagicData.CODEC).copyOnDeath().build()
   );
   // Preserve saved stacks and registry IDs as ordinary inert items.
   static {
      for (String id : java.util.List.of("ember_staff","tide_staff","gale_staff","terra_staff","storm_staff",
          "frost_staff","silver_star_key","golden_star_key","dragon_lacrima"))
         ITEMS.registerSimpleItem(id,new Item.Properties().stacksTo(1));
   }
   public static final java.util.Map<String,DeferredItem<Item>> FOCI = new java.util.LinkedHashMap<>();
   static {
      for (var move : com.arcaneguilds.magic.Move.values()) if (!move.focus.isEmpty())
         FOCI.put(move.focus,ITEMS.registerSimpleItem(move.focus,new Item.Properties().stacksTo(1)));
   }
   public static final DeferredBlock<ShapedIceBlock> SHAPED_ICE = BLOCKS.register(
      "shaped_ice",
      () -> new ShapedIceBlock(
         Properties.of()
            .mapColor(MapColor.ICE)
            .strength(0.5F)
            .friction(0.98F)
            .sound(SoundType.GLASS)
            .noOcclusion()
            .noLootTable()
            .isValidSpawn((s, l, p, e) -> false)
            .isRedstoneConductor((s, l, p) -> false)
            .isSuffocating((s, l, p) -> false)
            .isViewBlocking((s, l, p) -> false)
      )
   );
   public static final DeferredBlock<RequestBoardBlock> REQUEST_BOARD = BLOCKS.register(
      "request_board", () -> new RequestBoardBlock(Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_PLANKS))
   );
   public static final DeferredItem<BlockItem> REQUEST_BOARD_ITEM = ITEMS.registerSimpleBlockItem("request_board", REQUEST_BOARD);
   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register(
      "main",
      () -> CreativeModeTab.builder()
         .title(Component.translatable("itemGroup.arcaneguilds"))
         .icon(() -> new ItemStack(REQUEST_BOARD_ITEM.get()))
         .displayItems((params, out) -> {
            out.accept(REQUEST_BOARD_ITEM.get());
         })
         .build()
   );

   private ModRegistry() {
   }

   public static void register(IEventBus modBus) {
      BLOCKS.register(modBus);
      ITEMS.register(modBus);
      TABS.register(modBus);
      ATTACHMENTS.register(modBus);
   }
}
