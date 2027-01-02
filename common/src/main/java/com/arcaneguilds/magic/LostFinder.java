package com.arcaneguilds.magic;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.quest.WildMobs;
import com.mojang.datafixers.util.Pair;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /fc lost list}, {@code find} and {@code skip}: Lost Magic is so rare that nobody can try it by luck, so staff can
 * go straight to it. A teacher that is awake is visited; one that isn't wakes up in a place where it could have turned up
 * by itself, under the same rules as {@link TeacherSpawns}, so finding one also proves that the world has room for it.
 */
public final class LostFinder {
    private LostFinder() {}

    /** How long a search goes on (ticks), and how many chunks it asks for at once. The land is made in the background, so the server never waits. */
    private static final int PATIENCE = 20 * 45, AT_ONCE = 6;
    /** Structures are looked for this many chunks out, as {@code /locate} does. */
    private static final int STRUCTURE_CHUNKS = 100;

    /** Everything that can be looked for: the teachers and tomes by their source, then the Dragon Lacrimas. */
    public static List<String> names() {
        var out = new ArrayList<>(LostSources.all().values().stream().map(LostSources.Source::key).sorted().toList());
        for (String el : ModRegistry.LACRIMA_ELEMENTS) out.add(el + "_lacrima");
        return out;
    }

    /** One line for each Lost Magic: where its teacher is awake, or that it sleeps, or which chests hold it. Click to go. */
    public static List<Component> list(ServerPlayer p) {
        var out = new ArrayList<Component>();
        out.add(Component.literal("Lost Magic in this world (click one to go there)").withStyle(ChatFormatting.GOLD));
        for (String name : names()) {
            var s = LostSources.get(name);
            String where;
            if (s == null) where = "ancient city chests, 1 in " + Math.round(1 / LostHooks.LACRIMA_CHANCE);
            else if (!s.teacher()) where = "stronghold libraries and ancient city chests, 1 in " + Math.round(1 / LostHooks.TOME_CHANCE);
            else {
                var at = TeacherSpawns.awakeAt(p.server, s.id());
                where = at != null ? "awake at " + at.toShortString()
                        : (s.spawn().where().equals("peak") ? "asleep, wakes on mountain tops" : "asleep, wakes in deep caves") + (s.locked() == null ? "" : ", after the Dark Cube");
            }
            String command = "/fc lost find " + name;
            MutableComponent line = Component.literal(" " + name).withStyle(ChatFormatting.AQUA).append(Component.literal("  " + where).withStyle(ChatFormatting.GRAY));
            out.add(line.withStyle(st -> st.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command)))));
        }
        return out;
    }

    /** Takes a staff member to a Lost Magic, or hands over the item and says where one lies. Null: there is no such thing. */
    public static @Nullable Component find(ServerPlayer p, String name) {
        var level = p.server.overworld();
        var s = LostSources.get(name);
        if (s == null || !s.teacher()) return item(p, level, name, s);
        var at = TeacherSpawns.awakeAt(p.server, s.id());
        if (at == null) {
            for (var other : SEARCHES) if (other.source.id().equals(s.id())) return Component.literal("Somebody is looking for it already.").withStyle(ChatFormatting.YELLOW);
            SEARCHES.add(new Search(p, s, level, p.level() == level ? p.blockPosition() : level.getSharedSpawnPos()));
            return Component.literal("It is asleep. Looking for a place where it can wake up; you go there as soon as there is one.").withStyle(ChatFormatting.YELLOW);
        }
        return arrive(p, level, s, at, false);
    }

    private static Component arrive(ServerPlayer p, ServerLevel level, LostSources.Source s, BlockPos at, boolean woken) {
        visit(p, level, at, s.kind().equals("dragon") ? 8 : 4);
        var said = Component.literal((woken ? "It woke up at " : "It is awake at ") + at.toShortString() + ". Right-click it to start its trial").withStyle(ChatFormatting.GREEN);
        if (s.routes().size() > 1) said.append(" (sneak for its quests instead)");
        if (!LostSources.hasFlag(p, s.locked())) said.append(". It only speaks to mages who reached the Dark Cube: /fc lost tartaros <player>");
        return said.append(". /fc lost skip " + s.key() + " finishes a step for you.");
    }

    /** A few steps from the teacher where there is room, on ground that holds, facing it, and able to see in the dark. */
    private static void visit(ServerPlayer p, ServerLevel level, BlockPos at, int most) {
        level.getChunk(at);
        var stand = at;
        float yaw = p.getYRot();
        search:
        for (int apart = most; apart > 0; apart--)
            for (var d : Direction.Plane.HORIZONTAL)
                for (int up = 1; up >= -1; up--) {
                    var spot = at.relative(d, apart).above(up);
                    if (!level.getBlockState(spot).isAir() || !level.getBlockState(spot.above()).isAir()
                            || !level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP)
                            || level.clip(new ClipContext(spot.above().getCenter(), at.above(2).getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) continue;
                    stand = spot;
                    yaw = d.getOpposite().toYRot();
                    break search;
                }
        p.stopRiding();
        p.teleportTo(level, stand.getX() + .5, stand.getY(), stand.getZ() + .5, yaw, -5);
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 180, 0, false, false));
    }

    private static final List<Search> SEARCHES = new ArrayList<>();

    static void tick(MinecraftServer server) {
        if (!SEARCHES.isEmpty()) SEARCHES.removeIf(Search::done);
    }

    static void stop() {
        SEARCHES.clear();
    }

    /**
     * Looks for a place where a teacher may wake up, further and further out from where the staff member stands. Never in the
     * city or the country round it, near a home, or where this teacher has taught before.
     */
    private static final class Search {
        final ServerPlayer p;
        final LostSources.Source source;
        final ServerLevel level;
        final BlockPos near;
        final boolean peak;
        final double turn;
        final List<ChunkPos> asked = new ArrayList<>();
        int tried, ticks;

        Search(ServerPlayer p, LostSources.Source source, ServerLevel level, BlockPos near) {
            this.p = p;
            this.source = source;
            this.level = level;
            this.near = near;
            peak = source.spawn().where().equals("peak");
            turn = level.getRandom().nextDouble() * Math.PI * 2;
        }

        boolean done() {
            if (p.hasDisconnected()) return true;
            for (int i = 0; i < 24 && asked.size() < AT_ONCE; i++) ask();
            for (var it = asked.iterator(); it.hasNext(); ) {
                var chunk = it.next();
                if (level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null) continue;
                it.remove();
                var at = look(chunk);
                if (at == null || TeacherSpawns.awakeAt(level.getServer(), source.id()) != null || TeacherSpawns.spawn(level, at, source) == null) continue;
                p.sendSystemMessage(arrive(p, level, source, at, true));
                return true;
            }
            if (++ticks < PATIENCE) return false;
            p.sendSystemMessage(Component.literal("No fitting place for " + source.key() + " turned up near here. Try again further out in the wilds.").withStyle(ChatFormatting.RED));
            return true;
        }

        /** Asks for the next chunk, unless it is in the city or, for a mountain teacher, the land there is low. */
        private void ask() {
            double far = 64 + tried * (peak ? 12 : 20), a = turn + tried * 2.4;       // the golden angle: every direction in turn
            tried++;
            var at = BlockPos.containing(near.getX() + Math.cos(a) * far, near.getY(), near.getZ() + Math.sin(a) * far);
            if (!level.getWorldBorder().isWithinBounds(at) || !WildMobs.wilds(level, at)) return;
            var chunks = level.getChunkSource();
            if (peak) {
                int top = chunks.getGenerator().getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, level, chunks.randomState());
                if (top + 12 < TeacherSpawns.peak(level.getUncachedNoiseBiome(at.getX() >> 2, top >> 2, at.getZ() >> 2), source.spawn())) return;
            }
            var chunk = new ChunkPos(at);
            chunks.addRegionTicket(TicketType.PORTAL, chunk, 1, chunk.getMiddleBlockPosition(0));    // lets go by itself after 15 seconds
            asked.add(chunk);
        }

        private @Nullable BlockPos look(ChunkPos chunk) {
            for (int x = 3; x <= 12; x += 3)
                for (int z = 3; z <= 12; z += 3) {
                    var found = TeacherSpawns.column(level, chunk.getBlockX(x), chunk.getBlockZ(z), source.spawn(), source.kind().equals("dragon"));
                    if (found != null && !TeacherSpawns.nearHome(level, found) && !TeacherSpawns.World.get(level.getServer()).spentNear(source.id(), found)) return found;
                }
            return null;
        }
    }

    /** A tome or a lacrima: too rare to dig for, so staff get one, and hear where the nearest chests are that can hold it. */
    private static @Nullable Component item(ServerPlayer p, ServerLevel level, String name, @Nullable LostSources.Source s) {
        var item = ModRegistry.LOST_ITEMS.get(s == null ? "dragon_lacrima_" + name.replace("_lacrima", "") : "lost_tome_" + s.key().replace("_tome", ""));
        if (item == null) return null;
        var stack = new ItemStack(item.get());
        var said = Component.literal("You get a ").withStyle(ChatFormatting.GREEN).append(stack.getHoverName()).append(". Right-click to use it. ");
        if (!p.getInventory().add(stack)) p.drop(stack, false);
        var at = chests(level, p.level() == level ? p.blockPosition() : level.getSharedSpawnPos(), s != null);
        if (at == null) return said.append("No place whose chests can hold one is within " + STRUCTURE_CHUNKS * 16 + " blocks.");
        String tp = "/tp @s " + at.getX() + " ~ " + at.getZ();
        return said.append(Component.literal("The nearest chests that can hold one are at " + at.getX() + ", " + at.getZ() + " (underground).")
                .withStyle(st -> st.withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, tp))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(tp)))));
    }

    static @Nullable BlockPos chests(ServerLevel level, BlockPos near, boolean tome) {
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var all = new ArrayList<Holder<Structure>>();
        structures.getHolder(BuiltinStructures.ANCIENT_CITY).ifPresent(all::add);
        // The tag, not the vanilla stronghold: YUNG's Better Strongholds puts its own in there.
        if (tome) structures.getTag(StructureTags.EYE_OF_ENDER_LOCATED).ifPresent(t -> t.forEach(all::add));
        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(all), near, STRUCTURE_CHUNKS, false);
        return found == null ? null : found.getFirst();
    }
}
