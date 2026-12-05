package com.arcaneguilds.test;

import com.arcaneguilds.magic.MagicTraining;
import com.arcaneguilds.magic.IceWallCharge;
import com.arcaneguilds.magic.Element;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicType;
import com.arcaneguilds.magic.Spells;
import com.arcaneguilds.magic.Waylight;
import com.arcaneguilds.guild.DefenseRequests;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.Requests;
import com.arcaneguilds.guild.SilverContracts;
import com.arcaneguilds.network.ModNetwork.SyncMagic;
import com.arcaneguilds.registry.ModRegistry;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class MagicTrainingTests {
    @GameTest(template = "empty")
    public static void halfChargedKeyboardWall(GameTestHelper helper) {
        checkWall(helper, false, 12, 5, 3, 5);
    }

    @GameTest(template = "empty")
    public static void tapFrostStaffWall(GameTestHelper helper) {
        checkWall(helper, true, 0, 3, 2, 3);
    }

    @GameTest(template = "empty")
    public static void fullFrostStaffWall(GameTestHelper helper) {
        checkWall(helper, true, 26, 7, 4, 7);
    }

    private static void checkWall(GameTestHelper helper, boolean staff, int hold, int width, int height, int reach) {
        var player = survivalPlayer(helper);
        var data = player.getData(ModRegistry.MAGIC);
        data.choose(staff ? MagicType.HOLDER : MagicType.CASTER, Element.ICE);
        var base = helper.absolutePos(new BlockPos(4, 12, 1));
        player.moveTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, 0, 0);
        player.setNoGravity(true);
        if (staff) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistry.FROST_STAFF.get()));
            player.setShiftKeyDown(true);
            player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            IceWallCharge.release(player, false);
        } else {
            Spells.cast(player, 1);
        }
        float mana = data.mana();
        Runnable release = () -> {
            var center = base.relative(player.getDirection(), reach);
            helper.assertTrue(helper.getLevel().getBlockState(center).isAir(), "Wall appeared before release");
            if (staff) player.releaseUsingItem();
            else IceWallCharge.release(player, false);
            var side = player.getDirection().getClockWise();
            var edge = center.relative(side, width / 2);
            for (int x = -width / 2; x <= width / 2; x++) {
                for (int y = 0; y < height; y++) {
                    helper.assertTrue(helper.getLevel().getBlockState(center.relative(side, x).above(y)).is(ModRegistry.SHAPED_ICE.get()),
                        "Missing charged wall block at stage " + hold + " x=" + x + " y=" + y);
                }
            }
            helper.assertTrue(helper.getLevel().getBlockState(edge.relative(side)).isAir()
                && helper.getLevel().getBlockState(center.above(height)).isAir(), "Wall exceeded charged dimensions");
            if (staff) helper.assertTrue(helper.getLevel().getBlockState(edge.relative(player.getDirection().getOpposite())).is(ModRegistry.SHAPED_ICE.get()), "Staff wall needs a corner");
            helper.assertTrue(Math.abs(data.mana() - (mana - (staff ? 30 : 24))) < 0.01, "Wrong mana cost");
            IceWallCharge.release(player, staff);
            helper.assertTrue(data.experience(1) == 1, "A wall release should train once");
            helper.succeed();
        };
        if (hold == 0) release.run();
        else helper.runAfterDelay(hold, release);
    }

    @GameTest(template = "empty")
    public static void adeptWaterCanPrepareHealingOnTerrain(GameTestHelper helper) {
        var mage = survivalPlayer(helper);
        var ally = survivalPlayer(helper);
        var guilds = GuildData.get(mage.server);
        guilds.addMember(guilds.create("Seal" + mage.getUUID(), mage.getUUID()), ally.getUUID());
        var data = mage.getData(ModRegistry.MAGIC);
        data.choose(MagicType.CASTER, Element.WATER);
        for (int i = 0; i < MagicData.ADEPT_XP; i++) data.study(0);
        var base = helper.absolutePos(new BlockPos(1, 14, 0));
        mage.moveTo(Vec3.atBottomCenterOf(base));
        mage.setNoGravity(true);
        var stone = base.offset(0, 1, 9);
        helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        mage.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(stone));
        Spells.cast(mage, 0);
        ally.moveTo(Vec3.atBottomCenterOf(base.offset(0, 0, 7)));
        ally.setHealth(6);
        Spells.cast(mage, 1);
        helper.assertTrue(ally.getHealth() == 9 && data.experience(0) == MagicData.ADEPT_XP,
            "A surface seal should heal a distant guildmate without farming primary training");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 140)
    public static void distantFireSealHitsAndExpires(GameTestHelper helper) {
        var mage = survivalPlayer(helper);
        var data = mage.getData(ModRegistry.MAGIC);
        data.choose(MagicType.CASTER, Element.FIRE);
        var base = helper.absolutePos(new BlockPos(1, 14, 1));
        mage.moveTo(Vec3.atBottomCenterOf(base));
        mage.setNoGravity(true);
        var target = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 14, 10));
        target.setNoGravity(true);
        Vec3 marked = target.position();
        mage.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition().subtract(0, 0.25, 0));
        Spells.cast(mage, 0);
        helper.assertTrue(data.experience(0) == 1, "Primary spell missed the seal target");
        target.setDeltaMovement(Vec3.ZERO);
        helper.runAfterDelay(16, () -> {
            target.moveTo(marked);
            target.setDeltaMovement(Vec3.ZERO);
            target.clearFire();
            float hp = target.getHealth();
            Spells.cast(mage, 1);
            helper.assertTrue(target.getHealth() < hp && target.isOnFire(), "Distant seal should erupt outside local burst range");
            helper.runAfterDelay(14, () -> {
                target.moveTo(marked);
                target.setHealth(target.getMaxHealth());
                target.clearFire();
                Spells.cast(mage, 0);
                helper.assertTrue(target.getHealth() < target.getMaxHealth(), "Second primary must create a fresh seal");
                target.setDeltaMovement(Vec3.ZERO);
                target.clearFire();
                helper.runAfterDelay(101, () -> {
                    target.moveTo(marked);
                    float before = target.getHealth();
                    Spells.cast(mage, 1);
                    helper.assertTrue(!target.isOnFire() && target.getHealth() == before, "Expired seal should not erupt");
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty")
    public static void legacyTrainingAndCooldownsRoundTrip(GameTestHelper helper) {
        CompoundTag legacy = new CompoundTag();
        legacy.putString("type", "HOLDER");
        legacy.putString("element", "ICE");
        legacy.putFloat("mana", 74);
        legacy.putFloat("max_mana", 120);
        MagicData data = MagicData.CODEC.parse(NbtOps.INSTANCE, legacy).getOrThrow();
        helper.assertTrue(data.type() == MagicType.HOLDER && data.element() == Element.ICE, "Existing choice changed");
        helper.assertTrue(data.mana() == 74 && data.maxMana() == 120 && data.tier(0) == 0, "Older magic data changed");
        for (int i = 0; i < MagicData.ADEPT_XP; i++) {
            data.study(0);
        }
        data.startCooldown(0, 500, 20);
        var encoded = MagicData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        MagicData loaded = MagicData.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        helper.assertTrue(loaded.tier(0) == 1 && loaded.tier(1) == 0, "Mastery did not persist by slot");
        helper.assertTrue(loaded.cooldownLeft(0, 510) == 10, "Cooldown did not persist");
        loaded.reset();
        helper.assertTrue(!loaded.hasChosen() && loaded.experience(0) == 0, "Reset retained old mastery");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void effectiveCastTrainsAndMissDoesNot(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper);
        player.setNoGravity(true);
        MagicData data = player.getData(ModRegistry.MAGIC);
        data.choose(MagicType.CASTER, Element.FIRE);
        Vec3 from = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 1, 0)));
        player.moveTo(from.x, from.y, from.z, 0, 0);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, from.add(0, 10, 0));
        Spells.cast(player, 0);
        helper.assertTrue(data.experience(0) == 0 && data.mana() < data.maxMana(), "A miss should spend mana without training");
        helper.runAfterDelay(16, () -> {
            var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 1, 4));
            player.lookAt(EntityAnchorArgument.Anchor.EYES, zombie.getEyePosition().subtract(0, 0.3, 0));
            Spells.cast(player, 0);
            helper.assertTrue(data.experience(0) == 1 && data.experience(1) == 0, "A successful ray should train the first spell");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void holderChargeCancelsWhenStaffLeavesMainHand(GameTestHelper helper) {
        ServerPlayer player = survivalPlayer(helper);
        MagicData data = player.getData(ModRegistry.MAGIC);
        data.choose(MagicType.HOLDER, Element.FIRE);
        ItemStack staff = new ItemStack(ModRegistry.EMBER_STAFF.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        Spells.cast(player, 1);
        helper.assertTrue(data.mana() == data.maxMana(), "Charging should preserve mana until the spell fires");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, staff);
        MagicTraining.onTick(new PlayerTickEvent.Post(player));
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(data.mana() == data.maxMana() && data.experience(1) == 0, "Interrupted spell trained or spent mana");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void guildRewardsSyncToWalletOnce(GameTestHelper helper) {
        var player = survivalPlayer(helper);
        var data = player.getData(ModRegistry.MAGIC);
        data.choose(MagicType.HOLDER, Element.ICE);
        GuildData.get(player.server).create("Wallet-" + player.getUUID(), player.getUUID());
        var board = helper.absolutePos(new BlockPos(1, 1, 1));
        openBoard(player, board);
        var jobs = Requests.jobsFor(Requests.today(player));
        int balance = 0;
        for (int slot = 0; slot < 2; slot++) {
            var job = jobs.get(slot);
            helper.assertTrue(Requests.turnIn(player, slot) != null && data.jewel() == balance,
                "An incomplete request paid Jewel");
            player.getInventory().add(new ItemStack(job.item(), job.count()));
            helper.assertTrue(Requests.turnIn(player, slot) == null, "A completed job was rejected");
            balance += job.emeralds();
            helper.assertTrue(Requests.turnIn(player, slot) != null && data.jewel() == balance,
                "Wallet should credit each completed job exactly once");
        }
        var buffer = Unpooled.buffer();
        try {
            SyncMagic.CODEC.encode(buffer, SyncMagic.from(data));
            var displayed = SyncMagic.CODEC.decode(buffer);
            helper.assertTrue(displayed.jewel() == balance && displayed.training() == 4 && displayed.maxMana() == 104
                && displayed.mana() == data.mana() && displayed.magicType() == MagicType.HOLDER.ordinal()
                && displayed.element() == Element.ICE.ordinal(), "HUD packet must match the player's saved stats");
        } finally {
            buffer.release();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mageLevelIncreasesActualSpellDamage(GameTestHelper helper) {
        var player = survivalPlayer(helper);
        var data = player.getData(ModRegistry.MAGIC);
        data.choose(MagicType.CASTER, Element.WATER);
        for (int i = 0; i < 8; i++) {
            data.study(1);
        }
        Vec3 from = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 1, 0)));
        player.moveTo(from.x, from.y, from.z, 0, 0);
        var target = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(0, 1, 4));
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition().subtract(0, 0.3, 0));
        float initialHealth = target.getHealth();
        Spells.cast(player, 0);
        helper.assertTrue(Math.abs(initialHealth - target.getHealth() - 3.24f) < 0.001f,
            "Level 2 should deal 8% extra damage with the untrained water jet");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void masterHolderPowerScalesPiercingHits(GameTestHelper helper) {
        var player = survivalPlayer(helper);
        var data = player.getData(ModRegistry.MAGIC);
        data.choose(MagicType.HOLDER, Element.FIRE);
        for (int i = 0; i < MagicData.MASTER_XP; i++) {
            data.study(0);
            data.study(1);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistry.EMBER_STAFF.get()));
        Vec3 from = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 1, 0)));
        player.moveTo(from.x, from.y, from.z, 0, 0);
        var first = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(0, 1, 2));
        var second = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(0, 1, 4));
        player.lookAt(EntityAnchorArgument.Anchor.EYES, second.getEyePosition().subtract(0, 0.15, 0));
        Spells.cast(player, 0);
        for (var target : java.util.List.of(first, second)) {
            helper.assertTrue(Math.abs(target.getMaxHealth() - target.getHealth() - 10.32f) < 0.001f,
                "Each pierced enemy should take the Master base of 6 scaled by 172 Power");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void waterAndIceChainExtendsSlow(GameTestHelper helper) {
        checkChain(helper, Element.WATER, Element.ICE, 12, true);
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void waterAndIceWindowExpires(GameTestHelper helper) {
        checkChain(helper, Element.WATER, Element.ICE, 60, false);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void windAndFireChainAddsKnockback(GameTestHelper helper) {
        checkChain(helper, Element.WIND, Element.FIRE, 12, true);
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void expiredWindDoesNotBoostFire(GameTestHelper helper) {
        checkChain(helper, Element.WIND, Element.FIRE, 60, false);
    }

    private static void checkChain(GameTestHelper helper, Element setup, Element finish, int delay, boolean expected) {
        var first = survivalPlayer(helper);
        var second = survivalPlayer(helper);
        var guilds = GuildData.get(first.server);
        guilds.addMember(guilds.create("Chain" + first.getUUID(), first.getUUID()), second.getUUID());
        first.getData(ModRegistry.MAGIC).choose(MagicType.CASTER, setup);
        second.getData(ModRegistry.MAGIC).choose(MagicType.CASTER, finish);
        var origin = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 1, 0)));
        first.setNoGravity(true);
        second.setNoGravity(true);
        first.moveTo(origin);
        second.moveTo(origin.add(1, 0, 0));
        var target = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(0, 1, 4));
        var start = target.position();
        target.setNoGravity(true);
        first.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition().subtract(0, 0.25, 0));
        Spells.cast(first, 0);
        helper.assertTrue(first.getData(ModRegistry.MAGIC).experience(0) == 1, "Setup spell should hit");
        target.setDeltaMovement(Vec3.ZERO);
        helper.runAfterDelay(delay, () -> {
            target.moveTo(start);
            target.setDeltaMovement(Vec3.ZERO);
            second.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition().subtract(0, 0.25, 0));
            Spells.cast(second, 0);
            helper.assertTrue(second.getData(ModRegistry.MAGIC).experience(0) == 1, "Finisher should hit");
            if (finish == Element.ICE) {
                var slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                helper.assertTrue(slow != null && slow.getDuration() == (expected ? 40 : 20),
                    "Only active Soaked should extend the slow");
            } else {
                helper.assertTrue((target.getDeltaMovement().horizontalDistance() > 0.8) == expected,
                    "Only active Windborne should add the Fire knockback");
            }
            if (expected) {
                String key = finish == Element.ICE ? "arcaneguilds.soaked_until" : "arcaneguilds.windborne_until";
                helper.assertTrue(!target.getPersistentData().contains(key), "Finisher should consume the setup");
            }
            helper.succeed();
        });
    }

    private static ServerPlayer survivalPlayer(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        UUID id = UUID.randomUUID();
        var profile = new GameProfile(id, "Mage" + id.toString().substring(0, 8));
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var player = new ServerPlayer(server, level, profile, cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    @GameTest(template = "empty", batch = "board-defense", timeoutTicks = 400)
    public static void coOpDefenseAndSilverContract(GameTestHelper helper) {
        var leader = survivalPlayer(helper);
        var ally = survivalPlayer(helper);
        var leaderData = leader.getData(ModRegistry.MAGIC);
        var allyData = ally.getData(ModRegistry.MAGIC);
        leaderData.choose(MagicType.HOLDER, Element.ICE);
        allyData.choose(MagicType.CASTER, Element.WATER);
        GuildData guilds = GuildData.get(leader.server);
        var guild = guilds.create("Defense-" + leader.getUUID(), leader.getUUID());
        guilds.addMember(guild, ally.getUUID());
        var board = helper.absolutePos(new BlockPos(3, 1, 3));
        var level = helper.getLevel();
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                level.setBlockAndUpdate(board.offset(x, -1, z), Blocks.STONE.defaultBlockState());
            }
        }
        openBoard(leader, board);
        openBoard(ally, board);
        helper.assertTrue(SilverContracts.buy(leader) != null, "Contract opened before a successful defense");
        helper.assertTrue(DefenseRequests.join(leader) == null && DefenseRequests.join(ally) == null, "Guildmates could not form a party");
        helper.runAfterDelay(205, () -> {
            var raiders = level.getEntitiesOfClass(Mob.class, new AABB(board).inflate(16),
                mob -> mob.getTags().contains("arcaneguilds.defense_mob"));
            helper.assertTrue(raiders.size() == 3, "A two-mage defense should spawn three raiders");
            raiders.forEach(mob -> mob.setNoAi(true));
            helper.runAfterDelay(45, () -> {
                raiders.forEach(mob -> mob.hurt(leader.damageSources().playerAttack(leader), 100f));
                helper.runAfterDelay(2, () -> {
                    helper.assertTrue(leaderData.hasCompletedDefense() && allyData.hasCompletedDefense()
                        && leaderData.jewel() == 12 && allyData.jewel() == 12 && guild.fame == 2,
                        "Both participating guildmates should earn credit and Jewel exactly once");
                    helper.assertTrue(DefenseRequests.join(leader) != null, "Defense could be claimed again the same day");
                    helper.assertTrue(SilverContracts.buy(ally) != null, "Caster could sign the Holder contract");
                    helper.assertTrue(SilverContracts.buy(leader) == null && leaderData.jewel() == 0
                        && leaderData.hasSilverContract(), "Holder should be able to spend Jewel on the key");
                    helper.assertTrue(SilverContracts.buy(leader) != null, "The board sold a duplicate key");
                    leader.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistry.SILVER_STAR_KEY.get()));
                    float mana = leaderData.mana();
                    helper.assertTrue(Waylight.summon(leader) && leaderData.mana() == mana - Waylight.MANA,
                        "The key did not summon Waylight and spend mana");
                    helper.assertTrue(ally.hasEffect(MobEffects.NIGHT_VISION), "Waylight did not help a nearby guildmate");
                    helper.assertTrue(!Waylight.summon(leader), "Waylight could be cast twice during cooldown");
                    var saved = MagicData.CODEC.encodeStart(NbtOps.INSTANCE, leaderData).getOrThrow();
                    var loaded = MagicData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
                    helper.assertTrue(loaded.hasSilverContract() && loaded.hasCompletedDefense()
                        && loaded.silverCooldownLeft(leader.server.overworld().getGameTime()) > 0,
                        "Defense, contract, or summon cooldown was lost on reload");
                    helper.succeed();
                });
            });
        });
    }

    private static void openBoard(ServerPlayer player, BlockPos board) {
        player.serverLevel().setBlockAndUpdate(board, ModRegistry.REQUEST_BOARD.get().defaultBlockState());
        player.moveTo(Vec3.atBottomCenterOf(board.north()));
        player.setNoGravity(true);
        Requests.showBoard(player, board);
    }
}
