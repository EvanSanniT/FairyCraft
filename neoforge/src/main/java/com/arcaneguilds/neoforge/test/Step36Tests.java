package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.IceWallPart;
import com.arcaneguilds.magic.LostMagic;
import com.arcaneguilds.magic.LostSources;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Consumer;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step36Tests {
    private static final School CRASH = School.CRASH;
    private static final School MEMORY = School.MEMORY_MAKE;
    private static final School TIME = School.ARC_OF_TIME;
    private static final School EMBODIMENT = School.ARC_OF_EMBODIMENT;

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 0, z);
    }

    // The shared structures are only 5 blocks wide; 24-block lanes can overlap other tests in the batch.
    private static int arenaHeight(MoveDef move) {
        int school = switch (move.school()) {
            case "arcaneguilds:crash" -> 0;
            case "arcaneguilds:memory_make" -> 1;
            case "arcaneguilds:arc_of_time" -> 2;
            case "arcaneguilds:arc_of_embodiment" -> 3;
            default -> throw new IllegalArgumentException(move.school());
        };
        return 12 + (school * 4 + move.slot() - 1) * 8;
    }

    private static ServerPlayer mage(GameTestHelper h, School school, int height, int x, int z) {
        var player = MagicTrainingTests.survivalPlayer(h);
        player.moveTo(Vec3.atBottomCenterOf(h.absolutePos(at(x, z).above(height))));
        player.setNoGravity(true);
        var data = PlayerStore.INSTANCE.magic(player);
        h.assertTrue(data.bind(School.FIRE, 0), "The mage can pick its initial school");
        LostMagic.switchSchool(data, school);
        Power.syncAttributes(player);
        player.getFoodData().setFoodLevel(17);
        return player;
    }

    private static Creeper foe(GameTestHelper h, int height, int x, int z) {
        var foe = h.spawnWithNoFreeWill(EntityType.CREEPER, at(x, z).above(height));
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        foe.setHealth(foe.getMaxHealth());
        foe.setNoGravity(true);
        return foe;
    }

    private static MoveDef move(GameTestHelper h, String id) {
        var move = MagicKits.catalog().move("arcaneguilds:" + id);
        h.assertTrue(move != null, "Missing " + id);
        return move;
    }

    private static void aim(ServerPlayer p, Vec3 at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
    }

    private static void cooldown(GameTestHelper h, ServerPlayer caster, MoveDef move, long start) {
        h.assertTrue(PlayerStore.INSTANCE.magic(caster).readyAt(move) >= start + move.cooldownTicks(),
                move.id() + " applies its cooldown");
    }

    private static void attack(GameTestHelper h, School school, String id, BlockPos secondAt, boolean area,
                               int settle, Consumer<Creeper> extra) {
        var m = move(h, id);
        int height = arenaHeight(m);
        var p = mage(h, school, height, 1, 1);
        var first = foe(h, height, 1, 4);
        var second = foe(h, height, secondAt.getX(), secondAt.getZ());
        var outside = foe(h, height, 7, 1);
        float hp = p.getHealth(), firstHp = first.getHealth(), secondHp = second.getHealth(), outsideHp = outside.getHealth();
        aim(p, first.getBoundingBox().getCenter());
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + settle, () -> {
            h.assertTrue(first.getHealth() < firstHp, id + " hits the aimed target");
            h.assertTrue((second.getHealth() < secondHp) == area, id + " hits only its intended target set");
            h.assertTrue(outside.getHealth() == outsideHp, id + " misses the distant target, HP " + outside.getHealth());
            h.assertTrue(p.getHealth() == hp, id + " never hurts its caster, HP " + p.getHealth());
            cooldown(h, p, m, start);
            extra.accept(first);
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step36")
    public static void crash(GameTestHelper h) {
        attack(h, CRASH, "crash", at(3, 4), false, 4, target -> {});
    }

    @GameTest(template = "empty", batch = "step36")
    public static void crashWave(GameTestHelper h) {
        attack(h, CRASH, "crash_wave", at(2, 3), true, 4, target -> {});
    }

    @GameTest(template = "empty", batch = "step36")
    public static void crashFist(GameTestHelper h) {
        attack(h, CRASH, "crash_fist", at(3, 4), false, 4, target -> {});
    }

    @GameTest(template = "empty", batch = "step36")
    public static void shatterLine(GameTestHelper h) {
        attack(h, CRASH, "shatter_line", at(1, 6), true, 9, target -> {});
    }

    @GameTest(template = "empty", batch = "step36")
    public static void nightOfFallingStars(GameTestHelper h) {
        attack(h, MEMORY, "night_of_falling_stars", at(2, 4), true, 16, target -> {});
    }

    @GameTest(template = "empty", batch = "step36")
    public static void burningEarthDance(GameTestHelper h) {
        attack(h, MEMORY, "burning_earth_dance", at(2, 3), true, 4, target -> h.assertTrue(target.isOnFire(), "Burning Earth ignites the target"));
    }

    @GameTest(template = "empty", batch = "step36")
    public static void frozenEarthRendition(GameTestHelper h) {
        attack(h, MEMORY, "frozen_earth_rendition", at(1, 6), true, 9, target -> h.assertTrue(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Frozen Earth slows the target"));
    }

    @GameTest(template = "empty", batch = "step36")
    public static void flashForward(GameTestHelper h) {
        var m = move(h, "flash_forward");
        int height = arenaHeight(m);
        var p = mage(h, TIME, height, 1, 1);
        var foe = foe(h, height, 1, 4);
        var witness = foe(h, height, 2, 4);
        float hp = p.getHealth(), foeHp = foe.getHealth(), witnessHp = witness.getHealth();
        aim(p, foe.getBoundingBox().getCenter());
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(m.windupTicks() + 18, () ->
                h.assertTrue(foe.getHealth() == foeHp, "The orbs wait a full second before impact"));
        h.runAfterDelay(m.windupTicks() + 23, () -> {
            h.assertTrue(foe.getHealth() < foeHp && witness.getHealth() == witnessHp && p.getHealth() == hp,
                    "Flash Forward hits a single target at the aimed spot and spares its caster");
            cooldown(h, p, m, start);
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step36")
    public static void luminousMinutes(GameTestHelper h) {
        attack(h, TIME, "luminous_minutes", at(3, 4), false, 4, target -> h.assertTrue(target.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(
                        com.arcaneguilds.core.ArcaneGuilds.id("time_slow")) != null, "Time bind slows movement"));
    }

    @GameTest(template = "empty", batch = "step36")
    public static void goldenArm(GameTestHelper h) {
        attack(h, EMBODIMENT, "belcusas_the_golden_arm", at(3, 4), false, 4, target -> {});
    }

    @GameTest(template = "empty", batch = "step36")
    public static void embodiedBeast(GameTestHelper h) {
        attack(h, EMBODIMENT, "embodied_beast", at(2, 4), true, 45, target -> {});
    }

    @GameTest(template = "empty", batch = "step36")
    public static void ironMaiden(GameTestHelper h) {
        attack(h, EMBODIMENT, "iron_maiden", at(3, 4), false, 6, target -> h.assertTrue(Casting.isPinned(target), "Iron Maiden pins its target"));
    }

    @GameTest(template = "empty", batch = "step36", timeoutTicks = 130)
    public static void memoryCopyReplaysTheLastSpell(GameTestHelper h) {
        h.getLevel().getServer().setPvpAllowed(true);
        var m = move(h, "memory_copy");
        int height = arenaHeight(m);
        var mimic = mage(h, MEMORY, height, 1, 1);
        var attacker = mage(h, School.ICE_MAKE, height, 5, 1);
        var first = foe(h, height, 1, 4);
        var far = foe(h, height, 1, 12);
        float hp = mimic.getHealth(), firstHp = first.getHealth(), farHp = far.getHealth();
        aim(mimic, first.getBoundingBox().getCenter());
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(mimic, m);
        h.runAfterDelay(16, () -> {
            h.assertTrue(first.getHealth() < firstHp && mimic.getHealth() == hp, "Memory Copy first strikes normally");
            cooldown(h, mimic, m, start);
            first.discard();
        });
        h.runAfterDelay(65, () -> {
            aim(attacker, mimic.getBoundingBox().getCenter());
            Casting.castPoolForTest(attacker, move(h, "ice_make_lance"));
        });
        h.runAfterDelay(85, () -> {
            h.assertTrue(mimic.getHealth() < hp, "The enemy Ice-Make spell damages the mimic");
            h.assertTrue("arcaneguilds:ice_make_lance".equals(Casting.memoryIcon(mimic)),
                    "The stored lance shows over the mimic's hand: " + Casting.memoryIcon(mimic));
            aim(mimic, far.getBoundingBox().getCenter());
            Casting.castPoolForTest(mimic, m);
        });
        h.runAfterDelay(110, () -> {
            h.assertTrue(far.getHealth() < farHp && far.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "Memory Copy replays the lance at its own range with slow");
            h.assertTrue(Casting.memoryIcon(mimic) == null, "Firing the copy clears the icon");
            Casting.clear(mimic);
            Casting.clear(attacker);
            h.succeed();
        });
    }

    private static Runnable allyTeam(GameTestHelper h, String name, ServerPlayer p, ServerPlayer... allies) {
        var board = h.getLevel().getScoreboard();
        var team = board.addPlayerTeam(name);
        board.addPlayerToTeam(p.getScoreboardName(), team);
        for (var ally : allies) board.addPlayerToTeam(ally.getScoreboardName(), team);
        return () -> board.removePlayerTeam(team);
    }

    @GameTest(template = "empty", batch = "step36", timeoutTicks = 165)
    public static void restoreOnlyHealsRecentLoss(GameTestHelper h) {
        var m = move(h, "restore");
        int height = arenaHeight(m);
        var p = mage(h, TIME, height, 1, 1);
        var ally = mage(h, TIME, height, 1, 5);
        var cleanup = allyTeam(h, "restore_test", p, ally);
        float hp = p.getHealth();
        float[] beforeRecent = {0};
        h.runAfterDelay(65, () -> ally.hurt(ally.damageSources().magic(), 8));
        h.runAfterDelay(128, () -> {
            beforeRecent[0] = ally.getHealth();
            h.assertTrue(beforeRecent[0] < ally.getMaxHealth(), "Older damage is still missing");
            ally.hurt(ally.damageSources().magic(), 7);
            aim(p, ally.getBoundingBox().getCenter());
            Casting.castPoolForTest(p, m);
        });
        long start = h.getLevel().getGameTime();
        h.runAfterDelay(148, () -> {
            h.assertTrue(Math.abs(ally.getHealth() - beforeRecent[0]) < .001 && p.getHealth() == hp,
                    "Restore gives back only the last three seconds of health to the ally");
            cooldown(h, p, m, start + 128);
            cleanup.run();
            Casting.clear(p);
            Casting.clear(ally);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step36", timeoutTicks = 450)
    public static void secondOriginBuffsOnlyNearbyAllies(GameTestHelper h) {
        var m = move(h, "second_origin_release");
        int height = arenaHeight(m);
        var p = mage(h, TIME, height, 1, 1);
        var ally = mage(h, School.CRASH, height, 1, 6);
        var outsider = mage(h, School.CRASH, height, 3, 5);
        var distantAlly = mage(h, School.CRASH, height, 1, 12);
        var cleanup = allyTeam(h, "second_origin_test", p, ally, distantAlly);
        float hp = p.getHealth(), allyHp = ally.getHealth();
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, m);
        h.runAfterDelay(16, () -> {
            h.assertTrue(Casting.manaRegenMultiplier(ally) == 1.5f && Casting.manaRegenMultiplier(outsider) == 1
                    && Casting.manaRegenMultiplier(distantAlly) == 1
                    && Casting.manaRegenMultiplier(p) == 1, "Only the nearby ally gets 50 percent more Mana regen");
            cooldown(h, p, m, start);
            var strike = move(h, "crash");
            var d = PlayerStore.INSTANCE.magic(ally);
            float before = d.mana();
            Casting.castPoolForTest(ally, strike);
            h.runAfterDelay(10, () -> h.assertTrue(d.mana() == before - strike.cost() + 1,
                    "The ally pays one less Mana"));
        });
        h.runAfterDelay(416, () -> {
            h.assertTrue(Casting.manaRegenMultiplier(ally) == 1 && p.getHealth() == hp && ally.getHealth() == allyHp,
                    "Second Origin ends after twenty seconds and never damages allies or caster");
            cleanup.run();
            Casting.clear(p);
            Casting.clear(ally);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step36", timeoutTicks = 100)
    public static void towerOfDingirRaisesAndClearsPillars(GameTestHelper h) {
        var m = move(h, "tower_of_dingir");
        int height = arenaHeight(m);
        var p = mage(h, EMBODIMENT, height, 1, 1);
        float hp = p.getHealth();
        long start = h.getLevel().getGameTime();
        Casting.castPoolForTest(p, m);
        var area = new AABB(p.position(), p.position()).inflate(3);
        h.runAfterDelay(18, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(IceWallPart.class, area).size() == 8,
                    "The tower makes eight solid magic columns");
            h.assertTrue(p.getHealth() == hp, "The wall leaves its caster unharmed");
            cooldown(h, p, m, start);
        });
        h.runAfterDelay(78, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(IceWallPart.class, area).isEmpty(), "The pillars expire");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step36")
    public static void crashShattersTheWallWithTerrainIntact(GameTestHelper h) {
        h.getLevel().getServer().setPvpAllowed(true);
        int height = 154;
        var p = mage(h, CRASH, height, 1, 1);
        var defender = mage(h, EMBODIMENT, height, 1, 5);
        var wall = move(h, "tower_of_dingir");
        var stone = h.absolutePos(at(2, 2).above(height));
        h.getLevel().setBlockAndUpdate(stone, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        var area = new AABB(defender.position(), defender.position()).inflate(3);
        Casting.castPoolForTest(defender, wall);
        h.runAfterDelay(18, () -> {
            h.assertTrue(!h.getLevel().getEntitiesOfClass(IceWallPart.class, area).isEmpty(), "The enemy wall stands");
            aim(p, defender.getBoundingBox().getCenter());
            Casting.castPoolForTest(p, move(h, "crash"));
        });
        h.runAfterDelay(33, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(IceWallPart.class, area).isEmpty(), "Crash shatters the whole wall");
            h.assertTrue(h.getLevel().getBlockState(stone).is(net.minecraft.world.level.block.Blocks.STONE),
                    "Crash preserves terrain");
            Casting.clear(p);
            Casting.clear(defender);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step36")
    public static void crashWaveOnlyShattersNearbyGuards(GameTestHelper h) {
        h.getLevel().getServer().setPvpAllowed(true);
        int height = 180;
        var p = mage(h, CRASH, height, 1, 1);
        var near = mage(h, EMBODIMENT, height, 1, 4);
        var far = mage(h, EMBODIMENT, height, 1, 11);
        var wall = move(h, "tower_of_dingir");
        Casting.castPoolForTest(near, wall);
        Casting.castPoolForTest(far, wall);
        var nearArea = new AABB(near.position(), near.position()).inflate(2);
        var farArea = new AABB(far.position(), far.position()).inflate(2);
        h.runAfterDelay(18, () -> {
            h.assertTrue(!h.getLevel().getEntitiesOfClass(IceWallPart.class, nearArea).isEmpty()
                    && !h.getLevel().getEntitiesOfClass(IceWallPart.class, farArea).isEmpty(), "Both walls stand");
            Casting.castPoolForTest(p, move(h, "crash_wave"));
        });
        h.runAfterDelay(34, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(IceWallPart.class, nearArea).isEmpty(),
                    "Crash Wave shatters magic shape parts inside four blocks");
            h.assertFalse(h.getLevel().getEntitiesOfClass(IceWallPart.class, farArea).isEmpty(),
                    "Crash Wave leaves distant walls alone");
            Casting.clear(p);
            Casting.clear(near);
            Casting.clear(far);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step36")
    public static void eachLostTomeCompletesItsOffer(GameTestHelper h) {
        for (String id : List.of("crash", "memory_make", "arc_of_time", "arc_of_embodiment")) {
            var p = mage(h, School.FIRE, 168, 1, 1);
            h.assertTrue(LostSources.useTome(p, id + "_tome"), "Read " + id);
            // Each tome has its own trial (content review, Dec 28 2026): walk its steps with a mob each hunt counts.
            for (var step : LostSources.get(id + "_tome").routes().get("tome").steps()) {
                if (step.type().equals("kill_tag")) {
                    var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,
                            net.minecraft.resources.ResourceLocation.parse(step.tag()));
                    var prey = java.util.stream.Stream.<EntityType<?>>of(EntityType.ZOMBIE, EntityType.PILLAGER,
                                    com.arcaneguilds.quest.WildMobs.BEASTS.get(com.arcaneguilds.quest.WildBeast.Kind.OGRE).get())
                            .filter(t -> t.is(tag)).findFirst().orElseThrow().create(h.getLevel());
                    for (int kill = 0; kill < step.count(); kill++) LostSources.onKill(p, (net.minecraft.world.entity.LivingEntity) prey);
                } else if (step.type().equals("kill_strong")) {
                    var boss = EntityType.SKELETON.create(h.getLevel());
                    com.arcaneguilds.quest.QuestProbe.arm(boss, p, com.arcaneguilds.quest.QuestCatalog.Role.BOSS);
                    for (int kill = 0; kill < step.count(); kill++) LostSources.onKill(p, boss);
                }
            }
            h.assertTrue(PlayerStore.INSTANCE.magic(p).lost().offer().equals("arcaneguilds:" + id),
                    "Finishing the trial opens the " + id + " offer");
        }
        h.succeed();
    }
}
