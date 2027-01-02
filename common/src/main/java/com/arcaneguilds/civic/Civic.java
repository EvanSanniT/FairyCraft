package com.arcaneguilds.civic;

import com.arcaneguilds.core.launch.WeeklyBounty;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.quest.QuestWorld;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.staff.StaffSetups;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import java.util.Comparator;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Shared civic projects, personal house deeds and a small player-supplied market. */
public final class Civic {
    private Civic() {}

    private static final Set<String> GOODS = Set.of("bread", "cooked_beef", "oak_log", "stone", "glass",
            "white_wool", "leather", "iron_ingot", "wheat", "paper", "arrow", "brick");
    private static final int DEED = 45_000;

    public static void init() {
        CommandRegistrationEvent.EVENT.register((d, access, env) -> {
            var root = Commands.literal("civic").executes(c -> overview(c.getSource().getPlayerOrException()));
            for (var action : new String[]{"sponsor", "house", "move", "furnish", "cancel", "market"})
                root.then(Commands.literal(action).executes(c -> run(c.getSource().getPlayerOrException(), action, 1)));
            root.then(Commands.literal("market").then(Commands.argument("page", IntegerArgumentType.integer(1, 1_000_000))
                    .executes(c -> run(c.getSource().getPlayerOrException(), "market", IntegerArgumentType.getInteger(c, "page")))));
            root.then(Commands.literal("donate").then(Commands.argument("amount", LongArgumentType.longArg(1, 1_000_000))
                    .executes(c -> run(c.getSource().getPlayerOrException(), "donate", LongArgumentType.getLong(c, "amount")))));
            root.then(Commands.literal("sell").then(Commands.argument("price", IntegerArgumentType.integer(100, 500_000))
                    .executes(c -> run(c.getSource().getPlayerOrException(), "sell", IntegerArgumentType.getInteger(c, "price")))));
            root.then(Commands.literal("buy").then(Commands.argument("lot", LongArgumentType.longArg(1))
                    .executes(c -> run(c.getSource().getPlayerOrException(), "buy", LongArgumentType.getLong(c, "lot")))));
            d.register(root);
        });
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("civic.arcaneguilds." + key, args);
    }

    private static int refuse(ServerPlayer p, String key) {
        p.sendSystemMessage(text(key).withStyle(ChatFormatting.RED));
        return 0;
    }

    private static int ok(ServerPlayer p, String key, Object... args) {
        p.sendSystemMessage(text(key, args).withStyle(ChatFormatting.AQUA));
        return 1;
    }

    private static String region(ServerPlayer p) {
        var area = QuestWorld.areaName(p.serverLevel(), p.blockPosition());
        return area == null ? "" : area.getString();
    }

    private static int overview(ServerPlayer p) {
        var data = CivicData.get(p.server);
        var guilds = GuildData.get(p.server);
        var guild = guilds.of(p.getUUID());
        String area = region(p);
        p.sendSystemMessage(text("title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (guild != null) ok(p, "treasury", guild.name, Jewels.amount(Patronage.balance(guild.port)));
        if (!area.isBlank()) {
            long week = WeeklyBounty.thisWeek();
            p.sendSystemMessage(text("ranking", area).withStyle(ChatFormatting.GOLD));
            guilds.all().stream().filter(g -> Patronage.points(g.port, week, area) > 0)
                    .sorted(Comparator.<GuildData.Guild>comparingInt(g -> Patronage.points(g.port, week, area)).reversed()
                            .thenComparing(g -> g.name)).limit(5)
                    .forEach(g -> p.sendSystemMessage(text("rank", g.name, Patronage.points(g.port, week, area)).withStyle(g.color)));
        }
        var home = data.home(p.getUUID());
        if (home != null) ok(p, "deed", home.toShortString());
        return ok(p, "help");
    }

    private static boolean usable(ServerPlayer p, BlockPos pos) {
        String owner = Land.claimOwner(p.level(), pos);
        return (owner == null || owner.equals(Land.guildKey(GuildData.get(p.server).of(p.getUUID()))))
                && p.level().getWorldBorder().isWithinBounds(pos) && !Land.closedTo(p, pos)
                && p.level().getBlockState(pos).getBlock() instanceof BedBlock;
    }

    private static int run(ServerPlayer p, String action, long amount) {
        if (action.equals("market")) return market(p, (int) amount);
        if (!p.isAlive() || p.isSpectator() || p.isCreative() || StaffSetups.testing(p)
                || PracticeArena.active(p) || Duels.inDuel(p) || EdolasSpawn.combatLeft(p) > 0
                || p.level().dimension() != Level.OVERWORLD) return refuse(p, "busy");
        var id = p.getUUID();
        var data = CivicData.get(p.server);
        var guilds = GuildData.get(p.server);
        var guild = guilds.of(id);
        BlockPos bed = data.home(id);
        switch (action) {
            case "donate" -> {
                if (guild == null) return refuse(p, "guild");
                if (!Patronage.canDonate(Patronage.balance(guild.port), amount)) return refuse(p, "cap");
                if (!Jewels.charge(p.server, id, amount, "Guild contribution")) return refuse(p, "funds");
                Patronage.donate(guild.port, amount);
                guilds.changed();
                return ok(p, "treasury", guild.name, Jewels.amount(Patronage.balance(guild.port)));
            }
            case "sponsor" -> {
                if (guild == null || !guild.leader.equals(id)) return refuse(p, "leader");
                String area = region(p);
                if (area.isBlank()) return refuse(p, "region");
                if (!Patronage.sponsor(guild.port, WeeklyBounty.thisWeek(), area)) return refuse(p, "cost");
                guilds.changed();
                p.server.getPlayerList().broadcastSystemMessage(text("sponsored", guild.name, area)
                        .withStyle(ChatFormatting.GOLD), false);
                return 1;
            }
            case "house", "move" -> {
                boolean move = action.equals("move");
                if (move && bed == null) return refuse(p, "need_house");
                if (!move && bed != null) return refuse(p, "exists");
                if (!(p.pick(5, 1, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                        || !usable(p, hit.getBlockPos())) return refuse(p, "bed");
                if (!move && !Jewels.charge(p.server, id, DEED, "Homestead deed")) return refuse(p, "funds");
                data.register(id, hit.getBlockPos());
                if (!move) {
                    Quests.give(p, new ItemStack(Items.SPRUCE_PLANKS, 64));
                    Quests.give(p, new ItemStack(Items.SPRUCE_STAIRS, 32));
                    Quests.give(p, new ItemStack(Items.GLASS_PANE, 16));
                    Quests.give(p, new ItemStack(Items.SPRUCE_DOOR));
                }
                return ok(p, "deed", hit.getBlockPos().toShortString());
            }
            case "furnish" -> {
                if (bed == null) return refuse(p, "need_house");
                String area = region(p);
                long week = WeeklyBounty.thisWeek();
                boolean sponsored = !area.isBlank() && guilds.all().stream().anyMatch(g -> Patronage.points(g.port, week, area) > 0);
                int cost = sponsored ? 1500 : 2000;
                if (!Jewels.charge(p.server, id, cost, "Furnishings")) return refuse(p, "funds");
                Quests.give(p, new ItemStack(Items.LANTERN, 4));
                Quests.give(p, new ItemStack(Items.BARREL, 2));
                Quests.give(p, new ItemStack(Items.BLUE_CARPET, 12));
                Quests.give(p, new ItemStack(Items.BOOKSHELF, 3));
                Quests.give(p, new ItemStack(Items.PAINTING, 2));
                Quests.give(p, new ItemStack(Items.FLOWER_POT, 2));
                return ok(p, "furnished", Jewels.amount(cost));
            }
            case "sell" -> {
                if (bed == null || !bed.closerThan(p.blockPosition(), 8) || !usable(p, bed)) return refuse(p, "workshop");
                var stack = p.getMainHandItem();
                var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (!key.getNamespace().equals("minecraft") || !GOODS.contains(key.getPath())
                        || !ItemStack.isSameItemSameComponents(stack, new ItemStack(stack.getItem()))) return refuse(p, "goods");
                if (!data.list(id, p.getGameProfile().getName(), key.getPath(), stack.getCount(), (int) amount))
                    return refuse(p, "listed");
                stack.shrink(stack.getCount());
                p.getInventory().setChanged();
                return ok(p, "listing", data.offer(id).id(), Jewels.amount(amount));
            }
            case "cancel", "buy" -> {
                boolean buying = action.equals("buy");
                var lot = buying ? data.quote(amount) : data.offer(id);
                if (lot == null || !GOODS.contains(lot.item())) return refuse(p, "gone");
                if (buying && lot.seller().equals(id)) return refuse(p, "own");
                if (buying && !Jewels.charge(p.server, id, lot.price(), "Market purchase")) return refuse(p, "funds");
                data.remove(lot);
                if (buying) Jewels.pay(p.server, lot.seller(), lot.price(), "Market sale");
                Quests.give(p, goods(lot));
                return ok(p, buying ? "bought" : "cancelled", lot.id());
            }
            default -> throw new IllegalArgumentException(action);
        }
    }

    private static ItemStack goods(CivicData.Lot lot) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(lot.item())), lot.count());
    }

    private static int market(ServerPlayer p, int page) {
        var lots = CivicData.get(p.server).page(page);
        p.sendSystemMessage(text("market", page).withStyle(ChatFormatting.GOLD));
        if (lots.isEmpty()) return ok(p, "empty");
        for (var lot : lots) {
            if (!GOODS.contains(lot.item())) continue;
            var offer = text("offer", lot.id(), lot.name(), lot.count(), goods(lot).getHoverName(), Jewels.amount(lot.price()));
            p.sendSystemMessage(offer.withStyle(style -> style.withColor(ChatFormatting.AQUA)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/civic buy " + lot.id()))));
        }
        return 1;
    }
}
