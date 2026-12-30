package com.arcaneguilds.pet;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.land.LandRules.ZoneType;
import com.arcaneguilds.pet.EggRules.Deed;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.staff.StaffSetups;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Mystery Eggs: finding them, warming the one a mage carries by what they do, and hatching it (docs/magic/mystery-egg.md). */
public final class MysteryEggs {
    private MysteryEggs() {}

    /** The phase of the message that shows an egg hatching. */
    public static final String HATCHING = "egg_hatch";
    /** Ticks it rocks and cracks before the pet is out. */
    public static final int SHOW = 60;
    /** Land counts again once this many other patches were crossed. */
    private static final int REMEMBERED = 160;
    private static final String MISSED = "egg_missed";

    private static final class Walk {
        final LinkedHashSet<Long> patches = new LinkedHashSet<>();
        int fish = -1;
    }

    private record News(long at, UUID who, PetKind kind) {}

    private static final Map<UUID, Walk> WALKS = new HashMap<>();
    private static final List<News> NEWS = new ArrayList<>();

    public static void init() {
        TickEvent.SERVER_POST.register(MysteryEggs::tick);
        PlayerEvent.PLAYER_QUIT.register(p -> WALKS.remove(p.getUUID()));
        LifecycleEvent.SERVER_STOPPED.register(s -> {
            WALKS.clear();
            NEWS.clear();
        });
    }

    private static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        for (var n : List.copyOf(NEWS)) if (n.at <= now) {
            NEWS.remove(n);
            tell(server, n);
        }
        for (var p : server.getPlayerList().getPlayers()) if ((now + p.getId()) % 20 == 0) look(p);
    }

    /** Once a second: ground covered, fish caught, and whether it is time. */
    private static void look(ServerPlayer p) {
        var walk = WALKS.computeIfAbsent(p.getUUID(), id -> new Walk());
        int fish = p.getStats().getValue(Stats.CUSTOM.get(Stats.FISH_CAUGHT)), caught = walk.fish < 0 ? 0 : fish - walk.fish;
        walk.fish = fish;
        long patch = ChunkPos.asLong(p.getBlockX() >> 6, p.getBlockZ() >> 6);
        boolean fresh = !walk.patches.remove(patch), first = walk.patches.isEmpty() && fresh;
        walk.patches.add(patch);
        if (walk.patches.size() > REMEMBERED) walk.patches.remove(walk.patches.iterator().next());
        if (caught > 0) com.arcaneguilds.relic.Relics.search(p, com.arcaneguilds.relic.Relic.BOOT, caught);
        var egg = carried(p);
        if (egg.isEmpty() || EggOffers.paused(p) || p.isSpectator() || !p.isAlive()) return;
        if (caught > 0) did(p, Deed.FISH, caught);
        if (fresh && !first) did(p, p.isInWater() || p.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat ? Deed.SWIM : Deed.TRAVEL, 1);
        if (EggRules.total(MysteryEgg.warmth(egg)) >= EggRules.HATCH && quiet(p)) hatch(p, egg, p.getRandom().nextDouble());
    }

    private static boolean quiet(ServerPlayer p) {
        return !Pets.fighting(p) && !Duels.inDuel(p) && Land.zoneType(p) != ZoneType.PVP && !p.isInvisible();
    }

    /** The egg that gets the warmth: only one at a time. */
    static ItemStack carried(ServerPlayer p) {
        var bag = p.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).getItem() instanceof MysteryEgg) return bag.getItem(i);
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- warming

    public static void did(ServerPlayer p, Deed deed) {
        did(p, deed, 1);
    }

    public static void did(ServerPlayer p, Deed deed, double times) {
        var egg = carried(p);
        double by = deed.warmth * times;
        // farmed monsters give parts of a point: the part decides the odds of a whole one
        int whole = (int) by + (p.getRandom().nextDouble() < by - (int) by ? 1 : 0);
        if (egg.isEmpty() || whole <= 0 || EggOffers.paused(p)) return;
        int before = EggRules.stage(EggRules.total(MysteryEgg.warmth(egg)));
        MysteryEgg.warm(egg, deed, whole);
        int now = EggRules.stage(EggRules.total(MysteryEgg.warmth(egg)));
        if (now == before) return;
        p.displayClientMessage(Component.translatable("item.arcaneguilds.mystery_egg.stage" + now).withColor(Crates.GOLD), true);
        p.playNotifySound(SoundEvents.TURTLE_EGG_CRACK, SoundSource.PLAYERS, .8f, .8f + .15f * now);
    }

    /** From {@link com.arcaneguilds.magic.ItemFinds}: a kill that counts as a hunt; {@code share} is its anti-farming share. */
    public static void hunted(ServerPlayer p, LivingEntity mob, boolean boss, float share) {
        var level = mob.level();
        if (boss) {
            com.arcaneguilds.magic.cosmetic.GrowingLooks.beatBoss(p);
            did(p, Deed.BOSS, share);
            search(p, EggRules.FROM_BOSS * share);
            com.arcaneguilds.curse.Curses.beat(p, share);
            com.arcaneguilds.curse.Curses.search(p, com.arcaneguilds.curse.Curses.BOSS * share);
            return;
        }
        boolean night = level.isNight() && level.canSeeSky(mob.blockPosition().above());
        did(p, night ? Deed.NIGHT : Deed.FIGHT, share);
        com.arcaneguilds.curse.Curses.beat(p, share);
        if (night) com.arcaneguilds.relic.Relics.search(p, com.arcaneguilds.relic.Relic.MOON, share);
    }

    /** A story boss or a rematch was won. */
    public static void beatBoss(ServerPlayer p) {
        com.arcaneguilds.magic.cosmetic.GrowingLooks.beatBoss(p);
        did(p, Deed.BOSS);
        search(p, EggRules.FROM_BOSS);
        com.arcaneguilds.curse.Curses.search(p, com.arcaneguilds.curse.Curses.BOSS);
        com.arcaneguilds.quest.MapPiece.search(p, com.arcaneguilds.quest.MapPiece.Part.BOSS, 1);
    }

    public static void finishedDungeon(ServerPlayer p) {
        com.arcaneguilds.curse.Curses.search(p, com.arcaneguilds.curse.Curses.DUNGEON);
        com.arcaneguilds.quest.MapPiece.search(p, com.arcaneguilds.quest.MapPiece.Part.DUNGEON, 1);
        did(p, Deed.DUNGEON);
        search(p, EggRules.FROM_DUNGEON);
    }

    // ---------------------------------------------------------------- finding

    public static void search(ServerPlayer p, double chance) {
        search(p, chance, p.getRandom().nextDouble());
    }

    /** Looks for an egg. {@code roll} is 0 to 1. */
    static boolean search(ServerPlayer p, double chance, double roll) {
        if (chance <= 0 || StaffSetups.testing(p) || !EggOffers.eligible(p)) return false;
        var saved = PlayerStore.INSTANCE.extra(p);
        double missed = saved.getDouble(MISSED);
        if (roll >= EggRules.chance(chance, missed)) {
            saved.putDouble(MISSED, EggRules.afterMiss(missed, chance));
            return false;
        }
        saved.putDouble(MISSED, 0);
        EggOffers.offer(p);
        return true;
    }

    public static void give(ServerPlayer p) {
        Crates.hand(p.server, p.getUUID(), new ItemStack(ModRegistry.MYSTERY_EGG.get()));
    }

    // ---------------------------------------------------------------- hatching

    static PetKind hatch(ServerPlayer p, ItemStack egg, double roll) {
        if (StaffSetups.testing(p)) return null;
        var owned = EnumSet.noneOf(PetKind.class);
        for (var k : PetKind.values()) if (Pets.owns(p.server, p.getUUID(), k)) owned.add(k);
        var kind = EggRules.hatch(MysteryEgg.warmth(egg), owned, roll);
        egg.shrink(1);
        com.arcaneguilds.magic.cosmetic.SpellStyles.did(p, com.arcaneguilds.magic.cosmetic.SpellStyles.Feat.HATCHED);
        if (kind == null) {
            Jewels.pay(p, EggRules.NOBODY_NEW, "FairyCraft: Mystery Egg");
            p.sendSystemMessage(Component.translatable("item.arcaneguilds.mystery_egg.nobody", Jewels.amount(EggRules.NOBODY_NEW)).withColor(Crates.GOLD));
            return null;
        }
        // saved at once: the show is only for the eyes
        var t = new CompoundTag();
        t.putString("phase", HATCHING);
        t.putInt("owner", p.getId());
        for (var viewer : p.serverLevel().players()) if (viewer.distanceToSqr(p) < 64 * 64) ModNetwork.sendEffect(viewer, t.copy());
        Pets.give(p.server, p.getUUID(), kind);
        if (EggOffers.mode(p).equals("auto") && PetData.get(p.server).of(p.getUUID()).out.isEmpty()) Pets.call(p, kind);
        NEWS.add(new News(p.server.getTickCount() + SHOW, p.getUUID(), kind));
        return kind;
    }

    private static void tell(MinecraftServer server, News n) {
        var p = server.getPlayerList().getPlayer(n.who);
        if (p == null) return;
        var name = Component.translatable(n.kind.key()).withColor(n.kind.colour);
        boolean out = PetData.get(server).of(n.who).out.equals(n.kind.id());
        p.sendSystemMessage(Component.translatable("item.arcaneguilds.mystery_egg.hatched", name).withColor(Crates.GOLD)
                .append(" ").append(Welcome.button(Component.translatable("pet.arcaneguilds.cmd." + (out ? "away" : "call")),
                        out ? "/pet away" : "/pet out " + n.kind.id())));
        if (n.kind == PetKind.CHICKEN)
            server.getPlayerList().broadcastSystemMessage(Component.translatable("item.arcaneguilds.mystery_egg.chicken", p.getDisplayName()).withColor(Crates.GOLD), false);
    }
}
