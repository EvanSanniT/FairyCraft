package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.School;
import com.arcaneguilds.staff.StaffSetups;
import com.arcaneguilds.world.tartaros.GateBossRules;
import com.arcaneguilds.world.tartaros.GateBosses;
import com.arcaneguilds.world.tartaros.GateDemon;
import com.arcaneguilds.world.tartaros.Tartaros;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * How long Tartaros's demons last against maxed parties. Bots cast without a pause and can't be hurt, so a real party,
 * which has to dodge, takes longer. {@code ./gradlew :neoforge:runFightPlaytestServer -Praid=true} writes
 * {@code raid-playtest.md} in {@code neoforge/build/fight-playtest}.
 */
@GameTestHolder("arcaneguilds_raid")
@PrefixGameTestTemplate(false)
public final class RaidPlaytest {
    private static final int MOST_TICKS = 20 * 60 * 5;      // a longer fight is cut here and its end worked out from the health left
    private static final int[][] FIGHTS = {{GateBossRules.NECRO, 4}, {GateBossRules.BOMB, 4}, {GateBossRules.KING, 4},
            {GateBossRules.BOMB, 6}, {GateBossRules.KING, 6}, {GateBossRules.BOMB, 2}};
    private static final List<School> SCHOOLS = List.of(School.FIRE_DRAGON_SLAYER, School.SWORD_MAGIC, School.WATER,
            School.LIGHTNING, School.ICE_MAKE, School.WIND);

    /** Open ground near {@code angle} round the demon's spot, with a clear view of it. */
    private static Vec3 open(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer p,
                             net.minecraft.core.BlockPos centre, double angle, double r) {
        Vec3 eye = centre.getBottomCenter().add(0, 1.6, 0);
        for (int n = 0; n < 160; n++) {
            double a = angle + (n % 8) * .15 * (n % 2 == 0 ? 1 : -1), far = r + n / 8 % 5;
            Vec3 at = new Vec3(centre.getX() + .5 + Math.cos(a) * far, centre.getY() + 1 - n / 40, centre.getZ() + .5 + Math.sin(a) * far);
            var below = net.minecraft.core.BlockPos.containing(at).below();
            if (!level.noCollision(p.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(at))
                    || !level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) continue;
            var seen = level.clip(new net.minecraft.world.level.ClipContext(at.add(0, 1.6, 0), eye,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
            if (seen.getType() == net.minecraft.world.phys.HitResult.Type.MISS) return at;
        }
        throw new IllegalStateException("no open ground round " + centre);
    }

    /** The hardest-hitting attack spells of the mage's school, one in each slot. */
    private static void deck(net.minecraft.server.level.ServerPlayer p) {
        var catalog = com.arcaneguilds.magic.MagicKits.active();
        var magic = com.arcaneguilds.magic.Casting.state(p);
        var kit = catalog.schools().get(magic.schoolId());
        var best = java.util.stream.Stream.concat(kit.starterMoves().stream(), kit.poolMoves().stream()).distinct()
                .map(catalog::move).filter(m -> m != null && m.damage() > 0
                        && !com.arcaneguilds.magic.LoadoutRules.isFormOnly(m) && !com.arcaneguilds.magic.FormSlots.isHeldForm(m))
                .sorted(java.util.Comparator.comparingDouble((com.arcaneguilds.magic.kit.MoveDef m) -> -m.damage() / Math.max(80, m.cooldownTicks())))
                .limit(com.arcaneguilds.magic.MagicData.Loadout.MAX_SLOTS).map(m -> m.id()).toList();
        magic.setLoadout(new com.arcaneguilds.magic.MagicData.Loadout(best, List.of(), best));
    }

    @GameTest(template = "empty", batch = "raid", timeoutTicks = MOST_TICKS * 6 + 2000)
    public static void maxedParties(GameTestHelper h) {
        List<LoadTest.Mage> all = new ArrayList<>();
        var report = new StringBuilder("| Demon | Players | Health | Down after | Captains called |\n|---|---|---|---|---|\n");
        int[] at = {-1, 0, 0};                                 // fight, ticks into it, captains seen
        GateDemon[] demon = {null};
        var seen = new java.util.HashSet<Integer>();
        h.onEachTick(() -> {
            if (all.isEmpty()) {
                for (int i = 0; i < SCHOOLS.size(); i++) {
                    var p = MagicTrainingTests.survivalPlayer(h);
                    com.arcaneguilds.magic.balance.FairFights.dialsOffForTests(false);
                    com.arcaneguilds.magic.Casting.state(p).bind(SCHOOLS.get(i), 0);
                    StaffSetups.apply(p, StaffSetups.Setup.MAX);
                    deck(p);
                    Tartaros.enter(p);
                    p.hasChangedDimension();
                    p.getAbilities().invulnerable = true;
                    all.add(LoadTest.ready(p, p.position(), 0, i));
                }
                return;
            }
            var level = all.getFirst().player.serverLevel();
            if (demon[0] == null || demon[0].isRemoved() || !demon[0].isAlive() || at[1] > MOST_TICKS) {
                if (demon[0] != null) {
                    int[] f = FIGHTS[at[0]];
                    boolean fell = at[1] <= MOST_TICKS;
                    report.append(String.format(Locale.ROOT, "| %s | %d | %,.0f | %s | %d |%n", GateBossRules.title(f[0]), f[1],
                            GateBossRules.health(f[0], f[1]), fell ? at[1] / 20 + " s"
                                    : String.format(Locale.ROOT, "about %.0f s (%.0f%% left when stopped)",
                                    MOST_TICKS / 20 / Math.max(.01, 1 - demon[0].getHealth() / demon[0].getMaxHealth()),
                                    100 * demon[0].getHealth() / demon[0].getMaxHealth()), seen.size()));
                    demon[0].discard();
                    demon[0] = null;
                    GateBosses.reset();
                }
                seen.clear();
                at[1] = 0;
                if (++at[0] >= FIGHTS.length) {
                    try {
                        Files.writeString(Path.of("raid-playtest.md"), report);
                    } catch (java.io.IOException e) {
                        throw new java.io.UncheckedIOException(e);
                    }
                    System.out.println(report);
                    for (var m : all) Tartaros.leave(m.player);
                    h.succeed();
                    return;
                }
                int kind = FIGHTS[at[0]][0], players = FIGHTS[at[0]][1];
                var centre = GateBosses.centre(level.getServer(), kind);
                boolean king = kind == GateBossRules.KING;
                for (int i = 0; i < all.size(); i++) {
                    double a = i * Math.PI * 2 / players, r = king ? 9 : 5;
                    Vec3 home = i < players ? open(level, all.get(i).player, centre, a, r)
                            : Tartaros.ARRIVAL.getBottomCenter();
                    var p = all.get(i).player;
                    p.teleportTo(level, home.x, home.y, home.z, 0, 0);
                    all.set(i, LoadTest.ready(p, home, 0, i));
                }
                demon[0] = GateBosses.spawn(level, kind, centre, players, GateBosses.arena(level, kind, centre));
                return;
            }
            int t = ++at[1];
            if (t % 1200 == 0) System.out.printf(Locale.ROOT, "[raid] %s, %d players, %d s: %.0f%%, warded %s, soldiers %d%n", GateBossRules.title(FIGHTS[at[0]][0]),
                    FIGHTS[at[0]][1], t / 20, 100 * demon[0].getHealth() / demon[0].getMaxHealth(), demon[0].warded(), demon[0].guards().size());
            List<LivingEntity> targets = new ArrayList<>(List.of(demon[0]));
            for (var g : demon[0].guards()) {
                if (g.captain()) {
                    seen.add(g.getId());
                    targets.addFirst(g);
                    // bots don't walk: a Captain out of their sight steps out to them, as a party would go to it
                    if (t % 100 == 0 && !all.getFirst().player.hasLineOfSight(g)) g.teleportTo(demon[0].getX(), demon[0].getY(), demon[0].getZ());
                }
            }
            var box = new AABB(demon[0].home()).inflate(26, 14, 26);
            for (int i = 0; i < FIGHTS[at[0]][1]; i++) {
                var m = all.get(i);
                List<LivingEntity> prey = targets.subList(0, 1);        // the Captain first, as the ward asks
                if (i % 3 == 2 && prey.getFirst() == demon[0] && !demon[0].guards().isEmpty()) prey = List.copyOf(demon[0].guards());
                LoadTest.drive(m, prey, box, t);
                m.nextCast = Math.min(m.nextCast, t + 22);              // a busy player casts about once a second
            }
        });
    }
}
