package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.Parties;
import com.arcaneguilds.law.Council;
import com.arcaneguilds.law.Dark;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.quest.FindChests;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class QuestPassTests {
    @GameTest(template = "empty", batch = "quest-pass")
    public static void hidingTrackerKeepsQuestAndProgress(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var q = Step43Tests.quest("hakobe/a_worried_son");
        Quests.start(p, q);
        Step43Tests.run(p, "quests toggle arrow");
        var textOnly = new net.minecraft.nbt.CompoundTag();
        Quests.writeHud(p, textOnly);
        h.assertTrue(textOnly.getBoolean("quest_arrow_hidden") && !textOnly.getBoolean("quest_hidden")
                && textOnly.contains("quest_marks"), "Arrows independent of text and NPC marks");
        Step43Tests.run(p, "quests toggle");
        var hidden = new net.minecraft.nbt.CompoundTag();
        Quests.writeHud(p, hidden);
        h.assertTrue(hidden.getBoolean("quest_hidden") && Quests.active(p, q.id()), "Hide without dropping");
        h.assertFalse(hidden.contains("quest_marks"), "No marks while hidden");
        Quests.talk(p, "guild_master");
        h.assertTrue(Quests.done(p, q.id()), "Progress continues while hidden");
        var after = new net.minecraft.nbt.CompoundTag();
        Quests.writeHud(p, after);
        h.assertTrue(after.getBoolean("quest_hidden") && !after.contains("quest_next"), "No automatic next hint");
        Step43Tests.run(p, "quests toggle");
        var visible = new net.minecraft.nbt.CompoundTag();
        Quests.writeHud(p, visible);
        h.assertFalse(visible.getBoolean("quest_hidden"), "Can show again");
        h.assertTrue(visible.getBoolean("quest_arrow_hidden"), "Panel toggle preserves navigation preference");
        Step43Tests.run(p, "quests toggle arrow");
        Quests.writeHud(p, visible);
        h.assertFalse(visible.getBoolean("quest_arrow_hidden"), "Arrows restored");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-pass")
    public static void noEarlyOrRepeatedTurnIn(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var q = Step43Tests.quest("hakobe/a_worried_son");
        Quests.start(p, q);
        h.assertFalse(Quests.complete(p, q), "Can't collect before speaking to the master");
        Quests.talk(p, "guild_master");
        h.assertTrue(Quests.done(p, q.id()), "Normal turn-in still works");
        long paid = Jewels.balance(p);
        h.assertFalse(Quests.complete(p, q), "No second claim");
        h.assertTrue(Jewels.balance(p) == paid, "No second payout");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-pass")
    public static void worldFindPaysOncePerVisitor(GameTestHelper h) {
        var visitor = Step43Tests.mage(h);
        var spot = h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
        var level = h.getLevel();
        level.setBlockAndUpdate(spot, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, level.random, spot, FindChests.RUIN);
        visitor.teleportTo(spot.getX() + 1.5, spot.getY(), spot.getZ() + .5);
        var inv = visitor.getInventory();
        for (int i = 0; i < inv.items.size(); i++) inv.setItem(i, new ItemStack(Items.STONE, 64));
        long before = Jewels.balance(visitor);
        h.assertTrue(FindChests.open(visitor, spot, FindChests.RUIN), "First search");
        var menu = visitor.containerMenu;
        var first = menu.getSlot(0).getItem().copy();
        h.assertTrue(!first.isEmpty() && menu.getSlot(53).hasItem(), "Loot and Jewel button are visible");
        h.assertTrue(Jewels.balance(visitor) == before, "Opening pays nothing");
        menu.clicked(0, 0, ClickType.QUICK_MOVE, visitor);
        h.assertTrue(ItemStack.matches(first, menu.getSlot(0).getItem()), "Full inventory leaves loot in place");
        menu.clicked(53, 0, ClickType.PICKUP, visitor);
        long paid = Jewels.balance(visitor);
        h.assertTrue(paid > before && menu.getCarried().isEmpty(), "Button pays currency only");
        menu.clicked(53, 0, ClickType.PICKUP, visitor);
        visitor.closeContainer();
        h.assertFalse(FindChests.open(visitor, spot, FindChests.RUIN), "Reopens without reroll");
        menu = visitor.containerMenu;
        h.assertTrue(Jewels.balance(visitor) == paid && !menu.getSlot(53).hasItem(), "No extra Jewel");
        h.assertTrue(ItemStack.matches(first, menu.getSlot(0).getItem()), "Original loot still there");
        inv.setItem(8, ItemStack.EMPTY);
        menu.clicked(0, 0, ClickType.QUICK_MOVE, visitor);
        h.assertTrue(!menu.getSlot(0).hasItem() && ItemStack.matches(first, inv.getItem(8)), "Take a single stack");
        visitor.closeContainer();
        FindChests.open(visitor, spot, FindChests.RUIN);
        h.assertFalse(visitor.containerMenu.getSlot(0).hasItem(), "No item replay");
        var other = Step43Tests.mage(h);
        h.assertTrue(FindChests.open(other, spot, FindChests.RUIN), "Other visitor gets their own find");
        h.assertTrue(other.containerMenu.getSlot(0).hasItem() && other.containerMenu.getSlot(53).hasItem(), "Independent loot");
        visitor.closeContainer();
        other.closeContainer();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-pass")
    public static void registeredQuestTargets(GameTestHelper h) {
        var checked = new java.util.HashSet<String>();
        for (var q : QuestCatalog.active().quests().values()) for (var task : q.tasks()) {
            String target = task.target();
            switch (task.type()) {
                case COLLECT, CRAFT -> h.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(target)),
                        q.id() + " missing item " + target);
                case KILL, DEFEAT -> {
                    if (task.type() == QuestCatalog.TaskType.KILL && target.equals("any")) continue;
                    if (checked.add(target)) {
                        var type = net.minecraft.world.entity.EntityType.byString(target).orElseThrow();
                        h.assertTrue(type.create(h.getLevel()) instanceof net.minecraft.world.entity.Mob,
                                q.id() + " cannot create foe " + target);
                    }
                }
                default -> {}
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-pass")
    public static void noReplayAfterOpeningLastReward(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        Casting.state(p).setProgress(80, 0, 0);
        var hand = InteractionHand.MAIN_HAND;
        p.getAbilities().instabuild = true;
        for (var item : java.util.List.of(ModRegistry.ARMOUR_CACHES.get(Rarity.RARE).get(),
                ModRegistry.ITEM_SATCHELS.get(Rarity.COMMON).get())) {
            p.setItemInHand(hand, new ItemStack(item, 2));
            item.use(p.level(), p, hand);
            h.assertTrue(p.getItemInHand(hand).getCount() == 1, "One reward per use");
            item.use(p.level(), p, hand);
            h.assertTrue(p.getItemInHand(hand).isEmpty(), "Final reward disappears");
            long paid = Jewels.balance(p);
            h.assertFalse(item.use(p.level(), p, hand).getResult().consumesAction(), "Reject replay");
            h.assertTrue(Jewels.balance(p) == paid, "No additional Jewel");
        }
        p.getAbilities().instabuild = false;
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-pass")
    public static void storageBelongsToThePack(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var item = ModRegistry.BACKPACK.get();
        var hand = InteractionHand.OFF_HAND;
        p.setItemInHand(hand, new ItemStack(item));
        item.use(p.level(), p, hand);
        var menu = p.containerMenu;
        h.assertTrue(menu.slots.size() == 63, "27 storage slots plus inventory");
        h.assertFalse(menu.getSlot(0).mayPlace(new ItemStack(item)), "No nesting");
        menu.getSlot(0).set(new ItemStack(Items.BREAD, 7));
        menu.clicked(0, 40, ClickType.SWAP, p);
        h.assertTrue(p.getItemInHand(hand).is(item), "Offhand swap locked");
        p.closeContainer();
        var saved = p.getItemInHand(hand).copy();
        p.setItemInHand(hand, new ItemStack(item));
        item.use(p.level(), p, hand);
        h.assertFalse(p.containerMenu.getSlot(0).hasItem(), "Second bag is empty");
        p.closeContainer();
        p.setItemInHand(hand, saved);
        item.use(p.level(), p, hand);
        h.assertTrue(p.containerMenu.getSlot(0).getItem().getCount() == 7, "Contents travelled with first bag");
        p.closeContainer();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-pass")
    public static void squadsAcrossAllPaths(GameTestHelper h) {
        var leader = DarkTests.proven(h);
        var mate = CouncilTests.officer(h);
        var guilds = GuildData.get(leader.server);
        var guild = guilds.create("SquadTest", leader.getUUID());
        for (int path = 0; path < 3; path++) {
            if (path == 1) h.assertTrue(Dark.turn(leader) == null, "Dark guild");
            if (path == 2) {
                guilds.disband(guild);
                h.assertTrue(Council.join(mate) == null, "Council officer");
            }
            var a = path == 2 ? mate : leader;
            var b = path == 2 ? leader : mate;
            Step43Tests.run(a, "squad create");
            Step43Tests.run(a, "squad invite " + b.getGameProfile().getName());
            Step43Tests.run(b, "squad join " + a.getGameProfile().getName());
            h.assertTrue(Parties.same(a, b), "Both in squad on path " + path);
            Step43Tests.run(a, "squad disband");
            h.assertFalse(Parties.same(a, b), "Disbanded");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quest-pass")
    public static void guildBonusChoicesAreIndependent(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var other = Step43Tests.mage(h);
        var saved = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(p);
        Step43Tests.run(p, "guild bonuses caches off");
        h.assertTrue(saved.getBoolean("no_job_caches") && !saved.getBoolean("no_job_satchels"), "Only caches disabled");
        Step43Tests.run(p, "guild bonuses satchels off");
        Step43Tests.run(p, "guild bonuses caches on");
        h.assertTrue(!saved.getBoolean("no_job_caches") && saved.getBoolean("no_job_satchels"), "Only satchels disabled");
        h.assertFalse(com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(other).getBoolean("no_job_satchels"),
                "Preferences are per player");
        h.succeed();
    }

    /** A story goes on without a walk back: a quest ends where its last foe falls, and the same person's next one begins. */
    @GameTest(template = "empty", batch = "quest-pass")
    public static void aStoryGoesOnWhereYouStand(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        com.arcaneguilds.magic.progress.Progression.addXp(p, 200_000);
        var story = QuestCatalog.active().quests(QuestCatalog.active().chapter("hakobe")).stream().map(QuestCatalog.Quest::id).toList();
        var alpha = Step43Tests.quest("hakobe/alpha_of_the_ridge");
        for (String id : story.subList(0, story.indexOf(alpha.id()))) {
            Quests.start(p, Step43Tests.quest(id));
            Quests.forceComplete(p, Step43Tests.quest(id));
        }
        h.assertFalse(Quests.active(p, alpha.id()), "what staff finish starts nothing");
        Quests.start(p, alpha);
        finish(p, alpha);
        h.assertTrue(Quests.done(p, alpha.id()) && Quests.active(p, "hakobe/the_ape_king"), "it ends out there, and the next one begins");
        var hud = new net.minecraft.nbt.CompoundTag();
        Quests.writeHud(p, hud);
        h.assertTrue(Step43Tests.quest("hakobe/the_ape_king").title().equals(hud.getCompound("quest").getString("title")), "and is the one on the tracker: " + hud.getCompound("quest"));
        var bread = Step43Tests.quest("hakobe/pack_for_snow");
        h.assertFalse(com.arcaneguilds.quest.QuestFlow.endsInField(QuestCatalog.active(), bread), "what has to be brought is brought");
        h.succeed();
    }

    private static void finish(net.minecraft.server.level.ServerPlayer p, QuestCatalog.Quest q) {
        var extra = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(p);
        var log = extra.getCompound("arcaneguilds.quests");
        var active = log.getCompound("active");
        active.putIntArray(q.id(), q.tasks().stream().mapToInt(QuestCatalog.Task::need).toArray());
        log.put("active", active);
        extra.put("arcaneguilds.quests", log);
        Quests.check(p, q);
    }
}
