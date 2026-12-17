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

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() == HitResult.Type.MISS) return InteractionResultHolder.pass(stack);
        var at = hit.getLocation();
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        var vehicle = VehicleRegistry.type(frame).get().create(level);
        if (vehicle == null) return InteractionResultHolder.fail(stack);
        vehicle.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
        if (!level.noCollision(vehicle, vehicle.getBoundingBox().deflate(0.05))) {
            player.displayClientMessage(Component.literal("There's no room for the " + frame.title + " here."), true);
            return InteractionResultHolder.fail(stack);
        }
        vehicle.setFuel(fuel(stack));
        level.addFreshEntity(vehicle);
        stack.consume(1, player);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Needs a Tier " + frame.minTier.numeral() + " engine or better.")
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal(String.format(Locale.ROOT, "Fuel %.1f/%d Shards", fuel(stack), frame.tank))
                .withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal(switch (frame.medium) {
            case LAND -> "Drives on land.";
            case WATER -> "Sails on water.";
            case AIR -> "Flies. Look up or down while driving to climb or dive.";
        }).withStyle(ChatFormatting.DARK_GRAY));
    }
}
