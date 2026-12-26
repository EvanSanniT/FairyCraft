package com.arcaneguilds.guild;

import com.arcaneguilds.core.platform.PlayerStore;

import com.arcaneguilds.magic.MagicData;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.registry.ModRegistry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Requests {
    public static final int PER_DAY = 3;
    public static final float MANA_REWARD = 2;
    /** A job pays this many Jewels per emerald: 5,000 to 15,000 J (100 J is worth 1 US dollar). */
    public static final int JEWEL_PER_EMERALD = 2500;
    private static final List<Job> POOL = List.of(
        new Job(Items.WHEAT, 32, 3), new Job(Items.COBBLESTONE, 64, 2), new Job(Items.OAK_LOG, 32, 3),
        new Job(Items.COAL, 16, 2), new Job(Items.IRON_INGOT, 8, 4), new Job(Items.ROTTEN_FLESH, 16, 2),
        new Job(Items.BONE, 12, 3), new Job(Items.STRING, 10, 3), new Job(Items.GUNPOWDER, 6, 4),
        new Job(Items.SPIDER_EYE, 4, 3), new Job(Items.COOKED_BEEF, 10, 3), new Job(Items.PUMPKIN, 6, 3),
        new Job(Items.AMETHYST_SHARD, 8, 4), new Job(Items.ENDER_PEARL, 2, 6), new Job(Items.BLAZE_ROD, 3, 6),
        new Job(Items.HONEY_BOTTLE, 4, 4)
    );
    private static final Map<UUID, BoardAccess> lastBoardUse = new HashMap<>();

    private Requests() {}

    /** The day the jobs go by: a real one, from midnight UTC, like every other daily job. */
    public static long today(ServerPlayer player) {
        return System.currentTimeMillis() / 86_400_000L;
    }

    public static List<Job> jobsFor(long day) {
        List<Job> shuffled = new ArrayList<>(POOL);
        Collections.shuffle(shuffled, new Random(day * 7919L + 17L));
        return shuffled.subList(0, PER_DAY);
    }

    public static void showBoard(ServerPlayer player, BlockPos pos) {
        GuildData data = GuildData.get(player.server);
        if (data.of(player.getUUID()) == null) {
            player.sendSystemMessage(Component.translatable("message.arcaneguilds.board.no_guild").withStyle(ChatFormatting.GRAY));
            return;
        }
        stand(player, pos);
        long day = today(player);
        player.sendSystemMessage(Component.translatable("message.arcaneguilds.board.title", java.time.LocalDate.ofEpochDay(day).toString())
            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        List<Job> jobs = jobsFor(day);
        for (int i = 0; i < jobs.size(); i++) {
            Job job = jobs.get(i);
            MutableComponent line = Component.literal(" • ").withStyle(ChatFormatting.GRAY)
                .append(Component.translatable("message.arcaneguilds.board.job", job.count(),
                    job.item().getDescription(), job.emeralds(), com.arcaneguilds.land.Jewels.amount(job.jewel())).withStyle(ChatFormatting.WHITE)).append(" ");
            if (data.hasCompleted(player.getUUID(), day, i)) {
                line.append(Component.translatable("message.arcaneguilds.board.done").withStyle(ChatFormatting.DARK_GRAY));
            } else {
                int index = i;
                line.append(Component.translatable("message.arcaneguilds.board.turn_in").withStyle(style -> style
                    .withColor(ChatFormatting.GREEN).withUnderlined(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/guild request " + index))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        Component.translatable("message.arcaneguilds.board.hover", job.count(), job.item().getDescription())))));
            }
            player.sendSystemMessage(line);
        }
        DefenseRequests.showOffer(player, data, day);
        MagicRequests.showOffers(player, data, day);
        player.sendSystemMessage(com.arcaneguilds.core.launch.WeeklyBounty.line(player));

    }

    /** Remembers which board a player uses. */
    public static void stand(ServerPlayer player, BlockPos pos) {
        lastBoardUse.put(player.getUUID(), new BoardAccess(player.serverLevel(), pos.immutable()));
    }

    /** The board a player is using, or null when they walked away from it or it is gone. */
    public static BlockPos openBoard(ServerPlayer player) {
        BoardAccess access = lastBoardUse.get(player.getUUID());
        ServerLevel level = player.serverLevel();
        if (access == null || access.level() != level || !access.pos().closerToCenterThan(player.position(), 8) || !isBoard(level, access.pos())) {
            return null;
        }
        return access.pos();
    }

    static boolean isBoard(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        var state = level.getBlockState(pos);
        return state.is(ModRegistry.REQUEST_BOARD.get()) || state.is(ModRegistry.QUEST_BOARD.get());
    }

    public static Component turnIn(ServerPlayer player, int index) {
        GuildData data = GuildData.get(player.server);
        GuildData.Guild guild = data.of(player.getUUID());
        if (guild == null) {
            return Component.translatable("message.arcaneguilds.board.no_guild");
        }
        if (openBoard(player) == null) {
            return Component.translatable("message.arcaneguilds.board.too_far");
        }
        if (index < 0 || index >= PER_DAY) {
            return Component.translatable("message.arcaneguilds.board.bad_index");
        }
        long day = today(player);
        if (data.hasCompleted(player.getUUID(), day, index)) {
            return Component.translatable("message.arcaneguilds.board.already");
        }
        Job job = jobsFor(day).get(index);
        CraftingContainer craftSlots = player.inventoryMenu.getCraftSlots();
        int count = player.getInventory().clearOrCountMatchingItems(stack -> stack.is(job.item()), 0, craftSlots);
        if (count < job.count()) {
            return Component.translatable("message.arcaneguilds.board.missing", job.count() - count, job.item().getDescription());
        }
        player.getInventory().clearOrCountMatchingItems(stack -> stack.is(job.item()), job.count(), craftSlots);
        ItemStack reward = new ItemStack(Items.EMERALD, job.emeralds());
        if (!player.getInventory().add(reward)) {
            player.drop(reward, false);
        }
        data.markCompleted(player.getUUID(), day, index);
        data.addFame(guild, 1);
        MagicData magic = rewardMage(player, job.jewel(), MANA_REWARD);
        com.arcaneguilds.magic.ArmourFinds.boardJob(player); // step 4.7: jobs sometimes pay in armour
        com.arcaneguilds.magic.ItemFinds.boardJob(player); // step 4.9: and sometimes in magic items
        com.arcaneguilds.world.edolas.vehicle.EngineeringBench.guildJob(player);
        com.arcaneguilds.magic.cosmetic.Wardrobe.onBoardJob(player);
        player.sendSystemMessage(Component.translatable("message.arcaneguilds.board.complete", job.emeralds(),
            guild.name, (int) magic.maxMana(), com.arcaneguilds.land.Jewels.amount(job.jewel())).withStyle(ChatFormatting.GREEN));
        return null;
    }

    static MagicData rewardMage(ServerPlayer player, int jewel, float mana) {
        com.arcaneguilds.land.Jewels.pay(player, jewel, "FairyCraft: guild job");
        MagicData magic = PlayerStore.INSTANCE.magic(player);
        if (!player.isCreative() && !player.isSpectator()) magic.study();
        PlayerStore.INSTANCE.setMagic(player, magic);
        ModNetwork.sync(player);
        return magic;
    }

    public static void forget(UUID player) {
        lastBoardUse.remove(player);
    }

    public record Job(Item item, int count, int emeralds) {
        public int jewel() {
            return emeralds * JEWEL_PER_EMERALD;
        }
    }


    private record BoardAccess(ServerLevel level, BlockPos pos) {}
}
