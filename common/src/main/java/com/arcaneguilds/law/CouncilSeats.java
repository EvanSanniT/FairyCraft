package com.arcaneguilds.law;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.quest.QuestPlaces;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The nine seats at the head of the Magic Council (Evan, Dec 26 2026): the high one is the Chairman's, the other eight are
 * for Councillors, as in the show. They belong to the nine Council Members with the most Trust, so whoever serves the Council
 * better takes a seat from whoever sits in it. Over every seat in the hall stands a hologram of its owner ({@link SeatHologram}).
 */
public final class CouncilSeats {
    private CouncilSeats() {}

    public static final int SEATS = 9;
    /** The spots of the seats in the hall; the Chairman's is number 0. */
    public static final String PLACE = "council_seat_";
    public static final String CHAIRMAN = "Chairman", COUNCILLOR = "Councillor";

    public record Holder(UUID id, String name, int trust) {}

    private static List<Holder> known;

    /** Who sits where, the Chairman first. Fewer than nine while there are not enough Council Members. */
    public static List<Holder> holders(MinecraftServer server) {
        return seated(LawData.get(server).all().stream().filter(f -> f.trust >= CouncilRules.Rank.MEMBER.trust).map(f -> new Holder(f.id, f.name, f.trust)).toList());
    }

    /** The nine most trusted; with the same Trust, the order stays the same from one look to the next. */
    static List<Holder> seated(List<Holder> members) {
        return members.stream().filter(h -> h.trust >= CouncilRules.Rank.MEMBER.trust)
                .sorted(Comparator.comparingInt((Holder h) -> -h.trust).thenComparing(Holder::id)).limit(SEATS).toList();
    }

    /** Which seat somebody has, or -1. */
    public static int of(ServerPlayer p) {
        var all = known == null ? holders(p.server) : known;
        for (int i = 0; i < all.size(); i++) if (all.get(i).id.equals(p.getUUID())) return i;
        return -1;
    }

    public static String title(int seat) {
        return seat == 0 ? CHAIRMAN : COUNCILLOR;
    }

    /** What stands before an officer's name: their rank's number, and past the last one the seats. */
    public static int sign(ServerPlayer p) {
        var rank = Council.rank(p);
        int seat = rank == null ? -1 : of(p);
        return rank == null ? -1 : seat < 0 ? rank.ordinal() : seat == 0 ? CouncilRules.Rank.values().length + 1 : CouncilRules.Rank.values().length;
    }

    /** "Chairman", "Captain", ... for what {@link #sign} says. */
    static String word(int sign) {
        int ranks = CouncilRules.Rank.values().length;
        return sign > ranks ? CHAIRMAN : sign == ranks ? COUNCILLOR : CouncilRules.Rank.values()[sign].title.substring("Council ".length());
    }

    /** Every five seconds: tells everybody when a seat changes hands and puts the holograms where they belong. */
    static void tick(MinecraftServer server) {
        var now = holders(server);
        var before = known;
        known = now;
        if (before != null) for (int i = 0; i < now.size(); i++) {
            var h = now.get(i);
            int was = -1;
            for (int k = 0; k < before.size(); k++) if (before.get(k).id.equals(h.id)) was = k;
            if (was == i || was > 0 && i > 0) continue;
            server.getPlayerList().broadcastSystemMessage(Council.blue("[Magic Council] " + h.name + (i == 0 ? " is the new Chairman of the Magic Council!" : " takes a seat on the Magic Council!")), false);
        }
        if (before != null && !before.equals(now)) for (var p : server.getPlayerList().getPlayers()) if (Council.member(p)) Law.changed(p);
        for (int i = 0; i < SEATS; i++) {
            var spot = QuestPlaces.of(server).get(PLACE + i);
            var level = spot == null ? null : server.getLevel(spot.dimension());
            if (level == null || !level.isPositionEntityTicking(spot.pos())) continue;
            int seat = i;
            var there = level.getEntitiesOfClass(SeatHologram.class, new AABB(spot.pos()).inflate(.6), e -> e.seat() == seat);
            SeatHologram h;
            if (there.isEmpty()) {
                h = ModRegistry.SEAT_HOLOGRAM.get().create(level);
                if (h == null) continue;
                h.moveTo(spot.pos().getX() + .5, spot.pos().getY() - .5, spot.pos().getZ() + .5, 180, 0);
                h.show(seat, i < now.size() ? now.get(i) : null);
                level.addFreshEntity(h);
            } else there.getFirst().show(seat, i < now.size() ? now.get(i) : null);
        }
    }

    static void forget() {
        known = null;
    }

    /** What the hologram over a seat tells whoever touches it. */
    static Component about(ServerPlayer p, int seat) {
        var all = holders(p.server);
        var h = seat < all.size() ? all.get(seat) : null;
        String name = seat == 0 ? "The Chairman's seat" : "A Councillor's seat";
        if (h != null && h.id.equals(p.getUUID())) return Council.blue(name + " is yours. Keep earning Trust to hold it: " + h.trust + " now.");
        int mine = Law.file(p).trust, floor = CouncilRules.Rank.MEMBER.trust, need = all.size() < SEATS ? floor : Math.max(floor, all.getLast().trust + 1);
        return Council.blue(name + (h == null ? " is free. " : " belongs to " + h.name + ", who has " + h.trust + " Trust. ")
                + "The nine Council Members with the most Trust sit here, and the first of them is the Chairman. "
                + (mine < 0 ? "Join the Council first: " : "You have " + mine + " Trust" + (of(p) >= 0 ? "." : ", and a seat takes " + need + ".")))
                .append(mine < 0 ? Council.click("/council join") : Component.empty());
    }

    static @Nullable String standing(ServerPlayer p) {
        int seat = of(p);
        return seat < 0 ? null : title(seat) + " of the Magic Council";
    }
}
