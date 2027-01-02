package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.quest.WildBeast;
import com.arcaneguilds.quest.WildMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.BiConsumer;

/** The twelve monsters of January 2027: each hurts a player in its own way, and can be beaten the way the book says. */
@GameTestHolder(ArcaneGuilds.MODID)
@PrefixGameTestTemplate(false)
public final class FoeTests {
    private FoeTests() {}

    private record Fight(ServerPlayer p, WildBeast b) {}

    private static Fight meet(GameTestHelper h, WildBeast.Kind kind, int place, double apart, Block ground) {
        var level = h.getLevel();
        Difficulty.normal(level.getServer());
        int x0 = 31000 + place * 100;
        var floor = new BlockPos(x0, 200, 24008);
        for (int x = -14; x <= 26; x++) for (int z = -14; z <= 14; z++) {
            level.getChunk(floor.offset(x, 0, z));
            level.setBlockAndUpdate(floor.offset(x, -1, z), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(floor.offset(x, 0, z), ground.defaultBlockState());
        }
        for (int x = -16; x <= 28; x += 4) for (int z = 1499; z <= 1501; z++) level.setChunkForced(x0 + x >> 4, z, true);
        ServerPlayer p = MagicTrainingTests.survivalPlayer(h);
        p.teleportTo(level, x0 + .5, 201, 24008.5, -90, 0);
        var b = WildMobs.beast(kind).create(level);
        b.moveTo(x0 + apart + .5, 201, 24008.5, 90, 0);
        b.setPersistenceRequired();
        level.addFreshEntity(b);
        return new Fight(p, b);
    }

    private static void over(GameTestHelper h, Fight f) {
        f.b.discard();
        f.p.discard();
        Difficulty.release(h.getLevel().getServer());
    }

    private static void hurts(GameTestHelper h, WildBeast.Kind kind, double apart, Block ground, BiConsumer<ServerPlayer, WildBeast> first) {
        var f = meet(h, kind, kind.ordinal(), apart, ground);
        first.accept(f.p, f.b);
        h.succeedWhen(() -> {
            h.assertTrue(f.b.isAlive(), "it lives");
            h.assertTrue(f.p.getLastHurtByMob() == f.b, kind + " hurts the player, from " + f.b.position() + " mode " + f.b.mode() + " at " + f.p.position());
            over(h, f);
        });
    }

    @GameTest(template = "empty", batch = "foes_1", timeoutTicks = 700)
    public static void aPowderImpBlowsUp(GameTestHelper h) {
        hurts(h, WildBeast.Kind.POWDER_IMP, 8, Blocks.STONE, (p, b) -> {});
    }

    @GameTest(template = "empty", batch = "foes_1", timeoutTicks = 700)
    public static void aHollowMailStrikes(GameTestHelper h) {
        hurts(h, WildBeast.Kind.HOLLOW_MAIL, 7, Blocks.STONE, (p, b) -> {});
    }

    @GameTest(template = "empty", batch = "foes_1", timeoutTicks = 700)
    public static void aBonePiperClubs(GameTestHelper h) {
        hurts(h, WildBeast.Kind.BONE_PIPER, 7, Blocks.STONE, (p, b) -> {});
    }

    @GameTest(template = "empty", batch = "foes_1", timeoutTicks = 700)
    public static void aLanternLurkerSnaps(GameTestHelper h) {
        hurts(h, WildBeast.Kind.LANTERN_LURKER, 6, Blocks.DIRT, (p, b) -> {});
    }

    @GameTest(template = "empty", batch = "foes_2", timeoutTicks = 700)
    public static void aPrismSpinnerFires(GameTestHelper h) {
        hurts(h, WildBeast.Kind.PRISM_SPINNER, 9, Blocks.STONE, (p, b) -> {});
    }

    @GameTest(template = "empty", batch = "foes_2", timeoutTicks = 700)
    public static void aRuneSentryFires(GameTestHelper h) {
        hurts(h, WildBeast.Kind.RUNE_SENTRY, 9, Blocks.STONE, (p, b) -> {});
    }

    @GameTest(template = "empty", batch = "foes_2", timeoutTicks = 700)
    public static void aCinderWraithThrows(GameTestHelper h) {
        hurts(h, WildBeast.Kind.CINDER_WRAITH, 9, Blocks.STONE, (p, b) -> {});
    }

    @GameTest(template = "empty", batch = "foes_2", timeoutTicks = 700)
    public static void aFrostMothFreezes(GameTestHelper h) {
        hurts(h, WildBeast.Kind.FROST_MOTH, 7, Blocks.STONE, (p, b) -> { b.setLastHurtByMob(p); b.setTarget(p); });
    }

    @GameTest(template = "empty", batch = "foes_3", timeoutTicks = 700)
    public static void aDustDjinnRises(GameTestHelper h) {
        hurts(h, WildBeast.Kind.DUST_DJINN, 9, Blocks.SAND, (p, b) -> {});
    }

    @GameTest(template = "empty", batch = "foes_3", timeoutTicks = 700)
    public static void aBrambleStagCharges(GameTestHelper h) {
        hurts(h, WildBeast.Kind.BRAMBLE_STAG, 9, Blocks.GRASS_BLOCK, (p, b) -> { b.setTarget(p); });
    }

    @GameTest(template = "empty", batch = "foes_3", timeoutTicks = 700)
    public static void aManaLeechBites(GameTestHelper h) {
        hurts(h, WildBeast.Kind.MANA_LEECH, 6, Blocks.STONE, (p, b) -> {});
    }

    @GameTest(template = "empty", batch = "foes_3", timeoutTicks = 700)
    public static void aVeilStriderSteps(GameTestHelper h) {
        hurts(h, WildBeast.Kind.VEIL_STRIDER, 9, Blocks.STONE, (p, b) -> {});
    }

    // ---- how to beat them ----

    private static float spell(Fight f, String element, float amount) {
        float before = f.b.getHealth();
        f.b.invulnerableTime = 0;
        f.b.spell(element);
        f.b.hurt(f.p.damageSources().indirectMagic(f.p, f.p), amount);
        f.b.spellOver();
        return before - f.b.getHealth();
    }

    @GameTest(template = "empty", batch = "foes_4", timeoutTicks = 300)
    public static void waterPutsTheFuseOut(GameTestHelper h) {
        var f = meet(h, WildBeast.Kind.POWDER_IMP, 50, 2, Blocks.STONE);
        h.onEachTick(() -> {
            if (f.b.mode() != WildBeast.GATHER) return;
            spell(f, "water", 1);
            h.assertTrue(f.b.mode() == WildBeast.SPENT, "the fuse is out: " + f.b.mode());
            float health = f.p.getHealth();
            h.runAfterDelay(40, () -> {
                h.assertTrue(f.p.getHealth() >= health, "and nothing goes off");
                over(h, f);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "foes_4", timeoutTicks = 100)
    public static void aShieldStopsSpellsOnlyFromTheFront(GameTestHelper h) {
        var f = meet(h, WildBeast.Kind.HOLLOW_MAIL, 51, 9, Blocks.STONE);
        f.b.yBodyRot = 90;                                                  // towards the player
        h.assertTrue(spell(f, "fire", 6) == 0, "the shield takes it");
        f.b.yBodyRot = -90;
        h.assertTrue(spell(f, "fire", 6) > 0, "its back is open");
        over(h, f);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "foes_4", timeoutTicks = 100)
    public static void peacefulOnesStayPeaceful(GameTestHelper h) {
        var stag = meet(h, WildBeast.Kind.BRAMBLE_STAG, 52, 5, Blocks.GRASS_BLOCK);
        var moth = meet(h, WildBeast.Kind.FROST_MOTH, 53, 5, Blocks.SNOW_BLOCK);
        h.runAfterDelay(70, () -> {
            h.assertTrue(stag.b.getTarget() == null && moth.b.getTarget() == null, "nobody did them harm");
            spell(moth, "wind", 1);
            spell(stag, "wind", 1);
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(stag.b.getTarget() == stag.p && moth.b.getTarget() == moth.p, "now somebody did");
            over(h, stag);
            over(h, moth);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "foes_4", timeoutTicks = 500)
    public static void aLeechDrinksManaAndGivesItBack(GameTestHelper h) {
        var f = meet(h, WildBeast.Kind.MANA_LEECH, 54, 3, Blocks.STONE);
        var magic = PlayerStore.INSTANCE.magic(f.p);
        var lowest = new float[]{magic.mana()};
        h.assertTrue(lowest[0] > 0, "the player has Mana");
        boolean[] beaten = {false};
        h.onEachTick(() -> {
            if (beaten[0] || f.b.amount() < 1) return;
            beaten[0] = true;
            lowest[0] = magic.mana();
            f.b.hurt(f.p.damageSources().playerAttack(f.p), 100);
            h.assertTrue(magic.mana() > lowest[0], "it comes back: " + lowest[0] + " to " + magic.mana());
            over(h, f);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "foes_4", timeoutTicks = 200)
    public static void lightStopsTheVeilStriderAndStoneTheDjinn(GameTestHelper h) {
        var f = meet(h, WildBeast.Kind.VEIL_STRIDER, 55, 9, Blocks.STONE);
        var d = meet(h, WildBeast.Kind.DUST_DJINN, 56, 9, Blocks.STONE);
        spell(f, "light", 1);
        h.onEachTick(() -> h.assertTrue(f.b.mode() == WildBeast.SPENT && d.b.mode() != WildBeast.HIDDEN, "no step, and no sinking into stone"));
        h.runAfterDelay(120, () -> {
            over(h, f);
            over(h, d);
            h.succeed();
        });
    }
}
