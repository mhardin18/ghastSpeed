"""boost: a harness's enchantment speeds up the happy ghast wearing it."""
from arena import BASE_SPEED, Y, Steps, harness, scenario, speed_is


@scenario("boost-levels", "boost", 30, "Soul Speed I, II and III harnesses give +25%, +50% and +75%")
def boost_levels(c):
    ghasts = [(level, c.ghast(harness(soul_speed=level))) for level in (1, 2, 3)]
    return lambda: [speed_is(c, sel, 25 * level, f"Soul Speed {level}") for level, sel in ghasts]


@scenario("boost-none", "boost", 30, "no boost without a harness, with a plain harness, or with another enchantment")
def boost_none(c):
    bare = c.ghast()
    plain = c.ghast(harness())
    mending = c.ghast(harness(mending=1))

    def check():
        out = [speed_is(c, bare, 0, "no harness"), speed_is(c, plain, 0, "plain harness"),
               speed_is(c, mending, 0, "Mending harness")]
        base = c.base(bare)
        out.append((abs(base - BASE_SPEED) < 1e-9, f"a happy ghast's base flying speed is {base} (the tests assume {BASE_SPEED})"))
        return out
    return check


@scenario("boost-above-list", "boost", 30, "a level past the list (Soul Speed V) uses the last number (+75%)")
def boost_above_list(c):
    sel = c.ghast(harness(soul_speed=5))
    return lambda: [speed_is(c, sel, 75, "Soul Speed 5")]


@scenario("boost-harness-on-off", "boost", 40, "the boost follows the harness: on, off, a different level, another colour")
def boost_on_off(c):
    sel = c.ghast(harness(soul_speed=3))
    return (Steps(c)
            .then(None, lambda: [speed_is(c, sel, 75, "Soul Speed 3 on")])
            .then(lambda: c.unequip(sel), lambda: [speed_is(c, sel, 0, "harness taken off")])
            .then(lambda: c.equip(sel, harness(color="red", soul_speed=1)), lambda: [speed_is(c, sel, 25, "red Soul Speed 1 on")]))


@scenario("boost-not-saved", "boost", 30, "the boost is never saved with the ghast (removing the plugin leaves it normal)")
def boost_not_saved(c):
    sel = c.ghast(harness(soul_speed=2))

    def check():
        out = [speed_is(c, sel, 50, "Soul Speed 2")]
        if out[0][0]:
            saved = c.run(f"data get entity {sel} attributes")
            out.append(("ghastspeed" not in saved, "the saved attributes have no ghastspeed modifier"
                        + ("" if "ghastspeed" not in saved else f": {saved[:200]}")))
        return out
    return check


@scenario("boost-chunk-reload", "boost", 90, "a ghast unloaded and loaded again gets its boost back")
def boost_chunk_reload(c):
    # A force-loaded chunk keeps the chunks up to 2 away loaded too, and the spots are only 3
    # chunks apart, so this ghast goes to a spot of its own, 512 blocks from every other one.
    fx, fz = c.x - 512, c.z
    area = f"{fx} {fz} {fx + 15} {fz + 15}"
    c.run(f"forceload add {area}")
    sel = c.ghast(harness(soul_speed=2))
    x, z = fx + 8, fz + 8
    c.run(f"tp {sel} {x} {Y} {z}")
    c.cleanup += [f"kill @e[tag={c.tag}]", f"forceload remove {area}"]

    def gone():
        out = c.r.cmd(f"execute if entity {sel}")
        if "failed" in out.lower():
            return [(True, "the ghast's chunk unloaded")]
        # Still loaded: say why, so a failure can be diagnosed from the results alone.
        query = c.r.cmd(f"forceload query {x} {z}")
        listed = c.r.cmd("forceload query")
        return [(False, f"the ghast's chunk unloaded (not yet, {c.elapsed():.0f}s in: {out[:40]}; "
                        f"its chunk: {query[:120]}; force-loaded in this world: {listed[:200]})")]

    def speed():
        try:
            return [speed_is(c, sel, 50, "Soul Speed 2 after loading again")]
        except RuntimeError as e:
            return [(False, f"waiting for the ghast to load: {str(e)[:80]}")]
    return (Steps(c)
            .then(None, lambda: [speed_is(c, sel, 50, "Soul Speed 2")])
            .then(lambda: c.run(f"forceload remove {area}"), gone)
            .then(lambda: c.run(f"forceload add {area}"), speed))


@scenario("boost-dimension-change", "boost", 60, "a ghast taken to the Nether and back keeps its boost (a ride through a portal)")
def boost_dimension_change(c):
    sel = c.ghast(harness(soul_speed=3))
    x, y, z = c.ghast_spot(0)
    nx, nz = c.x // 8, c.z // 8  # the matching Nether spot, high above the roof
    nether = "execute in minecraft:the_nether run"
    c.run(f"{nether} forceload add {nx} {nz}")
    c.cleanup.append(f"{nether} forceload remove {nx} {nz}")

    def where(dimension):
        out = c.r.cmd(f"execute as {sel} at @s if dimension {dimension}")
        return "passed" in out.lower()

    def after(dimension, what):
        def check():
            if not where(dimension):
                return [(False, f"waiting for the ghast to arrive in {dimension}")]
            return [speed_is(c, sel, 75, what)]
        return check
    return (Steps(c)
            .then(None, lambda: [speed_is(c, sel, 75, "Soul Speed 3")])
            .then(lambda: c.run(f"{nether} tp {sel} {nx} 140 {nz}"), after("minecraft:the_nether", "in the Nether"))
            .then(lambda: c.run(f"execute in minecraft:overworld run tp {sel} {x} {y} {z}"),
                  after("minecraft:overworld", "back in the Overworld")))
