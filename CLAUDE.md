# GhastSpeed: notes for Claude

## Project

- GhastSpeed is a Paper plugin by Exigent Solutions. Repo: github.com/mhardin18/ghastSpeed (clone over SSH). Package: com.exigentsol.ghastspeed.
- The build layout matches the sibling project CopperGolemClerk (~/claude/copperGolemsClerk). Do not edit that repo from here.
- bStats and the shadow jar (which CGC has) are not set up yet. Add them when the plugin is registered on bstats.org: shadow plugin com.gradleup.shadow, relocate org.bstats into com.exigentsol.ghastspeed.bstats.

## Branching and PRs

- Every feature goes on its own branch cut from `release/<next minor>.0`. Create that branch from main if it is missing.
- The PR targets the release branch, never main. Stacked PRs also target the release branch, never the PR below. After merging, check that every head actually landed.
- The version bump and the CHANGELOG date go on the release branch. To release, open a PR release/X.Y.0 to main and tag after it is merged.
- Patch branches release/X.Y.Z only when the user says so.
- The user merges PRs. Claude opens them. .github/CODEOWNERS is @mhardin18.

## Docs

- Update README and CHANGELOG in the same PR as the change.
- Changes to developer tools under tools/ (once it exists) go in tools/CHANGELOG.md, not CHANGELOG.md.
- No nested numbered lists (GitHub renders them as i, ii, iii). Use indented `- **1.**` bullets if sub-items are needed.

## Testing

- Claude may run unit tests (`./gradlew build`, `./gradlew test`).
- Claude never runs in-game, perf or soak tests, and never starts or stops the server for testing. Give the user ONE copy-paste line, `cd /abs/dir && /abs/script`, whose output lands at a fixed absolute path that Claude then reads.

## pluginDev test server

- Dir /opt/minecraft/pluginDev, unit mcd.service, game port 29001, RCON 29005 (credentials in /etc/minecraft/mcd.env).
- `./gradlew deploy` copies the jar in (works while the server is stopped). Then `sudo -n systemctl restart mcd`.
- In-game testing happens only on pluginDev. Keep mcd stopped when not actively in use: `sudo -n systemctl stop mcd`.
- pluginDev also runs CopperGolemClerk.

## Production servers

- Survival (mcs, /opt/minecraft/survival) and creative (mcc).
- Never copy jars there unless the user explicitly asks.
- Before restarting survival, always broadcast in game and wait 30 s, even if only the user (player Mogwai18) is online.
