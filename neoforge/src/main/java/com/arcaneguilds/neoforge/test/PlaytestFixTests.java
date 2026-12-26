package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.HolderItems;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Evan's playtest of 0.9.7 (Dec 26) found. Every spell in a busy fight is checked by the release playtest. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class PlaytestFixTests {
    /** "Tornado shot isn't doing damage": a creature that was just hurt by something else ignored the spell. */
    @GameTest(template = "empty", batch = "playtest-097", timeoutTicks = 100)
    public static void aSpellHurtsRightAfterAnotherHit(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setNoGravity(true);
        p.moveTo(h.absolutePos(new BlockPos(2, 2, 0)).getCenter());
        Casting.state(p).rebind(School.GUNS_MAGIC);
        HolderItems.login(p);
        var foe = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 2, 4));
        foe.setNoGravity(true);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        foe.setHealth(1000);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, foe.getBoundingBox().getCenter());
        var spell = MagicKits.def("arcaneguilds:tornado_shot");
        float[] spellDamage = {0};
        Casting.castPoolForTest(p, spell);
        for (int t = 1; t <= 60; t++) h.runAfterDelay(t, () -> {
            // What the spell took since the last blow of the bystander below, whose own hits are healed away.
            spellDamage[0] += Math.max(0, 1000 - foe.getHealth());
            foe.setHealth(1000);
            foe.invulnerableTime = 0;
            foe.hurt(h.getLevel().damageSources().generic(), 50);
            foe.setHealth(1000);
        });
        h.runAfterDelay(62, () -> {
            h.assertTrue(spellDamage[0] > 1, "Tornado Shot hurts a foe under fire, dealt " + spellDamage[0]);
            Casting.clear(p);
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    /** "The spell loadout symbols are gone": the bar of a Holder mage with empty hands had nothing on it. */
    @GameTest(template = "empty", batch = "playtest-097")
    public static void theBarStaysFilledWithEmptyHands(GameTestHelper h) {
        for (School school : new School[] {School.GUNS_MAGIC, School.SWORD_MAGIC, School.CARD_MAGIC, School.CELESTIAL_SPIRIT,
                School.SEITH_MAGIC, School.EDOLAS_STAVES, School.GRAVITY_SWORD}) {
            var p = MagicTrainingTests.survivalPlayer(h);
            Casting.state(p).rebind(school);
            HolderItems.login(p);
            Casting.setDrawnItem(p, "");
            var t = ModNetwork.stateTag(p, false, false);
            h.assertTrue(t.getBoolean("hands_empty") && !t.getString("slot1").isEmpty(), school.id + " shows its spells: " + t.getString("slot1"));
            Casting.input(p, "item");
            t = ModNetwork.stateTag(p, false, false);
            h.assertTrue(!t.getBoolean("hands_empty") && !t.getString("slot1").isEmpty(), school.id + " with an item in hand");
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }
}
