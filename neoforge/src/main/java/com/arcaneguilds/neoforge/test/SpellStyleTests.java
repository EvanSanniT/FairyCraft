package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.cosmetic.SpellStyles;
import com.arcaneguilds.magic.cosmetic.SpellStyles.Feat;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.BossRematchRules;
import com.arcaneguilds.quest.BossTwists;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** Spell styles: earned with feats, worn in four parts that mix, and seen by everyone near. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class SpellStyleTests {
    @GameTest(template = "empty", batch = "spell_styles")
    public static void featsUnlockStylesAndTheFourPartsMix(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        Casting.state(p).rebind(School.FIRE);
        h.assertFalse(Wardrobe.equip(p, "style_burst_confetti"), "Locked before the feat");
        for (int i = 0; i < 25; i++) {
            var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 2);
            Progression.awardMobKill(p, zombie);
            zombie.discard();
        }
        h.assertTrue(SpellStyles.done(p, Feat.FINISHED) == 25, "Every monster counts once");
        h.assertTrue(Wardrobe.equip(p, "style_burst_confetti") && Wardrobe.equip(p, "style_colour_sakura"), "Earned at 10 and 25");
        h.assertFalse(Wardrobe.equip(p, "style_circle_crystal"), "Not yet at 50");
        SpellStyles.rematch(p, 1, .1f);
        h.assertTrue(Wardrobe.equip(p, "style_trail_snow") && Wardrobe.equip(p, "style_trail_hearts"), "A rematch won with little health left");
        h.assertFalse(Wardrobe.equip(p, "style_circle_dragon_eye"), "Not a Nightmare");
        SpellStyles.rematch(p, BossRematchRules.NIGHTMARE, 1);
        h.assertTrue(Wardrobe.equip(p, "style_circle_dragon_eye"), "A Nightmare");

        var style = Wardrobe.Look.fromTag(Wardrobe.look(p).toTag()).style();
        h.assertTrue(style.equals(new SpellStyles.Picks("style_colour_sakura", "style_circle_dragon_eye", "style_trail_hearts", "style_burst_confetti")),
                "Others are told all four parts, but got " + style);
        Wardrobe.equip(p, "style_trail_hearts");
        h.assertTrue(Wardrobe.look(p).style().trail().isEmpty(), "A second click takes it off");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "spell_styles")
    public static void eachTwistCountsOnceAndThePageKnowsHowFar(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var all = BossTwists.values();
        SpellStyles.twists(p, List.of(all[0], all[1]));
        SpellStyles.twists(p, List.of(all[1], all[0]));
        SpellStyles.twists(p, List.of(all[1], all[2]));
        h.assertTrue(SpellStyles.done(p, Feat.TWISTS) == 3, "Three different twists");
        var out = new CompoundTag();
        Wardrobe.writeState(p, out);
        h.assertTrue(SpellStyles.progress(out.getCompound("wardrobe"), SpellStyles.get("style_burst_feathers")) == 3, "The page shows 3 of 4");
        SpellStyles.twists(p, List.of(all[3]));
        h.assertTrue(Wardrobe.equip(p, "style_burst_feathers"), "Four of them");
        h.assertTrue(all.length >= SpellStyles.get("style_colour_seven_lacrima").need(), "There are enough twists for the rarest colour");
        h.succeed();
    }

    /** Only the hit that finishes a foe carries the burst. */
    @GameTest(template = "empty", batch = "spell_styles", timeoutTicks = 200)
    public static void onlyTheFinishingHitBursts(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setNoGravity(true);
        p.moveTo(h.absolutePos(new BlockPos(1, 44, 0)).getCenter());  // over the walls around the test
        Casting.state(p).rebind(School.FIRE);
        var m = MagicKits.def("arcaneguilds:ember_whip");
        var foe = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(1, 44, 3));
        foe.setNoGravity(true);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        foe.setHealth(1000);
        foe.moveTo(p.getX(), p.getY(), p.getZ() + 2.5);
        var hits = new ArrayList<Boolean>();
        Casting.setHitSinkForTest((caster, tag) -> {
            if (caster == p && !tag.getBoolean("dmg_only")) hits.add(tag.getBoolean("finish"));
        });
        Runnable cast = () -> {
            Casting.clear(p);
            p.lookAt(EntityAnchorArgument.Anchor.EYES, foe.getBoundingBox().getCenter());
            Casting.castPoolForTest(p, m);
        };
        cast.run();
        h.runAfterDelay(50, () -> {
            boolean plain = !hits.isEmpty() && !hits.contains(true);
            String first = hits + ", foe at " + foe.getHealth();
            hits.clear();
            foe.setHealth(.1f);
            foe.invulnerableTime = 0;
            if (plain) cast.run();
            h.runAfterDelay(50, () -> {
                Casting.setHitSinkForTest(null);
                Casting.clear(p);
                h.getLevel().getServer().getPlayerList().remove(p);
                h.assertTrue(plain, "A hit that leaves its foe standing has no burst: " + first);
                h.assertTrue(hits.contains(true), "The hit that finishes it has: " + hits);
                h.succeed();
            });
        });
    }
}
