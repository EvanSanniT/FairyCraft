package com.arcaneguilds.world.edolas.faction;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.lacrima.BlackMarket;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.vehicle.EngineTier;
import com.arcaneguilds.world.edolas.vehicle.LacrimaEngineItem;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;
import com.arcaneguilds.world.edolas.vehicle.VehicleRegistry;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.architectury.event.EventResult;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * E3.1: faction reputation in play. Three traders (the Royal Quartermaster, the guild barkeep in the moving hall,
 * and the Exceed Envoy) hand out requests and sell to players by standing. Reputation moves with what players do
 * in Edolas: turning in contraband, delivering lacrima, finishing requests, swallowing X-Balls on Royal land, or
 * mining near Extalia. Edolas Fairy Tail's standing also sets black-market prices.
 */
public final class Factions {
    public static final String NPC_TAG = "arcaneguilds.faction.";
    /** Entities with this tag ride along when the guild hall moves. */
    public static final String HALL_NPC = "arcaneguilds.hall_npc";
    static final String REP = "arcaneguilds.edolas_rep", ACTIVE = "arcaneguilds.edolas_requests", LAST = "arcaneguilds.edolas_request_last";
    public static final TagKey<Item> CONTRABAND = TagKey.create(Registries.ITEM, ArcaneGuilds.id("edolas/contraband"));
    public static final ResourceLocation REQUESTS_FILE = ArcaneGuilds.id("edolas/faction_requests.json");

    public static final int CONTRABAND_ROYAL = 40, CONTRABAND_FAIRY_TAIL = -15, CONTRABAND_BOUNTY = 1;
    public static final int SHARD_DELIVERY = 5;
    public static final int X_BALL_ROYAL = -150, EXTALIA_ORE = -20;
    /** What the black market dealer says, in chat and above the hotbar, to someone who hasn't finished the Capital Parkour (Brad, Jan 2 2027). */
    public static final String UNPROVEN = "edolas.arcaneguilds.dealer.unproven", UNPROVEN_SHORT = "edolas.arcaneguilds.dealer.unproven.short";
    public static final String REFUSED = "\"Not you. Not here. Walk away.\"";

    private static List<FactionRequest> requests = FactionRequest.DEFAULT;

    private Factions() {}

    public static void init() {}

    // ---- reputation ----

    public static Reputation rep(ServerPlayer p) {
        return Reputation.load(PlayerStore.INSTANCE.extra(p).getCompound(REP));
    }

    public static Standing standing(ServerPlayer p, Faction f) {
        return rep(p).standing(f);
    }

    /** Changes a player's reputation and tells them: the action bar for the change, chat for a new tier. */
    public static Reputation.Change change(ServerPlayer p, Faction f, int delta, String why) {
        var rep = rep(p);
        var c = rep.add(f, delta);
        PlayerStore.INSTANCE.extra(p).put(REP, rep.save());
        if (c.delta() == 0 && !c.capped()) return c;
        String sign = c.delta() >= 0 ? "+" : "";
        MutableComponent bar = Component.literal(sign + c.delta() + " " + f.title).withColor(f.colour)
                .append(Component.literal(" · " + c.to().title + " (" + c.after() + ")").withColor(c.to().colour));
        if (!why.isEmpty()) bar.append(Component.literal(" · " + why).withStyle(ChatFormatting.GRAY));
        if (c.capped()) bar.append(Component.literal(" · held back by your " + f.rival().title + " standing").withStyle(ChatFormatting.GRAY));
        p.displayClientMessage(bar, true);
        if (c.tierChanged()) {
            boolean up = c.to().ordinal() > c.from().ordinal();
            p.sendSystemMessage(Component.literal(up ? "Your standing rises: " : "Your standing falls: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(c.to().title).withColor(c.to().colour))
                    .append(Component.literal(" with the ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(f.title).withColor(f.colour)).append(Component.literal(".").withStyle(ChatFormatting.GRAY)));
            if (c.to() == Standing.HOSTILE) p.sendSystemMessage(Component.literal("Their people won't deal with you now.").withStyle(ChatFormatting.RED));
            p.playNotifySound(up ? SoundEvents.PLAYER_LEVELUP : SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6F, up ? 1.3F : 0.8F);
        }
        return c;
    }

    public static Reputation.Change set(ServerPlayer p, Faction f, int value) {
        var rep = rep(p);
        var c = rep.set(f, value);
        PlayerStore.INSTANCE.extra(p).put(REP, rep.save());
        return c;
    }

    // ---- territory ----

    public static boolean royalLand(ServerLevel level, BlockPos pos) {
        return level.dimension() == Edolas.LEVEL
                && (FactionWorld.get(level.getServer()).inCity(pos) || level.getBiome(pos).is(Edolas.ROYAL_PLAINS));
    }

    public static boolean nearExtalia(ServerLevel level, BlockPos pos) {
        return level.dimension() == Edolas.LEVEL && FactionWorld.get(level.getServer()).nearExtalia(pos);
    }

    // ---- hooks from the rest of Edolas ----

    /** An X-Ball swallowed on Royal land costs Royal Army standing. */
    public static void xBallUsed(ServerPlayer p) {
        if (royalLand(p.serverLevel(), p.blockPosition())) change(p, Faction.ROYAL_ARMY, X_BALL_ROYAL, "an X-Ball on Royal land");
    }

    public static void oreMined(ServerPlayer p, BlockPos pos) {
        if (p.level().dimension() != Edolas.LEVEL) return;
        com.arcaneguilds.world.edolas.mobs.EdolasMobs.oreMined(p.serverLevel(), pos);  // E3.4: mined-out land
        progress(p, FactionRequest.Goal.MINE_ORE, 1);
        if (nearExtalia(p.serverLevel(), pos)) change(p, Faction.EXCEEDS, EXTALIA_ORE, "mining near Extalia");
    }

    public static void crushed(ServerPlayer p, int raw) {
        progress(p, FactionRequest.Goal.CRUSH_RAW, raw);
    }

    public static void burned(ServerPlayer p, int shards) {
        progress(p, FactionRequest.Goal.BURN_SHARDS, shards);
    }

    public static void parkourCleared(ServerPlayer p) {
        progress(p, FactionRequest.Goal.CLEAR_PARKOUR, 1);
    }

    public static void mobDefeated(ServerPlayer p, LivingEntity mob) {
        if (mob instanceof Enemy && mob.level().dimension() == Edolas.LEVEL) progress(p, FactionRequest.Goal.DEFEAT_MOBS, 1);
    }

    // ---- requests ----

    public static void loadRequests(MinecraftServer server) {
        requests = server.getResourceManager().getResource(REQUESTS_FILE).map(r -> {
            try (var in = r.open()) {
                return FactionRequest.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            } catch (java.io.IOException e) {
                return FactionRequest.DEFAULT;
            }
        }).orElse(FactionRequest.DEFAULT);
    }

    public static List<FactionRequest> requests() {
        return requests;
    }

    public static @Nullable FactionRequest active(ServerPlayer p, Faction f) {
        var tag = PlayerStore.INSTANCE.extra(p).getCompound(ACTIVE).getCompound(f.id());
        String id = tag.getString("id");
        if (id.isEmpty()) return null;
        for (var r : requests) if (r.id().equals(id) && r.faction() == f) return r;
        return null;
    }

    public static int progressOf(ServerPlayer p, Faction f) {
        return PlayerStore.INSTANCE.extra(p).getCompound(ACTIVE).getCompound(f.id()).getInt("progress");
    }

    static void setActive(ServerPlayer p, Faction f, @Nullable FactionRequest r, int progress) {
        var extra = PlayerStore.INSTANCE.extra(p);
        var all = extra.getCompound(ACTIVE);
        if (r == null) all.remove(f.id());
        else {
            var t = new net.minecraft.nbt.CompoundTag();
            t.putString("id", r.id());
            t.putInt("progress", progress);
            all.put(f.id(), t);
        }
        extra.put(ACTIVE, all);
    }

    /** Counts something a player did towards every active request with that goal. */
    public static void progress(ServerPlayer p, FactionRequest.Goal goal, int amount) {
        if (amount <= 0) return;
        for (Faction f : Faction.values()) {
            var r = active(p, f);
            if (r == null || r.goal() != goal) continue;
            int before = progressOf(p, f);
            if (before >= r.count()) continue;
            int after = Math.min(r.count(), before + amount);
            setActive(p, f, r, after);
            if (after >= r.count())
                p.sendSystemMessage(Component.literal("Request done. Go back to the " + npcTitle(f) + " to collect.").withColor(f.colour));
            else p.displayClientMessage(Component.literal(f.title + " request: " + r.progressLabel(after)).withColor(f.colour), true);
        }
    }

    /** Whether a faction has sent this player to defeat monsters, and some are still to do. */
    public static boolean hunting(ServerPlayer p) {
        for (Faction f : Faction.values()) {
            var r = active(p, f);
            if (r != null && r.goal() == FactionRequest.Goal.DEFEAT_MOBS && !ready(p, r)) return true;
        }
        return false;
    }

    public static boolean ready(ServerPlayer p, FactionRequest r) {
        if (r.goal() == FactionRequest.Goal.DELIVER) return count(p, item(r)) >= r.count();
        return progressOf(p, r.faction()) >= r.count();
    }

    private static Item item(FactionRequest r) {
        var id = ResourceLocation.tryParse(r.item());
        return id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
    }

    private static int count(ServerPlayer p, Item item) {
        if (item == Items.AIR) return 0;
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.is(item)) n += s.getCount();
        return n;
    }

    private static void take(ServerPlayer p, Item item, int n) {
        for (ItemStack s : p.getInventory().items) {
            if (n <= 0) return;
            if (!s.is(item)) continue;
            int k = Math.min(n, s.getCount());
            s.shrink(k);
            n -= k;
        }
    }

    static void give(ServerPlayer p, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    /** Talking business with a faction's trader: turn in, take on, or check a request. */
    public static void talk(ServerPlayer p, Faction f) {
        // E3.6: now and then, a word about the player's double.
        if (p.getRandom().nextInt(2) == 0) {
            String rumour = com.arcaneguilds.world.edolas.counterpart.CounterpartQuest.rumour(p, p.blockPosition());
            if (rumour != null) p.sendSystemMessage(Component.literal(npcTitle(f) + ": ").withColor(f.colour)
                    .append(Component.literal("\"" + rumour + "\"").withStyle(ChatFormatting.WHITE)));
        }
        var r = active(p, f);
        if (r == null) {
            r = FactionRequest.next(requests, f, PlayerStore.INSTANCE.extra(p).getCompound(LAST).getString(f.id()));
            if (r == null) {
                p.sendSystemMessage(Component.literal("\"Nothing for you today.\"").withStyle(ChatFormatting.GRAY));
                return;
            }
            setActive(p, f, r, 0);
            p.sendSystemMessage(Component.literal(npcTitle(f) + ": ").withColor(f.colour)
                    .append(Component.literal("\"" + r.text() + "\"").withStyle(ChatFormatting.WHITE)));
            p.sendSystemMessage(Component.literal("Reward: " + r.rep() + " " + f.title + " reputation"
                    + (r.shards() > 0 ? ", " + r.shards() + " Lacrima Shards" : "") + ".").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (ready(p, r)) {
            turnIn(p, r);
            return;
        }
        p.sendSystemMessage(Component.literal(npcTitle(f) + ": ").withColor(f.colour)
                .append(Component.literal("\"Still waiting on you: " + r.progressLabel(progressOf(p, f)) + ".\"").withStyle(ChatFormatting.WHITE)));
    }

    static void turnIn(ServerPlayer p, FactionRequest r) {
        if (r.goal() == FactionRequest.Goal.DELIVER) take(p, item(r), r.count());
        setActive(p, r.faction(), null, 0);
        var extra = PlayerStore.INSTANCE.extra(p);
        var last = extra.getCompound(LAST);
        last.putString(r.faction().id(), r.id());
        extra.put(LAST, last);
        if (r.shards() > 0) give(p, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), r.shards()));
        p.sendSystemMessage(Component.literal("Request complete" + (r.shards() > 0 ? ": " + r.shards() + " Lacrima Shards." : ".")).withColor(r.faction().colour));
        p.playNotifySound(SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.7F, 1F);
        change(p, r.faction(), r.rep(), "request done");
    }

    // ---- contraband and deliveries ----

    public static boolean contraband(ItemStack s) {
        return !s.isEmpty() && (s.is(CONTRABAND) || LacrimaEngineItem.overclocked(s));
    }

    /** Handing the held contraband to the Quartermaster. True if anything was taken. */
    public static boolean turnInContraband(ServerPlayer p, ItemStack held) {
        if (!contraband(held)) return false;
        int n = held.getCount();
        held.shrink(n);
        give(p, new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), n * CONTRABAND_BOUNTY));
        p.sendSystemMessage(Component.literal("The Quartermaster logs " + n + " confiscated item" + (n == 1 ? "" : "s")
                + " and pays the bounty.").withColor(Faction.ROYAL_ARMY.colour));
        change(p, Faction.FAIRY_TAIL, n * CONTRABAND_FAIRY_TAIL, "");
        change(p, Faction.ROYAL_ARMY, n * CONTRABAND_ROYAL, "contraband turned in");
        return true;
    }

    /** Giving the held Lacrima Shards to the Exceed Envoy. True if anything was taken. */
    public static boolean deliverShards(ServerPlayer p, ItemStack held) {
        if (!held.is(EdolasRegistry.LACRIMA_SHARD.get())) return false;
        int n = held.getCount();
        held.shrink(n);
        change(p, Faction.EXCEEDS, n * SHARD_DELIVERY, n + " shards delivered");
        return true;
    }

    // ---- traders ----

    public static String npcTitle(Faction f) {
        return switch (f) {
            case ROYAL_ARMY -> "Royal Quartermaster";
            case FAIRY_TAIL -> "Guild Barkeep";
            case EXCEEDS -> "Exstallian Envoy";
        };
    }

    public static @Nullable Faction npcFaction(Entity e) {
        for (String t : e.getTags()) if (t.startsWith(NPC_TAG)) return Faction.byId(t.substring(NPC_TAG.length()));
        return null;
    }

    public static @Nullable WanderingTrader spawnNpc(ServerLevel level, Vec3 at, float yaw, Faction f) {
        var t = create(level, at, yaw, f);
        if (t != null) level.addFreshEntity(t);
        return t;
    }

    private static @Nullable WanderingTrader create(ServerLevel level, Vec3 at, float yaw, Faction f) {
        var t = EntityType.WANDERING_TRADER.create(level);
        if (t == null) return null;
        t.moveTo(at.x, at.y, at.z, yaw, 0);
        t.setYHeadRot(yaw);
        t.setCustomName(Component.literal(npcTitle(f)).withColor(f.colour));
        t.setCustomNameVisible(true);
        t.setInvulnerable(true);
        t.setNoAi(true);
        t.setPersistenceRequired();
        t.setDespawnDelay(0);
        t.addTag(NPC_TAG + f.id());
        t.getOffers().clear();
        return t;
    }

    private static MerchantOffer offer(int shards, ItemStack result) {
        return new MerchantOffer(new ItemCost(EdolasRegistry.LACRIMA_SHARD.get(), shards), result, 64, 0, 0);
    }

    /** What a faction's trader sells to someone of this standing, before any discount. */
    public static List<MerchantOffer> stock(Faction f, Standing s, int discount) {
        List<MerchantOffer> out = new ArrayList<>();
        if (!s.atLeast(Standing.UNFRIENDLY)) return out;
        switch (f) {
            case ROYAL_ARMY -> {
                out.add(offer(Reputation.discounted(1, discount), new ItemStack(Items.BREAD, 6)));
                out.add(offer(Reputation.discounted(8, discount), new ItemStack(VehicleRegistry.blueprint(EngineTier.SPARK).get())));
                if (s.atLeast(Standing.FRIENDLY)) {
                    out.add(offer(Reputation.discounted(3, discount), new ItemStack(Items.SHIELD)));
                    out.add(offer(Reputation.discounted(24, discount), new ItemStack(VehicleRegistry.blueprint(EngineTier.FLAME).get())));
                }
                if (s.atLeast(Standing.HONOURED)) {
                    out.add(offer(Reputation.discounted(10, discount), new ItemStack(Items.IRON_CHESTPLATE)));
                    out.add(offer(Reputation.discounted(48, discount), new ItemStack(VehicleRegistry.blueprint(EngineTier.SKY).get())));
                }
            }
            case EXCEEDS -> {
                out.add(offer(Reputation.discounted(1, discount), new ItemStack(Items.COOKED_COD, 4)));
                out.add(offer(Reputation.discounted(2, discount), PotionContents.createItemStack(Items.POTION, Potions.SLOW_FALLING)));
                if (s.atLeast(Standing.FRIENDLY))
                    out.add(offer(Reputation.discounted(10, discount), new ItemStack(VehicleRegistry.frameItem(VehicleFrame.RIVER_SKIFF).get())));
                if (s.atLeast(Standing.HONOURED))
                    out.add(offer(Reputation.discounted(20, discount), new ItemStack(VehicleRegistry.frameItem(VehicleFrame.SKY_SKIFF).get())));
            }
            case FAIRY_TAIL -> {
                // The guild trades through the black market; the barkeep only hands out work.
            }
        }
        return out;
    }

    /**
     * Right-clicking a faction trader or the black market dealer. Passes through to trading where the player may
     * trade, after setting that player's prices; otherwise handles the talk and stops the trade screen.
     */
    public static EventResult interact(ServerPlayer p, Entity e, InteractionHand hand) {
        boolean dealer = e.getTags().contains(BlackMarket.DEALER);
        Faction f = dealer ? Faction.FAIRY_TAIL : npcFaction(e);
        if (f == null || !(e instanceof WanderingTrader t)) return EventResult.pass();
        if (hand != InteractionHand.MAIN_HAND) return EventResult.interruptFalse();
        Standing s = standing(p, f);
        boolean unproven = dealer && !com.arcaneguilds.world.edolas.parkour.Parkour.finished(p);
        if (unproven || s == Standing.HOSTILE) {
            p.sendSystemMessage(Component.literal((dealer ? "Black Market Dealer" : npcTitle(f)) + ": ").withColor(f.colour)
                    .append((unproven ? Component.translatable(UNPROVEN) : Component.literal(REFUSED)).withStyle(ChatFormatting.WHITE)));
            if (unproven) p.displayClientMessage(Component.translatable(UNPROVEN_SHORT).withStyle(ChatFormatting.GOLD), true);
            p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.7F, 1F);
            return EventResult.interruptFalse();
        }
        if (com.arcaneguilds.world.edolas.Edolas.contains(p)) com.arcaneguilds.world.edolas.journey.Journey.talked(p, e, dealer);  // E3.8
        if (dealer) {
            // E3.2: sneak-use to pay a fine or buy back confiscated goods.
            if (p.isShiftKeyDown() && com.arcaneguilds.world.edolas.wanted.Wanted.dealer(p, p.getMainHandItem()))
                return EventResult.interruptFalse();
            if (!t.isTrading()) BlackMarket.stock(t, Reputation.blackMarketDiscount(s));
            return EventResult.pass();
        }
        ItemStack held = p.getMainHandItem();
        if (p.isShiftKeyDown()) {
            if (f == Faction.ROYAL_ARMY && turnInContraband(p, held)) return EventResult.interruptFalse();
            if (f == Faction.EXCEEDS && deliverShards(p, held)) return EventResult.interruptFalse();
            talk(p, f);
            return EventResult.interruptFalse();
        }
        var r = active(p, f);
        if (r != null && ready(p, r)) {
            turnIn(p, r);
            return EventResult.interruptFalse();
        }
        var offers = stock(f, s, Reputation.vendorDiscount(s));
        if (offers.isEmpty()) {
            talk(p, f);
            return EventResult.interruptFalse();
        }
        if (!t.isTrading()) {
            t.getOffers().clear();
            t.getOffers().addAll(offers);
        }
        p.displayClientMessage(Component.literal("Sneak and use to talk about work"
                + (f == Faction.ROYAL_ARMY ? " or hand over contraband." : f == Faction.EXCEEDS ? " or give Lacrima Shards." : "."))
                .withStyle(ChatFormatting.GRAY), true);
        return EventResult.pass();
    }

    // ---- the barkeep and the moving hall ----

    /** True if this spot is inside the guild hall where it stands now. */
    public static boolean inHall(MinecraftServer server, ServerLevel level, Vec3 at) {
        var site = com.arcaneguilds.world.edolas.hall.GuildHall.currentSite(server);
        return site != null && level == com.arcaneguilds.world.edolas.hall.GuildHall.level(server)
                && com.arcaneguilds.world.edolas.hall.GuildHall.box(server, site).contains(at);
    }

    /**
     * Places the guild hall's barkeep (replacing any earlier one) at a spot inside the standing hall. The hall
     * remembers it, so it can follow the hall even when its chunk isn't loaded.
     */
    public static @Nullable WanderingTrader spawnHallBarkeep(MinecraftServer server, ServerLevel level, Vec3 at, float yaw) {
        var site = com.arcaneguilds.world.edolas.hall.GuildHall.currentSite(server);
        if (site == null) return null;
        var t = create(level, at, yaw, Faction.FAIRY_TAIL);
        if (t == null) return null;
        t.addTag(HALL_NPC);
        var w = FactionWorld.get(server);
        var old = w.barkeep == null ? null : level.getEntity(w.barkeep);
        w.barkeep = t.getUUID();  // recorded first, so the new one isn't turned away as stale
        w.barkeepOffset = at.subtract(Vec3.atLowerCornerOf(com.arcaneguilds.world.edolas.hall.GuildHall.origin(server, site)));
        w.barkeepYaw = yaw;
        w.setDirty();
        if (old != null) old.discard();
        level.addFreshEntity(t);
        return t;
    }

    /**
     * After the hall moved: if its barkeep wasn't loaded to be carried, a fresh one takes the same spot at the new
     * site, and the one left behind is turned away when its chunk loads ({@link #keepOut}).
     */
    public static void hallMoved(MinecraftServer server, ServerLevel level, BlockPos toOrigin, List<Entity> carried) {
        var w = FactionWorld.get(server);
        if (w.barkeep == null || w.barkeepOffset == null) return;
        for (Entity e : carried) if (e.getUUID().equals(w.barkeep)) return;
        spawnHallBarkeep(server, level, Vec3.atLowerCornerOf(toOrigin).add(w.barkeepOffset), w.barkeepYaw);
    }

    /** True for an old barkeep left behind at a site the hall moved away from: it shouldn't come back. */
    public static boolean keepOut(Entity e) {
        if (!e.getTags().contains(HALL_NPC) || e.level().isClientSide || e.getServer() == null) return false;
        var w = FactionWorld.get(e.getServer());
        return w.barkeep != null && !w.barkeep.equals(e.getUUID());
    }

    // ---- the Exceed wing buff ----

    /** Exceeds Honoured or better glide while sneaking in mid-air in Edolas (not on the parkour course). */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 5 != 0) return;
        var edolas = server.getLevel(Edolas.LEVEL);
        if (edolas == null) return;
        for (ServerPlayer p : edolas.players()) glide(p);
        // Every 5 s: a barkeep left behind by the moving hall that loaded back in goes (the load event catches most).
        if (server.getTickCount() % 100 == 0) {
            var hall = com.arcaneguilds.world.edolas.hall.GuildHall.level(server);
            if (hall != null) for (var t : hall.getEntities(EntityType.WANDERING_TRADER, Factions::keepOut)) t.discard();
        }
    }

    /** Gives one player the glide if they qualify right now. True if they got it. */
    public static boolean glide(ServerPlayer p) {
        if (p.level().dimension() != Edolas.LEVEL || !p.isShiftKeyDown() || p.onGround() || p.isPassenger()
                || p.getAbilities().flying || p.isFallFlying() || p.isInWater() || p.getDeltaMovement().y > -0.1) return false;
        if (com.arcaneguilds.world.edolas.parkour.Parkour.running(p)) return false;
        if (!standing(p, Faction.EXCEEDS).atLeast(Standing.HONOURED)) return false;
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, true, false, true));
        p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, p.getX(), p.getY() + 1.2, p.getZ(), 2, 0.4, 0.1, 0.4, 0.01);
        return true;
    }

    // ---- commands ----

    /** {@code /reputation edolas}. */
    public static void show(CommandSourceStack to, ServerPlayer p) {
        var rep = rep(p);
        to.sendSuccess(() -> Component.literal("Edolas standing of " + p.getGameProfile().getName() + ":").withStyle(ChatFormatting.GOLD), false);
        for (Faction f : Faction.values()) {
            int v = rep.get(f);
            Standing s = Standing.of(v);
            MutableComponent line = Component.literal(" " + f.title + ": ").withColor(f.colour)
                    .append(Component.literal(s.title).withColor(s.colour))
                    .append(Component.literal(" (" + v + (s.nextFloor() > 0 ? "/" + s.nextFloor() : "") + ")").withStyle(ChatFormatting.GRAY));
            if (rep.ceiling(f) < Reputation.MAX)
                line.append(Component.literal(" · capped by " + f.rival().title).withStyle(ChatFormatting.DARK_GRAY));
            var r = active(p, f);
            if (r != null) line.append(Component.literal(" · request: " + r.progressLabel(progressOf(p, f))).withStyle(ChatFormatting.GRAY));
            to.sendSuccess(() -> line, false);
        }
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        var factionArg = Commands.argument("faction", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(Faction.values()).map(Faction::id), b));
        return Commands.literal("faction")
                .then(Commands.literal("npc").then(Commands.argument("faction", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(Faction.values()).map(Faction::id), b))
                        .executes(c -> {
                            var f = faction(c.getSource(), StringArgumentType.getString(c, "faction"));
                            if (f == null) return 0;
                            var p = c.getSource().getPlayerOrException();
                            boolean inHall = f == Faction.FAIRY_TAIL && inHall(p.server, p.serverLevel(), p.position());
                            if (inHall) spawnHallBarkeep(p.server, p.serverLevel(), p.position(), p.getYRot() + 180);
                            else spawnNpc(p.serverLevel(), p.position(), p.getYRot() + 180, f);
                            c.getSource().sendSuccess(() -> Component.literal("The " + npcTitle(f) + " sets up here."
                                    + (inHall ? " It's the hall's barkeep now (replacing any earlier one) and moves with the hall."
                                    : f == Faction.FAIRY_TAIL ? " Stand inside the standing guild hall to place its barkeep, so it moves with the hall." : "")), true);
                            return 1;
                        })))
                .then(Commands.literal("city")
                        .then(Commands.argument("from", BlockPosArgument.blockPos()).then(Commands.argument("to", BlockPosArgument.blockPos())
                                .executes(c -> {
                                    var w = FactionWorld.get(c.getSource().getServer());
                                    w.setCity(BlockPosArgument.getBlockPos(c, "from"), BlockPosArgument.getBlockPos(c, "to"));
                                    c.getSource().sendSuccess(() -> Component.literal("Royal City set: " + w.cityMin.toShortString()
                                            + " to " + w.cityMax.toShortString() + ". The Royal Plains biome counts as Royal land too."), true);
                                    return 1;
                                })))
                        .then(Commands.literal("clear").executes(c -> {
                            var w = FactionWorld.get(c.getSource().getServer());
                            w.cityMin = w.cityMax = null;
                            w.setDirty();
                            c.getSource().sendSuccess(() -> Component.literal("Royal City box cleared."), true);
                            return 1;
                        })))
                .then(Commands.literal("extalia")
                        .then(Commands.argument("radius", IntegerArgumentType.integer(8, 1024)).executes(c -> {
                            var p = c.getSource().getPlayerOrException();
                            var w = FactionWorld.get(c.getSource().getServer());
                            w.extalia = p.blockPosition();
                            w.extaliaFloor = Integer.MIN_VALUE;
                            w.extaliaRadius = IntegerArgumentType.getInteger(c, "radius");
                            w.setDirty();
                            c.getSource().sendSuccess(() -> Component.literal("Extalia set at " + w.extalia.toShortString()
                                    + ", radius " + w.extaliaRadius + ". Mining Lacrima Ore inside it angers the Exstallians."), true);
                            return 1;
                        }))
                        .then(Commands.literal("clear").executes(c -> {
                            var w = FactionWorld.get(c.getSource().getServer());
                            w.extalia = null;
                            w.setDirty();
                            c.getSource().sendSuccess(() -> Component.literal("Extalia cleared."), true);
                            return 1;
                        })))
                .then(Commands.literal("set").then(Commands.argument("player", EntityArgument.player()).then(factionArg
                        .then(Commands.argument("value", IntegerArgumentType.integer(Reputation.MIN, Reputation.MAX)).executes(c -> {
                            var p = EntityArgument.getPlayer(c, "player");
                            var f = faction(c.getSource(), StringArgumentType.getString(c, "faction"));
                            if (f == null) return 0;
                            var ch = set(p, f, IntegerArgumentType.getInteger(c, "value"));
                            c.getSource().sendSuccess(() -> Component.literal(p.getGameProfile().getName() + " is now "
                                    + ch.to().title + " (" + ch.after() + ") with the " + f.title + "."), true);
                            return 1;
                        })))))
                .then(Commands.literal("show").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    show(c.getSource(), EntityArgument.getPlayer(c, "player"));
                    return 1;
                })))
                .then(Commands.literal("reload").executes(c -> {
                    loadRequests(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Faction requests: " + requests.size() + " loaded."), true);
                    return 1;
                }));
    }

    private static @Nullable Faction faction(CommandSourceStack src, String id) {
        var f = Faction.byId(id);
        if (f == null) src.sendFailure(Component.literal("No faction '" + id + "'. Try royal_army, fairy_tail or exceeds."));
        return f;
    }
}
