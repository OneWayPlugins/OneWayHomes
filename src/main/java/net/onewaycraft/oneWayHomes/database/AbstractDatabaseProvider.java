package net.onewaycraft.oneWayHomes.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import net.onewaycraft.oneWayHomes.model.Home;
import net.onewaycraft.oneWayHomes.model.HomeLocation;

import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Base implementation of {@link DatabaseProvider} using HikariCP for connection pooling.
 * <p>
 * Subclasses only need to provide a {@link HikariConfig} and a {@link Logger}.
 * All SQL logic is handled here, as the schema is compatible across SQLite, H2, and MySQL.
 */
public abstract class AbstractDatabaseProvider implements DatabaseProvider {

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS owh_homes (
                id          VARCHAR(36)  NOT NULL,
                owner_uuid  VARCHAR(36)  NOT NULL,
                name        VARCHAR(32)  NOT NULL,
                world_name  VARCHAR(255) NOT NULL,
                x           DOUBLE       NOT NULL,
                y           DOUBLE       NOT NULL,
                z           DOUBLE       NOT NULL,
                yaw         FLOAT        NOT NULL,
                pitch       FLOAT        NOT NULL,
                created_at  BIGINT       NOT NULL,
                PRIMARY KEY (id),
                UNIQUE (owner_uuid, name)
            )
            """;

    private static final String INSERT_HOME = """
            INSERT INTO owh_homes (id, owner_uuid, name, world_name, x, y, z, yaw, pitch, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String DELETE_BY_ID =
            "DELETE FROM owh_homes WHERE id = ?";

    private static final String DELETE_BY_OWNER_AND_NAME =
            "DELETE FROM owh_homes WHERE owner_uuid = ? AND LOWER(name) = LOWER(?)";

    private static final String SELECT_BY_OWNER_AND_NAME =
            "SELECT * FROM owh_homes WHERE owner_uuid = ? AND LOWER(name) = LOWER(?)";

    private static final String SELECT_BY_OWNER =
            "SELECT * FROM owh_homes WHERE owner_uuid = ? ORDER BY name";

    private static final String COUNT_BY_OWNER =
            "SELECT COUNT(*) FROM owh_homes WHERE owner_uuid = ?";

    private HikariDataSource dataSource;

    /**
     * Creates the HikariCP configuration for this database engine.
     */
    protected abstract HikariConfig createHikariConfig();

    /**
     * Returns the logger to use for this provider.
     */
    protected abstract Logger getLogger();

    @Override
    public void initialize() throws Exception {
        this.dataSource = new HikariDataSource(createHikariConfig());
        createTable();
        getLogger().info("Database connection established (" + getClass().getSimpleName() + ").");
    }

    @Override
    public void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            getLogger().info("Database connection closed.");
        }
    }

    /**
     * Obtains a connection from the pool. Callers must close it (use try-with-resources).
     */
    protected Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    private void createTable() throws SQLException {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(CREATE_TABLE);
        }
    }

    // ── CRUD Operations ────────────────────────────────────────────────

    @Override
    public void saveHome(Home home) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_HOME)) {

            ps.setString(1, home.getId().toString());
            ps.setString(2, home.getOwnerUuid().toString());
            ps.setString(3, home.getName());
            ps.setString(4, home.getLocation().getWorldName());
            ps.setDouble(5, home.getLocation().getX());
            ps.setDouble(6, home.getLocation().getY());
            ps.setDouble(7, home.getLocation().getZ());
            ps.setFloat(8, home.getLocation().getYaw());
            ps.setFloat(9, home.getLocation().getPitch());
            ps.setLong(10, home.getCreatedAt().toEpochMilli());

            ps.executeUpdate();
        } catch (SQLException e) {
            getLogger().log(Level.SEVERE, "Failed to save home '" + home.getName() + "'", e);
        }
    }

    @Override
    public void deleteHome(UUID homeId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE_BY_ID)) {

            ps.setString(1, homeId.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            getLogger().log(Level.SEVERE, "Failed to delete home by id " + homeId, e);
        }
    }

    @Override
    public void deleteHome(UUID ownerUuid, String name) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE_BY_OWNER_AND_NAME)) {

            ps.setString(1, ownerUuid.toString());
            ps.setString(2, name);
            ps.executeUpdate();
        } catch (SQLException e) {
            getLogger().log(Level.SEVERE, "Failed to delete home '" + name + "'", e);
        }
    }

    @Override
    public Optional<Home> getHome(UUID ownerUuid, String name) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_OWNER_AND_NAME)) {

            ps.setString(1, ownerUuid.toString());
            ps.setString(2, name);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapHome(rs));
                }
            }
        } catch (SQLException e) {
            getLogger().log(Level.SEVERE, "Failed to get home '" + name + "'", e);
        }
        return Optional.empty();
    }

    @Override
    public List<Home> getHomes(UUID ownerUuid) {
        List<Home> homes = new ArrayList<>();

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_OWNER)) {

            ps.setString(1, ownerUuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    homes.add(mapHome(rs));
                }
            }
        } catch (SQLException e) {
            getLogger().log(Level.SEVERE, "Failed to get homes for " + ownerUuid, e);
        }

        return Collections.unmodifiableList(homes);
    }

    @Override
    public int getHomeCount(UUID ownerUuid) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_BY_OWNER)) {

            ps.setString(1, ownerUuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            getLogger().log(Level.SEVERE, "Failed to count homes for " + ownerUuid, e);
        }
        return 0;
    }

    // ── Mapping ────────────────────────────────────────────────────────

    private Home mapHome(ResultSet rs) throws SQLException {
        UUID id = UUID.fromString(rs.getString("id"));
        UUID ownerUuid = UUID.fromString(rs.getString("owner_uuid"));
        String name = rs.getString("name");
        String worldName = rs.getString("world_name");
        double x = rs.getDouble("x");
        double y = rs.getDouble("y");
        double z = rs.getDouble("z");
        float yaw = rs.getFloat("yaw");
        float pitch = rs.getFloat("pitch");
        long createdAtMillis = rs.getLong("created_at");

        HomeLocation location = new HomeLocation(x, y, z, yaw, pitch, worldName);
        return new Home(id, ownerUuid, name, location, Instant.ofEpochMilli(createdAtMillis));
    }
}
