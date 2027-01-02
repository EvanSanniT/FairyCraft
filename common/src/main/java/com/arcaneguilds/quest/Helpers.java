package com.arcaneguilds.quest;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who helped in a fight that is everybody's: a world event, a town under attack or a lord of the wild (Evan, Jan 2 2027:
 * healers and protectors get paid too). Damage counts as before. Care counts next to it, in whole health bars: health a
 * mage gave back to others, and blows they stopped with a shield or a wall. Full care earns the full pay, and it
 * never makes anybody else's share smaller.
 */
public final class Helpers {
    /** This many health bars given back or kept safe are worth as much as a fair part of the damage. */
    static final double FULL_CARE = 1.5;
    /** What a shot stopped by a wall and a friend strengthened by a spell count for, in health bars. */
    static final double WALL = .1, BOOST = .1;

    final Map<UUID, Float> damage = new LinkedHashMap<>(), care = new LinkedHashMap<>();

    void hurt(UUID by, float amount) {
        if (amount > 0) damage.merge(by, amount, Float::sum);
    }

    void cared(UUID by, double bars) {
        if (bars > 0) care.merge(by, (float) bars, Float::sum);
    }

    boolean isEmpty() {
        return damage.isEmpty() && care.isEmpty();
    }

    int size() {
        var all = new java.util.HashSet<>(damage.keySet());
        all.addAll(care.keySet());
        return all.size();
    }

    /** One who helped and is still here, and how much of the full pay they have earned (0 to 1). */
    record Paid(ServerPlayer player, double share) {}

    /** What {@link #paid} keeps for those who have left, for a full share. */
    record Kept(String what, double jewel, double xp) {}

    /** Everybody who is online and helped, the one who did the most first. Who left gets theirs when they are back. */
    List<Paid> paid(MinecraftServer server, Kept kept) {
        float total = 0;
        int fighters = 0;
        for (var e : damage.entrySet()) if (e.getValue() > 0) {
            total += e.getValue();
            fighters++;
        }
        var ids = new java.util.LinkedHashSet<>(damage.keySet());
        ids.addAll(care.keySet());
        record Scored(Paid paid, double points) {}
        var out = new ArrayList<Scored>();
        for (var id : ids) {
            var p = server.getPlayerList().getPlayer(id);
            double points = points(damage.getOrDefault(id, 0f), total, fighters, care.getOrDefault(id, 0f));
            if (p == null && points > 0) WhileAway.keep(server, id, new WhileAway.Due(kept.what, (int) Math.round(kept.jewel * share(points)), Math.round(kept.xp * share(points)), false, 0));
            if (p != null && points > 0) out.add(new Scored(new Paid(p, share(points)), points));
        }
        out.sort(java.util.Comparator.comparingDouble((Scored s) -> -s.points));
        return out.stream().map(Scored::paid).toList();
    }

    /** 1 is a fair part of the work: of the damage, of the care, or some of both. */
    static double points(double mine, double total, int fighters, double care) {
        double fought = mine <= 0 || total <= 0 ? 0 : mine / (total / Math.max(1, fighters));
        return fought + Math.max(0, care) / FULL_CARE;
    }

    /** Half the pay for helping at all, the other half by how much. */
    static double share(double points) {
        return points <= 0 ? 0 : .5 + .5 * Math.min(1, points);
    }

    // ---- what the magic tells us ----

    /** A spell gave health back; {@code restored} is what the patient really got. */
    public static void healed(ServerPlayer by, LivingEntity patient, float restored) {
        if (restored > 0 && patient instanceof ServerPlayer p && p != by && !p.isCreative() && !p.isSpectator()) care(by, p, restored / p.getMaxHealth());
    }

    /** Heals, and counts it for whoever did it. */
    public static void heal(ServerPlayer by, LivingEntity patient, float amount) {
        float before = patient.getHealth();
        patient.heal(amount);
        healed(by, patient, patient.getHealth() - before);
    }

    /** A spell made a friend stronger. */
    public static void boosted(ServerPlayer by, ServerPlayer friend) {
        if (friend != by && !friend.isCreative()) care(by, friend, BOOST);
    }

    /** A shield or an armour spell stopped {@code amount} of a blow from one of the foes everybody fights. */
    public static void shielded(ServerPlayer by, Entity foe, float amount) {
        var h = amount > 0 && foe != null ? against(foe) : null;
        if (h != null) h.cared(by.getUUID(), Math.min(1, amount / by.getMaxHealth()) * .5);
    }

    /** A wall stopped a shot from one of them. */
    public static void walled(ServerPlayer by, Entity foe) {
        var h = foe == null ? null : against(foe);
        if (h != null) h.cared(by.getUUID(), WALL);
    }

    private static Helpers against(Entity foe) {
        var h = WorldEvents.helpersAgainst(foe);
        if (h == null) h = TownAttack.helpersAgainst(foe);
        return h == null ? WildLords.helpersAgainst(foe) : h;
    }

    private static void care(ServerPlayer by, ServerPlayer friend, double bars) {
        if (by.isSpectator() || by.isCreative()) return;
        for (var h : new Helpers[]{WorldEvents.helpersAt(friend), TownAttack.helpersAt(friend), WildLords.helpersAt(friend)})
            if (h != null) {
                h.cared(by.getUUID(), bars);
                return;
            }
    }
}
