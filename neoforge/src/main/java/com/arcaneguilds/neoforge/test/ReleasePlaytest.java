package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.IceGuard;
import com.arcaneguilds.magic.ItemKits;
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
    private static final int SPACING = 48;
    private static final int TARGET_Z = 6;
    private static final int WATCH = 50;

    private enum Kind { MOVE, POWER_UP, TRAVEL, ITEM }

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
        String note = "";
        int serial;

        Lane(int index, BlockPos origin) {
            this.index = index;
            this.origin = origin;
        }
    }

    private static final List<String> rows = new ArrayList<>();
    private static int done, fails;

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
        done = 0;
        fails = 0;
        rows.add(String.join("\t", "result", "kind", "school", "id", "role", "shape", "damage_def", "dealt",
                "mana", "cooldown_s", "moved", "self_hurt", "note"));

        List<Lane> lanes = new ArrayList<>();
        for (int i = 0; i < LANES; i++) {
            var origin = helper.absolutePos(new BlockPos(8 + (i % 6) * SPACING, 2, 8 + (i / 6) * SPACING));
            for (int cx = (origin.getX() - 16) >> 4; cx <= (origin.getX() + 16) >> 4; cx++)
                for (int cz = (origin.getZ() - 16) >> 4; cz <= (origin.getZ() + 32) >> 4; cz++)
                    level.setChunkForced(cx, cz, true);
            floor(level, origin);
            lanes.add(new Lane(i, origin));
        }

        helper.onEachTick(() -> {
            long now = level.getGameTime();
            boolean busy = false;
            for (Lane lane : lanes) {
                if (lane.task == null) {
                    var next = tasks.poll();
                    if (next == null) continue;
                    begin(helper, level, catalog, lane, next, now);
                }
                busy = true;
                try {
                    step(level, catalog, lane, now);
                } catch (Throwable t) {
                    lane.thrown = true;
                    lane.note = "exception: " + trace(t);
                    lane.end = now;
                }
                if (now >= lane.end) finish(level, lane);
            }
            if (!busy && tasks.isEmpty()) {
                String report = String.join("\n", rows) + "\n";
                try {
                    Path out = Path.of("playtest");
                    Files.createDirectories(out);
                    Files.writeString(out.resolve("report.tsv"), report);
                } catch (Exception e) {
                    LogUtils.getLogger().warn("[FairyCraft playtest] could not write the report", e);
                }
                LogUtils.getLogger().info("\n===== PLAYTEST =====\n{}===== END PLAYTEST =====\ntasks={} fails={}",
                        report, done, fails);
                for (Lane lane : lanes)
                    for (int cx = (lane.origin.getX() - 16) >> 4; cx <= (lane.origin.getX() + 16) >> 4; cx++)
                        for (int cz = (lane.origin.getZ() - 16) >> 4; cz <= (lane.origin.getZ() + 32) >> 4; cz++)
                            level.setChunkForced(cx, cz, false);
                helper.assertTrue(done == total, "Every task ran (" + done + "/" + total + ")");
                helper.succeed();
            }
        });
    }

    private static Deque<Task> plan(KitCatalog catalog) {
        Deque<Task> tasks = new ArrayDeque<>();
        var moves = catalog.moves().values().stream()
                .filter(m -> catalog.isEnabled(m.school()))
                .sorted(Comparator.comparing(MoveDef::school).thenComparing(MoveDef::id)).toList();
        for (MoveDef m : moves) tasks.add(new Task(Kind.MOVE, m.school(), m.id(), m));
        catalog.powerUps().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            var school = catalog.enabled().keySet().stream().filter(s -> e.getValue().matches(s)).sorted().findFirst();
            school.ifPresent(s -> tasks.add(new Task(Kind.POWER_UP, s, e.getKey(), null)));
        });
        catalog.enabled().keySet().stream().sorted()
                .forEach(s -> tasks.add(new Task(Kind.TRAVEL, s, "travel", null)));
        BuiltInRegistries.ITEM.keySet().stream()
                .filter(k -> k.getNamespace().equals("arcaneguilds")).sorted()
                .forEach(k -> tasks.add(new Task(Kind.ITEM, "arcaneguilds:fire", k.toString(), null)));
        return tasks;
    }

    private static void floor(ServerLevel level, BlockPos o) {
        for (int x = -10; x <= 10; x++)
            for (int z = -6; z <= 24; z++) {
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

    private static void equipFocus(ServerPlayer p, MoveDef m) {
        if (m == null || m.focusPaths().isEmpty() || m.inventoryFocus()) return;
        String focus = m.focusPaths().getFirst();
        var item = ModRegistry.FOCI.get(focus);
        if (item == null) return;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item.get())) {
                var old = inv.getItem(inv.selected);
                inv.setItem(inv.selected, inv.getItem(i));
                inv.setItem(i, old);
                return;
            }
        }
    }

    private static void begin(GameTestHelper helper, ServerLevel level, KitCatalog catalog, Lane lane, Task task, long now) {
        lane.task = task;
        lane.serial++;
        lane.note = "";
        lane.thrown = false;
        lane.formSeen = false;
        lane.powerSeen = false;
        clearSpells(level, lane.origin);
        var school = School.find(task.school());
        lane.mage = mage(helper, school == null ? School.FIRE : school, lane.origin);
        if (lane.target == null || !lane.target.isAlive()) {
            var cow = EntityType.COW.create(level);
            cow.setNoAi(true);
            cow.addTag("fc_playtest_target");
            cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
            cow.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            level.addFreshEntity(cow);
            lane.target = cow;
        }
        if (lane.near == null || !lane.near.isAlive()) {
            var cow = EntityType.COW.create(level);
            cow.setNoAi(true);
            cow.addTag("fc_playtest_target");
            cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
            cow.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            level.addFreshEntity(cow);
            lane.near = cow;
        }
        // A second dummy 2.5 blocks ahead and 1.5 to the side, for melee strikes and bursts around the caster.
        lane.near.setNoGravity(true);
        lane.near.moveTo(lane.origin.getX() + 2.0, lane.origin.getY(), lane.origin.getZ() + 3.0);
        lane.near.setDeltaMovement(Vec3.ZERO);
        lane.near.setHealth(lane.near.getMaxHealth());
        lane.near.removeAllEffects();
        lane.near.clearFire();
        lane.target.setNoGravity(true);
        lane.target.moveTo(Vec3.atBottomCenterOf(lane.origin.offset(0, 0, TARGET_Z)));
        lane.target.setDeltaMovement(Vec3.ZERO);
        lane.target.setHealth(lane.target.getMaxHealth());
        lane.target.removeAllEffects();
        lane.target.clearFire();
        lane.mage.lookAt(EntityAnchorArgument.Anchor.EYES, aim(lane).getBoundingBox().getCenter());
        var d = Casting.state(lane.mage);
        if (task.move() != null && ItemKits.isItemSpell(task.move())) {
            var owner = ItemKits.owner(catalog, task.move());
            if (owner != null) {
                d.setCollection(new MagicData.Collection(Map.of(), List.of(owner.id())));
                Casting.input(lane.mage, "item");
            } else lane.note = "item spell with no owning item; ";
        }
        equipFocus(lane.mage, task.move());
        lane.start = now;
        lane.castAt = now + 5;
        int windup = task.move() == null ? 0 : task.move().windupTicks();
        lane.releaseAt = task.move() != null && task.move().charge() ? lane.castAt + IceGuard.CHARGE_TICKS + 1 : -1;
        lane.end = lane.castAt + windup + WATCH + (task.kind() == Kind.POWER_UP ? PowerUps.ERUPT_TICKS + 40 : 0);
    }

    private static void step(ServerLevel level, KitCatalog catalog, Lane lane, long now) {
        var p = lane.mage;
        var d = Casting.state(p);
        var task = lane.task;
        if (now == lane.castAt) {
            lane.targetStart = lane.targetMin = lane.target.getHealth() + lane.near.getHealth();
            lane.casterStart = lane.casterMin = p.getHealth();
            lane.manaStart = lane.manaMin = d.mana();
            lane.readyBefore = task.move() == null ? 0 : d.readyAt(task.move());
            lane.casterPos = p.position();
            lane.moved = 0;
            p.lookAt(EntityAnchorArgument.Anchor.EYES, aim(lane).getBoundingBox().getCenter());
            switch (task.kind()) {
                case MOVE -> {
                    var m = task.move();
                    if (m.equals(Casting.slotDef(p, d, 1))) Casting.input(p, "start1");
                    else if (m.equals(Casting.slotDef(p, d, 2))) Casting.input(p, "start2");
                    else Casting.castPoolForTest(p, m);
                }
                case POWER_UP -> {
                    PowerUps.unlock(p, task.id());
                    if (!PowerUps.equip(p, task.id())) lane.note += "equip refused; ";
                    if (!PowerUps.toggle(p)) lane.note += "toggle refused; ";
                }
                case TRAVEL -> {
                    p.setNoGravity(false);
                    if (!TravelModes.use(p, d)) lane.note += "travel refused; ";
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

    /** Short melee strikes and cones aim at the near dummy; everything else at the one 6 blocks ahead. */
    private static LivingEntity aim(Lane lane) {
        var m = lane.task.move();
        boolean shortReach = m != null && (m.shape() == com.arcaneguilds.magic.kit.MoveShape.STRIKE
                || m.shape() == com.arcaneguilds.magic.kit.MoveShape.CONE) && m.range() < TARGET_Z;
        return shortReach ? lane.near : lane.target;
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
        int changed = blocksChanged(level, lane.origin);
        if (changed > 0) {
            result = "FAIL";
            note.append("changed ").append(changed).append(" blocks; ");
        }
        if (lane.thrown) result = "FAIL";
        else if (task.kind() == Kind.MOVE) {
            var m = task.move();
            var d = Casting.state(p);
            role = String.valueOf(m.role());
            shape = String.valueOf(m.shape());
            dmgDef = String.format(Locale.ROOT, "%.1f", m.damage());
            long ready = d.readyAt(m);
            cooldown = ready > lane.readyBefore ? (ready - lane.castAt) / 20.0 : 0;
            boolean committed = mana > 0.01f || ready > lane.readyBefore || lane.formSeen;
            boolean shouldHit = m.damage() > 0 && !m.shape().defensive() && (m.form() == null || m.form().isEmpty());
            if (!committed) {
                result = "FAIL";
                note.append("did not cast (no mana spent, no cooldown); ");
            } else if (shouldHit && dealt <= 0) {
                result = "WARN";
                note.append("cast but hurt neither dummy (2.9 and 6 blocks away); ");
            }
        } else if (task.kind() == Kind.POWER_UP) {
            if (!lane.powerSeen) {
                result = "FAIL";
                note.append("power-up never became active; ");
            } else if (dealt <= 0) {
                result = "WARN";
                note.append("spell while powered up did not hurt the dummy; ");
            }
        } else if (task.kind() == Kind.TRAVEL) {
            if (lane.moved < 0.5 && note.indexOf("refused") < 0) note.append("no movement in 2.5 s; ");
            if (note.indexOf("refused") >= 0) result = "WARN";
        }
        if (selfHurt > 0.5f) note.append(String.format(Locale.ROOT, "caster lost %.1f HP; ", selfHurt));
        if (!result.equals("PASS")) fails++;
        done++;
        rows.add(String.join("\t", result, task.kind().name(), task.school().replace("arcaneguilds:", ""),
                task.id().replace("arcaneguilds:", ""), role, shape, dmgDef,
                String.format(Locale.ROOT, "%.1f", dealt), String.format(Locale.ROOT, "%.1f", mana),
                String.format(Locale.ROOT, "%.2f", cooldown), String.format(Locale.ROOT, "%.1f", lane.moved),
                String.format(Locale.ROOT, "%.1f", selfHurt), note.toString().trim()));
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

    private static int blocksChanged(ServerLevel level, BlockPos o) {
        int changed = 0;
        for (int x = -10; x <= 10; x++)
            for (int z = -6; z <= 24; z++) {
                if (!level.getBlockState(o.offset(x, -1, z)).is(Blocks.STONE)) changed++;
                for (int y = 0; y <= 12; y++) if (!level.getBlockState(o.offset(x, y, z)).isAir()) changed++;
            }
        return changed;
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
