package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.land.Land;
import com.arcaneguilds.land.LandData;
import com.arcaneguilds.land.LandRules;
import com.arcaneguilds.moderation.BlockLog;
import com.arcaneguilds.moderation.Moderation;
import com.arcaneguilds.moderation.ModerationRules;

import java.util.List;
import java.util.UUID;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Keeping a public server safe: mutes, the block log's rollback, and guild land closed to pistons and lava from outside. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class ModerationTests {
    private static void run(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack(), cmd);
    }

    @GameTest(template = "empty", batch = "moderation", timeoutTicks = 60)
    public static void muteStopsChatAndWhispersUntilLifted(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        String name = p.getGameProfile().getName();
        h.assertFalse(Moderation.blocksChat(p), "not muted yet");
        run(p, "staff mute " + name + " 1h spamming");
        h.assertTrue(Moderation.blocksChat(p), "muted chat");
        h.assertTrue(Moderation.blocksCommand(p, "/msg someone hi"), "no whispers");
        h.assertTrue(Moderation.blocksCommand(p, "minecraft:tell someone hi"), "no whispers by full name");
        h.assertTrue(Moderation.blocksCommand(p, "party chat hello"), "no party chat");
        h.assertTrue(Moderation.blocksCommand(p, "ftbteams msg hello"), "no team chat");
        h.assertFalse(Moderation.blocksCommand(p, "ftbteams info"), "other team commands still work");
        h.assertFalse(Moderation.blocksCommand(p, "party invite someone"), "other party commands still work");
        h.assertFalse(Moderation.blocksCommand(p, "guide"), "other commands still work");
        run(p, "staff unmute " + name);
        h.assertFalse(Moderation.blocksChat(p), "unmuted");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "moderation", timeoutTicks = 60)
    public static void reportsReachTheStaffList(GameTestHelper h) {
        var a = MagicTrainingTests.survivalPlayer(h);
        var b = MagicTrainingTests.survivalPlayer(h);
        var data = Moderation.Data.get(a.server);
        int before = data.reports().size();
        a.server.getCommands().performPrefixedCommand(a.createCommandSourceStack(), "report " + b.getGameProfile().getName() + " broke my house");
        h.assertTrue(data.reports().size() == before + 1, "report kept");
        var r = data.reports().get(data.reports().size() - 1);
        h.assertTrue(r.target().equals(b.getGameProfile().getName()) && r.reason().equals("broke my house"), "right report: " + r);
        a.server.getCommands().performPrefixedCommand(a.createCommandSourceStack(), "report " + b.getGameProfile().getName() + " again");
        h.assertTrue(data.reports().size() == before + 1, "one report a minute");
        run(a, "staff reports done " + r.id());
        h.assertTrue(data.reports().stream().noneMatch(x -> x.id() == r.id()), "closed");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "moderation", timeoutTicks = 60)
    public static void rollbackPutsAChestBackWithItsContents(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
        var chest = (ChestBlockEntity) level.getBlockEntity(pos);
        chest.setItem(0, new ItemStack(Items.DIAMOND, 7));
        var state = level.getBlockState(pos);
        String data = chest.saveWithFullMetadata(level.registryAccess()).toString();
        var broke = new ModerationRules.Change(System.currentTimeMillis(), UUID.randomUUID(), "griefer", "minecraft:overworld",
                pos.getX(), pos.getY(), pos.getZ(), ModerationRules.Action.BREAK, BlockStateParser.serialize(state), "minecraft:air", data);
        chest.clearContent();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());

        h.assertTrue(BlockLog.undo(level.getServer(), broke), "put back");
        h.assertTrue(level.getBlockState(pos).is(Blocks.CHEST), "the chest is back");
        var back = (ChestBlockEntity) level.getBlockEntity(pos);
        h.assertTrue(back.getItem(0).is(Items.DIAMOND) && back.getItem(0).getCount() == 7, "with its diamonds");

        BlockPos stone = pos.east();
        level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        var placed = new ModerationRules.Change(System.currentTimeMillis(), UUID.randomUUID(), "griefer", "minecraft:overworld",
                stone.getX(), stone.getY(), stone.getZ(), ModerationRules.Action.PLACE, "minecraft:air", "minecraft:stone", "");
        level.setBlockAndUpdate(stone, Blocks.OAK_PLANKS.defaultBlockState());
        h.assertFalse(BlockLog.undo(level.getServer(), placed), "a block someone changed since is left alone");
        h.assertTrue(level.getBlockState(stone).is(Blocks.OAK_PLANKS), "still planks");
        level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        h.assertTrue(BlockLog.undo(level.getServer(), placed), "a placed block is taken away");
        h.assertTrue(level.getBlockState(stone).isAir(), "gone");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "moderation_land", timeoutTicks = 200)
    public static void guildLandKeepsOutLavaAndPistons(GameTestHelper h) {
        var level = h.getLevel();
        var data = LandData.get(level.getServer());
        BlockPos base = h.absolutePos(new BlockPos(1, 1, 1));
        ChunkPos c = new ChunkPos(base);
        long key = LandRules.key(c.x, c.z);
        String guild = "test_lava_" + c.x;
        data.claim(key, guild, "Lava Test");
        BlockPos inside = new BlockPos(c.getMinBlockX(), base.getY() + 3, base.getZ());
        BlockPos outside = inside.west();
        h.assertTrue(Land.blocksFlow(level, outside, inside), "lava can't run in");
        h.assertFalse(Land.blocksFlow(level, inside, outside), "it can run out");
        h.assertFalse(Land.blocksFlow(level, inside, inside.east()), "inside the land it runs");
        h.assertTrue(Land.blocksPush(level, outside.west(), List.of(outside), List.of(), Direction.EAST), "no pushing in");
        h.assertTrue(Land.blocksPush(level, outside.west(), List.of(inside), List.of(), Direction.WEST), "no pulling out");
        h.assertFalse(Land.blocksPush(level, inside.east(), List.of(inside.east(2)), List.of(), Direction.EAST), "the guild's own pistons work");

        // a wide floor, so the lava has no hole nearby to run toward and spreads every way
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -5; dz <= 5; dz++) level.setBlockAndUpdate(inside.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(outside.west(), Blocks.AIR.defaultBlockState());   // the test's glass box can stand right there
        level.setBlockAndUpdate(outside, Blocks.LAVA.defaultBlockState());
        level.getFluidState(outside).tick(level, outside);   // one spread step, run here so the test needn't wait on chunk ticking
        boolean in = level.getFluidState(inside).is(FluidTags.LAVA);
        boolean out = level.getFluidState(outside.west()).is(FluidTags.LAVA);
        h.assertTrue(out, "lava still runs outside; src=" + level.getBlockState(outside) + " w=" + level.getBlockState(outside.west()) + " n=" + level.getBlockState(outside.north()) + " s=" + level.getBlockState(outside.south()) + " below=" + level.getBlockState(outside.below()) + " zones=" + data.zones().size() + " flowW=" + Land.blocksFlow(level, outside, outside.west()));
        h.assertFalse(in, "but stops at the border");
        level.setBlockAndUpdate(outside, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(outside.west(), Blocks.AIR.defaultBlockState());
        data.unclaim(key);
        h.succeed();
    }
}
