package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.bounty.JewelBank;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.ItemUpgrades;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SpiritCompanions;
import com.arcaneguilds.magic.StarDress;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Dec 24 tests for Requip armour flash, item upgrades, Star Dress star mark gate, Horologium rescue, and team attacks. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class CelestialRequipTests {
    private CelestialRequipTests() {}

    private static ServerPlayer mage(GameTestHelper h, School school, int level, int prestige) {
        var mage = MagicTrainingTests.survivalPlayer(h);
        mage.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 1))));
        mage.setNoGravity(true);
        var data = Casting.state(mage);
        data.rebind(school);
        data.setProgress(level, com.arcaneguilds.magic.progress.XpCurve.xpForLevel(level, prestige, MagicKits.progression()), prestige);
        data.regen(data.maxMana());
        ModNetwork.claim(mage);
        return mage;
    }

    private static void cleanup(ServerPlayer mage) {
        PowerUps.stop(mage, false);
        SpiritCompanions.resetForTest();
        Casting.clear(mage);
        mage.server.getPlayerList().remove(mage);
    }

    @GameTest(template = "empty", batch = "celestial-requip", timeoutTicks = 160)
    public static void armourFlashReturnsToPreviousArmour(GameTestHelper h) {
        var mage = mage(h, School.SWORD_MAGIC, 100, 0);
        var data = Casting.state(mage);
        var catalog = MagicKits.active();
        h.assertTrue(ArsenalRules.grant(catalog, data, "arcaneguilds:armor_adamantine"), "Grant Adamantine");
        h.assertTrue(ArsenalRules.grant(catalog, data, "arcaneguilds:armor_black_wing"), "Grant Black Wing");
        Casting.setDrawnItem(mage, "arcaneguilds:armor_adamantine");
        var target = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 2, 5));
        target.setNoGravity(true);
        mage.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        var spell = MagicKits.def("arcaneguilds:black_wing_moon_flash");
        Casting.castPoolForTest(mage, spell);
        h.assertTrue("arcaneguilds:armor_black_wing".equals(Armour.look(mage)),
                "Casting Black Wing spell flashes Black Wing on: " + Armour.look(mage));
        h.runAfterDelay(spell.windupTicks() + Armour.FLASH_TICKS + 6, () -> {
            h.assertTrue("arcaneguilds:armor_adamantine".equals(Armour.look(mage)),
                    "After flash expires, previous Adamantine returns: " + Armour.look(mage));
            cleanup(mage);
            h.succeed();
        });
    }

    /** A pool spell shows its armour to a mage who doesn't own it, and a plain blade never hides the worn armour. */
    @GameTest(template = "empty", batch = "celestial-requip", timeoutTicks = 60)
    public static void unownedArmourOnlyLendsItsLook(GameTestHelper h) {
        var mage = mage(h, School.SWORD_MAGIC, 100, 0);
        var data = Casting.state(mage);
        var catalog = MagicKits.active();
        h.assertTrue(ArsenalRules.grant(catalog, data, "arcaneguilds:armor_adamantine"), "Grant Adamantine");
        h.assertTrue(ArsenalRules.grant(catalog, data, "arcaneguilds:blade_benizakura"), "Grant Benizakura");
        Casting.setDrawnItem(mage, "arcaneguilds:armor_adamantine");
        Armour.flash(mage, MagicKits.def("arcaneguilds:benizakura_crimson_draw"), 4);
        h.assertTrue("arcaneguilds:armor_adamantine".equals(Armour.look(mage)), "A blade leaves the worn armour on");
        Armour.flash(mage, MagicKits.def("arcaneguilds:heavens_wheel_blumenblatt"), 4);
        h.assertTrue("arcaneguilds:armor_heavens_wheel".equals(Armour.look(mage)), "Heaven's Wheel shows for its spell");
        h.assertTrue("arcaneguilds:armor_adamantine".equals(Armour.requipped(mage).id()),
                "The armour the mage really wears keeps protecting them");
        cleanup(mage);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "celestial-requip", timeoutTicks = 60)
    public static void itemUpgradeTakesPaymentAndKeepsLevelAcrossLean(GameTestHelper h) {
        var mage = mage(h, School.CELESTIAL_SPIRIT, 100, 1);
        var data = Casting.state(mage);
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), data, "arcaneguilds:key_leo"), "Grant Leo key");
        var shard = EdolasRegistry.LACRIMA_SHARD.get();
        int costShards = ItemUpgrades.shards(0);
        long costJewel = ItemUpgrades.jewel(0);

        // Fails with no shards.
        h.assertFalse(ItemUpgrades.upgrade(mage, "arcaneguilds:key_leo"), "Upgrade refuses without shards");
        h.assertTrue(ItemUpgrades.of(mage, "arcaneguilds:key_leo").level() == 0, "Level stays 0 after refusal");

        mage.getInventory().add(new ItemStack(shard, costShards + 2));
        boolean bank = JewelBank.available();
        long jewelBefore = 0;
        if (bank) {
            JewelBank.give(mage.server, mage.getUUID(), costJewel + 50, "test");
            jewelBefore = JewelBank.balance(mage.server, mage.getUUID());
        }
        h.assertTrue(ItemUpgrades.upgrade(mage, "arcaneguilds:key_leo"), "Upgrade succeeds with payment");
        h.assertTrue(ItemUpgrades.of(mage, "arcaneguilds:key_leo").level() == 1, "Item is now +1");
        h.assertTrue(mage.getInventory().countItem(shard) == 2, "Lacrima Shards were taken");
        if (bank) {
            h.assertTrue(JewelBank.balance(mage.server, mage.getUUID()) == jewelBefore - costJewel,
                    "Jewel payment was taken");
        }
        h.assertTrue(ItemUpgrades.lean(mage, "arcaneguilds:key_leo|faster"), "Switch lean to faster");
        var after = ItemUpgrades.of(mage, "arcaneguilds:key_leo");
        h.assertTrue(after.level() == 1 && after.path() == ItemUpgrades.Path.FASTER,
                "Switching lean keeps upgrade level");
        cleanup(mage);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "celestial-requip", timeoutTicks = 60)
    public static void starDressRefusesWithoutStarMark(GameTestHelper h) {
        var mage = mage(h, School.CELESTIAL_SPIRIT, 100, 3);
        var data = Casting.state(mage);
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), data, "arcaneguilds:key_leo"), "Grant Leo key");
        h.assertTrue(StarDress.signs(mage).isEmpty(), "No Zodiac Isles star mark means no unlocked Star Dress");
        h.assertFalse(PowerUps.equip(mage, "arcaneguilds:star_dress_leo"), "Equip refuses Star Dress without star mark");
        h.assertFalse(PowerUps.toggle(mage), "Toggle refuses Star Dress without star mark");
        h.assertFalse(StarDress.is(PowerUps.activeId(mage)), "Star Dress is not active");
        cleanup(mage);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "celestial-requip", timeoutTicks = 80)
    public static void horologiumRescueTriggersBelowThirtyPercentVsMonster(GameTestHelper h) {
        var mage = mage(h, School.CELESTIAL_SPIRIT, 100, 1);
        var data = Casting.state(mage);
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), data, "arcaneguilds:key_horologium"), "Grant Horologium");
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 4));
        zombie.setNoGravity(true);
        mage.setHealth(mage.getMaxHealth() * 0.2f);
        mage.setLastHurtByMob(zombie);
        // Align tickCount to a multiple of 10 so SpiritCompanions.tick runs rescue check immediately.
        mage.tickCount = 20;
        SpiritCompanions.tick(mage);
        h.assertTrue(SpiritCompanions.sheltered(mage), "Horologium rescues mage below 30% HP from a monster");
        cleanup(mage);
        h.succeed();
    }

    /** In a batch of its own: another test's cleanup sends every mage's spirits home. */
    @GameTest(template = "empty", batch = "celestial-requip-team", timeoutTicks = 120)
    public static void twoSpiritsPerformNamedTeamAttack(GameTestHelper h) {
        var mage = mage(h, School.CELESTIAL_SPIRIT, 100, 3);
        var data = Casting.state(mage);
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), data, "arcaneguilds:key_aries"), "Grant Aries");
        data.setCollection(data.collection().withArsenal(java.util.List.of("arcaneguilds:key_aries", "arcaneguilds:key_taurus")));
        SpiritCompanions.cycle(mage, 0);
        SpiritCompanions.cycle(mage, 1);
        SpiritCompanions.toggle(mage);
        var out = SpiritCompanions.out(mage);
        h.assertTrue(out.size() == 2, "Both Aries and Taurus come out at Prestige III");

        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 4));
        zombie.setNoGravity(true);
        zombie.setHealth(zombie.getMaxHealth());
        float hpBefore = zombie.getHealth();
        mage.setLastHurtByMob(zombie);
        // Let the pair tick once against the nearby target so team() triggers Wool Typhoon.
        h.runAfterDelay(25, () -> {
            h.assertTrue(zombie.getHealth() < hpBefore,
                    "Aries and Taurus team attack damaged the zombie: " + zombie.getHealth() + " vs " + hpBefore);
            cleanup(mage);
            h.succeed();
        });
    }
}
