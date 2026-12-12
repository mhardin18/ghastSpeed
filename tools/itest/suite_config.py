"""config: settings changed with /gs config or by editing config.yml, and /gs reload."""
import re

import arena
from arena import Steps, harness, scenario, speed_is


def _reply_has(c, command, *words):
    out = c.r.cmd(command)
    ok = all(w.lower() in out.lower() for w in words)
    return ok, f"/{command} says {', '.join(repr(w) for w in words)}" + ("" if ok else f" (it said: {out[:200]})")


@scenario("config-levels-change", "config", 40, "/gs config speed-boost-percent changes the boost of ghasts already flying", alone=True)
def levels_change(c):
    sel = c.ghast(harness(soul_speed=3))
    said = {}
    return (Steps(c)
            .then(None, lambda: [speed_is(c, sel, 75, "Soul Speed 3, default list")])
            .then(lambda: said.update(r=c.r.cmd("gs config speed-boost-percent 10,20,30")),
                  lambda: [speed_is(c, sel, 30, "after setting [10, 20, 30]"),
                           ("Set speed-boost-percent" in said["r"], f"the command said: {said['r'][:120]}")]))


@scenario("config-more-levels", "config", 40, "a list with five levels: Soul Speed V gets the fifth number", alone=True)
def more_levels(c):
    sel = c.ghast(harness(soul_speed=5))
    four = c.ghast(harness(soul_speed=4))
    return (Steps(c)
            .then(None, lambda: [speed_is(c, sel, 75, "Soul Speed 5, default list")])
            .then(lambda: c.r.cmd("gs config speed-boost-percent 10,20,30,40,50"),
                  lambda: [speed_is(c, sel, 50, "Soul Speed 5"), speed_is(c, four, 40, "Soul Speed 4")]))


@scenario("config-enchantment-change", "config", 40,
          "a new enchantment: anvil-enchanted Soul Speed harnesses keep working, others stop, the new one counts", alone=True)
def enchantment_change(c):
    remembered = c.ghast(harness(remembered="minecraft:soul_speed", soul_speed=2))
    other = c.ghast(harness(soul_speed=2))
    sneak = c.ghast(harness(swift_sneak=1))
    return (Steps(c)
            .then(None, lambda: [speed_is(c, remembered, 50, "remembered Soul Speed 2"), speed_is(c, other, 50, "Soul Speed 2"),
                                 speed_is(c, sneak, 0, "Swift Sneak 1 before")])
            .then(lambda: c.r.cmd("gs config enchantment swift_sneak"),
                  lambda: [speed_is(c, remembered, 50, "remembered Soul Speed 2 after"),
                           speed_is(c, other, 0, "Soul Speed 2 not from the anvil, after"),
                           speed_is(c, sneak, 25, "Swift Sneak 1 after")]))


@scenario("config-bad-values-refused", "config", 40, "/gs config refuses a bad list or an unknown enchantment and leaves the file alone", alone=True)
def bad_values(c):
    sel = c.ghast(harness(soul_speed=3))
    before = open(arena.CONFIG).read()
    replies = {}

    def act():
        replies["list"] = c.r.cmd("gs config speed-boost-percent 10,banana")
        replies["ench"] = c.r.cmd("gs config enchantment minecraft:no_such_thing")
        replies["key"] = c.r.cmd("gs config speed-boost-percnt 5")

    def check():
        return [("wasn't changed" in replies["list"], f"bad list refused: {replies['list'][:120]}"),
                ("wasn't changed" in replies["ench"], f"unknown enchantment refused: {replies['ench'][:120]}"),
                ("did you mean speed-boost-percent" in replies["key"], f"misspelt setting: {replies['key'][:120]}"),
                (open(arena.CONFIG).read() == before, "config.yml is as it was"),
                speed_is(c, sel, 75, "Soul Speed 3 still")]
    return Steps(c).then(act, check)


@scenario("config-file-edit-reload", "config", 40, "config.yml edited by hand applies on /gs reload", alone=True)
def file_edit(c):
    sel = c.ghast(harness(soul_speed=1))

    def edit():
        text = open(arena.CONFIG).read()
        with open(arena.CONFIG, "w") as f:
            f.write(re.sub(r"(?m)^speed-boost-percent:.*$", "speed-boost-percent: [100, 200]", text))
        c.r.cmd("gs reload")
    return (Steps(c)
            .then(None, lambda: [speed_is(c, sel, 25, "Soul Speed 1")])
            .then(edit, lambda: [speed_is(c, sel, 100, "Soul Speed 1 after the edit")]))


@scenario("config-yaml-mistake", "config", 40, "a YAML mistake: /gs reload says so and keeps the settings in use", alone=True)
def yaml_mistake(c):
    sel = c.ghast(harness(soul_speed=2))
    said = {}

    def break_it():
        with open(arena.CONFIG, "a") as f:
            f.write("\nspeed-boost-percent: [1, 2\n  : broken\n")
        said["r"] = c.r.cmd("gs reload")
    return (Steps(c)
            .then(None, lambda: [speed_is(c, sel, 50, "Soul Speed 2")])
            .then(break_it, lambda: [("mistake" in said["r"], f"/gs reload said: {said['r'][:150]}"),
                                     speed_is(c, sel, 50, "Soul Speed 2 still")]))


@scenario("config-default", "config", 40, "/gs config <setting> default puts the shipped value back", alone=True)
def config_default(c):
    sel = c.ghast(harness(soul_speed=3))
    return (Steps(c)
            .then(lambda: c.r.cmd("gs config speed-boost-percent 1,2,3"), lambda: [speed_is(c, sel, 3, "after [1, 2, 3]")])
            .then(lambda: c.r.cmd("gs config speed-boost-percent default"), lambda: [speed_is(c, sel, 75, "after default")]))


@scenario("config-debug-logs", "config", 40, "debug: false logs nothing; debug: true logs each boost given", alone=True)
def debug_logs(c):
    quiet = c.ghast(harness(soul_speed=1))
    holder = {}

    def boost_lines(text):
        return [l for l in c.plugin_lines() if text in l]

    def act():
        c.r.cmd("gs config debug true")
        holder["sel"] = c.ghast(harness(soul_speed=3))

    def check():
        lines = boost_lines("Boost +75%")
        return [(bool(lines), "the log says 'Boost +75% (minecraft:soul_speed 3)'" + (f": {lines[0][-120:]}" if lines else ""))]
    return (Steps(c)
            .then(lambda: c.r.cmd("gs config debug false"),
                  lambda: [speed_is(c, quiet, 25, "Soul Speed 1"), (not boost_lines("Boost +25%"), "no boost logged with debug off")])
            .then(act, check))


@scenario("config-anvil-off", "config", 30, "/gs config anvil-enchanting false is accepted (the anvil itself needs a player)", alone=True)
def anvil_off(c):
    said = {}
    return Steps(c).then(lambda: said.update(r=c.r.cmd("gs config anvil-enchanting false")),
                         lambda: [("Set anvil-enchanting to false" in said["r"], f"the command said: {said['r'][:120]}"),
                                  ("anvil-enchanting: false" in open(arena.CONFIG).read(), "config.yml has anvil-enchanting: false")])
