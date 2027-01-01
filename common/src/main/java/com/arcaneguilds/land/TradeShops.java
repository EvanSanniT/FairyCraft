package com.arcaneguilds.land;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PracticeArena;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;

import dev.architectury.event.EventResult;
import dev.architectury.registry.ReloadListenerRegistry;
import dev.architectury.registry.menu.MenuRegistry;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The city's shopkeepers (Brad, Dec 25 2026): their trades open like a villager's, priced in Jewels, and are paid from
 * the bank first, then the purse, then any bills carried. Jewel Economy used to open a chest for them that only took
 * the purse, while everything a player earns goes to the bank. The stock is a file in {@code jewel_shops/} (the same
 * files Jewel Economy reads), or else the shopkeeper's own villager trades with gold counted as Jewels.
 */
public final class TradeShops {
    private TradeShops() {}

    private static final String SHOP_TAG = "jewelshop.";
    /** What the hub's shopkeepers ask in gold, in Jewels: the same values as Jewel Economy. */
    private static final long NUGGET = 100, INGOT = 1_000, BLOCK = 10_000;

    /** The shop files, by id. */
    private static Map<ResourceLocation, JsonObject> files = Map.of();

    /** One trade. {@code entry} is the Arsenal item it teaches the player to carry, or empty for an ordinary item. */
    public record Offer(ItemStack stack, String entry, long price) {
        void write(RegistryFriendlyByteBuf buf) {
            ItemStack.STREAM_CODEC.encode(buf, stack);
            buf.writeUtf(entry);
            buf.writeVarLong(price);
        }

        static Offer read(RegistryFriendlyByteBuf buf) {
            return new Offer(ItemStack.STREAM_CODEC.decode(buf), buf.readUtf(), buf.readVarLong());
        }
    }

    public static void init() {
        ReloadListenerRegistry.register(PackType.SERVER_DATA, new SimpleJsonResourceReloadListener(new Gson(), "jewel_shops") {
            @Override
            protected void apply(Map<ResourceLocation, JsonElement> found, ResourceManager manager, ProfilerFiller profiler) {
                var next = new HashMap<ResourceLocation, JsonObject>();
                found.forEach((id, json) -> {
                    if (json.isJsonObject()) next.put(id, json.getAsJsonObject());
                });
                files = next;
            }
        });
    }

    /** The file a shopkeeper sells from: the one staff tagged them with, or the one naming them. Null for none. */
    static ResourceLocation file(Entity keeper) {
        for (String tag : keeper.getTags()) {
            if (!tag.startsWith(SHOP_TAG)) continue;
            String rest = tag.substring(SHOP_TAG.length());
            int dot = rest.indexOf('.');
            return dot <= 0 ? null : ResourceLocation.tryBuild(rest.substring(0, dot), rest.substring(dot + 1));
        }
        if (!keeper.getTags().contains(WeaponsMarket.HUB_SHOP) || !keeper.hasCustomName()) return null;
        String name = keeper.getCustomName().getString();
        for (var f : files.entrySet())
            if (name.equals(GsonHelper.getAsString(f.getValue(), "keeper", ""))) return f.getKey();
        return null;
    }

    /** Whether this shopkeeper sells the Holder items of {@code school}: every school's, one school's, or none. */
    static boolean sellsMagic(Entity keeper, String school) {
        var id = file(keeper);
        var json = id == null ? null : files.get(id);
        String sells = json == null ? "" : GsonHelper.getAsString(json, "holder_items", "");
        return sells.equals("any") || !school.isEmpty() && sells.equals(school);
    }

    /** Everything a shopkeeper offers this player, or null when Jewel Economy or the villager should answer instead. */
    public static List<Offer> offers(ServerPlayer p, AbstractVillager keeper) {
        var id = file(keeper);
        var json = id == null ? null : files.get(id);
        if (json == null) return id == null && keeper.getTags().contains(WeaponsMarket.HUB_SHOP) ? converted(keeper) : null;
        var out = new ArrayList<Offer>();
        if (ResourceLocation.fromNamespaceAndPath("arcaneguilds", "weapons_market").equals(id)
                && !com.arcaneguilds.world.edolas.vehicle.StarterBike.owns(p))
            out.add(new Offer(com.arcaneguilds.world.edolas.vehicle.StarterBike.createItem(), "",
                    com.arcaneguilds.world.edolas.vehicle.StarterBike.PRICE));
        var magic = PlayerStore.INSTANCE.magic(p);
        if (sellsMagic(keeper, magic.schoolId()))
            for (var e : HolderShop.stock(MagicKits.active().schools().get(magic.schoolId()), HolderShop.today())) {
                var icon = ResourceLocation.tryParse(e.icon());
                var item = icon == null ? Items.AIR : BuiltInRegistries.ITEM.get(icon);
                var stack = new ItemStack(item == Items.AIR ? Items.PAPER : item);
                stack.set(DataComponents.CUSTOM_NAME, Component.literal(e.title()).withStyle(s -> s.withItalic(false)));
                stack.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
                        Component.literal(e.rarity().label + " item of your magic").withStyle(s -> s.withItalic(false).withColor(e.rarity().color & 0xFFFFFF)),
                        Component.literal("Goes to your Arsenal (K menu)").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))));
                out.add(new Offer(stack, e.id(), HolderShop.price(e.rarity())));
            }
        var ops = RegistryOps.create(JsonOps.INSTANCE, p.registryAccess());
        for (var el : GsonHelper.getAsJsonArray(json, "entries")) {
            long price = GsonHelper.getAsLong(el.getAsJsonObject(), "price");
            var stack = ItemStack.CODEC.parse(ops, el.getAsJsonObject().get("item"))
                    .resultOrPartial(err -> LogUtils.getLogger().warn("Shop {}: bad item: {}", id, err)).orElse(ItemStack.EMPTY);
            if (stack.getItem() instanceof com.arcaneguilds.magic.gear.FairyArmourItem piece
                    && !com.arcaneguilds.magic.Armour.canPurchase(p, piece.slot,
                    com.arcaneguilds.magic.gear.FairyArmourItem.setOf(stack))) continue;
            if (!stack.isEmpty() && price > 0) out.add(new Offer(stack, "", price));
        }
        return out;
    }

    private static List<Offer> converted(AbstractVillager keeper) {
        var out = new ArrayList<Offer>();
        for (MerchantOffer o : keeper.getOffers()) {
            long a = value(o.getBaseCostA()), b = o.getCostB().isEmpty() ? 0 : value(o.getCostB());
            if (a > 0 && b >= 0 && !o.getResult().isEmpty()) out.add(new Offer(o.getResult().copy(), "", a + b));
        }
        return out;
    }

    /** What a gold price is in Jewels, or -1 for anything that isn't gold. */
    static long value(ItemStack cost) {
        long each = cost.is(Items.GOLD_NUGGET) ? NUGGET : cost.is(Items.GOLD_INGOT) ? INGOT : cost.is(Items.GOLD_BLOCK) ? BLOCK : -1;
        return each < 0 ? -1 : each * cost.getCount();
    }

    /** A click on a shopkeeper. Runs before Jewel Economy sees it. */
    public static EventResult interact(ServerPlayer p, Entity entity, InteractionHand hand) {
        if (!(entity instanceof AbstractVillager keeper) || !keeper.isAlive()) return EventResult.pass();
        var offers = offers(p, keeper);
        if (offers == null) return EventResult.pass();
        if (hand == InteractionHand.MAIN_HAND) open(p, keeper, offers);
        return EventResult.interruptFalse();
    }

    private static void open(ServerPlayer p, AbstractVillager keeper, List<Offer> offers) {
        String no = p.isSpectator() ? "You can't trade right now."
                : PracticeArena.active(p) ? "Leave the practice arena first: /ledger leave."
                : Duels.inDuel(p) ? "Finish your duel first."
                : offers.isEmpty() ? "Nothing for sale here right now." : null;
        if (no != null) {
            p.displayClientMessage(Component.literal(no), true);
            return;
        }
        MenuRegistry.openExtendedMenu(p, new SimpleMenuProvider((id, inv, who) -> new TradeMenu(id, inv, offers, keeper), keeper.getDisplayName()),
                buf -> {
                    var out = new RegistryFriendlyByteBuf(buf, p.registryAccess());
                    out.writeVarInt(offers.size());
                    for (var o : offers) o.write(out);
                });
    }
}
