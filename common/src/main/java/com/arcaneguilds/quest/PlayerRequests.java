package com.arcaneguilds.quest;

import com.arcaneguilds.land.Jewels;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Step 4.14 (Evan, Dec 20 2026: players post jobs for each other): the Player Request Board. {@code /request post <item>
 * <count> <jewel>} asks for items; the Jewel is taken at once and held by the server. Anyone else can hand the items in
 * with {@code /request fill <id>} and is paid on the spot. The items wait for a player who is away. After a week, or
 * with {@code /request cancel}, the Jewel goes back. Only plain items count: nothing enchanted, renamed, filled or worn.
 */
public final class PlayerRequests {
    private PlayerRequests() {}

    public static final int PER_PLAYER = 3, MAX_COUNT = 640, DAYS = 7, BOARD = 60;
    public static final long MAX_JEWEL = 10_000_000L;

    static final class Request {
        int id, count;
        UUID owner;
        String name = "", item = "";
        long jewel, until;      // until: the last UTC day it stands
    }

    /** Items handed in for a player who was away. */
    record Parcel(UUID owner, String item, int count) {}

    static void init() {
        PlayerEvent.PLAYER_JOIN.register(PlayerRequests::collect);
        PlayerEvent.PLAYER_RESPAWN.register((p, end, reason) -> collect(p));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static String itemName(String id) {
        return new ItemStack(item(id)).getHoverName().getString();
    }

    private static boolean plain(ItemStack s, Item item) {
        return s.is(item) && ItemStack.isSameItemSameComponents(s, new ItemStack(item));
    }

    static int carried(ServerPlayer p, Item item) {
        int n = 0;
        for (var s : p.getInventory().items) if (plain(s, item)) n += s.getCount();
        return n;
    }

    /** Null when the request is up, else why not. */
    public static String post(ServerPlayer p, ResourceLocation what, int count, long jewel) {
        var d = Data.get(p.server);
        if (!BuiltInRegistries.ITEM.containsKey(what) || BuiltInRegistries.ITEM.get(what) == Items.AIR) return "There is no such item.";
        if (count < 1 || count > MAX_COUNT) return "Ask for 1 to " + MAX_COUNT + " items.";
        if (jewel < 1 || jewel > MAX_JEWEL) return "Offer 1 to " + MAX_JEWEL + " Jewel.";
        if (d.requests.stream().filter(r -> r.owner.equals(p.getUUID())).count() >= PER_PLAYER)
            return "You already have " + PER_PLAYER + " requests up.";
        if (d.requests.size() >= BOARD) return "The board is full right now.";
        if (!Jewels.charge(p.server, p.getUUID(), jewel, "FairyCraft: player request")) return "You don't have " + Jewels.amount(jewel) + ".";
        var r = new Request();
        r.id = d.next++;
        r.owner = p.getUUID();
        r.name = p.getGameProfile().getName();
        r.item = what.toString();
        r.count = count;
        r.jewel = jewel;
        r.until = Quests.today() + DAYS;
        d.requests.add(r);
        d.setDirty();
        p.server.getPlayerList().broadcastSystemMessage(Component.literal("[Player Request] ").withStyle(ChatFormatting.GOLD)
                .append(line(r).withStyle(ChatFormatting.YELLOW)), false);
        return null;
    }

    /** Null when the items were taken and the Jewel paid, else why not. */
    public static String fill(ServerPlayer p, int id) {
        var d = Data.get(p.server);
        var r = d.find(id);
        if (r == null) return "There is no request " + id + ".";
        if (r.owner.equals(p.getUUID())) return "That's your own request. /request cancel " + id + " takes it down.";
        Item item = item(r.item);
        int have = carried(p, item);
        if (have < r.count) return "You carry " + have + " of the " + r.count + " " + itemName(r.item) + ".";
        // Off the board first, so nothing below can pay twice.
        d.requests.remove(r);
        d.parcels.add(new Parcel(r.owner, r.item, r.count));
        d.setDirty();
        int left = r.count;
        for (var s : p.getInventory().items) {
            if (left <= 0) break;
            if (!plain(s, item)) continue;
            int n = Math.min(left, s.getCount());
            s.shrink(n);
            left -= n;
        }
        Jewels.pay(p.server, p.getUUID(), r.jewel, "FairyCraft: player request filled");
        var owner = p.server.getPlayerList().getPlayer(r.owner);
        if (owner != null) {
            owner.sendSystemMessage(Component.literal(p.getGameProfile().getName() + " filled your request.").withStyle(ChatFormatting.GOLD));
            collect(owner);
        }
        return null;
    }

    /** Null when it came down and the Jewel went back, else why not. Staff can take down anyone's. */
    public static String cancel(ServerPlayer p, int id) {
        var d = Data.get(p.server);
        var r = d.find(id);
        if (r == null) return "There is no request " + id + ".";
        if (!r.owner.equals(p.getUUID()) && !p.hasPermissions(2)) return "That isn't your request.";
        refund(p.server, d, r);
        return null;
    }

    /** The number of the request posted last, or 0 (tests). */
    public static int newest(MinecraftServer server) {
        var all = Data.get(server).requests;
        return all.isEmpty() ? 0 : all.get(all.size() - 1).id;
    }

    private static void refund(MinecraftServer server, Data d, Request r) {
        if (!d.requests.remove(r)) return;
        d.setDirty();
        Jewels.pay(server, r.owner, r.jewel, "FairyCraft: player request returned");
    }

    /** Hands over what came in while the player was away. */
    public static void collect(ServerPlayer p) {
        if (!p.isAlive()) return;           // on the death screen nothing can be handed over: it waits until they are back
        var d = Data.get(p.server);
        for (var parcel : List.copyOf(d.parcels)) {
            if (!parcel.owner().equals(p.getUUID())) continue;
            d.parcels.remove(parcel);
            d.setDirty();
            Item item = item(parcel.item());
            int left = parcel.count(), max = new ItemStack(item).getMaxStackSize();
            while (left > 0) {
                int n = Math.min(left, max);
                Quests.give(p, new ItemStack(item, n));
                left -= n;
            }
            p.sendSystemMessage(Component.literal("Your request came in: " + parcel.count() + " " + itemName(parcel.item()) + ".")
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 1200 != 0) return;
        var d = Data.get(server);
        long today = Quests.today();
        for (var r : List.copyOf(d.requests)) if (r.until < today) refund(server, d, r);
    }

    private static net.minecraft.network.chat.MutableComponent line(Request r) {
        return Component.literal("#" + r.id + " " + r.name + " wants " + r.count + " " + itemName(r.item) + " for " + Jewels.amount(r.jewel) + " ")
                .append(Component.literal("[Hand in]").withStyle(s -> s.withColor(ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/request fill " + r.id))));
    }

    /** What other players ask for, as notes for the {@link GuildBoard}. */
    static void notes(ServerPlayer p, ListTag out) {
        for (var r : Data.get(p.server).requests) {
            if (r.owner.equals(p.getUUID())) continue;
            int have = carried(p, item(r.item));
            String what = r.count + " " + itemName(r.item);
            var n = new CompoundTag();
            n.putString("key", "player|" + r.id);
            n.putString("kind", "player");
            n.putString("title", "Wanted: " + itemName(r.item));
            n.putString("client", r.name);
            n.putString("text", r.name + " is asking for " + what + ". Hand them in here and the Jewel is yours at once.");
            n.putInt("state", have >= r.count ? GuildBoard.READY : GuildBoard.TAKEN);
            n.putString("reward", Jewels.amount(r.jewel));
            n.putInt("jewel", (int) Math.min(Integer.MAX_VALUE, r.jewel));
            var t = new CompoundTag();
            t.putString("text", "Bring " + what);
            t.putInt("have", Math.min(have, r.count));
            t.putInt("need", r.count);
            var tasks = new ListTag();
            tasks.add(t);
            n.put("tasks", tasks);
            out.add(n);
        }
    }

    private static int list(CommandSourceStack src) {
        var all = Data.get(src.getServer()).requests;
        src.sendSuccess(() -> Component.literal(all.isEmpty() ? "The Player Request Board is empty. /request post <item> <count> <jewel> puts one up."
                : "Player Request Board").withStyle(ChatFormatting.GOLD), false);
        for (var r : all) src.sendSuccess(() -> line(r), false);
        return all.size();
    }

    private static int answer(CommandSourceStack src, String no, String yes) {
        if (no != null) {
            src.sendFailure(Component.literal(no));
            return 0;
        }
        src.sendSuccess(() -> Component.literal(yes), false);
        return 1;
    }

    static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("request").executes(c -> list(c.getSource()))
                .then(Commands.literal("post").then(Commands.argument("item", ResourceLocationArgument.id())
                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(BuiltInRegistries.ITEM.keySet(), b))
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, MAX_COUNT))
                                .then(Commands.argument("jewel", LongArgumentType.longArg(1, MAX_JEWEL)).executes(c ->
                                        answer(c.getSource(), post(c.getSource().getPlayerOrException(), ResourceLocationArgument.getId(c, "item"),
                                                IntegerArgumentType.getInteger(c, "count"), LongArgumentType.getLong(c, "jewel")),
                                                "Your request is up for " + DAYS + " days. The Jewel is held until someone fills it."))))))
                .then(Commands.literal("fill").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c ->
                        answer(c.getSource(), fill(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id")),
                                "Handed in. The Jewel is yours."))))
                .then(Commands.literal("cancel").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(c ->
                        answer(c.getSource(), cancel(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "id")),
                                "The request is down and the Jewel went back.")))));
    }

    static final class Data extends SavedData {
        int next = 1;
        final List<Request> requests = new ArrayList<>();
        final List<Parcel> parcels = new ArrayList<>();
        static final Factory<Data> FACTORY = new Factory<>(Data::new, Data::load, null);

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_requests");
        }

        Request find(int id) {
            for (var r : requests) if (r.id == id) return r;
            return null;
        }

        static Data load(CompoundTag tag, HolderLookup.Provider lookup) {
            var d = new Data();
            d.next = Math.max(1, tag.getInt("next"));
            for (Tag e : tag.getList("requests", Tag.TAG_COMPOUND)) {
                var t = (CompoundTag) e;
                var r = new Request();
                r.id = t.getInt("id");
                r.owner = t.getUUID("owner");
                r.name = t.getString("name");
                r.item = t.getString("item");
                r.count = t.getInt("count");
                r.jewel = t.getLong("jewel");
                r.until = t.getLong("until");
                d.requests.add(r);
            }
            for (Tag e : tag.getList("parcels", Tag.TAG_COMPOUND)) {
                var t = (CompoundTag) e;
                d.parcels.add(new Parcel(t.getUUID("owner"), t.getString("item"), t.getInt("count")));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putInt("next", next);
            var list = new ListTag();
            for (var r : requests) {
                var t = new CompoundTag();
                t.putInt("id", r.id);
                t.putUUID("owner", r.owner);
                t.putString("name", r.name);
                t.putString("item", r.item);
                t.putInt("count", r.count);
                t.putLong("jewel", r.jewel);
                t.putLong("until", r.until);
                list.add(t);
            }
            tag.put("requests", list);
            var mail = new ListTag();
            for (var p : parcels) {
                var t = new CompoundTag();
                t.putUUID("owner", p.owner());
                t.putString("item", p.item());
                t.putInt("count", p.count());
                mail.add(t);
            }
            tag.put("parcels", mail);
            return tag;
        }
    }
}
