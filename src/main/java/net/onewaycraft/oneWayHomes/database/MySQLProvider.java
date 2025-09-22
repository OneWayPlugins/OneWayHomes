package net.onewaycraft.oneWayHomes.database;

import com.zaxxer.hikari.HikariConfig;

import java.util.logging.Logger;

/**
 * MySQL / MariaDB database provider.
 * <p>
 * Uses HikariCP for connection pooling with configurable pool size
 * and performance-tuning properties.
 */
public final class MySQLProvider extends AbstractDatabaseProvider {

    private final String host;
    private final int port;
    private final String database;
    private final String username;
    private final String password;
    private final int poolSize;
    private final Logger logger;

    public MySQLProvider(String host, int port, String database,
                         String username, String password, int poolSize,
                         Logger logger) {
        this.host = host;
        this.port = port;
        this.database = database;
        this.username = username;
        this.password = password;
        this.poolSize = poolSize;
        this.logger = logger;
    }

    @Override
    protected HikariConfig createHikariConfig() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8");
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(poolSize);
        config.setPoolName("OneWayHomes-MySQL");

        // Performance tuning
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        config.addDataSourceProperty("rewriteBatchedStatements", "true");

        return config;
    }

    @Override
    protected Logger getLogger() {
        return logger;
    }
}
