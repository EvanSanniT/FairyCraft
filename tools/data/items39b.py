"""Step 3.9b: the other 10 gold Zodiac keys and 8 Rare silver keys for Celestial Spirit Magic (2 spells each).
Run on clean resources: python3 tools/data/items39b.py <repo root>. Appends to kit/ItemLooks (written by items39a.py)."""
import json, os, re, sys, collections
from spell_audit_fixes import apply_spell_fix
ROOT = sys.argv[1]
MOVES = os.path.join(ROOT, 'common/src/main/resources/data/arcaneguilds/magic/moves')
SCHOOL = os.path.join(ROOT, 'common/src/main/resources/data/arcaneguilds/magic/schools/celestial_spirit.json')
LOOKS_JAVA = os.path.join(ROOT, 'common/src/main/java/com/arcaneguilds/magic/kit/ItemLooks.java')
RAR = {'rare': 1.0, 'epic': 1.12, 'legendary': 1.25}

# Spell kinds: (role, shape, behavior, look, windup, cost, cd, dmg, range, radius, targets)
K = {
 'gate':    ('aoe', 'summon', {'type': 'arcaneguilds:summon', 'kind': 'wave', 'knockback': 0.7, 'vertical_push': 0.3, 'duration_ticks': 22}, 'arcaneguilds:open_gate_aquarius', 8, 12, 40, 12, 12, 3.5, 6),
 'lane':    ('single_target', 'lane',  {'type': 'arcaneguilds:lane', 'width': 0.8, 'pierce': True}, 'arcaneguilds:photon_slicer', 8, 11, 30, 13, 18, 0.8, 3),
 'thin':    ('single_target', 'lane',  {'type': 'arcaneguilds:lane', 'width': 0.45, 'pierce': True}, 'arcaneguilds:rifle_pierce_shot', 6, 10, 20, 11, 22, 0.45, 2),
 'volley':  ('aoe', 'bolt', {'type': 'arcaneguilds:projectile', 'count': 5, 'spread_rad': 0.3, 'speed': 2.0, 'width': 0.35, 'duration_ticks': 12}, 'arcaneguilds:card_storm', 8, 11, 30, 8, 16, 0, 5),
 'shot':    ('single_target', 'bolt', {'type': 'arcaneguilds:projectile', 'speed': 2.4, 'width': 0.35}, 'arcaneguilds:homing_shot', 6, 9, 20, 12, 22, 0, 1),
 'seek':    ('single_target', 'bolt', {'type': 'arcaneguilds:projectile', 'speed': 2.2, 'width': 0.35, 'homing': True, 'require_target': True, 'max_homing_ticks': 14, 'per_tick_fx': True}, 'arcaneguilds:target_lock', 8, 11, 30, 13, 22, 0, 1),
 'delay':   ('aoe', 'burst', {'type': 'arcaneguilds:delayed_burst', 'delay_ticks': 12, 'duration_ticks': 24}, 'arcaneguilds:wool_bomb', 6, 11, 30, 12, 14, 3.0, 6),
 'burst':   ('aoe', 'burst', {'type': 'arcaneguilds:burst', 'area_radius': 3.5, 'knockback': 0.3, 'vertical_push': 0.1, 'duration_ticks': 14}, 'arcaneguilds:lion_brilliance', 8, 11, 30, 9, 0, 3.5, 8),
 'dash':    ('single_target', 'strike', {'type': 'arcaneguilds:dash', 'width': 0.7, 'stop_offset': 1.3}, 'arcaneguilds:regulus_impact', 6, 11, 30, 14, 12, 0, 1),
 'bind':    ('single_target', 'strike', {'type': 'arcaneguilds:bind', 'duration_ticks': 30, 'interval_ticks': 15, 'width': 0.7, 'pin': True, 'reset_immunity': True}, 'arcaneguilds:card_lovers', 6, 11, 40, 4, 16, 0, 1),
 'rain':    ('aoe', 'rain', {'type': 'arcaneguilds:rain', 'waves': 3, 'wave_interval_ticks': 4, 'reset_immunity': True, 'fx_height': 7}, 'arcaneguilds:maguilty_rays', 8, 12, 40, 10, 16, 3.0, 5),
 'shield':  ('defensive', 'shield', {'type': 'arcaneguilds:shield', 'hits': 1}, 'arcaneguilds:dark_ecriture_reflection', 16, 9, 60, 0, 0, 1.6, 1),
 'aura':    ('defensive', 'armor', {'type': 'arcaneguilds:aura', 'duration_ticks': 60}, 'arcaneguilds:storm_mail', 5, 9, 120, 0, 0, 0, 0),
}

SLOTS = collections.Counter(json.load(open(os.path.join(MOVES, f))).get('form', '') for f in os.listdir(MOVES))
LOOKS = collections.OrderedDict()
ITEMS = []

def spell(key, title, item, rarity, kind, tint, element, extra=None, canon=False, character='', tweak=None):
    role, shape, beh, look, windup, cost, cd, dmg, rng, rad, tg = K[kind]
    beh = dict(beh); beh.update(extra or {}); beh['form_only'] = True; beh['item'] = True
    t = tweak or {}
    form = 'arcaneguilds:' + item
    SLOTS[form] += 1
    d = collections.OrderedDict()
    d['title'] = title; d['school'] = 'arcaneguilds:celestial_spirit'; d['slot'] = SLOTS[form]; d['role'] = role; d['shape'] = shape
    d['cast'] = {'type': 'charge' if kind == 'shield' else 'instant', 'windup_ticks': t.get('windup', windup)}
    d['cost'] = t.get('cost', cost); d['cooldown_ticks'] = t.get('cd', cd)
    d['damage'] = round(t.get('dmg', dmg) * RAR[rarity]) if dmg else 0
    d['range'] = t.get('range', rng); d['radius'] = t.get('radius', rad); d['max_targets'] = t.get('targets', tg)
    d['form'] = form
    d['behavior'] = beh
    LOOKS['arcaneguilds:' + key] = t.get('look', look)
    d['fx'] = {'preset': 'arcaneguilds:' + key, 'seal': 'celestial_spirit', 'tint': tint}
    d['element'] = element; d['damage_type'] = 'magic'
    d['source'] = {'character': character, 'canon': canon}
    apply_spell_fix(key, d)
    with open(os.path.join(MOVES, key + '.json'), 'w') as f: f.write(json.dumps(d, indent=2, ensure_ascii=False) + '\n')

def key(iid, title, rarity, source, icon):
    e = collections.OrderedDict(); e['id'] = 'arcaneguilds:' + iid; e['title'] = title; e['rarity'] = rarity; e['source'] = source; e['icon'] = icon
    ITEMS.append(e)

L, Y, AN = 'Lucy Heartfilia', 'Yukino Agria', 'Angel'
GOLD, SILVER = 'minecraft:gold_nugget', 'minecraft:iron_nugget'
# ---------- Gold Zodiac keys (Legendary: the most iconic) ----------
key('key_aquarius', "Aquarius's Key", 'legendary', 'Gold Zodiac key of the Water Bearer', 'arcaneguilds:celestial_key_aquarius')
spell('aquarius_tidal_wave', 'Aquarius: Tidal Wave', 'key_aquarius', 'legendary', 'gate', '#4AA8F0', 'water', extra={'knockback': 1.0}, character=L, tweak={'dmg': 13, 'radius': 4.0, 'range': 14})
spell('aquarius_water_spiral', 'Aquarius: Water Spiral', 'key_aquarius', 'legendary', 'lane', '#7AC8F8', 'water', extra={'knockback': 0.5}, character=L)
key('key_gemini', "Gemini's Key", 'legendary', 'Gold Zodiac key of the Twins', GOLD)
spell('gemini_twin_strike', 'Gemini: Twin Strike', 'key_gemini', 'legendary', 'dash', '#B8E0F8', 'celestial', extra={'max_hits_per_target': 2, 'reset_immunity': True}, character=L, tweak={'dmg': 9})
spell('gemini_copy', 'Gemini: Copy', 'key_gemini', 'legendary', 'shield', '#D8F0FF', 'celestial', extra={'reflect': True}, character=L)
key('key_capricorn', "Capricorn's Key", 'legendary', 'Gold Zodiac key of the Goat', GOLD)
spell('capricorn_goat_kick', 'Capricorn: Goat Kick', 'key_capricorn', 'legendary', 'dash', '#E0D0A8', 'physical', extra={'knockback': 0.9}, character=L)
spell('capricorn_guard', 'Capricorn: Guard', 'key_capricorn', 'legendary', 'aura', '#C8B888', 'physical', extra={'damage_reduction': 0.4}, character=L)
# Epic
key('key_taurus', "Taurus's Key", 'epic', 'Gold Zodiac key of the Bull', GOLD)
spell('taurus_axe_smash', 'Taurus: Axe Smash', 'key_taurus', 'epic', 'burst', '#C08A3A', 'earth', extra={'stun_ticks': 12}, character=L, tweak={'dmg': 11, 'radius': 3.0})
spell('taurus_rampage', 'Taurus: Rampage', 'key_taurus', 'epic', 'dash', '#B07A30', 'earth', extra={'knockback': 1.0}, character=L)
key('key_cancer', "Cancer's Key", 'epic', 'Gold Zodiac key of the Crab', GOLD)
spell('cancer_scissor_cut', 'Cancer: Scissor Cut', 'key_cancer', 'epic', 'dash', '#E8705A', 'physical', character=L, tweak={'cd': 20})
spell('cancer_hair_spin', 'Cancer: Hair Spin', 'key_cancer', 'epic', 'burst', '#F08A70', 'physical', character=L, tweak={'radius': 3.0})
key('key_virgo', "Virgo's Key", 'epic', 'Gold Zodiac key of the Maiden', GOLD)
spell('virgo_dig', 'Virgo: Dig', 'key_virgo', 'epic', 'delay', '#B89A70', 'earth', extra={'vertical_push': 0.6}, character=L)
spell('virgo_chain_bind', 'Virgo: Chain Bind', 'key_virgo', 'epic', 'bind', '#C8C8D8', 'physical', character=L)
key('key_libra', "Libra's Key", 'epic', 'Gold Zodiac key of the Scales', GOLD)
spell('libra_gravity_change', 'Libra: Gravity Change', 'key_libra', 'epic', 'delay', '#A88AD8', 'gravity', extra={'effects': 'slowness:60:3'}, character=Y, tweak={'dmg': 7})
spell('libra_balance', 'Libra: Balance', 'key_libra', 'epic', 'aura', '#C8B0F0', 'gravity', extra={'heal_hp': 3, 'self_effects': 'resistance:60:0'}, character=Y)
key('key_scorpio', "Scorpio's Key", 'epic', 'Gold Zodiac key of the Scorpion', GOLD)
spell('scorpio_sand_buster', 'Sand Buster', 'key_scorpio', 'epic', 'lane', '#E0C080', 'earth', extra={'effects': 'blindness:30:0'}, canon=True, character=AN)
spell('scorpio_tail_sting', 'Scorpio: Tail Sting', 'key_scorpio', 'epic', 'shot', '#8AC84A', 'poison', extra={'effects': 'poison:60:0'}, character=AN)
key('key_sagittarius', "Sagittarius's Key", 'epic', 'Gold Zodiac key of the Archer', GOLD)
spell('sagittarius_arrow_barrage', 'Sagittarius: Arrow Barrage', 'key_sagittarius', 'epic', 'rain', '#D8A860', 'physical', character=L)
spell('sagittarius_bullseye', 'Sagittarius: Bullseye', 'key_sagittarius', 'epic', 'seek', '#E8C080', 'physical', character=L)
key('key_pisces', "Pisces's Key", 'epic', 'Gold Zodiac key of the Fish', GOLD)
spell('pisces_twin_fish', 'Pisces: Twin Fish', 'key_pisces', 'epic', 'volley', '#5AB0D0', 'water', extra={'count': 2, 'spread_rad': 0.25, 'homing': True, 'max_homing_ticks': 10}, character=Y)
spell('pisces_whirlpool', 'Pisces: Whirlpool', 'key_pisces', 'epic', 'burst', '#3A90C0', 'water', extra={'knockback': -0.6}, character=Y)
# ---------- Silver keys (Rare) ----------
key('key_canis_minor', "Canis Minor's Key", 'rare', 'Silver key of the Little Dog (Plue)', SILVER)
spell('plue_cheer', 'Plue: Cheer', 'key_canis_minor', 'rare', 'aura', '#F8F0E8', 'celestial', extra={'duration_ticks': 80, 'ally_radius': 6, 'self_effects': 'regeneration:80:0'}, character=L)
spell('plue_shiver', 'Plue: Shiver', 'key_canis_minor', 'rare', 'burst', '#E8F0FF', 'ice', extra={'effects': 'slowness:40:1'}, character=L, tweak={'dmg': 5})
key('key_lyra', "Lyra's Key", 'rare', 'Silver key of the Harp', SILVER)
spell('lyra_song', 'Lyra: Song', 'key_lyra', 'rare', 'aura', '#F8C8E0', 'sound', extra={'duration_ticks': 80, 'ally_radius': 8, 'self_effects': 'regeneration:80:1'}, character=L)
spell('lyra_lullaby', 'Lyra: Lullaby', 'key_lyra', 'rare', 'delay', '#E8B0D0', 'sound', extra={'effects': 'slowness:60:2,weakness:60:0'}, character=L, tweak={'dmg': 4})
key('key_horologium', "Horologium's Key", 'rare', 'Silver key of the Clock', SILVER)
spell('horologium_shelter', 'Horologium: Shelter', 'key_horologium', 'rare', 'shield', '#D8C8A0', 'time', character=L)
spell('horologium_chime', 'Horologium: Chime', 'key_horologium', 'rare', 'burst', '#E8D8A8', 'time', extra={'stun_ticks': 10}, character=L, tweak={'dmg': 5, 'radius': 3.0})
key('key_crux', "Crux's Key", 'rare', 'Silver key of the Southern Cross', SILVER)
spell('crux_search', 'Crux: Search', 'key_crux', 'rare', 'burst', '#F0F0C8', 'light', extra={'effects': 'glowing:200:0', 'area_radius': 8.0}, character=L, tweak={'dmg': 2, 'radius': 8.0, 'targets': 12})
spell('crux_southern_cross', 'Crux: Southern Cross', 'key_crux', 'rare', 'lane', '#F8F8D8', 'light', character=L)
key('key_pyxis', "Pyxis's Key", 'rare', 'Silver key of the Compass', SILVER)
spell('pyxis_compass', 'Pyxis: Compass', 'key_pyxis', 'rare', 'seek', '#C8E0C8', 'celestial', character=AN)
spell('pyxis_needle', 'Pyxis: Needle', 'key_pyxis', 'rare', 'thin', '#D8F0D8', 'celestial', character=AN)
key('key_caelum', "Caelum's Key", 'rare', 'Silver key of the Chisel', SILVER)
spell('caelum_beam', 'Caelum: Beam', 'key_caelum', 'rare', 'lane', '#C8D8F0', 'celestial', character=AN)
spell('caelum_blade', 'Caelum: Blade', 'key_caelum', 'rare', 'dash', '#B8C8E8', 'celestial', character=AN)
key('key_ophiuchus', "Ophiuchus's Key", 'rare', "Yukino's 13th key, the Serpent Bearer", SILVER)
spell('ophiuchus_snake_strike', 'Ophiuchus: Snake Strike', 'key_ophiuchus', 'rare', 'dash', '#7A9A5A', 'poison', extra={'effects': 'poison:40:0'}, character=Y)
spell('ophiuchus_coil', 'Ophiuchus: Coil', 'key_ophiuchus', 'rare', 'bind', '#8AAA6A', 'poison', character=Y)
key('key_corvus', "Corvus's Key", 'rare', 'Silver key of the Crow', SILVER)
spell('corvus_feather_storm', 'Corvus: Feather Storm', 'key_corvus', 'rare', 'volley', '#4A4060', 'dark', extra={'count': 6, 'spread_rad': 0.35})
spell('corvus_dark_wing', 'Corvus: Dark Wing', 'key_corvus', 'rare', 'aura', '#5A5070', 'dark', extra={'self_effects': 'speed:60:1,slow_falling:60:0'})

d = json.load(open(SCHOOL), object_pairs_hook=collections.OrderedDict)
have = {a['id'] for a in d['arsenal']}
d['arsenal'] += [e for e in ITEMS if e['id'] not in have]
open(SCHOOL, 'w').write(json.dumps(d, indent=2, ensure_ascii=False) + '\n')

old = collections.OrderedDict(re.findall(r'Map\.entry\("([^"]+)", "([^"]+)"\)', open(LOOKS_JAVA).read()))
old.update(LOOKS)
with open(LOOKS_JAVA, 'w') as f:
    f.write('package com.arcaneguilds.magic.kit;\n\nimport java.util.Map;\n\n')
    f.write('/**\n * Step 3.9 item spells: each has its own preset id (= move id, the Step 2.15 rule), drawn with the look\n')
    f.write(" * it names here, recoloured by the move's fx tint. Generated by tools/data/items39a.py and items39b.py; do not edit by hand.\n */\n")
    f.write('public final class ItemLooks {\n    private ItemLooks() {}\n\n    public static final Map<String, String> BASE = Map.ofEntries(\n')
    f.write(',\n'.join('            Map.entry("%s", "%s")' % kv for kv in old.items()))
    f.write(');\n}\n')
print('ok keys', len(ITEMS), 'spells', len(LOOKS), 'looks total', len(old))
