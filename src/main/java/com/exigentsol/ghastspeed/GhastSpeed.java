package com.exigentsol.ghastspeed;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public class GhastSpeed extends JavaPlugin { // not final: MockBukkit subclasses it in unit tests

    static final String ADMIN = "ghastspeed.admin";
    static final String INFO = "ghastspeed.info";
    /** How far away a player can look at a happy ghast for /gs info. */
    static final int INFO_REACH = 16;

    private volatile Settings settings;
    private volatile YamlConfiguration loadedConfig;
    private HarnessBoost boost;
    private UpdateChecker updates;
    private HarnessAnvil anvil;
    private org.bstats.bukkit.Metrics usageStats;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        addMissingSettings();
        boost = new HarnessBoost(this);
        updates = new UpdateChecker(this);
        String problem = loadSettings();
        if (problem != null) {
            getLogger().warning(problem + " Using the default settings until it's fixed and /gs reload is run.");
            updates.configure(settings.updateCheck(), settings.updateCheckUrl());
        }
        getServer().getPluginManager().registerEvents(boost, this);
        anvil = new HarnessAnvil(this);
        getServer().getPluginManager().registerEvents(anvil, this);
        getServer().getPluginManager().registerEvents(new HarnessArmor(this), this);
        getServer().getPluginManager().registerEvents(updates, this);
        usageStats = UsageStats.start(this);
        registerCommand("ghastspeed", "GhastSpeed: enchanted harnesses make happy ghasts fly faster", List.of("gs"),
                new Command());
    }

    @Override
    public void onDisable() {
        if (boost != null) {
            boost.removeAll();
        }
        if (updates != null) {
            updates.stop();
        }
        if (usageStats != null) {
            usageStats.shutdown();
        }
    }

    Settings settings() {
        return settings;
    }

    HarnessBoost boost() {
        return boost;
    }

    HarnessAnvil anvil() {
        return anvil;
    }

    /** config.yml as last loaded successfully (null before the first good load). */
    YamlConfiguration loadedConfig() {
        return loadedConfig;
    }

    /** The config.yml in the jar, as text with \n line endings. */
    String shippedConfigText() {
        try (InputStream in = getResource("config.yml")) {
            return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (IOException e) {
            return "";
        }
    }

    YamlConfiguration shippedConfig() {
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.loadFromString(shippedConfigText());
        } catch (InvalidConfigurationException e) {
            throw new IllegalStateException("The config.yml in the jar is broken", e);
        }
        return y;
    }

    /**
     * Read config.yml and apply it to every loaded happy ghast. Returns a problem that kept the
     * file from being read (the previous settings stay), or null. Unusable values are logged.
     */
    String loadSettings() {
        File file = new File(getDataFolder(), "config.yml");
        YamlConfiguration config = new YamlConfiguration();
        String problem = null;
        try {
            config.load(file);
        } catch (IOException e) {
            problem = "config.yml couldn't be read (" + e.getMessage() + ").";
        } catch (InvalidConfigurationException e) {
            problem = "config.yml has a mistake: " + firstLine(e.getMessage());
        }
        if (problem != null) {
            if (settings == null) {
                settings = Settings.read(shippedConfig());
            }
            return problem;
        }
        loadedConfig = config;
        settings = Settings.read(config);
        for (String warning : settings.warnings()) {
            getLogger().warning(warning);
        }
        boost.refreshAll();
        updates.configure(settings.updateCheck(), settings.updateCheckUrl());
        return null;
    }

    private static String firstLine(String s) {
        if (s == null) {
            return "";
        }
        int nl = s.indexOf('\n');
        return nl < 0 ? s : s.substring(0, nl);
    }

    /** Add settings that are new in this version to an existing config.yml, with their explanations. */
    private void addMissingSettings() {
        File config = new File(getDataFolder(), "config.yml");
        if (!config.isFile()) {
            return;
        }
        try {
            String raw = Files.readString(config.toPath(), StandardCharsets.UTF_8);
            boolean crlf = raw.contains("\r\n");
            String current = crlf ? raw.replace("\r\n", "\n") : raw;
            try {
                new YamlConfiguration().loadFromString(current);
            } catch (InvalidConfigurationException e) {
                return; // loadSettings reports it; don't touch a file the owner is fixing
            }
            ConfigUpgrade.Result result = ConfigUpgrade.addMissing(current, shippedConfigText());
            if (!result.changed()) {
                return;
            }
            if (!Files.isWritable(config.toPath())) {
                getLogger().warning("config.yml can't be written (check its permissions), so it wasn't brought up to date;"
                        + " new settings use their defaults.");
                return;
            }
            File backup = backupFile();
            Files.copy(config.toPath(), backup.toPath());
            String text = crlf ? result.text().replace("\n", "\r\n") : result.text();
            Files.writeString(config.toPath(), text, StandardCharsets.UTF_8);
            if (!result.added().isEmpty()) {
                getLogger().info("Added new settings to config.yml, with their defaults and explanations: "
                        + String.join(", ", result.added()) + ".");
            }
            for (String key : result.removed()) {
                getLogger().info("Removed " + key + " from config.yml: it's no longer used ("
                        + ConfigUpgrade.RETIRED.get(key) + ").");
            }
            if (!result.explained().isEmpty()) {
                getLogger().info("Updated the explanation above " + String.join(", ", result.explained())
                        + " in config.yml. Their values are unchanged.");
            }
            getLogger().info("Your settings' values are unchanged; the old file is " + backup.getName() + ".");
        } catch (IOException e) {
            getLogger().warning("Couldn't bring config.yml up to date (" + e.getMessage() + "); new settings use their defaults.");
        }
    }

    private File backupFile() {
        String version = getPluginMeta().getVersion();
        File backup = new File(getDataFolder(), "config-before-" + version + ".yml");
        for (int i = 2; backup.exists(); i++) {
            backup = new File(getDataFolder(), "config-before-" + version + "-" + i + ".yml");
        }
        return backup;
    }

    /** /gs info: the ghast you ride or look at, else the harness in your hand. */
    void info(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Harnesses with ", NamedTextColor.AQUA)
                    .append(settings.enchantment().displayName(1).color(NamedTextColor.WHITE))
                    .append(Component.text(" speed up happy ghasts: " + levels() + ".", NamedTextColor.AQUA)));
            return;
        }
        HappyGhast ghast = player.getVehicle() instanceof HappyGhast riding ? riding : null;
        if (ghast == null) {
            Entity target = player.getTargetEntity(INFO_REACH);
            ghast = target instanceof HappyGhast looked ? looked : null;
        }
        if (ghast != null) {
            ghastInfo(player, ghast);
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (HarnessBoost.isHarness(hand)) {
            harnessInfo(player, hand, "This harness");
            return;
        }
        player.sendMessage(Component.text("Ride or look at a happy ghast, or hold a harness. Harnesses with ",
                NamedTextColor.YELLOW).append(settings.enchantment().displayName(1).color(NamedTextColor.WHITE))
                .append(Component.text(" make happy ghasts fly faster: " + levels() + ".", NamedTextColor.YELLOW)));
    }

    private void ghastInfo(Player player, HappyGhast ghast) {
        ItemStack harness = ghast.getEquipment().getItem(EquipmentSlot.BODY);
        if (!HarnessBoost.isHarness(harness)) {
            player.sendMessage(Component.text("This happy ghast has no harness.", NamedTextColor.YELLOW));
            return;
        }
        harnessInfo(player, harness, "Its harness");
        AttributeInstance speed = ghast.getAttribute(Attribute.FLYING_SPEED);
        if (speed != null) {
            double now = boost.currentPercent(ghast);
            player.sendMessage(Component.text(String.format(Locale.ROOT, "Flying speed %.4f (normal %.4f, boost %s).",
                    speed.getValue(), speed.getBaseValue(), now > 0 ? "+" + HarnessBoost.fmt(now) + "%" : "none"),
                    NamedTextColor.GRAY));
        }
    }

    private void harnessInfo(Player player, ItemStack harness, String what) {
        HarnessBoost.Boost b = boost.boostOf(harness);
        if (b.level() == 0) {
            player.sendMessage(Component.text(what + " has no ", NamedTextColor.YELLOW)
                    .append(settings.enchantment().displayName(1).color(NamedTextColor.WHITE))
                    .append(Component.text(settings.anvilEnchanting()
                            ? ". Put it on in an anvil with an enchanted book to fly faster: " + levels() + "."
                            : ".", NamedTextColor.YELLOW)));
            return;
        }
        player.sendMessage(Component.text(what + " has ", NamedTextColor.AQUA)
                .append(b.enchantment().displayName(b.level()).color(NamedTextColor.WHITE))
                .append(Component.text(": +" + HarnessBoost.fmt(b.percent()) + "% flying speed.", NamedTextColor.AQUA)));
    }

    /** "level I +25%, II +50%, III +75%" from the settings. */
    private String levels() {
        List<String> parts = new ArrayList<>();
        List<Double> boostPercent = settings.boostPercent();
        for (int i = 0; i < boostPercent.size(); i++) {
            parts.add((i == 0 ? "level " : "") + roman(i + 1) + " +" + HarnessBoost.fmt(boostPercent.get(i)) + "%");
        }
        return String.join(", ", parts);
    }

    static String roman(int n) {
        if (n <= 0 || n > 3999) {
            return Integer.toString(n);
        }
        String[] r = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        int[] v = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < v.length; i++) {
            while (n >= v[i]) {
                out.append(r[i]);
                n -= v[i];
            }
        }
        return out.toString();
    }

    private void help(CommandSender sender) {
        sender.sendMessage(Component.text("GhastSpeed " + getPluginMeta().getVersion(), NamedTextColor.GOLD));
        if (sender.hasPermission(INFO)) {
            sender.sendMessage(Component.text("/gs info", NamedTextColor.AQUA).append(Component.text(
                    " - the boost of the happy ghast you ride or look at, or of the harness in your hand",
                    NamedTextColor.GRAY)));
        }
        if (sender.hasPermission(ADMIN)) {
            sender.sendMessage(Component.text("/gs config [setting] [value]", NamedTextColor.AQUA).append(Component.text(
                    " - show or change a setting", NamedTextColor.GRAY)));
            sender.sendMessage(Component.text("/gs reload", NamedTextColor.AQUA).append(Component.text(
                    " - read config.yml again", NamedTextColor.GRAY)));
            sender.sendMessage(Component.text("/gs version", NamedTextColor.AQUA).append(Component.text(
                    " - the installed version, and check for a newer one", NamedTextColor.GRAY)));
        }
    }

    private final class Command implements BasicCommand {

        private final ConfigCommand config = new ConfigCommand(GhastSpeed.this);

        @Override
        public void execute(CommandSourceStack source, String[] args) {
            CommandSender sender = source.getSender();
            String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
            try {
                switch (sub) {
                    case "help" -> help(sender);
                    case "info" -> {
                        if (allowed(sender, INFO, sub)) {
                            info(sender);
                        }
                    }
                    case "reload" -> {
                        if (allowed(sender, ADMIN, sub)) {
                            String problem = loadSettings();
                            sender.sendMessage(problem == null
                                    ? Component.text("GhastSpeed config reloaded" + (settings.warnings().isEmpty() ? "."
                                    : ", with warnings:"), NamedTextColor.GREEN)
                                    : Component.text(problem + " Nothing changed; fix the file and reload again.",
                                    NamedTextColor.RED));
                            if (problem == null) {
                                for (String w : settings.warnings()) {
                                    sender.sendMessage(Component.text("  " + w, NamedTextColor.YELLOW));
                                }
                            }
                        }
                    }
                    case "config" -> {
                        if (allowed(sender, ADMIN, sub)) {
                            config.run(sender, args);
                        }
                    }
                    case "version" -> {
                        if (allowed(sender, ADMIN, sub)) {
                            updates.report(sender);
                        }
                    }
                    default -> {
                        sender.sendMessage(Component.text("Unknown command '" + sub + "'.", NamedTextColor.RED));
                        help(sender);
                    }
                }
            } catch (IllegalArgumentException e) {
                sender.sendMessage(Component.text(e.getMessage(), NamedTextColor.RED));
            }
        }

        private boolean allowed(CommandSender sender, String permission, String sub) {
            if (sender.hasPermission(permission)) {
                return true;
            }
            sender.sendMessage(Component.text("You don't have permission for /gs " + sub + ".", NamedTextColor.RED));
            return false;
        }

        @Override
        public List<String> suggest(CommandSourceStack source, String[] args) {
            CommandSender sender = source.getSender();
            if (args.length <= 1) {
                String prefix = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                List<String> out = new ArrayList<>();
                for (String sub : List.of("help", "info", "config", "reload", "version")) {
                    boolean may = switch (sub) {
                        case "info" -> sender.hasPermission(INFO);
                        case "config", "reload", "version" -> sender.hasPermission(ADMIN);
                        default -> true;
                    };
                    if (may && sub.startsWith(prefix)) {
                        out.add(sub);
                    }
                }
                return out;
            }
            if (args[0].equalsIgnoreCase("config") && sender.hasPermission(ADMIN)) {
                return config.suggest(args);
            }
            return List.of();
        }
    }
}
