package com.arcaneguilds.world.edolas.wanted;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasMagic;
import com.arcaneguilds.world.edolas.faction.Faction;
import com.arcaneguilds.world.edolas.faction.FactionWorld;
import com.arcaneguilds.world.edolas.faction.Factions;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.parkour.Parkour;
import com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle;
import com.arcaneguilds.world.edolas.wanted.WantedRules.Offence;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * E3.2: the Wanted level. Breaking Royal law where the Army can see it adds stars; the Army sends patrols that
 * grow with the stars, and a Fairy Hunter squad from 4. Stars fade one per 10 minutes out of sight, or one per
 * fine paid at the black market. Killed by soldiers while Wanted, a player loses their illegal items (only
 * those) to the Army, and can buy them back from the black market dealer.
 */
public final class Wanted {
    private static final Logger LOG = LogUtils.getLogger();
    public static final String KEY = "arcaneguilds.edolas_wanted";
    /** Royal Army standing lost for killing a soldier, and the guild's thanks. */
    public static final int KILL_ROYAL = -50, KILL_GUILD = 10;
    /** How far from the player patrol soldiers turn up. */
    public static int patrolMin = 20, patrolMax = 30;

    private static final Map<UUID, ServerBossEvent> bars = new HashMap<>();

    private Wanted() {}

    public static void init() {}

    // ---- state ----

    static CompoundTag data(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (!extra.contains(KEY)) extra.put(KEY, new CompoundTag());
        return extra.getCompound(KEY);
    }

    public static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    public static int stars(ServerPlayer p) {
        return WantedRules.clamp(data(p).getInt("stars"));
    }

    /**
     * Whether Edolas's creatures and soldiers go for this player by themselves: someone Wanted (striking a soldier or
     * one of Edolas's people makes you that), or a member of a dark guild. Everyone else is left alone until they
     * strike first.
     */
    public static boolean provoked(ServerPlayer p) {
        return stars(p) > 0 || com.arcaneguilds.law.Dark.member(p);
    }

    /** {@link #provoked(ServerPlayer)} for a mob's target goal. Nobody is a target during a parkour run. */
    public static boolean fairGame(net.minecraft.world.entity.LivingEntity e) {
        return e instanceof ServerPlayer p && provoked(p) && !Parkour.running(p);
    }

    public static long lastSeen(ServerPlayer p) {
        return data(p).getLong("seen");
    }

    public static void setLastSeen(ServerPlayer p, long t) {
        data(p).putLong("seen", t);
    }

    /** Sets the stars directly (staff, fines, arrests). */
    public static void setStars(ServerPlayer p, int stars) {
        var d = data(p);
        int before = WantedRules.clamp(d.getInt("stars"));
        int after = WantedRules.clamp(stars);
        d.putInt("stars", after);
        if (after > before) d.putLong("seen", now(p.server));
        if (after < WantedRules.HUNTER_STARS) d.remove("squad_told");
        if (after == 0 && before > 0)
            p.sendSystemMessage(Component.literal("You're no longer Wanted.").withStyle(ChatFormatting.GREEN));
        updateBar(p);
    }

    /** Counts an offence: +1 star, at most once a minute for each kind. True if it counted. */
    public static boolean offence(ServerPlayer p, Offence o) {
        if (p.isCreative() || p.isSpectator()) return false;
        var d = data(p);
        long now = now(p.server);
        String key = "last_" + o.name().toLowerCase(java.util.Locale.ROOT);
        long last = d.contains(key) ? d.getLong(key) : Long.MIN_VALUE;
        if (!WantedRules.counts(last, now)) return false;
        d.putLong(key, now);
        int stars = WantedRules.clamp(stars(p) + 1);
        d.putInt("stars", stars);
        d.putLong("seen", now);
        p.sendSystemMessage(Component.literal("Wanted " + WantedRules.label(stars)).withStyle(ChatFormatting.RED)
                .append(Component.literal(": " + o.why + ".").withStyle(ChatFormatting.GRAY)));
        p.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 0.8F, 0.7F);
        if (stars >= WantedRules.HUNTER_STARS && !d.getBoolean("squad_told")) {
            d.putBoolean("squad_told", true);
            p.sendSystemMessage(Component.literal("A Crimson Huntress squad has been sent after you.").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        }
        updateBar(p);
        return true;
    }

    // ---- where the Army watches ----

    public static boolean inCity(ServerPlayer p) {
        return p.level().dimension() == Edolas.LEVEL && FactionWorld.get(p.server).inCity(p.blockPosition());
    }

    /** Soldiers near enough to see this player, who can. */
    public static List<RoyalSoldier> watchers(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(RoyalSoldier.class, p.getBoundingBox().inflate(WantedRules.SIGHT),
                s -> s.isAlive() && s.distanceTo(p) <= WantedRules.SIGHT && s.hasLineOfSight(p));
    }

    /** The Royal City's watch sees everything in the city; elsewhere a soldier has to see you. */
    public static boolean seen(ServerPlayer p) {
        return inCity(p) || !watchers(p).isEmpty();
    }

    static boolean overclockedOnRoyalRoads(ServerPlayer p) {
        return p.getVehicle() instanceof LacrimaVehicle v && v.getControllingPassenger() == p && v.overclocked()
                && v.getDeltaMovement().horizontalDistanceSqr() > 0.0025 && Factions.royalLand(p.serverLevel(), p.blockPosition());
    }

    /** One player's once-a-second check in Edolas: offences, being seen, the bar. */
    public static void check(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) {
            removeBar(p);
            return;
        }
        boolean watched = seen(p);
        if (watched && stars(p) > 0) setLastSeen(p, now(p.server));
        if (EdolasMagic.hasXBall(p) && inCity(p)) offence(p, Offence.X_BALL_IN_CITY);
        if (watched && (Factions.contraband(p.getMainHandItem()) || Factions.contraband(p.getOffhandItem())))
            offence(p, Offence.ILLEGAL_ITEM);
        if (overclockedOnRoyalRoads(p)) offence(p, Offence.OVERCLOCKED_ENGINE);
        updateBar(p);
    }

    /** Stars fade one per 10 minutes out of sight, wherever the player is. */
    public static void decay(ServerPlayer p) {
        int stars = stars(p);
        if (stars == 0) return;
        long seen = lastSeen(p), now = now(p.server);
        int left = WantedRules.decayed(stars, seen, now);
        if (left == stars) return;
        setLastSeen(p, seen + (long) (stars - left) * WantedRules.DECAY_TICKS);
        if (left > 0) p.sendSystemMessage(Component.literal("The trail goes cold: Wanted " + WantedRules.label(left) + ".").withStyle(ChatFormatting.GRAY));
        setStars(p, left);
    }

    public static void tick(MinecraftServer server) {
        long t = server.getTickCount();
        if (t % 20 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            decay(p);
            if (p.level().dimension() == Edolas.LEVEL) check(p);
            else removeBar(p);
        }
        if (t % 200 == 0) {
            var edolas = server.getLevel(Edolas.LEVEL);
            if (edolas != null) for (ServerPlayer p : edolas.players())
                if (stars(p) > 0 && !p.isCreative() && !p.isSpectator()) patrol(p);
        }
    }

    // ---- the bar ----

    static void updateBar(ServerPlayer p) {
        int stars = stars(p);
        if (stars == 0 || p.level().dimension() != Edolas.LEVEL) {
            removeBar(p);
            return;
        }
        var bar = bars.computeIfAbsent(p.getUUID(), id -> {
            var b = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
            b.addPlayer(p);
            return b;
        });
        if (!bar.getPlayers().contains(p)) bar.addPlayer(p);
        long now = now(p.server), seen = lastSeen(p);
        boolean fresh = now - seen < 40;
        float left = WantedRules.timerLeft(seen, now);
        bar.setName(Component.literal("Wanted " + WantedRules.label(stars)).withStyle(ChatFormatting.RED)
                .append(Component.literal(fresh ? " · they've seen you"
                        : " · one fades in " + WantedRules.clock((long) (left * WantedRules.DECAY_TICKS))).withStyle(ChatFormatting.GRAY)));
        bar.setProgress(Math.max(0, Math.min(1, left)));
    }

    public static void removeBar(ServerPlayer p) {
        var bar = bars.remove(p.getUUID());
        if (bar != null) bar.removeAllPlayers();
    }

    public static void reset() {
        for (var bar : bars.values()) bar.removeAllPlayers();
        bars.clear();
    }

    // ---- patrols ----

    public static List<RoyalSoldier> patrolOf(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(RoyalSoldier.class, p.getBoundingBox().inflate(96),
                s -> s.isAlive() && p.getUUID().equals(s.hunting()));
    }

    /** Tops up the soldiers and Fairy Hunters sent after a player to what their stars call for. Returns how many came. */
    public static int patrol(ServerPlayer p) {
        int stars = stars(p);
        int soldiers = WantedRules.soldiers(stars), hunters = WantedRules.hunters(stars);
        for (RoyalSoldier s : patrolOf(p)) {
            if (s.rank() == RoyalSoldier.Rank.HUNTER) hunters--;
            else soldiers--;
        }
        int came = 0;
        // E3.4: the rank and file is a mix: soldiers first, then lancers and riflemen.
        int have = patrolOf(p).size();
        for (int i = 0; i < soldiers; i++) if (send(p, WantedRegistry.patrolType(have + i))) came++;
        for (int i = 0; i < hunters; i++) if (send(p, WantedRegistry.FAIRY_HUNTER.get())) came++;
        return came;
    }

    private static boolean send(ServerPlayer p, EntityType<? extends RoyalSoldier> type) {
        var s = place(p.serverLevel(), type, p, patrolMin, patrolMax, 12);
        if (s == null) return false;
        s.hunt(p);
        p.serverLevel().addFreshEntity(s);
        return true;
    }

    /**
     * Finds a dry spot {@code min}–{@code max} blocks from {@code near}, within {@code dy} blocks of its height and
     * off the parkour course, and makes a soldier there (not yet added to the level). Null if there is none.
     */
    public static RoyalSoldier place(ServerLevel level, EntityType<? extends RoyalSoldier> type, net.minecraft.world.entity.Entity near,
                                     double min, double max, int dy) {
        var random = near.getRandom();
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = min + random.nextDouble() * (max - min);
            int x = (int) Math.floor(near.getX() + Math.cos(angle) * dist), z = (int) Math.floor(near.getZ() + Math.sin(angle) * dist);
            if (!level.hasChunkAt(new BlockPos(x, 0, z))) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            var pos = new BlockPos(x, y, z);
            if (y <= level.getMinBuildHeight() || !level.getFluidState(pos.below()).isEmpty() || !level.getFluidState(pos).isEmpty()) continue;
            if (Math.abs(y - near.getY()) > dy || Parkour.onCourse(level, pos) || Parkour.onCourse(level, pos.below())) continue;
            if (!level.noCollision(type.getSpawnAABB(x + 0.5, y, z + 0.5)) || com.arcaneguilds.world.Ground.building(level, pos)) continue;
            var s = type.create(level);
            if (s == null) return null;
            s.moveTo(x + 0.5, y, z + 0.5, random.nextFloat() * 360, 0);
            s.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            return s;
        }
        return null;
    }

    // ---- soldiers hurt and killed, players arrested ----

    public static void soldierHurt(RoyalSoldier s, DamageSource source) {
        if (source.getEntity() instanceof ServerPlayer p) offence(p, Offence.ASSAULT);
    }

    /** One of Edolas's people: a faction's trader, a black market dealer, an Exceed, or any villager in Edolas. */
    public static boolean citizen(net.minecraft.world.entity.Entity e) {
        return e instanceof com.arcaneguilds.world.edolas.mobs.ExceedCitizen || Factions.npcFaction(e) != null
                || e.getTags().contains(com.arcaneguilds.world.edolas.lacrima.BlackMarket.DEALER)
                || e instanceof net.minecraft.world.entity.npc.AbstractVillager && e.level().dimension() == Edolas.LEVEL;
    }

    /** Hitting one of Edolas's people is an offence, even though the traders can't be hurt. */
    public static void struck(net.minecraft.world.entity.player.Player by, net.minecraft.world.entity.Entity target) {
        if (by instanceof ServerPlayer p && citizen(target)) offence(p, Offence.ASSAULT_CITIZEN);
    }

    public static void soldierKilled(RoyalSoldier s, DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer p)) return;
        offence(p, Offence.ASSAULT);
        Factions.change(p, Faction.FAIRY_TAIL, KILL_GUILD, "");
        Factions.change(p, Faction.ROYAL_ARMY, KILL_ROYAL, "a soldier killed");
    }

    /**
     * A Wanted player killed by the Royal Army: their illegal items (only those) are confiscated and logged, and
     * their stars are cleared. Runs before the death drops.
     */
    public static void died(ServerPlayer p, DamageSource source) {
        if (stars(p) == 0 || !(source.getEntity() instanceof RoyalSoldier)) return;
        var data = ConfiscationData.get(p.server);
        var inv = p.getInventory();
        List<String> taken = new java.util.ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (Factions.contraband(s)) {
                take(p, data, s, taken);
                inv.setItem(i, ItemStack.EMPTY);
            } else {
                searchInside(p, data, s, taken);
            }
        }
        // E3 exit gate: no slipping it past the Army on the cursor, or by throwing it down just before the end.
        ItemStack carried = p.containerMenu.getCarried();
        if (Factions.contraband(carried)) {
            take(p, data, carried, taken);
            p.containerMenu.setCarried(ItemStack.EMPTY);
        } else {
            searchInside(p, data, carried, taken);
        }
        for (var dropped : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                p.getBoundingBox().inflate(WantedRules.THROWN_REACH), e -> e.getOwner() == p)) {
            ItemStack s = dropped.getItem();
            if (Factions.contraband(s)) {
                take(p, data, s, taken);
                dropped.discard();
            } else if (searchInside(p, data, s, taken)) {
                dropped.setItem(s.copy());  // the stack changed in place: resend it
            }
        }
        setStars(p, 0);
        if (!taken.isEmpty())
            p.sendSystemMessage(Component.literal("The Royal Army confiscated " + String.join(", ", taken)
                    + ". The black market can get them back.").withStyle(ChatFormatting.GOLD));
    }

    private static void take(ServerPlayer p, ConfiscationData data, ItemStack s, List<String> taken) {
        data.add(p.getUUID(), s);
        LOG.info("[Wanted] Confiscated from {} ({}) at {} in {}: {} x{} (confiscation #{})", p.getGameProfile().getName(), p.getUUID(),
                p.blockPosition().toShortString(), p.level().dimension().location(), net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()),
                s.getCount(), data.total);
        taken.add(s.getCount() + "× " + s.getHoverName().getString());
    }

    /**
     * Takes contraband out of a carried container (a shulker box or a bundle), leaving the rest inside. True if
     * anything was taken.
     */
    static boolean searchInside(ServerPlayer p, ConfiscationData data, ItemStack holder, List<String> taken) {
        boolean any = false;
        var box = holder.get(net.minecraft.core.component.DataComponents.CONTAINER);
        if (box != null) {
            var keep = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);  // a shulker box's 27 slots
            box.copyInto(keep);
            for (int i = 0; i < keep.size(); i++) {
                ItemStack s = keep.get(i);
                if (!s.isEmpty() && Factions.contraband(s)) {
                    take(p, data, s, taken);
                    any = true;
                    keep.set(i, ItemStack.EMPTY);  // the other items keep their slots
                }
            }
            if (any) holder.set(net.minecraft.core.component.DataComponents.CONTAINER,
                    net.minecraft.world.item.component.ItemContainerContents.fromItems(keep));
        }
        var bundle = holder.get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) {
            var keep = new net.minecraft.world.item.component.BundleContents.Mutable(net.minecraft.world.item.component.BundleContents.EMPTY);
            boolean bundled = false;
            for (ItemStack s : bundle.itemsCopy()) {
                if (Factions.contraband(s)) {
                    take(p, data, s, taken);
                    bundled = true;
                } else {
                    keep.tryInsert(s);
                }
            }
            if (bundled) holder.set(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS, keep.toImmutable());
            any |= bundled;
        }
        return any;
    }

    // ---- logging out mid-chase ----

    /** The trail doesn't go cold while you're offline: the time away is added back to "last seen" on return. */
    public static void logout(ServerPlayer p) {
        if (stars(p) > 0) data(p).putLong("logout", now(p.server));
    }

    public static void login(ServerPlayer p) {
        var d = data(p);
        if (!d.contains("logout")) return;
        long away = d.getLong("logout");
        d.remove("logout");
        if (stars(p) > 0) setLastSeen(p, WantedRules.afterAbsence(lastSeen(p), away, now(p.server)));
    }

    // ---- the black market: fines and buy-backs ----

    /**
     * Sneak-using the black market dealer: pays off a star if you're Wanted, otherwise buys back your latest
     * confiscated stack. Lacrima Shards in hand pay. True if it handled the click.
     */
    public static boolean dealer(ServerPlayer p, ItemStack held) {
        int stars = stars(p);
        boolean shards = held.is(EdolasRegistry.LACRIMA_SHARD.get());
        if (stars > 0) {
            int fine = WantedRules.fine(stars);
            if (!shards || held.getCount() < fine) {
                p.sendSystemMessage(Component.literal("Black Market Dealer: ").withStyle(ChatFormatting.DARK_PURPLE)
                        .append(Component.literal("\"I can make a star go away. " + fine + " Lacrima Shards, in your hand.\"").withStyle(ChatFormatting.WHITE)));
                return true;
            }
            held.shrink(fine);
            p.sendSystemMessage(Component.literal("A few records go missing. ").withStyle(ChatFormatting.DARK_PURPLE)
                    .append(Component.literal("Wanted " + WantedRules.label(stars - 1) + ".").withStyle(ChatFormatting.GRAY)));
            setStars(p, stars - 1);
            return true;
        }
        var list = ConfiscationData.get(p.server).of(p.getUUID());
        if (list.isEmpty()) return false;
        if (!shards || held.getCount() < WantedRules.BUY_BACK) {
            p.sendSystemMessage(Component.literal("Black Market Dealer: ").withStyle(ChatFormatting.DARK_PURPLE)
                    .append(Component.literal("\"The Army's storeroom has " + list.size() + " of your things. " + WantedRules.BUY_BACK
                            + " shards a lot, in your hand.\"").withStyle(ChatFormatting.WHITE)));
            return true;
        }
        held.shrink(WantedRules.BUY_BACK);
        ItemStack back = list.remove(list.size() - 1);
        ConfiscationData.get(p.server).setDirty();
        LOG.info("[Wanted] {} ({}) bought back {} x{}", p.getGameProfile().getName(), p.getUUID(),
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(back.getItem()), back.getCount());
        p.sendSystemMessage(Component.literal("Back from the Army's storeroom: " + back.getCount() + "× " + back.getHoverName().getString() + ".")
                .withStyle(ChatFormatting.DARK_PURPLE));
        if (!p.getInventory().add(back)) p.drop(back, false);
        return true;
    }

    // ---- commands ----

    /** {@code /reputation wanted}. */
    public static void show(CommandSourceStack to, ServerPlayer p) {
        int stars = stars(p);
        long left = (long) (WantedRules.timerLeft(lastSeen(p), now(p.server)) * WantedRules.DECAY_TICKS);
        to.sendSuccess(() -> stars == 0 ? Component.literal(p.getGameProfile().getName() + " isn't Wanted.").withStyle(ChatFormatting.GREEN)
                : Component.literal(p.getGameProfile().getName() + ": Wanted " + WantedRules.label(stars)).withStyle(ChatFormatting.RED)
                        .append(Component.literal(" · one fades in " + WantedRules.clock(left) + " out of sight · fine "
                                + WantedRules.fine(stars) + " shards at the black market").withStyle(ChatFormatting.GRAY)), false);
        var list = ConfiscationData.get(p.server).of(p.getUUID());
        if (!list.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (ItemStack s : list) sb.append(sb.isEmpty() ? "" : ", ").append(s.getCount()).append("× ").append(s.getHoverName().getString());
            to.sendSuccess(() -> Component.literal("Confiscated (" + WantedRules.BUY_BACK + " shards a lot to buy back): " + sb).withStyle(ChatFormatting.GOLD), false);
        }
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("wanted")
                .then(Commands.literal("set").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("stars", IntegerArgumentType.integer(0, WantedRules.MAX_STARS)).executes(c -> {
                            var p = EntityArgument.getPlayer(c, "player");
                            setStars(p, IntegerArgumentType.getInteger(c, "stars"));
                            setLastSeen(p, now(p.server));
                            c.getSource().sendSuccess(() -> Component.literal(p.getGameProfile().getName() + ": Wanted "
                                    + WantedRules.label(stars(p))), true);
                            return 1;
                        }))))
                .then(Commands.literal("show").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    show(c.getSource(), EntityArgument.getPlayer(c, "player"));
                    return 1;
                })))
                .then(Commands.literal("patrol").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    var p = EntityArgument.getPlayer(c, "player");
                    int came = stars(p) == 0 ? 0 : patrol(p);
                    c.getSource().sendSuccess(() -> Component.literal(came + " soldier(s) sent after " + p.getGameProfile().getName()
                            + (stars(p) == 0 ? " (they aren't Wanted)." : ".")), true);
                    return came;
                })))
                .then(Commands.literal("log").executes(c -> {
                    var d = ConfiscationData.get(c.getSource().getServer());
                    int waiting = d.held.values().stream().mapToInt(List::size).sum();
                    c.getSource().sendSuccess(() -> Component.literal(d.total + " confiscation(s) so far; " + waiting
                            + " lot(s) waiting to be bought back. Each one is in the server log under [Wanted]."), false);
                    return 1;
                }));
    }
}
