package com.arcaneguilds.core.guide;

import com.arcaneguilds.core.launch.WeeklyBounty;
import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.world.edolas.AnimaGate;
import com.arcaneguilds.world.tartaros.GateBosses;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/**
 * The Guidebook's first page: what to do next, and a checklist from the first magic to Prestige V. Every tick is read
 * from what the mage has really done, so nothing is saved and existing mages see theirs filled in.
 */
public final class Goals {
    private Goals() {}

    public enum Stage { FIRST, SETTLING, LEGEND }

    /** {@code chapter} is the guidebook chapter that explains it. Text: {@code guide.arcaneguilds.goal.<id>}. */
    public record Goal(String id, Stage stage, String chapter, Predicate<ServerPlayer> done) {}

    public static final List<Goal> ALL = List.of(
            new Goal("magic", Stage.FIRST, "schools", p -> magic(p).hasChosen()),
            new Goal("tutorial", Stage.FIRST, "start", p -> Quests.done(p, Quests.LAST_LESSON)),
            new Goal("armour", Stage.FIRST, "gear", Goals::wearsArmour),
            new Goal("story", Stage.FIRST, "quests", Quests::startedStory),
            new Goal("guild", Stage.FIRST, "guilds", p -> GuildData.get(p.server).of(p.getUUID()) != null),
            new Goal("hakobe", Stage.SETTLING, "quests", p -> Quests.finishedChapter(p, "hakobe")),
            new Goal("move", Stage.SETTLING, "moves", p -> !magic(p).loadout().learned().isEmpty()),
            new Goal("bounty", Stage.SETTLING, "quests", WeeklyBounty::isDoneThisWeek),
            new Goal("rank_c", Stage.SETTLING, "ranks", p -> reached(p, MageRank.C)),
            new Goal("edolas", Stage.SETTLING, "realms", p -> PlayerStore.INSTANCE.extra(p).getBoolean(AnimaGate.VISITED)),
            new Goal("rank_s", Stage.LEGEND, "ranks", p -> reached(p, MageRank.S)),
            new Goal("seal", Stage.LEGEND, "realms", p -> GateBosses.seals(p) != 0),
            new Goal("prestige", Stage.LEGEND, "ranks", p -> magic(p).prestige() >= 1),
            new Goal("story_end", Stage.LEGEND, "quests", p -> Quests.finishedChapter(p, "tartaros")),
            new Goal("prestige_5", Stage.LEGEND, "goals", p -> magic(p).prestige() >= 5));

    private static MagicData magic(ServerPlayer p) {
        return PlayerStore.INSTANCE.magic(p);
    }

    /** Levels restart at each Prestige, so a prestiged mage has held every rank. */
    private static boolean reached(ServerPlayer p, MageRank rank) {
        return magic(p).prestige() > 0 || magic(p).level() >= rank.minLevel;
    }

    public static boolean wearsArmour(ServerPlayer p) {
        return Arrays.stream(Slot.values()).anyMatch(s -> !GearSlots.ready(p).getItem(s.ordinal()).isEmpty());
    }

    /** The page as the client draws it. */
    public static CompoundTag page(ServerPlayer p) {
        var out = new CompoundTag();
        out.putString("phase", "guide_goals");
        out.putString("next", Component.Serializer.toJson(Welcome.next(p).line(), p.registryAccess()));
        var goals = new ListTag();
        for (var g : ALL) {
            var t = new CompoundTag();
            t.putString("id", g.id());
            t.putString("stage", g.stage().name().toLowerCase(java.util.Locale.ROOT));
            t.putString("chapter", g.chapter());
            t.putBoolean("done", g.done().test(p));
            goals.add(t);
        }
        out.put("goals", goals);
        return out;
    }

    /** The player opened the Guide tab: that is a tutorial step, and the page needs fresh ticks. */
    public static void open(ServerPlayer p) {
        Quests.onAction(p, "guide");
        ModNetwork.sendEffect(p, page(p));
    }
}
