package com.arcaneguilds.magic;

import java.util.Locale;
import net.minecraft.network.chat.Component;

public record SpellSpec(int mana, int cooldown, int windup) {
    public static String key(MagicType type, Element element, int slot) {
        return "kit." + Spells.spellKey(element, slot) + "." + type.name().toLowerCase(Locale.ROOT);
    }

    public Component timing() {
        Component basic = Component.translatable("spell.arcaneguilds.timing", mana, seconds(cooldown));
        return windup == 0 ? basic : basic.copy().append(Component.translatable("spell.arcaneguilds.windup", seconds(windup)));
    }

    private static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.2f", ticks / 20.0).replaceFirst("0+$", "").replaceFirst("[.]$", "");
    }

    public static SpellSpec of(MagicType type, Element element, int slot) {
        boolean holder = type == MagicType.HOLDER;
        return switch (element) {
            case FIRE -> slot == 0 ? new SpellSpec(holder ? 17 : 12, holder ? 20 : 14, 0)
                : new SpellSpec(holder ? 30 : 25, holder ? 110 : 85, holder ? 8 : 0);
            case WATER -> slot == 0 ? new SpellSpec(holder ? 14 : 10, holder ? 20 : 14, 0)
                : new SpellSpec(holder ? 37 : 32, holder ? 200 : 160, holder ? 8 : 0);
            case WIND -> slot == 0 ? new SpellSpec(holder ? 16 : 14, holder ? 22 : 20, 0)
                : new SpellSpec(holder ? 27 : 20, holder ? 150 : 100, holder ? 8 : 0);
            case EARTH -> slot == 0 ? new SpellSpec(holder ? 21 : 15, holder ? 34 : 26, 0)
                : new SpellSpec(holder ? 34 : 27, holder ? 280 : 220, 0);
            case LIGHTNING -> slot == 0 ? new SpellSpec(holder ? 29 : 23, holder ? 68 : 48, 0)
                : new SpellSpec(holder ? 23 : 16, holder ? 104 : 65, holder ? 8 : 0);
            case ICE -> slot == 0 ? new SpellSpec(holder ? 17 : 12, holder ? 23 : 15, 0)
                : new SpellSpec(holder ? 30 : 24, holder ? 240 : 200, holder ? 12 : 0);
            case NONE -> throw new IllegalArgumentException("A spell requires an element");
        };
    }
}
