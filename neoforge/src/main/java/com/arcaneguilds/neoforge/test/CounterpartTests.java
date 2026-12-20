package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.world.edolas.counterpart.CounterpartData;
import com.arcaneguilds.world.edolas.counterpart.CounterpartQuest;
import com.arcaneguilds.world.edolas.counterpart.CounterpartRegistry;
import com.arcaneguilds.world.edolas.counterpart.CounterpartRules;
import com.arcaneguilds.world.edolas.counterpart.CounterpartRules.State;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E3.6 counterparts: waking one, the help ending, the fight ending, and the Mirror Charm. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class CounterpartTests {
    static boolean hasCharm(ServerPlayer p, String name) {
        for (var s : p.getInventory().items)
            if (s.is(CounterpartRegistry.MIRROR_CHARM.get()) && CounterpartRules.charmName(name).equals(s.getHoverName().getString())) return true;
        return false;
    }

    static void cleanUp(GameTestHelper h, ServerPlayer... players) {
        var data = CounterpartData.get(h.getLevel().getServer());
        for (var p : players) {
            data.records.remove(p.getUUID());
            data.ticks.remove(p.getUUID());
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        data.setDirty();
    }

    @GameTest(template = "empty", batch = "counterpart-help")
    public static void helpingYourDoubleEndsWithACharm(GameTestHelper h) {
        var level = h.getLevel();
        var p = MagicTrainingTests.survivalPlayer(h);
        var stranger = MagicTrainingTests.survivalPlayer(h);
        try {
            var r = CounterpartQuest.wake(p);
            h.assertTrue(r.name.equals(p.getGameProfile().getName()) && !r.trait.isEmpty(), "the double wakes with a name and a trait");
            h.assertTrue(r.state == State.HIDDEN, "it starts hidden");
            var c = CounterpartQuest.spawn(level, p.getUUID(), r, h.absolutePos(new BlockPos(2, 1, 2)));
            h.assertTrue(c != null && p.getUUID().equals(c.owner()) && c.hasCustomName(), "it stands there, named");

            c.mobInteract(stranger, InteractionHand.MAIN_HAND);
            h.assertTrue(r.state == State.HIDDEN, "a stranger can't start the story");
            h.assertFalse(c.hurt(level.damageSources().playerAttack(stranger), 5), "a stranger can't hurt it");

            c.mobInteract(p, InteractionHand.MAIN_HAND);
            h.assertTrue(r.state == State.MET, "the owner meets them");
            h.assertFalse(CounterpartQuest.help(p), "helping takes the wished-for items");

            // Hand over exactly what this trait asks for.
            var t = com.arcaneguilds.world.edolas.counterpart.CounterpartRules.DEFAULT_TRAITS.stream()
                    .filter(x -> x.id().equals(r.trait)).findFirst().orElseThrow();
            p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(t.wishItem())), t.wishCount()));
            p.teleportTo(c.getX() + 1, c.getY(), c.getZ());
            h.assertTrue(CounterpartQuest.help(p), "with the items in hand, the help goes through");
            h.assertTrue(r.state == State.HELPED, "the story ends helped");
            h.assertTrue(!c.isAlive(), "the double fades away");
            h.assertTrue(hasCharm(p, r.name), "the owner gets <Name>'s Mirror Charm");
            h.assertTrue(p.getInventory().countItem(ModRegistry.ARMOUR_CACHES.get(Rarity.RARE).get()) == 1,
                    "helping your double awards one Rare armour cache");
        } finally {
            cleanUp(h, p, stranger);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "counterpart-fight")
    public static void fightingYourDoubleEndsWithACharmToo(GameTestHelper h) {
        var level = h.getLevel();
        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            var r = CounterpartQuest.wake(p);
            var c = CounterpartQuest.spawn(level, p.getUUID(), r, h.absolutePos(new BlockPos(2, 1, 2)));
            h.assertTrue(c.hurt(level.damageSources().playerAttack(p), 4), "the owner can strike them");
            h.assertTrue(c.hostile(), "striking them starts the fight");
            h.assertTrue(r.state == State.MET, "and counts as meeting");
            c.hurt(level.damageSources().playerAttack(p), 1000);
            h.assertTrue(r.state == State.FOUGHT, "beating them ends the story");
            h.assertTrue(hasCharm(p, r.name), "the charm is won");
            h.assertTrue(p.getInventory().countItem(ModRegistry.ARMOUR_CACHES.get(Rarity.RARE).get()) == 1,
                    "defeating your double awards the same Rare armour cache");
            var stack = p.getInventory().items.stream().filter(s -> s.is(CounterpartRegistry.MIRROR_CHARM.get())).findFirst().orElseThrow();
            h.assertTrue(stack.get(DataComponents.LORE) != null, "the charm remembers how it was won");
        } finally {
            cleanUp(h, p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "counterpart-charm")
    public static void theMirrorCharmTurnsBackMeleeHits(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
            float before = zombie.getHealth();
            CounterpartQuest.reflect(p, h.getLevel().damageSources().mobAttack(zombie), 10);
            h.assertTrue(zombie.getHealth() == before, "no charm, no reflection");
            p.setItemInHand(InteractionHand.OFF_HAND, CounterpartQuest.charm(p.getGameProfile().getName(), State.HELPED));
            CounterpartQuest.reflect(p, h.getLevel().damageSources().mobAttack(zombie), 10);
            h.assertTrue(zombie.getHealth() < before, "the charm in the offhand turns part of the hit back");
            zombie.discard();
        } finally {
            cleanUp(h, p);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void rumoursSharpenAndStop(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            h.assertTrue(CounterpartQuest.rumour(p, p.blockPosition()) == null, "no counterpart, no rumour");
            var r = CounterpartQuest.wake(p);
            String first = CounterpartQuest.rumour(p, p.blockPosition());
            h.assertTrue(first != null && r.precision == 1, "a rumour, and the next will be sharper");
            for (int i = 0; i < 5; i++) CounterpartQuest.rumour(p, p.blockPosition());
            h.assertTrue(r.precision == CounterpartRules.MAX_PRECISION, "precision tops out");
            r.state = State.HELPED;
            h.assertTrue(CounterpartQuest.rumour(p, p.blockPosition()) == null, "once it's over, no more rumours");
        } finally {
            cleanUp(h, p);
        }
        h.succeed();
    }
}
