package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.FormSlots;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.ManaCharge;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.Stats;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 4.2 (Evan, Dec 18): holding J charges Mana 4x faster; moving stops it. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step42Tests {
    private static ServerPlayer mage(GameTestHelper h) {
        return mage(h, School.FIRE);
    }

    private static ServerPlayer mage(GameTestHelper h, School school) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 12, 1))));
        p.setNoGravity(true);
        p.setDeltaMovement(Vec3.ZERO);
        p.setOnGround(true);
        var data = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(data.bind(school, 0), "The mage can pick its initial school");
        Power.syncAttributes(p);
        return p;
    }

    @GameTest(template = "empty", batch = "step42", timeoutTicks = 120)
    public static void manaChargeFillsFaster(GameTestHelper h) {
        var p = mage(h);
        var d = PlayerStore.INSTANCE.magic(p);
        d.drain(d.mana(), p.server.overworld().getGameTime());
        h.assertTrue(ManaCharge.start(p), "Charging starts on the ground with Mana to fill");
        float perSecond = 6f * ManaCharge.MULTIPLIER * Stats.regenMultiplier(d);
        h.runAfterDelay(45, () -> {
            p.setDeltaMovement(Vec3.ZERO);
            h.assertTrue(ManaCharge.charging(p), "Still charging while standing still");
            h.assertTrue(d.mana() >= perSecond * 1.9f,
                    "Charging fills about 4x faster: " + d.mana() + " after ~2 s, want " + perSecond * 2);
            ManaCharge.stop(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step42", timeoutTicks = 80)
    public static void movingStopsTheCharge(GameTestHelper h) {
        var p = mage(h);
        var d = PlayerStore.INSTANCE.magic(p);
        d.drain(d.mana(), p.server.overworld().getGameTime());
        h.assertTrue(ManaCharge.start(p), "Charging starts");
        h.runAfterDelay(5, () -> p.teleportTo(p.getX() + 2, p.getY(), p.getZ()));
        h.runAfterDelay(30, () -> {
            h.assertFalse(ManaCharge.charging(p), "Moving away stops the charge");
            h.succeed();
        });
    }

    /** Step 4.2: H takes the partial form picked in the Forms tab (Beast: Iron Bull or Lizardman); H again lets go. */
    @GameTest(template = "empty", batch = "step42", timeoutTicks = 120)
    public static void hTakesThePickedPartialForm(GameTestHelper h) {
        var p = mage(h, School.find("arcaneguilds:beast"));
        var d = PlayerStore.INSTANCE.magic(p);
        d.regen(d.maxMana());
        var catalog = MagicKits.active();
        var partials = FormSlots.heldPartials(catalog, d);
        h.assertTrue(partials.size() >= 2, "Beast knows two partial forms, got " + partials.size());
        var pick = partials.get(1);
        h.assertTrue(FormSlots.pickHold(catalog, d, pick.id()), "The second partial can go on H");
        h.assertTrue(FormSlots.holdPartial(catalog, d) == pick, "H now takes " + pick.id());
        h.assertFalse(FormSlots.pickHold(catalog, d, FormSlots.FULL_PICK), "No full form before Prestige I");
        Casting.input(p, "transform_key");
        h.runAfterDelay(40, () -> {
            h.assertTrue(Casting.hasForm(p), "H transformed into " + pick.id());
            Casting.input(p, "transform_key");
            h.runAfterDelay(5, () -> {
                h.assertFalse(Casting.hasForm(p), "H again lets the form go");
                h.succeed();
            });
        });
    }

    /** Step 4.2 (Evan, Dec 18): Lightning Flame Dragon Mode swaps its own 4 spells onto the bar while it runs. */
    @GameTest(template = "empty", batch = "step42", timeoutTicks = 80)
    public static void dualModePutsItsOwnSpellsOnTheBar(GameTestHelper h) {
        String flame = "arcaneguilds:lightning_flame_mode";
        var p = Step37Tests.mage(h, School.FIRE_DRAGON_SLAYER, 12, 1, 1, 85, 0);
        var d = PlayerStore.INSTANCE.magic(p);
        var before = Casting.slotDef(p, d, 1);
        h.assertTrue(PowerUps.unlock(p, flame) && PowerUps.equip(p, flame) && PowerUps.toggle(p), "The mode starts");
        var spells = MagicKits.active().powerUps().get(flame).spells();
        h.assertTrue(spells.size() == 4, "The mode carries 4 spells, got " + spells.size());
        for (int slot = 1; slot <= 4; slot++) {
            var m = Casting.slotDef(p, d, slot);
            h.assertTrue(m != null && m.id().equals(spells.get(slot - 1)),
                    "Slot " + slot + " casts " + spells.get(slot - 1) + ", got " + (m == null ? "nothing" : m.id()));
        }
        PowerUps.stop(p, false);
        var after = Casting.slotDef(p, d, 1);
        h.assertTrue(after != null && after.equals(before), "The normal bar comes back when the mode ends");
        h.succeed();
    }
}
