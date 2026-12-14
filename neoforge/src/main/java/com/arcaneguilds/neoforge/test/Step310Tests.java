package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.XpCurve;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Step 3.10: Common & Uncommon items grant their own 1 or 2 spells only while drawn,
 * and Take Over souls work with the Soul Picker (G draws/cycles partial form & bar,
 * V enters that soul's full form and V again returns to the partial bar).
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step310Tests {
    private static ServerPlayer mage(GameTestHelper h, School s, int level, int prestige) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 1))));
        p.setNoGravity(true);
        var d = PlayerStore.INSTANCE.magic(p);
        d.bind(s, 0);
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        return p;
    }

    private static void verifyCommonAndUncommonItem(GameTestHelper h, School school, String commonId, String commonSpell,
                                                   String uncommonId, String uncommonSpell1, String uncommonSpell2) {
        var p = mage(h, school, 63, 0);
        var d = PlayerStore.INSTANCE.magic(p);
        String starter1 = Casting.slotDef(p, d, 1).id();
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), d, commonId), "Grant Common " + commonId);
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), d, uncommonId), "Grant Uncommon " + uncommonId);

        // Before drawing: normal bar stays, item spells are not on the bar.
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals(starter1), "Normal bar before G");
        var target = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 2, 6));
        target.setNoGravity(true);
        h.getLevel().setBlockAndUpdate(target.blockPosition().below(), Blocks.STONE.defaultBlockState());
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        float casterHp = p.getHealth();

        // G draws Common item (1 own spell).
        Casting.input(p, "item");
        h.assertTrue(Casting.drawnItem(p).equals(commonId), "Drew Common " + commonId);
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals(commonSpell), "Common spell in slot 1");
        h.assertTrue(Casting.slotDef(p, d, 2).id().equals(starter1), "Common item has 1 own spell then normal");
        float hpBefore = target.getHealth();
        Casting.input(p, "start1");

        int w1 = MagicKits.def(commonSpell).windupTicks() + 14;
        h.runAfterDelay(w1, () -> {
            h.assertTrue(target.getHealth() < hpBefore, commonSpell + " hit target");
            h.assertTrue(p.getHealth() >= casterHp, "Caster unhurt after " + commonSpell);
            // G cycles to Uncommon item (2 own spells).
            Casting.input(p, "item");
            h.assertTrue(Casting.drawnItem(p).equals(uncommonId), "Cycled to Uncommon " + uncommonId);
            h.assertTrue(Casting.slotDef(p, d, 1).id().equals(uncommonSpell1), "Uncommon spell 1 in slot 1");
            h.assertTrue(Casting.slotDef(p, d, 2).id().equals(uncommonSpell2), "Uncommon spell 2 in slot 2");
            float hpBefore2 = target.getHealth();
            Casting.input(p, "start1");

            int w2 = MagicKits.def(uncommonSpell1).windupTicks() + 14;
            h.runAfterDelay(w2, () -> {
                h.assertTrue(target.getHealth() < hpBefore2, uncommonSpell1 + " hit target");
                h.assertTrue(p.getHealth() >= casterHp, "Caster unhurt after " + uncommonSpell1);
                // G again puts items away and restores the normal bar.
                Casting.input(p, "item");
                h.assertTrue(Casting.drawnItem(p).isEmpty(), "Sheathed item");
                h.assertTrue(Casting.slotDef(p, d, 1).id().equals(starter1), "Returned to normal bar");
                Casting.clear(p);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step310", timeoutTicks = 180)
    public static void requipCommonAndUncommonItems(GameTestHelper h) {
        verifyCommonAndUncommonItem(h, School.SWORD_MAGIC,
                "arcaneguilds:armor_heart_kreuz", "arcaneguilds:heart_kreuz_cross_cut",
                "arcaneguilds:armor_flight", "arcaneguilds:flight_sonic_slash", "arcaneguilds:flight_cheetah_dash");
    }

    @GameTest(template = "empty", batch = "step310", timeoutTicks = 180)
    public static void gunsCommonAndUncommonItems(GameTestHelper h) {
        verifyCommonAndUncommonItem(h, School.GUNS_MAGIC,
                "arcaneguilds:gun_iron_pistol", "arcaneguilds:iron_pistol_snap_shot",
                "arcaneguilds:gun_spark_revolver", "arcaneguilds:spark_revolver_spark_shot", "arcaneguilds:spark_revolver_static_burst");
    }

    @GameTest(template = "empty", batch = "step310", timeoutTicks = 180)
    public static void cardsCommonAndUncommonItems(GameTestHelper h) {
        verifyCommonAndUncommonItem(h, School.CARD_MAGIC,
                "arcaneguilds:card_ember", "arcaneguilds:card_ember_flick",
                "arcaneguilds:card_cinder", "arcaneguilds:card_cinder_burst", "arcaneguilds:card_flare_deal");
    }

    @GameTest(template = "empty", batch = "step310", timeoutTicks = 180)
    public static void celestialCommonAndUncommonKeys(GameTestHelper h) {
        verifyCommonAndUncommonItem(h, School.CELESTIAL_SPIRIT,
                "arcaneguilds:key_lepus", "arcaneguilds:lepus_swift_hop",
                "arcaneguilds:key_orion", "arcaneguilds:orion_belt_volley", "arcaneguilds:orion_hunters_spear");
    }

    @GameTest(template = "empty", batch = "step310", timeoutTicks = 240)
    public static void soulPickerCyclesPartialAndEntersFullFormOnV(GameTestHelper h) {
        var p = mage(h, School.DEMON, 63, 1);
        var d = PlayerStore.INSTANCE.magic(p);
        String goblin = "arcaneguilds:soul_goblin";
        String kobold = "arcaneguilds:soul_kobold";
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), d, goblin), "Grant Goblin Soul");
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), d, kobold), "Grant Kobold Soul");

        String normalSlot1 = Casting.slotDef(p, d, 1).id();
        var target = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 2, 6));
        target.setNoGravity(true);
        h.getLevel().setBlockAndUpdate(target.blockPosition().below(), Blocks.STONE.defaultBlockState());
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        float casterHp = p.getHealth();

        // 1. G draws Goblin Soul -> partial form + partial spell bar.
        Casting.input(p, "item");
        h.assertTrue(Casting.drawnItem(p).equals(goblin), "G drew Goblin Soul");
        h.assertTrue(Casting.inForm(p, "arcaneguilds:goblin_partial"), "Entered Goblin partial form");
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals("arcaneguilds:goblin_sneak_bite"), "Goblin partial spell on bar");
        float hp0 = target.getHealth();
        Casting.input(p, "start1");

        int wPartial = MagicKits.def("arcaneguilds:goblin_sneak_bite").windupTicks() + 14;
        h.runAfterDelay(wPartial, () -> {
            h.assertTrue(target.getHealth() < hp0, "Goblin partial spell hit");
            h.assertTrue(p.getHealth() >= casterHp, "Caster unhurt in partial");

            // 2. G cycles to Kobold Soul -> Kobold partial form + 2 partial spells.
            Casting.input(p, "item");
            h.assertTrue(Casting.drawnItem(p).equals(kobold), "G cycled to Kobold Soul");
            h.assertTrue(Casting.inForm(p, "arcaneguilds:kobold_partial"), "Swapped to Kobold partial form");
            h.assertTrue(Casting.slotDef(p, d, 1).id().equals("arcaneguilds:kobold_torch_swipe"), "Kobold partial 1");
            h.assertTrue(Casting.slotDef(p, d, 2).id().equals("arcaneguilds:kobold_tunnel_hop"), "Kobold partial 2");

            // 3. V while Kobold is drawn enters Kobold's full form (4 own spells, own look).
            float manaBeforeFull = d.mana();
            Casting.input(p, "exit");
            int wFull = MagicKits.def("arcaneguilds:kobold_full").windupTicks() + 2;
            h.runAfterDelay(wFull, () -> {
                h.assertTrue(Casting.inForm(p, "arcaneguilds:kobold_full"), "V entered Kobold full form");
                h.assertTrue("soul_kobold".equals(MagicKits.def("arcaneguilds:kobold_full").behavior().text("look", "")),
                        "Kobold full form draws its own look");
                h.assertTrue(Casting.slotDef(p, d, 1).id().equals("arcaneguilds:kobold_full_pick_strike"), "Full spell 1");
                h.assertTrue(Casting.slotDef(p, d, 2).id().equals("arcaneguilds:kobold_full_ember_breath"), "Full spell 2");
                h.assertTrue(Casting.slotDef(p, d, 3).id().equals("arcaneguilds:kobold_full_mine_blast"), "Full spell 3");
                h.assertTrue(Casting.slotDef(p, d, 4).id().equals("arcaneguilds:kobold_full_stone_pelt"), "Full spell 4");

                // Cast one of Kobold's full spells and wait 40 ticks -> full form stays up (doesn't time out) and drains Mana.
                float hp1 = target.getHealth();
                Casting.input(p, "start1");
                h.runAfterDelay(40, () -> {
                    h.assertTrue(target.getHealth() < hp1, "Kobold full spell hit target");
                    h.assertTrue(p.getHealth() >= casterHp, "Caster unhurt in full form");
                    h.assertTrue(Casting.inForm(p, "arcaneguilds:kobold_full"), "Full form does not time out early");
                    h.assertTrue(d.mana() < manaBeforeFull - 20, "Full form drains Mana while held");

                    // 4. V again returns to the drawn soul's partial bar.
                    Casting.input(p, "exit");
                    h.assertTrue(Casting.inForm(p, "arcaneguilds:kobold_partial"), "V again returns to Kobold partial form");
                    h.assertTrue(Casting.slotDef(p, d, 1).id().equals("arcaneguilds:kobold_torch_swipe"), "Back to partial bar");

                    // 5. G again sheathes and returns to the normal bar.
                    h.runAfterDelay(Casting.ITEM_SWAP_TICKS, () -> {
                        Casting.input(p, "item");
                        h.assertTrue(Casting.drawnItem(p).isEmpty(), "G sheathes soul");
                        h.assertFalse(Casting.hasForm(p), "Sheathing exits partial form");
                        h.assertTrue(Casting.slotDef(p, d, 1).id().equals(normalSlot1), "Back to normal bar");
                        Casting.clear(p);
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step310", timeoutTicks = 160)
    public static void beastAndAnimalSoulsWorkWithPicker(GameTestHelper h) {
        var p = mage(h, School.ANIMAL_SOUL, 63, 1);
        var d = PlayerStore.INSTANCE.magic(p);
        String crab = "arcaneguilds:soul_crab";
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), d, crab), "Grant Crab Soul");
        Casting.input(p, "item");
        h.assertTrue(Casting.inForm(p, "arcaneguilds:crab_partial"), "Drew Crab partial");
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals("arcaneguilds:crab_pinch"), "Crab partial spell");
        Casting.input(p, "exit");
        h.runAfterDelay(MagicKits.def("arcaneguilds:crab_full").windupTicks() + 2, () -> {
            h.assertTrue(Casting.inForm(p, "arcaneguilds:crab_full"), "V enters Crab full form");
            h.assertTrue(Casting.slotDef(p, d, 4).id().equals("arcaneguilds:crab_full_side_step"), "Crab 4th full spell");
            Casting.clear(p);
            h.succeed();
        });
    }
}
