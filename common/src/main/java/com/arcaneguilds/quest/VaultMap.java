package com.arcaneguilds.quest;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/** Five torn pieces joined. It leads to a {@link HiddenVault}, much further out than a treasure map, and opens it once. */
public final class VaultMap extends Item {
    static final int NEAR = 600, FAR = 1100, REACH = 6;

    public VaultMap(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var map = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer p)) return InteractionResultHolder.success(map);
        if (level.dimension() != Level.OVERWORLD) {
            p.displayClientMessage(Component.translatable("item.arcaneguilds.vault_map.not_here").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(map);
        }
        var spot = TreasureMap.spot(map);
        if (spot == null) {
            spot = TreasureMap.pick(p.serverLevel(), p.blockPosition(), NEAR, FAR);
            if (spot == null) {
                p.displayClientMessage(Component.translatable("item.arcaneguilds.vault_map.no_land").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(map);
            }
            TreasureMap.mark(map, spot);
            level.playSound(null, p.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 1, .8f);
        }
        if (far(p, spot) > REACH) tell(p, spot);
        else HiddenVault.enter(p);                  // the map goes once they stand in the vault, not before
        return InteractionResultHolder.success(map);
    }

    static double far(ServerPlayer p, BlockPos spot) {
        return Math.hypot(spot.getX() + .5 - p.getX(), spot.getZ() + .5 - p.getZ());
    }

    private static void tell(ServerPlayer p, BlockPos spot) {
        p.displayClientMessage((far(p, spot) <= REACH ? Component.translatable("item.arcaneguilds.vault_map.here")
                : Component.translatable("item.arcaneguilds.vault_map.way", (int) far(p, spot), TreasureMap.way(spot.getX() - p.getX(), spot.getZ() - p.getZ())))
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    @Override
    public void inventoryTick(ItemStack map, Level level, Entity holder, int slot, boolean selected) {
        if (!(holder instanceof ServerPlayer p) || p.tickCount % 20 != 0 || level.dimension() != Level.OVERWORLD) return;
        var spot = TreasureMap.spot(map);
        if (spot == null || !selected && p.getOffhandItem() != map) return;
        tell(p, spot);
        if (far(p, spot) > 90 || !level.hasChunkAt(spot)) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot.getX(), spot.getZ());
        // a door of light where the vault is
        for (int i = 0; i < 12; i++) for (int side = -1; side <= 1; side += 2)
            p.serverLevel().sendParticles(p, ParticleTypes.END_ROD, true, spot.getX() + .5 + side * 1.1, y + .2 + i * .3, spot.getZ() + .5, 1, .02, .05, .02, 0);
        for (int i = 0; i < 9; i++) p.serverLevel().sendParticles(p, ParticleTypes.WITCH, true, spot.getX() + .5 + (i - 4) * .27, y + 3.6, spot.getZ() + .5, 1, .02, .05, .02, 0);
    }

    @Override
    public void appendHoverText(ItemStack map, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.arcaneguilds.vault_map." + (TreasureMap.spot(map) == null ? "unread" : "read")).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.arcaneguilds.vault_map.once").withStyle(ChatFormatting.DARK_GRAY));
    }
}
