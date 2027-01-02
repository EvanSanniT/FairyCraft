package com.arcaneguilds.magic;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.config.ServerSettings;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.balance.SpellReach;
import com.arcaneguilds.magic.gear.FairyArmourItem;
import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.magic.kit.ArmourCatalog.Bonus;
import com.arcaneguilds.magic.kit.ArmourCatalog.Piece;
import com.arcaneguilds.magic.kit.ArmourCatalog.RequipSet;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveShape;
import com.arcaneguilds.magic.kit.MagicRole;
import com.arcaneguilds.magic.progress.Stats;
import com.arcaneguilds.port.Bellwake;
import com.arcaneguilds.world.edolas.wanted.Wanted;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/**
 * Personal armour is worn as real items in the FairyCraft armour column of the inventory ({@link GearSlots}, Evan
 * Dec 20), and a drawn Requip set overlays all four slots. "owned" in the saved data records every piece a player has
 * ever been given, so finds don't repeat.
 */
public final class Armour {
    private Armour() {}

    private static final String SAVE_KEY = "arcaneguilds.armour";
    private static final String DEFAULT_SET = "arcaneguilds:guild_uniform";
    private static final Piece EMPTY = new Piece(0, 0);
    private static final java.util.Map<ServerPlayer, String> LAST_REQUIP = new java.util.WeakHashMap<>();

    /** The most hidden armour can take off a Tartaros Curse, as a share of what would land without it. */
    public static final float CURSE_GEAR_SHARE = .2f;

    public record Totals(int defense, double toughness, Bonus bonus) {}

    /** Ticks an armour or weapon called for one spell stays on after the cast (Evan, Dec 24: like the show). */
    public static final int FLASH_TICKS = 50;
    private record Flash(String item, long until) {}
    private static final java.util.Map<ServerPlayer, Flash> FLASH = new java.util.WeakHashMap<>();

    /** Armour spells of the pool that name their armour without belonging to its item. */
    private static String armourOf(MoveDef m) {
        String id = m.id().substring(m.id().indexOf(':') + 1);
        if (id.startsWith("heavens_wheel_")) return "arcaneguilds:armor_heavens_wheel";
        if (id.startsWith("black_wing_")) return "arcaneguilds:armor_black_wing";
        return ItemKits.isItemSpell(m) ? m.form() : "";
    }

    /**
     * Requip as Erza fights: a spell calls its own armour. It is on from the first moment of the cast until a little
     * after, protecting and strengthening like a drawn one if the mage owns it, and then the last one returns.
     */
    public static void flash(ServerPlayer p, MoveDef m, int windup) {
        if (!m.school().equals(School.SWORD_MAGIC.id)) return;
        String item = armourOf(m);
        if (!MagicKits.armour().requip().containsKey(item) || item.equals(Casting.drawnItem(p))) return;
        FLASH.put(p, new Flash(item, p.serverLevel().getGameTime() + windup + FLASH_TICKS));
        syncAttributes(p);
    }

    static void tickFlash(ServerPlayer p) {
        var f = FLASH.get(p);
        if (f == null || p.serverLevel().getGameTime() < f.until && p.isAlive()) return;
        FLASH.remove(p);
        syncAttributes(p);
    }

    /** Swapping by hand always wins over the armour of a running spell. */
    static void endFlash(ServerPlayer p) {
        FLASH.remove(p);
    }

    /**
     * What the mage holds or wears right now: the armour of the running spell if they own it, else the drawn item. A
     * pool spell can show an armour the mage doesn't own; the one they really wear keeps protecting them then.
     */
    static String held(ServerPlayer p) {
        String flashed = flashed(p);
        return !flashed.isEmpty() && PlayerStore.INSTANCE.magic(p).collection().arsenal().contains(flashed)
                ? flashed : Casting.drawnItem(p);
    }

    private static String flashed(ServerPlayer p) {
        var f = FLASH.get(p);
        return f != null && p.serverLevel().getGameTime() < f.until ? f.item : "";
    }

    /** The Requip look everyone sees, which a pool spell may show before the mage owns that armour. */
    public static String look(ServerPlayer p) {
        String flashed = p.isSpectator() ? "" : flashed(p);
        if (!flashed.isEmpty()) return flashed;
        var set = requipped(p);
        return set == null ? "" : set.id();
    }

    public static RequipSet requipped(ServerPlayer player) {
        if (PracticeArena.active(player) || player.isSpectator()) return null;
        var magic = PlayerStore.INSTANCE.magic(player);
        if (magic.school != School.SWORD_MAGIC || !ServerSettings.schoolEnabled(magic.school)) return null;
        String id = held(player);
        if (id.isEmpty() || !magic.collection().arsenal().contains(id)) return null;
        var school = MagicKits.active().schools().get(magic.schoolId());
        return school == null || school.arsenalEntry(id) == null ? null : MagicKits.armour().requip().get(id);
    }

    public static Totals totals(ServerPlayer player) {
        if (PracticeArena.active(player) || player.isSpectator()) return new Totals(0, 0, null);
        var set = requipped(player);
        int rating = rating(player);
        int defense = 0;
        double toughness = 0;
        for (Slot slot : Slot.values()) {
            var piece = activePiece(player, rating, set, slot);
            defense += piece.defense();
            toughness += piece.toughness();
        }
        return new Totals(defense, toughness, set == null ? null : set.bonus());
    }

    private static Piece activePiece(ServerPlayer player, int rating, RequipSet requip, Slot slot) {
        if (requip != null) return requip.piece(slot);
        String id = equippedId(player, slot);
        var set = MagicKits.armour().town().get(id);
        return set != null && rating >= set.rating() ? set.piece(slot) : EMPTY;
    }

    /** The set worn in {@code slot} of the FairyCraft armour column, or "". */
    public static String equippedId(ServerPlayer player, Slot slot) {
        return FairyArmourItem.setOf(GearSlots.armour(player, slot));
    }

    /**
     * Puts the held {@code id} piece into {@code slot} of the FairyCraft armour column (the K menu's equip button; the
     * inventory does the same by drag and drop). "" takes the worn piece off into the inventory. The default Guild
     * Uniform is free, so it needs no item.
     */
    public static boolean equip(ServerPlayer player, Slot slot, String id) {
        if (!canManage(player) || requipped(player) != null || slot == null || id == null) return false;
        var gear = GearSlots.ready(player);
        int index = slot.ordinal();
        var worn = gear.getItem(index);
        if (id.isEmpty()) {
            if (worn.isEmpty()) return false;
            if (player.getInventory().getFreeSlot() < 0) {
                player.sendSystemMessage(Component.translatable("armour.arcaneguilds.bag_full").withStyle(net.minecraft.ChatFormatting.RED));
                return false;
            }
            gear.setItem(index, ItemStack.EMPTY);
            give(player, worn);
            ModNetwork.sync(player);
            return true;
        }
        var set = MagicKits.armour().town().get(id);
        if (set == null || rating(player) < set.rating() || FairyArmourItem.is(worn, slot, id)) return false;
        ItemStack piece = takeHeld(player, slot, id);
        if (piece.isEmpty() && id.equals(DEFAULT_SET)) piece = FairyArmourItem.stack(slot, id);
        if (piece.isEmpty()) return false;
        gear.setItem(index, piece);
        if (!worn.isEmpty()) give(player, worn);
        ModNetwork.sync(player);
        return true;
    }

    /** True when the player carries or wears the {@code slot} piece of {@code id}. */
    public static boolean holds(ServerPlayer player, Slot slot, String id) {
        if (FairyArmourItem.is(GearSlots.armour(player, slot), slot, id)) return true;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (FairyArmourItem.is(inv.getItem(i), slot, id)) return true;
        return false;
    }

    /** The best {@code slot} piece of {@code id} in the bag. */
    private static ItemStack takeHeld(ServerPlayer player, Slot slot, String id) {
        var inv = player.getInventory();
        int best = -1;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var stack = inv.getItem(i);
            if (FairyArmourItem.is(stack, slot, id) && (best < 0 || ArmourUpgrades.level(stack) > ArmourUpgrades.level(inv.getItem(best)))) best = i;
        }
        return best < 0 ? ItemStack.EMPTY : inv.removeItem(best, 1);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty()) com.arcaneguilds.crate.Crates.deliver(player, stack);      // what doesn't fit waits for them, never on the ground
    }

    /** Hands out one piece as an item and records it as owned. */
    private static void handOut(ServerPlayer player, CompoundTag saved, Slot slot, String id) {
        boolean first = !owns(saved, slot, id);
        addPiece(saved, slot, id);
        com.arcaneguilds.crate.Crates.deliver(player, FairyArmourItem.stack(slot, id));
        if (first && java.util.Arrays.stream(Slot.values()).allMatch(s -> owns(saved, s, id)))
            player.sendSystemMessage(Component.translatable("quest.arcaneguilds.set.complete", title(id))
                    .withStyle(net.minecraft.ChatFormatting.GOLD));
    }

    /**
     * Dec 20: armour used to be data only. On the first load after the update, the pieces a player had equipped move
     * into the FairyCraft armour column and the rest of what they owned arrives as items, so nobody loses gear.
     */
    public static void migrate(ServerPlayer player) {
        var saved = saved(player);
        if (saved.getBoolean("items")) return;
        var gear = GearSlots.ready(player);
        var equipped = saved.getCompound("equipped");
        var owned = saved.getCompound("owned");
        for (Slot slot : Slot.values()) {
            String worn = equipped.getString(slot.id());
            if (!worn.isEmpty() && MagicKits.armour().town().containsKey(worn) && owns(saved, slot, worn)
                    && gear.getItem(slot.ordinal()).isEmpty())
                gear.setItem(slot.ordinal(), FairyArmourItem.stack(slot, worn));
            var pieces = owned.getCompound(slot.id());
            for (String id : pieces.getAllKeys())
                if (pieces.getBoolean(id) && !id.equals(worn) && MagicKits.armour().town().containsKey(id))
                    give(player, FairyArmourItem.stack(slot, id));
        }
        saved.remove("equipped");
        saved.putBoolean("items", true);
        store(player, saved);
    }

    public static boolean buy(ServerPlayer player, Slot slot, String id) {
        if (!canManage(player) || slot == null || !inTown(player)) return false;
        var set = MagicKits.armour().town().get(id);
        var saved = saved(player);
        if (set == null || !set.shop() || !canPurchase(player, slot, id) || rating(player) < set.rating() || holds(player, slot, id)) return false;
        if (!Jewels.charge(player, set.price(slot), "FairyCraft: town armour")) return false;
        handOut(player, saved, slot, id);
        store(player, saved);
        return true;
    }

    /** Called by quest and boss rewards. An already-owned piece is safe to grant again. */
    public static boolean grantPiece(ServerPlayer player, Slot slot, String id) {
        if (slot == null || !MagicKits.armour().town().containsKey(id)) return false;
        var saved = saved(player);
        if (owns(saved, slot, id)) return false;
        handOut(player, saved, slot, id);
        store(player, saved);
        return true;
    }

    /** Grants a complete set to a participating boss killer or quest recipient. */
    public static boolean grantSet(ServerPlayer player, String id) {
        if (!MagicKits.armour().town().containsKey(id)) return false;
        var saved = saved(player);
        boolean added = false;
        for (Slot slot : Slot.values()) {
            if (!owns(saved, slot, id)) {
                handOut(player, saved, slot, id);
                added = true;
            }
        }
        if (added) {
            store(player, saved);
            if (player.connection != null)
                player.displayClientMessage(Component.translatable("armour.arcaneguilds.reward", title(id)), false);
        }
        return added;
    }

    /**
     * Step 4.7 fix round (Evan, Dec 19): one found or quest-given piece of {@code rarity}. Picks that rarity's set
     * nearest to the player's story rating in a slot they don't own yet. Gear above that rating can be saved for later. With every slot of every fitting set owned, it pays Jewel instead.
     * Returns the set id, "jewel", or null when nothing could be given.
     */
    public static String grantFind(ServerPlayer player, Rarity rarity,
                                   net.minecraft.util.RandomSource random) {
        if (player == null || rarity == null) return null;
        var saved = saved(player);
        var sets = MagicKits.armour().world(rarity);
        int rating = rating(player);
        var fits = new java.util.ArrayList<com.arcaneguilds.magic.kit.ArmourCatalog.TownSet>();
        for (var set : sets) if (set.rating() <= rating + FIND_REACH && set.rating() >= rating - FIND_REACH * 3) fits.add(set);
        var closest = java.util.Comparator
                .comparingInt((com.arcaneguilds.magic.kit.ArmourCatalog.TownSet set) -> Math.abs(set.rating() - rating))
                .thenComparingInt(com.arcaneguilds.magic.kit.ArmourCatalog.TownSet::rating);
        if (fits.isEmpty()) sets.stream().min(closest).ifPresent(fits::add);
        fits.sort(closest);
        for (var set : fits) {
            var open = new java.util.ArrayList<Slot>();
            for (Slot slot : Slot.values()) if (!owns(saved, slot, set.id())) open.add(slot);
            if (open.isEmpty()) continue;
            Slot slot = open.get(random.nextInt(open.size()));
            handOut(player, saved, slot, set.id());
            store(player, saved);
            if (player.connection != null)
                player.displayClientMessage(Component.translatable("armour.arcaneguilds.found", title(set.id()),
                        Component.translatable("armour.arcaneguilds.slot." + slot.id()),
                        Component.literal(rarity.label).withColor(rarity.color)), false);
            return set.id();
        }
        int jewel = FIND_JEWEL[rarity.ordinal()];
        Jewels.pay(player, jewel, "FairyCraft: armour cache");
        if (player.connection != null)
            player.displayClientMessage(Component.translatable("armour.arcaneguilds.found_all", Jewels.amount(jewel)), false);
        ModNetwork.sync(player);
        return "jewel";
    }

    /** How far past the player's rating a find may reach. */
    static final int FIND_REACH = 40;
    /** Jewel paid by a cache whose gear the player already owns in full, by rarity. */
    static final int[] FIND_JEWEL = {1000, 2000, 4000, 8000, 16_000};

    /** Gives a quest recipient a tradable cache of the authored rarity. */
    public static boolean grantReward(ServerPlayer player, Rarity rarity) {
        if (player == null || rarity == null) return false;
        var stack = ArmourFinds.cache(rarity);
        com.arcaneguilds.crate.Crates.deliver(player, stack);
        return true;
    }

    /** Shared award path for authored quest rewards and the existing boss encounters. */
    public static boolean grantReward(ServerPlayer player, String id) {
        if (MagicKits.armour().town().containsKey(id)) return grantSet(player, id);
        var catalog = MagicKits.active();
        var magic = PlayerStore.INSTANCE.magic(player);
        var school = catalog.schools().get(magic.schoolId());
        var item = school == null ? null : school.arsenalEntry(id);
        if (item == null || item.weapon() == null || !ArsenalRules.grant(catalog, magic, id)) return false;
        ModNetwork.sync(player);
        if (player.connection != null)
            player.displayClientMessage(Component.translatable("armour.arcaneguilds.reward", item.title()), false);
        return true;
    }

    public static void rewardBoss(ServerPlayer player, String boss) {
        rewardBoss(player, boss, true);
    }

    /** {@code satchel}: whether a rolled satchel comes with it (the Underworld King's drops are the same for everyone instead). */
    public static void rewardBoss(ServerPlayer player, String boss, boolean satchel) {
        var reward = MagicKits.armour().bossRewards().get(boss);
        if (reward == null) return;
        // Each victory earns the next missing piece, in equipment order. Existing sets stay intact.
        for (Slot slot : Slot.values()) {
            if (grantPiece(player, slot, reward.armour())) break;
        }
        String weapon = reward.arsenal().get(PlayerStore.INSTANCE.magic(player).schoolId());
        if (weapon != null) grantReward(player, weapon);
        if (satchel && player.getRandom().nextFloat() < ItemFinds.BOSS_CHANCE) ItemFinds.grantRolled(player, 1);
    }

    public static Component title(String id) {
        return Component.translatable("armour." + id.replace(':', '.'));
    }

    private static boolean canManage(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !PracticeArena.active(player);
    }

    private static boolean inTown(ServerPlayer player) {
        return Bellwake.inTown(player.level(), player.blockPosition()) || Wanted.inCity(player);
    }

    private static int rating(ServerPlayer p) {
        var magic = PlayerStore.INSTANCE.magic(p);
        return magic.prestige() * 100 + magic.level();
    }

    /** High-end stock is a replacement service. A trade cannot unlock a boss or Legendary piece. */
    public static boolean canPurchase(ServerPlayer p, Slot slot, String id) {
        var catalog = MagicKits.armour();
        var set = catalog.town().get(id);
        if (set == null) return false;
        boolean earnedOnly = set.rarity() == Rarity.LEGENDARY ||
                catalog.bossRewards().values().stream().anyMatch(b -> id.equals(b.armour()));
        return !earnedOnly || owns(saved(p), slot, id);
    }

    public static boolean collected(ServerPlayer p, Slot slot, String id) {
        return owns(saved(p), slot, id) || holds(p, slot, id);
    }

    private static CompoundTag saved(ServerPlayer p) {
        return PlayerStore.INSTANCE.extra(p).getCompound(SAVE_KEY);
    }

    private static void store(ServerPlayer player, CompoundTag saved) {
        PlayerStore.INSTANCE.extra(player).put(SAVE_KEY, saved);
        ModNetwork.sync(player);
    }

    private static boolean owns(CompoundTag saved, Slot slot, String id) {
        return id.equals(DEFAULT_SET) || saved.getCompound("owned").getCompound(slot.id()).getBoolean(id);
    }

    private static void addPiece(CompoundTag saved, Slot slot, String id) {
        var owned = saved.getCompound("owned");
        var pieces = owned.getCompound(slot.id());
        pieces.putBoolean(id, true);
        owned.put(slot.id(), pieces);
        saved.put("owned", owned);
    }

    public static void intent(ServerPlayer player, String action, String payload) {
        var data = payload.split(",", 2);
        if (data.length != 2) return;
        for (Slot slot : Slot.values()) if (data[0].equals(slot.id())) {
            if (action.equals("armour_buy")) buy(player, slot, data[1]);
            else equip(player, slot, data[1]);
            return;
        }
    }

    public static void sync(ServerPlayer player, CompoundTag state) {
        var armour = new CompoundTag();
        var saved = saved(player);
        var requip = requipped(player);
        var totals = totals(player);
        armour.putInt("defense", totals.defense());
        armour.putDouble("toughness", totals.toughness());
        int rating = rating(player);
        armour.putInt("rating", rating);
        armour.putBoolean("town", inTown(player));
        armour.putBoolean("manage", canManage(player));
        if (requip != null) {
            armour.putString("requip", requip.id());
            armour.putString("bonus", requip.bonus().id());
        }
        var sets = MagicKits.armour().town().values();
        for (Slot slot : Slot.values()) {
            var row = new CompoundTag();
            var list = new ListTag();
            for (var set : sets) {
                // Found and quest gear only shows once the player has that piece.
                if (set.shop() ? !canPurchase(player, slot, set.id()) : !owns(saved, slot, set.id())) continue;
                var offer = new CompoundTag();
                offer.putBoolean("shop", set.shop());
                if (set.rarity() != null) offer.putString("rarity", set.rarity().name());
                offer.putString("id", set.id());
                offer.putInt("rating", set.rating());
                offer.putInt("price", set.price(slot));
                offer.putBoolean("owned", holds(player, slot, set.id()) || set.id().equals(DEFAULT_SET));
                putPiece(offer, set.piece(slot));
                list.add(offer);
            }
            row.put("choices", list);
            row.putString("equipped", equippedId(player, slot));
            row.putBoolean("shown", com.arcaneguilds.magic.gear.GearSlots.shown(player, slot));  // Evan (Dec 20)
            putPiece(row, activePiece(player, rating, requip, slot));
            armour.put(slot.id(), row);
        }
        ArmourUpgrades.writeState(player, armour);
        state.put("armour", armour);
    }

    private static void putPiece(CompoundTag tag, Piece piece) {
        tag.putInt("defense", piece.defense());
        tag.putDouble("toughness", piece.toughness());
    }

    public static final double HIGH_SPEED_RUN = .56;
    private static final double VANILLA_GRASS_SPRINT = .2806;

    public static double speedBonus(ServerPlayer p) {
        var set = requipped(p);
        if (set == null) return 0;
        double requested = switch (set.bonus()) {
            case CLEAR_HEART -> .20;
            case RABBIT, LIGHTNING_EMPRESS, WIND_GOD -> .12;
            case BLACK_WING, SEDUCTION -> .08;
            case PURGATORY -> -.12;
            default -> 0;
        };
        var role = MagicKits.role(Casting.state(p));
        double base = 1 + Stats.speedBonus(p) + (role == MagicRole.SPEED ? MagicRole.SPEED_BONUS : 0);
        // Stat and gear modifiers add to the base. The held travel form multiplies that result.
        double ceiling = HIGH_SPEED_RUN / VANILLA_GRASS_SPRINT / TravelModes.speedMultiplier(p);
        // Codex's ceiling: a drawn Requip set holds the total at High Speed's run (it can trim a mage already past it,
        // e.g. max Speed in Flight Armor) but never pushes below it.
        return Math.min(requested, ceiling - base);
    }

    static void syncAttributes(ServerPlayer player) {
        var set = requipped(player);
        boolean sea = set != null && set.bonus() == Bonus.SEA_EMPRESS;
        attribute(player.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY), "sea_empress_swim",
                sea ? .65 : 0, AttributeModifier.Operation.ADD_VALUE);
        attribute(player.getAttribute(Attributes.MOVEMENT_SPEED), "requip_armour_speed",
                speedBonus(player), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        String nextId = look(player);
        String prevId = LAST_REQUIP.put(player, nextId);
        if (!nextId.equals(prevId == null ? "" : prevId)) {
            ModNetwork.broadcastRank(player, false);
            WeaponArts.onRequipChanged(player, !nextId.isEmpty());
            if (!nextId.isEmpty() && player.serverLevel() != null) {
                var fx = new CompoundTag();
                fx.putString("phase", "requip_swap");
                fx.putInt("owner", player.getId());
                fx.putString("armour", nextId);
                fx.putDouble("x", player.getX());
                fx.putDouble("y", player.getY());
                fx.putDouble("z", player.getZ());
                ModNetwork.broadcastEffect(player.serverLevel(), player.position(), fx);
            }
        }
    }

    private static void attribute(AttributeInstance attribute, String key, double amount,
                                  AttributeModifier.Operation operation) {
        if (attribute == null) return;
        var id = ArcaneGuilds.id(key);
        var existing = attribute.getModifier(id);
        if (existing != null && existing.amount() == amount) return;
        if (existing != null) attribute.removeModifier(id);
        if (amount != 0) attribute.addTransientModifier(new AttributeModifier(id, amount, operation));
    }

    static float environmentalDamage(Bonus bonus, DamageSource source, float damage) {
        if (bonus == Bonus.FLAME_EMPRESS && source.is(DamageTypeTags.IS_FIRE)) return damage * .4f;
        if (bonus == Bonus.SEA_EMPRESS && source.is(DamageTypes.DROWN)) return damage * .4f;
        if (bonus == Bonus.LIGHTNING_EMPRESS && source.is(DamageTypes.LIGHTNING_BOLT)) return damage * .5f;
        return damage;
    }

    static float magicDamageTaken(LivingEntity victim, String element, float damage) {
        if (!(victim instanceof ServerPlayer player)) return damage;
        var set = requipped(player);
        if (set == null) return damage;
        return switch (set.bonus()) {
            case FLAME_EMPRESS -> element.equals("fire") ? damage * .4f : damage;
            case SEA_EMPRESS -> element.equals("water") ? damage * .4f : damage;
            case LIGHTNING_EMPRESS -> element.equals("lightning") ? damage * .5f : damage;
            case NAKAGAMI -> damage * .85f;
            default -> damage;
        };
    }

    public static int magicPower(ServerPlayer player) {
        var set = requipped(player);
        return set == null ? 0 : switch (set.bonus()) {
            case HEAVENS_WHEEL -> 18;
            case MORNING_STAR, ARMADURA_FAIRY -> 14;
            default -> 0;
        };
    }

    public static int strength(ServerPlayer player) {
        var set = requipped(player);
        return set == null ? 0 : switch (set.bonus()) {
            case PURGATORY -> 20;
            case BLACK_WING -> 15;
            case THOUSAND_ARMS -> 10;
            default -> 0;
        };
    }

    static float spellDamage(ServerPlayer player, MoveDef move, float damage) {
        var set = requipped(player);
        if (set == null) return damage;
        return switch (set.bonus()) {
            case FLAME_EMPRESS -> move.element().equals("fire") ? damage * 1.2f : damage;
            case MORNING_STAR -> move.element().equals("light") ? damage * 1.15f : damage;
            case ATARAXIA -> move.shape() == MoveShape.BOLT ? damage * 1.12f : damage;
            case ARMADURA_FAIRY -> move.behavior().flag("item", false) ? damage * 1.1f : damage;
            default -> damage;
        };
    }

    static double spellReach(ServerPlayer player, MoveDef move, double reach) {
        if (!move.id().equals("arcaneguilds:giants_de_malevo_lance")) return reach;
        var set = requipped(player);
        return set != null && set.bonus() == Bonus.GIANTS
                ? Math.min(reach + 2, SpellReach.maxReach(move)) : reach;
    }

    static double reach(ServerPlayer player) {
        var set = requipped(player);
        return set == null ? 0 : switch (set.bonus()) {
            case GIANTS -> .85;
            case PIERCING -> .50;
            default -> 0;
        };
    }

    static float meleeDamage(ServerPlayer player, boolean finisher, float damage) {
        var set = requipped(player);
        if (set == null) return damage;
        return switch (set.bonus()) {
            case CLEAR_HEART -> finisher ? damage * 1.35f : damage;
            case BLACK_WING -> player.getDeltaMovement().y < -.15 && !player.onGround() ? damage * 1.2f : damage;
            default -> damage;
        };
    }

    static float combatDamage(Totals totals, boolean contact, float damage) {
        if (contact) {
            damage *= (float) (1 - totals.toughness() / (40 + totals.toughness()));
            if (totals.bonus() == Bonus.ADAMANTINE) damage *= .88f;
            if (totals.bonus() == Bonus.HEART_KREUZ) damage *= .95f;
        }
        if (totals.bonus() == Bonus.YUEN && !contact) damage *= .9f;
        return damage;
    }
}
