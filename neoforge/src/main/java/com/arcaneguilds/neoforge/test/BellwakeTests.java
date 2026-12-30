package com.arcaneguilds.neoforge.test;
import com.arcaneguilds.port.Bellwake;

import com.arcaneguilds.core.platform.PlayerStore;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.GuildData.Guild;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.neoforge.test.MagicTrainingTests;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class BellwakeTests {
    private static void port(ServerPlayer p, String action) {
        com.arcaneguilds.world.edolas.EdolasSpawn.clearTimers(p);  // these tests hop faster than the teleport rules allow
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), ("port " + action).strip());
    }

    private static void at(ServerPlayer p, BlockPos pos) {
        p.teleportTo(p.serverLevel(), pos.getX()+0.5, pos.getY(), pos.getZ()+0.5, 0, 0);
    }

    private static void use(ServerPlayer p, BlockPos pos) {
        p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static Guild create(GameTestHelper h, ServerPlayer p) {
        var data = GuildData.get(p.server);
        var g = data.create("Crew" + p.getStringUUID().substring(0,8),p.getUUID());
        port(p,"");
        h.assertTrue(p.level().dimension() == Bellwake.SEA, "First /port must take the player to Bellwake");
        return g;
    }

    @GameTest(template="empty", batch="bellwake", timeoutTicks=300)
    public static void crewSharesJobsAndBuildsHall(GameTestHelper h) {
        var ice = MagicTrainingTests.survivalPlayer(h);
        var fire = MagicTrainingTests.survivalPlayer(h);
        var g = create(h,ice);
        var data = GuildData.get(ice.server);
        data.addMember(g, fire.getUUID());
        port(fire,"");
        var sea = ice.serverLevel();
        var base = Bellwake.origin(g);
        var desk = base.offset(29,1,-6);
        var barrel = base.offset(39,5,-9);
        h.assertTrue(sea.getBlockState(base.offset(0,1,-5)).is(Blocks.LECTERN)
            && sea.getBlockState(desk).is(Blocks.LECTERN) && sea.getBlockState(barrel).is(Blocks.BARREL)
            && sea.getBlockState(base.offset(14,1,10)).is(Blocks.BELL), "The hall, market and manor must generate");
        port(ice,"retrieval"); port(fire,"join");
        at(fire,barrel.west()); use(fire,barrel);
        h.assertTrue(g.port.getString("phase").equals("outbound"),"The clue must be found first");
        at(ice,desk.east()); use(ice,desk); use(fire,barrel);
        h.assertTrue(g.port.getString("phase").equals("return"),"One player can find the clue for the other");
        port(ice,""); port(ice,"deliver"); port(ice,"deliver");
        h.assertTrue(PlayerStore.INSTANCE.magic(ice).jewel()==Bellwake.RETRIEVAL_PAY && PlayerStore.INSTANCE.magic(fire).jewel()==0,
            "Only crew at the hall collect immediately and a duplicate report pays nothing");
        port(fire,""); port(fire,"board");
        h.assertTrue(PlayerStore.INSTANCE.magic(fire).jewel()==Bellwake.RETRIEVAL_PAY && Bellwake.group(g,"charted").contains(fire.getStringUUID()),
            "Visiting the hall must collect the pending reward exactly once");
        port(ice,"warden"); port(fire,"join");
        at(ice,base.offset(-43,1,8)); at(fire,base.offset(-46,1,7));
        // Teleported test players have no real clients to acknowledge the island chunks.
        // Keep the encounter loaded and wait for its server tick before testing combat.
        var island = new net.minecraft.world.level.ChunkPos(base.offset(-43, 1, 5));
        sea.setChunkForced(island.x, island.z, true);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(Bellwake.actor(sea,g) instanceof Husk,
            "The island must spawn the shared boss")).thenExecute(() -> {
            var boss = (Husk)Bellwake.actor(sea,g);
            boss.setNoAi(true);
            boss.moveTo(Vec3.atBottomCenterOf(base.offset(-43,1,5)));
            ice.lookAt(EntityAnchorArgument.Anchor.EYES, boss.getEyePosition());
            fire.lookAt(EntityAnchorArgument.Anchor.EYES, boss.getEyePosition());
            boss.hurt(ice.damageSources().playerAttack(ice),2);
            h.assertTrue(PlayerStore.INSTANCE.extra(boss).getInt("ward")==5,"Ordinary contacts open the ward");
            boss.hurt(fire.damageSources().playerAttack(fire),2);
            h.assertTrue(PlayerStore.INSTANCE.extra(boss).getInt("ward")==0,"A different crewmate should shatter the ward immediately");
            boss.hurt(ice.damageSources().playerAttack(ice),100);
            port(ice,""); port(fire,""); port(fire,"deliver"); port(ice,"vote beacon");
            h.assertTrue(g.port.getString("upgrade").isEmpty(),"One of two votes is insufficient");
            port(fire,"vote library"); port(fire,"vote beacon");
            h.assertTrue(sea.getBlockState(base.offset(10,10,-6)).is(Blocks.LIGHTNING_ROD)
                && PlayerStore.INSTANCE.magic(ice).jewel()==Bellwake.RETRIEVAL_PAY+Bellwake.WARDEN_PAY && PlayerStore.INSTANCE.magic(fire).jewel()==Bellwake.RETRIEVAL_PAY+Bellwake.WARDEN_PAY,
                "Both players should be paid and a majority should construct the beacon");
            var saved = GuildData.load(data.save(new CompoundTag(),sea.registryAccess()),sea.registryAccess()).of(ice.getUUID());
            h.assertTrue(saved.portId==g.portId && saved.port.getString("upgrade").equals("beacon"),"Guild ownership and upgrade must survive a save");
            port(ice,"home");
            h.assertTrue(ice.level().dimension()==h.getLevel().dimension(),"Return the player to their original dimension");
            sea.setChunkForced(island.x, island.z, false);
            h.succeed();
        });
    }

    @GameTest(template="empty", batch="bellwake", timeoutTicks=300)
    public static void fourMagesShareOneLedger(GameTestHelper h) {
        var caller = MagicTrainingTests.survivalPlayer(h);
        var g = create(h,caller);
        var base = Bellwake.origin(g);
        port(caller,"retrieval");
        var players = new java.util.ArrayList<ServerPlayer>();
        players.add(caller);
        for (int i=0; i<4; i++) {
            var mage = MagicTrainingTests.survivalPlayer(h);
            GuildData.get(caller.server).addMember(g,mage.getUUID());
            port(mage,""); port(mage,"join");
            players.add(mage);
        }
        h.assertTrue(Bellwake.group(g,"crew").size()==4 && !Bellwake.enlisted(players.get(4),g),
            "The fifth guildmate cannot take a place on the active four-person contract");
        var reader = players.get(1);
        var finder = players.get(2);
        var desk = base.offset(29,1,-6);
        var barrel = base.offset(39,5,-9);
        at(reader,desk.east()); use(reader,desk);
        at(finder,barrel.west()); use(finder,barrel);
        port(caller,"deliver");
        for (int i=0; i<players.size(); i++) {
            var mage = players.get(i);
            port(mage,"");
            var magic = PlayerStore.INSTANCE.magic(mage);
            h.assertTrue(magic.jewel()==(i<4 ? Bellwake.RETRIEVAL_PAY : 0),
                "Only the four enrolled mages share the Jewel and training");
        }
        h.succeed();
    }

    /** Runs {@code then} as soon as {@code ready} holds, checking each tick, or after {@code maxTicks} anyway. */
    private static void waitFor(GameTestHelper h, int maxTicks, java.util.function.BooleanSupplier ready, Runnable then) {
        h.runAfterDelay(1, () -> {
            if (ready.getAsBoolean() || maxTicks <= 1) then.run();
            else waitFor(h, maxTicks - 1, ready, then);
        });
    }

    @GameTest(template="empty", batch="bellwake", timeoutTicks=1100)
    public static void soloPilotAndWard(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).bind(com.arcaneguilds.magic.School.ICE_MAKE,0);
        var g = create(h,p);
        var sea = p.serverLevel();
        var base = Bellwake.origin(g);
        port(p,"escort"); at(p,base.offset(1,1,21));
        // Wait for the wharf chunk to load and the pilot to appear, not a fixed 20 ticks: the test server runs
        // ticks faster than chunks load from disk, so the wait is long in ticks.
        waitFor(h, 400, () -> Bellwake.actor(sea,g) instanceof Villager, () -> {
            h.assertTrue(Bellwake.actor(sea,g) instanceof Villager,"Meet the pilot at the wharf");
            var pilot = (Villager)Bellwake.actor(sea,g);
            at(p,base.offset(3,1,15));
            // Nor a fixed 40 ticks for the walk: on a busy machine the pilot needs more of them.
            waitFor(h, 200, () -> pilot.getZ()<base.getZ()+20, () -> {
                h.assertTrue(pilot.getZ()<base.getZ()+20,"Pilot should follow the player toward the market");
                var bell = base.offset(14,1,10);
                at(p,bell.south()); use(p,bell);
                h.assertTrue(!g.port.getString("phase").equals("return"),"Bell alone cannot complete an escort");
                pilot.moveTo(Vec3.atBottomCenterOf(bell.south(2))); use(p,bell);
                port(p,""); port(p,"deliver");
                h.assertTrue(PlayerStore.INSTANCE.magic(p).jewel()==Bellwake.ESCORT_PAY,"Solo escort reward");
                port(p,"warden"); at(p,base.offset(-43,1,8));
                sea.setChunkForced((base.getX()-43)>>4,(base.getZ()+5)>>4,true);
                // The warden is only visible once the island's chunk has loaded.
                waitFor(h, 400, () -> Bellwake.actor(sea,g) instanceof Husk, () -> {
                    h.assertTrue(Bellwake.actor(sea,g) instanceof Husk,"Solo warden should spawn: "+g.port+" at "+p.position()+" health "+p.getHealth());
                    var boss = (Husk)Bellwake.actor(sea,g);
                    boss.setNoAi(true);
                    float health = boss.getHealth();
                    for (int i=0; i<6; i++) {
                        int remaining=5-i;
                        h.runAfterDelay(i*18+1, () -> {
                            boss.hurt(p.damageSources().playerAttack(p),4);
                            h.assertTrue(PlayerStore.INSTANCE.extra(boss).getInt("ward")==remaining && boss.getHealth()==health,
                                "Spaced solo strikes should wear down one layer per hit");
                        });
                    }
                    h.runAfterDelay(110, () -> {
                        boss.hurt(p.damageSources().playerAttack(p),100);
                        port(p,""); port(p,"deliver"); port(p,"vote library");
                        h.assertTrue(PlayerStore.INSTANCE.magic(p).jewel()==Bellwake.ESCORT_PAY+Bellwake.WARDEN_PAY && sea.getBlockState(base.offset(-10,1,-7)).is(Blocks.LECTERN),
                            "Solo player should be able to finish the job and build the reading room");
                        h.succeed();
                    });
                });
            });
        });
    }
}
