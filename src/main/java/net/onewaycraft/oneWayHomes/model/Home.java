package net.onewaycraft.oneWayHomes.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a player's saved home location.
 * <p>
 * Identity is based solely on the {@link #id} field (UUID), meaning a home can be
 * renamed or relocated without changing its identity.
 */
public final class Home {

    private final UUID id;
    private final UUID ownerUuid;
    private final String name;
    private final HomeLocation location;
    private final Instant createdAt;

    public Home(UUID id, UUID ownerUuid, String name, HomeLocation location, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.ownerUuid = Objects.requireNonNull(ownerUuid, "ownerUuid must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.location = Objects.requireNonNull(location, "location must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    /**
     * Factory method for creating a brand-new home.
     * Generates a random UUID and sets the creation time to now.
     *
     * @param ownerUuid the UUID of the player who owns this home
     * @param name      the display name of the home
     * @param location  the home's coordinates
     * @return a new Home instance
     */
    public static Home create(UUID ownerUuid, String name, HomeLocation location) {
        return new Home(UUID.randomUUID(), ownerUuid, name, location, Instant.now());
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public String getName() {
        return name;
    }

    public HomeLocation getLocation() {
        return location;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Home home)) return false;
        return id.equals(home.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Home{id=" + id + ", owner=" + ownerUuid + ", name='" + name + "', location=" + location + "}";
    }
}
