package com.arcaneguilds.world.edolas.arms;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.Unbreakable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** E3.3: the legendary and illegal arms, and the Rose Sword's Softened effect. */
public final class ArmsRegistry {
    private ArmsRegistry() {}

    private static final Map<Kind, Supplier<Item>> ITEMS = new EnumMap<>(Kind.class);

    public static final Supplier<MobEffect> SOFTENED = ModRegistry.MOB_EFFECTS.register("softened", SoftenedEffect::new);

    static {
        // Melee damage on top of the hand (Iron tier's 2 included) and attack speed, like a sword's.
        arm(Kind.SEALED_FLAME_BLADE, 4, -2.4f);
        arm(Kind.AIR_SHATTER_CANNON, 0, -3.0f);
        arm(Kind.TEN_FORM_SPEAR, 6, -2.8f);
        arm(Kind.SHIFTING_GREATSWORD, 7, -3.0f);
        arm(Kind.CONDUCTORS_BATON, 1, -2.0f);
        arm(Kind.ROSE_SWORD, 4, -2.2f);
    }

    private static void arm(Kind kind, int damage, float speed) {
        ITEMS.put(kind, ModRegistry.ITEMS.register(kind.id, () -> new EdolasArmItem(kind, new Item.Properties()
                .stacksTo(1)
                .rarity(kind.legendary ? Rarity.EPIC : Rarity.UNCOMMON)
                .component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new Unbreakable(false))
                .attributes(SwordItem.createAttributes(Tiers.IRON, damage, speed))
                .fireResistant())));
    }

    public static Supplier<Item> item(Kind kind) {
        return ITEMS.get(kind);
    }

    public static Holder<MobEffect> softened() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(SOFTENED.get());
    }

    /** Loads this class so its entries join the registers before they're submitted. */
    public static void init() {}

    public static List<Supplier<Item>> tabItems() {
        return List.copyOf(ITEMS.values());
    }
}
