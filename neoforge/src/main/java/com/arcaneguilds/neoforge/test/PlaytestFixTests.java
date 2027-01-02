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

    /**
     * Sensory Link passes a hit on to the others it holds. A linked mage who had cast nothing yet got their first caster
     * state in the middle of the walk over all of them, which threw and took the server down.
     */
    @GameTest(template = "empty", batch = "review-link", timeoutTicks = 200)
    public static void aSharedHitOnAFreshMageIsSafe(GameTestHelper h) {
        var link = MagicKits.def("arcaneguilds:sensory_link");
        var hit = MagicTrainingTests.survivalPlayer(h);
        var linked = new java.util.ArrayList<net.minecraft.server.level.ServerPlayer>();
        for (int i = 0; i < 4; i++) linked.add(MagicTrainingTests.survivalPlayer(h));
        var casters = new java.util.ArrayList<net.minecraft.server.level.ServerPlayer>();
        for (int i = 0; i < 4; i++) casters.add(MagicTrainingTests.survivalPlayer(h));
        var all = new java.util.ArrayList<>(casters);
        all.addAll(linked);
        all.add(hit);
        for (var p : all) {
            p.setNoGravity(true);
            p.moveTo(h.absolutePos(new BlockPos(2, 3, 2)).getCenter());
        }
        h.runAfterDelay(65, () -> {                          // new players can't be hurt for their first 60 ticks
            for (int i = 0; i < casters.size(); i++) Casting.linkForTest(casters.get(i), link, 40, hit, linked.get(i));
            float[] before = new float[linked.size()];
            for (int i = 0; i < before.length; i++) before[i] = linked.get(i).getHealth();
            hit.hurt(h.getLevel().damageSources().generic(), 6);
            for (int i = 0; i < before.length; i++)
                h.assertTrue(linked.get(i).getHealth() < before[i], "linked mage " + i + " feels the hit: " + linked.get(i).getHealth());
            for (var p : all) {
                Casting.clear(p);
                h.getLevel().getServer().getPlayerList().remove(p);
            }
            h.succeed();
        });
    }

    /** Blink did nothing for a mage on the ground who looked even a little down: its first step ended in the floor. */
    @GameTest(template = "empty", batch = "review-blink", timeoutTicks = 60)
    public static void blinkSlidesAlongTheGround(GameTestHelper h) {
        for (int x = 1; x <= 3; x++) for (int z = 0; z <= 9; z++) {
            h.setBlock(new BlockPos(x, 2, z), net.minecraft.world.level.block.Blocks.STONE);
            for (int y = 3; y <= 6; y++) h.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.AIR);
        }
        for (School school : new School[] {School.TELEPORT, School.CELESTIAL_SPIRIT}) {
            var p = MagicTrainingTests.survivalPlayer(h);
            var d = Casting.state(p);
            d.rebind(school);
            d.setProgress(100, 0, 2);
            d.regen(d.maxMana());
            var from = net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 3, 1)));
            p.moveTo(from.x, from.y, from.z, 0, 15);
            var aim = net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 2, 8)));
            p.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
            float mana = d.mana();
            Casting.input(p, "travel");
            h.assertTrue(p.position().distanceTo(from) > 2 && d.mana() < mana, school.id + " blinks along the ground, moved " + p.position().distanceTo(from));
            h.assertTrue(p.getY() >= from.y - .01, school.id + " stays above the floor");
            Casting.clear(p);
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }
}
