package com.arcaneguilds.land;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.AbstractVillager;

/**
 * The weapons market is Ingrid Holt's counter at Mermaid Heel in Fiore Hub (Evan, Dec 24 2026: armour can be
 * bought there, at high prices). {@link TradeShops} runs the shop: this only points her at our stock, which is
 * data/arcaneguilds/jewel_shops/weapons_market.json, so no one has to set her up by hand.
 */
public final class WeaponsMarket {
    private WeaponsMarket() {}

    public static final String KEEPER = "Ingrid Holt";
    /** The hub's own mark on its shopkeepers. */
    public static final String HUB_SHOP = "ftshop";
    /** The shop file this tag names is what they sell; staff can put the tag on anyone else too. */
    public static final String SHOP_TAG = "jewelshop.arcaneguilds.weapons_market";

    public static void init() {
        EntityEvent.ADD.register((entity, level) -> {
            if (!level.isClientSide) {
                TraderNames.rename(entity);
                stock(entity);
            }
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
