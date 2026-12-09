"""boost: a harness's enchantment speeds up the happy ghast wearing it."""
from arena import BASE_SPEED, Steps, harness, scenario, speed_is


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


@scenario("boost-chunk-reload", "boost", 120, "a ghast unloaded and loaded again gets its boost back")
def boost_chunk_reload(c):
    sel = c.ghast(harness(soul_speed=2))

    def gone():
        out = c.r.cmd(f"execute if entity {sel}")
        return [("failed" in out.lower(), "the ghast's chunk unloaded" + ("" if "failed" in out.lower() else f" (not yet: {out[:60]})"))]

    def speed():
        try:
            return [speed_is(c, sel, 50, "Soul Speed 2 after loading again")]
        except RuntimeError as e:
            return [(False, f"waiting for the ghast to load: {str(e)[:80]}")]
    return (Steps(c)
            .then(None, lambda: [speed_is(c, sel, 50, "Soul Speed 2")])
            .then(lambda: c.forceload(False), gone)
            .then(lambda: c.forceload(True), speed))
