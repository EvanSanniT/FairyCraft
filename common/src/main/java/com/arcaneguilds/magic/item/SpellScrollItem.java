package com.arcaneguilds.magic.item;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.Mastery;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * Step 2.7 Spell Scroll (Evan's pick 3, Dec 9): teaches one move to a mage of that move's magic, who reads
 * it with right-click (the scroll is used up). Anyone else can carry, trade or sell it. No drop sources in
 * Phase 2: ops give them with {@code /fc scroll give <player> <move>}.
 */
public class SpellScrollItem extends Item {
    public SpellScrollItem(Properties p) {
        super(p);
    }

    /** A scroll for {@code moveId}. */
    public static ItemStack of(Item item, String moveId, int count) {
        var stack = new ItemStack(item, Math.max(1, count));
        var tag = new CompoundTag();
        tag.putString("move", moveId);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static String moveId(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString("move");
    }

    @Override
    public Component getName(ItemStack stack) {
        MoveDef m = MagicKits.def(moveId(stack));
        if (m == null) return Component.translatable(getDescriptionId(stack));
        return Component.translatable("item.arcaneguilds.spell_scroll.named",
                Component.translatableWithFallback(m.translationKey(), m.title()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer p)) return InteractionResultHolder.success(stack);
        var d = PlayerStore.INSTANCE.magic(p);
        MoveDef m = MagicKits.def(moveId(stack));
        if (p.isShiftKeyDown() && m != null && d.hasChosen() && !m.school().equals(d.schoolId())) return attune(p, stack);
        String why = LoadoutRules.scrollProblem(MagicKits.active(), d, m);
        if (why == null && com.arcaneguilds.magic.EvenLevel.lent(p)) why = "Learn this after your duel.";
        if (why != null) {
            p.displayClientMessage(Component.literal(why), true);
            return InteractionResultHolder.fail(stack);
        }
        LoadoutRules.learn(MagicKits.active(), d, m.id());
        com.arcaneguilds.magic.cosmetic.Wardrobe.onLearnMove(p, d);
        if (!p.getAbilities().instabuild) stack.shrink(1);
        Mastery.banner(p, "Learned " + Component.translatableWithFallback(m.translationKey(), m.title()).getString()
                + (com.arcaneguilds.magic.HolderItems.linked(MagicKits.active(), d) ? "! It is open on its item."
                        : "! Add it at a Loadout Lacrima."));
        ModNetwork.sync(p);
        return InteractionResultHolder.consume(stack);
    }

    /** How many scrolls of other magic make one of the reader's own (content review, Dec 28 2026). */
    public static final int ATTUNE = 3;

    /**
     * Sneak and read scrolls of another magic: {@link #ATTUNE} of them turn into one scroll of your own magic. Before
     * this nearly every scroll in a chest was for somebody else and only worth selling.
     */
    private static InteractionResultHolder<ItemStack> attune(ServerPlayer p, ItemStack stack) {
        if (stack.getCount() < ATTUNE) {
            p.displayClientMessage(Component.literal("Hold " + ATTUNE + " scrolls of this spell to turn them into one of your own magic."), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!com.arcaneguilds.quest.Quests.scroll(p, "pool")) {
            p.displayClientMessage(Component.literal("There is no scroll of your magic left to learn."), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!p.getAbilities().instabuild) stack.shrink(ATTUNE);
        Mastery.banner(p, "The ink rearranges itself into a spell of your own magic.");
        return InteractionResultHolder.consume(stack);
    }
}
