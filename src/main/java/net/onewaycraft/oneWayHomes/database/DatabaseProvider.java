package net.onewaycraft.oneWayHomes.database;

import net.onewaycraft.oneWayHomes.model.Home;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contract for all database implementations.
 * <p>
 * Implementations must be thread-safe, as methods may be called from async threads.
 */
public interface DatabaseProvider {

    /**
     * Initializes the database connection and creates the schema if necessary.
     *
     * @throws Exception if the connection or schema creation fails
     */
    void initialize() throws Exception;

    /**
     * Gracefully shuts down the database connection pool.
     */
    void shutdown();

    /**
     * Persists a new home to the database.
     *
     * @param home the home to save
     */
    void saveHome(Home home);

    /**
     * Deletes a home by its unique identifier.
     *
     * @param homeId the UUID of the home to delete
     */
    void deleteHome(UUID homeId);

    /**
     * Deletes a home by its owner and name.
     *
     * @param ownerUuid the UUID of the home owner
     * @param name      the home name
     */
    void deleteHome(UUID ownerUuid, String name);

    /**
     * Retrieves a specific home by owner UUID and name.
     *
     * @param ownerUuid the UUID of the home owner
     * @param name      the home name (case-insensitive)
     * @return an Optional containing the home, or empty if not found
     */
    Optional<Home> getHome(UUID ownerUuid, String name);

    /**
     * Retrieves all homes belonging to a player, ordered by name.
     *
     * @param ownerUuid the UUID of the player
     * @return an unmodifiable list of homes
     */
    List<Home> getHomes(UUID ownerUuid);

    /**
     * Counts the number of homes a player owns.
     *
     * @param ownerUuid the UUID of the player
     * @return the home count
     */
    int getHomeCount(UUID ownerUuid);
}
