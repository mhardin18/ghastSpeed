#!/usr/bin/env python3
"""In-game scenario tests for GhastSpeed, run against pluginDev over RCON.

Scenarios that only touch their own ghasts run in parallel; those that change settings
(config, reload) run one at a time afterwards, and config.yml is put back after each.
Any error or exception in the server log while a scenario runs fails it.

    python3 -I tools/itest/run.py                 # everything except manual scenarios (a few minutes)
    python3 -I tools/itest/run.py smoke           # a quick sanity check (SMOKE below)
    python3 -I tools/itest/run.py boost config    # suites or scenario names (substring match)
    python3 -I tools/itest/run.py --list          # also with smoke / names: what would run
    python3 -I tools/itest/run.py --keep          # leave the ghasts in place to inspect

Suites: boost, armor, config, commands.
"""
import os
import signal
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arena  # noqa: E402
import results as saved  # noqa: E402
import suite_armor  # noqa: E402,F401
import suite_boost  # noqa: E402,F401
import suite_commands  # noqa: E402,F401
import suite_config  # noqa: E402,F401
from rcon import from_properties  # noqa: E402

POLL = 2
FLAGS = ("--list", "--keep")
# One or two scenarios per feature, all quick.
SMOKE = ["boost-levels", "boost-none", "boost-harness-on-off", "armor-values", "config-levels-change", "info-console"]


def select(argv):
    words = [a for a in argv if not a.startswith("--")]
    smoke = set()
    if "smoke" in words:
        words.remove("smoke")
        smoke = set(SMOKE)
    picked = []
    for i, s in enumerate(arena.SCENARIOS):
        named = any(w == s["suite"] or w in s["name"] for w in words)
        everything = not words and not smoke
        if s["manual"] and not named:
            continue
        if s["name"] in smoke or named or everything:
            picked.append((i, s))
    return picked


def check_args(argv):
    bad = [a for a in argv if a.startswith("-") and a not in FLAGS]
    if bad:
        return f"unknown option(s): {' '.join(bad)}. Options: {', '.join(FLAGS)}."
    names = {s["name"] for s in arena.SCENARIOS}
    missing = [n for n in SMOKE if n not in names]
    if missing:
        return f"SMOKE names scenarios that don't exist: {', '.join(missing)}"
    return None


def unexpected_errors(lines, allowed):
    return [l for l in lines if ("ERROR" in l or "Exception" in l or "SEVERE" in l)
            and not any(k in l for k in arena.KNOWN_HARMLESS + tuple(allowed))]


def run_batch(r, log, batch, keep, results):
    """Set up a batch of scenarios, poll until each passes or times out."""
    cells, checks, done, last = {}, {}, {}, None
    for i, s in batch:
        cells[i] = arena.Cell(r, i, log, s["name"])
        cells[i].forceload(True)
    time.sleep(1)
    try:
        for i, s in batch:
            c = cells[i]
            c.clear()
            c.started, c.log_start = time.time(), log.size()
            try:
                checks[i] = s["build"](c)
            except arena.Skip as e:
                done[i] = ("SKIP", 0, [(True, str(e))])
            except Exception as e:  # a broken setup fails that scenario, not the whole run
                done[i] = ("FAIL", c.elapsed(), [(False, f"setup failed: {e}")])
        while len(done) < len(batch):
            results.update({i: (cells[i], d) for i, d in done.items()})
            time.sleep(POLL)
            for i, s in batch:
                if i in done:
                    continue
                c = cells[i]
                try:
                    outcome = checks[i]()
                except Exception as e:
                    outcome = [(False, f"check failed: {type(e).__name__}: {e}")]
                errors = unexpected_errors(c.log_lines(), s["allow_errors"])
                was_done = i in done
                if errors:
                    done[i] = ("FAIL", c.elapsed(), outcome + [(False, f"server error during the scenario: {errors[0][:200]}")])
                elif all(ok for ok, _ in outcome):
                    done[i] = ("PASS", c.elapsed(), outcome)
                elif c.elapsed() > s["timeout"]:
                    done[i] = ("FAIL", c.elapsed(), outcome)
                if i in done and not was_done:
                    c.finish()
            left = [s["name"] for i, s in batch if i not in done]
            if left and len(left) != last:
                print(f"  {len(batch) - len(left)}/{len(batch)} finished; waiting on {', '.join(left)}", flush=True)
                last = len(left)
    finally:
        if not keep:
            for c in cells.values():
                c.clear()
                c.forceload(False)
    return cells, done


def put_back(text):
    """Write config.yml back if a scenario changed it. True if it was."""
    if open(arena.CONFIG).read() != text:
        with open(arena.CONFIG, "w") as f:
            f.write(text)
        return True
    return False


def main(argv):
    problem = check_args(argv)
    if problem:
        print(problem)
        return 2
    signal.signal(signal.SIGTERM, lambda *_: (_ for _ in ()).throw(KeyboardInterrupt()))
    if "--list" in argv:
        for _, s in select([a for a in argv if a != "--list"]):
            flag = " (manual)" if s["manual"] else " (alone)" if s["alone"] else ""
            print(f"{s['suite']:9} {s['name']:28} {s['timeout']:>4}s  {s['description']}{flag}")
        return 0
    keep = "--keep" in argv
    record = saved.Recorder(argv, arena.SERVER)
    chosen = select(argv)
    if not chosen:
        print("no scenarios match", argv)
        record.finish("finished", [], 0)
        return 2
    if not os.path.isfile(arena.CONFIG):
        print(f"{arena.CONFIG} doesn't exist: is GhastSpeed installed on pluginDev?")
        record.finish("finished", [], 0)
        return 2

    r = from_properties(os.path.join(arena.SERVER, "server.properties"))
    log = arena.Log(os.path.join(arena.SERVER, "logs/latest.log"))
    config_as_found = open(arena.CONFIG).read()
    baseline = config_as_found  # each config scenario starts from pluginDev's own config.yml
    r.cmd("gs reload")

    parallel = [(i, s) for i, s in chosen if not s["alone"]]
    alone = [(i, s) for i, s in chosen if s["alone"]]
    results = {}
    started = time.time()
    interrupted = False
    try:
        try:
            if parallel:
                print(f"Running {len(parallel)} scenario(s) in parallel at x={arena.X0}, y={arena.Y} ...")
                cells, done = run_batch(r, log, parallel, keep, results)
                results.update({i: (cells[i], d) for i, d in done.items()})
            for i, s in alone:
                print(f"Running {s['name']} on its own ...")
                try:
                    cells, done = run_batch(r, log, [(i, s)], keep, results)
                    results.update({i: (cells[i], d) for i, d in done.items()})
                finally:
                    if put_back(baseline):
                        r.cmd("gs reload")
        finally:
            r.cmd("gs reload")
    except KeyboardInterrupt:
        interrupted = True
        print("\nStopped: reporting the scenarios that finished.")

    print()
    failed = 0
    entries = []
    for i, s in chosen:
        if i not in results:
            entries.append({"name": s["name"], "suite": s["suite"], "status": "NOT RUN", "seconds": 0,
                            "description": s["description"], "checks": [], "log": []})
            continue
        cell, (status, elapsed, checks) = results[i]
        print(f"{status}  {s['suite']:9} {s['name']:28} {elapsed:5.0f}s  {s['description']}")
        near = []
        if status == "SKIP":
            print(f"        {checks[0][1]}")
        if status == "FAIL":
            failed += 1
            for ok, text in checks:
                print(f"        {'ok ' if ok else 'BAD'} {text}")
            near = [l[l.find("]: ") + 3:][:170] for l in cell.plugin_lines()][-8:]
            for l in near:
                print("        log:", l)
        entries.append({"name": s["name"], "suite": s["suite"], "status": status, "seconds": round(elapsed),
                        "description": s["description"], "checks": [{"ok": bool(ok), "text": text} for ok, text in checks],
                        "log": near})
    minutes = (time.time() - started) / 60
    ran = [e for e in entries if e["status"] != "NOT RUN"]
    skipped = sum(1 for e in ran if e["status"] == "SKIP")
    print(f"\n{len(ran) - failed - skipped}/{len(ran) - skipped} passed, {skipped} skipped, in {minutes:.1f} min"
          + ("  (ghasts kept)" if keep else "")
          + (f"; stopped with {len(entries) - len(ran)} not run" if interrupted else ""))
    print(f"Results saved in {record.dir}")
    record.finish("interrupted" if interrupted else "finished", entries, minutes)
    return 1 if failed or interrupted else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
