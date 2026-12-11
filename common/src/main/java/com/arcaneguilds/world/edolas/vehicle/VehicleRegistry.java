package com.arcaneguilds.world.edolas.vehicle;

import com.arcaneguilds.core.registry.ModRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** E2.4: vehicle entity types, frame items, engines and blueprints. Registered through {@link ModRegistry}. */
public final class VehicleRegistry {
    private VehicleRegistry() {}

    private static final Map<VehicleFrame, Supplier<EntityType<LacrimaVehicle>>> TYPES = new EnumMap<>(VehicleFrame.class);
    private static final Map<VehicleFrame, Supplier<Item>> FRAMES = new EnumMap<>(VehicleFrame.class);
    private static final Map<EngineTier, Supplier<Item>> ENGINES = new EnumMap<>(EngineTier.class);
    private static final Map<EngineTier, Supplier<Item>> BLUEPRINTS = new EnumMap<>(EngineTier.class);

    static {
        for (VehicleFrame frame : VehicleFrame.values()) {
            TYPES.put(frame, ModRegistry.ENTITIES.register(frame.id, () -> EntityType.Builder
                    .<LacrimaVehicle>of((type, level) -> new LacrimaVehicle(type, level, frame), MobCategory.MISC)
                    .sized(frame.width, frame.height).clientTrackingRange(10).build(frame.id)));
            FRAMES.put(frame, ModRegistry.ITEMS.register(frame.id, () -> new VehicleFrameItem(frame, new Item.Properties())));
        }
        for (EngineTier tier : EngineTier.values()) {
            String name = tier.name().toLowerCase(java.util.Locale.ROOT);
            Rarity rarity = tier == EngineTier.SKY ? Rarity.RARE : Rarity.UNCOMMON;
            ENGINES.put(tier, ModRegistry.ITEMS.register(name + "_engine",
                    () -> new LacrimaEngineItem(tier, new Item.Properties().rarity(rarity))));
            BLUEPRINTS.put(tier, ModRegistry.ITEMS.register(name + "_engine_blueprint",
                    () -> new EngineBlueprintItem(tier, new Item.Properties())));
        }
    }

    public static Supplier<EntityType<LacrimaVehicle>> type(VehicleFrame frame) {
        return TYPES.get(frame);
    }

    public static Supplier<Item> frameItem(VehicleFrame frame) {
        return FRAMES.get(frame);
    }

    public static Supplier<Item> engine(EngineTier tier) {
        return ENGINES.get(tier);
    }

    public static Supplier<Item> blueprint(EngineTier tier) {
        return BLUEPRINTS.get(tier);
    }

    /** Loads this class so its entries join the registers before they're submitted. */
    public static void init() {}

    public static List<Supplier<Item>> tabItems() {
        List<Supplier<Item>> out = new ArrayList<>(FRAMES.values());
        out.addAll(ENGINES.values());
        out.addAll(BLUEPRINTS.values());
        return out;
    }
}
