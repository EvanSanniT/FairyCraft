package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.Exceeds;
import com.arcaneguilds.magic.IceGuard;
import com.arcaneguilds.magic.FormSlots;
import com.arcaneguilds.magic.SpellPlaytest;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * Release playtest (Evan, Dec 18): bots cast every spell in the catalog, use every power-up, every
 * travel mode and every mod item on a dedicated GameTest server, and report what each one did.
 * Run with {@code :neoforge:runPlaytestServer}. It reports instead of failing on the first problem,
 * so one run lists everything; the report lands between "===== PLAYTEST =====" markers and in
 * {@code build/playtest/report.tsv}.
 */
@GameTestHolder("arcaneguilds_playtest")
@PrefixGameTestTemplate(false)
public final class ReleasePlaytest {
    private static final int LANES = 24;
    private static final int SPACING = 80;
    private static final int WATCH = 50;
    private static final Set<Long> changedBlocks = new HashSet<>();
    private static ServerLevel auditedLevel;

    /** Called from the post-set hook so temporary writes are counted as well. */
    public static void blockChanged(ServerLevel level, BlockPos pos) {
        if (level == auditedLevel) changedBlocks.add(pos.asLong());
    }

    /**
     * {@code BUSY}: the spell again while something else keeps hitting the dummies hard, as in a real fight (a gun, a
     * spirit, a friend). {@code COPY}: a Memory Make mage takes the spell and throws it back with Memory Copy.
     */
    private enum Kind { MOVE, BUSY, COPY, POWER_UP, TRAVEL, ITEM }

    private record Task(Kind kind, String school, String id, MoveDef move) {}

    private static final class Lane {
        final int index;
        final BlockPos origin;
        Task task;
        ServerPlayer mage;
        LivingEntity target, near;
        long start, castAt, releaseAt, end;
        float targetStart, targetMin, casterStart, casterMin, manaStart, manaMin;
        long readyBefore;
        boolean formSeen, powerSeen, thrown;
        Vec3 casterPos;
        double moved;
        float healStart, healed, struck;
        boolean hit;
        final Set<String> effects = new TreeSet<>();
        final Set<Long> blockWrites = new HashSet<>();
        String note = "";
        int serial;

        Lane(int index, BlockPos origin) {
            this.index = index;
            this.origin = origin;
        }
    }

    private static final List<String> rows = new ArrayList<>();
    private static final List<String> spellRows = new ArrayList<>();
    private static int done, fails;
    /** What really failed: the run turns red for these, but not for a spell that merely missed its dummy. */
    private static final List<String> broken = new ArrayList<>();

    @GameTest(template = "empty", batch = "release-playtest", timeoutTicks = 72_000)
    public static void everySpellEveryItem(GameTestHelper helper) {
        helper.assertTrue(Boolean.getBoolean("fairycraft.playtest"), "Run via :neoforge:runPlaytestServer");
        var level = helper.getLevel();
        level.getServer().setPvpAllowed(true);
        var catalog = MagicKits.active();
        Deque<Task> tasks = plan(catalog);
        int total = tasks.size();
        LogUtils.getLogger().info("[FairyCraft playtest] {} tasks over {} lanes", total, LANES);
        rows.clear();
        spellRows.clear();
        spellRows.add("id\tcast_ok\thit\tdamage_dealt\teffects_applied\tblocks_changed\tlive_note");
        done = 0;
        fails = 0;
        broken.clear();
        rows.add(String.join("\t", "result", "kind", "school", "id", "role", "shape", "damage_def", "dealt",
                "mana", "cooldown_s", "moved", "self_hurt", "note"));

        List<Lane> lanes = new ArrayList<>();
        for (int i = 0; i < LANES; i++) {
            var origin = helper.absolutePos(new BlockPos(8 + (i % 6) * SPACING, 2, 8 + (i / 6) * SPACING));
            forceLane(level, origin, true);
            floor(level, origin);
            lanes.add(new Lane(i, origin));
        }

        auditedLevel = level;
        changedBlocks.clear();
        helper.onEachTick(() -> {
            // Consume writes from the previous server tick before changing any test fixtures.
            for (long packed : changedBlocks) {
                BlockPos pos = BlockPos.of(packed);
                for (Lane lane : lanes) {
                    if (lane.task != null && Math.abs(pos.getX() - lane.origin.getX()) < SPACING / 2
                            && Math.abs(pos.getZ() - lane.origin.getZ()) < SPACING / 2)
                        lane.blockWrites.add(packed);
                }
            }
            changedBlocks.clear();
            long now = level.getGameTime();
            boolean busy = false;
            for (Lane lane : lanes) {
                if (lane.task == null) {
                    var next = tasks.poll();
                    if (next == null) continue;
                    auditedLevel = null;
                    try {
                        begin(helper, level, lane, next, now);
                    } finally {
                        auditedLevel = level;
                    }
                }
                busy = true;
                try {
                    step(level, lane, now);
                } catch (Throwable t) {
                    lane.thrown = true;
                    lane.note = "exception: " + trace(t);
                    lane.end = now;
                }
                // Give the server tick following the last observed sample time to flush its writes.
                if (now > lane.end) {
                    auditedLevel = null;
                    try {
                        finish(level, lane);
                    } finally {
                        auditedLevel = level;
                    }
                }
            }
            if (!busy && tasks.isEmpty()) {
                String report = String.join("\n", rows) + "\n";
                try {
                    Path out = Path.of("playtest");
                    Files.createDirectories(out);
                    Files.writeString(out.resolve("report.tsv"), report);
                    Files.writeString(out.resolve("spells.tsv"), String.join("\n", spellRows) + "\n");
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException("Could not write the playtest report", e);
                }
                LogUtils.getLogger().info("\n===== PLAYTEST =====\n{}===== END PLAYTEST =====\ntasks={} fails={}",
                        report, done, fails);
                auditedLevel = null;
                for (Lane lane : lanes) forceLane(level, lane.origin, false);
                helper.assertTrue(done == total, "Every task ran (" + done + "/" + total + ")");
                helper.assertTrue(broken.isEmpty(), broken.size() + " failed: " + String.join(" / ", broken));
                helper.succeed();
            }
        });
    }

    private static Deque<Task> plan(KitCatalog catalog) {
        Deque<Task> tasks = new ArrayDeque<>();
        var moves = catalog.moves().values().stream()
                .filter(m -> catalog.isEnabled(m.school()))
                .sorted(Comparator.comparing(MoveDef::school).thenComparing(MoveDef::id)).toList();
        // -PplaytestOnly=<regex> runs only the matching ids, to look at a few again.
        String only = System.getProperty("fairycraft.playtestOnly", "");
        for (MoveDef m : moves) tasks.add(new Task(Kind.MOVE, m.school(), m.id(), m));
        for (MoveDef m : moves) if (shouldHit(m)) tasks.add(new Task(Kind.BUSY, m.school(), m.id(), m));
        for (MoveDef m : moves)
            if (SpellPlaytest.copyable(m)) tasks.add(new Task(Kind.COPY, "arcaneguilds:memory_make", m.id(), m));
        catalog.powerUps().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            var school = catalog.enabled().keySet().stream().filter(s -> e.getValue().matches(s)).sorted().findFirst();
            school.ifPresent(s -> tasks.add(new Task(Kind.POWER_UP, s, e.getKey(), null)));
        });
        catalog.enabled().keySet().stream().sorted()
                .forEach(s -> tasks.add(new Task(Kind.TRAVEL, s, "travel", null)));
        BuiltInRegistries.ITEM.keySet().stream()
                .filter(k -> k.getNamespace().equals("arcaneguilds")).sorted()
                .forEach(k -> tasks.add(new Task(Kind.ITEM, "arcaneguilds:fire", k.toString(), null)));
        if (!only.isEmpty()) tasks.removeIf(t -> !t.id().matches(only));
        return tasks;
    }

    private static boolean shouldHit(MoveDef m) {
        return m.damage() > 0 && !m.shape().defensive() && !FormSlots.isHeldForm(m)
                && !m.behavior().flag("iced_shell", false);
    }

    private static void forceLane(ServerLevel level, BlockPos origin, boolean forced) {
        for (int cx = (origin.getX() - 16) >> 4; cx <= (origin.getX() + 16) >> 4; cx++)
            for (int cz = (origin.getZ() - 16) >> 4; cz <= (origin.getZ() + 32) >> 4; cz++)
                level.setChunkForced(cx, cz, forced);
    }

    private static void floor(ServerLevel level, BlockPos o) {
        for (int x = -5; x <= 5; x++)
            for (int z = -4; z <= 12; z++) {
                level.setBlock(o.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 0; y <= 12; y++) {
                    var p = o.offset(x, y, z);
                    if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
            }
    }

    private static ServerPlayer mage(GameTestHelper helper, School school, BlockPos origin) {
        // A real connected player (like MagicTrainingTests), so Casting's server tick advances its casts.
        var player = MagicTrainingTests.survivalPlayer(helper);
        player.moveTo(Vec3.atBottomCenterOf(origin));
        player.setNoGravity(true);
        player.setHealth(player.getMaxHealth());
        var magic = Casting.state(player);
        magic.setProgress(100, Long.MAX_VALUE, 5);
        magic.rebind(school);
        magic.regen(magic.maxMana());
        ModNetwork.claim(player);
        return player;
    }

    private static void begin(GameTestHelper helper, ServerLevel level, Lane lane, Task task, long now) {
        lane.task = task;
        lane.serial++;
        lane.note = "";
        lane.blockWrites.clear();
        lane.effects.clear();
        lane.hit = false;
        lane.healed = 0;
        lane.struck = 0;
        lane.thrown = false;
        lane.formSeen = false;
        lane.powerSeen = false;
        clearSpells(level, lane.origin);
        var school = School.find(task.school());
        lane.mage = mage(helper, school == null ? School.FIRE : school, lane.origin);
        if (lane.target != null) { lane.target.discard(); lane.target = null; }
        if (lane.near != null) { lane.near.discard(); lane.near = null; }
        var farCow = EntityType.COW.create(level);
        farCow.setNoAi(true);
        farCow.addTag("fc_playtest_target");
        farCow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
        level.addFreshEntity(farCow);
        lane.target = farCow;
        var nearCow = EntityType.COW.create(level);
        nearCow.setNoAi(true);
        nearCow.addTag("fc_playtest_target");
        nearCow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
        level.addFreshEntity(nearCow);
        lane.near = nearCow;
        // A second dummy 2.5 blocks ahead and 1.5 to the side, for melee strikes and bursts around the caster.
        lane.near.setNoGravity(true);
        lane.near.moveTo(lane.origin.getX() + 2.0, lane.origin.getY(), lane.origin.getZ() + 3.0);
        lane.near.setDeltaMovement(Vec3.ZERO);
        lane.near.setHealth(lane.near.getMaxHealth());
        lane.near.removeAllEffects();
        lane.near.clearFire();
        lane.target.setNoGravity(true);
        // Powered up, the mage casts the first spell on their bar, so the dummy stands where that one reaches.
        MoveDef aimed = task.kind() == Kind.POWER_UP ? SpellPlaytest.firstPowered(lane.mage, task.id()) : task.move();
        double distance = aimed == null ? 6 : SpellPlaytest.targetDistance(aimed);
        lane.target.moveTo(Vec3.atBottomCenterOf(lane.origin).add(0, 0, distance));
        lane.target.setDeltaMovement(Vec3.ZERO);
        lane.target.setHealth(lane.target.getMaxHealth());
        lane.target.removeAllEffects();
        lane.target.clearFire();
        lane.mage.lookAt(EntityAnchorArgument.Anchor.EYES, aim(lane).getBoundingBox().getCenter());
        MoveDef move = task.move();
        if (move != null && move.behavior().num("heal_hp", 0) > 0) {
            if (move.damage() <= 0) {
                var board = level.getScoreboard();
                var team = board.getPlayerTeam("fcAuditAllies");
                if (team == null) team = board.addPlayerTeam("fcAuditAllies");
                board.addPlayerToTeam(lane.mage.getScoreboardName(), team);
                board.addPlayerToTeam(lane.target.getScoreboardName(), team);
                lane.target.setHealth(lane.target.getMaxHealth() - 24);
            }
            lane.mage.setHealth(lane.mage.getMaxHealth() * 0.5f);
        }
        int lead = move == null || task.kind() == Kind.COPY ? 5 : SpellPlaytest.prepare(lane.mage, move);
        lane.start = now;
        lane.castAt = now + lead;
        lane.releaseAt = move != null && move.charge() ? lane.castAt + IceGuard.CHARGE_TICKS + 1 : -1;
        lane.end = lane.castAt + (move == null ? WATCH : SpellPlaytest.observeTicks(move))
                + (task.kind() == Kind.POWER_UP ? PowerUps.ERUPT_TICKS + 40 : 0);
    }

    private static void step(ServerLevel level, Lane lane, long now) {
        var p = lane.mage;
        var d = Casting.state(p);
        var task = lane.task;
        if (now == lane.castAt) {
            lane.targetStart = lane.targetMin = lane.target.getHealth() + lane.near.getHealth();
            lane.casterStart = lane.casterMin = p.getHealth();
            lane.healStart = p.getHealth() + (task.move() != null && task.move().damage() > 0 ? 0 : lane.target.getHealth());
            lane.manaStart = lane.manaMin = d.mana();
            lane.readyBefore = task.move() == null ? 0 : d.readyAt(task.move());
            lane.casterPos = p.position();
            lane.moved = 0;
            p.lookAt(EntityAnchorArgument.Anchor.EYES, aim(lane).getBoundingBox().getCenter());
            switch (task.kind()) {
                case MOVE -> SpellPlaytest.cast(p, task.move());
                case BUSY -> SpellPlaytest.cast(p, task.move());
                case COPY -> SpellPlaytest.copy(p, task.move());
                case POWER_UP -> {
                    SpellPlaytest.readyFor(p, task.id());
                    PowerUps.unlock(p, task.id());
                    if (!PowerUps.equip(p, task.id())) lane.note += "equip refused; ";
                    if (!PowerUps.toggle(p)) lane.note += "toggle refused; ";
                }
                case TRAVEL -> {
                    // The B key itself: Dragon Slayers call their Exceed with it, and Lost Magic has no movement form.
                    p.setNoGravity(false);
                    Casting.input(p, "travel");
                    var held = TravelModes.activeMode(p);
                    var exceed = Exceeds.activeExceed(p);
                    lane.powerSeen = held != null || exceed != null || p.getDeltaMovement().horizontalDistance() > 0.2;
                    if (held != null) lane.note += "holding " + held.title() + "; ";
                    if (exceed != null) lane.note += "carried by " + exceed.name() + "; ";
                }
                case ITEM -> {
                    var item = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(task.id()));
                    var stack = new ItemStack(item);
                    p.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    var result = stack.use(level, p, InteractionHand.MAIN_HAND);
                    lane.note += "use=" + result.getResult() + "; ";
                    stack.inventoryTick(level, p, p.getInventory().selected, true);
                }
            }
        }
        if (now > lane.castAt) {
            if (now == lane.releaseAt) Casting.input(p, "release");
            if (task.kind() == Kind.POWER_UP && now == lane.castAt + PowerUps.ERUPT_TICKS + 5 && PowerUps.active(p)) {
                // Fire the school's first spell while powered up, to check the power-up's hits.
                lane.powerSeen = true;
                Casting.input(p, "start1");
            }
            if (task.kind() == Kind.MOVE && task.move().form() != null && !task.move().form().isEmpty()
                    && Casting.inForm(p, task.move().id())) lane.formSeen = true;
            if (task.kind() == Kind.MOVE) observe(lane, p, task.move(), now);
            if (task.kind() == Kind.BUSY || task.kind() == Kind.COPY) for (var dummy : List.of(lane.target, lane.near)) {
                lane.struck += Math.max(0, dummy.getMaxHealth() - dummy.getHealth());
                dummy.setHealth(dummy.getMaxHealth());
                if (task.kind() == Kind.BUSY && (now - lane.castAt) % 4 == 0) {
                    dummy.invulnerableTime = 0;
                    dummy.hurt(level.damageSources().magic(), 1000);
                    dummy.setHealth(dummy.getMaxHealth());
                }
            }
            float hp = (lane.target.isAlive() ? lane.target.getHealth() : 0) + (lane.near.isAlive() ? lane.near.getHealth() : 0);
            lane.targetMin = Math.min(lane.targetMin, hp);
            lane.casterMin = Math.min(lane.casterMin, p.getHealth());
            lane.manaMin = Math.min(lane.manaMin, d.mana());
            lane.moved = Math.max(lane.moved, p.position().distanceTo(lane.casterPos));
            // Keep the target in place so later hits still land; the caster keeps any movement it made.
            lane.target.setDeltaMovement(Vec3.ZERO);
            lane.near.setDeltaMovement(Vec3.ZERO);
        }
    }

    private static LivingEntity aim(Lane lane) {
        return lane.target;
    }

    private static void observe(Lane lane, ServerPlayer mage, MoveDef move, long now) {
        var b = move.behavior();
        if (now == lane.castAt + move.windupTicks() + 6 && FormSlots.isHeldForm(move)
                && b.num("melee_damage", 0) > 0 && Casting.inForm(mage, move.id()))
            mage.attack(lane.target);
        for (LivingEntity entity : List.of(lane.target, lane.near)) {
            if (Casting.isPinned(entity)) {
                lane.effects.add("bind");
                lane.hit = true;
            }
            if (entity.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) lane.effects.add("slow");
            if (entity.getActiveEffects().stream().anyMatch(effect -> !effect.getEffect().equals(MobEffects.MOVEMENT_SPEED))
                    && !entity.isAlliedTo(mage)) lane.hit = true;
            if (entity.getDeltaMovement().horizontalDistanceSqr() > 0.0025) lane.effects.add("knockback");
        }
        if (Casting.protecting(mage, move)) lane.effects.add("shield_up");
        if (b.num("heal_hp", 0) > 0 || b.integer("restore_ticks", 0) > 0) {
            float cur = mage.getHealth() + (move.damage() > 0 ? 0 : lane.target.getHealth());
            lane.healed = Math.max(lane.healed, cur - lane.healStart);
            if (lane.healed > 0.01f) lane.effects.add("heal");
        }
    }

    private static void finish(ServerLevel level, Lane lane) {
        var task = lane.task;
        var p = lane.mage;
        String result = "PASS";
        float dealt = lane.targetStart - lane.targetMin;
        float mana = lane.manaStart - lane.manaMin;
        float selfHurt = lane.casterStart - lane.casterMin;
        double cooldown = 0;
        String role = "", shape = "", dmgDef = "";
        StringBuilder note = new StringBuilder(lane.note);
        int changed = lane.blockWrites.size();
        if (changed > 0) {
            result = "FAIL";
            note.append("changed ").append(changed).append(" blocks; ");
        }
        boolean castOk = false;
        if (lane.thrown) result = "FAIL";
        else if (task.kind() == Kind.MOVE) {
            var m = task.move();
            var d = Casting.state(p);
            role = String.valueOf(m.role());
            shape = String.valueOf(m.shape());
            dmgDef = String.format(Locale.ROOT, "%.1f", m.damage());
            long ready = d.readyAt(m);
            cooldown = ready > lane.readyBefore ? (ready - lane.castAt) / 20.0 : 0;
            castOk = ready > lane.readyBefore;
            if (!castOk) {
                result = "FAIL";
                note.append("did not cast (no mana spent, no cooldown); ");
            } else if (shouldHit(m) && dealt <= 0 && changed == 0) {
                result = "WARN";
                note.append("cast but dealt no damage; ");
            }
        } else if (task.kind() == Kind.BUSY || task.kind() == Kind.COPY) {
            dealt = lane.struck;
            if (shouldHit(task.move()) && dealt <= 0) {
                result = "WARN";
                note.append(task.kind() == Kind.BUSY ? "swallowed by the other hits; " : "the copy dealt no damage; ");
            }
        } else if (task.kind() == Kind.POWER_UP) {
            if (!MagicKits.active().powerUps().get(task.id()).locked().isEmpty()) {
                // Kept shut on purpose until its story part is out (Fire Dragon King Mode): it must NOT start.
                result = lane.powerSeen ? "FAIL" : "LOCKED";
                note.append(lane.powerSeen ? "opened although it is locked; " : "still locked, as planned; ");
            } else if (!lane.powerSeen) {
                result = "FAIL";
                note.append("power-up never became active; ");
            } else if (dealt <= 0) {
                result = "WARN";
                note.append("spell while powered up did not hurt the dummy; ");
            }
        } else if (task.kind() == Kind.TRAVEL) {
            // A bot sends no movement packets, so a push or a held form counts by its start; only a blink moves it here.
            if (Exceeds.forSchool(task.school()) == null && TravelModes.modeFor(task.school()) == null) {
                result = lane.powerSeen ? "FAIL" : "NONE";
                note.append("no movement form, as planned; ");
            } else if (mana <= 0 || !lane.powerSeen && lane.moved < 0.5) {
                result = "WARN";
                note.append("the travel key did nothing; ");
            }
        }
        if (selfHurt > 0.5f) note.append(String.format(Locale.ROOT, "caster lost %.1f HP; ", selfHurt));
        if (!result.equals("PASS") && !result.equals("LOCKED") && !result.equals("NONE")) fails++;
        if (result.equals("FAIL")) broken.add(task.id() + ": " + note.toString().trim());
        done++;
        rows.add(String.join("\t", result, task.kind().name(), task.school().replace("arcaneguilds:", ""),
                task.id().replace("arcaneguilds:", ""), role, shape, dmgDef,
                String.format(Locale.ROOT, "%.1f", dealt), String.format(Locale.ROOT, "%.1f", mana),
                String.format(Locale.ROOT, "%.2f", cooldown), String.format(Locale.ROOT, "%.1f", lane.moved),
                String.format(Locale.ROOT, "%.1f", selfHurt), note.toString().trim()));
        if (task.kind() == Kind.MOVE) {
            String detail = note.toString().strip().replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
            spellRows.add(String.join("\t", task.id(), Boolean.toString(castOk),
                    Boolean.toString(lane.hit || dealt > 0.01f),
                    String.format(Locale.ROOT, "%.2f", Math.max(0, dealt)), String.join(";", lane.effects),
                    Integer.toString(changed), detail));
        }
        var board = level.getScoreboard();
        board.removePlayerFromTeam(p.getScoreboardName());
        if (lane.target != null) {
            board.removePlayerFromTeam(lane.target.getScoreboardName());
            lane.target.discard();
            lane.target = null;
        }
        if (lane.near != null) {
            lane.near.discard();
            lane.near = null;
        }
        try {
            Casting.clear(p);
            PowerUps.stop(p, false);
        } catch (Throwable ignored) {
        }
        level.getServer().getPlayerList().remove(p);
        clearSpells(level, lane.origin);
        floor(level, lane.origin);
        lane.task = null;
        lane.mage = null;
    }

    private static void clearSpells(ServerLevel level, BlockPos o) {
        for (Entity e : level.getEntities((Entity) null, new AABB(o).inflate(20, 16, 34),
                e -> !(e instanceof ServerPlayer) && !e.getTags().contains("fc_playtest_target")))
            e.discard();
    }

    private static String trace(Throwable t) {
        var sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        String[] lines = sw.toString().split("\n");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < Math.min(4, lines.length); i++) out.append(lines[i].trim()).append(" | ");
        return out.toString().replace('\t', ' ');
    }
}
