package net.onewaycraft.oneWayHomes.database;

import com.zaxxer.hikari.HikariConfig;

import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * H2 database provider.
 * <p>
 * Stores data in a file ({@code homes}) inside the plugin's data folder.
 * H2 is a lightweight Java SQL database suitable for embedded use.
 */
public final class H2Provider extends AbstractDatabaseProvider {

    private final Path dataFolder;
    private final Logger logger;

    public H2Provider(Path dataFolder, Logger logger) {
        this.dataFolder = dataFolder;
        this.logger = logger;
    }

    @Override
    protected HikariConfig createHikariConfig() {
        Path dbFile = dataFolder.resolve("homes");

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:h2:" + dbFile.toAbsolutePath() + ";MODE=MySQL");
        config.setMaximumPoolSize(1);
        config.setPoolName("OneWayHomes-H2");

        return config;
    }

    @Override
    protected Logger getLogger() {
        return logger;
    }
}
