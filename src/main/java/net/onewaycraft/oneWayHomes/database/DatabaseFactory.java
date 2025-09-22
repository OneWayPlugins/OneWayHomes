package net.onewaycraft.oneWayHomes.database;

import net.onewaycraft.oneWayHomes.config.ConfigManager;

import java.util.logging.Logger;

/**
 * Factory for creating the appropriate {@link DatabaseProvider} based on configuration.
 * <p>
 * Follows the Factory Method pattern — the caller receives a {@link DatabaseProvider}
 * interface without needing to know the concrete implementation.
 */
public final class DatabaseFactory {

    private DatabaseFactory() {
        // Utility class
    }

    /**
     * Creates a database provider matching the configured type.
     *
     * @param config the plugin configuration
     * @param logger the logger for database operations
     * @return a new, uninitialized DatabaseProvider (call {@link DatabaseProvider#initialize()})
     * @throws IllegalArgumentException if the configured database type is unsupported
     */
    public static DatabaseProvider create(ConfigManager config, Logger logger) {
        String type = config.getDatabaseType();

        return switch (type) {
            case "SQLITE" -> new SQLiteProvider(config.getDataFolderPath(), logger);
            case "H2" -> new H2Provider(config.getDataFolderPath(), logger);
            case "MYSQL" -> new MySQLProvider(
                    config.getMysqlHost(),
                    config.getMysqlPort(),
                    config.getMysqlDatabase(),
                    config.getMysqlUsername(),
                    config.getMysqlPassword(),
                    config.getMysqlPoolSize(),
                    logger
            );
            default -> throw new IllegalArgumentException(
                    "Unsupported database type: '" + type + "'. Valid options: SQLITE, H2, MYSQL"
            );
        };
    }
}
