package com.arcaneguilds.crate;

import com.arcaneguilds.core.launch.WeeklyBounty;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.staff.StaffSetups;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleSupplier;

/**
 * Crates, keys and fragments (docs/crates/DESIGN.md). The server picks the prize, takes the key and hands the prize over
 * in one go, before anything is shown, so lag, a crash or logging out can't lose or repeat it.
 */
public final class Crates {
    private Crates() {}

    /** The effect message that opens or refreshes a crate's page, and the one that plays an opening. */
    public static final String PAGE = "crate_page", OPENING = "crate_open";
    public static final int GOLD = 0xE8B84A;
    private static final double REACH = 8, SEEN = 48;

    /** Until which server tick each player's last opening plays. */
    private static final Map<UUID, Integer> BUSY = new HashMap<>();

    public static void init() {
        CrateTables.init();
        dev.architectury.event.events.common.LifecycleEvent.SERVER_STARTED.register(s -> Votes.start());
        dev.architectury.event.events.common.LifecycleEvent.SERVER_STOPPED.register(s -> VoteSites.use(java.util.List.of()));
        PlayerEvent.PLAYER_JOIN.register(Crates::login);
        PlayerEvent.PLAYER_QUIT.register(p -> BUSY.remove(p.getUUID()));
        BlockEvent.BREAK.register((level, pos, state, p, xp) ->
                (state.getBlock() instanceof CrateBlock || state.getBlock() instanceof CratePodiumBlock) && !(p.isCreative() && p.hasPermissions(2)) ? EventResult.interruptFalse() : EventResult.pass());
    }

    // ---------------------------------------------------------------- keys and fragments

    /** Whose key (or locked fragment) this is, or null when anyone may use it. */
    public static UUID owner(ItemStack s) {
        var data = s.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        var t = data.copyTag();
        return t.hasUUID("owner") ? t.getUUID("owner") : null;
    }

    private static ItemStack bind(ItemStack s, UUID owner) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putUUID("owner", owner));
        return s;
    }

    private static boolean usable(ItemStack s, UUID who) {
        var owner = owner(s);
        return owner == null || owner.equals(who);
    }

    private static boolean isKey(ItemStack s, CrateKind kind) {
        return s.getItem() instanceof CrateKeyItem k && k.kind == kind;
    }

    private static boolean isFragment(ItemStack s, CrateKind kind) {
        return s.getItem() instanceof KeyFragmentItem f && f.kind == kind;
    }

    /** How many of this crate's keys the player carries and can use. */
    public static int keys(ServerPlayer p, CrateKind kind) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            var s = p.getInventory().getItem(i);
            if (isKey(s, kind) && usable(s, p.getUUID())) n += s.getCount();
        }
        return n;
    }

    public static int fragments(ServerPlayer p, CrateKind kind) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            var s = p.getInventory().getItem(i);
            if (isFragment(s, kind) && usable(s, p.getUUID())) n += s.getCount();
        }
        return n;
    }

    /** Takes {@code n} keys or fragments the player may use, those locked to them first. The caller has counted them. */
    private static void spend(ServerPlayer p, CrateKind kind, boolean key, int n) {
        for (boolean locked : new boolean[]{true, false})
            for (int i = 0; i < p.getInventory().getContainerSize() && n > 0; i++) {
                var s = p.getInventory().getItem(i);
                if (!(key ? isKey(s, kind) : isFragment(s, kind)) || !usable(s, p.getUUID()) || (owner(s) != null) != locked) continue;
                int take = Math.min(n, s.getCount());
                s.shrink(take);
                n -= take;
            }
        p.getInventory().setChanged();
    }

    public static ItemStack key(CrateKind kind, UUID owner, int count) {
        return bind(new ItemStack(CrateRegistry.KEYS.get(kind).get(), count), owner);
    }

    /** Joins twelve fragments into a key. False when there are too few. */
    public static boolean join(ServerPlayer p, CrateKind kind) {
        int have = fragments(p, kind);
        String no = busy(p);
        if (no != null) {
            refuse(p, Component.translatable(no));
            return false;
        }
        if (have < CrateRules.FRAGMENTS) {
            p.displayClientMessage(Component.translatable("crate.arcaneguilds.fragment.count", have, CrateRules.FRAGMENTS).withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        spend(p, kind, false, CrateRules.FRAGMENTS);
        hand(p.server, p.getUUID(), key(kind, p.getUUID(), 1));
        p.displayClientMessage(Component.translatable("crate.arcaneguilds.fragment.joined", keyName(kind)).withColor(GOLD), true);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, .7f, 1.3f);
        return true;
    }

    /** Gives keys, locked to this player. Works while they are away: the keys wait for {@code /crate claim}. */
    public static void giveKeys(MinecraftServer server, UUID who, CrateKind kind, int n) {
        for (int left = n; left > 0; left -= 64) hand(server, who, key(kind, who, Math.min(64, left)));
    }

    /** Gives fragments, which can be traded unless {@code locked}. Crates without fragments give nothing. */
    public static void giveFragments(MinecraftServer server, UUID who, CrateKind kind, int n, boolean locked) {
        if (!kind.fragments) return;
        for (int left = n; left > 0; left -= 64) {
            var s = new ItemStack(CrateRegistry.FRAGMENTS.get(kind).get(), Math.min(64, left));
            hand(server, who, locked ? bind(s, who) : s);
        }
    }

    /** Puts a stack in a player's inventory; what doesn't fit, or all of it when they are away, waits for them. */
    public static boolean hand(MinecraftServer server, UUID who, ItemStack stack) {
        return hand(server, who, server.getPlayerList().getPlayer(who), stack);
    }

    /** Direct delivery also works for GameTest players outside the online player list. */
    public static void deliver(ServerPlayer player, ItemStack stack) {
        // Rewards earned in a temporary staff loadout must never reach the real character.
        if (StaffSetups.testing(player)) insert(player, stack.copy());
        else hand(player.server, player.getUUID(), player, stack);
    }

    // Vanilla creative inventory insertion silently deletes a stack that cannot fit.
    private static void insert(ServerPlayer p, ItemStack rest) {
        var inv = p.getInventory();
        if (!p.getAbilities().instabuild) {
            inv.add(rest);
            return;
        }
        while (!rest.isEmpty()) {
            int slot = inv.getSlotWithRemainingSpace(rest);
            if (slot < 0) slot = inv.getFreeSlot();
            if (slot < 0) return;
            int room = rest.getMaxStackSize() - inv.getItem(slot).getCount();
            if (room <= 0) return;
            var part = rest.split(room);
            inv.add(slot, part);
            if (!part.isEmpty()) {
                rest.grow(part.getCount());
                return;
            }
        }
    }

    private static boolean hand(MinecraftServer server, UUID who, ServerPlayer p, ItemStack stack) {
        var rest = stack.copy();
        // a test character's bag is thrown away afterwards, so their real one gets it later
        if (p != null && p.isAlive() && !StaffSetups.testing(p)) insert(p, rest);
        if (rest.isEmpty()) return true;
        CrateData.get(server).keep(who, rest);
        if (p != null) tell(p, Component.translatable("crate.arcaneguilds.claim.waits", rest.getCount(), rest.getHoverName()));
        return false;
    }

    // ---------------------------------------------------------------- earning them

    /** From {@link com.arcaneguilds.magic.ItemFinds}: a kill that counts as a hunt. {@code share} is its anti-farming share. */
    public static void hunted(ServerPlayer killer, LivingEntity mob, CrateRules.Foe foe, float share) {
        hunted(killer, mob, foe, share, () -> killer.getRandom().nextFloat());
    }

    /** {@link #hunted(ServerPlayer, LivingEntity, CrateRules.Foe, float)} with the rolls given (0 to 1), for tests. */
    public static int hunted(ServerPlayer killer, LivingEntity mob, CrateRules.Foe foe, float share, DoubleSupplier roll) {
        int n = 0;
        for (var kind : CrateKind.values()) {
            float chance = CrateRules.drop(kind, foe) * share;
            if (chance <= 0 || roll.getAsDouble() >= chance) continue;
            mob.spawnAtLocation(new ItemStack(CrateRegistry.FRAGMENTS.get(kind).get()));
            killer.displayClientMessage(Component.translatable("crate.arcaneguilds.dropped", fragmentName(kind)).withColor(GOLD), true);
            n++;
        }
        return n;
    }

    /** Fragments for something done, said in chat. */
    public static void reward(ServerPlayer p, CrateKind kind, int fragments) {
        giveFragments(p.server, p.getUUID(), kind, fragments, false);
        tell(p, Component.translatable("crate.arcaneguilds.earned", fragments, fragmentName(kind)));
    }

    /** {@link #reward}, but only the first time in a week that {@code why} happens. */
    public static boolean weekly(ServerPlayer p, String why, CrateKind kind, int fragments) {
        if (!firstThisWeek(p, why)) return false;
        reward(p, kind, fragments);
        return true;
    }

    /** A whole key, once a week. */
    public static boolean weeklyKey(ServerPlayer p, String why, CrateKind kind) {
        if (!firstThisWeek(p, why)) return false;
        rewardKey(p.server, p.getUUID(), kind);
        return true;
    }

    /** A test character's rewards never use up the real mage's week. */
    private static boolean firstThisWeek(ServerPlayer p, String why) {
        return !StaffSetups.testing(p) && CrateData.get(p.server).firstThisWeek(p.getUUID(), why, WeeklyBounty.thisWeek());
    }

    public static void rewardKey(MinecraftServer server, UUID who, CrateKind kind) {
        giveKeys(server, who, kind, 1);
        var p = server.getPlayerList().getPlayer(who);
        if (p != null) tell(p, Component.translatable("crate.arcaneguilds.earned", 1, keyName(kind)));
    }

    // ---------------------------------------------------------------- the page

    /** Shows a crate's prizes with their exact chances for this player. {@code pos} is the crate, or null from a command. */
    public static void show(ServerPlayer p, CrateKind kind, BlockPos pos) {
        ModNetwork.sendEffect(p, page(p, kind, pos));
    }

    static CompoundTag page(ServerPlayer p, CrateKind kind, BlockPos pos) {
        var t = new CompoundTag();
        t.putString("phase", PAGE);
        t.putString("crate", kind.id());
        if (pos != null) t.putLong("pos", pos.asLong());
        t.putInt("keys", keys(p, kind));
        t.putInt("fragments", fragments(p, kind));
        var table = CrateTables.get(kind);
        t.putBoolean("shut", table == null);
        if (table == null) return t;
        t.putInt("complete", table.complete());
        var owned = owned(p);
        var chances = CrateRules.chances(table, owned);
        var list = new ListTag();
        for (int i = 0; i < chances.length; i++) {
            var line = line(table.prizes().get(i));
            line.putDouble("chance", chances[i]);
            if (table.prizes().get(i).isLook() && owned.contains(table.prizes().get(i).look())) line.putBoolean("owned", true);
            list.add(line);
        }
        t.put("prizes", list);
        return t;
    }

    private static CompoundTag line(CrateRules.Prize prize) {
        var t = new CompoundTag();
        t.putString(prize.isLook() ? "look" : "item", prize.isLook() ? prize.look() : prize.item());
        t.putInt("count", prize.count());
        t.putInt("rarity", prize.rarity());
        return t;
    }

    private static Set<String> owned(ServerPlayer p) {
        return Wardrobe.unlockedIds(p);
    }

    // ---------------------------------------------------------------- opening

    /** Why this player can't use crates or keys right now (a lang key), or null. */
    private static String busy(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) return "crate.arcaneguilds.no.now";
        if (PracticeArena.active(p)) return "crate.arcaneguilds.no.arena";
        if (Duels.inDuel(p)) return "crate.arcaneguilds.no.duel";
        if (StaffSetups.testing(p)) return "crate.arcaneguilds.no.testing";
        return null;
    }

    /** From the page: {@code open|<crate>|<pos>} presses its button, with {@code |3} after it the one that opens three, {@code skip} ends the show early. */
    public static void act(ServerPlayer p, String what) {
        var part = what.split("\\|", -1);
        if (part[0].equals("skip")) {
            BUSY.remove(p.getUUID());
            return;
        }
        if (!part[0].equals("open") || part.length != 3 && !(part.length == 4 && part[3].equals("" + CrateRules.MANY))) return;
        var kind = CrateKind.of(part[1]);
        try {
            if (kind == null) return;
            var pos = BlockPos.of(Long.parseLong(part[2]));
            open(p, kind, pos, java.util.stream.DoubleStream.generate(p.getRandom()::nextDouble).limit(part.length == 4 ? CrateRules.MANY : 1).toArray());
        } catch (NumberFormatException ignored) {
            // not something the page sends
        }
    }

    /** Opens the crate at {@code pos} with one of the player's keys. Returns the prize's place in the table, -1 for the Jewel of a complete set, or -2 when it stays shut. */
    public static int open(ServerPlayer p, CrateKind kind, BlockPos pos, double roll) {
        int[] won = open(p, kind, pos, new double[]{roll});
        return won.length == 0 ? -2 : won[0];
    }

    /**
     * Opens it once for each roll, for one key each: all of them or, with too few keys, none. Each roll is its own, with
     * the same chances; a look won by the first is out of the next. Returns the prizes' places, empty when it stays shut.
     */
    public static int[] open(ServerPlayer p, CrateKind kind, BlockPos pos, double[] rolls) {
        var level = p.serverLevel();
        int now = p.server.getTickCount();
        if (rolls.length == 0 || pos.distToCenterSqr(p.position()) > REACH * REACH || !level.isLoaded(pos)
                || !(level.getBlockState(pos).getBlock() instanceof CrateBlock b) || b.kind != kind) return new int[0];
        if (BUSY.getOrDefault(p.getUUID(), 0) > now) return new int[0];         // the last one is still playing
        var table = CrateTables.get(kind);
        String no = busy(p);
        if (no == null && table == null) no = "crate.arcaneguilds.no.shut";
        int have = keys(p, kind);
        if (no == null && have < 1) no = "crate.arcaneguilds.no.key";
        if (no != null || have < rolls.length) {
            refuse(p, no != null ? Component.translatable(no) : Component.translatable("crate.arcaneguilds.no.keys", rolls.length, have));
            return new int[0];
        }
        int[] won = new int[rolls.length];
        var lines = new ListTag();
        for (int i = 0; i < rolls.length; i++) {
            won[i] = CrateRules.pick(CrateRules.chances(table, owned(p)), rolls[i]);
            var prize = won[i] < 0 ? new CrateRules.Prize("jewel", "", table.complete(), 100, CrateRules.RARE, 0) : table.prizes().get(won[i]);
            spend(p, kind, true, 1);
            award(p, kind, prize);
            CrateData.get(p.server).log(p.getUUID(), new CrateData.Opening(System.currentTimeMillis(), kind.id(), prize.count() + "x " + (prize.isLook() ? prize.look() : prize.item())));
            lines.add(line(prize));
        }
        BUSY.put(p.getUUID(), now + CrateRules.ticks(rolls.length));

        var t = new CompoundTag();
        t.putString("phase", OPENING);
        t.putString("crate", kind.id());
        t.putLong("pos", pos.asLong());
        t.putInt("times", rolls.length);
        for (var other : level.players())
            if (other != p && pos.distToCenterSqr(other.position()) < SEEN * SEEN) ModNetwork.sendEffect(other, t.copy());
        // only whoever opens it sees what drifts past and what they win
        t.putBoolean("mine", true);
        t.putInt("keys", keys(p, kind));
        t.put("won", lines);
        var reel = new ListTag();
        for (int i = 0; i < table.prizes().size(); i++) {
            int at = i;
            if (java.util.Arrays.stream(won).noneMatch(w -> w == at)) reel.add(line(table.prizes().get(i)));
        }
        t.put("reel", reel);
        ModNetwork.sendEffect(p, t);
        return won;
    }

    private static void award(ServerPlayer p, CrateKind kind, CrateRules.Prize prize) {
        if (prize.jewel()) {
            Jewels.pay(p, prize.count(), "FairyCraft: " + kind.title);
            ModNetwork.sync(p);
        } else if (prize.isLook()) {
            Wardrobe.grantQuietly(p, prize.look());
        } else {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(prize.item()));
            for (int left = prize.count(), max = item.getDefaultMaxStackSize(); left > 0; left -= max) {
                var s = new ItemStack(item, Math.min(max, left));
                hand(p.server, p.getUUID(), item instanceof CrateKeyItem ? bind(s, p.getUUID()) : s);
            }
        }
    }

    // ---------------------------------------------------------------- the claim list

    /** Hands over everything that waits and fits. Returns how many items were collected. */
    public static int claim(ServerPlayer p) {
        String no = busy(p);
        if (no != null) {
            refuse(p, Component.translatable(no));
            return 0;
        }
        var data = CrateData.get(p.server);
        int got = 0, left = 0;
        for (var s : data.take(p.getUUID())) {
            int had = s.getCount();
            var rest = s.copy();
            insert(p, rest);
            got += had - rest.getCount();
            left += rest.getCount();
            data.keep(p.getUUID(), rest);
        }
        if (got > 0) p.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .6f, 1);
        tell(p, left > 0 ? Component.translatable("crate.arcaneguilds.claim.some", got, left)
                : got > 0 ? Component.translatable("crate.arcaneguilds.claim.all", got) : Component.translatable("crate.arcaneguilds.claim.none"));
        return got;
    }

    private static void login(ServerPlayer p) {
        int n = CrateData.get(p.server).waiting(p.getUUID()).stream().mapToInt(ItemStack::getCount).sum();
        if (n > 0) tell(p, Component.translatable("crate.arcaneguilds.claim.login", n));
    }

    // ---------------------------------------------------------------- words

    static Component keyName(CrateKind kind) {
        return Component.translatable("item.arcaneguilds.crate_key_" + kind.id());
    }

    static Component fragmentName(CrateKind kind) {
        return Component.translatable("item.arcaneguilds.key_fragment_" + kind.id());
    }

    static void tell(ServerPlayer p, MutableComponent text) {
        p.sendSystemMessage(text.withColor(GOLD));
    }

    private static void refuse(ServerPlayer p, MutableComponent why) {
        p.displayClientMessage(why.withStyle(ChatFormatting.RED), true);
        p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, .5f, 1);
    }
}
