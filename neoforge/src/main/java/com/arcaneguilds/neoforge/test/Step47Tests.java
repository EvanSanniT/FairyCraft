package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.ManaCharge;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.WeaponArts;
import com.arcaneguilds.magic.kit.ArmourCatalog.Bonus;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.faction.FactionWorld;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step47Tests {
    private static final String UNIFORM = "arcaneguilds:guild_uniform";
    private static final String RUNE_KNIGHT = "arcaneguilds:rune_knight_armour";
    private static final String BLACK_WING = "arcaneguilds:armor_black_wing";

    @GameTest(template = "empty", batch = "hidden_armour")
    public static void unboundArmourReducesCombatDamageAndSurvivesRespawn(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertFalse(Casting.state(p).hasChosen(), "Test a player without magic");
        h.assertTrue(Armour.totals(p).defense() == 0, "A new or older save starts with empty active slots");
        h.assertFalse(Armour.equip(p, Slot.CHEST, BLACK_WING), "A Requip set cannot be put in personal slots");
        h.assertFalse(Armour.equip(p, Slot.CHEST, RUNE_KNIGHT), "Unowned gear cannot be equipped");
        for (Slot slot : Slot.values()) h.assertTrue(Armour.equip(p, slot, UNIFORM), "Equip " + slot.id());
        var source = p.damageSources().mobAttack(h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1)));
        h.assertTrue(Power.scaleIncoming(p, source, 10, false).amount() < 10, "Unbound players get Defense");
        h.assertTrue(p.getArmorValue() == 0, "Hidden gear did not populate vanilla armour");
        var respawn = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
        h.assertTrue(Armour.totals(respawn).equals(Armour.totals(p)), "The personal set survives a clone");
        h.assertTrue(Armour.equip(respawn, Slot.CHEST, ""), "Unequip an individual slot");
        h.assertTrue(Armour.totals(respawn).defense() < Armour.totals(p).defense(), "Defense tracks the active pieces");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "hidden_armour")
    public static void requipSwapsFourSlotsAndRestoresPersonalGear(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.SWORD_MAGIC, 0), "Bind Requip");
        h.assertTrue(Armour.equip(p, Slot.CHEST, UNIFORM), "Equip personal armour");
        var personal = Armour.totals(p);
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), data, BLACK_WING), "Collect Black Wing");
        Casting.swapItem(p, data);
        var active = Armour.totals(p);
        h.assertTrue(active.bonus() == Bonus.BLACK_WING && active.defense() > personal.defense(), "Set stats and bonus");
        var state = new CompoundTag();
        Armour.sync(p, state);
        var armour = state.getCompound("armour");
        for (Slot slot : Slot.values()) {
            h.assertTrue(armour.getCompound(slot.id()).getInt("defense") > 0, "Requip occupies " + slot.id());
        }
        h.assertFalse(Armour.equip(p, Slot.CHEST, ""), "The personal set stays stored while Requip is active");
        h.assertTrue(Casting.slotDef(p, data, 1).form().equals(BLACK_WING), "Existing item loadout remains active");
        Casting.clear(p);
        h.assertTrue(Armour.totals(p).equals(personal), "Clearing the draw restores the personal pieces");
        h.assertTrue(Armour.speedBonus(p) == 0, "The Requip bonus is gone");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "armour_purchase")
    public static void townPurchaseAndBossRewardsAreServerAuthoritative(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = Casting.state(p);
        data.setProgress(30, 0, 0);
        data.earnJewel(20);
        h.assertFalse(Armour.buy(p, Slot.CHEST, RUNE_KNIGHT), "No remote purchases outside town");
        var edolas = p.server.getLevel(Edolas.LEVEL);
        var world = FactionWorld.get(p.server);
        var oldMin = world.cityMin;
        var oldMax = world.cityMax;
        try {
            var spot = new BlockPos(7000, 200, 7000);
            world.cityMin = spot.offset(-3, -3, -3);
            world.cityMax = spot.offset(3, 3, 3);
            p.teleportTo(edolas, 7000.5, 200, 7000.5, 0, 0);
            h.assertFalse(Armour.buy(p, Slot.HEAD, "arcaneguilds:council_robes"), "Purchase checks the rating");
            h.assertTrue(Armour.buy(p, Slot.CHEST, RUNE_KNIGHT), "Pay for one piece in town");
            h.assertFalse(Armour.buy(p, Slot.CHEST, RUNE_KNIGHT), "A retry does not charge again");
            h.assertTrue(data.jewel() == 14, "Charged exactly six Jewel");
            h.assertTrue(Armour.equip(p, Slot.CHEST, RUNE_KNIGHT), "The bought piece can be equipped");
            h.assertTrue(data.bind(School.GUNS_MAGIC, 0), "Eligible school for the boss weapon");
            Armour.rewardBoss(p, "fairy_hunter");
            h.assertTrue(data.collection().arsenal().contains("arcaneguilds:gun_hunter_rifle"), "Boss weapon goes on the shelf");
            data.setProgress(93, 0, 1);
            h.assertTrue(Armour.equip(p, Slot.HEAD, "arcaneguilds:royal_army_plate"), "Boss armour is owned");
        } finally {
            world.cityMin = oldMin;
            world.cityMax = oldMax;
            p.teleportTo(h.getLevel(), 0, 128, 0, 0, 0);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "card_weapon")
    public static void aDrawnCardThrowsAndGainsMastery(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
        p.setNoGravity(true);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.CARD_MAGIC, 0), "Bind Card Magic");
        String id = "arcaneguilds:card_ember";
        h.assertTrue(ArsenalRules.grant(MagicKits.active(), data, id), "Collect Ember Card");
        Casting.swapItem(p, data);
        var item = WeaponArts.drawn(p);
        h.assertTrue(item != null && id.equals(item.id()), "G draws a card as a weapon");
        var target = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 2, 5));
        target.setNoGravity(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
        target.setHealth(target.getMaxHealth());
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        float health = target.getHealth();
        p.setOnGround(true);
        data.drain(20, p.server.overworld().getGameTime());
        h.assertTrue(ManaCharge.start(p), "Start the step 4.2 Mana charge");
        float mana = data.mana();
        h.assertTrue(WeaponArts.swing(p, item), "Left click throws the card");
        h.assertFalse(ManaCharge.charging(p), "Attacking ends a Mana charge");
        h.assertFalse(WeaponArts.swing(p, item), "The throw has a server cooldown");
        h.assertTrue(data.mana() == mana - 1, "A throw costs one Mana");
        h.succeedWhen(() -> {
            h.assertTrue(target.getHealth() < health, "The aimed card deals damage");
            h.assertTrue(target.isOnFire(), "The Ember Card applies its burn perk");
            h.assertTrue(data.collection().weaponHits().getOrDefault(id, 0) == 1, "One landed throw counts towards weapon mastery");
        });
    }
}
