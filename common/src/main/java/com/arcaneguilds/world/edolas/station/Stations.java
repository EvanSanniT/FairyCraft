package com.arcaneguilds.world.edolas.station;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.station.StationRules.Kind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.function.LongSupplier;

/** What each building's station gives, and when a player can come back. */
public final class Stations {
    public static final String TAG = "arcaneguilds.stations";
    /** Real days since the epoch (UTC), so sleeping through nights doesn't refill anything. Tests swap it. */
    public static LongSupplier today = () -> LocalDate.now(ZoneOffset.UTC).toEpochDay();

    private Stations() {}

    public static long last(ServerPlayer p, Kind kind) {
        var t = PlayerStore.INSTANCE.extra(p).getCompound(TAG);
        return t.contains(kind.id()) ? t.getLong(kind.id()) : -1;
    }

    static void mark(ServerPlayer p, Kind kind, long day) {
        var extra = PlayerStore.INSTANCE.extra(p);
        var t = extra.getCompound(TAG);
        t.putLong(kind.id(), day);
        extra.put(TAG, t);
    }

    /** A player uses a station. Returns true if it gave them something. */
    public static boolean use(ServerPlayer p, Kind kind, BlockPos at) {
        long day = today.getAsLong();
        if (!StationRules.ready(kind.period, last(p, kind), day)) {
            p.displayClientMessage(Component.literal(kind.title + ": come back " + StationRules.until(kind.period, day) + ".")
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (!give(p, kind)) return false;
        mark(p, kind, day);
        var level = (ServerLevel) p.level();
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 1.2, at.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0);
        level.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 1.2f);
        return true;
    }

    /** Hands over the gift. False (and nothing given) if the station can't give right now. */
    static boolean give(ServerPlayer p, Kind kind) {
        var rnd = p.getRandom();
        switch (kind) {
            case GUILD_TAP -> {
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 30, 1));
                p.addEffect(new MobEffectInstance(MobEffects.SATURATION, 10, 0));
                hand(p, new ItemStack(Items.HONEY_BOTTLE));
                say(p, kind, "The barkeep slides you a mug and a bottle for the road.");
            }
            case ROYAL_FOUNTAIN -> {
                var shard = EdolasRegistry.LACRIMA_SHARD.get();
                if (p.getInventory().countItem(shard) < 1) {
                    p.displayClientMessage(Component.literal("Wishes need a Lacrima Shard to toss in.").withStyle(ChatFormatting.GRAY), true);
                    return false;
                }
                removeOne(p, shard);
                if (Charges.over()) {
                    say(p, kind, "The shard sinks without a glow. No magic answers any more.");
                    hand(p, new ItemStack(Items.GOLD_NUGGET, 3));
                    return true;
                }
                switch (StationRules.wish(rnd.nextDouble())) {
                    case X_BALL -> {
                        hand(p, new ItemStack(ModRegistry.X_BALL.get()));
                        say(p, kind, "The water flashes gold. An X-Ball rolls up out of the spray!");
                    }
                    case REFINED_CORE -> {
                        hand(p, new ItemStack(EdolasRegistry.REFINED_CORE.get()));
                        say(p, kind, "The shard comes back to you refined.");
                    }
                    case SHARDS -> {
                        hand(p, new ItemStack(shard, 3));
                        say(p, kind, "Three shards for one: the fountain is generous today.");
                    }
                    case LUCK -> {
                        p.addEffect(new MobEffectInstance(MobEffects.LUCK, 20 * 60 * 20, 0));
                        hand(p, new ItemStack(shard));
                        say(p, kind, "The shard floats back to you, and you feel lucky.");
                    }
                }
            }
            case ROYAL_THRONE -> {
                hand(p, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), Charges.over() ? 0 : 8));
                hand(p, new ItemStack(Items.GOLD_INGOT, 2));
                p.addEffect(new MobEffectInstance(MobEffects.LUCK, 20 * 60 * 10, 0));
                say(p, kind, Charges.over() ? "The court has no lacrima left to give, but gold it can spare."
                        : "The court grants you lacrima from the royal stores.");
            }
            case PALACE_ARCHIVE -> {
                hand(p, chronicle());
                say(p, kind, "Behind the seal, a single bound chronicle. You take it.");
            }
            case TOWER_LOOKOUT -> {
                hand(p, new ItemStack(Items.SPYGLASS));
                say(p, kind, "\"Keep watch for us, would you?\" The lookout hands you a spyglass.");
            }
            case EXCEED_OVEN -> {
                hand(p, new ItemStack(Items.COOKED_COD, 3));
                hand(p, new ItemStack(Items.PUMPKIN_PIE));
                say(p, kind, "Fish, of course. And pie.");
            }
            case MINING_WINCH -> {
                if (Charges.over()) {
                    hand(p, new ItemStack(Items.TINTED_GLASS, 2));
                    say(p, kind, "The bucket comes up with dead, dark crystal. A keepsake.");
                } else {
                    hand(p, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), 3));
                    say(p, kind, "You crank the winch. The bucket comes up glittering.");
                }
            }
            case FARM_STALL -> {
                hand(p, new ItemStack(Items.BREAD, 3));
                hand(p, new ItemStack(Items.CARROT, 4));
                hand(p, new ItemStack(Items.BAKED_POTATO, 2));
                if (rnd.nextFloat() < 0.1f) hand(p, new ItemStack(Items.GOLDEN_CARROT));
                say(p, kind, "\"Take what you need. The fields give plenty.\"");
            }
        }
        return true;
    }

    private static void say(ServerPlayer p, Kind kind, String text) {
        p.sendSystemMessage(Component.literal(kind.title + ": ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(text).withStyle(ChatFormatting.YELLOW)));
    }

    private static void hand(ServerPlayer p, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    private static void removeOne(ServerPlayer p, net.minecraft.world.item.Item item) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++)
            if (inv.getItem(i).is(item)) {
                inv.getItem(i).shrink(1);
                return;
            }
    }

    /** An original short history of Edolas, as a written book. */
    static ItemStack chronicle() {
        var book = new ItemStack(Items.WRITTEN_BOOK);
        List<String> pages = List.of(
                "A Chronicle of Edolas\n\nCopied from the sealed shelf of the Exstallian palace.",
                "In Edolas, magic is not born in people. It sleeps in lacrima, and lacrima runs out.\n\nThe kingdom learned to drink it from the earth, then from the sky.",
                "The Exstallians built their city on a floating island and called it the heart of the world. Below, the Royal Army built engines and guns that ran on stolen light.",
                "Every Anima opened toward Earth Land pulled more magic home. Every one left a hole somewhere.\n\nThe reserves fell a little each year.",
                "Some say the day will come when the Anima turns back on itself, the islands fall, and Edolas learns to live without magic.\n\nThe shelf does not say who wrote that.");
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("A Chronicle of Edolas"), "Palace Archivist", 0,
                pages.stream().map(t -> Filterable.passThrough((Component) Component.literal(t))).toList(), true));
        return book;
    }

    /** Staff: /edolas stations lists what every building's station gives. */
    public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> command() {
        return net.minecraft.commands.Commands.literal("stations").executes(c -> {
            for (String l : describe()) c.getSource().sendSuccess(() -> Component.literal(l), false);
            return 1;
        });
    }

    /** One line per station, for staff (/edolas stations). */
    public static List<String> describe() {
        return java.util.Arrays.stream(Kind.values())
                .map(k -> k.title + " (" + k.where + ", " + k.period.name().toLowerCase(java.util.Locale.ROOT) + "): " + k.blurb).toList();
    }
}
