package com.arcaneguilds.land;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.LandRules.Box;
import com.arcaneguilds.land.LandRules.Zone;
import com.arcaneguilds.land.LandRules.ZoneType;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SignApplicator;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * Protected land in play: staff zones (safe and PvP) and guild claims. Decides who may break, place, use, hurt
 * and spawn where, and tells players when they cross into another area.
 *
 * <ul>
 *   <li><b>Safe zones</b> (spawn, towns): no player is hurt or dies, nobody fights, no block changes except in
 *       creative, no hostile mobs spawn, explosions leave blocks alone. Chests, furnaces, doors and every other
 *       block can be used.</li>
 *   <li><b>PvP zones</b> (arenas): players may always fight. Blocks are protected as in safe zones and no
 *       hostile mobs spawn.</li>
 *   <li><b>Guild land</b>: only members, and enemies in a guild war ({@link com.arcaneguilds.guild.Wars}), build, break, open containers or hurt animals there. Anyone may use doors
 *       and buttons. Explosions leave its blocks alone.</li>
 * </ul>
 */
public final class Land {
    private Land() {}

    /**
     * Other protected builds that guild land must never cover (the Sky Bank, for one): a test on an Overworld
     * chunk. Features add theirs at startup.
     */
    public static final List<BiPredicate<ServerLevel, net.minecraft.world.level.ChunkPos>> PROTECTED_CHUNKS = new ArrayList<>();

    private static final Map<UUID, String> AREA = new HashMap<>();

    static String dim(Level level) {
        return level.dimension().location().toString();
    }

    // ---- lookups ----

    public static Zone zoneAt(LevelAccessor level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl)) return null;
        var zones = LandData.get(sl.getServer()).zones();
        if (zones.isEmpty()) return null;
        return LandRules.zoneAt(zones, dim(sl), pos.getX(), pos.getY(), pos.getZ());
    }

    public static ZoneType zoneType(LevelAccessor level, BlockPos pos) {
        Zone z = zoneAt(level, pos);
        return z == null ? null : z.type();
    }

    public static ZoneType zoneType(Entity e) {
        return zoneType(e.level(), e.blockPosition());
    }

    /** The guild key (lower-case name) holding this spot, or null. Guild land is Overworld only. */
    public static String claimOwner(LevelAccessor level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl) || sl.dimension() != Level.OVERWORLD) return null;
        return LandData.get(sl.getServer()).owner(LandRules.key(pos.getX() >> 4, pos.getZ() >> 4));
    }

    public static String guildKey(GuildData.Guild g) {
        return g == null ? null : g.name.toLowerCase(java.util.Locale.ROOT);
    }

    /** True if the player belongs to the guild holding the land (never for abandoned land). */
    static boolean member(ServerPlayer p, String owner) {
        return owner.equals(guildKey(GuildData.get(p.server).of(p.getUUID())));
    }

    /** True if this player is a stranger on guild land here. Enemies in a guild war aren't: they came to raid it. */
    static boolean outsider(Player p, LevelAccessor level, BlockPos pos) {
        if (!(p instanceof ServerPlayer sp) || sp.isCreative()) return false;
        String owner = claimOwner(level, pos);
        return owner != null && !member(sp, owner) && !com.arcaneguilds.guild.Wars.raids(sp, owner);
    }

    /** Whether this player may not build here: a zone, Fiore, a landmark or another guild's land. */
    public static boolean closedTo(ServerPlayer p, BlockPos pos) {
        return closedTo(p, p.level(), pos);
    }

    public static boolean closedTo(ServerPlayer p, LevelAccessor level, BlockPos pos) {
        return lockedBlocks(level, pos) || outsider(p, level, pos);
    }

    static boolean lockedBlocks(LevelAccessor level, BlockPos pos) {
        return zoneType(level, pos) != null || com.arcaneguilds.quest.QuestWorld.protects(level, pos);
    }

    // ---- protection hooks ----

    /** BlockEvent.BREAK. */
    public static boolean blocksBreak(Level level, BlockPos pos, Player p) {
        if (p.isCreative()) return false;
        if (level instanceof ServerLevel sl && com.arcaneguilds.quest.QuestWorld.inFiore(sl, pos) && lockedBlocks(level, pos))
            p.displayClientMessage(Component.literal("Brightmarch is protected. You can build in the wild, outside its borders.").withStyle(ChatFormatting.RED), true);
        boolean stranger = outsider(p, level, pos);
        if (stranger && p instanceof ServerPlayer sp && com.arcaneguilds.guild.Wars.atWar(sp, claimOwner(level, pos)))
            p.displayClientMessage(Component.literal(Duels.inDuel(sp) ? "Finish your duel first: nobody could stop you now."
                    : "None of them is online, so their land is protected. Come back when they can defend it.").withStyle(ChatFormatting.RED), true);
        return lockedBlocks(level, pos) || stranger;
    }

    /** BlockEvent.PLACE (players, endermen and the like). */
    public static boolean blocksPlace(Level level, BlockPos pos, Entity e) {
        if (e instanceof Player p) return blocksBreak(level, pos, p);
        return e != null && (lockedBlocks(level, pos) || claimOwner(level, pos) != null);
    }

    /** Items that change the land when used on a block. */
    static boolean landChanging(Item item) {
        return item instanceof BucketItem || item instanceof SolidBucketItem || item instanceof FlintAndSteelItem
                || item instanceof FireChargeItem || item instanceof BoneMealItem || item instanceof HoeItem
                || item instanceof AxeItem || item instanceof ShovelItem || item instanceof HangingEntityItem
                || item instanceof ArmorStandItem || item instanceof SpawnEggItem || item instanceof EndCrystalItem;
    }

    /**
     * InteractionEvent.RIGHT_CLICK_BLOCK. In zones every block can be used; only land-changing items are stopped
     * (unless the click opens a container or other block with a menu). On guild land strangers can't open
     * containers either, nor change small things (signs, flower pots, repeaters, note blocks); the ender chest is always fine.
     */
    public static boolean blocksUse(Player p, InteractionHand hand, BlockPos pos) {
        if (!(p instanceof ServerPlayer sp) || sp.isCreative()) return false;
        Level level = sp.level();
        boolean zone = lockedBlocks(level, pos);
        boolean stranger = outsider(sp, level, pos);
        if (!zone && !stranger) {
            if (!spills(sp.serverLevel(), pos, sp.getItemInHand(hand).getItem())) return false;
            sp.displayClientMessage(Component.literal("Too close to Brightmarch: that would run over its border.").withStyle(ChatFormatting.RED), true);
            return true;
        }
        BlockEntity be = level.getBlockEntity(pos);
        boolean menu = be instanceof Container || be instanceof MenuProvider;
        if (stranger && menu && !(level.getBlockState(pos).getBlock() instanceof EnderChestBlock)) {
            sp.displayClientMessage(Component.literal("This belongs to " + LandData.get(sp.server).displayName(claimOwner(level, pos)) + ".")
                    .withStyle(ChatFormatting.RED), true);
            return true;
        }
        Item held = sp.getItemInHand(hand).getItem();
        if (landChanging(held) && (sp.isShiftKeyDown() || be == null)) {
            sp.displayClientMessage(Component.literal("You can't change the land here.").withStyle(ChatFormatting.RED), true);
            return true;
        }
        if ((stranger || com.arcaneguilds.quest.QuestWorld.protects(level, pos)) && altering(sp, level.getBlockState(pos), be, sp.getItemInHand(hand))) {
            sp.displayClientMessage(Component.literal("You can't change that here.").withStyle(ChatFormatting.RED), true);
            return true;
        }
        return false;
    }

    /** Water or lava poured out so close to Fiore that it would run in. */
    private static boolean spills(ServerLevel level, BlockPos pos, Item held) {
        return held instanceof BucketItem && claimOwner(level, pos) == null && com.arcaneguilds.quest.QuestWorld.inFiore(level, pos, 10);
    }

    /** Blocks that a bare click changes or empties, and tools that change the block they are used on. Doors, buttons, beds, chests and the mod's own blocks aren't among them. */
    private static boolean altering(ServerPlayer p, BlockState s, BlockEntity be, ItemStack held) {
        var b = s.getBlock();
        if (be instanceof SignBlockEntity sign) {                   // a sign that runs a command still does
            return held.getItem() instanceof SignApplicator || !sign.isWaxed() && !sign.getText(sign.isFacingFrontText(p)).hasAnyClickCommands(p);
        }
        return b instanceof FlowerPotBlock || b instanceof ChiseledBookShelfBlock || b instanceof DecoratedPotBlock || b instanceof CakeBlock || b instanceof AbstractCandleBlock
                || b instanceof CampfireBlock || b instanceof RepeaterBlock || b instanceof ComparatorBlock || b instanceof DaylightDetectorBlock || b instanceof NoteBlock
                || b instanceof JukeboxBlock || b instanceof SweetBerryBushBlock || b instanceof CaveVines || b instanceof BeehiveBlock || b instanceof ComposterBlock
                || b instanceof AbstractCauldronBlock || b instanceof RespawnAnchorBlock || b instanceof DragonEggBlock || b instanceof TntBlock
                || held.getItem() instanceof ShearsItem || held.getItem() instanceof HoneycombItem
                || held.getItem() instanceof PotionItem && s.is(BlockTags.CONVERTABLE_TO_MUD);
    }

    /**
     * Item frames, paintings and armour stands: nobody but creative players and {@code /kill} breaks, turns or strips them
     * on locked land, and no stranger does on a guild's land (chest carts and chest boats there are safe from them too).
     */
    public static boolean blocksDecor(Entity decor, Entity by) {
        if (decor instanceof net.minecraft.world.entity.vehicle.VehicleEntity)     // chests on wheels, on guild land; other boats and carts are anybody's
            return decor instanceof net.minecraft.world.entity.vehicle.ContainerEntity && by instanceof Player p && outsider(p, decor.level(), decor.blockPosition());
        if (by instanceof Player p && (p.isCreative() || outsider(p, decor.level(), decor.blockPosition()))) return !p.isCreative();
        return lockedBlocks(decor.level(), decor.blockPosition());
    }

    public static boolean blocksDecor(Entity decor, DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && blocksDecor(decor, source.getEntity());
    }

    /** Arrows and the like that would shatter a pot, light a candle or set off TNT on locked land. */
    public static boolean blocksShot(Entity shot, Entity owner, BlockPos pos) {
        return !(owner instanceof Player p && p.isCreative()) && lockedBlocks(shot.level(), pos);
    }

    /** Fire on locked land neither spreads nor burns anything. Returns true when it was dealt with: it goes out, unless it stands on something that burns for ever. */
    public static boolean tamesFire(ServerLevel level, BlockPos pos) {
        if (!lockedBlocks(level, pos) && !nearClaim(level, pos)) return false;
        if (!level.getBlockState(pos.below()).is(level.dimensionType().infiniburn())) level.removeBlock(pos, false);
        return true;
    }

    /** Guild land on this block or one beside it, where fire could spread or burn its way in. */
    static boolean nearClaim(ServerLevel level, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx += 2)
            for (int dz = -1; dz <= 1; dz += 2)
                if (claimOwner(level, pos.offset(dx, 0, dz)) != null) return true;
        return false;
    }

    /**
     * True if water or lava running from {@code from} to {@code to} would cross onto guild land that isn't the source's,
     * or into a zone from outside it: a griefer pouring lava just past the border.
     */
    public static boolean blocksFlow(LevelAccessor level, BlockPos from, BlockPos to) {
        if (!(level instanceof ServerLevel sl)) return false;
        if ((from.getX() >> 4) != (to.getX() >> 4) || (from.getZ() >> 4) != (to.getZ() >> 4)) {
            String into = claimOwner(sl, to);
            if (into != null && !into.equals(claimOwner(sl, from))) return true;
        }
        if (LandData.get(sl.getServer()).zones().isEmpty()) return false;
        return zoneAt(sl, to) != null && zoneAt(sl, from) == null;
    }

    /**
     * True if a piston at {@code piston} would move or break blocks on guild land that isn't its own, or in a zone it
     * stands outside: pushing into a guild's walls, or pulling them out with a sticky piston.
     */
    public static boolean blocksPush(net.minecraft.world.level.Level level, BlockPos piston, java.util.List<BlockPos> moved,
                                     java.util.List<BlockPos> broken, net.minecraft.core.Direction dir) {
        if (!(level instanceof ServerLevel sl)) return false;
        String own = claimOwner(sl, piston);
        boolean zoned = zoneAt(sl, piston) != null;
        for (BlockPos p : moved) if (foreign(sl, p, own, zoned) || foreign(sl, p.relative(dir), own, zoned)) return true;
        for (BlockPos p : broken) if (foreign(sl, p, own, zoned)) return true;
        return false;
    }

    private static boolean foreign(ServerLevel level, BlockPos pos, String own, boolean zoned) {
        String owner = claimOwner(level, pos);
        if (owner != null && !owner.equals(own)) return true;
        return !zoned && zoneAt(level, pos) != null;
    }

    /** Endermen, withers, ravagers and other monsters that would take or break blocks. */
    public static boolean blocksGriefing(Entity e) {
        return e != null && !(e instanceof Player) && (e instanceof Enemy || e instanceof net.minecraft.world.entity.projectile.Projectile) && lockedBlocks(e.level(), e.blockPosition());
    }

    /** InteractionEvent.RIGHT_CLICK_ITEM: buckets aimed at water or lava. */
    public static boolean blocksItem(Player p, InteractionHand hand) {
        if (!(p instanceof ServerPlayer sp) || sp.isCreative()) return false;
        Item held = sp.getItemInHand(hand).getItem();
        if (!(held instanceof BucketItem) && !(held instanceof SolidBucketItem)) return false;
        var hit = sp.pick(sp.blockInteractionRange(), 0, true);
        BlockPos at = hit instanceof net.minecraft.world.phys.BlockHitResult b ? b.getBlockPos() : sp.blockPosition();
        return lockedBlocks(sp.level(), at) || outsider(sp, sp.level(), at) || spills(sp.serverLevel(), at, held);
    }

    /** PlayerEvent.ATTACK_ENTITY: armor stands, item frames, paintings, animals and villagers in zones or on others' land. */
    public static boolean blocksAttack(Player p, Entity target) {
        if (!(p instanceof ServerPlayer sp) || sp.isCreative()) return false;
        if (target instanceof Player || target instanceof Enemy) return false;
        boolean zone = zoneType(target) != null;
        return zone || outsider(sp, target.level(), target.blockPosition());
    }

    /**
     * InteractionEvent.INTERACT_ENTITY: on guild land strangers don't open chest carts and chest boats, and leave other
     * people's animals alone (riding, leading, shearing). Their own horse or pet still listens to them.
     */
    public static boolean blocksMeddling(Player p, Entity target) {
        if (!(p instanceof ServerPlayer sp) || !outsider(sp, target.level(), target.blockPosition())) return false;
        boolean theirs = target instanceof net.minecraft.world.entity.OwnableEntity o && p.getUUID().equals(o.getOwnerUUID());
        if (theirs || !(target instanceof net.minecraft.world.entity.vehicle.ContainerEntity || target instanceof net.minecraft.world.entity.animal.Animal)) return false;
        sp.displayClientMessage(Component.literal("This belongs to " + LandData.get(sp.server).displayName(claimOwner(target.level(), target.blockPosition())) + ".")
                .withStyle(ChatFormatting.RED), true);
        return true;
    }

    /** InteractionEvent.FARMLAND_TRAMPLE. */
    public static boolean blocksTrample(Level level, BlockPos pos, Entity e) {
        if (lockedBlocks(level, pos)) return true;
        return e instanceof Player p && outsider(p, level, pos);
    }

    /**
     * Part of the server's damage check. Players in safe zones take no harm (only /kill and the void get through);
     * players only hurt each other where {@link #pvp} allows; animals and other non-hostile mobs in zones or on a
     * guild's land are safe from strangers.
     */
    public static boolean blocksDamage(LivingEntity target, DamageSource source) {
        if (!(target.level() instanceof ServerLevel)) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Entity src = source.getEntity();
        if (target instanceof ServerPlayer victim) {
            if (src instanceof ServerPlayer a && a != victim) {
                if (truce(a, victim)) a.displayClientMessage(Component.literal("Everybody fights the same foes here. There is a truce until it is over.").withStyle(ChatFormatting.GRAY), true);
                return !pvp(a, victim);
            }
            if (Duels.inDuel(victim)) return false;            // mobs and falls still count in a duel
            return zoneType(victim) == ZoneType.SAFE;
        }
        if (src instanceof ServerPlayer a && !a.isCreative() && !(target instanceof Enemy)) {
            if (zoneType(target) != null) return true;
            if (target instanceof net.minecraft.world.entity.npc.AbstractVillager && com.arcaneguilds.quest.QuestWorld.protects(target.level(), target.blockPosition())) return true;
            return outsider(a, target.level(), target.blockPosition());
        }
        return false;
    }

    /** Mages who stand against a world event or a town's attackers don't fight each other, at war or not, but in a duel, a PvP zone or on a guild's land. */
    private static boolean truce(ServerPlayer a, ServerPlayer v) {
        return Duels.state(a, v) == 0 && zoneType(v) != ZoneType.PVP && claimOwner(v.level(), v.blockPosition()) == null && claimOwner(a.level(), a.blockPosition()) == null
                && (com.arcaneguilds.quest.WorldEvents.shared(v) || com.arcaneguilds.quest.WorldEvents.shared(a));
    }

    /** Whether {@code a} may hurt {@code v} right now (duels, zones, the PvP setting, guild and party mates). */
    public static boolean pvp(ServerPlayer a, ServerPlayer v) {
        if (DuelEvents.settingUp(a) || DuelEvents.settingUp(v)) return false;     // on a lent level until their round
        if (truce(a, v)) return false;
        boolean mates = GuildData.get(a.server).sameGuild(a.getUUID(), v.getUUID()) || Parties.same(a, v);
        return LandRules.pvp(Duels.state(a, v), zoneType(a), zoneType(v), LandData.get(a.server).pvpOutsideZones() || com.arcaneguilds.guild.Wars.enemies(a, v), mates);
    }

    /** EntityEvent.LIVING_CHECK_SPAWN: no hostile mobs spawn in any zone. */
    public static boolean blocksSpawn(Entity e, LevelAccessor level, double x, double y, double z) {
        return e instanceof Enemy && zoneType(level, BlockPos.containing(x, y, z)) != null;
    }

    /** ExplosionEvent.DETONATE: zones and guild land keep their blocks, unless an enemy in a guild war blows them up. */
    public static void explosion(Level level, Explosion explosion) {
        if (!(level instanceof ServerLevel sl)) return;
        var by = explosion.getIndirectSourceEntity() instanceof ServerPlayer p ? p : null;     // TNT knows who lit it
        explosion.getToBlow().removeIf(pos -> {
            if (lockedBlocks(sl, pos)) return true;
            String owner = claimOwner(sl, pos);
            return owner != null && (by == null || !com.arcaneguilds.guild.Wars.raids(by, owner));
        });
    }

    // ---- area messages ----

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;
        LandData d = LandData.get(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Zone z = zoneAt(p.level(), p.blockPosition());
            String owner = z == null ? claimOwner(p.level(), p.blockPosition()) : null;
            // Quest landmarks and the biomes round the wild ones have names too.
            Component place = z == null && owner == null ? com.arcaneguilds.quest.QuestWorld.areaName(p.serverLevel(), p.blockPosition()) : null;
            String key = z != null ? "z:" + z.name() : owner != null ? "g:" + owner : place != null ? "p:" + place : "w";
            String was = AREA.put(p.getUUID(), key);
            if (was == null || was.equals(key)) continue;
            if (place != null) {
                p.displayClientMessage(Component.literal("Entering ").append(place).withStyle(ChatFormatting.AQUA), true);
                continue;
            }
            String label = LandRules.areaLabel(z == null ? null : z.name(), z == null ? null : z.type(),
                    owner == null ? null : d.displayName(owner), owner != null && d.isAbandoned(owner));
            ChatFormatting colour = z != null ? (z.type() == ZoneType.SAFE ? ChatFormatting.GREEN : ChatFormatting.RED)
                    : owner != null ? ChatFormatting.GOLD : ChatFormatting.GRAY;
            p.displayClientMessage(Component.literal("Entering " + label).withStyle(colour), true);
        }
        if (server.getTickCount() % 1200 == 0)
            for (ServerPlayer p : server.getPlayerList().getPlayers()) d.seen(p.getUUID(), System.currentTimeMillis());
    }

    public static void login(ServerPlayer p) {
        LandData.get(p.server).seen(p.getUUID(), System.currentTimeMillis());
        Jewels.login(p);
    }

    public static void quit(ServerPlayer p) {
        AREA.remove(p.getUUID());
        LandData.get(p.server).seen(p.getUUID(), System.currentTimeMillis());
    }

    public static void reset() {
        AREA.clear();
    }

    // ---- /zone (staff) ----

    public static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("zone").requires(s -> s.hasPermission(2))
                .executes(c -> here(c.getSource()))
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .then(Commands.argument("type", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("safe", "pvp"), b))
                                        .then(Commands.argument("from", BlockPosArgument.blockPos())
                                                .then(Commands.argument("to", BlockPosArgument.blockPos())
                                                        .executes(c -> create(c, BlockPosArgument.getBlockPos(c, "from"),
                                                                BlockPosArgument.getBlockPos(c, "to")))))
                                        .then(Commands.literal("radius")
                                                .then(Commands.argument("blocks", IntegerArgumentType.integer(1, 4096))
                                                        .executes(c -> createRadius(c, IntegerArgumentType.getInteger(c, "blocks"))))))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests(Land::suggestZones)
                                .executes(c -> remove(c.getSource(), StringArgumentType.getString(c, "name")))))
                .then(Commands.literal("list").executes(c -> list(c.getSource())))
                .then(Commands.literal("show")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests(Land::suggestZones)
                                .executes(c -> show(c.getSource(), StringArgumentType.getString(c, "name")))))
                .then(Commands.literal("pvp")
                        .executes(c -> pvpStatus(c.getSource()))
                        .then(Commands.literal("everywhere").executes(c -> setPvp(c.getSource(), true)))
                        .then(Commands.literal("zones").executes(c -> setPvp(c.getSource(), false)))));
    }

    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestZones(
            CommandContext<CommandSourceStack> c, com.mojang.brigadier.suggestion.SuggestionsBuilder b) {
        return SharedSuggestionProvider.suggest(LandData.get(c.getSource().getServer()).zones().stream().map(Zone::name), b);
    }

    private static int create(CommandContext<CommandSourceStack> c, BlockPos a, BlockPos b) {
        return put(c.getSource(), StringArgumentType.getString(c, "name"), StringArgumentType.getString(c, "type"),
                Box.of(dim(c.getSource().getLevel()), a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()));
    }

    private static int createRadius(CommandContext<CommandSourceStack> c, int r) {
        var src = c.getSource();
        var level = src.getLevel();
        BlockPos at = BlockPos.containing(src.getPosition());
        return put(src, StringArgumentType.getString(c, "name"), StringArgumentType.getString(c, "type"),
                Box.of(dim(level), at.getX() - r, level.getMinBuildHeight(), at.getZ() - r,
                        at.getX() + r, level.getMaxBuildHeight() - 1, at.getZ() + r));
    }

    private static int put(CommandSourceStack src, String name, String typeName, Box box) {
        ZoneType type = ZoneType.parse(typeName);
        if (type == null) {
            src.sendFailure(Component.literal("A zone is safe or pvp."));
            return 0;
        }
        if (!LandRules.validName(name)) {
            src.sendFailure(Component.literal("Zone names are one word: letters, digits, - and _."));
            return 0;
        }
        LandData d = LandData.get(src.getServer());
        boolean replaced = d.zone(name) != null;
        d.putZone(new Zone(name, type, box));
        int claimed = releaseClaimsUnder(src.getServer(), box);
        src.sendSuccess(() -> Component.literal((replaced ? "Updated" : "Created") + " " + type.label() + " " + name + " from "
                + box.minX() + " " + box.minY() + " " + box.minZ() + " to " + box.maxX() + " " + box.maxY() + " " + box.maxZ()
                + " in " + box.dim() + "." + (claimed > 0 ? " Released " + claimed + " guild chunk(s) inside it, refunded." : "")), true);
        return 1;
    }

    /** Staff protect land a guild had already claimed: the chunks go back, with a full refund to the guild leader. */
    static int releaseClaimsUnder(MinecraftServer server, Box box) {
        if (!box.dim().equals(Level.OVERWORLD.location().toString())) return 0;
        LandData d = LandData.get(server);
        int n = 0;
        for (Long k : new ArrayList<>(d.claims.keySet())) {
            if (!box.touchesChunk(box.dim(), LandRules.cx(k), LandRules.cz(k), 0)) continue;
            String g = d.owner(k);
            int held = d.estate(g).size();
            GuildData.Guild guild = GuildData.get(server).byName(g);
            if (guild != null && guildKey(guild).equals(g))
                Jewels.pay(server, guild.leader, LandRules.price(held), "FairyCraft: guild land protected by staff");
            d.unclaim(k);
            n++;
        }
        return n;
    }

    private static int remove(CommandSourceStack src, String name) {
        if (!LandData.get(src.getServer()).removeZone(name)) {
            src.sendFailure(Component.literal("No zone called " + name + "."));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Removed zone " + name + "."), true);
        return 1;
    }

    private static int list(CommandSourceStack src) {
        LandData d = LandData.get(src.getServer());
        src.sendSuccess(() -> Component.literal("PvP outside zones: " + (d.pvpOutsideZones() ? "on" : "off")
                + ". " + d.zones().size() + " zone(s):"), false);
        for (Zone z : d.zones()) {
            Box b = z.box();
            src.sendSuccess(() -> Component.literal(" " + z.name() + " (" + z.type().id() + ") " + b.dim() + " "
                    + b.minX() + " " + b.minY() + " " + b.minZ() + " to " + b.maxX() + " " + b.maxY() + " " + b.maxZ())
                    .withStyle(z.type() == ZoneType.SAFE ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        }
        return d.zones().size();
    }

    private static int here(CommandSourceStack src) {
        var level = src.getLevel();
        BlockPos at = BlockPos.containing(src.getPosition());
        Zone z = zoneAt(level, at);
        String owner = claimOwner(level, at);
        LandData d = LandData.get(src.getServer());
        String msg = z != null ? "You're in " + z.type().label() + " " + z.name() + "."
                : owner != null ? "You're on " + d.displayName(owner) + (d.isAbandoned(owner) ? "'s abandoned land." : "'s land.")
                : "You're in the wilderness (PvP " + (d.pvpOutsideZones() ? "on" : "off") + ").";
        src.sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    private static int show(CommandSourceStack src, String name) {
        Zone z = LandData.get(src.getServer()).zone(name);
        if (z == null || !z.box().dim().equals(dim(src.getLevel()))) {
            src.sendFailure(Component.literal("No zone called " + name + " in this world."));
            return 0;
        }
        Box b = z.box();
        ServerLevel level = src.getLevel();
        double y = src.getPosition().y + 1;
        int step = Math.max(1, (int) Math.max(b.maxX() - b.minX(), b.maxZ() - b.minZ()) / 200);
        var particle = z.type() == ZoneType.SAFE ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.FLAME;
        for (int x = b.minX(); x <= b.maxX() + 1; x += step) {
            level.sendParticles(particle, x, y, b.minZ(), 1, 0, 0, 0, 0);
            level.sendParticles(particle, x, y, b.maxZ() + 1, 1, 0, 0, 0, 0);
        }
        for (int zz = b.minZ(); zz <= b.maxZ() + 1; zz += step) {
            level.sendParticles(particle, b.minX(), y, zz, 1, 0, 0, 0, 0);
            level.sendParticles(particle, b.maxX() + 1, y, zz, 1, 0, 0, 0, 0);
        }
        src.sendSuccess(() -> Component.literal("Outlined " + z.name() + " at your height."), false);
        return 1;
    }

    private static int pvpStatus(CommandSourceStack src) {
        boolean on = LandData.get(src.getServer()).pvpOutsideZones();
        src.sendSuccess(() -> Component.literal("PvP outside zones is " + (on ? "on (everywhere but safe zones)." : "off (PvP zones and duels only).")
                + (src.getServer().isPvpAllowed() ? "" : " Note: pvp=false in server.properties turns all PvP off.")), false);
        return 1;
    }

    private static int setPvp(CommandSourceStack src, boolean on) {
        LandData.get(src.getServer()).setPvpOutsideZones(on);
        src.sendSuccess(() -> Component.literal(on ? "Players can now fight anywhere except safe zones."
                : "Players can now fight only in PvP zones and duels."), true);
        return 1;
    }
}
