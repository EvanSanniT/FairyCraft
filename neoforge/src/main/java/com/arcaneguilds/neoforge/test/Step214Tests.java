package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 2.14: G draws an Arsenal item, the bar becomes its loadout, and its spells cast with it in hand. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step214Tests {
    static final String HW = "arcaneguilds:armor_heavens_wheel", TRINITY = "arcaneguilds:trinity_sword",
            MOON = "arcaneguilds:black_wing_moon_flash";

    @GameTest(template = "empty", batch = "step214", timeoutTicks = 120)
    public static void drawingAnItemSwapsTheBarAndCasts(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 1))));
        p.setNoGravity(true);
        var d = PlayerStore.INSTANCE.magic(p);
        d.bind(School.SWORD_MAGIC, 0);
        d.setProgress(63, XpCurve.xpForLevel(63, 0, MagicKits.progression()), 0);
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals(MOON), "Empty hands: the normal bar");
        Casting.input(p, "item");
        h.assertTrue(Casting.drawnItem(p).isEmpty(), "Nothing to draw without an item");
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), d, HW), "Heaven's Wheel Armor on the shelf");
        Casting.input(p, "item");
        h.assertTrue(Casting.drawnItem(p).equals(HW), "G drew Heaven's Wheel Armor");
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals(TRINITY), "Its own spell leads the bar");
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 6));
        float hp = p.getHealth();
        h.runAfterDelay(2, () -> {
            p.lookAt(EntityAnchorArgument.Anchor.EYES, zombie.getBoundingBox().getCenter());
            Casting.input(p, "start1");
        });
        h.runAfterDelay(MagicKits.def(TRINITY).windupTicks() + 8, () -> {
            h.assertTrue(zombie.getHealth() < zombie.getMaxHealth() || !zombie.isAlive(), "Trinity Sword hit");
            h.assertTrue(p.getHealth() >= hp, "The caster is unhurt");
        });
        h.runAfterDelay(MagicKits.def(TRINITY).windupTicks() + 8 + Casting.ITEM_SWAP_TICKS, () -> {
            Casting.input(p, "item");
            h.assertTrue(Casting.drawnItem(p).isEmpty(), "G again puts the last item away");
            h.assertTrue(Casting.slotDef(p, d, 1).id().equals(MOON), "Back to the normal bar");
            Casting.clear(p);
            h.succeed();
        });
    }
}
