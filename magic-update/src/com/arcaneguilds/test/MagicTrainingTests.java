package com.arcaneguilds.test;

import com.arcaneguilds.magic.MagicTraining;
import com.arcaneguilds.magic.Element;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicType;
import com.arcaneguilds.magic.Spells;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.Requests;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class MagicTrainingTests {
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
        Requests.showBoard(player);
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
        helper.assertTrue(Math.abs(initialHealth - target.getHealth() - 3.06f) < 0.001f,
            "Level 2 should deal 2% extra damage with the untrained water jet");
        helper.succeed();
    }

    private static ServerPlayer survivalPlayer(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        var profile = new GameProfile(UUID.randomUUID(), "magic-test-player");
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var player = new ServerPlayer(server, level, profile, cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }
}
