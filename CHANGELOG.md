# Changelog

All versions are for **Paper 26.1.2 or newer** (Java 25).

## 0.1.0 (in progress)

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
