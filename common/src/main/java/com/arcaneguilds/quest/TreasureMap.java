package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * An old treasure map. Using it marks a spot some hundreds of blocks away; held in the hand it tells the way, a golden light
 * stands over the spot, and what was buried comes up by itself for whoever walks there with it, sometimes with whoever buried it. Nothing is dug and no
 * block changes, so it works in Fiore too. Never in the city: a spot is always well outside it.
 */
public final class TreasureMap extends Item {
    /** How far the treasure lies from where the map is first read, and how near one must stand to dig. */
    static final int NEAR = 220, FAR = 520, REACH = 5;
    /** No treasure this close to the world spawn. */
    static final int CITY = 520;
    private static final String X = "treasure_x", Z = "treasure_z";
    private static final String[] WAYS = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};

    public TreasureMap(Properties properties) {
        super(properties);
    }

    public static @Nullable BlockPos spot(ItemStack map) {
        var data = map.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (!data.contains(X)) return null;
        var t = data.copyTag();
        return new BlockPos(t.getInt(X), 0, t.getInt(Z));
    }

    public static void mark(ItemStack map, BlockPos at) {
        var t = new CompoundTag();
        t.putInt(X, at.getX());
        t.putInt(Z, at.getZ());
        map.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    /** Which way something lies, in words. */
    static String way(double dx, double dz) {
        return WAYS[Math.floorMod(Math.round((float) (Math.toDegrees(Math.atan2(-dx, dz)) / 45)), 8)];
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var map = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer p)) return InteractionResultHolder.success(map);
        if (level.dimension() != Level.OVERWORLD) {
            p.displayClientMessage(Component.literal("This map shows the Overworld.").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(map);
        }
        var spot = spot(map);
        if (spot == null) {
            spot = pick(p.serverLevel(), p.blockPosition());
            if (spot == null) {
                p.displayClientMessage(Component.literal("You can't make out the map here. Try again further inland.").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(map);
            }
            var one = map.getCount() > 1 ? map.split(1) : map;               // a stack of maps leads to many places
            mark(one, spot);
            if (one != map && !p.getInventory().add(one)) p.drop(one, false);
            level.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, .8f);
            p.sendSystemMessage(Component.literal("The map shows a spot " + (int) Math.sqrt(p.blockPosition().atY(0).distSqr(spot)) + " blocks to the "
                    + way(spot.getX() - p.getX(), spot.getZ() - p.getZ()) + ". Hold it to find the way. No digging: walk into the golden light and it comes up by itself.").withStyle(ChatFormatting.GOLD));
            return InteractionResultHolder.consume(map);
        }
        if (Math.hypot(spot.getX() + .5 - p.getX(), spot.getZ() + .5 - p.getZ()) > REACH) {
            tell(p, spot);
            return InteractionResultHolder.fail(map);
        }
        dig(p, p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot));
        map.shrink(1);                                                       // last: until then its slot is taken, so nothing dug up lands there and is overwritten
        return InteractionResultHolder.consume(map);
    }

    @Override
    public void inventoryTick(ItemStack map, Level level, Entity holder, int slot, boolean selected) {
        if (!(holder instanceof ServerPlayer p) || p.tickCount % 20 != 0 || level.dimension() != Level.OVERWORLD) return;
        var spot = spot(map);
        if (spot == null) return;
        if (!p.isSpectator() && p.isAlive() && p.onGround() && Math.hypot(spot.getX() + .5 - p.getX(), spot.getZ() + .5 - p.getZ()) <= REACH) {       // nobody can dig in Fiore, so nobody has to
            dig(p, p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot));
            map.shrink(1);
            return;
        }
        if (!selected && p.getOffhandItem() != map) return;
        tell(p, spot);
        double far = Math.hypot(spot.getX() - p.getX(), spot.getZ() - p.getZ());
        if (far > 90 || !level.hasChunkAt(spot)) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot.getX(), spot.getZ());
        for (int i = 0; i < 14; i++) p.serverLevel().sendParticles(p, ParticleTypes.END_ROD, true, spot.getX() + .5, y + .3 + i * .9, spot.getZ() + .5, 1, .06, .2, .06, 0);
    }

    private static void tell(ServerPlayer p, BlockPos spot) {
        int far = (int) Math.hypot(spot.getX() + .5 - p.getX(), spot.getZ() + .5 - p.getZ());
        p.displayClientMessage(Component.literal(far <= REACH ? "The treasure is here!" : "Treasure: " + far + " blocks to the "
                + way(spot.getX() - p.getX(), spot.getZ() - p.getZ())).withStyle(ChatFormatting.GOLD), true);
    }

    /** Dry land some way off, outside the city, going by what the world generator and the mainland's drawing say. */
    static @Nullable BlockPos pick(ServerLevel level, BlockPos from) {
        return pick(level, from, NEAR, FAR);
    }

    static @Nullable BlockPos pick(ServerLevel level, BlockPos from, int near, int most) {
        var r = level.getRandom();
        var chunks = level.getChunkSource();
        for (int i = 0; i < 24; i++) {
            double turn = r.nextDouble() * Math.PI * 2, far = Mth.lerp(r.nextDouble(), near, most);
            var at = new BlockPos((int) (from.getX() + Math.cos(turn) * far), 0, (int) (from.getZ() + Math.sin(turn) * far));
            if (at.distSqr(level.getSharedSpawnPos().atY(0)) < CITY * CITY || !level.getWorldBorder().isWithinBounds(at)) continue;
            int sea = level.getSeaLevel(), drawn = Mainland.height(level.getServer(), at.getX(), at.getZ());
            if (drawn > sea + 1) return at;
            if (Math.hypot(at.getX(), at.getZ()) < 1300 && QuestWorld.hub()) continue;                       // the hub's own sea
            if (chunks.getGenerator().getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, chunks.randomState()) > sea) return at;
        }
        return null;
    }

    /** Brings the treasure up, and one time in three whoever watches over it. */
    static void dig(ServerPlayer p, BlockPos at) {
        var level = p.serverLevel();
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.getX() + .5, at.getY() + .6, at.getZ() + .5, 60, .4, .5, .4, .35);
        level.playSound(null, at, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1, .7f);
        level.playSound(null, at, SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 1, .9f);
        FindChests.give(p, at, FindChests.TREASURE, 3500 + 100 * level.getRandom().nextInt(36));
        com.arcaneguilds.crate.Crates.reward(p, com.arcaneguilds.crate.CrateKind.RARE, 1);
        com.arcaneguilds.pet.MysteryEggs.search(p, com.arcaneguilds.pet.EggRules.FROM_TREASURE);
        com.arcaneguilds.relic.Relics.search(p, com.arcaneguilds.relic.Relic.BELL, 1);
        com.arcaneguilds.curse.Curses.search(p, com.arcaneguilds.curse.Curses.TREASURE);
        MapPiece.search(p, MapPiece.Part.TREASURE, 1);
        if (level.getRandom().nextInt(3) > 0 || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        p.sendSystemMessage(Component.literal("Someone was watching this spot!").withStyle(ChatFormatting.RED));
        for (int i = 0; i < 3; i++) {
            double turn = Math.PI * 2 * i / 3 + 1;
            var spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.offset((int) (Math.cos(turn) * 7), 0, (int) (Math.sin(turn) * 7)));
            Monster m = i == 2 ? WildMobs.DARK_MAGE.get().create(level) : WildMobs.BANDIT.get().create(level);
            if (m == null || Math.abs(spot.getY() - at.getY()) > 6) continue;
            m.moveTo(spot.getX() + .5, spot.getY(), spot.getZ() + .5, 0, 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            m.setTarget(p);
            level.addFreshEntityWithPassengers(m);
        }
    }

    @Override
    public void appendHoverText(ItemStack map, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.arcaneguilds.treasure_map." + (spot(map) == null ? "unread" : "read")).withStyle(ChatFormatting.GRAY));
    }

    static ItemStack stack() {
        return new ItemStack(ModRegistry.TREASURE_MAP.get());
    }
}
