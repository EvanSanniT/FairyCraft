"""Step 3.9c: Rare to Legendary souls for Demon, Beast and Animal Soul (8 each). Every soul teaches a partial
transformation plus 1-2 partial spells (Rare 2 in all, Epic and Legendary 3) and, from Prestige I, a full form (V key)
with 4 spells of its own (Evan, Dec 14). Run after items39a.py and items39b.py: python3 tools/data/items39c.py <root>."""
import json, os, re, sys, collections
from spell_audit_fixes import apply_spell_fix
ROOT = sys.argv[1]
MOVES = os.path.join(ROOT, 'common/src/main/resources/data/arcaneguilds/magic/moves')
SCHOOLS = os.path.join(ROOT, 'common/src/main/resources/data/arcaneguilds/magic/schools')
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

K['breath'] = ('single_target', 'lane', {'type': 'arcaneguilds:lane', 'width': 1.1, 'pierce': True}, 'arcaneguilds:darkness_wave', 10, 12, 40, 12, 14, 1.1, 4)
SCHOOL_OF = {'demon': 'demon', 'beast': 'beast', 'animal': 'animal_soul'}
SEAL = {'demon': 'demon', 'beast': 'beast', 'animal': 'animal_soul'}
ROLE = {'demon': 'attacker', 'beast': 'tank', 'animal': 'speed'}
# Every soul draws its own body (client fx/SoulShapes, Evan Dec 14): look soul_<slug> / soul_<slug>_partial.
LOOKS = collections.OrderedDict()
ENTRIES = collections.defaultdict(list)

def write(key, d):
    apply_spell_fix(key, d)
    with open(os.path.join(MOVES, key + '.json'), 'w') as f: f.write(json.dumps(d, indent=2, ensure_ascii=False) + '\n')

def move(key, title, magic, slot, kind, tint, element, rarity, form=None, full=False, extra=None, canon=False, character=''):
    role, shape, beh, look, windup, cost, cd, dmg, rng, rad, tg = K[kind]
    beh = dict(beh); beh.update(extra or {})
    if full: beh['form_only'] = True
    d = collections.OrderedDict()
    d['title'] = title; d['school'] = 'arcaneguilds:' + SCHOOL_OF[magic]; d['slot'] = slot; d['role'] = role; d['shape'] = shape
    d['cast'] = {'type': 'charge' if kind == 'shield' else 'instant', 'windup_ticks': windup}
    d['cost'] = cost; d['cooldown_ticks'] = cd
    d['damage'] = round(dmg * RAR[rarity]) if dmg else 0
    d['range'] = rng; d['radius'] = rad; d['max_targets'] = tg
    if form: d['form'] = form
    d['behavior'] = beh
    if full:
        LOOKS['arcaneguilds:' + key] = look
        preset = 'arcaneguilds:' + key
    else:
        preset = look
    d['fx'] = {'preset': preset, 'seal': SEAL[magic], 'tint': tint}
    d['element'] = element; d['damage_type'] = 'magic'
    d['source'] = {'character': character, 'canon': canon}
    write(key, d)
    return 'arcaneguilds:' + key

def soul(magic, slug, title, rarity, tint, element, partial, fulls, canon=False, character='', fly=False, icon='minecraft:soul_lantern'):
    """partial: [(title, kind, extra)] - the first is the partial transformation itself; fulls: 4 x (title, kind, extra)."""
    pre = 'arcaneguilds:' + slug
    # The partial transformation: a held form like Iron Bull (partial forms only glide, never fly).
    ptitle, pextra = partial[0]
    beh = {'type': 'arcaneguilds:form', 'persist': True, 'drain_per_sec': 4.0, 'melee_damage': round(10 * RAR[rarity], 1),
           'already_hint': 'Already transformed. Let the form go with V.', 'look': 'soul_%s_partial' % slug}
    beh.update(pextra or {})
    d = collections.OrderedDict()
    d['title'] = ptitle; d['school'] = 'arcaneguilds:' + SCHOOL_OF[magic]; d['slot'] = 1; d['role'] = 'single_target'; d['shape'] = 'strike'
    d['cast'] = {'type': 'instant', 'windup_ticks': 10}; d['cost'] = 10; d['cooldown_ticks'] = 20
    d['damage'] = round(10 * RAR[rarity]); d['range'] = 0; d['radius'] = 0; d['max_targets'] = 1
    d['form'] = pre + '_partial'; d['behavior'] = beh
    d['fx'] = {'preset': 'arcaneguilds:beast_arm', 'seal': SEAL[magic], 'tint': tint}
    d['element'] = element; d['damage_type'] = 'magic'; d['source'] = {'character': character, 'canon': canon}
    write(slug + '_partial', d)
    moves = []
    for i, (t, kind, extra) in enumerate(partial[1:]):
        moves.append(move('%s_%s' % (slug, re.sub('[^a-z]+', '_', t.split(': ')[-1].lower()).strip('_')), t, magic, 2 + i, kind,
                          tint, element, rarity, extra=extra, canon=False, character=character))
    # The full form (V key, Prestige I), its own loadout of 4.
    fbeh = {'type': 'arcaneguilds:form', 'persist': True, 'full': True, 'prestige': 1, 'role': ROLE[magic], 'drain_per_sec': 6.0,
            'melee_damage': round(14 * RAR[rarity], 1), 'melee_cut': .75, 'other_cut': .8, 'look': 'soul_' + slug,
            'already_hint': 'Already in %s. Press V to let it go.' % title}
    if fly: fbeh.update({'wings': True, 'fly': True})
    d = collections.OrderedDict()
    d['title'] = title; d['school'] = 'arcaneguilds:' + SCHOOL_OF[magic]; d['slot'] = 2; d['role'] = 'defensive'; d['shape'] = 'armor'
    d['cast'] = {'type': 'instant', 'windup_ticks': 14}; d['cost'] = 20; d['cooldown_ticks'] = 20
    d['damage'] = round(14 * RAR[rarity]); d['range'] = 0; d['radius'] = 0; d['max_targets'] = 1
    d['form'] = pre; d['behavior'] = fbeh
    d['fx'] = {'preset': 'arcaneguilds:beast_arm', 'seal': SEAL[magic], 'tint': tint}
    d['element'] = element; d['damage_type'] = 'magic'; d['source'] = {'character': character, 'canon': canon}
    write(slug + '_full', d)
    full_moves = []
    for i, (t, kind, extra) in enumerate(fulls):
        full_moves.append(move('%s_full_%s' % (slug, re.sub('[^a-z]+', '_', t.split(': ')[-1].lower()).strip('_')), t, magic, 3 + i, kind,
                               tint, element, rarity, form=pre, full=True, extra=extra, character=character))
    e = collections.OrderedDict()
    e['id'] = 'arcaneguilds:soul_' + slug; e['title'] = title; e['rarity'] = rarity
    e['source'] = 'A soul taken from a defeated monster' if not canon else 'A soul from the series'
    e['icon'] = icon; e['form'] = 'arcaneguilds:' + slug + '_partial'; e['moves'] = moves
    e['full_form'] = 'arcaneguilds:' + slug + '_full'; e['full_moves'] = full_moves; e['source_mob'] = ''
    ENTRIES[SCHOOL_OF[magic]].append(e)

M = 'Mirajane Strauss'
E, L = 'Elfman Strauss', 'Lisanna Strauss'
# ---------- Demon ----------
soul('demon', 'sitri', 'Satan Soul: Sitri', 'legendary', '#E0502A', 'fire', [
    ('Sitri: Flame Wing Strike', None), ('Sitri: Demon Flare', 'burst', {'burn_ticks': 60}), ('Sitri: Blaze Guard', 'aura', {'damage_reduction': .3})], [
    ('Sitri: Inferno Pillar', 'delay', {'burn_ticks': 60}), ('Sitri: Hellfire Rush', 'dash', {'burn_ticks': 40}),
    ('Sitri: Crimson Wings', 'volley', {'burn_ticks': 30}), ("Sitri: Demon Lord's Roar", 'breath', {'burn_ticks': 60})], canon=True, character=M, fly=True)
soul('demon', 'halphas', 'Satan Soul: Halphas', 'epic', '#3A2A5A', 'dark', [
    ('Halphas: Dark Feathers', None), ('Halphas: Shadow Dive', 'dash', None), ('Halphas: Night Veil', 'delay', {'effects': 'blindness:40:0'})], [
    ('Halphas: Raven Storm', 'volley', None), ('Halphas: Eclipse Talon', 'dash', {'knockback': .6}),
    ('Halphas: Black Gale', 'burst', {'knockback': .8}), ('Halphas: Abyss Wing', 'aura', {'projectile_cut': .5})], canon=True, character=M, fly=True)
soul('demon', 'alegria', 'Satan Soul: Alegria', 'epic', '#E870B0', 'dark', [
    ('Alegria: Joy Burst', None), ('Alegria: Laughing Chains', 'bind', None), ('Alegria: Mirth Shield', 'shield', None)], [
    ('Alegria: Carnival', 'rain', None), ("Alegria: Jester's Dance", 'dash', {'max_hits_per_target': 2, 'reset_immunity': True}),
    ('Alegria: Glee Bomb', 'delay', None), ('Alegria: Final Laugh', 'burst', {'effects': 'weakness:60:0'})], canon=True, character=M)
soul('demon', 'gorgon', 'Gorgon Soul', 'epic', '#6A8A4A', 'poison', [
    ('Gorgon: Stone Gaze', None), ('Gorgon: Serpent Hair', 'volley', {'effects': 'poison:40:0'}), ('Gorgon: Scale Guard', 'aura', {'damage_reduction': .3})], [
    ('Gorgon: Petrify Wave', 'burst', {'effects': 'slowness:60:3'}), ('Gorgon: Coil Crush', 'bind', None),
    ('Gorgon: Snake Pit', 'delay', {'effects': 'poison:60:0'}), ('Gorgon: Medusa Eye', 'lane', {'stun_ticks': 14})])
soul('demon', 'imp', 'Imp Soul', 'rare', '#C04A3A', 'fire', [
    ('Imp: Claw Swipe', None), ('Imp: Spark Hop', 'dash', {'burn_ticks': 30})], [
    ('Imp: Mischief Swarm', 'volley', None), ('Imp: Hex Bolt', 'shot', {'effects': 'weakness:40:0'}),
    ('Imp: Prank Blast', 'burst', None), ('Imp: Pitchfork Rush', 'dash', None)])
soul('demon', 'gargoyle', 'Gargoyle Soul', 'rare', '#7A7A80', 'earth', [
    ('Gargoyle: Stone Skin', {'melee_cut': .7}), ('Gargoyle: Dive Crash', 'delay', {'stun_ticks': 8})], [
    ('Gargoyle: Rubble Storm', 'rain', None), ('Gargoyle: Granite Fist', 'dash', {'knockback': .6}),
    ('Gargoyle: Statue Guard', 'shield', None), ('Gargoyle: Spire Drop', 'delay', None)], fly=True)
soul('demon', 'hellhound', 'Hellhound Soul', 'rare', '#E06A2A', 'fire', [
    ('Hellhound: Fire Bite', None), ('Hellhound: Howl', 'burst', {'effects': 'weakness:40:0'})], [
    ('Hellhound: Flame Pack', 'volley', {'burn_ticks': 30}), ('Hellhound: Ember Trail', 'lane', {'burn_ticks': 40}),
    ('Hellhound: Cinder Maw', 'dash', {'burn_ticks': 40}), ('Hellhound: Hunt', 'aura', {'self_effects': 'speed:60:1'})])
soul('demon', 'shade', 'Shade Soul', 'rare', '#2A2A3A', 'dark', [
    ('Shade: Shadow Grab', None), ('Shade: Fade', 'aura', {'self_effects': 'invisibility:40:0', 'projectile_cut': .6})], [
    ('Shade: Umbral Wave', 'breath', None), ('Shade: Night Hands', 'bind', None),
    ('Shade: Dusk Step', 'dash', None), ('Shade: Black Mist', 'delay', {'effects': 'blindness:40:0'})])
# ---------- Beast ----------
soul('beast', 'weretiger', 'Beast Soul: Weretiger', 'legendary', '#E8A040', 'physical', [
    ('Weretiger: Claw Rush', None), ('Weretiger: Pounce', 'dash', {'knockback': .5}), ('Weretiger: Tiger Roar', 'burst', {'effects': 'weakness:60:0'})], [
    ('Weretiger: Fang Storm', 'volley', None), ('Weretiger: Stalk', 'aura', {'self_effects': 'speed:80:1,invisibility:30:0'}),
    ('Weretiger: Maul', 'dash', {'max_hits_per_target': 2, 'reset_immunity': True}), ('Weretiger: King of Beasts', 'burst', {'knockback': .9, 'stun_ticks': 10})], canon=True, character=E)
soul('beast', 'vulcan', 'Vulcan Soul', 'epic', '#E8E0D0', 'physical', [
    ('Vulcan: Ape Smash', None), ('Vulcan: Boulder Toss', 'shot', {'knockback': .6}), ('Vulcan: Chest Pound', 'aura', {'damage_reduction': .3, 'self_effects': 'strength:60:0'})], [
    ('Vulcan: Rampage', 'dash', {'knockback': .9}), ('Vulcan: Avalanche Slam', 'burst', {'stun_ticks': 10}),
    ('Vulcan: Ape Leap', 'delay', None), ('Vulcan: Thunder Clap', 'burst', {'knockback': .6, 'effects': 'slowness:40:1'})], canon=True)
soul('beast', 'forest_vulcan', 'Forest Vulcan Soul', 'epic', '#6A9A4A', 'earth', [
    ('Forest Vulcan: Vine Lash', None), ('Forest Vulcan: Rage', 'aura', {'self_effects': 'strength:80:0,speed:80:0'}), ('Forest Vulcan: Tree Slam', 'delay', {'stun_ticks': 8})], [
    ('Forest Vulcan: Root Snare', 'bind', None), ('Forest Vulcan: Timber Fall', 'delay', None),
    ('Forest Vulcan: Wild Howl', 'burst', {'effects': 'weakness:40:0'}), ('Forest Vulcan: Thorn Hide', 'aura', {'damage_reduction': .35})], canon=True)
soul('beast', 'wyvern', 'Wyvern Soul', 'epic', '#4A8A6A', 'poison', [
    ('Wyvern: Tail Whip', None), ('Wyvern: Gust Wings', 'burst', {'knockback': .9}), ('Wyvern: Venom Bite', 'dash', {'effects': 'poison:60:0'})], [
    ('Wyvern: Sky Dive', 'delay', None), ('Wyvern: Poison Breath', 'breath', {'effects': 'poison:60:0'}),
    ('Wyvern: Wing Storm', 'volley', None), ('Wyvern: Scale Armour', 'aura', {'damage_reduction': .35})], fly=True)
soul('beast', 'boar', 'Boar Soul', 'rare', '#8A5A3A', 'physical', [
    ('Boar: Tusk Charge', None), ('Boar: Thick Hide', 'aura', {'damage_reduction': .3})], [
    ('Boar: Stampede', 'dash', {'knockback': .9}), ('Boar: Mud Wallow', 'delay', {'effects': 'slowness:60:1'}),
    ('Boar: Gore', 'dash', None), ('Boar: Root Up', 'burst', {'vertical_push': .5})])
soul('beast', 'wolf', 'Wolf Soul', 'rare', '#9A9AA8', 'physical', [
    ('Wolf: Fang', None), ('Wolf: Pack Howl', 'aura', {'ally_radius': 6, 'self_effects': 'strength:60:0'})], [
    ('Wolf: Moon Howl', 'burst', {'effects': 'weakness:40:0'}), ('Wolf: Hunt Dash', 'dash', None),
    ('Wolf: Rend', 'dash', {'max_hits_per_target': 2, 'reset_immunity': True}), ('Wolf: Lone Fang', 'lane', None)])
soul('beast', 'gorilla', 'Gorilla Soul', 'rare', '#3A3A3A', 'physical', [
    ('Gorilla: Ground Pound', None), ('Gorilla: Grapple', 'bind', None)], [
    ('Gorilla: Jungle Slam', 'burst', {'stun_ticks': 8}), ('Gorilla: Rock Hurl', 'shot', {'knockback': .5}),
    ('Gorilla: Silverback', 'aura', {'damage_reduction': .3}), ('Gorilla: Knuckle Rush', 'dash', None)])
soul('beast', 'rhino', 'Rhino Soul', 'rare', '#8A8A90', 'physical', [
    ('Rhino: Horn Rush', None), ('Rhino: Armour Plate', 'aura', {'damage_reduction': .35})], [
    ('Rhino: Juggernaut', 'dash', {'knockback': 1.0}), ('Rhino: Quake Stomp', 'burst', {'stun_ticks': 8}),
    ('Rhino: Horn Toss', 'dash', {'vertical_push': .5}), ('Rhino: Iron Hide Wall', 'shield', None)])
# ---------- Animal Soul ----------
soul('animal', 'griffin', 'Animal Soul: Griffin', 'legendary', '#E8C060', 'wind', [
    ('Griffin: Talon Dive', None), ('Griffin: Wing Gale', 'burst', {'knockback': .9}), ('Griffin: Sky Guard', 'aura', {'projectile_cut': .5})], [
    ('Griffin: Storm Talons', 'dash', {'max_hits_per_target': 2, 'reset_immunity': True}), ('Griffin: Sun Screech', 'burst', {'effects': 'blindness:40:0'}),
    ('Griffin: Feather Rain', 'rain', None), ('Griffin: Royal Wings', 'aura', {'self_effects': 'speed:80:1', 'damage_reduction': .25})], fly=True, character=L)
soul('animal', 'fox', 'Animal Soul: Fox', 'epic', '#E8804A', 'fire', [
    ('Fox: Foxfire', None), ('Fox: Trick Step', 'aura', {'self_effects': 'speed:40:2', 'projectile_cut': .6}), ('Fox: Illusion', 'delay', {'effects': 'blindness:40:0'})], [
    ('Fox: Nine Flames', 'volley', {'burn_ticks': 30}), ('Fox: Phantom Fox', 'seek', None),
    ('Fox: Spirit Pounce', 'dash', None), ('Fox: Mirage', 'aura', {'self_effects': 'invisibility:40:0'})], character=L)
soul('animal', 'owl', 'Animal Soul: Owl', 'epic', '#A88A6A', 'wind', [
    ('Owl: Night Eyes', {'self_effects': 'night_vision:200:0'}), ('Owl: Silent Swoop', 'dash', None), ('Owl: Hoot', 'burst', {'effects': 'slowness:40:1'})], [
    ('Owl: Moon Dive', 'delay', None), ('Owl: Feather Blades', 'volley', None),
    ('Owl: Wise Ward', 'shield', None), ('Owl: Night Flight', 'aura', {'self_effects': 'speed:80:1'})], fly=True, character=L)
soul('animal', 'dolphin', 'Animal Soul: Dolphin', 'epic', '#6AB0E0', 'water', [
    ('Dolphin: Water Jump', {'self_effects': 'dolphins_grace:200:0'}), ('Dolphin: Sonar', 'burst', {'effects': 'glowing:100:0'}), ('Dolphin: Tail Splash', 'burst', {'knockback': .6})], [
    ('Dolphin: Tidal Leap', 'dash', {'vertical_push': .4}), ('Dolphin: Bubble Ring', 'delay', {'effects': 'slowness:40:1'}),
    ('Dolphin: Echo Blast', 'lane', None), ('Dolphin: Wave Ride', 'aura', {'self_effects': 'speed:80:1,dolphins_grace:80:0'})], character=L)
soul('animal', 'squirrel', 'Animal Soul: Squirrel', 'rare', '#B07A4A', 'physical', [
    ('Squirrel: Nut Barrage', None), ('Squirrel: Scurry', 'aura', {'self_effects': 'speed:60:2'})], [
    ('Squirrel: Acorn Storm', 'volley', None), ('Squirrel: Tree Hop', 'dash', None),
    ('Squirrel: Cheek Stuff', 'aura', {'heal_hp': 3}), ('Squirrel: Glide', 'aura', {'self_effects': 'slow_falling:100:0,speed:60:0'})], character=L)
soul('animal', 'frog', 'Animal Soul: Frog', 'rare', '#6AB04A', 'poison', [
    ('Frog: Tongue Pull', None), ('Frog: Leap', 'aura', {'self_effects': 'jump_boost:60:2'})], [
    ('Frog: Big Leap', 'delay', None), ('Frog: Toxic Skin', 'aura', {'damage_reduction': .25}),
    ('Frog: Croak Wave', 'burst', {'effects': 'slowness:40:1'}), ('Frog: Lily Pad', 'shield', None)], character=L)
soul('animal', 'bat', 'Animal Soul: Bat', 'rare', '#4A3A5A', 'dark', [
    ('Bat: Echo Screech', None), ('Bat: Night Flap', 'aura', {'self_effects': 'slow_falling:60:0'})], [
    ('Bat: Swarm', 'volley', None), ('Bat: Blood Bite', 'dash', {'heal_hp': 2}),
    ('Bat: Sonic Wave', 'lane', {'effects': 'nausea:60:0'}), ('Bat: Night Wings', 'aura', {'self_effects': 'speed:80:1,night_vision:200:0'})], fly=True, character=L)
soul('animal', 'turtle', 'Animal Soul: Turtle', 'rare', '#4A8A5A', 'water', [
    ('Turtle: Shell Guard', {'melee_cut': .6}), ('Turtle: Shell Spin', 'dash', None)], [
    ('Turtle: Fortress', 'shield', None), ('Turtle: Shell Bash', 'dash', {'knockback': .7}),
    ('Turtle: Slow Wave', 'burst', {'effects': 'slowness:60:2'}), ('Turtle: Ancient Ward', 'aura', {'damage_reduction': .4})], character=L)

for school, entries in ENTRIES.items():
    p = os.path.join(SCHOOLS, school + '.json')
    d = json.load(open(p), object_pairs_hook=collections.OrderedDict)
    have = {a['id'] for a in d.get('arsenal', [])}
    d['arsenal'] = d.get('arsenal', []) + [e for e in entries if e['id'] not in have]
    # KitRules: what a soul teaches sits in the magic's pool (learned only through the soul).
    for e in entries:
        for m in e['moves'] + e['full_moves']:
            if m not in d['pool_moves']: d['pool_moves'].append(m)
    open(p, 'w').write(json.dumps(d, indent=2, ensure_ascii=False) + '\n')

old = collections.OrderedDict(re.findall(r'Map\.entry\("([^"]+)", "([^"]+)"\)', open(LOOKS_JAVA).read()))
old.update(LOOKS)
with open(LOOKS_JAVA, 'w') as f:
    f.write('package com.arcaneguilds.magic.kit;\n\nimport java.util.Map;\n\n')
    f.write('/**\n * Step 3.9 item and soul spells: each has its own preset id (= move id, the Step 2.15 rule), drawn with the look\n')
    f.write(" * it names here, recoloured by the move's fx tint. Generated by tools/data/items39a.py, items39b.py and items39c.py;\n * do not edit by hand.\n */\n")
    f.write('public final class ItemLooks {\n    private ItemLooks() {}\n\n    public static final Map<String, String> BASE = Map.ofEntries(\n')
    f.write(',\n'.join('            Map.entry("%s", "%s")' % kv for kv in old.items()))
    f.write(');\n}\n')
print('souls', sum(len(v) for v in ENTRIES.values()), 'full spells', len(LOOKS), 'looks total', len(old))
