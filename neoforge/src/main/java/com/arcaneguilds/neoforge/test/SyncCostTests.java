package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.HolderItems;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SpiritCompanions;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.staff.StaffSetups;
import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Playtest 0.9.7: a Celestial mage with every key took half a minute of server time each time their Mana came back, and
 * Minecraft shut the server down. One mage of every magic, with everything unlocked and owned, must stay cheap.
 */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class SyncCostTests {
    /** One server tick is 50 ms; working a whole kit out again may take a part of one, now and then. */
    private static final double KIT_MS = 40, SYNC_MS = 5;

    @GameTest(template = "empty", batch = "sync-cost", timeoutTicks = 200)
    public static void aMageWithEverythingNeverStallsTheServer(GameTestHelper h) {
        var slow = new ArrayList<String>();
        var players = new ArrayList<ServerPlayer>();
        var catalog = MagicKits.active();
        for (School school : School.values()) {
            if (!catalog.isEnabled(school.id)) continue;
            var p = MagicTrainingTests.survivalPlayer(h);
            players.add(p);
            Casting.state(p).rebind(school);
            StaffSetups.apply(p, StaffSetups.Setup.MAX);
            var d = Casting.state(p);
            var all = catalog.schools().get(school.id).arsenal().stream().map(ArsenalEntry::id).toList();
            d.setCollection(d.collection().withArsenal(all));
            if (!all.isEmpty()) Casting.input(p, "item");
        }
        // The first round also loads classes; the second is what a running server does.
        for (int round = 0; round < 3; round++) for (var p : players) {
            var d = Casting.state(p);
            // The fastest of three: one pause of the machine says nothing about the kit, and a slow kit is slow every time.
            double kit = Double.MAX_VALUE;
            for (int i = 0; i < 3; i++) {
                d.setCollection(d.collection().withArsenal(new ArrayList<>(d.collection().arsenal())));  // a fresh kit
                kit = Math.min(kit, ms(() -> ModNetwork.stateTag(p, false, false)));
            }
            double sync = 0;
            for (int i = 0; i < 20; i++) sync += ms(() -> ModNetwork.stateTag(p, false, false)) / 20;
            if (round < 2) continue;
            LogUtils.getLogger().info("[sync cost] {} items={} kit={} ms sync={} ms", d.schoolId(), d.collection().arsenal().size(),
                    String.format("%.2f", kit), String.format("%.3f", sync));
            if (kit > KIT_MS || sync > SYNC_MS) slow.add(d.schoolId() + " " + kit + " / " + sync);
        }
        for (var p : players) h.getLevel().getServer().getPlayerList().remove(p);
        h.assertTrue(players.size() > 30 && slow.isEmpty(), "Too slow (kit / sync, ms): " + slow);
        h.succeed();
    }

    /** The spirits themselves: a full key ring and spirits out in a fight cost next to nothing each tick. */
    @GameTest(template = "empty", batch = "sync-cost-spirits", timeoutTicks = 100)
    public static void spiritsInAFightAreCheap(GameTestHelper h) {
        SpiritCompanions.resetForTest();
        var p = MagicTrainingTests.survivalPlayer(h);
        Casting.state(p).rebind(School.CELESTIAL_SPIRIT);
        StaffSetups.apply(p, StaffSetups.Setup.MAX);
        var d = Casting.state(p);
        d.setCollection(d.collection().withArsenal(MagicKits.active().schools().get(d.schoolId()).arsenal().stream()
                .map(ArsenalEntry::id).toList()));
        for (int slot = 0; slot < SpiritCompanions.slots(d); slot++) SpiritCompanions.cycle(p, slot);
        SpiritCompanions.toggle(p);
        int out = SpiritCompanions.out(p).size();
        h.assertTrue(out > 0, "Spirits come out");
        var foe = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 2, 4));
        p.setLastHurtByMob(foe);
        h.runAfterDelay(20, () -> {
            double each = 0;
            for (int i = 0; i < 40; i++) {
                p.tickCount = 20 * (i + 1);   // the ticks on which the mage's spirits are looked after
                foe.setHealth(foe.getMaxHealth());
                each += ms(() -> {
                    SpiritCompanions.tick(p);
                    for (var s : SpiritCompanions.out(p)) s.tick();
                }) / 40;
            }
            LogUtils.getLogger().info("[sync cost] {} spirits out, all keys: {} ms a tick", out, String.format("%.3f", each));
            SpiritCompanions.resetForTest();
            h.getLevel().getServer().getPlayerList().remove(p);
            h.assertTrue(each < SYNC_MS, "Spirits cost " + each + " ms a tick");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "sync-cost")
    public static void theKitFollowsWhatTheMageOwns(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var d = Casting.state(p);
        d.rebind(School.GUNS_MAGIC);
        HolderItems.login(p);
        CompoundTag before = ModNetwork.stateTag(p, false, false);
        CompoundTag again = ModNetwork.stateTag(p, false, false);
        h.assertTrue(before.equals(again), "Nothing changed, so the same state");
        var more = new ArrayList<>(d.collection().arsenal());
        more.add("arcaneguilds:gun_bisca_rifle");
        d.setCollection(d.collection().withArsenal(List.copyOf(more)));
        CompoundTag after = ModNetwork.stateTag(p, false, false);
        h.assertTrue(after.getCompound("loadout").getCompound("forms").contains("arcaneguilds:gun_bisca_rifle")
                && !before.getCompound("loadout").getCompound("forms").contains("arcaneguilds:gun_bisca_rifle"),
                "A new gun shows at once, and what was sent before stays as it was");
        d.rebind(School.FIRE);
        h.assertTrue(!ModNetwork.stateTag(p, false, false).getCompound("loadout").getCompound("forms")
                .contains("arcaneguilds:gun_bisca_rifle"), "Another magic, another kit");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    private static double ms(Runnable run) {
        long t = System.nanoTime();
        run.run();
        return (System.nanoTime() - t) / 1e6;
    }
}
