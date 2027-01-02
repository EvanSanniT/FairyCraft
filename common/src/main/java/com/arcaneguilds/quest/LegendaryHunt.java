package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.magic.kit.ArmourCatalog.TownSet;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

/** Progress belongs to the exact piece, so easier fights cannot bank wins for a later tier. */
public final class LegendaryHunt {
    private LegendaryHunt() {}
    private static final String KEY = "quest_legendary_hunt";
    static final int GUARANTEE = 5;

    private static CompoundTag data(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getCompound(KEY);
    }

    private static String key(TownSet set, Slot slot) {
        return set.id() + "/" + slot.id();
    }

    static boolean eligible(TownSet set, int rating) {
        return set != null && set.rarity() == Rarity.LEGENDARY && rating >= set.rating();
    }

    static int minimumBoss(TownSet set) {
        return Math.max(set.rating() / 2, set.rating() - 100);
    }

    static boolean wins(int clears, float random) {
        return clears >= GUARANTEE || random < .05f * clears;
    }

    static int list(ServerPlayer p) {
        var data = data(p);
        p.sendSystemMessage(Component.translatable("quest.arcaneguilds.target.help"));
        for (var set : MagicKits.armour().world(Rarity.LEGENDARY)) {
            var line = Component.literal("").append(Armour.title(set.id())).append(" (" + set.rating() + ")");
            if (eligible(set, Quests.rating(p))) for (Slot slot : Slot.values()) {
                if (Armour.collected(p, slot, set.id())) continue;
                String id = key(set, slot);
                boolean selected = id.equals(data.getString("target"));
                line.append(" ").append(Component.literal("[" + (selected ? "* " : ""))
                        .append(Component.translatable("armour.arcaneguilds.slot." + slot.id()))
                        .append(" " + data.getInt(id) + "/" + GUARANTEE + "]")
                        .withStyle(s -> s.withColor(selected ? ChatFormatting.GOLD : ChatFormatting.AQUA)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                        "/quests target " + set.id().substring(set.id().indexOf(':') + 1) + " " + slot.id()))));
            }
            p.sendSystemMessage(line);
        }
        return 1;
    }

    static int choose(ServerPlayer p, String name, String piece) {
        var set = MagicKits.armour().town().get("arcaneguilds:" + name);
        Slot slot;
        try {
            slot = Slot.valueOf(piece.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException badSlot) {
            return list(p);
        }
        if (!eligible(set, Quests.rating(p)) || Armour.collected(p, slot, set.id())) {
            p.sendSystemMessage(Component.translatable("quest.arcaneguilds.target.invalid"));
            return 0;
        }
        var d = data(p);
        d.putString("target", key(set, slot));
        PlayerStore.INSTANCE.extra(p).put(KEY, d);
        status(p, set, slot, d.getInt(key(set, slot)));
        return 1;
    }

    private static void status(ServerPlayer p, TownSet set, Slot slot, int clears) {
        p.sendSystemMessage(Component.translatable("quest.arcaneguilds.target.progress", Armour.title(set.id()),
                Component.translatable("armour.arcaneguilds.slot." + slot.id()), clears, minimumBoss(set))
                .withStyle(ChatFormatting.GOLD));
    }

    public static void raidWin(ServerPlayer p) {
        advance(p, null, 0);
    }

    static void nightmareWin(ServerPlayer p, QuestCatalog.Quest q, long today) {
        advance(p, q, today);
    }

    private static void advance(ServerPlayer p, QuestCatalog.Quest boss, long today) {
        var d = data(p);
        String id = d.getString("target");
        int split = id.lastIndexOf('/');
        if (split < 0 || p.isSpectator() || p.isCreative() || com.arcaneguilds.staff.StaffSetups.testing(p)) return;
        var set = MagicKits.armour().town().get(id.substring(0, split));
        if (!eligible(set, Quests.rating(p))) return;
        Slot slot;
        try {
            slot = Slot.valueOf(id.substring(split + 1).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException badSlot) {
            return;
        }
        if (Armour.collected(p, slot, set.id())) {
            d.remove("target");
            p.sendSystemMessage(Component.translatable("quest.arcaneguilds.target.invalid"));
            return;
        }
        if (boss != null) {
            if (boss.rating() < minimumBoss(set)) return;
            String stamp = "last/" + boss.id();
            if (d.contains(stamp) && d.getLong(stamp) >= today) return;
            d.putLong(stamp, today);
        }
        int clears = d.getInt(id) + 1;
        d.putInt(id, clears);
        if (wins(clears, p.getRandom().nextFloat()) && Armour.grantPiece(p, slot, set.id())) {
            d.remove("target");
            d.remove(id);
            p.sendSystemMessage(Component.translatable("quest.arcaneguilds.target.won", Armour.title(set.id()),
                    Component.translatable("armour.arcaneguilds.slot." + slot.id())).withStyle(ChatFormatting.GOLD));
        } else status(p, set, slot, clears);
    }
}
