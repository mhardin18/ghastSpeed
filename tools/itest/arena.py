"""Test spots and the scenario registry for GhastSpeed's in-game tests.

Each scenario gets its own spot in the sky at x=-1500, y=200, 48 blocks apart along z (away
from CopperGolemClerk's test platforms at x=-500). Its chunk is force-loaded, so the ghasts
tick with no player nearby. Happy ghasts are summoned with NoAI (they stay put; the plugin
doesn't need their AI) and an endless hidden Luck effect: Paper keeps mobs with an effect
fully active, as it would with a player close by.
"""
import bisect
import os
import re
import time

SERVER = "/opt/minecraft/pluginDev"
CONFIG = SERVER + "/plugins/GhastSpeed/config.yml"
X0, Y, Z0, SPACING = -1500, 200, 0, 48
# A real happy ghast's flying speed with no boost.
BASE_SPEED = 0.05

# Log lines that look like errors but aren't the plugin's fault.
KNOWN_HARMLESS = ()

SCENARIOS = []


class Skip(Exception):
    """Raised by a scenario's setup when something it needs isn't available."""


def scenario(name, suite, timeout, description, alone=False, manual=False, allow_errors=()):
    """Register a scenario.

    alone: changes something server-wide (config, reload), so it runs by itself after the
           parallel ones; run.py puts config.yml back and reloads after it.
    manual: needs a person (a player in game); runs only when named explicitly.
    allow_errors: server log errors this scenario expects.
    The function gets a Cell, sets up, and returns check() -> [(ok, text)].
    """
    def wrap(fn):
        SCENARIOS.append(dict(name=name, suite=suite, timeout=timeout, description=description,
                              alone=alone, manual=manual, allow_errors=allow_errors, build=fn))
        return fn
    return wrap


LUCK = '{id:"minecraft:luck",duration:-1,show_particles:0b,show_icon:0b}'


class Log:
    """Reads the server log from a starting offset onwards (lines are read once and kept)."""

    def __init__(self, path):
        self.path = path
        self._lines, self._offsets, self._read_to = [], [], 0

    def size(self):
        try:
            return os.path.getsize(self.path)
        except OSError:
            return 0

    def _refresh(self):
        size = self.size()
        if size < self._read_to:  # a new log file (server restarted): start over
            self._lines, self._offsets, self._read_to = [], [], 0
        if size == self._read_to:
            return
        try:
            with open(self.path, "rb") as f:
                f.seek(self._read_to)
                data = f.read(size - self._read_to)
        except OSError:
            return
        end = data.rfind(b"\n")
        if end < 0:
            return
        at = self._read_to
        for raw in data[:end].split(b"\n"):
            self._offsets.append(at)
            self._lines.append(raw.decode("utf-8", errors="replace").rstrip("\r"))
            at += len(raw) + 1
        self._read_to += end + 1

    def since(self, offset):
        """Complete lines that start at or after this byte offset (from size())."""
        self._refresh()
        return self._lines[bisect.bisect_left(self._offsets, offset):]


class Cell:
    """One scenario's spot in the sky."""

    def __init__(self, rcon, index, log, name):
        self.r = rcon
        self.log = log
        self.x, self.z = X0, Z0 + index * SPACING
        self.tag = "gs_itest_" + re.sub(r"[^a-z0-9_]", "_", name.lower())
        self.started = time.time()
        self.log_start = log.size()
        self.log_end = None  # set when the scenario finishes: its log lines stop there
        self.ghasts = 0
        self.cleanup = []  # extra commands for clear() (things a scenario did outside its spot)

    def run(self, command):
        out = self.r.cmd(command)
        bad = ("Unknown", "Incorrect", "Expected", "Invalid", "not loaded", "Could not", "Failed", "Only one",
               "No entity was found")
        if any(b in out for b in bad):
            raise RuntimeError(f"command failed: {command}\n  -> {out}")
        return out

    def elapsed(self):
        return time.time() - self.started

    def log_lines(self):
        lines = self.log.since(self.log_start)
        return lines if self.log_end is None else lines[:self.log_end]

    def finish(self):
        """The scenario is over: later log lines (other scenarios') aren't its own."""
        if self.log_end is None:
            self.log_end = len(self.log.since(self.log_start))

    def plugin_lines(self):
        return [l for l in self.log_lines() if "GhastSpeed" in l]

    def forceload(self, on=True):
        self.r.cmd(f"forceload {'add' if on else 'remove'} {self.x} {self.z} {self.x + 16} {self.z + 16}")

    def clear(self):
        for command in self.cleanup:
            self.r.cmd(command)
        self.r.cmd(f"kill @e[tag={self.tag}]")

    # ---- ghasts
    def ghast_spot(self, n):
        """Where ghast number n (0, 1, ...) of this scenario is summoned."""
        return self.x + 4 + n * 6, Y, self.z + 4

    def ghast(self, harness=None):
        """Summon a happy ghast (NoAI, kept active) and return its selector. harness: an item for
        its body slot, e.g. harness(soul_speed=3)."""
        n = self.ghasts
        self.ghasts += 1
        tag = f"{self.tag}_{n}"
        x, _, z = self.ghast_spot(n)
        self.run(f"summon minecraft:happy_ghast {x} {Y} {z} "
                 f"{{NoAI:1b,PersistenceRequired:1b,Tags:[\"{self.tag}\",\"{tag}\"],active_effects:[{LUCK}]}}")
        sel = f"@e[type=minecraft:happy_ghast,tag={tag},limit=1]"
        if harness:
            self.equip(sel, harness)
        return sel

    def equip(self, sel, item):
        self.run(f"item replace entity {sel} armor.body with {item}")

    def unequip(self, sel):
        self.run(f"item replace entity {sel} armor.body with minecraft:air")

    def speed(self, sel):
        """The ghast's flying speed now (with every modifier)."""
        return _number(self.run(f"attribute {sel} minecraft:flying_speed get"))

    def armor(self, sel):
        """The ghast's armor now (with every modifier)."""
        return _number(self.run(f"attribute {sel} minecraft:armor get"))

    def base(self, sel):
        return _number(self.run(f"attribute {sel} minecraft:flying_speed base get"))


def harness(color="white", remembered=None, armor=None, durability=None, worn=0, **enchantments):
    """A harness item for commands: harness(soul_speed=3), harness(remembered="minecraft:soul_speed", soul_speed=2).
    remembered: the enchantment(s) the plugin's anvil would have recorded on it.
    armor: armor points, as the plugin's anvil adds them with horse armor.
    durability, worn: how much wear the plating takes, and how much it has."""
    parts = []
    if enchantments:
        parts.append("minecraft:enchantments={" + ",".join(f'"minecraft:{k}":{v}' for k, v in enchantments.items()) + "}")
    if remembered:
        parts.append('minecraft:custom_data={PublicBukkitValues:{"ghastspeed:enchantments":"' + remembered + '"}}')
    if armor:
        parts.append('minecraft:attribute_modifiers=[{id:"ghastspeed:harness_armor",type:"minecraft:armor",'
                     f'slot:"body",amount:{armor},operation:"add_value"}}]')
    if durability:
        parts += [f"minecraft:max_damage={durability}", f"minecraft:damage={worn}"]
    return f"minecraft:{color}_harness" + ("[" + ",".join(parts) + "]" if parts else "")


def _number(out):
    m = re.findall(r"-?\d+(?:\.\d+)?(?:E-?\d+)?", out)
    if not m:
        raise RuntimeError(f"no number in: {out}")
    return float(m[-1])


def speed_is(cell, sel, percent, what):
    """Check: the ghast flies at BASE_SPEED plus this boost."""
    want = BASE_SPEED * (1 + percent / 100)
    got = cell.speed(sel)
    return abs(got - want) < 1e-6, f"{what}: flying speed {got:.5f} (want {want:.5f}, +{percent:g}%)"


class Steps:
    """A scenario that acts in stages: each stage waits for its check to pass, then runs the next action."""

    def __init__(self, cell):
        self.cell = cell
        self.stages = []
        self.at = 0

    def then(self, action, check):
        self.stages.append((action, check))
        return self

    def __call__(self):
        while True:
            action, check = self.stages[self.at]
            if action is not None:
                action()
                self.stages[self.at] = (None, check)
            outcome = check()
            if not all(ok for ok, _ in outcome) or self.at == len(self.stages) - 1:
                return [(ok, f"step {self.at + 1}/{len(self.stages)}: {text}") for ok, text in outcome]
            self.at += 1
