package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.HolderItems;
import com.arcaneguilds.magic.ItemKits;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.WeaponArts;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.ArsenalEntry.Kind;
import com.arcaneguilds.magic.progress.Stats;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step38bTests {
    private static Runnable restoreCatalog;

    @BeforeBatch(batch = "weapon_arts")
    public static void installFixture(net.minecraft.server.level.ServerLevel level) {
        var catalog = MagicKits.active();
        var schools = new java.util.HashMap<>(catalog.schools());
        var moves = new java.util.HashMap<>(catalog.moves());
        var manager = level.getServer().getResourceManager();
        try {
            for (String name : List.of("guns_magic", "sword_magic")) {
                var resource = com.arcaneguilds.core.ArcaneGuilds.id("test_fixtures/weapon_arts/" + name + ".json");
                try (var in = manager.getResourceOrThrow(resource).openAsReader();
                     var real = manager.getResourceOrThrow(com.arcaneguilds.core.ArcaneGuilds.id("magic/schools/" + name + ".json")).openAsReader()) {
                    var id = "arcaneguilds:" + name;
                    var json = com.google.gson.JsonParser.parseReader(in).getAsJsonObject();
                    // Keep the shipped items too (step 3.9a): their item spells name them, so KitRules needs them on the shelf.
                    var shelf = json.getAsJsonArray("arsenal");
                    var have = new java.util.HashSet<String>();
                    shelf.forEach(e -> have.add(e.getAsJsonObject().get("id").getAsString()));
                    var shipped = com.google.gson.JsonParser.parseReader(real).getAsJsonObject();
                    shipped.getAsJsonArray("arsenal").forEach(e -> {
                        if (have.add(e.getAsJsonObject().get("id").getAsString())) shelf.add(e);
                    });
                    if (shipped.has("start_items")) {
                        json.remove("grows");
                        for (String key : List.of("start_items", "starter_moves", "movement_moves")) json.add(key, shipped.get(key));
                    }
                    schools.put(id, com.arcaneguilds.magic.kit.KitJson.school(id, json));
                }
            }
            var resource = com.arcaneguilds.core.ArcaneGuilds.id("test_fixtures/weapon_arts/fixture_round.json");
            try (var in = manager.getResourceOrThrow(resource).openAsReader()) {
                var id = "arcaneguilds:fixture_round";
                moves.put(id, com.arcaneguilds.magic.kit.KitJson.move(id,
                        com.google.gson.JsonParser.parseReader(in).getAsJsonObject()));
            }
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Unable to read the Weapon Arts fixtures", ex);
        }
        var fixture = new com.arcaneguilds.magic.kit.KitCatalog(moves, schools, catalog.powerUps(), List.of());
        if (!fixture.isEnabled(School.SWORD_MAGIC.id) || !fixture.isEnabled(School.GUNS_MAGIC.id))
            throw new IllegalStateException("Weapon fixture failed KitRules: " + fixture.problems());
        restoreCatalog = MagicKits.useCatalogForTests(fixture);
    }

    @AfterBatch(batch = "weapon_arts")
    public static void removeFixture(net.minecraft.server.level.ServerLevel level) {
        if (restoreCatalog != null) restoreCatalog.run();
        restoreCatalog = null;
    }

    static ServerPlayer player(GameTestHelper h, School school, int x, int y, int z) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(x, y, z))));
        p.setNoGravity(true);
        var d = Casting.state(p);
        h.assertTrue(d.bind(school, 0), "Bind the school");
        d.setProgress(75, 0, 0);
        Stats.recompute(p);
        Power.syncAttributes(p);
        d.regen(d.maxMana());
        return p;
    }

    private static ArsenalEntry grant(GameTestHelper h, ServerPlayer p, Kind kind, String rarity) {
        String id = "arcaneguilds:fixture_" + kind.id() + "_" + rarity;
        var d = Casting.state(p);
        var catalog = MagicKits.active();
        h.assertTrue(ArsenalRules.grant(catalog, d, id), "Grant " + id);
        // A mage also carries the items they started with; these tests swap to the fixtures first.
        if (HolderItems.linked(catalog, d)) {
            var fixtures = new java.util.ArrayList<>(d.collection().carried());
            fixtures.removeIf(e -> !e.contains("fixture_"));
            fixtures.add(id);
            d.setCollection(d.collection().withCarried(fixtures));
        }
        return ItemKits.item(catalog, d, id);
    }

    private static LivingEntity foe(GameTestHelper h, int x, int y, int z) {
        var e = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(x, y, z));
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
        e.setHealth(e.getMaxHealth());
        e.setNoGravity(true);
        return e;
    }

    private static void aim(ServerPlayer p, LivingEntity target) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
    }

    private static final List<String> RARITIES = List.of("common", "uncommon", "rare", "epic", "legendary");
    private static final List<Double> RARITY_MULTIPLIERS = List.of(1.0, 1.15, 1.3, 1.5, 1.75);

    private static void basic(GameTestHelper h, Kind kind, int y, float commonDamage) {
        for (int i = 0; i < RARITIES.size(); i++) {
            basicAttack(h, kind, y + i * 3, RARITIES.get(i), (float) (commonDamage * RARITY_MULTIPLIERS.get(i)));
        }
        h.runAfterDelay(10, h::succeed);
    }

    private static void basicAttack(GameTestHelper h, Kind kind, int y, String rarity, float raw) {
        var p = player(h, kind.gun() ? School.GUNS_MAGIC : School.SWORD_MAGIC, 1, y, 1);
        var entry = grant(h, p, kind, rarity);
        h.assertTrue(entry != null, "Weapon-only item joins the draw order");
        Casting.input(p, "item");
        h.assertTrue(entry.equals(WeaponArts.drawn(p)), "G draws the collected weapon");
        var target = foe(h, 1, y, kind.gun() ? 7 : 3);
        aim(p, target);
        var d = Casting.state(p);
        float health = p.getHealth(), mana = d.mana();
        d.setCollection(new MagicData.Collection(d.collection().uses(), d.collection().arsenal(), Map.of(entry.id(), 127),
                d.collection().carried(), d.collection().linked()));
        h.assertTrue(WeaponArts.swing(p, entry), "Left click starts the weapon attack");
        h.assertTrue(d.mana() == mana - MagicKits.weapons().kinds().get(kind).mana(), "Basic attack exact Mana cost");
        h.assertFalse(WeaponArts.swing(p, entry), "The weapon observes its attack interval");
        float expected = kind.gun() ? Power.damageFor(p, target, raw)
                : Power.playerDamageFor(p, raw) * Stats.strengthMultiplier(p) * (float) Power.config().fistMonsterBonus();
        h.runAfterDelay(9, () -> {
            float dealt = target.getMaxHealth() - target.getHealth();
            h.assertTrue(Math.abs(dealt - expected) < .1, kind + " uses the " + rarity
                    + " damage multiplier, expected " + expected + ", actual " + dealt);
            h.assertTrue(WeaponArts.level(d, entry.id()) == 2, "The 128th landed hit raises the weapon to level 2");
            h.assertTrue(p.getHealth() == health, "The caster stays unhurt");
            Casting.clear(p);
        });
    }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void swordBasic(GameTestHelper h) { basic(h, Kind.SWORD, 14, 7); }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void spearBasic(GameTestHelper h) { basic(h, Kind.SPEAR, 32, 6); }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void axeBasic(GameTestHelper h) { basic(h, Kind.AXE, 50, 9); }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void hammerBasic(GameTestHelper h) { basic(h, Kind.HAMMER, 68, 11); }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void pistolBasic(GameTestHelper h) { basic(h, Kind.PISTOL, 86, 5); }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void rifleBasic(GameTestHelper h) { basic(h, Kind.RIFLE, 104, 12); }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void hammerFinisherAndMark(GameTestHelper h) {
        int y = 124;
        var p = player(h, School.SWORD_MAGIC, 1, y, 1);
        var hammer = grant(h, p, Kind.HAMMER, "rare");
        Casting.input(p, "item");
        var primary = foe(h, 1, y, 3);
        var second = foe(h, 3, y, 2);
        float health = p.getHealth();
        aim(p, primary);
        h.assertTrue(WeaponArts.swing(p, hammer), "First hammer hit");
        float damage = primary.getMaxHealth() - primary.getHealth();
        h.assertTrue(damage > 0, "The first hit lands");
        h.runAfterDelay(16, () -> {
            aim(p, second);
            h.assertTrue(WeaponArts.swing(p, hammer), "The second hit fits the combo window");
            h.assertTrue(second.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Hammer finisher applies its one-second slow");
            h.assertTrue(second.getDeltaMovement().horizontalDistanceSqr() > 0, "The uncommon finisher knocks its target back");
        });
        h.runAfterDelay(24, () -> {
            h.assertTrue(Math.abs(primary.getMaxHealth() - primary.getHealth() - damage * 1.4f) < .1,
                    "The first mark bursts for forty percent of its hit");
            h.assertTrue(p.getHealth() == health, "Finisher and mark leave the caster unhurt");
            Casting.clear(p);
            h.succeed();
        });
    }

    private static void art(GameTestHelper h, Kind kind, int y) {
        var p = player(h, kind.gun() ? School.GUNS_MAGIC : School.SWORD_MAGIC, 1, y, 1);
        var entry = grant(h, p, kind, "epic");
        Casting.input(p, "item");
        var target = foe(h, 1, y, 3);
        var d = Casting.state(p);
        var spell = WeaponArts.art(entry);
        var block = h.absolutePos(new BlockPos(1, y, 6));
        h.getLevel().setBlockAndUpdate(block, Blocks.STONE.defaultBlockState());
        float health = p.getHealth(), mana = d.mana();
        aim(p, target);
        Casting.input(p, "weapon_art");
        h.runAfterDelay(31, () -> {
            h.assertTrue(target.getHealth() < target.getMaxHealth(), "The " + kind + " Art hits its target");
            h.assertTrue(d.mana() <= mana - 12 && d.mana() >= mana - 15, "The Art starts at fifteen Mana");
            h.assertTrue(d.readyAt(spell.id()) > p.server.overworld().getGameTime() + 80, "The six-second cooldown is active");
            h.assertTrue(h.getLevel().getBlockState(block).is(Blocks.STONE), "The Art leaves terrain intact");
            h.assertTrue(p.getHealth() == health, "The caster stays unhurt");
            Casting.clear(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void dashSlash(GameTestHelper h) { art(h, Kind.SWORD, 162); }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void lunge(GameTestHelper h) { art(h, Kind.SPEAR, 175); }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void cleave(GameTestHelper h) { art(h, Kind.AXE, 188); }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void slam(GameTestHelper h) { art(h, Kind.HAMMER, 201); }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void fanShot(GameTestHelper h) { art(h, Kind.PISTOL, 214); }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void chargedShot(GameTestHelper h) { art(h, Kind.RIFLE, 227); }
    @GameTest(template = "empty", batch = "weapon_arts")
    public static void requipStrikeStartsItsSharedCooldown(GameTestHelper h) {
        int y = 148;
        var p = player(h, School.SWORD_MAGIC, 1, y, 1);
        var sword = grant(h, p, Kind.SWORD, "common");
        var spear = grant(h, p, Kind.SPEAR, "common");
        var axe = grant(h, p, Kind.AXE, "common");
        float health = p.getHealth();
        Casting.input(p, "item");
        aim(p, foe(h, 1, y, 3));
        h.assertTrue(WeaponArts.swing(p, sword), "Sword hits before G swap");
        h.runAfterDelay(14, () -> {
            Casting.input(p, "item");
            var target = foe(h, 3, y, 1);
            aim(p, target);
            h.assertTrue(WeaponArts.swing(p, spear), "Spear swings from the swapped item");
            float base = Power.playerDamageFor(p, (float) WeaponArts.baseDamage(spear, 1))
                    * Stats.strengthMultiplier(p) * (float) Power.config().fistMonsterBonus();
            h.assertTrue(Math.abs(target.getMaxHealth() - target.getHealth() - base * 1.3f) < .1,
                    "The next landed hit gains thirty percent");
        });
        h.runAfterDelay(33, () -> {
            Casting.input(p, "item");
            var target = foe(h, 1, y, -1);
            aim(p, target);
            h.assertTrue(WeaponArts.swing(p, axe), "Axe swings inside the swap-strike cooldown");
            float base = Power.playerDamageFor(p, (float) WeaponArts.baseDamage(axe, 1))
                    * Stats.strengthMultiplier(p) * (float) Power.config().fistMonsterBonus();
            h.assertTrue(Math.abs(target.getMaxHealth() - target.getHealth() - base) < .1,
                    "The three-second cooldown stops a second consecutive Requip Strike");
            h.assertTrue(p.getHealth() == health, "The caster is unhurt");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void roundsCycleAndKeepTheirEffects(GameTestHelper h) {
        int y = 245;
        var p = player(h, School.GUNS_MAGIC, 1, y, 1);
        var gun = grant(h, p, Kind.PISTOL, "legendary");
        h.assertTrue(WeaponArts.chambers(gun).equals(List.of("none", "fire", "ice", "lightning", "arcane")),
                "The Legendary round comes from the weapon's signature element");
        Casting.input(p, "item");
        var plain = foe(h, 1, y, 5);
        float health = p.getHealth();
        aim(p, plain);
        h.assertTrue(WeaponArts.swing(p, gun), "Plain gunshot starts");
        var fire = foe(h, 5, y, 1);
        var ice = foe(h, 1, y, -4);
        var lightning = foe(h, -4, y, 1);
        var branch = foe(h, -4, y, 4);
        var signature = foe(h, 6, y, 6);
        for (int i = 1; i <= 4; i++) {
            LivingEntity target = List.of(fire, ice, lightning, signature).get(i - 1);
            h.runAfterDelay(i * 12L, () -> {
                Casting.input(p, "weapon_ammo");
                aim(p, target);
                h.assertTrue(WeaponArts.swing(p, gun), "A loaded element round launches");
            });
        }
        h.runAfterDelay(19, () -> h.assertTrue(fire.isOnFire(), "The fire round burns"));
        h.runAfterDelay(31, () -> h.assertTrue(ice.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "The ice round slows"));
        h.runAfterDelay(45, () -> h.assertTrue(lightning.getHealth() < lightning.getMaxHealth()
                && branch.getHealth() < branch.getMaxHealth(), "The lightning round hits and arcs once"));
        h.runAfterDelay(57, () -> {
            h.assertTrue(plain.getHealth() < plain.getMaxHealth() && signature.getHealth() < signature.getMaxHealth(),
                    "Plain and signature rounds land");
            h.assertTrue(p.getHealth() == health, "The gunner is unhurt");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void travellingRoundStopsAtTerrain(GameTestHelper h) {
        int y = 262;
        var p = player(h, School.GUNS_MAGIC, 1, y, 1);
        var gun = grant(h, p, Kind.RIFLE, "common");
        Casting.input(p, "item");
        var wall = h.absolutePos(new BlockPos(1, y + 1, 4));
        h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        var target = foe(h, 1, y, 7);
        float health = p.getHealth();
        aim(p, target);
        h.assertTrue(WeaponArts.swing(p, gun), "Rifle round starts");
        h.runAfterDelay(12, () -> {
            h.assertTrue(target.getHealth() == target.getMaxHealth(), "The round stops at the wall");
            h.assertTrue(h.getLevel().getBlockState(wall).is(Blocks.STONE), "The wall is unhurt");
            h.assertTrue(p.getHealth() == health, "The caster is unhurt");
            h.succeed();
        });
    }
    @GameTest(template = "empty", batch = "weapon_arts")
    public static void travellingRoundsClashBeforeReachingTheirTargets(GameTestHelper h) {
        int y = 280;
        var a = player(h, School.GUNS_MAGIC, 1, y, 1);
        var b = player(h, School.GUNS_MAGIC, 1, y, 10);
        var aGun = grant(h, a, Kind.PISTOL, "common");
        var bGun = grant(h, b, Kind.PISTOL, "common");
        Casting.input(a, "item");
        Casting.input(b, "item");
        var pastA = foe(h, 1, y, -2);
        var pastB = foe(h, 1, y, 13);
        a.lookAt(EntityAnchorArgument.Anchor.EYES, b.getEyePosition());
        b.lookAt(EntityAnchorArgument.Anchor.EYES, a.getEyePosition());
        float aHealth = a.getHealth(), bHealth = b.getHealth();
        h.assertTrue(WeaponArts.swing(a, aGun) && WeaponArts.swing(b, bGun), "Both shots launch");
        h.runAfterDelay(14, () -> {
            h.assertTrue(pastA.getHealth() == pastA.getMaxHealth() && pastB.getHealth() == pastB.getMaxHealth(),
                    "Equal rounds clash and never reach either target");
            h.assertTrue(a.getHealth() == aHealth && b.getHealth() == bHealth, "Both casters are unhurt");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "weapon_arts")
    public static void travellingRoundStopsAtMagicShield(GameTestHelper h) {
        int y = 297;
        var holder = player(h, School.ICE_MAKE, 1, y, 1);
        var gunner = player(h, School.GUNS_MAGIC, 1, y, 8);
        var gun = grant(h, gunner, Kind.RIFLE, "common");
        Casting.input(gunner, "item");
        var defender = foe(h, 1, y, 2);
        float health = gunner.getHealth();
        holder.lookAt(EntityAnchorArgument.Anchor.EYES, gunner.getEyePosition());
        Casting.castPoolForTest(holder, "arcaneguilds:ice_make_shield");
        h.runAfterDelay(14, () -> {
            var wall = h.getLevel().getEntitiesOfClass(com.arcaneguilds.magic.IceWallPart.class,
                    holder.getBoundingBox().inflate(6));
            h.assertTrue(!wall.isEmpty(), "A magic shield stands between shot and target");
            aim(gunner, defender);
            h.assertTrue(WeaponArts.swing(gunner, gun), "A travelling rifle shot starts");
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(defender.getHealth() == defender.getMaxHealth(), "The magic shield stops the round");
            h.assertTrue(gunner.getHealth() == health, "The caster is unhurt");
            h.succeed();
        });
    }
}
