"""armor: a plated harness protects the happy ghast wearing it, and dyeing keeps a harness's data.

The anvil needs a player, so these harnesses are given with the modifier the anvil adds; the
anvil itself is covered by the unit tests and the manual checks in README.md."""
from arena import Steps, Y, _number, harness, scenario, speed_is


def armor_is(c, sel, want, what):
    got = c.armor(sel)
    return abs(got - want) < 1e-6, f"{what}: armor {got:g} (want {want:g})"


@scenario("armor-values", "armor", 40, "a plated harness gives its armor, with Soul Speed too, and none once it's taken off")
def armor_values(c):
    sel = c.ghast(harness(armor=11, soul_speed=3))
    return (Steps(c)
            .then(None, lambda: [armor_is(c, sel, 11, "diamond plating"), speed_is(c, sel, 75, "with Soul Speed 3")])
            .then(lambda: c.unequip(sel), lambda: [armor_is(c, sel, 0, "harness taken off")])
            .then(lambda: c.equip(sel, harness(armor=5)), lambda: [armor_is(c, sel, 5, "iron plating")]))


@scenario("armor-damage", "armor", 40, "an arrow's damage is lower with diamond plating than with a plain harness")
def armor_damage(c):
    plain, plated = c.ghast(harness()), c.ghast(harness(armor=11))

    def health(sel):
        return _number(c.run(f"data get entity {sel} Health").rsplit(":", 1)[-1])
    before = {}

    def hit():
        for sel in (plain, plated):
            before[sel] = health(sel)
            c.run(f"damage {sel} 8 minecraft:arrow")

    def check():
        lost = [before[sel] - health(sel) for sel in (plain, plated)]
        return [(0 < lost[1] < lost[0], f"8 arrow damage took {lost[0]:g} health with a plain harness, {lost[1]:g} with diamond plating")]
    return (Steps(c)
            .then(None, lambda: [armor_is(c, plain, 0, "plain harness"), armor_is(c, plated, 11, "diamond plating")])
            .then(hit, check))


@scenario("armor-dye-keeps-data", "armor", 40, "dyeing a harness (in a crafter) keeps its armor and enchantments")
def armor_dye(c):
    x, y, z = c.x + 4, Y, c.z + 12
    c.cleanup.append(f"fill {x} {y} {z} {x + 1} {y + 1} {z} minecraft:air")
    item = ('{Slot:1b,id:"minecraft:white_harness",count:1,components:{"minecraft:enchantments":{"minecraft:soul_speed":3},'
            '"minecraft:attribute_modifiers":[{id:"ghastspeed:harness_armor",type:"minecraft:armor",slot:"body",'
            'amount:11.0d,operation:"add_value"}]}}')
    c.run(f"setblock {x} {y + 1} {z} minecraft:chest")
    c.run(f'setblock {x} {y} {z} minecraft:crafter[orientation=up_north]'
          f'{{Items:[{{Slot:0b,id:"minecraft:red_dye",count:1}},{item}]}}')

    def dyed():
        # One piece at a time: the reply shortens anything nested deeper to {...}.
        out = []
        for path, word in (("id", "red_harness"), ('components."minecraft:enchantments"', "soul_speed"),
                           ('components."minecraft:attribute_modifiers"[0].id', "harness_armor"),
                           ('components."minecraft:attribute_modifiers"[0].amount', "11.0d")):
            got = c.r.cmd(f"data get block {x} {y + 1} {z} Items[0].{path}")
            out.append((word in got, f"the crafted harness has {word}" + ("" if word in got else f" (it said: {got[:200]})")))
        return out
    return (Steps(c)
            .then(lambda: c.run(f"setblock {x + 1} {y} {z} minecraft:redstone_block"), dyed))


def worn_is(c, sel, want, what):
    out = c.r.cmd(f'data get entity {sel} equipment.body.components."minecraft:damage"')
    got = 0 if "Found no elements" in out else _number(out)
    return got == want, f"{what}: wear {got:g} (want {want})"


@scenario("armor-wear", "armor", 40, "a hit wears the plating by a quarter of its damage; a fall doesn't")
def armor_wear(c):
    hit, fell = (c.ghast(harness(armor=11, durability=528)) for _ in range(2))

    def act():
        c.run(f"damage {hit} 8 minecraft:arrow")
        c.run(f"damage {fell} 8 minecraft:fall")
    return (Steps(c)
            .then(None, lambda: [armor_is(c, hit, 11, "plated"), armor_is(c, fell, 11, "plated")])
            .then(act, lambda: [worn_is(c, hit, 2, "8 arrow damage"), worn_is(c, fell, 0, "8 fall damage"),
                                armor_is(c, hit, 11, "still full armor")]))


@scenario("armor-breaks", "armor", 40, "worn-out plating breaks off; the harness and its Soul Speed stay")
def armor_breaks(c):
    sel = c.ghast(harness(armor=5, durability=240, worn=239, soul_speed=3))

    def check():
        out = c.r.cmd(f"data get entity {sel} equipment.body")
        return [armor_is(c, sel, 0, "after the last hit"), speed_is(c, sel, 75, "Soul Speed 3 stays"),
                ("white_harness" in out and "max_damage" not in out, f"a harness without wear is left ({out[-200:]})")]
    return (Steps(c)
            .then(None, lambda: [armor_is(c, sel, 5, "almost worn out")])
            .then(lambda: c.run(f"damage {sel} 4 minecraft:arrow"), check))
