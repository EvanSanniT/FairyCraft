package com.arcaneguilds.magic.balance;

import com.arcaneguilds.magic.FormSlots;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.SpiritCompanions;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.KitCatalog;
import com.arcaneguilds.magic.kit.MagicRole;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Transformations and Celestial spirits for the duel bots (power balance step B7). A Take Over mage draws a soul and,
 * from Prestige I, takes its full form; a Celestial Spirit mage draws a key and, from Prestige I, its spirit fights
 * beside them. Spells that belong to a collected item are left out for every school alike. The numbers are the live ones, from the moves themselves and {@link SpiritCompanions}.
 */
public final class Allies {
    private Allies() {}

    /**
     * What a mage draws or turns into for one duel.
     *
     * @param partial   the soul's partial form, free while it is drawn, or null
     * @param full      the full transformation, or null before Prestige I
     * @param fullOwn   spells only that full form casts
     * @param spirits   the spirits that come out (one from Prestige I, two from Prestige III)
     */
    public record Draw(String id, MoveDef partial, MoveDef full, List<MoveDef> fullOwn,
                       List<Spirit> spirits) {
        /** Spells this pick adds that {@code foe} would not eat. */
        double worth(Fighter foe, String school) {
            var spells = new ArrayList<>(fullOwn);
            for (var s : spirits) spells.addAll(s.moves());
            return spells.stream().filter(m -> !eaten(foe, school, m)).mapToDouble(SparringSim::castDamage).max().orElse(0);
        }
    }

    /** One Celestial spirit: its key, moves, Mana a tick to keep its gate open and its mage's prestige. */
    public record Spirit(String key, List<MoveDef> moves, double drain, int prestige) {
        double health(double mageHealth) {
            return SpiritCompanions.maxHealth(prestige, mageHealth);
        }
    }

    static boolean eaten(Fighter foe, String school, MoveDef m) {
        return foe.lost() != null && !foe.lost().notFrom().contains(school) && foe.lost().elements().contains(m.element());
    }

    /** Everything this school's mages could draw or become at {@code setup}; empty for most schools. */
    public static List<Draw> of(KitCatalog catalog, SchoolDef school, Fighter.Setup setup) {
        var out = new ArrayList<Draw>();
        if (!setup.powerUps()) return out;
        boolean open = setup.prestige() >= 1;
        for (String id : school.fullForms()) {
            MoveDef full = catalog.move(id);
            if (full != null && setup.prestige() >= FormSlots.prestigeFor(full))
                out.add(new Draw(id, null, full, LoadoutRules.formSpells(catalog, full), List.of()));
        }
        var spirits = new ArrayList<Draw>();
        for (var e : school.arsenal()) {
            var own = itemSpells(catalog, e);
            if (e.isSoul()) {
                MoveDef full = open ? catalog.move(e.fullForm()) : null;
                out.add(new Draw(e.id(), catalog.move(e.form()), full,
                        full == null ? List.of() : LoadoutRules.formSpells(catalog, full), List.of()));
            } else if (e.id().contains(":key_") && !own.isEmpty()) {
                var moves = own.stream().filter(m -> !m.behavior().flag("mages_own", false)).sorted(java.util.Comparator.comparing(MoveDef::id)).toList();
                var spirit = new Spirit(e.id(), moves, SpiritCompanions.drain(e.rarity(), e.id()) / 20.0,
                        setup.prestige());
                spirits.add(new Draw(e.id(), null, null, List.of(), open ? List.of(spirit) : List.of()));
            }
        }
        out.addAll(spirits);
        return out;
    }

    private static List<MoveDef> itemSpells(KitCatalog catalog, ArsenalEntry item) {
        return catalog.moves().values().stream()
                .filter(m -> m.behavior().flag("item", false) && item.id().equals(m.form()))
                .sorted(java.util.Comparator.comparing(MoveDef::id)).toList();
    }

    /**
     * What the mage brings to this duel: the best of three random picks against {@code foe}, since nobody owns every
     * soul or key but nobody draws a useless one either. From Prestige III a second spirit joins the first.
     */
    static Draw pick(Fighter me, Fighter foe, Random rng) {
        if (me.draws().isEmpty()) return null;
        Draw best = null;
        for (int i = 0; i < 3; i++) {
            var d = me.draws().get(rng.nextInt(me.draws().size()));
            if (best == null || d.worth(foe, me.school()) > best.worth(foe, me.school())) best = d;
        }
        if (!best.spirits().isEmpty() && me.everyStat()) {
            var other = me.draws().get(rng.nextInt(me.draws().size()));
            if (!other.id().equals(best.id()))
                best = new Draw(best.id(), best.partial(), best.full(), best.fullOwn(),
                        List.of(best.spirits().getFirst(), other.spirits().getFirst()));
        }
        return best;
    }

    /** The four spells carried with {@code extra} available: an attack swaps in for an eaten or clearly weaker one. */
    static List<MoveDef> bar(List<MoveDef> loadout, List<MoveDef> extra, Fighter foe, String school) {
        var out = new ArrayList<>(loadout);
        for (MoveDef m : extra) {
            if (!SparringSim.isAttack(m) || eaten(foe, school, m)) continue;
            int worst = -1;
            double low = SparringSim.scoreOffense(m);
            for (int i = 0; i < out.size(); i++) {
                var have = out.get(i);
                if (!SparringSim.isAttack(have)) continue;
                double score = eaten(foe, school, have) ? -1 : SparringSim.scoreOffense(have);
                if (score < low) {
                    low = score;
                    worst = i;
                }
            }
            if (worst >= 0) out.set(worst, m);
        }
        return out;
    }

    /** How much more damage a mage deals in {@code form}, from the role the form gives. */
    static double roleDealt(String school, MoveDef form, int level) {
        return FairFights.formDial(form.id(), level) * attack(MagicRole.of(form.behavior().text("role", null))) / attack(MagicKits.role(school));
    }

    /** How much of the damage still lands in {@code form}, from the role the form gives. */
    static double roleTaken(String school, MoveDef form, int level) {
        var was = MagicKits.role(school);
        var now = MagicRole.of(form.behavior().text("role", null));
        double dial = FairFights.formDial(form.id(), level);
        if (now == null || now == MagicRole.NONE || now == was) return 1 / dial;
        return tank(school, now) / tank(school, was) / dial;
    }

    private static double attack(MagicRole role) {
        return role == MagicRole.ATTACKER ? MagicRole.ATTACK_BONUS : 1;
    }

    private static double tank(String school, MagicRole role) {
        return (role == MagicRole.TANK ? MagicRole.TANK_TAKEN : 1) * FairFights.pvpTaken(school, role);
    }
}
