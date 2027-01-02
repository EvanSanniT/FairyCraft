#!/usr/bin/env python3
"""Builds the player wiki, a small static site, from the game's own files.

    python3 tools/wiki/build_wiki.py            # writes build/wiki/
    python3 tools/wiki/build_wiki.py --moves    # prints every spell's numbers as JSON (WikiTest compares them)

Nothing on the wiki is typed in twice: the guide comes from guidebook/en_us.json (the in-game Guidebook), and spells,
quests, armour, recipes and the countries come from the data files and code of the game. Commands come from docs/COMMANDS.md and the
install steps from docs/PLAYER-GUIDE.md; furniture, food and fish from pack/fiore-living. Left out on purpose, so players can find them: where Lost Magic is, and the
hidden quest people. It also never links to the repository (Evan, Dec 22).
"""
import base64
import collections
import html
import json
import math
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
HERE = Path(__file__).resolve().parent
ASSETS = ROOT / "common/src/main/resources/assets/arcaneguilds"
DATA = ROOT / "common/src/main/resources/data/arcaneguilds"
JAVA = ROOT / "common/src/main/java/com/arcaneguilds"

RARITIES = ["common", "uncommon", "rare", "epic", "legendary"]
PATHS = {"caster": "Caster", "holder": "Holder", "transformation": "Transformation", "misc": "One of a kind"}
ROLES = {"attacker": "Attacker", "tank": "Tank", "speed": "Speed", "control": "Control", "support": "Support"}
AIMS = {"single_target": "One foe", "aoe": "Area", "defensive": "Defense"}
KINDS = {"projectile": "Shot", "dash": "Dash", "strike": "Strike", "burst": "Burst", "lane": "Line", "aura": "Boost",
         "form": "Transformation", "bind": "Hold", "delayed_burst": "Delayed blast", "rain": "Rain", "cone": "Cone",
         "shield": "Shield", "blink": "Teleport", "wall": "Wall", "summon": "Summon", "hitscan": "Shot",
         "finisher": "Finisher"}
# Schools whose spells carry no tint of their own, from docs/magic/visual-style-guide.md.
COLOURS = {"sword_magic": "#C0392B", "card_magic": "#2E86DE", "guns_magic": "#F5B041", "beast": "#8D6E63",
           "demon": "#6A1B9A", "animal_soul": "#F5B7B1", "celestial_spirit": "#F4D03F", "ice_make": "#65DAFF"}
VANILLA_KEYS = {"sneak": "Shift", "jump": "Space", "use": "Right-click", "attack": "Left-click", "inventory": "E",
                "chat": "T"}


def load(path):
    return json.loads(path.read_text(encoding="utf-8"))


def folder(path):
    return {f.stem: load(f) for f in sorted(path.glob("*.json"))}


def bare(ident):
    return ident.split(":")[-1]


esc = html.escape
LANG = load(ASSETS / "lang/en_us.json")
GUIDE = load(ASSETS / "guidebook/en_us.json")
SCHOOLS = folder(DATA / "magic/schools")
MOVES = folder(DATA / "magic/moves")
POWERUPS = folder(DATA / "magic/powerups")
QUESTS = folder(DATA / "quests")
NPCS = folder(DATA / "quest_npcs")
SCALE = load(DATA / "magic/power.json")["display_scale"]


# ---------------------------------------------------------------- facts read from the Java source

def school_texts():
    """School.java holds each school's name, style and how its first two moves play."""
    text = (JAVA / "magic/School.java").read_text(encoding="utf-8")
    string = r'"((?:[^"\\]|\\.)*)"'
    out = {}
    for m in re.finditer(r"^    ([A-Z_]+)\(\s*Path\.[A-Z]+,\s*" + r",\s*".join([string] * 4), text, re.M):
        out[m.group(1).lower()] = {"label": m.group(2), "style": m.group(3), "help": m.group(5)}
    for m in re.finditer(r"^    ([A-Z_]+)\(" + string + r"\)", text, re.M):
        out[m.group(1).lower()] = {"label": m.group(2), "style": "", "help": ""}
    missing = set(SCHOOLS) - set(out)
    if missing:
        raise SystemExit(f"School.java no longer reads as expected, missing: {sorted(missing)}")
    return out


def default_keys():
    """The keys a new player has, from ClientEvents.java."""
    keys = dict(VANILLA_KEYS)
    for f in (JAVA / "magic/client").glob("*.java"):
        for name, code in re.findall(r'\bkey\("([a-z_]+)",\s*([^)]+?)\)', f.read_text(encoding="utf-8")):
            keys[name] = chr(int(code)) if code.isdigit() else "not set"
    return keys


TEXTS = school_texts()
KEYS = default_keys()


def rich(text):
    """Guide text as HTML: facts, default keys and `commands`."""
    text = re.sub(r"\{fact:(\w+)}", lambda m: str(GUIDE["facts"][m.group(1)]), text)
    text = esc(text, quote=False)
    text = re.sub(r"\{key:(\w+)}", lambda m: f"<kbd>{KEYS[m.group(1)]}</kbd>", text)
    return re.sub(r"`([^`]+)`", r"<code>\1</code>", text)


def plain(text):
    return re.sub(r"<[^>]+>", "", rich(text))


def name(ident):
    """An item or block as the game calls it."""
    ident = ident.lstrip("#")
    space, _, path = ident.partition(":")
    for kind in ("item", "block"):
        if f"{kind}.{space}.{path}" in LANG:
            return LANG[f"{kind}.{space}.{path}"]
    return path.replace("_", " ").capitalize()


# ---------------------------------------------------------------- spells

def java_round(x):
    return int(x + 0.5)


def damage(move):
    """The same words as MagicChoiceScreen.moveDamageLabel."""
    if move["damage"] <= 0:
        return 0, "Defense"
    b, hit = move["behavior"], java_round(move["damage"] * SCALE)
    kind, hits = bare(b["type"]), 1
    if kind == "bind":
        hits = (max(1, b.get("duration_ticks", 20)) - 1) // max(1, b.get("interval_ticks", 20)) + 1
    elif kind == "projectile":
        hits = b.get("max_hits_per_target", 0)
    elif kind == "form":
        hits = b.get("combo_hits", 1)
    elif kind == "lane":
        follow = java_round(b.get("follow_up_damage", 0) * SCALE)
        if follow > 0:
            return hit + follow, f"{hit + follow} dmg ({hit}+{follow})"
    return (hit * hits, f"{hit * hits} dmg ({hit}x{hits})") if hits > 1 else (hit, f"{hit} dmg")


def ladder(school):
    """The rank that opens each scroll: the rule in PoolLadder.java. Magic that lives on items has no ladder."""
    if school.get("start_items"):
        return {}
    ranks = ["Rank D", "Rank C", "Rank B", "Rank A", "Rank S"]
    roman = ["", "I", "II", "III", "IV", "V"]
    steps = ["Rank D"] + [r for r in ranks[1:] for _ in range(5)] + [f"Prestige {roman[p]}" for p in (1, 2, 3, 4)]
    planned = len(steps) + 2

    def step(i):
        return steps[i] if i < len(steps) else "Prestige V"

    taught = set()
    for a in school.get("arsenal", []):
        taught.update(a.get("moves", []), a.get("full_moves", []), [a.get("form"), a.get("full_form")])
    behaviour = {i: MOVES[bare(i)]["behavior"] for i in school.get("pool_moves", []) if bare(i) in MOVES}
    listed = [i for i, b in behaviour.items() if i not in taught and not b.get("item") and not b.get("form_only")]
    prestige = {i: max(0, min(5, behaviour[i].get("ladder_prestige", 0))) for i in listed}
    listed = [i for i in listed if not prestige[i]] + sorted((i for i in listed if prestige[i]), key=prestige.get)
    out, reserved = {}, collections.Counter()
    for i in listed:
        rank = f"Rank {behaviour[i].get('ladder_rank', '')}"
        out[i] = f"Prestige {roman[prestige[i]]}" if prestige[i] else rank if rank in ranks else None
        if out[i] and not behaviour[i].get("ladder_extra"):
            reserved[out[i]] += 1
    at = 0
    for i, pinned in out.items():
        if pinned:
            continue
        nxt = step(at)
        at += 1
        while at <= planned and reserved[nxt] > 0:
            reserved[nxt] -= 1
            nxt = step(at)
            at += 1
        out[i] = nxt
    return out


# The weapon level that opens an item's spells, first to last (HolderItems.OPENS_AT).
OPENS_AT = [1, 1, 2, 3, 4, 4, 5]


def spells(school_id):
    """Every spell of a school with where it comes from, in the order a mage meets them."""
    school = SCHOOLS[school_id]
    scroll = ladder(school)
    source = {}
    start = school.get("start_items", [])
    for i in school["starter_moves"]:
        if not start:
            source[i] = (0, "You start with it")
    for n, i in enumerate(school.get("movement_moves", [])):
        source[i] = (1, "Dodge, from Rank C" if n else "Dodge, from the start")
    rungs = ["Rank D", "Rank C", "Rank B", "Rank A", "Rank S", "Prestige I", "Prestige II", "Prestige III",
             "Prestige IV", "Prestige V"]
    for i, rung in scroll.items():
        grows = school.get("grows", {}).get(i)
        text = f"Scroll, {rung}" + (f", or by using {MOVES[bare(grows)]['title']}" if grows else "")
        source[i] = (2 + rungs.index(rung), text)
    items = {a["id"]: a["title"] for a in school.get("arsenal", [])}
    for a in school.get("arsenal", []):
        for i in a.get("moves", []) + a.get("full_moves", []) + [a.get("form"), a.get("full_form")]:
            if i:
                source.setdefault(i, (30, a["title"]))
    for p in POWERUPS.values():
        for i in p.get("spells", []):
            source.setdefault(i, (20, f"While in {p['title']}"))
    out = []
    for key, m in MOVES.items():
        ident = "arcaneguilds:" + key
        if bare(m["school"]) != school_id:
            continue
        behaviour = m["behavior"]
        if ident in source:
            order, text = source[ident]
        elif m.get("form") in items and start:
            level = OPENS_AT[min(behaviour.get("item_order", 1), len(OPENS_AT)) - 1]
            order = 2 + list(items).index(m["form"])
            text = items[m["form"]] + (f", item level {level}" if level > 1 else "")
        elif m.get("form") in items:
            order, text = 30, items[m["form"]]
        elif behaviour.get("item"):
            order, text = 29, "Weapon Art"
        elif behaviour.get("form_only"):
            order, text = 21, "While transformed"
        else:
            order, text = 21, "Full transformation, Prestige I"
        total, label = damage(m)
        out.append({"id": key, "title": m["title"], "order": order, "from": text, "aim": AIMS[m["role"]],
                    "kind": KINDS[bare(behaviour["type"])], "damage": total, "label": label,
                    "mana": java_round(m["cost"] * SCALE), "scroll": scroll.get(ident),
                    "ticks": behaviour.get("rookie_cooldown_ticks", 0) or m["cooldown_ticks"]})
    out.sort(key=lambda s: (s["order"], s["from"] if s["order"] >= 20 else "", s["title"]))
    return out


def colour(school_id):
    if school_id in COLOURS:
        return COLOURS[school_id]
    tints = collections.Counter(m["fx"].get("tint") for m in MOVES.values() if bare(m["school"]) == school_id)
    del tints[None]
    return tints.most_common(1)[0][0]


def ink(hexcolour):
    r, g, b = (int(hexcolour[i:i + 2], 16) for i in (1, 3, 5))
    return "#1a1210" if (r * 299 + g * 587 + b * 114) / 1000 > 125 else "#ffffff"


# ---------------------------------------------------------------- pages

class Site:
    def __init__(self):
        self.pages, self.nav = [], []

    def add(self, group, ident, title, body, summary="", nav=True, cls=""):
        intro = f"<p class=lead>{summary}</p>" if summary else ""
        head = "" if cls == "home" else f"<h1>{esc(title)}</h1>{intro}"
        self.pages.append(f'<section class="page {cls}" id="{ident}" data-title="{esc(title)}">{head}{body}</section>')
        if nav:
            self.nav.append((group, ident, title))


def slug(text):
    return re.sub(r"[^a-z0-9]+", "-", text.lower()).strip("-")


def table(head, rows, cls="stack"):
    """rows are lists of finished HTML cells."""
    return (f'<table class="{cls}"><thead><tr>' + "".join(f"<th>{h}</th>" for h in head) + "</tr></thead><tbody>"
            + "".join("<tr>" + "".join(f'<td data-l="{esc(h)}">{c}</td>' for h, c in zip(head, r)) + "</tr>"
                      for r in rows) + "</tbody></table>")


def lines(texts):
    out, bullets = [], []
    for t in list(texts) + [None]:
        if t is not None and t.startswith("- "):
            bullets.append(f"<li>{rich(t[2:])}</li>")
            continue
        if bullets:
            out.append(f"<ul>{''.join(bullets)}</ul>")
            bullets = []
        if t is not None:
            out.append(f"<p>{rich(t)}</p>")
    return "".join(out)


# Pictures taken in the game (tools/wiki/img): under the guide page they show, "chapter-page title".
PICTURES = {
    "start-your-first-hour": ("quest-village", "The gate of the Quest Village"),
    "world-who-lives-there": ("monsters", "Some of the monsters of Brightmarch"),
    "world-along-the-roads": ("roads", "Towns, farms, inns, caravans and shrines"),
    "world-towns": ("towns", "Serpent Canals, Greenhollow, Scentwater, Teahill, Oak and Noonreach"),
    "world-the-brightmarch-railway": ("train", "A train at Kingsbloom station"),
    "gear-your-exstallian-s-look": ("exceeds", "Exstallians in some of what they can wear"),
    "gear-guild-marks": ("guild-mark", "Drawing a guild's mark, and where members put it"),
    "gear-vehicles": ("vehicles", "The Party Airship, the Submarine and the Dune Glider"),
    "law-serving-the-magic-council": ("council", "The hall of the Magic Council"),
}


def picture(img, text, link=""):
    data = (HERE / f"img/{img}.jpg").read_bytes()
    at = next(m.start() for m in re.finditer(rb"\xff[\xc0\xc2]", data))  # The size stands in the JPEG's frame header.
    high, wide = (int.from_bytes(data[at + i:at + i + 2], "big") for i in (5, 7))
    show = f'<img src="img/{img}.jpg" width={wide} height={high} loading=lazy alt="{esc(text)}">'
    return (f'<a class=shot href="#{link}">{show}<b>{esc(text)}</b></a>' if link
            else f"<figure>{show}<figcaption>{esc(text)}</figcaption></figure>")


def guide_pages(site):
    unused = set(PICTURES)
    for c in GUIDE["chapters"]:
        body = []
        for p in c["pages"]:
            body.append(f'<h2 id="{c["id"]}-{slug(p["title"])}">{esc(p["title"])}</h2>' + lines(p.get("lines", [])))
            if (shown := f"{c['id']}-{slug(p['title'])}") in PICTURES:
                body.append(picture(*PICTURES[shown]))
                unused.discard(shown)
            if p.get("keys"):
                body.append(table(["Key", "What it does"], [[rich(k), rich(v)] for k, v in p["keys"]], "pair"))
            if p.get("table"):
                t = p["table"]
                body.append(table(t["head"], [[rich(x) for x in r] for r in t["rows"]],
                                  "pair" if len(t["head"]) == 2 else "stack"))
        extra = {"schools": school_tiles(False), "lost": lost_list(), "quests": '<p><a href="#all-quests">See every '
                 'quest</a></p>', "world": '<p><a href="#towns">Every town and a map of the railway</a>, and <a href="#countries">every country, its '
                 'monsters and its lord</a></p>', "gear": '<p><a href="#armour">Every armour set</a>, <a href="#recipes">every '
                 'recipe</a>, <a href="#vehicles">every vehicle</a>, and <a href="#tavern">food, fish and furniture</a></p>'}.get(c["id"], "")
        site.add("Guide", c["id"], c["title"], extra + "".join(body) if c["id"] == "schools"
                 else "".join(body) + extra, rich(c["summary"]))
    if unused:
        raise SystemExit(f"Pictures for guide pages that are gone: {sorted(unused)}")


def school_tiles(lost):
    out = []
    for i in sorted((i for i, s in SCHOOLS.items() if s["lost_magic"] == lost), key=lambda i: TEXTS[i]["label"]):
        c = colour(i)
        art = "" if lost else f'<i style="background-image:url(img/{i}.png)"></i>'
        out.append(f'<a href="#school-{slug(i)}" style="--c:{c};--t:{ink(c)}">{art}<b>{esc(TEXTS[i]["label"])}</b>'
                   f'<span>{ROLES[SCHOOLS[i]["role"]]}</span></a>')
    return f'<div class="tiles{" lost" if lost else ""}">{"".join(out)}</div>'


def lost_list():
    return ("<h2 id=lost-all>Every Lost Magic</h2><p>Their spells are listed here. Where to find them is not: that part "
            "is yours.</p>" + school_tiles(True))


def spell_table(school_id):
    rows = []
    for s in spells(school_id):
        cd = f"{s['ticks'] / 20:.2f}".rstrip("0").rstrip(".") + " s" if s["ticks"] > 0 else "None"
        note = s["label"].partition("(")[2].rstrip(")").replace("x", " x ").replace("+", " + ")
        hurt = f"{s['damage']:,}" + (f" <small>{note}</small>" if note else "") if s["damage"] else "None"
        rows.append(f'<tr id="spell-{slug(s["id"])}" data-aim="{s["aim"]}"><td>{esc(s["title"])}</td>'
                    f'<td data-l="Type" data-v="{s["aim"]} {s["kind"]}">{s["aim"]} <small>{s["kind"]}</small></td>'
                    f'<td data-l="Damage" data-v="{s["damage"]}">{hurt}</td>'
                    f'<td data-l="Mana" data-v="{s["mana"]}">{s["mana"]:,}</td>'
                    f'<td data-l="Wait" data-v="{s["ticks"]}">{cd}</td>'
                    f'<td data-l="From" data-v="{s["order"]:02d}{esc(s["from"])}">{esc(s["from"])}</td></tr>')
    head = "".join(f"<th><button type=button>{h}</button></th>"
                   for h in ("Spell", "Type", "Damage", "Mana", "Wait", "Where it comes from"))
    return (f'<table class="spells stack"><thead><tr>{head}</tr></thead><tbody>{"".join(rows)}</tbody></table>',
            len(rows))


def item_picture(ident):
    """The item's picture from the game, inside the page: there are 250 of them, a few hundred bytes each."""
    for where in ("items", "requip"):
        file = ASSETS / f"textures/gui/{where}/{bare(ident)}.png"
        if file.exists():
            return f'<img class=item alt="" width=48 height=48 src="data:image/png;base64,{base64.b64encode(file.read_bytes()).decode()}">'
    return ""


def school_pages(site):
    for i in sorted(SCHOOLS, key=lambda i: (SCHOOLS[i]["lost_magic"], TEXTS[i]["label"])):
        s, t, c = SCHOOLS[i], TEXTS[i], colour(i)
        rows, count = spell_table(i)
        style = esc(t["style"]) + ". " if t["style"] else ""
        art = "" if s["lost_magic"] else f'<img src="img/{i}.png" width=144 height=34 alt="How {esc(t["label"])} looks">'
        body = [f'<div class=band style="--c:{c};--t:{ink(c)}"><div><h1>{esc(t["label"])}</h1><p>{style}'
                f'{"Lost Magic" if s["lost_magic"] else PATHS[s["path"]]}, plays as {ROLES[s["role"]].lower()}.</p></div>'
                f'{art}</div>']
        if t["help"]:
            body.append(f"<p class=lead>{rich(t['help'])}</p>")
        elif s["lost_magic"]:
            body.append("<p class=lead>Nobody can choose this one in the Ledger. <a href=\"#lost\">What people say "
                        "about Lost Magic</a>.</p>")
        body.append(f"<h2>All {count} spells</h2><p>Damage, Mana and waiting time are what the game shows for a new "
                    "Level 1 move. <a href=\"#magic-shorter-waits\">Most waits get shorter as you grow</a>. Click a "
                    "heading to sort.</p>" + rows)
        if s.get("arsenal"):
            order = sorted(s["arsenal"], key=lambda a: (RARITIES.index(a["rarity"]), a["title"]))
            note = "<p>Click an item on the Arsenal shelf to upgrade it (Stronger, Faster or Tougher) with Lacrima Shards and Jewels; upgrades are off in fair duels.</p>"
            if i == "celestial_spirit":
                note += "<p>From Prestige III, holding a Zodiac gold key together with its Zodiac Isle star mark unlocks that sign's Star Dress on V. Two spirits out together also perform team attacks (such as Wool Typhoon and Sandstorm Axe Aldebaran).</p>"
            body.append("<h2>Arsenal</h2>" + note + table(["Item", "Rarity"], [
                [item_picture(a["id"]) + esc(a["title"]), f'<span class="r {a["rarity"]}">{a["rarity"].capitalize()}</span>'] for a in order],
                "pair"))
        ident = "school-" + slug(i)
        site.pages.append(f'<section class="page school" id="{ident}" data-title="{esc(t["label"])}">'
                          f'{"".join(body)}</section>')
        site.nav.append(("Lost Magic" if s["lost_magic"] else "Schools of magic", ident, t["label"]))


def task(t):
    if "text" in t:
        return rich(t["text"])
    count, target = t.get("count", 1), t.get("target", "")
    if t["type"] == "defeat":
        return esc(f"Defeat {t['name']}" if count == 1 else f"Defeat {count} x {t['name']}")
    if t["type"] == "collect":
        return esc(f"Bring {count} {name(target)}")
    if t["type"] == "hit":
        return f"Hit foes with {count} spells"
    if t["type"] == "bounty":
        return "Finish this week's <code>/bounty</code>"
    raise SystemExit(f"No words for a '{t['type']}' task without text")


def rewards(r):
    out = []
    if r.get("jewel"):
        out.append(f"{r['jewel']:,} Jewels")
    if r.get("xp"):
        out.append(f"{r['xp']:,} XP")
    if r.get("cache"):
        out.append(name("arcaneguilds:armour_cache_" + r["cache"]))
    if r.get("item_satchel"):
        out.append(name("arcaneguilds:item_satchel_" + r["item_satchel"]))
    if r.get("scrolls"):
        out.append("a Spell Scroll")
    out += [f"{x['count']} {name(x['id'])}" if x.get("count", 1) > 1 else name(x["id"]) for x in r.get("items", [])]
    out += [f"{b.replace('_', ' ').title()} blueprint" for b in r.get("blueprints", [])]
    if r.get("title"):
        out.append(f"the title {r['title']}")
    if r.get("cosmetics"):
        out.append("a look for My Look" if len(r["cosmetics"]) == 1 else f"{len(r['cosmetics'])} looks for My Look")
    return esc(", ".join(out)) or "None"


def quest_pages(site):
    groups = [("tutorial", "The tutorial"), ("story", "The story"), ("side", "Side stories and jobs"),
              ("daily", "Every day"), ("weekly", "Every week")]
    unknown = {c["kind"] for c in QUESTS.values()} - {g for g, _ in groups}
    if unknown:
        raise SystemExit(f"New quest kinds, give them a heading: {unknown}")
    index = []
    for kind, title in groups:
        chapters = sorted(((i, c) for i, c in QUESTS.items() if c["kind"] == kind), key=lambda x: x[1]["order"])
        rows = []
        for i, c in chapters:
            hidden = [q for q in c["quests"] if NPCS.get(q["giver"], {}).get("hidden")]
            shown = [q for q in c["quests"] if q not in hidden]
            ident = "quest-" + slug(i)
            rows.append([f'<a href="#{ident}">{esc(c["title"])}</a>', str(c["rating"]), rich(c["summary"])])
            body = [f'<p>Made for a power rating of about <b>{c["rating"]}</b>. '
                    + (f'Opens after <a href="#quest-{slug(c["requires"][0])}">'
                       f'{esc(QUESTS[c["requires"][0]]["title"])}</a>.' if c.get("requires") else "Open from the start.")
                    + "</p>"]
            for q in sorted(shown, key=lambda q: (q.get("x", 0), q.get("y", 0))):
                giver = NPCS.get(q["giver"], {}).get("title", q["giver"].replace("_", " ").title())
                body.append(f'<details id="{ident}-{slug(q["id"])}"><summary><b>{esc(q["title"])}</b> '
                            f'<span>{rich(q["summary"])}</span></summary><dl><dt>Ask</dt><dd>{esc(giver)}</dd><dt>Do</dt>'
                            f'<dd><ol>{"".join(f"<li>{task(t)}</li>" for t in q["tasks"])}</ol></dd><dt>Get</dt>'
                            f'<dd>{rewards(q["rewards"])}</dd></dl></details>')
            if hidden:
                body.append(f"<p>{len(hidden)} quests here come from people who don't want to be found. No spoilers: "
                            "they have no mark over their head, so look around.</p>")
            site.add("Quests", ident, c["title"], "".join(body), rich(c["summary"]), nav=False)
        index.append(f"<h2>{title}</h2>" + table(["Chapter", "Rating", "What it is about"], rows))
    site.add("Look it up", "all-quests", "Every quest", "".join(index),
             "Your power rating is your Prestige times 100 plus your level. Open a quest to see its steps and rewards.")


def armour_page(site):
    a = load(DATA / "magic/armour.json")

    def title(ident):
        return esc(LANG["armour.arcaneguilds." + bare(ident)])

    bought = [[title(s["id"]), str(s["rating"]), str(s["defense"]), f"{s['price']:,} Jewels" if s["price"] else "Free"]
              for s in sorted(a["town_sets"], key=lambda s: s["rating"])]
    prices = collections.Counter()
    for e in load(DATA / "jewel_shops/weapons_market.json")["entries"]:
        prices[e["item"].get("components", {}).get("minecraft:custom_data", {}).get("set")] += e["price"]
    if any(not prices[s["id"]] for s in a["world_sets"]):
        raise SystemExit("weapons_market.json no longer names every armour set as expected")
    found = [[title(s["id"]), str(s["rating"]), str(s["defense"]), f"{prices[s['id']]:,} Jewels",
              f'<span class="r {s["rarity"]}">{s["rarity"].capitalize()}</span>']
             for s in sorted(a["world_sets"], key=lambda s: s["rating"])]
    requip = [[title(s["id"]), f'<span class="r {s["rarity"]}">{s["rarity"].capitalize()}</span>',
               esc(LANG.get("armour.arcaneguilds.bonus." + s["bonus"], ""))]
              for s in sorted(a["requip_sets"], key=lambda s: RARITIES.index(s["rarity"]))]
    site.add("Look it up", "armour", "Every armour set",
             "<h2>In the shops</h2><p>Sold in Bellwake and the Edolas Royal City, except the free uniform. Prices are for "
             "all four pieces.</p>" + table(["Set", "Rating needed", "Defense", "Price"], bought)
             + "<h2>Found in Armour Caches</h2><p>From chests, monsters, bosses and quests, or for a high price at Ingrid's shop. A cache gives something close "
             "to your own rating.</p>" + table(["Set", "Rating needed", "Defense", "Ingrid's price", "Rarity"], found)
             + "<h2>Requip armour</h2><p>Only for Requip mages, on top of what they wear.</p>"
             + table(["Armour", "Rarity", "What it does"], requip),
             "Defense is for the whole set. Your power rating is your Prestige times 100 plus your level.")


WAYS = ["North", "North-east", "East", "South-east", "South", "South-west", "West", "North-west"]


def way_to(x, z):
    return WAYS[round(math.degrees(math.atan2(int(x), -int(z))) / 45) % 8]


def town_page(site):
    """The towns (towns.json), where they stand (fiore_v15.json), the railway's order (Railway.java) and their stories."""
    towns = load(DATA / "town_life/towns.json")["towns"]
    spots = load(DATA / "quest_world/fiore_v15.json")["sites"]
    code = (JAVA / "quest/Railway.java").read_text(encoding="utf-8")
    order = re.findall(r'"(\w+)"', re.search(r"ORDER = List\.of\(([^)]*)\)", code)[1])
    looks = (ROOT / "docs/magic/quest-world.md").read_text(encoding="utf-8").split("| Town | Where (x, z) | What it is |\n", 1)[1]
    looks = dict((c[0].lower(), c[2]) for c in ([x.strip() for x in r.strip("|").split("|")]
                                        for r in looks.split("\n\n", 1)[0].splitlines()[1:]))
    if len(order) != 11 or set(order) != set(looks):  # quest-world.md names them by their ids
        raise SystemExit("Railway.java or quest-world.md no longer names the eleven outer towns as expected")
    rows = []
    for i in [*order, *(i for i in towns if i not in order)]:
        t, (x, z) = towns[i], spots[i]
        story = [f'<a href="#quest-{slug(q)}">{esc(c["title"])}</a>' for q, c in QUESTS.items()
                 if q == "side_" + i or q.startswith(f"side_{i}_")]
        rows.append([esc(t["title"]), f"{way_to(x, z)}, {round(math.hypot(x, z), -2):,.0f} blocks", esc(looks.get(i, "").capitalize()
                     or "One of the first towns, close to the city"), esc(t["festival"]), "<br>".join(story) or "See <a href=\"#all-quests\">every quest</a>"])
    stops = [(towns[i]["title"], *spots[i]) for i in order] + [("Eisenwald", *spots["eisenwald_station"]),
                                                               ("Railford", *spots["oshibana_station"])]
    at = [(t, 400 + x * .088, 360 + z * .088) for t, x, z in stops]
    line = " ".join(f"{x:.0f},{y:.0f}" for _, x, y in at)
    aside = {"Snowbell": (-12, -12), "Scentwater": (0, 32), "Serpent Canals": (0, 32), "Lanternspring": (16, 7)}  # Clear of the line.
    dots = ""
    for t, x, y in at:
        dx, dy = aside.get(t, (-15 if x < 380 else 15, 7))
        dots += (f'<circle cx="{x:.0f}" cy="{y:.0f}" r="8"/><text x="{x + dx:.0f}" y="{y + dy:.0f}" text-anchor='
                 f'{"end" if dx < 0 else "start" if dx else "middle"}>{esc(t)}</text>')
    chart = (f'<svg class=line viewBox="20 40 760 660" role=img aria-label="Map of the Brightmarch Railway"><polygon points="{line}"/>'
             f'{dots}<rect x="391" y="351" width="18" height="18"/><text x="400" y="392" text-anchor=middle>The city</text></svg>')
    site.add("Look it up", "towns", "Every town and the railway",
             "<h2>The line</h2><p>North is up. The real track bends round hills and water between the stops. There is no "
             "station in the city: walk east to Railford or Eisenwald, or meet the train anywhere else.</p>" + chart
             + "<h2>The towns</h2>" + table(["Town", "From the city", "What it is", "Festival", "Its story"], rows)
             + picture("towns-inner", "Snowbell, Lanternspring, Playhouse Row and Copperlane")
             + '<p><a href="#world-towns">How festivals and attacks work</a> and <a href="#world-the-brightmarch-railway">how to '
             'ride</a>.</p>', "Seventeen towns where people live, thirteen stations, and free trains between them.")


def vehicle_page(site):
    """What can be built at the Engineering Bench, from VehicleFrame.java."""
    code = (JAVA / "world/edolas/vehicle/VehicleFrame.java").read_text(encoding="utf-8")
    ours = set(re.findall(r"this == (\w+)", re.search(r"boolean engineering\(\) \{(.*?)\}", code, re.S)[1]))
    on = {"LAND": "Land", "WATER": "Water", "AIR": "Air", "DEEP": "On and under water", "GLIDE": "Sand, snow and ice"}
    rows = []
    for kind, title, medium, engine, rest in re.findall(
            r'(\w+)\("\w+", "([^"]+)", Medium\.(\w+), EngineTier\.(\w+),(.*?)\)[,;]\n(?=\n|    [A-Z/])', code, re.S):
        if kind in ours:
            rows.append([esc(title), str(rest.count("new Vec3(")), on[medium], engine.capitalize()])
    if len(rows) != len(ours):
        raise SystemExit("VehicleFrame.java no longer reads as expected")
    site.add("Look it up", "vehicles", "Every vehicle", picture("vehicles", "The Party Airship, the Submarine and the Dune Glider")
             + table(["Vehicle", "Seats", "Goes on", "Weakest engine it takes"], rows)
             + '<p>There are three engines, from weak to strong: Spark, Flame and Sky. The blueprints of the Dune Glider, the '
             'Submarine and the Party Airship come from the stories of <a href="#quest-side-malba">Noonreach</a>, <a '
             'href="#quest-side-margaret">Serpent Canals</a> and <a href="#quest-side-clover">Greenhollow</a>. <a href="#gear-vehicles">How '
             'vehicles work</a> and <a href="#recipes">every recipe</a>.</p>',
             "What you can build at an Engineering Bench.")


def country_page(site):
    """Where each country lies (Provinces.java), its lord (WildLords.java) and its monsters (the biomes)."""
    def java(file, pattern):
        return re.findall(pattern, (JAVA / "quest" / file).read_text(encoding="utf-8"))

    way = {b: way_to(x, z) for b, x, z in java("Provinces.java", r'new Province\("(\w+)", (-?\d+), (-?\d+)\)')}
    lords = {b: f"{title} <small>{LANG['entity.arcaneguilds.' + mob]}</small>"
             for b, mob, title in java("WildLords.java", r'new Lord\("(\w*)", "(\w+)", "([^"]+)"')}
    wild = load(DATA / "quest_world/wild.json")["biomes"]
    if set(way) != {b for b, x in wild.items() if not x["sea"]} or set(lords) != {*wild, ""}:
        raise SystemExit("Provinces.java or WildLords.java no longer reads as expected")
    rows = []
    for b in [*way, *(b for b in wild if b not in way)]:
        spawns = [x for group in load(DATA / f"worldgen/biome/{b}.json")["spawners"].values() for x in group
                  if x["type"].startswith("arcaneguilds:")]
        spawns.sort(key=lambda x: -x["weight"])
        rows.append([f"<b>{esc(LANG['biome.arcaneguilds.' + b])}</b>", way.get(b, "In the wilds"),
                     esc(", ".join(LANG["entity.arcaneguilds." + bare(x["type"])] for x in spawns)), lords[b]])
    site.add("Look it up", "countries", "Every country",
             table(["Country", "From the city", "Monsters, most common first", "Its lord"], rows)
             + f"<p>In normal Minecraft country the lord is the {lords['']}.</p>"
             + '<p><a href="#world-who-lives-there">How each monster fights</a> and <a href="#world-lords-of-the-wild">how '
             'the lords work</a>.</p>',
             "The twelve provinces of Brightmarch lie round the city, and the marches beyond them have the same countries again. All of them, and two seas, are out in the wilds.")


def recipe_page(site):
    rows = []
    for r in folder(DATA / "recipe").values():
        need = collections.Counter()

        def label(x):
            x = x[0] if isinstance(x, list) else x
            return "Any " + bare(x["tag"]).split("/")[-1].replace("_", " ").rstrip("s") if "tag" in x else name(x["item"])

        def short(x):
            words = label(x).replace("'", "").split()
            return "".join(w[0] for w in words).upper() if len(words) > 1 else words[0][:2]

        if "pattern" in r:
            for ch in "".join(r["pattern"]).replace(" ", ""):
                need[label(r["key"][ch])] += 1
            size = max(len(p) for p in r["pattern"])
            grid = "".join(f'<i title="{esc(label(r["key"][ch]))}">{esc(short(r["key"][ch]))}</i>' if ch != " "
                           else "<i></i>" for p in r["pattern"] for ch in p.ljust(size))
            marks = {label(x): short(x) for x in r["key"].values()}
            if len(set(marks.values())) < len(marks):
                raise SystemExit(f"Two ingredients of {r['result']['id']} have the same letters: {marks}")
            grid = f'<div class=grid style="--n:{size}">{grid}</div>'
        else:
            marks = {}
            for x in r["ingredients"]:
                need[label(x)] += 1
            grid = "Any order"
        made, count = r["result"], r["result"].get("count", 1)
        rows.append([esc(name(made["id"])) + (f" x {count}" if count > 1 else ""),
                     esc(", ".join(f"{n} {i}" + (f" ({marks[i]})" if i in marks else "") for i, n in need.items())), grid])
    site.add("Look it up", "recipes", "Every recipe",
             table(["You make", "You need", "Where it goes"], sorted(rows)),
             "Everything FairyCraft adds to the crafting table.")


def tavern_page(site):
    """Fiore Living, the pack's own mod for furniture, food and fish, from its two lists."""
    def tables(file):
        text = (ROOT / "pack/fiore-living" / file).read_text(encoding="utf-8")
        text = re.sub(r"Mana trickle \((\d+)% of 1% per second\)", lambda m: f"0.{m[1]}% of your Mana back each second", text)
        text = re.sub(r"(\d+) (max )?HP", lambda m: f"{int(m[1]) * SCALE} {m[2] or ''}Health", text)
        text = re.sub(r"(\d+) min\b", "\\1\u00a0min", text).replace(" mana", " Mana")
        return [[[rich(c.strip()) for c in line.split("|")[1:-1]] for line in block.splitlines()[2:]]
                for block in re.findall(r"(?:^\|.*\n?)+", text, re.M)]

    made, = tables("Recipes.md")
    dishes, fish, rare = tables("Tavern-Menu.md")
    if len(made) < 80 or len(fish) + len(rare) != 16:
        raise SystemExit("pack/fiore-living no longer reads as expected")
    body = [
        "<h2>Food and drinks</h2><p>One meal and one drink work at a time. A new one takes the place of the old.</p>"
        + table(["You make", "You need, in any order", "What it does"], [r for r in made if r[2]]),
        "<h2>Merchant dishes</h2><p>These can't be crafted. Only merchants sell them, on servers that have set them up.</p>"
        + table(["Dish", "Food", "Lasts", "What it does"], [r[:4] for r in dishes]),
        "<h2>Fish</h2><p>You catch these with a normal rod. <code>/fiorefish</code> is your journal.</p>"
        + table(["Fish", "Chance", "Waters"], [r[:3] for r in fish]),
        "<h2>Rare fish</h2><p>Hold the lure in your other hand until you reel in. It isn't used up. After the splash, wait "
        "for the chime, then sneak or look up at once: that makes a rare catch much more likely. Reel in at the bite.</p>"
        + table(["Fish", "Lure", "Where or how"], [r[:3] for r in rare]),
        "<h2>Furniture and flags</h2>"
        + table(["You make", "You need, in any order"], [r[:2] for r in made if not r[2]], "pair")]
    site.add("Look it up", "tavern", "Food, fish and furniture", "".join(body),
             "Tavern food with a use, sixteen kinds of fish, and everything for a guild hall.")


def markdown_table(text, heading):
    part = text.split(f"\n{heading}\n", 1)[1]
    part = re.split(r"\n#{2,3} ", part, maxsplit=1)[0]
    return [[c.strip() for c in row.strip().strip("|").split(" | ")] for row in part.splitlines()
            if row.startswith("| `")]


def command_page(site):
    text = (ROOT / "docs/COMMANDS.md").read_text(encoding="utf-8")
    rows = markdown_table(text, "## Players") + markdown_table(text, "### Edolas: for players")
    safety = "## Keeping the server safe (moderation, block log, backups)"
    rows += [[c, w.replace("Anyone: sends", "Sends").replace(" for `/staff reports`", " for later")] for c, w in markdown_table(text, safety) if c.startswith("`/report")]
    groups = collections.OrderedDict()
    for command, what in rows:
        if what.startswith("Staff:"):
            continue
        what = re.sub(r"\s*(Staff skip[^.]*\.|\(staff: [^)]*\))", "", what)
        groups.setdefault(re.match(r"`/(\w+)", command).group(1), []).append([rich(command), rich(what)])
    body = "".join(f'<h2 id="command-{g}">/{g}</h2>' + table(["Command", "What it does"], r, "pair commands")
                   for g, r in groups.items())
    site.add("Look it up", "commands", "Every command", body,
             "Type these in chat. Words in &lt; &gt; are for you to fill in.")


def install_steps():
    text = (ROOT / "docs/PLAYER-GUIDE.md").read_text(encoding="utf-8")
    part = text.split("## Install\n", 1)[1].split("\n## ", 1)[0]
    steps = []
    for s in re.findall(r"^\d+\. (.+)$", part, re.M):
        if "releases/" in s:  # The wiki never points at the repository (Evan, Dec 22).
            s = ("Get the newest FairyCraft ZIP from whoever invited you to the server. Its name ends in "
                 "`NeoForge-CurseForge.zip`. Don't unzip it.")
        s = re.sub(r"\[(.+?)\]\((.+?)\)", r'<a href="\2">\1</a>', rich(s))
        bold = re.sub(r"[*][*](.+?)[*][*]", r"<b>\1</b>", s)  # not inside the f-string: Python before 3.12 refuses the backslash
        steps.append(f"<li>{bold}</li>")
    return f"<ol class=steps>{''.join(steps)}</ol>"


def home_page(site):
    schools = [s for s in SCHOOLS.values()]
    chapters = "".join(f'<a href="#{c["id"]}"><b>{esc(c["title"])}</b><span>{rich(c["summary"])}</span></a>'
                       for c in GUIDE["chapters"] if c["id"] != "schools")
    body = (f'<div class=hero><h1>Pick your magic</h1><p>{sum(not s["lost_magic"] for s in schools)} schools to choose '
            f'from, {sum(s["lost_magic"] for s in schools)} more to find, {len(MOVES):,} spells between them. '
            f'<a href="#start">New here? Start with your first hour</a>.</p>{school_tiles(False)}</div>'
            '<div class=shots>' + picture("train", "Ride the Brightmarch Railway", "towns")
            + picture("council", "Serve the Magic Council, or run from it", "law") + picture("quest-village", "Find work in the Quest Village", "quests")
            + f'</div><h2>How the game works</h2><div class=cards>{chapters}</div>'
            f'<h2 id=install>Install it</h2>{install_steps()}')
    site.add("Guide", "home", "Home", body, cls="home")


def build(out):
    site = Site()
    home_page(site)
    guide_pages(site)
    quest_pages(site)
    armour_page(site)
    town_page(site)
    country_page(site)
    vehicle_page(site)
    recipe_page(site)
    tavern_page(site)
    command_page(site)
    school_pages(site)
    groups = collections.OrderedDict((g, []) for g in ("Guide", "Look it up", "Schools of magic", "Lost Magic"))
    for g, ident, title in site.nav:
        groups[g].append(f'<a href="#{ident}">{esc(title)}</a>')
    nav = "".join(f"<details{' open' if g in ('Guide', 'Look it up') else ''}><summary>{g}</summary>{''.join(a)}"
                  "</details>" for g, a in groups.items())
    page = (HERE / "page.html").read_text(encoding="utf-8").replace("{{nav}}", nav).replace(
        "{{pages}}", "\n".join(site.pages))
    if re.search(r"github|evansannit|bmichel", page + (HERE / "wiki.js").read_text() + (HERE / "wiki.css").read_text(), re.I):
        raise SystemExit("The wiki must not point at the repository or its owners")
    if re.search(r"\{(key|fact):", page):
        raise SystemExit("A key or fact was left unfilled")
    ids = re.findall(r'\bid="?([\w-]+)', page)
    twice = [i for i, n in collections.Counter(ids).items() if n > 1]
    dead = {h for h in re.findall(r'href="#([\w-]+)"', page)} - set(ids)
    if twice or dead:
        raise SystemExit(f"Repeated ids {twice[:5]}, links to nothing {sorted(dead)[:5]}")
    shutil.rmtree(out, ignore_errors=True)
    (out / "img").mkdir(parents=True)
    (out / "index.html").write_text(page, encoding="utf-8")
    for f in ("wiki.css", "wiki.js"):
        shutil.copy(HERE / f, out / f)
    for f in (HERE / "img").glob("*.jpg"):
        if f"img/{f.name}" in page:
            shutil.copy(f, out / "img")
    for i, s in SCHOOLS.items():
        if not s["lost_magic"]:
            shutil.copy(ASSETS / f"textures/gui/{i}.png", out / "img")
    (out / ".nojekyll").touch()
    print(f"{out}: {len(site.pages)} pages, {len(page) // 1024} KB")


if __name__ == "__main__":
    if "--moves" in sys.argv:
        print(json.dumps({s["id"]: [s["label"], s["mana"], s["ticks"], s["scroll"] or ""]
                          for i in SCHOOLS for s in spells(i)}))
    else:
        build(ROOT / "build/wiki")
