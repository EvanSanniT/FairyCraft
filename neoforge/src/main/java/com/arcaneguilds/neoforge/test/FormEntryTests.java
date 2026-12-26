package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.Exceeds;
import com.arcaneguilds.magic.FormSlots;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.progress.XpCurve;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** Evan (Dec 26): everyone must be able to get into their forms. Presses the real keys for every form of every magic. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class FormEntryTests {
    private record Try(ServerPlayer mage, String what, String wanted) {}

    private static ServerPlayer mage(GameTestHelper h, School school, int level, int prestige) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setNoGravity(true);
        var d = Casting.state(p);
        d.rebind(school);
        d.setProgress(level, XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
        d.regen(d.maxMana());
        return p;
    }

    @GameTest(template = "empty", batch = "form-entry", timeoutTicks = 200)
    public static void everyMageGetsIntoEveryForm(GameTestHelper h) {
        var tries = new ArrayList<Try>();
        List<String> shut = new ArrayList<>();
        var catalog = MagicKits.active();
        for (School school : School.values()) {
            if (!catalog.isEnabled(school.id)) continue;
            for (int prestige : new int[] {0, 1, 2, 5}) {
                var probe = mage(h, school, 30, prestige);
                var options = FormSlots.equippable(catalog, Casting.state(probe));
                var partials = FormSlots.heldPartials(catalog, Casting.state(probe));
                h.getLevel().getServer().getPlayerList().remove(probe);
                for (var form : options) {
                    var p = mage(h, school, 30, prestige);
                    FormSlots.equip(catalog, Casting.state(p), form.id());
                    Casting.input(p, "exit");
                    tries.add(new Try(p, school.id + " P" + prestige + " V " + form.id(), form.id()));
                }
                for (var form : partials) {
                    var p = mage(h, school, 30, prestige);
                    FormSlots.pickHold(catalog, Casting.state(p), form.id());
                    Casting.input(p, "transform_key");
                    tries.add(new Try(p, school.id + " P" + prestige + " hold " + form.id(), form.id()));
                }
                if (TravelModes.modeFor(school.id) != null || Exceeds.forSchool(school.id) != null) {
                    var p = mage(h, school, 30, prestige);
                    Casting.input(p, "travel");
                    boolean in = TravelModes.activeMode(p) != null || Exceeds.activeExceed(p) != null || TravelModes.cooldown(p) > 0;
                    boolean wanted = prestige >= TravelModes.UNLOCK_PRESTIGE;    // Evan, Dec 11 and again Dec 26
                    if (in != wanted) shut.add(school.id + " P" + prestige + " H");
                    TravelModes.clear(p);
                    Casting.clear(p);
                    h.getLevel().getServer().getPlayerList().remove(p);
                }
            }
        }
        h.runAfterDelay(40, () -> {
            for (var t : tries) {
                var held = Casting.heldAnyFormForTest(t.mage);
                if (held == null || !held.id().equals(t.wanted)) shut.add(t.what);
                Casting.clear(t.mage);
                h.getLevel().getServer().getPlayerList().remove(t.mage);
            }
            h.assertTrue(shut.isEmpty() && tries.size() > 20, "These forms did not open: " + shut);
            h.succeed();
        });
    }
}
