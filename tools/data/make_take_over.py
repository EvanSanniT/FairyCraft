"""Gives every Take Over soul its own fighting style: python3 tools/data/make_take_over.py

Numbers for the body (swift, leap, steady) only go on the full form; the strike goes on the partial form as well.
TakeOver.java says what each key does. Sizes: Elfman's beasts are bigger than a person, a few animals smaller.
"""

import json
import pathlib

MOVES = pathlib.Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds/magic/moves"
KEYS = ("swift", "leap", "steady", "swims", "night", "fireproof", "strike")

# soul: (strike, size, what the body can do)
SOULS = {
    # Beast Soul (Elfman): size, weight and claws
    "weretiger": ("bleed", 1.12, dict(swift=.22, leap=.06)),            # canon: the fast one
    "vulcan": ("crush", 1.18, dict(leap=.12, steady=.3)),
    "forest_vulcan": ("crush", 1.18, dict(leap=.14, steady=.2)),
    "wyvern": ("venom", 1.12, {}),
    "boar": ("toss", 1.08, dict(swift=.12, steady=.3)),
    "wolf": ("bleed", 1.05, dict(swift=.18, night=True)),
    "gorilla": ("crush", 1.15, dict(leap=.08, steady=.4)),
    "rhino": ("crush", 1.18, dict(steady=.7)),
    "badger": ("bleed", 1.0, dict(steady=.4, night=True)),
    "hyena": ("leech", 1.02, dict(swift=.12, night=True)),
    "goat": ("toss", 1.05, dict(leap=.16)),
    "jackal": ("bleed", 1.0, dict(swift=.2)),
    "sand_beast": ("chill", 1.18, dict(steady=.5, fireproof=True)),       # sand clogs the joints: slows
    "lynx": ("bleed", 1.05, dict(swift=.12, leap=.12, night=True)),
    "bison": ("crush", 1.18, dict(swift=.08, steady=.5)),
    "croc": ("bleed", 1.12, dict(swims=True, steady=.3)),
    # Satan Soul (Mirajane): power, fire, fear
    "sitri": ("burn", 1.08, dict(fireproof=True)),
    "halphas": ("shock", 1.1, {}),
    "alegria": ("leech", 1.08, dict(steady=.4)),
    "gorgon": ("chill", 1.05, dict(night=True)),                          # half turned to stone
    "imp": ("burn", .92, dict(swift=.12, leap=.1, fireproof=True)),
    "gargoyle": ("crush", 1.08, dict(steady=.5)),
    "hellhound": ("burn", 1.05, dict(swift=.18, fireproof=True)),
    "shade": ("daunt", 1.0, dict(swift=.1, night=True)),
    "goblin": ("bleed", .9, dict(swift=.15, night=True)),
    "gremlin": ("shock", .9, dict(night=True)),
    "wisp": ("burn", .95, dict(leap=.1, night=True, fireproof=True)),
    "ghoul": ("leech", 1.0, dict(night=True)),
    "kobold": ("bleed", .95, dict(steady=.2, night=True)),
    "banshee": ("daunt", 1.0, dict(leap=.1, night=True)),
    "mephit": ("burn", .92, dict(fireproof=True)),
    "sprite": ("chill", .9, {}),
    # Animal Soul (Lisanna): quick feet, wings and water
    "griffin": ("toss", 1.08, {}),
    "fox": ("burn", 1.0, dict(swift=.18, night=True)),                    # fox fire
    "owl": ("mark", 1.0, dict(night=True)),
    "dolphin": ("shock", 1.0, dict(swims=True, leap=.08)),
    "squirrel": ("bleed", .9, dict(swift=.15, leap=.14)),
    "frog": ("venom", .95, dict(leap=.2, swims=True)),
    "bat": ("leech", .95, dict(night=True)),
    "turtle": ("crush", 1.0, dict(steady=.6, swims=True)),
    "fish": ("chill", 1.0, dict(swims=True)),
    "pig": ("toss", 1.0, dict(swift=.1, steady=.2)),
    "crab": ("bleed", 1.0, dict(steady=.5, swims=True)),
    "duck": ("crush", .92, dict(swims=True)),
    "snake": ("venom", 1.0, dict(swift=.1, night=True)),
    "hawk": ("mark", 1.0, {}),
    "otter": ("chill", .95, dict(swift=.1, swims=True)),
    "deer": ("toss", 1.0, dict(swift=.2, leap=.12)),
}
# The magics' own forms: (strike, None keeps the size, body)
OWN = {
    "beast_arm_iron_bull": ("crush", None, {}),
    "beast_soul_lizardman": ("bleed", None, dict(swims=True)),
    "beast_soul_full": ("crush", None, dict(steady=.5)),
    "satan_soul_full": ("shock", None, dict(night=True)),
    "animal_soul_harpy": ("bleed", None, {}),
}


def write(name, strike, size, body):
    path = next(MOVES.rglob(name + ".json"))
    text = path.read_text()
    move = json.loads(text)
    b = move["behavior"]
    for k in KEYS:
        b.pop(k, None)
    b["strike"] = strike
    b.update(body)
    if size is not None:
        b.pop("scale", None)
        if size != 1:
            b["scale"] = size
    path.write_text(json.dumps(move, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    for soul, (strike, size, body) in SOULS.items():
        write(soul + "_full", strike, size, body)
        write(soul + "_partial", strike, None, {})
    for move, (strike, size, body) in OWN.items():
        write(move, strike, size, body)
