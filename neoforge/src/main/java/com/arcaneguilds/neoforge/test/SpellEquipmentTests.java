package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SpellPlaytest;
import com.arcaneguilds.magic.kit.MoveDef;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class SpellEquipmentTests {
    private static ServerPlayer mage(GameTestHelper h, School school) {
        var mage = MagicTrainingTests.survivalPlayer(h);
        mage.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 1))));
        mage.setNoGravity(true);
        Casting.state(mage).rebind(school);
        ModNetwork.claim(mage);
        var target = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 2, 5));
        target.setNoGravity(true);
        mage.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        return mage;
    }

    private static MoveDef move(String id) {
        return MagicKits.def("arcaneguilds:" + id);
    }

    private static void grant(GameTestHelper h, ServerPlayer mage, String id) {
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), Casting.state(mage), "arcaneguilds:" + id),
                "Grant the fixture's " + id);
    }

    private static void finish(GameTestHelper h, ServerPlayer mage, MoveDef move) {
        h.runAfterDelay(move.windupTicks() + 12, () -> {
            h.assertTrue(Casting.state(mage).readyAt(move) > 0, "The matching equipment allowed " + move.id());
            Casting.clear(mage);
            mage.server.getPlayerList().remove(mage);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "spell-equipment", timeoutTicks = 160)
    public static void requipRequiresRightArmourThroughRelease(GameTestHelper h) {
        var mage = mage(h, School.SWORD_MAGIC);
        var spell = move("armor_black_wing_moon_flash");
        var data = Casting.state(mage);
        // Unowned armour cannot be cast even while wearing another owned armour.
        grant(h, mage, "armor_adamantine");
        Casting.setDrawnItem(mage, "arcaneguilds:armor_adamantine");
        Casting.castPoolForTest(mage, spell);
        h.runAfterDelay(spell.windupTicks() + 8, () -> {
            h.assertTrue(data.readyAt(spell) == 0, "Unowned Black Wing cannot start Moon Flash");
            grant(h, mage, "armor_black_wing");
            Casting.castPoolForTest(mage, spell);
            // Dec 24 rule: owning the armour lets its spell flash it on mid-fight from another armour.
            h.assertTrue("arcaneguilds:armor_black_wing".equals(com.arcaneguilds.magic.Armour.look(mage)),
                    "Casting Moon Flash flashes Black Wing onto the mage");
            // Losing ownership during wind-up must still prevent the commit.
            ArsenalRules.remove(data, "arcaneguilds:armor_black_wing");
            h.runAfterDelay(spell.windupTicks() + 8, () -> {
                h.assertTrue(data.readyAt(spell) == 0, "Losing ownership during wind-up prevents the commit");
                grant(h, mage, "armor_black_wing");
                Casting.setDrawnItem(mage, "arcaneguilds:armor_adamantine");
                SpellPlaytest.cast(mage, spell);
                finish(h, mage, spell);
            });
        });
    }

    @GameTest(template = "empty", batch = "spell-equipment", timeoutTicks = 140)
    public static void takeOverSpellRequiresItsSoulForm(GameTestHelper h) {
        var mage = mage(h, School.DEMON);
        var spell = move("goblin_sneak_bite");
        var data = Casting.state(mage);
        grant(h, mage, "soul_goblin");
        // A drawn id without an active partial transformation must never authorize a soul spell.
        Casting.setDrawnItem(mage, spell.form());
        Casting.castPoolForTest(mage, spell);
        h.runAfterDelay(spell.windupTicks() + 8, () -> {
            h.assertTrue(data.readyAt(spell) == 0, "Drawn entry alone cannot cast the Goblin spell");
            Casting.setDrawnItem(mage, "");
            Casting.input(mage, "item");
            h.assertTrue(Casting.inForm(mage, "arcaneguilds:goblin_partial"), "Drawing Goblin enters its partial form");
            SpellPlaytest.cast(mage, spell);
            finish(h, mage, spell);
        });
    }

    @GameTest(template = "empty", batch = "spell-equipment", timeoutTicks = 140)
    public static void celestialSpellRequiresTheMatchingDrawnKey(GameTestHelper h) {
        var mage = mage(h, School.CELESTIAL_SPIRIT);
        var spell = move("sagittarius_arrow_barrage");
        var data = Casting.state(mage);
        grant(h, mage, "key_leo");
        Casting.setDrawnItem(mage, "arcaneguilds:key_leo");
        Casting.castPoolForTest(mage, spell);
        h.runAfterDelay(spell.windupTicks() + 8, () -> {
            h.assertTrue(data.readyAt(spell) == 0, "Without Sagittarius's key, Leo cannot cast Sagittarius's barrage");
            grant(h, mage, "key_sagittarius");
            // Dec 24 rule: once owned, Sagittarius's key can quick-draw even while Leo is drawn.
            SpellPlaytest.cast(mage, spell);
            finish(h, mage, spell);
        });
    }

    @GameTest(template = "empty", batch = "spell-equipment", timeoutTicks = 140)
    public static void legacyCelestialFocusMustBeInHandOrDrawn(GameTestHelper h) {
        var mage = mage(h, School.CELESTIAL_SPIRIT);
        var spell = move("open_gate_aquarius");
        var data = Casting.state(mage);
        SpellPlaytest.equipFocus(mage, spell);
        ItemStack aquarius = mage.getMainHandItem().copy();
        mage.getInventory().setItem(10, aquarius);
        mage.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        SpellPlaytest.equipFocus(mage, move("open_gate_leo"));
        Casting.input(mage, "start2");
        h.runAfterDelay(spell.windupTicks() + 8, () -> {
            h.assertTrue(data.readyAt(spell) == 0, "Aquarius in inventory and Leo in hand cannot open Aquarius's gate");
            SpellPlaytest.cast(mage, spell);
            finish(h, mage, spell);
        });
    }
}
