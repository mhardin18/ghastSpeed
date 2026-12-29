# In-game scenario tests

This README is the one place the test instructions live. Change it in the same PR as
anything that changes how tests are run, chosen or reported (`run.py`, `run-tests.sh`,
`results.py`, `arena.py`, suites, timings).

## What the tests are

`run.py` tests GhastSpeed on the pluginDev server over RCON.

- Each scenario gets its own spot in the sky at x=-1500, y=200. Spots are 48 blocks apart
  along z. This is away from CopperGolemClerk's test area at x=-500, so the two projects'
  tests don't touch each other's blocks or mobs.
  - `boost-chunk-reload` uses its own spot 512 blocks west, because a force-loaded chunk
    keeps its neighbours up to 2 chunks away loaded.
- Chunks are force-loaded, so no player needs to be nearby.
- The runner summons happy ghasts with `NoAI` (they stay put; the plugin doesn't need their
  AI) and an endless hidden Luck effect. Paper keeps a mob with an effect fully active, as
  it would with a player close by.
- Ghasts wear a harness given with `item replace`, for example a Soul Speed III harness.
- Checks read the ghast's `flying_speed` attribute with `attribute ... get`. A happy ghast's
  base speed is 0.05, so Soul Speed I (+25%) reads 0.0625.
- A scenario passes when all its checks pass. It fails when its time runs out first.
- Afterwards the runner removes the ghasts and the force-loads.

```
python3 -I tools/itest/run.py                  # everything except manual scenarios
python3 -I tools/itest/run.py smoke            # a quick sanity check
python3 -I tools/itest/run.py boost config     # suites or scenario names (substring match)
python3 -I tools/itest/run.py --list           # what each scenario checks (also with smoke or names)
python3 -I tools/itest/run.py --keep           # leave the ghasts in place to inspect
```

Scenarios that only touch their own ghasts run in parallel. Scenarios marked "(alone)" in
`--list` change settings, so they run one at a time afterwards.

## Running tests yourself

`tools/itest/run-tests.sh` does the whole job in one command:

1. Builds the plugin from the checkout it's in (`./gradlew build`).
2. Deploys it to pluginDev (`./gradlew deploy`).
3. Starts the server, or restarts it onto the new jar if it was running, and waits until it
   answers RCON (up to 5 minutes).
4. Runs the tests.
5. Stops the server again if it was stopped before.

The last line it prints says where the results were saved.

```
tools/itest/run-tests.sh smoke               # under a minute: one or two scenarios per feature
tools/itest/run-tests.sh full                # everything except manual scenarios, a few minutes
tools/itest/run-tests.sh boost config        # suites or scenario names (any part of a name matches)
tools/itest/run-tests.sh --no-deploy smoke   # test the jar pluginDev already has
```

The one-line form to hand to someone:

```
cd /home/mhardin/claude/ghastSpeed && /home/mhardin/claude/ghastSpeed/tools/itest/run-tests.sh full
```

It needs the `minecraft` group (to deploy and read pluginDev's RCON password) and
passwordless `sudo systemctl start|restart|stop mcd`. mcd allows 3 starts per 10 minutes, so
if it says it couldn't start or restart, wait and retry.

To keep a run going after you log out:

```
nohup tools/itest/run-tests.sh full >/dev/null 2>&1 &
```

The run still writes its results folder, so read the output there.

### run.py options

- `--list`: print the scenarios that would run (suite, name, timeout, description) and stop.
  Works with `smoke` and names. It touches nothing.
- `--keep`: leave the ghasts and force-loads in place at the end, to inspect them in game.
- `smoke`: run the scenarios in `SMOKE` in `run.py`.
- Any other word is a suite name or part of a scenario name. Manual scenarios run only when
  named. There are none at the moment.
- Unknown `--options` are refused.

## Results

Every run saves its results in `~/claude/itest-results/ghastspeed/<date>-<time>-<what>/`
(set `ITEST_RESULTS` to change the folder). This is separate from CopperGolemClerk's
`~/claude/itest-results/latest`. The folder holds:

- `output.txt`: everything `run.py` printed, as it printed it. Each line starts with the date and time, for example `[2026-12-12 01:23:45]`; `results.unstamp(line)` removes it.
- `summary.json`: the run in one file.
  - `status`: `running` while it goes on, then `finished`, or `interrupted` if it was
    stopped part way.
  - `started`, `finished`, `minutes` and `args`.
  - `git`: branch, short commit and whether tracked files had uncommitted changes.
  - `plugin_jar`: the file name and sha256 of the GhastSpeed jar on pluginDev.
  - `paper`: the Paper version from the server log.
  - `totals`: a count per status (PASS, FAIL, SKIP, NOT RUN).
  - `scenarios`: each with `name`, `suite`, `status`, `seconds`, `description` and
    `checks` (`ok` and `text`). A failed scenario also has `log`: the plugin's log lines
    from while it ran, stopping when the scenario finished (not lines from scenarios that
    ran after it).

`~/claude/itest-results/ghastspeed/latest` points at the newest run's folder, so
`~/claude/itest-results/ghastspeed/latest/summary.json` is the file to read first.

## Suites

| Suite | Scenarios | What it covers |
| --- | --- | --- |
| `boost` | 7 | The speed a harness gives: Soul Speed I to III, nothing without the enchantment, a level past the list, putting the harness on and off, that the boost is never saved with the ghast, that a ghast whose chunk unloads and loads again gets its boost back, and that a ghast taken to the Nether and back (a portal ride) keeps its boost |
| `config` | 9 | `/gs config` and config.yml: changing the boost list, more levels than three, changing the enchantment, refusing bad values, editing the file and `/gs reload`, a YAML mistake, `default`, the `debug` log lines, and `anvil-enchanting` |
| `armor` | 5 | Armor from plating: 11 with Soul Speed 3 also working, 0 when the harness is taken off, 5 with iron; an arrow doing less damage with diamond plating; a crafter dyeing a plated Soul Speed harness red and keeping both; a hit wearing the plating by a quarter of its damage and a fall not; worn-out plating breaking off while the harness and Soul Speed stay |
| `commands` | 5 | `/gs help`, `/gs info` from the console, `/gs config` listing and explaining settings, the `/ghastspeed` alias, and `/gs version` naming the installed version |

Run `python3 -I tools/itest/run.py --list` for every scenario with its timeout and what it
checks.

### How config scenarios work

A scenario that changes settings is marked `alone`. `run.py` runs those one at a time after
the parallel ones. Before each, config.yml is the file pluginDev had when the run started.
After each, `run.py` writes that file back if the scenario changed it and runs `/gs reload`.
At the very end it reloads once more. So pluginDev's own config.yml is left as you had it.

### Errors in the server log

While a scenario runs, any line in the server log with `ERROR`, `Exception` or `SEVERE` fails
that scenario. Two lists excuse lines:

- `KNOWN_HARMLESS` in `arena.py` holds log lines that look like errors but aren't the
  plugin's fault. It is empty now.
- `allow_errors=(...)` on one scenario lists errors that scenario expects.

## Adding a scenario

Put it in the suite file that fits (`suite_boost.py`, `suite_config.py`,
`suite_commands.py`, `suite_armor.py`). A new suite is a new `suite_<name>.py` that `run.py` imports (add it to
the imports and the "Suites" line at the top of `run.py`, and to the table above).

A scenario is a function decorated with `@scenario`. It gets a `Cell` (its own spot), sets
up, and returns a `check()` function. `run.py` calls `check()` every 2 seconds until all
its checks pass or the timeout runs out. `check()` returns a list of `(ok, text)`.

```python
@scenario("boost-levels", "boost", 30, "Soul Speed I, II and III harnesses give +25%, +50% and +75%")
def boost_levels(c):
    ghasts = [(level, c.ghast(harness(soul_speed=level))) for level in (1, 2, 3)]
    return lambda: [speed_is(c, sel, 25 * level, f"Soul Speed {level}") for level, sel in ghasts]
```

The arguments are the name, the suite, the timeout in seconds and a one-line description.
Options: `alone=True` for anything that changes settings or reloads, `manual=True` for a
scenario that needs a person (it runs only when named), `allow_errors=(...)` for expected
log errors.

Helpers in `arena.py`:

- `c.ghast(harness=None)`: summon a happy ghast and return a selector for it. Pass a
  harness item to equip it.
- `c.ghast_spot(n)`: the x, y, z where the scenario's ghast number `n` (0, 1, ...) is
  summoned. Use it to find a ghast's chunk for `forceload`.
- `c.cleanup`: a list of extra commands that run when the scenario's spot is cleared. Add
  to it for anything the scenario did outside its spot, such as a force-load in the Nether
  (`c.cleanup.append("execute in minecraft:the_nether run forceload remove ...")`).
- `c.equip(sel, item)` and `c.unequip(sel)`: change the ghast's body slot.
- `c.armor(sel)`: the ghast's armor attribute now.
- `c.speed(sel)`: the flying speed now, with every modifier. `c.base(sel)` is the base value.
- `c.run(command)`: run an RCON command and raise if the reply looks like a failure.
  `c.r.cmd(command)` runs it and returns the reply as it is.
- `harness(color="white", remembered=None, **enchantments)`: a harness item for commands,
  for example `harness(soul_speed=3)` or `harness(color="red", swift_sneak=1)`.
  `remembered="minecraft:soul_speed"` adds the mark the plugin's anvil leaves on a harness,
  as if the anvil had enchanted it.
- `harness(..., armor=None, durability=None, worn=0)`: `armor=11` adds that many armor points to the harness, `durability=528` makes the plating wear, and `worn` is the damage it already has.
- `speed_is(c, sel, percent, what)`: a check that the ghast flies at the base speed plus
  that boost in percent.
- `Steps(c)`: for a scenario that acts in stages. `.then(action, check)` runs the action,
  then waits for its check to pass before going to the next stage. Use `None` for a stage
  with no action. Results are labelled "step 2/3".
- `c.plugin_lines()`: the GhastSpeed lines in the server log since the scenario started.

If the scenario is a quick check of a core feature, add its name to `SMOKE` in `run.py`.
`run.py` refuses to start if `SMOKE` names a scenario that doesn't exist.

Update the Suites table and this README in the same PR.

## Manual checks with a player

The RCON tests have no player, so they can't test the anvil or riding. Check these by hand
on pluginDev (or a fresh world) after changes to the anvil, the harness handling or the
commands.

Anvil, with a player who has `ghastspeed.enchant`:

- A harness plus a Soul Speed book gives an enchanted harness, and it costs XP.
- Two Soul Speed II harnesses make one Soul Speed III harness.
- Renaming the harness in the same step works and changes the cost.
- A Mending book on a harness does nothing (no result).
- With `/gs config anvil-enchanting false`, the anvil gives no result.
- With `ghastspeed.enchant` taken away from the player, the anvil gives no result.
- After `/gs config enchantment swift_sneak`, a harness enchanted with Soul Speed in the
  anvil still boosts a ghast, and a Swift Sneak harness from the anvil does too.

Plating, with a player (use survival mode for the cost):

- Each horse armor gives its value. Equip the harness and run
  `/attribute @e[type=minecraft:happy_ghast,limit=1,sort=nearest] minecraft:armor get`.
- The tooltip shows "When equipped: +N Armor".
- Taking the result uses one horse armor and 5 levels.
- A name typed in the anvil is applied.
- Soul Speed first then armor, and armor first then Soul Speed, keep both.
- Iron then diamond gives 11, not 16.
- Dyeing in a crafting table keeps the armor and Soul Speed.
- Ordinary anvil jobs (repair, rename, a book on a tool) work as before.
- The armor survives a server restart and a chunk unload.
- The durability bar appears after hits.
- Plating a worn harness again with the same horse armor makes it unworn.
- A Soul Speed book on a worn harness keeps its wear.
- Two worn harnesses in a crafting grid give no result.

Riding:

- Put a boosted harness on a happy ghast and ride it. It feels faster than one with a plain
  harness. Taking the harness off, or swapping it for a plain one, slows it down at once.

`/gs info`:

- While riding a boosted ghast: it shows that ghast's boost.
- Looking at a ghast within 16 blocks: it shows that ghast's boost.
- Holding an enchanted harness, with no ghast ridden or in view: it shows what the harness
  would give.

## Unit tests

```
./gradlew build
```

This compiles the plugin and runs the unit tests. `run-tests.sh` runs it first and stops if
it fails, so a failing unit test means nothing is deployed or tested in game.
