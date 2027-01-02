package com.arcaneguilds.world.edolas.counterpart;

import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasData;
import com.arcaneguilds.world.edolas.counterpart.CounterpartRules.State;
import com.arcaneguilds.world.edolas.counterpart.CounterpartRules.Style;
import com.arcaneguilds.world.edolas.counterpart.CounterpartRules.Trait;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.UUID;

/**
 * E3.6: wakes each player's counterpart after their first hour in Edolas, brings it into the world while anyone is
 * near its spot, hands out rumours, and runs the help-or-fight ending. Either ending rewards
 * "<Name>'s Mirror Charm" and a Rare armour cache.
 */
public final class CounterpartQuest {
    static final ResourceLocation TRAITS_FILE = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "edolas/counterpart_traits.json");
    /** How near you must stand to help or fight (blocks). */
    static final double REACH = 8;

    private static List<Trait> traits = CounterpartRules.DEFAULT_TRAITS;

    private CounterpartQuest() {}

    public static void loadTraits(MinecraftServer server) {
        traits = server.getResourceManager().getResource(TRAITS_FILE).map(r -> {
            try (var in = r.open()) {
                return CounterpartRules.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            } catch (java.io.IOException e) {
                return CounterpartRules.DEFAULT_TRAITS;
            }
        }).orElse(CounterpartRules.DEFAULT_TRAITS);
    }

    static Trait trait(String id) {
        for (Trait t : traits) if (t.id().equals(id)) return t;
        return traits.get(0);
    }

    public static String title(CounterpartData.Record r) {
        return r.name + " of Edolas, " + trait(r.trait).title();
    }

    // ---- waking ----

    /** The player's play so far, by style, from their vanilla statistics. */
    static EnumMap<Style, Long> styles(ServerPlayer p) {
        var s = p.getStats();
        var out = new EnumMap<Style, Long>(Style.class);
        out.put(Style.DUELLIST, (long) s.getValue(Stats.CUSTOM.get(Stats.PLAYER_KILLS)));
        out.put(Style.HUNTER, (long) s.getValue(Stats.CUSTOM.get(Stats.MOB_KILLS)));
        out.put(Style.WANDERER, (long) s.getValue(Stats.CUSTOM.get(Stats.WALK_ONE_CM)) + s.getValue(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM))
                + s.getValue(Stats.CUSTOM.get(Stats.FLY_ONE_CM)));
        long mined = 0;
        for (var block : BuiltInRegistries.BLOCK) mined += s.getValue(Stats.BLOCK_MINED.get(block));
        out.put(Style.MINER, mined);
        out.put(Style.MERCHANT, (long) s.getValue(Stats.CUSTOM.get(Stats.TRADED_WITH_VILLAGER)));
        return out;
    }

    /** Makes {@code p}'s counterpart now (or returns the one they have). */
    public static CounterpartData.Record wake(ServerPlayer p) {
        var data = CounterpartData.get(p.server);
        var r = data.record(p.getUUID());
        if (r != null) return r;
        r = new CounterpartData.Record();
        r.name = p.getGameProfile().getName();
        r.trait = CounterpartRules.traitFor(CounterpartRules.mostUsed(styles(p)), traits).id();
        r.spot = CounterpartRules.spotFor(p.server.getWorldData().worldGenOptions().seed(), p.getUUID());
        data.records.put(p.getUUID(), r);
        data.setDirty();
        p.sendSystemMessage(Component.literal("You feel watched. Somewhere in Edolas, someone is wearing your face.")
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 0.6f);
        return r;
    }

    /** Where a counterpart's spot is (x, z), from the Edolas arrival point. */
    public static BlockPos spot(MinecraftServer server, ServerLevel edolas, CounterpartData.Record r) {
        var offsets = CounterpartRules.spots(server.getWorldData().worldGenOptions().seed());
        int[] o = offsets.get(Math.floorMod(r.spot, offsets.size()));
        var arrival = EdolasData.get(server).arrival(edolas);
        return new BlockPos(arrival.getX() + o[0], 0, arrival.getZ() + o[1]);
    }

    // ---- ticking ----

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        if (level == null || level.players().isEmpty()) return;
        var data = CounterpartData.get(server);
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            long t = data.ticks.merge(p.getUUID(), 20L, Long::sum);
            data.setDirty();
            if (t >= CounterpartRules.WAKE_TICKS && data.record(p.getUUID()) == null) wake(p);
        }
        // Bring counterparts in where someone is near their spot.
        for (var e : data.records.entrySet()) {
            var r = e.getValue();
            if (r.finished()) continue;
            if (r.entity != null && level.getEntity(r.entity) instanceof Counterpart c && c.isAlive()) continue;
            r.entity = null;
            BlockPos s = spot(server, level, r);
            boolean near = false;
            for (ServerPlayer p : level.players())
                if (!p.isSpectator() && p.distanceToSqr(s.getX() + 0.5, p.getY(), s.getZ() + 0.5) < CounterpartRules.PRESENCE * CounterpartRules.PRESENCE) {
                    near = true;
                    break;
                }
            if (near && level.isLoaded(s)) spawn(level, e.getKey(), r, s);
        }
    }

    public static @Nullable Counterpart spawn(ServerLevel level, UUID owner, CounterpartData.Record r, BlockPos spot) {
        var open = com.arcaneguilds.world.Ground.nearest(level, spot.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot.getX(), spot.getZ())), 12, 32);
        if (open != null) spot = open;
        int y = open != null ? open.getY() : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot.getX(), spot.getZ());
        var c = CounterpartRegistry.COUNTERPART.get().create(level);
        if (c == null) return null;
        c.moveTo(spot.getX() + 0.5, y, spot.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        c.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
        c.setOwner(owner, title(r));
        c.restrictTo(new BlockPos(spot.getX(), y, spot.getZ()), 8);
        level.addFreshEntity(c);
        r.entity = c.getUUID();
        return c;
    }

    // ---- rumours ----

    /**
     * A rumour for {@code p} from someone standing at {@code from}, if their counterpart is still hiding. Each one
     * heard is sharper than the last. Null if there's nothing to tell.
     */
    public static @Nullable String rumour(ServerPlayer p, BlockPos from) {
        var data = CounterpartData.get(p.server);
        var r = data.record(p.getUUID());
        ServerLevel level = p.server.getLevel(Edolas.LEVEL);
        if (r == null || r.state != State.HIDDEN || level == null) return null;
        BlockPos s = spot(p.server, level, r);
        String dir = CounterpartRules.direction(from.getX(), from.getZ(), s.getX(), s.getZ());
        double d = Math.sqrt(from.distSqr(new BlockPos(s.getX(), from.getY(), s.getZ())));
        String biome = level.getBiome(s).unwrapKey().map(k -> k.location().getPath().replace('_', ' ')).orElse("wilds");
        String text = CounterpartRules.rumour(r.precision, r.name, dir, d, biome, s.getX(), s.getZ());
        if (r.precision < CounterpartRules.MAX_PRECISION) {
            r.precision++;
            data.setDirty();
        }
        return text;
    }

    // ---- meeting ----

    private static void say(ServerPlayer p, Counterpart c, String line) {
        p.sendSystemMessage(Component.literal(c.getCustomName() == null ? "Your double" : c.getCustomName().getString()).withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(": " + line).withStyle(ChatFormatting.WHITE)));
    }

    public static void talk(ServerPlayer p, Counterpart c) {
        if (!p.getUUID().equals(c.owner())) {
            p.displayClientMessage(Component.literal("They look straight through you, as if waiting for someone else."), true);
            return;
        }
        var data = CounterpartData.get(p.server);
        var r = data.record(p.getUUID());
        if (r == null || r.finished()) return;
        if (c.hostile()) return;
        Trait t = trait(r.trait);
        if (r.state == State.HIDDEN) {
            r.state = State.MET;
            data.setDirty();
            say(p, c, t.greeting());
        }
        say(p, c, t.wishLine());
        p.sendSystemMessage(Component.literal("  ")
                .append(choice("[Help: give " + t.wishCount() + " " + itemName(t) + "]", "/counterpart help", ChatFormatting.GREEN))
                .append(Component.literal("   "))
                .append(choice("[Fight]", "/counterpart fight", ChatFormatting.RED)));
        c.getLookControl().setLookAt(p);
    }

    static String itemName(Trait t) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(t.wishItem()));
        return new ItemStack(item).getHoverName().getString();
    }

    private static Component choice(String text, String command, ChatFormatting colour) {
        return Component.literal(text).withStyle(s -> s.withColor(colour)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
    }

    /** The owner's counterpart within reach, or null. */
    static @Nullable Counterpart near(ServerPlayer p) {
        var list = p.serverLevel().getEntitiesOfClass(Counterpart.class, p.getBoundingBox().inflate(REACH),
                c -> p.getUUID().equals(c.owner()) && c.isAlive());
        return list.isEmpty() ? null : list.get(0);
    }

    /** /counterpart help: hand over the wish and part as friends. */
    public static boolean help(ServerPlayer p) {
        var c = near(p);
        var data = CounterpartData.get(p.server);
        var r = data.record(p.getUUID());
        if (c == null || r == null || r.state != State.MET || c.hostile()) {
            p.displayClientMessage(Component.literal("Stand by your double to help them."), true);
            return false;
        }
        Trait t = trait(r.trait);
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(t.wishItem()));
        int have = 0;
        for (var s : p.getInventory().items) if (s.is(item)) have += s.getCount();
        if (have < t.wishCount() && !p.getAbilities().instabuild) {
            p.displayClientMessage(Component.literal("You need " + t.wishCount() + " " + itemName(t) + " (you have " + have + ")."), true);
            return false;
        }
        int left = t.wishCount();
        for (var s : p.getInventory().items) {
            if (left == 0) break;
            if (!s.is(item)) continue;
            int take = Math.min(left, s.getCount());
            s.shrink(take);
            left -= take;
        }
        say(p, c, t.helpLine());
        finish(p, c, r, State.HELPED);
        return true;
    }

    /** /counterpart fight, or striking them: they fight back. */
    public static boolean fight(ServerPlayer p, Counterpart c) {
        var data = CounterpartData.get(p.server);
        var r = data.record(p.getUUID());
        if (r == null || r.finished()) return false;
        if (r.state == State.HIDDEN) {
            r.state = State.MET;
            data.setDirty();
        }
        say(p, c, trait(r.trait).fightLine());
        c.fight(p);
        return true;
    }

    public static void defeated(ServerPlayer p, Counterpart c) {
        var r = CounterpartData.get(p.server).record(p.getUUID());
        if (r == null || r.finished()) return;
        p.sendSystemMessage(Component.literal("Your double falls, laughing with your voice, and is gone like breath on glass.")
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        finish(p, c, r, State.FOUGHT);
    }

    static void finish(ServerPlayer p, Counterpart c, CounterpartData.Record r, State end) {
        r.state = end;
        r.entity = null;
        CounterpartData.get(p.server).setDirty();
        var charm = charm(r.name, end);
        if (!p.getInventory().add(charm)) p.drop(charm, false);
        Armour.grantReward(p, Rarity.RARE);
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, c.getX(), c.getY() + 1, c.getZ(), 30, 0.4, 0.8, 0.4, 0.02);
        p.serverLevel().playSound(null, c.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.NEUTRAL, 1, 1.2f);
        if (c.isAlive()) c.discard();
        p.sendSystemMessage(Component.literal("You receive " + CounterpartRules.charmName(r.name) + ".").withStyle(ChatFormatting.AQUA));
    }

    /** "<Name>'s Mirror Charm", noting how the story ended. */
    public static ItemStack charm(String name, State end) {
        var stack = new ItemStack(CounterpartRegistry.MIRROR_CHARM.get());
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(CounterpartRules.charmName(name)).withStyle(s -> s.withItalic(false)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(end == State.HELPED
                ? "Given by your Edolas double, as thanks." : "Won from your Edolas double.").withStyle(ChatFormatting.GRAY))));
        return stack;
    }

    /** A Mirror Charm in the offhand turns part of a melee hit back on the attacker. */
    public static void reflect(net.minecraft.world.entity.LivingEntity victim, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (victim.level().isClientSide || !(victim instanceof ServerPlayer p)) return;
        if (!p.getOffhandItem().is(CounterpartRegistry.MIRROR_CHARM.get())) return;
        if (source.getDirectEntity() != source.getEntity() || !(source.getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker)
                || attacker == p || source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE) || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION))
            return;
        float back = amount * CounterpartRules.REFLECT;
        if (back < 0.5f) return;
        attacker.hurt(p.damageSources().thorns(p), back);
    }

    // ---- commands ----

    /** Everyone: /counterpart help|fight. */
    public static void playerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("counterpart")
                .then(Commands.literal("help").executes(c -> help(c.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("fight").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    var cp = near(p);
                    if (cp == null) {
                        p.displayClientMessage(Component.literal("Your double isn't here."), true);
                        return 0;
                    }
                    return fight(p, cp) ? 1 : 0;
                })));
    }

    /** Staff: /edolas counterpart wake|where|reset. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("counterpart")
                .then(Commands.literal("wake").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    var r = wake(p);
                    c.getSource().sendSuccess(() -> Component.literal("Rift Double: " + title(r) + ", state " + r.state + "."), true);
                    return 1;
                }))
                .then(Commands.literal("where").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    var r = CounterpartData.get(p.server).record(p.getUUID());
                    ServerLevel level = p.server.getLevel(Edolas.LEVEL);
                    if (r == null || level == null) {
                        c.getSource().sendFailure(Component.literal("You have no Rift Double yet."));
                        return 0;
                    }
                    var s = spot(p.server, level, r);
                    c.getSource().sendSuccess(() -> Component.literal(title(r) + " hides near " + s.getX() + ", " + s.getZ()
                            + " (spot " + r.spot + "), state " + r.state + ", rumours heard " + r.precision + "."), false);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    var data = CounterpartData.get(p.server);
                    data.records.remove(p.getUUID());
                    data.ticks.remove(p.getUUID());
                    data.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("Your Rift Double and Edolas time are cleared."), true);
                    return 1;
                }));
    }
}
