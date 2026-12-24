package com.arcaneguilds.land;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.platform.Platform;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;

/**
 * The weapons market is Kagura Mikazuchi's counter at Mermaid Heel in Fiore Hub (Evan, Dec 24 2026: armour can be
 * bought there, at high prices). Jewel Economy runs the shop: this only points her at our stock, which is
 * data/arcaneguilds/jewel_shops/weapons_market.json, so no one has to set her up by hand.
 */
public final class WeaponsMarket {
    private WeaponsMarket() {}

    public static final String KEEPER = "Kagura Mikazuchi";
    /** The hub's own mark on its shopkeepers. */
    public static final String HUB_SHOP = "ftshop";
    /** Jewel Economy opens the shop named after this prefix; staff can put the tag on anyone else too. */
    public static final String SHOP_TAG = "jewelshop.arcaneguilds.weapons_market";

    public static void init() {
        if (!Platform.isModLoaded(Jewels.MOD_ID)) return;
        EntityEvent.ADD.register((entity, level) -> {
            if (!level.isClientSide) stock(entity);
            return EventResult.pass();
        });
    }

    /** Points the hub's weapon seller at the market, unless staff already gave her another shop. */
    public static boolean stock(Entity entity) {
        if (!(entity instanceof AbstractVillager) || !entity.getTags().contains(HUB_SHOP) || !entity.hasCustomName()
                || !KEEPER.equals(entity.getCustomName().getString())) return false;
        for (String tag : entity.getTags()) if (tag.startsWith("jewelshop")) return false;
        return entity.addTag(SHOP_TAG);
    }
}
