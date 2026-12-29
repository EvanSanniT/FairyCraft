package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.crate.CrateKind;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.curse.Curse;
import com.arcaneguilds.curse.Curses;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.pet.MysteryEggs;
import com.arcaneguilds.quest.QuestCatalog.Role;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The hidden vault a mended map opens, once (docs/magic/torn-maps.md). Five chests stand around a round treasury. Walking up to
 * one opens it and what is in it is theirs at once, but each one wakes stronger guards, and the last wakes the vault's keeper.
 * Whoever falls keeps what was opened; what is still shut is lost for good.
 */
public final class HiddenVault {
    private HiddenVault() {}

    public static final String PLACE = "hidden_vault", KEY = "acc_vault_key";
    static final int CHESTS = 5;
    private static final int NUMBER = -3;
    /** Ticks nobody touches anything until they are shown out, and how close opens a chest. */
    private static final int IDLE = 20 * 240;
    private static final double REACH = 2.2;
    /** Jewel in each chest, and what helpers get of it. */
    private static final int[] JEWEL = {5_000, 8_000, 10_000, 12_000, 15_000};
    private static final int KEEPER = 20_000, AGAIN = 15_000;
    private static final double HELPER = .4;

    static final Dungeon DUNGEON = new Dungeon() {
        @Override public String place() { return PLACE; }
        @Override public int number() { return NUMBER; }
        @Override public String refusal(ServerPlayer p) { return null; }
        @Override public boolean open(ServerPlayer p) { return false; }     // no gate leads here, only a map
        @Override public void begin(ServerLevel level, StoryBattles.Battle b) { HiddenVault.begin(level, b); }
        @Override public void tick(ServerLevel level, StoryBattles.Battle b, long now) { HiddenVault.tick(level, b, now); }
        @Override public void fell(StoryBattles.Battle b, LivingEntity foe) {}
        @Override public void down(ServerPlayer p, StoryBattles.Battle b) { HiddenVault.down(p, b); }
        @Override public void end(ServerLevel level, StoryBattles.Battle b) { HiddenVault.end(level.getServer(), b); }
        @Override public void reset() { RUNS.clear(); }
    };

    static final class Run {
        /** Which chests are open, by where they stand. */
        final boolean[] open = new boolean[CHESTS];
        final Map<UUID, Integer> lost = new HashMap<>();
        int opened, number;
        long quiet;
        boolean over, keeper, fighting;
    }

    private static final Map<StoryBattles.Battle, Run> RUNS = new HashMap<>();

    public static int enter(ServerPlayer p) {
        return StoryBattles.startOrRejoin(p, Dungeon.quest(PLACE, "Hidden Vault", Quests.rating(p)), 0, PLACE, NUMBER);
    }

    /** The arena's last spawns are where the chests stand. */
    static BlockPos chest(StoryBattles.Battle b, int i) {
        return b.origin.offset(b.arena.minionSpawns().get(b.arena.minionSpawns().size() - CHESTS + i));
    }

    /** A guard's place, away from the chests. */
    private static BlockPos guard(StoryBattles.Battle b, int i) {
        return b.origin.offset(b.arena.minionSpawns().get(i % (b.arena.minionSpawns().size() - CHESTS)));
    }

    // ------------------------------------------------------------------ one visit

    private static void begin(ServerLevel level, StoryBattles.Battle b) {
        var server = level.getServer();
        var owner = server.getPlayerList().getPlayer(b.owner);
        // the map is spent here and not at the door: whoever waited in line or never arrived still has it
        if (owner == null || owner.getInventory().clearOrCountMatchingItems(s -> s.is(ModRegistry.VAULT_MAP.get()) && TreasureMap.spot(s) != null, 1, owner.inventoryMenu.getCraftSlots()) == 0) {
            for (var p : Dungeon.inside(server, b)) p.sendSystemMessage(Component.translatable("vault.arcaneguilds.no_map").withStyle(ChatFormatting.RED));
            StoryBattles.wonDungeon(server, b);
            return;
        }
        var run = new Run();
        run.quiet = server.getTickCount();
        run.number = Opened.of(server).next();
        RUNS.put(b, run);
        for (int i = 0; i < CHESTS; i++) level.blockEvent(chest(b, i), level.getBlockState(chest(b, i)).getBlock(), 1, 0);
        for (var p : Dungeon.inside(server, b)) {
            Dungeon.title(p, "Hidden Vault", "No. " + run.number + ", opened once and never again");
            p.sendSystemMessage(Component.translatable("vault.arcaneguilds.welcome").withStyle(ChatFormatting.GOLD));
            p.playNotifySound(SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.PLAYERS, 1, .6f);
        }
        server.getPlayerList().broadcastSystemMessage(Component.translatable("vault.arcaneguilds.opened", owner.getDisplayName(), run.number).withColor(Crates.GOLD), false);
    }

    private static void tick(ServerLevel level, StoryBattles.Battle b, long now) {
        var run = RUNS.get(b);
        if (run == null || run.over) return;
        var here = Dungeon.inside(level.getServer(), b);
        b.foeIds.removeIf(id -> level.getEntity(id) == null && run.lost.merge(id, 1, Integer::sum) > 100);
        if (!b.foeIds.isEmpty()) {
            run.quiet = now;
            run.fighting = true;
            if (now % 10 == 0) for (var p : here) p.displayClientMessage(Component.translatable("vault.arcaneguilds.guards", b.foeIds.size()).withStyle(ChatFormatting.RED), true);
            return;
        }
        if (run.fighting) {                         // a breather between chests
            run.fighting = false;
            for (var p : here) p.heal(p.getMaxHealth() / 2);
        }
        if (run.keeper) {
            finish(level.getServer(), b, run, here);
            return;
        }
        if (now - run.quiet > IDLE) {
            leave(level.getServer(), b, run);
            return;
        }
        if (now % 5 != 0) return;
        for (int i = 0; i < CHESTS; i++) {
            if (run.open[i]) continue;
            var at = chest(b, i);
            if (now % 10 == 0) level.sendParticles(ParticleTypes.WAX_ON, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 1, .4, .3, .4, 0);
            for (var p : here) if (p.position().distanceToSqr(at.getX() + .5, at.getY(), at.getZ() + .5) < REACH * REACH) {
                open(level, b, run, here, i);
                return;
            }
        }
        if (now % 10 == 0) for (var p : here) p.displayClientMessage(Component.translatable("vault.arcaneguilds.left", CHESTS - run.opened).withStyle(ChatFormatting.GOLD), true);
    }

    /** Opens chest {@code i} and wakes its guards. For tests too. */
    static void open(ServerLevel level, StoryBattles.Battle b, Run run, List<ServerPlayer> here, int i) {
        var at = chest(b, i);
        int n = run.opened++;
        run.open[i] = true;
        run.quiet = level.getServer().getTickCount();
        level.blockEvent(at, level.getBlockState(at).getBlock(), 1, 1);
        level.playSound(null, at, SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 1.2f, .8f);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 40, .3, .3, .3, .3);
        for (var p : here) loot(p, b, n);
        // stronger from chest to chest, and more of them for a party (Dungeon.spawn sees to their health)
        int size = b.members.size();
        switch (n) {
            case 0 -> guards(level, b, 3 + size, "goblin", 1.4, .4);
            case 1 -> guards(level, b, 3 + size, "lizardman", 1.6, .42);
            case 2 -> {
                if (size > 1) guards(level, b, size, "goblin", 1.5, .4);
                Dungeon.spawn(level, b, new Dungeon.Foe("golem", "Vault Golem", Role.MINIBOSS, 1.1, 0xFFD24A, "", "", "", .5, .3), PLACE, guard(b, 5));
            }
            case 3 -> {
                guards(level, b, size, "goblin", 1.6, .4);
                Dungeon.spawn(level, b, new Dungeon.Foe("golem", "Vault Golem", Role.MINIBOSS, 1.2, 0xFFD24A, "", "", "", .65, .33), PLACE, guard(b, 2));
            }
            default -> {
                run.keeper = true;
                Dungeon.spawn(level, b, new Dungeon.Foe("story_mage", "Keeper of the Vault", Role.MINIBOSS, 1.7, 0xFFC83C, "pandemonium_keeper", "horns,cape", "dark_demon", 1.4, .6), PLACE,
                        b.origin.offset(b.arena.bossSpawn()));
                level.playSound(null, at, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 3, .8f);
                for (var p : here) Dungeon.title(p, "The Keeper wakes", "It has never lost a coin");
            }
        }
    }

    private static void guards(ServerLevel level, StoryBattles.Battle b, int n, String body, double health, double blow) {
        for (int i = 0; i < n; i++) Dungeon.spawn(level, b, new Dungeon.Foe(body, "Vault Guard", Role.MINION, 1, 0xFFE08A, "", "", "", health, blow), PLACE, guard(b, i));
    }

    /** What the {@code n}-th chest holds. The finder of the map gets it all, their helpers a share of the Jewel and materials. */
    private static void loot(ServerPlayer p, StoryBattles.Battle b, int n) {
        boolean owner = p.getUUID().equals(b.owner);
        int jewel = (int) (JEWEL[n] * (owner ? 1 : HELPER));
        Curses.earn(p, jewel, "FairyCraft: Hidden Vault");
        Dungeon.materials(p, owner ? 4 + 2 * n : 2 + n, owner ? (n + 1) / 2 : n / 3);
        p.sendSystemMessage(Component.translatable("vault.arcaneguilds.chest", n + 1, CHESTS, Jewels.amount(jewel)).withStyle(ChatFormatting.YELLOW));
        if (!owner) return;
        switch (n) {
            case 1 -> Crates.reward(p, CrateKind.RARE, 1);
            case 2 -> MysteryEggs.search(p, com.arcaneguilds.pet.EggRules.FROM_VAULT);
            case 3 -> Curses.find(p, Curse.values()[p.getRandom().nextInt(Curse.values().length)]);
            case 4 -> Crates.reward(p, CrateKind.RARE, 2);
            default -> {}
        }
    }

    private static void finish(MinecraftServer server, StoryBattles.Battle b, Run run, List<ServerPlayer> here) {
        run.over = true;
        for (var p : here) {
            boolean owner = p.getUUID().equals(b.owner);
            Curses.earn(p, (long) (KEEPER * (owner ? 1 : HELPER)), "FairyCraft: Hidden Vault");
            Dungeon.title(p, "The vault is empty", "Every last coin of it");
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1, 1);
            if (!owner) continue;
            if (!Wardrobe.unlockedIds(p).contains(KEY)) Wardrobe.grant(p, KEY);
            else {
                Jewels.pay(p, AGAIN, "FairyCraft: Hidden Vault");
                p.sendSystemMessage(Component.translatable("vault.arcaneguilds.again", Jewels.amount(AGAIN)).withStyle(ChatFormatting.YELLOW));
            }
        }
        var names = String.join(", ", here.stream().map(p -> p.getGameProfile().getName()).toList());
        if (!here.isEmpty()) server.getPlayerList().broadcastSystemMessage(Component.translatable("vault.arcaneguilds.emptied", names, run.number).withColor(Crates.GOLD), false);
        StoryBattles.wonDungeon(server, b);
    }

    /** They leave the rest where it is. */
    private static void leave(MinecraftServer server, StoryBattles.Battle b, Run run) {
        run.over = true;
        StoryBattles.wonDungeon(server, b);
    }

    private static void down(ServerPlayer p, StoryBattles.Battle b) {
        var run = RUNS.get(b);
        if (run != null && !run.over) p.sendSystemMessage(Component.translatable("vault.arcaneguilds.fell", run.opened, CHESTS).withStyle(ChatFormatting.GRAY));
    }

    /** A vault nobody touched, because the game closed or somebody dropped out, gives its map back. */
    private static void end(MinecraftServer server, StoryBattles.Battle b) {
        var run = RUNS.remove(b);
        if (run == null || run.opened > 0) return;
        Crates.hand(server, b.owner, new ItemStack(ModRegistry.VAULT_MAP.get()));
        var owner = server.getPlayerList().getPlayer(b.owner);
        if (owner != null) owner.sendSystemMessage(Component.translatable("vault.arcaneguilds.back").withStyle(ChatFormatting.GRAY));
    }

    // ------------------------------------------------------------------ for tests

    static Run run(ServerPlayer p) {
        return RUNS.get(StoryBattles.battleOf(p.getUUID()));
    }

    /** How many chests {@code p}'s vault has open, or -1 outside. */
    public static int opened(ServerPlayer p) {
        var run = run(p);
        return run == null ? -1 : run.opened;
    }

    /** Puts {@code p} in front of the next shut chest. */
    public static boolean step(ServerPlayer p) {
        var b = StoryBattles.battleOf(p.getUUID());
        var run = run(p);
        if (run == null || run.over || !b.foeIds.isEmpty()) return false;
        for (int i = 0; i < CHESTS; i++) if (!run.open[i]) {
            var at = chest(b, i);
            p.teleportTo(at.getX() + .5, at.getY() + 1, at.getZ() + .5);
            return true;
        }
        return false;
    }

    /** How many vaults were opened on this server. */
    static final class Opened extends SavedData {
        private static final Factory<Opened> FACTORY = new Factory<>(Opened::new, Opened::load, null);
        private int count;

        static Opened of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_hidden_vaults");
        }

        int next() {
            setDirty();
            return ++count;
        }

        private static Opened load(CompoundTag t, HolderLookup.Provider lookup) {
            var o = new Opened();
            o.count = t.getInt("count");
            return o;
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider lookup) {
            t.putInt("count", count);
            return t;
        }
    }
}
