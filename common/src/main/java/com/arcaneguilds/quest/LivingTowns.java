package com.arcaneguilds.quest;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.law.Law;
import com.arcaneguilds.law.LawRules;
import com.arcaneguilds.world.DayCycle;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;
import java.util.UUID;

/** The local watch is civilian. Enforcement and penalties remain with Law and the Council's Rune Knights. */
public final class LivingTowns {
    private LivingTowns() {}

    static final String GUARD = "rune_knight";
    enum Shift { MARKET, ERRANDS, SUPPER, REST }

    static Shift shift(long dayTime) {
        if (DayCycle.night(dayTime)) return Shift.REST;
        int t = Math.floorMod(dayTime, DayCycle.CYCLE);
        if (t < 5500 || t >= DayCycle.NIGHT_END) return Shift.MARKET;
        return t < 10500 ? Shift.ERRANDS : Shift.SUPPER;
    }

    static int marketChance(long dayTime, String look, boolean festival) {
        if (festival) return 85;
        if (GUARD.equals(look)) return 25;
        return switch (shift(dayTime)) {
            case MARKET -> look.equals("town_merchant") || look.equals("town_baker") ? 95 : 75;
            case ERRANDS -> 25;
            case SUPPER -> 80;
            case REST -> 0;
        };
    }

    static String greeting(int reputation, int stars, boolean watch) {
        if (stars > 0) return watch ? "warning" : "wanted";
        return switch (LawRules.name(reputation)) {
            case ENEMY, VILLAIN, OUTLAW -> "wary";
            case HERO, LEGEND -> "hero";
            case RENOWNED, TRUSTED -> "trusted";
            default -> watch ? "watch" : "";
        };
    }

    static String line(String key) {
        return Component.translatable("town.arcaneguilds." + key).getString();
    }

    /** A brief offer held by this merchant. Never charge on a first click or after a price change. */
    record Quote(UUID buyer, int stock, int price, long until) {
        boolean valid(UUID player, int offer, int cost, long tick) {
            return buyer.equals(player) && offer == stock && price == cost && tick < until;
        }
    }

    static int stock(String town, long dayTime) {
        return Math.floorMod(town.hashCode() + Math.floorDiv(dayTime, DayCycle.CYCLE), 4);
    }

    static void market(Townsperson seller, ServerPlayer p) {
        long dayTime = p.level().getDayTime();
        long now = p.level().getGameTime();
        if (shift(dayTime) == Shift.REST) {
            seller.quote = null;
            seller.say(line("closed"), 70);
            return;
        }
        int stock = stock(seller.town, dayTime);
        var parcel = switch (stock) {
            case 0 -> new ItemStack(Items.PUMPKIN_PIE, 2);
            case 1 -> new ItemStack(Items.COOKED_SALMON, 3);
            case 2 -> new ItemStack(Items.BAKED_POTATO, 4);
            default -> new ItemStack(Items.COOKIE, 8);
        };
        var file = Law.file(p);
        int price = file.stars() == 0 && file.reputation >= LawRules.Name.TRUSTED.from ? 900 : 1000;
        if (!p.isShiftKeyDown() || seller.quote == null || !seller.quote.valid(p.getUUID(), stock, price, now)) {
            seller.quote = new Quote(p.getUUID(), stock, price, now + 200);
            seller.say(line("offer"), 70);
            p.sendSystemMessage(Component.translatable("town.arcaneguilds.price", parcel.getCount(),
                    parcel.getHoverName(), Jewels.amount(price)));
            return;
        }
        seller.quote = null;
        if (!p.isAlive() || p.isSpectator() || p.isCreative() || com.arcaneguilds.staff.StaffSetups.testing(p)
                || com.arcaneguilds.magic.PracticeArena.active(p) || com.arcaneguilds.land.Duels.inDuel(p)) return;
        if (!Jewels.charge(p, price, "Brightmarch market")) {
            seller.say(line("short"), 70);
            return;
        }
        Quests.give(p, parcel);
        seller.say(line("thanks"), 70);
    }

    public static void init() {
        TickEvent.SERVER_POST.register(server -> {
            if (server.getTickCount() % 40 != 0) return;
            var level = server.overworld();
            for (var id : TownLife.towns()) {
                if (id.equals(TownAttack.town())) continue;
                for (var guard : TownLife.peopleOf(id)) {
                    if (!GUARD.equals(guard.look()) || guard.level() != level || !guard.says().isEmpty()) continue;
                    ServerPlayer closest = null;
                    double range = 16 * 16;
                    for (var p : level.players()) {
                        double d = guard.distanceToSqr(p);
                        if (d >= range || p.isSpectator() || p.isCreative() || !p.isAlive()
                                || Law.stars(p) == 0 || !guard.hasLineOfSight(p)) continue;
                        closest = p;
                        range = d;
                    }
                    if (closest == null) continue;
                    guard.getLookControl().setLookAt(closest, 45, 30);
                    if (range > 16) guard.getNavigation().moveTo(closest, 1.1);
                    if (guard.tickCount >= guard.nextWarning) {
                        guard.say(line("warning"), 65);
                        guard.nextWarning = guard.tickCount + 400;
                    }
                }
            }
        });
    }

    /** A short regional front, synchronized by the game clock. It never changes vanilla rain or combat. */
    public enum Front {
        CLEAR("Clear"), SNOW("Snow flurry"), ASH("Cinder wind"), DUST("Dust gust"),
        RAIN("Sunshower"), PETALS("Petal drift"), MIST("Luminous mist");

        final String title;
        Front(String title) { this.title = title; }

        public String key() { return "town.arcaneguilds.weather." + name().toLowerCase(Locale.ROOT); }
    }

    public static Front weather(String biome, long gameTime) {
        if (biome == null || biome.isEmpty()) return Front.CLEAR;
        String path = biome.substring(biome.indexOf(':') + 1);
        // Each region has its own phase and duration. Dry intervals leave foreground spells readable.
        int phase = Math.floorMod(gameTime + path.hashCode(), 6000);
        if (phase >= 1800 + Math.floorMod(path.hashCode(), 1200)) return Front.CLEAR;
        return switch (path) {
            case "hakobe_snowfields" -> Front.SNOW;
            case "ashen_wastes" -> Front.ASH;
            case "desierto", "clover_canyonlands" -> Front.DUST;
            case "tenrou_jungle", "worth_woodsea", "oshibana_woods" -> Front.RAIN;
            case "crocus_fields", "clover_hills", "east_forest" -> Front.PETALS;
            case "moonlit_glade", "lacrima_vale" -> Front.MIST;
            default -> Front.CLEAR;
        };
    }

    public static String forecast(String biome, long gameTime) {
        return weather(biome, gameTime).title;
    }
}
