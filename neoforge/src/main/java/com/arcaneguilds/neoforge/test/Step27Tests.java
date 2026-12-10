package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.item.SpellScrollItem;
import com.arcaneguilds.magic.progress.Mastery;
import com.arcaneguilds.magic.progress.XpCurve;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 2.7: mastery from real hits, a move growing, Spell Scrolls and the Arsenal shelf on the server. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step27Tests {
    static final String EAGLE = "arcaneguilds:ice_make_eagle", LANCE = "arcaneguilds:ice_make_lance";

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

    private static LivingEntity target(GameTestHelper h, int x, int z) {
        LivingEntity t = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(x, 2, z));
        t.setNoGravity(true);
        t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        t.setHealth(1000f);
        return t;
    }

    @GameTest(template = "empty", batch = "step27", timeoutTicks = 120)
    public static void aHitCountsAUseAndTheTwoStarMoveGrows(GameTestHelper h) {
        var p = mage(h, School.ICE_MAKE, 20, 1, 1);
        var d = PlayerStore.INSTANCE.magic(p);
        var eagle = MagicKits.def(EAGLE);
        Mastery.addUses(p, d, eagle, 127); // step 2.11: one hit short of Level 2 (128 uses)
        h.assertTrue(Mastery.level(d, eagle) == 1, "Level 1 at 127 uses");
        h.assertFalse(d.loadout().learned().contains(LANCE), "Lance not learned yet");
        var t = target(h, 1, 6);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, t.getBoundingBox().getCenter());
        float mana = d.mana();
        int paid = Mastery.cost(d, eagle);
        h.assertTrue(paid == eagle.cost(), "Level 1 pays the full cost, got " + paid);
        Casting.input(p, "start1");
        h.runAfterDelay(eagle.windupTicks() + 20, () -> {
            h.assertTrue(t.getHealth() < 1000f, "Eagle hit the target");
            h.assertTrue(d.collection().uses(EAGLE) == 128, "One use per cast, got " + d.collection().uses(EAGLE));
            h.assertTrue(Mastery.level(d, eagle) == 2, "Level 2 at 128 uses");
            h.assertTrue(d.loadout().learned().contains(LANCE), "Eagle grew into Lance");
            h.assertTrue(Math.abs(mana - paid - d.mana()) < 3f, "Paid the mastery cost (allowing regen): "
                    + mana + " -> " + d.mana());
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step27")
    public static void scrollsTeachOnlyTheirOwnMagicAndAreUsedUp(GameTestHelper h) {
        var ice = mage(h, School.ICE_MAKE, 10, 1, 1);
        var fire = mage(h, School.FIRE, 10, 3, 1);
        var item = ModRegistry.SPELL_SCROLL.get();
        fire.setItemInHand(InteractionHand.MAIN_HAND, SpellScrollItem.of(item, LANCE, 1));
        item.use(h.getLevel(), fire, InteractionHand.MAIN_HAND);
        h.assertTrue(fire.getMainHandItem().getCount() == 1, "A Fire mage can't read an Ice-Make scroll");
        h.assertFalse(PlayerStore.INSTANCE.magic(fire).loadout().learned().contains(LANCE), "Fire learned nothing");
        ice.setItemInHand(InteractionHand.MAIN_HAND, SpellScrollItem.of(item, LANCE, 2));
        item.use(h.getLevel(), ice, InteractionHand.MAIN_HAND);
        h.assertTrue(PlayerStore.INSTANCE.magic(ice).loadout().learned().contains(LANCE), "Ice-Make mage learned Lance");
        h.assertTrue(ice.getMainHandItem().getCount() == 1, "One scroll used up");
        item.use(h.getLevel(), ice, InteractionHand.MAIN_HAND);
        h.assertTrue(ice.getMainHandItem().getCount() == 1, "A known move doesn't use up a scroll");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step27")
    public static void arsenalGiveRefusesOtherMagicsAndScrollGiveWorks(GameTestHelper h) {
        var p = mage(h, School.ICE_MAKE, 10, 1, 1);
        var fire = mage(h, School.FIRE, 10, 3, 1);
        var d = PlayerStore.INSTANCE.magic(p);
        var server = h.getLevel().getServer();
        var src = server.createCommandSourceStack();
        String name = p.getGameProfile().getName();
        server.getCommands().performPrefixedCommand(src, "fc arsenal give " + name + " creature_snow_tiger");
        h.assertTrue(d.collection().arsenal().contains("arcaneguilds:creature_snow_tiger"), "Snow Tiger on the shelf");
        server.getCommands().performPrefixedCommand(src, "fc arsenal give " + fire.getGameProfile().getName() + " creature_ape");
        h.assertTrue(PlayerStore.INSTANCE.magic(fire).collection().arsenal().isEmpty(), "Fire can't hold Ice-Make's entry");
        h.assertTrue(ArsenalRules.capacity(d) == 3, "Rank D holds 3");
        server.getCommands().performPrefixedCommand(src, "fc scroll give " + name + " ice_make_lance");
        h.assertTrue(p.getInventory().countItem(ModRegistry.SPELL_SCROLL.get()) == 1, "/fc scroll give gave a scroll");
        h.succeed();
    }
}
