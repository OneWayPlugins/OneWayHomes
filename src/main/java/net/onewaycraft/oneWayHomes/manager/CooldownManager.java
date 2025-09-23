package net.onewaycraft.oneWayHomes.manager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages per-player teleportation cooldowns.
 * <p>
 * Cooldowns are stored in-memory and are lost on server restart.
 * Thread-safe via {@link ConcurrentHashMap}.
 */
public final class CooldownManager {

    /**
     * Maps player UUID to the epoch millis when their cooldown expires.
     */
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    /**
     * Checks whether a player is currently on cooldown.
     *
     * @param playerUuid the player's UUID
     * @return {@code true} if the player has an active cooldown
     */
    public boolean isOnCooldown(UUID playerUuid) {
        Long expiration = cooldowns.get(playerUuid);
        if (expiration == null) {
            return false;
        }

        if (System.currentTimeMillis() >= expiration) {
            cooldowns.remove(playerUuid);
            return false;
        }

        return true;
    }

    /**
     * Returns the remaining cooldown time in seconds for a player.
     *
     * @param playerUuid the player's UUID
     * @return remaining seconds, or {@code 0} if no active cooldown
     */
    public long getRemainingCooldown(UUID playerUuid) {
        Long expiration = cooldowns.get(playerUuid);
        if (expiration == null) {
            return 0;
        }

        long remaining = (expiration - System.currentTimeMillis()) / 1000;
        if (remaining <= 0) {
            cooldowns.remove(playerUuid);
            return 0;
        }

        return remaining;
    }

    /**
     * Sets a cooldown for the player.
     *
     * @param playerUuid     the player's UUID
     * @param cooldownSeconds the cooldown duration in seconds
     */
    public void setCooldown(UUID playerUuid, int cooldownSeconds) {
        if (cooldownSeconds <= 0) {
            return;
        }
        cooldowns.put(playerUuid, System.currentTimeMillis() + (cooldownSeconds * 1000L));
    }

    /**
     * Removes any active cooldown for the player (e.g. on quit).
     *
     * @param playerUuid the player's UUID
     */
    public void removeCooldown(UUID playerUuid) {
        cooldowns.remove(playerUuid);
    }

    /**
     * Clears all cooldowns. Used during plugin reload.
     */
    public void clearAll() {
        cooldowns.clear();
    }
}
