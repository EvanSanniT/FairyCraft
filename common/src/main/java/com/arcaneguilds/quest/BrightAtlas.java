package com.arcaneguilds.quest;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.land.Parties;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** A survey of actual placed sites. Never generate chunks or send undiscovered locations. */
public final class BrightAtlas {
    private BrightAtlas() {}
    static final String SURVEY = "atlas_sites";

    static void register(com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> d) {
        d.register(Commands.literal("atlas").executes(c -> {
            send(c.getSource().getPlayerOrException(), true);
            return 1;
        }));
    }

    static void survey(ServerPlayer p, String land) {
        var log = Quests.log(p);
        var sites = log.getCompound(SURVEY);
        if (sites.contains(land)) return;
        sites.putLong(land, p.blockPosition().asLong());
        log.put(SURVEY, sites);
        Quests.store(p, log);
    }

    private static void point(ListTag list, String kind, String name, BlockPos pos, String detail) {
        var row = new CompoundTag();
        row.putString("kind", kind);
        row.putString("name", name);
        row.putString("detail", detail);
        row.putLong("pos", pos.asLong());
        list.add(row);
    }

    private static final java.util.Map<ServerPlayer,Integer> LAST = new java.util.WeakHashMap<>();

    public static void send(ServerPlayer p, boolean open) {
        var server = p.server;
        int tick = server.getTickCount();
        Integer last = LAST.get(p);
        if (!open && last != null && tick - last < 10) return;
        LAST.put(p, tick);
        var data = new CompoundTag();
        data.putString("phase", "bright_atlas");
        data.putBoolean("open", open);
        if (open) data.put("book", Bestiary.book(p));
        var list = new ListTag();
        var all = Discoveries.all(server);
        var log = Quests.log(p);
        var flags = log.getCompound("flags");
        var sites = log.getCompound(SURVEY);
        data.putInt("total", all.size());
        data.putInt("found", Discoveries.count(p, all));
        var titles = QuestWorld.titles(server);
        var rail = Trains.table(server);
        var stations = new java.util.HashSet<String>();
        // A junction can belong to two runs. Never bridge undiscovered stops.
        var indices = new java.util.HashMap<String,Integer>();
        var stops = rail == null ? java.util.List.<RailRoute.Stop>of() : rail.stops.stream()
                .sorted(java.util.Comparator.comparingInt(RailRoute.Stop::run).thenComparingDouble(RailRoute.Stop::s)).toList();
        int previous = -1, run = -1;
        for (var stop : stops) {
            if (run != stop.run()) previous = -1;
            run = stop.run();
            String id = stop.town();
            if (!flags.contains(Discoveries.FLAG + id) && !Discoveries.KNOWN.contains(id)) {
                previous = -1;
                continue;
            }
            if (stations.add(id)) {
                double[] v = rail.runs.get(run).at(stop.s());
                indices.put(id, list.size());
                point(list, "Rail", titles.getOrDefault(id, id), BlockPos.containing(v[0], v[1], v[2]), "Free train");
            }
            int current = indices.get(id);
            if (previous >= 0 && previous != current) {
                var row = list.getCompound(current);
                var links = row.getIntArray("links");
                links = java.util.Arrays.copyOf(links, links.length + 1);
                links[links.length - 1] = previous;
                row.putIntArray("links", links);
            }
            previous = current;
        }
        for (var e : titles.entrySet()) {
            var id = e.getKey();
            if (stations.contains(id) || !(flags.contains(Discoveries.FLAG + id) || Discoveries.KNOWN.contains(id))) continue;
            var stand = TownLife.stand(server, id);
            if (stand != null) point(list, "Site", e.getValue(), stand.at(), "Landmark");
        }
        for (var land : QuestGen.LANDS) {
            String id = land[0];
            if (!flags.contains(Discoveries.FLAG + "land:" + id) || !sites.contains(id)) continue;
            var chapter = QuestCatalog.active().chapter("land_" + id);
            int done = 0;
            if (chapter != null) for (var q : chapter.questIds()) if (Quests.everDone(log, q)) done++;
            String progress = chapter == null || chapter.questIds().isEmpty() ? "" :
                    "Power " + chapter.rating() + " / " + (100 * done / chapter.questIds().size()) + "% quests";
            point(list, "Region", land[1].replaceFirst("^the ", ""), BlockPos.of(sites.getLong(id)),
                    progress + "|" + LivingTowns.forecast(id, server.overworld().getGameTime()));
        }
        for (var e : WorldEvents.RUNNING) point(list, "Event", e.kind.title, e.at,
                "Power " + e.rating + "|" + seconds(WorldEvents.LENGTH - (server.getTickCount() - e.start)));
        var town = TownAttack.town() != null ? TownAttack.town() : Festival.town();
        if (town != null && TownLife.stand(server, town) != null)
            point(list, "Event", titles.getOrDefault(town, town), TownLife.stand(server, town).at(),
                    TownAttack.town() != null ? "Town attack|" + seconds(TownAttack.left() * 20L)
                            : "Festival|" + seconds(Festival.left() * 20L));
        var boss = WildLords.foe();
        if (boss != null && boss.isAlive() && p.level() == boss.level() && boss.distanceToSqr(p) <= WildLords.HEARD * WildLords.HEARD)
            point(list, "Event", boss.getName().getString(), boss.blockPosition(), "Wild Lord");
        for (var mate : Parties.mates(p))
            if (mate != p && mate.level().dimension() == Level.OVERWORLD && !mate.isSpectator() && !mate.isInvisibleTo(p))
                point(list, "Squad", mate.getGameProfile().getName(), mate.blockPosition(), "Squad member");
        if (p.level().dimension() == Level.OVERWORLD) point(list, "You", "You", p.blockPosition(), "Current location");
        data.put("points", list);
        ModNetwork.sendEffect(p, data);
    }

    static String seconds(long ticks) {
        long seconds = Math.max(0, ticks / 20);
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60 + " left";
    }
}
