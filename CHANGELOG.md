# Changelog

All versions are for **Paper 26.1.2 or newer** (Java 25).

## 1.1.0 (in progress)

### New

- Armored harness: in an anvil, a harness (any of the 16 colors) in the first slot and horse armor in the second give an armored harness. A happy ghast wearing it has that many armor points and takes less damage. It works together with the speed enchantment, in either order.
- `armor-points`: the points each horse armor gives (default leather 3, copper 4, iron 5, gold 7, diamond 11, netherite 19, vanilla's values). Only armor points are added, not toughness or knockback resistance. 0 to 30; 0 means that horse armor can't be used. A bad entry logs a warning and vanilla's values are used.
- `armor-cost`: the experience levels plating costs (default 5, from 1 to 39). A new name typed in the anvil is applied at no extra cost, and the prior-work penalty is neither charged nor raised.
- The harness keeps its color, name, lore, enchantments and other data. New plating replaces the old, never adds up, and plating with the same value gives no result if the plating is unworn. It uses one horse armor. The vanilla tooltip shows "When equipped: +11 Armor". No permission is needed.
- The plating wears: each hit that armor protects from wears it by a quarter of the damage, at least 1. Fall, drowning, wither and other damage that ignores armor doesn't. The harness shows the normal durability bar. When the plating is worn out it breaks off with the item-break sound; the harness stays with its enchantments, name and other data and can be plated again. Plating again in the anvil repairs it. Two worn harnesses can't be combined in a crafting grid or crafter.
- `armor-durability`: the damage each plating takes before it breaks off (default leather 80, copper 176, iron 240, gold 112, diamond 528, netherite 592). Whole numbers 0 to 100000; 0 means it never wears. A bad entry logs a warning and the defaults are used. Affects new platings only.
- The armor is an ordinary attribute modifier on the item, so it keeps working if the plugin is removed, but it no longer wears. Armor doesn't reduce fall, drowning or wither-effect damage, and the ghast shows no visible armor.

### Fixed

- Dyeing a harness in a crafting table or crafter now keeps its armor, enchantments, name and other data. Vanilla's dye recipes make a new plain harness, so dyeing used to wipe Soul Speed.

## 1.0.0 (2026-12-11)

### New

- Build setup: Gradle, Paper API, MockBukkit unit tests, JaCoCo coverage, a check that the plugin compiles against the oldest supported Paper API, and `./gradlew deploy` to copy the jar to the pluginDev test server.
- An enchantment on a harness makes the happy ghast wearing it fly faster, ridden or not. The default enchantment is Soul Speed. The boost is a temporary modifier on the flying speed, so removing the plugin leaves ghasts at normal speed.
- `enchantment`: the enchantment that gives the boost. Any enchantment works, including one from a datapack.
- `speed-boost-percent`: the boost for each level, as a list (default 25, 50, 75).
- `anvil-enchanting`: players can put the enchantment on a harness in an anvil, with an enchanted book or by combining two harnesses, using vanilla's level rules and experience cost. A harness enchanted this way keeps working if `enchantment` is changed later.
- `debug`: log every boost given or taken off.
- Commands `/ghastspeed` (alias `/gs`): `info`, `config [setting] [value]`, `reload` and `help`.
- Permissions: `ghastspeed.enchant` (everyone), `ghastspeed.info` (everyone), `ghastspeed.admin` (op).
- Anonymous usage statistics on [bStats](https://bstats.org/plugin/bukkit/GhastSpeed/35948) (plugin id 35948): bStats' standard data plus three charts, `harnesses_enchanted` (how many harnesses were enchanted in anvils since the last report), `enchantment` (the configured enchantment's key, for example `minecraft:soul_speed`, or a datapack enchantment's own key) and `anvil_enchanting`. Opt out with `enabled: false` in `plugins/bStats/config.yml` and a restart. The jar bundles bStats (MIT licence), relocated into the plugin's own package.
- `update-check` (default `true`): a minute after startup and then weekly, ask GitHub for a newer release for this server's Minecraft version. A new release is logged and admins (`ghastspeed.admin`) are told once when they join. Nothing is downloaded. `/gs version` (admins) shows the installed version and checks right away.
- New settings are added to an existing config.yml with their explanations when the plugin is updated; the old file is saved as `config-before-<version>.yml`.
- Runs on Paper 26.1.2 or newer (26.1, 26.2 and 26.3). The build checks that the plugin compiles against the first stable 26.1 build, so nothing newer is used by mistake.
