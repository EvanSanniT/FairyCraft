package com.arcaneguilds.world.edolas.vehicle;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.lacrima.LacrimaMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Assembles the same vehicle frames and engines used in Edolas from kept blueprints. */
public final class EngineeringBench extends Block {
    public static final Supplier<Block> BLOCK = ModRegistry.BLOCKS.register("engineering_bench",
            () -> new EngineeringBench(Properties.of().strength(2.5f).sound(SoundType.WOOD)));
    private static final Supplier<Item> ITEM = ModRegistry.ITEMS.register("engineering_bench",
            () -> new BlockItem(BLOCK.get(), new Item.Properties()));
    private static final String STARTER_REWARD = "arcaneguilds.engineering_starter_reward";

    private EngineeringBench(Properties properties) {
        super(properties);
    }

    static void init() { VehiclePart.values(); }

    static List<Supplier<Item>> tabItems() {
        var items = new ArrayList<Supplier<Item>>();
        items.add(ITEM);
        for (var part : VehiclePart.values()) items.add(part::item);
        return items;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(stack.getItem() instanceof VehicleBlueprintItem || stack.getItem() instanceof EngineBlueprintItem)) {
            if (!level.isClientSide) hint(player, "use_blueprint");
            return ItemInteractionResult.CONSUME;
        }
        if (!level.isClientSide && assemble(player, stack))
            level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, .8f, 1.1f);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    static VehiclePart runningGear(VehicleFrame frame) {
        return frame.medium == VehicleFrame.Medium.LAND ? VehiclePart.WHEEL : VehiclePart.HULL;
    }

    /** Main-hand bench interaction. The blueprint stays in hand and inputs are checked before any are consumed. */
    public static boolean assemble(Player player, ItemStack blueprint) {
        if (player.level().isClientSide) return false;
        if (blueprint.getItem() instanceof EngineBlueprintItem engine) {
            Item core = player.level().dimension() == Edolas.LEVEL ? EdolasRegistry.REFINED_CORE.get() : Items.AMETHYST_BLOCK;
            return LacrimaMachineBlock.assemble(player, engine.tier, core);
        }
        if (!(blueprint.getItem() instanceof VehicleBlueprintItem plan)) return hint(player, "use_blueprint");

        VehicleFrame frame = plan.frame;
        var inventory = player.getInventory();
        VehiclePart runningGear = runningGear(frame);
        int wheels = frame.runningGearCount();
        int seats = frame.seats.length;
        if (inventory.countItem(VehiclePart.CHASSIS.item()) < 1 || inventory.countItem(runningGear.item()) < wheels
                || inventory.countItem(VehiclePart.SEAT.item()) < seats || inventory.countItem(VehiclePart.SE_PLUG.item()) < 1)
            return hint(player, "parts", wheels, runningGear.item().getDescription(), seats, frame.minTier.numeral());

        ItemStack engine = ItemStack.EMPTY;
        // Prefer the lowest compatible tier, preserving any data on the selected engine.
        for (EngineTier tier : EngineTier.values()) {
            if (!frame.accepts(tier)) continue;
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                if (LacrimaEngineItem.tierOf(stack) == tier) {
                    engine = stack;
                    break;
                }
            }
            if (!engine.isEmpty()) break;
        }
        if (engine.isEmpty()) return hint(player, "engine_needed", frame.minTier.numeral());
        var packed = VehicleFrameItem.withBuild(new ItemStack(VehicleRegistry.frameItem(frame).get()), engine,
                VehiclePart.SE_PLUG.bit);
        LacrimaMachineBlock.take(player, VehiclePart.CHASSIS.item(), 1);
        LacrimaMachineBlock.take(player, runningGear.item(), wheels);
        LacrimaMachineBlock.take(player, VehiclePart.SEAT.item(), seats);
        LacrimaMachineBlock.take(player, VehiclePart.SE_PLUG.item(), 1);
        engine.shrink(1);
        give(player, packed);
        if (player instanceof ServerPlayer sp) {
            com.arcaneguilds.magic.cosmetic.Wardrobe.onVehicleCraft(sp);
            com.arcaneguilds.quest.Quests.onCraft(sp, packed);
        }
        player.displayClientMessage(Component.translatable("engineering.arcaneguilds.assembled", packed.getHoverName()), true);
        return true;
    }

    /**
     * Quest reward hook. Accepts a frame ID (such as magic_mobile for the Eisenwald chase) or an engine ID
     * (such as spark_engine), with an optional arcaneguilds namespace. Returns false for an unknown blueprint.
     */
    public static boolean grantReward(ServerPlayer player, String id) {
        if (player == null || id == null) return false;
        String path = id.startsWith("arcaneguilds:") ? id.substring("arcaneguilds:".length()) : id;
        for (var frame : VehicleFrame.values())
            if (frame.engineering() && frame.id.equals(path)) return reward(player, VehicleRegistry.blueprint(frame).get());
        for (var tier : EngineTier.values())
            if ((tier.name().toLowerCase(java.util.Locale.ROOT) + "_engine").equals(path))
                return reward(player, VehicleRegistry.blueprint(tier).get());
        return false;
    }

    private static boolean reward(ServerPlayer player, Item item) {
        com.arcaneguilds.crate.Crates.deliver(player, new ItemStack(item));
        player.sendSystemMessage(Component.translatable("engineering.arcaneguilds.blueprint_reward", item.getDescription()));
        return true;
    }

    public static void guildJob(ServerPlayer player) {
        var saved = PlayerStore.INSTANCE.extra(player);
        if (saved.getBoolean(STARTER_REWARD)) return;
        if (grantReward(player, "magic_bike") && grantReward(player, "spark_engine"))
            saved.putBoolean(STARTER_REWARD, true);
    }

    private static boolean give(Player player, ItemStack item) {
        return player.getInventory().add(item) || player.drop(item, false) != null;
    }

    private static boolean hint(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("engineering.arcaneguilds." + key, args), true);
        return false;
    }
}
