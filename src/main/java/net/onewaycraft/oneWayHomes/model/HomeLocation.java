package net.onewaycraft.oneWayHomes.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Objects;

/**
 * Immutable representation of a home's coordinates and orientation.
 * Decoupled from Bukkit's {@link Location} to allow safe usage across threads.
 */
public final class HomeLocation {

    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;
    private final String worldName;

    public HomeLocation(double x, double y, double z, float yaw, float pitch, String worldName) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.worldName = Objects.requireNonNull(worldName, "worldName must not be null");
    }

    /**
     * Creates a {@link HomeLocation} from a Bukkit {@link Location}.
     *
     * @param location the Bukkit location to convert
     * @return a new HomeLocation snapshot
     * @throws IllegalArgumentException if the location or its world is null
     */
    public static HomeLocation fromBukkitLocation(Location location) {
        Objects.requireNonNull(location, "location must not be null");
        Objects.requireNonNull(location.getWorld(), "location world must not be null");

        return new HomeLocation(
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch(),
                location.getWorld().getName()
        );
    }

    /**
     * Converts this HomeLocation back to a Bukkit {@link Location}.
     *
     * @return the Bukkit location, or {@code null} if the world is not loaded
     */
    public Location toBukkitLocation() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }
        return new Location(world, x, y, z, yaw, pitch);
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public String getWorldName() {
        return worldName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HomeLocation that)) return false;
        return Double.compare(x, that.x) == 0
                && Double.compare(y, that.y) == 0
                && Double.compare(z, that.z) == 0
                && Float.compare(yaw, that.yaw) == 0
                && Float.compare(pitch, that.pitch) == 0
                && worldName.equals(that.worldName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, z, yaw, pitch, worldName);
    }

    @Override
    public String toString() {
        return "HomeLocation{world=" + worldName
                + ", x=" + x + ", y=" + y + ", z=" + z
                + ", yaw=" + yaw + ", pitch=" + pitch + "}";
    }
}
