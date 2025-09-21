package net.onewaycraft.oneWayHomes.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Manages the plugin's {@code config.yml} file.
 * <p>
 * Reads all configuration values at startup and exposes them through typed getters.
 * Supports reloading at runtime via {@link #reload()}.
 */
public final class ConfigManager {

    private final JavaPlugin plugin;
    private final Logger logger;

    // Database
    private String databaseType;
    private String mysqlHost;
    private int mysqlPort;
    private String mysqlDatabase;
    private String mysqlUsername;
    private String mysqlPassword;
    private int mysqlPoolSize;

    // Groups
    private Map<String, GroupConfig> groups;

    // Teleport
    private int warmupTime;
    private boolean cancelOnMove;
    private boolean cancelOnDamage;

    // Effects
    private String teleportSound;
    private String teleportParticle;
    private int particleCount;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        plugin.saveDefaultConfig();
        load();
    }

    /**
     * Reloads the configuration from disk.
     */
    public void reload() {
        plugin.reloadConfig();
        load();
    }

    private void load() {
        FileConfiguration config = plugin.getConfig();

        loadDatabaseSettings(config);
        loadGroupSettings(config);
        loadTeleportSettings(config);
        loadEffectSettings(config);
    }

    private void loadDatabaseSettings(FileConfiguration config) {
        databaseType = config.getString("database.type", "SQLITE").toUpperCase();
        mysqlHost = config.getString("database.mysql.host", "localhost");
        mysqlPort = config.getInt("database.mysql.port", 3306);
        mysqlDatabase = config.getString("database.mysql.database", "onewayhomes");
        mysqlUsername = config.getString("database.mysql.username", "root");
        mysqlPassword = config.getString("database.mysql.password", "");
        mysqlPoolSize = config.getInt("database.mysql.pool-size", 10);
    }

    private void loadGroupSettings(FileConfiguration config) {
        Map<String, GroupConfig> loadedGroups = new LinkedHashMap<>();
        ConfigurationSection groupsSection = config.getConfigurationSection("groups");

        if (groupsSection != null) {
            for (String groupName : groupsSection.getKeys(false)) {
                int maxHomes = groupsSection.getInt(groupName + ".max-homes", 3);
                int cooldown = groupsSection.getInt(groupName + ".cooldown", 5);
                loadedGroups.put(groupName, new GroupConfig(maxHomes, cooldown));
            }
        }

        if (!loadedGroups.containsKey("default")) {
            loadedGroups.put("default", new GroupConfig(3, 5));
            logger.warning("No 'default' group found in config.yml. Using fallback (max-homes: 3, cooldown: 5).");
        }

        this.groups = Collections.unmodifiableMap(loadedGroups);
    }

    private void loadTeleportSettings(FileConfiguration config) {
        warmupTime = config.getInt("teleport.warmup", 3);
        cancelOnMove = config.getBoolean("teleport.cancel-on-move", true);
        cancelOnDamage = config.getBoolean("teleport.cancel-on-damage", true);
    }

    private void loadEffectSettings(FileConfiguration config) {
        teleportSound = config.getString("effects.sound", "ENTITY_ENDERMAN_TELEPORT");
        teleportParticle = config.getString("effects.particle", "PORTAL");
        particleCount = config.getInt("effects.particle-count", 30);
    }

    // ── Database getters ──

    public String getDatabaseType() {
        return databaseType;
    }

    public String getMysqlHost() {
        return mysqlHost;
    }

    public int getMysqlPort() {
        return mysqlPort;
    }

    public String getMysqlDatabase() {
        return mysqlDatabase;
    }

    public String getMysqlUsername() {
        return mysqlUsername;
    }

    public String getMysqlPassword() {
        return mysqlPassword;
    }

    public int getMysqlPoolSize() {
        return mysqlPoolSize;
    }

    // ── Group getters ──

    public Map<String, GroupConfig> getGroups() {
        return groups;
    }

    public GroupConfig getDefaultGroup() {
        return groups.get("default");
    }

    // ── Teleport getters ──

    public int getWarmupTime() {
        return warmupTime;
    }

    public boolean isCancelOnMove() {
        return cancelOnMove;
    }

    public boolean isCancelOnDamage() {
        return cancelOnDamage;
    }

    // ── Effect getters ──

    public String getTeleportSound() {
        return teleportSound;
    }

    public String getTeleportParticle() {
        return teleportParticle;
    }

    public int getParticleCount() {
        return particleCount;
    }

    /**
     * Returns the plugin's data folder path.
     */
    public java.nio.file.Path getDataFolderPath() {
        return plugin.getDataFolder().toPath();
    }

    // ── Inner record ──

    /**
     * Holds the configuration for a single permission group.
     *
     * @param maxHomes maximum number of homes ({@code -1} for unlimited)
     * @param cooldown teleport cooldown in seconds ({@code 0} to disable)
     */
    public record GroupConfig(int maxHomes, int cooldown) {
    }
}
