package com.arcaneguilds.quest;

import com.arcaneguilds.core.launch.WeeklyBounty;
import com.arcaneguilds.quest.QuestCatalog.TaskType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The formula for the wild's monsters: who comes near a player in the wild, and why. This class alone decides that;
 * {@link WildMobs} only finds the ground for them. They come because a quest asks for them, and a few roam by
 * themselves, never just because it is dark: every {@link WildMobs#EVERY} ticks each player in the wild is asked about, and the first {@link Reason} that
 * applies brings a group, by day or night.
 *
 * <p>Foes a quest raises itself, guards at ruins and camps, lords of the wild and town attacks don't pass through here.
 */
public final class WildSpawns {
    private WildSpawns() {}

    // ---- the numbers to tune ----

    /** Why they come: how likely each time a player is asked about, in percent, and the least time between two groups in one place, in ticks. */
    enum Reason {
        /** A live step of an active quest or of a Lost Magic trial: "defeat 10 monsters", or an item that they drop. */
        QUEST(100, 400),
        /** The week's hunt (/bounty), where its quarry lives, until the player has finished it. */
        HUNT(40, 1200),
        /** Nobody asked for them: some still roam, so that what they drop can be gathered (Evan, Jan 1 2027). Staff can change it: {@link Data#roam}. */
        ROAM(25, 1200);

        final int chance, pace;

        Reason(int chance, int pace) {
            this.chance = chance;
            this.pace = pace;
        }
    }

    /** Who to send after, when a quest wants something they drop. {@code WildSpawnsTest} holds this against the loot tables. */
    static final Map<String, List<String>> DROPPED_BY = Map.ofEntries(
            Map.entry("minecraft:string", List.of("harpy", "giant_scorpion")),
            Map.entry("minecraft:gunpowder", List.of("powder_imp", "bandit")),
            Map.entry("minecraft:rotten_flesh", List.of("goblin")),
            Map.entry("minecraft:spider_eye", List.of("mandragora", "giant_scorpion")),
            Map.entry("minecraft:bone", List.of("bone_piper", "dire_wolf")),
            Map.entry("minecraft:bone_meal", List.of("mandragora")),
            Map.entry("minecraft:leather", List.of("dire_wolf", "iron_boar", "horned_toad")),
            Map.entry("minecraft:slime_ball", List.of("horned_toad", "lantern_lurker")),
            Map.entry("minecraft:ender_pearl", List.of("veil_strider", "dark_mage")),
            Map.entry("minecraft:paper", List.of("dark_mage")),
            Map.entry("minecraft:glowstone_dust", List.of("crystal_beetle", "dark_mage")),
            Map.entry("minecraft:amethyst_shard", List.of("crystal_beetle", "prism_spinner")),
            Map.entry("minecraft:blaze_rod", List.of("cinder_wraith")),
            Map.entry("minecraft:blaze_powder", List.of("cinder_wraith")));

    /** A group is due: why, and which kinds. No kinds: whoever lives there. */
    record Call(Reason reason, Set<EntityType<?>> kinds) {}

    /** What, if anything, comes for {@code p} this time. */
    static @Nullable Call call(ServerPlayer p, RandomSource r) {
        var wanted = wanted(p);
        if (wanted != null) return rolls(Reason.QUEST.chance, r) ? new Call(Reason.QUEST, wanted) : null;
        var quarry = quarry(p);
        if (quarry != null && rolls(Reason.HUNT.chance, r)) return new Call(Reason.HUNT, Set.of(quarry));
        return rolls(Data.get(p.server).roam, r) ? new Call(Reason.ROAM, Set.of()) : null;
    }

    private static boolean rolls(int percent, RandomSource r) {
        return r.nextInt(100) < percent;
    }

    // ---- what the player is after ----

    /** The kinds the player's live quest and trial steps are about, none for any kind, or null when no step is about them. */
    public static @Nullable Set<EntityType<?>> wanted(ServerPlayer p) {
        var kinds = new HashSet<EntityType<?>>();
        com.arcaneguilds.magic.LostSources.hunts(p, tag -> {
            for (var kind : BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(tag)) if (WildMobs.ours(kind.value())) kinds.add(kind.value());
        }, item -> dropping(item, kinds));
        if (!Quests.hasActive(p)) return kinds.isEmpty() ? null : kinds;
        boolean[] any = {false};
        Quests.forCurrent(p, TaskType.KILL, (q, at, t) -> {
            if ("any".equals(t.target())) any[0] = true;
            else EntityType.byString(t.target()).filter(WildMobs::ours).ifPresent(kinds::add);
        });
        Quests.forCurrent(p, TaskType.COLLECT, (q, at, t) -> {
            if (Quests.count(p, t.target()) < t.need()) dropping(t.target(), kinds);
        });
        Quests.forCurrent(p, TaskType.BOUNTY, (q, at, t) -> {
            var quarry = quarry(p);
            if (quarry != null) kinds.add(quarry);
        });
        return !kinds.isEmpty() ? kinds : any[0] ? Set.of() : null;
    }

    private static void dropping(String item, Set<EntityType<?>> kinds) {
        for (String id : DROPPED_BY.getOrDefault(item, List.of())) EntityType.byString("arcaneguilds:" + id).ifPresent(kinds::add);
    }

    /** This week's hunt, if it is for one of ours and the player still has it to do. */
    private static @Nullable EntityType<?> quarry(ServerPlayer p) {
        return WeeklyBounty.isDoneThisWeek(p) ? null : EntityType.byString(WeeklyBounty.current().mob()).filter(WildMobs::ours).orElse(null);
    }

    // ---- staff ----

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("roam").executes(c -> say(c.getSource(), false))
                .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100)).executes(c -> {
                    var data = Data.get(c.getSource().getServer());
                    data.roam = IntegerArgumentType.getInteger(c, "percent");
                    data.setDirty();
                    return say(c.getSource(), true);
                }));
    }

    private static int say(CommandSourceStack src, boolean tell) {
        int roam = Data.get(src.getServer()).roam;
        src.sendSuccess(() -> roam == 0 ? Component.translatable("wild_spawns.arcaneguilds.quests_only")
                : Component.translatable("wild_spawns.arcaneguilds.roam", roam), tell);
        return 1;
    }

    static final class Data extends SavedData {
        private static final Factory<Data> FACTORY = new Factory<>(Data::new, Data::load, null);
        /** How likely a group comes for a player with no quest about them, in percent. 100 is how it was up to January 2027. */
        int roam = Reason.ROAM.chance;

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_wild_spawns");
        }

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            var d = new Data();
            d.roam = tag.getInt("roam");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("roam", roam);
            return tag;
        }
    }
}
