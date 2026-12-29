# GhastSpeed

Put Soul Speed on a happy ghast's harness in an anvil, and the ghast flies faster. The server owner picks the enchantment and how much faster each level makes it. Plate a harness with horse armor in an anvil and the ghast takes less damage.

## Features

- A happy ghast wearing a harness with the enchantment flies faster, whether or not anyone is riding it.
- The enchantment is Soul Speed by default. Any enchantment works, including one from a datapack.
- The boost is set per level: 25%, 50% and 75% for levels I to III by default.
- Players can put the enchantment on a harness in an anvil, with an enchanted book or by combining two harnesses. Level rules and experience cost follow vanilla, including the prior-work penalty and renaming.
- A harness enchanted in the anvil keeps working if the owner later changes the enchantment.
- The boost is a temporary modifier on the flying speed and is not saved with the ghast, so removing the plugin leaves every ghast at normal speed.
- In an anvil, a harness (any of the 16 colors) plus horse armor gives an armored harness. The ghast wearing it has that many armor points: leather 3, copper 4, iron 5, gold 7, diamond 11, netherite 19 by default. It works together with the speed enchantment, in either order.
- The harness keeps its color, name, lore and enchantments. New plating replaces the old and never adds up. It uses one horse armor and costs 5 levels by default. The tooltip shows "When equipped: +11 Armor".
- The plating wears: each hit it protects from wears it by a quarter of the damage, at least 1. When it is worn out it breaks off; the harness stays and can be plated again, which repairs it.
- Armor doesn't reduce fall, drowning or wither-effect damage, and the ghast shows no visible armor. It is a plain attribute on the item, so it keeps working if the plugin is removed, but it no longer wears.
- Dyeing a harness in a crafting table or crafter keeps its armor, enchantments and name.
- Settings can be changed in game with `/gs config`.

## How to use

1. Put the enchantment on a harness in an anvil, with an enchanted book or by combining two harnesses. The experience cost is like vanilla's.
2. Put the harness on a happy ghast.
3. The ghast now flies faster. `/gs info` shows the boost of the ghast you are riding or looking at (within 16 blocks), or of the harness in your hand.

## Commands

The command is `/ghastspeed`, or `/gs` for short.

- `/gs info` shows the boost of the happy ghast you are riding or looking at, or the harness in your hand.
- `/gs config` lists the settings. `/gs config <setting>` explains one, and `/gs config <setting> <value>` changes it (`default` restores the default).
- `/gs reload` reads config.yml again.
- `/gs version` shows the installed version and checks for a newer release.
- `/gs help` lists the commands you may use.

## Permissions

| Permission | Default | Allows |
| --- | --- | --- |
| `ghastspeed.enchant` | everyone | Putting the enchantment on a harness in an anvil |
| `ghastspeed.info` | everyone | `/gs info` |
| `ghastspeed.admin` | op | `/gs config`, `/gs reload`, `/gs version`, and a notice about a new release when the admin joins |

## Settings

Settings are in `plugins/GhastSpeed/config.yml`. When the plugin is updated, new settings are added with their explanations and your values stay as they are.

- `enchantment` (default `minecraft:soul_speed`): the enchantment that gives the boost.
- `speed-boost-percent` (default `[25, 50, 75]`): the boost for each level, in percent. A level above the list uses the last number. 100 means twice as fast.
- `anvil-enchanting` (default `true`): let players put the enchantment on a harness in an anvil.
- `armor-points` (default `[leather:3, copper:4, iron:5, gold:7, diamond:11, netherite:19]`): the armor points each horse armor gives. 0 to 30; 0 means that horse armor can't be used. A kind not listed uses vanilla's value.
- `armor-durability` (default `[leather:80, copper:176, iron:240, gold:112, diamond:528, netherite:592]`): the damage each plating takes before it breaks off. 0 means it never wears.
- `armor-cost` (default `5`): the experience levels plating costs, from 1 to 39.
- `update-check` (default `true`): look for a newer release on GitHub a minute after startup and then weekly. A new release is logged and admins are told once when they join. Nothing is downloaded.
- `debug` (default `false`): log every boost given to or taken off a happy ghast.

## Requirements

- Paper 26.1.2 or newer (26.1, 26.2 or 26.3)
- Java 25

## Usage statistics

The plugin sends anonymous usage statistics to [bStats](https://bstats.org/plugin/bukkit/GhastSpeed/35948): bStats' standard data, how many harnesses were enchanted in anvils since the last report, the configured enchantment's key (for example `minecraft:soul_speed`, or a datapack enchantment's own key) and whether anvil enchanting is on. To opt out, set `enabled: false` in `plugins/bStats/config.yml` and restart. That file covers every plugin that uses bStats.

## Source and issues

https://github.com/mhardin18/ghastSpeed

## Licence

GPL-3.0
