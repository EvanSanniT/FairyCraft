package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.IcedShell;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 4.6 (Evan, Dec 19): Iced Shell kills the caster and seals the target; the fight counts as nobody's win. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step46Tests {
    @GameTest(template = "empty", batch = "step46", timeoutTicks = 100)
    public static void icedShellSealsTheTargetAndTheCasterDiesWithNoWinner(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(p).bind(School.ICE_MAKE, 0), "Bind Ice-Make");
        var foe = h.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        var other = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        foe.hurt(foe.damageSources().mobAttack(other), 4);
        float hurtHealth = foe.getHealth();
        var shell = MagicKits.def("arcaneguilds:iced_shell");
        h.assertTrue(shell != null && IcedShell.is(shell), "Iced Shell is a wave A move");
        h.assertTrue(IcedShell.seal(p, shell, foe), "The seal lands");
        h.assertTrue(p.isDeadOrDying(), "The caster gives their life");
        h.assertTrue(p.getKillCredit() == null, "Nobody is credited with the caster's death");
        h.assertTrue(IcedShell.sealed(foe), "The target is sealed");
        h.assertTrue(foe.isAlive() && foe.isNoAi(), "Sealed, not killed: it can't act");
        h.assertFalse(foe.hurt(foe.damageSources().mobAttack(other), 10), "Nothing can hurt a sealed target");
        h.assertTrue(foe.getHealth() == hurtHealth, "Its health stays put while sealed");
        h.assertFalse(IcedShell.seal(p, shell, foe), "A dead caster can't seal again");
        h.runAfterDelay(5, () -> {
            h.assertTrue(IcedShell.sealed(foe), "Still sealed a moment later");
            h.assertTrue(foe.getTicksFrozen() >= foe.getTicksRequiredToFreeze(), "Frozen solid");
            h.succeed();
        });
    }
}
