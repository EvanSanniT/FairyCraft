package com.arcaneguilds.guild;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.ItemFinds;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Optional extras for guild deliveries only. A skipped roll never becomes a different reward. */
public final class JobBonuses {
    private JobBonuses() {}
    private static final String CACHE = "no_job_caches", SATCHEL = "no_job_satchels";
    enum Prize { NONE, CACHE_COMMON, CACHE_UNCOMMON, SATCHEL_COMMON, SATCHEL_UNCOMMON }

    static Prize pick(int roll, boolean caches, boolean satchels) {
        if (roll < 10) return !caches ? Prize.NONE : roll < 2 ? Prize.CACHE_UNCOMMON : Prize.CACHE_COMMON;
        if (roll < 15) return !satchels ? Prize.NONE : roll == 10 ? Prize.SATCHEL_UNCOMMON : Prize.SATCHEL_COMMON;
        return Prize.NONE;
    }

    static void award(ServerPlayer p) {
        var prefs = PlayerStore.INSTANCE.extra(p);
        switch (pick(p.getRandom().nextInt(100), !prefs.getBoolean(CACHE), !prefs.getBoolean(SATCHEL))) {
            case CACHE_COMMON -> Armour.grantReward(p, Rarity.COMMON);
            case CACHE_UNCOMMON -> Armour.grantReward(p, Rarity.UNCOMMON);
            case SATCHEL_COMMON -> ItemFinds.grantReward(p, Rarity.COMMON);
            case SATCHEL_UNCOMMON -> ItemFinds.grantReward(p, Rarity.UNCOMMON);
            case NONE -> {}
        }
    }

    static int show(ServerPlayer p) {
        var prefs = PlayerStore.INSTANCE.extra(p);
        p.sendSystemMessage(Component.literal("Optional job bonuses ")
                .append(toggle("Caches", "caches", prefs.getBoolean(CACHE)))
                .append(" ").append(toggle("Satchels", "satchels", prefs.getBoolean(SATCHEL))));
        return 1;
    }

    private static Component toggle(String label, String key, boolean disabled) {
        return Welcome.button(Component.literal(label + (disabled ? " OFF" : " ON")),
                "/guild bonuses " + key + (disabled ? " on" : " off"));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        var root = Commands.literal("bonuses").executes(c -> show(c.getSource().getPlayerOrException()));
        for (String category : new String[]{"caches", "satchels"}) {
            var child = Commands.literal(category);
            for (String state : new String[]{"on", "off"}) {
                child.then(Commands.literal(state).executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    PlayerStore.INSTANCE.extra(p).putBoolean(category.equals("caches") ? CACHE : SATCHEL, state.equals("off"));
                    return show(p);
                }));
            }
            root.then(child);
        }
        return root;
    }
}
