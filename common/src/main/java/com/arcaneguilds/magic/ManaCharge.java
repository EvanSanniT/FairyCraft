package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Step 4.2 (Evan, Dec 18: "add a button to charge mana"): hold the charge key (J) to stand still and draw Mana in
 * {@link #MULTIPLIER} times faster, even right after a cast. Moving, casting or getting hurt stops it.
 * <p>Claude's numbers: 4x the normal regen, stops when you move more than half a block from where you started.
 */
public final class ManaCharge {
    private ManaCharge() {}

    public static final float MULTIPLIER = 4f;
    static final double MAX_DRIFT_SQ = 0.5 * 0.5;

    private record Charge(Vec3 at, float health) {}

    private static final Map<UUID, Charge> CHARGING = new HashMap<>();

    public static boolean charging(ServerPlayer p) {
        return p != null && CHARGING.containsKey(p.getUUID());
    }

    /** Starts charging when the mage has a magic and is on the ground; returns whether it started. */
    public static boolean start(ServerPlayer p) {
        MagicData d = Casting.state(p);
        if (!d.hasChosen() || !p.onGround() || Casting.hasForm(p)) return false;
        if (d.mana() >= d.maxMana()) {
            Casting.hintPublic(p, "Your Mana is already full.");
            return false;
        }
        CHARGING.put(p.getUUID(), new Charge(p.position(), p.getHealth()));
        ModNetwork.sync(p);
        show(p, true);
        return true;
    }

    public static void stop(ServerPlayer p) {
        if (p != null && CHARGING.remove(p.getUUID()) != null) {
            ModNetwork.sync(p);
            show(p, false);
        }
    }

    /**
     * Every server tick (from {@link Casting#tick}): ends the charge if the mage moved, was hurt or is full; once a
     * second it adds {@link #MULTIPLIER} times the normal regen, ignoring the after-cast regen delay.
     */
    public static void tick(ServerPlayer p) {
        Charge c = CHARGING.get(p.getUUID());
        if (c == null) return;
        MagicData d = Casting.state(p);
        if (!d.hasChosen() || p.position().distanceToSqr(c.at()) > MAX_DRIFT_SQ || p.getHealth() < c.health()
                || d.mana() >= d.maxMana() || p.isDeadOrDying()) {
            stop(p);
            return;
        }
        long time = p.server.overworld().getGameTime();
        if (time % 40 == 0) show(p, true); // refresh for players who came into view since it started
        if (time % 20 != 0) return;
        d.regen(com.arcaneguilds.core.event.CommonEvents.baseRegen(p) * MULTIPLIER
                * com.arcaneguilds.magic.progress.Stats.regenMultiplier(d) * Casting.manaRegenMultiplier(p));
        ModNetwork.syncMana(p);
    }

    public static void clear(ServerPlayer p) {
        if (p != null && CHARGING.remove(p.getUUID()) != null) show(p, false);
    }

    /** Tells everyone in sight (and the mage) to show or drop the charging motes ({@code ManaChargeFx}). */
    private static void show(ServerPlayer p, boolean on) {
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("phase", "mana_charge");
        tag.putInt("owner", p.getId());
        tag.putBoolean("on", on);
        for (var viewer : p.serverLevel().players())
            if (viewer.distanceToSqr(p) <= 64 * 64) ModNetwork.sendEffect(viewer, tag);
    }
}
