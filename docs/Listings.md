# Store listings: Hangar and Modrinth

Everything needed to fill in the GhastSpeed project pages and the first upload. Check every category, tag and game version against what each site offers on the day, because the lists change.

## Shared text

Summary (145 characters, fits Modrinth's 256 and Hangar's short description):

> An enchanted harness (Soul Speed by default) makes the happy ghast wearing it fly faster. Boost per level is configurable, with anvil enchanting.

- Name: GhastSpeed
- Author: Exigent Solutions (account mhardin18)
- License: GPL-3.0 (the LICENSE file)
- Source: https://github.com/mhardin18/ghastSpeed (must be public at release)
- Issues: https://github.com/mhardin18/ghastSpeed/issues
- Wiki or docs: the README, https://github.com/mhardin18/ghastSpeed#readme
- Usage statistics: https://bstats.org/plugin/bukkit/GhastSpeed/35948 (plugin id 35948; open it once to confirm the name in the URL, since bStats only needs the id)

## Hangar

- Project name: GhastSpeed (same as the plugin and as CopperGolemClerk's CamelCase style)
- URL: https://hangar.papermc.io/mhardin18/GhastSpeed
- Category: Gameplay. Hangar allows one category; Misc is the fallback.
- Tags and platform: Paper only
- License: GPL-3.0 (choose it from the list, or enter it as custom if missing)
- Links: Source, Issues and Wiki as above
- Description: the summary above
- Main page: paste docs/FullDescription.md
- Avatar: see Icon and gallery

## Modrinth

- Project name: GhastSpeed
- Slug: `ghastspeed`. It matches the plugin name, the command, the repo and the Hangar name, and a single brand word needs no hyphen. CopperGolemClerk uses `copper-golem-clerk` only because its name is three words.
- URL: https://modrinth.com/plugin/ghastspeed
- Project type: Plugin
- Categories: Transportation, Game Mechanics, Mobs. Pick up to three. Equipment is a fair alternative to Mobs.
- Environment: server side required, client side unsupported (clients need nothing)
- Loaders: Paper. Purpur may be ticked, since it runs Paper plugins (untested). Do not tick Folia.
- License: GPL-3.0 (the docs say GPL-3.0 with no "or later", so pick "GNU General Public License v3.0 only", or change the docs if you mean "or later")
- Links: Source, Issues and Wiki as above. Discord and donation: leave empty.
- Summary: the summary above
- Description: paste docs/FullDescription.md (Modrinth renders Markdown)
- Icon: see Icon and gallery

## Page body

Paste docs/FullDescription.md on both sites. Lines to check for 1.0.0:

- "Requirements" lists Paper 26.1.2 or newer (26.1, 26.2 or 26.3). Still right if you tested nothing newer; update it if 26.4 is out and tested.
- "Licence" is spelled the British way while the README says "License". Change it only if you want it consistent.
- There are no version numbers in the file, so nothing else needs a bump.
- Optional after release: add the Hangar and Modrinth links to the "Source and issues" section.
- Neither site needs the "Building" section; FullDescription.md has none.

## Icon and gallery

The icon is a happy ghast wearing a harness with its goggles down, inside a round gauge face with a metal rim. The dial runs from blue through yellow (at level I) to red (at III), with a white slider at III.

- Modrinth icon and Hangar avatar: upload `docs/ghastspeed-icon-512.png`.
- To change the icon, edit `tools/icon/make_icon.py` and run `python3 -I tools/icon/make_icon.py`. It rewrites `docs/ghastspeed-icon.svg` and the three PNGs (512, 128 and 64 px).
- Gallery (optional): a screenshot of a ghast with a harness in flight, and one of `/gs info`. Modrinth takes a title and description for each image.

## First version upload

- Version number: 1.0.0
- Version name: GhastSpeed 1.0.0
- Channel and type: Release
- File: GhastSpeed-1.0.0.jar (the jar from `./gradlew build`, in build/libs)
- Platform: Paper
- Game versions: 26.1.2, 26.2 and 26.3. Check which exact patch versions each site lists (for example 26.1, 26.1.1, 26.2.x, 26.3.x) and tick every one the plugin supports (Paper 26.1.2 or newer).
- Java: 25 (Modrinth has no field for it; the page body says it)
- Dependencies: none (bStats is bundled in the jar)
- Hangar: the version page may also ask for a platform version range; use 26.1.2 and newer.

Changelog text for 1.0.0:

```
First release.

- An enchantment on a happy ghast's harness makes the ghast fly faster, ridden or not. The default enchantment is Soul Speed. Any enchantment works, including one from a datapack.
- The boost is set per level with `speed-boost-percent` (default 25%, 50%, 75%).
- Players can put the enchantment on a harness in an anvil, with an enchanted book or by combining two harnesses. Level rules and experience cost follow vanilla. A harness enchanted this way keeps working if the enchantment setting is changed later.
- The boost is not saved with the ghast, so removing the plugin leaves every ghast at normal speed.
- Commands: /ghastspeed (or /gs) with info, config, reload, version and help. Settings can be changed in game.
- Permissions: ghastspeed.enchant and ghastspeed.info (everyone), ghastspeed.admin (op).
- Optional update check against GitHub releases (turn it off with update-check: false). Nothing is downloaded.
- Anonymous usage statistics on bStats. Opt out in plugins/bStats/config.yml.

Needs Paper 26.1.2 or newer and Java 25. Server side only.
```

## Compatibility notes for the pages

- Paper and forks that run Paper plugins. It uses the Paper API, so Spigot and Bukkit are not supported.
- Purpur: should work, not tested.
- Folia: not tested or declared.
- Clients need no mod or resource pack.

## Release day checklist

- Test on the survival server for a few days, then set `version = "1.0.0"` in build.gradle.kts and move the CHANGELOG heading from 0.1.0 (in progress) to 1.0.0 with the date.
- Run `./gradlew build` and check build/libs/GhastSpeed-1.0.0.jar.
- Merge to main, then tag `v1.0.0-paper26.1` (the update check reads this tag format).
- Make the GitHub repo public before the release, so the update check and the source links work.
- Create the GitHub release for that tag, attach the jar and paste the changelog text.
- Create the Hangar project and upload version 1.0.0.
- Create the Modrinth project and upload version 1.0.0. New Modrinth projects go through a review before they are public.
- Upload docs/ghastspeed-icon-512.png as the Modrinth icon and Hangar avatar.
- Add the Hangar and Modrinth links to README.md (and optionally FullDescription.md).
- Open the bStats page once to confirm it shows GhastSpeed.
