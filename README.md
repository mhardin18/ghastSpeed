# GhastSpeed

A Paper plugin. An enchantment on a happy ghast's harness makes the ghast fly faster, whether or not anyone is riding it. The enchantment is Soul Speed by default.

## Installation

Download `GhastSpeed-<version>.jar` from [Hangar](https://hangar.papermc.io/mhardin18/ghastSpeed),
[Modrinth](https://modrinth.com/plugin/ghastspeed) or the
[latest GitHub release](https://github.com/mhardin18/ghastSpeed/releases/latest).
GitHub release tags name the oldest Paper version they're for (for example `v1.0.0-paper26.1`).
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
- `/gs version` shows the installed version and checks right away for a newer release (see Update check).
- `/gs help` lists the commands you may use.

## Permissions

| Permission | Default | Allows |
| --- | --- | --- |
| `ghastspeed.enchant` | everyone | Putting the enchantment on a harness in an anvil |
| `ghastspeed.info` | everyone | `/gs info` |
| `ghastspeed.admin` | op | `/gs config`, `/gs reload`, `/gs version`, and a notice about a new release when the admin joins |

## Settings

Settings are in `plugins/GhastSpeed/config.yml`. When the plugin is updated, new settings are added to an existing file with their explanations, and your values stay as they are. The old file is saved as `config-before-<version>.yml`.

- `enchantment` (default `minecraft:soul_speed`): the enchantment that gives the boost, as its key. `soul_speed` works too. Any enchantment works, including one from a datapack.
- `speed-boost-percent` (default `[25, 50, 75]`): the boost for each level, in percent. The first number is level I, the second level II, and so on. List as many levels as the enchantment has. A level above the list uses the last number. 100 means twice as fast. Each number must be from 0 to 10000.
- `anvil-enchanting` (default `true`): let players put the enchantment on a harness in an anvil. They also need `ghastspeed.enchant`.
- `update-check` (default `true`): look for a newer GhastSpeed release on GitHub (see Update check).
- `debug` (default `false`): log every boost given to or taken off a happy ghast.

## Update check

With `update-check` on (the default), the plugin asks GitHub's releases API (repository `mhardin18/ghastSpeed`) a minute after startup and then once a week whether there is a newer release for this server's Minecraft version. Release tags look like `v<version>-paper<minecraft version>`. If there is one, it is logged, and players with `ghastspeed.admin` are told once per release, a few seconds after they join. Nothing is downloaded. A failed check is not reported as an error; it is only logged when `debug` is on. `/gs version` checks right away.

## Usage statistics (bStats)

The plugin sends anonymous usage statistics to [bStats](https://bstats.org/plugin/bukkit/GhastSpeed/35948). The numbers are public on that page.

**What is sent:**

- bStats' standard data: server software and Minecraft version, Java version, the plugin version, the number of players online, the core count and OS, and a rough location (the country, which bStats works out from the IP address; it doesn't store IPs).
- A `harnesses_enchanted` line chart: how many harnesses were enchanted in anvils (taken out of the anvil by a player) since the last report.
- An `enchantment` chart: the configured enchantment's key, for example `minecraft:soul_speed`, or a datapack enchantment's own key.
- An `anvil_enchanting` chart: whether `anvil-enchanting` is on or off.

The data is collected every 30 minutes on the main thread, and bStats sends it from its own thread.

**To opt out,** set `enabled: false` in `plugins/bStats/config.yml` and restart. That one file covers every plugin on the server that uses bStats. There is no setting for it in GhastSpeed's `config.yml`.

## Requirements

- Paper 26.1.2 or newer (26.1, 26.2 or 26.3)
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

### Third-party software

The jar bundles [bStats](https://github.com/Bastian/bStats-Metrics) (MIT licence), relocated into the plugin's own package.
