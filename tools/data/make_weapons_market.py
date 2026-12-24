"""Stock and prices of the weapons market (Evan, Dec 24 2026: armour can be bought there, but make it expensive, with
the price justified by how good, rare and useful a piece is).

Kagura's counter at Mermaid Heel opens this Jewel Economy shop (WeaponsMarket.java). It keeps the ten weapons she
already sold at their old prices and adds every armour set. A set's price grows with the square of its protection, so
each step up costs more than the last, and is then multiplied by its rarity. Town sets get the same formula, written to
armour.json, so the K menu never undercuts the market. Run after changing armour.json:

    python3 tools/data/make_weapons_market.py
"""
import json
import pathlib
import re

DATA = pathlib.Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds"
# A quest pays 20,000 to 50,000 Jewel.
RARITY = {"common": 1, "uncommon": 1.5, "rare": 2.5, "epic": 5, "legendary": 10}
# The share of a set's protection each piece gives, as ArmourCatalog.Slot splits it.
SHARE = {"head": 20, "chest": 35, "legs": 30, "feet": 15}


def price(s):
    """Jewel for the whole set. One point of toughness is worth two and a half of defence."""
    protection = s["defense"] + 2.5 * s["toughness"]
    return round((20_000 + 45 * protection ** 2) * RARITY[s.get("rarity", "common")] / 10_000) * 10_000


def plain(item, count, cost):
    return {"item": {"id": "minecraft:" + item, "count": count}, "price": cost}


def main():
    entries = [plain("iron_sword", 1, 2000), plain("iron_axe", 1, 2000), plain("bow", 1, 1000), plain("arrow", 16, 600),
               plain("crossbow", 1, 2000), plain("spectral_arrow", 8, 900), plain("diamond_sword", 1, 8000),
               plain("diamond_axe", 1, 8000), plain("trident", 1, 10000)]
    archenemy = plain("diamond_sword", 1, 20000)
    archenemy["item"]["components"] = {
        "minecraft:custom_name": '{"text":"Archenemy","color":"dark_purple","italic":false}',
        "minecraft:lore": ['{"text":"Kagura keeps it sheathed","color":"gray","italic":false}'],
        "minecraft:enchantments": {"levels": {"minecraft:sharpness": 3, "minecraft:unbreaking": 2}}}
    entries.append(archenemy)

    path = DATA / "magic/armour.json"
    text = path.read_text()
    data = json.loads(text)
    town = [s for s in data["town_sets"] if s["price"]]  # the Guild Uniform stays free
    for s in town:
        text, n = re.subn(r'("id": "%s",[^}]*?"price": )\d+' % s["id"], r"\g<1>%d" % price(s), text, count=1)
        assert n == 1, s["id"]
    path.write_text(text)
    for s in sorted(town + data["world_sets"], key=lambda s: s["rating"]):
        print(f"{s['id'][13:]:32}{s.get('rarity', 'town'):10} rating {s['rating']:3}  {price(s):>10,}")
        for slot, share in SHARE.items():
            entries.append({"item": {"id": "arcaneguilds:fairy_armour_" + slot, "count": 1,
                                     "components": {"minecraft:custom_data": {"set": s["id"]}}},
                            "price": price(s) * share // 100})
    out = DATA / "jewel_shops/weapons_market.json"
    out.parent.mkdir(exist_ok=True)
    out.write_text(json.dumps({"title": "Weapons Market", "entries": entries}, indent=2) + "\n")
    print(len(entries), "offers")


if __name__ == "__main__":
    main()
