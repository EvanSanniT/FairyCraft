# HANDOFF: step 3.9c souls (branch magic/step-3.9c-souls)

Base: magic/step-3.9b-celestial-keys (itself on 3.9a, PR 116). Merge main again once those merge.

Done:
- tools/data/items39c.py (run after items39a.py and items39b.py on clean resources) writes 180 moves:
  24 partial forms (<slug>_partial), 36 partial spells, 24 full forms (<slug>_full, Prestige I, V key) and
  96 full-form spells (<slug>_full_*), plus 24 arsenal entries soul_<slug> in demon/beast/animal_soul.json.
  Taught moves are appended to each school's pool_moves (KitRules requires it).
- Full forms reuse one look per magic (satan_soul_full, beast_soul, harpy for flyers). Own looks per soul = follow-up.
- Names approved by Evan (card, Dec 14 15:25 UTC): /mnt/project-files/magic/step-3.9c/names-for-evan.md.
- Tests: KitRulesTest counts souls apart; Step215/StarterBalance/MagicPersistence +180; WallSizes +6 shields.

Open: CI green, PR (remove this file before merge), bench review of soul spells.
