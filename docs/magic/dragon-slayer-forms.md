# Dragon Slayer forms

Evan (Jan 2 2027): players called the forms "lack luster"; he wants them "damn near perfect, no imperfections".

A form turns its mage into the dragon. Everything is packed pixel flames (the Slayer look rule); there is no shell round the body and no flat sheet behind it.

| Form | Elements | How they share the body |
|---|---|---|
| Dragon Force | the mage's own: fire, lightning, iron, sky, poison, white, shadow | one element |
| White Drive | gold and white light | wound round each other |
| Shadow Drive | shadow | one element |
| Fire Dragon King Mode | fire, larger, with wings | one element |
| Lightning Flame Mode | fire and lightning, with wings | wound round each other, one horn and one wing each |
| Iron Shadow Mode | iron and shadow, with wings | iron inside a cloak of shadow |
| White Shadow Mode | white and shadow, with wings | split down the middle |

## What each form has
- **Flames of its own shape** (`DragonFlames`): fire licks, lightning forks, iron slides like scales, the sky curls, poison bubbles, light stands straight, shadow tears. Eight frames that loop, four sizes, so a pixel stays about as large as one on the skin.
- **Aura**: stands behind the mage from wherever they are looked at, so it frames them and never hides the face.
- **Horns** carved for each element, **claws**, burning forearms, and a **tail** that lifts when they run.
- **The start** (1.7 seconds): a pillar of flames, a wave over the ground, and the dragon itself rises behind the mage and roars. A form of two elements raises two dragons.
- **First person**: the hands burn in the form's elements; the view stays clear.

## Where it is
`fx/DragonForms` (the forms), `fx/DragonFlames` (the flames and colours), called from `LedgerEffects` for the world and `SlayerLimbs.formHand` for the hand. God Slayers, Demonization and Star Dress keep their looks.

## Looking at them
`FC_BENCH_DRAGON_FORMS=all FC_BENCH_FORM_VIEWS=held,erupt,own,poses` with the bench client takes every form from each side, starting, in first person, sneaking, swimming and punching. `DragonFormsTest` holds the rules: whole from eight sides, the face free, both elements always there, and the cost (about 3,000 to 6,000 squares held, 14,000 at the start).
