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
        out = c.r.cmd(f"data get block {x} {y + 1} {z} Items")
        return [(word in out, f"the crafted harness has {word}" + ("" if word in out else f" (the chest: {out[:300]})"))
                for word in ("red_harness", "soul_speed", "harness_armor", "11.0d")]
    return (Steps(c)
            .then(lambda: c.run(f"setblock {x + 1} {y} {z} minecraft:redstone_block"), dyed))
