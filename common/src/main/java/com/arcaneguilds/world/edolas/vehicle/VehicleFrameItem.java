package com.arcaneguilds.world.edolas.vehicle;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

import java.util.List;
import java.util.Locale;

/** E2.4: a packed-up vehicle. Right-click a block (or water, for skiffs) to set it down. Keeps its fuel. */
public class VehicleFrameItem extends Item {
    public static final String FUEL = "fuel";
    public final VehicleFrame frame;

    public VehicleFrameItem(VehicleFrame frame, Properties properties) {
        super(properties.stacksTo(1));
        this.frame = frame;
    }

    public static double fuel(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getDouble(FUEL);
    }

    public static ItemStack withFuel(ItemStack stack, double fuel) {
        if (fuel > 0) CustomData.update(DataComponents.CUSTOM_DATA, stack, (CompoundTag tag) -> tag.putDouble(FUEL, fuel));
        return stack;
    }

    static int equipment(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getInt("equipment");
    }

    static ItemStack builtEngine(ItemStack stack) {
        var contents = stack.get(DataComponents.CONTAINER);
        return contents == null ? ItemStack.EMPTY : contents.copyOne();
    }

    static ItemStack withBuild(ItemStack stack, ItemStack engine, int equipment) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("equipment", equipment));
        if (!engine.isEmpty()) stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(engine.copyWithCount(1))));
        return stack;
    }

    /** Restores a packed vehicle's installed parts when the item is placed in the world. */
    public void unpack(LacrimaVehicle vehicle, ItemStack stack) {
        vehicle.setFuel(fuel(stack));
        vehicle.setEquipment(equipment(stack));
        vehicle.setEngine(builtEngine(stack));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() == HitResult.Type.MISS) return InteractionResultHolder.pass(stack);
        var at = hit.getLocation();
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (level instanceof net.minecraft.server.level.ServerLevel sl
                && StarterBike.blockedInHub(sl, net.minecraft.core.BlockPos.containing(at))) {
            player.displayClientMessage(Component.translatable("bike.arcaneguilds.hub"), true);
            return InteractionResultHolder.fail(stack);
        }
        var vehicle = VehicleRegistry.type(frame).get().create(level);
        if (vehicle == null) return InteractionResultHolder.fail(stack);
        vehicle.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
        if (!level.noCollision(vehicle, vehicle.getBoundingBox().deflate(0.05))) {
            player.displayClientMessage(Component.literal("There's no room for the " + frame.title + " here."), true);
            return InteractionResultHolder.fail(stack);
        }
        unpack(vehicle, stack);
        if (StarterBike.isStarterItem(stack) && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            StarterBike.discardExisting(sp.server, sp);
            vehicle.addTag(StarterBike.ENTITY_TAG);
            com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(vehicle)
                    .putUUID(StarterBike.OWNER_KEY, player.getUUID());
            com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(player)
                    .putUUID(StarterBike.ACTIVE_KEY, vehicle.getUUID());
        }
        if (!level.addFreshEntity(vehicle)) return InteractionResultHolder.fail(stack);
        if (!StarterBike.isStarterItem(stack)) stack.consume(1, player);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var engine = builtEngine(stack);
        if (!engine.isEmpty()) lines.add(engine.getHoverName().copy().withStyle(ChatFormatting.GRAY));
        else lines.add(Component.literal("Needs a Tier " + frame.minTier.numeral() + " engine or better.")
                .withStyle(ChatFormatting.GRAY));
        int equipment = equipment(stack);
        for (var part : VehiclePart.values())
            if ((equipment & part.bit) != 0) lines.add(part.item().getDescription().copy().withStyle(ChatFormatting.GRAY));
        if ((equipment & VehiclePart.SE_PLUG.bit) != 0)
            lines.add(Component.translatable("engineering.arcaneguilds.dual_fuel").withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal(String.format(Locale.ROOT, "Fuel %.1f/%d Shards", fuel(stack), frame.tank))
                .withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal(switch (frame.medium) {
            case LAND -> "Drives on land.";
            case WATER -> "Sails on water.";
            case AIR -> "Flies. Look up or down while driving to climb or dive.";
            case DEEP -> "Sails and dives. Look down while driving to dive, up to rise. Everyone aboard can breathe.";
            case GLIDE -> "Very fast on sand, snow and ice, slow elsewhere. Glides over drops.";
        }).withStyle(ChatFormatting.DARK_GRAY));
    }
}
