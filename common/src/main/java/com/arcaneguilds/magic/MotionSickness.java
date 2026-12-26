package com.arcaneguilds.magic;

import com.arcaneguilds.core.platform.PlayerStore;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.WeakHashMap;

public final class MotionSickness {
    private MotionSickness() {}
    private static final class Ride { long start, curedUntil; boolean riding, sickened; }
    private static final WeakHashMap<ServerPlayer, Ride> rides = new WeakHashMap<>();
    public static void cure(ServerPlayer p, int ticks) {
        var def = LostMagic.rules(PlayerStore.INSTANCE.magic(p).school);
        if (ticks <= 0 || def == null || !def.slayer()) return;
        var ride = rides.computeIfAbsent(p, k -> new Ride());
        ride.curedUntil = Math.max(ride.curedUntil, p.server.overworld().getGameTime() + ticks);
        if (ride.sickened) {
            p.removeEffect(MobEffects.CONFUSION);
            ride.sickened = false;
        }
    }
    public static void healingSpell(ServerPlayer p, String move) {
        cure(p, move.equals("arcaneguilds:troia") ? 600 : 300);
    }
    public static void drink(ServerPlayer p, ItemStack stack) {
        if (!stack.is(Items.POTION)) return;
        var contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return;
        for (var effect : contents.getAllEffects()) {
            if (effect.getEffect().equals(MobEffects.HEAL) || effect.getEffect().equals(MobEffects.REGENERATION)) {
                cure(p, 300);
                return;
            }
        }
    }
    static void tick(ServerPlayer p) {
        var vehicle = p.getVehicle();
        var ride = rides.get(p);
        long now = p.server.overworld().getGameTime();
        if (TravelModes.activeMode(p) != null || (p.isFallFlying() && Wings.active(p))
                || !(vehicle instanceof Boat || vehicle instanceof AbstractMinecart || vehicle instanceof AbstractHorse
                || vehicle instanceof com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle || vehicle instanceof com.arcaneguilds.quest.RailCar)) {
            if (ride != null) {
                ride.riding = false;
                if (ride.curedUntil <= now && !p.hasEffect(MobEffects.CONFUSION)) rides.remove(p);
            }
            return;
        }
        if (ride == null) { ride = new Ride(); rides.put(p, ride); }
        if (!ride.riding) { ride.start = now; ride.riding = true; }
        long elapsed = now - ride.start;
        if (now < ride.curedUntil || elapsed < 60) return;
        if (elapsed % 20 == 0 && (ride.sickened || !p.hasEffect(MobEffects.CONFUSION))) {
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false));
            ride.sickened = true;
        }
        if (elapsed >= 600 && elapsed % 60 == 0) p.hurt(p.damageSources().generic(), 1);
    }
}
