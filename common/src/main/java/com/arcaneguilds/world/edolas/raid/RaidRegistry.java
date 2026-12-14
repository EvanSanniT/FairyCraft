package com.arcaneguilds.world.edolas.raid;

import com.arcaneguilds.core.registry.ModRegistry;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

/** E4.2: the raid's entities and its reward, the cosmetic Kingslayer armour (no protection; it's for show). */
public final class RaidRegistry {
    private RaidRegistry() {}

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create("arcaneguilds", Registries.ARMOR_MATERIAL);

    public static final RegistrySupplier<EntityType<DormaAnim>> DORMA_ANIM = ModRegistry.ENTITIES.register("dorma_anim",
            () -> EntityType.Builder.<DormaAnim>of(DormaAnim::new, MobCategory.MISC).sized(4.5f, 5.5f).eyeHeight(4.2f)
                    .clientTrackingRange(16).fireImmune().build("dorma_anim"));
    public static final RegistrySupplier<EntityType<LacrimaNode>> NODE = ModRegistry.ENTITIES.register("lacrima_node",
            () -> EntityType.Builder.<LacrimaNode>of(LacrimaNode::new, MobCategory.MISC).sized(1.2f, 1.2f)
                    .clientTrackingRange(12).noSummon().build("lacrima_node"));
    public static final RegistrySupplier<EntityType<RaidTurret>> TURRET = ModRegistry.ENTITIES.register("raid_turret",
            () -> EntityType.Builder.<RaidTurret>of(RaidTurret::new, MobCategory.MISC).sized(1.4f, 1.8f)
                    .clientTrackingRange(12).noSummon().build("raid_turret"));

    public static final RegistrySupplier<ArmorMaterial> KINGSLAYER = ARMOR_MATERIALS.register("kingslayer", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
                for (ArmorItem.Type t : ArmorItem.Type.values()) m.put(t, 0);
            }), 15, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.EMPTY,
            List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath("arcaneguilds", "kingslayer"))), 0, 0));

    public static final Supplier<Item> HELM = armour("kingslayer_helm", ArmorItem.Type.HELMET);
    public static final Supplier<Item> CUIRASS = armour("kingslayer_cuirass", ArmorItem.Type.CHESTPLATE);
    public static final Supplier<Item> GREAVES = armour("kingslayer_greaves", ArmorItem.Type.LEGGINGS);
    public static final Supplier<Item> SABATONS = armour("kingslayer_sabatons", ArmorItem.Type.BOOTS);

    private static Supplier<Item> armour(String id, ArmorItem.Type type) {
        return ModRegistry.ITEMS.register(id, () -> new ArmorItem(KINGSLAYER, type,
                new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    }

    public static List<Supplier<Item>> set() {
        return List.of(HELM, CUIRASS, GREAVES, SABATONS);
    }

    public static void init() {
        ARMOR_MATERIALS.register();
    }

    public static void attributes() {
        EntityAttributeRegistry.register(DORMA_ANIM, DormaAnim::attributes);
    }
}
