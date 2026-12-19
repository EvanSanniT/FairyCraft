package com.arcaneguilds.world.edolas.vehicle;

import com.arcaneguilds.core.registry.ModRegistry;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/** Crafted inputs and the parts that stay fitted to an assembled vehicle. */
public enum VehiclePart {
    CHASSIS("vehicle_chassis", 0),
    WHEEL("vehicle_wheel", 0),
    HULL("vehicle_hull", 0),
    SEAT("vehicle_seat", 0),
    SE_PLUG("se_plug", 1),
    ARMOUR("vehicle_armour_plating", 2),
    CANNON("mounted_lacrima_cannon", 4),
    BOOST("vehicle_boost", 8);

    public final int bit;
    private final Supplier<Item> item;

    VehiclePart(String id, int bit) {
        this.bit = bit;
        this.item = ModRegistry.ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    public Item item() {
        return item.get();
    }
}
