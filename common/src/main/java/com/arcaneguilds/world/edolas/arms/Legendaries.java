package com.arcaneguilds.world.edolas.arms;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.UUID;

/**
 * E3.3: legendaries are soulbound, one of each per player.
 * <ul>
 *   <li>A legendary binds to the first player who carries it, and records a serial on that player. Only the owner
 *   can use it.</li>
 *   <li>A player owns at most one of each. A second, unbound copy fades when it reaches their inventory, and so
 *   does any copy whose serial isn't the one on record (a dupe, or one replaced by a fresh grant).</li>
 *   <li>Death never drops it: it is kept aside and handed back on respawn.</li>
 *   <li>Bosses (E3.7, E4) give theirs through {@link #grant}, which staff can also use.</li>
 * </ul>
 */
public final class Legendaries {
    private static final Logger LOG = LoggerFactory.getLogger("ArcaneGuilds");
    public static final String CLAIMS = "arcaneguilds.edolas_legendaries", KEPT = "arcaneguilds.edolas_soulbound";
    static final String OWNER = "soul_owner", OWNER_NAME = "soul_owner_name", SERIAL = "soul_serial";

    private Legendaries() {}

    private static CompoundTag tag(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static UUID owner(ItemStack s) {
        var t = tag(s);
        return t.hasUUID(OWNER) ? t.getUUID(OWNER) : null;
    }

    public static String ownerName(ItemStack s) {
        var t = tag(s);
        return t.hasUUID(OWNER) ? t.getString(OWNER_NAME) : null;
    }

    static UUID serial(ItemStack s) {
        var t = tag(s);
        return t.hasUUID(SERIAL) ? t.getUUID(SERIAL) : null;
    }

    static CompoundTag claims(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (!extra.contains(CLAIMS, Tag.TAG_COMPOUND)) extra.put(CLAIMS, new CompoundTag());
        return extra.getCompound(CLAIMS);
    }

    /** The serial on record for this player's {@code kind}, or null if they have never had one. */
    public static UUID claim(ServerPlayer p, Kind kind) {
        var c = claims(p);
        return c.hasUUID(kind.id) ? c.getUUID(kind.id) : null;
    }

    private static Kind kind(ItemStack s) {
        return s.getItem() instanceof EdolasArmItem a && a.kind.legendary ? a.kind : null;
    }

    /** Binds {@code s} to {@code p} with a fresh serial and records it as their one {@code kind}. */
    static void bind(ServerPlayer p, ItemStack s, Kind kind) {
        UUID serial = UUID.randomUUID();
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> {
            t.putUUID(OWNER, p.getUUID());
            t.putString(OWNER_NAME, p.getGameProfile().getName());
            t.putUUID(SERIAL, serial);
        });
        claims(p).putUUID(kind.id, serial);
    }

    /** Only the owner may use a bound legendary. Illegal arms and unbound copies are free to use. */
    public static boolean mayUse(ServerPlayer p, ItemStack s) {
        if (kind(s) == null) return true;
        UUID owner = owner(s);
        if (owner == null || owner.equals(p.getUUID())) return true;
        p.displayClientMessage(Component.literal("It's soulbound to " + ownerName(s) + ". It won't answer you.")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return false;
    }

    /** Binding, the one-of-each rule and the dupe check, run while a legendary sits in a player's inventory. */
    static void inventoryTick(ServerPlayer p, ItemStack s) {
        Kind kind = kind(s);
        if (kind == null || p.isSpectator()) return;
        UUID owner = owner(s), onRecord = claim(p, kind);
        if (owner == null) {
            if (onRecord != null && holdsSerial(p, kind, onRecord)) {
                fade(p, s, "You already carry the " + Arms.name(kind) + ". The second one fades.");
                return;
            }
            bind(p, s, kind);
            p.displayClientMessage(Component.literal("The " + Arms.name(kind) + " binds itself to you.")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
            return;
        }
        if (owner.equals(p.getUUID()) && !java.util.Objects.equals(serial(s), onRecord)) {
            LOG.warn("[Legendary] Removed a stale copy of {} from {} ({}): serial {} isn't the one on record ({})",
                    kind.id, p.getGameProfile().getName(), p.getUUID(), serial(s), onRecord);
            fade(p, s, "That " + Arms.name(kind) + " was only an echo. It fades.");
        }
    }

    private static boolean holdsSerial(ServerPlayer p, Kind kind, UUID serial) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var s = inv.getItem(i);
            if (kind(s) == kind && serial.equals(serial(s))) return true;
        }
        return false;
    }

    private static void fade(ServerPlayer p, ItemStack s, String why) {
        s.setCount(0);
        p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    /**
     * Gives {@code p} their {@code kind}, bound and fully charged. Refused (false) if they already carry theirs;
     * otherwise a fresh serial replaces any lost one, so the old copy fades if it ever turns up.
     */
    public static boolean grant(ServerPlayer p, Kind kind) {
        UUID onRecord = claim(p, kind);
        if (onRecord != null && holdsSerial(p, kind, onRecord)) return false;
        ItemStack s = new ItemStack(ArmsRegistry.item(kind).get());
        Charges.set(s, kind.maxCharges, kind.maxCharges);
        bind(p, s, kind);
        if (!p.getInventory().add(s)) p.drop(s, false);
        LOG.info("[Legendary] {} ({}) received {} (serial {})", p.getGameProfile().getName(), p.getUUID(), kind.id, serial(s));
        return true;
    }

    // ---- death: soulbound items stay with their owner ----

    /** Before the death drops: the player's own legendaries are kept aside (unless their inventory is kept anyway). */
    public static void died(ServerPlayer p) {
        if (p.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        var inv = p.getInventory();
        var kept = new ListTag();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var s = inv.getItem(i);
            if (kind(s) == null || !p.getUUID().equals(owner(s))) continue;
            kept.add(s.save(p.registryAccess()));
            inv.setItem(i, ItemStack.EMPTY);
        }
        if (!kept.isEmpty()) PlayerStore.INSTANCE.extra(p).put(KEPT, kept);
    }

    /** After respawning (the extra data was copied over), the kept legendaries come back. */
    public static void respawned(ServerPlayer p) {
        var extra = PlayerStore.INSTANCE.extra(p);
        if (!extra.contains(KEPT, Tag.TAG_LIST)) return;
        var kept = extra.getList(KEPT, Tag.TAG_COMPOUND);
        extra.remove(KEPT);
        for (int i = 0; i < kept.size(); i++)
            ItemStack.parse(p.registryAccess(), kept.getCompound(i)).ifPresent(s -> {
                if (!p.getInventory().add(s)) p.drop(s, false);
            });
    }

    // ---- staff ----

    private static final String[] LEGENDARY_IDS = Arrays.stream(Kind.values()).filter(k -> k.legendary).map(k -> k.id).toArray(String[]::new);

    /** {@code /edolas legendary give|reset|show}. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("legendary")
                .then(Commands.literal("give").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("item", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(LEGENDARY_IDS, b))
                                .executes(c -> {
                                    var p = EntityArgument.getPlayer(c, "player");
                                    Kind k = Kind.byId(StringArgumentType.getString(c, "item"));
                                    if (k == null || !k.legendary) {
                                        c.getSource().sendFailure(Component.literal("Not a legendary."));
                                        return 0;
                                    }
                                    if (!grant(p, k)) {
                                        c.getSource().sendFailure(Component.literal(p.getGameProfile().getName() + " already carries theirs."));
                                        return 0;
                                    }
                                    c.getSource().sendSuccess(() -> Component.literal("Gave " + p.getGameProfile().getName() + " the " + Arms.name(k) + "."), true);
                                    return 1;
                                }))))
                .then(Commands.literal("show").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    var p = EntityArgument.getPlayer(c, "player");
                    StringBuilder sb = new StringBuilder(p.getGameProfile().getName() + "'s legendaries:");
                    for (Kind k : Kind.values()) {
                        if (!k.legendary) continue;
                        UUID s = claim(p, k);
                        sb.append("\n ").append(Arms.name(k)).append(": ")
                                .append(s == null ? "never had" : holdsSerial(p, k, s) ? "carried" : "claimed, not carried");
                    }
                    c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                    return 1;
                })))
                .then(Commands.literal("reset").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    var p = EntityArgument.getPlayer(c, "player");
                    PlayerStore.INSTANCE.extra(p).remove(CLAIMS);
                    c.getSource().sendSuccess(() -> Component.literal("Cleared " + p.getGameProfile().getName() + "'s legendary claims."), true);
                    return 1;
                })));
    }
}
