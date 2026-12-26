package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.XpCurve;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Step 2.6: the 4-move loadout on the server (guild-hall swaps, slots by rank, grants, practice). */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step26Tests {
    static final String EAGLE = "arcaneguilds:ice_make_eagle", SHIELD = "arcaneguilds:ice_make_shield",
            DRAGON = "arcaneguilds:ice_make_snow_dragon";

    private static ServerPlayer mage(GameTestHelper h, School s, int level, int x, int z) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, 2, z))));
        p.setNoGravity(true);
        var d = PlayerStore.INSTANCE.magic(p);
        d.bind(s, 0);
        d.setProgress(level, XpCurve.xpForLevel(level, 0, MagicKits.progression()), 0);
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        return p;
    }

    private static void run(GameTestHelper h, String command) {
        var server = h.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
    }

    @GameTest(template = "empty", batch = "step26")
    public static void movesChangeOnlyBesideALoadoutLacrima(GameTestHelper h) {
        var p = mage(h, School.ICE_MAKE, 55, 1, 1);
        var d = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(LoadoutRules.learn(MagicKits.active(), d, DRAGON), "Snow Dragon learned");
        h.assertFalse(LoadoutRules.canSwap(p), "No Lacrima nearby yet");
        h.assertFalse(ModNetwork.loadoutIntent(p, "loadout_set", DRAGON + "," + EAGLE + "," + SHIELD),
                "Swap refused away from the guild hall");
        h.assertTrue(d.loadout().slots().isEmpty(), "Nothing saved");
        h.setBlock(new BlockPos(3, 2, 1), ModRegistry.LOADOUT_LACRIMA.get());
        h.assertTrue(LoadoutRules.canSwap(p), "Lacrima two blocks away");
        h.assertTrue(ModNetwork.loadoutIntent(p, "loadout_set", DRAGON + "," + EAGLE + "," + SHIELD),
                "Swap accepted beside the Lacrima");
        h.assertTrue(d.loadout().slots().equals(List.of(DRAGON, EAGLE, SHIELD)), "Saved: " + d.loadout().slots());
        h.assertTrue(ModNetwork.loadoutIntent(p, "preset_save", "0"), "Preset I saved");
        h.assertFalse(ModNetwork.loadoutIntent(p, "loadout_set", EAGLE + "," + EAGLE), "Duplicates refused");
        h.assertTrue(ModNetwork.loadoutIntent(p, "loadout_set", SHIELD + "," + EAGLE), "Back to two");
        h.assertTrue(ModNetwork.loadoutIntent(p, "preset_load", "0"), "Preset I loaded");
        h.assertTrue(d.loadout().slots().equals(List.of(DRAGON, EAGLE, SHIELD)), "Preset restored the three");
        Casting.clear(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step26", timeoutTicks = 120)
    public static void grantedMoveCastsFromSlotThreeAtRankC(GameTestHelper h) {
        var p = mage(h, School.ICE_MAKE, 55, 1, 1);
        var d = PlayerStore.INSTANCE.magic(p);
        String name = p.getGameProfile().getName();
        run(h, "fc move grant " + name + " satan_soul");
        h.assertTrue(d.loadout().learned().isEmpty(), "/fc move grant refuses another magic's move");
        run(h, "fc move grant " + name + " ice_make_snow_dragon");
        h.assertTrue(d.loadout().learned().contains(DRAGON), "/fc move grant taught Snow Dragon");
        LoadoutRules.toggleBypass(p);
        h.assertTrue(ModNetwork.loadoutIntent(p, "loadout_set", EAGLE + "," + SHIELD + "," + DRAGON), "Three at rank C");
        h.assertTrue(Casting.slotDef(d, 3).id().equals(DRAGON), "Slot 3 holds Snow Dragon");
        LivingEntity target = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(1, 2, 6));
        target.setNoGravity(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        target.setHealth(1000f);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        var dragon = MagicKits.def(DRAGON);
        long cast = p.server.overworld().getGameTime();
        Casting.input(p, "start3");
        h.runAfterDelay(dragon.windupTicks() + 6, () -> {
            h.assertTrue(d.readyAt(dragon) > cast, "Slot 3 cast Snow Dragon (cooldown started)");
            h.assertTrue(target.getHealth() < 1000f, "Snow Dragon hit the target");
            // An op drops the mage back to rank D: the third move waits, it isn't deleted.
            d.setProgress(10, XpCurve.xpForLevel(10, 0, MagicKits.progression()), 0);
            h.assertTrue(Casting.slotDef(d, 3) == null, "Rank D carries two");
            h.assertTrue(d.loadout().slots().size() == 3, "Saved loadout kept");
            h.assertFalse(ModNetwork.loadoutIntent(p, "loadout_set", EAGLE + "," + SHIELD + "," + DRAGON),
                    "Rank D can't save three");
            LoadoutRules.toggleBypass(p);
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step26", timeoutTicks = 120)
    public static void practisingALoadoutLeavesTheSavedOneAlone(GameTestHelper h) {
        var p = mage(h, School.ICE_MAKE, 55, 1, 1);
        var d = PlayerStore.INSTANCE.magic(p);
        LoadoutRules.learn(MagicKits.active(), d, DRAGON);
        LoadoutRules.set(MagicKits.active(), d, List.of(EAGLE, SHIELD));
        PracticeArena.enterLoadout(p, List.of(DRAGON, "arcaneguilds:soul_extinctor"));
        h.assertFalse(PracticeArena.active(p), "A foreign move can't be practised");
        PracticeArena.enterLoadout(p, List.of(DRAGON, EAGLE, SHIELD));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(PracticeArena.active(p), "Practice opened anywhere (no Lacrima needed)")).thenExecute(() -> {
            h.assertTrue(PracticeArena.kind(p).equals("loadout"), "A bound mage's practice shows as loadout practice");
            var trial = PracticeArena.magic(p);
            h.assertTrue(trial != null && Casting.slotDef(trial, 1).id().equals(DRAGON)
                    && Casting.slotDef(trial, 3).id().equals(SHIELD), "Practice casts the drafted loadout");
            h.assertTrue(trial.mana() == trial.maxMana(), "Practice starts with full mana");
            h.assertTrue(d.loadout().slots().equals(List.of(EAGLE, SHIELD)), "Saved loadout untouched while practising");
            PracticeArena.leave(p);
            h.assertFalse(PracticeArena.active(p), "Left practice");
            h.assertTrue(PracticeArena.kind(p).isEmpty(), "No practice kind after leaving");
            h.assertTrue(d.loadout().slots().equals(List.of(EAGLE, SHIELD))
                    && Casting.slotDef(d, 1).id().equals(EAGLE), "Saved loadout unchanged after practice");
            Casting.clear(p);
        }).thenSucceed();
    }
}
