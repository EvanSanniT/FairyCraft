package com.arcaneguilds.gem;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.pet.Pets;
import com.arcaneguilds.quest.TownLife;
import com.arcaneguilds.staff.StaffSetups;
import com.mojang.logging.LogUtils;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.UUID;

/**
 * Gems: a balance that belongs to an account. They come from the web store through console commands and are spent in
 * {@code /shop}. They can't be traded or turned back into money.
 */
public final class Gems {
    private Gems() {}

    public static final String PAGE = "gem_shop";
    public static final int COLOUR = 0x7FD8F0;

    public static void init() {
        LifecycleEvent.SERVER_STARTED.register(s -> {
            StoreLink.load();
            festivalOver(s, false);      // the server went down in the middle of one
        });
        Homes.init();
        Wayfarer.init();
        GuildPerks.init();
    }

    static MutableComponent text(String key, Object... args) {
        return Component.translatable("gem.arcaneguilds." + key, args);
    }

    // ---------------------------------------------------------------- the balance

    public static long balance(MinecraftServer server, UUID who) {
        return GemData.get(server).of(who).gems;
    }

    /** Adds gems, once for each order; "" for a gift from staff. False if this order was paid out before. */
    public static boolean give(MinecraftServer server, UUID who, long gems, String order, String why) {
        var d = GemData.get(server);
        if (!order.isEmpty() && d.orders.putIfAbsent(order, new GemData.Order(who, gems, false)) != null) return false;
        change(server, who, gems, why);
        var p = server.getPlayerList().getPlayer(who);
        if (p != null) {
            p.sendSystemMessage(text("got", gems).withColor(COLOUR).append(" ").append(
                    com.arcaneguilds.core.launch.Welcome.button(text("open"), "/shop")));
            p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.2f);
        }
        return true;
    }

    /** Takes gems away, below zero if need be (they were spent, and the money went back). */
    static void take(MinecraftServer server, UUID who, long gems, String why) {
        change(server, who, -gems, why);
    }

    /** Undoes one order from the web store. Null if there is no such order or it was undone before. */
    static GemData.Order refund(MinecraftServer server, String order) {
        var d = GemData.get(server);
        var o = d.orders.get(order);
        if (o == null || o.refunded()) return null;
        d.orders.put(order, new GemData.Order(o.who(), o.gems(), true));
        change(server, o.who(), -o.gems(), "Refund of order " + order);
        return o;
    }

    private static void change(MinecraftServer server, UUID who, long by, String why) {
        var d = GemData.get(server);
        d.change(who, by, why);
        LogUtils.getLogger().info("Gems: {} {} for {} ({}), now {}", by > 0 ? "+" + by : by, "gems", who, why, d.of(who).gems);
        var p = server.getPlayerList().getPlayer(who);
        if (p != null) ModNetwork.sync(p);
    }

    /** For the balance on the screen. */
    public static void writeState(ServerPlayer p, CompoundTag out) {
        var me = GemData.get(p.server).of(p.getUUID());
        if (me.ever) out.putLong("gems", me.gems);
    }

    // ---------------------------------------------------------------- the shop

    public static void show(ServerPlayer p) {
        ModNetwork.sendEffect(p, page(p));
    }

    static CompoundTag page(ServerPlayer p) {
        var t = new CompoundTag();
        t.putString("phase", PAGE);
        t.putLong("gems", balance(p.server, p.getUUID()));
        t.putString("store", StoreLink.url());
        var list = new ListTag();
        for (var good : GemGood.values()) {
            if (good == GemGood.LACRIMA && !owned(p, good) && !GemData.get(p.server).sellsLacrima) continue;
            var g = new CompoundTag();
            g.putString("id", good.id());
            g.putInt("price", good.price);
            boolean owned = owned(p, good);
            g.putBoolean("owned", owned);
            var no = owned ? null : refusal(p, good);
            if (no != null) g.putString("no", Component.Serializer.toJson(no, p.registryAccess()));
            if (good == GemGood.LACRIMA) g.putBoolean("lost", owned && !Wayfarer.carries(p));
            if (good == GemGood.HOME) {
                g.putInt("have", GemData.get(p.server).of(p.getUUID()).homesBought);
                g.putInt("most", GemRules.EXTRA_HOMES);
            }
            list.add(g);
        }
        t.put("goods", list);
        return t;
    }

    private static boolean owned(ServerPlayer p, GemGood good) {
        if (good.pet != null) return Pets.owns(p.server, p.getUUID(), good.pet);
        var me = GemData.get(p.server).of(p.getUUID());
        var guild = GuildData.get(p.server).of(p.getUUID());
        return switch (good) {
            case HOME -> me.homesBought >= GemRules.EXTRA_HOMES;
            case LACRIMA -> me.lacrima;
            case WELCOME, MUSIC -> guild != null && guild.perks.contains(good.id());
            default -> false;
        };
    }

    /** Why this can't be bought now, apart from the price, or null. */
    private static Component refusal(ServerPlayer p, GemGood good) {
        if (StaffSetups.testing(p)) return text("no.testing");
        return switch (good) {
            case FESTIVAL -> {
                int wait = GemRules.festivalWait(GemData.get(p.server).festivalAt, System.currentTimeMillis());
                yield wait > 0 ? text("no.wait", wait) : TownLife.festivalTowns(p.server).isEmpty() ? text("no.towns") : null;
            }
            case LACRIMA -> GemData.get(p.server).sellsLacrima ? null : text("no.off");
            case WELCOME, MUSIC -> GuildData.get(p.server).of(p.getUUID()) == null ? text("no.guild") : null;
            default -> null;
        };
    }

    /** Buys one thing. {@code seen}: the balance the buyer was looking at, so a second click in a hurry buys nothing. */
    public static boolean buy(ServerPlayer p, GemGood good, long seen) {
        long have = balance(p.server, p.getUUID());
        if (seen != have) {
            show(p);
            return false;
        }
        var no = owned(p, good) ? text("no.owned") : refusal(p, good);
        if (no == null && have < good.price) no = text("no.gems", good.price - have);
        if (no == null && !deliver(p, good)) no = text("no.towns");
        if (no != null) {
            p.sendSystemMessage(no.copy().withStyle(net.minecraft.ChatFormatting.RED));
            show(p);
            return false;
        }
        change(p.server, p.getUUID(), -good.price, name(good));
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .6f, 1.5f);
        p.sendSystemMessage(text("bought", Component.translatable(good.key()), good.price).withColor(COLOUR));
        String how = switch (good) {
            case FESTIVAL -> "";
            case HOME, WELCOME, MUSIC, LACRIMA -> "how." + good.id();
            default -> "how.pet";
        };
        if (!how.isEmpty()) p.sendSystemMessage(text(how).withStyle(net.minecraft.ChatFormatting.GRAY));
        show(p);
        return true;
    }

    private static String name(GemGood good) {
        return good.pet != null ? good.pet.title : good.id().substring(0, 1).toUpperCase(java.util.Locale.ROOT) + good.id().substring(1);
    }

    /** Hands it over. The gems are taken right after, in the same tick. */
    private static boolean deliver(ServerPlayer p, GemGood good) {
        var d = GemData.get(p.server);
        if (good.pet != null) return Pets.give(p.server, p.getUUID(), good.pet);
        switch (good) {
            case FESTIVAL -> {
                if (!TownLife.buyFestival(p.server, p.getGameProfile().getName())) return false;
                d.festival = new GemData.Festival(p.getUUID(), good.price, d.festivalAt);
                d.festivalAt = System.currentTimeMillis();
                d.setDirty();
            }
            case HOME -> d.edit(p.getUUID()).homesBought++;
            case WELCOME, MUSIC -> {
                GuildData.get(p.server).of(p.getUUID()).perks.add(good.id());
                GuildData.get(p.server).setDirty();
            }
            case LACRIMA -> {
                d.edit(p.getUUID()).lacrima = true;
                Wayfarer.hand(p);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** A bought festival ended. If it didn't run to the end, whatever the reason, the gems and the turn come back. */
    public static void festivalOver(MinecraftServer server, boolean ran) {
        var d = GemData.get(server);
        var f = d.festival;
        if (f == null) return;
        d.festival = null;
        d.setDirty();
        if (ran) return;
        d.festivalAt = f.before();
        change(server, f.who(), f.gems(), "Festival cut short");
        var p = server.getPlayerList().getPlayer(f.who());
        if (p != null) p.sendSystemMessage(text("festival_back", f.gems()).withColor(COLOUR));
    }

    /** From the shop page: {@code open}, {@code buy|<good>|<balance seen>} or {@code lacrima}. */
    public static void act(ServerPlayer p, String wish) {
        var w = wish.split("\\|", -1);
        switch (w[0]) {
            case "open" -> show(p);
            case "lacrima" -> {
                if (Wayfarer.owner(p) && !Wayfarer.carries(p) && !StaffSetups.testing(p)) {
                    Wayfarer.hand(p);
                    show(p);
                }
            }
            case "buy" -> {
                var good = w.length == 3 ? GemGood.of(w[1]) : null;
                try {
                    if (good != null) buy(p, good, Long.parseLong(w[2]));
                } catch (NumberFormatException ignored) {}
            }
            default -> {}
        }
    }
}
