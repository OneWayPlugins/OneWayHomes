package net.onewaycraft.oneWayHomes.database;

import com.zaxxer.hikari.HikariConfig;

import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * SQLite database provider.
 * <p>
 * Stores data in a single file ({@code homes.db}) inside the plugin's data folder.
 * Uses a pool size of 1, which is appropriate for SQLite's single-writer limitation.
 */
public final class SQLiteProvider extends AbstractDatabaseProvider {

    private final Path dataFolder;
    private final Logger logger;

    public SQLiteProvider(Path dataFolder, Logger logger) {
        this.dataFolder = dataFolder;
        this.logger = logger;
    }

    @Override
    protected HikariConfig createHikariConfig() {
        Path dbFile = dataFolder.resolve("homes.db");

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite:" + dbFile.toAbsolutePath());
        config.setMaximumPoolSize(1);
        config.setConnectionTestQuery("SELECT 1");
        config.setPoolName("OneWayHomes-SQLite");

        // SQLite-specific: enable WAL mode for better concurrency
        config.addDataSourceProperty("journal_mode", "WAL");

        return config;
    }

    @Override
    protected Logger getLogger() {
        return logger;
    }
}
