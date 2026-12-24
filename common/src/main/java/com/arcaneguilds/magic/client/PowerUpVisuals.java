package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import com.arcaneguilds.magic.kit.MoveShape;
import com.arcaneguilds.magic.kit.PowerUpDef;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Shared visual metadata for the Forms cards, HUD and form tracks. */
final class PowerUpVisuals {
    private PowerUpVisuals() {}

    static int tint(PowerUpDef def, String school) {
        int edge = switch (school) {
            case "arcaneguilds:fire_god_slayer" -> 0xF3486B;
            case "arcaneguilds:lightning_god_slayer" -> 0xBB86F3;
            case "arcaneguilds:sky_god_slayer" -> 0x7CE6D0;
            default -> {
                var kit = MagicKits.active().schools().get(school);
                String element = kit == null || kit.lost() == null ? "" : kit.lost().element();
                yield switch (element) {
                    case "fire" -> 0xFF8525;
                    case "iron" -> 0xBBCADB;
                    case "wind" -> 0x9FE7C7;
                    case "light" -> 0xFFF4CF;
                    case "dark" -> 0x8551B7;
                    case "lightning" -> 0xFFC952;
                    case "poison" -> 0xA3CB50;
                    default -> MagicFx.school(school).primary;
                };
            }
        };
        return def.fx().tintOr(edge);
    }

    static ItemStack icon(PowerUpDef def) {
        return new ItemStack(switch (def.fx().preset()) {
            case "arcaneguilds:dragon_force" -> Items.PRISMARINE_SHARD;
            case "arcaneguilds:white_drive" -> Items.NETHER_QUARTZ_ORE;
            case "arcaneguilds:shadow_drive" -> Items.ECHO_SHARD;
            case "arcaneguilds:demonization" -> Items.PACKED_ICE;
            case "arcaneguilds:god_slayer_state" -> Items.BLAZE_POWDER;
            case "arcaneguilds:fire_dragon_king_mode" -> Items.MAGMA_CREAM;
            case "arcaneguilds:lightning_flame_mode" -> Items.FIRE_CHARGE;
            case "arcaneguilds:iron_shadow_mode" -> Items.RAW_IRON;
            case "arcaneguilds:white_shadow_mode" -> Items.AMETHYST_CLUSTER;
            case "arcaneguilds:star_dress" -> Items.NETHER_STAR;
            default -> Items.AMETHYST_SHARD;
        });
    }

    static Component title(String id, PowerUpDef def) {
        return Component.translatableWithFallback("powerup." + id.replace(':', '.'), def.title());
    }

    static MoveDef carrier(String id, String school, PowerUpDef def) {
        return new MoveDef(id, school, 0, MoveRole.DEFENSIVE, MoveShape.ARMOR, false,
                0, 0, 0, 0, 0, 0, 1, List.of(), null, def.title(),
                new MoveDef.Fx(def.fx().preset(), null, tint(def, school), null, false, null));
    }

    static List<Component> effects(PowerUpDef def) {
        var mods = def.mods();
        var list = new ArrayList<Component>();
        add(list, "damage", mods.damage());
        add(list, "speed", mods.speed());
        add(list, "roar_range", mods.roarRange());
        add(list, "demon_damage", mods.demonDamage());
        add(list, "ice_slow", mods.iceSlow());
        add(list, "defense_pierce", mods.defensePierce());
        if (mods.damageTaken() != 0) list.add(Component.translatable("powerup.arcaneguilds.mod.damage_taken",
                Math.round(mods.damageTaken() * 100)));
        if (mods.chainLightning()) list.add(Component.translatable("powerup.arcaneguilds.mod.chain_lightning"));
        if (mods.pierce()) list.add(Component.translatable("powerup.arcaneguilds.mod.pierce"));
        if (mods.shadowDive()) list.add(Component.translatable("powerup.arcaneguilds.mod.shadow_dive",
                ClientEvents.formKey()));
        if (mods.extraElement().equals("light")) list.add(Component.translatable("powerup.arcaneguilds.mod.extra_light"));
        return list;
    }

    private static void add(List<Component> list, String key, float value) {
        if (value > 0) list.add(Component.translatable("powerup.arcaneguilds.mod." + key, Math.round(value * 100)));
    }
}
