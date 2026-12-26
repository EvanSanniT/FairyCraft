package com.arcaneguilds.magic;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;

/** Fixture setup shared by the dedicated release sweep and the integrated client recording. */
public final class SpellPlaytest {
    private SpellPlaytest() {}

    /** Prepare the equipment and prerequisite state, then return ticks before the requested cast. */
    public static int prepare(ServerPlayer mage, MoveDef move) {
        var catalog = MagicKits.active();
        var data = Casting.state(mage);
        var item = ItemKits.owner(catalog, move);
        if (item == null && move.behavior().flag("weapon_art", false)) item = weaponArtOwner(catalog, move);
        String itemId = item == null ? move.behavior().text("drawn_key", "") : item.id();
        if (!itemId.isEmpty()) {
            data.setCollection(new MagicData.Collection(Map.of(), List.of(itemId)));
            Casting.input(mage, "item");
        }
        equipFocus(mage, move);
        int lead = 5;
        String formKey = LoadoutRules.isFormOnly(move) && !ItemKits.isItemSpell(move)
                ? move.form() : move.behavior().text("required_form", "");
        if (!formKey.isEmpty()) {
            MoveDef form = catalog.moves().values().stream()
                    .filter(m -> m.school().equals(move.school()) && FormSlots.isHeldForm(m))
                    .filter(m -> formKey.equals(m.id()) || formKey.equals(LoadoutRules.formKey(m)))
                    .sorted(java.util.Comparator.<MoveDef, Boolean>comparing(m -> formKey.equals(m.id())).reversed()
                            .thenComparing(java.util.Comparator.comparing(FormSlots::isFullForm).reversed())
                            .thenComparing(MoveDef::id))
                    .findFirst().orElse(null);
            if (form != null) {
                equipFocus(mage, form);
                // Finishers may require a particular partial form. Prefer an exact id over a shared form key.
                Casting.castPoolForTest(mage, form);
                lead = Math.max(lead, form.windupTicks() + MagicData.CAST_GAP + 2);
            }
        }
        for (var power : catalog.powerUps().entrySet()) {
            if (power.getValue().spells().contains(move.id())) {
                data.setLost(data.lost().withPowerUp(data.lost().equippedPowerup(), 0));
                PowerUps.unlock(mage, power.getKey());
                PowerUps.equip(mage, power.getKey());
                PowerUps.toggle(mage);
                lead = Math.max(lead, PowerUps.ERUPT_TICKS + 5);
                break;
            }
        }
        return lead;
    }

    /** The spell in the first slot once this power-up is on, so a dummy can stand where that spell reaches. */
    public static MoveDef firstPowered(ServerPlayer mage, String powerUp) {
        var spirit = StarDress.is(powerUp) ? SpiritCompanions.moves(StarDress.key(StarDress.sign(powerUp))) : List.<MoveDef>of();
        if (!spirit.isEmpty()) return spirit.getFirst();
        var bar = LoadoutRules.active(MagicKits.active(), Casting.state(mage));
        return bar.isEmpty() ? null : bar.getFirst();
    }

    /** Star Dress needs the sign's key and star mark: hand both over, as a mage who won them would have. */
    public static void readyFor(ServerPlayer mage, String powerUp) {
        if (!StarDress.is(powerUp)) return;
        String sign = StarDress.sign(powerUp);
        Casting.state(mage).setCollection(new MagicData.Collection(Map.of(), List.of(StarDress.key(sign))));
        com.arcaneguilds.world.spirit.ZodiacIsles.award(mage, com.arcaneguilds.world.spirit.ZodiacRules.IDS.indexOf(sign));
    }

    /** Exercise the actual input route when the move is on the current bar. */
    public static void cast(ServerPlayer mage, MoveDef move) {
        equipFocus(mage, move);
        var data = Casting.state(mage);
        for (int slot = 1; slot <= 4; slot++) {
            if (move.equals(Casting.slotDef(mage, data, slot))) {
                Casting.input(mage, "start" + slot);
                return;
            }
        }
        if (move.behavior().flag("dodge", false)) {
            var school = MagicKits.active().schools().get(move.school());
            int index = school == null ? -1 : school.movementMoves().indexOf(move.id());
            if (index >= 0 && index < 2) {
                Casting.input(mage, "dodge" + (index + 1), "forward");
                return;
            }
        }
        if (move.behavior().flag("weapon_art", false)) {
            Casting.input(mage, "weapon_art");
            return;
        }
        if (FormSlots.isFullForm(move) && Casting.drawnSoul(mage, data) != null) {
            Casting.input(mage, "exit");
            return;
        }
        Casting.castPoolForTest(mage, move);
    }

    /** True when Memory Copy can hold {@code move}. */
    public static boolean copyable(MoveDef move) {
        return Casting.copies(move);
    }

    /** Has the Memory Make mage take {@code move} as if a foe had just hit them with it, then throw it back. */
    public static void copy(ServerPlayer mage, MoveDef move) {
        Casting.copyForTest(mage, move);
    }

    private static ArsenalEntry weaponArtOwner(KitCatalog catalog, MoveDef move) {
        var own = catalog.schools().get(move.school());
        if (own != null) {
            for (var entry : own.arsenal()) if (move.equals(WeaponArts.art(entry))) return entry;
        }
        for (var school : catalog.enabled().values()) {
            for (var entry : school.arsenal()) if (move.equals(WeaponArts.art(entry))) return entry;
        }
        return null;
    }

    public static void equipFocus(ServerPlayer mage, MoveDef move) {
        var catalog = MagicKits.active();
        var data = Casting.state(mage);
        var owner = HolderItems.linked(catalog, data) ? ItemKits.owner(catalog, move) : null;
        if (owner != null) {
            holdItem(mage, data, owner, move);
            return;
        }
        var inventory = mage.getInventory();
        for (String path : move.focusPaths()) {
            var item = ModRegistry.FOCI.get(path);
            if (item == null) continue;
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (!inventory.getItem(slot).is(item.get())) continue;
                var old = inventory.getItem(inventory.selected);
                inventory.setItem(inventory.selected, inventory.getItem(slot));
                inventory.setItem(slot, old);
                return;
            }
        }
    }

    /** Puts {@code move} first on the bar of the item it lives on, and that item in hand. */
    private static void holdItem(ServerPlayer mage, MagicData data, ArsenalEntry item, MoveDef move) {
        var shelf = new java.util.ArrayList<>(data.collection().arsenal());
        if (!shelf.contains(item.id())) shelf.add(item.id());
        data.setCollection(data.collection().withArsenal(shelf));
        var learned = new java.util.ArrayList<>(data.loadout().learned());
        if (!learned.contains(move.id())) learned.add(move.id());
        data.setLoadout(data.loadout().withLearned(learned).withFormSlots(item.id(), java.util.List.of(move.id())));
        if (!item.id().equals(Casting.drawnItem(mage))) Casting.draw(mage, item.id());
    }

    public static int observeTicks(MoveDef move) {
        var b = move.behavior();
        int linger = Math.max(b.integer("duration_ticks", 0), b.integer("delay_ticks", 0)
                + b.integer("waves", 1) * b.integer("wave_interval_ticks", 4));
        linger = Math.max(linger, b.integer("follow_up_delay", 0) + b.integer("combo_hits", 1) * b.integer("combo_gap", 2));
        return Math.max(44, linger + 12) + move.windupTicks() + (move.charge() ? IceGuard.CHARGE_TICKS + 1 : 0);
    }

    public static double targetDistance(MoveDef move) {
        var b = move.behavior();
        if (move.range() <= 0 || b.flag("centered_on_caster", false)
                || KnownBehaviors.FORM.equals(b.type()) && b.flag("persist", true))
            return Math.max(1.4, Math.min(2.5, Math.max(move.radius(), b.num("area_radius", 0)) * 0.7));
        return Math.clamp(move.range() * 0.65, 1.4, 6);
    }
}
