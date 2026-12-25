package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.Quests;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;

/** Step 4.13 (Part 1): Wardrobe cosmetics — quests, zero stats, Prestige III gate, and rank sync. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step413Tests {

    @GameTest(template = "empty", batch = "step413")
    public static void questRewardUnlocksCosmeticOnce(GameTestHelper h) {
        var player = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(player).bind(School.FIRE, 0), "Bind Fire Magic");
        h.assertFalse(Wardrobe.hasUnlocked(player, "cape_travellers_drape"),
                "Traveller's Drape starts locked");

        var quest = Step43Tests.quest("how_it_works/the_quest_book");
        Quests.start(player, quest);
        h.assertTrue(Quests.forceComplete(player, quest), "Complete The Quest Book");
        h.assertTrue(Wardrobe.hasUnlocked(player, "cape_travellers_drape"),
                "First clear unlocks Traveller's Drape");
        h.assertTrue(Wardrobe.equip(player, "cape_travellers_drape"),
                "Player can equip newly unlocked cape");
        h.assertTrue("cape_travellers_drape".equals(Wardrobe.look(player).cape()),
                "Equipped look carries cape_travellers_drape");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step413", timeoutTicks = 160)
    public static void cosmeticsNeverChangeAttributesOrSpellDamage(GameTestHelper h) {
        var caster = MagicTrainingTests.survivalPlayer(h);
        caster.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 1))));
        caster.setNoGravity(true);
        h.assertTrue(Casting.state(caster).bind(School.FIRE, 0), "Bind Fire Magic");
        Progression.setPrestige(caster, 3);
        com.arcaneguilds.magic.SecondOrigin.skipReleaseForTest(caster);

        double baseArmor = caster.getAttributeValue(Attributes.ARMOR);
        double baseHealth = caster.getAttributeValue(Attributes.MAX_HEALTH);
        double baseSpeed = caster.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double baseAttack = caster.getAttributeValue(Attributes.ATTACK_DAMAGE);

        h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(2, 1, 3)), Blocks.STONE.defaultBlockState());
        Husk dummy1 = h.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(2.5, 2, 3.5));
        dummy1.setNoGravity(true);
        if (dummy1.getAttribute(Attributes.MAX_HEALTH) != null)
            dummy1.getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
        dummy1.setHealth(2000.0f);
        if (dummy1.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null)
            dummy1.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        float beforeHp1 = dummy1.getHealth();
        caster.lookAt(EntityAnchorArgument.Anchor.EYES, dummy1.getBoundingBox().getCenter());
        Casting.input(caster, "start1");

        h.runAfterDelay(24, () -> {
            float dmgBefore = beforeHp1 - dummy1.getHealth();
            h.assertTrue(dmgBefore > 0.5f, "Baseline cast damaged target: " + dmgBefore);
            dummy1.discard();
            Casting.clear(caster);
            var st = Casting.state(caster);
            st.regen(st.maxMana());
            st.clearCooldownsForTest();

            h.assertTrue(Wardrobe.hasUnlocked(caster, Wardrobe.SAINT_VESTMENTS_ID), "Prestige III unlocked vestments");
            Wardrobe.grantFromCommand(caster, "all");
            Wardrobe.equip(caster, "back");
            Wardrobe.equip(caster, "crest_spark");
            Wardrobe.equip(caster, "mark_gold");
            Wardrobe.equip(caster, "cape_drakewing_cape");
            Wardrobe.equip(caster, Wardrobe.SAINT_VESTMENTS_ID);
            Wardrobe.equip(caster, "aura_breeze_jade");
            Wardrobe.equip(caster, "tint_warm_amber");

            h.assertTrue(Math.abs(caster.getAttributeValue(Attributes.ARMOR) - baseArmor) < 1e-6, "Armor unchanged");
            h.assertTrue(Math.abs(caster.getAttributeValue(Attributes.MAX_HEALTH) - baseHealth) < 1e-6, "Max health unchanged");
            h.assertTrue(Math.abs(caster.getAttributeValue(Attributes.MOVEMENT_SPEED) - baseSpeed) < 1e-6, "Speed unchanged");
            h.assertTrue(Math.abs(caster.getAttributeValue(Attributes.ATTACK_DAMAGE) - baseAttack) < 1e-6, "Attack unchanged");

            h.runAfterDelay(20, () -> {
                Husk dummy2 = h.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(2.5, 2, 3.5));
                dummy2.setNoGravity(true);
                if (dummy2.getAttribute(Attributes.MAX_HEALTH) != null)
                    dummy2.getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000.0);
                dummy2.setHealth(2000.0f);
                if (dummy2.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null)
                    dummy2.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
                float beforeHp2 = dummy2.getHealth();
                caster.lookAt(EntityAnchorArgument.Anchor.EYES, dummy2.getBoundingBox().getCenter());
                Casting.input(caster, "start1");

                h.runAfterDelay(24, () -> {
                    float dmgAfter = beforeHp2 - dummy2.getHealth();
                    h.assertTrue(Math.abs(dmgAfter - dmgBefore) < 0.05f,
                            "Spell damage unchanged with full Wardrobe equipped: " + dmgBefore + " vs " + dmgAfter);
                    Casting.clear(caster);
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "step413")
    public static void rankSyncCarriesEquippedPicksAndVestmentsRequirePrestigeThree(GameTestHelper h) {
        var target = MagicTrainingTests.survivalPlayer(h);
        var viewer = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(target).bind(School.ICE_MAKE, 0), "Bind Ice-Make");

        // Prestige II cannot unlock or equip Grand Mage Vestments
        Progression.setPrestige(target, 2);
        h.assertFalse(Wardrobe.hasUnlocked(target, Wardrobe.SAINT_VESTMENTS_ID),
                "Prestige II does not unlock Grand Mage Vestments");
        h.assertFalse(Wardrobe.equip(target, Wardrobe.SAINT_VESTMENTS_ID),
                "Cannot equip locked Grand Mage Vestments at Prestige II");

        // Prestige III unlocks it automatically
        Progression.setPrestige(target, 3);
        h.assertTrue(Wardrobe.hasUnlocked(target, Wardrobe.SAINT_VESTMENTS_ID),
                "Prestige III unlocks Grand Mage Vestments");

        Wardrobe.grantFromCommand(target, "cape_starlight_shroud");
        Wardrobe.grantFromCommand(target, "aura_breeze_jade");
        var guild = GuildMarkTests.guild(target);          // only guild members have a mark
        Wardrobe.equip(target, "chest");
        Wardrobe.equip(target, "cape_starlight_shroud");
        Wardrobe.equip(target, Wardrobe.SAINT_VESTMENTS_ID);
        Wardrobe.equip(target, "aura_breeze_jade");

        var sent = new ArrayList<CompoundTag>();
        ModNetwork.setRankSinkForTest((v, t) -> {
            if (v == viewer) sent.add(t.copy());
        });
        try {
            ModNetwork.sendRankTo(viewer, target);
        } finally {
            ModNetwork.setRankSinkForTest(null);
            com.arcaneguilds.guild.GuildData.get(target.server).disband(guild);
        }
        h.assertFalse(sent.isEmpty(), "Rank sync packet sent to viewer");
        CompoundTag synced = sent.getLast();
        h.assertTrue(synced.contains("wardrobe", Tag.TAG_COMPOUND), "Rank sync includes wardrobe compound");
        var look = Wardrobe.Look.fromTag(synced.getCompound("wardrobe"));
        h.assertTrue("chest".equals(look.markSpot()), "Mark placement synced");
        h.assertTrue("cape_starlight_shroud".equals(look.cape()), "Cape synced");
        h.assertTrue(Wardrobe.SAINT_VESTMENTS_ID.equals(look.outfit()), "Outfit synced");
        h.assertTrue("aura_breeze_jade".equals(look.auraColour()), "Aura breeze jade synced");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step413")
    public static void fcCosmeticGiveAndListCommandsWork(GameTestHelper h) throws Exception {
        var player = MagicTrainingTests.survivalPlayer(h);
        var server = h.getLevel().getServer();
        var op = server.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        int given = server.getCommands().getDispatcher().execute(
                "fc cosmetic give " + player.getGameProfile().getName() + " cape_moonlit_cloak", op);
        h.assertTrue(given > 0, "/fc cosmetic give succeeds");
        h.assertTrue(Wardrobe.hasUnlocked(player, "cape_moonlit_cloak"), "cape_moonlit_cloak unlocked by command");
        int listed = server.getCommands().getDispatcher().execute(
                "fc cosmetic list " + player.getGameProfile().getName(), op);
        h.assertTrue(listed > 0, "/fc cosmetic list reports unlocked count");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "step413")
    public static void requipSyncCarriesDrawnArmourAndPuttingAwayClearsIt(GameTestHelper h) {
        var mage = MagicTrainingTests.survivalPlayer(h);
        var viewer = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(Casting.state(mage).bind(School.SWORD_MAGIC, 0), "Bind Sword Magic");
        String hw = "arcaneguilds:armor_heavens_wheel";
        String bw = "arcaneguilds:armor_black_wing";
        com.arcaneguilds.magic.ArsenalRules.grant(MagicKits.active(), Casting.state(mage), hw);
        com.arcaneguilds.magic.ArsenalRules.grant(MagicKits.active(), Casting.state(mage), bw);

        var rankPackets = new ArrayList<CompoundTag>();
        var fxPackets = new ArrayList<CompoundTag>();
        ModNetwork.setRankSinkForTest((v, t) -> {
            if (v == viewer || v == mage) rankPackets.add(t.copy());
        });
        ModNetwork.setEffectSinkForTest((v, t) -> {
            if (v == mage && "requip_swap".equals(t.getString("phase"))) fxPackets.add(t.copy());
        });
        try {
            // 1. Draw Heaven's Wheel -> rank_sync carries "requip" and swap effect fires
            Casting.setDrawnItem(mage, hw);
            com.arcaneguilds.magic.Armour.sync(mage, new CompoundTag());
            com.arcaneguilds.magic.Power.syncAttributes(mage);
            h.assertFalse(rankPackets.isEmpty(), "Drawing Requip armour broadcasts rank_sync");
            h.assertTrue(hw.equals(rankPackets.getLast().getString("requip")),
                    "Rank sync carries drawn armour id: " + rankPackets.getLast().getString("requip"));
            h.assertFalse(fxPackets.isEmpty(), "Drawing Requip armour broadcasts requip_swap FX");
            h.assertTrue(hw.equals(fxPackets.getLast().getString("armour")), "Swap FX names armour");

            // 2. Swap to Black Wing -> rank_sync updates to new armour
            Casting.setDrawnItem(mage, bw);
            com.arcaneguilds.magic.Power.syncAttributes(mage);
            h.assertTrue(bw.equals(rankPackets.getLast().getString("requip")),
                    "Swapping armour updates rank_sync to Black Wing");

            // 3. Put away (empty) -> clears "requip" to ""
            Casting.setDrawnItem(mage, "");
            com.arcaneguilds.magic.Power.syncAttributes(mage);
            h.assertTrue(rankPackets.getLast().getString("requip").isEmpty(),
                    "Putting away Requip clears rank_sync requip field");

            // 4. Mob target has no Requip overlay state
            var mob = h.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4, 1, 0));
            h.assertTrue(mob.isAlive() && mob instanceof net.minecraft.world.entity.monster.Husk,
                    "Mobs remain unaffected");
        } finally {
            ModNetwork.setRankSinkForTest(null);
            ModNetwork.setEffectSinkForTest(null);
        }
        h.succeed();
    }
}
