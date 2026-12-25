# Take Over magic: becoming the creature

Evan, Dec 24 2026: do for every magic what was done for Requip and Celestial, so that it works and looks like the show.
This page is the plan and the reference for the three Take Over magics.

## In the show

| Magic | Mage | What a Take Over is |
|---|---|---|
| Beast Soul | Elfman | The whole man turns into a monster: The Beast, Weretiger (the fast one), Lizardman (scales nobody can hurt). One arm at a time first: Iron Bull, Black Bull, Bear. |
| Satan Soul | Mirajane | A demon with her own face: hair on end, wings, tail, clawed arms. Halphas and Sitri are stronger ones, Alegria the strangest. |
| Animal Soul | Lisanna | Light and quick. Her face looks out of the animal: ears, paws, tail, wings. |

## What was wrong

A transformation used to lay a claw, horns and wings over the player's normal body and clothes. Nobody ever became
the creature, and all 48 souls fought the same way: the same guard, the same punch, nothing else.

## What it does now

* **A full transformation replaces your body.** 57 creatures, each with its own model and skin. Your skin, armour and
  outfit are hidden until you let go. It shows in the inventory, to other players, and on the Tartaros mirror demon.
* **Beast Soul** is all monster, bigger than a person. **Satan Soul**'s four demons and every **Animal Soul** keep your
  own face.
* **A partial transformation** changes your casting arm (first person too) and brings the creature's ears or horns.
* **A spell cast in your normal body** shows its creature for a moment: Black Bull grows the black bull's arm, Rabbit
  Kick makes you the rabbit, Bird Dive opens the wings.
* **Four-legged creatures run on all fours** when you sprint. **Fish and Dolphin** swim with a tail instead of legs.
  Tails, wings, the gorgon's snakes and the nine fox tails move on their own; jaws snap when you hit.
* **Every soul fights its own way.** Its body can do something (faster, leaps, stands firm, breathes water, sees in the
  dark, fireproof) and its bare-handed blows leave something behind (burn, chill, poison, wounds, weakness, a push).
  The Forms tab shows the creature and its gifts.

## Rules it keeps

* Damage and guard numbers are unchanged. The gifts are small: at most 22% speed, one strike effect per foe every three
  seconds, and slows follow `SlowBreak`, so nobody can be slowed over and over.
* No new move names.

## Where things are

| What | Where |
|---|---|
| Models and skins | `tools/art/voxel/take_over.py`, written by `tools/art/voxel/build.py` |
| Drawing | `client/TakeOverWorn.java` (which creature, posing, first person, menu pictures) |
| Body gifts and strikes | `TakeOver.java`; which soul has what: `tools/data/make_take_over.py` |
| Hiding the player's body | `FormBodyMixin` on both loaders |
| Pictures | `FC_BENCH_TAKE_OVER=1` with `:neoforge:runBenchClient` |
