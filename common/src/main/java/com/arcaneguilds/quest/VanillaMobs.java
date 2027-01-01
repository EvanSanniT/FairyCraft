package com.arcaneguilds.quest;

import com.arcaneguilds.core.ArcaneGuilds;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Minecraft's own monsters don't come by themselves: not in the Overworld, Edolas or any other world of ours, whether
 * from the dark, a spawner, a structure, a siege, a patrol or a raid. Staff can still use spawn eggs and /summon, and
 * quests and spells their own. Trial chambers keep theirs: without them the chamber would hand out its loot for free.
 *
 * <p>The Nether and the End keep theirs until staff say otherwise (/fc wild vanilla): blaze rods, ender pearls and four
 * of the weekly hunts come from there.
 */
public final class VanillaMobs {
    private VanillaMobs() {}

    // Read while chunks are made, on other threads.
    private static volatile boolean nether = true, end = true;

    static void init() {
        EntityEvent.LIVING_CHECK_SPAWN.register((e, level, x, y, z, reason, spawner) ->
                level instanceof ServerLevel world && byItself(reason) && banned(world, e.getType())
                        ? EventResult.interruptFalse() : EventResult.pass());
        LifecycleEvent.SERVER_STARTED.register(server -> {
            var data = Data.get(server);
            nether = data.nether;
            end = data.end;
            if (!data.ruled) rules(server, data);
        });
        LifecycleEvent.SERVER_STOPPED.register(server -> nether = end = true);
    }

    /**
     * Minecraft has game rules for some of its monsters' special ways in. Set once in each world, so that staff who
     * turn one back on with /gamerule keep it that way.
     */
    private static void rules(MinecraftServer server, Data data) {
        var rules = server.getGameRules();
        rules.getRule(GameRules.RULE_DOINSOMNIA).set(false, server);
        rules.getRule(GameRules.RULE_DO_PATROL_SPAWNING).set(false, server);
        rules.getRule(GameRules.RULE_DO_WARDEN_SPAWNING).set(false, server);
        rules.getRule(GameRules.RULE_DISABLE_RAIDS).set(true, server);
        data.ruled = true;
        data.setDirty();
    }

    private static boolean byItself(MobSpawnType reason) {
        return switch (reason) {
            case NATURAL, CHUNK_GENERATION, SPAWNER, STRUCTURE, PATROL, JOCKEY, REINFORCEMENT, TRIGGERED -> true;
            default -> false;
        };
    }

    public static boolean hostile(EntityType<?> type) {
        return type.getCategory() == MobCategory.MONSTER
                && BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals("minecraft");
    }

    /** Whether Minecraft's monsters stay out of this world. */
    public static boolean off(ResourceKey<Level> world) {
        if (world == Level.NETHER) return !nether;
        if (world == Level.END) return !end;
        return world == Level.OVERWORLD || world.location().getNamespace().equals(ArcaneGuilds.MODID);
    }

    /** One of Minecraft's monsters, in a world they stay out of. Also asked while land is made, by any thread. */
    public static boolean banned(ServerLevel level, EntityType<?> type) {
        return hostile(type) && off(level.dimension());
    }

    static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("vanilla").executes(c -> say(c.getSource(), false))
                .then(Commands.literal("nether")
                        .then(Commands.literal("on").executes(c -> set(c.getSource(), true, true)))
                        .then(Commands.literal("off").executes(c -> set(c.getSource(), true, false))))
                .then(Commands.literal("end")
                        .then(Commands.literal("on").executes(c -> set(c.getSource(), false, true)))
                        .then(Commands.literal("off").executes(c -> set(c.getSource(), false, false))));
    }

    private static int set(CommandSourceStack src, boolean inNether, boolean on) {
        var data = Data.get(src.getServer());
        if (inNether) nether = data.nether = on;
        else end = data.end = on;
        data.setDirty();
        return say(src, true);
    }

    private static int say(CommandSourceStack src, boolean tell) {
        src.sendSuccess(() -> Component.translatable("vanilla_mobs.arcaneguilds.status", word(nether), word(end)), tell);
        return 1;
    }

    private static Component word(boolean on) {
        return Component.translatable("vanilla_mobs.arcaneguilds." + (on ? "on" : "off"));
    }

    static final class Data extends SavedData {
        private static final Factory<Data> FACTORY = new Factory<>(Data::new, Data::load, null);
        boolean nether = true, end = true, ruled;

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_vanilla_mobs");
        }

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            var d = new Data();
            d.nether = tag.getBoolean("nether");
            d.end = tag.getBoolean("end");
            d.ruled = tag.getBoolean("ruled");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("nether", nether);
            tag.putBoolean("end", end);
            tag.putBoolean("ruled", ruled);
            return tag;
        }
    }
}
