package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.XpCurve;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 2.9: the spell bar swaps to a transformation's own loadout, and back when the form ends. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step29Tests {
    static final String SATAN = "arcaneguilds:satan_soul", EXTINCTOR = "arcaneguilds:soul_extinctor",
            EVIL = "arcaneguilds:evil_explosion";

    private static ServerPlayer mage(GameTestHelper h, School s, int level) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 1))));
        p.setNoGravity(true);
        var d = PlayerStore.INSTANCE.magic(p);
        d.bind(s, 0);
        d.setProgress(level, XpCurve.xpForLevel(level, 0, MagicKits.progression()), 0);
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        return p;
    }

    @GameTest(template = "empty", batch = "step29", timeoutTicks = 120)
    public static void satanSoulBringsItsOwnLoadout(GameTestHelper h) {
        var p = mage(h, School.DEMON, 63);
        var d = PlayerStore.INSTANCE.magic(p);
        LoadoutRules.learn(MagicKits.active(), d, EVIL);
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals(EXTINCTOR), "Out of form slot 1 is Soul Extinctor");
        h.assertTrue(Casting.slotDef(p, d, 3) == null, "Evil Explosion never sits in the normal bar");
        Casting.input(p, "start2");
        int enter = MagicKits.def(SATAN).windupTicks() + 2;
        h.runAfterDelay(enter, () -> {
            h.assertTrue(Casting.inForm(p, SATAN), "In Satan Soul");
            h.assertTrue(Casting.slotDef(p, d, 1).id().equals(EVIL), "Slot 1 is now Evil Explosion");
            h.assertTrue(Casting.slotDef(p, d, 2).id().equals(EXTINCTOR), "Then Soul Extinctor");
            h.assertTrue(Casting.slotDef(p, d, 3).id().equals(SATAN), "The form sits last");
            long now = p.server.overworld().getGameTime();
            h.runAfterDelay(MagicData.CAST_GAP, () -> Casting.input(p, "start1"));
            h.runAfterDelay(MagicData.CAST_GAP + MagicKits.def(EVIL).windupTicks() + 4, () -> {
                h.assertTrue(d.readyAt(MagicKits.def(EVIL)) > now, "Evil Explosion cast inside the form");
                Casting.clear(p);
                h.assertTrue(Casting.slotDef(p, d, 1).id().equals(EXTINCTOR), "Back to the normal bar");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step29")
    public static void anOrdinaryMobGivesNoSoul(GameTestHelper h) {
        var p = mage(h, School.DEMON, 20);
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        h.assertTrue(ArsenalRules.onMobDefeated(p, zombie) == null, "No Demon soul comes from a zombie");
        h.assertTrue(PlayerStore.INSTANCE.magic(p).collection().arsenal().isEmpty(), "Shelf stays empty");
        h.succeed();
    }
}
