package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.curse.Curse;
import com.arcaneguilds.curse.Curses;
import com.arcaneguilds.land.Jewels;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Every cursed treasure: what it gives, what it costs, and that it never helps against players. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class CurseTests {
    private static ServerPlayer with(GameTestHelper h, Curse c) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistry.CURSES.get(c).get()));
        use(p);
        h.assertTrue(Curses.worn(p) == c, c + " wakes");
        return p;
    }

    private static void use(ServerPlayer p) {
        p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
    }

    @GameTest(template = "empty", batch = "curses")
    public static void oneAtATimeAndItClings(GameTestHelper h) {
        var p = with(h, Curse.SWORD);
        use(p);
        h.assertTrue(Curses.worn(p) == Curse.SWORD, "It clings");
        p.getInventory().setItem(20, p.getMainHandItem());
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistry.CURSES.get(Curse.COIN).get()));
        use(p);
        h.assertTrue(Curses.worn(p) == Curse.SWORD, "It works from the bag, and a second one stays asleep");
        var other = MagicTrainingTests.survivalPlayer(h);
        other.getInventory().setItem(3, p.getInventory().getItem(20).copy());
        Curses.hurry(other);
        h.assertTrue(Curses.worn(other) == null, "Handed on, it doesn't work until they wake it");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "curses")
    public static void theyHelpAgainstMonstersOnly(GameTestHelper h) {
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 2);
        var cow = h.spawnWithNoFreeWill(EntityType.COW, 3, 2, 2);
        var rival = MagicTrainingTests.survivalPlayer(h);
        for (var c : Curse.values()) {
            var p = with(h, c);
            double sum = 0;
            for (int i = 0; i < 4000; i++) sum += Curses.damage(p, zombie);
            h.assertTrue(sum / 4000 < 1.35 && sum / 4000 > .99, c + " is worth " + sum / 4000 + " on average");
            h.assertTrue(Curses.damage(p, rival) == 1 && Curses.damage(p, cow) == 1, c + " does nothing against players and cows");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "curses")
    public static void theGlovesPayDoubleUpToALimitAndCallMonsters(GameTestHelper h) {
        var p = with(h, Curse.GLOVES);
        long before = Jewels.balance(p);
        Curses.earn(p, 4000, "test");
        h.assertTrue(Jewels.balance(p) - before == 8000, "Double, but got " + (Jewels.balance(p) - before));
        Curses.earn(p, 50_000, "test");
        h.assertTrue(Jewels.balance(p) - before == 64_000, "No more than 10,000 extra a day, but got " + (Jewels.balance(p) - before));
        // not h.spawn: that marks it as somebody's quest foe would be, and those are left alone
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        zombie.moveTo(p.position().add(2, 0, 0));
        h.getLevel().addFreshEntity(zombie);
        Curses.hurry(p);
        h.assertTrue(zombie.getTarget() == p, "The zombie wants them");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "curses")
    public static void everyCatchHappens(GameTestHelper h) {
        var spoon = with(h, Curse.SPOON);
        spoon.setHealth(5);
        Curses.beat(spoon, 1);
        h.assertTrue(spoon.getHealth() > 6, "A beaten monster heals");
        float food = spoon.getFoodData().getExhaustionLevel();
        Curses.hurry(spoon);
        h.assertTrue(spoon.getFoodData().getExhaustionLevel() > food, "The spoon eats too");

        var crown = with(h, Curse.CROWN);
        Curses.hurry(crown);
        h.assertTrue(!h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, crown.getBoundingBox().inflate(3), e -> e.getItem().is(Items.EGG)).isEmpty(), "An egg");

        var boots = with(h, Curse.BOOTS);
        double high = boots.getAttributeValue(Attributes.JUMP_STRENGTH);
        h.assertTrue(high > .5 && boots.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) > 500, "Higher jumps and soft landings");
        boots.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Curses.hurry(boots);
        h.assertTrue(boots.getAttributeValue(Attributes.JUMP_STRENGTH) < high && Curses.worn(boots) == null, "Gone with the boots");

        var coin = with(h, Curse.COIN);
        for (int i = 1; i < 9; i++) coin.getInventory().setItem(i, new ItemStack(Items.STICK, i));
        Curses.damage(coin, h.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 2));
        boolean moved = false;
        for (int n = 0; n < 60 && !moved; n++) {
            Curses.hurry(coin);
            for (int i = 1; i < 9; i++) moved |= coin.getInventory().getItem(i).getCount() != i;
        }
        h.assertTrue(moved && coin.getMainHandItem().is(ModRegistry.CURSES.get(Curse.COIN).get()), "The hotbar is flipped, but not the hand");

        var sword = with(h, Curse.SWORD);
        Curses.damage(sword, h.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 2));
        Curses.hurry(sword);
        Curses.find(sword, Curse.SPOON);
        h.assertTrue(sword.getInventory().contains(new ItemStack(ModRegistry.CURSES.get(Curse.SPOON).get())), "A find lands in the bag");
        h.succeed();
    }
}
