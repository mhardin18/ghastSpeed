# GhastSpeed

A Paper plugin. An enchantment on a happy ghast's harness makes the ghast fly faster, whether or not anyone is riding it. A harness can also be plated with horse armor in an anvil to give the ghast armor. The enchantment is Soul Speed by default.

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
- In an anvil, a harness (any of the 16 colors) in the first slot and horse armor in the second give an armored harness. A happy ghast wearing it has that many armor points, so it takes less damage. The game does the damage reduction. It works together with the speed enchantment, in either order.
- The default points are vanilla's for each horse armor: leather 3, copper 4, iron 5, gold 7, diamond 11, netherite 19. Only armor points are added, not the toughness (diamond, netherite) or knockback resistance (netherite) those horse armors also have.
- The harness keeps its color, name, lore, enchantments and other data. New plating replaces the old and never adds up. Plating with the same value the harness already has (and unworn) gives no result. It uses one horse armor and costs a flat number of levels (`armor-cost`). A new name typed in the anvil is applied at no extra cost. The prior-work penalty is neither charged nor raised.
- The vanilla tooltip shows it: "When equipped: +11 Armor". No permission is needed, and it doesn't depend on `anvil-enchanting`.
- Armor doesn't reduce fall, drowning or wither-effect damage. The ghast shows no visible armor.
- The plating wears. Each hit that armor protects from wears it by a quarter of the hit's damage, at least 1, as with player armor. Damage that ignores armor (fall, drowning, wither) doesn't wear it. The harness shows the normal durability bar. Armor stays at full value until the plating is worn out, then it breaks off with the item-break sound. The harness stays, with its enchantments, name and other data, and can be plated again.
- To repair, plate it again in the anvil with the same or another horse armor, at the usual cost. It comes back unworn. So the same value gives no result only if the plating is also unworn. Two worn harnesses can't be repaired together in a crafting grid or crafter, since that would lose the plating.
- The armor is an ordinary attribute modifier saved on the item, so it keeps working if the plugin is removed, but it no longer wears.
- Dyeing a harness in a crafting table or crafter keeps its armor, enchantments, name and other data. Vanilla's dye recipes make a new plain harness, so dyeing used to wipe Soul Speed.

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
- `armor-points` (default `[leather:3, copper:4, iron:5, gold:7, diamond:11, netherite:19]`): the armor points each horse armor gives a harness. Entries are `kind:points` with no space after the colon, from 0 to 30 (decimals are allowed). 0 means that horse armor can't be used. A kind not listed uses vanilla's value. If an entry is bad, a warning is logged and vanilla's values are used for all. Harnesses already plated keep their value.
- `armor-durability` (default `[leather:80, copper:176, iron:240, gold:112, diamond:528, netherite:592]`): the damage each plating takes before it breaks off. Entries are `kind:number`, whole numbers from 0 to 100000. 0 means that plating never wears. A kind not listed uses the default. A bad entry logs a warning and the defaults are used for all. Affects new platings only.
- `armor-cost` (default `5`): the experience levels plating costs, a whole number from 1 to 39.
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
