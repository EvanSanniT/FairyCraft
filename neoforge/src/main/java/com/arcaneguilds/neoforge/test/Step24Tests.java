package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step24Tests {
    private static final int SPAWN_SAFE = 62;

    private static ServerPlayer mage(GameTestHelper h, School s, int x, int z) {
        h.getLevel().getServer().setPvpAllowed(true);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, 2, z))));
        p.setNoGravity(true);
        PlayerStore.INSTANCE.magic(p).bind(s, 0);
        Power.syncAttributes(p);
        ModNetwork.claim(p);
        return p;
    }

    private static void clear(ServerPlayer... players) {
        for (var p : players) if (p != null) Casting.clear(p);
    }

    @GameTest(template = "empty", batch = "step24", timeoutTicks = 160)
    public static void magicPowerRaisesSpellDamageAndDefenseLowersMobAndPlayerDamage(GameTestHelper h) {
        var caster = mage(h, School.ICE_MAKE, 1, 1);
        var victim = mage(h, School.EARTH, 1, 5);
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 1));
        zombie.setNoGravity(true);

        h.runAfterDelay(SPAWN_SAFE, () -> {
            // 1. Magic Power +100 pts (+60%, step 2.17) raises Ice-Make: Eagle (12 raw) to 19.2 dmg on a player.
            Stats.setStat(caster, Stat.MAGIC_POWER, 100);
            h.assertTrue(Math.abs(Power.playerDamageFor(caster, 12f) - 12f) < 0.05f,
                    "Clash base damage stays raw 12 without Magic Power");
            h.assertTrue(Math.abs(Power.damageFor(caster, victim, 12f) - 19.2f) < 0.05f,
                    "Spell damage scales with Magic Power to 19.2");

            float hpBefore = victim.getHealth();
            caster.lookAt(EntityAnchorArgument.Anchor.EYES, victim.getBoundingBox().getCenter());
            Casting.input(caster, "start1");
            h.runAfterDelay(32, () -> {
                float lost = hpBefore - victim.getHealth();
                // Step 2.8: Ice-Make is an attacker (+10%) and Earth a tank (-10%).
                float roles = com.arcaneguilds.magic.kit.MagicRole.ATTACK_BONUS * com.arcaneguilds.magic.kit.MagicRole.TANK_TAKEN;
                h.assertTrue(Math.abs(lost - 19.2f * roles) < 0.1f,
                        "Expected 19.2 spell damage from +100 Magic Power (x roles), got " + lost);

                // 2. Defense +100 pts (-40%, step 2.17) lowers mob damage AFTER 0.5x halving and lowers non-fist player damage.
                Stats.setStat(victim, Stat.DEFENSE, 100);
                float mobHit = Casting.punch(victim, victim.damageSources().mobAttack(zombie), 10f);
                h.assertTrue(Math.abs(mobHit - 3.0f * com.arcaneguilds.magic.kit.MagicRole.TANK_TAKEN) < 0.05f,
                        "Expected 3.0 mob dmg (10 * 0.5 * 0.6, x tank), got " + mobHit);
                caster.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                        new ItemStack(net.minecraft.world.item.Items.STICK));
                float playerMelee = Casting.punch(victim, victim.damageSources().playerAttack(caster), 10f);
                caster.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                h.assertTrue(Math.abs(playerMelee - 6.0f * com.arcaneguilds.magic.kit.MagicRole.TANK_TAKEN) < 0.05f,
                        "Expected 6.0 player dmg (10 * 0.6, x tank), got " + playerMelee);

                // Spell cast against Defense 100 target deals 19.2 * 0.6 = 11.52.
                float hpBeforeDef = victim.getHealth();
                PlayerStore.INSTANCE.magic(caster).clearCooldownsForTest();
                caster.lookAt(EntityAnchorArgument.Anchor.EYES, victim.getBoundingBox().getCenter());
                Casting.input(caster, "start1");
                h.runAfterDelay(24, () -> {
                    float lostDef = hpBeforeDef - victim.getHealth();
                    h.assertTrue(Math.abs(lostDef - 11.52f * roles) < 0.15f,
                            "Expected 11.52 spell dmg against Defense 100, got " + lostDef);
                    clear(caster, victim);
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step24", timeoutTicks = 120)
    public static void strengthScalesFistAndFormMeleeWhileClashesStayRaw(GameTestHelper h) {
        var brawler = mage(h, School.BEAST, 1, 1);
        var enemy = mage(h, School.FIRE, 1, 4);
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 1));
        zombie.setNoGravity(true);

        h.runAfterDelay(SPAWN_SAFE, () -> {
            brawler.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            Stats.setStat(brawler, Stat.STRENGTH, 50); // +40% melee (0.8% a point, step 2.17)
            Stats.setStat(brawler, Stat.MAGIC_POWER, 100); // Should NOT double-dip into form melee!

            float fistVsPlayer = Casting.punch(enemy, enemy.damageSources().playerAttack(brawler), 1f);
            float fistVsMob = Casting.punch(zombie, zombie.damageSources().playerAttack(brawler), 1f);
            h.assertTrue(Math.abs(fistVsPlayer - 7.0f) < 0.05f, "Expected 7.0 fist dmg vs player, got " + fistVsPlayer);
            h.assertTrue(Math.abs(fistVsMob - 28.0f) < 0.1f, "Expected 28.0 fist dmg vs mob, got " + fistVsMob);

            // Enter Beast Arm: Iron Bull (melee_damage=12 -> 12 * 1.4 = 16.8 vs player).
            Casting.input(brawler, "start1");
            h.runAfterDelay(MagicKits.def("arcaneguilds:beast_arm_iron_bull").windupTicks() + 2, () -> {
                float formVsPlayer = Casting.punch(enemy, enemy.damageSources().playerAttack(brawler), 1f);
                h.assertTrue(Math.abs(formVsPlayer - 16.8f) < 0.05f,
                        "Expected 16.8 form melee dmg (Strength only), got " + formVsPlayer);
                // Power balance B7: with the player-against-player dials on, a transformed punch is softened for players only.
                String beast = School.BEAST.id, fire = School.FIRE.id;
                float softened, vsMob = Casting.punch(zombie, zombie.damageSources().playerAttack(brawler), 1f), vsMobDials;
                com.arcaneguilds.magic.balance.FairFights.dialsOffForTests(false);
                double expected;
                try {
                    softened = Casting.punch(enemy, enemy.damageSources().playerAttack(brawler), 1f);
                    vsMobDials = Casting.punch(zombie, zombie.damageSources().playerAttack(brawler), 1f);
                    expected = 16.8 * com.arcaneguilds.magic.balance.FairFights.formPunch(12, 5)
                            * com.arcaneguilds.magic.balance.FairFights.pvpDealt(beast)
                            * com.arcaneguilds.magic.balance.FairFights.pvpTaken(fire, MagicKits.role(fire));
                } finally {
                    com.arcaneguilds.magic.balance.FairFights.dialsOffForTests(true);
                }
                h.assertTrue(softened < 12 && Math.abs(softened - expected) < 0.05f,
                        "A transformed punch on a player lands for " + expected + ", got " + softened);
                h.assertTrue(Math.abs(vsMob - vsMobDials) < 0.01f, "Monsters still take the full punch: " + vsMobDials);
                clear(brawler, enemy);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "step24")
    public static void healthSpeedEthernanoFocusAndPersistenceSurviveRelog(GameTestHelper h) {
        var unbound = MagicTrainingTests.survivalPlayer(h);
        Power.syncAttributes(unbound);
        h.assertTrue(!Stats.hideVanillaHearts(PlayerStore.INSTANCE.magic(unbound).hasChosen()),
                "Non-mage hearts remain untouched (flag false)");

        // Step 2.8: a Fire mage (attacker), so the Speed role edge doesn't add to the stat modifier here.
        var m = mage(h, School.FIRE, 1, 1);
        var data = PlayerStore.INSTANCE.magic(m);
        h.assertTrue(Stats.hideVanillaHearts(data.hasChosen()),
                "Chosen mage hearts are hidden (flag true)");

        Stats.setStat(m, Stat.HEALTH, 60);
        h.assertTrue(Math.abs(m.getMaxHealth() - 220f) < 0.05f, "Health 60 raises max HP to 220: " + m.getMaxHealth());
        Stats.setStat(m, Stat.HEALTH, 500);
        h.assertTrue(Math.abs(m.getMaxHealth() - 600f) < 0.05f, "Health capped at 600 max HP: " + m.getMaxHealth());

        Stats.setStat(m, Stat.SPEED, 50);
        var speedMod = m.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(Power.MAGE_SPEED_ID);
        h.assertTrue(speedMod != null && Math.abs(speedMod.amount() - 0.15) < 1e-4,
                "Speed 50 applies +15% attribute modifier");
        h.assertTrue(Math.abs(Stats.speed(m) - 1.15) < 1e-4, "Stats.speed hook returns 1.15");
        Stats.setStat(m, Stat.SPEED, 500);
        h.assertTrue(Math.abs(Stats.speed(m) - 1.40) < 1e-4, "Speed capped at +40% (1.40)");

        Stats.setStat(m, Stat.ETHERNANO, 80);
        h.assertTrue(Math.abs(data.maxMana() - 260f) < 0.05f, "Ethernano 80 raises maxMana to 260");
        Stats.setStat(m, Stat.ETHERNANO, 600);
        h.assertTrue(Math.abs(data.maxMana() - 600f) < 0.05f, "Ethernano capped at 600");

        Stats.setStat(m, Stat.FOCUS, 100);
        Stats.setStat(m, Stat.SPEED, 0);  // Speed makes casts quicker too, see StatPower
        var bull = MagicKits.def("arcaneguilds:beast_arm_iron_bull");
        h.assertTrue(Math.abs(Stats.regenMultiplier(data) - 2.5f) < 0.01f, "Focus 100 gives 2.5x regen");
        h.assertTrue(bull.windupTicks() == 10 && Stats.windupTicks(data, bull) == 7,
                "Focus 100 reduces 10-tick windup by the 30% cap to 7: got " + Stats.windupTicks(data, bull));
        Stats.setStat(m, Stat.SPEED, 500);

        // Simulate relog save/load persistence + attribute sync on rejoin.
        CompoundTag saved = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        MagicData reloaded = MagicData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        h.assertTrue(reloaded.stat(Stat.HEALTH) == 500
                        && reloaded.stat(Stat.SPEED) == 500
                        && reloaded.maxMana() == 600f,
                "Stats survive NBT round-trip");
        Power.syncAttributes(m);
        h.assertTrue(Math.abs(m.getMaxHealth() - 600f) < 0.05f
                        && m.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(Power.MAGE_SPEED_ID) != null,
                "Health and Speed modifiers survive attribute resync");
        clear(m, unbound);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step24")
    public static void fcStatsCommandsAndLevelUpAutoAllocationWork(GameTestHelper h) {
        var m = mage(h, School.FIRE, 1, 1);
        var data = PlayerStore.INSTANCE.magic(m);
        var server = h.getLevel().getServer();
        var src = server.createCommandSourceStack();
        String name = m.getGameProfile().getName();

        server.getCommands().performPrefixedCommand(src, "fc rank set " + name + " 50");
        int sum = 0;
        for (Stat s : Stat.values()) sum += data.stat(s);
        h.assertTrue(sum == 198 && data.stat(Stat.MAGIC_POWER) > data.stat(Stat.STRENGTH),
                "Lv 50 Fire mage auto-allocates 198 weighted stats (48 x 4 at rank D + 6 at rank C, no base in tests) (got sum=" + sum + ")");
        h.assertTrue(m.getMaxHealth() > 100f && data.maxMana() > 100f,
                "Auto Health and Ethernano raise max HP and maxMana cleanly");

        server.getCommands().performPrefixedCommand(src, "fc stats set " + name + " magic_power 77");
        h.assertTrue(data.stat(Stat.MAGIC_POWER) == 77, "/fc stats set updated Magic Power to 77");
        server.getCommands().performPrefixedCommand(src, "fc stats get " + name);
        clear(m);
        h.succeed();
    }
}
