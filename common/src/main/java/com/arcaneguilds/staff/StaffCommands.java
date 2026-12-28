package com.arcaneguilds.staff;

import com.arcaneguilds.core.launch.Firsts;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.Permissions;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.ArsenalRules;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.magic.item.SpellScrollItem;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Mastery;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.QuestStaff;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.world.bank.SkyBank;
import com.arcaneguilds.world.edolas.AnimaGate;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.arcaneguilds.world.spirit.SpiritWorld;
import com.arcaneguilds.world.tartaros.Tartaros;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * {@code /staff} (Evan, Dec 22 2026: "more intuitive and easier for us to go through quests and give ourselves and
 * other players stuff"). Alone it opens the staff menu ({@link StaffPanel}); every button there runs one of these short
 * commands or an older staff command. A player name at the end is optional: without one, it is you.
 */
public final class StaffCommands {
    private StaffCommands() {}

    /** What a command does to a player: a line saying what happened, or a {@link Refusal}. */
    private interface Act {
        String on(CommandContext<CommandSourceStack> c, ServerPlayer p) throws CommandSyntaxException;
    }

    /** Says why nothing happened, in red. */
    private static final class Refusal extends RuntimeException {
        Refusal(String why) {
            super(why, null, false, false);
        }
    }

    private static final List<String> REALMS = List.of("spawn", "edolas", "spirit_world", "tartaros", "sky_bank");

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("staff").requires(Permissions.require(Permissions.STAFF))
                .executes(c -> {
                    StaffPanel.open(c.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("names")
                        .then(com.arcaneguilds.pet.PetCommands.staffNames())
                        .then(com.arcaneguilds.magic.cosmetic.ExceedLooks.staffNames())
                        .then(com.arcaneguilds.land.GuildClaims.staffNames()))
                .then(number("level", "level", 1, 100, (c, p) -> {
                    needMagic(p);
                    Progression.setLevel(p, IntegerArgumentType.getInteger(c, "level"));
                    StaffSetups.refresh(p);
                    return name(p) + " is now " + rank(p);
                }))
                .then(number("prestige", "prestige", 0, 5, (c, p) -> {
                    needMagic(p);
                    Progression.setPrestige(p, IntegerArgumentType.getInteger(c, "prestige"));
                    StaffSetups.refresh(p);
                    return name(p) + " is now " + rank(p);
                }))
                .then(number("xp", "amount", 1, 100_000_000, (c, p) -> {
                    needMagic(p);
                    return name(p) + " got " + String.format(java.util.Locale.ROOT, "%,d",
                            Progression.addXp(p, IntegerArgumentType.getInteger(c, "amount"))) + " XP";
                }))
                .then(number("jewel", "amount", -100_000_000, 100_000_000, (c, p) -> {
                    int n = IntegerArgumentType.getInteger(c, "amount");
                    if (n >= 0) Jewels.pay(p, n, "FairyCraft: staff");
                    else Jewels.charge(p, Math.min(-(long) n, Jewels.balance(p)), "FairyCraft: staff");
                    ModNetwork.sync(p);
                    return name(p) + " now has " + Jewels.amount(Jewels.balance(p));
                }))
                .then(id("school", "school", () -> Arrays.stream(School.values()).map(s -> bare(s.id)), (c, p) -> {
                    var school = School.find(full(c, "school"));
                    if (school == null) throw new Refusal("There is no magic called " + path(c, "school"));
                    PracticeArena.leave(p);
                    PowerUps.stop(p, false);
                    Casting.clear(p);
                    StaffSetups.setSchool(PlayerStore.INSTANCE.magic(p), school);
                    StaffSetups.refresh(p);
                    return name(p) + " now uses " + school.title().getString();
                }))
                .then(self("heal", (c, p) -> {
                    StaffSetups.refresh(p);
                    return name(p) + " has full health, food and Mana, and no cooldowns";
                }))
                .then(self("loadout", (c, p) -> {
                    boolean on = LoadoutRules.toggleBypass(p);
                    return name(p) + (on ? " can change spells anywhere" : " needs a Loadout Lacrima to change spells again");
                }))
                .then(Commands.literal("learn")
                        .then(self("all", (c, p) -> {
                            needMagic(p);
                            var data = PlayerStore.INSTANCE.magic(p);
                            var catalog = MagicKits.active();
                            int n = 0;
                            for (String m : catalog.schools().get(data.schoolId()).poolMoves())
                                if (!data.loadout().learned().contains(m) && LoadoutRules.learn(catalog, data, m)) n++;
                            Wardrobe.onLearnMove(p, data);
                            ModNetwork.sync(p);
                            return name(p) + " learned " + n + " more spells, so all of them now";
                        }))
                        .then(id("spell", "spell", StaffCommands::poolMoves, (c, p) -> {
                            var data = PlayerStore.INSTANCE.magic(p);
                            String m = full(c, "spell");
                            if (!LoadoutRules.learn(MagicKits.active(), data, m)) throw new Refusal("That isn't a spell of " + name(p) + "'s magic");
                            Wardrobe.onLearnMove(p, data);
                            ModNetwork.sync(p);
                            return name(p) + " learned " + MagicKits.def(m).title();
                        })))
                .then(number("mastery", "level", 1, Mastery.MAX_LEVEL, (c, p) -> {
                    needMagic(p);
                    int level = IntegerArgumentType.getInteger(c, "level");
                    int n = Mastery.setAll(PlayerStore.INSTANCE.magic(p), level);
                    ModNetwork.sync(p);
                    return "All " + n + " spells of " + name(p) + "'s magic are now Level " + level;
                }))
                .then(id("scroll", "spell", StaffCommands::poolMoves, (c, p) -> {
                    var m = MagicKits.def(full(c, "spell"));
                    if (m == null) throw new Refusal("There is no spell called " + path(c, "spell"));
                    give(p, SpellScrollItem.of(ModRegistry.SPELL_SCROLL.get(), m.id(), 1));
                    return name(p) + " got the scroll of " + m.title();
                }))
                .then(Commands.literal("item")
                        .then(self("all", (c, p) -> {
                            needMagic(p);
                            int n = StaffSetups.fillArsenal(PlayerStore.INSTANCE.magic(p));
                            ModNetwork.sync(p);
                            return name(p) + " got " + n + " items, the rarest first, until their Arsenal was full";
                        }))
                        .then(id("give", "item", () -> MagicKits.active().schools().values().stream()
                                .flatMap(s -> s.arsenal().stream()).map(e -> bare(e.id())), (c, p) -> {
                            var data = PlayerStore.INSTANCE.magic(p);
                            String item = full(c, "item"), no = ArsenalRules.problem(MagicKits.active(), data, item);
                            if (no != null) throw new Refusal(no);
                            ArsenalRules.grant(MagicKits.active(), data, item);
                            ModNetwork.sync(p);
                            return name(p) + " got " + MagicKits.active().schools().get(data.schoolId()).arsenalEntry(item).title();
                        })))
                .then(id("armour", "set", () -> MagicKits.armour().town().keySet().stream().map(StaffCommands::bare), (c, p) -> {
                    String set = full(c, "set");
                    if (!MagicKits.armour().town().containsKey(set)) throw new Refusal("There is no armour set called " + bare(set));
                    for (var slot : com.arcaneguilds.magic.kit.ArmourCatalog.Slot.values())
                        give(p, com.arcaneguilds.magic.gear.FairyArmourItem.stack(slot, set));
                    return name(p) + " got the " + Armour.title(set).getString() + " set";
                }))
                .then(id("cosmetic", "look", () -> Stream.concat(Stream.of("all"), Wardrobe.all().stream().map(Wardrobe.Entry::id)), (c, p) -> {
                    String look = path(c, "look");
                    if (!look.equals("all") && Wardrobe.get(look) == null) throw new Refusal("There is no look called " + look);
                    return Wardrobe.grantFromCommand(p, look) ? name(p) + " unlocked " + (look.equals("all") ? "every look" : look)
                            : name(p) + " already had that";
                }))
                .then(Commands.literal("clear_monsters").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    int n = 0;
                    for (var m : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(100)))
                        if (m instanceof net.minecraft.world.entity.monster.Enemy) {
                            m.discard();
                            n++;
                        }
                    say(c, true, n + " monsters removed");
                    return n;
                }))
                .then(id("goto", "spot", () -> Stream.concat(REALMS.stream(), QuestStaff.allSpots().keySet().stream()), (c, p) -> {
                    String spot = spot(c);
                    return go(p, spot) + (p == c.getSource().getPlayer() ? "" : " (" + name(p) + ")");
                }))
                .then(Commands.literal("place").then(Commands.argument("spot", ResourceLocationArgument.id())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(QuestStaff.allSpots().keySet(), b))
                        .executes(c -> place(c, 6))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(2, 128))
                                .executes(c -> place(c, IntegerArgumentType.getInteger(c, "radius"))))))
                .then(Commands.literal("unplace").then(Commands.argument("spot", ResourceLocationArgument.id())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(QuestPlaces.of(c.getSource().getServer()).all().keySet(), b))
                        .executes(c -> {
                            boolean had = QuestStaff.remove(c.getSource().getServer(), spot(c));
                            say(c, had, had ? QuestStaff.spotName(spot(c)) + " removed" : "Nothing is placed under that name");
                            return had ? 1 : 0;
                        })))
                .then(Commands.literal("test")
                        .then(setup(StaffSetups.Setup.NEW)).then(setup(StaffSetups.Setup.MID))
                        .then(setup(StaffSetups.Setup.TARTAROS)).then(setup(StaffSetups.Setup.MAX)))
                .then(self("restore", (c, p) -> {
                    if (!StaffSetups.testing(p)) throw new Refusal(name(p) + " isn't a test character");
                    if (!StaffSetups.restore(p)) throw new Refusal("The saved character couldn't be read, so nothing was changed");
                    return name(p) + "'s real character is back";
                }))
                .then(Commands.literal("quest")
                        .then(self("next", (c, p) -> {
                            var q = QuestStaff.tracked(p);
                            if (q == null) throw new Refusal(name(p) + " isn't on a quest");
                            return finishStep(p, q);
                        }))
                        .then(quest("start", (p, q) -> {
                            if (!Quests.start(p, q)) throw new Refusal(name(p) + " is already on that quest");
                            Quests.track(p, q.id());
                            return name(p) + " started " + q.title();
                        }))
                        .then(quest("step", StaffCommands::finishStep))
                        .then(quest("finish", (p, q) -> {
                            QuestStaff.finish(p, q);
                            return name(p) + " finished " + q.title();
                        }))
                        .then(quest("forget", (p, q) -> {
                            QuestStaff.clearFoes(p, q);
                            Quests.reset(p, q.id());
                            return name(p) + " can take " + q.title() + " again";
                        }))
                        .then(self("forget_all", (c, p) -> {
                            Quests.reset(p, null);
                            return "Every quest of " + name(p) + " is forgotten";
                        }))
                        .then(quest("goto", (p, q) -> {
                            String spot = QuestStaff.spot(p, q);
                            if (spot.isBlank()) throw new Refusal("This step can be done anywhere: " + QuestStaff.stepText(p, q));
                            return go(p, spot);
                        }))
                        .then(id("open", "chapter", () -> QuestCatalog.active().chapters().keySet().stream(), (c, p) -> {
                            var chapter = QuestCatalog.active().chapter(path(c, "chapter"));
                            if (chapter == null) throw new Refusal("There is no chapter called " + path(c, "chapter"));
                            int n = QuestStaff.openChapter(p, chapter);
                            return chapter.title() + " is open for " + name(p) + " (" + n + " earlier quests marked done, nothing paid)";
                        }))));
    }

    // ------------------------------------------------------------------ building blocks

    private static ArgumentBuilder<CommandSourceStack, ?> who(ArgumentBuilder<CommandSourceStack, ?> b, Act act) {
        return b.executes(c -> run(c, c.getSource().getPlayerOrException(), act))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(c -> run(c, EntityArgument.getPlayer(c, "player"), act)));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> self(String word, Act act) {
        return who(Commands.literal(word), act);
    }

    private static ArgumentBuilder<CommandSourceStack, ?> number(String word, String arg, int min, int max, Act act) {
        return Commands.literal(word).then(who(Commands.argument(arg, IntegerArgumentType.integer(min, max)), act));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> id(String word, String arg, Supplier<Stream<String>> ids, Act act) {
        return Commands.literal(word).then(who(Commands.argument(arg, ResourceLocationArgument.id())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(ids.get(), b)), act));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> quest(String word, java.util.function.BiFunction<ServerPlayer, QuestCatalog.Quest, String> act) {
        return id(word, "quest", () -> QuestCatalog.active().quests().keySet().stream(), (c, p) -> {
            var q = QuestCatalog.active().quest(path(c, "quest"));
            if (q == null) throw new Refusal("There is no quest called " + path(c, "quest"));
            return act.apply(p, q);
        });
    }

    private static ArgumentBuilder<CommandSourceStack, ?> setup(StaffSetups.Setup s) {
        return self(s.id(), (c, p) -> {
            StaffSetups.apply(p, s);
            return name(p) + " is now a test character: " + s.title + ". /staff restore brings the real one back";
        });
    }

    private static int run(CommandContext<CommandSourceStack> c, ServerPlayer p, Act act) throws CommandSyntaxException {
        String said;
        boolean ok = true;
        Firsts.paused = true;
        try {
            said = act.on(c, p);
        } catch (Refusal e) {
            said = e.getMessage();
            ok = false;
        } finally {
            Firsts.paused = false;
        }
        say(c, ok, said);
        return ok ? 1 : 0;
    }

    private static void say(CommandContext<CommandSourceStack> c, boolean ok, String line) {
        if (ok) c.getSource().sendSuccess(() -> Component.literal(line), true);
        else c.getSource().sendFailure(Component.literal(line));
    }

    private static String finishStep(ServerPlayer p, QuestCatalog.Quest q) {
        if (!Quests.active(p, q.id())) throw new Refusal(name(p) + " isn't on " + q.title() + " yet: start it first");
        String was = QuestStaff.stepText(p, q);
        QuestStaff.finishStep(p, q);
        return "Done: " + was + (Quests.active(p, q.id()) ? ". Next: " + QuestStaff.stepText(p, q) : ". " + q.title() + " is finished");
    }

    private static int place(CommandContext<CommandSourceStack> c, int radius) throws CommandSyntaxException {
        String spot = spot(c);
        boolean ok = QuestStaff.placeHere(c.getSource().getPlayerOrException(), spot, radius);
        say(c, ok, ok ? QuestStaff.spotName(spot) + " is now here" : "There is no quest person called " + spot);
        return ok ? 1 : 0;
    }

    /** Takes a player to a realm or a quest spot; says where they are now. */
    static String go(ServerPlayer p, String spot) {
        switch (spot) {
            case "spawn" -> {
                EdolasSpawn.sendHome(p);
                return "At the world spawn";
            }
            case "edolas" -> {
                if (Edolas.contains(p)) throw new Refusal("Already in Edolas");
                AnimaGate.enter(p);
                return "In Edolas";
            }
            case "spirit_world" -> {
                if (!SpiritWorld.enter(p)) throw new Refusal("The Spirit World isn't on this server");
                return "In the Celestial Spirit World";
            }
            case "tartaros" -> {
                if (!Tartaros.enter(p)) throw new Refusal("The Dark Cube isn't on this server");
                return "In the Cube";
            }
            case "sky_bank" -> {
                if (!SkyBank.arrive(p)) throw new Refusal("The Sky Bank isn't built yet: /skybank build");
                return "At the Sky Bank";
            }
            default -> {
                var place = QuestPlaces.of(p.server).get(spot);
                var level = place == null ? null : p.server.getLevel(place.dimension());
                if (level == null) throw new Refusal("Nobody has placed " + QuestStaff.spotName(spot)
                        + " yet. Stand where it should be and run /staff place " + spot);
                boolean person = spot.startsWith(QuestPlaces.NPC);
                var at = place.pos();
                level.getChunkAt(at);
                p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + (person ? 2.5 : .5), person ? 180 : p.getYRot(), 0);
                p.resetFallDistance();
                return "At " + QuestStaff.spotName(spot);
            }
        }
    }

    private static void needMagic(ServerPlayer p) {
        if (!PlayerStore.INSTANCE.magic(p).hasChosen()) throw new Refusal(name(p) + " hasn't picked a magic yet: /staff school <school>");
    }

    private static void give(ServerPlayer p, net.minecraft.world.item.ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    static String rank(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
        return MageRank.formatLabel(d.level(), d.prestige());
    }

    static String name(ServerPlayer p) {
        return p.getGameProfile().getName();
    }

    static String bare(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    private static Stream<String> poolMoves() {
        var out = new ArrayList<String>();
        for (var s : MagicKits.active().schools().values()) for (String m : s.poolMoves()) out.add(bare(m));
        return out.stream();
    }

    private static String path(CommandContext<CommandSourceStack> c, String arg) {
        return ResourceLocationArgument.getId(c, arg).getPath();
    }

    /** A typed id without a namespace is one of ours. */
    private static String full(CommandContext<CommandSourceStack> c, String arg) {
        var id = ResourceLocationArgument.getId(c, arg);
        return id.getNamespace().equals("minecraft") ? "arcaneguilds:" + id.getPath() : id.toString();
    }

    private static String spot(CommandContext<CommandSourceStack> c) {
        var id = ResourceLocationArgument.getId(c, "spot");
        return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
    }
}
