package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.staff.StaffSetups;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * One of the five torn pieces of a vault map (docs/magic/torn-maps.md). Each comes from another kind of adventure, so a mage who
 * only does one thing has to trade for the rest. Using a piece with all five in the bag joins them.
 */
public final class MapPiece extends Item {
    /** Where each piece is found, in order, and how often. */
    public enum Part {
        BOSS("with story bosses and in rematches", .12),
        DUNGEON("at the end of a dungeon", .3),
        WILD("with the great beasts of the wild", .35),
        QUEST("as thanks for a finished quest", .03),
        TREASURE("under a treasure map", .15);

        public final String where;
        public final double chance;

        Part(String where, double chance) {
            this.where = where;
            this.chance = chance;
        }

        public Item item() {
            return ModRegistry.MAP_PIECES.get(this).get();
        }
    }

    public final Part part;

    public MapPiece(Part part, Properties properties) {
        super(properties);
        this.part = part;
    }

    /** One try for a piece, where it is found; {@code times} for a part of a try. */
    public static void search(ServerPlayer p, Part part, double times) {
        if (p.getRandom().nextDouble() < part.chance * times && !StaffSetups.testing(p)) find(p, part);
    }

    public static void find(ServerPlayer p, Part part) {
        Crates.hand(p.server, p.getUUID(), new ItemStack(part.item()));
        p.sendSystemMessage(Component.translatable("item.arcaneguilds.map_piece.found", part.ordinal() + 1, Part.values().length).withColor(Crates.GOLD));
        p.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, .8f);
    }

    private static Component missing(Player p) {
        var out = Component.empty();
        for (var part : Part.values()) if (p.getInventory().countItem(part.item()) == 0) {
            if (!out.getSiblings().isEmpty()) out.append(", ");
            out.append(String.valueOf(part.ordinal() + 1));
        }
        return out;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer p)) return InteractionResultHolder.success(stack);
        var missing = missing(p);
        if (!missing.getSiblings().isEmpty()) {
            p.displayClientMessage(Component.translatable("item.arcaneguilds.map_piece.missing", missing).withStyle(ChatFormatting.GOLD), true);
            return InteractionResultHolder.fail(stack);
        }
        for (var part : Part.values()) p.getInventory().clearOrCountMatchingItems(s -> s.is(part.item()), 1, p.inventoryMenu.getCraftSlots());
        Crates.hand(p.server, p.getUUID(), new ItemStack(ModRegistry.VAULT_MAP.get()));
        p.sendSystemMessage(Component.translatable("item.arcaneguilds.map_piece.joined").withColor(Crates.GOLD));
        level.playSound(null, p.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 1, .8f);
        level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.2f);
        return InteractionResultHolder.consume(p.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.arcaneguilds.map_piece.part", part.ordinal() + 1, Part.values().length).withColor(Crates.GOLD));
        lines.add(Component.translatable("item.arcaneguilds.map_piece.where." + part.ordinal()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.arcaneguilds.map_piece.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
