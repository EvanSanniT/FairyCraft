package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.staff.StaffSetups;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

public final class Bestiary {
    private Bestiary() {}

    private static final String KEY = "arcaneguilds.bestiary";

    public static void init() {
        CommandRegistrationEvent.EVENT.register((d, access, env) -> d.register(Commands.literal("bestiary")
                .executes(c -> show(c.getSource().getPlayerOrException(), 1))
                .then(Commands.argument("page", IntegerArgumentType.integer(1, BestiaryRules.PAGES))
                        .executes(c -> show(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "page"))))));
        EntityEvent.LIVING_DEATH.register((victim, source) -> {
            if (victim instanceof Mob mob && WildMobs.wild(mob) && source != null
                    && QuestFoes.player(source.getEntity()) instanceof ServerPlayer p && eligible(p) && QuestFoes.mayFight(p, mob))
                note(p, mob, true);
            return EventResult.pass();
        });
        // Stagger players. No chunk loads or scheduled map broadcasts.
        TickEvent.SERVER_POST.register(server -> {
            for (var p : server.getPlayerList().getPlayers()) {
                if ((server.getTickCount() + p.getId()) % 40 != 0 || !eligible(p)) continue;
                var log = PlayerStore.INSTANCE.extra(p).getCompound(KEY);
                if (log.getBoolean("complete")) continue;
                for (var mob : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), WildMobs::wild)) {
                    if (mob.isAlive() && !log.contains(id(mob)) && p.distanceToSqr(mob) <= 256
                            && !mob.isInvisibleTo(p) && QuestFoes.mayFight(p, mob) && p.hasLineOfSight(mob))
                        note(p, mob, false);
                }
            }
        });
    }

    private static boolean eligible(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !StaffSetups.testing(p);
    }

    private static String id(Mob mob) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
    }

    private static void note(ServerPlayer p, Mob mob, boolean kill) {
        var extra = PlayerStore.INSTANCE.extra(p);
        var log = extra.getCompound(KEY);
        String id = id(mob);
        boolean first = BestiaryRules.record(log, id, kill, kill && PlayerStore.INSTANCE.extra(mob).getBoolean(WildLords.TAG));
        extra.put(KEY, log);
        if (first) {
            p.displayClientMessage(Component.translatable("bestiary.arcaneguilds.new", mob.getType().getDescription())
                    .withStyle(ChatFormatting.GOLD), true);
            if (BestiaryRules.ALL.stream().allMatch(s -> log.contains(s.id()))) {
                log.putBoolean("complete", true);
                Quests.grantTitle(p, "Field Naturalist");
            }
        }
        if (kill && log.getInt(id) == BestiaryRules.MASTERY
                && BestiaryRules.ALL.stream().allMatch(s -> log.getInt(s.id()) >= BestiaryRules.MASTERY))
            Quests.grantTitle(p, "Master Tracker");
    }

    public static CompoundTag book(ServerPlayer p) {
        return BestiaryRules.book(PlayerStore.INSTANCE.extra(p).getCompound(KEY));
    }

    private static Component link(int page, String key) {
        return Component.translatable("bestiary.arcaneguilds." + key).withStyle(s -> s.withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/bestiary " + page)));
    }

    private static int show(ServerPlayer p, int page) {
        var book = book(p);
        var entries = book.getList("entries", Tag.TAG_COMPOUND);
        p.sendSystemMessage(Component.translatable("bestiary.arcaneguilds.header", book.getInt("seen"), entries.size(),
                book.getInt("bosses")).withStyle(ChatFormatting.GOLD));
        p.sendSystemMessage(Component.translatable("bestiary.arcaneguilds.reveal").withStyle(ChatFormatting.GRAY));
        for (int i = (page - 1) * BestiaryRules.PAGE; i < Math.min(entries.size(), page * BestiaryRules.PAGE); i++) {
            var e = entries.getCompound(i);
            if (!e.getBoolean("seen")) {
                p.sendSystemMessage(Component.literal("???").withStyle(ChatFormatting.DARK_GRAY));
                continue;
            }
            var line = Component.translatable("bestiary.arcaneguilds.line", e.getString("name"), e.getInt("kills"),
                    e.getInt("bosses")).withStyle(ChatFormatting.YELLOW);
            if (e.contains("hint")) line.append(Component.literal("  " + e.getString("hint")).withStyle(ChatFormatting.WHITE));
            if (e.contains("drops")) line.append("  ").append(Component.translatable("bestiary.arcaneguilds.loot",
                    e.getString("drops")).withStyle(ChatFormatting.GREEN));
            p.sendSystemMessage(line);
        }
        p.sendSystemMessage(Component.translatable("bestiary.arcaneguilds.titles").withStyle(ChatFormatting.GRAY));
        var nav = Component.translatable("bestiary.arcaneguilds.page", page, BestiaryRules.PAGES);
        if (page > 1) nav.append("  ").append(link(page - 1, "prev"));
        if (page < BestiaryRules.PAGES) nav.append("  ").append(link(page + 1, "next"));
        p.sendSystemMessage(nav);
        return 1;
    }
}
