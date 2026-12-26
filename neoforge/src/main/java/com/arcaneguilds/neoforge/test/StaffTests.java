package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestStaff;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.staff.StaffPanel;
import com.arcaneguilds.staff.StaffSetups;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;

/** The staff menu and its short commands. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class StaffTests {
    private static final String FIRST = "hakobe/a_worried_son";

    /** Runs a command as staff; its result, 0 when it was refused. */
    private static int run(ServerPlayer p, int permission, String command) {
        try {
            return p.server.getCommands().getDispatcher().execute(command,
                    p.createCommandSourceStack().withPermission(permission).withSuppressedOutput());
        } catch (CommandSyntaxException e) {
            return 0;
        }
    }

    private static int run(ServerPlayer p, String command) {
        return run(p, 2, command);
    }

    @GameTest(template = "empty", batch = "staff")
    public static void questCommandsStartStepFinishAndForget(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        h.assertTrue(run(p, "staff quest next") == 0, "Nothing to finish yet");
        // A quest with several steps, each finished on its own.
        var q = QuestCatalog.active().quests().values().stream().filter(x -> x.tasks().size() >= 3).findFirst().orElseThrow();
        h.assertTrue(run(p, "staff quest start " + q.id()) == 1 && Quests.active(p, q.id()), "A locked quest starts too");
        for (int i = 0; i < q.tasks().size() && Quests.active(p, q.id()); i++) {
            int at = QuestStaff.step(p, q);
            h.assertTrue(run(p, "staff quest next") == 1, "Step " + at + " is finished");
            h.assertTrue(!Quests.active(p, q.id()) || QuestStaff.step(p, q) != at, "and the next one is live");
        }
        if (Quests.active(p, q.id())) run(p, "staff quest next");
        h.assertTrue(Quests.done(p, q.id()), "The last one hands it in");
        h.assertTrue(run(p, "staff quest forget " + q.id()) == 1 && !Quests.done(p, q.id()), "Forgotten");
        h.assertTrue(run(p, "staff quest finish " + FIRST) == 1 && Quests.done(p, FIRST), "One command finishes a quest");
        h.assertTrue(run(p, "staff quest open tartaros") == 1, "A late chapter opens");
        var opened = QuestCatalog.active().quests(QuestCatalog.active().chapter("tartaros"));
        h.assertTrue(QuestStaff.state(p, opened.get(0)) == 1, "and its first quest can be taken");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "staff")
    public static void shortCommandsGiveThings(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var d = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(run(p, "staff level 50") == 1 && d.level() == 50, "Level");
        h.assertTrue(run(p, "staff prestige 2") == 1 && d.prestige() == 2, "Prestige");
        long had = Jewels.balance(p);
        run(p, "staff jewel 5000");
        h.assertTrue(Jewels.balance(p) == had + 5000, "Jewel given");
        run(p, "staff jewel -5000");
        h.assertTrue(Jewels.balance(p) == had, "Jewel taken");
        h.assertTrue(run(p, "staff learn all") == 1
                && d.loadout().learned().containsAll(MagicKits.active().schools().get(School.FIRE.id).poolMoves()), "Every spell");
        h.assertTrue(run(p, "staff mastery 5") == 1 && MagicKits.active().schools().get(School.FIRE.id).poolMoves().stream()
                .allMatch(m -> com.arcaneguilds.magic.progress.Mastery.level(d, MagicKits.def(m)) == 5), "Every spell at Level 5");
        String spell = MagicKits.active().schools().get(School.WIND.id).poolMoves().get(0).replace("arcaneguilds:", "");
        h.assertTrue(run(p, "staff scroll " + spell) == 1 && !p.getInventory().isEmpty(), "A scroll of another magic");
        h.assertTrue(run(p, "staff item all") == 1 && !d.collection().arsenal().isEmpty(), "Magic items");
        h.assertTrue(run(p, "staff armour " + MagicKits.armour().town().keySet().iterator().next().replace("arcaneguilds:", "")) == 1, "An armour set");
        h.assertTrue(run(p, "staff cosmetic " + Wardrobe.all().iterator().next().id()) == 1, "A wardrobe look");
        h.assertTrue(run(p, "staff school wind") == 1 && PlayerStore.INSTANCE.magic(p).school == School.WIND, "Another magic");
        h.assertTrue(run(p, "staff school nonsense") == 0 && run(p, "staff scroll nonsense") == 0, "Wrong names are refused");
        h.assertTrue(run(p, 0, "staff heal") == 0 && run(p, 0, "staff") == 0, "Players without operator can't use it");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "staff")
    public static void aTestCharacterNeverCostsTheRealOne(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        run(p, "staff level 37");
        run(p, "staff quest finish " + FIRST);
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(Items.DIAMOND, 7));
        long jewel = Jewels.balance(p);
        var at = p.position();
        for (var s : StaffSetups.Setup.values()) {
            h.assertTrue(run(p, "staff test " + s.id()) == 1 && StaffSetups.testing(p), s.title + " is set up");
            var d = PlayerStore.INSTANCE.magic(p);
            h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 0, "The real bag is put away");
            switch (s) {
                case NEW -> h.assertTrue(!d.hasChosen() && !Quests.done(p, FIRST), "A new mage has nothing");
                case MID -> h.assertTrue(d.level() == 50 && d.prestige() == 0 && d.school == School.FIRE, "Level 50 of their magic");
                case TARTAROS -> h.assertTrue(d.level() == 29 && d.prestige() == 5 && !GearSlots.ready(p).getItem(0).isEmpty()
                        && QuestStaff.state(p, QuestCatalog.active().quests(QuestCatalog.active().chapter("tartaros")).get(0)) == 1,
                        "Geared, with Tartaros open");
                case MAX -> h.assertTrue(d.level() == 100 && d.loadout().learned().containsAll(
                        MagicKits.active().schools().get(School.FIRE.id).poolMoves()), "Every spell");
            }
        }
        run(p, "staff jewel 9000");
        p.teleportTo(at.x + 3, at.y, at.z);
        h.assertTrue(run(p, "staff restore") == 1 && !StaffSetups.testing(p), "Restored");
        var d = PlayerStore.INSTANCE.magic(p);
        h.assertTrue(d.level() == 37 && d.prestige() == 0 && d.school == School.FIRE, "The real level and magic are back");
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 7, "and the bag");
        h.assertTrue(Quests.done(p, FIRST) && Quests.active(p, FIRST) == false, "and the quests");
        h.assertTrue(Jewels.balance(p) == jewel, "and the Jewel");
        h.assertTrue(GearSlots.ready(p).getItem(0).isEmpty(), "and no test armour stays");
        h.assertTrue(p.position().distanceTo(at) < .1, "where they stood");
        h.assertTrue(run(p, "staff restore") == 0, "Only once");
        h.succeed();
    }

    /** Opens every page and checks each button's command exists as written, so no button is dead. */
    @GameTest(template = "empty", batch = "staff")
    public static void everyMenuButtonIsARealCommand(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        run(p, "staff quest start " + FIRST);
        String name = p.getGameProfile().getName();
        var dispatcher = p.server.getCommands().getDispatcher();
        var source = p.createCommandSourceStack().withPermission(4);
        var seen = new HashSet<String>();
        for (String tab : StaffPanel.TABS) {
            var sections = StaffPanel.view(p, tab, "", name).getList("sections", Tag.TAG_COMPOUND);
            var ids = new HashSet<String>();
            ids.add("");
            for (Tag s : sections) ids.add(((CompoundTag) s).getString("id"));
            for (String id : ids) {
                var page = StaffPanel.view(p, tab, id, name);
                h.assertTrue(page.sizeInBytes() < 1_500_000, tab + "/" + id + " fits in a packet: " + page.sizeInBytes());
                for (Tag r : page.getList("rows", Tag.TAG_COMPOUND)) for (Tag b : ((CompoundTag) r).getList("buttons", Tag.TAG_COMPOUND)) {
                    String command = ((CompoundTag) b).getString("run");
                    if (command.startsWith("@") || !seen.add(command)) continue;
                    h.assertTrue(command.length() < 700, "Fits the button packet: " + command);
                    var parsed = dispatcher.parse(command, source);
                    h.assertTrue(!parsed.getReader().canRead()
                            && parsed.getContext().getLastChild().getCommand() != null, "Dead button in " + tab + "/" + id + ": /" + command);
                }
            }
        }
        h.assertTrue(seen.size() > 500, "Every page has its buttons: " + seen.size());
        h.succeed();
    }

    /** From Prestige III every stat also helps in a fight, and the menu says so. */
    @GameTest(template = "empty", batch = "staff")
    public static void statsPageShowsThePrestigeThreeBonuses(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        run(p, "staff prestige 2");
        h.assertTrue(statText(p, "Focus").contains("spells +"), "Focus adds spell damage: " + statText(p, "Focus"));
        h.assertTrue(!statText(p, "Speed").contains("max HP"), "No health from Speed before Prestige III: " + statText(p, "Speed"));
        run(p, "staff prestige 3");
        h.assertTrue(statText(p, "Speed").contains("max HP"), "Speed adds health: " + statText(p, "Speed"));
        h.succeed();
    }

    private static String statText(ServerPlayer p, String stat) {
        for (Tag r : StaffPanel.view(p, "player", "stats", p.getGameProfile().getName()).getList("rows", Tag.TAG_COMPOUND))
            if (((CompoundTag) r).getString("title").startsWith(stat + ":")) return ((CompoundTag) r).getString("sub");
        return "no " + stat + " row";
    }
}
