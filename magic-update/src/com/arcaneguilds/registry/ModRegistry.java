package com.arcaneguilds.registry;

import com.arcaneguilds.block.RequestBoardBlock;
import com.arcaneguilds.block.ShapedIceBlock;
import com.arcaneguilds.item.FocusItem;
import com.arcaneguilds.item.SealedItem;
import com.arcaneguilds.item.SilverKeyItem;
import com.arcaneguilds.magic.Element;
import com.arcaneguilds.magic.MagicData;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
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
   public static final DeferredItem<FocusItem> EMBER_STAFF = staff("ember_staff", Element.FIRE);
   public static final DeferredItem<FocusItem> TIDE_STAFF = staff("tide_staff", Element.WATER);
   public static final DeferredItem<FocusItem> GALE_STAFF = staff("gale_staff", Element.WIND);
   public static final DeferredItem<FocusItem> TERRA_STAFF = staff("terra_staff", Element.EARTH);
   public static final DeferredItem<FocusItem> STORM_STAFF = staff("storm_staff", Element.LIGHTNING);
   public static final DeferredItem<FocusItem> FROST_STAFF = staff("frost_staff", Element.ICE);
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
   public static final DeferredItem<SilverKeyItem> SILVER_STAR_KEY = ITEMS.register(
      "silver_star_key", () -> new SilverKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))
   );
   public static final DeferredItem<SealedItem> GOLDEN_STAR_KEY = ITEMS.register(
      "golden_star_key", () -> new SealedItem("celestial", new net.minecraft.world.item.Item.Properties().stacksTo(1).rarity(Rarity.RARE))
   );
   public static final DeferredItem<SealedItem> DRAGON_LACRIMA = ITEMS.register(
      "dragon_lacrima", () -> new SealedItem("dragon_slayer", new net.minecraft.world.item.Item.Properties().stacksTo(1).rarity(Rarity.EPIC))
   );
   public static final DeferredBlock<RequestBoardBlock> REQUEST_BOARD = BLOCKS.register(
      "request_board", () -> new RequestBoardBlock(Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_PLANKS))
   );
   public static final DeferredItem<BlockItem> REQUEST_BOARD_ITEM = ITEMS.registerSimpleBlockItem("request_board", REQUEST_BOARD);
   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register(
      "main",
      () -> CreativeModeTab.builder()
         .title(Component.translatable("itemGroup.arcaneguilds"))
         .icon(() -> new ItemStack(EMBER_STAFF.get()))
         .displayItems((params, out) -> {
            out.accept(EMBER_STAFF.get());
            out.accept(TIDE_STAFF.get());
            out.accept(GALE_STAFF.get());
            out.accept(TERRA_STAFF.get());
            out.accept(STORM_STAFF.get());
            out.accept(FROST_STAFF.get());
            out.accept(REQUEST_BOARD_ITEM.get());
         })
         .build()
   );

   private ModRegistry() {
   }

   private static DeferredItem<FocusItem> staff(String name, Element element) {
      return ITEMS.register(name, () -> new FocusItem(element, new net.minecraft.world.item.Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
   }

   public static Item staffFor(Element element) {
      return switch (element) {
         case FIRE -> (FocusItem)EMBER_STAFF.get();
         case WATER -> (FocusItem)TIDE_STAFF.get();
         case WIND -> (FocusItem)GALE_STAFF.get();
         case EARTH -> (FocusItem)TERRA_STAFF.get();
         case LIGHTNING -> (FocusItem)STORM_STAFF.get();
         case ICE -> (FocusItem)FROST_STAFF.get();
         case NONE -> null;
      };
   }

   public static void register(IEventBus modBus) {
      BLOCKS.register(modBus);
      ITEMS.register(modBus);
      TABS.register(modBus);
      ATTACHMENTS.register(modBus);
   }
}
