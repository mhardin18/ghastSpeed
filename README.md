# GhastSpeed

A Paper plugin. An enchantment on a happy ghast's harness makes the ghast fly faster, whether or not anyone is riding it. The enchantment is Soul Speed by default.

## Installation

Put the jar in the server's `plugins/` folder and restart.

## How it works

- A happy ghast wearing a harness with the enchantment flies faster. The boost depends on the enchantment's level and is set per level with `speed-boost-percent`.
- The boost is a temporary modifier on the ghast's flying speed. It is not saved with the ghast, so removing the plugin leaves every ghast at normal speed. `/gs reload` recalculates the ghasts that are loaded.
- Players can put the enchantment on a harness in an anvil, with an enchanted book or by combining two harnesses. Vanilla doesn't allow this, so the plugin fills in the anvil result. It follows vanilla's rules: two equal levels make the next level up, to the enchantment's maximum, and the experience cost is like vanilla's, including the prior-work penalty and renaming.
- A harness enchanted through the anvil remembers that enchantment. If the owner later changes `enchantment`, that harness keeps working. A harness that got the old enchantment some other way stops counting.

## Commands

The command is `/ghastspeed`, or `/gs` for short.

- `/gs info` shows the boost of the happy ghast you are riding or looking at (within 16 blocks). If there is none, it shows the harness in your hand. From the console it prints a summary.
- `/gs config` lists the settings.
- `/gs config <setting>` shows a setting's value and an explanation.
- `/gs config <setting> <value>` changes that line in config.yml and applies it. The value `default` restores the default. If the plugin refuses a value, it is put back.
- `/gs reload` reads config.yml again.
- `/gs help` lists the commands you may use.

## Permissions

| Permission | Default | Allows |
| --- | --- | --- |
| `ghastspeed.enchant` | everyone | Putting the enchantment on a harness in an anvil |
| `ghastspeed.info` | everyone | `/gs info` |
| `ghastspeed.admin` | op | `/gs config` and `/gs reload` |

## Settings

Settings are in `plugins/GhastSpeed/config.yml`. When the plugin is updated, new settings are added to an existing file with their explanations, and your values stay as they are. The old file is saved as `config-before-<version>.yml`.

- `enchantment` (default `minecraft:soul_speed`): the enchantment that gives the boost, as its key. `soul_speed` works too. Any enchantment works, including one from a datapack.
- `speed-boost-percent` (default `[25, 50, 75]`): the boost for each level, in percent. The first number is level I, the second level II, and so on. List as many levels as the enchantment has. A level above the list uses the last number. 100 means twice as fast. Each number must be from 0 to 10000.
- `anvil-enchanting` (default `true`): let players put the enchantment on a harness in an anvil. They also need `ghastspeed.enchant`.
- `debug` (default `false`): log every boost given to or taken off a happy ghast.

## Requirements

- Paper 26.3
- Java 25

## Building

```
./gradlew build
```

The jar is written to `build/libs/GhastSpeed-<version>.jar`.

Run the unit tests:

```
./gradlew test
```

Run the tests with a coverage report:

```
./gradlew test jacocoTestReport
```

The report is at `build/reports/jacoco/test/html/index.html`.

## License

GPL-3.0 (see LICENSE).

Copyright (C) 2026 Exigent Solutions, LLC
