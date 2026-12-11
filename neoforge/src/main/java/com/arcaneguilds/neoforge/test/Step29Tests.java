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

/** Steps 2.9/2.10: V takes the equipped full form and its own loadout; partial forms stay spells. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step29Tests {
    static final String SATAN = "arcaneguilds:satan_soul", SATAN_FULL = "arcaneguilds:satan_soul_full",
            EXTINCTOR = "arcaneguilds:soul_extinctor", EVIL = "arcaneguilds:evil_explosion",
            IRON_BULL = "arcaneguilds:beast_arm_iron_bull", BEAST_FULL = "arcaneguilds:beast_soul_full";

    private static ServerPlayer mage(GameTestHelper h, School s, int level) {
        return mage(h, s, level, 0);
    }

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

    @GameTest(template = "empty", batch = "step29", timeoutTicks = 120)
    public static void vTakesTheFullFormAndItsOwnLoadout(GameTestHelper h) {
        var p = mage(h, School.DEMON, 63, 1);
        var d = PlayerStore.INSTANCE.magic(p);
        var c = MagicKits.active();
        LoadoutRules.learn(c, d, EVIL);
        h.assertTrue(LoadoutRules.setForm(c, d, MagicKits.def(SATAN_FULL), java.util.List.of(EVIL, EXTINCTOR)),
                "Full form loadout saved");
        h.assertTrue(Casting.slotDef(p, d, 1).id().equals(EXTINCTOR), "Normal slot 1 is Soul Extinctor");
        h.assertTrue(Casting.slotDef(p, d, 2).id().equals(EVIL), "Evil Explosion is Demon's second starter");
        Casting.input(p, "exit"); // V
        h.runAfterDelay(MagicKits.def(SATAN_FULL).windupTicks() + 2, () -> {
            h.assertTrue(Casting.inForm(p, SATAN_FULL), "V took the equipped full form");
            h.assertTrue(Casting.slotDef(p, d, 1).id().equals(EVIL), "Slot 1 is now Evil Explosion");
            h.assertTrue(Casting.slotDef(p, d, 2).id().equals(EXTINCTOR), "Then Soul Extinctor");
            h.assertTrue(Casting.slotDef(p, d, 3) == null, "The full form takes no slot");
            h.assertTrue(com.arcaneguilds.magic.MagicKits.role(d) == com.arcaneguilds.magic.kit.MagicRole.ATTACKER,
                    "Full Satan Soul fights as an attacker");
            long now = p.server.overworld().getGameTime();
            h.runAfterDelay(MagicData.CAST_GAP, () -> Casting.input(p, "start1"));
            h.runAfterDelay(MagicData.CAST_GAP + MagicKits.def(EVIL).windupTicks() + 4, () -> {
                h.assertTrue(d.readyAt(MagicKits.def(EVIL)) > now, "Evil Explosion cast from the form's bar");
                Casting.input(p, "exit"); // V again
                h.assertFalse(Casting.hasForm(p), "V again lets the form go");
                h.assertTrue(Casting.slotDef(p, d, 1).id().equals(EXTINCTOR), "Back to the normal bar");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step29", timeoutTicks = 80)
    public static void partialFormsStaySpellsAndFullFormsWaitForPrestige(GameTestHelper h) {
        var p = mage(h, School.BEAST, 20);
        var d = PlayerStore.INSTANCE.magic(p);
        Casting.input(p, "exit"); // V before Prestige I: nothing to take
        h.runAfterDelay(MagicKits.def(BEAST_FULL).windupTicks() + 2, () -> {
            h.assertFalse(Casting.hasForm(p), "No full form before Prestige I");
            Casting.input(p, "start1"); // Iron Bull, a partial form, from its slot
            h.runAfterDelay(MagicKits.def(IRON_BULL).windupTicks() + 2, () -> {
                h.assertTrue(Casting.inForm(p, IRON_BULL), "Iron Bull cast from slot 1");
                h.assertTrue(Casting.slotDef(p, d, 1).id().equals(IRON_BULL), "A partial form keeps the normal bar");
                Casting.clear(p);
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
