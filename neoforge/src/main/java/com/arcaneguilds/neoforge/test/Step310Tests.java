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
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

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

    private static Creeper spawnTarget(GameTestHelper h, ServerPlayer p) {
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 1))));
        var target = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 2, 6));
        target.setNoGravity(true);
        h.getLevel().setBlockAndUpdate(target.blockPosition().below(), Blocks.STONE.defaultBlockState());
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        return target;
    }

    private static int castWait(String moveId) {
        var m = MagicKits.def(moveId);
        return m.windupTicks() + m.behavior().integer("delay_ticks", 0) + 16;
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
        h.assertFalse(Casting.slotDef(p, d, 2).id().equals(commonSpell), "Item spell stays off normal bar");
        var t1 = spawnTarget(h, p);
        float casterHp = p.getHealth();

        // G draws Common item (1 own spell).
        Casting.input(p, "item");
        h.assertTrue(Casting.drawnItem(p).equals(commonId), "Drew Common " + commonId);
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals(commonSpell), "Common spell in slot 1");
        h.assertTrue(Casting.slotDef(p, d, 2).id().equals(starter1), "Common item has 1 own spell then normal");
        float hp1 = t1.getHealth();
        Casting.input(p, "start1");

        h.runAfterDelay(castWait(commonSpell), () -> {
            h.assertTrue(t1.getHealth() < hp1, commonSpell + " hit target");
            h.assertTrue(p.getHealth() >= casterHp, "Caster unhurt after " + commonSpell);
            t1.discard();
            // G cycles to Uncommon item (2 own spells).
            Casting.input(p, "item");
            h.assertTrue(Casting.drawnItem(p).equals(uncommonId), "Cycled to Uncommon " + uncommonId);
            h.assertTrue(Casting.slotDef(p, d, 1).id().equals(uncommonSpell1), "Uncommon spell 1 in slot 1");
            h.assertTrue(Casting.slotDef(p, d, 2).id().equals(uncommonSpell2), "Uncommon spell 2 in slot 2");
            var t2 = spawnTarget(h, p);
            float hp2 = t2.getHealth();
            Casting.input(p, "start1");

            h.runAfterDelay(castWait(uncommonSpell1), () -> {
                h.assertTrue(t2.getHealth() < hp2, uncommonSpell1 + " hit target");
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
        itemsCarryEverySpell(h, School.SWORD_MAGIC, "arcaneguilds:armor_heart_kreuz", "arcaneguilds:heart_kreuz_cross_cut",
                "arcaneguilds:weapon_knight_halberd", "arcaneguilds:knight_halberd_cleave", "arcaneguilds:armor_seduction");
    }

    @GameTest(template = "empty", batch = "step310", timeoutTicks = 180)
    public static void gunsCommonAndUncommonItems(GameTestHelper h) {
        itemsCarryEverySpell(h, School.GUNS_MAGIC, "arcaneguilds:gun_iron_pistol", "arcaneguilds:homing_shot",
                "arcaneguilds:gun_brass_revolver", "arcaneguilds:tornado_shot", "arcaneguilds:gun_spark_revolver");
    }

    /** Holder items: every spell sits on an item, so empty hands hold no bar and the bar changes with the item in hand. */
    private static void itemsCarryEverySpell(GameTestHelper h, School school, String first, String firstSpell,
                                             String second, String secondSpell, String found) {
        var p = mage(h, school, 63, 0);
        var d = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(d.collection().arsenal().equals(java.util.List.of(first, second)), "A new mage starts with two items");
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), d, found), "Grant " + found);
        h.assertTrue(Casting.slotDef(p, d, 1) == null, "Empty hands cast nothing");
        var target = spawnTarget(h, p);
        float hp = target.getHealth();
        Casting.input(p, "start1");
        h.assertTrue(Casting.drawnItem(p).equals(first), "The cast key draws the first item");
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals(firstSpell), "Its first spell is on slot 1");
        Casting.input(p, "start1");
        h.runAfterDelay(castWait(firstSpell), () -> {
            h.assertTrue(target.getHealth() < hp, firstSpell + " hit");
            Casting.input(p, "item");
            h.assertTrue(Casting.drawnItem(p).equals(second), "Next item");
            h.assertTrue(Casting.slotDef(p, d, 1).id().equals(secondSpell), "The bar changes with the item");
            h.runAfterDelay(20, () -> {
                Casting.input(p, "item");
                h.assertTrue(Casting.drawnItem(p).equals(found), "The new item was carried along");
                Casting.clear(p);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step310", timeoutTicks = 180)
    public static void cardsCommonAndUncommonItems(GameTestHelper h) {
        itemsCarryEverySpell(h, School.CARD_MAGIC, "arcaneguilds:card_ember", "arcaneguilds:explosion_cards",
                "arcaneguilds:card_spark", "arcaneguilds:thunderbolts_fate", "arcaneguilds:card_cinder");
    }

    @GameTest(template = "empty", batch = "step310", timeoutTicks = 180)
    public static void celestialCommonAndUncommonKeys(GameTestHelper h) {
        verifyCommonAndUncommonItem(h, School.CELESTIAL_SPIRIT,
                "arcaneguilds:key_lepus", "arcaneguilds:lepus_swift_hop",
                "arcaneguilds:key_orion", "arcaneguilds:orion_belt_volley", "arcaneguilds:orion_hunters_spear");
    }

    @GameTest(template = "empty", batch = "step310", timeoutTicks = 260)
    public static void soulPickerCyclesPartialAndEntersFullFormOnV(GameTestHelper h) {
        var p = mage(h, School.DEMON, 63, 1);
        var d = PlayerStore.INSTANCE.magic(p);
        String goblin = "arcaneguilds:soul_goblin";
        String kobold = "arcaneguilds:soul_kobold";
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), d, goblin), "Grant Goblin Soul");
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), d, kobold), "Grant Kobold Soul");

        String normalSlot1 = Casting.slotDef(p, d, 1).id();
        var t1 = spawnTarget(h, p);
        float casterHp = p.getHealth();

        // 1. G draws Goblin Soul -> partial form + partial spell bar.
        Casting.input(p, "item");
        h.assertTrue(Casting.drawnItem(p).equals(goblin), "G drew Goblin Soul");
        h.assertTrue(Casting.inForm(p, "arcaneguilds:goblin_partial"), "Entered Goblin partial form");
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals("arcaneguilds:goblin_sneak_bite"), "Goblin partial spell on bar");
        float hp1 = t1.getHealth();
        Casting.input(p, "start1");

        h.runAfterDelay(castWait("arcaneguilds:goblin_sneak_bite"), () -> {
            h.assertTrue(t1.getHealth() < hp1, "Goblin partial spell hit");
            h.assertTrue(p.getHealth() >= casterHp, "Caster unhurt in partial");
            t1.discard();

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

                // Wait CAST_GAP after full form entry, then cast Kobold's full spell and verify Mana drain & persistence.
                h.runAfterDelay(MagicData.CAST_GAP, () -> {
                    var t2 = spawnTarget(h, p);
                    float hp2 = t2.getHealth();
                    Casting.input(p, "start1");
                    h.runAfterDelay(40, () -> {
                        h.assertTrue(t2.getHealth() < hp2, "Kobold full spell hit target");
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
        });
    }

    @GameTest(template = "empty", batch = "step310", timeoutTicks = 180)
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

            // Also verify Beast Soul picker works end-to-end.
            var bp = mage(h, School.BEAST, 63, 1);
            var bd = PlayerStore.INSTANCE.magic(bp);
            h.assertTrue(ArsenalRules.grant(MagicKits.active(), bd, "arcaneguilds:soul_sand_beast"), "Grant Sand Beast Soul");
            Casting.input(bp, "item");
            h.assertTrue(Casting.inForm(bp, "arcaneguilds:sand_beast_partial"), "Drew Sand Beast partial");
            h.assertTrue(Casting.slotDef(bp, bd, 1).id().equals("arcaneguilds:sand_beast_dune_crush"), "Sand Beast partial 1");
            h.assertTrue(Casting.slotDef(bp, bd, 2).id().equals("arcaneguilds:sand_beast_grit_storm"), "Sand Beast partial 2");
            Casting.clear(bp);
            h.succeed();
        });
    }
}
