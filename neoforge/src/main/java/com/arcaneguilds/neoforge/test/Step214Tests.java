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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 2.14: G draws an Arsenal item, the bar becomes its loadout, and its spells cast with it in hand. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step214Tests {
    static final String HW = "arcaneguilds:armor_heavens_wheel", TRINITY = "arcaneguilds:trinity_sword",
            BLUMEN = "arcaneguilds:heavens_wheel_blumenblatt";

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
        h.assertTrue(Casting.slotDef(p, d, 1) == null, "Empty hands cast nothing");
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), d, HW), "Heaven's Wheel Armor on the shelf");
        d.setCollection(d.collection().withCarried(java.util.List.of(HW)));
        Casting.input(p, "item");
        h.assertTrue(Casting.drawnItem(p).equals(HW), "G drew Heaven's Wheel Armor");
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals(BLUMEN), "Its own spell leads the bar");
        // Like LedgerTests.attack: a floating creeper 5 blocks ahead on a stone block, cast right away.
        var target = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 2, 6));
        target.setNoGravity(true);
        h.getLevel().setBlockAndUpdate(target.blockPosition().below(), Blocks.STONE.defaultBlockState());
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        float hp = p.getHealth(), targetHp = target.getHealth();
        Casting.input(p, "start2");
        h.runAfterDelay(MagicKits.def(TRINITY).windupTicks() + 13, () -> {
            h.assertTrue(target.getHealth() < targetHp, "Trinity Sword hit; mana " + d.mana()
                    + ", source " + p.position() + ", target " + target.position());
            h.assertTrue(p.getHealth() >= hp, "The caster is unhurt");
        });
        h.runAfterDelay(MagicKits.def(TRINITY).windupTicks() + 13 + Casting.ITEM_SWAP_TICKS, () -> {
            Casting.input(p, "item");
            h.assertTrue(Casting.drawnItem(p).equals("arcaneguilds:armor_heart_kreuz"), "X again draws the next one, the start armour");
            h.assertTrue(Casting.slotDef(p, d, 1).id().equals("arcaneguilds:heart_kreuz_cross_cut"), "The bar changed with it");
            Casting.clear(p);
            h.succeed();
        });
    }
}
