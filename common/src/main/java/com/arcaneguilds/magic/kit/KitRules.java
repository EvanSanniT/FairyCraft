package com.arcaneguilds.magic.kit;

import com.arcaneguilds.magic.progress.StatWeights;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The two-move kit rule and move engine validation (Step 1.2 + Step 2.1). A school that breaks it
 * is disabled with a clear log line; the server never crashes over bad data.
 */
public final class KitRules {
    private KitRules() {}

    /** Starter moves recharge in 1 second at most (Evan, 2026-12-07); Ethernano cost limits spam. */
    public static final int MAX_STARTER_COOLDOWN = 20;
    /** Step 2.16: the longest rookie cooldown a starter may carry until it reaches Level 3. */
    public static final int MAX_ROOKIE_COOLDOWN = 60;
    /** Evan (Dec 11): a starter flagged "long_cooldown" (hard to dodge or aim at) may cool down this long. */
    public static final int MAX_LONG_STARTER_COOLDOWN = 60;

    /** A stat at the top weight that is not one of the role's lead stats, or null when the top fits. */
    static String offRoleTopStat(MagicRole role, StatWeights w) {
        double max = w.max();
        for (var st : com.arcaneguilds.magic.progress.Stat.values())
            if (Math.abs(w.get(st) - max) <= 1e-9 && !role.leadStats.contains(st)) return st.id;
        return null;
    }

    /** Every way the school breaks the rule, in plain words; empty when it passes. */
    public static List<String> validate(SchoolDef school, Map<String, MoveDef> moves) {
        List<String> problems = new ArrayList<>();
        if (school.path() == null) problems.add("path must be caster, holder, transformation or misc");
        // Step 2.8: a magic's fastest-growing stat fits its role (shipped schools all name a role: KitRulesTest).
        if (school.role() != MagicRole.NONE && school.statWeights() != StatWeights.BALANCED) {
            String off = offRoleTopStat(school.role(), school.statWeights());
            if (off != null)
                problems.add("a " + school.role().id() + " should grow " + school.role().leadStats
                        + " fastest, but " + off + " is tied for or holds the top stat weight");
        }
        var ids = school.starterMoves();
        if (ids.size() != 2) problems.add("needs exactly 2 starter moves, has " + ids.size());
        int rainbowCount = 0;
        for (int i = 0; i < ids.size(); i++) {
            MoveDef m = moves.get(ids.get(i));
            if (m == null) {
                if (!(school.wip() && school.lostMagic())) problems.add("starter " + ids.get(i) + " is not a known move");
                continue;
            }
            int slot = i + 1;
            if (m.slot() != slot) problems.add(m.id() + " is listed in slot " + slot + " but says slot " + m.slot());
            if (!school.id().equals(m.school())) problems.add(m.id() + " belongs to " + m.school());
            if (slot == 1 && (m.role() != MoveRole.SINGLE_TARGET || m.maxTargets() != 1))
                problems.add(m.id() + " in slot 1 must be single_target with max_targets 1");
            if (slot == 2) {
                boolean aoe = m.role() == MoveRole.AOE && m.maxTargets() >= 3 && m.radius() > 0;
                boolean guard = m.role() == MoveRole.DEFENSIVE && m.shape() != null && m.shape().defensive();
                if (!aoe && !guard)
                    problems.add(m.id() + " in slot 2 must be aoe (max_targets >= 3 and a radius or width) "
                            + "or defensive (shield, wall or armor)");
            }
            // Evan (Dec 11): moves that are hard to dodge or hard to aim at (Teleport) and the too-strong Requip
            // starters carry a real cooldown: "long_cooldown": true allows up to 3 s.
            int maxCd = m.behavior().flag("long_cooldown", false) ? MAX_LONG_STARTER_COOLDOWN : MAX_STARTER_COOLDOWN;
            if (m.cooldownTicks() > maxCd)
                problems.add(m.id() + " cooldown must be at most " + maxCd + " ticks for a starter move");
            // Step 2.16 (playtest, Dec 10): a starter that felt too strong may carry a longer rookie cooldown
            // until move Level 3, but never more than 3 s, and its grown cooldown stays the 1 s maximum.
            int rookieCd = m.behavior().integer("rookie_cooldown_ticks", 0);
            if (rookieCd != 0 && (rookieCd <= m.cooldownTicks() || rookieCd > MAX_ROOKIE_COOLDOWN))
                problems.add(m.id() + " rookie_cooldown_ticks must be longer than its cooldown and at most "
                        + MAX_ROOKIE_COOLDOWN + " ticks (3 s)");
            double rookieDmg = m.behavior().num("rookie_damage_mult", 1.0);
            if (rookieDmg < 0.5 || rookieDmg > 1.0)
                problems.add(m.id() + " rookie_damage_mult must be between 0.5 and 1");
            double turn = m.behavior().num("rookie_turn", 1.0);
            if (turn < 0 || turn > 1) problems.add(m.id() + " rookie_turn must be between 0 and 1");
            if (school.path() == SchoolDef.Path.HOLDER && !m.needsItem() && !school.itemsOnly())
                problems.add(m.id() + " is a Holder move and must name requires_item");
            if (school.path() == SchoolDef.Path.CASTER && m.needsItem())
                problems.add(m.id() + " is a Caster move and must not need an item");
            if (school.path() == SchoolDef.Path.TRANSFORMATION && (m.form() == null || m.form().isEmpty()))
                problems.add(m.id() + " is a Transformation move and must name a form");
            validateEngineFields(m, problems);
            if (m.fx().rainbow()) rainbowCount++;
        }
        if (ids.size() == 2 && ids.get(0).equals(ids.get(1))) problems.add("the two starters are the same move");
        for (String id : school.poolMoves()) {
            MoveDef m = moves.get(id);
            if (m == null) {
                if (!(school.wip() && school.lostMagic())) problems.add("pool move " + id + " is not a known move");
                continue;
            }
            if (!school.id().equals(m.school())) problems.add("pool move " + id + " belongs to " + m.school());
            if (ids.contains(id)) problems.add("pool move " + id + " is also a starter");
            validateEngineFields(m, problems);
            if (m.fx().rainbow()) rainbowCount++;
        }
        for (var g : school.grows().entrySet()) {
            if (!school.poolMoves().contains(g.getKey()))
                problems.add("grown move " + g.getKey() + " is not in the pool");
            if (!ids.contains(g.getValue()) && !school.poolMoves().contains(g.getValue()))
                problems.add(g.getKey() + " grows from " + g.getValue() + ", which is not a move of " + school.id());
            if (g.getKey().equals(g.getValue())) problems.add(g.getKey() + " grows from itself");
        }
        // Step 2.9: Arsenal entries that teach moves or forms name moves of this magic.
        for (var e : school.arsenal()) {
            if (e.weapon() != null) {
                if (!e.weapon().kind().school().equals(school.id()))
                    problems.add(e.id() + " has a weapon kind that does not belong to " + school.id());
                String art = e.weapon().art(), signature = e.weapon().signature();
                if (!art.isEmpty() && !weaponSpell(moves.get(art), school, e, true))
                    problems.add(e.id() + " has an invalid Weapon Art " + art);
                if (!signature.isEmpty() && (e.rarity() != ArsenalEntry.Rarity.LEGENDARY
                        || !weaponSpell(moves.get(signature), school, e, false) || signature.equals(art)))
                    problems.add(e.id() + " has an invalid weapon signature " + signature);
            }
            var taught = new ArrayList<String>(e.moves());
            taught.addAll(e.fullMoves());
            for (String id : taught)
                if (!school.poolMoves().contains(id) && !school.starterMoves().contains(id))
                    problems.add("Arsenal entry " + e.id() + " teaches " + id + ", which is not in the pool");
            for (String f : new String[] {e.form(), e.fullForm()}) {
                if (f.isEmpty()) continue;
                MoveDef fm = moves.get(f);
                if (fm == null || !school.id().equals(fm.school())
                        || !"arcaneguilds:form".equals(fm.behavior().type()))
                    problems.add("Arsenal entry " + e.id() + " unlocks " + f + ", which is not a form of " + school.id());
                else if (f.equals(e.fullForm()) != fm.behavior().flag("full", false))
                    problems.add("Arsenal entry " + e.id() + ": " + f + (f.equals(e.fullForm())
                            ? " is not a full transformation" : " is a full transformation; use full_form"));
            }
        }
        // Step 2.10: full transformations are held forms of this magic marked "full", never starters or pool.
        for (String id : school.fullForms()) {
            MoveDef fm = moves.get(id);
            if (fm == null || !school.id().equals(fm.school()) || !"arcaneguilds:form".equals(fm.behavior().type())
                    || !fm.behavior().flag("persist", true) || !fm.behavior().flag("full", false))
                problems.add(id + " is listed in full_forms of " + school.id() + " but is not a full held form of it");
            else if (school.starterMoves().contains(id) || school.poolMoves().contains(id))
                problems.add(id + " is a full transformation; it can't also be a slot move");
        }
        // Step 2.11: a full-form spell ("form_only") names the form key of one of this magic's full
        // transformations (its own list or an Arsenal soul's full form), and is never a starter.
        var fullKeys = new java.util.HashSet<String>();
        var fullIds = new ArrayList<String>(school.fullForms());
        for (var e : school.arsenal()) if (!e.fullForm().isEmpty()) fullIds.add(e.fullForm());
        for (String id : fullIds) {
            MoveDef fm = moves.get(id);
            if (fm != null) fullKeys.add(fm.form() != null && !fm.form().isEmpty() ? fm.form() : fm.id());
        }
        for (MoveDef m : moves.values()) {
            if (!school.id().equals(m.school()) || !m.behavior().flag("form_only", false)) continue;
            if (m.behavior().flag("item", false)) {
                // Step 2.14: an item spell names the Arsenal entry (key, armour, gun, card) it belongs to.
                if (m.behavior().flag("weapon_art", false) && (m.form() == null || m.form().isEmpty())) {
                    if (m.slot() != 0 || m.cost() != 15 || m.cooldownTicks() != 120)
                        problems.add(m.id() + " shared Weapon Art requires a dedicated slot, 15 Mana and 120 ticks");
                } else if (m.form() == null || school.arsenalEntry(m.form()) == null)
                    problems.add(m.id() + " is an item spell but " + m.form() + " is not an Arsenal item of " + school.id());
            } else if (m.form() == null || !fullKeys.contains(m.form()))
                problems.add(m.id() + " is a full-form spell but " + m.form() + " is not a full transformation of " + school.id());
            if (school.starterMoves().contains(m.id()) && !school.itemsOnly())
                problems.add(m.id() + " is a full-form spell; it can't be a starter");
            validateEngineFields(m, problems);
        }
        if (school.itemsOnly()) itemsOnly(school, moves, problems);
        if (rainbowCount > 1)
            problems.add(school.id() + " has " + rainbowCount + " rainbow moves; at most one signature move may be rainbow");
        if (!school.arsenalTarget().isEmpty()) {
            var counts = new java.util.EnumMap<ArsenalEntry.Rarity, Integer>(ArsenalEntry.Rarity.class);
            for (var e : school.arsenal()) counts.merge(e.rarity(), 1, Integer::sum);
            for (var r : ArsenalEntry.Rarity.values()) {
                int want = school.arsenalTarget().getOrDefault(r, 0);
                int got = counts.getOrDefault(r, 0);
                if (got != want)
                    problems.add(school.id() + " arsenal needs " + want + " " + r.label + " entries, has " + got);
            }
        }
        for (String id : school.movementMoves()) {
            MoveDef mm = moves.get(id);
            if (mm == null || !school.id().equals(mm.school()) || mm.slot() != 0
                    || mm.damage() != 0 || !mm.behavior().flag("dodge", false)) {
                problems.add(id + " in movement_moves of " + school.id()
                        + " must be a zero-damage dodge move of this school at slot 0");
            } else if (ids.contains(id) || school.poolMoves().contains(id)) {
                problems.add(id + " is a movement spell; it stays outside starter_moves and pool_moves");
            } else {
                validateEngineFields(mm, problems);
            }
        }
        return problems;
    }

    /** Holder items: every spell but the dodges sits on an item of the school, and the first items are on its list. */
    private static void itemsOnly(SchoolDef school, Map<String, MoveDef> moves, List<String> problems) {
        for (String id : school.startItems())
            if (school.arsenalEntry(id) == null) problems.add("start item " + id + " is not an Arsenal item of " + school.id());
        for (String id : school.starterMoves()) {
            MoveDef m = moves.get(id);
            if (m != null && !school.startItems().contains(m.form()))
                problems.add(id + " is a starter, so it must belong to a start item");
        }
        for (MoveDef m : moves.values()) {
            if (!school.id().equals(m.school()) || school.movementMoves().contains(m.id())
                    || m.behavior().flag("weapon_art", false)) continue;
            if (!m.behavior().flag("item", false)) problems.add(m.id() + " belongs to no item");
            else if (m.needsItem()) problems.add(m.id() + " casts from its own item and must not name requires_item");
        }
    }

    private static boolean weaponSpell(MoveDef move, SchoolDef school, ArsenalEntry entry, boolean art) {
        return move != null && move.school().equals(school.id()) && move.behavior().flag("item", false)
                && move.behavior().flag("form_only", false) && (entry.id().equals(move.form())
                || art && (move.form() == null || move.form().isEmpty()) && move.behavior().flag("weapon_art", false));
    }

    private static void validateEngineFields(MoveDef m, List<String> problems) {
        if (!m.behavior().isPresent())
            problems.add(m.id() + " is missing behavior.type");
        else if (!KnownBehaviors.isKnown(m.behavior().type()))
            problems.add(m.id() + " has unknown behavior \"" + m.behavior().type() + "\"");
        if (!m.fx().hasPreset())
            problems.add(m.id() + " is missing fx.preset");
        else if (!KnownFxPresets.isKnown(m.fx().preset()))
            problems.add(m.id() + " has unknown fx preset \"" + m.fx().preset() + "\"");
        if (!Elements.isValidElement(m.element()))
            problems.add(m.id() + " has unknown element \"" + m.element() + "\"");
        if (!Elements.isValidDamageType(m.damageType()))
            problems.add(m.id() + " has unknown damage_type \"" + m.damageType() + "\"");
        if (m.fx().rainbow() && !m.signature())
            problems.add(m.id() + " uses rainbow tint without being marked signature");
    }
}
