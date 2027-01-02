package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.quest.Quests;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Looks that grow with their wearer (Evan's pick, Dec 27): each has five stages and grows by one thing you do. The stage is
 * worked out from the count, never saved. Everyone near is told the id with its stage behind it ("cape_battle_cloak_3"), and
 * that is the name of its model and texture (docs/magic/growing-looks.md).
 */
public final class GrowingLooks {
    private GrowingLooks() {}

    public static final int STAGES = 5;
    private static final String BOSSES = "bosses_beaten", STATE = "grown";

    public enum Kind {
        CLOAK("cape_battle_cloak", "bosses", 1, 10, 30, 75, 150),
        SCARF("acc_scale_scarf", "boss parts", 1, 8, 25, 60, 120),
        HAT("acc_courier_hat", "quests", 5, 25, 75, 200, 500);

        public final String id, what;
        private final int[] need;

        Kind(String id, String what, int... need) {
            this.id = id;
            this.what = what;
            this.need = need;
        }

        /** 0 is not earned yet. */
        public int stage(int count) {
            int s = 0;
            while (s < STAGES && count >= need[s]) s++;
            return s;
        }

        /** How many the next stage takes, or 0 at the last. */
        public int next(int count) {
            int s = stage(count);
            return s == STAGES ? 0 : need[s];
        }
    }

    private static final Map<UUID, int[]> SEEN = new HashMap<>();

    public static void init() {
        TickEvent.SERVER_POST.register(s -> {
            for (var p : s.getPlayerList().getPlayers()) if ((s.getTickCount() + p.getId()) % 40 == 0) look(p);
        });
        PlayerEvent.PLAYER_QUIT.register(p -> SEEN.remove(p.getUUID()));
    }

    public static Kind of(String id) {
        for (var k : Kind.values()) if (k.id.equals(id)) return k;
        return null;
    }

    static int count(ServerPlayer p, Kind kind) {
        return switch (kind) {
            case CLOAK -> Wardrobe.savedTag(p).getInt(BOSSES);
            case SCARF -> SpellStyles.done(p, SpellStyles.Feat.PARTS);
            case HAT -> Quests.finished(p);
        };
    }

    public static void beatBoss(ServerPlayer p) {
        var tag = Wardrobe.savedTag(p);
        tag.putInt(BOSSES, tag.getInt(BOSSES) + 1);
        Wardrobe.writeTag(p, tag);
    }

    /** Those {@code p} has earned. */
    static void unlocked(ServerPlayer p, Set<String> out) {
        for (var k : Kind.values()) if (k.stage(count(p, k)) > 0) out.add(k.id);
    }

    /** What others are told instead of {@code id}. */
    static String worn(ServerPlayer p, String id) {
        var k = of(id);
        return k == null ? id : id + "_" + Math.max(1, k.stage(count(p, k)));
    }

    /** The model of {@code id} at the stage this screen was told, for the My Look page. */
    public static String shown(CompoundTag told, String id) {
        var k = of(id);
        return k == null ? id : id + "_" + Math.max(1, k.stage(progress(told, k)));
    }

    public static int progress(CompoundTag told, Kind kind) {
        return told.getCompound(STATE).getInt(kind.id);
    }

    static void writeState(ServerPlayer p, CompoundTag wardrobe) {
        var t = new CompoundTag();
        for (var k : Kind.values()) t.putInt(k.id, count(p, k));
        wardrobe.put(STATE, t);
    }

    /** Tells a mage, and everyone who can see them, when something grew. */
    private static void look(ServerPlayer p) {
        var kinds = Kind.values();
        var now = new int[kinds.length];
        for (var k : kinds) now[k.ordinal()] = k.stage(count(p, k));
        var before = SEEN.put(p.getUUID(), now);
        if (before == null) return;
        boolean any = false;
        for (var k : kinds) {
            int s = now[k.ordinal()];
            if (s <= before[k.ordinal()]) continue;
            any = true;
            var name = Component.translatable("cosmetic.arcaneguilds." + k.id).withStyle(ChatFormatting.GOLD);
            p.sendSystemMessage(s == 1 ? Component.translatable("wardrobe.arcaneguilds.unlocked", name)
                    : Component.translatable("wardrobe.arcaneguilds.grown", name, s, STAGES));
        }
        if (!any) return;
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1, .9f);
        ModNetwork.sync(p);
        ModNetwork.broadcastRank(p, false);
    }
}
