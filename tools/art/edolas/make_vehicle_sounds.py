#!/usr/bin/env python3
"""Writes the vehicles' sounds: every one is computed here from sines and noise, so they are all our own.

Each vehicle has one engine, described in VOICES: how it beats, what it hums, and what the air, water or sand around it
does. From that engine come five sounds: start (it cranks and catches), idle and drive (seamless loops the client fades
between and speeds up), stop (it winds down) and dry (it coughs, misses and dies with a falling lacrima chime).

Run from anywhere: python3 tools/art/edolas/make_vehicle_sounds.py   (needs numpy and ffmpeg)
"""
import json, os, re, subprocess
from concurrent.futures import ThreadPoolExecutor
import numpy as np

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..")
ASSETS = os.path.join(ROOT, "common/src/main/resources/assets/arcaneguilds")
RATE = 32000
LOOP = 2.0      # seconds; every frequency in a loop is a whole number of cycles per loop, so its ends meet

# beat: firings a second at idle and when driving; fire: which beats of a cycle sound, and how loud (uneven engines)
# body: (Hz, seconds of ring, loudness) of each knock; grit: how hard it is overdriven
# hum: (Hz, loudness) tones; shimmer: lacrima glitter; air: (low Hz, high Hz, loudness idle, driving, flutter Hz)
VOICES = {
    "lacrima_cart": dict(name="Lacrima Cart", beat=(8, 15), fire=(1, .6), body=((118, .05, 1), (236, .03, .4)), grit=1.2,
                         hum=((196, .05), (392, .03)), shimmer=.05, air=(300, 2200, .01, .05, 0)),
    "magic_mobile": dict(name="Magic Mobile", beat=(11, 20), fire=(1, .8, .9, .7), body=((82, .06, 1), (164, .04, .5)), grit=1.5,
                         hum=((110, .07), (165, .04)), shimmer=.03, air=(200, 1600, .01, .06, 0)),
    "magic_four_wheel": dict(name="Magic Four-Wheel", beat=(20, 46), fire=(1, .85, .95, .8), body=((92, .035, 1), (184, .03, .6), (368, .02, .3)), grit=3.2,
                             hum=((92, .1), (184, .05)), shimmer=.02, air=(500, 4200, .03, .14, 15)),
    "magic_bike": dict(name="Magic Bike", beat=(18, 36), fire=(1, .9, 0, 0), body=((98, .04, 1), (196, .03, .6)), grit=2.4,
                       hum=((147, .05),), shimmer=.03, air=(400, 3000, .01, .07, 0)),
    "river_skiff": dict(name="River Skiff", beat=(12, 24), fire=(1, .7), body=((130, .04, .6), (260, .03, .3)), grit=1.2,
                        hum=((220, .07), (330, .05)), shimmer=.05, air=(250, 1800, .07, .22, 3)),
    "river_boat": dict(name="River Boat", beat=(5, 10), fire=(1, .75), body=((66, .09, 1), (132, .06, .5)), grit=1.4,
                       hum=((110, .05),), shimmer=.02, air=(180, 1200, .08, .2, 2)),
    "sky_skiff": dict(name="Sky Skiff", beat=(14, 26), fire=(1, .9), body=((74, .05, .45),), grit=1,
                      hum=((196, .09), (294, .06), (392, .03)), shimmer=.07, air=(250, 1500, .08, .2, 14)),
    "royal_airship": dict(name="Royal Transport Airship", beat=(7, 12), fire=(1, .9, .95), body=((49, .12, 1), (98, .07, .5)), grit=1.3,
                          hum=((65, .16), (98, .1), (131, .08), (196, .07), (262, .04)), shimmer=.04, air=(120, 900, .12, .25, 7)),
    "party_airship": dict(name="Party Airship", beat=(6, 11), fire=(1, .8), body=((70, .1, .7), (140, .06, .3)), grit=1,
                          hum=((131, .08), (165, .06), (196, .05)), shimmer=.06, air=(160, 1100, .1, .24, 3)),
    "submarine": dict(name="Submarine", beat=(4, 8), fire=(1, 1), body=((58, .14, .7), (116, .08, .3)), grit=1,
                      hum=((62, .18), (124, .12), (186, .07), (248, .05)), shimmer=.02, air=(90, 520, .12, .28, 2), ping=.1),
    "dune_glider": dict(name="Dune Glider", beat=(24, 40), fire=(1, .9), body=((150, .025, .35),), grit=1,
                        hum=((262, .07), (393, .05), (524, .025)), shimmer=.05, air=(900, 6000, .05, .24, 5)),
}
SAYS = {"start": "{} starts", "idle": "{} idles", "drive": "{} drives", "stop": "{} winds down", "dry": "{} runs dry"}


def noise(n, low, high, seed):
    """Noise between two frequencies whose end runs into its start."""
    spec = np.fft.rfft(np.random.default_rng(seed).standard_normal(n))
    f = np.fft.rfftfreq(n, 1 / RATE)
    spec *= 1 / (1 + (low / np.maximum(f, 1)) ** 4) / (1 + (f / high) ** 4)
    out = np.fft.irfft(spec, n)
    return out / np.abs(out).max()


def snap(hz):
    """The nearest frequency that fits a loop a whole number of times."""
    return round(hz * LOOP) / LOOP


def engine(v, pace, loud, drive, seed, miss=None):
    """The running engine. pace: its speed each moment (1 is steady); loud: its loudness; drive: 0 idling, 1 driving."""
    n = len(pace)
    turn = np.cumsum(pace) / RATE                       # seconds of steady running so far
    turn -= turn[0]
    out = np.zeros(n)
    rng = np.random.default_rng(seed)
    beat = v["beat"][0] + (v["beat"][1] - v["beat"][0]) * drive
    fire = v["fire"]
    beat = round(beat * LOOP / len(fire)) * len(fire) / LOOP
    grain = noise(RATE, 150, 1800, seed + 1)
    for k in range(int(np.ceil(turn[-1] * beat - 1e-6))):
        power = fire[k % len(fire)] * rng.uniform(.9, 1.06)
        at = np.searchsorted(turn, k / beat)
        if at >= n or not power or (miss is not None and rng.random() < miss[at]):
            continue
        ring = np.arange(int(RATE * .4))
        t = ring / RATE
        knock = sum(a * np.sin(2 * np.pi * hz * t * (1 + .35 * np.exp(-t * 60))) * np.exp(-t / tail) for hz, tail, a in v["body"])
        knock = knock + .35 * grain[(ring + k * 977) % RATE] * np.exp(-t / .014)
        knock *= np.minimum(1, t / .0015) * np.clip((.4 - t) / .05, 0, 1)
        np.add.at(out, (at + ring) % n if miss is None else np.minimum(at + ring, n - 1), power * knock)
    if miss is not None:
        out[-1] = 0
    out = np.tanh(out * v["grit"]) / np.tanh(v["grit"])
    for i, (hz, a) in enumerate(v["hum"]):
        hz = snap(hz * (1 + .5 * drive))
        wave = sum(np.sin(2 * np.pi * hz * h * turn) / h ** 1.6 for h in (1, 2, 3, 4))
        out += a * wave * (1 + .25 * np.sin(2 * np.pi * (1 + i) / LOOP * turn + i))
    for i, hz in enumerate((1568, 2093, 2637, 3136)):   # lacrima: four high bells that come and go in turn
        glow = np.maximum(0, np.sin(2 * np.pi * ((2 + i % 3) / LOOP * turn + i * .27))) ** 6
        out += v["shimmer"] * glow * np.sin(2 * np.pi * snap(hz) * turn)
    low, high, still, rush, flutter = v["air"]
    wind = noise(n, low, high * (1 + .4 * drive), seed + 2)
    if flutter:
        wind = wind * (.65 + .35 * np.sin(2 * np.pi * snap(flutter * (1 + .6 * drive)) * turn))
    out += (still + (rush - still) * drive) * 2 * wind * np.minimum(1.3, pace)
    if v.get("ping") and not drive:                     # the submarine listens
        t = np.arange(n) / RATE
        out += v["ping"] * np.sin(2 * np.pi * 988 * t) * np.exp(-t / .22) * np.minimum(1, t / .004) * np.clip((t[-1] - t) / .1, 0, 1)
    return out * loud


def curve(seconds, *points):
    t = np.arange(int(seconds * RATE)) / RATE
    return np.interp(t, [p[0] for p in points], [p[1] for p in points])


def chime(seconds, at, notes, loud):
    """Lacrima bells: one short note after another."""
    t = np.arange(int(seconds * RATE)) / RATE
    out = np.zeros(len(t))
    for i, hz in enumerate(notes):
        s = np.maximum(0, t - at - i * .11)
        out += loud * (s > 0) * np.exp(-s / .16) * np.minimum(1, s / .003) * (np.sin(2 * np.pi * hz * s) + .3 * np.sin(2 * np.pi * hz * 2.76 * s))
    return out


def sounds(key, v, seed):
    flat = np.ones(int(LOOP * RATE))
    yield "idle", engine(v, flat, flat, 0, seed), .42
    yield "drive", engine(v, flat, flat, 1, seed + 10), .55
    # Two turns of the crank, then it catches, races and settles into its idle.
    pace = curve(1.9, (0, .35), (.18, .5), (.3, .25), (.48, .55), (.6, .35), (.8, 1.1), (1.05, 2), (1.5, 1.15), (1.9, 1))
    loud = curve(1.9, (0, 0), (.02, .5), (.2, .45), (.28, .05), (.32, .5), (.5, .45), (.58, .15), (.75, 1), (1.1, 1), (1.5, .6), (1.9, 0))
    yield "start", engine(v, pace, loud, .25, seed + 20, miss=0 * pace) + chime(1.9, .62, (784, 1175, 1568), .1), .62
    pace = curve(1.3, (0, 1), (.3, .8), (1.3, .15))
    yield "stop", engine(v, pace, curve(1.3, (0, 0), (.03, .8), (.5, .6), (1.3, 0)), .1, seed + 30, miss=0 * pace), .5
    # Starved: it surges, misses more and more beats, coughs twice and gives up.
    pace = curve(2.4, (0, 1.2), (.3, .7), (.5, 1.1), (.8, .5), (1, .9), (1.3, .35), (1.45, .6), (1.8, .2), (2.4, .1))
    loud = curve(2.4, (0, 0), (.03, 1), (.3, .6), (.5, 1), (.8, .4), (1, .9), (1.25, .2), (1.42, .8), (1.7, .25), (1.95, 0), (2.4, 0))
    yield "dry", engine(v, pace, loud, .3, seed + 40, miss=curve(2.4, (0, .1), (1.2, .5), (1.8, .6), (2.4, 1))) + chime(2.4, 1.55, (1175, 880, 587), .16), .6


EVEN = {"idle": .15, "drive": .24}      # the loops are matched by loudness, so no vehicle drowns the others


def save(path, wave, peak):
    wave = wave - wave.mean()
    wave = np.tanh(wave / np.abs(wave).max() * 1.15) / np.tanh(1.15) * peak
    even = EVEN.get(os.path.basename(path)[:-4])
    if even:
        wave *= min(even / np.sqrt((wave ** 2).mean()), .85 / np.abs(wave).max())
    os.makedirs(os.path.dirname(path), exist_ok=True)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "1", "-i", "-", "-map_metadata", "-1",
                    "-fflags", "+bitexact", "-flags", "+bitexact", "-c:a", "libvorbis", "-q:a", "2", path],
                   input=wave.astype("<f4").tobytes(), check=True)


def write_json(path, prefix, after, change):
    """Puts our entries after the entry {after}, as text, so nothing else in these long shared files changes."""
    with open(path, encoding="utf-8") as f:
        text = f.read()
    block = json.dumps(change, indent=2, ensure_ascii=False)[2:-2] + ",\n"
    entry = r'  "%s[^"]*": (?:"[^\n]*|\{\n(?:   [^\n]*\n)*  \}),?\n'
    text = re.sub(entry % re.escape(prefix), "", text)
    at = re.search(entry % re.escape(after), text).end()
    text = text[:at] + block + text[at:]
    json.loads(text)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)


def main():
    jobs, events, words = [], {}, {}

    def add(key, sub, text):
        words["subtitles.arcaneguilds.vehicle." + sub] = text
        events["vehicle." + key] = {"subtitle": "subtitles.arcaneguilds.vehicle." + sub,
                                    "sounds": [{"name": "arcaneguilds:vehicle/" + key.replace(".", "/")}]}

    for i, (key, v) in enumerate(VOICES.items()):
        for what, wave, peak in sounds(key, v, 1000 + 100 * i):
            jobs.append((os.path.join(ASSETS, "sounds/vehicle", key, what + ".ogg"), wave, peak))
            add(key + "." + what, key + "." + what, SAYS[what].format(v["name"]))
    jobs.append((os.path.join(ASSETS, "sounds/vehicle/low_fuel.ogg"), chime(.7, 0, (1175, 880), .5), .45))
    add("low_fuel", "low_fuel", "Lacrima runs low")
    with ThreadPoolExecutor() as pool:
        list(pool.map(lambda job: save(*job), jobs))
    write_json(os.path.join(ASSETS, "sounds.json"), "vehicle.", "ice_devil.windup_accent", events)
    write_json(os.path.join(ASSETS, "lang/en_us.json"), "subtitles.arcaneguilds.vehicle.", "subtitles.arcaneguilds.pet.hatch", words)
    print("wrote %d vehicle sounds, %d KB" % (len(jobs), sum(os.path.getsize(j[0]) for j in jobs) // 1024))


if __name__ == "__main__":
    main()
