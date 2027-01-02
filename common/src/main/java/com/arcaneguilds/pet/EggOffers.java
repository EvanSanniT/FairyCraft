package com.arcaneguilds.pet;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.staff.StaffSetups;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** One outstanding choice per player. Ignoring it never queues more eggs or sends reminders. */
final class EggOffers {
    private EggOffers() {}

    private static final String MODE = "egg_mode", PENDING = "egg_offer", NEXT = "egg_next";

    static String mode(ServerPlayer p) {
        return switch (PlayerStore.INSTANCE.extra(p).getString(MODE)) {
            case "off" -> "off";
            case "auto" -> "auto";
            default -> "ask";
        };
    }

    static boolean paused(ServerPlayer p) { return mode(p).equals("off"); }

    static void write(ServerPlayer p, CompoundTag tag) {
        tag.putString(MODE, mode(p));
        tag.putBoolean(PENDING, PlayerStore.INSTANCE.extra(p).getBoolean(PENDING));
    }

    private static boolean missingPet(ServerPlayer p) {
        var owned = PetData.get(p.server).of(p.getUUID()).owned;
        for (var kind : PetKind.values()) if (kind.hatches() && !owned.contains(kind.id())) return true;
        return false;
    }

    /** A stored egg blocks another offer, but only a loose egg warms or hatches. */
    private static boolean hasEgg(ServerPlayer p) {
        return !MysteryEggs.carried(p).isEmpty() || com.arcaneguilds.magic.gear.BackpackItem.stored(p,
                com.arcaneguilds.core.registry.ModRegistry.MYSTERY_EGG.get()) > 0;
    }

    static boolean eligible(ServerPlayer p) {
        var saved = PlayerStore.INSTANCE.extra(p);
        return !paused(p) && !saved.getBoolean(PENDING) && p.server.overworld().getGameTime() >= saved.getLong(NEXT)
                && !hasEgg(p) && missingPet(p);
    }

    static void offer(ServerPlayer p) {
        var saved = PlayerStore.INSTANCE.extra(p);
        saved.putLong(NEXT, p.server.overworld().getGameTime() + EggRules.FIND_INTERVAL);
        saved.putBoolean(PENDING, true);
        if (!mode(p).equals("auto") || !claim(p)) show(p);
        ModNetwork.sync(p);
    }

    private static boolean claim(ServerPlayer p) {
        var saved = PlayerStore.INSTANCE.extra(p);
        if (!saved.getBoolean(PENDING) || paused(p) || StaffSetups.testing(p) || !p.isAlive() || p.isSpectator()) return false;
        if (!missingPet(p)) {
            saved.remove(PENDING);
            return false;
        }
        if (hasEgg(p) || p.getInventory().getFreeSlot() < 0) {
            p.sendSystemMessage(Component.translatable("pet.arcaneguilds.eggs.space"));
            return false;
        }
        saved.remove(PENDING);
        saved.putLong(NEXT, p.server.overworld().getGameTime() + EggRules.FIND_INTERVAL);
        MysteryEggs.give(p);
        p.sendSystemMessage(Component.translatable("item.arcaneguilds.mystery_egg.found"));
        p.playNotifySound(SoundEvents.CHICKEN_EGG, SoundSource.PLAYERS, 1, .7f);
        return true;
    }

    static void show(ServerPlayer p) {
        boolean pending = PlayerStore.INSTANCE.extra(p).getBoolean(PENDING);
        var line = Component.translatable("pet.arcaneguilds.eggs." + (pending ? "offer" : mode(p)));
        for (String option : pending ? new String[]{"take", "skip", "off"} : new String[]{"ask", "auto", "off"})
            line.append(" ").append(Welcome.button(Component.translatable("pet.arcaneguilds.eggs.button." + option), "/pet eggs " + option));
        p.sendSystemMessage(line);
    }

    static int act(ServerPlayer p, String option) {
        if (StaffSetups.testing(p)) return 0;
        var saved = PlayerStore.INSTANCE.extra(p);
        boolean success = true;
        switch (option) {
            case "off", "ask", "auto" -> {
                saved.putString(MODE, option);
                if (option.equals("off")) saved.remove(PENDING);
                p.sendSystemMessage(Component.translatable("pet.arcaneguilds.eggs." + option));
            }
            case "take" -> success = claim(p);
            case "skip" -> {
                if (!saved.getBoolean(PENDING)) return 0;
                saved.remove(PENDING);
                p.sendSystemMessage(Component.translatable("pet.arcaneguilds.eggs.skipped"));
            }
            default -> { return 0; }
        }
        ModNetwork.sync(p);
        return success ? 1 : 0;
    }
}
