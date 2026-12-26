package com.arcaneguilds.magic.kit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every loaded move and school, plus which schools passed the kit rule. Built once per data load,
 * then read only. A school that fails is left out of {@link #enabled()} and reported in
 * {@link #problems()}, unless it is a {@link SchoolDef#legacyKit() legacy kit}, which stays enabled
 * with its problems reported as warnings.
 */
public final class KitCatalog {
    private final Map<String, MoveDef> moves;
    private final Map<String, SchoolDef> schools;
    private final Map<String, PowerUpDef> powerUps;
    private final Map<String, List<MoveDef>> byForm = new java.util.HashMap<>();
    private final Map<String, SchoolDef> enabled = new LinkedHashMap<>();
    private final List<String> problems = new ArrayList<>(), warnings = new ArrayList<>();

    public KitCatalog(Map<String, MoveDef> moves, Map<String, SchoolDef> schools, List<String> loadErrors) {
        this(moves, schools, Map.of(), loadErrors);
    }

    public KitCatalog(Map<String, MoveDef> moves, Map<String, SchoolDef> schools,
                      Map<String, PowerUpDef> powerUps, List<String> loadErrors) {
        this.powerUps = Collections.unmodifiableMap(new LinkedHashMap<>(powerUps));
        this.moves = Collections.unmodifiableMap(new LinkedHashMap<>(moves));
        this.schools = Collections.unmodifiableMap(new LinkedHashMap<>(schools));
        for (var m : this.moves.values())
            if (m.form() != null && !m.form().isEmpty()) byForm.computeIfAbsent(m.form(), k -> new ArrayList<>()).add(m);
        problems.addAll(loadErrors);
        for (var s : schools.values()) {
            var found = KitRules.validate(s, moves);
            if (found.isEmpty()) enabled.put(s.id(), s);
            else if (s.legacyKit()) {
                enabled.put(s.id(), s);
                found.forEach(p -> warnings.add(s.id() + " (legacy kit): " + p));
            } else found.forEach(p -> problems.add(s.id() + " disabled: " + p));
        }
    }

    public static KitCatalog empty() {
        return new KitCatalog(Map.of(), Map.of(), List.of());
    }

    public Map<String, MoveDef> moves() {
        return moves;
    }

    public Map<String, SchoolDef> schools() {
        return schools;
    }

    public Map<String, PowerUpDef> powerUps() { return powerUps; }

    public Map<String, SchoolDef> enabled() {
        return Collections.unmodifiableMap(enabled);
    }

    public MoveDef move(String id) {
        return moves.get(id);
    }

    /** The moves whose {@code "form"} is this transformation or Arsenal item, without a walk over the whole catalog. */
    public List<MoveDef> movesOfForm(String form) {
        return form == null ? List.of() : Collections.unmodifiableList(byForm.getOrDefault(form, List.of()));
    }

    public boolean isEnabled(String schoolId) {
        return enabled.containsKey(schoolId);
    }

    /** The school's move in slot 1 or 2, or null when the slot is empty or the school is disabled. */
    public MoveDef starter(String schoolId, int slot) {
        SchoolDef s = enabled.get(schoolId);
        if (s == null) return null;
        for (String id : s.starterMoves()) {
            MoveDef m = moves.get(id);
            if (m != null && m.slot() == slot) return m;
        }
        return null;
    }

    public List<String> problems() {
        return Collections.unmodifiableList(problems);
    }

    public List<String> warnings() {
        return Collections.unmodifiableList(warnings);
    }
}
