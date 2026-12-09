package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.PersonalBests;
import com.arcaneguilds.magic.progress.Stat;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** Step 2.5: the player menu's server side (fixed magic, op rebind, personal bests). */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step25Tests {
    private static ServerPlayer mage(GameTestHelper h, School s, int x, int z) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, 2, z))));
        p.setNoGravity(true);
        PlayerStore.INSTANCE.magic(p).bind(s, 0);
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        return p;
    }

    @GameTest(template = "empty", batch = "step25")
    public static void magicIsFixedAfterThePickButOpsCanMoveAMage(GameTestHelper h) {
        var m = mage(h, School.FIRE, 1, 1);
        var data = PlayerStore.INSTANCE.magic(m);
        var server = h.getLevel().getServer();
        var src = server.createCommandSourceStack();
        String name = m.getGameProfile().getName();
        server.getCommands().performPrefixedCommand(src, "fc rank set " + name + " 40");
        data.setRecords(new MagicData.Records(150f, 30f, 4, 2, 40));
        h.assertTrue(!data.bind(School.WATER, data.revision), "Bind after the pick is refused");
        h.assertTrue(data.school == School.FIRE, "Still Fire after a refused bind");

        server.getCommands().performPrefixedCommand(src, "fc magic set " + name + " water");
        h.assertTrue(data.school == School.WATER, "/fc magic set moved the mage to Water");
        h.assertTrue(data.level() == 40, "Level kept, got " + data.level());
        h.assertTrue(data.records().biggestHit() == 150f && data.records().highestLevel() == 40, "Records kept");
        int sum = 0;
        for (Stat s : Stat.values()) sum += data.stat(s);
        h.assertTrue(sum > 0, "Auto stats recomputed for the new magic");
        server.getCommands().performPrefixedCommand(src, "fc magic set " + name + " nonsense");
        h.assertTrue(data.school == School.WATER, "Unknown magic changes nothing");
        Casting.clear(m);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step25")
    public static void newBestFlashesOnceAndOnlyAfterARealBest(GameTestHelper h) {
        var m = mage(h, School.ICE_MAKE, 1, 1);
        var data = PlayerStore.INSTANCE.magic(m);
        List<CompoundTag> seen = new ArrayList<>();
        ModNetwork.setEffectSinkForTest((p, t) -> {
            if (p == m && "new_best".equals(t.getString("phase"))) seen.add(t.copy());
        });
        try {
            PersonalBests.onHit(m, 50f);
            h.assertTrue(data.records().biggestHit() == 50f, "First hit sets the record");
            h.assertTrue(seen.isEmpty(), "First value is quiet");
            PersonalBests.onHit(m, 80f);
            PersonalBests.onHit(m, 120f); // same tick: recorded, but the flash is rate limited
            PersonalBests.onHit(m, 30f);
            h.assertTrue(data.records().biggestHit() == 120f, "Best is 120, got " + data.records().biggestHit());
            h.assertTrue(seen.size() == 1, "One flash for a burst, got " + seen.size());
            var t = seen.get(0);
            h.assertTrue("BIGGEST_HIT".equals(t.getString("kind")) && t.getFloat("value") == 80f
                    && t.getInt("owner") == m.getId(), "Flash names the record and value");
            PersonalBests.onLevel(m, 41);
            h.assertTrue(data.records().highestLevel() == 41 && seen.size() == 1, "Levels never flash");
        } finally {
            ModNetwork.setEffectSinkForTest(null);
        }
        Casting.clear(m);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step25", timeoutTicks = 100)
    public static void spellHitAndBossKillFillTheRecords(GameTestHelper h) {
        var caster = mage(h, School.ICE_MAKE, 3, 1);
        var data = PlayerStore.INSTANCE.magic(caster);
        var warden = h.spawnWithNoFreeWill(EntityType.WARDEN, new BlockPos(3, 2, 5));
        warden.setNoGravity(true);
        warden.setNoAi(true);
        warden.setHealth(5f);
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, warden.getBoundingBox().getCenter());
        Casting.input(caster, "start1");
        h.runAfterDelay(32, () -> {
            h.assertTrue(warden.isDeadOrDying(), "Warden slain");
            h.assertTrue(data.records().biggestHit() > 0f, "The spell hit set Biggest hit");
            h.assertTrue(data.records().bossesDefeated() == 1, "One boss defeated, got " + data.records().bossesDefeated());
            Casting.clear(caster);
            h.succeed();
        });
    }
}
