"""Step 4.6 pool wave A (Phase 4 plan section 5): every school's regular pool grows by 8 moves (to 12 with the starters).

Names approved by Evan (card, Dec 19 23:28 UTC): /mnt/project-files/magic/step-4.6/names-wave-a.md (canon first).
Each new move copies the numbers of a donor move of the same kind (attack, area, bind or guard) and tier
(Lost Magic pool or regular pool), so it stays inside its balance band; it takes its own school's element, seal,
tint, item or form. Looks are borrowed from the donor and tinted for now (own looks: later polish, like step 4.2).
Iced Shell (Ice-Make) is special: it sits on the Prestige V rung and runs the IcedShell rule (Evan, Dec 19).
Run from the repo root: python3 tools/data/pools46.py   (run it once; it skips moves that already exist)
"""
import json, glob, os, re, zlib
from spell_audit_fixes import apply_spell_fix

ROOT = "common/src/main/resources/data/arcaneguilds/magic"
LANG = "common/src/main/resources/assets/arcaneguilds/lang/en_us.json"

N = {
 "ice_make": "C Ice-Make: Hammer|C Ice-Make: Super Freeze Arrow|C Ice-Make: Prison|C Ice-Make: Battle Axe|C Ice-Make: Ice Geyser|C Ice-Make: Cold Excalibur|C Ice-Make: Ice Impact|C Iced Shell",
 "fire": "C Orange Fire|C Yellow Fire|O Fire Pillar|O Ember Whip|O Flame Coil|O Heat Haze|O Firewall Sweep|O Searing Brand",
 "water": "C Water Jigsaw|C Sierra|C Water Ray|C Water Cyclone|C Water Dome|C Water Claw|C Water Bubbles|O Tidal Sweep",
 "wind": "C Emera Baram|O Wind Barrier|O Gale Lance|O Downdraft|O Cyclone Snare|O Razor Gust|O Tailwind Veil|O Vacuum Burst",
 "earth": "C Rumbling Mt. Fuji|C Rock Mountain|C Supreme King Rock Crush|C Iron Rock Wall: Continuous Formation|C Iron Rock Powder Explosion|O Iron Rock Fist|O Quicksand Grip|O Boulder Throw",
 "lightning": "O Spark Lance|O Thunder Snare|O Static Net|O Bolt Spear|O Thunder Crack|O Arc Shield|O Storm Cell|O Overcharge",
 "titan": "O Giant: Knuckle Rain|O Giant: Shoulder Charge|O Giant: Hammer Fist|O Giant: Clap|O Giant: Body Wall|O Giant: Pebble Flick|O Giant: Ground Pound|O Giant: Shadow",
 "high_speed": "O High Speed: Gale Strike|O High Speed: Whirlwind Kick|O High Speed: Cross Dash|O High Speed: Sonic Heel|O High Speed: Blur Guard|O High Speed: Shock Step|O High Speed: Comet Drop|O High Speed: Relay Rush",
 "teleport": "O Direct Line: Blink Strike|O Direct Line: Swap|O Direct Line: Scatter|O Direct Line: Pitfall|O Direct Line: Return Blade|O Direct Line: Doorway|O Direct Line: Escape|O Direct Line: Ambush",
 "sensory_link": "C Three Spread Sensory Link|O Maguilty Chain|O Maguilty Pulse|O Maguilty Ward|O Maguilty Rain|O Shared Wound|O Link Snare|O Maguilty Bloom",
 "solid_script": "C Solid Script: Silent|C Solid Script: Hole|C Solid Script: Oil|C Solid Script: Water|C Solid Script: Thunder|C Solid Script: Drill|C Solid Script: Bullet|C Solid Script: Shine",
 "script_magic": "C Jutsu Shiki|O Dark Écriture: Suffering|O Dark Écriture: Silence|O Dark Écriture: Sleep|O Dark Écriture: Slow|O Dark Écriture: Ruin|O Rune Trap|O Dark Écriture: Shield",
 "seith_magic": "C Baryon Formation|C Crumble|C Figure Eyes|O Doll Volley|O Spirit Lance|O Totem Guard|O Puppet Chain|O Soul Lantern",
 "heavenly_body": "O Heavenly Body: Comet Rain|O Heavenly Body: Orbit|O Heavenly Body: Nebula Veil|O Heavenly Body: Star Lance|O Heavenly Body: Singularity|O Heavenly Body: Corona|O Heavenly Body: Shooting Star|O Heavenly Body: Eclipse",
 "edolas_staves": "C Sleep Magic|C Illusion Magic|O Three-Layered Magic Circle: Mist Lance|O Staff Sweep|O Purple Fog|O Seven-Layered Seal|O Staff Volley|O Sky Pillar",
 "gravity_sword": "C Undrawn Long Sword Style: \"Crawl\" Kata|O \"Bind\" Kata|O \"Crush\" Kata|O \"Rise\" Kata|O Heavy Draw|O Gravity Well|O Weightless Step|O \"Anchor\" Kata",
 "card_magic": "C Summoned Lightning|C Sun's Strength|C Icicle|C Sleep Card|C Random Throwing|O Card Magic: Bind|O Card Magic: Mirror Card|O Card Magic: Shield Card",
 "guns_magic": "O Piercing Shot|O Explosion Shot|O Wind Shot|O Freeze Round|O Ricochet|O Smoke Round|O Rapid Fire|O Sniper Shot",
 "sword_magic": "O Requip: Sword Storm|O Requip: Twin Blades|O Requip: Spear Rain|O Requip: Axe Cleave|O Requip: Guard Shield|O Requip: Whip Lash|O Requip: Hammer Fall|O Requip: Blade Wheel",
 "celestial_spirit": "C Urano Metria|C Fleuve d'étoiles|O Celestial Guard|C Star Shot|C Wool Shield|C Lucy Punch|C Double Lucy Kick|C Earth Wave",
 "demon": "O Satan Grip|O Abyss Flare|O Shadow Claw|O Demon Wall|O Hell Lance|O Dark Pulse|O Demonic Chains|O Eclipse Dive",
 "beast": "C Beast Arm: Scale Bull|C Beast Arm: Stone Bull|C Beast Arm: Jet Black Sword|O Beast Arm: Claw|O Beast Arm: Horn Charge|O Beast Arm: Shell|O Beast Arm: Tail Sweep|O Beast Arm: Pounce",
 "animal_soul": "C Fox Impact|O Animal Soul: Cat Claw|O Animal Soul: Penguin Slide|O Animal Soul: Bird Dive|O Animal Soul: Rabbit Kick|O Animal Soul: Feather Shot|O Animal Soul: Burrow|O Animal Soul: Fur Guard",
 "fire_dragon_slayer": "C Fire Dragon's Sword Horn|C Fire Dragon's Crushing Fang|C Fire Dragon's Flame Elbow|C Fire Dragon's Grip Strike|C Fire Dragon's Freestyle|C Crimson Lotus: Fire Dragon's Fist|C Crimson Lotus: Exploding Flame Blade|C Hidden Fire Form: Crimson Lotus: Phoenix Blade",
 "iron_dragon_slayer": "C Iron Dragon's Lance|C Iron Dragon's Lance: Demon Logs|C Karma Demon: Iron God Sword|C Iron Dragon's Hard Fist|O Iron Dragon's Spike Wall|O Iron Dragon's Chain|O Iron Dragon's Scrap Rain|O Iron Dragon's Drill",
 "sky_dragon_slayer": "C Sky Dragon's Roar|C Sky Dragon's Crushing Fang|C Sky Dragon's Wave Wind|C Leading Sky Arrow|C Arms|C Armor|C Milky Way|C Shattering Light: Sky Drill",
 "lightning_dragon_slayer": "C Lightning Dragon's Heavenward Halberd|C Roaring Thunder|C Lightning Dragon's Iron Fist|C Lightning Dragon's Iron Hammer|C Megaton: Red Lightning|O Lightning Dragon's Thunder Claw|O Lightning Dragon's Storm Field|O Lightning Dragon's Static Guard",
 "shadow_dragon_slayer": "O Shadow Dragon's Fang|O Shadow Dragon's Grasp|O Shadow Dragon's Night Rain|O Shadow Dragon's Shade Wall|O Shadow Dragon's Dark Claw|O Shadow Dragon's Umbra Dive|O Shadow Dragon's Hollow Roar|O Shadow Dragon's Eclipse",
 "white_dragon_slayer": "C White Dragon's Holy Breath|C White Dragon's Iron Fist|O White Dragon's Holy Lance|O White Dragon's Radiant Wall|O White Dragon's Light Rain|O White Dragon's Halo|O White Dragon's Dawn Dive|O White Dragon's Brilliance",
 "poison_dragon_slayer": "C Poison Dragon's Fang Thrust|C Poison Dragon's Spiral Jaw|C Poison Dragon's Twin Wings|C Poison Dragon's Sharp Horn|C Poison Dragon's Jaw|O Poison Dragon's Venom Rain|O Poison Dragon's Toxic Wall|O Poison Dragon's Rot Burst",
 "fire_god_slayer": "O Fire God's Black Claw|O Fire God's Ash Rain|O Fire God's Funeral Pyre|O Fire God's Ember Wall|O Fire God's Burning Fang|O Fire God's Cinder Dive|O Fire God's Black Spiral|O Fire God's Pyre Guard",
 "sky_god_slayer": "O Sky God's Black Gale|O Sky God's Feather|O Sky God's Tempest Wall|O Sky God's Healing Wind|O Sky God's Spiral|O Sky God's Wind Lance|O Sky God's Dark Breeze|O Sky God's Storm Crown",
 "lightning_god_slayer": "C Lightning God's Charged Particle Cannon|O Lightning God's Black Spear|O Lightning God's Storm Cage|O Lightning God's Thunder Rain|O Lightning God's Dark Arc|O Lightning God's Static Ward|O Lightning God's Judgment|O Lightning God's Black Dive",
 "ice_devil_slayer": "C Ice Devil's Zeroth Destruction Bow|O Ice Devil's Frost Fang|O Ice Devil's Zeroth Wall|O Ice Devil's Black Ice Lance|O Ice Devil's Cold Grip|O Ice Devil's Rime Rain|O Ice Devil's Zeroth Spear|O Ice Devil's Frozen Field",
 "arc_of_time": "C Parallel Worlds|C Infinite Sphere|C Last Ages|O Arc of Time: Rewind Strike|O Arc of Time: Slow Field|O Arc of Time: Age|O Arc of Time: Stop|O Arc of Time: Decay",
 "arc_of_embodiment": "C Jet Black Sword|C Golden Shield|C Pegasus Wings|C Ghosts of Brittia|O Arc of Embodiment: Chain Beast|O Arc of Embodiment: Gate of Spears|O Arc of Embodiment: Labyrinth|O Arc of Embodiment: Golem Fist",
 "crash": "O Crash: Splinter|O Crash: Breaker|O Crash: Shockwall|O Crash: Rupture|O Crash: Quake Step|O Crash: Shatter Shot|O Crash: Collapse|O Crash: Fracture Field",
 "memory_make": "C Memory-Make: Sword of Frozen Black Lightning|C Memory-Make: Shrine of Turbulent Fang|C Memory-Make: Line of Ancient Master Swordsmen|C Memory-Make: Blade of Flashing Lightning|C Memory-Make: Colorful Slashing Attack Flames|C Memory-Make: Showering Ancient Wisdom|O Memory-Make: Mirror Shield|O Memory-Make: Shadow Bind",
}

# Behaviour keys that tie a move to its own school's engine; such moves only lend to their own school.
OWN_ONLY = {"link_share", "tether", "swap_ally", "memory_ticks", "follow_up_delay", "follow_up_damage",
            "mana_regen_bonus", "mana_discount", "restore_ticks", "reflect", "required_form", "mini_form_ticks",
            "look", "persist", "form_ticks", "cooldown_until_end", "cooldown_after_end_ticks", "self_damage",
            "heal_ally", "ally_only", "stigma_ticks", "heavy_gravity", "drain_per_sec", "thorns", "combo_hits",
            "combo_gap", "already_hint", "replace_on_other_cast", "rookie_cooldown_ticks", "rookie_damage_mult",
            "rookie_turn", "rookie_self_slow_ticks", "ally_radius", "spell_cut", "lift", "shock_melee",
            "melee_damage", "melee_cut", "other_cut", "slow_players_ticks", "dome_radius", "pillar_count",
            "spike_radius", "spike_height", "dash_offset", "momentum_ticks", "rush_speed", "hop_y", "long_cooldown"}
NEVER = {"arcaneguilds:form", "arcaneguilds:summon", "arcaneguilds:finisher"}
SHARED = {"arcaneguilds:projectile", "arcaneguilds:burst", "arcaneguilds:lane", "arcaneguilds:strike",
          "arcaneguilds:rain", "arcaneguilds:delayed_burst", "arcaneguilds:wall", "arcaneguilds:shield",
          "arcaneguilds:bind", "arcaneguilds:hitscan", "arcaneguilds:cone", "arcaneguilds:dash", "arcaneguilds:aura"}

GUARD = ("shield", "wall", "guard", "barrier", "dome", "armor", "armour", "veil", "ward", "skin", "hide", "mail", "shell")
AREA = ("rain", "field", "geyser", "storm", "quake", "wave", "burst", "nova", "ring", "explosion", "mountain",
        "cyclone", "crush", "fuji", "stomp", "pound", "volley", "sweep", "haze", "fog", "miasma", "bloom", "eclipse",
        "judgment", "comet", "formation", "ages", "sphere", "worlds", "impact", "spread", "throwing", "colorful",
        "showering", "meteor", "orbit", "corona", "collapse", "deal", "corrode", "toxic", "breeze", "tempest",
        "crown", "pyre", "fracture", "shockwall", "shatter", "flare", "pulse", "relay", "whirlwind", "scatter",
        "nebula", "fortune", "sky pillar", "spear rain", "blade wheel", "wild", "rot", "milky way", "light rain",
        "brilliance", "funeral", "ash", "scrap", "venom", "spiral jaw", "twin wings", "earth wave", "star shot")
BIND = ("prison", "snare", "bind", "chain", "grip", "cage", "lock", "sleep", "seal", "silent", "trap", "possession",
        "anchor", "hole", "oil", "link", "illusion", "infinite", "parallel", "pitfall", "swap")

def load(p):
    with open(p, encoding="utf-8") as f: return json.load(f)

def dump(p, d):
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(d, f, indent=2, ensure_ascii=False); f.write("\n")

def slug(t):
    t = t.lower().replace("'", "").replace("\u00e9", "e").replace("\u00c9", "e")
    return re.sub(r"_+", "_", re.sub(r"[^a-z0-9]+", "_", t)).strip("_")

def kind_of_name(name):
    n = name.lower()
    if any(w in n for w in GUARD): return "guard"
    if any(w in n for w in BIND): return "bind"
    if any(w in n for w in AREA): return "area"
    return "attack"

def kind_of_move(m):
    if m["role"] == "defensive": return "guard"
    if m["behavior"]["type"] == "arcaneguilds:bind": return "bind"
    if m["role"] == "aoe": return "area"
    return "attack"

moves = {os.path.basename(f)[:-5]: load(f) for f in glob.glob(f"{ROOT}/moves/*.json")}
schools = {os.path.basename(f)[:-5]: load(f) for f in glob.glob(f"{ROOT}/schools/*.json")}

def regular(d):
    taught = set()
    for e in d.get("arsenal", []):
        taught |= set(e.get("moves", [])) | set(e.get("full_moves", []))
        for k in ("form", "full_form"):
            if e.get(k): taught.add(e[k])
    # Moves this script makes never lend to each other, so a re-run picks the same donors.
    return [m.split(":")[1] for m in d["pool_moves"] if m not in taught and m.split(":")[1] not in GENERATED]

def usable(m, own):
    b = m["behavior"]
    if b["type"] in NEVER or b.get("form_only") or b.get("item"): return False
    if own: return not ({"persist", "form_ticks", "required_form", "look", "mini_form_ticks"} & b.keys())
    # Walls are a fixed, listed family (WallSizesTest); Guns Magic's longer reach only fits guns (SpellReach).
    if b["type"] == "arcaneguilds:wall" or m.get("range", 0) > 24: return False
    return b["type"] in SHARED and not (OWN_ONLY & b.keys())

BANDS = {k: v["mid"] for k, v in load(f"{ROOT}/balance.json")["bands"].items()}
GENERATED = {slug(e.split(" ", 1)[1]) for line in N.values() for e in line.split("|")}

def gen_mult(d):
    lost = d.get("lost") or {}
    return 1.1 if d.get("lost_magic") and lost.get("family") == "dragon" and 1 in lost.get("generations", []) else 1.0

def band(lost, starter, m):
    kind = "defense" if m["role"] == "defensive" else "attack"
    return BANDS[f"{'lost_' if lost else ''}{'starter' if starter else 'pool'}.{kind}"]

# Donors by tier (Lost Magic or regular) and kind: (donor id, its school, whether it is a starter).
donors = {}
for s, d in schools.items():
    lost = bool(d.get("lost_magic"))
    picks = [(mid, False) for mid in regular(d)]
    # Few schools have guard pool moves, so starter walls, shields and armour auras lend guards too; their
    # cooldown is stretched by the starter/pool band ratio so the copy lands in the pool band (see below).
    picks += [(sm.split(":")[1], True) for sm in d["starter_moves"]]
    for mid, starter in picks:
        if mid in GENERATED: continue
        m = moves[mid]
        if not usable(m, False) or (starter and kind_of_move(m) != "guard"): continue
        if m["behavior"].get("clash_roar") or m["behavior"]["type"] == "arcaneguilds:cone":
            key = ("slayer_cone", lost, kind_of_move(m))
        else:
            key = (lost, kind_of_move(m))
        donors.setdefault(key, []).append((mid, s, starter))

AURA_WORDS = ("veil", "skin", "hide", "mail", "armor", "armour", "halo", "guard")

def guard_shape(name, mid):
    """Wall and shield names take walls and shields when the tier has them; armour words take auras."""
    t = moves[mid]["behavior"]["type"]
    aura = any(w in name.lower() for w in AURA_WORDS)
    return (t == "arcaneguilds:aura") == aura

new_lang = {}
made = 0
report = []
for s, line in N.items():
    d = schools[s]
    own = [m for m in regular(d) if usable(moves[m], True)]
    face = moves[d["starter_moves"][0].split(":")[1]]
    lost = bool(d.get("lost_magic"))
    used = set()
    ids = []
    for entry in line.split("|"):
        tag, name = entry.split(" ", 1)
        sid = slug(name)
        ids.append(f"arcaneguilds:{sid}")
        if sid in moves:
            old = moves[sid]
            before = json.dumps(old)
            apply_spell_fix(sid, old, d)
            if json.dumps(old) != before:
                dump(f"{ROOT}/moves/{sid}.json", old)
            continue
        want = kind_of_name(name)
        if sid == "iced_shell": want = "attack"
        mine = [(m, s, m in d["starter_moves"]) for m in own if kind_of_move(moves[m]) == want and m not in used]
        pool = list(donors.get((lost, want), []))
        if "slayer" in s: pool += donors.get(("slayer_cone", lost, want), [])
        if want == "guard":
            fit = [x for x in pool if guard_shape(name, x[0])]
            pool = fit or pool
        pool = sorted(x for x in pool if x[0] not in used)
        if mine: donor, dsch, dstart = mine[0]
        elif pool: donor, dsch, dstart = pool[zlib.crc32(sid.encode()) % len(pool)]
        else:  # no donor of this kind in the tier: an attack donor of the same tier
            alt = sorted(x for x in donors.get((lost, "attack"), []) if x[0] not in used)
            donor, dsch, dstart = alt[zlib.crc32(sid.encode()) % len(alt)]
        used.add(donor)
        report.append(f"{s:24} {want:6} {sid:48} <- {donor}")
        mv = json.loads(json.dumps(moves[donor]))
        mv["title"] = name
        # Keep the copy in its balance band: score = value / (cost x cooldown), so stretch or shrink the
        # cooldown by the band ratio (starter -> pool) and the 1st-gen Dragon Slayer +10% on damage moves.
        src = schools[dsch]
        f = band(bool(src.get("lost_magic")), dstart, mv) / band(lost, False, mv)
        if mv["role"] != "defensive" and mv.get("damage", 0) > 0: f *= gen_mult(d) / gen_mult(src)
        if abs(f - 1) > 1e-6:
            mv["cooldown_ticks"] = max(10, round(mv["cooldown_ticks"] * f))
        mv["school"] = f"arcaneguilds:{s}"
        mv["element"] = face["element"]
        mv["damage_type"] = face.get("damage_type", mv.get("damage_type", "magic"))
        fx = mv.setdefault("fx", {})
        fx["seal"] = face.get("fx", {}).get("seal", s)
        if face.get("fx", {}).get("tint"): fx["tint"] = face["fx"]["tint"]
        else: fx.pop("tint", None)
        fx.pop("rainbow", None)
        mv.pop("signature", None)
        mv.pop("requires_item", None); mv.pop("form", None)
        if face.get("requires_item"): mv["requires_item"] = face["requires_item"]
        if face.get("form"): mv["form"] = face["form"]
        if s == "animal_soul":  # each Animal Soul move belongs to the animal its name says
            n = name.lower()
            mv["form"] = ("arcaneguilds:animal_soul_penguin" if "penguin" in n else
                          "arcaneguilds:animal_soul_bird" if ("bird" in n or "feather" in n) else
                          "arcaneguilds:animal_soul_rabbit" if ("rabbit" in n or "burrow" in n) else
                          "arcaneguilds:animal_soul_cat")
        mv["source"] = {"character": face.get("source", {}).get("character", ""), "canon": tag == "C"}
        if sid == "iced_shell":
            # Evan (Dec 19): the caster gives their life to seal the target in ice; nobody wins the fight.
            # damage 1 keeps the shot alive in flight; IcedShell.seal replaces the hit, so nothing is dealt.
            mv.update({"role": "single_target", "shape": "bolt", "max_targets": 1, "radius": 0, "damage": 1,
                       "cost": 40, "cooldown_ticks": 1200, "range": 12})
            mv["fx"] = {"preset": "arcaneguilds:ice_lance", "seal": "ice_make", "tint": "#DFF6FF"}
            mv["cast"] = {"type": "instant", "windup_ticks": 30}
            mv["behavior"] = {"type": "arcaneguilds:projectile", "speed": 1.2, "width": 0.6,
                              "iced_shell": True, "ladder_prestige": 5}
            mv["source"]["character"] = "Ur"
        apply_spell_fix(sid, mv, d)
        dump(f"{ROOT}/moves/{sid}.json", mv)
        moves[sid] = mv
        new_lang[f"move.arcaneguilds.{sid}"] = name
        made += 1
    for i in ids:
        if i not in d["pool_moves"]: d["pool_moves"].append(i)
    dump(f"{ROOT}/schools/{s}.json", d)

with open(LANG, encoding="utf-8") as f: text = f.read()
existing = json.loads(text)
add = [f"  {json.dumps(k, ensure_ascii=False)}: {json.dumps(v, ensure_ascii=False)}" for k, v in new_lang.items() if k not in existing]
if add:
    end = text.rstrip().rstrip("}").rstrip()
    text = end + ",\n" + ",\n".join(add) + "\n}\n"
    with open(LANG, "w", encoding="utf-8", newline="\n") as f: f.write(text)
open("/tmp/pools46-donors.txt", "w").write("\n".join(report) + "\n")
print(f"made {made} moves, {len(add)} lang keys")
