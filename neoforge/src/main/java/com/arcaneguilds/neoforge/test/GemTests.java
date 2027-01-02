package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.gem.GemData;
import com.arcaneguilds.gem.GemGood;
import com.arcaneguilds.gem.GemRules;
import com.arcaneguilds.gem.Gems;
import com.arcaneguilds.gem.Homes;
import com.arcaneguilds.gem.Wayfarer;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.pet.PetKind;
import com.arcaneguilds.pet.Pets;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Gems: paid once per order, spent once per click, and nothing they buy works against another player. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class GemTests {
    private static void console(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), cmd);
    }

    private static void type(ServerPlayer p, String cmd, int level) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(level), cmd);
    }

    private static long gems(ServerPlayer p) {
        return Gems.balance(p.server, p.getUUID());
    }

    @GameTest(template = "empty", batch = "gem_1")
    public static void anOrderPaysOnceAndIsRefundedOnce(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        String id = p.getUUID().toString(), order = "t" + System.nanoTime();
        type(p, "gems give " + id + " 500", 2);
        h.assertTrue(gems(p) == 0, "ordinary staff can't make gems");
        console(p, "gems give " + id + " 500 " + order);
        console(p, "gems give " + id + " 500 " + order);
        h.assertTrue(gems(p) == 500, "the same order pays once, not " + gems(p));
        console(p, "gems give " + id.replace("-", "") + " 100");
        console(p, "gems give " + p.getGameProfile().getName() + " 100");
        console(p, "gems give nobody_by_this_name 100");
        h.assertTrue(gems(p) == 700, "ids without dashes and names work too");
        Gems.act(p, "buy|cat|700");
        console(p, "gems refund " + order);
        console(p, "gems refund " + order);
        h.assertTrue(gems(p) == -300, "a refund of spent gems leaves a debt, once");
        Gems.act(p, "buy|sprout|-300");
        h.assertFalse(Pets.owns(p.server, p.getUUID(), PetKind.SPROUT), "and a debt buys nothing");
        console(p, "gems give " + id + " 500 " + order);
        h.assertTrue(gems(p) == -300, "a refunded order can't be paid out again");

        var reg = p.registryAccess();
        var saved = GemData.get(p.server).save(new CompoundTag(), reg);
        var again = GemData.load(saved, reg).save(new CompoundTag(), reg);
        h.assertTrue(saved.getList("people", 10).size() == again.getList("people", 10).size() && again.toString().contains(order), "balances and orders are saved");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "gem_2")
    public static void theShopChargesOnlyForWhatItGives(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        Gems.act(p, "buy|cat|0");
        h.assertTrue(gems(p) == 0 && !Pets.owns(p.server, p.getUUID(), PetKind.CAT), "nothing without gems");
        Gems.give(p.server, p.getUUID(), 5000, "", "test");
        Gems.act(p, "buy|cat|5000");
        Gems.act(p, "buy|cat|5000");
        Gems.act(p, "buy|cat|4500");
        h.assertTrue(gems(p) == 4500 && Pets.owns(p.server, p.getUUID(), PetKind.CAT), "one pet, paid once");
        for (String bad : new String[]{"", "buy", "buy|", "buy|cat", "buy|cat|x", "buy|key|4500", "buy|fox|-1", "|||", "lacrima"}) Gems.act(p, bad);
        h.assertTrue(gems(p) == 4500 && !p.getInventory().contains(ModRegistry.WAYFARERS_LACRIMA.get().getDefaultInstance()), "nonsense buys nothing");
        Gems.act(p, "buy|welcome|4500");
        Gems.act(p, "buy|festival|4500");
        h.assertTrue(gems(p) == 4500, "no guild and no town: no charge");
        int homes = Homes.allowed(p);
        for (int i = 0; i < 4; i++) Gems.act(p, "buy|home|" + gems(p));
        h.assertTrue(gems(p) == 3600 && Homes.allowed(p) == homes + GemRules.EXTRA_HOMES, "three extra homes and no more");

        var gd = GuildData.get(p.server);
        var guild = gd.create("Gems" + System.nanoTime() % 100000, p.getUUID());
        type(p, "guildhall welcome Hello", 0);
        h.assertTrue(guild.welcome.isEmpty(), "not before it is bought");
        Gems.act(p, "buy|welcome|" + gems(p));
        Gems.act(p, "buy|music|" + gems(p));
        type(p, "guildhall welcome §cHello all", 0);
        type(p, "guildhall music cat", 0);
        type(p, "guildhall music ../x", 0);
        h.assertTrue(guild.welcome.equals("Hello all") && guild.music.equals("cat") && gems(p) == 2350, "bought once for the guild, set by its leader");
        var copy = GuildData.load(gd.save(new CompoundTag(), p.registryAccess()), p.registryAccess()).byName(guild.name);
        h.assertTrue(copy.perks.equals(guild.perks) && copy.welcome.equals("Hello all") && copy.music.equals("cat"), "and kept");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "gem_3", timeoutTicks = 200)
    public static void homeAfterAWarmUpAndNotFromAFight(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setOnGround(true);
        type(p, "sethome", 0);
        var home = p.position();
        type(p, "sethome b!d", 0);
        type(p, "sethome two", 0);
        type(p, "sethome three", 0);
        type(p, "home three", 0);
        var away = home.add(3, 0, 0);
        p.teleportTo(away.x, away.y, away.z);
        type(p, "home home", 0);
        h.runAfterDelay(30, () -> h.assertTrue(p.position().distanceTo(away) < .7, "three seconds of standing still first"));
        h.runAfterDelay(70, () -> {
            h.assertTrue(p.position().distanceTo(home) < .7, "home, and the third home was one too many for a D-Class Mage");
            p.teleportTo(away.x, away.y, away.z);
            String wait = com.arcaneguilds.world.edolas.EdolasSpawn.refusal(p);
            h.assertTrue(wait != null && wait.contains("teleport again in"), "the wait every teleport shares, was: " + wait);
            com.arcaneguilds.world.edolas.EdolasSpawn.clearTimers(p);
            type(p, "home home", 0);
        });
        h.runAfterDelay(80, () -> p.teleportTo(away.x + 2, away.y, away.z));
        h.runAfterDelay(150, () -> {
            h.assertTrue(p.position().distanceTo(home) > 3, "walking off stops it");
            type(p, "delhome home", 0);
            type(p, "home home", 0);
            h.succeed();
        });
    }

    /** The homes a player had in FTB Essentials, as that mod writes them. */
    static CompoundTag oldHomes(net.minecraft.core.BlockPos at) {
        var all = new CompoundTag();
        String[][] homes = {{"home", "minecraft:overworld"}, {"My Base", "minecraft:overworld"}, {"three", "minecraft:overworld"}, {"fort", "minecraft:the_nether"}};
        for (String[] n : homes) {
            var t = new CompoundTag();
            t.putString("dim", n[1]);
            t.putInt("x", at.getX());
            t.putInt("y", at.getY());
            t.putInt("z", at.getZ());
            t.putFloat("yRot", 90);
            all.put(n[0], t);
        }
        return all;
    }

    @GameTest(template = "empty", batch = "gem_3", timeoutTicks = 200)
    public static void homesFromFtbEssentialsComeOnce(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setOnGround(true);
        com.arcaneguilds.world.edolas.EdolasSpawn.clearTimers(p);
        type(p, "sethome", 0);
        var at = h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        h.getLevel().setBlockAndUpdate(at.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        h.getLevel().setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState());
        Homes.bring(p, new CompoundTag());                          // nothing there yet doesn't use up the one time
        Homes.bring(p, oldHomes(at));
        h.assertTrue(java.util.Set.copyOf(names(p)).equals(java.util.Set.of("home", "my_base", "home_2", "three")),
                "all but the one in the Nether, beside their own, was: " + names(p));
        type(p, "sethome five", 0);
        h.assertTrue(names(p).size() == 4, "no new one while they have more than they may");
        type(p, "delhome three", 0);
        Homes.bring(p, oldHomes(at));
        h.assertTrue(names(p).size() == 3, "and a deleted one stays deleted, was: " + names(p));
        type(p, "home my_base", 0);
        h.runAfterDelay(80, () -> {
            h.assertTrue(p.position().distanceTo(new Vec3(at.getX() + .5, at.getY() + .5, at.getZ() + .5)) < .1, "on top of the slab, was " + p.position());
            h.succeed();
        });
    }

    /** The names of a player's homes, as they are saved. */
    static java.util.List<String> names(ServerPlayer p) {
        var saved = GemData.get(p.server).save(new CompoundTag(), p.registryAccess());
        for (var t : saved.getList("people", 10)) {
            var e = (CompoundTag) t;
            if (e.getUUID("id").equals(p.getUUID())) return e.getList("homes", 10).stream().map(o -> ((CompoundTag) o).getString("name")).toList();
        }
        return java.util.List.of();
    }

    @GameTest(template = "empty", batch = "gem_3", timeoutTicks = 100)
    public static void tenTriesToGoHomeKick(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setOnGround(true);
        com.arcaneguilds.world.edolas.EdolasSpawn.clearTimers(p);
        type(p, "sethome", 0);
        for (int i = 0; i < 9; i++) type(p, "home home", 0);
        h.assertTrue(p.server.getPlayerList().getPlayer(p.getUUID()) == p, "nine tries are allowed");
        type(p, "home home", 0);
        h.runAfterDelay(5, () -> {
            h.assertTrue(p.hasDisconnected(), "the tenth kicks, as with every teleport");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "gem_4", timeoutTicks = 500)
    public static void theLacrimaGoesOutAgainstPlayers(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var other = MagicTrainingTests.survivalPlayer(h);
        Gems.give(p.server, p.getUUID(), 1000, "", "test");
        Gems.act(p, "buy|lacrima|1000");
        h.assertTrue(gems(p) == 1000 && !Wayfarer.owner(p), "not for sale until staff say so");
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), "gems lacrima on");
        Gems.act(p, "buy|lacrima|1000");
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), "gems lacrima off");
        h.runAfterDelay(2, () -> {
            h.assertTrue(Wayfarer.lit(p) && Wayfarer.mana(p) == GemRules.MANA && Wayfarer.mana(other) == 1, "it shines for its owner");
            h.assertTrue(p.hasEffect(MobEffects.NIGHT_VISION) && Math.abs(p.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER) - .7) < 1e-6
                    && p.getAttributeValue(Attributes.OXYGEN_BONUS) == 1, "sight, soft falls and a long breath");
            // somebody else holding it gets nothing, and neither does its owner without it
            other.getInventory().setItem(0, p.getInventory().getItem(slot(p)).copy());
            Wayfarer.hurt(p, other.damageSources().playerAttack(other));
            h.assertTrue(!Wayfarer.lit(p) && Wayfarer.mana(p) == 1 && !p.hasEffect(MobEffects.NIGHT_VISION)
                    && p.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER) == 1, "one blow from a player puts all of it out");
            dev.architectury.event.events.common.PlayerEvent.PLAYER_QUIT.invoker().quit(p);        // out and in again doesn't help
        });
        h.runAfterDelay(GemRules.PVP_TICKS - 20, () -> h.assertFalse(Wayfarer.lit(p) || Wayfarer.lit(other), "still dark"));
        h.runAfterDelay(GemRules.PVP_TICKS + 10, () -> {
            h.assertTrue(Wayfarer.lit(p) && !Wayfarer.lit(other), "back after fifteen seconds, for its owner only");
            Wayfarer.died(p);
            h.assertTrue(slot(p) < 0, "taken out of the bag before the death drops");
        });
        h.runAfterDelay(GemRules.PVP_TICKS + 14, () -> {
            h.assertFalse(Wayfarer.lit(p), "dark while it isn't carried");
            Gems.act(p, "lacrima");
            Gems.act(p, "lacrima");
            int n = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(ModRegistry.WAYFARERS_LACRIMA.get())) n++;
            h.assertTrue(n == 1, "a lost one comes back free, once");
            h.succeed();
        });
    }

    private static int slot(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(ModRegistry.WAYFARERS_LACRIMA.get())) return i;
        return -1;
    }
}
