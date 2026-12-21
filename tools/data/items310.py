"""Step 3.10: Common and Uncommon items, keys and souls, plus converting 3.9c soul partial spells to drawn-soul spells.
Run after items39a.py, items39b.py and items39c.py: python3 tools/data/items310.py <repo root>.
Idempotent: re-running updates 3.10 entries/spells and preserves existing ItemLooks mappings."""
import collections
from spell_audit_fixes import apply_spell_fix
import json
import os
import re
import sys

ROOT = sys.argv[1]
MOVES = os.path.join(ROOT, 'common/src/main/resources/data/arcaneguilds/magic/moves')
SCHOOLS = os.path.join(ROOT, 'common/src/main/resources/data/arcaneguilds/magic/schools')
LOOKS_JAVA = os.path.join(ROOT, 'common/src/main/java/com/arcaneguilds/magic/kit/ItemLooks.java')

RAR = {'common': 0.90, 'uncommon': 0.95}
COST = {'common': 9, 'uncommon': 10}
ART = {
    'sword': 'arcaneguilds:weapon_dash_slash', 'spear': 'arcaneguilds:weapon_lunge',
    'axe': 'arcaneguilds:weapon_cleave', 'hammer': 'arcaneguilds:weapon_slam',
    'pistol': 'arcaneguilds:weapon_fan_shot', 'rifle': 'arcaneguilds:weapon_charged_shot',
}
SEAL = {
    'sword_magic': 'sword_magic', 'guns_magic': 'guns_magic', 'card_magic': 'card_magic',
    'celestial_spirit': 'celestial_spirit', 'demon': 'demon', 'beast': 'beast', 'animal_soul': 'animal_soul',
}
ROLE = {'demon': 'attacker', 'beast': 'tank', 'animal_soul': 'speed'}

ARSENAL_TARGETS = {
    'sword_magic':      collections.OrderedDict([('common', 6),  ('uncommon', 6),  ('rare', 6), ('epic', 4), ('legendary', 2)]),
    'guns_magic':       collections.OrderedDict([('common', 5),  ('uncommon', 5),  ('rare', 5), ('epic', 4), ('legendary', 1)]),
    'card_magic':       collections.OrderedDict([('common', 5),  ('uncommon', 5),  ('rare', 5), ('epic', 4), ('legendary', 1)]),
    'celestial_spirit': collections.OrderedDict([('common', 12), ('uncommon', 10), ('rare', 8), ('epic', 8), ('legendary', 4)]),
    'demon':            collections.OrderedDict([('common', 4),  ('uncommon', 4),  ('rare', 4), ('epic', 3), ('legendary', 1)]),
    'beast':            collections.OrderedDict([('common', 4),  ('uncommon', 4),  ('rare', 4), ('epic', 3), ('legendary', 1)]),
    'animal_soul':      collections.OrderedDict([('common', 4),  ('uncommon', 4),  ('rare', 4), ('epic', 3), ('legendary', 1)]),
}

# Spell templates tuned to fit Step 3.0 BalanceBands and SpellReach:
# (role, shape, behavior, look, windup, cost, cd, dmg, range, radius, targets)
K = {
    'lane':    ('single_target', 'lane',  {'type': 'arcaneguilds:lane', 'width': 0.8, 'pierce': True}, 'arcaneguilds:photon_slicer', 10, 9, 30, 12, 18, 0.8, 3),
    'thin':    ('single_target', 'lane',  {'type': 'arcaneguilds:lane', 'width': 0.45, 'pierce': True}, 'arcaneguilds:rifle_pierce_shot', 8, 9, 25, 11, 20, 0.45, 2),
    'gunlane': ('single_target', 'lane',  {'type': 'arcaneguilds:lane', 'width': 0.5, 'pierce': True}, 'arcaneguilds:rifle_pierce_shot', 8, 9, 25, 11, 24, 0.5, 3),
    'volley':  ('aoe', 'bolt', {'type': 'arcaneguilds:projectile', 'count': 5, 'spread_rad': 0.3, 'speed': 2.0, 'width': 0.35, 'duration_ticks': 12}, 'arcaneguilds:heavens_wheel_sword_storm', 8, 9, 25, 8, 16, 0, 5),
    'cards':   ('aoe', 'bolt', {'type': 'arcaneguilds:projectile', 'count': 5, 'spread_rad': 0.3, 'speed': 2.0, 'width': 0.4, 'duration_ticks': 12}, 'arcaneguilds:card_storm', 8, 9, 20, 8, 20, 0, 5),
    'spray':   ('aoe', 'bolt', {'type': 'arcaneguilds:projectile', 'count': 5, 'spread_rad': 0.35, 'speed': 2.4, 'width': 0.3, 'duration_ticks': 10}, 'arcaneguilds:revolvers_ricochet', 8, 9, 20, 7, 16, 0, 5),
    'shot':    ('single_target', 'bolt', {'type': 'arcaneguilds:projectile', 'speed': 2.4, 'width': 0.35}, 'arcaneguilds:homing_shot', 6, 8, 20, 11, 22, 0, 1),
    'seek':    ('single_target', 'bolt', {'type': 'arcaneguilds:projectile', 'speed': 2.2, 'width': 0.35, 'homing': True, 'require_target': True, 'max_homing_ticks': 14, 'per_tick_fx': True}, 'arcaneguilds:target_lock', 8, 10, 25, 11, 22, 0, 1),
    'delay':   ('aoe', 'burst', {'type': 'arcaneguilds:delayed_burst', 'delay_ticks': 12, 'duration_ticks': 24}, 'arcaneguilds:wool_bomb', 6, 9, 25, 11, 14, 3.0, 5),
    'burst':   ('aoe', 'burst', {'type': 'arcaneguilds:burst', 'area_radius': 3.5, 'knockback': 0.3, 'vertical_push': 0.1, 'duration_ticks': 14}, 'arcaneguilds:lion_brilliance', 8, 9, 25, 9, 0, 3.5, 6),
    'dash':    ('single_target', 'strike', {'type': 'arcaneguilds:dash', 'width': 0.7, 'stop_offset': 1.3}, 'arcaneguilds:regulus_impact', 6, 9, 25, 12, 12, 0, 1),
    'bind':    ('single_target', 'strike', {'type': 'arcaneguilds:bind', 'duration_ticks': 30, 'interval_ticks': 15, 'width': 0.7, 'pin': True, 'reset_immunity': True}, 'arcaneguilds:card_lovers', 6, 10, 35, 4, 16, 0, 1),
    'rain':    ('aoe', 'rain', {'type': 'arcaneguilds:rain', 'waves': 3, 'wave_interval_ticks': 4, 'reset_immunity': True, 'fx_height': 7}, 'arcaneguilds:maguilty_rays', 8, 10, 30, 10, 16, 3.0, 5),
    'breath':  ('single_target', 'lane', {'type': 'arcaneguilds:lane', 'width': 1.1, 'pierce': True}, 'arcaneguilds:darkness_wave', 10, 10, 30, 12, 14, 1.1, 4),
    'wall':    ('defensive', 'wall', {'type': 'arcaneguilds:wall', 'kind': 'rock_wall', 'hits': 0}, 'arcaneguilds:wool_wall', 16, 9, 60, 0, 0, 1.6, 1),
    'shield':  ('defensive', 'shield', {'type': 'arcaneguilds:shield', 'hits': 1}, 'arcaneguilds:dark_ecriture_reflection', 16, 9, 60, 0, 0, 1.6, 1),
    'aura':    ('defensive', 'armor', {'type': 'arcaneguilds:aura', 'duration_ticks': 60}, 'arcaneguilds:storm_mail', 5, 8, 120, 0, 0, 0, 0),
}

EXISTING_LOOKS = collections.OrderedDict(re.findall(r'Map\.entry\("([^"]+)", "([^"]+)"\)', open(LOOKS_JAVA).read()))
LOOKS = collections.OrderedDict(EXISTING_LOOKS)
ITEMS = collections.defaultdict(list)
SLOTS = collections.Counter()
GENERATED_IDS = set()

# Load protected move ids (starters & existing non-3.10 pool/special moves)
PROTECTED_MOVES = set()
for sf in os.listdir(SCHOOLS):
    sd = json.load(open(os.path.join(SCHOOLS, sf)))
    for mid in sd.get('starter_moves', []):
        PROTECTED_MOVES.add(mid.split(':')[-1])

def write_move(key, d):
    if key in PROTECTED_MOVES:
        raise RuntimeError(f'Refusing to overwrite starter move {key}')
    path = os.path.join(MOVES, key + '.json')
    GENERATED_IDS.add(key)
    apply_spell_fix(key, d)
    with open(path, 'w') as f:
        f.write(json.dumps(d, indent=2, ensure_ascii=False) + '\n')

# Step A: Convert 3.9c souls' partial spells into drawn-soul spells (form_only, item: true, form = soul entry)
for soul_school in ('demon', 'beast', 'animal_soul'):
    sp = os.path.join(SCHOOLS, soul_school + '.json')
    sd = json.load(open(sp), object_pairs_hook=collections.OrderedDict)
    pool = sd.get('pool_moves', [])
    for entry in sd.get('arsenal', []):
        if entry.get('moves'):
            for mid in entry['moves']:
                key = mid.split(':')[-1]
                mp = os.path.join(MOVES, key + '.json')
                md = json.load(open(mp), object_pairs_hook=collections.OrderedDict)
                orig_preset = md['fx']['preset']
                if orig_preset == mid:
                    orig_preset = LOOKS.get(mid, 'arcaneguilds:regulus_impact')
                md['form'] = entry['id']
                md['behavior']['form_only'] = True
                md['behavior']['item'] = True
                md['fx']['preset'] = mid
                LOOKS[mid] = orig_preset
                write_move(key, md)
                if mid in pool:
                    pool.remove(mid)
            entry['moves'] = []
    sd['pool_moves'] = pool
    open(sp, 'w').write(json.dumps(sd, indent=2, ensure_ascii=False) + '\n')

# Count existing item slots after conversion so new spells get sequential slots.
for mf in os.listdir(MOVES):
    md = json.load(open(os.path.join(MOVES, mf)))
    if md.get('behavior', {}).get('item') and md.get('form'):
        SLOTS[md['form']] += 1


def item_spell(key, title, school, item_id, rarity, kind, tint, element, dtype='magic', extra=None, canon=False, character='', tweak=None):
    role, shape, beh, preset, windup, cost, cd, dmg, rng, rad, tg = K[kind]
    beh = dict(beh)
    beh.update(extra or {})
    beh['form_only'] = True
    beh['item'] = True
    t = tweak or {}
    form = 'arcaneguilds:' + item_id
    SLOTS[form] += 1
    d = collections.OrderedDict()
    d['title'] = title
    d['school'] = 'arcaneguilds:' + school
    d['slot'] = SLOTS[form]
    d['role'] = role
    d['shape'] = shape
    d['cast'] = {'type': 'charge' if kind in ('wall', 'shield') else 'instant', 'windup_ticks': t.get('windup', windup)}
    d['cost'] = t.get('cost', cost)
    d['cooldown_ticks'] = t.get('cd', cd)
    d['damage'] = round(t.get('dmg', dmg) * RAR[rarity]) if dmg else 0
    d['range'] = t.get('range', rng)
    d['radius'] = t.get('radius', rad)
    d['max_targets'] = t.get('targets', tg)
    d['form'] = form
    d['behavior'] = beh
    base = t.get('preset', preset)
    LOOKS['arcaneguilds:' + key] = base
    d['fx'] = {'preset': 'arcaneguilds:' + key, 'seal': SEAL[school], 'tint': tint}
    d['element'] = element
    d['damage_type'] = dtype
    d['source'] = {'character': character, 'canon': canon}
    write_move(key, d)
    return 'arcaneguilds:' + key


def weapon_item(school, iid, title, rarity, source, icon, kind, spells_spec):
    e = collections.OrderedDict()
    e['id'] = 'arcaneguilds:' + iid
    e['title'] = title
    e['rarity'] = rarity
    e['source'] = source
    e['icon'] = icon
    e['kind'] = kind
    e['weapon'] = {'kind': kind, 'art': '', 'signature': ''}
    ITEMS[school].append(e)
    for sp in spells_spec:
        item_spell(*sp)


def simple_item(school, iid, title, rarity, source, icon, kind, spells_spec):
    e = collections.OrderedDict()
    e['id'] = 'arcaneguilds:' + iid
    e['title'] = title
    e['rarity'] = rarity
    e['source'] = source
    e['icon'] = icon
    e['kind'] = kind
    ITEMS[school].append(e)
    for sp in spells_spec:
        item_spell(*sp)


def slug_part(t):
    return re.sub('[^a-z]+', '_', t.split(': ')[-1].lower()).strip('_')


def soul(school, slug, title, rarity, family, tint, element, partial_spec, full_specs,
         canon=False, character='', fly=False, icon='minecraft:soul_lantern', pextra=None):
    pre = 'arcaneguilds:' + slug
    entry_id = 'arcaneguilds:soul_' + slug
    # Partial form (entered when drawn with G; never flies, only glides)
    pbeh = {
        'type': 'arcaneguilds:form', 'persist': True, 'drain_per_sec': 4.0,
        'melee_damage': round(10 * RAR[rarity], 1),
        'already_hint': 'Already transformed. Let the form go with V.',
        'look': 'soul_%s_partial' % slug,
    }
    pbeh.update(pextra or {})
    pd = collections.OrderedDict()
    pd['title'] = title + ' (Partial)'
    pd['school'] = 'arcaneguilds:' + school
    pd['slot'] = 1
    pd['role'] = 'single_target'
    pd['shape'] = 'strike'
    pd['cast'] = {'type': 'instant', 'windup_ticks': 10}
    pd['cost'] = 10
    pd['cooldown_ticks'] = 20
    pd['damage'] = round(10 * RAR[rarity])
    pd['range'] = 0
    pd['radius'] = 0
    pd['max_targets'] = 1
    pd['form'] = pre + '_partial'
    pd['behavior'] = pbeh
    pd['fx'] = {'preset': 'arcaneguilds:beast_arm', 'seal': SEAL[school], 'tint': tint}
    pd['element'] = element
    pd['damage_type'] = 'magic'
    pd['source'] = {'character': character, 'canon': canon}
    write_move(slug + '_partial', pd)

    # Partial spells (item: true, form_only: true, form: soul entry id)
    for sp_title, kind, extra, sp_canon in partial_spec:
        key = '%s_%s' % (slug, slug_part(sp_title))
        item_spell(key, sp_title, school, 'soul_' + slug, rarity, kind, tint, element,
                   extra=extra, canon=sp_canon, character=character)

    # Full form (V key while soul is drawn, Prestige I)
    fbeh = {
        'type': 'arcaneguilds:form', 'persist': True, 'full': True, 'prestige': 1,
        'role': ROLE[school], 'drain_per_sec': 6.0,
        'melee_damage': round(14 * RAR[rarity], 1), 'melee_cut': 0.75, 'other_cut': 0.8,
        'look': 'soul_' + slug,
        'already_hint': 'Already in %s. Press V to let it go.' % title,
    }
    if fly:
        fbeh.update({'wings': True, 'fly': True})
    fd = collections.OrderedDict()
    fd['title'] = title
    fd['school'] = 'arcaneguilds:' + school
    fd['slot'] = 2
    fd['role'] = 'defensive'
    fd['shape'] = 'armor'
    fd['cast'] = {'type': 'instant', 'windup_ticks': 14}
    fd['cost'] = 20
    fd['cooldown_ticks'] = 20
    fd['damage'] = round(14 * RAR[rarity])
    fd['range'] = 0
    fd['radius'] = 0
    fd['max_targets'] = 1
    fd['form'] = pre
    fd['behavior'] = fbeh
    fd['fx'] = {'preset': 'arcaneguilds:beast_arm', 'seal': SEAL[school], 'tint': tint}
    fd['element'] = element
    fd['damage_type'] = 'magic'
    fd['source'] = {'character': character, 'canon': canon}
    write_move(slug + '_full', fd)

    full_moves = []
    for i, (ftitle, fkind, fextra, fcanon) in enumerate(full_specs):
        fkey = '%s_full_%s' % (slug, slug_part(ftitle))
        role, shape, beh, look, windup, cost, cd, dmg, rng, rad, tg = K[fkind]
        beh = dict(beh)
        beh.update(fextra or {})
        beh['form_only'] = True
        md = collections.OrderedDict()
        md['title'] = ftitle
        md['school'] = 'arcaneguilds:' + school
        md['slot'] = 3 + i
        md['role'] = role
        md['shape'] = shape
        md['cast'] = {'type': 'charge' if fkind in ('wall', 'shield') else 'instant', 'windup_ticks': windup}
        md['cost'] = cost
        md['cooldown_ticks'] = cd
        md['damage'] = round(dmg * RAR[rarity]) if dmg else 0
        md['range'] = rng
        md['radius'] = rad
        md['max_targets'] = tg
        md['form'] = pre
        md['behavior'] = beh
        LOOKS['arcaneguilds:' + fkey] = look
        md['fx'] = {'preset': 'arcaneguilds:' + fkey, 'seal': SEAL[school], 'tint': tint}
        md['element'] = element
        md['damage_type'] = 'magic'
        md['source'] = {'character': character, 'canon': fcanon}
        write_move(fkey, md)
        full_moves.append('arcaneguilds:' + fkey)

    e = collections.OrderedDict()
    e['id'] = entry_id
    e['title'] = title
    e['rarity'] = rarity
    e['kind'] = family
    e['source'] = 'A soul from the series' if canon else 'A soul taken from a defeated monster'
    e['icon'] = icon
    e['form'] = 'arcaneguilds:' + slug + '_partial'
    e['moves'] = []
    e['full_form'] = 'arcaneguilds:' + slug + '_full'
    e['full_moves'] = full_moves
    e['source_mob'] = ''
    ITEMS[school].append(e)


# ==============================================================================
# 1. REQUIP (sword_magic): 6 Common + 6 Uncommon = 12 items, 18 spells
# ==============================================================================
S = 'sword_magic'
E = 'Erza Scarlet'
weapon_item(S, 'armor_heart_kreuz', 'Heart Kreuz Armor', 'common', "Erza's everyday steel-plate armour", 'minecraft:iron_chestplate', 'sword', [
    ('heart_kreuz_cross_cut', 'Heart Kreuz: Cross Cut', S, 'armor_heart_kreuz', 'common', 'lane', '#D0D6E0', 'physical', 'physical', None, False, E),
])
weapon_item(S, 'armor_piercing', 'Piercing Armor', 'common', "Erza's jousting knight armour", 'minecraft:iron_chestplate', 'spear', [
    ('piercing_lance_thrust', 'Piercing Armor: Lance Thrust', S, 'armor_piercing', 'common', 'dash', '#C0C8D4', 'physical', 'physical', None, False, E),
])
weapon_item(S, 'armor_rabbit', 'Rabbit Armor', 'common', "Erza's agile rabbit-themed armour", 'minecraft:leather_chestplate', 'sword', [
    ('rabbit_quick_slash', 'Rabbit Armor: Quick Slash', S, 'armor_rabbit', 'common', 'dash', '#E88898', 'physical', 'physical', None, False, E),
])
weapon_item(S, 'weapon_knight_halberd', "Knight's Halberd", 'common', 'A sturdy poleaxe from Erza\'s Requip stock', 'minecraft:iron_axe', 'axe', [
    ('knight_halberd_cleave', "Knight's Halberd: Sweeping Cleave", S, 'weapon_knight_halberd', 'common', 'burst', '#B8C0CC', 'physical', 'physical', None, False, E),
])
weapon_item(S, 'weapon_iron_crusher', 'Iron Crusher', 'common', 'A heavy Requip warhammer for breaking guards', 'minecraft:iron_pickaxe', 'hammer', [
    ('iron_crusher_ground_break', 'Iron Crusher: Ground Break', S, 'weapon_iron_crusher', 'common', 'delay', '#9AA2B0', 'physical', 'physical', None, False, E),
])
weapon_item(S, 'weapon_tempered_pike', 'Tempered Pike', 'common', 'A balanced Requip pike for long-reach thrusts', 'minecraft:iron_sword', 'spear', [
    ('tempered_pike_long_thrust', 'Tempered Pike: Long Thrust', S, 'weapon_tempered_pike', 'common', 'thin', '#B0C0D0', 'physical', 'physical', None, False, E),
])

weapon_item(S, 'armor_giants', "Giant's Armor", 'uncommon', "Erza's golden throwing armour", 'minecraft:golden_chestplate', 'spear', [
    ('giants_de_malevo_lance', "Giant's Armor: De-Malevo-Lance", S, 'armor_giants', 'uncommon', 'shot', '#E8C050', 'physical', 'physical', {'knockback': 0.6}, True, E),
    ('giants_titan_brace', "Giant's Armor: Titan Brace", S, 'armor_giants', 'uncommon', 'aura', '#D8A840', 'physical', 'magic', {'damage_reduction': 0.3}, False, E),
])
weapon_item(S, 'armor_wind_god', "Wind God's Armor", 'uncommon', "Erza's feathered wind armour", 'minecraft:chainmail_chestplate', 'axe', [
    ('wind_god_sword', "Wind God's Armor: Wind God Sword", S, 'armor_wind_god', 'uncommon', 'lane', '#98E8C0', 'wind', 'magic', {'knockback': 0.5}, True, E),
    ('wind_god_gale_ward', "Wind God's Armor: Gale Ward", S, 'armor_wind_god', 'uncommon', 'shield', '#B0F0D0', 'wind', 'magic', None, False, E),
])
weapon_item(S, 'armor_robe_of_yuen', 'Robe of Yūen', 'uncommon', "Erza's elastic kimono and katanas", 'minecraft:leather_chestplate', 'sword', [
    ('robe_of_yuen_silk_snare', 'Robe of Yūen: Silk Snare', S, 'armor_robe_of_yuen', 'uncommon', 'bind', '#C878B8', 'physical', 'magic', None, False, E),
    ('robe_of_yuen_elastic_slash', 'Robe of Yūen: Elastic Slash', S, 'armor_robe_of_yuen', 'uncommon', 'dash', '#D890C8', 'physical', 'physical', None, False, E),
])
weapon_item(S, 'armor_seduction', 'Seduction Armor', 'uncommon', "Erza's flashy, light armour built for speed and distraction", 'minecraft:leather_chestplate', 'sword', [
    ('seduction_sonic_slash', 'Seduction Armor: Sonic Slash', S, 'armor_seduction', 'uncommon', 'volley', '#E8B858', 'wind', 'physical', {'count': 5, 'spread_rad': 0.25}, False, E),
    ('seduction_swift_step', 'Seduction Armor: Swift Step', S, 'armor_seduction', 'uncommon', 'aura', '#F0C868', 'wind', 'magic', {'self_effects': 'speed:80:1'}, False, E),
])
weapon_item(S, 'armor_thousand_arms', 'Thousand Arms Armor', 'uncommon', "Erza's multi-armed combat armour", 'minecraft:golden_chestplate', 'hammer', [
    ('thousand_arms_scattering_of_spirits', 'Thousand Arms: Scattering of Spirits', S, 'armor_thousand_arms', 'uncommon', 'burst', '#D89860', 'physical', 'physical', None, True, E),
    ('thousand_arms_multi_guard', 'Thousand Arms: Multi-Guard', S, 'armor_thousand_arms', 'uncommon', 'shield', '#E0B078', 'physical', 'magic', None, False, E),
])
weapon_item(S, 'blade_benizakura', 'Demon Blade Benizakura', 'uncommon', "Erza's armorless crimson katana", 'minecraft:netherite_sword', 'sword', [
    ('benizakura_crimson_draw', 'Benizakura: Crimson Draw', S, 'blade_benizakura', 'uncommon', 'dash', '#E04058', 'physical', 'physical', None, False, E),
    ('benizakura_focus_edge', 'Benizakura: Focus Edge', S, 'blade_benizakura', 'uncommon', 'aura', '#F06070', 'physical', 'magic', {'melee_bonus': 1.25, 'self_effects': 'strength:60:0'}, False, E),
])

# ==============================================================================
# 2. GUNS MAGIC (guns_magic): 5 Common + 4 Uncommon = 9 items, 13 spells
# ==============================================================================
G = 'guns_magic'
PISTOL_ICON, RIFLE_ICON = 'arcaneguilds:alzack_focus', 'arcaneguilds:bisca_focus'
weapon_item(G, 'gun_iron_pistol', 'Iron Flintlock', 'common', 'A reliable single-barrel magic pistol', PISTOL_ICON, 'pistol', [
    ('iron_pistol_snap_shot', 'Snap Shot', G, 'gun_iron_pistol', 'common', 'shot', '#D8D8D8', 'physical', 'magic', None, False, ''),
])
weapon_item(G, 'gun_brass_revolver', 'Brass Revolver', 'common', 'A six-chamber revolver for steady fire', PISTOL_ICON, 'pistol', [
    ('brass_revolver_quick_six', 'Quick Six', G, 'gun_brass_revolver', 'common', 'spray', '#E0B860', 'physical', 'magic', None, False, ''),
])
weapon_item(G, 'gun_scout_carbine', 'Scout Carbine', 'common', 'A light carbine for mid-range shots', RIFLE_ICON, 'rifle', [
    ('scout_carbine_long_sight', 'Long Sight', G, 'gun_scout_carbine', 'common', 'gunlane', '#A8C8D8', 'physical', 'magic', None, False, ''),
])
weapon_item(G, 'gun_oak_musket', 'Oak Musket', 'common', 'A heavy long-barrel musket firing dense slugs', RIFLE_ICON, 'rifle', [
    ('oak_musket_heavy_slug', 'Heavy Slug', G, 'gun_oak_musket', 'common', 'shot', '#B08A60', 'physical', 'magic', {'knockback': 0.7}, False, ''),
])
weapon_item(G, 'gun_buckshot_pistol', 'Scatter Pistol', 'common', 'A wide-bore pistol firing spread pellets', PISTOL_ICON, 'pistol', [
    ('buckshot_pistol_spray', 'Buckshot Spray', G, 'gun_buckshot_pistol', 'common', 'spray', '#C89870', 'physical', 'magic', None, False, ''),
])

weapon_item(G, 'gun_spark_revolver', 'Spark Revolver', 'uncommon', 'A revolver loaded with crackling lightning rounds', PISTOL_ICON, 'pistol', [
    ('spark_revolver_spark_shot', 'Spark Shot', G, 'gun_spark_revolver', 'uncommon', 'shot', '#F2E65A', 'lightning', 'magic', None, False, ''),
    ('spark_revolver_static_burst', 'Static Burst', G, 'gun_spark_revolver', 'uncommon', 'burst', '#FFF088', 'lightning', 'magic', None, False, ''),
])
weapon_item(G, 'gun_cinder_pistol', 'Cinder Pistol', 'uncommon', 'A warm-barrel pistol firing burning embers', PISTOL_ICON, 'pistol', [
    ('cinder_pistol_cinder_round', 'Cinder Round', G, 'gun_cinder_pistol', 'uncommon', 'shot', '#FF7838', 'fire', 'magic', {'burn_ticks': 40}, False, ''),
    ('cinder_pistol_flash_powder', 'Flash Powder', G, 'gun_cinder_pistol', 'uncommon', 'delay', '#FFA848', 'fire', 'magic', {'effects': 'blindness:30:0'}, False, ''),
])
weapon_item(G, 'gun_gale_rifle', 'Gale Rifle', 'uncommon', 'A streamlined rifle whose rounds ride the wind', RIFLE_ICON, 'rifle', [
    ('gale_rifle_wind_piercer', 'Wind Piercer', G, 'gun_gale_rifle', 'uncommon', 'gunlane', '#98E8C8', 'wind', 'magic', None, False, ''),
    ('gale_rifle_tailwind_focus', 'Tailwind Focus', G, 'gun_gale_rifle', 'uncommon', 'aura', '#B8F0D8', 'wind', 'magic', {'self_effects': 'speed:80:0'}, False, ''),
])
weapon_item(G, 'gun_hunter_rifle', "Hunter's Long Rifle", 'uncommon', 'A scoped hunting rifle for tracking prey', RIFLE_ICON, 'rifle', [
    ('hunter_rifle_hawk_shot', 'Hawk Shot', G, 'gun_hunter_rifle', 'uncommon', 'seek', '#D8C090', 'physical', 'magic', None, False, ''),
    ('hunter_rifle_trail_snare', 'Trail Snare', G, 'gun_hunter_rifle', 'uncommon', 'bind', '#C0A878', 'physical', 'magic', None, False, ''),
])

# ==============================================================================
# 3. CARD MAGIC (card_magic): 5 Common + 4 Uncommon = 9 items, 13 spells
# ==============================================================================
C = 'card_magic'
CA = 'Cana Alberona'
DECK = 'arcaneguilds:cana_magic_deck'
simple_item(C, 'card_ember', 'Ember Card', 'common', 'A basic fire card that flicks hot sparks', DECK, 'flame', [
    ('card_ember_flick', 'Card Magic: Ember Flick', C, 'card_ember', 'common', 'shot', '#FF7A3A', 'fire', 'magic', {'burn_ticks': 30}, False, CA),
])
simple_item(C, 'card_spark', 'Spark Card', 'common', 'A crackling card holding a small static charge', DECK, 'storm', [
    ('card_static_draw', 'Card Magic: Static Draw', C, 'card_spark', 'common', 'shot', '#F2E65A', 'lightning', 'magic', None, False, CA),
])
simple_item(C, 'card_breeze', 'Breeze Card', 'common', 'A light wind card that cuts with sharp air', DECK, 'storm', [
    ('card_gale_flick', 'Card Magic: Gale Flick', C, 'card_breeze', 'common', 'cards', '#A8E8C8', 'wind', 'magic', None, False, CA),
])
simple_item(C, 'card_brook', 'Brook Card', 'common', 'A cool water card that splashes foes back', DECK, 'tide', [
    ('card_splash_deal', 'Card Magic: Splash Deal', C, 'card_brook', 'common', 'burst', '#5AB0F0', 'water', 'magic', {'knockback': 0.5}, False, CA),
])
simple_item(C, 'card_mist', 'Mist Card', 'common', 'A damp card that veils the caster in fog', DECK, 'tide', [
    ('card_mist_veil', 'Card Magic: Mist Veil', C, 'card_mist', 'common', 'shield', '#B0D8E8', 'water', 'magic', None, False, CA),
])

simple_item(C, 'card_cinder', 'Cinder Card', 'uncommon', 'An explosive ash card that flares on impact', DECK, 'flame', [
    ('card_cinder_burst', 'Card Magic: Cinder Burst', C, 'card_cinder', 'uncommon', 'delay', '#FF6830', 'fire', 'magic', {'burn_ticks': 40}, False, CA),
    ('card_flare_deal', 'Card Magic: Flare Deal', C, 'card_cinder', 'uncommon', 'shot', '#FF9050', 'fire', 'magic', None, False, CA),
])
simple_item(C, 'card_squall', 'Squall Card', 'uncommon', 'A gusty storm card that whips wind', DECK, 'storm', [
    ('card_squall_cut', 'Card Magic: Squall Cut', C, 'card_squall', 'uncommon', 'lane', '#98E8C8', 'wind', 'magic', None, False, CA),
    ('card_conversion', 'Card Magic: Card Conversion', C, 'card_squall', 'uncommon', 'aura', '#C0F0D8', 'wind', 'magic', {'self_effects': 'speed:60:1'}, True, CA),
])
simple_item(C, 'card_rain', 'Rain Card', 'uncommon', 'A downpour card that scatters water darts', DECK, 'tide', [
    ('card_rain_scatter', 'Card Magic: Rain Scatter', C, 'card_rain', 'uncommon', 'rain', '#4AA8E8', 'water', 'magic', None, False, CA),
    ('card_call_card', 'Card Magic: Call Card', C, 'card_rain', 'uncommon', 'aura', '#8AD0F8', 'light', 'magic', {'ally_radius': 8, 'self_effects': 'glowing:100:0'}, True, CA),
])
simple_item(C, 'card_flare', 'Flare Card', 'uncommon', 'A bright flame card firing fanned fire darts', DECK, 'flame', [
    ('card_flame_fan', 'Card Magic: Flame Fan', C, 'card_flare', 'uncommon', 'cards', '#FF7840', 'fire', 'magic', None, False, CA),
    ('card_warm_guard', 'Card Magic: Warm Guard', C, 'card_flare', 'uncommon', 'aura', '#FFA060', 'fire', 'magic', {'self_effects': 'fire_resistance:80:0', 'damage_reduction': 0.25}, False, CA),
])

# ==============================================================================
# 4. CELESTIAL SPIRIT (celestial_spirit): 12 Common + 10 Uncommon = 22 keys, 32 spells
# ==============================================================================
CS = 'celestial_spirit'
SILVER = 'minecraft:iron_nugget'
simple_item(CS, 'key_lepus', "Lepus's Key", 'common', 'Silver key of the Hare', SILVER, 'beast', [
    ('lepus_swift_hop', 'Lepus: Swift Hop', CS, 'key_lepus', 'common', 'dash', '#E8D8C8', 'celestial', 'magic', None, False, ''),
])
simple_item(CS, 'key_delphinus', "Delphinus's Key", 'common', 'Silver key of the Dolphin', SILVER, 'beast', [
    ('delphinus_wave_leap', 'Delphinus: Wave Leap', CS, 'key_delphinus', 'common', 'burst', '#6AB0F0', 'water', 'magic', None, False, ''),
])
simple_item(CS, 'key_columba', "Columba's Key", 'common', 'Silver key of the Dove', SILVER, 'ward', [
    ('columba_gentle_ward', 'Columba: Gentle Ward', CS, 'key_columba', 'common', 'shield', '#F0F4FF', 'light', 'magic', None, False, ''),
])
simple_item(CS, 'key_grus', "Grus's Key", 'common', 'Silver key of the Crane', SILVER, 'beast', [
    ('grus_wing_slice', 'Grus: Wing Slice', CS, 'key_grus', 'common', 'lane', '#C8E8E0', 'wind', 'magic', None, False, ''),
])
simple_item(CS, 'key_lacerta', "Lacerta's Key", 'common', 'Silver key of the Lizard', SILVER, 'beast', [
    ('lacerta_quick_dart', 'Lacerta: Quick Dart', CS, 'key_lacerta', 'common', 'shot', '#90C878', 'celestial', 'magic', None, False, ''),
])
simple_item(CS, 'key_tucana', "Tucana's Key", 'common', 'Silver key of the Toucan', SILVER, 'beast', [
    ('tucana_beak_strike', 'Tucana: Beak Strike', CS, 'key_tucana', 'common', 'dash', '#F0A848', 'celestial', 'magic', None, False, ''),
])
simple_item(CS, 'key_sculptor', "Sculptor's Key", 'common', 'Silver key of the Sculptor', SILVER, 'ward', [
    ('sculptor_stone_guard', 'Sculptor: Stone Guard', CS, 'key_sculptor', 'common', 'wall', '#B8B8C0', 'earth', 'magic', None, False, ''),
])
simple_item(CS, 'key_fornax', "Fornax's Key", 'common', 'Silver key of the Furnace', SILVER, 'star', [
    ('fornax_hearth_spark', 'Fornax: Hearth Spark', CS, 'key_fornax', 'common', 'shot', '#FF8840', 'fire', 'magic', {'burn_ticks': 30}, False, ''),
])
simple_item(CS, 'key_sagitta', "Sagitta's Key", 'common', 'Silver key of the Arrow', SILVER, 'blade', [
    ('sagitta_star_arrow', 'Sagitta: Star Arrow', CS, 'key_sagitta', 'common', 'thin', '#F0E8A0', 'light', 'magic', None, False, ''),
])
simple_item(CS, 'key_triangulum', "Triangulum's Key", 'common', 'Silver key of the Triangle', SILVER, 'star', [
    ('triangulum_prism_beam', 'Triangulum: Prism Beam', CS, 'key_triangulum', 'common', 'lane', '#D8E8FF', 'light', 'magic', None, False, ''),
])
simple_item(CS, 'key_apus', "Apus's Key", 'common', 'Silver key of the Bird of Paradise', SILVER, 'beast', [
    ('apus_breeze_spin', 'Apus: Breeze Spin', CS, 'key_apus', 'common', 'burst', '#98E8C8', 'wind', 'magic', None, False, ''),
])
simple_item(CS, 'key_norma', "Norma's Key", 'common', 'Silver key of the Rule', SILVER, 'blade', [
    ('norma_true_line', 'Norma: True Line', CS, 'key_norma', 'common', 'lane', '#D0D8F0', 'celestial', 'magic', None, False, ''),
])

simple_item(CS, 'key_cygnus', "Cygnus's Key", 'uncommon', 'Silver key of the Swan', SILVER, 'beast', [
    ('cygnus_swan_wing', 'Cygnus: Swan Wing', CS, 'key_cygnus', 'uncommon', 'volley', '#E8F0FF', 'wind', 'magic', None, False, ''),
    ('cygnus_feather_shield', 'Cygnus: Feather Shield', CS, 'key_cygnus', 'uncommon', 'shield', '#F4F8FF', 'wind', 'magic', None, False, ''),
])
simple_item(CS, 'key_draco', "Draco's Key", 'uncommon', 'Silver key of the Dragon', SILVER, 'beast', [
    ('draco_star_breath', 'Draco: Star Breath', CS, 'key_draco', 'uncommon', 'breath', '#FF9858', 'fire', 'magic', {'burn_ticks': 30}, False, ''),
    ('draco_scale_guard', 'Draco: Scale Guard', CS, 'key_draco', 'uncommon', 'aura', '#E0B070', 'celestial', 'magic', {'damage_reduction': 0.3}, False, ''),
])
simple_item(CS, 'key_pegasus', "Pegasus's Key", 'uncommon', 'Silver key of the Winged Horse', SILVER, 'beast', [
    ('pegasus_sky_gallop', 'Pegasus: Sky Gallop', CS, 'key_pegasus', 'uncommon', 'dash', '#E0F0FF', 'wind', 'magic', None, False, ''),
    ('pegasus_gust_hoof', 'Pegasus: Gust Hoof', CS, 'key_pegasus', 'uncommon', 'burst', '#C8E4F8', 'wind', 'magic', {'knockback': 0.7}, False, ''),
])
simple_item(CS, 'key_orion', "Orion's Key", 'uncommon', 'Silver key of the Hunter', SILVER, 'blade', [
    ('orion_belt_volley', 'Orion: Belt Volley', CS, 'key_orion', 'uncommon', 'volley', '#F8E8A0', 'light', 'magic', {'count': 3, 'spread_rad': 0.2}, False, ''),
    ('orion_hunters_spear', "Orion: Hunter's Spear", CS, 'key_orion', 'uncommon', 'lane', '#E8D890', 'light', 'magic', None, False, ''),
])
simple_item(CS, 'key_perseus', "Perseus's Key", 'uncommon', 'Silver key of the Hero', SILVER, 'blade', [
    ('perseus_mirror_shield', 'Perseus: Mirror Shield', CS, 'key_perseus', 'uncommon', 'shield', '#E0E8F8', 'light', 'magic', {'reflect': True}, False, ''),
    ('perseus_hero_slash', 'Perseus: Hero Slash', CS, 'key_perseus', 'uncommon', 'dash', '#D0DCF0', 'celestial', 'magic', None, False, ''),
])
simple_item(CS, 'key_cassiopeia', "Cassiopeia's Key", 'uncommon', 'Silver key of the Queen', SILVER, 'star', [
    ('cassiopeia_starlight_rain', 'Cassiopeia: Starlight Rain', CS, 'key_cassiopeia', 'uncommon', 'rain', '#E8D0FF', 'light', 'magic', None, False, ''),
    ('cassiopeia_crown_aura', 'Cassiopeia: Crown Aura', CS, 'key_cassiopeia', 'uncommon', 'aura', '#F0D8FF', 'light', 'magic', {'damage_reduction': 0.25, 'self_effects': 'resistance:60:0'}, False, ''),
])
simple_item(CS, 'key_andromeda', "Andromeda's Key", 'uncommon', 'Silver key of the Chained Maiden', SILVER, 'ward', [
    ('andromeda_star_chains', 'Andromeda: Star Chains', CS, 'key_andromeda', 'uncommon', 'bind', '#D8B8F0', 'celestial', 'magic', None, False, ''),
    ('andromeda_nebula_ward', 'Andromeda: Nebula Ward', CS, 'key_andromeda', 'uncommon', 'aura', '#C8A8E8', 'celestial', 'magic', {'projectile_cut': 0.5}, False, ''),
])
simple_item(CS, 'key_phoenix', "Phoenix's Key", 'uncommon', 'Silver key of the Phoenix', SILVER, 'star', [
    ('phoenix_ember_wing', 'Phoenix: Ember Wing', CS, 'key_phoenix', 'uncommon', 'volley', '#FF8040', 'fire', 'magic', {'burn_ticks': 30}, False, ''),
    ('phoenix_ash_mend', 'Phoenix: Ash Mend', CS, 'key_phoenix', 'uncommon', 'aura', '#FFB070', 'fire', 'magic', {'heal_hp': 3, 'self_effects': 'regeneration:60:0'}, False, ''),
])
simple_item(CS, 'key_ursa_minor', "Ursa Minor's Key", 'uncommon', 'Silver key of the Little Bear', SILVER, 'beast', [
    ('ursa_minor_north_star', 'Ursa Minor: North Star', CS, 'key_ursa_minor', 'uncommon', 'seek', '#D8E8FF', 'light', 'magic', None, False, ''),
    ('ursa_minor_cub_charge', 'Ursa Minor: Cub Charge', CS, 'key_ursa_minor', 'uncommon', 'dash', '#C0D8F0', 'celestial', 'magic', None, False, ''),
])
simple_item(CS, 'key_hydra', "Hydra's Key", 'uncommon', 'Silver key of the Water Snake', SILVER, 'beast', [
    ('hydra_fang_snap', 'Hydra: Fang Snap', CS, 'key_hydra', 'uncommon', 'dash', '#78B858', 'poison', 'magic', {'effects': 'poison:40:0'}, False, ''),
    ('hydra_venom_spray', 'Hydra: Venom Spray', CS, 'key_hydra', 'uncommon', 'volley', '#88C868', 'poison', 'magic', {'effects': 'poison:30:0'}, False, ''),
])

# ==============================================================================
# 5. TAKE OVER: DEMON (demon): 4 Common + 4 Uncommon = 8 souls
# ==============================================================================
soul('demon', 'goblin', 'Goblin Soul', 'common', 'fiend', '#6A9A4A', 'dark', [
    ('Goblin: Sneak Bite', 'dash', None, False),
], [
    ('Goblin: Club Smash', 'dash', {'knockback': 0.6}, False),
    ('Goblin: Pack Rush', 'volley', {'count': 4}, False),
    ('Goblin: Scrap Toss', 'shot', None, False),
    ('Goblin: Tough Hide', 'aura', {'damage_reduction': 0.25}, False),
])
soul('demon', 'gremlin', 'Gremlin Soul', 'common', 'fiend', '#5878A8', 'lightning', [
    ('Gremlin: Spark Pinch', 'shot', None, False),
], [
    ('Gremlin: Wire Snap', 'bind', None, False),
    ('Gremlin: Static Hop', 'dash', None, False),
    ('Gremlin: Jinx Bolt', 'shot', {'effects': 'weakness:40:0'}, False),
    ('Gremlin: Scuttle', 'aura', {'self_effects': 'speed:60:1'}, False),
], fly=True)
soul('demon', 'wisp', 'Wisp Soul', 'common', 'shadow', '#88C8E8', 'dark', [
    ('Wisp: Pale Flame', 'shot', None, False),
], [
    ('Wisp: Ghost Bolt', 'seek', None, False),
    ('Wisp: Drift Veil', 'aura', {'self_effects': 'slow_falling:80:0', 'projectile_cut': 0.5}, False),
    ('Wisp: Dusk Flare', 'delay', None, False),
    ('Wisp: Lantern Ring', 'burst', None, False),
])
soul('demon', 'ghoul', 'Ghoul Soul', 'common', 'wraith', '#788878', 'dark', [
    ('Ghoul: Chill Claw', 'dash', {'effects': 'slowness:30:0'}, False),
], [
    ('Ghoul: Crypt Swipe', 'dash', None, False),
    ('Ghoul: Bone Toss', 'volley', None, False),
    ('Ghoul: Dread Gaze', 'burst', {'effects': 'weakness:40:0'}, False),
    ('Ghoul: Grave Guard', 'shield', None, False),
])

soul('demon', 'kobold', 'Kobold Soul', 'uncommon', 'fiend', '#B06A4A', 'earth', [
    ('Kobold: Torch Swipe', 'dash', {'burn_ticks': 30}, False),
    ('Kobold: Tunnel Hop', 'burst', None, False),
], [
    ('Kobold: Pick Strike', 'lane', None, False),
    ('Kobold: Ember Breath', 'breath', {'burn_ticks': 30}, False),
    ('Kobold: Mine Blast', 'delay', None, False),
    ('Kobold: Stone Pelt', 'aura', {'damage_reduction': 0.3}, False),
])
soul('demon', 'banshee', 'Banshee Soul', 'uncommon', 'wraith', '#A8B8E0', 'dark', [
    ('Banshee: Wail', 'burst', {'effects': 'weakness:40:0'}, False),
    ('Banshee: Chill Mist', 'delay', {'effects': 'slowness:40:0'}, False),
], [
    ('Banshee: Shriek Wave', 'breath', None, False),
    ('Banshee: Pale Bind', 'bind', None, False),
    ('Banshee: Mourning Rain', 'rain', None, False),
    ('Banshee: Spirit Veil', 'aura', {'projectile_cut': 0.5}, False),
])
soul('demon', 'mephit', 'Mephit Soul', 'uncommon', 'ember', '#D85830', 'fire', [
    ('Mephit: Cinder Spit', 'shot', {'burn_ticks': 40}, False),
    ('Mephit: Ash Hop', 'dash', None, False),
], [
    ('Mephit: Smoke Burst', 'burst', {'effects': 'blindness:40:0'}, False),
    ('Mephit: Soot Volley', 'volley', {'burn_ticks': 30}, False),
    ('Mephit: Ember Dash', 'dash', {'burn_ticks': 30}, False),
    ('Mephit: Brimstone Guard', 'shield', None, False),
], fly=True)
soul('demon', 'sprite', 'Dark Sprite Soul', 'uncommon', 'shadow', '#7A4898', 'dark', [
    ('Dark Sprite: Needle', 'thin', None, False),
    ('Dark Sprite: Blink Step', 'aura', {'self_effects': 'speed:60:1'}, False),
], [
    ('Dark Sprite: Thorn Volley', 'volley', None, False),
    ('Dark Sprite: Gloom Lock', 'seek', None, False),
    ('Dark Sprite: Night Swirl', 'burst', None, False),
    ('Dark Sprite: Shadow Ward', 'shield', None, False),
], fly=True)

# ==============================================================================
# 6. TAKE OVER: BEAST (beast): 4 Common + 4 Uncommon = 8 souls
# ==============================================================================
E_ELFM = 'Elfman Strauss'
soul('beast', 'badger', 'Badger Soul', 'common', 'fang', '#6A625A', 'earth', [
    ('Badger: Dig Slash', 'dash', None, False),
], [
    ('Badger: Burrow Rush', 'dash', {'knockback': 0.6}, False),
    ('Badger: Claw Flurry', 'volley', None, False),
    ('Badger: Earth Toss', 'delay', None, False),
    ('Badger: Stubborn Hide', 'aura', {'damage_reduction': 0.3}, False),
])
soul('beast', 'hyena', 'Hyena Soul', 'common', 'fang', '#A88A58', 'physical', [
    ('Hyena: Snap Bite', 'dash', None, False),
], [
    ('Hyena: Pack Lunge', 'dash', None, False),
    ('Hyena: Cackle Wave', 'burst', {'effects': 'weakness:40:0'}, False),
    ('Hyena: Bone Crunch', 'lane', None, False),
    ('Hyena: Fleet Paws', 'aura', {'self_effects': 'speed:60:1'}, False),
])
soul('beast', 'goat', 'Mountain Goat Soul', 'common', 'brute', '#C8C0B4', 'physical', [
    ('Goat: Horn Butt', 'dash', {'knockback': 0.7}, False),
], [
    ('Goat: Cliff Leap', 'delay', None, False),
    ('Goat: Ram Charge', 'dash', {'knockback': 0.8}, False),
    ('Goat: Rock Kick', 'burst', None, False),
    ('Goat: Wool Guard', 'wall', None, False),
])
soul('beast', 'jackal', 'Jackal Soul', 'common', 'fang', '#C89858', 'earth', [
    ('Jackal: Quick Fang', 'dash', None, False),
], [
    ('Jackal: Sand Dash', 'dash', None, False),
    ('Jackal: Howl', 'burst', {'effects': 'weakness:40:0'}, False),
    ('Jackal: Snap Volley', 'volley', None, False),
    ('Jackal: Desert Step', 'aura', {'self_effects': 'speed:60:1'}, False),
])

soul('beast', 'sand_beast', 'Beast Soul: Sand Beast', 'uncommon', 'sand', '#D8B878', 'earth', [
    ('Sand Beast: Dune Crush', 'delay', None, False),
    ('Sand Beast: Grit Storm', 'burst', {'effects': 'blindness:40:0'}, False),
], [
    ('Sand Beast: Quicksand', 'bind', None, False),
    ('Sand Beast: Sand Pillar', 'lane', None, False),
    ('Sand Beast: Heavy Slam', 'dash', {'knockback': 0.7}, False),
    ('Sand Beast: Sand Armour', 'aura', {'damage_reduction': 0.3}, False),
], canon=True, character=E_ELFM)
soul('beast', 'lynx', 'Lynx Soul', 'uncommon', 'fang', '#C8B098', 'ice', [
    ('Lynx: Pounce', 'dash', None, False),
    ('Lynx: Silent Paw', 'aura', {'self_effects': 'speed:60:1'}, False),
], [
    ('Lynx: Claw Dance', 'volley', None, False),
    ('Lynx: Snow Leap', 'delay', None, False),
    ('Lynx: Keen Lock', 'seek', None, False),
    ('Lynx: Frost Fur', 'aura', {'damage_reduction': 0.25}, False),
])
soul('beast', 'bison', 'Bison Soul', 'uncommon', 'brute', '#5A4230', 'physical', [
    ('Bison: Stamp', 'burst', {'stun_ticks': 8}, False),
    ('Bison: Heavy Hide', 'aura', {'damage_reduction': 0.3}, False),
], [
    ('Bison: Herd Charge', 'dash', {'knockback': 0.8}, False),
    ('Bison: Ground Tremor', 'delay', None, False),
    ('Bison: Horn Toss', 'dash', {'vertical_push': 0.4}, False),
    ('Bison: Iron Coat', 'shield', None, False),
])
soul('beast', 'croc', 'Crocodile Soul', 'uncommon', 'plated', '#4A7A48', 'water', [
    ('Croc: Jaw Snap', 'bind', None, False),
    ('Croc: Scale Hide', 'aura', {'damage_reduction': 0.3}, False),
], [
    ('Croc: Death Roll', 'dash', None, False),
    ('Croc: Tail Sweep', 'burst', {'knockback': 0.7}, False),
    ('Croc: Swamp Lunge', 'lane', None, False),
    ('Croc: Thick Scales', 'wall', None, False),
])

# ==============================================================================
# 7. TAKE OVER: ANIMAL SOUL (animal_soul): 4 Common + 4 Uncommon = 8 souls
# ==============================================================================
L_LIS = 'Lisanna Strauss'
soul('animal_soul', 'fish', 'Animal Soul: Fish', 'common', 'fin', '#58B0E0', 'water', [
    ('Fish: Splash Dart', 'dash', None, False),
], [
    ('Fish: Stream Dash', 'dash', None, False),
    ('Fish: Bubble Pop', 'burst', None, False),
    ('Fish: Fin Slice', 'lane', None, False),
    ('Fish: Water Coat', 'aura', {'self_effects': 'dolphins_grace:120:0'}, False),
], canon=True, character=L_LIS)
soul('animal_soul', 'pig', 'Animal Soul: Pig', 'common', 'hoof', '#E8A8A8', 'physical', [
    ('Pig: Trot Charge', 'dash', {'knockback': 0.5}, False),
], [
    ('Pig: Snout Bump', 'dash', None, False),
    ('Pig: Mud Splash', 'delay', {'effects': 'slowness:40:0'}, False),
    ('Pig: Squeal', 'burst', None, False),
    ('Pig: Plump Guard', 'aura', {'damage_reduction': 0.25}, False),
], canon=True, character=L_LIS)
soul('animal_soul', 'crab', 'Animal Soul: Crab', 'common', 'scale', '#D85840', 'water', [
    ('Crab: Pinch', 'bind', None, False),
], [
    ('Crab: Snap Rush', 'dash', None, False),
    ('Crab: Shell Ward', 'shield', None, False),
    ('Crab: Bubble Spray', 'volley', None, False),
    ('Crab: Side Step', 'aura', {'damage_reduction': 0.25}, False),
], character=L_LIS)
soul('animal_soul', 'duck', 'Animal Soul: Duck', 'common', 'wing', '#E8D860', 'wind', [
    ('Duck: Wing Flap', 'burst', {'knockback': 0.5}, False),
], [
    ('Duck: Pond Dive', 'dash', None, False),
    ('Duck: Feather Toss', 'volley', None, False),
    ('Duck: Quack Wave', 'breath', None, False),
    ('Duck: Down Coat', 'aura', {'self_effects': 'slow_falling:80:0'}, False),
], fly=True, character=L_LIS)

soul('animal_soul', 'snake', 'Animal Soul: Snake', 'uncommon', 'scale', '#589858', 'poison', [
    ('Snake: Coil', 'bind', None, False),
    ('Snake: Fang Dart', 'dash', {'effects': 'poison:40:0'}, False),
], [
    ('Snake: Constrict', 'bind', None, False),
    ('Snake: Venom Spit', 'shot', {'effects': 'poison:40:0'}, False),
    ('Snake: Slither Dash', 'dash', None, False),
    ('Snake: Shed Skin', 'aura', {'self_effects': 'speed:60:1'}, False),
], canon=True, character=L_LIS)
soul('animal_soul', 'hawk', 'Animal Soul: Hawk', 'uncommon', 'wing', '#8A6A4A', 'wind', [
    ('Hawk: Swoop', 'dash', None, False),
    ('Hawk: Sharp Eye', 'seek', None, False),
], [
    ('Hawk: Dive Strike', 'delay', None, False),
    ('Hawk: Gale Wing', 'burst', {'knockback': 0.7}, False),
    ('Hawk: Feather Rain', 'rain', None, False),
    ('Hawk: Tailwind', 'aura', {'self_effects': 'speed:80:1'}, False),
], fly=True, character=L_LIS)
soul('animal_soul', 'otter', 'Animal Soul: Otter', 'uncommon', 'fin', '#8A6848', 'water', [
    ('Otter: River Dash', 'dash', None, False),
    ('Otter: Pebble Toss', 'shot', None, False),
], [
    ('Otter: Spin Dive', 'dash', None, False),
    ('Otter: Whirlpool', 'burst', {'knockback': -0.4}, False),
    ('Otter: Shell Smash', 'delay', None, False),
    ('Otter: Slick Fur', 'aura', {'self_effects': 'dolphins_grace:120:0,speed:60:0'}, False),
], character=L_LIS)
soul('animal_soul', 'deer', 'Animal Soul: Deer', 'uncommon', 'hoof', '#B08050', 'physical', [
    ('Deer: Antler Rush', 'dash', {'knockback': 0.6}, False),
    ('Deer: Swift Bound', 'aura', {'self_effects': 'speed:60:1,jump_boost:60:1'}, False),
], [
    ('Deer: Forest Leap', 'delay', None, False),
    ('Deer: Hoof Kick', 'dash', None, False),
    ('Deer: Wind Trail', 'lane', None, False),
    ('Deer: Calm Coat', 'shield', None, False),
], character=L_LIS)

# Update all 7 item schools with arsenal_target and new Common/Uncommon entries
for school in ARSENAL_TARGETS:
    p = os.path.join(SCHOOLS, school + '.json')
    d = json.load(open(p), object_pairs_hook=collections.OrderedDict)
    d['arsenal_target'] = ARSENAL_TARGETS[school]
    if school == 'card_magic':
        for a in d.get('arsenal', []):
            if a['id'] == 'arcaneguilds:card_lightning' and 'kind' not in a:
                a['kind'] = 'storm'
    new_entries = ITEMS.get(school, [])
    by_id = {e['id']: e for e in new_entries}
    updated = [by_id.get(a['id'], a) for a in d.get('arsenal', [])]
    have = {a['id'] for a in updated}
    updated += [e for e in new_entries if e['id'] not in have]
    d['arsenal'] = updated
    if school in ('demon', 'beast', 'animal_soul'):
        pool = d.get('pool_moves', [])
        for e in new_entries:
            for m in e.get('full_moves', []):
                if m not in pool:
                    pool.append(m)
        d['pool_moves'] = pool
    open(p, 'w').write(json.dumps(d, indent=2, ensure_ascii=False) + '\n')

# Write ItemLooks.java cleanly
with open(LOOKS_JAVA, 'w') as f:
    f.write('package com.arcaneguilds.magic.kit;\n\nimport java.util.Map;\n\n')
    f.write('/**\n * Step 3.9 and 3.10 item and soul spells: each has its own preset id (= move id, the Step 2.15 rule),\n')
    f.write(" * drawn with the look it names here, recoloured by the move's fx tint. Generated by tools/data/items39a.py,\n")
    f.write(' * items39b.py, items39c.py and items310.py; do not edit by hand.\n */\n')
    f.write('public final class ItemLooks {\n    private ItemLooks() {}\n\n    public static final Map<String, String> BASE = Map.ofEntries(\n')
    f.write(',\n'.join('            Map.entry("%s", "%s")' % kv for kv in LOOKS.items()))
    f.write(');\n}\n')

print('step 3.10 generated:', sum(len(v) for v in ITEMS.values()), 'items/souls,',
      len(GENERATED_IDS), 'move files written,', len(LOOKS), 'looks total')
