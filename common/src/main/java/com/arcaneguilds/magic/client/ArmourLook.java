package com.arcaneguilds.magic.client;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * What armour is drawn on a body (Evan, Dec 20): players never show worn vanilla armour, because it does nothing and
 * the armour that counts (the hidden-slot FairyCraft sets) is invisible. Requip armour gets its own layer in step 4.13.
 * Mobs keep their vanilla armour look. The elytra is a separate layer and still shows.
 */
public final class ArmourLook {
    private ArmourLook() {}

    public static boolean hideWornArmour(LivingEntity entity) {
        return entity instanceof Player;
    }
}
