package com.exigentsol.ghastspeed;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * /gs config <setting> <value> (admins and the console): changes one setting in config.yml
 * and reloads. Only that setting's line changes; comments and every other line stay as they
 * are. A value the reload rejects (it warns about the setting) is put back, so the file never
 * keeps a value the plugin isn't using.
 */
final class ConfigCommand {

    /** What a value may contain: enough for every setting, and nothing YAML would read differently. */
    private static final Pattern WORD = Pattern.compile("[A-Za-z0-9_:#*.\\-/]+");
    private static final Pattern TRAILING_COMMENT = Pattern.compile("^(.*?)(\\s+#.*)?$");

    private final GhastSpeed plugin;

    ConfigCommand(GhastSpeed plugin) {
        this.plugin = plugin;
    }

    void run(CommandSender sender, String[] args) {
        if (args.length < 2) {
            for (String key : plugin.shippedConfig().getKeys(false)) {
                report(sender, key, false);
            }
            sender.sendMessage(Component.text("/gs config <setting> <value>: change a setting in config.yml and apply"
                    + " it. Use default as the value to put the default back.", NamedTextColor.GRAY));
            return;
        }
        String key = args[1].toLowerCase(Locale.ROOT);
        YamlConfiguration shipped = plugin.shippedConfig();
        if (args.length == 2) {
            if (!shipped.contains(key)) {
                throw new IllegalArgumentException(noSuchSetting(key, shipped));
            }
            report(sender, key, true);
            sender.sendMessage(Component.text("Change it with /gs config " + key + " <value>.", NamedTextColor.GRAY));
            return;
        }
        if (!shipped.contains(key) || shipped.isConfigurationSection(key)) {
            throw new IllegalArgumentException(noSuchSetting(key, shipped));
        }
        String raw = String.join(" ", List.of(args).subList(2, args.length)).trim();
        String value = raw.equalsIgnoreCase("default") ? yaml(shipped.get(key)) : yamlValue(shipped.get(key), raw);
        set(sender, key, value);
    }

    private void set(CommandSender sender, String key, String value) {
        File file = new File(plugin.getDataFolder(), "config.yml");
        String before;
        try {
            before = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            new YamlConfiguration().loadFromString(before);
        } catch (IOException e) {
            throw new IllegalArgumentException("config.yml couldn't be read (" + e.getMessage() + ").");
        } catch (InvalidConfigurationException e) {
            throw new IllegalArgumentException("config.yml has a mistake, so it was left alone: fix it, then /gs reload.");
        }
        YamlConfiguration loaded = plugin.loadedConfig();
        String old = loaded != null && loaded.contains(key) ? text(loaded.get(key)) : null;
        if (old != null && same(old, text(parse(value)))) {
            sender.sendMessage(Component.text(key + " is already " + old + ".", NamedTextColor.YELLOW));
            return;
        }
        Map<String, List<String>> explanations = ConfigUpgrade.explanations(plugin.shippedConfigText());
        String after = withValue(before, key, value, explanations.getOrDefault(key, List.of()));
        if (!file.canWrite()) {
            throw new IllegalArgumentException("config.yml can't be written (check its permissions), so " + key
                    + " wasn't changed.");
        }
        write(file, after);
        String problem = plugin.loadSettings();
        List<String> warnings = problem != null ? List.of(problem) : warningsFor(key);
        if (problem != null || !warnings.isEmpty()) {
            write(file, before);
            plugin.loadSettings();
            sender.sendMessage(Component.text(key + " wasn't changed:", NamedTextColor.RED));
            for (String w : warnings) {
                sender.sendMessage(Component.text("  " + w, NamedTextColor.RED));
            }
            return;
        }
        String was = old == null ? "not in config.yml" : "was " + old;
        sender.sendMessage(Component.text("Set " + key + " to " + text(parse(value)) + " (" + was
                + ") and applied it.", NamedTextColor.GREEN));
        for (String w : warnings) {
            sender.sendMessage(Component.text("  " + w, NamedTextColor.YELLOW));
        }
        plugin.getLogger().info(sender.getName() + " set " + key + " to " + value + " (" + was + ") with /gs config.");
    }

    private List<String> warningsFor(String key) {
        List<String> out = new ArrayList<>();
        for (String w : plugin.settings().warnings()) {
            if (w.startsWith(key + " ") || w.startsWith(key + ":")) {
                out.add(w);
            }
        }
        return out;
    }

    private void write(File file, String text) {
        try {
            Files.writeString(file.toPath(), text, StandardCharsets.UTF_8); // in place: owner and permissions stay
        } catch (IOException e) {
            throw new IllegalArgumentException("config.yml couldn't be written (" + e.getMessage() + ").");
        }
    }

    /** The YAML text for a value typed in game, checked against the setting's type (its default's). */
    static String yamlValue(Object def, String raw) {
        if (def instanceof Boolean) {
            return switch (raw.toLowerCase(Locale.ROOT)) {
                case "true", "on", "yes" -> "true";
                case "false", "off", "no" -> "false";
                default -> throw new IllegalArgumentException("Use true or false, not '" + raw + "'.");
            };
        }
        if (def instanceof Integer || def instanceof Long) {
            try {
                return Long.toString(Long.parseLong(raw));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Use a whole number, not '" + raw + "'.");
            }
        }
        if (def instanceof Number) {
            try {
                return Double.toString(Double.parseDouble(raw));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Use a number, not '" + raw + "'.");
            }
        }
        if (def instanceof List<?>) {
            String inner = raw.startsWith("[") && raw.endsWith("]") ? raw.substring(1, raw.length() - 1) : raw;
            List<String> items = new ArrayList<>();
            for (String part : inner.split("[,\\s]+")) {
                if (part.isEmpty() || part.equalsIgnoreCase("none")) {
                    continue;
                }
                items.add(word(part));
            }
            return "[" + String.join(", ", items) + "]";
        }
        return word(raw);
    }

    private static String word(String s) {
        if (!WORD.matcher(s).matches()) {
            throw new IllegalArgumentException("'" + s + "' can't be set from here (only letters, digits and _ : # * . - /);"
                    + " edit config.yml instead, then /gs reload.");
        }
        return s;
    }

    /** A default as YAML text. */
    static String yaml(Object def) {
        if (def instanceof List<?> list) {
            List<String> items = new ArrayList<>();
            for (Object o : list) {
                items.add(String.valueOf(o));
            }
            return "[" + String.join(", ", items) + "]";
        }
        return String.valueOf(def);
    }

    private static Object parse(String yamlValue) {
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.loadFromString("v: " + yamlValue);
        } catch (InvalidConfigurationException e) {
            return yamlValue;
        }
        return y.get("v");
    }

    /**
     * config.yml's text with this setting's line set to the value: a comment at the end of the
     * line stays, a block list under it (lines starting with a space or "-") is replaced, and a
     * setting not in the file is added at the end with its explanation. Line endings stay.
     */
    static String withValue(String text, String key, String value, List<String> explanation) {
        String nl = text.contains("\r\n") ? "\r\n" : "\n";
        List<String> lines = new ArrayList<>(List.of(text.replace("\r\n", "\n").split("\n", -1)));
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (!line.startsWith(key + ":")) {
                continue;
            }
            Matcher m = TRAILING_COMMENT.matcher(line.substring(key.length() + 1));
            String comment = m.matches() && m.group(2) != null ? m.group(2) : "";
            if (m.matches() && m.group(1).isBlank()) { // a block list (or nothing) under it
                while (i + 1 < lines.size() && !lines.get(i + 1).isEmpty()
                        && (lines.get(i + 1).startsWith(" ") || lines.get(i + 1).startsWith("\t")
                        || lines.get(i + 1).startsWith("-"))) {
                    lines.remove(i + 1);
                }
            }
            lines.set(i, key + ": " + value + comment);
            return String.join(nl, lines);
        }
        StringBuilder out = new StringBuilder(text.replace("\r\n", "\n"));
        if (out.length() > 0 && out.charAt(out.length() - 1) != '\n') {
            out.append('\n');
        }
        out.append('\n');
        for (String e : explanation) {
            out.append(e.isEmpty() ? "#" : "# " + e).append('\n');
        }
        out.append(key).append(": ").append(value).append('\n');
        return out.toString().replace("\n", nl);
    }

    /** Tab completion after /gs config. */
    List<String> suggest(String[] args) {
        YamlConfiguration shipped = plugin.shippedConfig();
        List<String> out = new ArrayList<>();
        if (args.length == 2) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            for (String key : shipped.getKeys(false)) {
                if (key.startsWith(prefix) && !shipped.isConfigurationSection(key)) {
                    out.add(key);
                }
            }
        } else if (args.length == 3) {
            String key = args[1].toLowerCase(Locale.ROOT);
            Object def = shipped.get(key);
            List<String> options = new ArrayList<>();
            if (def instanceof Boolean) {
                options.addAll(List.of("true", "false"));
            }
            YamlConfiguration loaded = plugin.loadedConfig();
            if (def != null && !(def instanceof Boolean) && loaded != null && loaded.contains(key)) {
                options.add(yaml(loaded.get(key)).replace(" ", ""));
            }
            if (def != null) {
                options.add("default");
            }
            String prefix = args[2].toLowerCase(Locale.ROOT);
            for (String o : options) {
                if (o.toLowerCase(Locale.ROOT).startsWith(prefix) && !out.contains(o)) {
                    out.add(o);
                }
            }
        }
        return out;
    }

    private static String noSuchSetting(String key, YamlConfiguration shipped) {
        String near = closest(key, shipped.getKeys(false));
        return "No setting named '" + key + "'" + (near == null ? "." : "; did you mean " + near + "?");
    }

    /** One setting: its value (and default), and with detail its explanation from the shipped config.yml. */
    private void report(CommandSender sender, String key, boolean detail) {
        YamlConfiguration loaded = plugin.loadedConfig();
        Object def = plugin.shippedConfig().get(key);
        Object value = loaded != null && loaded.contains(key) ? loaded.get(key) : def;
        boolean isDefault = def != null && same(text(value), text(def));
        sender.sendMessage(Component.text(key + ": ", NamedTextColor.AQUA)
                .append(Component.text(text(value), NamedTextColor.WHITE))
                .append(Component.text(isDefault ? " (default)" : " (default " + text(def) + ")", NamedTextColor.GRAY)));
        if (detail) {
            for (String line : ConfigUpgrade.explanations(plugin.shippedConfigText()).getOrDefault(key, List.of())) {
                sender.sendMessage(Component.text("  " + line, NamedTextColor.GRAY));
            }
        }
    }

    /** A setting's value as one line: lists as [a, b]. */
    static String text(Object value) {
        if (value instanceof List<?> list) {
            List<String> parts = new ArrayList<>();
            for (Object o : list) {
                parts.add(String.valueOf(o));
            }
            return "[" + String.join(", ", parts) + "]";
        }
        return String.valueOf(value);
    }

    /** Equal ignoring case, and 4 equals 4.0. */
    static boolean same(String a, String b) {
        if (a.equalsIgnoreCase(b)) {
            return true;
        }
        try {
            return Double.parseDouble(a) == Double.parseDouble(b);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** The name in names closest to this one, if it's close enough to be a likely typo. */
    static String closest(String name, Iterable<String> names) {
        String best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (String candidate : names) {
            int d = distance(name.toLowerCase(Locale.ROOT), candidate.toLowerCase(Locale.ROOT));
            if (d < bestDistance) {
                best = candidate;
                bestDistance = d;
            }
        }
        return bestDistance <= Math.max(2, name.length() / 4) ? best : null;
    }

    /** Edit distance (insertions, deletions and substitutions). */
    private static int distance(String a, String b) {
        int[] previous = new int[b.length() + 1];
        int[] row = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            row[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                row[j] = Math.min(Math.min(row[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
            }
            int[] swap = previous;
            previous = row;
            row = swap;
        }
        return previous[b.length()];
    }
}
