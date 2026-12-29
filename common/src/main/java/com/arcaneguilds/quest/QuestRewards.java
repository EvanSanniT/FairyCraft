package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.ItemFinds;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Snapshot both alternatives at completion so rotating jobs can leave the board safely. */
public final class QuestRewards {
    private static final String KEY = "quest_box_choices";
    private QuestRewards() {}

    private static CompoundTag pending(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getCompound(KEY);
    }

    static void award(ServerPlayer p, Quest q, boolean marked) {
        var r = q.reward();
        if (r.cache() == null || r.satchel() == null) {
            if (r.cache() != null) Armour.grantReward(p, r.cache());
            if (r.satchel() != null) ItemFinds.grantReward(p, r.satchel(), marked);
            return;
        }
        offer(p, q.id(), q.title(), r.cache(), r.satchel(), marked);
    }

    /** Separate receipt per run, including an owed share paid after reconnecting. */
    public static void raid(ServerPlayer p, String title, Rarity rarity) {
        offer(p, "raid/" + java.util.UUID.randomUUID(), title, rarity, rarity, false);
    }

    private static void offer(ServerPlayer p, String id, String title, Rarity cache, Rarity satchel, boolean marked) {
        var all = pending(p);
        var entry = new CompoundTag();
        entry.putString("title", title);
        entry.putString("cache", cache.name());
        entry.putString("satchel", satchel.name());
        entry.putBoolean("marked", marked);
        all.put(id, entry);
        PlayerStore.INSTANCE.extra(p).put(KEY, all);
        prompt(p, id, entry);
    }

    static void remind(ServerPlayer p) {
        int count = pending(p).size();
        if (count > 0) p.sendSystemMessage(Component.translatable("quest.arcaneguilds.box.waiting", count)
                .withStyle(s -> s.withColor(ChatFormatting.GOLD)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/quests rewards"))));
    }

    static int list(ServerPlayer p) {
        var all = pending(p);
        if (all.isEmpty()) p.sendSystemMessage(Component.translatable("quest.arcaneguilds.box.none"));
        all.getAllKeys().stream().sorted().limit(10).forEach(id -> prompt(p, id, all.getCompound(id)));
        if (all.size() > 10) remind(p);
        return all.size();
    }

    private static void prompt(ServerPlayer p, String id, CompoundTag entry) {
        var message = Component.translatable("quest.arcaneguilds.box.choose", entry.getString("title"));
        for (String option : new String[]{"cache", "satchel"}) {
            var rarity = Rarity.parse(entry.getString(option));
            message.append(" ").append(Component.translatable("quest.arcaneguilds.box." + option, rarity.label)
                    .withStyle(s -> s.withColor(rarity.color & 0xffffff).withUnderlined(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                    "/quests rewards " + option + " " + id))));
        }
        p.sendSystemMessage(message);
    }

    static int claim(ServerPlayer p, String id, boolean cache) {
        var all = pending(p);
        if (!all.contains(id)) {
            p.sendSystemMessage(Component.translatable("quest.arcaneguilds.box.missing"));
            return 0;
        }
        if (!p.isAlive() || p.isSpectator() || com.arcaneguilds.staff.StaffSetups.testing(p)
                || com.arcaneguilds.magic.PracticeArena.active(p) || com.arcaneguilds.land.Duels.inDuel(p)) {
            p.sendSystemMessage(Component.translatable("quest.arcaneguilds.box.later"));
            return 0;
        }
        var entry = all.getCompound(id);
        var rarity = Rarity.parse(entry.getString(cache ? "cache" : "satchel"));
        // Consume only this player's offer before handing out the item. Stale clicks cannot take the other box.
        all.remove(id);
        boolean delivered = cache ? Armour.grantReward(p, rarity)
                : ItemFinds.grantReward(p, rarity, entry.getBoolean("marked"));
        if (!delivered) {
            all.put(id, entry);
            return 0;
        }
        p.sendSystemMessage(Component.translatable("quest.arcaneguilds.box.claimed", entry.getString("title")));
        return 1;
    }
}
