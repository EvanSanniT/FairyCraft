package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.config.ServerConfig;
import com.arcaneguilds.core.config.ServerSettings;
import com.arcaneguilds.core.network.Handshake;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Map;

/** Step 1.5: the server owner's settings and the build check. One batch, so global settings never leak. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class ServerTests {
    @GameTest(template = "empty", batch = "server-settings")
    public static void magicPvPNeedsServerPvPGameRuleAndConfig(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var rule = server.getGameRules().getRule(ServerSettings.magicPvPRule);
        boolean oldPvp = server.isPvpAllowed(), oldRule = rule.get();
        var oldConfig = ServerSettings.get();
        var a = MagicTrainingTests.survivalPlayer(h);
        var b = MagicTrainingTests.survivalPlayer(h);
        var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 2, 3));
        boolean on, ruleOff, ruleOffMob, configOff, serverOff;
        try {
            server.setPvpAllowed(true);
            rule.set(true, server);
            ServerSettings.use(ServerConfig.defaults(ServerSettings.schoolIds()));
            on = Casting.enemy(a, b);
            rule.set(false, server);
            ruleOff = Casting.enemy(a, b);
            ruleOffMob = Casting.enemy(a, cow);
            rule.set(true, server);
            ServerSettings.use(new ServerConfig(false, 1, 1, Map.of()));
            configOff = Casting.enemy(a, b);
            ServerSettings.use(ServerConfig.defaults(ServerSettings.schoolIds()));
            server.setPvpAllowed(false);
            serverOff = Casting.enemy(a, b);
        } finally {
            server.setPvpAllowed(oldPvp);
            rule.set(oldRule, server);
            ServerSettings.use(oldConfig);
        }
        h.assertTrue(on, "With PvP, the game rule and magicPvP on, magic hits players");
        h.assertFalse(ruleOff, "Game rule arcaneguildsMagicPvP off spares players");
        h.assertTrue(ruleOffMob, "Game rule off still lets magic hit mobs");
        h.assertFalse(configOff, "magicPvP = false in the config spares players");
        h.assertFalse(serverOff, "pvp=false in server.properties spares players");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "server-settings")
    public static void multipliersScaleEveryMove(GameTestHelper h) {
        var oldConfig = ServerSettings.get();
        var tornado = MagicKits.def("arcaneguilds:tornado_shot");
        int cooldown = tornado.scaledCooldown();
        float damage = tornado.scaledDamage();
        int scaledCooldown;
        float scaledDamage;
        try {
            ServerSettings.use(new ServerConfig(true, 2, 0.5, Map.of()));
            scaledCooldown = tornado.scaledCooldown();
            scaledDamage = tornado.scaledDamage();
        } finally {
            ServerSettings.use(oldConfig);
        }
        h.assertTrue(scaledCooldown == cooldown * 2, "cooldownMultiplier 2 doubles the cooldown: " + scaledCooldown);
        h.assertTrue(Math.abs(scaledDamage - damage * 0.5f) < 1e-4, "damageMultiplier 0.5 halves the damage: " + scaledDamage);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "server-settings")
    public static void turnedOffSchoolCannotCast(GameTestHelper h) {
        var oldConfig = ServerSettings.get();
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
        var d = PlayerStore.INSTANCE.magic(p);
        d.bind(School.FIRE, 0);
        long start = p.server.overworld().getGameTime();
        ServerSettings.use(new ServerConfig(true, 1, 1, Map.of("fire", false)));
        Casting.input(p, "start1");
        h.runAfterDelay(30, () -> {
            long ready = d.readyAt("arcaneguilds:purple_rain");
            ServerSettings.use(oldConfig);
            h.assertTrue(ready <= start, "A turned-off school casts nothing (Purple Rain never went on cooldown)");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "server-settings")
    public static void buildCheckLeavesTestPlayersAlone(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertFalse(Handshake.waitingFor(p), "GameTest players are never asked for their build");
        h.assertTrue(Handshake.local().version().equals(
                dev.architectury.platform.Platform.getMod("arcaneguilds").getVersion()), "Local build reads the mod version");
        h.succeed();
    }
}
