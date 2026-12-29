# Tools changelog

Changes to the developer tools in `tools/`, for now the in-game tests (`itest`). These tools
aren't part of the plugin jar. Plugin changes are in the main [CHANGELOG](../CHANGELOG.md).

Versions are the plugin release each change came out with.

## 1.1.0 (in progress)

### New
- `itest`: an `armor` suite with 5 scenarios. `armor-values`: armor 11 with Soul Speed 3 also working, 0 when the harness is taken off, 5 with iron. `armor-damage`: an arrow's damage is lower with diamond plating. `armor-dye-keeps-data`: a crafter dyes a plated Soul Speed harness red and it keeps both. `armor-wear`: a hit wears the plating by a quarter of its damage, a fall doesn't. `armor-breaks`: worn-out plating breaks off, and the harness and Soul Speed stay. `armor-values` is also in `smoke`.
- `arena.py`: `harness(armor=11, durability=528, worn=0)` and `c.armor(sel)`.

## 1.0.1 (in progress)

### Changed
- `itest`: every line a run prints, in the terminal and in `output.txt`, starts with the date and time, for example `[2026-12-12 01:23:45] PASS boost-levels`. This includes the PASS and FAIL lines, progress and the summary. Blank lines stay blank. `run-tests.sh`'s own lines show the date too, not only the time. Code that reads `run.py`'s output by how a line starts should first remove the stamp with `results.unstamp(line)`.

## 1.0.0 (2026-12-11)

### New
- `itest`: in-game tests for GhastSpeed, ported from CopperGolemClerk's. A small RCON client (`rcon.py`), a results recorder (`results.py`, saving each run to `~/claude/itest-results/ghastspeed/` with a `latest` link) and `run-tests.sh`, which builds, deploys, starts or restarts pluginDev, runs the tests and stops it again if it was stopped. Scenarios run on happy ghasts in force-loaded chunks at x=-1500, y=200, away from CopperGolemClerk's test area. Usage is in `tools/itest/README.md`.
- `boost`: a new suite for the speed a harness gives. Soul Speed I, II and III harnesses give +25%, +50% and +75%; no boost without a harness, with a plain harness or with another enchantment, and the base flying speed is 0.05; a level past the list (Soul Speed V) uses the last number; the boost follows the harness on, off, to another level and another colour; the boost is never saved with the ghast; a ghast whose chunk unloads and loads again gets its boost back; a ghast taken to the Nether and back keeps its boost, as it does when it rides through a portal.
- `config`: a new suite for settings, each run on its own with config.yml put back afterwards. `/gs config speed-boost-percent` changes ghasts already flying; a list with five levels gives Soul Speed V the fifth number; a new enchantment keeps anvil-enchanted harnesses working, stops others and counts the new one; a bad list, an unknown enchantment and a misspelt setting are refused and leave the file alone; config.yml edited by hand applies on `/gs reload`; a YAML mistake is reported and the settings in use stay; `default` puts the shipped value back; `debug` logs each boost only when on; `anvil-enchanting false` is accepted.
- `commands`: a new suite for `/gs help`, `/gs info` from the console (names the enchantment and the boost per level), `/gs config` (lists every setting and explains one), the `/ghastspeed` alias and `/gs version` (names the installed version).
- `smoke`: a quick set of five scenarios (`boost-levels`, `boost-none`, `boost-harness-on-off`, `config-levels-change`, `info-console`).
- `tools/icon/make_icon.py`: draws the plugin icon (docs/ghastspeed-icon.svg and 512, 128 and 64 px PNGs).

### Fixed
- `boost-chunk-reload`: runs its ghast at its own spot, 512 blocks west of the other scenarios' spots, and force-loads and unloads only that spot. A force-loaded chunk also keeps the chunks up to 2 away loaded, and the spots are only 3 chunks apart, so the ghast's chunk never unloaded while other spots were force-loaded. The wait for the chunk to unload is now 90 s (was 180 s).
- Failed scenarios: the log lines in the results stop when the scenario finishes, so they no longer include lines from scenarios that ran after it.
