# Earned gear and magic matchups

The simulation uses identical progression for both sides. It tests all 703 school pairs at levels 1, 50 and 100 for Prestige 0, I and III. Each cell averages those three levels. Results measure bot duels, not support value in a group. A duel average is a design target, not an official number from the series.

The pre-prestige PvP adjustments raise Crash from 47.2% to 52.1% across the three levels. Script Magic and Sky Dragon Slayer retain their counters with a smaller general advantage. Healing, movement, Slayer absorption, demon damage, monster damage, spell power bands and prestige tuning stay unchanged. See [show matchups](show-matchups.md) for the fight references.

| School | Lost | Prestige 0 | Prestige I | Prestige III |
|---|---|---:|---:|---:|
| Animal Soul | No | 49.4% | 44.8% | 50.8% |
| Arc Of Embodiment | Yes | 49.5% | 47.0% | 50.7% |
| Arc Of Time | Yes | 50.5% | 43.0% | 51.7% |
| Beast | No | 47.4% | 46.9% | 44.6% |
| Card Magic | No | 49.1% | 46.7% | 51.7% |
| Celestial Spirit | No | 45.9% | 53.1% | 47.7% |
| Crash | Yes | 52.1% | 49.6% | 48.6% |
| Demon | No | 49.7% | 47.0% | 45.6% |
| Earth | No | 46.6% | 52.2% | 44.8% |
| Edolas Staves | No | 47.9% | 47.6% | 50.1% |
| Fire | No | 45.8% | 51.6% | 48.2% |
| Fire Dragon Slayer | Yes | 55.4% | 49.7% | 50.8% |
| Fire God Slayer | Yes | 54.4% | 51.0% | 50.2% |
| Gravity Sword | No | 47.0% | 59.7% | 51.6% |
| Guns Magic | No | 46.5% | 54.8% | 48.5% |
| Heavenly Body | No | 49.7% | 44.4% | 44.7% |
| High Speed | No | 46.5% | 50.6% | 52.9% |
| Ice Devil Slayer | Yes | 55.4% | 48.6% | 51.0% |
| Ice Make | No | 47.9% | 47.4% | 47.7% |
| Iron Dragon Slayer | Yes | 53.4% | 59.1% | 53.0% |
| Lightning | No | 46.3% | 55.7% | 49.9% |
| Lightning Dragon Slayer | Yes | 54.7% | 51.3% | 49.8% |
| Lightning God Slayer | Yes | 51.3% | 58.8% | 52.3% |
| Memory Make | Yes | 50.1% | 45.1% | 51.0% |
| Poison Dragon Slayer | Yes | 56.9% | 50.9% | 52.2% |
| Script Magic | No | 50.6% | 35.2% | 43.4% |
| Seith Magic | No | 46.1% | 50.8% | 47.1% |
| Sensory Link | No | 47.9% | 44.6% | 50.9% |
| Shadow Dragon Slayer | Yes | 56.1% | 57.5% | 55.8% |
| Sky Dragon Slayer | Yes | 55.4% | 47.9% | 57.3% |
| Sky God Slayer | Yes | 57.1% | 49.7% | 56.0% |
| Solid Script | No | 48.2% | 48.8% | 51.8% |
| Sword Magic | No | 48.6% | 56.0% | 50.0% |
| Teleport | No | 46.5% | 52.3% | 48.5% |
| Titan | No | 46.4% | 51.6% | 49.5% |
| Water | No | 46.7% | 47.1% | 50.3% |
| White Dragon Slayer | Yes | 53.9% | 50.5% | 49.6% |
| Wind | No | 47.5% | 51.4% | 49.7% |

Reproduce with `SparringSim.run(MagicKits.bundled(), Fighter.Setup.at(level).withPrestige(prestige))` and average each school’s `avgWinRate`. Run `ShowMatchupsTest` separately to check the favored direction for all 28 configured fights at levels 50 and 100. The scores model likely outcomes, and the lower-rated side can still win.
