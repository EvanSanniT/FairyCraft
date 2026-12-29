package com.arcaneguilds.staff;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.Permissions;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.magic.progress.Mastery;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestCatalog.Quest;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.QuestStaff;
import com.arcaneguilds.quest.QuestWorld;
import com.arcaneguilds.quest.TrialRules;
import com.arcaneguilds.quest.WorldEvents;
import com.arcaneguilds.world.edolas.boss.BossRules;
import com.arcaneguilds.world.spirit.ZodiacRules;
import com.arcaneguilds.world.tartaros.GateBossRules;
import net.minecraft.commands.CommandSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

/**
 * What the staff menu shows. The server builds each page as plain rows of text with buttons, and each button is a
 * command; the client only draws them. So a button can never do more than the same command typed by the same player.
 */
public final class StaffPanel {
    private StaffPanel() {}

    public static final java.util.List<String> TABS = java.util.List.of("quests", "player", "give", "tests", "world", "players");
    static final int GREEN = 0xff4e8a3a, GOLD = 0xffc9922a, RED = 0xffa8402e, GREY = 0xff9c8a6e, BLUE = 0xff3a6fa8;

    static void open(ServerPlayer p) {
        send(p, "quests", "", p.getGameProfile().getName(), "", true);
    }

    static boolean allowed(ServerPlayer p) {
        return Permissions.require(Permissions.STAFF).test(p.createCommandSourceStack());
    }

    /** From the client: {@code tab|section|player}, and for a button also {@code |command}. */
    public static void intent(ServerPlayer p, String payload, boolean run) {
        if (!allowed(p)) return;
        String[] a = payload.split("\\|", 4);
        if (a.length < 3) return;
        String said = run && a.length == 4 ? perform(p, a[3]) : "";
        send(p, a[0], a[1], a[2], said, false);
    }

    /** Runs a button's command as the player who pressed it; returns what it answered. */
    static String perform(ServerPlayer p, String command) {
        var said = new StringBuilder();
        var listen = new CommandSource() {
            @Override
            public void sendSystemMessage(Component line) {
                if (!said.isEmpty()) said.append(" · ");
                said.append(line.getString());
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return true;
            }
        };
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSource(listen), command);
        return said.length() > 300 ? said.substring(0, 300) : said.toString();
    }

    private static void send(ServerPlayer p, String tab, String section, String target, String said, boolean open) {
        var t = view(p, tab, section, target);
        t.putString("said", said);
        t.putBoolean("open", open);
        ModNetwork.sendEffect(p, t);
    }

    // ------------------------------------------------------------------ pages

    private static final class Page {
        final ListTag sections = new ListTag(), rows = new ListTag();
        String section;
        private CompoundTag row;
        private ListTag buttons;

        Page(String section) {
            this.section = section;
        }

        void heading(String title) {
            var t = new CompoundTag();
            t.putString("title", title);
            sections.add(t);
        }

        void section(String id, String title, String count) {
            var t = new CompoundTag();
            t.putString("id", id);
            t.putString("title", title);
            if (!count.isEmpty()) t.putString("count", count);
            sections.add(t);
        }

        Page row(String title, String sub, int colour) {
            row = new CompoundTag();
            row.putString("title", title);
            if (!sub.isBlank()) row.putString("sub", sub);
            row.putInt("colour", colour);
            buttons = new ListTag();
            row.put("buttons", buttons);
            rows.add(row);
            return this;
        }

        Page tip(String lines) {
            row.putString("tip", lines);
            return this;
        }

        Page button(String label, String command) {
            return button(label, command, "");
        }

        /** {@code how}: "sure" asks for a second click, "close" shuts the menu so you see what happens. */
        Page button(String label, String command, String how) {
            var b = new CompoundTag();
            b.putString("label", label);
            b.putString("run", command);
            if (!how.isEmpty()) b.putString("how", how);
            buttons.add(b);
            return this;
        }
    }

    /** One page of the menu, for {@code target} (or the viewer when that player has left). */
    public static CompoundTag view(ServerPlayer viewer, String tab, String section, String target) {
        var who = viewer.server.getPlayerList().getPlayerByName(target);
        if (who == null) who = viewer;
        if (!TABS.contains(tab)) tab = "quests";
        var page = new Page(section);
        switch (tab) {
            case "player" -> player(page, who);
            case "give" -> give(page, who);
            case "tests" -> tests(page, who);
            case "world" -> world(page, who);
            case "players" -> players(page, viewer);
            default -> quests(page, who);
        }
        var t = new CompoundTag();
        t.putString("phase", "staff_panel");
        t.putString("tab", tab);
        t.putString("section", page.section);
        t.putString("target", StaffCommands.name(who));
        var d = PlayerStore.INSTANCE.magic(who);
        t.putString("about", (d.hasChosen() ? d.school.title().getString() + ", " + StaffCommands.rank(who) : "No magic yet")
                + (StaffSetups.testing(who) ? " · TEST CHARACTER" : ""));
        t.put("sections", page.sections);
        t.put("rows", page.rows);
        return t;
    }

    private static void players(Page g, ServerPlayer viewer) {
        for (var p : viewer.server.getPlayerList().getPlayers()) {
            var d = PlayerStore.INSTANCE.magic(p);
            g.row(StaffCommands.name(p), d.hasChosen() ? d.school.title().getString() + ", " + StaffCommands.rank(p) : "No magic yet",
                    p == viewer ? GOLD : BLUE).button("Pick", "@" + StaffCommands.name(p));
            if (p != viewer) g.button("Go to", "tp " + StaffCommands.name(viewer) + " " + StaffCommands.name(p), "close")
                    .button("Bring here", "tp " + StaffCommands.name(p) + " " + StaffCommands.name(viewer), "close");
        }
    }

    private static void quests(Page g, ServerPlayer p) {
        var catalog = QuestCatalog.active();
        String me = " " + StaffCommands.name(p);
        var spots = QuestStaff.allSpots();
        var set = QuestPlaces.of(p.server);
        long missing = spots.keySet().stream().filter(s -> set.get(s) == null).count();
        g.section("now", "On right now", "");
        g.section("missing", "Not placed yet", String.valueOf(missing));
        g.section("placed", "Placed spots", String.valueOf(set.all().size()));
        g.section("all", "Search all quests", "");
        String kind = "";
        for (var c : catalog.ordered()) {
            String k = switch (c.kind()) {
                case STORY -> "Story, in order";
                case SIDE -> "Side stories";
                case TUTORIAL -> "Tutorial";
                case DAILY -> "Daily jobs";
                case WEEKLY -> "Weekly jobs";
            };
            if (!k.equals(kind)) g.heading(kind = k);
            var quests = catalog.quests(c);
            g.section(c.id(), c.title(), quests.stream().filter(q -> QuestStaff.state(p, q) == 3).count() + "/" + quests.size());
        }
        var chapter = catalog.chapter(g.section);
        if (chapter == null && !java.util.List.of("missing", "placed", "all").contains(g.section)) g.section = "now";
        switch (g.section) {
            case "now" -> {
                for (var q : catalog.quests().values()) if (QuestStaff.state(p, q) == 2) quest(g, p, q, me);
                if (g.rows.isEmpty()) g.row("Not on a quest", "Pick a chapter on the left, then Start.", GREY);
                g.row("Every quest", "Start over as if this player never did a quest. Items and XP stay.", RED)
                        .button("Forget all", "staff quest forget_all" + me, "sure");
            }
            case "missing" -> {
                if (QuestWorld.busy()) g.row("Placing the quest world", "It goes on by itself. Open this page again to see what is left.", BLUE)
                        .button("How far?", "fc quest setup status", "close");
                else if (missing > 0) g.row("All of them at once", "Puts people and places in town and builds the missing landmarks", GOLD)
                        .tip("Takes a few minutes while everyone keeps playing. Spots you set yourself stay, and nothing anyone built is covered."
                                + "\nUndo it under Placed spots.")
                        .button("Place all", "fc quest setup", "sure");
                spots.forEach((s, used) -> {
                    if (set.get(s) != null) return;
                    g.row(QuestStaff.spotName(s), (s.startsWith(QuestPlaces.NPC) ? "Person" : "Place") + " for " + String.join(", ", used), RED)
                            .tip(s.startsWith(QuestPlaces.NPC) ? "Stand where they should be, facing the way they should look."
                                    : "Stand in the middle of the spot. For another size: /staff place " + s + " <radius>")
                            .button("Place here", "staff place " + s);
                });
            }
            case "placed" -> {
                if (QuestWorld.placedAny(p.server)) g.row("Everything Place all did", "Takes the landmarks away, puts the ground back, and removes those people and places", GREY)
                        .button("Undo all", "fc quest setup undo all", "sure");
                set.all().forEach((s, at) -> g.row(QuestStaff.spotName(s),
                            at.pos().toShortString() + " in " + at.dimension().location().getPath() + ", radius " + at.radius(), GREEN)
                    .button("Go", "staff goto " + s + me, "close").button("Remove", "staff unplace " + s, "sure"));
            }
            case "all" -> catalog.quests().values().forEach(q -> quest(g, p, q, me, true));
            default -> {
                g.row("The whole chapter", "Power rating " + chapter.rating() + ". Open marks everything before it as done and pays nothing.", GREY)
                        .button("Open it", "staff quest open " + chapter.id() + me);
                for (var q : catalog.quests(chapter)) quest(g, p, q, me);
            }
        }
    }

    private static void quest(Page g, ServerPlayer p, Quest q, String me) {
        quest(g, p, q, me, false);
    }

    /** {@code brief}: for the list of every quest, which has to fit in one packet. The chapter's own page says the rest. */
    private static void quest(Page g, ServerPlayer p, Quest q, String me, boolean brief) {
        int state = QuestStaff.state(p, q), step = state == 2 ? QuestStaff.step(p, q) : 0;
        var catalog = QuestCatalog.active();
        var missing = QuestStaff.missing(p.server, q);
        String sub = switch (state) {
            case 2 -> step < 0 ? "All steps done: hand it in" : "Step " + (step + 1) + " of " + q.tasks().size() + ": " + QuestStaff.stepText(p, q);
            case 3 -> "Done";
            case 1 -> "Ready to start";
            default -> "Locked, but Start works anyway";
        };
        if (!missing.isEmpty()) sub += " · " + missing.size() + (missing.size() == 1 ? " spot" : " spots") + " not placed";
        g.row(q.title(), sub, state == 3 ? GREEN : state == 2 ? BLUE : state == 1 ? GOLD : GREY);
        var tip = new StringBuilder(brief ? "" : q.summary());
        var giver = catalog.npcs().get(q.giver());
        if (giver != null) tip.append("\nFrom: ").append(giver.title());
        int i = 1;
        for (String t : QuestStaff.taskTexts(q)) tip.append("\n").append(i++).append(". ").append(t);
        tip.append("\nPays: ").append(QuestStaff.reward(q));
        if (!brief) for (String s : missing) tip.append("\nNot placed: ").append(QuestStaff.spotName(s));
        g.tip(tip.toString().strip());
        if (state == 2) g.button("Finish step", "staff quest step " + q.id() + me);
        else g.button(state == 3 ? "Again" : "Start", "staff quest start " + q.id() + me);
        g.button("Finish", "staff quest finish " + q.id() + me);
        g.button("Go", "staff quest goto " + q.id() + me, "close");
        if (state >= 2) g.button("Forget", "staff quest forget " + q.id() + me);
    }

    private static void player(Page g, ServerPlayer p) {
        String name = StaffCommands.name(p), me = " " + name;
        var d = PlayerStore.INSTANCE.magic(p);
        g.section("progress", "Level and power", "");
        g.section("magic", "Magic", "");
        g.section("lost", "Lost Magic", "");
        g.section("stats", "Stats", "");
        switch (g.section) {
            case "magic", "lost" -> {
                boolean lost = g.section.equals("lost");
                for (var s : School.values()) {
                    if (s.lostMagic != lost) continue;
                    boolean on = d.school == s;
                    g.row(s.title().getString(), on ? "Their magic now" : "", on ? GREEN : GREY);
                    if (!on) g.button("Switch to", "staff school " + StaffCommands.bare(s.id) + me);
                }
            }
            case "stats" -> {
                for (var st : Stat.values()) {
                    int n = d.stat(st);
                    String does = Stats.describe(st, n, d.prestige(), d.schoolId());
                    // The row's title already says "Focus: 120", and the hover text has room for all of it.
                    g.row(st.title + ": " + n, does.substring(does.indexOf(": ") + 2), st.color).tip(does);
                    for (int by : new int[]{-100, -10, 10, 100})
                        g.button((by > 0 ? "+" : "") + by, "fc stats set" + me + " " + st.id + " " + Math.max(0, n + by));
                }
                g.row("Back to normal", "Points follow the level again. From Prestige III they are the player's to place.", GREY)
                        .button("Reset", "fc stats auto" + me, "sure");
            }
            default -> {
                g.section = "progress";
                g.row("Heal", "Full health, food and Mana, no cooldowns", GREEN).button("Heal", "staff heal" + me);
                g.row("Level " + d.level(), "Keeps the prestige", GOLD);
                for (int n : new int[]{1, 10, 25, 50, 75, 100}) g.button(String.valueOf(n), "staff level " + n + me);
                g.row("Fine-tune the level", "", GOLD);
                for (int by : new int[]{-5, -1, 1, 5})
                    g.button((by > 0 ? "+" : "") + by, "staff level " + Math.clamp(d.level() + by, 1, 100) + me);
                g.row("Prestige " + d.prestige(), "Keeps the level", GOLD);
                for (int n = 0; n <= 5; n++) g.button(String.valueOf(n), "staff prestige " + n + me);
                g.row("XP", String.format(Locale.ROOT, "%,d so far", d.xp()), GOLD);
                for (int n : new int[]{1_000, 10_000, 100_000}) g.button("+" + n / 1000 + "k", "staff xp " + n + me);
                g.row("Jewel", Jewels.amount(Jewels.balance(p)), GOLD);
                for (int n : new int[]{-50_000, 50_000, 500_000}) g.button((n > 0 ? "+" : "") + n / 1000 + "k", "staff jewel " + n + me);
                g.row("Change spells anywhere", "Without a Loadout Lacrima. Click again to turn it off.", BLUE).button("On / off", "staff loadout" + me);
                g.row("Game mode", p.gameMode.getGameModeForPlayer().getName(), BLUE)
                        .button("Survival", "gamemode survival" + me).button("Creative", "gamemode creative" + me)
                        .button("Spectator", "gamemode spectator" + me);
            }
        }
    }

    private static void give(Page g, ServerPlayer p) {
        String me = " " + StaffCommands.name(p);
        var d = PlayerStore.INSTANCE.magic(p);
        var catalog = MagicKits.active();
        var own = d.hasChosen() ? catalog.schools().get(d.schoolId()) : null;
        g.section("spells", "Their spells", own == null ? "" : String.valueOf(own.poolMoves().size()));
        g.section("items", "Their magic items", own == null ? "" : String.valueOf(own.arsenal().size()));
        g.section("caches", "Caches and satchels", "");
        g.section("armour", "Armour sets", String.valueOf(MagicKits.armour().town().size()));
        g.section("looks", "Wardrobe looks", String.valueOf(Wardrobe.all().size()));
        g.heading("Scrolls of any magic");
        for (var s : School.values()) if (catalog.schools().containsKey(s.id)) g.section(s.id, s.title().getString(), "");
        var other = catalog.schools().get(g.section);
        if (other != null) {
            for (String id : other.poolMoves()) {
                var m = MagicKits.def(id);
                if (m != null) g.row(m.title(), "", GREY).button("Scroll", "staff scroll " + StaffCommands.bare(id) + me);
            }
            return;
        }
        switch (g.section) {
            case "items" -> {
                if (own == null || own.arsenal().isEmpty()) {
                    g.row("Nothing here", own == null ? "They need a magic first: Player tab." : "This magic has no items.", GREY);
                    return;
                }
                g.row("Fill the Arsenal", "The rarest first, until it is full for their rank", GOLD).button("Fill", "staff item all" + me);
                for (var e : own.arsenal()) {
                    boolean has = d.collection().arsenal().contains(e.id());
                    g.row(e.title(), e.rarity().label + (has ? " · they have it" : ""), e.rarity().color);
                    if (has) g.button("Take", "fc arsenal remove" + me + " " + e.id());
                    else g.button("Give", "staff item give " + StaffCommands.bare(e.id()) + me);
                }
            }
            case "caches" -> {
                for (var r : Rarity.values()) {
                    String id = r.name().toLowerCase(Locale.ROOT);
                    g.row(r.label, "", r.color).button("Armour Cache", "fc reward" + me + " cache " + id)
                            .button("Item Satchel", "fc reward" + me + " satchel " + id);
                }
            }
            case "armour" -> MagicKits.armour().town().values().stream()
                    .sorted(java.util.Comparator.comparingInt(com.arcaneguilds.magic.kit.ArmourCatalog.TownSet::rating))
                    .forEach(s -> g.row(Armour.title(s.id()).getString(), "For power rating " + s.rating() + ", defense " + s.defense(),
                            s.rarity() == null ? GREY : s.rarity().color).button("Give set", "staff armour " + StaffCommands.bare(s.id()) + me));
            case "looks" -> {
                g.row("Every look", "", GOLD).button("Unlock all", "staff cosmetic all" + me);
                for (var e : Wardrobe.all()) {
                    boolean has = Wardrobe.hasUnlocked(p, e.id());
                    g.row(e.title(), e.category().name().toLowerCase(Locale.ROOT)
                            + (has ? " · they have it" : ""), has ? GREEN : GREY);
                    if (!has) g.button("Unlock", "staff cosmetic " + e.id() + me);
                }
            }
            default -> {
                g.section = "spells";
                if (own == null) {
                    g.row("No magic yet", "Pick one in the Player tab first.", GREY);
                    return;
                }
                g.row("Every spell", "Teaches all of them at once", GOLD).button("Learn all", "staff learn all" + me);
                g.row("Spell levels", "Sets every spell of this magic at once", GOLD).button("Max all", "staff mastery " + Mastery.MAX_LEVEL + me)
                        .button("Back to Level 1", "staff mastery 1" + me, "sure");
                for (String id : own.poolMoves()) {
                    var m = MagicKits.def(id);
                    if (m == null) continue;
                    boolean has = d.loadout().learned().contains(id);
                    g.row(m.title(), has ? "Learned" : "", has ? GREEN : GREY);
                    if (has) g.button("Unlearn", "fc move revoke" + me + " " + id);
                    else g.button("Learn", "staff learn spell " + StaffCommands.bare(id) + me);
                    g.button("Scroll", "staff scroll " + StaffCommands.bare(id) + me);
                }
            }
        }
    }

    private static void tests(Page g, ServerPlayer p) {
        String me = " " + StaffCommands.name(p);
        g.section("setups", "Test characters", "");
        g.section = "setups";
        if (StaffSetups.testing(p)) g.row("The real character is saved", "Brings back magic, quests, bag, armour, Jewel and where they stood.", GREEN)
                .button("Restore", "staff restore" + me, "sure");
        else g.row("This is the real character", "It is saved first, before any button below changes it.", GREEN);
        for (var s : StaffSetups.Setup.values()) g.row(s.title, s.about, GOLD).button("Use", "staff test " + s.id() + me, "sure");
        g.row("Good to know", "Keeps their magic (Fire if none). Test characters claim no server firsts.", GREY);
    }

    private static void world(Page g, ServerPlayer p) {
        String me = " " + StaffCommands.name(p);
        g.section("go", "Travel", "");
        g.section("events", "Events", "");
        g.section("trials", "Mastery trials", "");
        g.section("gates", "Dark Cube bosses", "");
        g.section("edolas", "Edolas bosses", "");
        g.section("isles", "Zodiac isles", "");
        g.section("sky", "Time and weather", "");
        switch (g.section) {
            case "events" -> {
                g.row("World event", WorldEvents.status(), GREY).button("Stop", "fc event stop");
                for (var k : WorldEvents.Kind.values())
                    g.row(k.title, k.news, GOLD).button("Start", "fc event start " + k.name().toLowerCase(Locale.ROOT), "close");
                g.row("Face countdown", "Three Faces with wardens round you", GOLD).button("Start", "fc faces start", "close").button("Stop", "fc faces stop");
                g.row("Magic Cup", "Needs the arena placed: " + QuestStaff.spotName("cup_arena"), GOLD)
                        .button("Open sign-up", "cup open").button("Join", "cup join").button("Start now", "cup start").button("Stop", "cup stop");
            }
            case "trials" -> {
                for (var t : TrialRules.Trial.values()) g.row(t.title, t.summary, GOLD).button("Start", "trial start " + t.id, "close");
                g.row("Leave the trial", "", GREY).button("Leave", "trial leave");
            }
            case "gates" -> {
                g.row("Go there first", "Bosses rise in the copy of the Cube you stand in.", GREY).button("Go", "staff goto tartaros", "close")
                        .button("Clear fights", "tartaros boss reset");
                for (int n = 1; n <= GateBossRules.GATES; n++)
                    g.row(GateBossRules.title(GateBossRules.keeperOf(n)), "Gate " + n, RED).button("Raise", "tartaros boss " + n, "close");
                g.row(GateBossRules.title(GateBossRules.KING), "The Crown", RED).button("Raise", "tartaros boss king", "close");
            }
            case "edolas" -> {
                for (var b : BossRules.Boss.values()) g.row(b.title, "Appears where you stand", RED).button("Summon", "edolas boss summon " + b.id, "close");
                g.row("Dread Engine raid", "", RED).button("Start", "edolas raid start force", "close").button("Stop", "edolas raid stop");
            }
            case "isles" -> {
                for (String id : ZodiacRules.IDS) g.row(Character.toUpperCase(id.charAt(0)) + id.substring(1), "", BLUE)
                        .button("Go", "spiritworld isle " + id + me, "close");
            }
            case "sky" -> {
                g.row("Time", "", BLUE).button("Day", "time set day").button("Noon", "time set noon").button("Night", "time set night");
                g.row("Weather", "", BLUE).button("Clear", "weather clear").button("Rain", "weather rain").button("Storm", "weather thunder");
                g.row("Monsters left behind", "Removes hostile monsters within 100 blocks of you", BLUE)
                        .button("Clear", "staff clear_monsters", "sure");
            }
            default -> {
                g.section = "go";
                g.row("World spawn", "", BLUE).button("Go", "staff goto spawn" + me, "close");
                g.row("Edolas", "", BLUE).button("Go", "staff goto edolas" + me, "close");
                g.row("Celestial Spirit World", "", BLUE).button("Go", "staff goto spirit_world" + me, "close");
                g.row("The Dark Cube", "The shared Cube", BLUE).button("Go", "staff goto tartaros" + me, "close");
                g.row("Sky Bank", "", BLUE).button("Go", "staff goto sky_bank" + me, "close");
                g.row("Quest spots", "Quests tab, Placed spots", GREY);
            }
        }
    }
}
