package com.arcaneguilds.world.edolas.lacrima;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * E2.3: the three lacrima machines, used by right-clicking with the input in hand (no menu):
 * the Crusher turns 1 Raw Lacrima into 4 Shards, the Refinery turns 9 Shards into a Refined Core, and the
 * Charging Station refills the held charged item from Shards in your inventory.
 */
public final class LacrimaMachineBlock extends Block {
    public enum Kind { CRUSHER, REFINERY, CHARGING }

    public static final int SHARDS_PER_RAW = 4, SHARDS_PER_CORE = 9;

    private final Kind kind;

    public LacrimaMachineBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        boolean done = use(kind, player, stack);
        if (done) level.playSound(null, pos, kind == Kind.CHARGING ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.GRINDSTONE_USE,
                SoundSource.BLOCKS, .8f, 1.2f);
        return done ? ItemInteractionResult.CONSUME : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** The machine's work, separate from the click so GameTests can call it. */
    public static boolean use(Kind kind, Player player, ItemStack held) {
        switch (kind) {
            case CRUSHER -> {
                if (!held.is(EdolasRegistry.RAW_LACRIMA.get())) return hint(player, "The Crusher takes Raw Lacrima.");
                held.consume(1, player);
                give(player, EdolasRegistry.LACRIMA_SHARD.get(), SHARDS_PER_RAW);
                if (player instanceof net.minecraft.server.level.ServerPlayer sp)
                    com.arcaneguilds.world.edolas.faction.Factions.crushed(sp, 1);  // E3.1
                return true;
            }
            case REFINERY -> {
                if (held.getItem() instanceof com.arcaneguilds.world.edolas.vehicle.EngineBlueprintItem blueprint)
                    return assemble(player, blueprint.tier, EdolasRegistry.REFINED_CORE.get());
                if (!held.is(EdolasRegistry.LACRIMA_SHARD.get()) || held.getCount() < SHARDS_PER_CORE)
                    return hint(player, "The Refinery needs " + SHARDS_PER_CORE + " Lacrima Shards in hand.");
                held.consume(SHARDS_PER_CORE, player);
                give(player, EdolasRegistry.REFINED_CORE.get(), 1);
                return true;
            }
            case CHARGING -> {
                if (!Charges.charged(held)) return hint(player, "Hold something that runs on lacrima.");
                if (Charges.dead(held)) return hint(player, "The lacrima is gone from the world. Nothing will charge it now.");
                int need = Charges.shardsToFill(held);
                if (need == 0) return hint(player, "It's already full.");
                int used = take(player, EdolasRegistry.LACRIMA_SHARD.get(), need);
                if (used == 0) return hint(player, "You need Lacrima Shards to charge it.");
                Charges.set(held, Charges.get(held) + used * Charges.PER_SHARD, Charges.max(held));
                player.displayClientMessage(Component.literal(Charges.label(held)), true);
                return true;
            }
        }
        return false;
    }

    /** E2.4: builds an engine from a held blueprint (kept) plus Refined Cores and Iron Blocks from the inventory. */
    public static boolean assemble(Player player, com.arcaneguilds.world.edolas.vehicle.EngineTier tier, Item core) {
        var inv = player.getInventory();
        var ironBlock = net.minecraft.world.item.Items.IRON_BLOCK;
        int cores = inv.countItem(core), iron = inv.countItem(ironBlock);
        var engine = com.arcaneguilds.world.edolas.vehicle.VehicleRegistry.engine(tier).get();
        if (cores < tier.cores || iron < tier.ironBlocks) {
            player.displayClientMessage(Component.translatable("engineering.arcaneguilds.engine_materials",
                    engine.getDescription(), tier.cores, core.getDescription(), tier.ironBlocks), true);
            return false;
        }
        take(player, core, tier.cores);
        take(player, ironBlock, tier.ironBlocks);
        give(player, engine, 1);
        if (player instanceof net.minecraft.server.level.ServerPlayer sp)
            com.arcaneguilds.quest.Quests.onCraft(sp, new ItemStack(engine));
        player.displayClientMessage(Component.translatable("engineering.arcaneguilds.assembled", engine.getDescription()), true);
        return true;
    }

    private static boolean hint(Player player, String text) {
        player.displayClientMessage(Component.literal(text), true);
        return false;
    }

    private static void give(Player player, Item item, int count) {
        var out = new ItemStack(item, count);
        if (!player.getInventory().add(out)) player.drop(out, false);
    }

    /** Takes up to {@code n} of an item from anywhere in the inventory; returns how many were taken. */
    public static int take(Player player, Item item, int n) {
        int taken = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && taken < n; i++) {
            var s = inv.getItem(i);
            if (!s.is(item)) continue;
            int k = Math.min(s.getCount(), n - taken);
            s.shrink(k);
            taken += k;
        }
        return taken;
    }
}
