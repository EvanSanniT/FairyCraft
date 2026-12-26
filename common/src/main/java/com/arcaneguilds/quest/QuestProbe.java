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
                case "escort" -> {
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
