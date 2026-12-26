package com.arcaneguilds.land;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Pure rules for protected land: staff zones (safe and PvP), guild claims and who may hurt whom.
 *
 * <p>Guild claim allowances follow the server owners' "Fiore guild land decision plan": 4 chunks for a solo guild,
 * 9 for two, 16 for three to five, then 2 more per member up to the 15-member cap (36). One connected estate per
 * guild; new chunks share an edge. Prices in Jewels are Claude's, scaled to Jewel Economy's defaults (a new
 * player's 5,000 J purse buys a solo guild's first four chunks).
 */
public final class LandRules {
    private LandRules() {}

    // ---- zones ----

    public enum ZoneType {
        /** Nobody is hurt or dies, no blocks change, no hostile mobs spawn. Using chests, furnaces and doors is fine. */
        SAFE,
        /** Players may always fight here, whatever the PvP setting outside zones. No hostile mobs spawn. */
        PVP;

        public static ZoneType parse(String s) {
            return switch (s.toLowerCase(Locale.ROOT)) {
                case "safe" -> SAFE;
                case "pvp" -> PVP;
                default -> null;
            };
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public String label() {
            return this == SAFE ? "safe zone" : "PvP zone";
        }
    }

    /** An axis-aligned box of blocks in one dimension, both corners included. */
    public record Box(String dim, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public static Box of(String dim, int x1, int y1, int z1, int x2, int y2, int z2) {
            return new Box(dim, Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2),
                    Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
        }

        public boolean contains(String d, int x, int y, int z) {
            return dim.equals(d) && x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
        }

        /** True if any column of this box lies in chunk (cx, cz) of dimension d, grown by {@code pad} chunks. */
        public boolean touchesChunk(String d, int cx, int cz, int pad) {
            if (!dim.equals(d)) return false;
            int x0 = (cx - pad) << 4, x1 = ((cx + pad) << 4) + 15, z0 = (cz - pad) << 4, z1 = ((cz + pad) << 4) + 15;
            return maxX >= x0 && minX <= x1 && maxZ >= z0 && minZ <= z1;
        }

        public long volume() {
            return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        }
    }

    public record Zone(String name, ZoneType type, Box box) {}

    /** Names are one word: letters, digits, - and _, up to 32 characters. */
    public static boolean validName(String name) {
        return name != null && name.matches("[A-Za-z0-9_-]{1,32}");
    }

    /**
     * The zone that rules a spot: safe beats PvP where they overlap, then the smaller box (a PvP arena inside a
     * big safe town is safe; a safe stand inside a big PvP field is safe). Null outside every zone.
     */
    public static Zone zoneAt(Collection<Zone> zones, String dim, int x, int y, int z) {
        Zone best = null;
        for (Zone zn : zones) {
            if (!zn.box().contains(dim, x, y, z)) continue;
            if (best == null || rank(zn) < rank(best)) best = zn;
        }
        return best;
    }

    private static double rank(Zone z) {
        return (z.type() == ZoneType.SAFE ? 0 : 1e30) + z.box().volume();
    }

    /** What to call a spot in the "Entering ..." message: a zone, a guild's land or the wilderness. */
    public static String areaLabel(String zoneName, ZoneType zoneType, String guild, boolean abandoned) {
        if (zoneName != null) return zoneName + " (" + zoneType.label() + ")";
        if (guild != null) return abandoned ? guild + " (abandoned guild land)" : guild + " territory";
        return "the wilderness";
    }

    // ---- who may hurt whom ----

    /**
     * Whether one player may hurt another. Duels decide first (duelists only hurt each other); then safe zones
     * stop all fighting; PvP zones allow it; outside zones the server's setting decides. Guild and party mates
     * never hurt each other outside a duel.
     *
     * @param duel           1 if the two are fighting each other in a duel, -1 if either is in a duel with someone
     *                       else, 0 if neither is duelling
     * @param attackerZone   the zone the attacker stands in, or null
     * @param victimZone     the zone the victim stands in, or null
     * @param pvpOutsideZones the server's PvP setting for land outside zones
     * @param mates          same guild or same party
     */
    public static boolean pvp(int duel, ZoneType attackerZone, ZoneType victimZone, boolean pvpOutsideZones, boolean mates) {
        if (duel > 0) return true;
        if (duel < 0) return false;
        if (mates) return false;
        if (attackerZone == ZoneType.SAFE || victimZone == ZoneType.SAFE) return false;
        if (victimZone == ZoneType.PVP) return true;
        return pvpOutsideZones;
    }

    // ---- guild claims ----

    /** Guild membership cap from the land plan. */
    public static final int MAX_MEMBERS = 15;
    /** Chunks a guild's estate keeps clear of another guild's land, edge or corner. */
    public static final int DEFAULT_BUFFER = 1;
    /** Seconds a claim preview waits for {@code /guild claim confirm}. */
    public static final int CONFIRM_SECONDS = 30;
    /** Price of each of the first four chunks, in Jewels. */
    public static final long BASE_PRICE = 1000;
    /** Added to the price for every chunk past the fourth. */
    public static final long STEP_PRICE = 250;
    /** Share of a chunk's price paid back when it is given up. */
    public static final int REFUND_PERCENT = 50;
    /** Days without any member online before staff are shown a guild for review (the plan's 90-day rule). */
    public static final int INACTIVE_DAYS = 90;

    /** The shared chunk allowance for a guild of this many members (leader included). */
    public static int allowance(int members) {
        if (members <= 0) return 0;
        if (members == 1) return 4;
        if (members == 2) return 9;
        if (members <= 5) return 16;
        return 16 + 2 * (Math.min(members, MAX_MEMBERS) - 5);
    }

    /** The price of a guild's n-th chunk (n from 1): 1,000 J for the first four, then 250 J more for each one after. */
    public static long price(int n) {
        return BASE_PRICE + STEP_PRICE * Math.max(0, n - 4);
    }

    /** What a guild has paid for its first {@code count} chunks. */
    public static long totalPrice(int count) {
        long t = 0;
        for (int n = 1; n <= count; n++) t += price(n);
        return t;
    }

    /** What giving up a chunk pays back when the guild holds {@code count} (the last chunk bought is refunded). */
    public static long refund(int count) {
        return count <= 0 ? 0 : price(count) * REFUND_PERCENT / 100;
    }

    public static long key(int cx, int cz) {
        return ((long) cx & 0xFFFFFFFFL) | (((long) cz & 0xFFFFFFFFL) << 32);
    }

    public static int cx(long key) {
        return (int) key;
    }

    public static int cz(long key) {
        return (int) (key >>> 32);
    }

    /** True if (cx, cz) shares an edge with one of {@code own}. */
    public static boolean touches(Set<Long> own, int cx, int cz) {
        return own.contains(key(cx + 1, cz)) || own.contains(key(cx - 1, cz))
                || own.contains(key(cx, cz + 1)) || own.contains(key(cx, cz - 1));
    }

    /** True if the estate stays in one piece after giving up {@code gone}. */
    public static boolean staysConnected(Set<Long> own, long gone) {
        Set<Long> rest = new HashSet<>(own);
        rest.remove(gone);
        if (rest.size() <= 1) return true;
        Set<Long> seen = new HashSet<>();
        ArrayDeque<Long> todo = new ArrayDeque<>();
        Long first = rest.iterator().next();
        todo.add(first);
        seen.add(first);
        while (!todo.isEmpty()) {
            long k = todo.poll();
            int x = cx(k), z = cz(k);
            for (long n : new long[] {key(x + 1, z), key(x - 1, z), key(x, z + 1), key(x, z - 1)})
                if (rest.contains(n) && seen.add(n)) todo.add(n);
        }
        return seen.size() == rest.size();
    }

    /** Facts about a chunk someone wants to claim, gathered by the server. */
    public record ClaimCheck(
            boolean inGuild,
            boolean leader,
            boolean overworld,
            String owner,              // guild already holding the chunk, or null
            boolean ownedByUs,
            boolean protectedLand,     // a zone, spawn protection or a protected build
            boolean nearOtherGuild,    // another guild's land within the buffer
            boolean mostlyWater,
            boolean outsideWild,       // outside the staff's claim range
            int held,                  // chunks the guild holds
            int members,
            int bonus,                 // chunks more for the guild's reputation
            boolean touchesEstate,
            long price,
            long balance) {
        public ClaimCheck(boolean inGuild, boolean leader, boolean overworld, String owner, boolean ownedByUs, boolean protectedLand, boolean nearOtherGuild,
                          boolean mostlyWater, boolean outsideWild, int held, int members, boolean touchesEstate, long price, long balance) {
            this(inGuild, leader, overworld, owner, ownedByUs, protectedLand, nearOtherGuild, mostlyWater, outsideWild, held, members, 0, touchesEstate, price, balance);
        }

        /** How many chunks the guild may hold. */
        public int allowance() {
            return members <= 0 ? 0 : LandRules.allowance(members) + bonus;
        }
    }

    /** Why a claim can't go ahead, or null if it can. */
    public static String claimRefusal(ClaimCheck c) {
        if (!c.inGuild()) return "You're not in a guild.";
        if (!c.leader()) return "Only your guild's leader can claim land.";
        if (!c.overworld()) return "Guild land can only be claimed in the Overworld.";
        if (c.ownedByUs()) return "Your guild already holds this chunk.";
        if (c.owner() != null) return "This chunk belongs to " + c.owner() + ".";
        if (c.protectedLand()) return "This land is protected and can't be claimed.";
        if (c.outsideWild()) return "Guild land can't be claimed this far out (or this close to spawn). Ask staff where the claim range is.";
        if (c.nearOtherGuild()) return "Too close to another guild's land. Leave a chunk between estates.";
        if (c.mostlyWater()) return "This chunk is mostly water. Settle on land.";
        if (c.members() <= 0) return "An empty guild can't claim land.";
        if (c.held() >= c.allowance())
            return "Your guild holds " + c.held() + " of its " + c.allowance() + " chunks. "
                    + (c.members() < MAX_MEMBERS ? "Recruit to earn more, or raise your guild's reputation." : "Raise your guild's reputation to earn more.");
        if (c.held() > 0 && !c.touchesEstate()) return "New land must share an edge with your guild's estate.";
        if (c.balance() < c.price()) return "This chunk costs " + jewels(c.price()) + "; you have " + jewels(c.balance()) + ".";
        return null;
    }

    /** Why a chunk can't be given up, or null. */
    public static String unclaimRefusal(boolean inGuild, boolean leader, boolean ownedByUs, boolean staysConnected) {
        if (!inGuild) return "You're not in a guild.";
        if (!leader) return "Only your guild's leader can give up land.";
        if (!ownedByUs) return "Your guild doesn't hold this chunk.";
        if (!staysConnected) return "Giving this chunk up would split your estate in two. Give up an edge chunk first.";
        return null;
    }

    /** True if the spot is within the staff's claim range: Chebyshev distance from spawn, 0 meaning no limit. */
    public static boolean inWild(int x, int z, int spawnX, int spawnZ, int min, int max) {
        int d = Math.max(Math.abs(x - spawnX), Math.abs(z - spawnZ));
        return d >= min && (max <= 0 || d <= max);
    }

    /** The allowance table from the land plan, for {@code /guild claims}. */
    public static List<String> allowanceTable() {
        List<String> out = new ArrayList<>();
        out.add("1 member: 4 chunks; 2: 9; 3 to 5: 16; then 2 more per member, up to 36 at " + MAX_MEMBERS + ". Each rank of guild reputation adds 4.");
        out.add("Price: " + jewels(BASE_PRICE) + " a chunk for the first four, then " + jewels(STEP_PRICE)
                + " more for each one after. Giving one up pays back " + REFUND_PERCENT + "%.");
        return out;
    }

    public static String jewels(long n) {
        return String.format(Locale.ROOT, "%,d J", n);
    }

    // ---- parties ----

    /** Party size, the same as a Tartaros Cube run. */
    public static final int MAX_PARTY = 6;
    public static final int PARTY_INVITE_SECONDS = 60;

    public static String partyInviteRefusal(boolean inParty, boolean leader, int size, boolean targetInParty, boolean self) {
        if (self) return "You can't invite yourself.";
        if (inParty && !leader) return "Only the party leader can invite.";
        if (targetInParty) return "That player is already in a party.";
        if (size >= MAX_PARTY) return "Your party is full (" + MAX_PARTY + ").";
        return null;
    }
}
