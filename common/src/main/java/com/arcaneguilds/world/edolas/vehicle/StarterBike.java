package com.arcaneguilds.world.edolas.vehicle;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.land.LandRules.ZoneType;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.quest.QuestWorld;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.mojang.brigadier.CommandDispatcher;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Early Magic Bike sold once per player by Ingrid Holt at the Weapons Market (20,000 Jewels), callable and storable
 * via {@code /bike}, faster on roads, two-seater, and kept out of the spawn hub. Players who already received the
 * earlier free bike keep {@link #GRANTED_KEY} and can still use {@code /bike}.
 */
public final class StarterBike {
    private StarterBike() {}

    public static final long PRICE = 20_000L;
    public static final String GRANTED_KEY = "arcaneguilds.starter_bike";
    public static final String ACTIVE_KEY = "arcaneguilds.starter_bike_id";
    public static final String OWNER_KEY = "arcaneguilds.starter_bike_owner";
    public static final String ITEM_TAG = "starter_bike";
    public static final String ENTITY_TAG = "arcaneguilds_starter_bike";

    public static void init() {
        CommandRegistrationEvent.EVENT.register((d, access, env) -> register(d));
    }

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("bike")
                .executes(c -> call(c.getSource().getPlayerOrException()))
                .then(Commands.literal("call").executes(c -> call(c.getSource().getPlayerOrException())))
                .then(Commands.literal("store").executes(c -> store(c.getSource().getPlayerOrException()))));
    }

    /** Creates the basic ready-to-ride Magic Bike item (Spark Engine + SE-Plug, runs on Mana, two-seater). */
    public static ItemStack createItem() {
        var stack = VehicleFrameItem.withBuild(
                new ItemStack(VehicleRegistry.frameItem(VehicleFrame.MAGIC_BIKE).get()),
                new ItemStack(VehicleRegistry.engine(EngineTier.SPARK).get()),
                VehiclePart.SE_PLUG.bit);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, (CompoundTag tag) -> tag.putBoolean(ITEM_TAG, true));
        stack.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(java.util.List.of(
                Component.literal("Two-seater · Runs on Mana · Faster on roads")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Use /bike to call and /bike store to put away")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)))));
        return stack;
    }

    public static boolean owns(ServerPlayer player) {
        return PlayerStore.INSTANCE.extra(player).getBoolean(GRANTED_KEY);
    }

    /** Records ownership after buying the bike (or preserves legacy free-grant owners). */
    public static void markOwned(ServerPlayer player) {
        PlayerStore.INSTANCE.extra(player).putBoolean(GRANTED_KEY, true);
    }

    public static boolean isStarterItem(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(ITEM_TAG);
    }

    public static boolean isStarter(LacrimaVehicle vehicle) {
        return vehicle.getTags().contains(ENTITY_TAG);
    }

    /** Grants the starter Magic Bike once per character when they first pick a magic. */
    public static boolean grant(ServerPlayer player) {
        var extra = PlayerStore.INSTANCE.extra(player);
        if (extra.getBoolean(GRANTED_KEY)) return false;
        extra.putBoolean(GRANTED_KEY, true);
        Crates.deliver(player, createItem());
        player.sendSystemMessage(Component.translatable("bike.arcaneguilds.granted").withStyle(ChatFormatting.AQUA));
        return true;
    }

    /** Keeps the spawn hub, city, starter village, training grounds, and safe zones clear of summoned bikes. */
    public static boolean blockedInHub(ServerLevel level, BlockPos pos) {
        return QuestWorld.calm(level, pos) || Land.zoneType(level, pos) == ZoneType.SAFE;
    }

    /** Road speed bonus calculation (shared with tests). */
    public static double applyRoadBonus(double target, boolean isBike, boolean onRoad, double cap) {
        if (!isBike || !onRoad || target == 0) return target;
        double scaled = target * LacrimaVehicle.ROAD_BONUS;
        return Math.max(-cap, Math.min(cap, scaled));
    }

    /** Whether a block counts as a road surface for the Magic Bike speed bonus. */
    public static boolean isRoad(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.DIRT_PATH || b == Blocks.COARSE_DIRT || b == Blocks.GRAVEL
                || b == Blocks.COBBLESTONE || b == Blocks.MOSSY_COBBLESTONE
                || b == Blocks.STONE_BRICKS || b == Blocks.MOSSY_STONE_BRICKS
                || b == Blocks.CRACKED_STONE_BRICKS || b == Blocks.CHISELED_STONE_BRICKS
                || b == Blocks.ANDESITE || b == Blocks.POLISHED_ANDESITE
                || b == Blocks.SMOOTH_STONE || b == Blocks.BRICKS
                || b == Blocks.PACKED_MUD || b == Blocks.MUD_BRICKS
                || b == Blocks.DEEPSLATE_BRICKS || b == Blocks.POLISHED_DEEPSLATE
                || b == Blocks.TUFF_BRICKS
                || state.is(BlockTags.STONE_BRICKS);
    }

    public static int call(ServerPlayer player) {
        if (!PlayerStore.INSTANCE.extra(player).getBoolean(GRANTED_KEY)) {
            player.displayClientMessage(Component.translatable("bike.arcaneguilds.locked"), true);
            return 0;
        }
        if (!player.isAlive() || player.isSpectator() || player.level().dimension() != Level.OVERWORLD
                || PracticeArena.active(player) || Duels.inDuel(player) || EdolasSpawn.combatLeft(player) > 0) {
            player.displayClientMessage(Component.translatable("bike.arcaneguilds.busy"), true);
            return 0;
        }
        var level = player.serverLevel();
        if (blockedInHub(level, player.blockPosition())) {
            player.displayClientMessage(Component.translatable("bike.arcaneguilds.hub"), true);
            return 0;
        }
        var bike = VehicleRegistry.type(VehicleFrame.MAGIC_BIKE).get().create(level);
        if (bike == null) return 0;
        bike.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        // Ignore the calling player's own hitbox (LacrimaVehicle collides with pushable players until mounted)
        // and the player's previous summoned starter bike, while still rejecting walls and other vehicles.
        var pExtra = PlayerStore.INSTANCE.extra(player);
        UUID existingId = pExtra.hasUUID(ACTIVE_KEY) ? pExtra.getUUID(ACTIVE_KEY) : null;
        var box = bike.getBoundingBox().deflate(0.05);
        if (!level.noBlockCollision(bike, box)
                || !level.getEntitiesOfClass(LacrimaVehicle.class, box, v -> !v.getUUID().equals(existingId)).isEmpty()) {
            player.displayClientMessage(Component.translatable("bike.arcaneguilds.no_room"), true);
            return 0;
        }
        // Put away any previous summoned starter bike so only one exists per player.
        discardExisting(player.server, player);
        bike.setEngine(new ItemStack(VehicleRegistry.engine(EngineTier.SPARK).get()));
        bike.setEquipment(VehiclePart.SE_PLUG.bit);
        bike.addTag(ENTITY_TAG);
        PlayerStore.INSTANCE.extra(bike).putUUID(OWNER_KEY, player.getUUID());
        if (!level.addFreshEntity(bike)) return 0;
        PlayerStore.INSTANCE.extra(player).putUUID(ACTIVE_KEY, bike.getUUID());
        player.startRiding(bike);
        player.displayClientMessage(Component.translatable("bike.arcaneguilds.called"), true);
        return 1;
    }

    public static int store(ServerPlayer player) {
        if (player.getVehicle() instanceof LacrimaVehicle v && isStarter(v)) {
            return storeEntity(player, v) ? 1 : 0;
        }
        boolean removed = discardExisting(player.server, player);
        player.displayClientMessage(Component.translatable(
                removed ? "bike.arcaneguilds.stored" : "bike.arcaneguilds.none"), true);
        return removed ? 1 : 0;
    }

    static boolean storeEntity(ServerPlayer player, LacrimaVehicle vehicle) {
        var extra = PlayerStore.INSTANCE.extra(vehicle);
        if (extra.hasUUID(OWNER_KEY) && !extra.getUUID(OWNER_KEY).equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable("bike.arcaneguilds.not_yours"), true);
            return false;
        }
        vehicle.ejectPassengers();
        vehicle.discard();
        PlayerStore.INSTANCE.extra(player).remove(ACTIVE_KEY);
        player.displayClientMessage(Component.translatable("bike.arcaneguilds.stored"), true);
        return true;
    }

    static void onBroken(LacrimaVehicle vehicle) {
        var server = vehicle.level().getServer();
        var extra = PlayerStore.INSTANCE.extra(vehicle);
        if (server != null && extra.hasUUID(OWNER_KEY)) {
            var owner = server.getPlayerList().getPlayer(extra.getUUID(OWNER_KEY));
            if (owner != null) {
                PlayerStore.INSTANCE.extra(owner).remove(ACTIVE_KEY);
                owner.displayClientMessage(Component.translatable("bike.arcaneguilds.stored"), true);
            }
        }
        vehicle.ejectPassengers();
        vehicle.discard();
    }

    static boolean discardExisting(MinecraftServer server, ServerPlayer player) {
        var extra = PlayerStore.INSTANCE.extra(player);
        if (!extra.hasUUID(ACTIVE_KEY)) return false;
        UUID id = extra.getUUID(ACTIVE_KEY);
        extra.remove(ACTIVE_KEY);
        if (server == null) return false;
        for (ServerLevel lvl : server.getAllLevels()) {
            Entity existing = lvl.getEntity(id);
            if (existing instanceof LacrimaVehicle v && isStarter(v)) {
                v.ejectPassengers();
                v.discard();
                return true;
            }
        }
        return false;
    }
}
