package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.magic.progress.XpCurve;
import com.arcaneguilds.port.Bellwake;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.concurrent.atomic.AtomicReference;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step23Tests {
    private static final int SPAWN_SAFE = 62;

    private static ServerPlayer mage(GameTestHelper h, School s, int x, int z) {
        h.getLevel().getServer().setPvpAllowed(true);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, 2, z))));
        p.setNoGravity(true);
        PlayerStore.INSTANCE.magic(p).bind(s, 0);
        ModNetwork.claim(p);
        return p;
    }

    private static void clear(ServerPlayer... players) {
        for (var p : players) if (p != null) Casting.clear(p);
    }

    @GameTest(template = "empty", batch = "step23")
    public static void zombieKillGivesHitAndKillXp(GameTestHelper h) {
        var caster = mage(h, School.ICE_MAKE, 1, 1);
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 5));
        zombie.setNoGravity(true);
        var data = PlayerStore.INSTANCE.magic(caster);
        long startXp = data.xp();
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, zombie.getBoundingBox().getCenter());
        Casting.input(caster, "start1"); // ice_make_eagle one-shots 20 HP zombie (4 hit + 10 kill = 14 XP)
        h.runAfterDelay(20, () -> {
            h.assertTrue(zombie.isDeadOrDying(), "Zombie killed by Ice-Make: Eagle");
            long gained = data.xp() - startXp;
            h.assertTrue(gained == 14L, "Expected 14 XP (4 hit + 10 kill), got " + gained);
            // Evan (Dec 10): Lv 1 -> 5 took 3 minutes, so one zombie no longer levels a mage up.
            h.assertTrue(data.level() == 1 && data.xp() < XpCurve.xpForLevel(2, 0, MagicKits.progression()),
                    "One kill stays below Lv 2 on the steeper curve; level=" + data.level());
            clear(caster);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "step23", timeoutTicks = 120)
    public static void clashWinAndBreakFreeGiveXp(GameTestHelper h) {
        var strong = mage(h, School.CARD_MAGIC, 1, 1);
        com.arcaneguilds.magic.SpellPlaytest.equipFocus(strong, com.arcaneguilds.magic.MagicKits.def("arcaneguilds:explosion_cards"));
        var weak = mage(h, School.LIGHTNING, 1, 6);
        var water = mage(h, School.WATER, 3, 1);
        var trapped = mage(h, School.FIRE, 3, 5);
        h.runAfterDelay(SPAWN_SAFE, () -> {
            strong.lookAt(EntityAnchorArgument.Anchor.EYES, weak.getBoundingBox().getCenter());
            weak.lookAt(EntityAnchorArgument.Anchor.EYES, strong.getBoundingBox().getCenter());
            long clashStartXp = PlayerStore.INSTANCE.magic(strong).xp();
            Casting.input(strong, "start1");
            Casting.input(weak, "start1");

            water.lookAt(EntityAnchorArgument.Anchor.EYES, trapped.getBoundingBox().getCenter());
            Casting.input(water, "start1"); // Water Lock
            h.runAfterDelay(25, () -> {
                long afterClashXp = PlayerStore.INSTANCE.magic(strong).xp() - clashStartXp;
                h.assertTrue(afterClashXp >= 15L, "Clash win awarded >=15 XP; gained=" + afterClashXp);

                h.assertTrue(Casting.isPinned(trapped), "Trapped player pinned by Water Lock");
                long bfStartXp = PlayerStore.INSTANCE.magic(trapped).xp();
                Casting.breakFreePress(trapped);
                Casting.breakFreePress(trapped);
                h.assertTrue(Casting.breakFreePress(trapped), "3rd jump mash freed pinned player");
                long bfGained = PlayerStore.INSTANCE.magic(trapped).xp() - bfStartXp;
                h.assertTrue(bfGained == 10L, "Break free awarded 10 XP, got " + bfGained);
                clear(strong, weak, water, trapped);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step23")
    public static void rankUp49To50FiresCClassChatAndLevel100StopsGaining(GameTestHelper h) {
        var mage = mage(h, School.FIRE, 1, 1);
        var cfg = MagicKits.progression();
        Progression.setLevel(mage, 49);
        var data = PlayerStore.INSTANCE.magic(mage);
        h.assertTrue(data.level() == 49 && data.rank() == MageRank.D, "Lv 49 is Rank D");

        long need = XpCurve.xpForLevel(50, 0, cfg) - data.xp();
        Progression.addXp(mage, need);
        h.assertTrue(data.level() == 50 && data.rank() == MageRank.C, "Lv 50 advanced to Rank C");
        var broadcast = Progression.lastRankBroadcast();
        h.assertTrue(broadcast != null && broadcast.getString().contains("is now a C-Class Mage"),
                "Broadcasted C-Class Mage announcement: " + (broadcast == null ? "null" : broadcast.getString()));

        Progression.setLevel(mage, 100);
        long capXp = XpCurve.xpForLevel(100, 0, cfg);
        int grantedAtCap = Progression.addXp(mage, 5000);
        h.assertTrue(grantedAtCap == 0 && data.level() == 100 && data.xp() == capXp && data.rank() == MageRank.S,
                "Level 100 stops gaining XP until prestige; granted=" + grantedAtCap);
        clear(mage);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step23")
    public static void xpSurvivesDeathRelogDimensionAndGuildHook(GameTestHelper h) {
        var mage = mage(h, School.WIND, 1, 1);
        var data = PlayerStore.INSTANCE.magic(mage);
        int guildGranted = Progression.awardGuildJob(mage);
        h.assertTrue(guildGranted == 300, "Guild job hook granted 300 XP; got=" + guildGranted);
        Progression.setPrestige(mage, 2);
        long savedXp = data.xp();
        int savedLevel = data.level();

        // Simulate death & respawn survival without losing XP/prestige.
        mage.kill();
        h.assertTrue(data.xp() == savedXp && data.level() == savedLevel && data.prestige() == 2,
                "XP, level and prestige never drop on death");

        // Dimension change check + codec save/load persistence.
        ServerLevel sea = h.getLevel().getServer().getLevel(Bellwake.SEA);
        if (sea != null) {
            mage.teleportTo(sea, 0.5, 80.0, 0.5, 0f, 0f);
            mage.teleportTo(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 1)).getX() + 0.5,
                    h.absolutePos(new BlockPos(1, 2, 1)).getY(),
                    h.absolutePos(new BlockPos(1, 2, 1)).getZ() + 0.5, 0f, 0f);
        }
        var encoded = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        var reloaded = MagicData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        h.assertTrue(reloaded.xp() == savedXp && reloaded.level() == savedLevel && reloaded.prestige() == 2,
                "XP, level and prestige survive dimension change and NBT save/load");
        clear(mage);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step23", timeoutTicks = 200)
    public static void pvpPairCooldownDummyReadoutAndOpCommands(GameTestHelper h) {
        PracticeArena.resetStats();
        var attacker = mage(h, School.ICE_MAKE, 1, 1);
        var victim = mage(h, School.FIRE, 1, 5);
        LivingEntity dummy = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 2, 5));
        dummy.setNoGravity(true);
        dummy.addTag(PracticeArena.DUMMY_TAG);
        dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        dummy.setHealth(1000f);

        h.runAfterDelay(SPAWN_SAFE, () -> {
            var data = PlayerStore.INSTANCE.magic(attacker);
            long beforePvp = data.xp();
            attacker.lookAt(EntityAnchorArgument.Anchor.EYES, victim.getBoundingBox().getCenter());
            Casting.input(attacker, "start1"); // +6 PvP XP
            h.runAfterDelay(32, () -> {
                long firstPvp = data.xp() - beforePvp;
                h.assertTrue(firstPvp == 6L, "First PvP spell hit grants 6 XP, got " + firstPvp);
                data.clearCooldownsForTest();
                Casting.input(attacker, "start1"); // Same pair within 60s -> 0 XP
                h.runAfterDelay(32, () -> {
                    h.assertTrue(data.xp() - beforePvp == 6L, "Second PvP hit within 60s grants 0 XP");

                    // Hit practice dummy -> updates rolling 5s DPS + last hit and grants +2 dummy XP.
                    long beforeDummy = data.xp();
                    data.clearCooldownsForTest();
                    attacker.lookAt(EntityAnchorArgument.Anchor.EYES, dummy.getBoundingBox().getCenter());
                    Casting.input(attacker, "start1");
                    h.runAfterDelay(15, () -> {
                        h.assertTrue(data.xp() - beforeDummy == 2L, "Practice dummy hit grants 2 XP");
                        h.assertTrue(PracticeArena.dummyDps(attacker, dummy) > 0.0
                                        && PracticeArena.dummyLastHit(attacker, dummy) > 0f,
                                "Dummy readout updated: dps=" + PracticeArena.dummyDps(attacker, dummy)
                                        + " last=" + PracticeArena.dummyLastHit(attacker, dummy));

                        // Op commands: /fc rank set, /fc xp add, /fc prestige set.
                        var server = h.getLevel().getServer();
                        var src = server.createCommandSourceStack();
                        String name = attacker.getGameProfile().getName();
                        server.getCommands().performPrefixedCommand(src, "fc rank set " + name + " 65");
                        h.assertTrue(data.level() == 65 && data.rank() == MageRank.B, "/fc rank set updates level & rank");
                        long beforeCmdXp = data.xp();
                        server.getCommands().performPrefixedCommand(src, "fc xp add " + name + " 250");
                        h.assertTrue(data.xp() == beforeCmdXp + 250L, "/fc xp add updates XP");
                        server.getCommands().performPrefixedCommand(src, "fc prestige set " + name + " 2");
                        h.assertTrue(data.prestige() == 2 && data.level() == 65, "/fc prestige set updates prestige");
                        clear(attacker, victim);
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step23", timeoutTicks = 120)
    public static void bossKillGrants200OncePerBossTypePerDay(GameTestHelper h) {
        var caster = mage(h, School.ICE_MAKE, 1, 1);
        var w1 = h.spawnWithNoFreeWill(EntityType.WARDEN, new BlockPos(1, 2, 5));
        w1.setNoGravity(true);
        w1.setNoAi(true);
        w1.setHealth(5f);
        var data = PlayerStore.INSTANCE.magic(caster);
        long startXp = data.xp();
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, w1.getBoundingBox().getCenter());
        Casting.input(caster, "start1"); // 12 dmg kills low-HP Warden -> +4 mob hit + 200 boss kill = 204
        h.runAfterDelay(32, () -> {
            h.assertTrue(w1.isDeadOrDying(), "First Warden slain");
            long gained1 = data.xp() - startXp;
            h.assertTrue(gained1 == 204L, "First Warden kill grants 204 XP (4 hit + 200 boss), got " + gained1);

            var w2 = h.spawnWithNoFreeWill(EntityType.WARDEN, new BlockPos(1, 2, 5));
            w2.setNoGravity(true);
            w2.setNoAi(true);
            w2.setHealth(5f);
            long before2 = data.xp();
            data.clearCooldownsForTest();
            caster.lookAt(EntityAnchorArgument.Anchor.EYES, w2.getBoundingBox().getCenter());
            Casting.input(caster, "start1"); // Same boss type same day -> only +4 hit, 0 boss kill XP
            h.runAfterDelay(20, () -> {
                h.assertTrue(w2.isDeadOrDying(), "Second Warden slain");
                long gained2 = data.xp() - before2;
                h.assertTrue(gained2 == 4L, "Second same-type boss kill same day skips 200 XP, got " + gained2);
                clear(caster);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step23")
    public static void anotherPlayerReceivesTrackedRankAndPrestigeSync(GameTestHelper h) {
        var viewer = mage(h, School.WATER, 1, 1);
        var target = mage(h, School.FIRE, 2, 1);
        Progression.setLevel(target, 75);
        Progression.setPrestige(target, 3);

        AtomicReference<CompoundTag> received = new AtomicReference<>();
        ModNetwork.setRankSinkForTest((v, tag) -> {
            if (v == viewer && tag.getInt("owner") == target.getId()) received.set(tag);
        });
        try {
            Casting.track(viewer, target);
            CompoundTag sync = received.get();
            h.assertTrue(sync != null
                            && "rank_sync".equals(sync.getString("phase"))
                            && sync.getBoolean("chosen")
                            && sync.getInt("level") == 75
                            && sync.getInt("rank") == MageRank.A.ordinal()
                            && sync.getInt("prestige") == 3,
                    "Viewer received tracked rank & prestige payload: " + sync);
        } finally {
            ModNetwork.setRankSinkForTest(null);
        }
        clear(viewer, target);
        h.succeed();
    }

    /** Evan (Dec 21): Prestige V set by command left stats on auto, so no points could be placed. */
    @GameTest(template = "empty", batch = "step23")
    public static void prestigeSetByCommandStillPlacesOwnPoints(GameTestHelper h) {
        var p = mage(h, School.FIRE, 1, 1);
        Progression.setLevel(p, 100);
        Progression.setPrestige(p, 5);
        var d = PlayerStore.INSTANCE.magic(p);
        var cfg = com.arcaneguilds.magic.progress.Stats.config();
        int expected = com.arcaneguilds.magic.progress.Stats.pointsBetween(1, 100, cfg);
        h.assertTrue(d.isManualStats() && d.unspentPoints() == expected && expected > 0,
                "Prestige V by command switches to placing points with every level's points: manual="
                        + d.isManualStats() + " unspent=" + d.unspentPoints() + " expected=" + expected);
        var stat = com.arcaneguilds.magic.progress.Stat.STRENGTH;
        int before = d.stat(stat);
        h.assertTrue(com.arcaneguilds.magic.progress.Stats.spend(p, stat) && d.stat(stat) == before + 1
                        && d.unspentPoints() == expected - 1, "A point can be spent at Prestige V");
        clear(p);
        h.succeed();
    }

    /** Evan (Dec 22): health keeps growing past Minecraft's 1,024 cap, as damage taken shared out over it. */
    @GameTest(template = "empty", batch = "step23")
    public static void healthPastTheGameCapKeepsCounting(GameTestHelper h) {
        var p = mage(h, School.FIRE, 1, 1);
        Progression.setPrestige(p, 3);
        com.arcaneguilds.magic.progress.Stats.setStat(p, com.arcaneguilds.magic.progress.Stat.HEALTH, 974);
        com.arcaneguilds.magic.progress.Stats.setStat(p, com.arcaneguilds.magic.progress.Stat.DEFENSE, 0);
        com.arcaneguilds.magic.progress.Stats.setStat(p, com.arcaneguilds.magic.progress.Stat.ETHERNANO, 0);
        com.arcaneguilds.magic.progress.Stats.setStat(p, com.arcaneguilds.magic.progress.Stat.SPEED, 0);
        var d = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(Math.abs(p.getMaxHealth() - 1024) < .01, "Minecraft health stops at 1,024, got " + p.getMaxHealth());
        h.assertTrue(Math.abs(com.arcaneguilds.magic.progress.Stats.healthScale(d) - 2) < 1e-6, "2,048 health in all");
        float taken = com.arcaneguilds.magic.Power.scaleIncoming(p, p.damageSources().fall(), 40, false).amount();
        h.assertTrue(Math.abs(taken - 20) < .01, "so each hit takes half, got " + taken);
        clear(p);
        h.succeed();
    }
}
