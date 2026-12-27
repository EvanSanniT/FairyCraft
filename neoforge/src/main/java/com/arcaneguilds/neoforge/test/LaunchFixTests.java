package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.bounty.Bounties;
import com.arcaneguilds.bounty.BountyData;
import com.arcaneguilds.bounty.JewelBank;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.land.LandData;
import com.arcaneguilds.land.LandRules;
import com.arcaneguilds.law.Law;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.moderation.Moderation;
import com.arcaneguilds.quest.WorldEvents;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.UUID;

/** What the bug test before the public launch found (Dec 26 2026): each of these was broken once. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class LaunchFixTests {
    private static void run(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), cmd);
    }

    private static void staff(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), cmd);
    }

    private static String name() {
        return "Fix" + System.nanoTime() % 10_000_000;
    }

    private static void click(ServerPlayer p, Entity e) {
        p.connection.handleInteract(ServerboundInteractPacket.createInteractionPacket(e, false, InteractionHand.MAIN_HAND));
    }

    @GameTest(template = "empty", batch = "launch_land", timeoutTicks = 100)
    public static void strangersLeaveAGuildsThingsAlone(GameTestHelper h) {
        var level = h.getLevel();
        var guilds = GuildData.get(level.getServer());
        var land = LandData.get(level.getServer());
        var owner = CouncilTests.officer(h);
        var thief = CouncilTests.officer(h);
        run(owner, "guild create " + name());
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        var chunk = new ChunkPos(at);
        String key = Land.guildKey(guilds.of(owner.getUUID()));
        land.claim(LandRules.key(chunk.x, chunk.z), key, key);
        thief.moveTo(at.getCenter());
        thief.getInventory().clearContent();
        try {
            var stand = EntityType.ARMOR_STAND.create(level);
            stand.moveTo(at.getCenter());
            stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            level.addFreshEntity(stand);
            thief.connection.handleInteract(ServerboundInteractPacket.createInteractionPacket(stand, false, InteractionHand.MAIN_HAND, new Vec3(0, 1.2, 0)));
            h.assertTrue(stand.hasItemInSlot(EquipmentSlot.CHEST), "nobody strips an armour stand");
            var frame = new ItemFrame(level, at.above(), Direction.UP);
            frame.setItem(new ItemStack(Items.NETHERITE_INGOT));
            level.addFreshEntity(frame);
            var arrow = new Arrow(level, thief, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
            var shot = level.damageSources().arrow(arrow, thief);
            frame.hurt(shot, 1);
            stand.hurt(shot, 1);
            h.assertTrue(frame.getItem().is(Items.NETHERITE_INGOT) && !stand.isRemoved(), "or shoots at it, or at a frame");
            var cart = EntityType.CHEST_MINECART.create(level);
            cart.moveTo(at.getCenter());
            level.addFreshEntity(cart);
            click(thief, cart);
            h.assertTrue(thief.containerMenu == thief.inventoryMenu, "a chest cart stays shut");
            cart.hurt(shot, 100);
            h.assertFalse(cart.isRemoved(), "and whole");
            var horse = EntityType.HORSE.create(level);
            horse.setTamed(true);
            horse.setOwnerUUID(owner.getUUID());
            horse.moveTo(at.getCenter());
            level.addFreshEntity(horse);
            click(thief, horse);
            h.assertTrue(thief.getVehicle() == null, "nobody rides off on their horse");
            horse.setOwnerUUID(thief.getUUID());
            click(thief, horse);
            h.assertTrue(thief.getVehicle() == horse, "but on your own you do");
            thief.stopRiding();
            horse.setOwnerUUID(owner.getUUID());
            owner.moveTo(at.getCenter());
            click(owner, cart);
            h.assertTrue(owner.containerMenu != owner.inventoryMenu, "the guild opens its own cart");
            owner.closeContainer();
            for (Entity e : new Entity[]{stand, frame, cart, horse}) e.discard();
        } finally {
            land.release(key);
            guilds.disband(guilds.of(owner.getUUID()));
        }
        h.succeed();
    }

    private static void strike(ServerPlayer by, ServerPlayer at) {
        dev.architectury.event.events.common.EntityEvent.LIVING_HURT.invoker().hurt(at, at.damageSources().playerAttack(by), 1);
    }

    @GameTest(template = "empty", batch = "launch_law", timeoutTicks = 100)
    public static void yourOwnBountyIsNoLicenceToKill(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var bank = new HashMap<UUID, Long>();
        JewelBank.useTestBank(bank);
        Jewels.useTestBank(bank);
        var land = LandData.get(server);
        boolean pvp = land.pvpOutsideZones(), allowed = server.isPvpAllowed();
        land.setPvpOutsideZones(true);
        server.setPvpAllowed(true);
        try {
            var killer = CouncilTests.officer(h);
            var victim = CouncilTests.officer(h);
            var other = CouncilTests.officer(h);
            bank.put(killer.getUUID(), 300_000L);
            bank.put(other.getUUID(), 300_000L);
            h.assertTrue(Bounties.place(killer, victim, 200_000), "a bounty");
            strike(killer, victim);
            victim.die(victim.damageSources().playerAttack(killer));
            h.assertTrue(bank.get(killer.getUUID()) == 100_000L, "it isn't paid back to whoever placed it: " + bank);
            h.assertTrue(BountyData.get(server).total(victim.getUUID()) == 200_000L, "it stays up");
            h.assertTrue(Law.file(killer).bounty > 0, "and the killing was a crime");
            long crime = Law.file(killer).bounty;
            h.assertTrue(Bounties.place(other, victim, 250_000), "somebody else's bounty");
            victim.setHealth(victim.getMaxHealth());
            strike(killer, victim);
            victim.die(victim.damageSources().playerAttack(killer));
            h.assertTrue(bank.get(killer.getUUID()) == 350_000L, "is paid: " + bank);
            h.assertTrue(BountyData.get(server).total(victim.getUUID()) == 200_000L, "and only that one");
            h.assertTrue(Law.file(killer).bounty <= crime, "a hired hand breaks no law");
            Bounties.refund(server, victim.getUUID());
        } finally {
            land.setPvpOutsideZones(pvp);
            server.setPvpAllowed(allowed);
            JewelBank.useTestBank(null);
            Jewels.useTestBank(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "launch_duel", timeoutTicks = 100)
    public static void aDuelIsNoWayOutOfAFight(GameTestHelper h) {
        var a = CouncilTests.officer(h);
        var b = CouncilTests.officer(h);
        String challenge = "duel " + b.getGameProfile().getName();
        EdolasSpawn.hurt(a, a.damageSources().playerAttack(b));
        run(a, challenge);
        run(b, "duel accept");
        h.assertFalse(Duels.inDuel(a), "not right after a fight");
        EdolasSpawn.clearTimers(a);
        EdolasSpawn.clearTimers(b);
        a.setHealth(3);
        run(a, challenge);
        run(b, "duel accept");
        h.assertTrue(Duels.inDuel(a) && a.getHealth() == a.getMaxHealth(), "a calm mage duels, at full health");
        run(a, "duel cancel");
        h.assertTrue(!Duels.inDuel(a) && a.getHealth() == 3, "called off, the health goes back to what it was: " + a.getHealth());
        h.succeed();
    }

    @GameTest(template = "empty", batch = "launch_practice", timeoutTicks = 400)
    public static void practiceDecksAreLoadedInTheBackgroundAndUsedAgain(GameTestHelper h) {
        PracticeArena.clearAll();
        var a = MagicTrainingTests.survivalPlayer(h);
        a.moveTo(h.absolutePos(new BlockPos(1, 2, 1)).getCenter());
        EdolasSpawn.hurt(a, a.damageSources().playerAttack(CouncilTests.officer(h)));
        PracticeArena.enter(a, School.FIRE);
        h.assertTrue(PracticeArena.refusal(a) != null && !PracticeArena.active(a), "practice is no way out of a fight");
        EdolasSpawn.clearTimers(a);
        long before = System.nanoTime();
        PracticeArena.enter(a, School.FIRE);
        long ms = (System.nanoTime() - before) / 1_000_000;
        h.assertTrue(ms < 100, "asking for a deck doesn't hold up the server: " + ms + " ms");
        int[] x = {0};
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(PracticeArena.active(a) && PracticeArena.dummy(a) != null, "it opens once it is there"))
                .thenExecute(() -> {
                    x[0] = a.blockPosition().getX();
                    PracticeArena.leave(a);
                    var b = MagicTrainingTests.survivalPlayer(h);
                    EdolasSpawn.clearTimers(b);
                    PracticeArena.enter(b, School.FIRE);
                    h.assertTrue(PracticeArena.active(b) && b.blockPosition().getX() == x[0], "the next mage gets the same deck at once");
                    PracticeArena.leave(b);
                    PracticeArena.clearAll();
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = "launch_event", timeoutTicks = 400)
    public static void foesOnUnloadedLandArentBeaten(GameTestHelper h) {
        var server = h.getLevel().getServer();
        WorldEvents.stop(server, false);
        var p = CouncilTests.officer(h);
        if (p.level() != server.overworld()) {
            h.succeed();
            return;
        }
        h.assertTrue(WorldEvents.start(server, WorldEvents.Kind.DRAGON_SIGHTING, p), "an event");
        var foes = WorldEvents.foes();
        foes.getFirst().hurt(p.damageSources().playerAttack(p), 1);
        long jewel = Jewels.balance(p);
        for (var m : foes) m.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        h.runAfterDelay(60, () -> {
            h.assertTrue(WorldEvents.left() == foes.size() && WorldEvents.foes().isEmpty(), "they still count: " + WorldEvents.left() + " of " + foes.size());
            h.assertTrue(Jewels.balance(p) == jewel, "and nobody is paid for them");
            WorldEvents.stop(server, false);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "launch_guild", timeoutTicks = 100)
    public static void guildsAreRunByTheirMaster(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var guilds = GuildData.get(server);
        var master = CouncilTests.officer(h);
        var member = CouncilTests.officer(h);
        var guest = CouncilTests.officer(h);
        run(master, "guild create Fucker" + System.nanoTime() % 1000);
        h.assertTrue(guilds.of(master.getUUID()) == null, "not with that name");
        String name = name(), next = name();
        run(master, "guild create " + name);
        var g = guilds.of(master.getUUID());
        run(master, "guild invite " + member.getGameProfile().getName());
        run(member, "guild join " + name);
        h.assertTrue(guilds.sameGuild(master.getUUID(), member.getUUID()), "invited by the master");
        run(member, "guild invite " + guest.getGameProfile().getName());
        h.assertFalse(g.invited(guest.getUUID()), "a member invites nobody");
        var gone = UUID.randomUUID();
        guilds.addMember(g, gone);
        run(master, "guild kick " + gone.toString().substring(0, 8));
        h.assertFalse(g.members.contains(gone), "somebody who isn't online can be kicked");
        long land = LandRules.key(300_000, 300_000);
        LandData.get(server).claim(land, Land.guildKey(g), name);
        staff(master, "staff guild rename " + name + " " + next);
        h.assertTrue(guilds.byName(next) == g && guilds.byName(name) == null && g.name.equals(next), "staff give it another name");
        h.assertTrue(Land.guildKey(g).equals(LandData.get(server).owner(land)), "and its land stays its own");
        LandData.get(server).release(Land.guildKey(g));
        run(master, "guild disband");
        h.assertTrue(guilds.byName(next) == g, "asked once more first");
        run(master, "guild disband confirm");
        h.assertTrue(guilds.byName(next) == null, "gone");
        run(master, "guild create " + name());
        h.assertTrue(guilds.of(master.getUUID()) == null, "one new guild a day");
        run(guest, "guild create " + name);
        staff(guest, "staff guild remove " + name);
        h.assertTrue(guilds.of(guest.getUUID()) == null, "staff remove one");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "launch_names", timeoutTicks = 60)
    public static void aMadeUpNameIsAnsweredAtOnce(GameTestHelper h) {
        var p = CouncilTests.officer(h);
        var q = CouncilTests.officer(h);
        var data = Moderation.Data.get(p.server);
        int before = data.reports().size();
        long t = System.nanoTime();
        run(p, "report nobody_by_this_nam x");
        h.assertTrue(System.nanoTime() - t < 100_000_000L, "without asking Mojang");
        run(p, "report " + q.getGameProfile().getName() + " x");
        h.assertTrue(data.reports().size() == before, "and it counts as the report for this minute");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "launch_log", timeoutTicks = 200)
    public static void theBlockLogSeesBucketsDoorsAndChests(GameTestHelper h) {
        var level = h.getLevel();
        var p = CouncilTests.officer(h);
        BlockPos floor = h.absolutePos(new BlockPos(2, 1, 2)), door = floor.above(), chest = floor.offset(2, 0, 0), wet = floor.offset(0, 0, 3);
        for (var at : new BlockPos[]{floor, wet.below()}) level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(wet, Blocks.WATER.defaultBlockState());
        ((ChestBlockEntity) level.getBlockEntity(chest)).setItem(0, new ItemStack(Items.DIAMOND, 7));
        p.moveTo(chest.getCenter().add(0, 1, 0));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_DOOR));
        use(p, floor, Direction.UP);
        h.assertTrue(level.getBlockState(door.above()).is(Blocks.OAK_DOOR), "a door");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        use(p, wet.below(), Direction.UP);
        h.assertTrue(level.getBlockState(wet).is(Blocks.STONE), "a stone in the water");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(p, chest, Direction.UP);
        h.assertTrue(p.containerMenu != p.inventoryMenu, "a chest");
        p.containerMenu.quickMoveStack(p, 0);
        p.closeContainer();
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 7, "robbed");
        String who = p.getGameProfile().getName();
        h.runAfterDelay(3, () -> staff(p, "staff rollback " + who + " 1"));
        h.succeedWhen(() -> {
            h.assertTrue(level.getBlockState(wet).is(Blocks.WATER), "the water is back");
            h.assertTrue(level.getBlockState(door).isAir() && level.getBlockState(door.above()).isAir(), "both halves of the door are gone");
            h.assertTrue(((ChestBlockEntity) level.getBlockEntity(chest)).countItem(Items.DIAMOND) == 7, "the diamonds are back in the chest");
            h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 0, "and not in the thief's pocket as well");
        });
    }

    private static void use(ServerPlayer p, BlockPos on, Direction face) {
        p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(on.getCenter().relative(face, .5), face, on, false));
    }

    @GameTest(template = "empty", batch = "launch_jobs", timeoutTicks = 60)
    public static void guildJobsOutliveARestart(GameTestHelper h) {
        var p = CouncilTests.officer(h);
        var guilds = GuildData.get(p.server);
        com.arcaneguilds.guild.MagicRequests.onSpellCast(p, "fire");
        var saved = GuildData.load(guilds.save(new net.minecraft.nbt.CompoundTag(), h.getLevel().registryAccess()), h.getLevel().registryAccess());
        long day = com.arcaneguilds.guild.Requests.today(p);
        var job = com.arcaneguilds.guild.MagicRequests.jobsFor(day).getFirst();
        h.assertTrue(saved.jobs().current(p.getUUID(), day, job) == 1, "a cast is saved with the guilds");
        h.succeed();
    }
}
