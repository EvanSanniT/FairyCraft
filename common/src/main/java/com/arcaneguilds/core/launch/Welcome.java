package com.arcaneguilds.core.launch;

import com.arcaneguilds.core.KeyText;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.quest.Lessons;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.QuestRating;
import com.arcaneguilds.quest.QuestVillage;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.TrainingGrounds;
import com.arcaneguilds.world.bank.SkyBank;
import com.arcaneguilds.world.edolas.EdolasData;
import com.arcaneguilds.world.tartaros.TartarosRules;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The join line and {@code /guide} (Evan, Dec 18 2026). Plain {@code /guide} says what to do next and lists the topics;
 * each topic is a few short lines. Keys are sent as keybinds, so every player reads their own. The join line also
 * carries Xaero's fair-play code ({@link LaunchRules#XAERO_FAIR_PLAY}), so the map's entity radar stays off.
 */
public final class Welcome {
    private Welcome() {}

    public enum Topic {
        BASICS, MAGIC, GUILDS, MONEY, REALMS;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What {@code /guide} tells a player to do next; {@code id} is the lang key's last part. */
    public record Step(String id, Component line) {}

    /** The tutorial is offered up to this level; past it a mage clearly knows how to cast. */
    public static final int TUTORIAL_LEVEL = 20;

    private static MutableComponent text(String id, Object... args) {
        return Component.translatable("guide.arcaneguilds." + id, args);
    }

    /** A FairyCraft key as this player has it bound. */
    private static Component key(String id) {
        return Component.keybind("key.arcaneguilds." + id).withStyle(ChatFormatting.YELLOW);
    }

    /** Clickable text that runs {@code command}, which also shows on hover. */
    public static MutableComponent button(Component label, String command) {
        return Component.literal("[").append(label).append("]").withStyle(s -> s.withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
    }

    public static void login(ServerPlayer p) {
        if (PlayerStore.INSTANCE.magic(p).hasChosen()) com.arcaneguilds.quest.Seasons.news(p);
        p.sendSystemMessage(Component.literal("Welcome to FairyCraft! Type /guide to get started.")
                .withStyle(s -> s.withColor(ChatFormatting.GOLD)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/guide")))
                .append(Component.literal(LaunchRules.XAERO_FAIR_PLAY)));
    }

    // ------------------------------------------------------------------ what to do next

    public static Step next(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        if (!d.hasChosen()) return step("pick", key("ledger"), button(text("open_ledger"), "/ledger"));
        var state = new CompoundTag();
        Quests.writeHud(p, state);
        var quest = state.getCompound("quest");
        if (!quest.isEmpty()) {
            String count = quest.contains("need") ? " (" + quest.getInt("have") + "/" + quest.getInt("need") + ")" : "";
            var line = KeyText.of(quest.getString("task") + count);
            return step("quest", quest.getString("title"), TrainingGrounds.wanted(p) ? line.append(". ").append(TrainingGrounds.button()) : line);
        }
        var lesson = d.prestige() == 0 && d.level() < TUTORIAL_LEVEL ? Quests.nextLesson(p) : null;
        if (lesson != null) {
            if (TrainingGrounds.stands(p.server)) return step("tutorial", TrainingGrounds.button());
            var giver = QuestCatalog.active().npcs().get(lesson.giver());
            return giver == null || Quests.unplaced(p, lesson.giver())
                    ? step("tutorial", button(text("start_tutorial"), "/guide tutorial"))
                    : step("trainer", giver.title());
        }
        var story = Quests.nextStory(p);
        if (story != null && !Quests.startedStory(p)) return story(p, story);
        if (GuildData.get(p.server).of(p.getUUID()) == null)
            return step("guild", button(text("topic.guilds"), "/guide guilds"));
        if (!WeeklyBounty.isDoneThisWeek(p)) return new Step("bounty", WeeklyBounty.line(p));
        if (story != null) return story(p, story);
        int max = MagicKits.progression().maxLevel();
        if (d.level() < max) {
            for (var rank : MageRank.values())
                if (d.level() < rank.minLevel) return step("rank", rank.letter, rank.minLevel);
            return step("level", max);
        }
        return d.prestige() < MagicKits.progression().prestigeMax() ? step("prestige", key("ledger")) : step("done");
    }

    /** Who gives the story quest, and where they stand when it is this world. */
    private static Step story(ServerPlayer p, QuestCatalog.Quest q) {
        String giver = QuestCatalog.active().npcs().get(q.giver()).title();
        var at = QuestPlaces.of(p.server).get(QuestPlaces.NPC + q.giver());
        var step = at != null && at.dimension() == p.level().dimension()
                ? step("story_at", giver, q.title(), at.pos().getX(), at.pos().getY(), at.pos().getZ())
                : step("story", giver, q.title());
        return QuestVillage.leadsTo(p, q.giver()) ? new Step(step.id(), step.line().copy().append(" ").append(QuestVillage.button())) : step;
    }

    private static Step step(String id, Object... args) {
        return new Step(id, text("next." + id, args));
    }

    // ------------------------------------------------------------------ topics

    public static List<Component> topic(MinecraftServer server, Topic topic) {
        var out = new ArrayList<Component>();
        switch (topic) {
            case BASICS -> {
                out.add(text("basics.1", key("ledger")));
                out.add(text("basics.2", MageRank.C.minLevel, MageRank.B.minLevel, MageRank.A.minLevel,
                        MageRank.S.minLevel, MagicKits.progression().maxLevel()));
                out.add(text("basics.3"));
                out.add(text("basics.4"));
            }
            case MAGIC -> {
                out.add(text("magic.1", Component.keybind("key.sneak").withStyle(ChatFormatting.YELLOW), key("cast")));
                out.add(text("magic.2", key("charge_mana_hold"), key("dodge_key")));
                out.add(text("magic.3", key("exit_form"), key("swap_item")));
                out.add(text("magic.4", key("movement_form"), MageRank.prestigeRoman(TravelModes.UNLOCK_PRESTIGE)));
                out.add(text("magic.5"));
                out.add(text("magic.6", key("unison_raid")));
            }
            case GUILDS -> {
                out.add(text("guilds.1"));
                out.add(text("guilds.2"));
                out.add(text("guilds.3"));
                out.add(text("guilds.4", LaunchRules.FOUNDING_GUILDS));
            }
            case MONEY -> {
                out.add(text("money.1", QuestRating.PAY_MIN / 1000 + ",000", QuestRating.PAY_MAX / 1000 + ",000"));
                out.add(text("money.2", key("ledger")));
                out.add(text(Jewels.usingJewelEconomy() ? "money.bank" : "money.wallet"));
                if (SkyBank.built(server)) out.add(text("money.warp"));
                // The auction house has its own command; the line shows once this server has it.
                if (server.getCommands().getDispatcher().getRoot().getChild("ah") != null) out.add(text("money.ah"));
            }
            case REALMS -> {
                out.add(text("realms.1", EdolasData.get(server).gateLevel()));
                out.add(text("realms.2"));
                out.add(text("realms.3", com.arcaneguilds.magic.progress.MageRank.prestigeRoman(TartarosRules.MIN_PRESTIGE)));
                out.add(text("realms.4"));
            }
        }
        return out;
    }

    private static Component topicList() {
        var line = text("topics").withStyle(ChatFormatting.GRAY);
        for (var t : Topic.values()) line.append(" ").append(button(text("topic." + t.id()), "/guide " + t.id()));
        return line;
    }

    // ------------------------------------------------------------------ commands

    private static int overview(CommandSourceStack src) {
        src.sendSuccess(() -> text("title").withStyle(ChatFormatting.GOLD), false);
        var p = src.getPlayer();
        if (p != null) src.sendSuccess(() -> text("next", next(p).line()).withStyle(ChatFormatting.WHITE), false);
        src.sendSuccess(Welcome::topicList, false);
        src.sendSuccess(() -> text("book").withStyle(ChatFormatting.GRAY).append(" ")
                .append(button(text("open_book"), "/guide book")).append(" ").append(wiki()), false);
        return 1;
    }

    /** The player wiki, made by tools/wiki/build_wiki.py. Never the repository: players must not be led there (Evan, Dec 22). */
    public static final String WIKI = "https://fairycraft-wiki.pages.dev";

    private static Component wiki() {
        return button(text("open_wiki"), WIKI).withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, WIKI)));
    }

    /** Opens the Guidebook on the player's screen. */
    private static int book(ServerPlayer p) {
        var t = new CompoundTag();
        t.putString("phase", "guide_open");
        ModNetwork.sendEffect(p, t);
        return 1;
    }

    private static int show(CommandSourceStack src, Topic topic) {
        src.sendSuccess(() -> text("topic." + topic.id()).withStyle(ChatFormatting.GOLD), false);
        for (var line : topic(src.getServer(), topic))
            src.sendSuccess(() -> Component.literal("• ").append(line).withStyle(ChatFormatting.WHITE), false);
        src.sendSuccess(Welcome::topicList, false);
        Quests.onAction(src.getPlayer(), "guide");
        return 1;
    }

    /** Repeats the live tutorial step, or starts the next tutorial quest for a mage who wants it (nobody is put on it unasked but brand-new mages). */
    private static int tutorial(ServerPlayer p) {
        if (PlayerStore.INSTANCE.magic(p).hasChosen() && (Lessons.remind(p) || Quests.startLesson(p))) return 1;
        p.sendSystemMessage(text("next", next(p).line()));
        return 0;
    }

    public static void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        var guide = Commands.literal("guide").executes(c -> overview(c.getSource()))
                .then(Commands.literal("book").executes(c -> book(c.getSource().getPlayerOrException())))
                .then(Commands.literal("tutorial").executes(c -> tutorial(c.getSource().getPlayerOrException())));
        guide.then(Commands.literal("hints").executes(c -> {
            boolean on = Quests.switchHints(c.getSource().getPlayerOrException());
            c.getSource().sendSuccess(() -> text(on ? "hints.on" : "hints.off"), false);
            return 1;
        }));
        for (var t : Topic.values())
            guide.then(Commands.literal(t.id()).executes(c -> show(c.getSource(), t)));
        dispatcher.register(guide);
        dispatcher.register(Commands.literal("wiki").executes(c -> {
            c.getSource().sendSuccess(() -> text("wiki").append(" ").append(wiki()), false);
            return 1;
        }));
    }
}
