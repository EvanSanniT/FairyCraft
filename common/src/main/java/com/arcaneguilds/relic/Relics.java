package com.arcaneguilds.relic;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.Permissions;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.staff.StaffSetups;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;

/** Finding the numbered relics, showing them off, and the page that says who found which (docs/magic/relics.md). */
public final class Relics {
    private Relics() {}

    public static final String SHOWING = "relic_show", PAGE = "relics";
    /** Ticks a relic floats over whoever shows it. */
    public static final int SHOW = 120;

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("relics").executes(c -> {
                    open(c.getSource().getPlayerOrException());
                    return 1;
                })
                // takes the next number like a real find, so it is written in the log
                .then(Commands.literal("give").requires(Permissions.require(Permissions.STAFF)).then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("relic", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Relic.values()).map(Relic::id), b)).executes(c -> {
                            var p = EntityArgument.getPlayer(c, "player");
                            var r = Relic.of(StringArgumentType.getString(c, "relic"));
                            if (r != null && find(p, r)) {
                                LogUtils.getLogger().info("{} gave {} the relic {}", c.getSource().getTextName(), p.getScoreboardName(), r.id());
                                return 1;
                            }
                            c.getSource().sendFailure(Component.translatable("relic.arcaneguilds.cant"));
                            return 0;
                        })))));
    }

    // ---------------------------------------------------------------- finding

    /** One try for {@code r}, where it hides; {@code times} for several tries, or a part of one. */
    public static void search(ServerPlayer p, Relic r, double times) {
        if (r != null && p.getRandom().nextDouble() < r.chance * times) find(p, r);
    }

    /** Gives the next copy, unless there is none left or this mage found one before. */
    public static boolean find(ServerPlayer p, Relic r) {
        var data = RelicData.get(p.server);
        if (StaffSetups.testing(p) || !data.open(r, p.getUUID())) return false;
        long day = Math.floorDiv(System.currentTimeMillis(), 86_400_000L);
        String name = p.getGameProfile().getName();
        int n = data.find(r, p.getUUID(), name, day);
        Crates.hand(p.server, p.getUUID(), RelicItem.write(new ItemStack(ModRegistry.RELICS.get(r).get()), n, name, day));
        LogUtils.getLogger().info("{} found the relic {}, number {}", name, r.id(), n);
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1, 1.2f);
        p.server.getPlayerList().broadcastSystemMessage(Component.translatable("relic.arcaneguilds.found", p.getDisplayName(),
                Component.translatable("item.arcaneguilds.relic_" + r.id()).withColor(r.colour), n, Relic.COPIES).withColor(Crates.GOLD)
                .append(" ").append(Welcome.button(Component.translatable("relic.arcaneguilds.look"), "/relics")), false);
        return true;
    }

    // ---------------------------------------------------------------- showing

    static void show(ServerPlayer p, RelicItem item, ItemStack stack) {
        var t = new CompoundTag();
        t.putString("phase", SHOWING);
        t.putInt("owner", p.getId());
        t.putString("relic", item.relic.id());
        t.putInt("number", RelicItem.number(stack));
        t.putString("finder", RelicItem.read(stack).getString("finder"));
        for (var viewer : p.serverLevel().players()) if (viewer.distanceToSqr(p) < 48 * 48) ModNetwork.sendEffect(viewer, t.copy());
    }

    public static void open(ServerPlayer p) {
        var data = RelicData.get(p.server);
        var t = new CompoundTag();
        t.putString("phase", PAGE);
        for (var r : Relic.values()) {
            var list = new ListTag();
            for (var f : data.of(r)) list.add(StringTag.valueOf(f.name()));
            t.put(r.id(), list);
        }
        ModNetwork.sendEffect(p, t);
    }
}
