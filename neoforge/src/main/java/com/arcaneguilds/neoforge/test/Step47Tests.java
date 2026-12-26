package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.ArmourCache;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.ManaCharge;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.WeaponArts;
import com.arcaneguilds.magic.kit.ArmourCatalog.Bonus;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.faction.FactionWorld;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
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
        Casting.draw(p, BLACK_WING);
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
        data.earnJewel(30_000);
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
            h.assertTrue(data.jewel() == 9_000, "Charged exactly 21,000 Jewel");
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
        h.assertTrue(data.collection().arsenal().contains(id), "A new card mage has the Ember Card");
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

    /**
     * Step 4.7 fix round (Claude's review): the best town gear must not make the Underworld King's Memento Mori soft.
     * Tartaros is built for a party of 4 (Evan, Dec 18), so a Prestige V level 100 mage in Tartaros Gear still loses
     * over a fifth of their health (GateBossTests' bar), and gear takes at most a fifth off any Curse, to one Memento Mori outside a haven.
     */
    @GameTest(template = "empty", batch = "hidden_armour")
    public static void tartarosGearDoesNotSoftenMementoMori(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.FIRE, 0), "Bind a school");
        data.setProgress(100, 0, 5);
        com.arcaneguilds.magic.progress.Stats.recompute(p);
        Power.syncAttributes(p);
        p.setNoGravity(true);
        var demon = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        var source = com.arcaneguilds.world.tartaros.GateBosses.curse(p.serverLevel(), demon);
        float max = p.getMaxHealth();
        // one of the King's common Curses: Memento Mori itself stops at nine tenths of a life, geared or not
        float raw = com.arcaneguilds.world.tartaros.GateBossRules.damage(com.arcaneguilds.world.tartaros.GateBossRules.curses(
                com.arcaneguilds.world.tartaros.GateBossRules.KING).get(3), max);
        float memento = com.arcaneguilds.world.tartaros.GateBossRules.damage(
                com.arcaneguilds.world.tartaros.GateBossRules.MEMENTO_MORI, max);
        Difficulty.normal(p.server);
        h.runAfterDelay(BossTests.SPAWN_SAFE, () -> {
            try {
                p.setHealth(max);
                p.invulnerableTime = 0;
                h.assertTrue(p.hurt(source, raw), "the Curse lands on the unarmoured mage");
                float bare = max - p.getHealth();

                String gear = "arcaneguilds:tartaros_gear";
                h.assertTrue(Armour.grantReward(p, gear), "The King's reward set is granted");
                for (Slot slot : Slot.values()) h.assertTrue(Armour.equip(p, slot, gear), "Equip Tartaros Gear " + slot.id());
                p.setHealth(max);
                p.invulnerableTime = 0;
                h.assertTrue(p.hurt(source, raw), "the Curse lands on the armoured mage");
                float geared = max - p.getHealth();

                String numbers = String.format(java.util.Locale.ROOT, "max %.1f, raw %.1f, bare %.1f, Tartaros Gear %.1f",
                        max, raw, bare, geared);
                System.out.println("[step47] The crushing sky at Prestige V Lv100: " + numbers);
                h.assertTrue(geared < bare, "Gear still helps: " + numbers);
                h.assertTrue(geared >= bare * (1f - Armour.CURSE_GEAR_SHARE) - .01f,
                        "Armour cuts at most a fifth from a Curse: " + numbers);
                h.assertTrue(geared > max * .2f, "The Crown's avoidable hit still takes over a fifth of life: " + numbers);
                p.setHealth(max);
                p.invulnerableTime = 0;
                h.assertTrue(p.hurt(source, memento), "Memento Mori lands on the armoured mage");
                h.assertTrue(p.isAlive() && p.getHealth() < max * .4f, "It takes most of a maxed mage's life, and leaves them standing: " + p.getHealth());
                h.succeed();
            } finally {
                Difficulty.release(p.server);
            }
        });
    }

    @GameTest(template = "empty", batch = "hidden_armour")
    public static void requipGearRespectsTheHighSpeedCeiling(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.SWORD_MAGIC, 0), "Bind Requip");
        data.setProgress(100, 0, 5);
        Stats.setStat(p, Stat.SPEED, 10_000);
        data.regen(data.maxMana());
        p.setSprinting(true);
        h.assertTrue(TravelModes.use(p, data) && TravelModes.activeMode(p) != null, "Enter Flight Armor");
        for (var set : MagicKits.armour().requip().values()) {
            data.setCollection(data.collection().withArsenal(java.util.List.of(set.id())));
            Casting.setDrawnItem(p, set.id());
            double grassSprint = p.getAttributeValue(Attributes.MOVEMENT_SPEED) * 2.1585;
            h.assertTrue(grassSprint <= Armour.HIGH_SPEED_RUN + .0001,
                    set.id() + " at maximum Speed and Flight Armor stays under 0.56 blocks per tick: " + grassSprint);
        }
        TravelModes.end(p, false);
        Casting.clear(p);
        h.succeed();
    }

    /** Step 4.7 fix round (Evan, Dec 19): a found cache adds a piece of its rarity that fits the opener's rating. */
    @GameTest(template = "empty", batch = "hidden_armour")
    public static void armourCacheAddsAFoundPiece(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var data = Casting.state(p);
        h.assertTrue(data.bind(School.FIRE, 0), "Bind a school");
        data.setProgress(80, 0, 0);
        var rarity = Rarity.RARE;
        String id = Armour.grantFind(p, rarity, p.getRandom());
        h.assertTrue("arcaneguilds:blue_pegasus_suit".equals(id), "Rating 80 finds the Blue Pegasus Suit, got " + id);
        var set = MagicKits.armour().town().get(id);
        h.assertTrue(set != null && !set.shop() && set.rarity() == rarity, "It is found gear of the cache's rarity");
        h.assertFalse(Armour.buy(p, Slot.HEAD, id), "Found gear is never sold in town");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "hidden_armour")
    public static void findsUseActualChestAndMonsterLootTables(GameTestHelper h) {
        var level = h.getLevel();
        var registries = level.getServer().reloadableRegistries();
        var lootTables = Registries.LOOT_TABLE;
        var dungeon = registries.getLootTable(ResourceKey.create(lootTables,
                ResourceLocation.withDefaultNamespace("chests/simple_dungeon")));
        var chest = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);

        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        var player = MagicTrainingTests.survivalPlayer(h);
        var monster = registries.getLootTable(ResourceKey.create(lootTables,
                ResourceLocation.withDefaultNamespace("entities/zombie")));
        var builder = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.THIS_ENTITY, zombie)
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic());
        var withoutCredit = builder.create(LootContextParamSets.ENTITY);
        var idleCache = java.util.stream.LongStream.range(1, 512).anyMatch(seed -> dropsCache(monster, withoutCredit, seed));
        var withCredit = builder
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player))
                .withParameter(LootContextParams.ATTACKING_ENTITY, player)
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                .create(LootContextParamSets.ENTITY);

        var chestCache = java.util.stream.LongStream.range(1, 512).anyMatch(seed -> dropsCache(dungeon, chest, seed));
        var monsterCache = java.util.stream.LongStream.range(1, 2048).anyMatch(seed -> dropsCache(monster, withCredit, seed));
        h.assertTrue(chestCache && monsterCache, "Vanilla dungeon chests and player-killed monsters can roll an armour cache");
        h.assertFalse(idleCache, "An unattended monster death gives no cache");

        h.assertTrue(Armour.grantReward(player, Rarity.LEGENDARY), "A quest can reward a Legendary cache");
        h.assertTrue(player.getInventory().items.stream().anyMatch(stack ->
                stack.getItem() instanceof ArmourCache found
                        && found.rarity() == Rarity.LEGENDARY),
                "The quest awards a tradable cache of its authored rarity");
        h.succeed();
    }

    private static boolean dropsCache(LootTable table,
                                      LootParams params, long seed) {
        return table.getRandomItems(params, seed).stream().anyMatch(item ->
                item.getItem() instanceof ArmourCache);
    }


    /** Evan (Dec 20, later): vanilla armour keeps its normal stats; PR 160's old -100% modifier comes off. */
    @GameTest(template = "empty", batch = "hidden_armour")
    public static void vanillaArmourKeepsItsStats(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var armour = p.getAttribute(Attributes.ARMOR);
        armour.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                Power.VANILLA_ARMOUR_OFF_ID, -1.0,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        Power.syncAttributes(p);
        h.assertTrue(armour.getModifier(Power.VANILLA_ARMOUR_OFF_ID) == null, "The old vanilla-off modifier is removed");
        int bareArmour = p.getArmorValue();
        double bareTough = p.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        // The test player never ticks, so apply the chestplate's attributes the way equipping does.
        var chest = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_CHESTPLATE);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, chest);
        chest.forEachModifier(net.minecraft.world.entity.EquipmentSlot.CHEST, (attr, mod) -> {
            var inst = p.getAttribute(attr);
            if (inst != null) inst.addOrUpdateTransientModifier(mod);
        });
        h.assertTrue(p.getArmorValue() - bareArmour == 8,
                "A netherite chestplate adds its normal 8 armour, got " + bareArmour + " -> " + p.getArmorValue());
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.ARMOR_TOUGHNESS) - bareTough - 3) < 1e-6,
                "and its normal 3 toughness");
        h.succeed();
    }
}
