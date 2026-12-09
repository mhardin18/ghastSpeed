package com.exigentsol.ghastspeed;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Every setting is documented, so a new one can't ship half-done: a setting the code reads must
 * be in config.yml (that's what adds it to servers' configs on upgrade, see ConfigUpgrade), with
 * its own comment right above it, and in the README and CHANGELOG.md.
 */
class ConfigDocsTest {

    private static final Pattern KEY = Pattern.compile("(?m)^([a-z][a-z0-9-]*):");
    private static final Pattern READ = Pattern.compile("config\\.(?:get|is)\\w*\\(\"([a-z][a-z0-9-]*)\"");

    @Test
    void everySettingIsDocumented() throws Exception {
        String config = Files.readString(Path.of("src/main/resources/config.yml"));
        Set<String> keys = new LinkedHashSet<>();
        Matcher m = KEY.matcher(config);
        while (m.find()) {
            keys.add(m.group(1));
        }
        Set<String> read = new LinkedHashSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher r = READ.matcher(Files.readString(file));
                while (r.find()) {
                    read.add(r.group(1));
                }
            }
        }
        assertTrue(!read.isEmpty(), "found no settings in the code");
        assertTrue(keys.containsAll(read), "read by the code but not in config.yml: " + minus(read, keys));
        List<String> lines = List.of(config.split("\n"));
        String readme = Files.readString(Path.of("README.md"));
        String changelog = Files.readString(Path.of("CHANGELOG.md"));
        for (String key : keys) {
            int at = lines.indexOf(lines.stream().filter(l -> l.startsWith(key + ":")).findFirst().orElseThrow());
            assertTrue(at > 0 && lines.get(at - 1).startsWith("#"), key + " has no comment right above it in config.yml");
            assertTrue(readme.contains("`" + key + "`"), key + " isn't in README.md");
            assertTrue(changelog.contains("`" + key + "`"), key + " isn't in CHANGELOG.md");
        }
    }

    private static Set<String> minus(Set<String> a, Set<String> b) {
        Set<String> out = new LinkedHashSet<>(a);
        out.removeAll(b);
        return out;
    }
}
