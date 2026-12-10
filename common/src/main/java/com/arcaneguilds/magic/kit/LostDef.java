package com.arcaneguilds.magic.kit;

import java.util.List;
import java.util.Set;

/** Server-side rules for one Lost school, loaded with its kit on data reload. */
public record LostDef(String family, String element, Set<Integer> generations, String mealType, int mana,
                      int mealCooldown, String slays, double slayBonus, List<String> damageTags,
                      List<String> elements, List<String> effects, List<String> notFrom) {
    public boolean slayer() { return !family.equals("other"); }
    public boolean acceptsGeneration(int gen) { return generations.isEmpty() ? gen == 0 : generations.contains(gen); }
}
