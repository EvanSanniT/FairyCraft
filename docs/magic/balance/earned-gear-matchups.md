# Earned gear and magic matchups

The simulation uses identical progression for both sides. It tests all 703 school pairs at levels 1, 50 and 100 for Prestige 0, I and III. Each cell averages those three levels. Results measure bot duels, not support value in a group. A duel average is a design target, not an official number from the series.

The pre-prestige PvP adjustments raise Crash from 47.2% to 52.4% across the three levels. Sky Dragon Slayer keeps its counters with a smaller general advantage. Script Magic keeps its earlier numbers, because lowering them pushed it under the 40% floor at Prestige I (`SparringFighterTest`). Healing, movement, Slayer absorption, demon damage, monster damage, spell power bands and prestige tuning stay unchanged. See [show matchups](show-matchups.md) for the fight references.

| School | Lost | Prestige 0 | Prestige I | Prestige III |
|---|---|---:|---:|---:|
| Animal Soul | No | 49.6% | 44.5% | 50.8% |
| Arc Of Embodiment | Yes | 49.1% | 46.9% | 50.7% |
| Arc Of Time | Yes | 50.7% | 43.9% | 51.7% |
| Beast | No | 47.0% | 46.9% | 44.6% |
| Card Magic | No | 49.3% | 46.3% | 51.7% |
| Celestial Spirit | No | 46.0% | 52.7% | 47.7% |
| Crash | Yes | 52.4% | 49.2% | 48.6% |
| Demon | No | 49.8% | 46.6% | 45.6% |
| Earth | No | 46.6% | 52.7% | 44.8% |
| Edolas Staves | No | 48.7% | 47.5% | 50.1% |
| Fire | No | 46.1% | 51.7% | 48.2% |
| Fire Dragon Slayer | Yes | 54.8% | 49.7% | 50.8% |
| Fire God Slayer | Yes | 54.3% | 51.2% | 50.2% |
| Gravity Sword | No | 47.6% | 59.5% | 51.6% |
| Guns Magic | No | 46.5% | 53.9% | 48.5% |
| Heavenly Body | No | 49.3% | 44.4% | 44.7% |
| High Speed | No | 46.4% | 51.3% | 52.9% |
| Ice Devil Slayer | Yes | 55.5% | 49.0% | 51.0% |
| Ice Make | No | 48.0% | 47.3% | 47.7% |
| Iron Dragon Slayer | Yes | 52.7% | 58.9% | 53.0% |
| Lightning | No | 46.9% | 55.8% | 49.9% |
| Lightning Dragon Slayer | Yes | 53.9% | 50.8% | 49.8% |
| Lightning God Slayer | Yes | 51.1% | 58.5% | 52.3% |
| Memory Make | Yes | 49.2% | 44.4% | 51.0% |
| Poison Dragon Slayer | Yes | 57.1% | 51.0% | 52.2% |
| Script Magic | No | 52.5% | 36.7% | 43.4% |
| Seith Magic | No | 46.2% | 51.0% | 47.1% |
| Sensory Link | No | 47.9% | 44.7% | 50.9% |
| Shadow Dragon Slayer | Yes | 55.6% | 57.7% | 55.8% |
| Sky Dragon Slayer | Yes | 55.2% | 48.1% | 57.3% |
| Sky God Slayer | Yes | 57.1% | 48.8% | 56.0% |
| Solid Script | No | 48.4% | 48.4% | 51.8% |
| Sword Magic | No | 48.0% | 57.0% | 50.0% |
| Teleport | No | 46.0% | 52.3% | 48.5% |
| Titan | No | 46.2% | 50.7% | 49.5% |
| Water | No | 47.4% | 47.2% | 50.3% |
| White Dragon Slayer | Yes | 53.7% | 51.2% | 49.6% |
| Wind | No | 47.3% | 51.7% | 49.7% |

Reproduce with `SparringSim.run(MagicKits.bundled(), Fighter.Setup.at(level).withPrestige(prestige))` and average each school’s `avgWinRate`. Run `ShowMatchupsTest` separately to check the favored direction for all 28 configured fights at levels 50 and 100. The scores model likely outcomes, and the lower-rated side can still win.
