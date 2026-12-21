# Step 3.9a item data. Run on clean resources, then run items39b.py (it appends the key spells to kit/ItemLooks).
import json, os, sys, collections
from spell_audit_fixes import apply_spell_fix
ROOT = sys.argv[1]
MOVES = os.path.join(ROOT, 'common/src/main/resources/data/arcaneguilds/magic/moves')
SCHOOLS = os.path.join(ROOT, 'common/src/main/resources/data/arcaneguilds/magic/schools')
RAR = {'rare': 1.0, 'epic': 1.12, 'legendary': 1.25}
ART = {'sword': 'arcaneguilds:weapon_dash_slash', 'spear': 'arcaneguilds:weapon_lunge', 'axe': 'arcaneguilds:weapon_cleave',
       'hammer': 'arcaneguilds:weapon_slam', 'pistol': 'arcaneguilds:weapon_fan_shot', 'rifle': 'arcaneguilds:weapon_charged_shot'}
SEAL = {'sword_magic': 'sword_magic', 'guns_magic': 'guns_magic', 'card_magic': 'card_magic'}

# Spell kinds: (role, shape, behavior, preset, cast type, windup, cost, cd, dmg, range, radius, targets)
K = {
 'lane':    ('single_target', 'lane',  {'type': 'arcaneguilds:lane', 'width': 0.8, 'pierce': True}, 'arcaneguilds:photon_slicer', 10, 12, 40, 14, 18, 0.8, 3),
 'gunlane': ('single_target', 'lane',  {'type': 'arcaneguilds:lane', 'width': 0.5, 'pierce': True}, 'arcaneguilds:rifle_pierce_shot', 8, 11, 30, 13, 24, 0.5, 3),
 'volley':  ('aoe', 'bolt', {'type': 'arcaneguilds:projectile', 'count': 6, 'spread_rad': 0.3, 'speed': 2.0, 'width': 0.35, 'duration_ticks': 12}, 'arcaneguilds:heavens_wheel_sword_storm', 8, 12, 40, 8, 16, 0, 6),
 'cards':   ('aoe', 'bolt', {'type': 'arcaneguilds:projectile', 'count': 6, 'spread_rad': 0.3, 'speed': 2.0, 'width': 0.4, 'duration_ticks': 12}, 'arcaneguilds:card_storm', 8, 10, 20, 8, 22, 0, 6),
 'spray':   ('aoe', 'bolt', {'type': 'arcaneguilds:projectile', 'count': 5, 'spread_rad': 0.35, 'speed': 2.4, 'width': 0.3, 'duration_ticks': 10}, 'arcaneguilds:revolvers_ricochet', 8, 10, 20, 7, 16, 0, 5),
 'shot':    ('single_target', 'bolt', {'type': 'arcaneguilds:projectile', 'speed': 2.6, 'width': 0.35}, 'arcaneguilds:homing_shot', 6, 9, 20, 12, 24, 0, 1),
 'seek':    ('single_target', 'bolt', {'type': 'arcaneguilds:projectile', 'speed': 2.2, 'width': 0.35, 'homing': True, 'require_target': True, 'max_homing_ticks': 14, 'per_tick_fx': True}, 'arcaneguilds:target_lock', 8, 11, 30, 13, 24, 0, 1),
 'delay':   ('aoe', 'burst', {'type': 'arcaneguilds:delayed_burst', 'delay_ticks': 12, 'duration_ticks': 24}, 'arcaneguilds:card_summon_lightning', 6, 11, 30, 13, 14, 3.5, 6),
 'burst':   ('aoe', 'burst', {'type': 'arcaneguilds:burst', 'area_radius': 4.0, 'knockback': 0.3, 'vertical_push': 0.1, 'duration_ticks': 14}, 'arcaneguilds:lion_brilliance', 8, 11, 30, 9, 0, 4.0, 8),
 'dash':    ('single_target', 'strike', {'type': 'arcaneguilds:dash', 'width': 0.7, 'stop_offset': 1.3}, 'arcaneguilds:regulus_impact', 6, 11, 40, 14, 12, 0, 1),
 'bind':    ('single_target', 'strike', {'type': 'arcaneguilds:bind', 'duration_ticks': 30, 'interval_ticks': 15, 'width': 0.7, 'pin': True, 'reset_immunity': True}, 'arcaneguilds:card_lovers', 6, 11, 40, 4, 18, 0, 1),
 'rain':    ('aoe', 'rain', {'type': 'arcaneguilds:rain', 'waves': 3, 'wave_interval_ticks': 4, 'reset_immunity': True, 'fx_height': 7}, 'arcaneguilds:maguilty_rays', 8, 12, 40, 11, 16, 3.0, 5),
 'wall':    ('defensive', 'wall', {'type': 'arcaneguilds:wall', 'kind': 'rock_wall', 'hits': 0}, 'arcaneguilds:wool_wall', 16, 9, 60, 0, 0, 1.6, 1),
 'shield':  ('defensive', 'shield', {'type': 'arcaneguilds:shield', 'hits': 1}, 'arcaneguilds:dark_ecriture_reflection', 16, 9, 60, 0, 0, 1.6, 1),
 'aura':    ('defensive', 'armor', {'type': 'arcaneguilds:aura', 'duration_ticks': 80}, 'arcaneguilds:storm_mail', 5, 8, 120, 0, 0, 0, 0),
}

def spell(key, title, school, item, rarity, kind, tint, element, dtype='magic', extra=None, canon=False, character='', tweak=None):
    role, shape, beh, preset, windup, cost, cd, dmg, rng, rad, tg = K[kind]
    beh = dict(beh); beh.update(extra or {}); beh['form_only'] = True; beh['item'] = True
    t = tweak or {}
    d = collections.OrderedDict()
    d['title'] = title; d['school'] = 'arcaneguilds:' + school; SLOTS['arcaneguilds:' + item] += 1; d['slot'] = SLOTS['arcaneguilds:' + item]; d['role'] = role; d['shape'] = shape
    d['cast'] = {'type': 'charge' if kind in ('wall', 'shield') else 'instant', 'windup_ticks': t.get('windup', windup)}
    d['cost'] = t.get('cost', cost); d['cooldown_ticks'] = t.get('cd', cd)
    d['damage'] = round(t.get('dmg', dmg) * RAR[rarity]) if dmg else 0
    d['range'] = t.get('range', rng); d['radius'] = t.get('radius', rad); d['max_targets'] = t.get('targets', tg)
    d['form'] = 'arcaneguilds:' + item
    d['behavior'] = beh
    base = t.get('preset', preset)
    if base != 'arcaneguilds:' + key: LOOKS['arcaneguilds:' + key] = base
    d['fx'] = {'preset': 'arcaneguilds:' + key, 'seal': SEAL[school], 'tint': tint}
    d['element'] = element; d['damage_type'] = dtype
    d['source'] = {'character': character, 'canon': canon}
    path = os.path.join(MOVES, key + '.json')
    apply_spell_fix(key, d)
    with open(path, 'w') as f: f.write(json.dumps(d, indent=2, ensure_ascii=False) + '\n')
    return 'arcaneguilds:' + key

ITEMS = collections.defaultdict(list)
# Slot = the spell's place in its item's kit (sort order in ItemKits.spells): spells already on main keep theirs.
SLOTS = collections.Counter(json.load(open(os.path.join(MOVES, f))).get('form', '') for f in os.listdir(MOVES))
LOOKS = collections.OrderedDict()
def item(school, iid, title, rarity, source, icon, kind=None, spells=(), signature=None):
    e = collections.OrderedDict(); e['id'] = 'arcaneguilds:' + iid; e['title'] = title; e['rarity'] = rarity; e['source'] = source; e['icon'] = icon
    if kind:
        e['weapon'] = {'kind': kind, 'art': ART[kind] if rarity in ('epic', 'legendary') else '', 'signature': signature or ''}
    ITEMS[school].append(e)

S, G, C = 'sword_magic', 'guns_magic', 'card_magic'
E = 'Erza Scarlet'
# ---------- Requip ----------
item(S, 'armor_black_wing', 'Black Wing Armor', 'rare', "Erza's winged armour", 'minecraft:netherite_chestplate', 'sword')
spell('armor_black_wing_moon_flash', 'Black Wing: Full Moon Flash', S, 'armor_black_wing', 'rare', 'dash', '#3B2E52', 'dark', 'physical', canon=True, character=E)
spell('black_wing_dive', 'Black Wing: Dive', S, 'armor_black_wing', 'rare', 'delay', '#4A3A6A', 'dark', 'physical', character=E, tweak={'range': 10, 'radius': 2.5, 'targets': 4})
item(S, 'armor_flame_empress', 'Flame Empress Armor', 'rare', "Erza's fire-proof armour", 'minecraft:golden_chestplate', 'sword')
spell('flame_empress_blaze_cleave', 'Flame Empress: Blaze Cleave', S, 'armor_flame_empress', 'rare', 'volley', '#FF6A2A', 'fire', extra={'count': 5, 'burn_ticks': 40}, character=E)
spell('flame_empress_heat_guard', 'Flame Empress: Heat Guard', S, 'armor_flame_empress', 'rare', 'aura', '#FF8A3A', 'fire', extra={'duration_ticks': 60, 'self_effects': 'fire_resistance:60:0', 'spell_cut': 0.6}, character=E)
item(S, 'armor_sea_empress', 'Sea Empress Armor', 'rare', "Erza's water armour", 'minecraft:diamond_chestplate', 'sword')
spell('sea_empress_tidal_slash', 'Sea Empress: Tidal Slash', S, 'armor_sea_empress', 'rare', 'lane', '#3A9AD9', 'water', character=E, tweak={'preset': 'arcaneguilds:photon_slicer'})
spell('sea_empress_undertow_guard', 'Sea Empress: Undertow Guard', S, 'armor_sea_empress', 'rare', 'shield', '#4AB0E8', 'water', character=E)
item(S, 'armor_lightning_empress', 'Lightning Empress Armor', 'rare', "Erza's lightning armour", 'minecraft:chainmail_chestplate', 'spear')
spell('lightning_empress_thunder_spear', 'Lightning Empress: Thunder Spear', S, 'armor_lightning_empress', 'rare', 'lane', '#F2E65A', 'lightning', extra={'stun_ticks': 8}, character=E)
spell('lightning_empress_spear_volley', 'Lightning Empress: Spear Volley', S, 'armor_lightning_empress', 'rare', 'delay', '#F5D76E', 'lightning', character=E)
item(S, 'armor_adamantine', 'Adamantine Armor', 'rare', "Erza's shield armour", 'minecraft:iron_chestplate', 'hammer')
spell('adamantine_barrier', 'Adamantine: Barrier', S, 'armor_adamantine', 'rare', 'wall', '#B8C2D0', 'physical', 'physical', character=E)
spell('adamantine_shield_bash', 'Adamantine: Shield Bash', S, 'armor_adamantine', 'rare', 'dash', '#C9CFD9', 'physical', 'physical', extra={'knockback': 0.8}, character=E, tweak={'range': 8, 'dmg': 10})
# Epic
spell('morning_star_twin_glow', 'Morning Star: Twin Glow', S, 'armor_morning_star', 'epic', 'volley', '#FFF2B0', 'light', extra={'count': 2, 'spread_rad': 0.12, 'speed': 2.8, 'max_hits_per_target': 2, 'reset_immunity': True}, character=E, tweak={'dmg': 9, 'targets': 2})
item(S, 'armor_purgatory', 'Purgatory Armor', 'epic', "Erza's spiked armour", 'minecraft:netherite_chestplate', 'hammer')
spell('purgatory_hell_spike', 'Purgatory: Hell Spike', S, 'armor_purgatory', 'epic', 'lane', '#5A4A5A', 'dark', 'physical', extra={'width': 1.2}, character=E)
spell('purgatory_thorn_ring', 'Purgatory: Thorn Ring', S, 'armor_purgatory', 'epic', 'burst', '#6A5A6A', 'dark', 'physical', extra={'area_radius': 3.5, 'effects': 'slowness:40:1'}, character=E)
spell('purgatory_mace_quake', 'Purgatory: Mace Quake', S, 'armor_purgatory', 'epic', 'delay', '#7A6A70', 'physical', 'physical', extra={'stun_ticks': 12}, character=E, tweak={'range': 8, 'radius': 3.0})
item(S, 'clothing_clear_heart', 'Clear Heart Clothing', 'epic', "Erza's two-sword clothing", 'minecraft:leather_chestplate', 'sword')
spell('clear_heart_crimson_sakura', 'Crimson Sakura', S, 'clothing_clear_heart', 'epic', 'volley', '#E85A7A', 'physical', 'physical', extra={'count': 5, 'spread_rad': 0.15, 'max_hits_per_target': 3, 'reset_immunity': True}, canon=True, character=E, tweak={'dmg': 6, 'range': 8, 'targets': 3})
spell('clear_heart_twin_blade_dance', 'Clear Heart: Twin Blade Dance', S, 'clothing_clear_heart', 'epic', 'dash', '#F07A90', 'physical', 'physical', character=E)
spell('clear_heart_focus', 'Clear Heart: Focus', S, 'clothing_clear_heart', 'epic', 'aura', '#FFB0C0', 'physical', extra={'duration_ticks': 80, 'melee_bonus': 1.2, 'self_effects': 'speed:80:0'}, character=E)
item(S, 'armor_ataraxia', 'Ataraxia Armor', 'epic', "Erza's calm armour", 'minecraft:diamond_chestplate', 'spear')
spell('ataraxia_calm_thrust', 'Ataraxia: Calm Thrust', S, 'armor_ataraxia', 'epic', 'lane', '#9AD0E0', 'physical', 'physical', extra={'width': 0.6}, character=E, tweak={'range': 20})
spell('ataraxia_stillness', 'Ataraxia: Stillness', S, 'armor_ataraxia', 'epic', 'shield', '#B0E0F0', 'physical', character=E)
spell('ataraxia_quiet_rain', 'Ataraxia: Quiet Rain', S, 'armor_ataraxia', 'epic', 'rain', '#A0D8E8', 'physical', 'physical', character=E)
# Legendary
item(S, 'armor_nakagami', 'Nakagami Armor', 'legendary', "Erza's armour that cuts magic itself", 'minecraft:netherite_chestplate', 'spear', signature='arcaneguilds:nakagami_starlight')
spell('nakagami_starlight', 'Nakagami Starlight', S, 'armor_nakagami', 'legendary', 'lane', '#E8E0FF', 'light', extra={'width': 1.6}, canon=True, character=E, tweak={'dmg': 20, 'range': 22, 'cost': 16, 'cd': 100, 'targets': 6, 'preset': 'arcaneguilds:nakagami_starlight'})
spell('nakagami_heavens_divide', "Nakagami: Heaven's Divide", S, 'armor_nakagami', 'legendary', 'lane', '#D8D0F8', 'light', extra={'width': 1.0}, character=E)
spell('nakagami_magic_sever', 'Nakagami: Magic Sever', S, 'armor_nakagami', 'legendary', 'dash', '#C8C0F0', 'light', extra={'effects': 'weakness:60:0'}, character=E)
spell('nakagami_robe_guard', 'Nakagami: Robe Guard', S, 'armor_nakagami', 'legendary', 'shield', '#E0D8FF', 'light', character=E)
item(S, 'armor_armadura_fairy', 'Armadura Fairy', 'legendary', "Erza's strongest fairy armour", 'minecraft:golden_chestplate', 'sword', signature='arcaneguilds:armadura_fairy_blade_rain')
spell('armadura_fairy_blade_rain', 'Armadura Fairy: Fairy Blade Rain', S, 'armor_armadura_fairy', 'legendary', 'rain', '#FFD0E8', 'light', extra={'waves': 5}, character=E, tweak={'dmg': 13, 'radius': 4.0, 'range': 14, 'cost': 16, 'cd': 100, 'targets': 8, 'preset': 'arcaneguilds:armadura_fairy_blade_rain'})
spell('armadura_fairy_twin_swords', 'Armadura Fairy: Twin Fairy Swords', S, 'armor_armadura_fairy', 'legendary', 'volley', '#FFC0E0', 'light', extra={'count': 2, 'spread_rad': 0.1, 'speed': 2.8, 'max_hits_per_target': 2, 'reset_immunity': True}, character=E, tweak={'dmg': 10, 'targets': 2})
spell('armadura_fairy_glow_charge', 'Armadura Fairy: Glow Charge', S, 'armor_armadura_fairy', 'legendary', 'dash', '#FFE0F0', 'light', character=E)
spell('armadura_fairy_shield', 'Armadura Fairy: Fairy Shield', S, 'armor_armadura_fairy', 'legendary', 'aura', '#FFD8EC', 'light', extra={'duration_ticks': 80, 'ally_radius': 6, 'spell_cut': 0.7}, character=E)

# ---------- Guns ----------
B, A = 'Bisca Mulan', 'Alzack Connell'
item(G, 'gun_twin_hunter', 'Twin Hunter Pistols', 'rare', 'A gunslinger\'s matched pair', 'arcaneguilds:alzack_focus', 'pistol')
spell('twin_hunter_crossfire', 'Crossfire', G, 'gun_twin_hunter', 'rare', 'spray', '#E8C070', 'physical', 'physical', extra={'count': 2, 'spread_rad': 0.2, 'max_hits_per_target': 2, 'reset_immunity': True}, tweak={'dmg': 8, 'targets': 2})
spell('twin_hunter_quick_reload', 'Quick Reload', G, 'gun_twin_hunter', 'rare', 'aura', '#F0D080', 'physical', extra={'duration_ticks': 60, 'self_effects': 'speed:60:1'})
item(G, 'gun_ember_carbine', 'Ember Carbine', 'rare', 'A rifle that fires hot rounds', 'arcaneguilds:bisca_focus', 'rifle')
spell('ember_carbine_ember_round', 'Ember Round', G, 'gun_ember_carbine', 'rare', 'shot', '#FF7A3A', 'fire', extra={'burn_ticks': 60})
spell('ember_carbine_flare_shot', 'Flare Shot', G, 'gun_ember_carbine', 'rare', 'delay', '#FFB050', 'fire', extra={'effects': 'blindness:40:0'}, tweak={'radius': 2.5, 'dmg': 9, 'range': 18})
item(G, 'gun_frost_repeater', 'Frost Repeater', 'rare', 'A pistol loaded with ice', 'arcaneguilds:alzack_focus', 'pistol')
spell('frost_repeater_frost_spray', 'Frost Spray', G, 'gun_frost_repeater', 'rare', 'spray', '#9AD8F8', 'ice', extra={'effects': 'slowness:30:0'})
spell('frost_repeater_ice_lock_round', 'Ice Lock Round', G, 'gun_frost_repeater', 'rare', 'shot', '#B8E8FF', 'ice', extra={'slow_ticks': 20, 'slow_amp': 6}, tweak={'dmg': 8})
item(G, 'gun_storm_musket', 'Storm Musket', 'rare', 'A heavy rifle full of thunder', 'arcaneguilds:bisca_focus', 'rifle')
spell('storm_musket_thunder_slug', 'Thunder Slug', G, 'gun_storm_musket', 'rare', 'gunlane', '#F2E65A', 'lightning', extra={'stun_ticks': 8})
spell('storm_musket_static_snare', 'Static Snare', G, 'gun_storm_musket', 'rare', 'bind', '#F5D76E', 'lightning')
# Epic
item(G, 'gun_starfall_rifle', 'Starfall Rifle', 'epic', 'A long rifle that calls down stars', 'arcaneguilds:bisca_focus', 'rifle')
spell('starfall_rifle_starfall_shot', 'Starfall Shot', G, 'gun_starfall_rifle', 'epic', 'seek', '#C8B8FF', 'light')
spell('starfall_rifle_meteor_volley', 'Meteor Volley', G, 'gun_starfall_rifle', 'epic', 'rain', '#B8A8F8', 'light', tweak={'range': 16})
spell('starfall_rifle_scope_focus', 'Scope Focus', G, 'gun_starfall_rifle', 'epic', 'aura', '#D8D0FF', 'light', extra={'duration_ticks': 80, 'self_effects': 'night_vision:200:0'})
item(G, 'gun_twin_vipers', 'Twin Vipers', 'epic', 'Two poisoned revolvers', 'arcaneguilds:alzack_focus', 'pistol')
spell('twin_vipers_viper_fang', 'Viper Fang', G, 'gun_twin_vipers', 'epic', 'shot', '#8AC84A', 'poison', extra={'effects': 'poison:60:0'})
spell('twin_vipers_venom_spray', 'Venom Spray', G, 'gun_twin_vipers', 'epic', 'spray', '#A0D860', 'poison', extra={'effects': 'poison:40:0'})
spell('twin_vipers_serpent_dance', 'Serpent Dance', G, 'gun_twin_vipers', 'epic', 'aura', '#B0E070', 'poison', extra={'duration_ticks': 40, 'projectile_cut': 0.5, 'self_effects': 'speed:40:2'})
item(G, 'gun_thunderclap', 'Thunderclap Revolver', 'epic', 'A revolver that roars like thunder', 'arcaneguilds:alzack_focus', 'pistol')
spell('thunderclap_thunderclap', 'Thunderclap', G, 'gun_thunderclap', 'epic', 'shot', '#F2E65A', 'lightning', extra={'knockback': 0.5})
spell('thunderclap_chain_bolt_round', 'Chain Bolt Round', G, 'gun_thunderclap', 'epic', 'spray', '#F5D76E', 'lightning', extra={'count': 3, 'spread_rad': 0.25})
spell('thunderclap_static_field', 'Static Field', G, 'gun_thunderclap', 'epic', 'delay', '#FFF08A', 'lightning', extra={'effects': 'slowness:40:0'})
item(G, 'gun_glacier_lance', 'Glacier Lance Rifle', 'epic', 'A rifle that fires spears of ice', 'arcaneguilds:bisca_focus', 'rifle')
spell('glacier_lance_glacier_lance', 'Glacier Lance', G, 'gun_glacier_lance', 'epic', 'gunlane', '#9AD8F8', 'ice', extra={'effects': 'slowness:40:1'})
spell('glacier_lance_frozen_rain', 'Frozen Rain', G, 'gun_glacier_lance', 'epic', 'rain', '#B8E8FF', 'ice', extra={'effects': 'slowness:30:0'})
spell('glacier_lance_cold_sight', 'Cold Sight', G, 'gun_glacier_lance', 'epic', 'seek', '#C8F0FF', 'ice', extra={'slow_ticks': 40, 'slow_amp': 2})
# Legendary
item(G, 'gun_royal_fiore', 'Royal Fiore Rifle', 'legendary', 'A royal rifle of Fiore', 'arcaneguilds:bisca_focus', 'rifle', signature='arcaneguilds:royal_judgement')
spell('royal_judgement', 'Royal Judgement', G, 'gun_royal_fiore', 'legendary', 'gunlane', '#FFE070', 'light', extra={'width': 1.2}, tweak={'dmg': 22, 'range': 28, 'cost': 16, 'cd': 100, 'targets': 6, 'windup': 14, 'preset': 'arcaneguilds:royal_judgement'})
spell('royal_fiore_crown_volley', 'Crown Volley', G, 'gun_royal_fiore', 'legendary', 'spray', '#FFD860', 'light')
spell('royal_fiore_regal_pierce', 'Regal Pierce', G, 'gun_royal_fiore', 'legendary', 'gunlane', '#FFE8A0', 'light')
spell('royal_fiore_last_bullet', 'Last Bullet', G, 'gun_royal_fiore', 'legendary', 'shot', '#FFF0C0', 'light', tweak={'dmg': 18, 'cost': 14, 'cd': 80})

# ---------- Cards ----------
CA = 'Cana Alberona'
spell('card_sleep', 'Card Magic: Sleep Card', C, 'card_the_lovers', 'rare', 'bind', '#B8A0E8', 'light', extra={'effects': 'slowness:40:2'}, canon=True, character=CA, tweak={'dmg': 3})
item(C, 'card_wind', 'Wind Card', 'rare', "Cana's wind card", 'arcaneguilds:cana_magic_deck')
spell('card_wind_edge', 'Card Magic: Wind Edge', C, 'card_wind', 'rare', 'cards', '#A8E8C8', 'wind', canon=True, character=CA)
spell('card_gust_shuffle', 'Card Magic: Gust Shuffle', C, 'card_wind', 'rare', 'burst', '#C0F0D8', 'wind', extra={'knockback': 0.8, 'vertical_push': 0.2}, character=CA, tweak={'dmg': 6})
item(C, 'card_ice', 'Ice Card', 'rare', "Cana's ice card", 'arcaneguilds:cana_magic_deck')
spell('card_icicle', 'Card Magic: Icicle', C, 'card_ice', 'rare', 'shot', '#9AD8F8', 'ice', extra={'effects': 'slowness:30:0'}, canon=True, character=CA, tweak={'preset': 'arcaneguilds:card_storm'})
spell('card_frost_deal', 'Card Magic: Frost Deal', C, 'card_ice', 'rare', 'delay', '#B8E8FF', 'ice', extra={'effects': 'slowness:50:1'}, character=CA, tweak={'dmg': 9})
item(C, 'card_the_sun', 'The Sun Card', 'rare', "Cana's sun card", 'arcaneguilds:cana_magic_deck')
spell('card_suns_strength', "Card Magic: Sun's Strength", C, 'card_the_sun', 'rare', 'aura', '#FFD860', 'light', extra={'duration_ticks': 80, 'melee_bonus': 1.2, 'self_effects': 'strength:80:0'}, canon=True, character=CA)
spell('card_sunflare', 'Card Magic: Sunflare', C, 'card_the_sun', 'rare', 'burst', '#FFE890', 'light', extra={'effects': 'blindness:40:0'}, character=CA)
item(C, 'card_the_tower', 'The Tower Card', 'rare', "Cana's tower card", 'arcaneguilds:cana_magic_deck')
spell('card_woman_wall', 'Card Magic: Woman Wall', C, 'card_the_tower', 'rare', 'wall', '#E8A0C0', 'light', canon=True, character=CA)
spell('card_tower_fall', 'Card Magic: Tower Fall', C, 'card_the_tower', 'rare', 'delay', '#C8A0E0', 'physical', extra={'stun_ticks': 10}, character=CA)
# Epic
item(C, 'card_fortune', 'Fortune Card', 'epic', "Cana's wheel of fortune", 'arcaneguilds:cana_magic_deck')
spell('card_random_throwing', 'Card Magic: Random Throwing', C, 'card_fortune', 'epic', 'cards', '#F5D76E', 'physical', extra={'count': 8, 'spread_rad': 0.4}, canon=True, character=CA)
spell('card_thunderbolts_fate', "Card Magic: Thunderbolt's Fate", C, 'card_fortune', 'epic', 'delay', '#F2E65A', 'lightning', canon=True, character=CA, tweak={'preset': 'arcaneguilds:thunderbolts_fate'})
spell('card_lucky_draw', 'Card Magic: Lucky Draw', C, 'card_fortune', 'epic', 'aura', '#FFE070', 'light', extra={'duration_ticks': 100, 'self_effects': 'luck:100:0,speed:100:0,regeneration:60:0'}, character=CA)
item(C, 'card_fountain', 'Fountain Card', 'epic', "Cana's fountain card", 'arcaneguilds:cana_magic_deck')
spell('card_prayers_fountain', "Card Magic: Prayer's Fountain", C, 'card_fountain', 'epic', 'burst', '#5AB0F0', 'water', extra={'vertical_push': 0.4}, canon=True, character=CA)
spell('card_healing_spring', 'Card Magic: Healing Spring', C, 'card_fountain', 'epic', 'aura', '#8AD0F8', 'water', extra={'duration_ticks': 80, 'ally_radius': 6, 'self_effects': 'regeneration:80:1'}, character=CA)
spell('card_tide_deal', 'Card Magic: Tide Deal', C, 'card_fountain', 'epic', 'lane', '#4AA0E0', 'water', extra={'knockback': 0.5}, character=CA, tweak={'preset': 'arcaneguilds:card_storm'})
item(C, 'card_the_star', 'The Star Card', 'epic', "Cana's star card", 'arcaneguilds:cana_magic_deck')
spell('card_star_scatter', 'Card Magic: Star Scatter', C, 'card_the_star', 'epic', 'cards', '#E8E0FF', 'light', extra={'count': 7}, character=CA)
spell('card_wish_card', 'Card Magic: Wish Card', C, 'card_the_star', 'epic', 'aura', '#F0E8FF', 'light', extra={'duration_ticks': 60, 'spell_cut': 0.7, 'self_effects': 'absorption:100:1'}, character=CA)
spell('card_starlight_hand', 'Card Magic: Starlight Hand', C, 'card_the_star', 'epic', 'seek', '#D8D0FF', 'light', character=CA, tweak={'preset': 'arcaneguilds:card_storm'})
item(C, 'card_the_moon', 'The Moon Card', 'epic', "Cana's moon card", 'arcaneguilds:cana_magic_deck')
spell('card_moonlit_mirage', 'Card Magic: Moonlit Mirage', C, 'card_the_moon', 'epic', 'aura', '#A8A0D8', 'dark', extra={'duration_ticks': 60, 'self_effects': 'invisibility:40:0', 'projectile_cut': 0.5}, character=CA)
spell('card_night_veil', 'Card Magic: Night Veil', C, 'card_the_moon', 'epic', 'delay', '#5A4A8A', 'dark', extra={'effects': 'blindness:60:0'}, character=CA)
spell('card_tidal_pull', 'Card Magic: Tidal Pull', C, 'card_the_moon', 'epic', 'burst', '#6A8AC8', 'water', extra={'knockback': -0.6}, character=CA)
# Legendary
item(C, 'card_the_world', 'The World Card', 'legendary', "Cana's highest card", 'arcaneguilds:cana_magic_deck')
spell('card_world_deal', 'Card Magic: World Deal', C, 'card_the_world', 'legendary', 'burst', '#FFF0C0', 'light', extra={'area_radius': 6.0}, character=CA, tweak={'dmg': 16, 'radius': 6.0, 'cost': 16, 'cd': 100, 'targets': 10, 'windup': 12, 'preset': 'arcaneguilds:world_deal'})
spell('card_grand_arcana', 'Card Magic: Grand Arcana', C, 'card_the_world', 'legendary', 'rain', '#F8E0A0', 'light', character=CA)
spell('card_full_house', 'Card Magic: Full House', C, 'card_the_world', 'legendary', 'cards', '#F0D080', 'physical', extra={'count': 10, 'spread_rad': 0.45}, character=CA)
spell('card_royal_flush', 'Card Magic: Royal Flush', C, 'card_the_world', 'legendary', 'lane', '#FFD860', 'light', extra={'width': 1.0}, character=CA, tweak={'preset': 'arcaneguilds:card_storm'})

# Upgrade Morning Star's Weapon Art (it is Epic).
for school, entries in ITEMS.items():
    p = os.path.join(SCHOOLS, school + '.json')
    d = json.load(open(p), object_pairs_hook=collections.OrderedDict)
    have = {a['id'] for a in d['arsenal']}
    for a in d['arsenal']:
        w = a.get('weapon')
        if w and a['rarity'] in ('epic', 'legendary') and not w.get('art'): w['art'] = ART[w['kind']]
    d['arsenal'] += [e for e in entries if e['id'] not in have]
    open(p, 'w').write(json.dumps(d, indent=2, ensure_ascii=False) + '\n')
LOOKS_JAVA = os.path.join(ROOT, 'common/src/main/java/com/arcaneguilds/magic/kit/ItemLooks.java')
with open(LOOKS_JAVA, 'w') as f:
    f.write('package com.arcaneguilds.magic.kit;\n\nimport java.util.Map;\n\n')
    f.write('/**\n * Step 3.9a item spells: each has its own preset id (= move id, the Step 2.15 rule), drawn with the look\n')
    f.write(' * it names here, recoloured by the move\'s fx tint. Generated by tools/data/items39a.py; do not edit by hand.\n */\n')
    f.write('public final class ItemLooks {\n    private ItemLooks() {}\n\n    public static final Map<String, String> BASE = Map.ofEntries(\n')
    f.write(',\n'.join('            Map.entry("%s", "%s")' % kv for kv in LOOKS.items()))
    f.write(');\n}\n')
print('ok', sum(len(v) for v in ITEMS.values()), 'looks', len(LOOKS))
