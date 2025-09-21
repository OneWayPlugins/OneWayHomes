package net.onewaycraft.oneWayHomes.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Manages the plugin's {@code lang.yml} file.
 * <p>
 * Supports legacy {@code &} color codes and {@code &#RRGGBB} hex colors.
 * Messages can contain placeholders like {@code {name}}, {@code {count}}, etc.
 */
public final class LangManager {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final LegacyComponentSerializer LEGACY_SERIALIZER =
            LegacyComponentSerializer.legacyAmpersand();

    private final JavaPlugin plugin;
    private final File langFile;
    private FileConfiguration langConfig;
    private String prefix;

    public LangManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.langFile = new File(plugin.getDataFolder(), "lang.yml");
        saveDefault();
        load();
    }

    /**
     * Reloads the language file from disk.
     */
    public void reload() {
        load();
    }

    private void saveDefault() {
        if (!langFile.exists()) {
            plugin.saveResource("lang.yml", false);
        }
    }

    private void load() {
        langConfig = YamlConfiguration.loadConfiguration(langFile);

        // Merge defaults from the jar to ensure new keys are always present
        InputStream defaultStream = plugin.getResource("lang.yml");
        if (defaultStream != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defaultStream, StandardCharsets.UTF_8));
            langConfig.setDefaults(defaults);
        }

        prefix = langConfig.getString("prefix", "&b&lOneWayHomes &8» &7");
    }

    /**
     * Retrieves a raw message string from the language file.
     *
     * @param key the message key
     * @return the raw message string, or the key itself if not found
     */
    public String getRaw(String key) {
        return langConfig.getString(key, key);
    }

    /**
     * Builds a {@link Component} for the given message key, replacing placeholders.
     * Automatically prepends the configured prefix.
     *
     * @param key          the message key in lang.yml
     * @param replacements pairs of placeholder/value (e.g. "name", "mybase", "count", "3")
     * @return the formatted Adventure Component
     */
    public Component get(String key, String... replacements) {
        String message = prefix + getRaw(key);
        message = applyReplacements(message, replacements);
        return colorize(message);
    }

    /**
     * Builds a {@link Component} without the prefix.
     *
     * @param key          the message key in lang.yml
     * @param replacements pairs of placeholder/value
     * @return the formatted Adventure Component
     */
    public Component getWithoutPrefix(String key, String... replacements) {
        String message = getRaw(key);
        message = applyReplacements(message, replacements);
        return colorize(message);
    }

    /**
     * Sends a prefixed message to a command sender.
     *
     * @param sender       the recipient
     * @param key          the message key
     * @param replacements pairs of placeholder/value
     */
    public void send(CommandSender sender, String key, String... replacements) {
        sender.sendMessage(get(key, replacements));
    }

    /**
     * Converts a string with {@code &} color codes and {@code &#RRGGBB} hex colors
     * into an Adventure {@link Component}.
     */
    public static Component colorize(String text) {
        Objects.requireNonNull(text, "text must not be null");
        text = convertHexColors(text);
        return LEGACY_SERIALIZER.deserialize(text);
    }

    private static String convertHexColors(String text) {
        Matcher matcher = HEX_PATTERN.matcher(text);
        StringBuilder buffer = new StringBuilder();

        while (matcher.find()) {
            String hex = matcher.group(1);
            StringBuilder replacement = new StringBuilder("&x");
            for (char c : hex.toCharArray()) {
                replacement.append('&').append(c);
            }
            matcher.appendReplacement(buffer, replacement.toString());
        }

        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private static String applyReplacements(String message, String... replacements) {
        if (replacements.length % 2 != 0) {
            throw new IllegalArgumentException("Replacements must be in key-value pairs");
        }

        for (int i = 0; i < replacements.length; i += 2) {
            String placeholder = "{" + replacements[i] + "}";
            String value = replacements[i + 1];
            message = message.replace(placeholder, value);
        }

        return message;
    }
}
