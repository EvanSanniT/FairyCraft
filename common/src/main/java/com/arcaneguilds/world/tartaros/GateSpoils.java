package com.arcaneguilds.world.tartaros;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.crate.CrateKind;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.ArmourFinds;
import com.arcaneguilds.magic.ItemFinds;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.magic.progress.Progression;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What a fallen gate demon pays (Brad, Dec 26: even among everyone who goes in with the party, straight into their
 * inventory). The drop is rolled once, and every member of the run gets that same drop: Jewels, a satchel or an armour
 * cache, XP and the seal. A member who is down or logged off is owed theirs (saved) and gets it when they are back.
 */
public final class GateSpoils {
    private GateSpoils() {}

    /** One demon's drop, the same for the whole party. {@code run}: it fell to a party's climb, not to a staff spawn. */
    public record Drop(int kind, boolean cache, Rarity rarity, boolean run) {
        CompoundTag save() {
            var t = new CompoundTag();
            t.putInt("kind", kind);
            t.putBoolean("cache", cache);
            t.putString("rarity", rarity.name());
            t.putBoolean("run", run);
            return t;
        }

        static Drop load(CompoundTag t) {
            Rarity r = Rarity.RARE;
            for (Rarity x : Rarity.values()) if (x.name().equals(t.getString("rarity"))) r = x;
            return new Drop(Math.floorMod(t.getInt("kind"), GateBossRules.KINDS), t.getBoolean("cache"), r, t.getBoolean("run"));
        }
    }

    /** Jewels for each player, rising along the climb. */
    public static long jewels(int kind) {
        if (kind == GateBossRules.KING) return 100_000;
        return 10_000 + 2_000L * stage(kind);
    }

    /** Where a demon stands in the climb, 0 to 9. */
    static int stage(int kind) {
        for (int i = 0; i < ClimbRules.STAGES.size(); i++) if (ClimbRules.STAGES.get(i).kind() == kind) return i;
        return 0;
    }

    /** Rare on the way up, with a growing chance of Epic; the King's is always Legendary. {@code roll} is 0 to 1. */
    public static Rarity rarity(int kind, double roll) {
        if (kind == GateBossRules.KING) return Rarity.LEGENDARY;
        return roll < .1 + .06 * stage(kind) ? Rarity.EPIC : Rarity.RARE;
    }

    static Drop roll(int kind, boolean run, net.minecraft.util.RandomSource rng) {
        return new Drop(kind, rng.nextBoolean(), rarity(kind, rng.nextDouble()), run);
    }

    /** Pays one player their share now. */
    static void pay(ServerPlayer p, Drop drop, boolean late) {
        int kind = drop.kind();
        boolean king = kind == GateBossRules.KING;
        int seals = GateBosses.seals(p);
        boolean first = !GateBossRules.hasSeal(seals, kind);
        if (first) PlayerStore.INSTANCE.extra(p).putInt(GateBosses.SEALS, seals | 1 << kind);
        long xp = GateBossRules.reward(kind, first);
        Progression.addXp(p, xp);
        if (!late) GateBosses.title(p, king ? "THE KING FALLS" : "GATE " + GateBossRules.gate(kind) + " BROKEN",
                first ? (king ? "The Dark Cube is yours" : "The seal of the " + GateBossRules.title(kind) + " is yours")
                        : "The " + GateBossRules.title(kind) + " falls again");
        if (first && !king && GateBossRules.kingAwaits(seals | 1 << kind) && !GateBossRules.kingAwaits(seals))
            p.sendSystemMessage(Component.literal("The seals of the first five gates burn in your hand. Something waits on the Crown.")
                    .withStyle(s -> s.withColor(0xD2452B)));
        com.arcaneguilds.curse.Curses.earn(p, jewels(kind), "The Dark Cube: " + GateBossRules.title(kind));
        List<ItemStack> items = new ArrayList<>();
        if (king || !drop.cache()) items.add(ItemFinds.satchel(drop.rarity()));
        if (king || drop.cache()) items.add(ArmourFinds.cache(drop.rarity()));
        var line = Component.literal((late ? "Your party broke the " + GateBossRules.title(kind) + " without you. " : "")
                + "Your share: " + Jewels.amount(jewels(kind)));
        for (ItemStack s : items) line.append(", ").append(s.getHoverName());
        line.append(" and " + String.format(java.util.Locale.ROOT, "%,d", xp) + " XP. Everyone in the party gets the same.");
        p.sendSystemMessage(line.withStyle(s -> s.withColor(0xFFD98A)));
        boolean full = false;
        for (ItemStack s : items) full |= !fill(p, s);
        if (king) Armour.rewardBoss(p, "underworld_king", false);         // Tartaros Gear and the weapon for their magic
        if (king && !p.isCreative() && !p.isSpectator()) {                // crate fragments, each once a week
            Crates.weekly(p, "underworld_king", CrateKind.LEGENDARY, 3);
            if (drop.run()) Crates.weekly(p, "tartaros", CrateKind.COSMETIC, 6);     // the King ends the climb
        }
        if (full) p.sendSystemMessage(Component.literal("Your inventory is full: the rest is at your feet, and only you can take it.")
                .withStyle(s -> s.withColor(0xD2452B)));
        com.arcaneguilds.quest.Quests.onGateBroken(p, king);              // step 4.15
    }

    /** Puts a stack into the inventory; what doesn't fit lies at the player's feet for them alone. False if some didn't. */
    static boolean fill(ServerPlayer p, ItemStack stack) {
        if (p.getInventory().add(stack) && stack.isEmpty()) return true;
        var left = p.drop(stack, false);
        if (left != null) {
            left.setTarget(p.getUUID());
            left.setNoPickUpDelay();
            left.setUnlimitedLifetime();
        }
        return false;
    }

    /** Keeps a share for a member who is down or away. */
    static void owe(MinecraftServer server, UUID id, Drop drop) {
        var data = Tartaros.Data.get(server);
        var list = data.owed.getList(id.toString(), Tag.TAG_COMPOUND);
        list.add(drop.save());
        data.owed.put(id.toString(), list);
        data.setDirty();
    }

    public static int owed(ServerPlayer p) {
        return Tartaros.Data.get(p.server).owed.getList(p.getUUID().toString(), Tag.TAG_COMPOUND).size();
    }

    /** Twice a second: pays what is owed to anyone who is back on their feet. */
    static void tick(MinecraftServer server) {
        var data = Tartaros.Data.get(server);
        if (data.owed.isEmpty()) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            String key = p.getUUID().toString();
            if (!p.isAlive() || !data.owed.contains(key)) continue;
            ListTag list = data.owed.getList(key, Tag.TAG_COMPOUND);
            data.owed.remove(key);
            data.setDirty();
            for (int i = 0; i < list.size(); i++) pay(p, Drop.load(list.getCompound(i)), true);
        }
    }
}
