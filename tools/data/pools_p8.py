"""Run last after the pool generators. Names approved at b1ebbdb1. No arsenal or Slayer edits."""
from collections import defaultdict
from pathlib import Path
from pool_traits import TRAITS

from balance313 import max_reach, score_move, move_kind
from pools412 import MAGIC, update_translations, CHESTS, NAMESPACE as NS, read, write, save_chests, slug
from spell_audit_fixes import replace, tune

JAVA = Path("common/src/main/java/com/arcaneguilds/magic/kit")
BALANCE = read(MAGIC / "balance.json")


def attack(kind, reach, damage, targets=1, radius=0, **params):
    shape = dict(projectile="bolt", delayed_burst="burst", dash="strike").get(kind, kind)
    return kind, shape, "aoe" if targets > 1 else "single_target", reach, radius, targets, damage, params


def shot(reach, speed, damage=9, **params):
    return attack("projectile", reach, damage, speed=speed, per_tick_fx=True, **params)


def thrust(reach, damage, **params):
    return attack("strike", reach, damage, kind_override="lane_cut", **params)


def aura(ticks, **params):
    return "aura", "armor", "defensive", 12 if params.get("heal_ally") else 0, 0, 1, 0, dict(duration_ticks=ticks, **params)


def wall(kind, hits, **params):
    return kind, "shield" if kind == "shield" else "wall", "defensive", 2, 1.6, 1, 0, dict(hits=hits, **params)


def fan(reach, angle, **params):
    return attack("cone", reach, 12, 5, 2, half_angle_deg=angle, **params)


def burst(radius, damage=13, **params):
    return attack("burst", 0, damage, 6, radius, centered_on_caster=True, **params)


def ground(radius, damage=14, **params):
    return attack("burst", 14, damage, 5, radius, aimed_ground=True, **params)


def dodge(reach, lift, **params):
    return "dash", "strike", "defensive", reach, 0, 1, 0, dict(dodge=True, lift=lift, **params)


# Each row owns its mechanic. Values are starting budgets before the band/floor pass.
ADDITIONS = {
    "ice_make": [
        ('Ice-Make: Wall', True, wall("wall", 3)),
        ('Ice-Make: Rampart', True, wall("wall", 2, kind_override="pillar_ring", pillar_count=4)),
        ('Ice-Make: Clone', True, dodge(5, .18, direction="back", self_effects="invisibility:20:0")),
        ('Ice-Make: Fishnet', True, ground(3, stun_ticks=18)),
        ('Ice-Make: Saucer', True, attack("lane", 18, 11, 4, 1, pierce=True, width=.85)),
        ('Ice-Make: Knuckle', True, thrust(4, 10, knockback=1.25, vertical_push=.18)),
        ('Ice-Make: Cannon', True, shot(22, 1.5, 16, projectile_blast_radius=3, windup=15)),
        ('Ice-Make: Mouse', True, shot(14, 1.35, 4, count=4, spread_rad=.34, effects="glowing:70:0")),
        ('Ice-Make: Snow Tiger', True, attack("dash", 12, 14, launch_y=.25, stop_offset=1)),
        ('Ice-Make: Hedgehog', True, aura(52, shock_melee=4, damage_reduction=.24)),
        ('Ice-Make: Titan Feet', True, attack("rain", 14, 17, 5, 3, waves=2, wave_interval_ticks=11, effects="levitation:5:0")),
        ('Ice-Make: Diamond Cage', True, thrust(10, 15, pin_ticks=24, effects="resistance:24:2")),
    ],
    "sword_magic": [
        ('Requip: Rapier Salute', False, thrust(5, 8, width=.35)),
        ('Requip: Swordbreaker', False, aura(26, damage_reduction=.42, knockback=.65)),
        ('Requip: Jousting Lance', False, attack("dash", 14, 15, knockback=1.25, rush_speed=1.4)),
        ('Requip: Vaulting Staff', False, dodge(7, .56, self_effects="resistance:25:0")),
        ('Requip: Chain Flail', False, burst(5, knockback=.6, stun_ticks=6)),
        ('Requip: Pavise', False, wall("shield", 3)),
        ('Requip: Dagger Recall', False, shot(16, 2.6, width=.26)),
        ('Requip: Estoc', False, thrust(4, 13, break_guard=True, armor_piercing=True)),
        ('Requip: Banner of the Knight', False, aura(65, ally_radius=5, self_effects="resistance:45:0")),
        ('Requip: Draw Cut', False, aura(30, shock_melee=6, knockback=.4)),
        ('Requip: Twin Scabbards', False, aura(38, plates=2, self_effects="speed:25:0")),
        ("Requip: Executioner's Sword", False, thrust(4, 19, windup=14, vertical_push=-.35)),
    ],
    "card_magic": [
        ('Card Magic: Ace of Spades', False, shot(24, 2.35, 8, width=.18)),
        ('Card Magic: Pair of Hearts', False, aura(34, ally_radius=10)),
        ('Card Magic: Three of Clubs', False, shot(16, 1.9, 6, count=3, spread_rad=.29, pierce=True)),
        ('Card Magic: Diamond Cut', False, shot(20, 1.3, 13)),
        ("Card Magic: Joker's Switch", False, dodge(9, .07, self_effects="invisibility:16:0")),
        ('Card Magic: House Rules', False, shot(17, 1.6, 10, effects="slowness:18:2")),
        ('Card Magic: Bottom Deal', False, attack("lane", 16, 12, 4, .65, width=.65, pierce=True)),
        ('Card Magic: Fold', False, aura(24, plates=1, self_effects="speed:20:1")),
        ('Card Magic: Double Down', False, shot(15, 2.3, 7, width=.42, follow_up_damage=5)),
        ('Card Magic: Wild Suit', False, fan(9, 46, knockback=.3, slow_ticks=16)),
        ('Card Magic: Cut the Deck', False, aura(50, projectile_cut=.4, ally_radius=4, self_effects="resistance:28:0")),
        ('Card Magic: Straight Flush', False, shot(22, 2.8, 5, count=5, spread_rad=.045)),
    ],
    "guns_magic": [
        ('Needle Round', False, shot(22, 3.1, 6, width=.13)),
        ('Grapnel Round', False, shot(16, 2.5, 9, width=.4)),
        ('Tripwire Volley', False, attack("lane", 16, 15, 3, .55, width=.55, stun_ticks=14, pierce=True)),
        ('Recoil Vault', False, burst(3, knockback=1.2, vertical_push=.16, self_effects="slow_falling:20:0")),
        ('Covering Fire', False, attack("lane", 23, 11, 5, 1.3, width=1.3, effects="weakness:55:0")),
        ('Tracer Round', False, shot(28, 2.75, 7, effects="glowing:100:0")),
        ('Breach Load', False, fan(5, 32, break_guard=True, knockback=.95)),
        ('Splinter Round', False, shot(20, 2.5, 13, width=.28)),
        ("Deadeye's Patience", False, shot(28, 3.6, 18, width=.19, windup=18)),
        ('Interceptor Round', False, shot(15, 3.8, 8, width=.7)),
        ('Skipping Bullet', False, shot(24, 2.2, 11, ricochets=1)),
        ('Six at Sundown', False, attack("cone", 22, 13, 6, 2, half_angle_deg=36, windup=13)),
    ],
    "celestial_spirit": [
        ('Gottfried', True, attack("lane", 24, 21, 6, 1.6, width=1.6, windup=18)),
        ('Celestial Magic: Homeward Star', False, aura(55, ally_radius=8, self_effects="speed:55:1")),
        ('Celestial Magic: Binary Orbit', False, ground(3, effects="weakness:38:0")),
        ('Celestial Magic: Comet Tail', False, attack("dash", 10, 11, 4, 1, pierce=True, effects="slowness:18:1")),
        ('Celestial Magic: Moonrise', False, aura(80, ally_radius=6, self_effects="slow_falling:80:0")),
        ('Celestial Magic: Hunter’s Belt', False, aura(70, melee_bonus=1.35, self_effects="strength:46:0")),
        ('Celestial Magic: Eclipse Glass', False, aura(46, spell_cut=.35, projectile_cut=.5, ally_radius=5, self_effects="absorption:46:0")),
        ('Celestial Magic: Star Chart', False, attack("lane", 19, 13, 3, 1, width=1, chain_lightning=True)),
        ('Celestial Magic: Tidal Star', False, burst(6, knockback=-.85, vertical_push=.06)),
        ('Celestial Magic: Evening Wish', False, aura(64, ally_radius=8)),
        ('Celestial Magic: Dawn Gate', False, aura(35, ally_radius=5, self_effects="speed:35:0")),
        ('Celestial Magic: Last Light', False, shot(24, 1.7, 16, homing=True, max_homing_ticks=10)),
    ],
}

# Stable ids preserve saves and Wave B scrolls.
RENAMES = {
    "pool_b_animal_soul_feather_screen": ('Animal Soul: Moulting Escape', dodge(6, .3, self_effects="speed:36:0")),
    "pool_b_arc_of_embodiment_marionette_blade": ('Arc of Embodiment: Clockwork Jaws', ground(2, stun_ticks=12)),
    "pool_b_arc_of_time_unspent_hour": ('Arc of Time: Second Hand', wall("shield", 1, reflect=True)),
    "pool_b_beast_arm_scale_mantle": ('Beast Arm: Porcupine Quills', aura(46, shock_melee=5, damage_reduction=.2)),
    "pool_b_card_magic_face_down_seal": ('Card Magic: Marked Deck', shot(18, 1.8, 8, effects="glowing:80:0,weakness:30:0")),
    "pool_b_celestial_magic_astral_lifeline": ('Celestial Magic: Wishing Well', aura(70, ally_radius=5, self_effects="resistance:24:0")),
    "pool_b_crash_shard_screen": ('Crash: Fault Catcher', aura(30, plates=1)),
    "pool_b_nightwing_shear": ("Devil's Toll", thrust(9, 11, effects="weakness:32:0")),
    "pool_b_stone_rib": ('Lodestone Arch', ground(3.5, effects="slowness:20:1")),
    "pool_b_staff_counterspin": ('Lacrima Afterimage', attack("lane", 14, 10, 3, .8, follow_up_delay=12, follow_up_damage=5, width=.8)),
    "pool_b_cinder_crest": ('Flashover', ground(3, effects="glowing:20:0")),
    "pool_b_spiral_kata": ('"Pendulum" Kata', fan(7, 70, knockback=.55)),
    "pool_b_crossfire_round": ('Powder Keg Round', shot(25, 2.4, 10, effects="glowing:50:0")),
    "pool_b_heavenly_body_star_needle": ('Heavenly Body: Occultation', aura(35, projectile_cut=.2, spell_cut=.55)),
    "pool_b_high_speed_switchback": ('High Speed: Photo Finish', attack("dash", 13, 14, 3, .8, pierce=True, self_effects="speed:20:1")),
    "pool_b_magnetic_arc": ('Lightning Rod', shot(21, 2.1, 10, chain_lightning=True)),
    "pool_b_memory_make_remembered_parry": ('Memory-Make: Last Lesson', aura(50, damage_reduction=.32)),
    "pool_b_dark_ecriture_thorn_script": ('Dark Écriture: Trespass', attack("lane", 12, 15, 3, .9, stun_ticks=17, width=.9)),
    "pool_b_chevron_formation": ("Puppeteer's Exchange", aura(42, heal_ally=True, heal_hp=4, self_effects="absorption:40:0")),
    "pool_b_maguilty_echo_needle": ('Maguilty Heartbeat', aura(60, heal_ally=True, heal_hp=7, self_effects="regeneration:50:0")),
    "pool_b_solid_script_echo": ('Solid Script: Bounce', burst(4, knockback=1.5, vertical_push=.35)),
    "pool_b_requip_crossguard": ('Requip: Catching Fork', thrust(5, 14, pin_ticks=12, knockback=.7)),
    "pool_b_direct_line_jump_cut": ('Direct Line: Emergency Exit', dodge(8, .12, direction="back", self_effects="invisibility:22:0")),
    "pool_b_giant_heel_tap": ('Giant: Helping Hand', aura(40, ally_radius=4, self_effects="resistance:35:1")),
    "pool_b_water_mantle": ('Lifeboat Current', aura(60, ally_radius=6, self_effects="slow_falling:60:0,fire_resistance:60:0")),
    "pool_b_crosswind_sweep": ('Slipstream Passage', fan(12, 24, effects="slowness:20:1", self_effects="speed:45:1")),
}

PALETTES = {
    "ice_make": ("ice", "#86DEFF"),
    "sword_magic": ("physical", "#DBB6FF"),
    "card_magic": ("fire", "#FFB260"),
    "guns_magic": ("physical", "#F3C982"),
    "celestial_spirit": ("light", "#FFE38A"),
}


# Rebuild the donor templates that gave these attacks the wrong delivery.
DELIVERY = {
    "pool_b_crash_split_horizon": attack("dash", 8, 13, width=.7, stop_offset=1.4, knockback=.3, break_guard=True),
    "pool_b_high_speed_heel_reversal": attack("dash", 14, 12, width=.7, launch_y=.2, self_effects="slow_falling:60:0"),
    "pool_b_kitewind_blade": shot(20, 2.1, 5, count=3, spread_rad=.12, width=.28),
    "pool_b_memory_make_mirror_of_yesterday": shot(24, 1.35, 14, width=.65),
    "pool_b_memory_make_the_frozen_archive": thrust(5, 14, width=.65, effects="slowness:10:1"),
    "pool_b_violet_wake": shot(20, 1.85, 5, count=3, spread_rad=.16, burn_ticks=20),
    "pool_b_wind_funnel": attack("lane", 20, 13, 4, 1.1, width=1.1),
    "shatter_line": attack("lane", 21, 16, 4, 1, width=1, pierce=True, break_guard=True),
    "water_nebula": ground(4, effects="slowness:16:0"),
    "magic_wind_palm": fan(8, 45, knockback=.55),
    "purple_rain": shot(21, 2, 4, count=5, spread_rad=.15, burn_ticks=25),
    "pool_b_ice_make_arrows": shot(23, 2.5, 4, count=5, spread_rad=.18),
    "pool_b_ice_make_cold_slicer": attack("lane", 12, 12, 3, .75, width=.75, effects="slowness:14:1"),
    "pool_b_ice_make_crescent_blades": shot(19, 1.65, 6, count=2, pierce=True, spread_rad=.24),
    "pool_b_ice_make_death_scythe": fan(6, 82, knockback=.65),
    "pool_b_ice_make_floor": ground(4, slow_ticks=20, slow_amp=2),
    "pool_b_ice_make_heavy_knights": attack("dash", 8, 15, 4, 1, rush_speed=.75, pierce=True, knockback=.85),
    "ice_make_lance": shot(24, 2.65, 11, width=.27, slow_ticks=40, windup=6),
    "ice_make_snow_dragon": attack("lane", 18, 10, 4, 1.6, width=1.6, pierce=True, slow_ticks=20, windup=10),
    "requip_sword_storm": attack("rain", 14, 19, 6, 4, waves=5, wave_interval_ticks=4),
    "requip_twin_blades": attack("lane", 6, 10, 3, 1, width=1, follow_up_delay=11, follow_up_damage=6),
    "pool_b_requip_buckler_check": thrust(3, 10, knockback=.7, break_guard=True),
    "pool_b_requip_greatsword_descent": attack("delayed_burst", 8, 18, 5, 3, delay_ticks=10, windup=10),
    "pool_b_requip_halberd_hook": thrust(7, 12, width=.9),
    "pool_b_requip_sabre_feint": attack("dash", 6, 10, stop_offset=.7),
    "the_prayers_fountain": burst(6, vertical_push=.25, knockback=.7),
    "wind_edge": fan(11, 32, vertical_push=.2, knockback=.6),
    "pool_b_card_magic_crown_draw": shot(20, 2.5, 12, homing=True),
    "pool_b_card_magic_cutting_shuffle": attack("lane", 16, 14, 4, .6, width=.6, pierce=True),
    "pool_b_card_magic_falling_court": attack("rain", 16, 16, 4, 3, waves=3, wave_interval_ticks=8),
    "pool_b_card_magic_fourfold_deal": shot(18, 1.7, 5, count=4, spread_rad=.31),
    "pool_b_card_magic_glass_suit": aura(45, plates=1, shock_melee=3),
    "explosion_shot": shot(19, 1.9, 14, projectile_blast_radius=3.2),
    "piercing_shot": attack("lane", 28, 13, 5, .45, width=.45, pierce=True),
    "pool_b_concussive_round": shot(16, 2.2, 11, knockback=1.1, push_on_impact=True),
    "pool_b_flare_round": shot(25, 1.6, 9, burn_ticks=32),
    "pool_b_scatter_chamber": fan(8, 40, knockback=.45),
    "urano_metria": attack("rain", 14, 23, 7, 4, waves=6, wave_interval_ticks=4, windup=19),
    "pool_b_lion_maiden": attack("dash", 12, 15, 4, 1, pierce=True, rush_speed=1.55),
    "pool_b_celestial_magic_guiding_thread": shot(20, 1.8, 10, homing=True, max_homing_ticks=14),
    "pool_b_celestial_magic_lantern_constellation": ground(3, effects="glowing:60:0"),
}

SPECIAL = {
    "pool_p8_celestial_magic_dawn_gate": "dawn",
    "pool_p8_celestial_magic_evening_wish": "wish",
    "pool_p8_celestial_magic_eclipse_glass": "eclipse_glass",
    "pool_p8_celestial_magic_tidal_star": "tidal_star",
    "pool_p8_gottfried": "unison",
    "pool_p8_ice_make_mouse": "mice",
    "pool_p8_ice_make_knuckle": "counter",
    "pool_p8_ice_make_cannon": "steady",
    "pool_p8_ice_make_saucer": "returning",
    "pool_p8_requip_swordbreaker": "parry",
    "pool_p8_requip_chain_flail": "outer_edge",
    "pool_p8_requip_twin_scabbards": "catch_shot",
    "pool_p8_requip_dagger_recall": "recall",
    "pool_p8_card_magic_diamond_cut": "split_shot",
    "pool_p8_card_magic_jokers_switch": "switch",
    "pool_p8_celestial_magic_binary_orbit": "orbit",
    "pool_p8_celestial_magic_star_chart": "chart",
    "pool_p8_card_magic_three_of_clubs": "converge",
    "pool_p8_card_magic_bottom_deal": "bottom",
    "pool_p8_card_magic_double_down": "double_down",
    "pool_p8_card_magic_wild_suit": "wild",
    "pool_p8_card_magic_straight_flush": "flush",
    "pool_p8_card_magic_pair_of_hearts": "hearts",
    "pool_p8_interceptor_round": "intercept",
    "pool_p8_splinter_round": "splinters",
    "pool_p8_grapnel_round": "grapnel",
    "pool_p8_skipping_bullet": "airborne",
    "pool_p8_covering_fire": "cover",
    "pool_b_celestial_magic_astral_lifeline": "well",
    "pool_b_crash_shard_screen": "catch_spell",
    "pool_b_heavenly_body_star_needle": "occult",
    "pool_b_memory_make_remembered_parry": "lesson",
    "pool_b_nightwing_shear": "toll",
    "pool_b_crossfire_round": "keg",
    "pool_b_giant_heel_tap": "shelter",

    "pool_p8_requip_rapier_salute": "tip", "pool_p8_requip_jousting_lance": "stride",
    "pool_p8_requip_executioners_sword": "finish", "pool_p8_card_magic_ace_of_spades": "tip",
    "pool_p8_ice_make_snow_tiger": "chase", "pool_p8_recoil_vault": "jump",
    "pool_p8_deadeyes_patience": "steady", "pool_p8_six_at_sundown": "sundown",
    "pool_p8_celestial_magic_last_light": "last_light", "pool_p8_ice_make_clone": "decoy",
    "pool_b_animal_soul_feather_screen": "cleanse", "pool_b_cinder_crest": "flashover",
    "pool_b_high_speed_switchback": "chase", "pool_b_stone_rib": "slam",
    "pool_b_water_mantle": "douse", "pool_b_crosswind_sweep": "relay",
    "pool_b_requip_crossguard": "turn", "pool_b_spiral_kata": "pull",
}


def fit(key, move, school):
    """Constrain the normal tune pass by FairFights. Runtime still applies its post-mastery floor."""
    bands = BALANCE["bands"]
    tune(key, move, school, bands)
    b = move["behavior"]
    rules = BALANCE["fair_fights"]
    holds = [b.get(field, 0) for field in ("pin_ticks", "stun_ticks", "slow_ticks")]
    holds.extend(int(e.split(":")[1]) for e in b.get("effects", "").split(",")
                 if e.startswith(("slowness:", "levitation:")))
    area = move["role"] == "aoe"
    floor = rules["area_floor_ticks" if area else "single_target_floor_ticks"]
    if b.get("pin_ticks") or b.get("stun_ticks"):
        floor = rules["hold_floor_ticks"]
    if b.get("ladder_prestige"):
        floor = rules["finisher_floor_ticks"]
    if b["type"] == NS + "lane" or b.get("homing"):
        floor = max(floor, rules["hard_to_dodge_" + ("area" if area else "single") + "_floor_ticks"])
    floor = max(floor, 3 * max(holds))
    tier = "lost_pool" if school.get("lost_magic") else "pool"
    mid = bands[tier + "." + move_kind(move)]["mid"]
    # Scale cost first. A long hold can require a larger damage budget at minimum cost.
    original = move["damage"]
    for extra in range(32):
        move.update(damage=original + extra)
        if extra and not original:
            break
        for cd in range(floor, max(121, floor + 1)):
            move.update(cost=1, cooldown_ticks=cd)
            cost = max(4, min(24, round(score_move(move, school, {}) / mid)))
            move["cost"] = cost
            if abs(score_move(move, school, {}) / mid - 1) <= .145:
                return
    raise ValueError(key)


def configure(key, move, school, spec):
    kind, shape, role, reach, radius, targets, damage, options = spec
    params = options.copy()
    if "kind_override" in params:
        params["kind"] = params.pop("kind_override")
    move.update(slot=1 if role == "single_target" else 2, cost=9, damage=damage, cooldown_ticks=30,
                cast=dict(type="instant", windup_ticks=params.pop("windup", 5)))
    replace(move, kind, shape, role, reach, radius, targets, params)
    # replace() retains source keys from a set. Stabilize output across Python hash seeds.
    move["behavior"] = dict(sorted(move["behavior"].items()))
    move["range"] = min(reach, max_reach(move))
    move["fx"]["preset"] = NS + key
    # Both former starters still belong to StarterBalanceSheet and use runtime floors.
    if key in {"ice_make_lance", "ice_make_snow_dragon"}:
        move.update(cost=9 if key == "ice_make_lance" else 10, cooldown_ticks=20)
    else:
        fit(key, move, school)


def cadence(key, move, school, moves):
    """Use distinct cast tempos for commitment, setup and pursuit. Never alter form or focus metadata."""
    technique = TRAITS[key]
    if technique in {"finish", "crush", "breach", "slam", "fracture", "surge", "rally", "sanctuary"}:
        desired = 13
    elif technique in {"pierce", "mark", "slip", "hunt", "prime", "rush", "chase", "feint"}:
        desired = 6
    elif technique in {"turn", "reel", "glide", "pull", "brace", "jump", "vault", "recoil"}:
        desired = 7
    elif technique in {"repel", "guard", "fortify", "lift", "launch", "ground", "vortex", "split"}:
        desired = 11
    else:
        desired = 9
    tier = "lost_pool" if school.get("lost_magic") else "pool"
    for e in school.get("arsenal", []):
        if NS + key in e.get("moves", []) + e.get("full_moves", []):
            tier = "item_" + e["rarity"].lower()
            break
    target = BALANCE["bands"][tier + "." + move_kind(move)]["mid"]
    # Use the server's existing post-mastery floor for legacy moves. Keep the original hit budget.
    choices = []
    for cost in range(4, 25):
        move.update(cost=cost, cooldown_ticks=20)
        cd = max(10, round(20 * score_move(move, school, moves) / target))
        move["cooldown_ticks"] = cd
        error = abs(score_move(move, school, moves) / target - 1)
        if error < .145:
            choices.append((abs(desired - cost), error, cost, cd))
    if not choices:
        raise ValueError(key)
    _, _, move["cost"], move["cooldown_ticks"] = min(choices)


def main():
    moves = {p.stem: read(p) for p in (MAGIC / "moves").glob("*.json")}
    schools = {p.stem: read(p) for p in (MAGIC / "schools").glob("*.json")}
    changed = set()
    for name, spells in ADDITIONS.items():
        school = schools[name]
        element, tint = PALETTES[name]
        starter = moves[school["starter_moves"][0].removeprefix(NS)]
        school["pool_moves"] = [mid for mid in school["pool_moves"] if not mid.startswith(NS + "pool_p8_")]
        for index, (title, canon, spec) in enumerate(spells):
            key = "pool_p8_" + slug(title)
            group = CHESTS[index // 4]
            move = dict(title=title, school=NS + name, element=element, damage_type="magic",
                        behavior=dict(scroll_chest=group), fx=dict(seal=name, tint=tint), source=dict(canon=canon))
            for field in ("requires_item", "inventory_focus"):
                if field in starter:
                    move[field] = starter[field]
            configure(key, move, school, spec)
            moves[key] = move
            changed.add(key)
            if NS + key not in school["pool_moves"]:
                school["pool_moves"].append(NS + key)
        write(MAGIC / "schools" / (name + ".json"), school)

    for key, (title, spec) in RENAMES.items():
        move = moves[key]
        assert not move["source"]["canon"]
        move["title"] = title
        configure(key, move, schools[move["school"].removeprefix(NS)], spec)
        changed.add(key)

    for key, technique in TRAITS.items():
        move = moves[key]
        name = move["school"].removeprefix(NS)
        assert "slayer" not in name and NS + key in schools[name]["pool_moves"]
        if key in DELIVERY:
            configure(key, move, schools[name], DELIVERY[key])
        else:
            cadence(key, move, schools[name], moves)
        move["behavior"]["technique"] = technique
        move["fx"]["preset"] = NS + key
    for key, technique in SPECIAL.items():
        moves[key]["behavior"]["technique"] = technique
    assert SPECIAL.keys() <= changed
    chests = defaultdict(list)
    for key, move in moves.items():
        if group := move["behavior"].get("scroll_chest"):
            chests[group].append(NS + key)
    save_chests(chests)
    lang = {}
    for key in sorted(changed | TRAITS.keys()):
        write(MAGIC / "moves" / (key + ".json"), moves[key])
        if key in changed:
            lang["move.arcaneguilds." + key] = moves[key]["title"]
    update_translations(lang)
    write_presets(sorted(changed | TRAITS.keys()), moves)
    print(f"Authored {len(changed)} spells and reworked {len(TRAITS)} additional pool entries")


def write_presets(keys, moves):
    """Part8Presets.java: the look data the client needs without the move catalog (FxPresets loads before data sync)."""
    rows = []
    for key in keys:
        move = moves[key]
        behavior = move.get("behavior", {})
        count = int(behavior.get("count", move.get("max_targets", 1)))
        rows.append(f'            Map.entry("{NS}{key}", new Look("{move["school"].removeprefix(NS)}", '
                    f'"{move["shape"]}", "{behavior.get("technique", "")}", {count}))')
    (JAVA / "Part8Presets.java").write_text("""package com.arcaneguilds.magic.kit;

import java.util.Map;
import java.util.Set;

/** Generated by tools/data/pools_p8.py. Only these ids have Part 8 renderers. */
public final class Part8Presets {
    private Part8Presets() {}

    /** What a Part 8 look needs from its move, so the client never reads the catalog while building presets. */
    public record Look(String school, String shape, String technique, int count) {}

    @SuppressWarnings("unchecked")
    public static final Map<String, Look> LOOKS = Map.ofEntries(new Map.Entry[] {
""" + ",\n".join(rows) + """});

    public static final Set<String> IDS = LOOKS.keySet();
}
""")


if __name__ == "__main__":
    main()
