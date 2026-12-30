package com.arcaneguilds.quest;

import com.arcaneguilds.quest.QuestCatalog.Quest;

import java.util.ArrayList;
import java.util.List;

/** Requests from the quest boards' past, for tests that try many of them. */
public final class QuestProbe {
    private QuestProbe() {}

    public static List<Quest> requests(int many) {
        var out = new ArrayList<Quest>();
        long now = QuestGen.now();
        for (int i = 0; i < many; i++) {
            int slot = i % QuestGen.SLOTS;
            out.add(QuestCatalog.active().quest(QuestGen.CHAPTER + "/" + QuestGen.id(slot, QuestGen.current(slot, now) - i / QuestGen.SLOTS)));
        }
        return out;
    }

    /** One that starts with a treasure to dig up. */
    /** Makes {@code foe} a quest's foe as strong as {@code p}. */
    public static void arm(net.minecraft.world.entity.Mob foe, net.minecraft.server.level.ServerPlayer p, QuestCatalog.Role role) {
        StoryFights.armQuest(foe, Quests.rating(p), role, 1);
        QuestFoeAi.track(foe, role);
    }

    /** As if {@code p} had finished this many quests. */
    public static void finished(net.minecraft.server.level.ServerPlayer p, int many) {
        var log = Quests.log(p);
        log.putInt("finished", many);
        Quests.store(p, log);
    }

    public static Quest treasure() {
        return requests(2000).stream().filter(q -> q.tasks().getFirst().target().equals("treasure")).findFirst().orElseThrow();
    }

    /** The last S-rank quest that went up for a place of {@link SRankQuests}. */
    public static Quest sRank(int place) {
        int slot = QuestGen.SLOTS + place;
        return QuestCatalog.active().quest(QuestGen.CHAPTER + "/" + QuestGen.id(slot, QuestGen.current(slot, QuestGen.now())));
    }

    /** Raises the foes of one step around a player, as when they get to it out in the world. */
    public static void raise(net.minecraft.server.level.ServerPlayer p, Quest q, int task) {
        Quests.raise(p, q, q.tasks().get(task), 1);
    }

    /** What a spell hit of {@code amount} takes from a quest foe. */
    public static float taken(net.minecraft.world.entity.Mob foe, net.minecraft.server.level.ServerPlayer by, float amount) {
        return StoryFights.taken(foe, by.damageSources().playerAttack(by), amount);
    }

    /** A mission of the Magic Council with a scene of some kind in it, taken by {@code p} and played up to that scene. */
    public static Quest scene(net.minecraft.server.level.ServerPlayer p, String kind) {
        return scene(p, kind, QuestGen.COUNCIL, QuestGen.DARK);
    }

    // ---- the second content pass: its tests and pictures ----

    /** A side or story quest, taken and played up to its first scene of a kind. */
    public static Quest side(net.minecraft.server.level.ServerPlayer p, String id, String kind) {
        var q = QuestCatalog.active().quest(id);
        Quests.start(p, q);
        Quests.track(p, q.id());
        for (int i = 0; i < q.tasks().size() && !(q.tasks().get(i).type() == QuestCatalog.TaskType.SCENE && q.tasks().get(i).target().equals(kind)); i++)
            Quests.advance(p, q, i, q.tasks().get(i).need());
        return q;
    }

    /** Gives up whatever {@code p} is on. */
    public static void leave(net.minecraft.server.level.ServerPlayer p) {
        for (String id : java.util.List.copyOf(Quests.log(p).getCompound("active").getAllKeys())) Quests.drop(p, id);
    }

    /** The biggest foe of a quest's last fight, standing in front of {@code p}. */
    public static net.minecraft.world.entity.Mob boss(net.minecraft.server.level.ServerPlayer p, String id) {
        var q = QuestCatalog.active().quest(id);
        var t = q.tasks().stream().filter(x -> x.role() == QuestCatalog.Role.BOSS).reduce((a, b) -> b).orElseThrow();
        var foe = Quests.spawnFoe(p.serverLevel(), t, q, p.getUUID(), p.blockPosition());
        face(foe, 0);
        return foe;
    }

    /** Stands somebody still, turned to {@code yaw}. */
    public static void face(net.minecraft.world.entity.Mob m, float yaw) {
        m.setNoAi(true);
        m.setYRot(yaw);
        m.setYBodyRot(yaw);
        m.setYHeadRot(yaw);
    }

    /** The people and foes of the scene {@code p} is in, stood round its middle so that they fit in a picture. */
    public static void pose(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.phys.Vec3 middle) {
        int i = 0;
        for (var m : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(90))) {
            var tag = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(m);
            if (m instanceof SceneMage) face(m, -45);
            if (!tag.hasUUID(Quests.FOE_OWNER) || m instanceof SceneMage) continue;
            double a = Math.toRadians(20 + i * 41), far = 3.6 + i % 2 * 1.8;
            m.teleportTo(middle.x - Math.cos(a) * far, middle.y, middle.z - Math.sin(a) * far + 2);
            face(m, -45 + i % 3 * 15);
            i++;
        }
    }

    /** Everything a quest or a picture put near {@code p} goes. */
    public static void clear(net.minecraft.server.level.ServerPlayer p) {
        for (var m : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(120))) m.discard();
    }

    /** Where the scene {@code p} is in happens: its nearest foe if any, else its first person or thing. */
    public static net.minecraft.world.phys.Vec3 middle(net.minecraft.server.level.ServerPlayer p) {
        var all = QuestScenes.here(p);
        return all.isEmpty() ? p.position() : all.getFirst().position();
    }

    public static void discover(net.minecraft.server.level.ServerPlayer p, String place) {
        Discoveries.seen(p, place);
    }

    /** Dry, open and fairly flat ground somewhere round the world's spawn. */
    public static net.minecraft.world.phys.Vec3 open(net.minecraft.server.level.ServerPlayer p) {
        var level = p.serverLevel();
        var found = level.findClosestBiome3d(b -> b.is(net.minecraft.world.level.biome.Biomes.PLAINS) || b.is(net.minecraft.world.level.biome.Biomes.SUNFLOWER_PLAINS), p.blockPosition(), 3000, 64, 64);
        var middle = found == null ? p.blockPosition() : found.getFirst();
        net.minecraft.core.BlockPos best = middle;
        int least = Integer.MAX_VALUE;
        for (int dx = -48; dx <= 48; dx += 16) for (int dz = -48; dz <= 48; dz += 16) {
            int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, x = middle.getX() + dx, z = middle.getZ() + dz;
            for (int i = -16; i <= 16; i += 8) for (int k = -16; k <= 16; k += 8) {
                level.getChunk(x + i >> 4, z + k >> 4);
                int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, x + i, z + k);
                boolean wet = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + i, z + k) != y;
                low = Math.min(low, y);
                high = Math.max(high, y + (wet ? 50 : 0));
            }
            if (high - low < least) {
                least = high - low;
                best = new net.minecraft.core.BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            }
        }
        for (int dx = -40; dx <= 40; dx++) for (int dz = -40; dz <= 40; dz++) {               // a lawn: the bench world is thrown away
            if (Math.hypot(dx, dz) > 40) continue;
            for (int y = -4; y < 26; y++) {
                var at = best.offset(dx, y, dz);
                level.setBlock(at, y >= 0 ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : y == -1 ? net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState()
                        : net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 2);
            }
        }
        return net.minecraft.world.phys.Vec3.atBottomCenterOf(best);
    }

    /** All quest residents, in stable ID order for comparing successive screenshot runs. */
    public static void lineUp(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.phys.Vec3 at, int from, int count) {
        var people = QuestCatalog.active().npcs().keySet().stream().sorted().skip(from).limit(count).toList();
        for (int i = 0; i < people.size(); i++) {
            var e = com.arcaneguilds.core.registry.ModRegistry.QUEST_NPC.get().create(p.serverLevel());
            double x = at.x + (i - (people.size() - 1) / 2.) * 1.7;
            int y = p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, net.minecraft.util.Mth.floor(x), net.minecraft.util.Mth.floor(at.z));
            e.moveTo(x, y, at.z, 0, 0);
            e.setYHeadRot(0);
            e.setYBodyRot(0);
            e.setPerson(QuestCatalog.active().npcs().get(people.get(i)));
            e.setNoAi(true);
            p.serverLevel().addFreshEntity(e);
        }
    }

    /** Spawns one quest resident deterministically at {@code at} for visual comparison benches. */
    public static QuestNpc pilotNpc(net.minecraft.server.level.ServerPlayer p, String personId,
                                    net.minecraft.world.phys.Vec3 at, float yaw, boolean showName) {
        var e = com.arcaneguilds.core.registry.ModRegistry.QUEST_NPC.get().create(p.serverLevel());
        int y = p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.util.Mth.floor(at.x), net.minecraft.util.Mth.floor(at.z));
        e.moveTo(at.x, y, at.z, yaw, 0);
        e.setPerson(QuestCatalog.active().npcs().get(personId));
        e.setCustomNameVisible(showName);
        face(e, yaw);
        p.serverLevel().addFreshEntity(e);
        return e;
    }

    /** Spawns one story encounter foe (1-based task index) preserving look, extra, scale, and tint. */
    public static net.minecraft.world.entity.Mob pilotFoe(net.minecraft.server.level.ServerPlayer p, String questId,
                                                          int task1Based, net.minecraft.world.phys.Vec3 at, float yaw, boolean showName) {
        var q = QuestCatalog.active().quest(questId);
        var task = q.tasks().get(task1Based - 1);
        var pos = net.minecraft.core.BlockPos.containing(at);
        var foe = Quests.spawnFoe(p.serverLevel(), task, q, p.getUUID(), pos);
        int y = p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.util.Mth.floor(at.x), net.minecraft.util.Mth.floor(at.z));
        foe.moveTo(at.x, y, at.z, yaw, 0);
        foe.setCustomNameVisible(showName);
        face(foe, yaw);
        return foe;
    }

    public static java.util.Optional<QuestNpc> person(net.minecraft.server.level.ServerPlayer p, String id) {
        return p.serverLevel().getEntitiesOfClass(QuestNpc.class, p.getBoundingBox().inflate(160)).stream().filter(n -> n.person().equals(id)).findFirst();
    }

    /** The same with a mission for captains, who bring their squad along. */
    public static Quest captain(net.minecraft.server.level.ServerPlayer p, String kind) {
        return scene(p, kind, QuestGen.COUNCIL + 2 * CouncilMissions.EACH * QuestGen.BANDS.length, QuestGen.DARK);
    }

    /** The same with a dark guild's job. */
    public static Quest dark(net.minecraft.server.level.ServerPlayer p, String kind) {
        return scene(p, kind, QuestGen.DARK, QuestGen.DARK + DarkJobs.first(DarkJobs.REDEMPTION));
    }

    /** The job that is up at a dark guild's board: its size, in the weakest strength. */
    public static String job(int tier) {
        int slot = QuestGen.DARK + DarkJobs.first(tier);
        return QuestGen.CHAPTER + "/" + QuestGen.id(slot, QuestGen.current(slot, QuestGen.now()));
    }

    private static Quest scene(net.minecraft.server.level.ServerPlayer p, String kind, int from, int to) {
        for (long back = 0; back < 24; back++) for (int slot = from; slot < to; slot += QuestGen.BANDS.length) {
            var q = QuestCatalog.active().quest(QuestGen.CHAPTER + "/" + QuestGen.id(slot, QuestGen.current(slot, QuestGen.now()) - back));
            for (int i = 0; i < q.tasks().size(); i++) {
                if (q.tasks().get(i).type() != QuestCatalog.TaskType.SCENE || !q.tasks().get(i).target().equals(kind)) continue;
                Quests.start(p, q);
                Quests.track(p, q.id());
                for (int j = 0; j < i; j++) Quests.advance(p, q, j, q.tasks().get(j).need());
                return q;
            }
        }
        throw new IllegalStateException("no mission with " + kind);
    }

    /** Whether the scene {@link #scene} led up to is behind {@code p}. */
    public static boolean past(net.minecraft.server.level.ServerPlayer p, Quest q, String kind) {
        if (!Quests.active(p, q.id())) return true;
        int at = Quests.current(q, Quests.progress(p, q.id()));
        for (int i = 0; i < q.tasks().size(); i++) if (q.tasks().get(i).target().equals(kind)) return at < 0 || at > i;
        return false;
    }

    /** Does what a good officer would do next in the scene round {@code p}. */
    public static void officer(net.minecraft.server.level.ServerPlayer p, Quest q, String kind) {
        for (var m : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(100), m -> !(m instanceof SceneMage))) {
            var tag = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(m);
            if (tag.hasUUID(Quests.FOE_OWNER) && tag.getUUID(Quests.FOE_OWNER).equals(p.getUUID())) m.discard();
        }
        p.setShiftKeyDown(kind.equals("accuse") || kind.equals("sneak"));
        for (var e : QuestScenes.here(p)) {
            if (e.isRemoved()) continue;
            switch (kind) {
                case "accuse" -> {
                    if (e instanceof SceneMage m && m.part == CaseFile.of(q.id()).culprit()) QuestScenes.click(p, e);
                }
                case "seal" -> {                                            // not to the knights who came along
                    if (e instanceof SceneProp) p.teleportTo(e.getX(), e.getY(), e.getZ());
                }
                case "vault" -> {
                    if (QuestScenes.ripe(p)) QuestScenes.click(p, e);
                }
                case "smuggle" -> {
                    if (e instanceof SceneProp o && o.part == 0) QuestScenes.click(p, e);
                    else if (e instanceof SceneProp) p.teleportTo(e.getX(), e.getY(), e.getZ());
                }
                case "arrest" -> {
                    if (!(e instanceof SceneMage m)) continue;
                    if (m.beaten) QuestScenes.click(p, m);
                    else m.hurt(p.damageSources().playerAttack(p), 100_000);
                }
                case "hold", "horde" -> {
                    if (e instanceof SceneProp) p.teleportTo(e.getX(), e.getY(), e.getZ());
                }
                case "escort", "rescue" -> {
                    if (!(e instanceof SceneMage)) continue;
                    QuestScenes.click(p, e);
                    int step = Quests.current(q, Quests.progress(p, q.id()));
                    var to = QuestScenes.goal(p, q, step);
                    if (to == null) continue;
                    var way = net.minecraft.world.phys.Vec3.atBottomCenterOf(to.pos()).subtract(e.position());
                    var next = e.position().add(way.scale(Math.min(1, 5 / Math.max(5, way.length()))));
                    e.teleportTo(next.x, next.y, next.z);
                    p.teleportTo(next.x + 1, next.y, next.z);
                }
                default -> {
                    if (e instanceof SceneProp) QuestScenes.click(p, e);
                }
            }
        }
    }

    /** Whether something went wrong in the mission so far. */
    public static boolean sloppy(net.minecraft.server.level.ServerPlayer p, Quest q) {
        return QuestScenes.sloppy(p, q.id());
    }
}
