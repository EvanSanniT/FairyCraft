package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.School;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Phase 4 Part 5 GameTests: combat feel (cast input buffer). */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class CombatFeelTests {
    private CombatFeelTests() {}

    /** A cast pressed in the last 4 ticks before its spell is ready goes off on its own; an earlier press does not. */
    @GameTest(template = "empty", batch = "combat-feel", timeoutTicks = 80)
    public static void castPressedJustBeforeReadyStillGoesOff(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var d = Casting.state(p);
        d.rebind(School.FIRE);
        d.regen(d.maxMana());
        d.clearCooldownsForTest();
        var m = Casting.slotDef(p, d, 1);
        h.assertTrue(m != null, "Fire has a slot 1 spell");
        long now = p.server.overworld().getGameTime();
        d.holdReady(m.id(), now + 3);
        Casting.input(p, "start1");
        h.assertTrue(d.lastCast() == 0, "Nothing is cast while the spell is still cooling down");
        h.runAfterDelay(30, () -> {
            h.assertTrue(d.lastCast() >= now + 3, "The buffered press cast the spell once it was ready: " + d.lastCast());
            Casting.clear(p);
            d.regen(d.maxMana());
            d.clearCooldownsForTest();
            long later = p.server.overworld().getGameTime();
            d.holdReady(m.id(), later + 12);
            Casting.input(p, "start1");
            h.runAfterDelay(30, () -> {
                h.assertTrue(d.lastCast() == 0, "A press 12 ticks early is not remembered");
                Casting.clear(p);
                h.succeed();
            });
        });
    }
}
