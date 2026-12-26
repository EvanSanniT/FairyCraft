package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.land.Jewels;
import com.google.gson.Gson;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Somebody met beside a road ({@link Waysides}): a farmer who shares the harvest, an innkeeper with a meal and a bed, a
 * peddler, a pilgrim, a traveller with a story, or one whose cart was robbed. They stay where they are, are saved with
 * the world, and nothing hurts them. What they give, they give each player once a day.
 */
public class Wayfarer extends Townsperson {
    private record Talk(Map<String, String> titles, Map<String, List<String>> lines) {}

    private static final Talk TALK = read();
    /** How long robbers can be fought, in ticks, and how far a player may run from them. */
    private static final int FIGHT = 20 * 240, FAR = 90;
    /** What the robbed pay, in Jewels. */
    static final int LEAST = 4000, MOST = 7000;

    private String role = "traveller";
    private BlockPos home = BlockPos.ZERO;

    /** The robbers somebody is after for a traveller. */
    private record Errand(ServerPlayer player, Wayfarer who, List<Monster> robbers, long until) {}

    private static final List<Errand> ERRANDS = new ArrayList<>();

    public Wayfarer(EntityType<? extends Wayfarer> type, Level level) {
        super(type, level);
    }

    private static Talk read() {
        try (var in = Wayfarer.class.getResourceAsStream("/data/arcaneguilds/town_life/waysides.json")) {
            return new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Talk.class);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** Gives them something to do and somewhere to stay. */
    void settle(String role, String look, BlockPos home) {
        this.role = role;
        this.home = home.immutable();
        setLook(look);
    }

    public String role() {
        return role;
    }

    @Override
    @Nullable BlockPos nextStop(boolean flee) {
        if (home.equals(BlockPos.ZERO)) home = blockPosition();
        int reach = role.equals("peddler") || role.equals("innkeeper") ? 1 : 5;
        if (!home.closerThan(blockPosition(), reach + 1.5)) return home;
        if (reach == 1) return null;
        var to = LandRandomPos.getPos(this, reach, 2);
        return to == null || !home.closerThan(BlockPos.containing(to), reach + 1) ? null : BlockPos.containing(to);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("role", role);
        tag.putString("look", look());
        tag.put("home", NbtUtils.writeBlockPos(home));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("role")) role = tag.getString("role");
        if (tag.contains("look")) setLook(tag.getString("look"));
        NbtUtils.readBlockPos(tag, "home").ifPresent(p -> home = p);
    }

    // ---- what they do for you ----

    @Override
    void answer(ServerPlayer p) {
        switch (role) {
            case "farmer" -> {
                if (!first(p)) tell(p, line("farmer"));
                else {
                    var gift = List.of(new ItemStack(Items.BREAD, 4), new ItemStack(Items.APPLE, 5), new ItemStack(Items.BAKED_POTATO, 5), new ItemStack(Items.PUMPKIN_PIE, 3), new ItemStack(Items.GOLDEN_CARROT, 3)).get(random.nextInt(5));
                    tell(p, line("farmer_gift"));
                    give(p, gift);
                }
            }
            case "innkeeper" -> {
                if (!first(p)) tell(p, line("innkeeper"));
                else {
                    tell(p, line("innkeeper_gift"));
                    Waysides.rest(p);
                    level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, .5f, 1);
                    ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.6, p.getZ(), 6, .4, .4, .4, 0);
                }
            }
            case "peddler" -> {
                say(line("peddler"), 80);
                new Stall(this, p).openTradingScreen(p, Component.literal(TALK.titles.get("peddler")), 1);
            }
            case "stranded" -> robbed(p);
            default -> tell(p, line(role));
        }
    }

    private boolean first(ServerPlayer p) {
        return Waysides.today(p, home);
    }

    private String line(String kind) {
        var from = TALK.lines.getOrDefault(kind, TALK.lines.get("traveller"));
        return from.get(random.nextInt(from.size()));
    }

    private void tell(ServerPlayer p, String line) {
        say(line, 100);
        p.sendSystemMessage(Component.literal(TALK.titles.getOrDefault(role, "Traveller") + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal(line).withStyle(ChatFormatting.WHITE)));
    }

    private static void give(ServerPlayer p, ItemStack gift) {
        var line = Component.literal("You get " + gift.getCount() + " ").append(gift.getHoverName()).append(".").withStyle(ChatFormatting.YELLOW);
        if (!p.getInventory().add(gift)) p.drop(gift, false);
        p.sendSystemMessage(line);
    }

    /** One whose cart was robbed: the robbers are still about, and there is a reward. */
    private void robbed(ServerPlayer p) {
        if (ERRANDS.stream().anyMatch(e -> e.who == this)) {
            tell(p, line("stranded_fight"));
            return;
        }
        if (level().getDifficulty() == Difficulty.PEACEFUL || ERRANDS.stream().anyMatch(e -> e.player == p) || !first(p)) {
            tell(p, line("stranded_after"));
            return;
        }
        tell(p, line("stranded"));
        var level = (ServerLevel) level();
        var robbers = new ArrayList<Monster>();
        boolean beasts = random.nextInt(3) == 0;
        for (int i = 0; i < 4; i++) {
            double turn = Math.PI * 2 * i / 4 + random.nextDouble(), far = 13 + random.nextInt(4);
            var spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockPosition().offset((int) (Math.cos(turn) * far), 0, (int) (Math.sin(turn) * far)));
            if (Math.abs(spot.getY() - getBlockY()) > 7) spot = blockPosition().offset(2, 0, 2);
            Monster m = beasts ? WildMobs.beast(WildBeast.Kind.GOBLIN).create(level) : i == 3 ? WildMobs.DARK_MAGE.get().create(level) : WildMobs.BANDIT.get().create(level);
            if (m == null) continue;
            m.moveTo(spot.getX() + .5, spot.getY(), spot.getZ() + .5, 0, 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            m.setPersistenceRequired();
            m.setTarget(p);
            if (level.addFreshEntity(m)) robbers.add(m);
        }
        ERRANDS.add(new Errand(p, this, robbers, level.getGameTime() + FIGHT));
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0 || ERRANDS.isEmpty()) return;
        long now = server.overworld().getGameTime();
        for (var e : List.copyOf(ERRANDS)) {
            var p = e.player;
            boolean gone = p.isRemoved() || !p.isAlive() || p.level() != e.who.level() || p.distanceTo(e.who) > FAR || now > e.until || e.who.isRemoved();
            if (!gone && e.robbers.stream().anyMatch(m -> m.isAlive())) continue;
            ERRANDS.remove(e);
            e.robbers.forEach(Entity::discard);
            if (gone) continue;
            int jewel = LEAST + 100 * p.getRandom().nextInt((MOST - LEAST) / 100 + 1);
            e.who.tell(p, e.who.line("stranded_thanks"));
            Jewels.pay(p, jewel, "FairyCraft: a traveller's thanks");
            p.sendSystemMessage(Component.literal("You get " + Jewels.amount(jewel) + ".").withStyle(ChatFormatting.YELLOW));
            give(p, p.getRandom().nextInt(5) == 0 ? TreasureMap.stack() : new ItemStack(shard(), 3 + p.getRandom().nextInt(4)));
        }
    }

    static void forget() {
        ERRANDS.clear();
    }

    private static Item shard() {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(com.arcaneguilds.core.ArcaneGuilds.id("lacrima_shard"));
    }

    /** A peddler's goods for one customer: Lacrima Shards for things from far away, a few of each a visit. */
    private static final class Stall implements Merchant {
        private final Wayfarer keeper;
        private @Nullable Player customer;
        private MerchantOffers offers = new MerchantOffers();

        Stall(Wayfarer keeper, ServerPlayer p) {
            this.keeper = keeper;
            customer = p;
            sell(12, TreasureMap.stack(), 1);
            sell(3, new ItemStack(Items.GOLDEN_CARROT, 4), 4);
            sell(6, new ItemStack(Items.GOLDEN_APPLE), 2);
            sell(4, new ItemStack(Items.EXPERIENCE_BOTTLE, 3), 4);
            sell(5, new ItemStack(Items.SADDLE), 1);
            sell(2, new ItemStack(Items.LANTERN, 4), 4);
            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 4), new ItemStack(shard(), 1), 8, 0, 0));
        }

        private void sell(int shards, ItemStack what, int times) {
            offers.add(new MerchantOffer(new ItemCost(shard(), shards), what, times, 0, 0));
        }

        @Override
        public void setTradingPlayer(@Nullable Player p) {
            customer = p;
        }

        @Override
        public @Nullable Player getTradingPlayer() {
            return customer != null && customer.distanceTo(keeper) < 9 ? customer : null;
        }

        @Override
        public MerchantOffers getOffers() {
            return offers;
        }

        @Override
        public void overrideOffers(MerchantOffers offers) {
            this.offers = offers;
        }

        @Override
        public void notifyTrade(MerchantOffer offer) {
            offer.increaseUses();
        }

        @Override
        public void notifyTradeUpdated(ItemStack stack) {}

        @Override
        public int getVillagerXp() {
            return 0;
        }

        @Override
        public void overrideXp(int xp) {}

        @Override
        public boolean showProgressBar() {
            return false;
        }

        @Override
        public SoundEvent getNotifyTradeSound() {
            return SoundEvents.VILLAGER_YES;
        }

        @Override
        public boolean isClientSide() {
            return false;
        }
    }
}
