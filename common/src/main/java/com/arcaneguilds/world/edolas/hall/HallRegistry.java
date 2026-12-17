package com.arcaneguilds.world.edolas.hall;

import com.arcaneguilds.core.registry.ModRegistry;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Supplier;

/** E2.2: the guild hall's items. Registered through {@link ModRegistry}. */
public final class HallRegistry {
    private HallRegistry() {}

    public static final Supplier<Item> GUILD_SIGIL = ModRegistry.ITEMS.register("guild_sigil",
            () -> new GuildSigilItem(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static void init() {}
}
