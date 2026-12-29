"""commands: /gs help, info and config from the console."""
from arena import scenario


def _reply_has(c, command, *words):
    out = c.r.cmd(command)
    missing = [w for w in words if w.lower() not in out.lower()]
    return not missing, f"/{command} mentions {', '.join(words)}" + ("" if not missing else f" (missing {missing}; it said: {out[:200]})")


@scenario("help", "commands", 20, "/gs help lists info, config and reload")
def help_(c):
    return lambda: [_reply_has(c, "gs help", "/gs info", "/gs config", "/gs reload")]


@scenario("info-console", "commands", 20, "/gs info from the console names the enchantment and the boost per level")
def info_console(c):
    return lambda: [_reply_has(c, "gs info", "Soul Speed", "+25%", "+75%")]


@scenario("config-list", "commands", 20, "/gs config lists every setting; /gs config <setting> explains it")
def config_list(c):
    return lambda: [_reply_has(c, "gs config", "enchantment", "speed-boost-percent", "anvil-enchanting", "armor-points", "armor-durability", "armor-cost", "debug"),
                    _reply_has(c, "gs config speed-boost-percent", "level I", "(default)")]


@scenario("alias", "commands", 20, "/ghastspeed works as well as /gs")
def alias(c):
    return lambda: [_reply_has(c, "ghastspeed help", "/gs info")]


@scenario("version", "commands", 20, "/gs version names the installed version")
def version(c):
    return lambda: [_reply_has(c, "gs version", "GhastSpeed ", "on Minecraft")]
