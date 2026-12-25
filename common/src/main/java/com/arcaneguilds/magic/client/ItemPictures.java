package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * The 24 by 24 menu picture of an Arsenal item: a Requip armour's (tools/art/voxel/build.py) or a card's, gun's, key's,
 * sword's, doll's or staff's own (tools/art/item_icons.py). Items without one show their {@code icon} item.
 */
public final class ItemPictures {
    private ItemPictures() {}

    public static ResourceLocation of(String fullId) {
        if (RequipModels.has(fullId)) return RequipWorn.guiIcon(fullId);
        var id = ArcaneGuilds.id("textures/gui/items/" + fullId.substring(fullId.indexOf(':') + 1) + ".png");
        return Minecraft.getInstance().getResourceManager().getResource(id).isPresent() ? id : null;
    }
}
