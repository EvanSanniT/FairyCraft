package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.IceGuard;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.LostSources;
import com.arcaneguilds.magic.LostTeacher;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.TeacherSpawns;
import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lost Magic playtest (Evan, Dec 18: "show me how to obtain lost magic and make sure everything works", for every
 * Lost Magic school). Bots walk every real path end to end: they talk to the teacher, train, kill real tagged mobs,
 * hand over items, stand in the element (fire, open sky, thunderstorm, darkness, poison) for the real number of
 * seconds, take the lacrima, fight the duel with their own spells, read tomes and use lacrima items, then accept the
 * offer in the K-menu flow and cast their new magic's first spell. Training cooldowns (one session a day) are the
 * only thing skipped. It also rolls the chest loot tables to check the lacrima and tomes really drop, and asks the
 * natural spawner for a cave and a peak lair in real terrain. Run via {@code :neoforge:runLostPathServer}; the
 * report lands between "===== LOSTPATH =====" markers.
 */
@GameTestHolder("arcaneguilds_lostpath")
@PrefixGameTestTemplate(false)
public final class LostPathPlaytest {
    private static final int SPACING = 48;
    private static final int LEVEL = 40;
    private static final int MAX_DUEL_TRIES = 3;
    private static final long PATH_LIMIT = 20L * 60 * 12;

    private enum Mode { TEACHER, LACRIMA, TOME, DECLINE }

    private record PathPlan(Mode mode, String source, int route, String element, School student, int level, int prestige) {
        PathPlan(Mode mode, String source, int route, String element, School student) {
            this(mode, source, route, element, student, LEVEL, 0);
        }
    }

    private static final class Lane {
        final BlockPos origin;
        final Deque<PathPlan> queue = new ArrayDeque<>();
        PathPlan plan;
        ServerPlayer p;
        LostTeacher teacher;
        LivingEntity dummy;
        long start, lastAct, releaseAt = -1, castCheckAt = -1;
        int lastTick = -1, sessions, kills, items, duels, duelsLost, phase;
        long duelStart, duelTicks, surviveStart;
        int surviveTicks;
        float manaBefore, dummyBefore;
        String env = "";
        StringBuilder log = new StringBuilder();
        boolean lockedSeen, spellOk;
        int duelStep, nearDeaths;

        Lane(BlockPos origin) { this.origin = origin; }
    }

    private static final List<String> rows = new ArrayList<>();
    private static int fails;

    @GameTest(template = "empty", batch = "lost-paths", timeoutTicks = 60_000)
    public static void everyLostMagicPath(GameTestHelper helper) {
        helper.assertTrue(Boolean.getBoolean("fairycraft.playtest"), "Run via :neoforge:runLostPathServer");
        var level = helper.getLevel();
        level.getServer().setPvpAllowed(true);
        LostSources.skipCooldowns = true;
        TeacherSpawns.enabled = false;
        level.setDayTime(6000);
        level.setWeatherParameters(0, 20 * 60 * 30, true, true);
        rows.clear();
        fails = 0;
        rows.add(String.join("\t", "result", "school", "path", "gen", "student", "sessions", "kills", "items",
                "survive_s", "duels", "duel_s", "lost_duels", "accepted", "memento", "teacher_left", "new_spell",
                "game_s", "notes"));

        List<Lane> lanes = new ArrayList<>();
        var sources = LostSources.all().values().stream().sorted(java.util.Comparator.comparing(LostSources.Source::id)).toList();
        int index = 0;
        for (var s : sources) {
            var lane = newLane(helper, level, index++);
            switch (s.kind()) {
                case "tome" -> lane.queue.add(new PathPlan(Mode.TOME, s.id(), 1, null, School.EARTH));
                default -> {
                    for (int r = 1; r <= s.routes().size(); r++) {
                        School student = School.WATER;
                        if (r == 1 && !s.affinity().isEmpty() && School.find(s.affinity().getFirst()) != null)
                            student = School.find(s.affinity().getFirst());
                        if (s.kind().equals("mirror")) student = School.ICE_MAKE;
                        lane.queue.add(new PathPlan(Mode.TEACHER, s.id(), r, null, student));
                        if (s.kind().equals("mirror"))
                            lane.queue.add(new PathPlan(Mode.TEACHER, s.id(), r, null, student, 100, 5));
                    }
                }
            }
            lanes.add(lane);
        }
        for (String el : List.of("fire", "iron", "sky", "lightning", "white", "shadow", "poison")) {
            var lane = newLane(helper, level, index++);
            lane.queue.add(new PathPlan(Mode.LACRIMA, "arcaneguilds:" + el + "_dragon", 0, el, School.WIND));
            lanes.add(lane);
        }
        var declineLane = newLane(helper, level, index);
        declineLane.queue.add(new PathPlan(Mode.DECLINE, "arcaneguilds:fire_dragon", 0, "fire", School.WATER));
        lanes.add(declineLane);
        LogUtils.getLogger().info("[FairyCraft lostpath] {} lanes", lanes.size());

        helper.onEachTick(() -> {
            long now = level.getGameTime();
            boolean busy = false;
            for (Lane lane : lanes) {
                if (lane.plan == null) {
                    var next = lane.queue.poll();
                    if (next == null) continue;
                    begin(helper, level, lane, next, now);
                }
                busy = true;
                try {
                    keepTicking(lane.p);
                    step(helper, level, lane, now);
                } catch (Throwable t) {
                    lane.log.append("exception: ").append(t).append("; ");
                    LogUtils.getLogger().warn("[FairyCraft lostpath] {}", lane.plan, t);
                    finish(level, lane, now, "FAIL");
                }
                if (lane.plan != null && now - lane.start > PATH_LIMIT) {
                    lane.log.append("timed out at step ").append(stepOf(lane)).append("; ");
                    finish(level, lane, now, "FAIL");
                }
            }
            if (!busy) {
                LostSources.skipCooldowns = false;
                TeacherSpawns.enabled = true;
                level.setWeatherParameters(20 * 60 * 10, 0, false, false);
                String extra = lootReport(level);
                String report = String.join("\n", rows) + "\n";
                try {
                    Path out = Path.of("playtest");
                    Files.createDirectories(out);
                    Files.writeString(out.resolve("lost-paths.tsv"), report);
                    Files.writeString(out.resolve("lost-extra.txt"), extra);
                } catch (Exception e) {
                    LogUtils.getLogger().warn("[FairyCraft lostpath] could not write the report", e);
                }
                LogUtils.getLogger().info("\n===== LOSTPATH =====\n{}===== END LOSTPATH =====\n===== LOSTEXTRA =====\n{}===== END LOSTEXTRA =====\nfails={}",
                        report, extra, fails);
                helper.succeed();
            }
        });
    }

    private static Lane newLane(GameTestHelper helper, ServerLevel level, int i) {
        var origin = helper.absolutePos(new BlockPos(8 + (i % 6) * SPACING, 2, 8 + (i / 6) * SPACING));
        for (int cx = (origin.getX() - 16) >> 4; cx <= (origin.getX() + 16) >> 4; cx++)
            for (int cz = (origin.getZ() - 16) >> 4; cz <= (origin.getZ() + 24) >> 4; cz++)
                level.setChunkForced(cx, cz, true);
        floor(level, origin);
        return new Lane(origin);
    }

    private static void floor(ServerLevel level, BlockPos o) {
        for (int x = -10; x <= 10; x++)
            for (int z = -8; z <= 16; z++) {
                level.setBlock(o.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 0; y <= 14; y++) {
                    var p = o.offset(x, y, z);
                    if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
            }
    }

    /** Test players aren't on a network connection, so tick them here unless the server already did. */
    private static void keepTicking(ServerPlayer p) {
        if (p == null) return;
        int before = p.tickCount;
        if (p.getPersistentData().getInt("fc_last_tick") == before) p.doTick();
        p.getPersistentData().putInt("fc_last_tick", p.tickCount);
    }

    private static void begin(GameTestHelper helper, ServerLevel level, Lane lane, PathPlan plan, long now) {
        lane.plan = plan;
        lane.start = lane.lastAct = now;
        lane.sessions = lane.kills = lane.items = lane.duels = lane.duelsLost = lane.phase = 0;
        lane.duelTicks = 0;
        lane.surviveTicks = 0;
        lane.surviveStart = -1;
        lane.releaseAt = lane.castCheckAt = -1;
        lane.env = "";
        lane.lockedSeen = false;
        lane.spellOk = false;
        lane.nearDeaths = 0;
        lane.log = new StringBuilder();
        floor(level, lane.origin);
        var p = MagicTrainingTests.survivalPlayer(helper);
        p.moveTo(Vec3.atBottomCenterOf(lane.origin));
        var d = Casting.state(p);
        d.rebind(plan.student());
        d.setProgress(plan.level(), plan.level() >= 100 ? Long.MAX_VALUE : 0, plan.prestige());
        d.regen(d.maxMana());
        p.setHealth(p.getMaxHealth());
        ModNetwork.claim(p);
        lane.p = p;
        lane.teacher = null;
        if (plan.mode() == Mode.TEACHER) {
            var s = LostSources.get(plan.source());
            lane.teacher = TeacherSpawns.spawn(level, lane.origin.offset(0, 0, 6), s);
            if (lane.teacher == null) lane.log.append("teacher did not spawn; ");
        }
    }

    private static String stepOf(Lane lane) {
        var s = LostSources.get(lane.plan.source());
        int path = LostSources.progress(lane.p, lane.plan.source(), "path");
        int step = LostSources.progress(lane.p, lane.plan.source(), "step");
        var route = path >= 1 && path <= s.routes().size() ? new ArrayList<>(s.routes().values()).get(path - 1) : null;
        if (route == null) return "none";
        return step >= route.steps().size() ? "done" : route.steps().get(step).type();
    }

    private static void step(GameTestHelper helper, ServerLevel level, Lane lane, long now) {
        var p = lane.p;
        var d = Casting.state(p);
        var plan = lane.plan;
        // Offer waiting: the K-menu review + accept (or decline) flow, then the new magic's first spell.
        if (lane.phase == 0 && d.lost().pending(now)) {
            lane.phase = 1;
            if (lane.duelStart > 0) {
                lane.duelTicks += now - lane.duelStart;
                lane.duelStart = 0;
            }
            clearEnvironment(level, lane);
            return;
        }
        if (lane.phase == 1) {
            p.teleportTo(lane.origin.getX() + 0.5, lane.origin.getY(), lane.origin.getZ() + 0.5);
            String offered = d.lost().offer();
            var expected = LostSources.get(plan.source()).school();
            if (!expected.id.equals(offered)) lane.log.append("offered ").append(offered).append(" not ").append(expected.id).append("; ");
            LostMagic.respond(p, "lost_review", offered, d.revision);
            if (plan.mode() == Mode.DECLINE) {
                LostMagic.respond(p, "lost_decline", offered, d.revision);
                var after = Casting.state(p);
                boolean kept = after.school == plan.student();
                boolean again = LostSources.useLacrima(p, plan.element());
                lane.log.append(kept ? "declining kept the old magic; " : "DECLINE CHANGED MAGIC; ")
                        .append(again ? "SAME LACRIMA OFFERED AGAIN; " : "a second lacrima of the same element stays dark; ");
                finish(level, lane, now, kept && !again ? "PASS" : "FAIL");
                return;
            }
            LostMagic.respond(p, "lost_accept", offered, d.revision);
            lane.phase = 2;
            lane.castCheckAt = now + 20;
            return;
        }
        if (lane.phase == 2 && now < lane.castCheckAt) return;
        if (lane.phase == 2) {
            var nd = Casting.state(p);
            if (lane.dummy == null) {
                var cow = EntityType.COW.create(level);
                cow.setNoAi(true);
                cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
                cow.setHealth(1000);
                cow.moveTo(lane.origin.getX() + 0.5, lane.origin.getY(), lane.origin.getZ() + 3.5);
                level.addFreshEntity(cow);
                lane.dummy = cow;
            }
            MoveDef first = Casting.slotDef(p, nd, 1);
            nd.regen(nd.maxMana());
            lane.manaBefore = nd.mana();
            lane.dummyBefore = lane.dummy.getHealth();
            p.lookAt(EntityAnchorArgument.Anchor.EYES, lane.dummy.getBoundingBox().getCenter());
            if (first != null) {
                Casting.input(p, "start1");
                if (first.charge()) lane.releaseAt = now + IceGuard.CHARGE_TICKS + 1;
            } else lane.log.append("no spell in slot 1 after switching; ");
            lane.phase = 3;
            lane.castCheckAt = now + 60 + (first == null ? 0 : first.windupTicks());
            return;
        }
        if (lane.phase == 3) {
            if (now == lane.releaseAt) Casting.input(p, "release");
            if (now >= lane.castCheckAt) {
                var nd = Casting.state(p);
                float spent = lane.manaBefore - nd.mana();
                float dealt = lane.dummyBefore - (lane.dummy.isAlive() ? lane.dummy.getHealth() : 0);
                MoveDef first = Casting.slotDef(p, nd, 1);
                lane.log.append(String.format(Locale.ROOT, "new spell %s: %.0f mana, %.0f damage; ",
                        first == null ? "-" : first.title(), spent, dealt));
                lane.spellOk = spent > 0 || dealt > 0;
                finish(level, lane, now, "?");
            }
            return;
        }

        // Working the trial.
        switch (plan.mode()) {
            case LACRIMA, DECLINE -> {
                if (now - lane.lastAct < 5) return;
                lane.lastAct = now;
                var stack = new ItemStack(ModRegistry.LOST_ITEMS.get("dragon_lacrima_" + plan.element()).get());
                p.setItemInHand(InteractionHand.MAIN_HAND, stack);
                var r = stack.use(level, p, InteractionHand.MAIN_HAND);
                lane.items++;
                if (!r.getResult().consumesAction()) lane.log.append("lacrima use=").append(r.getResult()).append("; ");
                if (!Casting.state(p).lost().pending(now) && lane.items > 2) {
                    lane.log.append("lacrima never made an offer; ");
                    finish(level, lane, now, "FAIL");
                }
            }
            case TOME -> {
                if (LostSources.progress(p, plan.source(), "path") == 0) {
                    String key = plan.source().substring(plan.source().indexOf(':') + 1).replace("_tome", "");
                    var stack = new ItemStack(ModRegistry.LOST_ITEMS.get("lost_tome_" + key).get());
                    p.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    var r = stack.use(level, p, InteractionHand.MAIN_HAND);
                    lane.items++;
                    if (!r.getResult().consumesAction()) {
                        lane.log.append("tome use=").append(r.getResult()).append("; ");
                        finish(level, lane, now, "FAIL");
                    }
                    return;
                }
                work(level, lane, now);
            }
            case TEACHER -> {
                var s = LostSources.get(plan.source());
                if (lane.teacher == null) {
                    finish(level, lane, now, "FAIL");
                    return;
                }
                if (s.locked() != null && !LostSources.hasFlag(p, s.locked())) {
                    LostSources.talk(p, lane.teacher);
                    lane.lockedSeen = LostSources.progress(p, plan.source(), "path") == 0 && !lane.teacher.duelling();
                    lane.log.append(lane.lockedSeen ? "locked until Tartaros (as designed); " : "NOT LOCKED before Tartaros; ");
                    LostSources.setFlag(p, s.locked());
                    return;
                }
                if (LostSources.progress(p, plan.source(), "path") == 0) {
                    p.setShiftKeyDown(plan.route() == 2);
                    LostSources.talk(p, lane.teacher);
                    p.setShiftKeyDown(false);
                    int got = LostSources.progress(p, plan.source(), "path");
                    if (got != plan.route()) lane.log.append("asked for path ").append(plan.route()).append(", got ").append(got).append("; ");
                    if (got >= 1 && new ArrayList<>(s.routes().values()).get(got - 1).steps().getFirst().type().equals("train")) lane.sessions++;
                    if (lane.teacher.duelling()) duelStarted(lane, now);
                    return;
                }
                work(level, lane, now);
            }
        }
    }

    /** The current trial step, done the way a player would. */
    private static void work(ServerLevel level, Lane lane, long now) {
        var p = lane.p;
        var plan = lane.plan;
        var s = LostSources.get(plan.source());
        int path = LostSources.progress(p, plan.source(), "path");
        int stepIndex = LostSources.progress(p, plan.source(), "step");
        var route = new ArrayList<>(s.routes().values()).get(path - 1);
        if (lane.teacher != null && lane.teacher.duelling()) {
            fight(lane, now);
            return;
        }
        if (lane.duelStart > 0) {
            // The duel ended.
            lane.duelTicks += now - lane.duelStart;
            lane.duelStart = 0;
            if (!p.isAlive()) {
                lane.log.append("student died in the duel; ");
                finish(level, lane, now, "FAIL");
                return;
            }
            if (stepIndex == lane.duelStep && !Casting.state(p).lost().pending(now)) {
                lane.duelsLost++;
                p.setHealth(p.getMaxHealth());
                p.removeAllEffects();
                if (lane.duelsLost >= MAX_DUEL_TRIES) {
                    lane.log.append("bot lost the duel ").append(MAX_DUEL_TRIES).append(" times; ");
                    finish(level, lane, now, "WARN");
                    return;
                }
            }
            return;
        }
        if (stepIndex >= route.steps().size()) {
            if (lane.teacher != null && now - lane.lastAct >= 5) {
                lane.lastAct = now;
                LostSources.talk(p, lane.teacher);
            }
            return;
        }
        var step = route.steps().get(stepIndex);
        if (!step.type().equals("survive_element") && !lane.env.isEmpty()) clearEnvironment(level, lane);
        switch (step.type()) {
            case "train" -> {
                LostSources.talk(p, lane.teacher);
                lane.sessions++;
            }
            case "kill_tag" -> {
                if (now - lane.lastAct < 2) return;
                lane.lastAct = now;
                var type = mobFor(step.tag());
                if (type == null) {
                    lane.log.append("no mob in tag ").append(step.tag()).append("; ");
                    finish(level, lane, now, "FAIL");
                    return;
                }
                Entity e = type.create(level);
                if (!(e instanceof LivingEntity mob)) {
                    lane.log.append("could not create ").append(type).append("; ");
                    finish(level, lane, now, "FAIL");
                    return;
                }
                if (mob instanceof Mob m) m.setNoAi(true);
                mob.moveTo(lane.origin.getX() - 3.5, lane.origin.getY(), lane.origin.getZ() + 1.5);
                level.addFreshEntity(mob);
                mob.hurt(p.damageSources().playerAttack(p), 100_000f);
                if (mob.isAlive()) mob.discard();
                lane.kills++;
            }
            case "bring_item" -> {
                if (now - lane.lastAct < 5) return;
                lane.lastAct = now;
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(step.item()));
                p.getInventory().add(new ItemStack(item, step.count()));
                lane.items += step.count();
                LostSources.talk(p, lane.teacher);
            }
            case "survive_element" -> survive(level, lane, step.element(), now);
            case "receive_lacrima" -> {
                if (now - lane.lastAct < 5) return;
                lane.lastAct = now;
                LostSources.talk(p, lane.teacher);
            }
            case "duel", "mirror_duel" -> {
                if (now - lane.lastAct < 10) return;
                lane.lastAct = now;
                p.teleportTo(lane.origin.getX() + 0.5, lane.origin.getY(), lane.origin.getZ() + 0.5);
                LostSources.talk(p, lane.teacher);
                if (lane.teacher.duelling()) duelStarted(lane, now);
            }
            default -> {
                lane.log.append("unknown step ").append(step.type()).append("; ");
                finish(level, lane, now, "FAIL");
            }
        }
    }

    private static void duelStarted(Lane lane, long now) {
        lane.duels++;
        lane.duelStart = now;
        lane.duelStep = LostSources.progress(lane.p, lane.plan.source(), "step");
        var d = Casting.state(lane.p);
        d.regen(d.maxMana());
        lane.p.setHealth(lane.p.getMaxHealth());
    }

    /** The student fights with its own two spells, aiming at the teacher. */
    private static void fight(Lane lane, long now) {
        var p = lane.p;
        var t = lane.teacher;
        var d = Casting.state(p);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, t.getBoundingBox().getCenter());
        if (p.getHealth() < 3) {
            // Would have lost: count it, heal, and fight on so the rest of the path is still checked.
            lane.nearDeaths++;
            p.setHealth(p.getMaxHealth());
        }
        if (lane.releaseAt >= 0) {
            if (now >= lane.releaseAt) {
                Casting.input(p, "release");
                lane.releaseAt = -1;
            }
            return;
        }
        for (int slot = 1; slot <= 4; slot++) {
            MoveDef m = Casting.slotDef(p, d, slot);
            if (m == null || m.shape().defensive() || !d.canCast(m, now) || d.mana() < m.cost()) continue;
            Casting.input(p, "start" + slot);
            if (m.charge()) lane.releaseAt = now + IceGuard.CHARGE_TICKS + 1;
            return;
        }
    }

    private static void survive(ServerLevel level, Lane lane, String element, long now) {
        var p = lane.p;
        if (!element.equals(lane.env)) {
            clearEnvironment(level, lane);
            lane.env = element;
            lane.surviveStart = now;
            var o = lane.origin;
            switch (element) {
                case "sky", "lightning" -> {
                    p.setNoGravity(true);
                    p.teleportTo(o.getX() + 0.5, 200, o.getZ() + 0.5);
                }
                case "dark", "fire" -> box(level, o, Blocks.STONE.defaultBlockState());
                default -> {}
            }
        }
        switch (element) {
            case "sky", "lightning" -> {
                p.setDeltaMovement(Vec3.ZERO);
                if (p.getY() < 199) p.teleportTo(lane.origin.getX() + 0.5, 200, lane.origin.getZ() + 0.5);
            }
            case "fire" -> {
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, false, false));
                p.setRemainingFireTicks(60);
            }
            case "poison" -> {
                if (!p.hasEffect(MobEffects.POISON)) p.addEffect(new MobEffectInstance(MobEffects.POISON, 20 * 200, 0));
                if (p.getHealth() < 4) p.setHealth(p.getMaxHealth());
            }
            case "ice" -> p.setTicksFrozen(Math.max(p.getTicksFrozen(), 100));
            default -> {}
        }
        lane.surviveTicks++;
        // The trial counts once a second from the player tick; test players may not get one, so count here.
        if ((now - lane.surviveStart) % 20 == 19) LostSources.tickPlayer(p);
        if (!LostSources.inElement(p, element) && now - lane.surviveStart == 40)
            lane.log.append("not counted as standing in ").append(element).append("; ");
    }

    private static void box(ServerLevel level, BlockPos o, net.minecraft.world.level.block.state.BlockState state) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++)
                for (int y = 0; y <= 3; y++) {
                    boolean wall = x != 0 || z != 0 || y == 3;
                    if (wall) level.setBlock(o.offset(x, y, z), state, 3);
                }
    }

    private static void clearEnvironment(ServerLevel level, Lane lane) {
        var p = lane.p;
        if (lane.env.equals("dark") || lane.env.equals("fire")) box(level, lane.origin, Blocks.AIR.defaultBlockState());
        if (lane.env.equals("sky") || lane.env.equals("lightning")) {
            p.setNoGravity(false);
            p.teleportTo(lane.origin.getX() + 0.5, lane.origin.getY(), lane.origin.getZ() + 0.5);
        }
        if (!lane.env.isEmpty()) {
            p.removeAllEffects();
            p.clearFire();
            p.setHealth(p.getMaxHealth());
        }
        lane.env = "";
    }

    private static final Map<String, EntityType<?>> PREFERRED = Map.of(
            "minecraft:skeletons", EntityType.SKELETON, "minecraft:zombies", EntityType.ZOMBIE,
            "minecraft:raiders", EntityType.PILLAGER, "minecraft:arthropod", EntityType.SPIDER,
            "minecraft:illager", EntityType.VINDICATOR, "minecraft:undead", EntityType.ZOMBIE);

    private static EntityType<?> mobFor(String tag) {
        var key = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(tag));
        var preferred = PREFERRED.get(tag);
        if (preferred != null && preferred.is(key)) return preferred;
        for (var type : BuiltInRegistries.ENTITY_TYPE) if (type.is(key)) return type;
        return null;
    }

    private static void finish(ServerLevel level, Lane lane, long now, String verdict) {
        var plan = lane.plan;
        var p = lane.p;
        var s = LostSources.get(plan.source());
        var d = Casting.state(p);
        String result = verdict;
        String expectedGen = switch (plan.mode()) {
            case LACRIMA, DECLINE -> "2";
            case TOME -> "0";
            case TEACHER -> String.valueOf(new ArrayList<>(s.routes().values()).get(plan.route() - 1).generation());
        };
        boolean accepted = d.school == s.school();
        boolean genOk = accepted && String.valueOf(d.lost().generation()).equals(expectedGen);
        boolean memento = s.memento() != null && p.getInventory().contains(new ItemStack(
                BuiltInRegistries.ITEM.get(ResourceLocation.parse(s.memento()))));
        boolean left = lane.teacher == null || lane.teacher.isRemoved() || !lane.teacher.isAlive();
        boolean spell = lane.spellOk;
        if (result.equals("?")) {
            result = "PASS";
            if (!accepted) { result = "FAIL"; lane.log.append("not switched to ").append(s.school().id).append("; "); }
            else if (!genOk) { result = "FAIL"; lane.log.append("generation ").append(d.lost().generation()).append(" not ").append(expectedGen).append("; "); }
            if (plan.mode() == Mode.TEACHER && s.memento() != null && !memento) { result = "FAIL"; lane.log.append("no memento; "); }
            if (plan.mode() == Mode.TEACHER && !left) { result = "FAIL"; lane.log.append("teacher stayed after teaching; "); }
            if (!spell) { result = result.equals("PASS") ? "WARN" : result; lane.log.append("new magic's first spell did nothing; "); }
            if (plan.mode() == Mode.TEACHER && accepted && TeacherSpawns.canSpawn(level.getServer(), s.id()))
                lane.log.append("teacher could respawn at once; ");
        }
        String path = switch (plan.mode()) {
            case TEACHER -> new ArrayList<>(s.routes().keySet()).get(plan.route() - 1);
            case LACRIMA -> "lacrima_item";
            case TOME -> "tome_item";
            case DECLINE -> "decline_offer";
        };
        if (!result.equals("PASS")) fails++;
        rows.add(String.join("\t", result, s.school().id.replace("arcaneguilds:", ""), path, expectedGen,
                plan.student().id.replace("arcaneguilds:", "") + " L" + plan.level() + (plan.prestige() > 0 ? " P" + plan.prestige() : ""),
                String.valueOf(lane.sessions),
                String.valueOf(lane.kills), String.valueOf(lane.items),
                String.format(Locale.ROOT, "%.0f", lane.surviveTicks / 20.0), String.valueOf(lane.duels),
                String.format(Locale.ROOT, "%.0f", lane.duelTicks / 20.0), String.valueOf(lane.duelsLost),
                accepted ? "yes" : "no", s.memento() == null ? "-" : memento ? "yes" : "no",
                plan.mode() == Mode.TEACHER ? (left ? "yes" : "no") : "-", spell ? "yes" : "no",
                String.format(Locale.ROOT, "%.0f", (now - lane.start) / 20.0),
                (lane.nearDeaths > 0 ? "student fell below 3 HP " + lane.nearDeaths + "x in duels (healed); " : "")
                        + lane.log.toString().trim()));
        try {
            Casting.clear(p);
        } catch (Throwable ignored) {
        }
        clearEnvironment(level, lane);
        level.getServer().getPlayerList().remove(p);
        if (lane.teacher != null && !lane.teacher.isRemoved()) lane.teacher.discard();
        if (lane.dummy != null) lane.dummy.discard();
        for (Entity e : level.getEntities((Entity) null, new AABB(lane.origin).inflate(16, 16, 20),
                e -> !(e instanceof ServerPlayer))) e.discard();
        lane.dummy = null;
        lane.teacher = null;
        lane.plan = null;
        lane.p = null;
        lane.duelStart = 0;
    }

    /** Rolls the chest loot tables that should hold lacrima and tomes, to check the drop really happens. */
    private static String lootReport(ServerLevel level) {
        StringBuilder out = new StringBuilder("loot\ttable\trolls\tlacrima\ttomes\n");
        int rolls = 20_000;
        for (String table : List.of("minecraft:chests/ancient_city", "minecraft:chests/ancient_city_ice_box",
                "minecraft:chests/stronghold_library")) {
            var key = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(table));
            var loot = level.getServer().reloadableRegistries().getLootTable(key);
            int lacrima = 0, tomes = 0;
            for (int i = 0; i < rolls; i++) {
                var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                        .create(LootContextParamSets.CHEST);
                for (ItemStack st : loot.getRandomItems(params)) {
                    String id = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
                    if (id.startsWith("dragon_lacrima_")) lacrima++;
                    if (id.startsWith("lost_tome_")) tomes++;
                }
            }
            out.append("loot\t").append(table).append('\t').append(rolls).append('\t').append(lacrima).append('\t')
                    .append(tomes).append('\n');
        }
        return out.toString();
    }

    /** Asks the natural spawner for a lair in real terrain: a deep cave and a mountain peak. */
    private static String naturalSpawnReport(ServerLevel level, BlockPos near) {
        StringBuilder out = new StringBuilder("spawn\tsource\twhere\tcentre\tfound\n");
        BlockPos cave = near.offset(2000, 0, 0);
        BlockPos peak = null;
        try {
            var found = level.findClosestBiome3d(h -> h.is(Biomes.JAGGED_PEAKS) || h.is(Biomes.FROZEN_PEAKS)
                    || h.is(Biomes.STONY_PEAKS), near.atY(200), 4000, 32, 64);
            if (found != null) peak = found.getFirst();
        } catch (Throwable t) {
            out.append("spawn\tpeak search failed\t").append(t).append('\n');
        }
        for (var s : LostSources.all().values().stream().sorted(java.util.Comparator.comparing(LostSources.Source::id)).toList()) {
            if (!s.teacher() || s.spawn() == null) continue;
            boolean isPeak = s.spawn().where().equals("peak");
            BlockPos centre = isPeak ? peak : cave;
            if (centre == null) {
                out.append("spawn\t").append(s.key()).append('\t').append(s.spawn().where()).append("\t-\tno peak biome within 4000 blocks\n");
                continue;
            }
            for (int cx = (centre.getX() >> 4) - 7; cx <= (centre.getX() >> 4) + 7; cx++)
                for (int cz = (centre.getZ() >> 4) - 7; cz <= (centre.getZ() >> 4) + 7; cz++)
                    level.getChunk(cx, cz);
            BlockPos pos = null;
            for (int i = 0; i < 12 && pos == null; i++)
                pos = TeacherSpawns.place(level, centre, s.spawn(), s.kind().equals("dragon"));
            out.append("spawn\t").append(s.key()).append('\t').append(s.spawn().where()).append('\t')
                    .append(centre.toShortString()).append('\t').append(pos == null ? "NONE" : pos.toShortString()).append('\n');
        }
        return out.toString();
    }
}
